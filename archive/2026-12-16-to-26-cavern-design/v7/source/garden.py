"""Version 7: every garden is planted again with mod trees, flowers, rocks, lights and garden rooms. Floors, paths, plots and buildings stay as in version 6."""
import math, pickle, random, sys
import numpy as np
from collections import Counter, deque
from base import *
from flora import NEW
import assets as A
import arbor

Q = pickle.load(open("../v6/design.pkl", "rb")); Zd = np.load("../v6/design.npz")
D = Design(); D.V, D.P, D.F = Zd["V"].copy(), Zd["P"].copy(), Zd["F"].copy()
D.pal, D.info, D.plans, D.meta = list(Q["pal"]), dict(Q["info"]), list(Q["plans"]), dict(Q["meta"]); D.ix = {k: i for i, k in enumerate(D.pal)}
for k, v in NEW.items():
    D.info[k] = v[:5]
    if k not in D.ix: D.ix[k] = len(D.pal); D.pal.append(k)
V, P = D.V, D.P; IN = Q["INFO"]; put = D.put
SQ = np.ones((3, 3), bool); CR = nd.generate_binary_structure(2, 1)
ROCK = nd.binary_opening(nat, np.ones((1, 3, 3), bool)) | keep | near_water | (nat & real_water)
VEG = {D.ix[k] for k in ("log", "leaf", "leaf2", "leaf3", "fl_white", "fl_blue", "fl_purple", "fl_red", "fl_yellow", "fern") if k in D.ix}
GROUND = {D.ix[k] for k in ("grass", "warm", "slate")}
FLOORTOP = {53: 1, 44: 2, 35: 3, 26: 4}
JJ, LL = np.mgrid[0:N, 0:N]


def noise(seed, s):
    a = nd.gaussian_filter(np.random.default_rng(seed).random((N, N)), s, mode="wrap"); r = a.ravel().argsort().argsort().reshape(a.shape) / (N * N); return r


def head(f):
    y = FL[f][0]; h = np.zeros((N, N), int); alive = np.ones((N, N), bool)
    for k in range(1, 44):
        i = y + k - Y0
        if i >= NY: break
        alive &= ~(ROCK[i] | (V[i] > 0)); h[alive] = k
        if y + k in FLOORTOP: alive &= ~IN[FLOORTOP[y + k]]["M"]
    return h


THEME = {
 "clipped": dict(trees=["silver", "ball"], mat=["grassy", "fern"], drift=["bluebell", "my_whi", "my_cya", "lilyv"], glow=["gl_cya", "gl_whi"], ground=["grass", "vivid"], shrub="hedgeb", rock="livrock", carpet="carpg", lamp="paperl"),
 "autumn": dict(trees=["autumn", "autumn", "maple"], mat=["grassy", "deadb"], drift=["my_ora", "my_red", "my_yel", "fl_red"], glow=["gl_ora", "sh_ora"], ground=["grass", "podzol", "coarse"], shrub="berryr", rock="slate", carpet="carpg", lamp="blazel"),
 "stroll": dict(trees=["sakura", "pine", "maple", "pine", "sakura"], mat=["fern", "grassy"], drift=["my_pin", "fl_white", "my_yel", "lilyv"], glow=["gl_yel", "gl_pin"], ground=["grass", "vivid", "moss"], shrub="hedge", rock="slate", carpet="carpd", lamp="paperl"),
 "wood": dict(trees=["canopy", "canopy", "rainbow", "willow"], mat=["fern", "shadeg"], drift=["my_lim", "my_pur", "cornfl", "my_whi"], glow=["gl_lim", "sh_lim", "gl_whi"], ground=["podzol", "grass", "vivid"], shrub="berryb", rock="moss", carpet="carpd", lamp="firefly"),
 "slime": dict(trees=["slimeb", "slimep", "slimeb"], mat=["fern", "soggyg"], drift=["my_pur", "my_lbl", "my_lim", "ae_pur"], glow=["gl_pur", "sh_pur", "gl_lim"], ground=["vivid", "grass", "mycel"], shrub="berryb", rock="bluer", carpet="carpd", lamp="firefly"),
 "redwood": dict(trees=["redwood", "fir", "fir", "redwood"], mat=["fern", "fern", "shadeg"], drift=["lilyv", "bluebell", "fl_white", "my_whi"], glow=["sh_blu", "gl_whi"], ground=["podzol", "grass", "moss", "podzol"], shrub="berryb", rock="moss", carpet="carpd", lamp="firefly"),
 "reef": dict(trees=["palm", "palm", "fruit"], mat=["grassy", "fern"], drift=["my_ora", "my_pin", "my_yel", "fl_blue"], glow=["gl_ora", "gl_lbl"], ground=["sand", "sand", "grass"], shrub="hedge", rock="qlime", carpet="carpg", lamp="paperl"),
 "orchard": dict(trees=["fruit", "fruit", "maple"], mat=["grassy", "fern"], drift=["cotton", "barley", "fl_yellow", "my_red"], glow=["gl_yel", "gl_ora"], ground=["grass", "goldg", "grass"], shrub="berryr", rock="qlime", carpet="carpg", lamp="paperl"),
 "aether": dict(trees=["golden", "crystal", "silver", "crystal"], mat=["grassy", "feather"], drift=["ae_whi", "ae_pur", "my_lbl", "my_whi"], glow=["gl_lbl", "gl_pur"], ground=["aegrass", "grass", "aegrass"], shrub="hedgeb", rock="livrock", carpet="carpg", lamp="firefly"),
}
for t in THEME.values(): t["mat"] = [k for k in t["mat"] if k != "feather"] or ["fern"]


def theme(f, x, z):
    if f == 1: return "clipped"
    if f == 2: return "autumn"
    if f == 3: return "stroll"
    b = math.degrees(math.atan2(x - CX, -(z - CZ))) % 360          # compass bearing from the centre, 0 = north
    b += 9 * math.sin(math.hypot(x - CX, z - CZ) / 17)              # soft borders
    b %= 360
    if f == 4: return "slime" if 200 <= b < 320 else "wood"
    return "redwood" if b >= 315 or b < 50 else "reef" if b < 140 else "orchard" if b < 225 else "aether"


