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
    if n.startswith("floor-"): return int(n[6]), {"0": "dig", "1": "plate", "2": "plate", "3": "garden", "4": "plots", "5": "rim", "6": "trees", "7": "decor"}[n[8]]
    if n.startswith("stairs-"): return int(n[7]), "stairs"
    if n == "floating-walkways": return 6, "walk"
    if n == "floating-hanging-gardens": return 6, "decor"
    if n.startswith("arboretum"): return 7, {"0": "dig", "1": "shell", "2": "upper", "3": "under", "4": "details", "5": "glassfloor", "6": "walls", "7": "room"}[n[10]]
    if n == "kept-v4-bio-spiral": return 3, "spiral"
    if n.startswith("kept-v4"): return 7, "domes"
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
    # what stands there already, so the farm can be seen inside the new glass
    import arbor
    def colr(q):
        n = str(q)
        if "leaves" in n or "sapling" in n: return (86, 122, 70)
        if "log" in n or "rubwood" in n or n.endswith(":dirt"): return (112, 88, 66)
        if "glass" in n: return (170, 190, 196)
        if "marble" in n or "stonebrick" in n: return (196, 192, 186)
        return (150, 146, 140)
    m = np.zeros_like(nat); m[62 - Y0:78 - Y0] = True
    # (placed blocks one step outside the glass count too: his hallway's outer wall closes the south side there)
    m &= ((arbor.inner & (other | te | (nat & (arbor.farm_box | arbor.hall)[None] & (YY <= 64)))) | (nd.binary_dilation(arbor.inner, np.ones((1, 3, 3), bool)) & other)) & (V == 0) & solid_now; y, z, x = np.nonzero(m); c = []
    for a, b, d in zip(y, z, x):
        t = (colr(W.name[W.ID[a + Y0, b + Z0, d + X0]]), 0)
        if t not in seen: seen[t] = len(vp); vp.append([list(t[0]), 0])
        c.append(seen[t])
    g = pack(np.stack([x + X0, y + Y0, z + Z0, np.array(c)], 1), vp); out.append(dict(f=7, l="now", g=g)); print("now", len(x))
    y1 = 53 - Y0; m1 = (RR <= 37.4) & (np.hypot(XX - SX, ZZ - SZ) > 13.5) & (V[y1] == 0) & (other | te)[y1]; z, x = np.nonzero(m1)   # his cable in floor 1's plate
    t = [[150, 146, 140], 0]
    if t not in vp: vp.append(t)
    out.append(dict(f=1, l="now", g=pack(np.stack([x + X0, np.full(len(x), 53), z + Z0, np.full(len(x), vp.index(t))], 1), vp)))
    json.dump(dict(pal=vp, groups=out), open("world.json", "w"), separators=(",", ":")); print("total", tot)
