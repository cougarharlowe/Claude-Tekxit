"""The arboretum goes down to floor 2 (Cougar, Dec 26 2026: "make sure the arboreteum schematic and the floors plans dont collide, maybe extend the bottom of it all the way
down to floor too and make that a room there", then "make glass floors to see through to the next floor").

Reads version 7 (../v7/design.*), takes out the hanging bowl, and draws: walls that stand on the floor 2 deck outside floor 1's circle, a balcony at floor 1 height,
a room 13 high in the middle, two flights of stairs, four gates and a glass floor. Floor 1's circle is closed again. Writes design.npz + design.pkl here."""
import math, pickle, random, re
from collections import Counter
import numpy as np
from base import *
import arbor
import place as PL
from flora import NEW

Q = pickle.load(open("../v7/design.pkl", "rb")); Zd = np.load("../v7/design.npz")
D = Design(); D.V, D.P, D.F = Zd["V"].copy(), Zd["P"].copy(), Zd["F"].copy()
D.pal, D.info, D.plans, D.meta = list(Q["pal"]), dict(Q["info"]), list(Q["plans"]), dict(Q["meta"]); D.ix = {k: i for i, k in enumerate(D.pal)}
for k, v in NEW.items(): D.info[k] = v[:5]
V, P, F, put, IN = D.V, D.P, D.F, D.put, Q["INFO"]
V0, P0 = V.copy(), P.copy()
CR = nd.generate_binary_structure(2, 1); SQ = np.ones((3, 3), bool); C26 = np.ones((3, 3, 3), bool)
I_ = lambda y: y - Y0
pid = lambda *s: [i for i, n in enumerate(D.plans) if i and n.startswith(s)]
own = lambda *s: np.isin(P, pid(*s))
edt = lambda m: nd.distance_transform_edt(~m)
cells = lambda m: [(int(l) + X0, int(j) + Z0) for j, l in np.argwhere(m)]
box2 = lambda x0, x1, z0, z1: (XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1)
exec(re.search(r"\ndef disc\(r\):.*?\n(?=# -{20,} one floor)", open("garden.py").read(), re.S).group(0))      # disc, blob, tree
rng = random.Random(1226)
for x, y, z in ((262, 47, 286), (262, 48, 286), (255, 49, 287), (255, 49, 288), (255, 50, 287), (255, 50, 288)):       # IC2 ore in the rock, natural (turtle thread, Dec 25)
    keep[y - Y0, z - Z0, x - X0] = False; nat[y - Y0, z - Z0, x - X0] = True


def wipe(m): V[m] = 0; P[m] = 0; F[m] = 0


# ---------------------------------------------------------------- shape
UP = arbor.INS[I_(62)]; F1 = RR <= 37.4
disc_ = lambda r: np.hypot(*np.mgrid[-r:r + 1, -r:r + 1]) <= r + .3
LOW = nd.binary_opening(UP & ~F1 & (ZZ >= 256) & (XX <= 285), disc_(3))                                 # floor 2 up to the balcony
MID = nd.binary_opening(LOW | (UP & (arbor.rho <= .9) & ~F1 & (ZZ >= 251) & (XX <= 288)), disc_(2)) | LOW   # balcony up to the lit ceiling
wl, wm = LOW & ~nd.binary_erosion(LOW, CR), MID & ~nd.binary_erosion(MID, CR)
li, mi = LOW & ~wl, MID & ~wm
OP = (np.abs(XX - 272) / 8.6) ** 3.4 + (np.abs(ZZ - 276) / 11.6) ** 3.4 <= 1                             # opening in the balcony = glass field on the floor
dO = edt(OP)

