"""Makes a world plan for Project Bench: NAME.pbs (the blocks) and NAME.json (where it goes and how it shows).
Drop both into the server's world/projectbench/plans/ folder; the server picks them up within a few seconds,
and a player, /pb or the "projection_bench" ComputerCraft peripheral turns the ghost on.

A plan is written from a small JSON spec in WORLD coordinates (blocks are inclusive):

  {
    "name": "test-room",                       letters, digits, space, dash, dot, underscore (48 max)
    "note": "what it is", "by": "claude",
    "dimension": 0, "shown": false, "layers": "all", "layerY": 61,
    "fill": "minecraft:structure_void",        what the rest of the box is (structure_void = leave as it is)
    "box": [[x1, y1, z1], [x2, y2, z2]],       optional; otherwise the box around all parts
    "parts": [                                  later parts win where they overlap
      {"box": [[101, 61, 201], [108, 63, 209]], "block": "minecraft:air"},
      {"box": [[100, 60, 200], [109, 64, 210]], "block": "minecraft:stonebrick@0", "hollow": true},
      {"box": [...], "block": "...", "walls": true},              four walls, no floor or roof
      {"cylinder": {"x": 120, "z": 220, "y1": 20, "y2": 60, "r": 12, "inner": 6}, "block": "minecraft:air"},
      {"at": [[101, 61, 209], [101, 62, 209]], "block": "minecraft:ladder", "meta": 3}
    ]
  }

A block is "mod:name", "mod:name@meta", or "mod:name" with "meta". minecraft:air in a plan means "dig this out";
minecraft:structure_void means "leave whatever is there" (never shown, never counted).

Usage:
  python3 tools/make_plan.py SPEC.json OUTDIR              writes OUTDIR/NAME.pbs and OUTDIR/NAME.json
  python3 tools/make_plan.py SPEC.json OUTDIR --at X Y Z   moves the plan so its low corner is at X Y Z
  python3 tools/make_plan.py --info FILE.pbs              prints a plan's size, origin and block counts
  python3 tools/make_plan.py --json NAME X Y Z OUTDIR      only NAME.json, for a NAME.schematic you already have

Other scripts can import it: Plan(name, (x1, y1, z1), (x2, y2, z2)), .set(), .box(), .cylinder(), .save(outdir).
"""
import gzip
import io
import json
import os
import re
import struct
import sys
import time

STRUCTURE_VOID = ('minecraft:structure_void', 0)
AIR = ('minecraft:air', 0)


# ---------------------------------------------------------------- NBT (just what a survey needs)

TAG_END, TAG_BYTE, TAG_SHORT, TAG_INT, TAG_LONG, TAG_FLOAT, TAG_DOUBLE, TAG_BYTE_ARRAY, TAG_STRING, TAG_LIST, \
    TAG_COMPOUND, TAG_INT_ARRAY = range(12)


class Long(int):
    """An int that is written as TAG_Long."""


def _str(out, s):
    b = s.encode('utf-8')  # Java's modified UTF-8 only differs for NUL and characters outside the BMP
    out.write(struct.pack('>H', len(b)))
    out.write(b)


def _tag_type(v):
    if isinstance(v, Long):
        return TAG_LONG
    if isinstance(v, bool):
        return TAG_BYTE
    if isinstance(v, int):
        return TAG_INT
    if isinstance(v, str):
        return TAG_STRING
    if isinstance(v, dict):
        return TAG_COMPOUND
    if isinstance(v, IntArray):
        return TAG_INT_ARRAY
    if isinstance(v, list):
        return TAG_LIST
    raise TypeError('No NBT type for %r' % (v,))


class IntArray(list):
    """A list of ints that is written as TAG_Int_Array."""


def _payload(out, v):
    t = _tag_type(v)
    if t == TAG_LONG:
        out.write(struct.pack('>q', v))
    elif t == TAG_BYTE:
        out.write(struct.pack('>b', 1 if v else 0))
    elif t == TAG_INT:
        out.write(struct.pack('>i', v))
    elif t == TAG_STRING:
        _str(out, v)
    elif t == TAG_INT_ARRAY:
        out.write(struct.pack('>i', len(v)))
        out.write(struct.pack('>%di' % len(v), *v))
    elif t == TAG_LIST:
        et = _tag_type(v[0]) if v else TAG_END
        out.write(struct.pack('>bi', et, len(v)))
        for e in v:
            _payload(out, e)
    elif t == TAG_COMPOUND:
        for k, e in v.items():
            out.write(struct.pack('>b', _tag_type(e)))
            _str(out, k)
            _payload(out, e)
        out.write(struct.pack('>b', TAG_END))


