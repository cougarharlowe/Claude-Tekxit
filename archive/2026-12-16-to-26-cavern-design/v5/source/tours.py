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
json.dump(out, open("tours.json", "w"))
