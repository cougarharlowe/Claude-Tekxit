"""Count Forge chunk-loading tickets per mod in every forcedchunks.dat under a world folder.
usage: python -I forced.py <world_dir>"""
import gzip, io, os, struct, sys
from collections import Counter


def read_tag(f, t):
    if t == 1: return struct.unpack('>b', f.read(1))[0]
    if t == 2: return struct.unpack('>h', f.read(2))[0]
    if t == 3: return struct.unpack('>i', f.read(4))[0]
    if t == 4: return struct.unpack('>q', f.read(8))[0]
    if t == 5: return struct.unpack('>f', f.read(4))[0]
    if t == 6: return struct.unpack('>d', f.read(8))[0]
    if t == 7:
        n = struct.unpack('>i', f.read(4))[0]; return f.read(n)
    if t == 8:
        n = struct.unpack('>H', f.read(2))[0]; return f.read(n).decode('utf-8', 'replace')
    if t == 9:
        et = f.read(1)[0]; n = struct.unpack('>i', f.read(4))[0]
        return [read_tag(f, et) for _ in range(n)]
    if t == 10:
        d = {}
        while True:
            tt = f.read(1)[0]
            if tt == 0: return d
            nl = struct.unpack('>H', f.read(2))[0]; name = f.read(nl).decode('utf-8', 'replace')
            d[name] = read_tag(f, tt)
    if t == 11:
        n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%di' % n, f.read(4 * n)))
    if t == 12:
        n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%dq' % n, f.read(8 * n)))
    raise ValueError('bad tag %d' % t)


def read_nbt(path):
    raw = open(path, 'rb').read()
    try:
        raw = gzip.decompress(raw)
    except OSError:
        pass
    f = io.BytesIO(raw)
    t = f.read(1)[0]; nl = struct.unpack('>H', f.read(2))[0]; f.read(nl)
    return read_tag(f, t)


if __name__ == '__main__':
    world = sys.argv[1]
    total = Counter()
    for root, dirs, files in os.walk(world):
        if 'forcedchunks.dat' in files:
            p = os.path.join(root, 'forcedchunks.dat')
            try:
                data = read_nbt(p)
            except Exception as e:
                print('%s: unreadable (%s)' % (p, e)); continue
            dim = os.path.relpath(root, world)
            per = Counter()
            for owner in data.get('TicketList', []):
                per[owner.get('Owner', '?')] += len(owner.get('Tickets', []))
            if per:
                print('%s: %s' % (dim, ', '.join('%s=%d' % kv for kv in sorted(per.items()))))
            total.update(per)
    print('TOTAL tickets: %s' % (', '.join('%s=%d' % kv for kv in sorted(total.items())) or 'none'))
