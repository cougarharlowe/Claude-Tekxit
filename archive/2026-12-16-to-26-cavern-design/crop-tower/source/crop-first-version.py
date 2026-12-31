"""Cougar's on-screen plan (arboretum-open) fitted into the base (Dec 30 2026): the giant tree stands in an IC2 crop tower with three growing levels,
the bottom room of the arboretum becomes the grassoline plant. Reads ../../v7b/design.*, writes design.* here. Nothing goes into the main plan before Cougar's yes."""
import sys, os, math, pickle, random
HERE = "/home/user/cavern/ao/v8"; V7 = "/home/user/cavern/v7b"
sys.path[:0] = [V7, "/home/user/cavern/ao"]; os.chdir(V7)
import numpy as np
from base import *
import arbor
Q = pickle.load(open("design.pkl", "rb")); Zd = np.load("design.npz")
D = Design(); D.V, D.P, D.F = Zd["V"].copy(), Zd["P"].copy(), Zd["F"].copy()
D.pal, D.info, D.plans, D.meta = list(Q["pal"]), dict(Q["info"]), list(Q["plans"]), dict(Q["meta"]); D.ix = {k: i for i, k in enumerate(D.pal)}
V, P, F = D.V, D.P, D.F; V0, P0 = V.copy(), P.copy(); H = Q["hall"]
I_ = lambda y: y - Y0
CR = nd.generate_binary_structure(2, 1); SQ = np.ones((3, 3), bool); C26 = np.ones((3, 3, 3), bool); rng = random.Random(1230)
own = lambda *s: np.isin(P, [i for i, n in enumerate(D.plans) if i and n.startswith(s)])
def wipe(m): V[m] = 0; P[m] = 0; F[m] = 0
bx = lambda x0, x1, y0, y1, z0, z1: (slice(I_(y0), I_(y1) + 1), slice(z0 - Z0, z1 - Z0 + 1), slice(x0 - X0, x1 - X0 + 1))
box2 = lambda x0, x1, z0, z1: (XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1)
cells = lambda m: [(int(l) + X0, int(j) + Z0) for j, l in np.argwhere(m)]

# ------------------------------------------------ new blocks: (block, meta, colour, kind, label)
NEW = {
 "dent": ("chisel:marble", 11, (232, 227, 219), 0, "Marble dent (path lining)"), "panel": ("chisel:marble1", 2, (240, 237, 231), 0, "Marble panel"),
 "bark1": ("minecraft:log", 12, (92, 72, 44), 0, "Oak bark"), "bark2": ("minecraft:log", 13, (60, 44, 26), 0, "Spruce bark"),
 "tread": ("minecraft:spruce_stairs", 0, (124, 92, 56), 0, "Spruce stairs"), "farm": ("minecraft:farmland", 7, (92, 62, 38), 0, "Farmland"), "ssand": ("minecraft:soul_sand", 0, (84, 64, 52), 0, "Soul sand"),
 "sticks": ("ic2:blockcrop", 0, (196, 160, 96), 4, "Crossing sticks"),
 "matron": ("ic2:blockmachinelv", 13, (92, 186, 96), 0, "Crop-Matron"), "harv": ("ic2:blockmachinemv", 11, (236, 170, 50), 0, "Crop Harvester"),
 "scan": ("ic2:blockmachinelv", 9, (120, 190, 210), 0, "Crop Scanner"), "libr": ("ic2:blockmachinelv2", 3, (150, 120, 210), 0, "Crop Library"),
 "trafo": ("ic2:blockelectric", 3, (170, 160, 120), 0, "LV transformer"), "batb": ("ic2:blockelectric", 0, (176, 140, 84), 0, "BatBox"),
 "lv": ("ic2:blockcable", 0, (206, 118, 60), 0, "Copper cable (low voltage)"), "me": ("appliedenergistics2:cable_bus", 0, (126, 86, 190), 0, "ME cable"), "ifc": ("appliedenergistics2:interface", 0, (164, 150, 196), 0, "ME interface"),
 "fluid": ("thermaldynamics:duct_16", 0, (70, 140, 200), 0, "Fluiduct"), "itemd": ("thermaldynamics:duct_32", 0, (190, 186, 176), 0, "Itemduct"), "flux": ("thermaldynamics:duct_0", 4, (214, 60, 44), 0, "Fluxduct"),
 "saw": ("thermalexpansion:machine", 2, (178, 140, 86), 0, "Sawmill"), "insol": ("thermalexpansion:machine", 4, (110, 176, 70), 0, "Phytogenic Insolator"), "fabr": ("thermalexpansion:machine", 11, (150, 156, 170), 0, "Sequential Fabricator"),
 "cruc": ("thermalexpansion:machine", 6, (206, 84, 40), 0, "Magma Crucible"), "still": ("thermalexpansion:machine", 7, (214, 158, 60), 0, "Fractionating Still"), "trans": ("thermalexpansion:machine", 8, (64, 132, 190), 0, "Fluid Transposer"),
 "dyn": ("thermalexpansion:dynamo", 2, (176, 74, 160), 0, "Compression Dynamo"), "cell": ("thermalexpansion:cell", 0, (226, 60, 44), 2, "Energy cell"), "tkg": ("thermalexpansion:tank", 0, (150, 216, 70), 1, "Tank: grassoline"), "tkb": ("thermalexpansion:tank", 0, (190, 150, 60), 1, "Tank: biocrude"), "tkw": ("thermalexpansion:tank", 0, (70, 140, 220), 1, "Tank: water"),
 "chest": ("ironchest:iron_chest", 0, (190, 190, 196), 0, "Iron chest"),
 "lg_ora": ("minecraft:stained_glass", 1, (240, 128, 40), 1, "Orange glass"), "lg_red": ("minecraft:stained_glass", 14, (206, 60, 48), 1, "Red glass"), "lg_pin": ("minecraft:stained_glass", 6, (242, 140, 176), 1, "Pink glass"), "lg_yel": ("minecraft:stained_glass", 4, (246, 206, 70), 1, "Yellow glass"),
}
CROP = {"pump": ((236, 136, 32), "Pumpkin"), "melon": ((120, 190, 60), "Melon"), "reed": ((150, 210, 110), "Sugar cane"), "wheat": ((226, 196, 84), "Wheat"),
 "redw": ((200, 60, 40), "Redwheat"), "rose": ((226, 50, 70), "Poppy"), "dand": ((250, 224, 60), "Dandelion"), "blue": ((70, 120, 230), "Cyazint"), "veno": ((130, 60, 190), "Venomilia"), "coff": ((130, 84, 50), "Coffee"), "hops": ((160, 200, 70), "Hops"),
 "ferru": ((214, 204, 196), "Ferru (iron)"), "aur": ((250, 206, 60), "Aurelia (gold)"), "mala": ((226, 120, 60), "Malachite (copper)"), "stan": ((186, 200, 210), "Stannum (tin)"), "arg": ((220, 236, 246), "Argentum (silver)"), "plum": ((96, 100, 140), "Plumbilia (lead)"),
 "nwart": ((150, 20, 36), "Nether wart"), "twart": ((60, 90, 200), "Terra wart"), "par": ((120, 220, 120), "Parent plants for breeding")}
