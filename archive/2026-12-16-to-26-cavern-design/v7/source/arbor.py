"""The arboretum: one glass biosphere round the rubber farm at base level, with the same shape mirrored under it.

Four plan layers: shell, upper garden, under-space, and what has to be dug out first.
Every level above y 62 has a twin the same distance below it.
"""
import math, random
import numpy as np
from base import *
import assets as A

AX, AZ, AY = 268.5, 271.0, 62
RA, RB, RC, PH, PV = 22.5, 26.0, 14.5, 2.3, 3.4
ZS = 294                                                  # flat south front along his power room
Y1, Y2 = 48, 76
FARM = (252, 286, 257, 293)                               # his hallways round the farm (x, x, z, z)
G = "lime"
yy = YY.astype(float)
rho = (np.abs((XX - AX) / RA) ** PH + np.abs((ZZ - AZ) / RB) ** PH) ** (1 / PH)


def at(y): return max(0.0, 1 - abs((y - AY) / RC) ** PV) ** (1 / PV)      # how wide the shape is at a height


INS = np.zeros((NY, N, N), bool)
for y in range(Y1, Y2 + 1): INS[y - Y0] = (rho <= at(y)) & (ZZ <= ZS)
CROSS = nd.generate_binary_structure(3, 1)
SHELL = INS & ~nd.binary_erosion(INS, CROSS)
SHELL[Y1 - Y0] = INS[Y1 - Y0]
CLIFF = (XX >= 287) & (ZZ >= 266)                         # natural rock wall on the east side stays and shows inside
lanes = np.isin(W.name[W.ID[62, Z0:Z0 + N, X0:X0 + N]], ["quark:world_stone_bricks"]) | (np.isin(W.name[W.ID[62, Z0:Z0 + N, X0:X0 + N]], ["chisel:glass"]) & (YY[0] > 0))
F1 = RR <= 37.4                                           # floor 1's circle: never cut
inner = INS & ~SHELL
CORE = other | te
farm_box = (XX >= 255) & (XX <= 285) & (ZZ >= 260) & (ZZ <= 290)
hall = (XX >= FARM[0]) & (XX <= FARM[1]) & (ZZ >= FARM[2]) & (ZZ <= FARM[3]) & ~farm_box
low = lambda y: INS[y - Y0]


def nd_near(m, j, l): return m[j - 1:j + 2, l - 1:l + 2].any()


