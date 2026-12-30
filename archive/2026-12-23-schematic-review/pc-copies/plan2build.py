"""plan2build.py: turns a room plan (JSON) into
  1. <name>.plan       - the build job for build.lua (Lua table, RLE layers like layer.json)
  2. <name>.schematic  - the exact blocks, for Schematica (ghost blocks in your world)
  3. <name>-highlight.schematic - each room's shell in its own colour of stained glass, to see where rooms go
  4. <name>-placement.txt - where to put the schematics in Schematica (their corner coordinates)
  5. <name>.pbs and <name>-rooms.pbs - the same two as Project Bench plans, which carry their own world
     corner: drop them in world/projectbench/surveys/ and a computer next to a Projection Bench shows
     them in place (pb.show("<name>")), no lining up by hand. Cells the plan leaves alone are
     structure void, which Project Bench skips.

usage: python -I plan2build.py <plan.json> <outdir>

Plan JSON:
{"name": "brain", "start": {"x":252,"y":40,"z":307,"facing":"south"},
 "travel": [[x0,y0,z0,x1,y1,z1], ...],             # cells the turtle may also use (e.g. an existing shaft)
 "rooms": [
   {"name": "brain", "shape": "box"|"ellipse"|"poly", "box": [x0,y0,z0,x1,y1,z1],
    "points": [[x,z],...],                            # for "poly": the footprint corners, in order
    "floor": "chisel:glass:8", "walls": "quark:world_stone_bricks:3", "ceiling": "quark:world_stone_bricks:3",
    "inside": "minecraft:air", "highlight": 3}       # highlight = stained glass colour 0-15
 ],
 "blocks": [[x,y,z,"enderio:block_sag_mill>north"], ...]   # single blocks placed after the rooms (machines etc.)
}
A material is "modid:block", "modid:block:meta" or with ">north|south|east|west" for the way a machine faces.
"-" means leave the cell as it is. Later rooms and blocks overwrite earlier ones.
"""
import gzip, io, json, os, struct, sys

spec = json.load(open(sys.argv[1]))
OUT = sys.argv[2]
os.makedirs(OUT, exist_ok=True)
NAME = spec['name']

def parse(m):
    if m in (None, '-'):
        return None
    face = None
    if '>' in m:
        m, face = m.split('>')
    parts = m.split(':')
    meta = int(parts[2]) if len(parts) > 2 else None
    return ('%s:%s' % (parts[0], parts[1]), meta, face)

def inside(room, x, z):
    x0, _, z0, x1, _, z1 = room['box']
    if not (x0 <= x <= x1 and z0 <= z <= z1):
        return False
    shape = room.get('shape', 'box')
    if shape == 'box':
        return True
    if shape == 'ellipse':
        cx, cz, rx, rz = (x0 + x1) / 2, (z0 + z1) / 2, (x1 - x0) / 2 + 0.5, (z1 - z0) / 2 + 0.5
        return ((x - cx) / rx) ** 2 + ((z - cz) / rz) ** 2 <= 1.0
    if shape == 'poly':  # point-in-polygon on cell centres
        pts, c, px, pz = room['points'], False, x + 0.5, z + 0.5
        for i in range(len(pts)):
            (ax, az), (bx, bz) = pts[i], pts[i - 1]
            if (az > pz) != (bz > pz) and px < (bx - ax) * (pz - az) / (bz - az) + ax:
                c = not c
        return c
    raise SystemExit('unknown shape ' + shape)

