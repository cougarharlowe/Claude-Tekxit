"""Project Bench .pbs, .schematic and region readers."""
import gzip, struct, zlib
import numpy as np


def parse(b):
    p = [0]

    def rd(n):
        s = b[p[0]:p[0] + n]; p[0] += n; return s

    def st():
        n = struct.unpack('>H', rd(2))[0]; return rd(n).decode('utf8', 'replace')
    F = {1: '>b', 2: '>h', 3: '>i', 4: '>q', 5: '>f', 6: '>d'}

    def pay(t):
        if t in F: return struct.unpack(F[t], rd(struct.calcsize(F[t])))[0]
        if t == 7: n = struct.unpack('>i', rd(4))[0]; return rd(n)
        if t == 8: return st()
        if t == 9:
            e = rd(1)[0]; n = struct.unpack('>i', rd(4))[0]; return [pay(e) for _ in range(n)]
        if t == 10:
            o = {}
            while 1:
                e = rd(1)[0]
                if e == 0: return o
                k = st(); o[k] = pay(e)
        if t == 11: n = struct.unpack('>i', rd(4))[0]; return np.frombuffer(rd(4 * n), '>i4')
        if t == 12: n = struct.unpack('>i', rd(4))[0]; return np.frombuffer(rd(8 * n), '>i8')
    t = rd(1)[0]; st(); return pay(t)


def load(fn):
    b = open(fn, 'rb').read()
    return parse(gzip.decompress(b) if b[:2] == b'\x1f\x8b' else b)
