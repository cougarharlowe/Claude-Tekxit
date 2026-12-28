from arch import *


def palace():
    R = Hall("gb05-snowflake-palace", "Cryogenic Mixer and Liquefier", name="The Snowflake Palace"); rg = R.rg
    ARM = [(math.sin(math.radians(60 * i)), math.cos(math.radians(60 * i))) for i in range(6)]
    HW = [7.4, 4.4, 4.4, 7.4, 4.4, 4.4]; LEN = [26, 26, 26, 27, 26, 26]; TW = [(27.5 * ARM[i][0], 27.5 * ARM[i][1]) for i in (1, 2, 4, 5)]
    def arm(i):
        ux, uz = ARM[i]; w = HW[i]; H0 = 12 if i % 3 else 11
        return lambda X, H, Z: (np.abs(X * uz - Z * ux) <= w + .1) & (X * ux + Z * uz >= 6) & (X * ux + Z * uz <= LEN[i] + .2) & (H <= H0 + np.maximum(0, w + .6 - np.abs(X * uz - Z * ux)) * (.95 if i % 3 else .86))
    rot = union(drum(0, 0, 15, 0, 13), ell(0, 13, 0, 15, 12)); tow = union(*(union(drum(round(a), round(b), 5, 0, 17), ell(round(a), 17, round(b), 5, 4)) for a, b in TW)); arms = union(*(arm(i) for i in range(6)))
    floor = both(union(rot, arms, tow), lambda X, H, Z: H <= 1); inside = {(x, z) for h, z, x in (np.argwhere(R.cells(floor, (-36, 36, 0, 1, -36, 36))) + [-1, -37, -37]) if h == 1}
    near = lambda x, z, n: any((x + a, z + b) in inside for a in range(-n, n + 1) for b in range(-n, n + 1) if a * a + b * b <= n * n + 1)
    # ---------------------------------------------------------------- ground: snow garden with frozen ponds, round plate, forecourt
    for x in range(-35, 36):
        for z in range(-35, 43):
            d = math.hypot(x, z); p, q, i = polarcell(x, z, 6, 30)
            if (x, z) in inside: R.put(x, 0, z, "basalt")
            elif near(x, z, 2): R.put(x, 0, z, "marble")
            elif d <= 33:
                pond = math.hypot(p - 24, q) < 4.7 and not near(x, z, 3)
                if d > 32: R.put(x, 0, z, "marble")
                elif pond: R.put(x, 0, z, "g_lblue" if not flake(p - 24, q, 4.4, br=((.5, .4),)) else "e_white"); R.put(x, -1, z, "pice" if (x + z) % 4 else "light")
                else:
                    R.put(x, 0, z, "snow"); r = rg.random()
                    if r < .10: R.put(x, 1, z, "snowl", str(rg.choice([2, 4])))
    for x in range(-17, 18):
        for z in range(27, 43):
            if (x, z) not in inside and math.hypot(x, z) > 33 or R.get(x, 0, z) is None: R.put(x, 0, z, "marble" if abs(x) == 17 or z == 42 else "basalt")
    for k in range(6):                                                                        # crystal trees between the arms
        for r, o in ((29.6, 11), (29.6, -11), (18.6, 0)):
            t = math.radians(60 * k + 30 + o); x, z = round(r * math.sin(t)), round(r * math.cos(t))
            if not near(x, z, 2 if r < 20 else 3) and not (abs(x) < 6 and z > 20): R.tree(x, z, "cryleaf" if (k + (o > 0)) % 2 else "silleaf", "sillog", 4 if r > 20 else 5, 2.3)
    # ---------------------------------------------------------------- the skin: ice and glass between white ribs, a snowflake over the dome
    TI = [(round(a), round(b)) for a, b in TW]
    def key(x, h, z):
        d = math.hypot(x, z); p, q, i = polarcell(x, z); aq = abs(q); t = math.degrees(math.atan2(x, z)) % 360
        for a, b in TI:
            e = math.hypot(x - a, z - b)
            if e <= 5.6:
                u = math.degrees(math.atan2(x - a, z - b)) % 45; rib = min(u, 45 - u) < 7
                if h == 1: return "marble"
                if h > 17: return "e_white" if e < .8 else "snbr" if rib else "g_lblue"
                if h in (9, 17): return "snbr"
                return "marble" if rib else "e_lblue" if h in (5, 13) else "g_lblue" if h not in (2, 8, 10, 16) else "pice"
        inarm = p > 13.2 and aq <= HW[i] + .7
        if not inarm:
            if h > 13:
                if d < 1.6: return "e_white"
                return "e_white" if flake(x, z, 15, w=.62) else "snbr" if h == 14 else "g_white" if d < 6 else "g_lblue"
            if h in (1, 13): return "marble"
            u = (t % 15); rib = min(u, 15 - u) * math.pi / 180 * 15 < .62
            return "marble" if rib else "snbr" if h in (2, 8, 12) else "e_lblue" if h in (5, 10) else "g_lblue"
        H0 = 12 if i % 3 else 11; end = p > LEN[i] - .9; rib = round(p) % 4 == 1
        if h == 1: return "marble"
        if h > H0 or aq < HW[i] - 1.1 and not end:                                             # steep snow roofs with bands of blue ice
            if end: return "marble"
            return "e_lblue" if aq < .75 and round(p) % 4 != 1 else "marble" if rib else ("snbr", "snbr", "pice")[round(aq) % 3]
        if end: return "marble"
        if h == H0: return "snbr"
        return "marble" if rib else "pice" if h in (2, 7, 8) else "e_lblue" if h in (4, 10) else "g_lblue"
    R.shell(union(rot, arms, tow), (-34, 34, 1, 26, -34, 34), key)
    R.solid(both(drum(0, 0, 3.2, 25, 28), lambda X, H, Z: X * X + Z * Z > 5.5), (-4, 4, 25, 28, -4, 4), lambda x, h, z: "marble" if (abs(x) == 2 and abs(z) == 2) or h in (25, 28) else "e_white")
    R.shell(ell(0, 28, 0, 3, 3), (-4, 4, 29, 32, -4, 4), lambda x, h, z: "e_lblue" if x * z == 0 else "g_lblue"); R.disc(3.2, 28, "marble", r0=2.4)
    # icicles under the eaves
    S = {p for p, v in R.c.items()}
    for (x, h, z) in sorted(S):
        k = R.get(x, h, z)
        if k in ("snbr", "marble") and 10 <= h <= 13 and (x, h - 1, z) not in S and (x, z) not in inside and rg.random() < .75:
            for q in range(1, rg.choice([2, 2, 3, 4])): R.put(x, h - q, z, "pice" if q == 1 else "pane_lblue", over=False)
    for i in range(6):                                                                        # and along the edge of the arms' roofs
        ux, uz = ARM[i]
        for p2 in range(30, int(LEN[i] * 2) - 2):
            for s in (-1, 1):
                p, q = p2 / 2, s * (HW[i] + 1.0); x, z = round(p * ux + q * uz), round(p * uz - q * ux)
                if (x, z) in inside: continue
                H0 = 12 if i % 3 else 11; R.put(x, H0, z, "snbr", over=False)
                n = (x * 7 + z * 5) % 5
                for v in range(1, n): R.put(x, H0 - v, z, "pice" if v == 1 else "pane_lblue", over=False)
    # ---------------------------------------------------------------- the front: a pointed gate of glowing ice under a snowflake window
    F = 26; FL = ["....#....", ".#..#..#.", "..#.#.#..", "#..###..#", ".#######.", "#..###..#", "..#.#.#..", ".#..#..#.", "....#...."]; FL = [q.ljust(9) for q in FL] + ["........."] * 12
    for x in range(-9, 10):
        for h in range(1, 19):
            top = 11 + max(0, 8 - abs(x)) * .86 + 1.2
            if h > top or abs(x) > 8: continue
            for z in (F, F + 1, F + 2):
                a, o = abs(x), None
                g1, g2, g3 = in_arch(x, h, 2, 1, 3, .5), in_arch(x, h, 3, 1, 3, .5), in_arch(x, h, 4, 1, 3, .5)
                if z == F: k = None if g1 else "e_lblue" if g2 else "marble"
                elif z == F + 1: k = None if g2 else "e_white" if g3 else "marble" if a >= 7 or h > top - 1.3 or in_arch(x, h, 5, 1, 3, .5) else None
                else: k = None if g3 else "marble" if in_arch(x, h, 5, 1, 3, .5) or a in (7, 8) and h <= 12 else None
                e = math.hypot(x, h - 13)
                if e < 5.4 and z == F and h > 8: k = "snbr" if e > 4.7 else "e_white" if a <= 4 and abs(h - 13) <= 4 and FL[17 - h][x + 4] == "#" else "c_blue"
                if z == F + 1 and e < 6.2 and h > 8: k = "e_lblue" if e > 5.4 and (x + h) % 2 == 0 else "marble" if e > 5.4 else None
                if k: R.put(x, h, z, k)
                elif z == F or z == F + 1: R.rm(x, h, z)
    for s in (-1, 1):
        for h in range(1, 14): R.put(s * 8, h, F + 2, "e_lblue" if h % 4 == 2 else "marble"); R.put(s * 7, h, F + 2, "marble") if h in (1, 13) else None
        R.put(s * 8, 14, F + 2, "light")
    R.clear(-1, 1, 1, 4, F - 1, F + 2)
    # ---------------------------------------------------------------- northern light: a glass ribbon that waves round the dome from tower to tower
    n = 1500; col = ["e_lime", "g_lime", "e_cyan", "g_cyan", "g_lblue", "g_purple", "g_magenta"]
    for j in range(n):
        t = 2 * math.pi * j / n; r = 23 + 4.4 * math.cos(6 * t); x, z = r * math.sin(t), r * math.cos(t); b = 21 + 1.6 * math.sin(3 * t + .6); m = 6 + round(math.sin(9 * t))
        for v in range(m): R.put(x, round(b) + v, z, col[min(6, int(v * 7 / m))], over=False)
    for a, b in TI: R.box(a, a, 21, 23, b, b, "e_white")
    # ---------------------------------------------------------------- floor and galleries
    for x in range(-15, 16):
        for z in range(-15, 16):
            d = math.hypot(x, z)
            if d <= 14.4: R.put(x, 0, z, "e_lblue" if flake(x, z, 14, w=.40, hub=0) and d > 5 else "c_white" if flake(x, z, 14, w=1.1, hub=0) and d > 5 else "basalt")
    def gal(p, q): return
    for x in range(-34, 35):
        for z in range(-34, 35):
            if (x, z) not in inside: continue
            d = math.hypot(x, z); p, q, i = polarcell(x, z); t = math.degrees(math.atan2(x, z)) % 360; aq = abs(q)
            if i % 3 and p > 13 and aq <= HW[i] - .6 and p < 24: R.put(x, 8, z, "marble" if aq > HW[i] - 1.6 else "basalt", over=False)          # upper floor of the four side arms
            elif 10.6 < d <= 14.6 and not 152 < t < 208 and 28 < t < 332:                                          # ring gallery, open toward the organ
                R.put(x, 8, z, "marble" if d < 11.6 or d > 13.8 else "basalt", over=False)
                if d < 11.6: R.put(x, 9, z, "mwall")
    for t in range(15, 360, 30):                                                              # columns under it
        if 150 < t < 210 or t < 28 or t > 332: continue
        x, z = round(11.1 * math.sin(math.radians(t))), round(11.1 * math.cos(math.radians(t))); R.column(x, z, 1, 7, "qpil"); R.put(x, 9, z, "marble"); R.put(x, 10, z, "light")
    for t in (152, 208, 28, 332):
        for r in (12, 13, 14): x, z = round(r * math.sin(math.radians(t))), round(r * math.cos(math.radians(t))); R.put(x, 9, z, "mwall") if R.get(x, 8, z) else None
    for (a, b), i in zip(TI, (1, 2, 4, 5)):                                                       # stairs in the towers
        ux, uz = ARM[i]; back = math.degrees(math.atan2(-ux, -uz)) % 360; R.towerstair(a, b, 4, 8, round((back + 150) % 360), 1, floor="basalt", st="snst", core="marble")
        for h0 in (1, 9):
            for p in range(20, 26):
                for q in (-1, 0, 1):
                    x, z = round(p * ux + q * uz), round(p * uz - q * ux)
                    if math.hypot(x - a, z - b) > 4.4 or h0 == 9 and math.hypot(x - a, z - b) > 3.5: [R.rm(x, h, z) for h in range(h0, h0 + 3) if R.get(x, h, z) not in ("snst",)]; R.put(x, h0 - 1, z, "marble" if h0 == 9 else "basalt")
    # ---------------------------------------------------------------- the mixer on its island, between two tanks and six giant crystals
    R.disc(4.6, 0, "marble"); R.disc(3.7, 0, "e_cyan", r0=2.9); R.disc(2.9, 0, "basalt")
    for k, (t, c, h, l) in enumerate(((38, "cryvio", 19, 7), (90, "crywhi", 21, 6), (146, "cryblu", 17, 8), (214, "cryblu", 17, 8), (270, "crywhi", 21, 6), (322, "cryvio", 19, 7))):
        a = math.radians(t); b0 = (10.4 * math.sin(a), 0, 10.4 * math.cos(a)); b1 = (l * .55 * math.sin(a), h, l * .55 * math.cos(a)); m = 60
        for j in range(m):
            s = j / (m - 1); P = [u + (v - u) * s for u, v in zip(b0, b1)]; w = 1.35 * (1 if s < .7 else (1 - s) / .30 + .18)
            for u in (-2, -1, 0, 1, 2):
                for v in (-1, 0, 1):
                    for y in (-2, -1, 0, 1, 2):
                        Q = (round(P[0] + u), round(P[1] + v), round(P[2] + y))
                        if math.dist(Q, P) <= w and Q[1] >= 1 and R.get(*Q) not in ("basalt", "marble", "mwall", "qpil", "light"): R.put(*Q, c)
        for u, v, hh in ((2, 0, 4), (0, 2, 3), (-2, 1, 2), (1, -2, 3)):
            x, z = round(b0[0] + u), round(b0[2] + v)
            for y in range(1, hh + 1): R.put(x, y, z, ("cryblu", "cryvio", "crywhi", "cryind")[(k + u) % 4], over=False)
    R.clear(-4, 4, 1, 6, -4, 4); R.machine("cryogenic_mixer", 0, 1, 1, "s")
    for sx, c in ((-1, "e_cyan"), (1, "e_yellow")):
        for h in range(1, 7):
            for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): R.put(sx * 6 + a, h, b, "clear" if (a or b) and 2 <= h <= 5 else "iron" if h in (1, 6) else c)
    R.clear(-7, -4, 1, 5, 5, 9); R.serv(-6, 7, "e"); R.wires(0, 0, -6, 7, -1, ("power", "cryo"))
    # ---------------------------------------------------------------- the frozen organ in the north hall, the liquefier at its foot
    RK = ("blue", "lblue", "red", "yellow", "orange", "purple")
    for x in range(-6, 7):
        for h in range(1, 16):
            if R.get(x, h, -27) is not None or h < 12: R.put(x, h, -27, "marble" if h % 7 == 0 or abs(x) == 6 else "pice")
        i = min(5, (x + 6) * 6 // 13); c = RK[i]; a = abs(x)
        hb = [15, 14, 14, 12, 12, 10, 9][a] - (a % 2); hf = [9, 8, 9, 7, 8, 6, 7][a]
        for h in range(1, hb + 1): R.put(x, h, -26, "e_" + c if h == 1 else "snow" if h == hb else "silv")
        if a < 6:
            for h in range(1, hf + 1): R.put(x, h, -25, "darkst" if h == 2 else "snow" if h == hf else "copper" if (x % 2) else "silv")
        R.put(x, 0, -24, "marble"); R.put(x, 0, -23, "e_" + c)
        R.marks.setdefault("pins", [])
    R.box(-3, 3, 0, 0, -21, -15, "marble"); R.box(-2, 2, 0, 0, -20, -16, "e_lblue"); R.box(-1, 1, 0, 0, -19, -17, "basalt"); R.clear(-3, 3, 1, 6, -21, -14); R.machine("cryogenic_liquefier", 0, -17, 1, "s")
    for s in (-1, 1):
        for z, c in ((-22, RK[0 if s < 0 else 3]), (-17, RK[1 if s < 0 else 4])):
            if s > 0 and z == -17: continue
            for h in range(1, 6):
                for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): R.put(s * 5 + a, h, z + b, "darkst" if h == 1 else ("e_" + c if h in (2, 3, 4) and a * s <= 0 else "alum") if (a or b) else "alum")
            R.put(s * 5, 6, z, "snow")
    R.serv(5, -16, "w"); R.wires(0, -18, 5, -16, 1, ("power", "cryo"))
    for x in range(-7, 8):                                                                      # a big snowflake on the outside of the back wall
        for h in range(1, 17):
            if (R.get(x, h, -27) or R.get(x, h, -28)) and flake(x, h - 8, 7, w=.5, br=((.45, .34), (.75, .2))): R.put(x, h, -28, "e_white")
    R.path((0, 42), (0, 5), "g_lblue"); R.path((0, -5), (0, -13), "g_lblue", lights=False); R.ringpath(8, "g_lblue", lights=False)
    for z in (30, 35, 40):
        for s in (-1, 1): R.lamppost(s * 3, z, post="mwall", lamp="e_lblue")
    for s in (-1, 1):                                                                           # two snowflake pools in the forecourt
        for x in range(-6, 7):
            for z in range(-6, 7):
                d = max(abs(x) * .866 + abs(z) * .5, abs(z))
                if d <= 4.6: R.put(s * 10 + x, 0, 36 + z, "marble" if d > 3.8 else "e_white" if flake(x, z, 3.8, w=.4, hub=.2, br=((.5, .4),)) else "g_lblue"); R.put(s * 10 + x, -1, 36 + z, "pice")
        R.put(s * 10, 1, 36, "e_white"); [R.put(s * 10, h, 36, "g_lblue") for h in (2, 3)]; R.put(s * 10, 4, 36, "e_lblue")
    R.marks["doors"] = [(0, 27, "s")]; R.marks["start"] = (0, 40); R.marks["pins"] = [[0, 10, -25, "Frozen organ"], [0, 14, 0, "Crystals"], [23, 25, 14, "Northern light"]]
    R.body = lambda x, z: near(x, z, 1)
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-48, 38, 72), at=(0, 11, 2), fov=44, sun=.8, env=.7, ex=1.1), dict(n="front", pos=(0, 9, 80), at=(0, 14, 0), fov=44, sun=.6, env=.6, ex=1.1), dict(n="top", pos=(0, 118, 20), at=(0, 5, 2), fov=42, sun=.9, env=.7, ex=1.05),
              dict(n="in", pos=(0, 5, 21), at=(0, 9, -10), fov=78, sun=.4, env=.45, ex=1.25), dict(n="back", pos=(56, 42, -60), at=(0, 10, 0), fov=42, sun=.8, env=.7, ex=1.1), dict(n="cut", pos=(-44, 62, 62), at=(0, 2, 2), fov=42, sun=1.0, env=.8, ex=1.05, hide=lambda x, h, z: h > 7)]
    return R
