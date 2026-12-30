"""Walk through the arboretum: floor 1, balcony, down to the glass floor, over the glass, up to the farm and the canopy walk. Fourth number = how far to look down (0 to 1)."""
import json, math, pickle, heapq
import numpy as np
from base import *
import arbor
Q = pickle.load(open("design.pkl", "rb")); H = Q["hall"]; K = pickle.load(open("walk.pkl", "rb")); st = K["stand"] & K["seen"]; Vz = np.load("design.npz")["V"]; pal = Q["pal"]
IN_ = np.zeros_like(st); IN_[45 - Y0:53 - Y0] = nd.binary_dilation(H["LOW"], iterations=2); IN_[53 - Y0:60 - Y0] = True; IN_[60 - Y0:] = arbor.INS[60 - Y0:]
st &= IN_; good = np.isin(Vz, [pal.index(k) for k in ("lime", "cyan", "light") if k in pal])


def leg(a, b):
    a, b = [(y - Y0, z - Z0, x - X0) for x, y, z in (a, b)]; D_ = {a: 0}; B = {}; h = [(0, a)]
    while h:
        d, q = heapq.heappop(h)
        if q == b: break
        if d > D_[q]: continue
        i, j, l = q
        for dj in (-1, 0, 1):
            for dl in (-1, 0, 1):
                if not (dj or dl): continue
                for di in (0, 1, -1):
                    r = (i + di, j + dj, l + dl)
                    if not st[r]: continue
                    if dj and dl and (di or not (st[i, j + dj, l] and st[i, j, l + dl])): continue
                    n = st[max(0, r[0] - 1):r[0] + 2, r[1] - 1:r[1] + 2, r[2] - 1:r[2] + 2].any(0).sum()
                    c = math.hypot(dj, dl) * (0.55 if good[r[0] - 1, r[1], r[2]] else 1.0) * (1 + 0.12 * (9 - n)) + 0.2 * abs(di)
                    if d + c < D_.get(r, 1e9): D_[r] = d + c; B[r] = q; heapq.heappush(h, (d + c, r))
    assert b in B, (a, b); R = [b]
    while R[-1] != a: R.append(B[R[-1]])
    return R[::-1]


def near(x, y, z):
    c = np.argwhere(st[y - Y0]); j, l = c[np.argmin(np.hypot(c[:, 0] - (z - Z0), c[:, 1] - (x - X0)))]; return int(l) + X0, y, int(j) + Z0


W7 = [near(*q) for q in ((240, 54, 262), (257, 54, 268), (262, 54, 277), (266, 54, 289), (272, 54, 290), (281, 54, 284), (282, 54, 270), (280, 54, 263), (283, 54, 258), (276, 46, 258), (274, 45, 260), (280, 45, 266), (281, 45, 282), (272, 45, 289), (272, 45, 276),
                              (272, 45, 263), (268, 46, 258), (261, 54, 258), (264, 54, 262), (268, 54, 254), (258, 62, 254), (254, 63, 264), (254, 63, 290), (268, 63, 292), (284, 63, 280), (284, 63, 262), (268, 63, 256), (258, 72, 254))]
CAN = arbor.INS & (YY == 72) & st; c = np.argwhere(CAN); ang = np.arctan2(c[:, 1] + Z0 - 271, c[:, 2] + X0 - 268.5); dm = nd.distance_transform_edt(np.pad(CAN[72 - Y0], 1))[1:-1, 1:-1]
for t in np.radians([-160, 180, 150, 120, 90, 60, 30, 0, -20, -45]):
    q = np.abs(np.arctan2(np.sin(ang - t), np.cos(ang - t))) < .06
    if not q.any(): print("no canopy at", round(math.degrees(t))); continue
    k = c[q]; k = k[np.argmax(dm[k[:, 1], k[:, 2]])]; W7.append((int(k[2]) + X0, 72, int(k[1]) + Z0))
R = []
for a, b in zip(W7, W7[1:]):
    try: r = leg(a, b)
    except AssertionError as e: print("no way", a, b); continue
    R += r[1:] if R else r
A = np.array(R, float); look = np.array([1.0 if y + Y0 == 45 and H["OP"][z, x] else 0.45 if y + Y0 == 45 else 0.0 for y, z, x in R]); look = nd.gaussian_filter1d(look, 3.0, mode="nearest")
A_ = nd.gaussian_filter1d(A, 1.8, axis=0, mode="nearest"); d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(A_, axis=0), axis=1))]); u = np.arange(0, d[-1], 2.0)
f = lambda v, t: float(np.interp(t, d, v)); out = [[round(f(A_[:, 2], t) + X0 + .5, 1), round(f(A_[:, 1], t) + Z0 + .5, 1), round(f(A_[:, 0], t) + Y0, 1), round(f(look, t), 2)] for t in u]
json.dump(out, open("tour7.json", "w")); print("arboretum", len(out) * 2, "blocks long, in the room", sum(p[2] < 46 for p in out), "over the glass", sum(p[3] > .8 for p in out))
