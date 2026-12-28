"""Voxel groups for the page, one per layer."""
import json, pickle, re, sys
import numpy as np
from base import *
from vox import pack
Q = pickle.load(open("design.pkl", "rb")); Z = np.load("design.npz"); V, P = Z["V"], Z["P"]
pal = Q["pal"]; info = Q["info"]; plans = Q["plans"]; meta = Q["meta"]
# small viewer palette: merge keys that look the same
vp = [[[0, 0, 0], 0]]; vmap = np.zeros(len(pal), np.uint8); seen = {}
for i, k in enumerate(pal[1:], 1):
    n, m, c, kd = info[k][:4]
    if kd == -1: continue
    t = (tuple(c), kd)
    if t not in seen: seen[t] = len(vp); vp.append([list(c), kd])
    vmap[i] = seen[t]
print("viewer colours", len(vp))


def layer_of(n):
    f = meta[n]["floor"]
    if n.startswith("floor-"): return int(n[6]), {"1": "plate", "2": "plate", "3": "garden", "4": "plots", "5": "rim"}[n[8]]
    if n.startswith("stairs-"): return int(n[7]), "stairs"
    if n == "floating-walkways": return 6, "walk"
    if n == "kept-v4-bio-spiral": return 3, "spiral"
    if n.startswith("kept-v4"): return 1, "domes"
    return (6 if f == 35 else f), "buildings"


if __name__ == "__main__":
    G = {}
    for i, n in enumerate(plans):
        if i: G.setdefault(layer_of(n), []).append(i)
    out = []; tot = 0
    for (f, l), ids in sorted(G.items()):
        m = np.isin(P, ids) & (vmap[V] > 0); y, z, x = np.nonzero(m)
        g = pack(np.stack([x + X0, y + Y0, z + Z0, vmap[V[m]]], 1), vp)
        if g is None: continue
        s = len(g["d"]); tot += s; out.append(dict(f=f, l=l, g=g)); print(f, l, len(x), s)
    json.dump(dict(pal=vp, groups=out), open("world.json", "w"), separators=(",", ":")); print("total", tot)
