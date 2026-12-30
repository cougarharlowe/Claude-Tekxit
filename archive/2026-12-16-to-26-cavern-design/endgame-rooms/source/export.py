"""One data file per room for the page: blocks, shapes, colours, baked light, pins, pipes, hatches, cameras.
python3 export.py [names...]"""
import base64, copy, gzip, json, os, struct, subprocess, sys, time
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from kit import *
import scene as SC
from scene import Scene
from check import ALL, load
OUT = HERE + "/web/"; LMAX = 2.2
for a, b in (("x_basalt", "basalt"), ("x_marble", "marble"), ("x_glass", "g_white")):       # the deck round the room: only there to stand on
    K[a] = K[b]; SC.NOISE[a] = SC.NOISE.get(b, .09); SC.EDGE[a] = SC.EDGE.get(b, .07)


def varint(n):
    o = bytearray()
    while True:
        o.append(n & 127 | (128 if n > 127 else 0)); n >>= 7
        if not n: return o


def pack(b): return base64.b64encode(gzip.compress(bytes(b), 9)).decode()


def rle(a):
    a = a.ravel(); o = bytearray(); e = np.flatnonzero(np.diff(a)) + 1; s = np.concatenate(([0], e, [len(a)]))
    for i in range(len(s) - 1): o += varint(int(s[i + 1] - s[i])) + varint(int(a[s[i]]))
    return pack(o)


def deck(R, m=7):
    """basalt deck round the room with the path running up to its door"""
    lo, hi = R.bounds(); own = {(x, z) for (x, h, z) in R.c if h == 0} | {(x, z) for (x, h, z) in R.c}; D = {}
    dx, dz, _ = R.marks["doors"][0]
    for x in range(int(lo[0]) - m, int(hi[0]) + m + 1):
        for z in range(int(lo[2]) - m, int(hi[2]) + m + 1):
            if (x, z) in own: continue
            D[(x, 0, z)] = ("x_glass" if x == dx and z > dz else "x_marble" if abs(x - dx) == 1 and z > dz else "x_basalt", None)
    return D


def one(f, n=112):
    t0 = time.time(); R = load(f); hero = next(c for c in R.cams if c["n"] == "hero"); q = copy.copy(R); q.c = {**deck(R), **R.c}
    S = Scene(q, pipes=False, pad=1); g = S.g; ny, nz, nx = g.shape; flag = np.array([t[0] for t in S.types]); mt = np.array([t[1] for t in S.types]); em = np.array([sum(m[3:6]) > 0 for m in S.mats])
    P = np.zeros((ny + 2, nz + 2, nx + 2), np.uint16); P[1:-1, 1:-1, 1:-1] = g; faces = []
    for h, z, x in np.argwhere(g > 0):                                                    # same order and rule as in view.js
        t = int(g[h, z, x]); c = (h * nz + z) * nx + x
        if flag[t] == 3: faces.append((c, 6)); continue
        if em[mt[t]]: continue
        for d, (dx, dh, dz) in enumerate(((-1, 0, 0), (1, 0, 0), (0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1))):
            w = int(P[h + 1 + dh, z + 1 + dz, x + 1 + dx])
            if w and (flag[w] == 1 or (flag[t] == 2 and w == t)): continue
            faces.append((c, d))
    F = np.array(faces, "<i4"); t = f"/tmp/ex{os.getpid()}"; S.save(t + ".bin"); open(t + ".f", "wb").write(struct.pack("<i", len(F)) + F.tobytes())
    r = subprocess.run([HERE + "/trace", t + ".bin", "bake", t + ".f", t + ".o", str(n), str(hero.get("env", .6)), str(hero.get("sun", .6))], capture_output=True, text=True); assert r.returncode == 0, r.stderr
    L = np.fromfile(t + ".o", "<f4").reshape(-1, 3); [os.remove(t + e) for e in (".bin", ".f", ".o")]
    B = np.rint(255 * np.clip(L / LMAX, 0, 1) ** (1 / 2.2)).astype(np.uint8)
    mats = []
    for k, m in zip(S.keys, S.mats):
        e = m[3:6]; s = max(e); rgb = [round(255 * (v / s) ** (1 / 2.2)) for v in e] if s else list(K[k][2])
        mats.append([*rgb, round(m[6] * 100), round(m[7] * 100), round(m[8] * 100), m[9], round(s * 100)])
    names = [["", "", 0]] + [[K[k][4], K[k][0], K[k][1]] for k in S.tkey[1:]]; ctx = [i for i, k in enumerate(S.tkey) if k.startswith("x_")]
    hat = [[*map(int, p), K[k][4]] for p, (k, fc) in R.mach.items() if k.startswith("H|")]
    pipes = [[*PCOL[c][0], PCOL[c][1], [list(map(int, p)) for p in pts]] for c, pts in getattr(R, "runs", [])]
    lo, hi = R.bounds()
    d = dict(id=R.slug[:4], n=[int(nx), int(ny), int(nz)], o=[int(v) for v in S.o], g=rle(g), L=pack(B.tobytes()), types=[list(map(int, t)) for t in S.types],
             boxes=[[round(v * 16, 1) for v in b[:6]] + [int(b[6])] for b in S.boxes], mats=mats, names=names, ctx=ctx, ex=hero.get("ex", 1.2), hat=hat, pipes=pipes, pins=[list(p) for p in R.marks.get("pins", [])],
             doors=[list(p) for p in R.marks["doors"]], service=list(R.marks["service"]), lo=[int(v) for v in lo], hi=[int(v) for v in hi],
             cams={c["n"]: [*c["pos"], *c["at"], c.get("fov", 45)] for c in R.cams}, el=[[x, z, e] for (x, z), e in getattr(R, "elements", {}).items()], mach=[m["name"] for m in R.machines])
    s = "ROOM(" + json.dumps(d, separators=(",", ":")) + ");"; os.makedirs(OUT + "rooms", exist_ok=True); open(f"{OUT}rooms/{R.slug[:4]}.js", "w").write(s)
    return f"{R.slug} faces {len(F)} light mean {L.mean():.2f} max {L.max():.1f} >max {100 * (L.max(1) > LMAX).mean():.1f}% file {len(s) // 1024} KB {time.time() - t0:.0f} s"


if __name__ == "__main__":
    fs = [f for f in ALL if len(sys.argv) < 2 or any(n in f for n in sys.argv[1:])]
    for f in fs: print(one(f), flush=True)