# ---------------------------------------------------------------- take out the old lower half
st = np.zeros((N, N), bool); st[252 - Z0:257 - Z0, 258 - X0:267 - X0] = True; st[252 - Z0:257 - Z0, 271 - X0:280 - X0] = True
wipe(own("arboretum-0", "arboretum-1", "arboretum-4") & (YY <= 57)); wipe(own("arboretum-3") & (YY <= 57)); wipe(own("arboretum-3") & (YY >= 58) & st[None])
m = np.zeros_like(nat); m[I_(58)] = (box2(265, 265, 253, 255) | box2(272, 272, 253, 255)); wipe(m & own("arboretum-3"))
air = D.ix["air"]
p0, p1, p2, p3, p4 = (D.plan(n) for n in ("arboretum-0-dig", "arboretum-1-shell", "arboretum-2-upper", "arboretum-3-under", "arboretum-4-details"))
D.meta["arboretum-1-shell"]["title"] = "Arboretum: glass dome over the farm"
D.meta["arboretum-3-under"]["title"] = "Arboretum: balcony at floor 1 height, lit ceiling, stairs up"
p5 = D.plan("arboretum-5-glass-floor", "Arboretum: glass floor of the bottom room", kind="arboretum", floor=7)
p6 = D.plan("arboretum-6-walls", "Arboretum: walls from floor 2 up to the dome", kind="arboretum", floor=7)
p7 = D.plan("arboretum-7-bottom-room", "Arboretum: stairs, planters and lamps of the bottom room", kind="arboretum", floor=7)

# ---------------------------------------------------------------- floor 1: the circle is whole again
b1, w1 = D.plan("floor-1-1-plots"), D.plan("floor-1-2-paths"); i1 = I_(53); new1 = []
for x, z in cells(F1 & (XX >= 244) & (V[i1] == 0) & ~keep[i1] & (SH > 13.5) & ~nat[i1] | F1 & (XX >= 244) & (V[i1] == 0) & (ZZ > 250) & (ZZ < 292) & ~keep[i1]):
    if RR[z - Z0, x - X0] > 37.0 and (z < 252 or z > 291): continue                                      # the garden edge stays as it is
    pa = 258 <= z <= 260 and x <= 255; k = "cyan" if pa and z == 259 else "marble" if pa or (x - 224) % 10 == 0 or (z - 259) % 10 == 0 else "basalt"
    if k == "cyan" and (x + z) % 9 == 0: k = "light"
    if put(w1 if pa else b1, x, 53, z, k): new1.append((x, z, k))
for x in range(256, 259):                                                                                 # the path runs on to the door in the glass
    for z in (267, 268, 269):
        j, l = z - Z0, x - X0; k = "cyan" if z == 268 else "marble"
        V[i1, j, l] = D.ix[k]; P[i1, j, l] = w1; F[i1, j, l] = 0

# ---------------------------------------------------------------- what stands in the way on floors 1 and 2 goes
VOL = np.zeros_like(nat); VOL[I_(45):I_(53)] = LOW; VOL[I_(53):I_(58)] = MID; VOL[I_(58):I_(62)] |= arbor.INS[I_(58):I_(62)]
NEAR = nd.binary_dilation(VOL, C26); gone = Counter()
for n in ("floor-1-5-rim", "floor-1-6-trees-and-flowers", "floor-2-5-rim", "floor-2-6-trees-and-flowers", "floor-2-7-garden-rooms", "floor-2-4-plot-buildings"):
    if n not in D.plans: continue
    y0 = 53 if n[6] == "1" else 44; m = (P == D.plans.index(n)) & (YY > y0); lab, q = nd.label(m, C26)
    if n[8] == "6":                                                                                       # crowns grow into each other: every leaf belongs to the nearest trunk
        lg = m & np.isin(V, [i for i, k in enumerate(D.pal) if i and "log" in D.info[k][4].lower()]); bs, nb = nd.label((lg & ~np.roll(m & lg, 1, 0)).any(0), SQ); who = bs[tuple(nd.distance_transform_edt(bs == 0, return_indices=True)[1])]
        big = np.isin(lab, np.unique(lab[lg])) & m; lab = np.where(big, q + who[None], lab)
    for k in np.unique(lab[NEAR & m]):
        if not k: continue
        c = lab == k; bad = c & NEAR; s = int(c.sum())
        if s <= 12 or bad.sum() > .15 * s: gone[n] += s; wipe(c)                                          # a whole tree or a small thing
        else: gone[n] += int(bad.sum()); wipe(bad)
m = own("floor-2") & (YY >= 45) & VOL; gone["left inside"] += int(m.sum()); wipe(m)
print("moved out of the way", dict(gone))