for k, (c, t) in CROP.items(): NEW["c_" + k] = ("ic2:blockcrop", 0, c, 4, "Crop: " + t)
METAL = {"ferru": ("minecraft:iron_block", 0, (216, 216, 216), "Iron block"), "aur": ("minecraft:gold_block", 0, (246, 208, 60), "Gold block"), "mala": ("thermalfoundation:storage", 0, (224, 126, 60), "Copper block"),
 "stan": ("thermalfoundation:storage", 1, (176, 196, 210), "Tin block"), "arg": ("thermalfoundation:storage", 2, (206, 226, 236), "Silver block"), "plum": ("thermalfoundation:storage", 3, (92, 98, 132), "Lead block")}
for k, (n, m, c, t) in METAL.items(): NEW["m_" + k] = (n, m, c, 0, t)
D.info.update(NEW)
for k_ in list(NEW):
    if k_ not in D.ix: D.ix[k_] = len(D.pal); D.pal.append(k_)
put = lambda p, x, y, z, k, f=0: D.put(p, x, y, z, k, f, True)
have = lambda x, y, z: D.pal[V[I_(y), z - Z0, x - X0]] if V[I_(y), z - Z0, x - X0] else None

# ------------------------------------------------ 1. make room: the two bio domes, their rings and the round stair go
gone = {}
for n in ("kept-v4-bio-1-eden", "kept-v4-bio-2-spheres", "kept-v4-bio-circles", "kept-v4-bio-spiral"):
    m = own(n); gone[n] = int(m.sum())
    if n.endswith("spiral"): m &= (YY >= 36) & ~((YY == 44) & np.broadcast_to((XX < 256) | (ZZ < 237) | (ZZ > 256), m.shape))
    wipe(m)
TX0, TX1, TZ0, TZ1 = 256, 282, 237, 256                                             # the tower's walls stand where the posts of his plan stand
CHAM = (np.minimum(XX - TX0, TX1 - XX) + (ZZ - TZ0)) < 3                                # the two north corners are cut off
TOW = box2(TX0, TX1, TZ0, TZ1) & ~CHAM; TIN = nd.binary_erosion(TOW, CR)
near = nd.binary_dilation(TOW, SQ)
m = own("floor-2") & (YY >= 45) & near; lab, q = nd.label(own("floor-2-6", "floor-2-7", "floor-2-4") & (YY >= 45), C26)
for k in np.unique(lab[m]):
    if k and (lab == k).sum() < 900: wipe(lab == k)
