from kit import *


def fusionhall():
    R = Room("er17-draconic-fusion", "Draconic Fusion Crafting", name="The Ring Hall")
    rg = R.rg; R.floor(13, round_=4)
    # sigil: an eight pointed star of purple light, dark scales between
    for x in range(-12, 13):
        for z in range(-12, 13):
            d = math.hypot(x, z); u, w = abs(x), abs(z); k = R.get(x, 0, z)
            if k in (None, "marble"): continue
            star = u + w in (9, 10) and d < 9.6 or max(u, w) == 7 and d < 9.9
            if 10.2 < d <= 11.2: k = "marble"
            elif star: k = "e_purple" if (x + z) % 2 == 0 else "g_purple"
            elif d < 11.2: k = "infob" if (x * 3 + z * 5) % 4 == 0 else "basalt"
            R.put(x, 0, z, k)
    # crown of four arches crossing over the core
    for q in range(4):
        t = math.radians(45 * q + 22.5); c, s_ = math.cos(t), math.sin(t)
        pts = [(12.2 * math.cos(math.pi * i / 60) * c, 1 + 6.9 * math.sin(math.pi * i / 60) ** .8, 12.2 * math.cos(math.pi * i / 60) * s_) for i in range(61)]
        trail(R, pts, "dracon", alt=lambda i, n: "e_magenta" if min(i, n - 1 - i) in (3, 11) else "infob" if min(i, n - 1 - i) < 3 else None)
    R.disc(3.4, 8, "dracon", r0=2.4); R.disc(2.4, 8, "g_purple", r0=1.4); R.put(0, 8, 0, "e_magenta"); 
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(a, 8, b, "infob")
    R.put(0, 7, 0, "e_magenta")
    # four gates, each holding a plus of five injectors that look straight at the core
    core = {(0, 3, 0): "X|dfus"}; F = {"n": (0, -7), "s": (0, 7), "e": (7, 0), "w": (-7, 0)}
    for f, (gx, gz) in F.items():
        if f == "s": continue
        for a in range(-3, 4):
            for h in range(1, 7):
                d = math.hypot(a, h - 3)
                if 2.3 < d <= 3.2 or (h == 1 and abs(a) in (2, 3)): R.put(gx + (a if gx == 0 else 0), h, gz + (a if gz == 0 else 0), "marble" if abs(a) != abs(h - 3) or d < 2.5 else "e_purple")
                elif d <= 2.3: 
                    p = (gx + (a if gx == 0 else 0), h, gz + (a if gz == 0 else 0))
                    if abs(a) <= 1 and 2 <= h <= 4: core[p] = ("X|dinj", OPP[f]) if abs(a) + abs(h - 3) < 2 else None
                    else: R.put(*p, "infob")
    # the south gate is the way in, so its injectors stand left and right of the path on the slant allowed: one block off the axis line
    for a in (-1, 1): core[(a, 3, 7)] = ("X|dinj", "n"); core[(a, 4, 7)] = ("X|dinj", "n"); 
    core[(0, 4, 7)] = ("X|dinj", "n")
    for sx in (-1, 1):
        for h in range(1, 6): R.put(sx * 2, h, 7, "marble"); R.put(sx * 3, h, 7, "marble") if h < 4 else None
        R.put(sx * 1, 2, 7, "msl", "t") if False else None
    for x in range(-2, 3): R.put(x, 5, 7, "e_purple" if x == 0 else "marble")
    core = {k: v for k, v in core.items() if v}; R.hand("fusion_crafting", core)
    for (x, z) in ((8, 0), (-8, 0), (0, -8)):
        for a in (-1, 0, 1):
            for h in (2, 3, 4): R.put(x + (a if x == 0 else 0), h, z + (a if z == 0 else 0), "grate" if False else "infob" if abs(a) + abs(h - 3) == 2 else None)
    # altar under the core
    R.disc(2.3, 1, "bsl"); R.disc(1.2, 1, "infob"); R.put(0, 2, 0, "obsid")
    for a, b in ((1, 1), (-1, 1), (1, -1), (-1, -1)): R.put(a, 2, b, "e_purple") if False else R.put(a, 1, b, "e_magenta")
    # braziers and dragon scale beds in the corners
    for sx in (-1, 1):
        for sz in (-1, 1):
            R.put(sx * 5, 1, sz * 5, "obsid"); R.put(sx * 5, 2, sz * 5, "brazier")
            for x in range(9, 13):
                for z in range(9, 13):
                    if R.get(sx * x, 0, sz * z) == "basalt" and math.hypot(x, z) > 13.2: R.put(sx * x, 0, sz * z, "podzol"); R.put(sx * x, 1, sz * z, rg.choice(["gl_pur", "my_pur", "fern", "slipurp"]), over=False)
    R.path((0, 13), (0, 3), "g_purple", lights=False)
    for z in (12, 5): R.put(0, 0, z, "light")
    R.marks["doors"] = [(0, 12, "s")]; R.service(-6, 11, "n")
    for x in range(-8, -3): R.put(x, 0, 10, "marble") if R.get(x, 0, 10) != "air" else None
    for x in (4, 6): R.put(x, 1, 11, "bench", "n")
    R.marks["pins"] = [(0, 5, 0, "Fusion core"), (7, 6, 0, "Five injectors")]
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 13: R.rm(x, h, z)
    R.pipe([(8, 3, 0), (9, 3, 0), (9, -1, 0), (9, -1, 11), (-6, -1, 11), (-6, 0, 11)], "power")
    R.pipe([(-8, 3, 0), (-9, 3, 0), (-9, -1, 0), (-9, -1, 10), (-7, -1, 10)], "power")
    R.pipe([(0, 3, -8), (0, 3, -9), (0, -1, -9), (2, -1, -9), (2, -1, 10), (-5, -1, 10)], "power")
    R.cams = [dict(n="hero", pos=(-11, 17, 27), at=(0, 2.6, 0), fov=43, sun=.45, env=.5, ex=1.2), dict(n="door", pos=(.8, 2.7, 14), at=(0, 3.6, -3), fov=76, sun=.25, env=.35, ex=1.25), dict(n="top", pos=(0, 44, 10), at=(0, 1, 0), fov=40, hide=lambda x, h, z: h >= 7)]
    return R


