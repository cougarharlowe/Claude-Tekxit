import sys, json
from base import *
import arbor
from vox import pack
Q = pickle.load(open("design.pkl", "rb")) if False else None
from export import *
R = '/home/user/cavern/ref/'
def grp(sel, cut=None):
    ids = [i for i, n in enumerate(plans) if i and sel(n)]; m = np.isin(P, ids) & (vmap[V] > 0)
    if cut is not None: m &= cut
    y, z, x = np.nonzero(m); return pack(np.stack([x + X0, y + Y0, z + Z0, vmap[V[m]]], 1), vp)
def now(cut=None):
    m = np.zeros_like(nat); m[59 - Y0:78 - Y0] = True; m &= arbor.inner & (V == 0) & solid_now
    m[53 - Y0] = (RR <= 37.4) & (SH > 13.5) & (V[53 - Y0] == 0) & (other | te)[53 - Y0]
    if cut is not None: m &= cut
    y, z, x = np.nonzero(m); vp2 = []; c = []
    for a, b, d in zip(y, z, x):
        n = str(W.name[W.ID[a + Y0, b + Z0, d + X0]])
        t = (86, 122, 70) if "leaves" in n or "sapling" in n else (112, 88, 66) if "log" in n or "wood" in n or n.endswith("dirt") else (176, 186, 190) if "glass" in n else (92, 88, 86) if nat[a, b, d] else (176, 172, 166)
        t = [list(t), 0]
        if t not in vp: vp.append(t)
        c.append(vp.index(t))
    return pack(np.stack([x + X0, y + Y0, z + Z0, np.array(c)], 1), vp)
cut = np.broadcast_to(XX <= 269, V.shape)
arb = lambda n: n.startswith("arboretum"); dom = lambda n: n.startswith("kept"); f1 = lambda n: n.startswith("floor-1") or n == "building-28-meridian" or n == "stairs-2-to-1"
gs = [grp(arb), grp(dom), grp(f1), now(), grp(arb, cut), grp(dom, cut), now(cut), grp(lambda n: n.startswith("floor-2"))]
c = [262, 60, 266]
sh = {'a': [dict(size=[1500, 900], show=[0, 1, 2, 3], pos=[150, 130, 390], at=[250, 58, 268], fov=30, lc=[250, 58, 268], lr=70, out=R + 'a1.png'), dict(size=[1800, 960], show=[4, 5, 2, 6], pos=[395, 86, 300], at=[262, 58, 267], fov=20, lc=c, lr=60, ld=[.8, 1, .3], out=R + 'a2.png'), dict(size=[1200, 1200], show=[2, 3], pos=[221, 190, 330], at=[221, 53, 273], fov=36, lc=[221, 53, 271], lr=50, out=R + 'a3.png')],
      'b': [dict(size=[1500, 900], show=[0, 1, 2, 3, 7], pos=[246, 55.7, 268.5], at=[268, 54.5, 269], fov=70, lc=c, lr=60, out=R + 'b1.png'), dict(size=[1500, 900], show=[0, 1, 2, 3, 7], pos=[281.5, 55.7, 285], at=[262, 51.5, 262], fov=70, lc=c, lr=60, out=R + 'b2.png'), dict(size=[1500, 900], show=[0, 1, 2, 3], pos=[252.5, 73.7, 281], at=[262, 69.5, 256], fov=72, lc=c, lr=60, out=R + 'b3.png'), dict(size=[1500, 900], show=[0, 1, 2, 3], pos=[276, 64.7, 258], at=[255, 68, 252], fov=74, lc=c, lr=60, out=R + 'b4.png')]}.get(sys.argv[1])
if sys.argv[1] == "c":
    T7 = json.load(open("tours.json"))["7"]; sh = []
    for k in range(4, len(T7) - 8, len(T7) // 12):
        p, q = T7[k], T7[k + 6]; sh.append(dict(size=[1500, 900], show=[0, 1, 2, 3, 7], pos=[p[0], p[2] + 1.65, p[1]], at=[q[0], q[2] + 1.4, q[1]], fov=66, lc=c, lr=60, out=R + f"t7-{k}.png"))
json.dump(dict(pal=vp, groups=gs, bg=0x18222a, shots=sh, floor=[2, 7]), open(f'/tmp/a{sys.argv[1]}.json', 'w'))
import subprocess
r = subprocess.run(['node', 'shot.mjs', f'/tmp/a{sys.argv[1]}.json'], capture_output=True, text=True); print([l for l in (r.stdout + r.stderr).split('\n') if 'GL Driver' not in l and l][:6])