def write_nbt(root):
    """Gzip NBT the way CompressedStreamTools.writeCompressed does: a compound named ""."""
    out = io.BytesIO()
    out.write(struct.pack('>b', TAG_COMPOUND))
    _str(out, '')
    _payload(out, root)
    return gzip.compress(out.getvalue())


def _read_payload(inp, t):
    if t == TAG_BYTE:
        return struct.unpack('>b', inp.read(1))[0]
    if t == TAG_SHORT:
        return struct.unpack('>h', inp.read(2))[0]
    if t == TAG_INT:
        return struct.unpack('>i', inp.read(4))[0]
    if t == TAG_LONG:
        return Long(struct.unpack('>q', inp.read(8))[0])
    if t == TAG_FLOAT:
        return struct.unpack('>f', inp.read(4))[0]
    if t == TAG_DOUBLE:
        return struct.unpack('>d', inp.read(8))[0]
    if t == TAG_BYTE_ARRAY:
        n = struct.unpack('>i', inp.read(4))[0]
        return inp.read(n)
    if t == TAG_STRING:
        n = struct.unpack('>H', inp.read(2))[0]
        return inp.read(n).decode('utf-8')
    if t == TAG_LIST:
        et, n = struct.unpack('>bi', inp.read(5))
        return [_read_payload(inp, et) for _ in range(n)]
    if t == TAG_COMPOUND:
        d = {}
        while True:
            et = struct.unpack('>b', inp.read(1))[0]
            if et == TAG_END:
                return d
            n = struct.unpack('>H', inp.read(2))[0]
            k = inp.read(n).decode('utf-8')
            d[k] = _read_payload(inp, et)
    if t == TAG_INT_ARRAY:
        n = struct.unpack('>i', inp.read(4))[0]
        return IntArray(struct.unpack('>%di' % n, inp.read(4 * n)))
    raise ValueError('Unknown NBT tag %d' % t)


def read_nbt(data):
    inp = io.BytesIO(gzip.decompress(data))
    t = struct.unpack('>b', inp.read(1))[0]
    n = struct.unpack('>H', inp.read(2))[0]
    inp.read(n)
    return _read_payload(inp, t)


# ---------------------------------------------------------------- BlockPos.toLong / fromLong (1.12.2)

def pos_to_long(x, y, z):
    v = ((x & 0x3FFFFFF) << 38) | ((y & 0xFFF) << 26) | (z & 0x3FFFFFF)
    return Long(v - (1 << 64) if v >= (1 << 63) else v)


def pos_from_long(v):
    v &= (1 << 64) - 1

    def signed(n, bits):
        return n - (1 << bits) if n >= (1 << (bits - 1)) else n
    return signed(v >> 38, 26), signed((v >> 26) & 0xFFF, 12), signed(v & 0x3FFFFFF, 26)


# ---------------------------------------------------------------- plans

NAME_OK = re.compile(r'^[A-Za-z0-9 _.\-]{1,48}$')


def parse_block(block, meta=None):
    """'mod:name', 'mod:name@3' or ('mod:name', 3) -> ('mod:name', meta)."""
    if isinstance(block, (list, tuple)):
        return str(block[0]), int(block[1])
    name, _, m = str(block).partition('@')
    if ':' not in name:
        name = 'minecraft:' + name
    return name, int(m) if m else int(meta or 0)


