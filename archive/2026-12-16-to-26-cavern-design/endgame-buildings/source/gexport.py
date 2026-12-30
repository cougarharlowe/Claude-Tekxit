"""One data file per building for the page (blocks, shapes, colours, baked light, names, pipes, cameras) and its still pictures.
python3 gexport.py data|stills module:function ..."""
import copy, json, os, struct, subprocess, sys, time
import numpy as np
sys.path.insert(0, "/home/user/cavern/rooms")
from gcheck import *
import scene as SC; SC.HERE = "/home/user/cavern/grand"
import export as X
from export import rle, pack, LMAX, PCOL
from scene import Scene
HERE = "/home/user/cavern/grand"; OUT = HERE + "/web/"


def ground(R, m=6):
    """basalt deck round the building with the path running up to its forecourt"""
    lo, hi = R.bounds(); own = {(x, z) for (x, h, z) in R.c if h <= 1}; D = {}; dx = R.marks["doors"][0][0]
    for x in range(int(lo[0]) - m, int(hi[0]) + m + 1):
        for z in range(int(lo[2]) - m, int(hi[2]) + m + 1):
            if (x, z) in own: continue
            D[(x, 0, z)] = ("x_glass" if x == dx and z > 0 else "x_marble" if abs(x - dx) == 1 and z > 0 else "x_basalt", None)
    return D


def skirt(R, S, nx, nz):
    """1 where a column belongs to the forecourt, moat or gardens round the building: those may be trimmed when it is placed"""
    body = getattr(R, "body", lambda x, z: True); return rle(np.array([[0 if body(x + int(S.o[0]), z + int(S.o[2])) else 1 for x in range(nx)] for z in range(nz)], np.uint8))


def data(f, n=240):
    t0 = time.time(); R = load(f); hero = next(c for c in R.cams if c["n"] == "hero"); q = copy.copy(R); q.c = {**ground(R), **R.c}
    S = Scene(q, pipes=False, pad=1); g = S.g; ny, nz, nx = g.shape; flag = np.array([t[0] for t in S.types]); mt = np.array([t[1] for t in S.types]); em = np.array([sum(m[3:6]) > 0 for m in S.mats])
    P = np.zeros((ny + 2, nz + 2, nx + 2), np.uint16); P[1:-1, 1:-1, 1:-1] = g; hi_ = np.zeros(g.shape + (7,), bool); T = g.astype(int); fl = flag[T]; solid = g > 0
    hi_[..., 6] = solid & (fl == 3); full = solid & (fl != 3) & ~em[mt[T]]; isg = fl == 2
    for d, (dx, dh, dz) in enumerate(((-1, 0, 0), (1, 0, 0), (0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1))):      # same order and rule as in view.js
        W = P[1 + dh:ny + 1 + dh, 1 + dz:nz + 1 + dz, 1 + dx:nx + 1 + dx].astype(int); hi_[..., d] = full & ~((W > 0) & ((flag[W] == 1) | (isg & (W == T))))
    h, z, x, d = np.nonzero(hi_); F = np.stack([(h * nz + z) * nx + x, d], 1).astype("<i4")
    t = f"/tmp/ex{os.getpid()}"; S.save(t + ".bin"); open(t + ".f", "wb").write(struct.pack("<i", len(F)) + F.tobytes())
    r = subprocess.run([HERE + "/trace", t + ".bin", "bake", t + ".f", t + ".o", str(n), str(hero.get("env", .6)), str(hero.get("sun", .6))], capture_output=True, text=True); assert r.returncode == 0, r.stderr
    L = np.fromfile(t + ".o", "<f4").reshape(-1, 3); [os.remove(t + e) for e in (".bin", ".f", ".o")]
    B = np.rint(255 * np.clip(L / LMAX, 0, 1) ** (1 / 2.2)).astype(np.uint8); B = (B >> 1) << 1                    # even steps pack a third smaller and look the same
    mats = []
    for k, m in zip(S.keys, S.mats):
        e = m[3:6]; s = max(e); rgb = [round(255 * (v / s) ** (1 / 2.2)) for v in e] if s else list(K[k][2])
        mats.append([*rgb, round(m[6] * 100), round(m[7] * 100), round(m[8] * 100), m[9], round(s * 100)])
    names = [["", "", 0]] + [[K[k][4], K[k][0], K[k][1]] for k in S.tkey[1:]]; ctx = [i for i, k in enumerate(S.tkey) if k.startswith("x_")]
    hat = [[*map(int, p), K[k][4]] for p, (k, fc) in R.mach.items() if k.startswith("H|")]
    pipes = [[*PCOL[c][0], PCOL[c][1], [list(map(int, p)) for p in pts]] for c, pts in getattr(R, "runs", [])]
    lo, hi = R.bounds(); sv = R.marks.get("services") or [R.marks["service"]]
    d = dict(id=R.slug[:4], n=[int(nx), int(ny), int(nz)], o=[int(v) for v in S.o], g=rle(g), L=pack(B.tobytes()), types=[list(map(int, t)) for t in S.types],
             boxes=[[round(v * 16, 1) for v in b[:6]] + [int(b[6])] for b in S.boxes], mats=mats, names=names, ctx=ctx, ex=hero.get("ex", 1.2), hat=hat, pipes=pipes, pins=[[*map(float, p[:3]), p[3]] for p in R.marks.get("pins", [])],
             doors=[list(p) for p in R.marks["doors"]], service=[list(s) for s in sv], lo=[int(v) for v in lo], hi=[int(v) for v in hi], start=list(R.marks.get('start', (R.marks['doors'][0][0], int(hi[2]) - 2))), sk=skirt(R, S, nx, nz),
             cams={c["n"]: [*c["pos"], *c["at"], c.get("fov", 45)] for c in R.cams}, mach=[m["name"] for m in R.machines])
    s = "ROOM(" + json.dumps(d, separators=(",", ":")) + ");"; os.makedirs(OUT + "b", exist_ok=True); open(f"{OUT}b/{R.slug[:4]}.js", "w").write(s)
    return f"{R.slug} faces {len(F)} light mean {L.mean():.2f} max {L.max():.1f} >max {100 * (L.max(1) > LMAX).mean():.1f}% file {len(s) // 1024} KB {time.time() - t0:.0f} s"


def stills(f, spp=36, W=1200, H=760):
    from PIL import Image
    t0 = time.time(); R = load(f); i = R.slug[:4]; os.makedirs(OUT + "img", exist_ok=True); im = []
    for n in ("hero", "front", "in", "back"):
        c = next(q for q in R.cams if q["n"] == n); s = Scene(R, hide=c.get("hide"), pipes=False); p = f"/tmp/st-{i}-{n}.png"
        s.render(p, c["pos"], c["at"], (W, H), spp, c.get("fov", 45), c.get("ex", 1.2), c.get("env", .6), c.get("sun", .6), tag=R.slug + n); im.append(Image.open(p).convert("RGB"))
    im[0].save(f"{OUT}img/{i}-hero.webp", quality=82, method=5)
    w, h = 900, 570; q = Image.new("RGB", (w, h * 3)); [q.paste(a.resize((w, h), Image.LANCZOS), (0, h * k)) for k, a in enumerate(im[1:])]; q.save(f"{OUT}img/{i}-more.webp", quality=80, method=5)
    return f"{R.slug} pictures {time.time() - t0:.0f} s"


if __name__ == "__main__":
    for f in sys.argv[2:]: print((data if sys.argv[1] == "data" else stills)(f), flush=True)