def atomhall():
    R = Room("er18-fission-fusion", "Alchemical Fission and Fusion", name="Split and Join")
    rg = R.rg; R.floor(13)
    # the periodic table laid in the floor: real metal blocks where the pack has them, real gas lamps for the noble gases
    T = ["H He", "Li Be B C N O F Ne", "Na Mg Al Si P S Cl Ar", "K Ca Sc Ti V Cr Mn Fe Co Ni Cu Zn Ga Ge As Se Br Kr", "Rb Sr Y Zr Nb Mo Tc Ru Rh Pd Ag Cd In Sn Sb Te I Xe", "Cs Ba La Hf Ta W Re Os Ir Pt Au Hg Tl Pb Bi Po At Rn", "Fr Ra Ac Rf Db Sg Bh Hs Mt Ds Rg Cn Nh Fl Mc Lv Ts Og"]
    LN = "Ce Pr Nd Pm Sm Eu Gd Tb Dy Ho Er Tm Yb Lu".split(); AN = "Th Pa U Np Pu Am Cm Bk Cf Es Fm Md No Lr".split()
    REAL = dict(C="coalb", Al="alum", Si="siliB", Fe="iron", Co="cobal", Ni="nick", Cu="copper", Ag="silv", Sn="tin", Pt="plati", Au="gold", Ir="iridi", Pb="lead", U="yell_b", He="helium", Ne="neon", Ar="argon", Kr="krypton", Xe="xenon", Rn="e_lime", Og="cstar", H="e_white", S="c_yellow", P="c_red", O="c_lblue", N="c_blue", Cl="c_lime")
    def col(row, g):
        if g == 1: return "c_red"
        if g == 2: return "c_orange"
        if g <= 12: return "c_yellow" if (row + g) % 2 else "c_silver"
        if g == 17: return "c_magenta"
        return {13: "c_cyan", 14: "c_cyan", 15: "c_green", 16: "c_green"}[g] if g < 17 else "c_white"
    el = {}
    for r, row in enumerate(T):
        s = row.split(); n = len(s)
        for i, e in enumerate(s):
            g = i + 1 if n == 18 else (i + 1 if (i < 2 and n == 8) or (n == 2 and i == 0) else i + 11 if n == 8 else 18)
            el[(g - 10, r - 4)] = (e, REAL.get(e) or col(r, g))
    for i, e in enumerate(LN): el[(i - 6, 4)] = (e, "c_pink")
    for i, e in enumerate(AN): el[(i - 6, 5)] = (e, REAL.get(e) or "c_purple")
    R.box(-10, 9, 0, 0, -5, 6, "basalt"); R.elements = {}; R.keep = {(x, 0, z) for x, z in el}
    for (x, z), (e, k) in el.items(): R.put(x, 0, z, k); R.elements[(x, z)] = e
    # chambers: fission left in warm grey, fusion right in black
    def chamber(cx, a, name, glow):
        c = {}
        for x in range(-2, 3):
            for h in range(1, 6):
                for z in range(-2, 3):
                    if max(abs(x), abs(h - 3), abs(z)) == 2: c[(cx + x, h, -10 + z)] = f"X|{a}ca"
        for h in (2, 3, 4): c[(cx, h, -10)] = f"X|{a}co"
        c[(cx, 1, -7)] = (f"X|{a}ct", "s"); R.hand(name, c)
        for (dx, dz) in ((-1, -1), (1, 1)): R.put(cx + dx, 4, -10 + dz, glow)                # the free cells inside are sealed but would be dark
        for x in range(-3, 4):
            for z in range(-13, -6): R.put(cx + x, 0, z, "marble" if abs(x) == 3 or z in (-13, -7) else "basalt") if R.get(cx + x, 0, z) != "marble" or True else None
        for sx in (-3, 3):                                                                # a frame of posts and beams one block clear of the box
            for h in range(1, 7): R.put(cx + sx, h, -7, "marble"); R.put(cx + sx, h, -13, "marble")
        R.put(cx, 6, -10, glow); [R.put(cx + a, 6, -10 + b, "msl") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        for x in range(-3, 4): R.put(cx + x, 7, -7, glow if x == 0 else "marble"); R.put(cx + x, 7, -13, "marble")
        for z in range(-12, -7):
            for sx in (-3, 3): R.put(cx + sx, 7, z, "marble")
            if z % 2 == 0: R.box(cx - 2, cx + 2, 7, 7, z, z, "g_" + glow[2:])
    chamber(-8, "fi", "fission_chamber", "e_lime"); chamber(8, "fu", "fusion_chamber", "e_orange")
    # what happens inside, told in the floor: one becomes two on the left, two become one on the right
    for (x, z, k) in ((-8, -6, "e_lime"),): R.put(x, 0, z, k)
    # the atom between them: a nucleus of red and white balls in three crossing orbits, held on a marble arch
    for (a, h, b, k) in ((0, 0, 0, "c_white"), (1, 0, 0, "c_red"), (-1, 0, 0, "c_red"), (0, 1, 0, "c_red"), (0, -1, 0, "c_white"), (0, 0, 1, "c_red"), (0, 0, -1, "c_white"), (1, 1, 0, "c_white"), (-1, -1, 0, "c_white"), (1, 0, 1, "c_white"), (-1, 0, 1, "c_white"), (0, 1, 1, "c_white"), (0, -1, 1, "c_red"), (-1, 1, 0, "c_red"), (1, -1, 0, "c_red")): R.put(a, 5 + h, -10 + b, k)
    ring3(R, (0, 5, -10), 3.4, (1, 0, 0), (0, 1, 0), "gold", lamp="e_cyan", every=30, minh=1, over=False)
    ring3(R, (0, 5, -10), 3.0, (1, 0, 0), (0, 0, 1), "copper", lamp="e_lime", every=30, minh=1, over=False)
    for h in (1, 2): R.put(0, h, -10, "marble")
    R.box(-1, 1, 1, 1, -11, -9, "msl", over=False); R.put(0, 1, -10, "marble")
    # walls: low colonnade with panes, open to the south
    for x in range(-13, 14):
        for z in (-13,):
            if abs(x) <= 4: R.put(x, 1, z, "basalt"); [R.put(x, h, z, "marble" if abs(x) == 4 else "g_lblue") for h in range(2, 7)]; R.put(x, 7, z, "marble")
    for sx in (-1, 1):
        for z in range(-6, 14):
            post = (z + 6) % 4 == 3; R.put(sx * 13, 1, z, "basalt" if not post else "marble")
            if post: [R.put(sx * 13, h, z, "marble") for h in range(2, 6)]; R.put(sx * 13, 6, z, "light")
            else: R.put(sx * 13, 6, z, "marble"); R.put(sx * 13, 2, z, "pane_lime" if sx < 0 else "pane_orange")
    # paths: in from the south, then up both sides of the table to the two controllers
    R.path((0, 13), (0, 9), "g_white", lights=False)
    for x in range(-12, 13):
        for z, k in ((7, "marble"), (8, "g_white"), (9, "marble")): R.put(x, 0, z, k if not (abs(x) == 12 and z == 8) else "light")
    for sx, c in ((-1, "g_lime"), (1, "g_orange")):
        for z in range(-6, 8):
            for x, k in ((10, "marble"), (11, c), (12, "marble")): R.put(sx * x, 0, z, k) if not (sx > 0 and False) else None
        for x in range(6, 11): R.put(sx * x, 0, -6, "marble"); 
        R.put(sx * 11, 0, 0, "light"); R.put(sx * 11, 0, 5, "light"); R.put(sx * 11, 0, -5, "light")
    R.put(0, 0, 8, "light"); R.put(0, 0, 12, "light"); R.put(-6, 0, 8, "light"); R.put(6, 0, 8, "light")
    R.marks["doors"] = [(0, 13, "s")]; R.service(-6, 12, "n")
    for x in range(4, 12):
        for z in (11, 12): R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["fern", "my_whi", "hedge", "tgrass", "my_cya"]))
    for x in (-11, -10): 
        for z in (11, 12): R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["fern", "hedge", "tgrass"]))
    R.marks["pins"] = [(-8, 9, -10, "Fission: splits elements"), (8, 9, -10, "Fusion: joins elements"), (0, 1, 1, "Periodic table, 118 tiles")]
    R.pipe([(-8, 1, -6), (-8, 0, -6), (-8, -1, -6), (-8, -1, 12), (-6, -1, 12), (-6, 0, 12)], "power")
    R.pipe([(8, 1, -6), (8, 0, -6), (8, -1, -6), (8, -1, 11), (-5, -1, 11), (-5, -1, 12)], "power")
    R.cams = [dict(n="hero", pos=(-10, 19, 25), at=(0, 1, -1.5), fov=43, sun=.65, env=.6, ex=1.05), dict(n="door", pos=(0, 3.4, 12.5), at=(0, 2.4, -6), fov=76, sun=.5, env=.5, ex=1.1), dict(n="top", pos=(0, 42, 6), at=(0, 1, 0), fov=40)]
    return R


