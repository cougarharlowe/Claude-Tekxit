"""One Project Bench plan per building and one for its machines, read back and checked. python3 bplans.py <folder>
Both plans of a building use the same box and the same origin (middle at x 0, z 0, floor at y 64), so they line up at the same position.
Cells: structure_void = leave alone, air = must stay open (cable cuts and the hatch under a control computer)."""
import csv, json, os, shutil, sys, zipfile
from collections import Counter
import numpy as np
sys.path.insert(0, "/home/user/cavern/grand"); import gcheck                       # our own check comes first, the cavern's check.py must not hide it
sys.path.append("/home/user/cavern/rooms"); import roomplans as RP
from arch import K, kind
import gtexts
OPEN = ("minecraft:air", 0); DV = {"n": (0, -1), "s": (0, 1), "e": (1, 0), "w": (-1, 0)}

if __name__ == "__main__":
    out = sys.argv[1]; only = sys.argv[2:]; os.makedirs(out + "/plans", exist_ok=True); MM = json.load(open("/mnt/project-files/tekxit-update/modular-machinery-fix/multiblock-test/machines.json"))
    rows, blocks, bad, label = [], [], [], {}; total = Counter()
    for f in gtexts.T:
        if only and f not in only: continue
        R = gcheck.load(f); lo, hi = [[int(v) for v in q] for q in R.bounds()]; org = (lo[0], 64 + lo[1], lo[2]); face = {}
        for m in R.machines:
            if not m.get("hand") and "face" in m: face["C|" + m["name"]] = m["face"]
        sv = R.marks.get("services", []) + ([R.marks["service"]] if "service" in R.marks else [])
        house = {p: RP.state(k, fc) for p, (k, fc) in R.c.items()}; mach = {p: RP.state(k, fc, face.get(k)) for p, (k, fc) in R.mach.items()}
        spots = {(int(s[0]) + DV[s[2]][0], 1, int(s[1]) + DV[s[2]][1]): s[2] for s in sv}
        for p, v in R.ghost.items():
            if v: assert v[0] == "panel" and p in spots, (R.slug, p, v); mach[p] = RP.state("panel", spots[p])
        miss = [p for p in spots if p not in mach]
        if miss: bad.append((R.slug, "no computer at", miss))
        hits = [p for p in mach if p in house and house[p] != OPEN]
        if hits: bad.append((R.slug, "building block where a machine goes", len(hits), hits[:4]))
        for cells, kd in ((house, ""), (mach, "-machines")):
            name = R.slug + kd; fn = f"{out}/plans/{name}.pbs"; pal, idx = RP.grid(cells, lo, hi); RP.write(fn, name, idx, pal, org); n2, o2, p2, a2 = RP.back(fn)
            if (n2, o2, p2) != (name, org, pal) or not (a2 == idx).all(): bad.append((name, "does not read back the same"))
            got = {(int(x) + o2[0], int(h) + o2[1] - 64, int(z) + o2[2]): p2[a2[h, z, x]] for h, z, x in np.argwhere(a2 > 0)}
            if got != cells: bad.append((name, "cells differ"))
            if kd:                                                                 # does every factory machine still match the server's own shape file?
                for p, (b, m) in got.items():
                    if b.startswith("modularmachinery:") and b.endswith("_controller"):
                        q = b.split(":")[1][:-11]; n = {2: 0, 1: 1, 0: 2, 3: 3}[m]; ms = []
                        for x, y, z, opts in MM[q]["cells"]:
                            if (x, y, z) == (0, 0, 0): continue
                            t = got.get(tuple(i + j for i, j in zip(p, RP.turn((x, y, z), n)))); ok = t and any(o == t[0] or o == f"{t[0]}@{t[1]}" for o in opts)
                            if not ok: ms.append(((x, y, z), t, opts[:3]))
                        print("   ", q, "turned", m, "cells", len(MM[q]["cells"]), "match" if not ms else f"MISSING {len(ms)} {ms[:3]}")
                        if ms: bad.append((name, "machine shape", ms[:3]))
        cr = Counter(t for t in house.values() if t != OPEN); cm = Counter(mach.values()); total.update(cr)
        for src, st in ((R.c, house), (R.mach, mach)):
            for p, (k, fc) in src.items(): label[st[p]] = K[k][4]
        for d in "nsew": label[RP.state("panel", d)] = "Control computer (advanced)"
        for part, c in (("building", cr), ("machines", cm)):
            for (b, m), n in sorted(c.items(), key=lambda q: -q[1]): blocks.append([R.slug, part, b, m, label.get((b, m), b), n])
        by = Counter(K[k][4] for k, _ in R.mach.values() if k in RP.BY_HAND); t = gtexts.T[f]
        rows.append(dict(plan=R.slug, building=R.m["name"], machine=t["m"], after=t["like"][0][0], size_x=hi[0] - lo[0] + 1, size_z=hi[2] - lo[2] + 1, height=hi[1], lowest=lo[1], blocks=sum(cr.values()), left_open=sum(t == OPEN for t in house.values()), machine_plan=R.slug + "-machines", machine_blocks=sum(cm.values()) - len(spots),
                         door="south", computers="; ".join(f"x {x} z {z}" for x, h, z in spots), hatches="; ".join(f"{n} {a}" for a, n in Counter(K[k][4] for k, _ in R.mach.values() if k.startswith("H|")).items()), place_by_hand="; ".join(f"{n} {a}" for a, n in by.items())))
        print(R.slug, rows[-1]["blocks"], rows[-1]["left_open"], rows[-1]["machine_blocks"], rows[-1]["computers"], rows[-1]["place_by_hand"], flush=True)
    if not only:
        with open(out + "/buildings.csv", "w", newline="") as fh: w = csv.DictWriter(fh, rows[0].keys()); w.writeheader(); w.writerows(rows)
        with open(out + "/blocks.csv", "w", newline="") as fh: w = csv.writer(fh); w.writerow(["plan", "part", "block", "meta", "name", "count"]); w.writerows(blocks)
        with zipfile.ZipFile(out + "/endgame-building-plans.zip", "w", zipfile.ZIP_DEFLATED) as z:
            for n in sorted(os.listdir(out + "/plans")): z.write(f"{out}/plans/{n}", n)
    print("files", len(os.listdir(out + "/plans")), "blocks", sum(total.values()), "problems", bad)