# ------------------------------------------------------------------ trees: {(dx, h, dz): key}
def disc(r):
    n = int(r + 1); return [(x, z, math.hypot(x, z)) for x in range(-n, n + 1) for z in range(-n, n + 1) if math.hypot(x, z) <= r]


def blob(t, cx, cy, cz, r, k, rg, sq=1.0, rag=0.7):
    for x, z, d in disc(r):
        for h in range(-int(r) - 1, int(r) + 2):
            if math.sqrt(d * d + (h * sq) ** 2) <= r - rg.random() * rag: t.setdefault((cx + x, cy + h, cz + z), k)


def tree(kd, rg, room):
    t = {}; R = 3
    if kd == "ball":
        for h in (1, 2): t[0, h, 0] = "sillog"                     # clipped standard: a 3-wide block with a cap
        for p, q, d in disc(1.5):
            for h in (3, 4, 5): t.setdefault((p, h, q), "silleaf")
            if d <= 1: t.setdefault((p, 6, q), "silleaf")
        R = 2
    elif kd in ("silver", "maple"):
        lo, le = ("sillog", "silleaf") if kd == "silver" else ("maplog", "mapleaf"); H = min(rg.choice([5, 6, 7]), room - 3)
        if H < 3: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = lo
        r = 2.4 if H < 5 else 3.1; blob(t, 0, H, 0, r, le, rg, 1.15); blob(t, rg.choice([-1, 1]), H - 1, rg.choice([-1, 1]), r - .7, le, rg, 1.2); R = 3.4
    elif kd == "autumn":
        le = rg.choice(["redaut", "oraaut", "yelaut", "oraaut", "broaut"]); H = min(rg.choice([4, 5, 6, 7]), room - 3)
        if H < 3: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = "log"
        blob(t, 0, H, 0, 2.2 if H < 5 else 2.9, le, rg, 0.95); R = 3
        for x, z, d in disc(3.4):
            if d > .5 and rg.random() < .3: t.setdefault((x, 1, z), "carpg")
    elif kd == "sakura":
        H = min(rg.choice([5, 6]), room - 3)
        if H < 4: return None, 0
        x = z = 0; dx, dz = rg.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
        for h in range(1, H + 1):
            t[x, h, z] = "saklog"
            if h in (2, 4): x += dx; z += dz; t[x, h, z] = "saklog"
        for (ax, az) in ((dz + 2 * dx, dx + 2 * dz), (-dz - dx, -dx - dz), (0, 0)): blob(t, x + ax, H + (0 if ax or az else 1), z + az, 2.7, "sakleaf", rg, 1.9)
        for (px, h, pz) in list(t):
            if t[px, h, pz] == "sakleaf" and (px, h - 1, pz) not in t and h > 4 and rg.random() < .28:
                for q in range(1, rg.choice([2, 3])): t.setdefault((px, h - q, pz), "sakleaf")
        R = 5
    elif kd == "pine":                                              # niwaki pine: flat pads on a bent trunk
        H = min(rg.choice([5, 6, 7, 8]), room - 2)
        if H < 4: return None, 0
        x = z = 0; dx, dz = rg.choice([(1, 0), (-1, 0), (0, 1), (0, -1)]); s = 1
        for h in range(1, H + 1):
            t[x, h, z] = "firlog"
            if h in (2, 4, 6):
                for p, q, d in disc(1.9): t.setdefault((x + dx * 2 * s + dz + p, h + 1, z + dz * 2 * s + dx + q), "firleaf")
                x += dx * s; z += dz * s; t[x, h, z] = "firlog"; s = -s
        for p, q, d in disc(2.3): t.setdefault((x + p, H + 1, z + q), "firleaf")
        for p, q, d in disc(1.2): t.setdefault((x + p, H + 2, z + q), "firleaf")
        R = 4
    elif kd in ("fir", "redwood"):
        big = kd == "redwood"; H = min(rg.randint(17, 26) if big else rg.randint(9, 15), room - 2)
        if H < (13 if big else 7): return (None, 0) if not big else tree("fir", rg, room)
        for h in range(1, H + 1):
            if big:
                for (p, q, k) in ((0, 0, "redlog2"), (1, 0, "redlog3"), (0, 1, "redlog1"), (1, 1, "redlog4")): t[p, h, q] = k
            else: t[0, h, 0] = "firlog"
        if big:
            for (p, q) in ((-1, 0), (2, 1), (0, 2), (1, -1), (-1, 1), (2, 0)):
                if rg.random() < .6: t[p, 1, q] = "redlog1"
        base = int(H * (.42 if big else .22)); le = "redleaf" if big else "firleaf"; o = .5 if big else 0
        for h in range(base, H + 3):
            u = (H + 2 - h) / (H + 2 - base); r = (4.3 if big else 3.4) * u ** .75 * (1 if (h - base) % 3 == 0 else .72 if (h - base) % 3 == 1 else .5) + (.6 if big else .2)
            for p in range(-5, 7):
                for q in range(-5, 7):
                    d = math.hypot(p - o, q - o)
                    if d <= (max(r - rg.random() * .5, 2.2 if big else 1.05) if h <= H else .3 + o * 1.2): t.setdefault((p, h, q), le)
        R = 5 if big else 3.6
    elif kd == "canopy":                                            # tall bare trunk under wide flat plates
        H = min(rg.randint(10, 16), room - 3)
        if H < 7: return tree("rainbow", rg, room)
        for h in range(1, H + 1): t[0, h, 0] = "canlog"
        for (p, q) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if rg.random() < .8: t[p, 1, q] = "canlog"
        for n_, (hh, r) in enumerate(((H - 4, 3.0), (H, 4.6), (H + 1, 3.2))):
            a = rg.uniform(0, 6.28); ox, oz = (round(2.4 * math.cos(a)), round(2.4 * math.sin(a))) if n_ == 0 else (0, 0)
            for p, q, d in disc(r):
                if d <= r - rg.random() * .6: t.setdefault((ox + p, hh, oz + q), "canleaf")
            if n_ == 0: t[ox // 2, hh - 1, oz // 2] = "canlog"
        if rg.random() < .6: a = rg.choice([(1, 0), (-1, 0), (0, 1), (0, -1)]); t[a[0], 4, a[1]] = "firefly"
        R = 4.8
    elif kd == "rainbow":
        H = min(rg.choice([5, 6, 7]), room - 4)
        if H < 4: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = "twilog"
        s = {}; blob(s, 0, H + 1, 0, 3.4, "x", rg, 1.05)
        for (p, h, q) in s: t.setdefault((p, h, q), ("rb1", "rb2", "rb3")[int((p + h * 1.3 + q * .6 + 20) // 2.3) % 3])
        R = 3.8
    elif kd == "willow":
        H = min(rg.choice([6, 7]), room - 3)
        if H < 5: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = "wilog"
        for p, q, d in disc(3.9):
            for h in (0, 1, 2):
                if d <= 3.9 - h * .9: t.setdefault((p, H + h, q), "wileaf")
            if 2.2 < d and rg.random() < .62:
                for h in range(1, rg.randint(2, H - 1)): t.setdefault((p, H - h, q), "wileaf")
        R = 4.2
    elif kd in ("slimeb", "slimep"):
        H = min(rg.randint(6, 10), room - 4)
        if H < 4: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = "slimlog"
        le = "sliblue" if kd == "slimeb" else "slipurp"
        for h, r in ((0, 3.6), (1, 3.2), (2, 2.4), (3, 1.2)):
            for p, q, d in disc(r):
                if abs(p) + abs(q) <= r * 1.35: t.setdefault((p, H + h, q), le)
        for (p, q) in ((3, 0), (-3, 0), (0, 3), (0, -3), (2, 2), (-2, -2), (2, -2), (-2, 2)):
            for h in range(1, rg.choice([2, 3, 4])): t.setdefault((p, H - h, q), le)
        R = 3.8
    elif kd in ("golden", "crystal"):
        lo, le = ("golog", "golleaf") if kd == "golden" else ("aelog", "cryleaf"); H = min(rg.choice([5, 6, 7, 9]), room - 4)
        if H < 4: return None, 0
        for h in range(1, H + 1): t[0, h, 0] = lo
        if kd == "golden":
            blob(t, 0, H + 1, 0, 3.7, le, rg, 1.1)
            for (p, q) in ((2, 0), (-2, 0), (0, 2), (0, -2)): t[p, H - 1, q] = lo
        else:
            for h in range(3, H + 4):
                r = (H + 4 - h) * .62 if h % 2 else (H + 4 - h) * .36
                for p, q, d in disc(min(r, 2.9)): t.setdefault((p, h, q), le)
        R = 3.8 if kd == "golden" else 3
    elif kd == "palm":
        H = min(rg.randint(7, 11), room - 3)
        if H < 5: return None, 0
        dx, dz = rg.choice([(1, 0), (-1, 0), (0, 1), (0, -1)]); x = z = 0
        for h in range(1, H + 1):
            t[x, h, z] = "palog"
            if h in (H // 3 + 1, 2 * H // 3 + 1): x += dx; z += dz; t[x, h, z] = "palog"
        t[x, H + 1, z] = "paleaf"
        for a in range(8):
            c, s = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)][a]; L = 4 if a % 2 == 0 else 3
            for q in range(1, L + 1): t.setdefault((x + c * q, H + 1 - (q > 2) - (q > 3), z + s * q), "paleaf")
        R = 4
    elif kd == "fruit":
        H = min(4, room - 3)
        if H < 3: return None, 0
        fr = rg.choice(["fr_red", "fr_ora", "fr_yel", "fr_pea", "fr_plu"])
        for h in range(1, H + 1): t[0, h, 0] = "log"
        for h, r in ((0, 2.5), (1, 2.2), (2, 1.2)):
            for p, q, d in disc(r): t.setdefault((p, H + h, q), "leaf")
        for p, q, d in disc(2.3):
            if d > .9 and rg.random() < .42: t.setdefault((p, H - 1, q), fr)
        R = 2.8
    return t, R


# ------------------------------------------------------------------ one floor
FOUND = Counter(); ROOMS = {}


def dress(f):
    rg = random.Random(700 + f); y = FL[f][0]; J = IN[f]; G = J["garden"].copy(); path = J["path"]; W_ = J["W"]; M = J["M"]
    pg = D.plan(f"floor-{f}-3-gardens"); pt = D.plan(f"floor-{f}-6-trees-and-flowers", f"Floor {f}: trees and flowers", kind="planting", floor=f); pd = D.plan(f"floor-{f}-7-garden-rooms", f"Floor {f}: garden rooms, seats and lamps", kind="decor", floor=f)
    iy = y - Y0; old = V.copy(); mg = P == pg
    # clear the old planting, keep ponds, pavilions and gates
    up = mg.copy(); up[:iy + 1] = False; V[up] = 0; P[up] = 0; D.F[up] = 0
    taken = np.zeros((N, N), bool); spec = []
    for nm, x, z in [(a, int(b), int(c)) for a, b, c in Q["stats"][f]["special"]]:
        spec.append((nm, x, z))
        if nm == "pond": continue
        mk = {"teahouse": A.teahouse, "amphitheatre": A.amphitheatre, "climatron": lambda: A.climatron(10), "moon gate": A.moongate}[nm]; best = None
        for q in range(4):
            c = mk().turn(q).c; ok = sum(1 for (dx, h, dz), (k, _) in c.items() if 0 <= y + h - Y0 < NY and k in D.ix and old[y + h - Y0, z + dz - Z0, x + dx - X0] == D.ix[k] and h > 0)
            if best is None or ok > best[0]: best = (ok, c)
        fl = THEME[theme(f, x, z)]["drift"]
        for (dx, h, dz), (k, fc) in best[1].items():
            if h > 0 and k != "air" and mg[y + h - Y0, z + dz - Z0, x + dx - X0]: put(pg, x + dx, y + h, z + dz, rg.choice(fl[:2]) if k == "flower" else k, FC[fc])
            if h <= 1: taken[z + dz - Z0, x + dx - X0] = True
    pond = mg[iy] & (V[iy] == D.ix["water"]); G &= mg[iy]
    G &= ~pond; taken |= G & ~np.isin(V[iy], list(GROUND))           # stepping paths to doors
    ceil = head(f); dG = nd.distance_transform_edt(G | pond); dP = nd.distance_transform_edt(~path); n1, n2, n3 = noise(90 + f, 7), noise(190 + f, 3.2), noise(290 + f, 14)
    TH = np.empty((N, N), object)
    for j, l in np.argwhere(G | pond): TH[j, l] = theme(f, l + X0, j + Z0)
    rooms = ROOMS[f] = []
    gset = lambda j, l, k: (V.__setitem__((iy, j, l), D.key(k)), P.__setitem__((iy, j, l), pg))      # swap a garden floor block
    free = lambda j, l, h=1: G[j, l] and not taken[j, l] and V[iy + h, j, l] == 0 and not solid_now[iy + h, j, l] and not keep[iy + h, j, l]

    def spots(R, need, sep=26, only=None, sq=False):
        m = G & ~taken
        m = nd.minimum_filter(m, size=sq if isinstance(sq, tuple) else 2 * R + 1) if sq else nd.distance_transform_edt(m) > R
        m &= nd.minimum_filter(ceil, size=2 * R + 1) >= need; c = np.argwhere(m); rg.shuffle(c := [tuple(q) for q in c]); out = []
        for j, l in c:
            if only and theme(f, l + X0, j + Z0) not in only: continue
            if any(math.hypot(j - r[2] + Z0, l - r[1] + X0) < sep for r in rooms): continue
            yield j, l

    def room(nm, j, l, R, cells, ground=None):
        """write an asset if every cell of it is free; h 0 swaps the garden floor"""
        for (dx, h, dz), k in cells.items():
            a, b, i = j + dz, l + dx, iy + h
            if h < 0: continue
            if h == 0:
                if not G[a, b]: return False
            elif i >= NY or V[i, a, b] or keep[i, a, b] or near_water[i, a, b] or solid_now[i, a, b]: return False
        for (dx, h, dz), k in cells.items():
            fc = 0
            if isinstance(k, tuple): k, fc = k
            if h == 0: gset(j + dz, l + dx, k)
            else: put(pd, l + dx + X0, y + h, j + dz + Z0, k, fc)
            if h <= 2: taken[j + dz, l + dx] = True
        rooms.append((nm, int(l + X0), int(j + Z0), R)); return True

    # ------------ garden rooms
    def supertree(H):
        t = {}
        for h in range(1, H + 1):
            for x, z, d in disc(1.6):
                if d < .8: continue                                 # hollow middle for pipes and cables
                t[x, h, z] = ("light" if h % 5 == 0 else "marble") if (x == 0 or z == 0) else rg.choice(["leaf", "eucleaf", "slipurp", "leaf3", "leaf"])
        for q, (r0, h) in enumerate(((2.2, H - 3), (3.1, H - 2), (4.2, H - 1), (5.4, H))):
            for x, z, d in disc(r0 + .5):
                an = (math.degrees(math.atan2(z, x)) % 30); 
                if d > r0 - 1 and min(an, 30 - an) * d / 57.3 < .62: t.setdefault((x, h, z), "basalt" if q < 3 else "marble")
        for x, z, d in disc(6.0):
            an = (math.degrees(math.atan2(z, x)) % 30)
            if 5.1 < d: t[x, H + 1, z] = "light" if min(an, 30 - an) * d / 57.3 < .5 else "marble"
            elif abs(d - 3.2) < .5: t[x, H + 1, z] = "marble"
            elif min(an, 30 - an) * d / 57.3 < .5: t[x, H + 1, z] = "basalt"
            elif d < 2.6: t[x, H + 1, z] = "dglass"
        for x, z, d in disc(2.9):
            if 1.7 < d: t[x, 0, z] = "slate" if d > 2.4 else "livrock"
        return t
    ns = {4: 2, 5: 5}.get(f, 0); got = 0
    if ns:
        for j, l in spots(4, 14, 17 if f == 5 else 40):
            if got and f == 5 and math.hypot(j + Z0 - rooms[0][2], l + X0 - rooms[0][1]) > 75 and got < 3: continue
            H = min(int(ceil[max(0, j - 6):j + 7, max(0, l - 6):l + 7].min()) - 2, rg.randint(13, 19))
            if H < 11: continue
            if room("Supertree", j, l, 4, supertree(H)): got += 1
            if got >= ns: break

    # ------------ blossom tunnels over the wandering paths
    tn = {2: 1, 3: 3, 4: 3, 5: 6}.get(f, 0); LV = {"stroll": ("sakleaf", "sakleaf"), "autumn": ("oraaut", "redaut"), "wood": ("leaf", "canleaf"), "slime": ("slipurp", "sliblue"), "redwood": ("eucleaf", "leaf"), "reef": ("paleaf", "eucleaf"), "orchard": ("leaf", "slipurp"), "aether": ("slipurp", "sakleaf"), "clipped": ("silleaf", "silleaf")}
    gf = nd.uniform_filter((G | pond).astype(float), 11); cand = [tuple(q) for q in np.argwhere(W_ & (gf > .34))]; rg.shuffle(cand); tun = []
    for s in cand:
        if tn == 0: break
        if any(math.hypot(s[0] - a, s[1] - b) < 38 for a, b in tun) or any(math.hypot(s[0] + Z0 - r[2], s[1] + X0 - r[1]) < 12 for r in rooms): continue
        q = deque([(s, 0)]); seen = {s}
        while q:
            (a, b), d = q.popleft()
            if d >= 9: continue
            for p in (-1, 0, 1):
                for r in (-1, 0, 1):
                    c = (a + p, b + r)
                    if c not in seen and W_[c]: seen.add(c); q.append((c, d + 1))
        if not 15 <= len(seen) <= 32: continue
        line = np.ones((N, N), bool); line[tuple(np.array(list(seen)).T)] = False; sl = (slice(max(0, s[0] - 14), s[0] + 15), slice(max(0, s[1] - 14), s[1] + 15)); dl = nd.distance_transform_edt(line[sl]); jj, ll = JJ[sl], LL[sl]
        zone = dl < 3.3
        if (ceil[sl][zone] < 6).any() or (~(path | G | pond)[sl][zone]).any() or taken[sl][zone & ~path[sl]].any() or (V[iy + 1:iy + 7][:, sl[0], sl[1]][:, zone] > 0).any(): continue
        a1, a2 = LV[theme(f, s[1] + X0, s[0] + Z0)]
        for j, l, d in zip(jj[zone], ll[zone], dl[zone]):
            post = 2.6 <= d and (j * 2 + l * 3) % 7 == 0 and G[j, l]
            if post:
                for h in (1, 2, 3, 4): put(pd, l + X0, y + h, j + Z0, "marble")
                taken[j, l] = True
            if d >= 2: put(pd, l + X0, y + 4, j + Z0, a1 if rg.random() < .8 else a2)
            else: put(pd, l + X0, y + 5, j + Z0, "marble" if (j + l) % 6 == 0 else a1 if rg.random() < .75 else a2)
            if d < 2 and rg.random() < .30: put(pd, l + X0, y + 4, j + Z0, a2 if rg.random() < .5 else a1)
            if d >= 2 and rg.random() < .35: put(pd, l + X0, y + 3, j + Z0, a1)
            if d >= 2.6 and not post and G[j, l]: taken[j, l] = True; gset(j, l, "podzol"); put(pt, l + X0, y + 1, j + Z0, rg.choice(THEME[theme(f, l + X0, j + Z0)]["glow"]) if rg.random() < .3 else "fern")
        tun.append(s); tn -= 1; rooms.append(("Blossom tunnel", int(s[1] + X0), int(s[0] + Z0), 9))
    ceil = head(f)

    def maze(n):
        m = np.ones((n, n), bool); st = [(1, 1)]; m[1, 1] = False
        while st:
            a, b = st[-1]; o = [(a + p, b + q, a + p // 2, b + q // 2) for p, q in ((2, 0), (-2, 0), (0, 2), (0, -2)) if 0 < a + p < n - 1 and 0 < b + q < n - 1 and m[a + p, b + q]]
            if not o: st.pop(); continue
            c = rg.choice(o); m[c[2], c[3]] = m[c[0], c[1]] = False; st.append((c[0], c[1]))
        m[0, 1] = m[n - 1, n - 2] = False; c = n // 2; m[c - 1:c + 2, c - 1:c + 2] = False; return m
    for n in ({3: (13,), 4: (13,), 5: (17, 15, 13)}.get(f, ())):
        done = False
        for j, l in spots(n // 2, 4, 22, None, True):
            m = maze(n); t = {}
            for a in range(n):
                for b in range(n):
                    p, q = b - n // 2, a - n // 2; t[p, 0, q] = "grass" if m[a, b] else "gravel"
                    if m[a, b]: t[p, 1, q] = t[p, 2, q] = "hedge"
            t[0, 0, 0] = "warm"; t[0, 1, 0] = "birdb"
            if room("Hedge maze", j, l, n // 2 + 1, t): done = True; break
        if done: break

    def dry(R):
        t = {}; rk = [(-R * .35, -R * .2, 1.9, 3), (R * .4, R * .15, 1.4, 2), (-R * .05, R * .5, 1.0, 1)]
        for x, z, d in disc(R):
            e = min(math.hypot(x - a, z - b) - r for a, b, r, _ in rk)
            t[x, 0, z] = "slate" if d > R - .9 else "moss" if e < .9 else ("dior" if int(e * 1.0) % 2 == 0 else "pale")
            for a, b, r, h in rk:
                q = math.hypot(x - a, z - b)
                for u in range(1, h + 1):
                    if q < r - (u - 1) * .55: t[x, u, z] = "bluer" if f == 5 else "basalt" if (x + z + u) % 4 else "slate"
        t[int(R * .55), 1, -int(R * .6)] = "slate"; t[int(R * .55), 2, -int(R * .6)] = "post"; t[int(R * .55), 3, -int(R * .6)] = "paperl"
        return t
    for want, R in {3: ((2, 6), (1, 5)), 4: ((1, 5),), 5: ((2, 6),)}.get(f, ()):
        for j, l in spots(R, 5, 24):
            if room("Raked stone garden", j, l, R, dry(R)): want -= 1
            if want <= 0: break

    def bunker(nx, nz):
        t = {}; pl = [("fern", "podzol"), ("my_red", "coarse"), ("barley", "goldg"), ("gl_lbl", "vivid"), ("cotton", "grass"), ("gl_pur", "mycel")]
        for a in range(4 * nx + 1):
            for b in range(4 * nz + 1):
                p, q = a - 2 * nx, b - 2 * nz; c = (a // 4 + 3 * (b // 4)) % 6
                if a % 4 == 0 or b % 4 == 0:
                    t[p, 0, q] = "basalt"; t[p, 1, q] = "basalt"
                    t[p, 2, q] = "light" if a % 4 == 0 and b % 4 == 0 else "iplate"
                else: t[p, 0, q] = pl[c][1]; t[p, 1, q] = pl[c][0]
        return t
    want = {4: 1, 5: 2}.get(f, 0)                                     # walled beds read from above, after Duisburg's bunker gardens
    for nx, nz in ((3, 2), (2, 3), (2, 2)):
        for j, l in spots(6, 5, 24, None, (4 * nz + 1, 4 * nx + 1)) if want > 0 else ():
            if room("Bunker gardens", j, l, 7, bunker(nx, nz)): want -= 1
            if want <= 0: break

    def crystals(R):
        t = {}; ks = ["crywhi", "cryblu", "cryvio", "crycya", "crygre"]
        for x, z, d in disc(R): t[x, 0, z] = "bluer" if d < R - .8 else "slate"
        for _ in range(5 + int(R * 2)):
            a, r = rg.uniform(0, 6.28), rg.uniform(0, R - 1); x, z = round(r * math.cos(a)), round(r * math.sin(a)); H = max(1, round((R - r) * 1.2 * rg.uniform(.6, 1.3))); k = rg.choice(ks)
            for h in range(1, H + 1): t.setdefault((x, h, z), k)
            for (p, q) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if rg.random() < .5 and math.hypot(x + p, z + q) < R - .5: t.setdefault((x + p, 1, z + q), k)
        return t
    def shrooms(R):
        t = {}
        for x, z, d in disc(R): t[x, 0, z] = "mycel" if rg.random() < .85 else "podzol"
        for n_, (a, r) in enumerate([(rg.uniform(0, 6.28), 0), (0.3, R * .62), (2.4, R * .66), (4.4, R * .6)]):
            x, z = round(r * math.cos(a)), round(r * math.sin(a)); H = [7, 4, 5, 3][n_]; k = ["capblu", "cappur", "capgre", "cappur"][n_]; cr = [2.9, 1.9, 2.0, 1.5][n_]
            for h in range(1, H + 1): t[x, h, z] = "mstalk"
            for p, q, d in disc(cr):
                t.setdefault((x + p, H + 1 - (d > cr - .9), z + q), k)
        for x, z, d in disc(R):
            if R - 1.3 < d and rg.random() < .75: t.setdefault((x, 1, z), rg.choice(["sh_blu", "sh_lim", "sh_pur"]))
        return t
    for want, R, fn, nm, need, only in {4: ((2, 4, crystals, "Crystal garden", 7, None), (2, 4, shrooms, "Mushroom hollow", 10, None)), 5: ((2, 4, crystals, "Crystal garden", 7, ("aether", "redwood")), (2, 4, shrooms, "Mushroom hollow", 10, ("redwood",))), 3: ((1, 3, crystals, "Crystal garden", 6, None),)}.get(f, ()):
        for j, l in spots(R, need, 24, only):
            if room(nm, j, l, R, fn(R)): want -= 1
            if want <= 0: break

    def herb():
        t = {}; ks = ["my_pur", "fl_white", "my_lim", "berryb", "my_yel", "fern", "my_red", "lilyv"]
        for x, z, d in disc(3.6):
            a = (math.degrees(math.atan2(z, x)) % 360) / 360; top = max(1, round((1 - (d - a) / 3.6) * 3.4)) if d > .6 else 4; top = min(4, top); wall = abs(((d - a) % 1.5) - .2) < .45 or d > 3
            for h in range(1, top): t[x, h, z] = "slate" if wall else "dirt"
            t[x, top if top > 1 else 0, z] = "slate" if wall else "grass"
            if not wall: t[x, (top if top > 1 else 0) + 1, z] = ks[int(a * 8)]
        return t
    for j, l in spots(4, 6, 24, ("orchard", "stroll", "wood", "autumn")) if f >= 3 else ():
        if room("Herb spiral", j, l, 4, herb()): break

    def bees():
        t = {}
        for x, z, d in disc(3.4): t[x, 0, z] = "grass"; t[x, 1, z] = ["my_yel", "fl_white", "my_pur", "my_ora"][int(math.degrees(math.atan2(z, x)) % 360 // 90)] if 1.3 < d and (x and z) else None
        t = {k: v for k, v in t.items() if v}
        for (x, z) in ((0, 0), (2, 0), (-2, 0)): t[x, 1, z] = "post"; t[x, 2, z] = "hive"
        for (x, z) in ((0, 1), (0, 2), (0, 3), (0, -1), (0, -2), (0, -3)): t[x, 0, z] = "gravel"
        return t
    for j, l in spots(3, 5, 22, ("orchard", "wood", "stroll")) if f >= 3 else ():
        if room("Bee garden", j, l, 4, bees()): break

    def fire():
        t = {}
        for x, z, d in disc(2.7): t[x, 0, z] = "gravel" if d < 1.8 else "rusty" if f == 2 else "slate"
        t[0, 1, 0] = "campf"
        for (x, z) in ((2, 0), (-2, 0), (0, 2), (0, -2)): t[x, 1, z] = "bench"
        return t
    want = {2: 3, 3: 1, 4: 2, 5: 4}.get(f, 0)
    for j, l in spots(2, 3, 18) if want else ():
        if room("Fire circle", j, l, 3, fire()): want -= 1
        if want <= 0: break
    if f == 2:                                                       # rusted plate squares, after the Piazza Metallica
        want = 3
        for j, l in spots(2, 2, 14, None, True):
            t = {(a, 0, b): "rusty" if (a + b) % 2 == 0 else "iplate" for a in range(-2, 3) for b in range(-2, 3)}; t[0, 0, 0] = "coarse"; t[0, 1, 0] = "brazier"
            for (a, b) in ((-2, -2), (2, 2), (-2, 2), (2, -2)): t[a, 0, b] = "coarse"; t[a, 1, b] = "gl_ora"
            if room("Rusted plate court", j, l, 3, t): want -= 1
            if want <= 0: break

    # ------------ ponds
    lab, n = nd.label(pond, SQ)
    for k in range(1, n + 1):
        m = lab == k; c = np.argwhere(m); th = theme(f, c[:, 1].mean() + X0, c[:, 0].mean() + Z0)
        dm = nd.distance_transform_edt(m)
        for j, l in c:
            if th == "reef" and y - 1 >= Y0 and P[iy - 1, j, l] == pg: V[iy - 1, j, l] = D.key("light" if rg.random() < .12 else rg.choice(["corb", "corp", "cory", "corv", "sand"]))
            if rg.random() < .11 and dm[j, l] >= 1: put(pt, l + X0, y + 1, j + Z0, "lilypad")
        j, l = c[np.argmax(dm[c[:, 0], c[:, 1]])]
        if dm[j, l] >= 2.2:                                          # a lantern islet with stepping stones to it
            for p, q, d in disc(1.1): gset(j + q, l + p, "moss" if d else "slate"); V[iy + 1, j + q, l + p] = 0
            for h, kk in ((1, "slate"), (2, "post"), (3, "paperl" if th != "wood" else "firefly"), (4, "slate")): put(pd, l + X0, y + h, j + Z0, kk)
            e = c[np.argmin(dP[c[:, 0], c[:, 1]])]; L = int(max(abs(e[0] - j), abs(e[1] - l)))
            for q in range(0, L + 1, 2):
                a, b = round(e[0] + (j - e[0]) * q / max(1, L)), round(e[1] + (l - e[1]) * q / max(1, L))
                if m[a, b]: gset(a, b, "slate"); V[iy + 1, a, b] = 0; P[iy + 1, a, b] = 0
        rooms.append(("Pond", int(l + X0), int(j + Z0), int(dm.max()) + 1))
        bank = G & ~taken & nd.binary_dilation(m, SQ)
        for j, l in np.argwhere(bank):
            r = rg.random()
            if r < .22: gset(j, l, "moss" if th != "reef" else "qlime")
            elif r < .40 and free(j, l) and nd.binary_dilation(m, CR)[j, l]: gset(j, l, "grass" if th != "reef" else "sand"); [put(pt, l + X0, y + h, j + Z0, "reeds") for h in range(1, rg.choice([2, 3]) + 1)]; taken[j, l] = True
            elif r < .55: gset(j, l, "vivid" if th != "reef" else "sand")
        if th not in ("reef",):
            for j, l in rg.sample([tuple(q) for q in np.argwhere(G & ~taken & (nd.distance_transform_edt(~m) < 3.2) & (dG > 1.5))] or [(0, 0)], 1):
                if j and ceil[j, l] >= 9: plant_tree("willow", j, l, f, y, iy, G, path, pt, rg, ceil, taken, tl := [])

    # ------------ low hills behind the paths
    hill = np.zeros((N, N), int)
    if f >= 3:
        flat = G & ~taken & ~nd.binary_dilation(pond | taken, iterations=2)
        dh = nd.distance_transform_edt(flat); u = np.minimum(dh - 1.5, dP - 2.6) * (.35 + .9 * n1)
        hill = np.where(flat, np.clip(np.floor(u * .62), 0, 3 if f == 5 else 2), 0).astype(int); hill = np.minimum(hill, np.maximum(0, (ceil - 5) // 3))
        for _ in range(3): hill = np.minimum(hill, nd.minimum_filter(hill, footprint=CR) + 1)

    # ------------ ground
    for j, l in np.argwhere(G & ~taken):
        x, z = l + X0, j + Z0; T = THEME[TH[j, l]]; g = T["ground"]; v = n2[j, l] * .75 + rg.random() * .25; k = g[0] if v < .55 else g[1 % len(g)] if v < .8 else g[-1]
        lamp_ = (( (x - 224) * 13 + (z - 259)) % 85) == 0
        for h in range(1, hill[j, l] + 1): put(pg, x, y + h, z, k if h == hill[j, l] else "dirt")
        if hill[j, l]: gset(j, l, "dirt")
        else: gset(j, l, k)
        if lamp_ and hill[j, l] == 0: gset(j, l, "glowc"); put(pt, x, y + 1, z, T["carpet"])
    topy = hill                                                      # planting height

    # ------------ boulders in threes
    nb = {1: 0, 2: 4, 3: 16, 4: 18, 5: 44}[f]
    for j, l in (rg.sample(c, len(c)) if (c := [tuple(q) for q in np.argwhere(G & ~taken & (dG > 2.2) & (dP > 2.2) & (ceil > 4))]) else []):
        if nb <= 0: break
        T = THEME[TH[j, l]]; cl = []
        for (a, b, r) in ((0, 0, 1.5), (rg.choice([2, -2]), rg.choice([1, -1]), 1.0), (rg.choice([1, -1]), rg.choice([2, -2]), .6)):
            for p, q, d in disc(r):
                aa, bb = j + b + q, l + a + p
                if not (0 < aa < N - 1 and 0 < bb < N - 1) or not free(aa, bb, 1 + topy[aa, bb]) or path[aa, bb]: continue
                for h in range(1, (2 if d < .6 and r > .9 else 1) + 1): cl.append((aa, bb, topy[aa, bb] + h))
        if len(cl) < 5: continue
        for aa, bb, h in cl: put(pd, bb + X0, y + h, aa + Z0, T["rock"] if rg.random() < .75 else "moss"); taken[aa, bb] = True
        nb -= 1

    # ------------ trees, tall ones away from the path
    tl = []; c = [tuple(q) for q in np.argwhere(G & ~taken & (dG > (1.0 if f == 1 else 1.8)) & ((dP > 1.8) | (f == 1)) & (ceil >= 5))]; rg.shuffle(c)
    for j, l in c:
        T = THEME[TH[j, l]]; kd = rg.choice(T["trees"]); rm = int(ceil[j, l]) - topy[j, l]
        if f == 1: kd = "ball" if rm >= 6 else None
        if not kd: continue
        plant_tree(kd, j, l, f, y, iy, G, path, pt, rg, ceil, taken, tl, topy, dens=n3[j, l], rooms=rooms)
    ntrees = len(tl)

    # ------------ seats, lamps and bird baths along the paths
    edge = [tuple(q) for q in np.argwhere(G & ~taken & (dP < 1.5) & (topy == 0))]; rg.shuffle(edge); put_ = []
    for j, l in edge:
        if any(abs(j - a) + abs(l - b) < 9 for a, b in put_) or not free(j, l) or ceil[j, l] < 4: continue
        T = THEME[TH[j, l]]; r = len(put_) % 4
        ii = next(((p, q) for p, q in ((1, 0), (-1, 0), (0, 1), (0, -1)) if path[j + p, l + q]), None)
        if ii is None: continue
        if r in (0, 2):
            put(pd, l + X0, y + 1, j + Z0, "marble"); put(pd, l + X0, y + 2, j + Z0, "post"); put(pd, l + X0, y + 3, j + Z0, T["lamp"])
        elif r == 1:
            fc = {(1, 0): 0, (0, -1): 1, (-1, 0): 2, (0, 1): 3}[ii]
            put(pd, l + X0, y + 1, j + Z0, "bench"); s_ = (0, 1) if ii[0] else (1, 0)
            for s in (1, -1):
                a, b = j + s_[0] * s, l + s_[1] * s
                if free(a, b): put(pd, b + X0, y + 1, a + Z0, "bench" if s == 1 else T["shrub"]); taken[a, b] = True
        else: put(pd, l + X0, y + 1, j + Z0, "birdb" if rg.random() < .6 else T["rock"])
        taken[j, l] = True; put_.append((j, l))

    # ------------ planting: low at the path, taller behind, drifts of one kind with scattered glow
    for j, l in np.argwhere(G & ~taken):
        h = 1 + topy[j, l]
        if not free(j, l, h): continue
        x, z = l + X0, j + Z0; T = THEME[TH[j, l]]; r = rg.random(); w1 = math.sin(x * .33 + 2.2 * math.sin(z * .19) + f); w2 = math.sin(z * .29 + 2.0 * math.sin(x * .17) + 2 * f); d = dP[j, l]; k = None
        if V[iy + topy[j, l], j, l] == D.ix["sand"] and r < .8: continue
        if d < 1.6: k = T["carpet"] if r < .30 else T["drift"][0] if r < .42 and w1 > 0 else None
        elif w1 > .55 and r < .74: k = T["drift"][1]
        elif w1 < -.62 and r < .70: k = T["drift"][2]
        elif w2 > .72 and r < .66: k = T["drift"][3]
        elif w2 < -.82 and r < .55: k = T["glow"][0]
        elif r < .035: k = rg.choice(T["glow"])
        elif r < .30: k = rg.choice(T["mat"])
        elif r < .36: k = T["carpet"]
        elif r < .375 and d > 2.4: k = T["shrub"]
        if k: put(pt, x, y + h, z, k)

    # ------------ green skirts hanging over the rim, so each floor drips onto the one below
    if f < 5:
        r = FL[f][1]; sk = {1: "silleaf", 2: "oraaut", 3: "sakleaf", 4: "leaf"}[f]
        ring = ~M & (RR > r) & (RR < r + 1.6)
        for j, l in np.argwhere(ring):
            a = math.degrees(math.atan2(l + X0 - CX, j + Z0 - CZ)); 
            if math.sin(a * r / 340 + f) + .7 * math.sin(a * r / 97 + 2 * f) < .35: continue
            if solid_now[iy - 6:iy + 2, j, l].any() or V[iy - 6:iy + 3, j, l].any() or keep[iy - 6:iy + 2, j, l].any(): continue
            for h in range(0, rg.choice([1, 2, 2, 3, 4, 5])): put(pt, l + X0, y - h, j + Z0, sk if rg.random() < .8 or f != 4 else "eucleaf")
    s = Q["stats"][f]; s["trees"] = ntrees; s["rooms"] = [r for r in rooms]; s["seats"] = len(put_); s["tree_kinds"] = dict(Counter(t[3] for t in tl))
    print(f, "trees", Counter(t[3] for t in tl).most_common(), "rooms", Counter(r[0] for r in rooms).most_common(), "seats and lamps", len(put_), "hills", int((hill > 0).sum()))


def plant_tree(kd, j, l, f, y, iy, G, path, pt, rg, ceil, taken, tl, topy=None, dens=.5, rooms=()):
    t, R = tree(kd, rg, int(ceil[j, l]) - (topy[j, l] if topy is not None else 0))
    if not t: return False
    for a, b, s, _ in tl:
        if math.hypot(j - a, l - b) < (R + s) * (.62 + .5 * dens) + .6: return False
    for nm, rx, rz, rr in rooms:
        if nm != "Blossom tunnel" and math.hypot(j + Z0 - rz, l + X0 - rx) < rr + R * (.35 if nm == "Pond" else .8): return False
    b0 = topy[j, l] if topy is not None else 0
    for (dx, h, dz), k in t.items():
        a, b, i = j + dz, l + dx, iy + h + b0
        wood = k.endswith("log") or k.startswith("redlog") or k == "slimlog"
        if wood and (not (0 <= a < N and 0 <= b < N) or i >= NY or V[i, a, b] or solid_now[i, a, b] or keep[i, a, b] or (h == 1 and not G[a, b]) or (h <= 2 and taken[a, b])): return False
    n = 0
    for (dx, h, dz), k in t.items():
        a, b, i = j + dz, l + dx, iy + h + b0
        if not (0 <= a < N and 0 <= b < N) or i >= NY or V[i, a, b] or solid_now[i, a, b]: continue
        wood = k.endswith("log") or k.startswith("redlog")
        if not wood and h + b0 <= 3 and (path[a, b] or not G[a, b]): continue
        if k == "carpg" and not G[a, b]: continue
        if put(pt, b + X0, y + h + b0, a + Z0, k): n += 1
        if h == 1 and wood: taken[a, b] = True
    # raised flat ground under the roots
    tl.append((j, l, R, kd)); return True


if __name__ == "__main__":
    for f in (1, 2, 3, 4, 5): dress(f)
    import skygarden
    skygarden.run(D, IN, Q)
    # every plant stands on ground it can live on
    soil = {D.ix[k] for k in ("grass", "vivid", "goldg", "podzol", "coarse", "dirt")}; wild = {D.ix[k] for k in ("grass", "podzol", "coarse", "dirt")}; skip = {"reeds", "lilypad"}; ch = Counter()
    for k in [k for k in D.pal[1:] if k in D.info and (D.info[k][3] in (4, 5) or k in ("berryb", "berryr")) and k not in skip and not k.startswith("sh_")]:
        ok = wild if k in ("cotton", "barley") else soil | {D.ix["aegrass"]} if k.startswith("ae_") else soil
        for i, j, l in np.argwhere(D.V == D.ix[k]):
            if D.P[i, j, l] and D.meta[D.plans[D.P[i, j, l]]]["kind"] not in ("planting", "decor") and "garden" not in D.plans[D.P[i, j, l]]: continue
            b = D.V[i - 1, j, l]
            if b in ok: continue
            if D.pal[b] in ("aegrass", "goldg", "vivid", "mycel"): D.V[i - 1, j, l] = D.ix["grass"]; ch["ground"] += 1
            else: D.V[i, j, l] = D.P[i, j, l] = 0; ch["taken out over " + (D.pal[b] or "nothing")] += 1
    print("soil", dict(ch))
    np.savez_compressed("design.npz", V=D.V, P=D.P, F=D.F)
    Q.update(pal=D.pal, info=D.info, plans=D.plans, meta=D.meta); pickle.dump(Q, open("design.pkl", "wb"))
    c = np.bincount(D.V.ravel(), minlength=len(D.pal)); print({k: int(c[D.ix[k]]) for k in NEW if c[D.ix[k]]})
