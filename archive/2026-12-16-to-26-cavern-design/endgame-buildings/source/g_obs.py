from arch import *


ORION = ([(-2.6, 4.2, "e_orange"), (2.1, 3.7, "e_white"), (-1, -.1, "e_white"), (0, .3, "e_white"), (1, .7, "e_white"), (-2.1, -4.3, "e_white"), (2.7, -3.9, "e_lblue")], [(0, 1), (0, 2), (1, 4), (2, 3), (3, 4), (2, 5), (4, 6)])
DIPPER = ([(-6.2, -1.6, "e_white"), (-3.9, .6, "e_white"), (-2, 1, "e_white"), (0, .8, "e_white"), (.4, -1.8, "e_white"), (3.4, -2.2, "e_white"), (4, 1.2, "e_yellow")], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 5), (5, 6), (6, 3)])
CASSIO = ([(-4.2, 1.8, "e_white"), (-2.2, -1.2, "e_white"), (0, .9, "e_white"), (2.1, -1.8, "e_yellow"), (4, 1.2, "e_white")], [(0, 1), (1, 2), (2, 3), (3, 4)])
SWAN = ([(0, 4.4, "e_lblue"), (0, 1.6, "e_white"), (0, -1.6, "e_white"), (0, -4.6, "e_orange"), (-3.8, .6, "e_white"), (3.8, 2.4, "e_white")], [(0, 1), (1, 2), (2, 3), (1, 4), (1, 5)])
LION = ([(3, -1.8, "e_lblue"), (3.1, .3, "e_white"), (2.1, 1.7, "e_yellow"), (2.7, 3.2, "e_white"), (4.4, 3.6, "e_white"), (-2.4, 1.5, "e_white"), (-4.8, -.7, "e_white"), (-2.2, -1.3, "e_white")], [(0, 1), (1, 2), (2, 3), (3, 4), (2, 5), (5, 6), (6, 7), (7, 0), (5, 7)])
SCORP = ([(3.2, 4.3, "e_white"), (3.4, 2.6, "e_white"), (3, .9, "e_white"), (1.1, 1.7, "e_red"), (.1, -.3, "e_white"), (-.2, -2.3, "e_white"), (-1, -4, "e_white"), (-2.9, -3.9, "e_white"), (-3.4, -2.2, "e_white")], [(0, 1), (1, 2), (1, 3), (3, 4), (4, 5), (5, 6), (6, 7), (7, 8)])


