from arch import *


def house():
    R = Hall("gb15-atom-house", "Alchemical Fission and Fusion", name="The Atom House"); rg = R.rg
    hy = math.hypot; ang = lambda x, z: math.degrees(math.atan2(x, z)) % 360
    side_ = lambda x: "e_lime" if x < -7 else "e_orange" if x > 7 else "e_yellow"
    # nine balls of an iron crystal standing on its corner, one for each family of the periodic table
    BALL = [((0, 35, 0), "white"), ((0, 22, 0), "yellow"), ((0, 8, 0), "purple"), ((0, 17, 13), "red"), ((-11, 17, -6), "cyan"), ((11, 17, -6), "pink"), ((-11, 26, 6), "lime"), ((11, 26, 6), "orange"), ((0, 26, -13), "magenta")]
    # ---------------------------------------------------------------- round court, an atom sign drawn round the house, gardens in its loops
    def petal(x, z):
        b = 9
        for a in (30, 90, 150):
            t = math.radians(a); u, w = x * math.sin(t) + z * math.cos(t), x * math.cos(t) - z * math.sin(t); b = min(b, math.sqrt((u / 28.6) ** 2 + (w / 11.6) ** 2))
        return b
    for x in range(-31, 32):
        for z in range(-31, 47):
            d = hy(x, z); fr = abs(x) <= 14 and 26 <= z <= 45
            if d > 30.4 and not fr: continue
            e = d > 29.4 and not fr or fr and d > 30.4 and (abs(x) == 14 or z == 45); R.put(x, 0, z, "marble" if e else "basalt")
            if d <= 29.4 and d > 18:
                p = petal(x, z)
                if p <= 1:
                    if p > .955 or any(petal(x + a, z + b) > 1 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): R.put(x, 0, z, "e_lblue" if (x + z) % 3 else "g_lblue")
                    elif d > 23.7: R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["my_whi", "my_lim", "fern", "gl_lim"] if x < 0 else ["my_whi", "my_ora", "fern", "gl_ora"]))
    # ---------------------------------------------------------------- the pavilion
    RW, N = 18.5, 24
    def front(u, v, hw, i):
        t = (i + .5) / N * 360 - 7.5; c = side_(18 * math.sin(math.radians(t))); a = abs(u); p = a > hw - .7; door = i in (0, 1, 23)
        if v == 0: return "basalt", None
        if p: return "marble", None
        if door: return (None, None) if v <= 5 else (c if v == 6 else "marble", None)
        if v == 1: return "basalt", None
        if v >= 8: return "marble" if v == 9 else "gold", None
        return ("iron" if v == 4 else c), None
    def arches(u, v, hw, i):
        a = abs(u); wide = i in (0, 1, 23)
        if a > hw - .75: return ("gold" if v in (1, 7) else "marble"), None
        top = 6 + (2 if a < .8 else 1 if a < 1.6 else 0)
        if v == top and v < 9: return "gold", None
        if v > top: return ("e_" + ["red", "orange", "yellow", "cyan", "lime", "magenta", "white", "pink", "purple"][i % 9] if v == 9 and a < 1.6 else "marble"), None
        return None, None
    R.round(RW, N, front, 9, phase=7.5); R.round(21.0, N, arches, 9, phase=7.5)
    fam = ["e_red", "e_orange", "e_yellow", "e_cyan", "e_lime", "e_magenta", "e_white", "e_pink", "e_purple"]
    for x in range(-23, 24):
        for z in range(-23, 24):
            d = hy(x, z); t = ang(x, z)
            if d > 22.3: continue
            if d <= 17.9 and R.get(x, 0, z) != "marble": R.put(x, 0, z, "marble" if 16.6 < d <= 17.6 else "basalt")
            if 19 < d < 20.6: R.put(x, 0, z, "marble")
            if d <= 4.6: continue
            # the roof shows the four electron shells of iron: 2, 8, 14 and 2
            k = "basalt" if d > 7 else "clear"
            for r, n, p in ((8.4, 2, 90), (11.4, 8, 22.5), (14.4, 14, 0), (17.4, 2, 90)):
                if abs(d - r) <= .5: k = "e_white" if abs((t - p + 180 / n) % (360 / n) - 180 / n) * math.pi / 180 * r < 1.1 else "g_lblue"
            if 6.2 < d <= 7: k = "marble"
            if d > 19.4: k = "marble"
            if d > 21.5: k = "gold"
            R.put(x, 10, z, k)
            if d > 21.5: R.put(x, 11, z, "marble" if int(t / 5) % 3 == 0 else "mwall"); R.put(x, 12, z, "light") if int(t / 5) % 9 == 0 and int(ang(x + (x > 0) - (x < 0), z) / 5) % 9 != 0 else None
    for i in range(9):                                                                         # under the roof: nine beams of light in the colours of the nine families
        t = math.radians(20 + 40 * i)
        for q in np.arange(7.5, 17.4, .3):
            x, z = round(q * math.sin(t)), round(q * math.cos(t)); R.put(x, 9, z, fam[i], over=False)
    # curved stairs up to the terrace, left and right
    for s in (-1, 1):
        for x in range(12, 29):
            for z in range(-3, 26):
                d = hy(x, z); t = ang(x, z)
                if not 21.5 < d <= 26.3 or not 46 <= t < 76: continue
                i = int((t - 46) / 30 * 12); h = min(i + 1, 10)
                tx, tz = math.cos(math.radians(t)), -math.sin(math.radians(t)); f = ("e" if s > 0 else "w") if abs(tx) > abs(tz) else ("n" if tz < 0 else "s")
                for q in range(1, h): R.put(s * x, q, z, ("e_lime" if s < 0 else "e_orange") if d > 25.3 and i % 3 and 2 <= q <= h - 2 else "marble")
                for q in range(h, 14): R.rm(s * x, q, z)
                if d > 25.3: R.put(s * x, h, z, "marble"); R.put(s * x, h + 1, z, "marble" if i % 3 == 0 else "mwall"); R.put(s * x, h + 2, z, "light") if i % 6 == 0 and int((ang(x + 1, z) - 46) / 30 * 12) % 6 != 0 else None
                elif d <= 22.4 and i < 9: R.put(s * x, 10, z, "gold"); R.put(s * x, 11, z, "mwall"); [R.put(s * x, q, z, "marble") for q in range(1, h + 1)]
                elif i < 10: R.put(s * x, h, z, "mst", f)
                else: R.put(s * x, 10, z, "marble")
    # ---------------------------------------------------------------- balls and tubes
    C = {c: k for c, k in BALL}; P = [c for c, k in BALL]; dist = lambda a, b: math.dist(a, b)
    J = [(P[1], q) for q in P if q != P[1]] + [(a, b) for i, a in enumerate(P) for b in P[i + 1:] if P[1] not in (a, b) and dist(a, b) < 16.6]
    for a, b in J:
        if a[0] == b[0] and a[2] == b[2]: continue
        n = 60; path = [tuple(a[i] + (b[i] - a[i]) * q / n for i in range(3)) for q in range(n + 1)]; T = Tube(path, 1.05); L = dist(a, b)
        for p, dep, i, o in T.cells():
            s = i / n * L
            if s < 4 or s > L - 4: continue
            m = int(round(s)) % 4 == 2; R.put(*p, "e_" + (C[a] if s < L / 2 else C[b]) if m else "iron", over=False)
    for (cx, ch, cz), k in BALL:
        ball = lambda X, H, Z: (X - cx) ** 2 + (H - ch) ** 2 + (Z - cz) ** 2 <= 4.5 ** 2
        def skin(x, h, z):
            y, X, Z = h - ch, x - cx, z - cz; q = hy(X, Z); t = (math.degrees(math.atan2(X, Z)) + 22.5) % 45
            if y == 0: return "e_" + k
            if abs(y) >= 4: return "e_" + k if q < 1.5 else "iron"
            if abs(y) == 2 and abs(t - 22.5) * math.pi / 180 * q < .5: return "e_" + k
            return "silv" if abs(y) == 1 or abs(y) == 3 else "iron"
        R.carve(lambda X, H, Z: (X - cx) ** 2 + (H - ch) ** 2 + (Z - cz) ** 2 <= 3.5 ** 2, (cx - 5, cx + 5, ch - 5, ch + 5, cz - 5, cz + 5))
        R.shell(ball, (cx - 5, cx + 5, ch - 5, ch + 5, cz - 5, cz + 5), skin, bottom=True, top=True)
    # the lift tube: a ladder on the axis through the three middle balls, with a door onto the terrace
    for h in range(7, 36):
        R.put(0, h, 0, "ladder", "s"); R.put(0, h, -1, "silv")
        tube = 13 <= h <= 17 or 27 <= h <= 30
        for a, b in ((1, 0), (-1, 0), (0, 1)): R.put(a, h, b, "clear") if tube else R.rm(a, h, b)
        if tube:
            for a, b in ((1, -1), (-1, -1), (1, 1), (-1, 1)): R.put(a, h, b, "iron")
    for (cx, ch, cz), k in BALL[:3]:                                                           # floors in the three balls you can visit
        f = ch - 2
        for x in range(-4, 5):
            for z in range(-4, 5):
                d = hy(x, z)
                if d <= 3.7 and (x, z) not in ((0, 0), (0, -1)): R.put(x, f, z, "marble" if d > 2.6 else "e_" + k if d < 1.5 else "basalt")
        for z in (-2, 2):
            for x in (-2, 2): R.put(x, f + 1, z, "bench", "s" if z < 0 else "n", over=False)
    for x in range(-1, 2):                                                                     # the top of the lowest ball opens onto the roof
        for z in range(1, 7):
            for h in (11, 12): R.rm(x, h, z)
            R.put(x, 10, z, "marble" if z < 6 else R.get(x, 10, z) or "marble")
    # ---------------------------------------------------------------- three pairs of legs
    for dx, dz in ((0, 1), (.857, -.514), (-.857, -.514)):
        for s in (-1, 1):
            a = (dx * 17.2, 16.6, dz * 17.2); b = (dx * 28 + s * dz * 6.4, 1, dz * 28 - s * dx * 6.4); n = 80
            T = Tube([tuple(a[i] + (b[i] - a[i]) * q / n for i in range(3)) for q in range(n + 1)], .72)
            for p, dep, i, o in T.cells():
                if p[1] < 1 or p[1] <= 12 and hy(p[0], p[2]) < 22.4 or (R.get(*p) or "").startswith("e_") or R.get(*p) == "silv" or R.get(*p) == "plati": continue
                R.put(*p, "iron")
            for x in range(-2, 3):
                for z in range(-2, 3):
                    if hy(x, z) < 2.5: q = (round(b[0]) + x, round(b[2]) + z); R.put(q[0], 0, q[1], "marble"); R.rm(q[0], 1, q[1]) if kind(R.get(q[0], 1, q[1]) or "marble") in ("plant", "gplant") else None; R.put(q[0], 1, q[1], "gold" if hy(x, z) > 1.5 else "marble", over=False)
    # ---------------------------------------------------------------- the machine hall and a ring of element samples round it
    from r_f import atomhall
    room = atomhall(); R.embed(room, keep=lambda x, h, z: hy(x, z) <= 17.4 and not (h == 0 and hy(x, z) > 16.6 and room.get(x, h, z) == "basalt"))
    for i, k in enumerate(["alum", "siliB", "cobal", "nick", "copper", "silv", "tin", "plati", "gold", "iridi", "lead", "coalb", "lapisb", "yell_b", "helium", "neon", "argon", "krypton", "xenon", "iron"]):
        t = math.radians(30 + 15.79 * i); x, z = round(15.6 * math.sin(t)), round(15.6 * math.cos(t))
        if abs(x) <= 13 and abs(z) <= 13: continue
        if any((x, h, z) in R.c for h in (1, 2, 3)): continue
        R.put(x, 1, z, "marble"); R.put(x, 2, z, k); R.put(x, 3, z, "clear")
    # ---------------------------------------------------------------- forecourt: two round pools, green for splitting, orange for joining
    for s, lit, gl in ((-1, "e_lime", "g_lime"), (1, "e_orange", "g_orange")):
        cx, cz = s * 8, 37
        for x in range(-5, 6):
            for z in range(-5, 6):
                q = hy(x, z)
                if q > 5.4: continue
                R.put(cx + x, 0, cz + z, "marble" if q > 4.4 else lit if q < 1 or 2.6 < q <= 3.5 else gl)
                R.put(cx + x, 1, cz + z, "marble" if q > 4.4 else "water")
        for x in range(-1, 2):
            for z in range(-1, 2): R.put(cx + x, 1, cz + z, "marble") if abs(x) + abs(z) < 2 else None
        for h, r in ((2, 0), (3, 1), (4, 0)):
            for x in range(-r, r + 1):
                for z in range(-r, r + 1):
                    if abs(x) + abs(z) <= r: R.put(cx + x, h, cz + z, "gold" if h == 2 else lit)
    R.path((0, 45), (0, 12), "g_white")
    R.marks["doors"] = [(0, 28, "s")]; R.marks["start"] = (0, 43)
    R.marks["pins"] = [[-8, 9, -10, "Fission: splits elements"], [8, 9, -10, "Fusion: joins elements"], [0, 1, 1, "Periodic table, 118 tiles"], [0, 41, 0, "Viewing ball: noble gases"], [0, 12, 16, "Roof terrace"]]
    R.body = lambda x, z: hy(x, z) <= 21.5
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="ball", pos=(-9, 40, 22), at=(0, 33, 0), fov=40, sun=.8, env=.7, ex=1.2), dict(n="view", pos=(2.4, 35.4, 2.2), at=(-2, 33, -3), fov=100, sun=.8, env=.7, ex=1.2), dict(n="ring", pos=(-15.2, 2.7, 7), at=(-10, 3, -14), fov=92, sun=.6, env=.6, ex=1.2),
              dict(n="hero", pos=(-42, 30, 84), at=(0, 15, 6), fov=46, sun=.8, env=.65, ex=1.2), dict(n="front", pos=(0, 17, 98), at=(0, 17, 0), fov=40, sun=.7, env=.6, ex=1.2), dict(n="in", pos=(0, 4.6, 14.6), at=(0, 4.6, -6), fov=96, sun=.6, env=.6, ex=1.2),
              dict(n="back", pos=(48, 38, -62), at=(0, 16, 0), fov=45, sun=.8, env=.65, ex=1.2), dict(n="top", pos=(0, 100, 30), at=(0, 5, 4), fov=42, sun=.9, env=.7, ex=1.15), dict(n="roof", pos=(-17, 12.4, 9), at=(2, 17, -2), fov=84, sun=.7, env=.6, ex=1.2),
              dict(n="cut", pos=(-46, 26, 52), at=(0, 16, 0), fov=46, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: x < 0 and z > 0 and h > 0)]
    return R
