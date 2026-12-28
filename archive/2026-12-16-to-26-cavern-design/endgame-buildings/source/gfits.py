"""Where does each big building fit? Exact per column, all four turns, every floor. Writes /tmp/gfit-gbNN.json with the best spots.
A spot may replace buildings of the plan (not the ones Cougar asked to keep, not stairs, not his own blocks)."""
import sys, json, math, time
import numpy as np
from scipy import fft as sf
from gcheck import load
X0, Z0, N = 26, 76, 391; F = {}
for f in range(1, 6):
    m = np.load(f"/tmp/map{f}.npz"); d = json.loads(open(f"/home/user/cavern/rooms/web/map/f{f}.js").read()[6:-2]); F[f] = ({k: m[k].astype(np.int16) for k in ("c", "b", "fr", "ro", "lo", "o3")}, d["names"], set(d["keep"]))
P = 48; M = N + 2 * P; NF = sf.next_fast_len(M + 2 * P + 2, real=True)


def shape(R):
    """tallest block of every column; the forecourt, moats and gardens round the building (outside R.body) come back as -1: they may be trimmed"""
    T = {}; body = getattr(R, "body", lambda x, z: True)
    for (x, h, z), v in list(R.c.items()) + list(R.mach.items()) + [q for q in R.ghost.items() if q[1]]:
        if v[0] != "air": T[(x, z)] = max(T.get((x, z), 0), h) if body(x, z) else -1
    return T


def ft(a): return sf.rfft2(a, (NF, NF), workers=4)
class Floor:
    def __init__(s, f):
        m, s.names, keep = F[f]; pad = lambda a, v: np.pad(a, P, constant_values=v).astype(np.float32); c = pad(m["c"], 0); s.c = c; fr = pad(m["fr"], 0); b = pad(m["b"], 0); lo = pad(np.where(m["o3"] > 0, m["lo"], 99), 99); ro = pad(np.where(m["c"] > 0, m["ro"], 40), 40); s.b, s.lo, s.o3 = b, lo, pad(m["o3"], 0)
        kp = np.isin(b, list(keep)) & (b > 0); s.flat = {k: ft(v.astype(np.float32)) for k, v in dict(off=c == 0, st=c >= 5, bl=c == 4, pa=c == 2, ga=c == 3, kp=kp).items()}
        hs = range(1, 41); s.low = {h: ft(((c > 0) & (fr < h)).astype(np.float32)) for h in hs}; s.hang = {h: ft((lo < h).astype(np.float32)) for h in hs}; s.rock = {h: ft(np.maximum(0, h - ro).astype(np.float32)) for h in hs}


def test(T, FL):
    a = np.zeros((2 * P + 1, 2 * P + 1), np.float32); sk = a.copy(); by = {}
    for (x, z), h in T.items():
        if h < 0: sk[z + P, x + P] = 1; continue
        if h: by.setdefault(min(h, 40), []).append((x, z))
        a[z + P, x + P] = 1
    corr = lambda A, B: np.rint(sf.irfft2(sum_(A, B), (NF, NF), workers=4)[P * 0:N, 0:N])
    def sum_(A, B): return A * np.conj(B)
    fa = ft(a); r = {k: corr(v, fa) for k, v in FL.flat.items()}; fs = ft(sk); r.update({"s" + k: corr(FL.flat[k], fs) for k in ("off", "st", "bl", "kp")}); lo = 0; ha = 0; ro = 0
    for h, q in by.items():
        m = np.zeros_like(a)
        for x, z in q: m[z + P, x + P] = 1
        fm = ft(m); lo = lo + FL.low[h] * np.conj(fm); ha = ha + FL.hang[h] * np.conj(fm); ro = ro + FL.rock[h] * np.conj(fm)
    for k, v in (("low", lo), ("hang", ha), ("ro", ro)): r[k] = np.rint(sf.irfft2(v, (NF, NF), workers=4)[:N, :N])
    return r


FLS = {}
def one(fn):
    t0 = time.time(); R = load(fn); T = shape(R); n = sum(h >= 0 for h in T.values()); lo, hi = R.bounds(); W, D = hi[0] - lo[0] + 1, hi[2] - lo[2] + 1; out = {}
    for f in range(1, 6):
        if f not in FLS: FLS[f] = Floor(f)
        FL = FLS[f]; q = []; clear = rep = 0
        for t in range(4):
            Tt = {}
            for (x, z), h in T.items():
                for _ in range(t): x, z = -z, x
                Tt[(x, z)] = h
            r = test(Tt, FL); ok = (r["st"] == 0) & (r["kp"] == 0) & (r["off"] <= n * .06) & (r["low"] <= n * .012); hit = r["bl"] + r["hang"]
            cost = hit * 3 + r["pa"] + r["ga"] * .5 + r["off"] * 3 + r["low"] * 4 + r["ro"] * .06 + (r["soff"] + r["sst"] + r["skp"]) * 1.5 + r["sbl"] * 1.2; clear += int((ok & (hit == 0)).sum()); rep += int((ok & (hit > 0)).sum())
            for j in np.argsort(np.where(ok, cost, 1e9), axis=None)[:4000]:
                z, x = divmod(int(j), N)
                if not ok[z, x]: break
                q.append((float(cost[z, x]), x + X0, z + Z0, t, {k: int(v[z, x]) for k, v in r.items()}))
        q.sort(key=lambda a: a[0]); best = []
        for a in q:
            if len(best) >= 8: break
            if all(math.hypot(a[1] - b[1], a[2] - b[2]) > min(W, D) * .55 for b in best): best.append(a)
        out[f] = dict(clear=clear, rep=rep, best=best)
    json.dump(out, open(f"/tmp/gfit-{R.slug[:4]}.json", "w")); return f"{R.slug} {W}x{D} " + " | ".join(f"F{f} {o['clear']}/{o['rep']} {o['best'][0][1:4] if o['best'] else '-'}" for f, o in out.items()) + f" {time.time() - t0:.0f}s"


if __name__ == "__main__":
    for fn in sys.argv[1:]: print(one(fn), flush=True)
