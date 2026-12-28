import json, pickle, math
import numpy as np
from scipy import ndimage as nd
from skimage.graph import route_through_array
from base import *
Q = pickle.load(open("design.pkl", "rb")); I = Q["INFO"]; out = {}
def tour(C, prefer, pts, close=True):
    cost = np.where(C, np.where(prefer, 0.7, 1.0), 9000.0); w = np.argwhere(C); lab, n = nd.label(C, np.ones((3, 3)))
    main = lab == np.bincount(lab.ravel())[1:].argmax() + 1; w = np.argwhere(main)
    P = [tuple(w[np.argmin(np.hypot(w[:, 0] - a, w[:, 1] - b))]) for a, b in pts]; R = []
    for a, b in zip(P, P[1:] + (P[:1] if close else [])):
        if a == b: continue
        r, c = route_through_array(cost, a, b, fully_connected=True, geometric=True)
        if c > 9000: continue
        R += r[1:] if R else r
    # drop little out-and-back spurs
    k = 0; R2 = []
    pos = {}
    for q in R:
        if len(R2) > 2 and q in R2[-14:]:
            R2 = R2[:len(R2) - 14 + R2[-14:].index(q)] if len(R2) >= 14 else R2[:R2.index(q)]
        R2.append(q)
    A_ = np.array(R2, float); A_ = nd.gaussian_filter1d(A_, 2.2, axis=0, mode="wrap" if close else "nearest")
    d = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(A_, axis=0).T))]); u = np.arange(0, d[-1], 2.0)
    return [[round(float(np.interp(t, d, A_[:, 1])) + X0 + .5, 1), round(float(np.interp(t, d, A_[:, 0])) + Z0 + .5, 1)] for t in u]
for f in FL:
    J = I[f]; w = J["wps"]; first = {1: 0, 2: 14, 3: 18, 4: 22, 5: 30}[f]
    if f == 1: pts = [(SZ - 16 - Z0, SX - X0), (SZ - Z0, SX + 16 - X0), (SZ - Z0, SX + 30 - X0), (SZ - 16 - Z0, SX - X0), (SZ - Z0, SX - 16 - X0)]
    else: pts = [(SZ - 18 - Z0, SX - X0)] + w[:first] 
    if f == 1: pts = [(int(SZ - 16 * math.cos(a) - Z0), int(SX + 16 * math.sin(a) - X0)) for a in np.linspace(-2.4, 1.9, 8)] + [(SZ - Z0, SX + 24 - X0)]
    out[f] = tour(J["C"], J["W"], pts, close=f > 1); print(f, len(out[f]) * 2, "blocks long")
S = I["sky"]["C"]; lab, n = nd.label(S, np.ones((3, 3))); sz = np.bincount(lab.ravel()); sz[0] = 0; m = lab == sz.argmax(); w = np.argwhere(m)
th = np.arctan2(w[:, 1] + X0 - CX, w[:, 0] + Z0 - CZ); o = np.argsort(th); gaps = np.diff(np.concatenate([th[o], [th[o][0] + 2 * math.pi]])); g = int(gaps.argmax()); o = np.roll(o, -(g + 1))
pts = [tuple(w[o[int(t * (len(o) - 1))]]) for t in np.linspace(0, 1, 9)]
out[6] = tour(m, m, pts, close=False); print("sky", len(out[6]) * 2)
# through the arboretum in 3D: in from floor 1, round the gallery, up the stair, round the farm, up to the canopy walk
import heapq
K = pickle.load(open("walk.pkl", "rb")); st = K["stand"] & K["seen"]; Vz = np.load("design.npz")["V"]; pal = Q["pal"]
import arbor
st = st & (arbor.INS | (YY < 60)); st[60 - Y0:] &= arbor.INS[60 - Y0:]
CAN = arbor.INS & (YY == 72) & st
good = np.isin(Vz, [pal.index(k) for k in ("lime", "cyan", "light") if k in pal])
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
W7 = [near(*q) for q in ((237, 54, 262), (252, 54, 268), (256, 54, 284), (268, 54, 288), (281, 54, 284), (284, 54, 271), (268, 54, 258), (258, 62, 254), (254, 63, 264), (254, 63, 290), (268, 63, 292), (284, 63, 280), (284, 63, 262), (268, 63, 256), (258, 72, 254))]
c = np.argwhere(CAN); lab, n = nd.label(CAN[72 - Y0], np.ones((3, 3))); print("canopy pieces", np.bincount(lab.ravel())[1:])
ang = np.arctan2(c[:, 1] + Z0 - 271, c[:, 2] + X0 - 268.5)
dm = nd.distance_transform_edt(np.pad(CAN[72 - Y0], 1))[1:-1, 1:-1]
for t in np.radians([-160, 180, 150, 120, 90, 60, 30, 0, -20, -45]):
    q = np.abs(np.arctan2(np.sin(ang - t), np.cos(ang - t))) < .06
    if not q.any(): print("no canopy at", round(math.degrees(t))); continue
    k = c[q]; k = k[np.argmax(dm[k[:, 1], k[:, 2]])]; W7.append((int(k[2]) + X0, 72, int(k[1]) + Z0))
print(W7); R = []
for a, b in zip(W7, W7[1:]):
    try: r = leg(a, b)
    except AssertionError as e: print("no way", a, b); continue
    R += r[1:] if R else r
A_ = nd.gaussian_filter1d(np.array(R, float), 1.8, axis=0, mode="nearest"); d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(A_, axis=0), axis=1))]); u = np.arange(0, d[-1], 2.0)
out[7] = [[round(float(np.interp(t, d, A_[:, 2])) + X0 + .5, 1), round(float(np.interp(t, d, A_[:, 1])) + Z0 + .5, 1), round(float(np.interp(t, d, A_[:, 0])) + Y0, 1)] for t in u]; print("arboretum", len(out[7]) * 2, "blocks long")
json.dump(out, open("tours.json", "w"))
