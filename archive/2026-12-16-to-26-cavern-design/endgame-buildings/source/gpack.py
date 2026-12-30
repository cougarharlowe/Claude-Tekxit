"""How many of the big buildings can stand on floor 5 of version 7 at the same time? Random greedy packing over every spot that passes the fit test, 3 blocks apart. What hangs over floor 5 from the floors above (Event Horizon, Nautilus, Aurora and so on) stays."""
import sys, json, time, math, random
import numpy as np
from scipy import fft as sf, ndimage as nd
from multiprocessing import Pool
import gfits as g
from gtexts import T as WORDS
ALL = list(WORDS)
N, P, NF = g.N, g.P, g.NF


def spots(fn):
    R = g.load(fn); T = g.shape(R); n = sum(h >= 0 for h in T.values()); FL = g.Floor(5); out = []
    for t in range(4):
        Tt = {}
        for (x, z), h in T.items():
            for _ in range(t): x, z = -z, x
            Tt[(x, z)] = h
        r = g.test(Tt, FL); ok = (r["st"] == 0) & (r["kp"] == 0) & (r["off"] <= n * .06) & (r["low"] <= n * .012) & (r["hang"] <= 25); a = np.zeros((2 * P + 1, 2 * P + 1), bool)
        for (x, z), h in Tt.items():
            if h >= 0: a[z + P, x + P] = 1
        out.append((ok, a, nd.binary_dilation(a, iterations=3)))
    return R.slug[:4], R.slug[5:], out


def run(seed):
    rnd = random.Random(seed); t0 = time.time(); best = (0, None); it = 0
    while time.time() - t0 < BUDGET:
        it += 1; occ = np.zeros((N + 2 * P, N + 2 * P), np.float32); order = list(range(len(S))); rnd.shuffle(order)
        if rnd.random() < .7: order.sort(key=lambda i: math.log(1 + COUNT[i]) + rnd.random() * 4)
        got = []
        for i in order:
            c = None; fo = sf.rfft2(occ, (NF, NF)) if got else None
            for t in range(4):
                ok, a, _ = S[i][2][t]; m = ok
                if got: m = ok & (np.rint(sf.irfft2(fo * CF[i][t], (NF, NF))[:N, :N]) == 0)
                if not m.any(): continue
                q = np.argwhere(m); w = EDGE[q[:, 0], q[:, 1]] + (NEAR(occ, q) if got else 0) + np.random.default_rng(rnd.randrange(1 << 30)).random(len(q)) * 8; j = int(w.argmin())
                if c is None or w[j] < c[0]: c = (float(w[j]), t, int(q[j][0]), int(q[j][1]))
            if c is None: continue
            _, t, z, x = c; a = S[i][2][t][2]; occ[z:z + 2 * P + 1, x:x + 2 * P + 1] = np.maximum(occ[z:z + 2 * P + 1, x:x + 2 * P + 1], a); got.append((S[i][0], S[i][1], x + g.X0, z + g.Z0, t))
        if len(got) > best[0]: best = (len(got), got)
    return best, it


yy, xx = np.mgrid[0:N, 0:N]; EDGE = -np.hypot(xx + g.X0 - 221, yy + g.Z0 - 271) * .25  # start from the rim
def NEAR(occ, q):  # rather close to what stands already
    d = nd.distance_transform_edt(occ[::4, ::4] == 0) * 4; return d[(q[:, 0] + P) // 4, (q[:, 1] + P) // 4] * .35


if __name__ == "__main__":
    BUDGET = float(sys.argv[1]) if len(sys.argv) > 1 else 60; t0 = time.time(); ALL = [f for f in ALL if not any(q in f for q in sys.argv[2:])]  # names to leave out: they stand on another floor
    with Pool(4) as p: S = p.map(spots, ALL)
    COUNT = [sum(int(o[0].sum()) for o in s[2]) for s in S]; print([(s[0], c) for s, c in zip(S, COUNT)], f"{time.time() - t0:.0f}s", flush=True)
    CF = [[np.conj(sf.rfft2(o[1].astype(np.float32), (NF, NF))) for o in s[2]] for s in S]
    with Pool(4) as p: r = p.map(run, range(4))
    b = max((x[0] for x in r), key=lambda v: v[0]); print([x[0][0] for x in r], sum(x[1] for x in r), "tries"); print(b[0]); [print("  ", q) for q in b[1]]; json.dump(b, open("/tmp/gpack%s.json" % "".join("-" + q for q in sys.argv[2:]), "w")); print("missing", [s_[1] for s_ in S if s_[0] not in [q[0] for q in b[1]]])
