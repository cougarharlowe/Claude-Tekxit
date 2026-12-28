"""Map data for the placing tool: per floor what stands where, building names, free height and rock. Buildings of the same floor do not count as a ceiling,
because a room could take their place. python3 mapdata.py -> web/map/f1.js ... and floor pictures as webp"""
import os, sys, pickle, json, gzip, base64
sys.path.insert(0, "/home/user/cavern/v7"); HERE = "/home/user/cavern/rooms"; os.chdir("/home/user/cavern/v7")
import numpy as np
from base import *
from PIL import Image
D = np.load("design.npz"); Q = pickle.load(open("design.pkl", "rb")); V, P = D["V"], D["P"]; plans, meta, pal = Q["plans"], Q["meta"], Q["pal"]; air = pal.index("air") if "air" in pal else -1
os.chdir(HERE); sys.path.insert(0, HERE)
pl = json.load(open("/tmp/places.json")); R = {1: 42, 2: 74, 3: 106, 4: 146, 5: 190}


def varint(n):
    o = bytearray()
    while True:
        o.append(n & 127 | (128 if n > 127 else 0)); n >>= 7
        if not n: return o


def rle(a):
    a = a.ravel(); o = bytearray(); e = np.flatnonzero(np.diff(a.astype(int))) + 1; s = np.concatenate(([0], e, [len(a)]))
    for i in range(len(s) - 1): o += varint(int(s[i + 1] - s[i])) + varint(int(a[s[i]]))
    return base64.b64encode(gzip.compress(bytes(o), 9)).decode()


solid = (V != 0) & (V != air)
def floor(f):
    y = FL[f][0]; i = y - Y0; I = Q["INFO"][f]; own = f"floor-{f}-"
    mine = np.array([p == own + "4-plot-buildings" or (meta.get(p, {}).get("floor") == f and meta[p]["kind"] in ("library", "own")) for p in plans])
    soft = np.array([p.startswith(own) for p in plans]) | mine                             # this floor's own things: a room may take their place
    stair = np.array([p.startswith("stairs-") for p in plans]); hang = np.array([meta.get(p, {}).get("floor") == 35 and meta[p]["kind"] == "library" for p in plans])   # big buildings hanging from the sky walk
    c = np.zeros((N, N), np.uint8); c[I["C"]] = 1; c[I["plot"]] = 1; c[I["garden"]] = 3; c[I["path"]] = 2
    deck = solid[i] | solid[i - 1]; c[(c > 0) & ~deck & ~I["C"]] = 0;
    kind_ = np.array([(2 if "-2-paths" in p or "-5-rim" in p else 3 if p[8:10] in ("3-", "6-", "7-") else 1) if p.startswith(own) else 1 for p in plans], np.uint8)
    lost = (c == 0) & solid[i] & (RR <= FL[f][1] + .5); c[lost] = kind_[P[i]][lost]           # deck cells the floor masks leave out: path edges, lamps, rims
    names = [""]; b = np.zeros((N, N), np.uint8); keepn = []
    for q in Q["placed"]:
        if q["level"] != f: continue
        m = q["mask"].astype(bool); names.append(q["name"]); b[m] = len(names) - 1; c[m & ((c > 0) | solid[i])] = 4
    hb = (np.array([p == own + "4-plot-buildings" for p in plans])[P[i - 1:i + 9]] & solid[i - 1:i + 9]).any(0); lab, n = nd.label(nd.binary_closing(np.pad(hb, 4), iterations=3)[4:-4, 4:-4] | hb, np.ones((3, 3)))
    ow = [q for q in pl[str(f)] if q["k"] == "own"]
    for k in range(1, n + 1):
        m = lab == k; zz, xx = np.nonzero(m); cx, cz = xx.mean() + X0, zz.mean() + Z0; q = min(ow, key=lambda q: np.hypot(q["x"] - cx, q["z"] - cz)) if ow else None; dd = np.hypot(q["x"] - cx, q["z"] - cz) if q else 99
        nm = q["n"] if dd < 14 else "Small building"
        if m.sum() < 6: continue
        if nm not in names: names.append(nm)
        nd.binary_fill_holes(m, output=m); b[m & (b == 0)] = names.index(nm); c[m & (c != 5)] = 4
        print("   ", f, nm, int(m.sum()), "at", round(cx), round(cz), "name distance", round(dd, 1))
    for key, nm in (("arboretum", "Arboretum"), ("kept-v4-bio-spiral", "Round stair to the bio domes"), ("kept-v4-bio-circles", "Bio domes"), ("kept-v4-bio-1", "Bio domes"), ("kept-v4-bio-2", "Bio domes"), ("kept-v4-bio-6", "Stepped greenhouse")):
        sel = np.array([p.startswith(key) for p in plans]); m = (sel[P[i - 1:i + 9]] & solid[i - 1:i + 9]).any(0)
        if not m.any(): continue
        if nm not in names: names.append(nm)
        if names.index(nm) not in keepn: keepn.append(names.index(nm))
        nd.binary_fill_holes(m, output=m); b[m] = names.index(nm); c[m] = 4
    s = (stair[P[i:i + 9]] & solid[i:i + 9]).any(0); c[s] = 5; b[s] = 0
    o = (other | te)[i + 1:i + 5].any(0); c[o & (c > 0)] = 6
    plant = np.array([p == "floating-hanging-gardens" for p in plans]); hard = (solid & ~soft[P] & ~hang[P] & ~plant[P]) | other | te; over = solid & hang[P]; free = np.full((N, N), 40, np.uint8); rock = free.copy(); low = free.copy(); o35 = np.zeros((N, N), np.uint8)
    for h in range(min(39, NY - i - 1), 0, -1): free[hard[i + h]] = h - 1; rock[nat[i + h] & (V[i + h] == 0)] = h - 1; low[over[i + h]] = h - 1
    if f in (4, 5):
        for q in Q["placed"]:
            m = q["mask"].astype(bool) & (low < 40)
            if q["level"] == 35 and m.any(): names.append(q["name"]); o35[m] = len(names) - 1
    low[o35 == 0] = 40
    return c, b, free, rock, names, keepn, low, o35