def observatory():
    R = Hall("gb16-star-observatory", "Combination Crafting and the 9x9 table", name="The Star Observatory"); rg = R.rg
    hy = math.hypot; ang = lambda x, z: math.degrees(math.atan2(x, z)) % 360
    RR, SPR, T, EX = 14, 13, 10, 28                                                           # rotunda radius, foot of the dome, roof walk, middle of the end domes
    # ---------------------------------------------------------------- terrace and forecourt
    def on(x, z):
        d = hy(x, z); return d <= 21.5 or abs(x) <= 34 and -12.5 <= z <= 15.5 or hy(abs(x) - 30, z) <= 12.5 or hy(abs(x) - 30, z - 3) <= 12.5 or abs(x) <= 23 and 0 <= z <= 46
    for x in range(-44, 45):
        for z in range(-24, 48):
            if on(x, z): R.put(x, 0, z, "marble" if not all(on(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1))) else "basalt")
    # ---------------------------------------------------------------- wings and end pavilions
    def bay(H, c="e_lblue", k2="g_blue"):
        def f(u, v, hw, i):
            a = abs(u); p = a > hw - .7
            if v == 0: return "basalt", None
            if v == H: return "marble", "marble"
            if v == H - 1: return "lapisb", ("gold" if p else None)
            if v == H - 2: return "marble", None
            if p: return "marble", ("quartz" if v > 1 else "marble")
            if v == 1: return "basalt", None
            if a > 1.6: return "marble", None
            return (c if a < .8 or v % 3 == 2 else k2), None
        return f
    for s in (-1, 1):
        for z, d in ((6, 1), (-6, -1)): R.wall("x", z, min(s * 13, s * 22), max(s * 13, s * 22), d, 2, bay(T), T)
        for x in range(12, 24):
            for z in range(-7, 8):
                R.put(s * x, T, z, "marble" if abs(z) >= 6 else "basalt")
                if abs(z) == 7: R.put(s * x, T + 1, z, "marble" if x % 4 == 0 else "mwall")
                if abs(z) <= 5: [R.rm(s * x, h, z) for h in range(1, T)]
        R.round(7.5, 16, bay(T + 2), T + 2, cx=s * EX, phase=11.25)
        for x in range(-9, 10):
            for z in range(-9, 10):
                d = hy(x, z)
                if d <= 7: [R.rm(s * EX + x, h, z) for h in range(1, T + 3)]; R.put(s * EX + x, 0, z, "marble" if 5.6 < d <= 6.6 else "basalt")
                if 7 < d <= 9.3: R.put(s * EX + x, T + 2, z, "gold" if d > 8.4 else "marble")
        for z in range(-1, 2):                                                                 # ways through from the wing
            for x in range(20, 23): [R.rm(s * x, h, z) for h in range(1, 6)]; R.put(s * x, 0, z, "marble")
        for z in (-2, 2): [R.put(s * 21, h, z, "gold") for h in range(1, 7)]
        for z in range(-2, 3): R.put(s * 21, 6, z, "gold")
    # sun dome on the right, moon dome on the left
    dome = lambda cx, ch, cz, r: (lambda X, H, Z: ((X - cx) ** 2 + (H - ch) ** 2 + (Z - cz) ** 2 <= (r + .35) ** 2) & (H >= ch))
    def sun(x, h, z):
        X, Z = x - EX, z; q = hy(X, Z); t = ang(X, Z); rib = abs((t + 15) % 30 - 15) * math.pi / 180 * q
        if h == T + 3: return "gold"
        return "e_yellow" if q < 1.6 else "e_orange" if rib < .55 and (h - T) % 2 == 0 or rib < .3 else "gold"
    crat = [(-.6, .5, .62, .3), (.45, .6, .66, .24), (.1, .35, .93, .2), (-.2, .85, -.48, .3), (.6, .4, -.7, .3), (.86, .4, .3, .2)]
    def moon(x, h, z):
        v = np.array([x + EX, h - T - 2, z]) / 7.2; n = v / max(1e-6, np.linalg.norm(v)); lit = -.62 * n[0] + .3 * n[1] + .72 * n[2]
        if h == T + 3: return "silv"
        c = any(np.linalg.norm(n - np.array(q[:3]) / np.linalg.norm(q[:3])) < q[3] for q in crat)
        return ("quartz" if c else "e_white") if lit > .55 else ("stone" if c else "silv")
    R.shell(dome(EX, T + 2, 0, 7), (EX - 9, EX + 9, T + 3, T + 10, -9, 9), sun); R.shell(dome(-EX, T + 2, 0, 7), (-EX - 9, -EX + 9, T + 3, T + 10, -9, 9), moon)
    # ---------------------------------------------------------------- rotunda with a walk round it
    N = 24
    R.carve(drum(0, 0, RR - 1, 1, SPR + 2), (-14, 14, 1, SPR + 2, -14, 14))
    R.round(RR, N, bay(SPR, "e_blue", "g_blue"), SPR, phase=7.5)
    for x in range(-19, 20):
        for z in range(-19, 20):
            d = hy(x, z); t = ang(x, z)
            if 14.6 < d <= 18.6 and abs(z) > 7:
                R.put(x, T, z, "marble" if d > 17.6 or d < 15.6 else "basalt")
                if d > 17.8 and not (z > 0 and abs(x) < 10): R.put(x, T + 1, z, "marble" if int(t / 5) % 3 == 0 else "mwall")
    for i in range(24):                                                                        # columns under the walk
        t = 15 * i + 7.5; x, z = 17.6 * math.sin(math.radians(t)), 17.6 * math.cos(math.radians(t)); x, z = round(x), round(z)
        if abs(z) > 8 and not (z > 0 and abs(x) < 9): R.column(x, z, 1, T - 1, k="qpil", cap="gold")
    for x in range(-13, 14):
        for z in range(-13, 14):
            d = hy(x, z); t = ang(x, z)
            if d <= 13.4: R.put(x, 0, z, "marble" if 9.4 < d <= 10.3 or d > 12.6 else "basalt")
    for i in range(12):                                                                        # twelve months of stars in the floor ring
        t = math.radians(30 * i + 15); x, z = round(11.4 * math.sin(t)), round(11.4 * math.cos(t)); R.put(x, 0, z, "e_yellow"); [R.put(x + a, 0, z + b, "g_blue") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if R.get(x + a, 0, z + b) == "basalt"]
    # the great dome: a real night sky, right way round from inside
    cells = {}
    def night(x, h, z):
        cells[(x, h, z)] = 1
        if h == SPR + 1: return "gold" if int(ang(x, z) / 6) % 2 else "bronze"
        return "c_blue"
    R.shell(dome(0, SPR, 0, RR), (-16, 16, SPR + 1, SPR + 16, -16, 16), night)
    P = [p for p in cells if p[1] > SPR + 1]; V = np.array([[p[0], p[1] - SPR, p[2]] for p in P], float); V /= np.linalg.norm(V, axis=1)[:, None]
    def near(az, alt):
        a, b = math.radians(az), math.radians(alt); d = np.array([math.cos(b) * math.sin(a), math.sin(b), math.cos(b) * math.cos(a)]); return P[int((V @ d).argmax())]
    for _ in range(60): R.put(*P[rg.randrange(len(P))], rg.choice(["lapisb", "lapisb", "lapisb", "lapisb", "e_blue"]))
    for (S, L), az0, alt0 in ((ORION, 37, 37), (DIPPER, -40, 40), (CASSIO, 98, 38), (SWAN, -98, 38), (LION, 152, 37), (SCORP, -152, 37)):
        pos = [(az0 - 4.25 * a / math.cos(math.radians(alt0 + 4.25 * b * .8)), alt0 + 4.25 * b) for a, b, k in S]
        for i, j in L:
            for q in np.linspace(0, 1, 24): R.put(*near(pos[i][0] + (pos[j][0] - pos[i][0]) * q, pos[i][1] + (pos[j][1] - pos[i][1]) * q), "c_lblue")
        for (a, b, k), q in zip(S, pos): R.put(*near(*q), k)
    # the slit and the great telescope
    for (x, h, z) in list(cells):
        if z > 0 and abs(x) <= 2 and h < SPR + RR: R.rm(x, h, z)
        elif z > -1 and abs(x) == 3: R.put(x, h, z, "gold")
    for x in range(-2, 3): R.put(x, SPR + RR, 0, "gold")
    a, b = np.array((0, 8.2, -6.0)), np.array((0, 32.2, 18.0)); n = 160; pts = [tuple(a + (b - a) * q / n) for q in range(n + 1)]
    w = [1.0 if q < 14 else 1.55 if q < 74 else 2.05 if q < 138 else 2.6 for q in range(n + 1)]; T_ = Tube(pts, w)
    for p, dep, i, o in T_.cells():
        if i in (0, n) and float(np.dot(o, T_.T[i])) * (1 if i else -1) > .35: continue
        band = i < 8 or 12 <= i < 18 or 70 <= i < 78 or 104 <= i < 108 or 134 <= i < 142 or i > 154
        if dep >= .75 and i > 146: k = "e_lblue"
        elif dep >= 1.1: continue
        else: k = "gold" if band else "copper"
        R.put(*p, k)
    for x in range(-13, 14):                                                                   # the bridge that carries it, with counterweights
        for h in (13, 14):
            if abs(x) >= 2 and R.get(x, h, 0) in (None, "gold", "bronze", "lapisb") and hy(x, 0) < 13.6: R.put(x, h, 0, "darkst" if h == 13 else "gold" if x % 3 == 0 else "slate")
    for s in (-1, 1): R.disc(1.6, 15, "gold", s * 5, 0); R.put(s * 5, 16, 0, "e_yellow")
    # ---------------------------------------------------------------- the star bench below, a gallery round it
    from r_f import starbench
    room = starbench(); R.embed(room, keep=lambda x, h, z: hy(x, z) <= 9.4 and h <= 2 or -7 <= x <= -5 and 4 <= z <= 8 and h <= 5)
    for x in range(-13, 14):
        for z in range(-13, 14):
            d = hy(x, z); t = ang(x, z)
            if 10.5 < d <= 13.45:
                R.put(x, 7, z, "marble" if d < 11.5 else "basalt")
                if d < 11.5 and not (abs(x) <= 1 and z < 0): R.put(x, 8, z, "bars" if False else "mwall" if int(t / 5) % 4 else "gold")
    for x in range(-1, 2):                                                                     # the observer's bridge to the eyepiece
        for z in range(-12, -7): R.put(x, 7, z, "marble" if abs(x) == 1 else "g_blue"); [R.rm(x, h, z) for h in (8, 9)] if z > -12 else None
        for z in range(-11, -7): R.put(x, 8, z, "mwall") if abs(x) == 1 and z > -11 else None
    for s in (-1, 1):                                                                          # two stairs along the wall up to the gallery
        for i in range(7):
            for x in (11, 12):
                z = 2 - i if False else 5 - i
                R.put(s * x, 1 + i, z, "mst", "n"); [R.put(s * x, h, z, "marble") for h in range(1, 1 + i)]; [R.rm(s * x, h, z) for h in range(2 + i, 8 + i) if h != 0 and h < 12]
    R.marks["doors"] = [(0, 19, "s")]
    for s in (-1, 1):
        for x in (11, 12, 13):
            for z in (-2, -3): R.rm(s * x, 8, z); R.put(s * x, 7, z, "marble") if hy(x, z) <= 13.4 else None
    # ways from the rotunda into the wings, at floor level and on the roof walk
    for s in (-1, 1):
        for x in range(12, 16):
            for z in range(-10, -5) if False else range(-1, 2): pass
    # ---------------------------------------------------------------- front hall
    for x in range(-9, 10):
        for z in range(13, 21):
            if hy(x, z) < 14.6: continue
            e = abs(x) == 9 or z == 20; R.put(x, 0, z, "basalt")
            for h in range(1, T): R.rm(x, h, z)
            R.put(x, T, z, "marble" if e else "basalt")
            if e:
                pil = abs(x) in (9, 5, 3) and z == 20 or z in (20, 16) and abs(x) == 9
                for h in range(1, T): R.put(x, h, z, "marble" if pil or h in (T - 1,) else "lapisb" if h == T - 2 else ("e_lblue" if abs(x) != 9 else "g_blue") if 2 <= h else "basalt")
    R.wall("x", 20, -9, 9, 1, 1, lambda u, v, hw, i: (None, None) if v < T - 2 else ("lapisb", "gold" if int(abs(u)) % 3 == 0 else None) if v == T - 2 else ("marble", "marble"), T)
    for x in (-9, -5, 5, 9): R.column(x, 21, 1, T - 1, k="qpil", cap="gold")
    for x in range(-4, 5):                                                                     # stepped deco frame round the door
        for h in range(1, T):
            a = abs(x)
            if a <= 2 and h <= 6: R.rm(x, h, 20); R.rm(x, h, 21)
            elif a <= 3 and h <= 7: R.put(x, h, 20, "gold"); R.rm(x, h, 21)
            elif a <= 4 and h <= 8: R.put(x, h, 20, "e_yellow" if h == 8 else "marble")
    for x in range(-2, 3):                                                                     # and through the wall of the rotunda
        for z in range(12, 17):
            for h in range(1, 7): R.rm(x, h, z)
    for x in range(-3, 4):
        for z in (13, 14):
            if hy(x, z) <= 15.6 and (abs(x) == 3 or False): [R.put(x, h, z, "gold") for h in range(1, 8)]
        R.put(x, 7, 14, "gold")
    for x in range(-9, 10):
        for z in (20, 21): R.put(x, T + 1, 20, "marble" if x % 3 == 0 else "mwall")
    for z in range(16, 21): [R.put(s * 9, T + 1, z, "mwall") for s in (-1, 1)]
    # ---------------------------------------------------------------- two grand stairs climb toward the dome, onto the walk round it
    for s in (-1, 1):
        for i in range(T):
            x = 24 - i
            for z in range(8, 13):
                e = z in (8, 12)
                for h in range(1, 1 + i): R.put(s * x, h, z, "marble" if z != 12 or h in (1, i) or x % 3 == 0 else "e_lblue")
                R.put(s * x, 1 + i, z, "marble" if e else "mst", None if e else "w" if s > 0 else "e")
                for h in range(2 + i, 13): R.rm(s * x, h, z)
                if e: R.put(s * x, 2 + i, z, "marble" if x % 3 == 0 else "mwall"); R.put(s * x, 3 + i, z, "light") if x % 6 == 0 else None
        for z in range(8, 13):
            for x in range(11, 15):
                if 14.6 < hy(x, z) <= 19: R.put(s * x, T, z, "marble"); [R.rm(s * x, h, z) for h in range(T + 1, 14)]
        for x in (13, 14): R.put(s * x, T + 1, 12, "mwall") if hy(x, 12) > 17.3 else None
        for x in (13, 14, 15):
            for z in (7, -7): R.rm(s * x, T + 1, z); R.put(s * x, T, z, "marble")
        for z in (8, -8): R.put(s * 13, T, z, "marble"); R.put(s * 14, T, z, "marble")
        # ways from the rotunda into the wings
        for z in range(-5, -2):
            for x in range(12, 17): [R.rm(s * x, h, z) for h in range(1, 6)]; R.put(s * x, 0, z, "marble" if z != -4 else "g_blue")
        for z in (-6, -2): [R.put(s * 14, h, z, "gold") for h in range(1, 7)]
        for z in range(-6, -1): R.put(s * 14, 6, z, "gold")
    # what the wings show: a sky stone meteorite on the left, a golden sundial on the right
    R.disc(2.2, 1, "marble", -18, 1); 
    for x in range(-2, 3):
        for h in range(0, 4):
            for z in range(-2, 3):
                if math.sqrt(x * x + (h - 1.5) ** 2 * 1.3 + z * z) <= 2.1 + .3 * math.sin(x * 2 + z): R.put(-18 + x, 2 + h, 1 + z, "sky" if (x + h * 2 + z) % 5 else "e_orange")
    R.disc(2.6, 1, "marble", 18, 1); R.disc(1.7, 1, "e_yellow", 18, 1); 
    for i in range(4): R.put(18, 2 + i, 2 - i, "gold"); [R.put(18, h, 2 - i, "gold") for h in range(2, 2 + i)]
    # ---------------------------------------------------------------- forecourt: through a golden globe of rings, past the planets
    from r_f import ring3
    c = (0, 8, 33); r = 8.2; tl = math.radians(23.5)
    ring3(R, c, r, (1, 0, 0), (0, 1, 0), "gold", lamp="e_yellow", every=30, minh=1)
    ring3(R, c, r, (1, 0, 0), (0, 0, 1), "copper", lamp="e_orange", every=45, minh=1, over=False)
    R.line((-3, 15, 33), (3, 1, 33), "bronze")
    for x in range(-2, 3):
        for h in range(-2, 3):
            for z in range(-2, 3):
                if math.sqrt(x * x + h * h + z * z) <= 2.3: R.put(x, 8 + h, 33 + z, "e_lblue" if (x * 2 + h * 3 + z) % 5 < 3 else "c_green" if (x * 2 + h * 3 + z) % 5 == 3 else "quartz")
    def planet(cx, cz, r, key, ring=None):
        ch = int(r) + 3
        R.disc(1.5, 1, "marble", cx, cz); R.put(cx, 2, cz, "marble"); [R.put(cx, h, cz, "gold") for h in range(2, 4)]
        m = int(r + 1)
        for x in range(-m, m + 1):
            for h in range(-m, m + 1):
                for z in range(-m, m + 1):
                    d = math.sqrt(x * x + h * h + z * z)
                    if d <= r + .2: R.put(cx + x, ch + h, cz + z, key(x, h, z))
        if ring:
            for x in range(-m - 3, m + 4):
                for z in range(-m - 3, m + 4):
                    d = hy(x, z)
                    if r + 1 < d <= r + 2.4: R.put(cx + x, ch + round(-x * .28), cz + z, ring if d > r + 1.7 else "e_yellow" if int(ang(x, z) / 15) % 3 == 0 else ring)
    jup = lambda x, h, z: "e_red" if h == -1 and z > 0 and x in (0, 1) else ["t_brown", "c_orange", "t_white", "e_orange", "t_white", "c_orange", "t_brown"][h + 3]
    ear = lambda x, h, z: "e_lblue" if h == 0 else "c_green" if (x + z * 2 + h) % 3 == 0 else "c_blue"
    for s, L in ((-1, [(40, 18, 1, lambda x, h, z: "e_silver" if h == 0 else "stone", None), (40, 11, 1.4, lambda x, h, z: "e_red" if h == 0 else "rsand", None), (31, 18, 2, lambda x, h, z: "e_blue" if h == 0 else "lapisb", None), (22, 18, 3, jup, None)]),
                 (1, [(40, 18, 1.4, lambda x, h, z: "e_yellow" if h == 0 else "endst", None), (40, 11, 1.7, ear, None), (31, 18, 2, lambda x, h, z: "e_cyan" if h == 0 else "prism", None), (22, 17, 2.4, lambda x, h, z: "e_yellow" if h == 0 else "endst" if h % 2 else "gold", "bronze")])):
        for z, x, r_, key, rk in L: planet(s * x, z, r_, key, rk)
    for s in (-1, 1):                                                                          # lawns with starflowers between
        for x in range(7, 22):
            for z in range(22, 45):
                if R.get(s * x, 0, z) != "basalt" or hy(x, z - 33) < 10.4 or x in (14, 15) or z in (26, 27, 36): continue
                R.put(s * x, 0, z, "grass"); 
                if R.get(s * x, 1, z) is None: R.put(s * x, 1, z, rg.choice(["my_whi", "my_yel", "gl_lbl", "fern", "tgrass", "tgrass"]))
    R.path((0, 46), (0, 4), "g_blue")
    # globes under the end domes: the moon on the left, the sun on the right
    for s, key in ((-1, lambda x, h, z: "stone" if (x * 3 + h * 5 + z * 2) % 7 < 2 else "e_white" if x < 0 else "silv"), (1, lambda x, h, z: "e_orange" if (x * 2 + h * 3 + z * 5) % 5 < 2 else "e_yellow")):
        cx = s * EX
        for x in range(-3, 4):
            for h in range(-3, 4):
                for z in range(-3, 4):
                    if math.sqrt(x * x + h * h + z * z) <= 3.2: R.put(cx + x, 7 + h, z, key(x, h, z))
        for h in (1, 2, 3): R.put(cx, h, 0, "gold")
        R.disc(1.5, 1, "marble", cx, 0); R.put(cx, 2, 0, "gold")
        for h in range(11, 19): R.put(cx, h, 0, "gold", over=False)
        for x, z, f in ((-5, 0, "w"), (5, 0, "e"), (0, -5, "n"), (0, 5, "s")): R.put(cx + x, 1, z, "bench", OPP[f]) if (x, z) != (-5 * s, 0) else None
    R.marks["start"] = (0, 44); R.marks["pins"] = [[0, 3, 0, "Crafting core"], [6, 3, -5, "9 by 9 table"], [0, 33, 17, "Great telescope"], [-28, 21, 0, "Moon dome"], [28, 21, 0, "Sun dome"]]
    R.body = lambda x, z: hy(x, z) <= 18.8 or hy(abs(x) - 28, z) <= 9.4 or abs(x) <= 25 and -7 <= z <= 12.5 or abs(x) <= 10 and 0 <= z <= 21.5
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-46, 32, 84), at=(-1, 12, 8), fov=48, sun=.75, env=.6, ex=1.2), dict(n="front", pos=(0, 20, 104), at=(0, 13, 0), fov=44, sun=.7, env=.6, ex=1.2), dict(n="in", pos=(-.6, 9.8, 9.9), at=(0, 8.4, -5), fov=98, sun=.45, env=.5, ex=1.35),
              dict(n="back", pos=(52, 34, -64), at=(0, 12, 2), fov=48, sun=.8, env=.65, ex=1.2), dict(n="dome", pos=(-30, 34, 34), at=(0, 21, 0), fov=52, sun=.75, env=.6, ex=1.2), dict(n="floor", pos=(1.2, 2.7, 11), at=(-.5, 7, -4), fov=94, sun=.45, env=.5, ex=1.35),
              dict(n="top", pos=(0, 100, 30), at=(0, 5, 9), fov=46, sun=.9, env=.7, ex=1.15), dict(n="cut", pos=(-52, 26, 44), at=(0, 12, 0), fov=48, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: h > 0 and z > 0 and x < 2 and not (abs(x) <= 3 and h > 8 and hy(x, 0) < 4))]
    return R
