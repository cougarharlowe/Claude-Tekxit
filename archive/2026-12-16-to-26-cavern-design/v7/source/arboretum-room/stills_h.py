"""Pictures of the new bottom room. python3 stills_h.py <set>"""
import sys, json, subprocess
import numpy as np
from base import *
import arbor
from vox import pack
import export
from export import *
export.layer_of.__globals__  # noqa
R = '/home/user/cavern/ref/'
def grp(sel, cut=None):
    ids = [i for i, n in enumerate(plans) if i and sel(n)]; m = np.isin(P, ids) & (vmap[V] > 0)
    if cut is not None: m &= cut
    y, z, x = np.nonzero(m); return pack(np.stack([x + X0, y + Y0, z + Z0, vmap[V[m]]], 1), vp) if m.any() else None
def now(cut=None):
    m = np.zeros_like(nat); m[55 - Y0:78 - Y0] = True; m &= arbor.inner & (V == 0) & solid_now
    if cut is not None: m &= cut
    y, z, x = np.nonzero(m); c = []
    for a, b, d in zip(y, z, x):
        n = str(W.name[W.ID[a + Y0, b + Z0, d + X0]])
        t = (86, 122, 70) if "leaves" in n or "sapling" in n else (112, 88, 66) if "log" in n or "wood" in n or n.endswith("dirt") else (176, 186, 190) if "glass" in n else (92, 88, 86) if nat[a, b, d] else (176, 172, 166)
        t = [list(t), 0]
        if t not in vp: vp.append(t)
        c.append(vp.index(t))
    return pack(np.stack([x + X0, y + Y0, z + Z0, np.array(c)], 1), vp)
box = lambda x0, x1, z0, z1: np.broadcast_to((XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1), V.shape)
arb = lambda n: n.startswith("arboretum"); f = lambda *k: (lambda n: n.startswith(k))
cutE = np.broadcast_to(XX <= 272, V.shape); cutN = np.broadcast_to(ZZ >= 270, V.shape); near = box(225, 315, 225, 335)
G = dict(arb=grp(arb), arbW=grp(arb, cutE), f1=grp(f("floor-1", "building-28"), near), f1W=grp(f("floor-1", "building-28"), cutE & near), f2=grp(f("floor-2", "stairs-2", "stairs-3"), near), f2W=grp(f("floor-2", "stairs-2"), cutE & near),
         f3=grp(f("floor-3"), near), f3W=grp(f("floor-3"), cutE & near), lab=grp(f("building-21"), near), labW=grp(f("building-21"), cutE & near), now=now(), nowW=now(cutE), dom=grp(f("kept"), near), domW=grp(f("kept"), cutE & near),
         low=grp(f("arboretum-5", "arboretum-6", "arboretum-7", "arboretum-3")), floor5=grp(f("arboretum-5", "arboretum-7")))
names = list(G); g = lambda *k: [names.index(q) for q in k]
c = [272, 50, 275]
A_ = {
 "a": [dict(size=[1500, 950], show=g("arbW", "f1W", "f2W", "f3W", "labW", "nowW", "domW"), pos=[395, 80, 300], at=[268, 56, 272], fov=21, lc=[262, 55, 270], lr=60, ld=[.8, 1, .3], out=R + "h-cut.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "now"), pos=[330, 74, 350], at=[272, 54, 272], fov=34, lc=c, lr=60, out=R + "h-out-se.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "now", "dom"), pos=[272, 47, 330], at=[271, 51, 290], fov=60, lc=c, lr=60, out=R + "h-south.png")],
 "b": [dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 46.7, 292.5], at=[272.5, 48.6, 262], fov=78, lc=c, lr=60, out=R + "h-in-s.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[283.6, 55.8, 287.2], at=[269, 46.5, 268], fov=74, lc=c, lr=60, out=R + "h-in-balcony.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 46.7, 258.0], at=[272.5, 47.6, 285], fov=80, lc=c, lr=60, out=R + "h-in-n.png")],
 "d": [dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 37.6, 307], at=[272.5, 44.5, 274], fov=74, lc=[270, 40, 280], lr=60, out=R + "h-up-lab.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[259.5, 37.6, 256.5], at=[272, 45, 272], fov=72, lc=[270, 40, 270], lr=60, out=R + "h-up-garden.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 46.7, 283.5], at=[272.5, 37, 270], fov=74, lc=[270, 40, 270], lr=60, out=R + "h-down2.png")],
 "p": [dict(size=[1800, 1134], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 46.9, 293.2], at=[272.5, 48.2, 262], fov=76, lc=c, lr=60, out=R + "p-room.png"),
       dict(size=[1800, 1134], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[262.6, 48.6, 288.6], at=[273, 39.5, 270], fov=70, lc=c, lr=60, out=R + "p-down.png"),
       dict(size=[1800, 1134], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[262.6, 57.0, 262.4], at=[275.5, 44, 280.5], fov=74, lc=c, lr=60, out=R + "p-balcony.png"),
       dict(size=[1800, 1134], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[259.5, 37.6, 256.5], at=[272, 45.4, 271], fov=74, lc=[270, 40, 270], lr=60, out=R + "p-up.png"),
       dict(size=[1800, 1134], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[272.5, 47.0, 281.5], at=[272.5, 36.6, 270.5], fov=78, lc=c, lr=60, out=R + "p-down2.png")],
 "c": [dict(size=[1200, 1300], show=g("floor5", "f2"), pos=[272, 140, 275.1], at=[272, 44, 275], fov=30, lc=c, lr=60, out=R + "h-top.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[246, 55.7, 268.5], at=[268, 53.4, 269], fov=70, lc=c, lr=60, out=R + "h-f1.png"),
       dict(size=[1500, 950], show=g("arb", "f1", "f2", "f3", "lab", "now"), pos=[268, 50.5, 285], at=[273, 36, 268], fov=70, lc=[270, 40, 270], lr=60, out=R + "h-down.png")]}
if __name__ == "__main__":
    for s in sys.argv[1]:
        json.dump(dict(pal=vp, groups=[G[k] for k in names], bg=0x18222a, shots=A_[s], floor=g("f1", "f2", "f3"), **(dict(ground=0xb8b0a6, stage=dict(hemi=.86, sun=.34)) if s in "pbd" else {})), open(f"/tmp/h{s}.json", "w"))
        r = subprocess.run(["node", "shot.mjs", f"/tmp/h{s}.json"], capture_output=True, text=True); print([l for l in (r.stdout + r.stderr).split("\n") if "GL Driver" not in l and l][:6])