os.makedirs("web/map", exist_ok=True); tot = 0
for f in range(1, 6):
    c, b, fr, ro, names, keepn, lo, o3 = floor(f); r = R[f]; x0, z0 = CX - r, CZ - r; s = (slice(max(0, z0 - Z0), z0 - Z0 + 2 * r + 1), slice(max(0, x0 - X0), x0 - X0 + 2 * r + 1)); g = c[s]
    print(f, "window", s, {k: int((g == k).sum()) for k in range(7)}, names, "keep", keepn, "free median", np.median(fr[s][g > 0]))
    fr = np.where(c > 0, fr, 0); ro = np.where(c > 0, ro, 0); lo = np.where((c > 0) & (o3 > 0), lo, 0); o3 = np.where(c > 0, o3, 0)
    d = dict(f=f, y=FL[f][0], x0=s[1].start + X0, z0=s[0].start + Z0, w=g.shape[1], h=g.shape[0], c=rle(g), b=rle(b[s]), free=rle(fr[s]), rock=rle(ro[s]), low=rle(lo[s]), over=rle(o3[s]), names=names, keep=keepn)
    t = "FLOOR(" + json.dumps(d, separators=(",", ":")) + ");"; open(f"web/map/f{f}.js", "w").write(t); tot += len(t)
    im = Image.open(f"/home/user/cavern/page_v7/img/map-{f}.png").convert("RGB"); im.save(f"web/map/f{f}.webp", quality=80, method=6); print("   file", len(t) // 1024, "KB, picture", im.size, os.path.getsize(f"web/map/f{f}.webp") // 1024, "KB, px per block", im.size[0] / (2 * r + 1))
    np.savez_compressed(f"/tmp/map{f}.npz", c=c, b=b, fr=fr, ro=ro, lo=lo, o3=o3)
print("all", tot // 1024, "KB")
