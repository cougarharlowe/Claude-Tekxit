"""Turtle lists for the arboretum change of Dec 26 2026: which deck cells of floors 1 and 2 changed, what comes out, what goes in, and the rock to dig."""
import csv, glob, os, pickle, sys
from collections import Counter, defaultdict
import numpy as np
import pbs
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True)


def cells(fn):
    r = pbs.load(fn); a = np.array(r["Blocks"]).reshape(r["SizeY"], r["SizeZ"], r["SizeX"]); o = int(r["Origin"]); x, y, z = o >> 38, (o >> 26) & 0xFFF, o & 0x3FFFFFF
    x -= (1 << 26) if x >= 1 << 25 else 0; z -= (1 << 26) if z >= 1 << 25 else 0; p = [(q["Name"], q["Meta"]) for q in r["Palette"]]
    return {(int(l) + x, int(i) + y, int(j) + z): p[a[i, j, l]] for i, j, l in np.argwhere(a > 0)}


def deck(d, y, sel): return {(x, z): b for f in glob.glob(d + "/layers/*.pbs") if sel(os.path.basename(f)[5:-4]) for (x, yy, z), b in cells(f).items() if yy == y and b[0] != "minecraft:air"}


def runs(cs):
    """cells -> x1-x2/z1-z2 rectangles, widest rows first merged downwards"""
    cs = set(cs); out = []
    for x, z in sorted(cs, key=lambda q: (q[1], q[0])):
        if (x, z) not in cs: continue
        x1 = x
        while (x1 + 1, z) in cs: x1 += 1
        z1 = z
        while all((a, z1 + 1) in cs for a in range(x, x1 + 1)): z1 += 1
        for a in range(x, x1 + 1):
            for b in range(z, z1 + 1): cs.discard((a, b))
        s = lambda a, b: f"{a}" if a == b else f"{a}-{b}"
        out.append(s(x, x1) + "/" + s(z, z1))
    return " ".join(out)


def write(fn, head, groups):
    with open(f"{OUT}/{fn}", "w") as fh:
        for h in head: fh.write("# " + h + "\n")
        for k, cs in sorted(groups.items(), key=lambda q: -len(q[1])): fh.write(f"{k} {len(cs)}: {runs(cs)}\n")
    print(fn, {k: len(v) for k, v in groups.items()})


tag = lambda b: f"{b[0]}:{b[1]}"
isd = lambda f: (lambda n: n.startswith((f"floor-{f}-1", f"floor-{f}-2")) or (f == 2 and n.startswith(("arboretum-5", "floor-2-3", "stairs-3-to-2"))) or (f == 1 and n.startswith("stairs-2-to-1")))
for f, y in ((1, 53), (2, 44)):
    old, new = deck("../v7/out7m", y, isd(f)), deck("out7h", y, isd(f)); g = defaultdict(list); o = defaultdict(list)
    for c, b in new.items():
        if old.get(c) != b: g[tag(b)].append(c)
    for c, b in old.items():
        if new.get(c) != b: o[tag(b)].append(c)
    write(f"floor-{f}-new-cells.txt", [f"floor {f} deck y={y}: every deck cell that changed, with the block it gets now ({sum(map(len, g.values()))} cells)", "painted cobble counts as quark:basalt:1; enderio:block_painted_glowstone_solid:0 = glowstone painted as sea lantern"], g)
    write(f"floor-{f}-old-cells.txt", [f"floor {f} deck y={y}: what the version 7 lists had on the same cells (take these cells out of the old lists)"], o)
    if f == 2:
        out = [c for c, b in old.items() if b == ("quark:basalt", 1) and new.get(c) != b]; write("floor-2-basalt-out.txt", [f"floor 2 deck y={y}: polished basalt of the old list that has to come out again, because the cell is glass, path or light now"], {"quark:basalt:1": out})
a = cells("out7h/layers/cav7-arboretum-0-dig.pbs"); b = cells("../v7/out7m/layers/cav7-arboretum-0-dig.pbs")
with open(f"{OUT}/arboretum-dig.csv", "w", newline="") as fh:
    w = csv.writer(fh); w.writerow(["x", "y", "z", "new_since_v7"]); [w.writerow([*c, int(c not in b)]) for c in sorted(a, key=lambda c: (-c[1], c[2], c[0]))]
with open(f"{OUT}/arboretum-dig-dropped.csv", "w", newline="") as fh:
    w = csv.writer(fh); w.writerow(["x", "y", "z"]); [w.writerow(c) for c in sorted(set(b) - set(a), key=lambda c: (-c[1], c[2], c[0]))]
print("dig", len(a), "new", len(set(a) - set(b)), "dropped", len(set(b) - set(a)), Counter(c[1] for c in a))
