from arch import *


def palace():
    R = Hall("gb07-water-palace", "Electrolytic Cell", name="The Water Palace"); rg = R.rg
    HP = [(-28, 22), (28, 22)]                                                                 # the two hydrogens: 104 degrees apart, as in real water
    def bez(s, n=260):
        a, b, c, d = np.array([s * 13, 1.]), np.array([s * 25, -2.]), np.array([s * 30, 5.]), np.array([s * 28., 16.]); t = np.linspace(0, 1, n)[:, None]
        return a * (1 - t) ** 3 + 3 * b * t * (1 - t) ** 2 + 3 * c * t * t * (1 - t) + d * t ** 3
    WAY = {}                                                                                  # cell -> (side, length along, offset across)
    for s in (-1, 1):
        P = bez(s); T = np.gradient(P, axis=0); T /= np.linalg.norm(T, axis=1)[:, None]; L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))])
        for x in range(-40, 41):
            for z in range(-12, 32):
                d = np.hypot(P[:, 0] - x, P[:, 1] - z); i = int(d.argmin())
                if d[i] <= 4.6 and 0 < i < len(P) - 1: v = np.array([x, z]) - P[i]; WAY[(x, z)] = (s, float(L[i]), float(v[0] * T[i][1] - v[1] * T[i][0]) * s)
        R.marks.setdefault("len", {})[s] = float(L[-1])
    # ---------------------------------------------------------------- lagoon and terraces
    lag = lambda x, z: (math.hypot(x / 1.0, (z - 4) / 1.0) <= 27.5 and z > -14) or math.hypot(x, z) <= 20
    def ground(x, z):
        d = math.hypot(x, z); hh = min(math.hypot(x - a, z - b) for a, b in HP)
        if d <= 15.4: return "marble" if d > 14.4 else "basalt"
        if hh <= 7.6: return "marble" if hh > 6.6 else "basalt"
        if (x, z) in WAY: q = abs(WAY[(x, z)][2]); return "marble" if q > 3.6 or 1.5 < q <= 2.4 or q <= 0 else "basalt"
        if abs(x) <= 3 and (z > 12 or z < -12) and -22 <= z: return "marble" if abs(x) == 3 else "basalt"
        return None
    W = set()
    for x in range(-37, 38):
        for z in range(-24, 45):
            g = ground(x, z)
            if g and z <= 33: R.put(x, 0, z, g)
            elif lag(x, z) and z <= 31: W.add((x, z))
    R.pool(lambda x, z: (x, z) in W, (-37, 37, -24, 33), bed="prism", lights=5)
    for x in range(-24, 25):                                                                   # front terrace
        for z in range(31, 44):
            if math.hypot(x, z - 4) > 28.4 or z > 32: R.put(x, 0, z, "marble" if abs(x) == 24 or z == 43 or math.hypot(x, z - 4) < 29.4 else "basalt")
    for x in range(-28, 29):                                                                    # a strip of garden behind the rotunda
        for z in range(-24, -12):
            if R.get(x, 0, z) is None and math.hypot(x, z) <= 26: e = math.hypot(x, z) > 25; R.put(x, 0, z, "marble" if e else "grass"); (R.put(x, 1, z, rg.choice(["fern", "my_cya", "gl_lbl", "tgrass", "my_whi", "fern"])) if not e and rg.random() < .7 else None)
    for x, z in ((-15, -18), (15, -18), (-22, -12), (22, -12), (-8, -21), (8, -21)): R.tree(x, z, "silleaf" if abs(x) != 15 else "cryleaf", "sillog", 5, 2.6)
    # ---------------------------------------------------------------- the rotunda: eight piers with double columns, tall arches, a deep crown, a dome
    r0 = 13
    def skin(x, h, z):
        d = math.hypot(x, z); t = (math.degrees(math.atan2(x, z)) + 22.5) % 45 - 22.5; u = t * math.pi / 180 * r0
        return d, u, int(((math.degrees(math.atan2(x, z)) + 22.5) % 360) // 45)
    for x in range(-18, 19):
        for z in range(-18, 19):
            d, u, i = skin(x, 0, z); a = abs(u)
            if d > 17.3: continue
            for h in range(1, 21):
                if 11.4 < d <= 14.4:                                                          # wall ring with eight openings
                    if in_arch(u, h, 3.4, 1, 8): continue
                    rim = in_arch(u, h, 4.2, 1, 8); k = "marble"
                    if h == 1: k = "basalt"
                    elif d > 13.4 and rim: k = "gold" if h % 4 == 0 else "e_cyan" if h > 8 and h % 2 else "marble"
                    elif h == 13: k = "gold"
                    elif 14 <= h <= 17: k = "marble" if a > 4.4 or h in (14, 17) else ("c_cyan" if (round(u) + h) % 3 == 0 else "prism") if d > 13.4 else "marble"
                    if h > 18: continue
                    R.put(x, h, z, k)
                elif 14.4 < d <= 15.6 and h in (13, 18): R.put(x, h, z, "marble")
                elif 14.4 < d <= 15.4 and h in (12, 17): R.put(x, h, z, "mst", OPP[side(x, z)] + "u")
                elif 14.4 < d <= 15.4 and h == 19 and i % 1 == 0: R.put(x, h, z, "mwall" if round(u) % 3 else "marble")
    for i in range(8):                                                                          # columns in pairs in front of every pier, a planter box and a lamp above them
        t = math.radians(22.5 + 45 * i)
        for o in (-6.4, 6.4):
            x, z = round(16 * math.sin(t + math.radians(o))), round(16 * math.cos(t + math.radians(o)))
            for h in range(1, 14): R.put(x, h, z, "basalt" if h == 1 else "gold" if h in (2, 12) else "marble" if h == 13 else "qpil")
            for a, b, f in ((1, 0, "w"), (-1, 0, "e"), (0, 1, "n"), (0, -1, "s")): R.put(x + a, 13, z + b, "mst", f + "u", over=False); R.put(x + a, 1, z + b, "mst", f, over=False)
        x, z = round(16 * math.sin(t)), round(16 * math.cos(t)); R.put(x, 14, z, "marble"); R.put(x, 15, z, "leaf"); R.put(x, 16, z, "gl_cya") if False else R.put(x, 16, z, "leaf", over=False)
        x, z = round(15 * math.sin(t)), round(15 * math.cos(t)); R.put(x, 19, z, "marble"); R.put(x, 20, z, "light")
    R.disc(14.4, 18, "marble", r0=11.4)
    def scale(x, h, z, i):                                                                    # between the gold ribs: water-green tiles outside, a tall glass petal in the middle
        q = math.hypot(x, z); t = (math.degrees(math.atan2(x, z)) + 22.5) % 45 / 45; m = abs(t - .5); top = 27.5 - 9 * max(0, m - .02) * 2.2
        if m < .29 and h <= top: return "e_cyan" if h in (22, 23) and m < .1 else "g_lblue" if m < .16 else "g_cyan"
        return "c_cyan" if (h + int(t * 8)) % 4 == 0 else "prism"
    R.shell(ell(0, 18, 0, 13, 12), (-14, 14, 19, 31, -14, 14), domekey((0, 18, 0), 8, "gold", "prism", rings=(1, 10), ring="marble", w=.75, eye=2.6, eyek="g_lblue", phase=22.5, alt=scale))
    R.disc(3.2, 30, "marble", r0=1.7); R.disc(1.6, 30, "e_cyan"); R.disc(1.2, 31, "gold")
    # water falls in four of the arches, open passages in the other four
    for x in range(-15, 16):
        for z in range(-15, 16):
            d, u, i = skin(x, 0, z)
            if i % 2 == 1 and 12.4 < d <= 13.4:
                for h in range(1, 13):
                    if in_arch(u, h, 3.4, 1, 8): R.put(x, h, z, ("e_lblue" if round(u) % 3 == 0 and (h + round(u)) % 5 < 3 else "g_lblue" if round(u) % 2 else "g_cyan"))
    # ---------------------------------------------------------------- colonnades: two rows of columns, beams, planter boxes with hanging green
    for (x, z), (s, l, q) in WAY.items():
        if math.hypot(x, z) < 15.6 or min(math.hypot(x - a, z - b) for a, b in HP) < 7.4: continue
        a = abs(q); m = l % 4.4
        if 2.4 < a <= 3.6:
            R.put(x, 10, z, "marble"); R.put(x, 9, z, "marble" if m < 2.2 else "gold" if False else "marble")
            if m < 1.05: [R.put(x, h, z, "basalt" if h == 1 else "gold" if h == 8 else "qpil") for h in range(1, 9)]
        elif 3.6 < a <= 4.6: R.put(x, 10, z, "mst", None or ("e" if (x > 0) == (q > 0) else "w") + "u") if False else R.put(x, 11, z, "marble", over=False)
        if 2.4 < a <= 4.6: R.put(x, 11, z, "marble")
        if a <= 2.4 and m < 1.05: R.put(x, 10, z, "darkst"); R.put(x, 9, z, "warm") if a < .55 else None
        if a <= 2.4 and m >= 1.05 and int(l) % 3 == 0: R.put(x, 11, z, "leaf", over=False)
        if 2.8 < a <= 3.8 and int(l / 4.4) % 2 == 0 and m < 2.4: R.put(x, 12, z, "marble"); R.put(x, 13, z, rg.choice(["leaf", "leafb", "leaf"]))
        if a > 3.8 and int(l / 4.4) % 2 == 0 and m < 2.4: [R.put(x, h, z, "leaf", over=False) for h in range(12 - rg.choice([1, 2, 3]), 13)]
    # ---------------------------------------------------------------- the hydrogens: two small round temples with rose glass domes and a proton inside
    for a, b in HP:
        for x in range(-9, 10):
            for z in range(-9, 10):
                d = math.hypot(x, z); X, Z = a + x, b + z
                if 5.5 < d <= 6.6:
                    for h in (9, 10): R.put(X, h, Z, "gold" if h == 9 and round(math.degrees(math.atan2(x, z))) % 30 < 8 else "marble")
                if 6.6 < d <= 7.6: R.put(X, 10, Z, "marble"); R.put(X, 9, Z, "mst", OPP[side(x, z)] + "u")
        for i in range(8):
            t = math.radians(22.5 + 45 * i); x, z = round(a + 6 * math.sin(t)), round(b + 6 * math.cos(t)); [R.put(x, h, z, "basalt" if h == 1 else "gold" if h == 8 else "qpil") for h in range(1, 9)]
        R.shell(ell(a, 10, b, 6, 6), (a - 7, a + 7, 11, 17, b - 7, b + 7), domekey((a, 10, b), 8, "marble", "g_pink", rings=(1,), w=.5, eye=1.1, eyek="e_red", alt=lambda x, h, z, i: "g_red" if h in (13,) else "g_pink"))
        R.disc(4.2, 0, "g_red", a, b, r0=3.2); R.disc(1.6, 0, "e_red", a, b); R.put(a, 1, b, "marble"); R.put(a, 2, b, "marble"); R.box(a - 1, a + 1, 4, 4, b, b, "e_red"); R.box(a, a, 3, 5, b, b, "e_red"); R.box(a, a, 4, 4, b - 1, b + 1, "e_red")
        for q in range(0, 360, 5): x, z = polar(3.2, q); R.put(a + x, round(4 + math.sin(math.radians(q + 40)) * 1.3), b + z, "gold", over=False)
        for q in (50, 170, 290):                                                              # the electron's ring stands on three thin posts
            x, z = polar(3.2, q); x, z = round(a + x), round(b + z); t = min([h for h in range(1, 8) if R.get(x, h, z) == "gold"] or [1]); [R.put(x, h, z, "mwall") for h in range(1, t)]
    # ---------------------------------------------------------------- floor and cell: two shells of electrons, tall gas columns, frozen lightning
    R.disc(11.4, 0, "basalt"); R.disc(10.4, 0, "marble", r0=9.6); R.disc(9.6, 0, "g_lblue", r0=8.6); R.disc(5.0, 0, "marble", r0=4.2)
    for i in range(6): x, z = map(round, polar(10, 30 + 60 * i)); R.disc(1.2, 0, "e_yellow", x, z)
    for i in range(2): x, z = map(round, polar(4.6, 90 + 180 * i)); R.put(x, 0, z, "e_yellow")
    R.machine("electrolytic_cell", 0, 1, 1, "s")
    for x, z, c, t in ((-7, -5, "red", 12), (7, -5, "red", 12), (0, -8, "lblue", 6)):             # two of hydrogen for one of oxygen
        for h in range(1, t + 1):
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    if abs(a) + abs(b) == 2: continue
                    R.put(x + a, h, z + b, "marble" if h in (1, t) else ("e_" if a == b == 0 else "g_") + c)
        R.put(x, t + 1, z, "gold")
    bolt = [(0, 5, 0), (1, 6, 0), (1, 7, 1), (0, 8, 1), (-1, 9, 0), (-1, 10, -1), (0, 11, -1), (1, 12, -1), (1, 13, 0), (0, 14, 0), (0, 15, 0), (0, 16, 1), (-1, 17, 1), (0, 18, 0), (0, 19, 0), (0, 20, 0), (0, 21, 0), (0, 22, 0), (0, 23, 0), (0, 24, 0), (0, 25, 0), (0, 26, 0), (0, 27, 0), (0, 28, 0), (0, 29, 0),
            (2, 7, 1), (3, 7, 1), (3, 8, 1), (3, 9, 1), (4, 9, 1), (-2, 10, -1), (-3, 10, -1), (-3, 11, -1), (-3, 12, -1), (-4, 12, -1), (1, 15, 0), (2, 15, 0), (2, 16, 0), (3, 16, 0), (3, 17, 0)]
    for x, h, z in bolt: R.put(x, h, z, "e_white" if h % 3 else "e_yellow")
    R.serv(-7, 6, "e"); R.wires(0, 0, -7, 6, -1, ("power", "h2")); 
    # causeway, lamps and fountains
    R.path((0, 43), (0, 3), "g_cyan"); R.path((0, -5), (0, -22), "g_cyan", lights=False) if False else None
    for z in (17, 22, 27, 32, 37, 42):
        for s in (-1, 1): R.lamppost(s * 3, z, post="mwall", lamp="light")
    for s in (-1, 1):
        for x, z, n in ((9, 24, 5), (15, 20, 8), (16, 12, 4), (10, 17, 3)):
            if (s * x, z) in W: R.jet(s * x, z, 0, n, "g_lblue", "e_lblue"); [R.put(s * x + a, max(1, n - 1), z + b, "g_lblue") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        for x, z in ((7, 28), (12, 27), (18, 17), (6, 20), (13, 16), (20, 13)):
            if (s * x, z) in W and R.get(s * x, 1, z) is None: R.put(s * x, 1, z, "lily")
        for x in range(8, 22):
            for z in range(35, 41):
                e = x in (8, 21) or z in (35, 40); R.put(s * x, 0, z, "grass"); R.put(s * x, 1, z, "hedge" if e else rg.choice(["my_cya", "my_whi", "gl_lbl", "fern", "my_pin"]))
        R.rm(s * 14, 1, 37); R.tree(s * 14, 37, "sakleaf", "saklog", 5, 2.7)
    R.marks["doors"] = [(0, 13, "s")]; R.marks["start"] = (0, 41); R.marks["pins"] = [[-28, 18, 22, "Hydrogen"], [28, 18, 22, "Hydrogen"], [0, 32, 0, "Oxygen"], [-22, 14, 0, "Colonnade"]]
    R.body = lambda x, z: math.hypot(x, z) <= 17 or (x, z) in WAY or min(math.hypot(x - a, z - b) for a, b in HP) <= 7.6
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-46, 34, 76), at=(0, 9, 6), fov=44, sun=.8, env=.7, ex=1.2), dict(n="front", pos=(0, 11, 84), at=(0, 11, 0), fov=44, sun=.6, env=.6, ex=1.2), dict(n="top", pos=(0, 122, 36), at=(0, 4, 8), fov=42, sun=.9, env=.7, ex=1.15),
              dict(n="in", pos=(-6, 4, 9), at=(2, 9, -5), fov=84, sun=.5, env=.5, ex=1.35), dict(n="back", pos=(54, 40, -58), at=(0, 8, 4), fov=42, sun=.8, env=.7, ex=1.2), dict(n="cut", pos=(-40, 62, 66), at=(0, 2, 8), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: h > 7),
              dict(n="walk", pos=(22, 4, 0), at=(29, 5, 12), fov=80, sun=.6, env=.6, ex=1.3)]
    return R