wipe(own("floor-2", "floor-1", "floor-3-6") & (YY >= 45) & near)
wipe((YY == 44) & TOW & ~np.broadcast_to(H["LOW"], V.shape))
wipe(own("arboretum") & (YY >= 53) & (ZZ <= 256)); wipe(own("arboretum-6", "arboretum-7") & (YY >= 45) & (ZZ < 256)); wipe((YY >= 45) & TIN[None])

# ------------------------------------------------ 2. the dome: same glass skin, its north end now rounds off at the tower
AX, AZ, AY, RA, RC, PH, PV = arbor.AX, arbor.AZ, arbor.AY, arbor.RA, arbor.RC, arbor.PH, arbor.PV; RBN, PN = 14.4, 4.0; at = arbor.at
rhoN = np.where(ZZ >= AZ, arbor.rho, (np.abs((XX - AX) / RA) ** PN + np.abs((ZZ - AZ) / RBN) ** PN) ** (1 / PN))
INS = np.zeros((NY, N, N), bool)
for y in range(58, 77): INS[I_(y)] = (rhoN <= at(y)) & (ZZ <= arbor.ZS)
SH_ = INS & ~nd.binary_erosion(np.concatenate([INS[:I_(58)], np.repeat(INS[I_(58)][None], 1, 0), INS[I_(59):]]), nd.generate_binary_structure(3, 1)); SH_[I_(58)] = INS[I_(58)] & ~nd.binary_erosion(INS[I_(58)], CR)
NOR = np.broadcast_to(ZZ < 271, INS.shape); inner = INS & ~SH_
wipe(own("arboretum-1") & NOR & (YY >= 58)); wipe(own("arboretum-2", "arboretum-3", "arboretum-4") & NOR & (YY >= 58) & ~inner)
p0, p1, p2, p3 = (D.plan(n) for n in ("arboretum-0-dig", "arboretum-1-shell", "arboretum-2-upper", "arboretum-3-under")); p6 = D.plan("arboretum-6-walls"); p5 = D.plan("arboretum-5-glass-floor"); p7 = D.plan("arboretum-7-bottom-room")
door = np.zeros_like(INS)
for y in range(63, 67): door[I_(y)] = nd.binary_dilation(arbor.lanes, SQ) & (ZZ < 262) if y < 66 else arbor.lanes
for y in range(63, 67): door[I_(y)] |= (np.abs(ZZ - 268) <= (1 if y < 66 else 0)) & (XX < 252)
ribx, ribz = np.isin(np.abs(XX - AX), (4.5, 12.5, 20.5)), np.isin(np.abs(ZZ - AZ), (4, 12, 20))
Gx = np.abs((XX - AX) / RA) ** (PN - 1); Gz = np.abs((ZZ - AZ) / RBN) ** (PN - 1)
for i, j, l in np.argwhere(SH_ & NOR):
    y, z, x = i + Y0, j + Z0, l + X0
    if door[i, j, l] or arbor.CORE[i, j, l]: continue
    if solid_now[i, j, l] and nat[i, j, l] and arbor.CLIFF[j, l] and y >= 57: continue
    if z == 257 and TX0 <= x <= TX1: continue                                       # the tower's wall closes it here
    if abs(y - AY) <= 1: k = "light" if y == AY and (x * 3 + z * 5) % 13 == 0 else "basalt" if y == AY else "marble"
    else:
        dy = abs(y - AY); topf = i + 1 < NY and not INS[i + 1, j, l]; cx, cz = bool(ribx[j, l]), bool(ribz[j, l])
        if topf and dy >= 11: k = "light" if cx and cz else "marble" if cx or cz else "dglass"
        else:
            ln = cx if Gz[j, l] >= Gx[j, l] else cz; k = "light" if ln and dy == 5 else "marble" if ln or dy == 5 else "basalt" if dy == 9 else "dglass"
    put(p1, x, y, z, k)
# leaves that lost their tree
tree_ = own("arboretum-2") & np.isin(V, [i for i, k in enumerate(D.pal) if i and ("lea" in k or "log" in k)]) & (YY >= 64); lab, q = nd.label(tree_, C26)
logs = np.isin(V, [i for i, k in enumerate(D.pal) if i and k.endswith("log")])
for k in np.unique(lab[tree_ & NOR & np.broadcast_to(ZZ < 264, tree_.shape)]):
    if k and not (logs & (lab == k)).any() and (YY * (lab == k)).max() > 0 and not (lab == k)[I_(71):I_(73)].any(): wipe(lab == k)
# the room below: its north wall is the tower's south wall
MID = H["MID"] & (ZZ >= 256); wm = MID & ~nd.binary_erosion(MID, CR); newwm = wm & (ZZ <= 258)
for x, z in cells(newwm & ((XX > TX1) | (XX < TX0))):
    for y in range(53, 58): put(p6, x, y, z, "basalt" if y == 53 else "light" if y == 57 and (x + z) % 4 == 0 else "marble" if y == 57 or (x, z) in ((287, 256), (283, 256)) else "dglass")