def starbench():
    R = Room("er19-combination-crafting", "Combination Crafting and the 9x9 table", name="The Star Bench")
    rg = R.rg; R.floor(13, round_=5); r = 10.3
    slit = lambda x, z: abs(x) <= 1 and z < 2
    # observatory: drum, toothed ring, dome with an open slit to the north
    for h in range(1, 13):
        for x in range(-11, 12):
            for z in range(-11, 12):
                d = math.hypot(x, z)
                if h <= 3:
                    if r - .95 < d <= r + .05: b = math.degrees(math.atan2(x, z)) % 360; on = min(b % 30, 30 - b % 30) * math.pi / 180 * d < .62; R.put(x, h, z, "marble" if on else "basalt" if h == 1 else "g_blue")
                elif h == 4:
                    if r - 1 < d <= r + .9: b = math.degrees(math.atan2(x, z)) % 360; R.put(x, h, z, "bronze" if d <= r + .05 else "bronze" if int(b / 9) % 2 else None)
                else:
                    q = math.sqrt(d * d + ((h - 4) * 1.22) ** 2); q2 = math.sqrt(d * d + ((h - 3) * 1.22) ** 2)
                    if q <= r and q > r - 1.0 or (q <= r and q2 > r): 
                        if slit(x, z): continue
                        b = math.degrees(math.atan2(x, z)) % 360; on = min(b % 45, 45 - b % 45) * math.pi / 180 * d < .6
                        R.put(x, h, z, "marble" if on or abs(x) == 2 and z < 2 else "slate" if h % 2 else "pale")
    # solar system floor: eight planets on eight rings
    R.disc(9.2, 0, "basalt"); PL = [(4.6, "c_silver", 200), (5.2, "c_orange", 80), (5.9, "e_lblue", 310), (6.5, "c_red", 140), (7.2, "e_orange", 30), (7.8, "e_yellow", 250), (8.4, "e_cyan", 110), (9.0, "e_blue", 340)]
    for i, (q, k, b) in enumerate(PL):
        if i % 2 == 0:
            for a in range(-10, 11):
                for e in range(-10, 11):
                    if abs(math.hypot(a, e) - q) < .5: R.put(a, 0, e, "slate")
    for q, k, b in PL: x, z = polar(q, b); R.put(x, 0, z, k)
    R.keep = {tuple(int(round(v)) for v in (polar(q, b)[0], 0, polar(q, b)[1])) for q, k, b in PL}
    for i in range(30):
        x, z = map(round, polar(rg.uniform(4.6, 9), rg.uniform(0, 360)))
        if R.get(x, 0, z) == "basalt": R.put(x, 0, z, "star")
    # crafting core with its square of pedestals: 7 by 7 is the full reach, 24 are drawn
    R.box(-3, 3, 0, 0, -3, 3, "marble"); R.box(-2, 2, 0, 0, -2, 2, "e_yellow"); R.box(-1, 1, 0, 0, -1, 1, "basalt")
    c = {(0, 1, 0): ("X|xcore", "s")}
    for x in range(-3, 4):
        for z in range(-3, 4):
            m = max(abs(x), abs(z))
            if m == 3 and (x + z) % 2 == 0 and not (x == 0 and z == 3): c[(x, 1, z)] = "X|xped"
            if m == 2 and (abs(x) == abs(z) or 0 in (x, z)) and not (x == 0 and z == 2): c[(x, 1, z)] = "X|xped"
    c[(6, 1, -5)] = "X|xult"; R.hand("combination_crafting", c); R.box(5, 7, 0, 0, -6, -4, "marble"); R.put(6, 0, -5, "e_lime")
    # telescope hung on a beam above the bench, looking out through the slit
    for x in range(-9, 10): R.put(x, 5, 1, "darkst") if abs(x) > 1 else None
    a, b = (0, 5.4, 2.6), (0, 12.2, -7.2)
    for i in range(80):
        t = i / 79; p = [q + (w - q) * t for q, w in zip(a, b)]; w = .75 if t < .18 else 1.15 if t < .8 else 1.5
        for dx in (-2, -1, 0, 1, 2):
            for dh in (-2, -1, 0, 1, 2):
                for dz in (-2, -1, 0, 1, 2):
                    q = (round(p[0]) + dx, round(p[1]) + dh, round(p[2]) + dz)
                    if math.dist(q, p) <= w and abs(q[0]) <= 1: R.put(*q, "gold" if t < .1 else "bronze" if .74 < t < .84 or .3 < t < .36 else "copper")
    for dx in (-1, 0, 1):
        for q in ((dx, 12, -8), (dx, 13, -7)): R.put(*q, "e_lblue")
    # reading desks along the wall
    for (x, z, f) in ((-7, 3, "e"), (-7, -3, "e"), (7, 3, "w")): R.put(x, 1, z, "bench", f)
    for (x, z) in ((-8, 0), (8, 0), (-6, -6), (0, -9)): R.put(x, 1, z, "marble"); R.put(x, 2, z, "warm")
    R.path((0, 13), (0, 4), "g_blue", lights=False); R.put(0, 0, 11, "light"); R.put(0, 0, 6, "light")
    for z in (9, 10, 11):
        for x in (-1, 0, 1):
            for h in (1, 2, 3): R.rm(x, h, z)
        for sx in (-2, 2): [R.put(sx, h, z, "marble") for h in (1, 2, 3)] if z < 11 else None
    R.marks["doors"] = [(0, 10, "s")]
    R.service(-5, 7, "n") if False else R.service(-6, 6, "e")
    R.clear(-5, -4, 1, 4, 4, 8) if False else None
    for sx in (-1, 1):
        for sz in (-1, 1):
            for x in range(7, 13):
                for z in range(7, 13):
                    if math.hypot(x, z) > 11.6 and R.get(sx * x, 0, sz * z) == "basalt" and R.get(sx * x, 1, sz * z) is None: R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, rg.choice(["gl_lbl", "fern", "sh_blu", "my_yel", "tgrass"]))
    R.marks["pins"] = [(0, 3, 0, "Crafting core"), (6, 3, -5, "9 by 9 table"), (0, 14, -7, "Telescope")]
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 6), (-6, -1, 6), (-6, 0, 6)], "power")
    R.pipe([(6, 0, -5), (6, -1, -5), (6, -1, 7), (-6, -1, 7), (-6, 0, 7)], "me")
    R.cams = [dict(n="hero", pos=(-14, 20, -26), at=(0, 5, 0), fov=43, sun=.6, env=.55, ex=1.1), dict(n="door", pos=(1.2, 2.7, 8.6), at=(-.4, 4.6, -3), fov=84, sun=.35, env=.4, ex=1.3), dict(n="top", pos=(0, 44, 10), at=(0, 1, 0), fov=40, hide=lambda x, h, z: h >= 5)]
    return R