# ---------------------------------------------------------------- floor 2's deck inside: ring path, links to the four gates, glass on a grid of basalt beams
i2 = I_(44); old2 = V[i2].copy(); oldp2 = P[i2].copy(); wipe(np.concatenate([np.zeros((i2, N, N), bool), LOW[None], np.zeros((NY - i2 - 1, N, N), bool)]))
ring = li & (dO > 0) & (dO <= 3.5); mid = li & (dO > 1) & (dO <= 2.5)
GN, GS, GW, GE = box2(271, 273, 256, 262), box2(271, 273, 290, 294), box2(259, 261, 267, 269), box2(283, 285, 265, 267)
link = (GN | GS | GW | GE) & LOW & (dO > 0)
lmid = ((GN | GS) & (XX == 272) | GW & (ZZ == 268) | GE & (ZZ == 266)) & LOW & (dO > 2.5)
path = ring | link; pmid = (mid | lmid | (XX == 282) & (ZZ == 266)) & ~((GN | GS) & (XX != 272) & (dO > 2.5)) & ~(GW & (ZZ != 268) & (dO > 2.5)) & ~(GE & (ZZ != 266) & (dO > 2.5))
stairs2 = li & (box2(261, 270, 257, 260) | box2(274, 283, 257, 260))
bedSW, bedSE = li & ~path & (ZZ >= 286) & (XX <= 262), li & ~path & (ZZ >= 286) & (XX >= 281)
bedNE = li & ~path & box2(283, 284, 270, 284) & False
foot = li & nd.binary_dilation(wl, CR)
beam = np.isin(XX, (257, 263, 269, 275, 281)) | np.isin(ZZ, (258, 264, 270, 276, 282, 288))
cross = np.isin(XX, (269, 275)) & np.isin(ZZ, (270, 276, 282)) & OP
serv = box2(259, 260, 275, 277)
for x, z in cells(LOW):
    j, l = z - Z0, x - X0
    if path[j, l]: k = ("light" if (x + z) % 7 == 0 else "lime") if pmid[j, l] else "marble"
    elif (x, z) in ((262, 258), (282, 258), (263, 264), (281, 264), (263, 292), (281, 292)): k = "light"   # under the flights and in the corners
    elif wl[j, l] or stairs2[j, l] or serv[j, l] or bedSW[j, l] or bedSE[j, l]: k = "basalt"
    elif OP[j, l]: k = "light" if cross[j, l] else "basalt" if x in (269, 275) or z in (270, 276, 282) else "shale"
    else: k = "basalt" if foot[j, l] or beam[j, l] else "shale"
    put(p5, x, 44, z, k)

# ---------------------------------------------------------------- walls
def gate_at(x, z, y):
    """(offset from the middle of a gate, kind) for wall cells of a gate"""
    if y <= 52:
        for gx, gz, ax in ((272, 256, 0), (272, 294, 0), (259, 268, 1), (285, 266, 1)):
            if ax == 0 and z == gz and abs(x - gx) <= 2: return abs(x - gx)
            if ax == 1 and x == gx and abs(z - gz) <= 2: return abs(z - gz)
    elif x == 259 and abs(z - 268) <= 2: return abs(z - 268)
    return None


PIER = [(258, 256), (257, 256), (257, 257), (285, 256), (284, 256), (285, 257)]
def wall(R, W_, y0, y1):
    for x, z in cells(W_):
        j, l = z - Z0, x - X0; w, e, n, s = not R[j, l - 1], not R[j, l + 1], not R[j - 1, l], not R[j + 1, l]
        a = (z - (0 if x < 272 else 6)) % 8; b = (x - 4) % 8; ew = w or e; ns = n or s
        d = min(a, 8 - a) if ew and not ns or (x < 262 and z < 288 and z > 257) else min(b, 8 - b) if ns and not ew else min(a, 8 - a, b, 8 - b)
        pier = (x, z) in PIER and y0 == 45
        for y in range(y0, y1 + 1):
            g = gate_at(x, z, y); rib = d == 0 or pier
            if y == 45 or y == 53: k = "basalt"
            elif y in (52, 57): k = "light" if rib else "marble"
            elif rib or (y == 51 and d == 1): k = "marble"
            else: k = "dglass"
            if 275 <= z <= 277 and x == 259 and y <= 47: k = "marble"                                     # service wall for the control cabinet
            if g is not None:
                if y0 == 45 and y <= 50:
                    if g == 2: k = "marble"
                    elif y <= 48 or (y == 49 and g == 0): k = "air"
                    else: k = "light" if (y == 50 and g == 0) else "marble"
                elif y0 == 53 and y <= 56: k = ("lime" if g == 0 else "marble") if y == 53 else "marble" if g == 2 else "air"
            if k == "air":
                if solid_now[y - Y0, j, l]: put(p0, x, y, z, "air")
            else: put(p6, x, y, z, k)