for x, z in cells(MID & ~INS[I_(58)] & (ZZ < 266) & ~TOW):                           # the corners beside the round dome get a flat terrace roof
    put(p3, x, 58, z, "panel" if (x + z) % 5 else "light")
for x, z in cells((H["mi"] | wm) & MID & (ZZ >= 257) & (ZZ < 262) & (V[I_(53)] == 0) & ~H["hole"] & ~box2(261, 261, 257, 259) & ~box2(283, 283, 257, 259)): put(p3, x, 53, z, "panel")

# ------------------------------------------------ 3. the tower
q0 = D.plan("crop-tower-0-dig", "Crop tower: rock to dig out first", kind="arboretum", floor=7)
q1 = D.plan("crop-tower-1-shell", "Crop tower: walls, beams and roof", kind="arboretum", floor=7)
q2 = D.plan("crop-tower-2-floors", "Crop tower: paths, trays and lights", kind="arboretum", floor=7)
q3 = D.plan("crop-tower-3-soil", "Crop tower: soil and farmland", kind="arboretum", floor=7)
q4 = D.plan("crop-tower-4-tree", "Crop tower: the giant tree and its stair", kind="arboretum", floor=7)
q5 = D.plan("crop-tower-5-machines", "Crop tower: matrons, harvesters, lab and lines", kind="arboretum", floor=7)
q6 = D.plan("crop-tower-6-crops", "Crop tower: what grows where", kind="arboretum", floor=7)
LV = (53, 62, 71); TR = dict(zip(LV, (49, 58, 67)))
cx, cz = 269, 245                                                                     # the trunk
RING = box2(264, 274, 240, 250); TRUNK = box2(267, 271, 243, 247); SP = {53: box2(267, 270, 251, 255), 62: box2(268, 270, 251, 255), 71: box2(268, 270, 251, 255)}
# stairs: three legs round the trunk, two wide  (cells: x, y, z, facing)
LEG = []
for k in range(8): LEG += [(x, 45 + k, 250 - k, 1) for x in (264, 265)]             # west side, up to floor 1's height
for k in range(8): LEG += [(266 + k, 54 + k, z, 3) for z in (240, 241)]             # north side, up to the hallway level
for k in range(8): LEG += [(x, 63 + k, 243 + k, 2) for x in (273, 274)]             # east side, up to the top
stairc = {(x, y, z) for x, y, z, f in LEG}; openc = {(x, y + h, z) for x, y, z, f in LEG for h in (1, 2, 3)}
his = {}
import scn
for (x, y, z), (n, m) in scn.pcells("view.pbs").items():
    if z <= 257: his[(x, y, z)] = (n, m)
# lines from the trunk to the beds (same on every level): copper cable, ME cable, water
def lines(f):
    o = {}
    for z in range(246, 251): o[(268, f - 2, z)] = "lv"
    for z in range(246, 252): o[(269, f - 3, z)] = "me"
    for z in range(246, 253): o[(270, f - 4, z)] = "fluid"
    for s, xc in ((1, 261), (-1, 277)):
        a = range(xc - s, 268, 1) if s > 0 else range(269, xc - s + 1)
        for x in a: o[(x, f - 2, 250)] = "lv"
        e = 267 - s if s > 0 else 272                                                # strip cell next to the beds
        e = 266 if s > 0 else 272
        for x in (range(e, 270) if s > 0 else range(269, e + 1)): o[(x, f - 3, 251)] = "me"
        for x in (range(xc + s, e + 1) if s > 0 else range(e, xc + s + 1)): o[(x, f - 2, 251)] = "me"
        for x in (range(e, 271) if s > 0 else range(270, e + 1)): o[(x, f - 4, 252)] = "fluid"
        o[(e, f - 3, 252)] = "fluid"
        for x in (range(xc, e + 1) if s > 0 else range(e, xc + 1)): o[(x, f - 2, 252)] = "fluid"
        o[(xc, f - 2, 251)] = "fluid"
        for z in range(242, 252): o[(xc, f - 3, z)] = "fluid"; o[(xc + s, f - 3, z)] = "me"
        o[(xc, f - 2, 242)] = "fluid"; o[(xc + s, f - 2, 242)] = "me"
        for z in range(241, 250): o[(xc - s, f - 2, z)] = "lv"
        o[(xc, f - 2, 241)] = "lv"
        for zc in (242, 251):
            o[(xc, f - 1, zc)] = "matron"; o[(xc, f - 1, zc - 1)] = "lv"; o[(xc + s, f - 1, zc - 1)] = "lv"; o[(xc + s, f, zc - 1)] = "lv"; o[(xc + s, f + 1, zc - 1)] = "lv"
            o[(xc + s, f - 1, zc)] = "me"; o[(xc + s, f, zc)] = "ifc"; o[(xc + s, f + 1, zc)] = "harv"; o[(xc, f, zc)] = "water"; o[(xc, f + 1, zc)] = "lilypad"
    return o
