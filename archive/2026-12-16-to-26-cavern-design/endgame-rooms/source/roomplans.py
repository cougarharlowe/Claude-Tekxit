"""One Project Bench plan per room and one per machine, read back and checked.

Both plans of a room use the same box and the same origin (middle of the room at x 0, z 0, floor at y 64), so they line up at the same position.
Cells: structure_void = leave alone, air = must stay open (cable cuts and the hatch under the room computer)."""
import csv, gzip, json, os, shutil, struct, sys, time, zipfile
from collections import Counter
import numpy as np
sys.path.append("/home/user/cavern/v7")
import pbs
import check
from kit import K, kind

H4 = {"s": 0, "w": 1, "n": 2, "e": 3}                                    # horizontal facing, as the server test used for the controllers
F6 = {"d": 0, "u": 1, "n": 2, "s": 3, "w": 4, "e": 5}
STAIR = {"e": 0, "w": 1, "s": 2, "n": 3}
BY_HAND = {"X|dstab", "X|drstab", "X|drinj", "X|dinj", "X|fict", "X|fuct", "X|ldrill", "X|qa", "X|qring", "X|qlink"}


def s_(t): b = t.encode(); return struct.pack(">H", len(b)) + b
def tag(t, n, b): return bytes([t]) + s_(n) + b


def write(fn, name, idx, pal_, origin):                                   # same writer as the cavern plans
    H, Zs, Xs = idx.shape; x, y, z = origin
    o = ((x & 0x3FFFFFF) << 38) | ((y & 0xFFF) << 26) | (z & 0x3FFFFFF); o -= (1 << 64) if o >= 1 << 63 else 0
    b = bytearray(b"\x0a\x00\x00")
    b += tag(3, "Version", struct.pack(">i", 1)) + tag(8, "Name", s_(name)) + tag(8, "Author", s_("Claude")) + tag(4, "Created", struct.pack(">q", int(time.time() * 1000)))
    for k, v in (("SizeX", Xs), ("SizeY", H), ("SizeZ", Zs)): b += tag(3, k, struct.pack(">i", v))
    b += tag(4, "Origin", struct.pack(">q", o)) + tag(3, "Dimension", struct.pack(">i", 0))
    b += tag(9, "Palette", b"\x0a" + struct.pack(">i", len(pal_)) + b"".join(tag(8, "Name", s_(n)) + tag(3, "Meta", struct.pack(">i", m)) + b"\x00" for n, m in pal_))
    b += tag(11, "Blocks", struct.pack(">i", idx.size) + idx.astype(">i4").tobytes()) + tag(9, "Tiles", b"\x0a" + struct.pack(">i", 0)) + b"\x00"
    open(fn, "wb").write(gzip.compress(bytes(b), 6))


def state(k, f, face=None):
    """block name and data value of a cell"""
    b, m = K[k][:2]; kd = kind(k); f = f or ""
    if k.startswith("C|"): return b, H4[face]
    if k == "panel": return b, 8 + F6[f]                                  # advanced computer
    if kd == "stair": return b, STAIR[f.replace("u", "")[0]] + (4 if "u" in f else 0)
    if kd == "slab": return b, m + (8 if "t" in f else 0)
    if kd == "ladder": return b, F6[f]
    if kd == "rod": return b, F6[(f or "u")[0]]
    if k == "snowl": return b, int(f or 2) // 2 - 1
    if k == "anvil" or kd == "seat": return b, H4[(f or "s")[0]]
    if k == "lantern": return b, 1 if "u" in f else 0
    return b, m


def grid(cells, lo, hi):
    pal = [("minecraft:structure_void", 0)]; idx = np.zeros((hi[1] - lo[1] + 1, hi[2] - lo[2] + 1, hi[0] - lo[0] + 1), np.int32)
    for (x, h, z), t in sorted(cells.items()):
        if t not in pal: pal.append(t)
        idx[h - lo[1], z - lo[2], x - lo[0]] = pal.index(t)
    return pal, idx


def back(fn):
    r = pbs.load(fn); a = np.array(r["Blocks"]).reshape(r["SizeY"], r["SizeZ"], r["SizeX"]); pal = [(p["Name"], p["Meta"]) for p in r["Palette"]]
    o = r["Origin"]; x = o >> 38; y = (o >> 26) & 0xFFF; z = o & 0x3FFFFFF
    z -= (1 << 26) if z >= 1 << 25 else 0
    return r["Name"], (x, y, z), pal, a


def turn(p, n):                                                           # same turning as the server test (mbtest.py): N, W, S, E
    x, y, z = p
    for _ in range(n): x, z = z, -x
    return x, y, z