wall(LOW, wl, 45, 52); wall(MID, wm, 53, 57)
for x in (260, 268, 276, 284):                                                                            # brackets under the north balcony and the east balcony
    for y, z0 in ((52, 252), (51, 253), (50, 254), (49, 255)):
        for z in range(z0, 256): put(p6, x, y, z, "marble")
for z in (262, 270, 278):
    for x in (286, 287): put(p6, x, 52, z, "marble")
    put(p6, 286, 51, z, "marble")

# ---------------------------------------------------------------- two flights up from the north gate to the balcony
for sg, x0, f in ((-1, 269, 4), (1, 275, 3)):
    for k in range(9):
        x, y = x0 + sg * k, 45 + k
        for z in (257, 258, 259):
            put(p7, x, y, z, "mstair", f)
            for h in range(45 if y < 49 else y - 1, y): put(p7, x, h, z, "marble")
        for h in range(45 if y < 49 else y - 1, min(y + 2, 53)): put(p7, x, h, 260, "marble")
hole = box2(262, 264, 257, 259) | box2(280, 282, 257, 259); top_ = box2(261, 261, 257, 259) | box2(283, 283, 257, 259)

# ---------------------------------------------------------------- stairs from the balcony up to the farm, one block higher than before so the first step is no jump
for sg, x0, f in ((-1, 267, 4), (1, 270, 3)):
    for k in range(1, 10):
        x, y = x0 + sg * (10 - k), 63 - k
        for z in (252, 253, 254, 255, 256):
            side = z in (252, 256)
            put(p3, x, y, z, "marble" if side else "mstair", 0 if side else f)
            if side: put(p3, x, y + 1, z, "marble")
            if y > 54: put(p3, x, y - 1, z, "marble" if side else "slate")

# ---------------------------------------------------------------- balcony, y 53
deck = mi & ~OP & ~hole & ~top_
pth = deck & (dO > 1) & (dO <= 4.5); pm = deck & (dO > 2) & (dO <= 3.5)
nor = deck & box2(267, 270, 252, 262) & (dO > 1); nm = nor & box2(268, 269, 252, 262) & (dO > 2)
wst = deck & box2(260, 261, 267, 269); pth |= nor | wst; pm = (pm & ~(nor & (dO > 3.5) & ~nm)) | nm | (wst & (ZZ == 268))
for x, z in cells(deck):
    j, l = z - Z0, x - X0; a, b = (x - 268) % 10, (z - 271) % 10
    if pm[j, l]: k = "light" if (x + z) % 7 == 0 else "lime"
    elif pth[j, l] or dO[j, l] <= 1.01 or nd.binary_dilation(hole | top_, SQ)[j, l]: k = "marble"
    else: k = "light" if a in (0, 5) and b in (0, 5) or (x, z) == (263, 254) else "marble" if wm[j - 1:j + 2, l - 1:l + 2].any() else "basalt"
    put(p3, x, 53, z, k)
rail = deck & (dO <= 1.5)
for x, z in cells(rail):
    q = (x * 2 + z) % 6; put(p3, x, 54, z, "marble" if q == 0 else rng.choice(["leaf", "eucleaf", "sakleaf", "eucleaf"]))
    if q == 0: put(p3, x, 55, z, "light") if (x + z) % 4 == 0 else None
    elif rng.random() < .3:
        for h in range(1, rng.choice([2, 3, 4])): put(p3, x, 53 - h, z, "leaf")                            # greenery hangs from the edge, as on the canopy walk
gr = deck & nd.binary_dilation(hole, SQ) & ~nd.binary_dilation(top_, CR)
for x, z in cells(gr): put(p3, x, 54, z, "marble")
for x in (261, 283): put(p3, x, 54, 260, "marble")