cells = {}       # (x,y,z) -> (name, meta, face)
owner = {}       # (x,y,z) -> room index, for the highlight
for ri, room in enumerate(spec.get('rooms', [])):
    x0, y0, z0, x1, y1, z1 = room['box']
    foot = {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if inside(room, x, z)}
    edge = {(x, z) for (x, z) in foot if any((x + dx, z + dz) not in foot for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
    for (x, z) in foot:
        for y in range(y0, y1 + 1):
            if y == y0:
                m = room.get('floor', '-')
            elif y == y1:
                m = room.get('ceiling', '-')
            elif (x, z) in edge:
                m = room.get('walls', '-')
            else:
                m = room.get('inside', 'minecraft:air')
            b = parse(m)
            if b:
                cells[(x, y, z)] = b
            owner[(x, y, z)] = ri
for x, y, z, m in spec.get('blocks', []):
    b = parse(m)
    if b:
        cells[(x, y, z)] = b
    else:
        cells.pop((x, y, z), None)

# every air cell must connect to the turtle's start through air or travel cells, or the turtle walls itself out
def in_travel(x, y, z):
    st = spec['start']
    if (x, y, z) == (st['x'], st['y'], st['z']):
        return True
    return any(t[0] <= x <= t[3] and t[1] <= y <= t[4] and t[2] <= z <= t[5] for t in spec.get('travel', []))
def open_cell(c):
    b = cells.get(c)
    return (b is not None and b[0] == 'minecraft:air') or in_travel(*c)
st = spec['start']
seen, stack = {(st['x'], st['y'], st['z'])}, [(st['x'], st['y'], st['z'])]
while stack:
    x, y, z = stack.pop()
    for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
        n = (x + d[0], y + d[1], z + d[2])
        if n not in seen and open_cell(n):
            seen.add(n); stack.append(n)
sealed = [c for c, b in cells.items() if b[0] == 'minecraft:air' and c not in seen]
if sealed:
    print('WARNING: %d air cells are sealed off from the turtle start (a room with no door?), e.g. %s' % (len(sealed), sorted(sealed)[:3]))

xs = [c[0] for c in cells]; ys = [c[1] for c in cells]; zs = [c[2] for c in cells]
X0, X1, Y0, Y1, Z0, Z1 = min(xs), max(xs), min(ys), max(ys), min(zs), max(zs)
W, H, L = X1 - X0 + 1, Y1 - Y0 + 1, Z1 - Z0 + 1

# ---------------------------------------------------------------- build plan
pal, pidx = [], {}
def pal_index(b):
    if b not in pidx:
        pidx[b] = len(pal) + 1
        pal.append(b)
    return pidx[b]
layers = {}
for y in range(Y0, Y1 + 1):
    runs, prev, cnt = [], None, 0
    for z in range(Z0, Z1 + 1):
        for x in range(X0, X1 + 1):
            b = cells.get((x, y, z))
            p = pal_index(b) if b else 0
            if p == prev:
                cnt += 1
            else:
                if prev is not None:
                    runs.append('%d:%d' % (cnt, prev))
                prev, cnt = p, 1
    runs.append('%d:%d' % (cnt, prev))
    layers[y] = ','.join(runs)

def lua_str(s):
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'
def lua_entry(b):
    name, meta, face = b
    f = ['item = %s' % lua_str(name)]
    if meta is not None:
        f.append('damage = %d' % meta)
        if not face:
            f.append('bmeta = %d' % meta)
    if face:
        f.append('face = %s' % lua_str(face))
    return '{' + ', '.join(f) + '}'
st = spec['start']
lines = ['{', '  name = %s,' % lua_str(NAME),
         '  start = {x = %d, y = %d, z = %d, facing = %s},' % (st['x'], st['y'], st['z'], lua_str(st['facing'])),
         '  travel = {' + ', '.join('{x0 = %d, y0 = %d, z0 = %d, x1 = %d, y1 = %d, z1 = %d}' % tuple(t) for t in spec.get('travel', [])) + '},',
         '  x0 = %d, z0 = %d, w = %d, d = %d,' % (X0, Z0, W, L),
         '  palette = {', *['    %s, -- %d' % (lua_entry(b), i + 1) for i, b in enumerate(pal)], '  },',
         '  layers = {', *['    [%d] = %s,' % (y, lua_str(layers[y])) for y in sorted(layers)], '  },', '}']
open(os.path.join(OUT, NAME + '.plan'), 'w', newline='\n').write('\n'.join(lines) + '\n')

# ---------------------------------------------------------------- schematics (MCEdit/Schematica "Alpha" format)
def tag(t, name, payload):
    n = name.encode()
    return bytes([t]) + struct.pack('>H', len(n)) + n + payload
def t_short(name, v): return tag(2, name, struct.pack('>h', v))
def t_str(name, s): b = s.encode(); return tag(8, name, struct.pack('>H', len(b)) + b)
def t_bytes(name, a): return tag(7, name, struct.pack('>i', len(a)) + bytes(a))
def t_list_empty(name): return tag(9, name, bytes([10]) + struct.pack('>i', 0))
def t_comp(name, items): return tag(10, name, b''.join(items) + b'\0')

def write_schematic(path, blockat):
    ids = {'minecraft:air': 0}
    blocks, data = bytearray(W * H * L), bytearray(W * H * L)
    for y in range(Y0, Y1 + 1):
        for z in range(Z0, Z1 + 1):
            for x in range(X0, X1 + 1):
                b = blockat(x, y, z)
                if not b:
                    continue
                name, meta = b
                if name not in ids:
                    ids[name] = len(ids)
                i = ((y - Y0) * L + (z - Z0)) * W + (x - X0)
                blocks[i] = ids[name]
                data[i] = (meta or 0) & 15
    assert len(ids) < 256, 'too many block types for one schematic'
    root = t_comp('Schematic', [
        t_short('Width', W), t_short('Height', H), t_short('Length', L), t_str('Materials', 'Alpha'),
        t_bytes('Blocks', blocks), t_bytes('Data', data),
        t_list_empty('Entities'), t_list_empty('TileEntities'),
        t_comp('SchematicaMapping', [t_short(n, i) for n, i in ids.items()]),
    ])
    with gzip.open(path, 'wb') as g:
        g.write(root)

def exact(x, y, z):
    b = cells.get((x, y, z))
    if not b or b[0] == 'minecraft:air':
        return None
    return (b[0], b[1])
def highlight(x, y, z):
    ri = owner.get((x, y, z))
    b = cells.get((x, y, z))
    if ri is None or not b or b[0] == 'minecraft:air':
        return None
    return ('minecraft:stained_glass', spec['rooms'][ri].get('highlight', ri % 16))
write_schematic(os.path.join(OUT, NAME + '.schematic'), exact)

# ---------------------------------------------------------------- Project Bench plans (.pbs, gzip NBT)
def t_int(name, v): return tag(3, name, struct.pack('>i', v))
def t_long(name, v): return tag(4, name, struct.pack('>q', v))
def t_ints(name, a): return tag(11, name, struct.pack('>i', len(a)) + struct.pack('>%di' % len(a), *a))
def t_list_comp(name, comps):  # comps: payloads of unnamed compounds
    return tag(9, name, bytes([10]) + struct.pack('>i', len(comps)) + b''.join(c + b'\0' for c in comps))
def block_pos_long(x, y, z):  # net.minecraft.util.math.BlockPos.toLong in 1.12
    v = ((x & (2**26 - 1)) << 38) | ((y & (2**12 - 1)) << 26) | (z & (2**26 - 1))
    return v - 2**64 if v >= 2**63 else v

def write_pbs(path, survey_name, cellat):
    pal, index = [('minecraft:structure_void', 0)], {('minecraft:structure_void', 0): 0}
    blocks = [0] * (W * H * L)
    for y in range(Y0, Y1 + 1):
        for z in range(Z0, Z1 + 1):
            for x in range(X0, X1 + 1):
                b = cellat(x, y, z)
                if not b:
                    continue
                key = (b[0], b[1] or 0)
                if key not in index:
                    index[key] = len(pal)
                    pal.append(key)
                blocks[((y - Y0) * L + (z - Z0)) * W + (x - X0)] = index[key]
    import time
    root = t_comp('', [
        t_int('Version', 1), t_str('Name', survey_name), t_str('Author', 'plan2build'),
        t_long('Created', int(time.time() * 1000)),
        t_int('SizeX', W), t_int('SizeY', H), t_int('SizeZ', L),
        t_long('Origin', block_pos_long(X0, Y0, Z0)), t_int('Dimension', 0),
        t_list_comp('Palette', [t_str('Name', n) + t_int('Meta', m) for n, m in pal]),
        t_ints('Blocks', blocks),
        t_list_comp('Tiles', []),
    ])
    with gzip.open(path, 'wb') as g:
        g.write(root)

def exact_or_air(x, y, z):
    b = cells.get((x, y, z))
    return (b[0], b[1]) if b else None
def rooms_glass(x, y, z):
    h = highlight(x, y, z)
    if h:
        return h
    b = cells.get((x, y, z))
    return ('minecraft:air', 0) if b and b[0] == 'minecraft:air' else None
write_schematic(os.path.join(OUT, NAME + '-highlight.schematic'), highlight)
write_pbs(os.path.join(OUT, NAME + '.pbs'), NAME, exact_or_air)
write_pbs(os.path.join(OUT, NAME + '-rooms.pbs'), NAME + '-rooms', rooms_glass)

with open(os.path.join(OUT, NAME + '-placement.txt'), 'w') as fh:
    fh.write('Schematica: load %s.schematic (or %s-highlight.schematic), open Move, and set the position to\n' % (NAME, NAME))
    fh.write('  X %d  Y %d  Z %d   (the north-west bottom corner, no rotation or mirroring)\n' % (X0, Y0, Z0))
    fh.write('Project Bench: copy %s.pbs and %s-rooms.pbs into world/projectbench/surveys/, then on a computer next to a\n'
             '  Projection Bench: pb = peripheral.find("projection_bench")  pb.show("%s")  (or "%s-rooms"); /pbplan show %s works too.\n'
             '  They carry their corner, so they appear at X %d Y %d Z %d by themselves.\n' % (NAME, NAME, NAME, NAME, NAME, X0, Y0, Z0))
    fh.write('Size %d x %d x %d (x by y by z). Turtle job: build %s.plan, turtle starts at %d,%d,%d facing %s.\n'
             % (W, H, L, NAME, st['x'], st['y'], st['z'], st['facing']))
    for ri, room in enumerate(spec.get('rooms', [])):
        fh.write('  room %-12s %-7s box %s  highlight colour %d\n' % (room['name'], room.get('shape', 'box'), room['box'], room.get('highlight', ri % 16)))
counts = {}
for b in cells.values():
    counts[b[0] if b[1] is None else '%s:%d' % b[:2]] = counts.get(b[0] if b[1] is None else '%s:%d' % b[:2], 0) + 1
print('box x %d-%d y %d-%d z %d-%d  (%d x %d x %d)' % (X0, X1, Y0, Y1, Z0, Z1, W, H, L))
for k, v in sorted(counts.items(), key=lambda kv: -kv[1]):
    print('  %6d %s' % (v, k))