if __name__ == "__main__":
    out = sys.argv[1]; shutil.rmtree(out, ignore_errors=True); os.makedirs(out + "/plans"); MM = json.load(open("/mnt/project-files/tekxit-update/modular-machinery-fix/multiblock-test/machines.json"))
    rows, blocks, total, bad = [], [], Counter(), []; label = {}
    for f in check.ALL:
        R = check.load(f); lo, hi = [q.tolist() for q in R.bounds()]; org = (lo[0], 64 + lo[1], lo[2]); face = {}
        for m in R.machines:
            if not m.get("hand"): face["C|" + m["name"]] = m["face"]
        room = {p: state(k, fc) for p, (k, fc) in R.c.items()}; mach = {p: state(k, fc, face.get(k)) for p, (k, fc) in R.mach.items()}
        for p, v in R.ghost.items():
            if v: assert v[0] == "panel"; mach[p] = state("panel", R.marks["service"][2])
        hits = [p for p in mach if p in room and room[p][0] != "minecraft:air"]
        if hits: bad.append((R.slug, "room block where the machine goes", hits[:4]))
        for cells, kd in ((room, ""), (mach, "-machine")):
            name = R.slug + kd; fn = f"{out}/plans/{name}.pbs"; pal, idx = grid(cells, lo, hi); write(fn, name, idx, pal, org)
            n2, o2, p2, a2 = back(fn)
            if (n2, o2, p2) != (name, org, pal) or not (a2 == idx).all(): bad.append((name, "does not read back the same"))
            got = {(int(x) + o2[0], int(h) + o2[1] - 64, int(z) + o2[2]): p2[a2[h, z, x]] for h, z, x in np.argwhere(a2 > 0)}
            if got != cells: bad.append((name, "cells differ"))
            if kd:                                                        # does every factory machine still match the server's own shape file?
                for p, (b, m) in got.items():
                    if b.startswith("modularmachinery:") and b.endswith("_controller"):
                        q = b.split(":")[1][:-11]; n = {2: 0, 1: 1, 0: 2, 3: 3}[m]; miss = []
                        for x, y, z, opts in MM[q]["cells"]:
                            if (x, y, z) == (0, 0, 0): continue
                            d = turn((x, y, z), n); t = got.get(tuple(i + j for i, j in zip(p, d)))
                            ok = t and any(o == t[0] or o == f"{t[0]}@{t[1]}" for o in opts)
                            if not ok: miss.append(((x, y, z), t, opts[:3]))
                        print("   ", q, "turned", m, "cells", len(MM[q]["cells"]), "match" if not miss else f"MISSING {len(miss)} {miss[:3]}")
                        if miss: bad.append((name, "machine shape", miss[:3]))
        cr = Counter(t for t in room.values() if t[0] != "minecraft:air"); cm = Counter(mach.values()); total.update(cr); total.update(cm)
        for src, st in ((R.c, room), (R.mach, mach)):
            for p, (k, fc) in src.items(): label[st[p]] = K[k][4]
        label[state("panel", "n")] = label[state("panel", "s")] = label[state("panel", "e")] = label[state("panel", "w")] = "Room computer (advanced)"
        for part, c in (("room", cr), ("machine", cm)):
            for (b, m), n in sorted(c.items(), key=lambda q: -q[1]): blocks.append([R.slug, part, b, m, label.get((b, m), b), n])
        sv = R.marks["service"]; ux, uz = {"n": (0, -1), "s": (0, 1), "e": (1, 0), "w": (-1, 0)}[sv[2]]
        by = Counter(K[k][4] for k, _ in R.mach.values() if k in BY_HAND)
        rows.append(dict(plan=R.slug, room=R.m["name"], size_x=hi[0] - lo[0] + 1, size_z=hi[2] - lo[2] + 1, height=hi[1], blocks=sum(cr.values()), left_open=sum(1 for t in room.values() if t[0] == "minecraft:air"), machine_plan=R.slug + "-machine", machine_blocks=sum(cm.values()) - 1,
                         door="south", computer_x=sv[0] + ux, computer_z=sv[1] + uz, hatches="; ".join(f"{n} {a}" for a, n in Counter(K[k][4] for k, _ in R.mach.values() if k.startswith("H|")).items()), place_by_hand="; ".join(f"{n} {a}" for a, n in by.items())))
        print(R.slug, rows[-1]["blocks"], rows[-1]["left_open"], rows[-1]["machine_blocks"], rows[-1]["place_by_hand"])
    with open(out + "/rooms.csv", "w", newline="") as fh: w = csv.DictWriter(fh, rows[0].keys()); w.writeheader(); w.writerows(rows)
    with open(out + "/blocks.csv", "w", newline="") as fh: w = csv.writer(fh); w.writerow(["plan", "part", "block", "meta", "name", "count"]); w.writerows(blocks)
    with zipfile.ZipFile(out + "/endgame-room-plans.zip", "w", zipfile.ZIP_DEFLATED) as z:
        for n in sorted(os.listdir(out + "/plans")): z.write(f"{out}/plans/{n}", n)
    print("files", len(os.listdir(out + "/plans")), "blocks", sum(total.values()), "problems", bad)