def chandelier():
    R = Room("er20-quantum-quarry", "Quantum Quarry", name="The Chandelier")
    rg = R.rg; R.floor(13, round_=4); Q = 4
    # star well under the machine
    for x in range(-12, 13):
        for z in range(-12, 13):
            d = math.hypot(x, z)
            if d <= 5.3: R.put(x, 0, z, "g_black" if rg.random() < .8 else "star")
            elif d <= 6.4: R.put(x, 0, z, "marble")
    R.disc(6.4, 1, "msl", r0=5.4)
    R.ringpath(8.4, "g_magenta")
    # quarry with its six actuators at the cold tip
    m = {(0, Q, 0): "X|qq"}
    for (d, f) in (((1, 0, 0), "w"), ((-1, 0, 0), "e"), ((0, 0, 1), "n"), ((0, 0, -1), "s")): m[(d[0], Q, d[2])] = ("X|qa", OPP[f])
    m[(0, Q + 1, 0)] = ("X|qa", "u"); m[(0, Q - 1, 0)] = ("X|qa", "d"); R.hand("quantum_quarry", m)
    # gold plates, smaller and colder towards the tip, joined by coiled lines
    TI = [(14, 6.4), (12, 5.4), (10, 4.4), (8, 3.3), (6, 2.2)]
    for i, (h, q) in enumerate(TI):
        R.disc(q, h, "gold", r0=q - 1.25); R.disc(q - 1.25, h, "elec" if i < 4 else "copper", r0=1.0 if i < 4 else .5)
        for b in range(0, 360, 45): x, z = polar(q - .5, b + (22.5 if i % 2 else 0)); R.put(x, h, z, "e_white" if b % 90 == 0 else "gold")
        if i < 4:
            h2, q2 = TI[i + 1]
            for b in range(0, 360, 60): x, z = map(round, polar(q2 - .6, b + 30)); R.put(x, h - 1, z, "rod", "u") if h - 1 > h2 else None
            for b in range(0, 360, 30): x, z = map(round, polar(q2 * .55, b)); R.put(x, h - 1, z, "copper" if (b // 30) % 2 == 0 and i % 2 == 0 else "bars" if (b // 30) % 3 == 0 else None, over=False) if R.get(x, h - 1, z) is None and ((b // 30) % 2 == 0 and i % 2 == 0 or (b // 30) % 3 == 0) else None
    for h in range(6, 14): R.put(0, h, 0, "copper") if R.get(0, h, 0) is None or h != 5 else None
    # held by four marble arches that meet in a ring
    R.disc(3.2, 16, "marble", r0=1.6); R.disc(1.6, 15, "marble"); R.put(0, 15, 0, "marble")
    for b in (45, 135, 225, 315):
        ux, uz = polar(1, b); arc = [(13.6 - 10.6 * (1 - math.cos(t * math.pi / 2)) ** 1.25, 1 + 15 * math.sin(t * math.pi / 2)) for t in (i / 40 for i in range(41))]
        trail(R, [(ux * q, h, uz * q) for q, h in arc], "marble", over=False, alt=lambda i, n: "light" if i in (4, 13, 22) else None)
        trail(R, [(ux * (q - 1.5), h - .4, uz * (q - 1.5)) for q, h in arc if h < 9], "basalt", over=False)
    # bridge over the well to the south actuator, chest and cable reach it there
    for z in range(2, 7):
        for x in (-1, 0, 1): R.put(x, 1 if z > 5 else 1, z, "marble" if x else "g_magenta")
    for x in (-1, 0, 1): R.put(x, 1, 7, "mst", "n"); 
    for z in range(2, 6):
        for sx in (-1, 1): R.put(sx, 2, z, "pane_magenta") if False else None
    R.path((0, 13), (0, 8), "g_magenta", lights=False); R.put(0, 0, 11, "light")
    R.marks["doors"] = [(0, 13, "s")]; R.service(-6, 11, "n")
    # ore shards drifting up out of the well
    for (x, h, z, k) in ((-3, 2, -2, "ore0"), (3, 3, -3, "goldore"), (-3, 4, 1, "lapore"), (3, 2, 2, "ironore"), (-1, 2, -4, "emerb"), (2, 5, -2, "ore6"), (-4, 3, -1, "redsb")): R.put(x, h, z, k)
    for sx in (-1, 1):
        for sz in (-1, 1):
            for x in range(8, 13):
                for z in range(8, 13):
                    if math.hypot(x, z) > 11.6 and R.get(sx * x, 0, sz * z) == "basalt" and R.get(sx * x, 1, sz * z) is None and not (sx < 0 and sz > 0 and x < 9): R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, rg.choice(["gl_pur", "fern", "my_yel", "tgrass", "my_pin"]))
    for x in (4, 6): R.put(x, 1, 11, "bench", "n")
    R.marks["pins"] = [(0, 3, 2, "Quarry and six actuators"), (6, 16, 0, "Gold plates")]
    R.pipe([(0, Q - 2, 0), (0, -1, 0), (1, -1, 0), (1, -1, 11), (-6, -1, 11), (-6, 0, 11)], "power")
    R.pipe([(2, Q, 0), (2, -1, 0), (2, -1, 10), (-5, -1, 10)], "me")
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 13: R.rm(x, h, z)
    R.cams = [dict(n="hero", pos=(-14, 17, 32), at=(0, 7.2, 0), fov=44, sun=.45, env=.5, ex=1.15), dict(n="door", pos=(1.4, 2.7, 13), at=(-.2, 6.4, 0), fov=78, sun=.3, env=.4, ex=1.2), dict(n="top", pos=(0, 48, 10), at=(0, 1, 0), fov=38)]
    return R


def lightwell():
    R = Room("er21-laser-drill", "Laser Drill", name="The Light Well")
    rg = R.rg; R.floor(8, round_=2)
    CO = ["red", "orange", "yellow", "lime", "green", "cyan", "lblue", "blue", "purple", "magenta", "pink", "brown", "black", "gray", "silver", "white"]
    # sixteen beams in the floor, one for every lens colour, all meeting at the base
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z); b = (math.degrees(math.atan2(x, -z)) + 11.25) % 360
            if d < 1.5 or max(abs(x), abs(z)) > 7: continue
            c = CO[int(b // 22.5)]; R.put(x, 0, z, ("e_" if (abs(x) + abs(z)) % 2 == 0 and c not in ("black", "gray", "brown") else "c_") + c if d < 6.6 else "marble" if d < 7.5 else "basalt")
    m = {(0, 1, 0): "X|lbase", (0, 1, -2): ("X|ldrill", "n"), (0, 1, 2): ("X|ldrill", "s"), (2, 1, 0): ("X|ldrill", "e"), (-2, 1, 0): ("X|ldrill", "w")}
    R.hand("laser_drill", m); R.box(-1, 1, 0, 0, -1, 1, "obsid"); R.put(0, 0, 0, "e_white")
    # sixteen lens posts in a ring, tied together by a marble hoop
    for i, c in enumerate(CO):
        x, z = map(round, polar(6.6, 22.5 * i))
        if abs(x) <= 1 and z > 0: 
            continue
        R.put(x, 1, z, "marble"); R.put(x, 2, z, "darkst"); R.put(x, 3, z, "e_" + c if c != "black" else "g_black"); R.put(x, 4, z, "darkst"); R.put(x, 5, z, "marble")
    for x in range(-8, 9):
        for z in range(-8, 9):
            d = math.hypot(x, z)
            if 6.1 < d <= 7.1: R.put(x, 6, z, "marble")
    # the white shaft: a glass column of light dropping onto the base through three rings
    for h in range(3, 9): R.put(0, h, 0, "e_white" if h % 2 else "vibgl")
    for h, q in ((4, 1.6), (6, 2.3), (8, 3.1)):
        for x in range(-4, 5):
            for z in range(-4, 5):
                if abs(math.hypot(x, z) - q) < .5: R.put(x, h, z, "bronze" if h < 8 else "gold")
    for b in (45, 135, 225, 315):
        ux, uz = polar(1, b)
        for i in range(30): t = i / 29; R.put(ux * (6.4 - 3.4 * t), 6 + 2 * t, uz * (6.4 - 3.4 * t), "marble", over=False)
    R.path((0, 8), (0, 4), "g_white", lights=False); R.marks["doors"] = [(0, 8, "s")]
    for x in (-1, 0, 1): 
        for h in (1, 2, 3, 4, 5): R.rm(x, h, 6); R.rm(x, h, 7)
    for sx in (-2, 2):
        for h in range(1, 6): R.put(sx, h, 6, "marble")
    R.service(-6, 0, "e") if False else None
    for a in (-1, 0, 1):
        for h in (1, 2, 3): R.put(-7, h, a, "slate")
    for a in (-2, 2):
        for h in (1, 2, 3, 4): R.put(-7, h, a, "marble")
    for a in range(-2, 3): R.put(-7, 4, a, "light" if a == 0 else "marble"); R.rm(-7, 5, a)
    for a in (-1, 0, 1):
        for h in (1, 2, 3, 4, 5): R.rm(-6, h, a)
    R.c[(-6, 0, 0)] = ("air", None); R.ghost[(-6, 1, 0)] = ("panel", None); R.marks["service"] = (-7, 0, "e")
    for sx in (-1, 1):
        for sz in (-1, 1):
            for (x, z) in ((7, 7), (7, 6), (6, 7)): R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, rg.choice(["fern", "my_whi", "gl_whi"]))
    R.marks["pins"] = [(0, 2, 0, "Laser base"), (2, 2, 0, "Laser drill"), (6, 4, 0, "Lens colours")]
    R.pipe([(0, 1, -3), (0, 0, -3), (0, -1, -3), (-3, -1, -3), (-3, -1, 0), (-7, -1, 0), (-7, 0, 0)], "power")
    R.pipe([(0, 0, 0), (0, -1, 0), (-2, -1, 0), (-2, -1, 1), (-7, -1, 1), (-7, 0, 1)], "me")
    R.cams = [dict(n="hero", pos=(-9, 13, 17), at=(0, 2.2, -.5), fov=43, sun=.55, env=.55, ex=1.1, hide=lambda x, h, z: h >= 2 and (z >= 4 or (x <= -5 and z > 2)) and max(abs(x), abs(z)) > 3), dict(n="door", pos=(.8, 2.7, 9.5), at=(0, 3.0, 0), fov=74, sun=.35, env=.4, ex=1.15), dict(n="top", pos=(0, 30, 6), at=(0, 1, 0), fov=38)]
    return R


def wormhole():
    R = Room("er22-quantum-bridge", "Quantum Bridge", name="The Wormhole")
    rg = R.rg; R.floor(8, round_=2); C = 3
    # a funnel of rings that narrows to the ring itself
    RG = [(-3, 2.3, "infob"), (-2, 2.9, "e_purple"), (-1, 3.5, "infob"), (0, 4.1, "e_blue"), (1, 4.7, "infob"), (2, 5.3, "e_lblue"), (3, 5.9, "infob"), (4, 6.5, "marble")]
    for z, q, k in RG:
        for x in range(-7, 8):
            for h in range(1, 10):
                d = math.hypot(x, h - C)
                if q - .1 < d <= q + 1.0 and h <= 8: R.put(x, h, z, k if (z != 4 or (x + h) % 5) else "light")
        w = int(math.sqrt(max(0, (q + .4) ** 2 - C * C)))
        for x in range(-w, w + 1): R.put(x, 0, z, "e_white" if x == 0 else ("g_purple" if z < 0 else "g_blue" if z < 2 else "g_lblue") if (x + z) % 2 else "infob")
    # behind the ring: a black disc full of stars
    for x in range(-3, 4):
        for h in range(1, 7):
            if math.hypot(x, h - C) <= 3.3: R.put(x, h, -5, "star" if rg.random() < .2 else "c_black"); 
            if 1.6 < math.hypot(x, h - C) <= 3.3: R.put(x, h, -4, "infob")
    m = {(x, C + a, -4): ("X|qlink" if x == a == 0 else "X|qring") for x in (-1, 0, 1) for a in (-1, 0, 1)}; R.hand("quantum_bridge", m)
    R.path((0, 8), (0, 5), "g_purple", lights=False); R.marks["doors"] = [(0, 7, "s")]
    for sx in (-1, 1):
        for z in (6, 7):
            for x in range(5, 8): R.put(sx * x, 0, z, "vivid"); R.put(sx * x, 1, z, rg.choice(["gl_pur", "fern", "sh_blu", "my_pur"]))
        for x in (6, 7):
            for z in (-7, -6, -5): R.put(sx * x, 0, z, "vivid"); R.put(sx * x, 1, z, rg.choice(["gl_pur", "fern", "sh_blu", "my_pur"]))
    # service side: the wall stands behind the ring, out of the picture
    for x in (-1, 0, 1):
        for h in (1, 2, 3): R.put(x, h, -6, "slate")
    for x in (-2, 2):
        for h in (1, 2, 3, 4): R.put(x, h, -6, "marble")
    for x in range(-2, 3): R.put(x, 4, -6, "light" if x == 0 else "marble")
    R.c[(0, 0, -7)] = ("air", None); R.ghost[(0, 1, -7)] = ("panel", None); R.marks["service"] = (0, -6, "n")
    R.marks["pins"] = [(0, 5, -4, "Quantum ring, 3 by 3")]
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 8: R.rm(x, h, z)
    R.pipe([(0, C - 2, -4), (0, 0, -4), (0, -1, -4), (0, -1, 8)], "me")
    R.cams = [dict(n="hero", pos=(-6, 9, 17), at=(0, 3, 0), fov=44, sun=.4, env=.45, ex=1.2), dict(n="door", pos=(0, 2.7, 8.4), at=(0, 3.2, -4), fov=74, sun=.2, env=.3, ex=1.25), dict(n="top", pos=(0, 30, 6), at=(0, 1, 0), fov=38)]
    return R