# ---------------------------------------------------------------- planters
def bed(mask, y, pl, trees, theme):
    """raised bed: marble kerb, soil, flowers; trees = [(x, z, kind)]"""
    inn = nd.binary_erosion(mask, CR); inn &= mask
    for x, z in cells(mask):
        k = "marble" if not inn[z - Z0, x - X0] and nd.binary_dilation(li | mi, CR)[z - Z0, x - X0] and (path | pth | OP)[max(0, z - Z0 - 1):z - Z0 + 2, x - X0 - 1:x - X0 + 2].any() else "grass"
        put(pl, x, y, z, k)
    for x, z, kd in trees:
        t, R = tree(kd, rng, 52 - y if y < 50 else 57 - y)
        if not t: print("no room", kd, x, z); continue
        for (dx, h, dz), k in t.items():
            j, l = z + dz - Z0, x + dx - X0
            if LOW[j, l] and not wl[j, l] and y + h <= 52 and not (path[j, l] and h <= 3): put(pl, x + dx, y + h, z + dz, k)
    for x, z in cells(mask):
        j, l = z - Z0, x - X0
        if V[I_(y), j, l] == D.ix["grass"] and V[I_(y + 1), j, l] == 0:
            r = rng.random()
            if r < .55: put(pl, x, y + 1, z, theme[int((math.sin(x * .7 + z * .4) + 1) * .5 * len(theme) * .999)])


D.key("grass")
bed(bedSW, 45, p7, [(257, 290, "sakura")], ["bluebell", "gl_pin", "fern", "my_whi", "gl_whi"])
bed(bedSE, 45, p7, [(283, 288, "silver")], ["fern", "my_pur", "gl_cya", "bluebell", "gl_whi"])
eb = mi & ~nd.binary_dilation(pth | nor, SQ) & (XX >= 286) & (ZZ >= 259)
bed(eb, 54, p3, [], ["fern", "bluebell", "gl_whi", "my_pin", "gl_cya"])

# ---------------------------------------------------------------- lamps under the balcony and in the middle
for x, z in ((266, 261), (278, 261), (259, 264), (260, 272), (260, 280), (284, 262), (284, 271), (284, 279), (262, 291), (272, 292), (280, 291), (258, 287), (267, 292), (277, 292)):
    j, l = z - Z0, x - X0
    if li[j, l] and V[I_(52), j, l] == 0: put(p7, x, 52, z, "paperl")

# ---------------------------------------------------------------- the old path outside: straight from the south gate to where it was before
i2p, i2g = D.plan("floor-2-2-paths"), D.plan("floor-2-3-gardens")
moved = []
for z in range(295, 302):
    for x in range(270, 278):
        j, l = z - Z0, x - X0
        if 271 <= x <= 273: k, pl = ("light" if (x + z) % 9 == 0 else "orange") if x == 272 else "marble", i2p
        elif x in (274, 275) and oldp2[j, l] in (i2p, 0) or (x in (274, 275) and D.pal[V[i2, j, l]] in ("orange", "light", "marble")): k, pl = "grass", i2g
        else: continue
        wipe(np.logical_and((YY == 45) | (YY == 46), ((XX == x) & (ZZ == z))[None]) & own("floor-2-6", "floor-2-7"))
        if D.pal[V[i2, j, l]] != k: moved.append((x, z, D.pal[V[i2, j, l]], k))
        V[i2, j, l] = D.key(k); P[i2, j, l] = pl; F[i2, j, l] = 0
for x, z in cells(~LOW & nd.binary_dilation(LOW, SQ, iterations=5) & (P[i2] == i2p) & (XX >= 286) & (ZZ > 268)):          # path ends left outside the east wall
    j, l = z - Z0, x - X0; moved.append((x, z, D.pal[V[i2, j, l]], "grass")); V[i2, j, l] = D.key("grass"); P[i2, j, l] = i2g
for x, z in cells(((XX == 274) | (XX == 275)) & (ZZ >= 295) & (ZZ <= 301) & (P[i2] == i2g)):
    if rng.random() < .5: put(D.plan("floor-2-6-trees-and-flowers"), x, 45, z, rng.choice(["grassy", "my_ora", "deadb", "my_yel"]))