def build(D):
    put = D.put; rng = random.Random(62)
    p0 = D.plan("arboretum-0-dig", "Arboretum: rock to dig out first", kind="arboretum", floor=7)
    p1 = D.plan("arboretum-1-shell", "Arboretum: glass shell and ribs", kind="arboretum", floor=7)
    p2 = D.plan("arboretum-2-upper", "Arboretum: garden, trees and canopy walk", kind="arboretum", floor=7)
    p3 = D.plan("arboretum-3-under", "Arboretum: the space underneath", kind="arboretum", floor=7)
    P_ = lambda m2: [(int(l) + X0, int(j) + Z0) for j, l in np.argwhere(m2)]
    # ---- openings: his hallways run through, floor 1 runs in
    door = np.zeros_like(INS)
    hl = nd.binary_dilation(lanes, iterations=1)
    for y in range(63, 67): door[y - Y0] = lanes | ((XX >= 254) & (XX <= 256) & (ZZ < 252) & (y < 66))
    for y in range(54, 58): door[y - Y0] |= F1 | (RR <= 38.4)
    # west gate on the launch floor, at the middle of the west side
    for y in range(63, 67): door[y - Y0] |= (np.abs(ZZ - 268) <= (1 if y < 66 else 0)) & (XX < 252)
    # ---- shell
    # a square grid wrapped over the glass: ribs every 8 blocks, rings at matching heights above and below
    Gx = np.abs((XX - AX) / RA) ** (PH - 1) * (rho ** 1); Gz = np.abs((ZZ - AZ) / RB) ** (PH - 1) * (rho ** 1)
    ribx, ribz = np.isin(np.abs(XX - AX), (4.5, 12.5, 20.5)), np.isin(np.abs(ZZ - AZ), (4, 12, 20))
    for i, j, l in np.argwhere(SHELL):
        y, z, x = i + Y0, j + Z0, l + X0
        if y == Y1 and INS[i + 1, j, l] and not SHELL[i + 1, j, l]: continue      # the floor of the lower half, laid below
        if door[i, j, l]: continue
        if CORE[i, j, l]: continue
        if solid_now[i, j, l] and nat[i, j, l] and (CLIFF[j, l] and y >= 57): continue
        if z == ZS and y <= 72 and solid_now[i, max(0, j - 1):j + 2, l].any() and CORE[i, max(0, j - 1):j + 2, l].any(): continue
        if abs(y - AY) <= 1: k = "light" if y == AY and (x * 3 + z * 5) % 13 == 0 else "basalt" if y == AY else "marble"
        elif z == ZS and rho[j, l] < at(y) - 0.04: k = "marble" if (x - 268) % 8 == 0 or y in (54, 70, 58) else "dglass"
        else:
            dy = abs(y - AY); flat = dy >= 12 and rho[j, l] < at(y) - 0.0
            topf = not INS[i + (1 if y > AY else -1), j, l]                       # this cell faces up (or down)
            side = not (INS[i, j, l - 1] and INS[i, j, l + 1]) or not (INS[i, j - 1, l] and INS[i, j + 1, l])
            cx, cz = bool(ribx[j, l]), bool(ribz[j, l])
            if topf and dy >= 11: k = "light" if cx and cz else "marble" if cx or cz else "dglass"
            else:
                ln = cx if Gz[j, l] >= Gx[j, l] else cz
                k = "light" if ln and dy == 5 else "marble" if ln or dy == 5 else "basalt" if dy == 9 else "dglass"
        put(p1, x, y, z, k)
    # ---- twin stairs on the north side: up to the canopy walk, down to the space below
    openf = np.zeros((N, N), bool); sf = np.zeros((N, N), bool)
    ZN = (253, 254, 255); WL = (252, 256)
    for sgn, x0 in ((-1, 267), (1, 270)):
        face_up = 4 if sgn < 0 else 3
        for k in range(1, 10):
            for z in ZN + WL:
                x = x0 + sgn * k; y = 62 + k; side = z in WL
                put(p2, x, y, z, "marble" if side else "mstair", 0 if side else face_up)
                if side: put(p2, x, y + 1, z, "marble")
                put(p2, x, y - 1, z, "marble" if side else "slate")
                sf[z - Z0, x - X0] = True
                # the twin: starts at the far end, comes down toward the middle
                xd = x0 + sgn * (10 - k) ; yd = 62 - k
                put(p3, xd, yd, z, "marble" if side else "mstair", 0 if side else face_up)
                if side: put(p3, xd, yd + 1, z, "marble")
                put(p3, xd, yd - 1, z, "marble" if side else "slate")
                if not side and yd >= 55: openf[z - Z0, xd - X0] = True
                if not side:
                    for h in (1, 2, 3): put(p3, xd, yd + h, z, "air", over=False) if solid_now[yd + h - Y0, z - Z0, xd - X0] else None
    openr = nd.binary_dilation(openf, np.ones((3, 1), bool)) & ~openf
    # ---- base level, y 62: his hallways are the ring path; gardens fill the belt up to the glass
    fl62 = inner[62 - Y0] & ~farm_box & ~hall & ~CORE[62 - Y0] & ~openf
    path62 = fl62 & (((np.abs(XX - 268.5) <= 14.5) & (ZZ < 257) & (ZZ > 251)) | ((np.abs(ZZ - 268) <= 1) & (XX < 252)) | ((XX >= 254) & (XX <= 256) & (ZZ < 252)))
    gard = fl62 & ~path62 & ~(CLIFF & nat[62 - Y0])
    trees = []
    for x, z in P_(fl62):
        j, l = z - Z0, x - X0
        if path62[j, l]:
            c = (z == 268 and x < 252) or (x in (268, 269) and 252 <= z) or (z == 254 and 247 < x) or (x == 255 and z < 254)
            k = "light" if c and (x + z) % 7 == 0 else G if c else "marble"
            put(p2, x, 62, z, k); put(p2, x, 61, z, "marble")
        elif gard[j, l]:
            put(p2, x, 62, z, "warm" if (x * 13 + z) % 53 == 0 else "grass"); put(p2, x, 61, z, "dirt"); put(p2, x, 60, z, "marble") if not solid_now[60 - Y0, j, l] else None
    for x, z in P_(openr & fl62): put(p2, x, 63, z, "marble")
    # ---- canopy walk, y 71, and its twin the gallery, y 53
    top = at(74.2); ring = (rho <= top) & (ZZ <= ZS - 2) & INS[74 - Y0]
    d_in = nd.distance_transform_edt(ring)
    can = (d_in > 0) & (d_in <= 5) & ~sf
    gap = (ZZ < 257) & (np.abs(XX - 268.5) <= 10.5)          # open above the stairs
    can &= ~gap
    bad = (CORE | keep)[70 - Y0:75 - Y0].any(0) | (CLIFF & solid_now[71 - Y0:75 - Y0].any(0))
    can &= ~bad
    lab, n = nd.label(can)
    for q in range(1, n + 1):
        if (lab == q).sum() < 60: can &= lab != q
    # land the stairs on it
    for sgn, x0 in ((-1, 267), (1, 270)):
        for x in range(x0 + sgn * 10, x0 + sgn * 15, sgn):
            for z in range(252, 257):
                if inner[71 - Y0:74 - Y0, z - Z0, x - X0].all() and not bad[z - Z0, x - X0]: can[z - Z0, x - X0] = True
    dc = nd.distance_transform_edt(np.pad(can, 1))[1:-1, 1:-1]
    for x, z in P_(can):
        j, l = z - Z0, x - X0; d = dc[j, l]
        k = G if 2 < d or (d == 2 and False) else "marble"
        if k == G and (x + z) % 7 == 0: k = "light"
        put(p2, x, 71, z, k)
        edge = d <= 1 and not (z in ZN and abs(x - 268.5) < 13)
        if edge: put(p2, x, 72, z, "leaf" if (x * 5 + z * 3) % 11 else "marble")
        if edge and rng.random() < 0.16:                       # vines hang from the edge
            for h in range(1, rng.choice([2, 3, 4])): put(p2, x, 71 - h, z, "leaf")
    # ---- trees of the arboretum
    tall = [(268, 248, "heart")]
    cand0 = [(268, 247), (252, 262), (249, 272), (288, 262)]; cand = P_(gard & nd.binary_erosion(gard | hall | path62, iterations=1)); rng.shuffle(cand); cand = cand0 + cand
    spots = []
    for x, z in cand:
        roof = 62 + next((h for h in range(1, 14) if not INS[62 + h + 1 - Y0, z - Z0, x - X0] or can[z - Z0, x - X0] and h >= 8), 13)
        if any(math.hypot(x - a, z - b) < 4.6 for a, b, _ in spots): continue
        spots.append((x, z, roof - 62))
    n_tr = 0
    for (x, z, room) in spots:
        kd = "broad" if (x, z) in cand0 and room > 10 else rng.choice(["round", "blossom", "cloud", "broad"] if room > 10 else ["round", "blossom", "cloud"])
        t = A.tree(kd, rng, room); ok = []
        for (dx, h, dz), (k, _) in t.c.items():
            i, j, l = 62 + h - Y0, z + dz - Z0, x + dx - X0
            if not inner[i, j, l] or CORE[i, j, l] or solid_now[i, j, l] or D.V[i, j, l]: 
                if k == "log": ok = None; break
                continue
            if h <= 3 and k != "log" and (path62[j, l] or hall[j, l]): continue
            if nd_near(sf, j, l) or nd_near(can, j, l) and h >= 9: continue
            ok.append((x + dx, 62 + h, z + dz, k))
        if not ok: continue
        n_tr += 1
        for q in ok: put(p2, *q)
    for x, z in P_(gard):
        if D.V[62 - Y0, z - Z0, x - X0] != D.ix["grass"] or D.V[63 - Y0, z - Z0, x - X0] or solid_now[63 - Y0, z - Z0, x - X0]: continue
        r = rng.random()
        if r < 0.34: put(p2, x, 63, z, rng.choice(["fern", "fern", "fl_white", "fl_purple", "fl_blue"]))
    # ---- the space underneath
    # sky: a lit glass ceiling at y 58, the twin of the canopy; 3 blocks above it stay free for pipes
    cl = inner[58 - Y0] & ~openf & ~CORE[58 - Y0]
    shut = np.zeros((N, N), bool)
    for x, z in P_(cl):
        j, l = z - Z0, x - X0
        if sf[j, l] and openf[max(0, j - 1):j + 2, max(0, l - 1):l + 2].any(): continue
        a, b = (x - 268) % 8, (z - 270) % 8
        k = "light" if (a, b) in ((0, 0), (4, 4)) else "marble" if a == 0 or b == 0 else "dglass"
        put(p3, x, 58, z, k)
    pit = INS[Y1 - Y0].copy(); pit &= ~nd.binary_dilation(F1, iterations=6)
    hole = nd.binary_dilation(INS[49 - Y0] & ~SHELL[49 - Y0], iterations=0) & (rho <= at(Y1) + 0.02) & ~nd.binary_dilation(F1, iterations=7)
    for x, z in P_(INS[Y1 - Y0]):
        a, b = x - 268, z - 271
        edge = SHELL[Y1 + 1 - Y0, z - Z0, x - X0]
        k = "marble" if edge or a % 12 == 0 or b % 12 == 0 else "light" if a % 12 == 6 and b % 12 == 6 else "basalt"
        put(p3, x, Y1, z, k)
    deck = inner[53 - Y0] & ~hole & ~F1 & ~nd.binary_dilation(sf & (np.abs(XX - 268.5) >= 7.5) & False, iterations=1)
    dh = nd.distance_transform_edt(~hole)
    # path: 3 wide round the opening, plus the arrival from floor 1 and the stairs
    pth = deck & (dh > 1) & (dh <= 4.5); mid = deck & (dh > 2) & (dh <= 3.5)
    ent = deck & (np.abs(ZZ - 268) <= 1) & (XX < 268) & (dh > 1); pth |= ent; mid = (mid & ~ent) | (ent & (ZZ == 268) & (dh > 2))
    nor = deck & (np.abs(XX - 268.5) <= 2) & (ZZ < 262) & (dh > 1); pth |= nor; mid |= nor & (np.abs(XX - 268.5) <= 0.5) & (dh > 2)
    mid = mid & ~(ent & (ZZ != 268))
    dw = nd.distance_transform_edt(deck)
    for x, z in P_(deck):
        j, l = z - Z0, x - X0; a, b = (x - 268) % 10, (z - 271) % 10
        if mid[j, l]: k = "light" if (x + z) % 7 == 0 else G
        elif pth[j, l] or dh[j, l] <= 1: k = "marble"
        elif dw[j, l] <= 1: k = "marble"
        else: k = "marble" if a == 5 or b == 5 else "light" if a == 0 and b == 0 else "basalt"
        put(p3, x, 53, z, k)
    # steps from the gallery to the lower floor: two flights, east and west side of the opening
    steps = set()
    for zc, sg in ((271, 1),):
        zz = np.argwhere(hole)[:, 0] + Z0; z0h, z1h = zz.min(), zz.max()
        for (zs, dz, fc) in ((z0h, 1, 1), (z1h, -1, 2)):
            for k in range(1, 5):
                for x in (267, 268, 269, 270):
                    y = 53 - k; z = zs + dz * (k - 1)
                    put(p3, x, y, z, "mstair", fc); steps.add((x, z))
                    for q in range(Y1 + 1, y): put(p3, x, q, z, "slate")
    rail = deck & (dh <= 1.01) & ~((XX >= 267) & (XX <= 270))
    for x, z in P_(rail): put(p3, x, 54, z, "marble" if (x + z) % 6 else "light")
    for x, z in P_(deck & (dw <= 1) & ~F1 & ~nd.binary_dilation(F1, iterations=2) & (dh > 3)):
        if not sf[z - Z0, x - X0] and rng.random() < 0.5: put(p3, x, 54, z, "leaf")
    # ---- what is dug, last so that it only opens cells nothing else fills: natural rock inside, never his blocks, never near the pond
    for i, j, l in np.argwhere(inner & nat & solid_now & ~keep & ~near_water):
        y = i + Y0
        if (farm_box | hall)[j, l] and y < 70: continue               # his farm's soil and floors stay
        if (58 <= y <= 62) or (CLIFF[j, l] and y >= 57): continue
        put(p0, l + X0, y, j + Z0, "air")
    global INFO
    INFO = dict(trees=n_tr, pad=int(((hole) & ~SHELL[49 - Y0]).sum()), gallery=int((deck & ~pth).sum()), upper=int(fl62.sum()), can=can, deck=deck, hole=hole, gard=gard, path62=path62, openf=openf, fl62=fl62)
    return INFO


