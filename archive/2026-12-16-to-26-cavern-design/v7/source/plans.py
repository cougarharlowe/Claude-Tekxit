"""Write every layer as a Project Bench .pbs plan (same format as the library) and check each file by reading it back."""
import csv, gzip, json, os, pickle, random, shutil, struct, sys, time
import numpy as np
from base import *
import pbs, assets as A
import place as PL
Q = pickle.load(open("design.pkl", "rb")); Z = np.load("design.npz"); V, P, FF = Z["V"], Z["P"], Z["F"]
import paint; PAINTED = paint.split()[5]                  # cells built from cobble painted as polished basalt
import marble as M; MDENT = M.split()[1]                 # path linings in marble dent, every other white block in marble panel
PCODE, DCODE = 1 << 20, 1 << 21
pal, info, plans, meta = Q["pal"], Q["info"], Q["plans"], Q["meta"]
STAIR = {0: 0, 3: 0, 4: 1, 2: 2, 1: 3}; LADDER = {0: 3, 1: 2, 2: 3, 4: 4, 3: 5}


def s_(t): b = t.encode(); return struct.pack(">H", len(b)) + b
def tag(t, n, b): return bytes([t]) + s_(n) + b


def write(fn, name, idx, pal_, origin):
    H, Zs, Xs = idx.shape; x, y, z = origin
    o = ((x & 0x3FFFFFF) << 38) | ((y & 0xFFF) << 26) | (z & 0x3FFFFFF); o -= (1 << 64) if o >= 1 << 63 else 0
    b = bytearray(b"\x0a\x00\x00")
    b += tag(3, "Version", struct.pack(">i", 1)) + tag(8, "Name", s_(name)) + tag(8, "Author", s_("Claude")) + tag(4, "Created", struct.pack(">q", int(time.time() * 1000)))
    for k, v in (("SizeX", Xs), ("SizeY", H), ("SizeZ", Zs)): b += tag(3, k, struct.pack(">i", v))
    b += tag(4, "Origin", struct.pack(">q", o)) + tag(3, "Dimension", struct.pack(">i", 0))
    b += tag(9, "Palette", b"\x0a" + struct.pack(">i", len(pal_)) + b"".join(tag(8, "Name", s_(n)) + tag(3, "Meta", struct.pack(">i", m)) + b"\x00" for n, m in pal_))
    b += tag(11, "Blocks", struct.pack(">i", idx.size) + idx.astype(">i4").tobytes()) + tag(9, "Tiles", b"\x0a" + struct.pack(">i", 0)) + b"\x00"
    open(fn, "wb").write(gzip.compress(bytes(b), 6))


def block(k, f):
    n, m = info[k][:2] if k in info else PAL[k][:2]
    if (n, m) == ("quark:marble", 1): n, m = M.PANEL
    if "stairs" in n: m = STAIR[f]
    if n.endswith("ladder"): m = LADDER[f]
    return n, m