# ---------------------------------------------------------------- bio circle A gets back the glass the old bowl cut away
back = 0
for n_, t_, c_ in PL.CARRY:
    pl = D.plan("kept-v4-" + n_)
    for (x, y, z), (k, fc) in c_.items():
        if k == "air" or y >= 58 or not (244 <= x <= 292 and 240 <= z <= 296) or V[y - Y0, z - Z0, x - X0]: continue
        back += put(pl, x, y, z, k, fc)
print("bio circle blocks put back", back)

# ---------------------------------------------------------------- Prism Lab: its roof opens under the glass field, with a marble frame up to the floor, so one sheet of glass is all there is between the two rooms
lab_ = D.plans.index("building-21-prism-lab"); r42 = V[I_(42)]; rf = P[I_(42)] == lab_; soft = np.isin(r42, [D.ix["lib|quark:basalt|1"], D.ix["lib|minecraft:stained_glass|3"]])
sky = rf & OP & soft & (ZZ >= 276) & (ZZ <= 286); rim_ = rf & nd.binary_dilation(sky, SQ) & ~sky; mq = next(v for v in np.unique(r42[rf]) if v and D.info[D.pal[v]][:2] == ("quark:marble", 1))
V[I_(42)][sky] = 0; P[I_(42)][sky] = 0; F[I_(42)][sky] = 0; V[I_(42)][rim_ & soft] = mq; F[I_(42)][rim_ & soft] = 0
fr = sum(put(lab_, x, 43, z, "lib|minecraft:sea_lantern|0" if (x % 4 == 0 and z in (275, 287)) or (z % 4 == 1 and x in (263, 281)) else D.pal[mq]) for x, z in cells(rim_)); 
for x, z in ((272, 277), (272, 285), (266, 281), (278, 281)): assert P[I_(35), z - Z0, x - X0] == lab_; V[I_(35), z - Z0, x - X0] = D.ix["lib|minecraft:sea_lantern|0"]      # four lights in the lab's floor, seen through the glass
print("lab roof opened", int(sky.sum()), "frame", int(rim_.sum()), "upstand", fr)

# ---------------------------------------------------------------- dig: rock in the new room, and rock hanging right below the glass
glass44 = (P[i2] == p5) & np.isin(V[i2], [D.ix["shale"]])
dig = np.zeros_like(nat); dig[I_(45):I_(53)] = LOW; dig[I_(53):I_(58)] = MID; dig[I_(36):I_(44)] = nd.binary_dilation(glass44, SQ)
dig &= nat & solid_now & ~keep & ~near_water & (V == 0); n0 = 0
for i, j, l in np.argwhere(dig): n0 += put(p0, l + X0, i + Y0, j + Z0, "air")
print("to dig", n0, "left standing inside", int((VOL & (YY < 58) & solid_now & (V == 0) & nat).sum()))

# ---------------------------------------------------------------- bookkeeping
a = IN[2]; a["path"] = (a["path"] & ~LOW) | path; a["C"] = (a["C"] & ~LOW) | pmid; a["garden"] = a["garden"] & ~LOW; a["plot"] = (a["plot"] & ~LOW) | (LOW & ~path)
m = P[i2] == i2p; a["path"] = (a["path"] & (m | LOW)) | (m & box2(270, 274, 295, 302))
HALL = dict(LOW=LOW, MID=MID, wl=wl, wm=wm, li=li, mi=mi, OP=OP, ring=ring, path=path, pth=pth, deck=deck, hole=hole, beds=[bedSW, bedSE], new1=new1, moved=moved, old2=old2, sky=sky, skyrim=rim_)
arb = dict(Q["arb"]); arb.update(pad=int(li.sum()), glass=int((glass44 & OP).sum()), glass_all=int(glass44.sum()), gallery=int((deck & ~pth).sum()), room=[int(li.sum()), 13])
np.savez_compressed("design.npz", V=V, P=P, F=F)
Q.update(pal=D.pal, info=D.info, plans=D.plans, meta=D.meta, INFO=IN, arb=arb, hall=HALL); pickle.dump(Q, open("design.pkl", "wb"))
if __name__ == "__main__":
    print("room cells", int(li.sum()), "glass", int(glass44.sum()), "in the middle", int((glass44 & OP).sum()), "new floor 1 cells", len(new1), "path moved", len(moved))
    for p in (p0, p1, p2, p3, p4, p5, p6, p7): print(D.plans[p], int((P == p).sum()))