class Plan:
    def __init__(self, name, low, high, fill=STRUCTURE_VOID, dimension=0):
        if not NAME_OK.match(name) or name.startswith('.'):
            raise ValueError('Plan name %r: use letters, digits, space, dash, dot and underscore (48 max)' % name)
        self.name = name
        self.x0, self.y0, self.z0 = (min(a, b) for a, b in zip(low, high))
        x1, y1, z1 = (max(a, b) for a, b in zip(low, high))
        self.sx, self.sy, self.sz = x1 - self.x0 + 1, y1 - self.y0 + 1, z1 - self.z0 + 1
        if self.y0 < 0 or y1 > 255:
            raise ValueError('Plan %s goes outside y 0-255' % name)
        if self.sx * self.sy * self.sz > 8_000_000:
            raise ValueError('Plan %s is too big (%d blocks)' % (name, self.sx * self.sy * self.sz))
        self.dimension = dimension
        self.palette = [parse_block(fill)]
        self.index = {self.palette[0]: 0}
        self.blocks = [0] * (self.sx * self.sy * self.sz)
        self.note, self.by, self.shown, self.layers, self.layer_y = '', 'claude', False, 'all', None
        self.outside = 0

    def _id(self, block, meta=None):
        b = parse_block(block, meta)
        if b not in self.index:
            self.index[b] = len(self.palette)
            self.palette.append(b)
        return self.index[b]

    def _i(self, x, y, z):
        x, y, z = x - self.x0, y - self.y0, z - self.z0
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            return (y * self.sz + z) * self.sx + x  # Survey.index: (y * sizeZ + z) * sizeX + x
        return None

    def set(self, x, y, z, block, meta=None):
        i = self._i(x, y, z)
        if i is None:
            self.outside += 1
            return
        self.blocks[i] = self._id(block, meta)

    def get(self, x, y, z):
        i = self._i(x, y, z)
        return None if i is None else self.palette[self.blocks[i]]

    def box(self, a, b, block, meta=None, hollow=False, walls=False):
        (x1, y1, z1), (x2, y2, z2) = [tuple(map(min, a, b)), tuple(map(max, a, b))]
        bid = self._id(block, meta)
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                for x in range(x1, x2 + 1):
                    side = x in (x1, x2) or z in (z1, z2)
                    if walls and not side:
                        continue
                    if hollow and not (side or y in (y1, y2)):
                        continue
                    i = self._i(x, y, z)
                    if i is None:
                        self.outside += 1
                    else:
                        self.blocks[i] = bid

    def cylinder(self, cx, cz, y1, y2, r, block, meta=None, inner=None):
        """Upright round column (or ring with inner > 0). Same circle rule as the plan page: d^2 <= r^2 + r."""
        bid = self._id(block, meta)
        r_out = r * r + r
        r_in = None if inner is None or inner <= 0 else inner * inner + inner
        for y in range(min(y1, y2), max(y1, y2) + 1):
            for z in range(cz - r, cz + r + 1):
                for x in range(cx - r, cx + r + 1):
                    d = (x - cx) ** 2 + (z - cz) ** 2
                    if d > r_out or (r_in is not None and d <= r_in):
                        continue
                    i = self._i(x, y, z)
                    if i is None:
                        self.outside += 1
                    else:
                        self.blocks[i] = bid

    def counts(self):
        n = [0] * len(self.palette)
        for b in self.blocks:
            n[b] += 1
        return {'%s@%d' % self.palette[i]: c for i, c in enumerate(n) if c}

    def move_to(self, x, y, z):
        if self.layer_y is not None:
            self.layer_y += y - self.y0
        self.x0, self.y0, self.z0 = x, y, z

    def survey_nbt(self):
        return {
            'Version': 1,
            'Name': self.name,
            'Author': self.by or 'claude',
            'Created': Long(int(time.time() * 1000)),
            'SizeX': self.sx, 'SizeY': self.sy, 'SizeZ': self.sz,
            'Origin': pos_to_long(self.x0, self.y0, self.z0),
            'Dimension': self.dimension,
            'Palette': [{'Name': n, 'Meta': m} for n, m in self.palette],
            'Blocks': IntArray(self.blocks),
            'Tiles': [],
        }

    def record(self):
        return {
            'x': self.x0, 'y': self.y0, 'z': self.z0, 'dimension': self.dimension,
            'rotation': 0, 'mirror': False, 'shown': bool(self.shown),
            'layers': self.layers, 'layerY': self.y0 if self.layer_y is None else self.layer_y,
            'note': self.note, 'by': self.by,
        }

    def save(self, outdir):
        os.makedirs(outdir, exist_ok=True)
        pbs = os.path.join(outdir, self.name + '.pbs')
        with open(pbs + '.tmp', 'wb') as f:
            f.write(write_nbt(self.survey_nbt()))
        os.replace(pbs + '.tmp', pbs)
        write_record(outdir, self.name, self.record())
        return pbs


def write_record(outdir, name, record):
    os.makedirs(outdir, exist_ok=True)
    path = os.path.join(outdir, name + '.json')
    with open(path + '.tmp', 'w', encoding='utf-8') as f:
        json.dump(record, f, indent=2)
        f.write('\n')
    os.replace(path + '.tmp', path)
    return path