if __name__ == "__main__":
    out = sys.argv[1]; shutil.rmtree(out, ignore_errors=True); os.makedirs(out + "/layers"); os.makedirs(out + "/assets")
    rows = []; tot = {}
    order = lambda n: (-1 if n.startswith("arboretum") or n == "floor-1-0-dig" else 0 if n.startswith("floor") and n[8] in "12" else 1 if n.startswith("stairs") else 2 if n.startswith("floor") and n[8] in "35" else 3 if "kept" in n else 4 if n.startswith("floor") else 5 if n.startswith("landmark") else 6, -meta[n]["floor"] if not n.startswith("arboretum") else 0, n)
    for num, n in enumerate(sorted(plans[1:], key=order), 1):
        i = plans.index(n); w = np.argwhere(P == i)
        if len(w) == 0: continue
        lo, hi = w.min(0), w.max(0) + 1; sl = tuple(slice(a, b) for a, b in zip(lo, hi))
        m = P[sl] == i; v, f = np.where(m, V[sl], 0), np.where(m, FF[sl], 0)
        code = v.astype(np.int64) * 8 + f + np.where(m & PAINTED[sl], PCODE, 0) + np.where(m & MDENT[sl], DCODE, 0); u, inv = np.unique(code, return_inverse=True); inv = inv.reshape(v.shape)
        pal_ = [("minecraft:structure_void", 0)]; mp = np.zeros(len(u), np.int32)
        for q, c in enumerate(u):
            if c // 8 == 0: continue
            t = M.DENT if c >= DCODE else ("enderio:block_painted_stone", 0) if c >= PCODE else block(pal[c // 8], int(c % 8))
            if t == ("minecraft:sea_lantern", 0): t = ("enderio:block_painted_glowstone_solid", 0)      # glowstone painted as sea lantern
            if t not in pal_: pal_.append(t)
            mp[q] = pal_.index(t)
        idx = mp[inv]; fn = f"{out}/layers/cav7-{n}.pbs"; org = (int(lo[2]) + X0, int(lo[0]) + Y0, int(lo[1]) + Z0)
        write(fn, "cav7-" + n, idx, pal_, org)
        r = pbs.load(fn); a = np.array(r["Blocks"]).reshape(r["SizeY"], r["SizeZ"], r["SizeX"]); assert (a == idx).all()
        import lib; _, p2, o2 = lib.ow(fn); assert tuple(o2) == org and p2 == pal_, (o2, org)
        cnt = np.bincount(idx.ravel(), minlength=len(pal_)); air = sum(int(cnt[q]) for q, t in enumerate(pal_) if t[0] == "minecraft:air")
        for q, t in enumerate(pal_):
            if q and t[0] != "minecraft:air":
                kk = (t[0], 0 if ("stairs" in t[0] or t[0].endswith("ladder")) else t[1]); tot[kk] = tot.get(kk, 0) + int(cnt[q])
        rows.append(dict(plan="cav7-" + n, title=meta[n]["title"], floor=meta[n]["floor"], kind=meta[n]["kind"], x=org[0], y=org[1], z=org[2], sx=idx.shape[2], sy=idx.shape[0], sz=idx.shape[1], blocks=int(cnt[1:].sum()) - air, must_be_open=air))
    with open(out + "/layers.csv", "w", newline="") as fh:
        w = csv.DictWriter(fh, rows[0].keys()); w.writeheader(); w.writerows(rows)
    with open(out + "/blocks.csv", "w", newline="") as fh:
        w = csv.writer(fh); w.writerow(["block", "meta", "count", "stacks"]); [w.writerow([a, b, c, -(-c // 64)]) for (a, b), c in sorted(tot.items(), key=lambda q: -q[1])]
    r_ = random.Random(1)
    own = dict(sawtooth=A.sawtooth(12, 12, 14), diamond=A.diamond(13, 13, 10), lattice=A.lattice(12, 12, 30, 9), glassblock=A.glassblock(12, 12, 24, 9), greenslope=A.greenslope(12, 18, 9), mill=A.mill(13, 13), shafthall=A.zollverein(13, 13, 24), gasholder=A.gasometer(15, 24),
               modules=A.habitat(13, 13, 22, r_), geodesic=A.climatron(12), wavehall=A.wavehall(13, 12, 12), coolingtower=A.coolingtower(14, 34, r_), silos=A.silos(13, 13, 20), pavilion=A.teahouse(), moongate=A.moongate(), amphitheatre=A.amphitheatre(9), lotus=A.lotus(17, 20), ammonite=A.nautilus(15), flowerdome=A.flowerdome(19, 21), seedpod=A.seedpod(), fuller=A.fuller())
    for n, a in own.items():
        (x0, h0, z0), (x1, h1, z1) = a.box(); pal_ = [("minecraft:structure_void", 0)]; idx = np.zeros((h1 - h0 + 1, z1 - z0 + 1, x1 - x0 + 1), np.int32)
        for (x, h, z), (k, f) in a.c.items():
            k = "fl_purple" if k == "flower" else k
            if k == "air": continue
            t = block(k, FC[f])
            if t not in pal_: pal_.append(t)
            idx[h - h0, z - z0, x - x0] = pal_.index(t)
        write(f"{out}/assets/cav7-asset-{n}.pbs", "cav7-asset-" + n, idx, pal_, (0, 64, 0))
    pickle.dump(own, open("own.pkl", "wb"))
    json.dump(dict(rows=rows, totals=[[a, b, c] for (a, b), c in sorted(tot.items(), key=lambda q: -q[1])]), open("plans.json", "w"))
    print(len(rows), "layers", sum(r["blocks"] for r in rows), "blocks", len(own), "assets", "names over 32:", [r["plan"] for r in rows if len(r["plan"]) > 48])
