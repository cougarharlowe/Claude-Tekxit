"""Where does each room fit? Exact per column, all four turns. Same rules as the page."""
import sys, json, numpy as np
sys.path.insert(0, '.')
from check import ALL, load
X0, Z0 = 26, 76; F = {}
for f in range(1, 6):
    m = np.load(f'/tmp/map{f}.npz'); d = json.loads(open(f'web/map/f{f}.js').read()[6:-2]); F[f] = ({k: m[k].astype(np.int16) for k in ('c', 'b', 'fr', 'ro', 'lo', 'o3')}, d['names'], set(d['keep']))
def shape(R):
    T = {}
    for (x, h, z), v in list(R.c.items()) + list(R.mach.items()) + [q for q in R.ghost.items() if q[1]]:
        if v[0] != 'air': T[(x, z)] = max(T.get((x, z), 0), h)                       # the room computer stands over the open hatch
    return T
def test(T, f, step=1):
    M, names, keep = F[f]; N = 391; c = M['c']; cols = [(x, z, h) for (x, z), h in T.items()]; q = np.zeros((N, N), np.int32); off = q.copy(); low = q.copy(); st = q.copy(); bl = q.copy(); pa = q.copy(); ga = q.copy(); kp = q.copy(); P = 24
    pad = lambda a, v: np.pad(a, P, constant_values=v); C = pad(c, 0); FR = pad(M['fr'], 0); B = pad(M['b'], 0); LO = pad(np.where(M['o3'] > 0, M['lo'], 99), 99); K = np.isin(B, list(keep)) & (B > 0)
    for x, z, h in cols:
        s = (slice(P + z, P + z + N), slice(P + x, P + x + N)); cc = C[s]; off += cc == 0; st += cc >= 5; low += (cc > 0) & (FR[s] < h); bl += (cc == 4) | (LO[s] < h); pa += cc == 2; ga += cc == 3; kp += K[s]
    return off, low, st, bl, pa, ga, kp
def one(fn):
    R = load(fn); T = shape(R); n = len(T); out = {}
    for f in range(1, 6):
        best = None; free = rep = 0; M = F[f][0]
        for t in range(4):
            Tt = {}
            for (x, z), h in T.items():
                for _ in range(t): x, z = -z, x
                Tt[(x, z)] = h
            off, low, st, bl, pa, ga, kp = test(Tt, f); ok = (st == 0) & (kp == 0) & (off <= n * .03) & (low <= n * .01); free += int((ok & (bl == 0)).sum()); rep += int((ok & (bl > 0)).sum())
            if ok.any():
                ro = np.zeros_like(off); PR = np.pad(np.where(M['c'] > 0, M['ro'], 40), 24, constant_values=40)
                for (x, z), h in Tt.items():
                    if h: ro += np.maximum(0, h - PR[24 + z:24 + z + 391, 24 + x:24 + x + 391])
                cost = np.where(ok, bl * 3.0 + pa + ga * .5 + off * 4 + low * 4 + ro * .3, 1e9); j = np.unravel_index(cost.argmin(), cost.shape); v = float(cost[j])
                if best is None or v < best[0]: best = (v, int(j[1]) + X0, int(j[0]) + Z0, t, dict(off=int(off[j]), low=int(low[j]), bld=int(bl[j]), path=int(pa[j]), gard=int(ga[j]), rock=int(ro[j])))
        out[f] = dict(free=free, rep=rep, best=best)
    json.dump(out, open(f'/tmp/fit-{R.slug[:4]}.json', 'w')); return f"{R.slug[:4]} " + ' | '.join(f"F{f} {o['free']}/{o['rep']} {o['best'] and o['best'][1:]}" for f, o in out.items())
if __name__ == '__main__':
    k, n = int(sys.argv[1]), int(sys.argv[2])
    for fn in ALL[k::n]: print(one(fn), flush=True)