if __name__ == "__main__":
    D = Design(); I = build(D)
    print({k: v for k, v in I.items() if not hasattr(v, "shape")}, {n: int((D.P == i).sum()) for i, n in enumerate(D.plans) if i})
    print("dig", int((D.V == D.ix["air"]).sum()))
    from PIL import Image
    cols = np.array([(D.info[k][2] or (90, 60, 60)) if k in D.info else (0, 0, 0) for k in D.pal], np.uint8)
    def show(sl):
        v = D.V[sl]; im = np.full(v.shape + (3,), 14, np.uint8); im[nat[sl]] = (84, 74, 64); im[basalt[sl]] = (50, 50, 90); im[CORE[sl]] = (210, 120, 30); im[water[sl]] = (30, 90, 190); m = v > 0; im[m] = cols[v[m]]; im[v == D.ix["air"]] = (60, 20, 40); return im
    xs, zs = slice(240 - X0, 298 - X0), slice(238 - Z0, 302 - Z0); R = []
    for ys in ((48, 49, 53, 54, 58), (61, 62, 63, 66, 69), (71, 72, 74, 75, 76)): R.append(np.concatenate([np.pad(show((y - Y0, zs, xs)), ((1, 1), (1, 1), (0, 0)), constant_values=255) for y in ys], 1))
    im = np.concatenate(R); Image.fromarray(im).resize((im.shape[1] * 5, im.shape[0] * 5), 0).save("/home/user/cavern/ref/ar1.png")
    R = [np.concatenate([np.pad(show((slice(42 - Y0, 82 - Y0), zs, x - X0))[::-1], ((1, 1), (1, 1), (0, 0)), constant_values=255) for x in q], 1) for q in ((250, 258, 263), (268, 274, 286))]
    R += [np.concatenate([np.pad(show((slice(42 - Y0, 82 - Y0), z - Z0, xs))[::-1], ((1, 1), (1, 7), (0, 0)), constant_values=255) for z in q], 1) for q in ((248, 252, 262), (270, 280, 290))]
    im = np.concatenate(R); Image.fromarray(im).resize((im.shape[1] * 7, im.shape[0] * 7), 0).save("/home/user/cavern/ref/ar2.png")