QUAD = {"NW": (257, 265, 238, 246), "NE": (273, 281, 238, 246), "SW": (257, 265, 247, 255), "SE": (273, 281, 247, 255)}
def quad(x, z): return next((n for n, (a, b, c, d) in QUAD.items() if a <= x <= b and c <= z <= d), None)
def crop(f, qn, x, z):
    a = (x - 257) if x < 269 else (281 - x)
    if f == 53: return {"NW": "pump", "NE": "pump" if a < 6 else "melon", "SW": "reed", "SE": "reed" if a < 6 else "wheat"}[qn]
    if f == 62: return {"NW": "coff" if z == 246 else None, "NE": ("rose", "dand", "blue", "veno")[(z - 238) // 2 % 4], "SW": "redw" if a < 5 and not (x == 259 and z in (249, 253)) else "coff", "SE": "hops" if a < 5 else "coff"}[qn]
    return {"NW": "ferru" if a < 5 else "aur", "NE": "mala" if a < 5 else "stan", "SW": "arg" if a < 5 else "plum", "SE": "nwart" if a < 5 else "twart"}[qn]
STAT = {}; CROPS = {}
for f in LV:
    tr = TR[f]; T = TIN & ~RING & ~SP[f]; strip = T & (XX >= 266) & (XX <= 272); bed = T & ~strip; L = lines(f); n = 0
    for x, z in cells(TIN):
        j, l = z - Z0, x - X0
        if (x, f, z) in openc or (x, f, z) in stairc: continue
        if T[j, l]:
            edge = nd.binary_dilation(~T & TIN, CR)[j, l]
            put(q2, x, tr, z, "light" if (x - 261) % 4 == 0 and (z - 242) % 4 == 1 else "panel")
            if strip[j, l]:
                for y in range(tr + 1, f): put(q3, x, y, z, "dirt")
                put(q3, x, f, z, "grass")
            else:
                qn = quad(x, z); c = crop(f, qn, x, z)
                for y in range(tr + 1, f): put(q3, x, y, z, "ssand" if c in ("nwart", "twart") and y >= f - 2 else "dirt")
                put(q3, x, f, z, "ssand" if c == "nwart" else "farm" if c != "twart" else "dirt")
                put(q3, x, f, z, "ssand" if c in ("nwart", "twart") else "farm")
                if f == 71 and c in METAL: put(q3, x, f - 1, z, "m_" + c)
                if qn == "NW" and f == 62 and z < 246: c = "par" if (x + z) % 2 else None; k = "c_par" if c else "sticks"
                else: k = "c_" + c
                put(q6, x, f + 1, z, k)
            if edge:                                                                  # the side of the tray toward the path
                for y in range(tr + 1, f):
                    if D.pal[V[I_(y), j, l]] == "dirt" and strip[j, l]: put(q2, x, y, z, "panel")
        else:
            if TRUNK[j, l]:
                if math.hypot(x - cx, z - cz) > (2.9 if f < 54 else 2.5): put(q2, x, f, z, "dent")
                continue
            if SP[f][j, l]: k = "dent" if not (x == 269 or (f == 53 and x == 268)) else "light" if z == 253 else "lime"
            else:
                r = max(abs(x - cx), abs(z - cz)); k = "dent" if r in (3, 5) else "light" if (abs(x - cx), abs(z - cz)) in ((4, 0), (0, 4), (4, 4)) else "lime"
                if f == 53 and 251 <= z + 1 <= 251 and x in (268, 269): k = "lime"
            put(q2, x, f, z, k)
            if (nd.binary_dilation(T, CR)[j, l]) and (x, tr, z) not in openc:                       # skin under the path's outer row hides the soil
                for y in range(tr, f):
                    if (x, y, z) not in openc and (x, y, z) not in stairc: put(q2, x, y, z, "panel" if y > tr or (x + z) % 6 else "light")
    for (x, y, z), k in L.items(): put(q5, x, y, z, k)
    for (x, y, z), k in list(L.items()):                                              # the lines leave the trunk inside a bough
        if 266 <= x <= 272 and 247 < z < 254 or 266 <= x <= 272 and z >= 246 and k in ("lv", "me", "fluid"):
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0)):
                c = (x + dx, y + dy, z + dz)
                if c in L or c in openc or c in stairc or have(*c) or not (266 <= c[0] <= 272 and c[1] >= f - 5 and c[1] < f and c[2] <= 254): continue
                put(q4, *c, "bark1" if (c[0] + c[1] + c[2]) % 3 else "bark2")
    # light bars over the beds, two blocks above the crops
    for xb in (259, 263, 275, 279):
        for z in range(239, 255):
            if (xb, f + 3, z) in openc or (xb, f + 3, z) in stairc: continue
            if f == 62 and xb > 270 and z < 247:                                      # flowers want light 12: a full strip of lamps, one block lower
                put(q2, xb, f + 3, z, "panel"); put(q2, xb, f + 2, z, "light"); continue
            put(q2, xb, f + 3, z, "light" if z in (240, 244, 249, 253) else "panel")
        if f == 62 and xb > 270: put(q2, xb, f + 2, 238, "light")
        for z in (242, 251):
            for y in range(f + 4, (TR.get(f + 9) or 76)): put(q2, xb, y, z, "panel")
    # low rail round the stair hole
    HOLE = {(x, z) for x, z in cells(RING) if (x, f, z) in openc and (x, f, z) not in stairc}
    for x, z in cells(RING):
        if (x, z) in HOLE or (x, f + 1, z) in stairc or (x, f + 1, z) in openc or TRUNK[z - Z0, x - X0]: continue
        side = [(x + a, z + b) in HOLE for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        top = {53: z < 243, 62: x > 273, 71: z > 250}[f]                                              # the end where the stair arrives stays open
        if any(side) and not top: pass
    if f == 62:                                                                         # no harvester over the breeding bed
        for y, k in ((63, 'sticks'), (62, 'farm'), (61, 'me')): put(q6 if y == 63 else q3 if y == 62 else q5, 262, y, 242, k)
        for y, k in ((63, 'c_par'), (62, 'farm'), (61, 'dirt')): put(q6 if y == 63 else q3, 262, y, 241, k)
    STAT[f] = dict(hole=len(HOLE)); CROPS[f] = bed
# decor strips
for f in LV:
    for x in range(266, 273):
        for z in (238, 239, *range(251, 256)):
            if have(x, f, z) != "grass" or have(x, f + 1, z): continue
            if z >= 251: put(q6, x, f + 1, z, ["fern", "bluebell", "gl_whi", "my_pin", "gl_cya"][(x + z) % 5] if (x * 3 + z) % 4 else "leaf")
            elif f != 62: put(q6, x, f + 1, z, ["fern", "my_pur", "gl_lbl", "bluebell"][(x + z) % 4])
for x, k in ((266, "chest"), (267, "scan"), (268, "libr"), (269, "libr"), (270, "libr"), (271, "scan"), (272, "chest")):      # breeding desk on the hallway level
    put(q5, x, 63, 238, k); put(q2, x, 62, 238, "basalt"); put(q2, x, 62, 239, "dent")

# ---------------- walls
PX, PZ = (256, 263, 269, 275, 282), (237, 244, 250, 256)
gateS = {45: (270, 274), 54: (266, 271), 63: (267, 271), 72: (267, 271)}
for x, z in cells(TOW & ~TIN):
    ns = z in (TZ0, TZ1); pier = x in PX if ns else z in PZ
    if (x, z) in ((256, 256), (282, 256)): pier = True
    d_ = min(x - TX0, TX1 - x) + z - TZ0
    if d_ == 3: pier = z in (237, 240)
    for y in range(45, 76):
        if z == TZ1 and y <= 52 and have(x, y, z): continue                           # the wall of the room below
        if pier: k = "light" if y in (52, 61, 70) else "basalt" if y in (45, 53, 62, 71) else "panel"
        elif y in (45, 53, 62, 71): k = "basalt"
        elif y in (49, 58, 67, 75): k = "panel"
        elif y in (50, 51, 52, 59, 60, 61, 68, 69, 70): k = "shale"                  # the layers of soil show through the glass
        else: k = "dglass"
        put(q1, x, y, z, k)
def gate(ax, w, c0, c1, y0, h=4):
    """opening c0..c1 between two marble posts in wall w"""
    for c in range(c0 - 1, c1 + 2):
        for y in range(y0, y0 + h + 1):
            x, z = (c, w) if ax == "x" else (w, c)
            if c in (c0 - 1, c1 + 1) or y == y0 + h: put(q1, x, y, z, "light" if y == y0 + h and c == (c0 + c1) // 2 else "panel")
            else:
                i, j, l = I_(y), z - Z0, x - X0; V[i, j, l] = P[i, j, l] = 0
        if c0 <= c <= c1 and y0 > 45:
            x, z = (c, w) if ax == "x" else (w, c); mid = c == (c0 + c1) // 2 or (c0, c1) == (267, 270) and c in (268, 269); put(q1, x, y0 - 1, z, "lime" if mid else "dent")
gate("z", 256, 252, 254, 45, 3); gate("z", 282, 246, 248, 45, 3); gate("x", 237, 276, 278, 45, 3)
gate("x", 256, 267, 270, 54, 3); gate("x", 256, 268, 270, 63); gate("x", 256, 268, 270, 72, 3)
# greenery hangs from the basalt beams on the open sides, as in his plan
for yb, dep in ((71, 4), (62, 5), (53, 4)):
    for x, z in cells(nd.binary_dilation(TOW, CR) & ~TOW & (ZZ < 250) & (XX < 283)):
        if solid_now[I_(yb), z - Z0, x - X0]: continue
        r = math.sin(x * .8 + z * 1.1 + yb) + .5 * math.sin(x * 1.9 - z)
        if r > .35:
            for h in range(rng.randint(1, dep if r > .9 else 2)): put(q4, x, yb - h, z, "leaf" if (x + z + yb) % 4 else "leaf2")
# roof: glass between marble beams, basalt rim
for x, z in cells(TOW):
    e = not TIN[z - Z0, x - X0]; a, b = x in PX or x in (259, 266, 272, 279), z in PZ or z in (240, 247, 253)
    put(q1, x, 76, z, "basalt" if e else "light" if a and b and (x in PX) == (z in PZ) and not (abs(x - 269) < 4 and abs(z - 245) < 4) else "panel" if a or b else "dglass")

# ---------------- the tree: his trunk and roots stay; crown of coloured glass moves to the roof
kept = 0; floorpath = np.zeros((N, N), bool)
W0, E0, S0 = box2(260, 262, 240, 254), box2(276, 278, 238, 254), box2(257, 278, 252, 254)
Lk = box2(271, 273, 255, 255) | box2(264, 265, 251, 251) | box2(279, 281, 246, 248)
PATH0 = (W0 | E0 | S0 | Lk) & TIN; M0 = ((XX == 261) & W0 & (ZZ <= 253)) | ((XX == 277) & E0 & (ZZ <= 253)) | ((ZZ == 253) & S0) | ((XX == 272) & (ZZ >= 254) & (ZZ <= 255)) | ((ZZ == 247) & (XX >= 277) & (XX <= 281)) | ((ZZ == 253) & (XX == 257)); M0 &= PATH0 & ~((ZZ == 253) & (XX > 277))
for (x, y, z), (n, m) in sorted(his.items()):
    if not (257 <= x <= 281 and 238 <= z <= 255): continue
    log, leaf = n == "minecraft:log", n == "minecraft:leaves"
    if not (log or leaf) or (x, y, z) in stairc or (x, y, z) in openc: continue
    trunk = abs(x - cx) <= 4 and abs(z - cz) <= 4 and log
    if y in LV and not TRUNK[z - Z0, x - X0]: continue
    if have(x, y, z): continue
    if y <= 48:
        if PATH0[z - Z0, x - X0]: continue
    else:
        f = next((q for q in (71, 62, 53) if y > q), 0)
        if f and y - f <= 3 and not TRUNK[z - Z0, x - X0] and (RING | SP[f] | T)[z - Z0, x - X0]: continue
    kept += put(q4, x, y, z, ("bark1" if m == 12 else "bark2") if log else {4: "leaf", 5: "leaf3", 6: "leaf2"}[m])
for y in range(45, 76):                                                               # the trunk is whole from the root to the roof; three lines run up inside it
    for x, z in cells(TRUNK):
        d = math.hypot(x - cx, z - cz); r = 2.9 if y < 54 else 2.5 if y < 72 else 1.8
        if d > r or (x, y, z) in stairc: continue
        k = {268: "lv", 269: "me", 270: "fluid"}.get(x) if z == cz and y <= 69 else None
        if k: put(q5, x, y, z, k)
        elif not have(x, y, z): put(q4, x, y, z, "bark2" if (x * 7 + y * 3 + z * 5) % 9 < 3 else "bark1")
for f in (62, 71):                                                                    # leaves gather where the boughs meet the floors
    for x, z in cells(nd.binary_dilation(TRUNK, SQ) & ~TRUNK):
        for y in (f - 1, f - 2):
            if not have(x, y, z) and (x, y, z) not in openc and rng.random() < (.75 if y == f - 1 else .4): put(q4, x, y, z, rng.choice(["leaf", "leaf3", "leaf2"]))
for y, R in ((74, 3.4), (75, 8.6)):
    for x, z in cells(TIN):
        d = math.hypot(x - cx, (z - cz) * 1.12) + 1.1 * math.sin(x * .9 + z * .5) + .7 * math.sin(z * 1.3)
        if d <= R and not have(x, y, z): put(q4, x, y, z, "lg_pin" if (s := math.sin(x * .55) + math.cos(z * .6 + x * .2)) > .8 else "lg_ora" if s > -.1 else "lg_red" if s > -1.1 else "lg_yel")
for x, y, z, fc in LEG: put(q4, x, y, z, "tread", fc)
for x, y, z, fc in LEG:                                                               # a string under the treads
    if not have(x, y - 1, z) and y not in (45, 54, 63): put(q4, x, y - 1, z, "bark2")

# ---------------- bottom of the tower, floor 2 level: root garden, loop path, seed store and lab
for x, z in cells(TOW):
    j, l = z - Z0, x - X0
    if V[I_(44), j, l]: continue
    if not TIN[j, l]:
        g = (x == 256 and 252 <= z <= 254) or (x == 282 and 246 <= z <= 248) or (z == 237 and 276 <= x <= 278); mid = (x == 256 and z == 253) or (x == 282 and z == 247) or (z == 237 and x == 277)
        put(q2, x, 44, z, "orange" if mid else "dent" if g else "basalt")
    elif PATH0[j, l]: put(q2, x, 44, z, ("light" if (x + z) % 6 == 0 else "orange") if M0[j, l] else "dent")
    elif 279 <= x <= 281 and z <= 245 or x == 257 and z < 252 or z == 238: put(q2, x, 44, z, "basalt")
    else: put(q3, x, 44, z, "grass")
for x, z in cells(TIN & ~PATH0):
    if have(x, 44, z) == "grass" and not have(x, 45, z) and (x, 45, z) not in stairc and (x, 45, z) not in openc:
        r = rng.random()
        if r < .5: put(q6, x, 45, z, rng.choice(["fern", "fern", "gl_whi", "bluebell", "my_ora", "gl_lim"]))
# seed store along the west wall, lab along the east wall, supply niche behind the roots
for z in range(239, 252):
    put(q5, 257, 45, z, "chest" if z % 4 else "ifc"); put(q5, 257, 46, z, "chest" if z % 4 else "light")
for z, k in ((239, "libr"), (240, "scan"), (241, "libr"), (242, "scan"), (243, "libr"), (244, "chest")): put(q5, 281, 45, z, "basalt"); put(q5, 281, 46, z, k)
for z in range(239, 245): put(q2, 281, 47, z, "light" if z in (241,) else "panel")
for z in (249, 250, 251, 252, 253, 254): put(q5, 281, 45, z, "tkw"); put(q5, 281, 46, z, "tkw"); put(q5, 281, 47, z, "tkw")          # water for the matrons
for z in range(241, 245):
    for x, k in ((268, "lv"), (269, "me"), (270, "fluid")): put(q5, x, 45, z, k)
put(q5, 268, 45, 240, "trafo"); put(q5, 268, 45, 239, "batb"); put(q5, 269, 45, 240, "ifc"); put(q5, 270, 45, 240, "tkw"); put(q5, 270, 46, 240, "tkw"); put(q5, 267, 45, 240, "chest"); put(q5, 267, 46, 240, "chest")
for x, z in ((258, 243), (258, 251), (279, 243), (279, 251)):                         # his four lit water columns, now holding up the first tray
    for y in range(45, 49): put(q4, x, y, z, "light" if y in (45, 48) else "cyan")

# ---------------- bridge from the top level onto the canopy walk
for x, z in [(x, z) for x in range(253, 286) for z in range(260, 263)] + [(x, z) for x in range(268, 271) for z in range(257, 260)]:
    i, j, l = I_(71), z - Z0, x - X0
    if z >= 260 and (not inner[i:i + 3, j, l].all()): continue
    if have(x, 71, z) in ("lime", "light"): continue
    mid = (z == 261 and 254 < x < 284) or (x == 269 and z < 262)
    if have(x, 71, z) and not mid: pass
    else: put(p2, x, 71, z, ("light" if (x + z) % 7 == 0 else "lime") if mid else "dent")
    for y in (72, 73): V[I_(y), j, l] = P[I_(y), j, l] = 0
for x in range(258, 281):                                                             # low hedge along the bridge
    if not 267 <= x <= 271 and have(x, 71, 260) == "dent" and x % 2 == 0: put(p2, x, 71, 259, "panel"); put(p2, x, 72, 259, "leaf")
np.savez_compressed("/tmp/mid.npz", V=V)
exec(open(HERE + "/grass.py").read())

# ------------------------------------------------ dig list and save
new = (V > 0) & ((V != V0) | (P != P0)); solid = nat & solid_now
dig = np.zeros_like(nat); dig[I_(45):I_(76) + 1] = TOW; dig &= solid & ~keep & (V == 0)
for i, j, l in np.argwhere(dig): D.put(q0, l + X0, i + Y0, j + Z0, "air")
inn = {f: CROPS[f] for f in LV}
Q.update(pal=D.pal, info=D.info, plans=D.plans, meta=D.meta); Q["crop"] = dict(TIN=TIN, TOW=TOW, RING=RING, SP=SP, PATH0=PATH0, INS=INS, inner=inner, beds=inn, LEG=LEG)
pickle.dump(Q, open(HERE + "/design.pkl", "wb")); np.savez_compressed(HERE + "/design.npz", V=V, P=P, F=F)
from collections import Counter
print("gone", gone, "his tree cells kept", kept)
for i, n in enumerate(D.plans):
    if n.startswith(("crop-tower", "grassoline", "arboretum")): print(n, int((P == i).sum()))
print({D.info[k][4]: v for k, v in Counter(D.pal[v] for v in V[bx(256, 282, 44, 76, 237, 256)].ravel() if v).most_common() if v < 900 and (k.startswith(("c_", "m_")) or k in ("harv", "matron", "sticks", "farm", "ssand", "libr", "scan", "ifc", "me", "lv", "fluid"))})