def _bounds(parts):
    lo, hi = [None] * 3, [None] * 3

    def add(x, y, z):
        for k, v in enumerate((x, y, z)):
            lo[k] = v if lo[k] is None else min(lo[k], v)
            hi[k] = v if hi[k] is None else max(hi[k], v)
    for p in parts:
        if 'box' in p:
            add(*p['box'][0])
            add(*p['box'][1])
        elif 'cylinder' in p:
            c = p['cylinder']
            add(c['x'] - c['r'], c['y1'], c['z'] - c['r'])
            add(c['x'] + c['r'], c['y2'], c['z'] + c['r'])
        elif 'at' in p:
            for xyz in p['at']:
                add(*xyz)
    if lo[0] is None:
        raise ValueError('The spec has no parts and no box')
    return lo, hi


def from_spec(spec):
    parts = spec.get('parts', [])
    if 'box' in spec:
        lo, hi = spec['box']
    else:
        lo, hi = _bounds(parts)
    plan = Plan(spec['name'], lo, hi, spec.get('fill', 'minecraft:structure_void'), spec.get('dimension', 0))
    plan.note = spec.get('note', '')
    plan.by = spec.get('by', 'claude')
    plan.shown = spec.get('shown', False)
    plan.layers = spec.get('layers', 'all')
    plan.layer_y = spec.get('layerY')
    for p in parts:
        block, meta = p.get('block', 'minecraft:air'), p.get('meta')
        if 'box' in p:
            plan.box(p['box'][0], p['box'][1], block, meta, p.get('hollow', False), p.get('walls', False))
        elif 'cylinder' in p:
            c = p['cylinder']
            plan.cylinder(c['x'], c['z'], c['y1'], c['y2'], c['r'], block, meta, c.get('inner'))
        elif 'at' in p:
            for x, y, z in p['at']:
                plan.set(x, y, z, block, meta)
        else:
            raise ValueError('A part needs box, cylinder or at: %r' % (p,))
    return plan


def info(path):
    tag = read_nbt(open(path, 'rb').read())
    sx, sy, sz = tag['SizeX'], tag['SizeY'], tag['SizeZ']
    x, y, z = pos_from_long(tag['Origin'])
    pal = ['%s@%d' % (e['Name'], e['Meta']) for e in tag['Palette']]
    n = [0] * len(pal)
    for b in tag['Blocks']:
        n[b] += 1
    print('%s by %s: %d x %d x %d at %d %d %d (to %d %d %d), dimension %d, %d blocks' % (
        tag['Name'], tag['Author'], sx, sy, sz, x, y, z, x + sx - 1, y + sy - 1, z + sz - 1, tag['Dimension'], len(tag['Blocks'])))
    for name, c in sorted(zip(pal, n), key=lambda t: -t[1]):
        if c:
            print('  %7d  %s' % (c, name))
    return tag


def main(argv):
    if len(argv) >= 2 and argv[0] == '--info':
        for p in argv[1:]:
            info(p)
        return 0
    if len(argv) == 6 and argv[0] == '--json':
        name, x, y, z, outdir = argv[1], int(argv[2]), int(argv[3]), int(argv[4]), argv[5]
        print(write_record(outdir, name, {'x': x, 'y': y, 'z': z, 'dimension': 0, 'rotation': 0, 'mirror': False,
                                          'shown': False, 'layers': 'all', 'layerY': y, 'note': '', 'by': 'claude'}))
        return 0
    if len(argv) not in (2, 6) or (len(argv) == 6 and argv[2] != '--at'):
        print(__doc__)
        return 2
    spec = json.load(open(argv[0], encoding='utf-8'))
    plan = from_spec(spec)
    if len(argv) == 6:
        plan.move_to(int(argv[3]), int(argv[4]), int(argv[5]))
    path = plan.save(argv[1])
    print('%s: %d x %d x %d at %d %d %d' % (path, plan.sx, plan.sy, plan.sz, plan.x0, plan.y0, plan.z0))
    for name, c in sorted(plan.counts().items(), key=lambda t: -t[1]):
        print('  %7d  %s' % (c, name))
    if plan.outside:
        print('  (%d blocks fell outside the box and were left out)' % plan.outside)
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
