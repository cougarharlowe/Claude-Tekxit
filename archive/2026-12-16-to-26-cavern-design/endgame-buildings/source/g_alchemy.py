from arch import *


def flask(R, cx, cz, c, r, nr, top, col, level, seed=0, bottom=0, glint=True):
    """A round glass flask: ball round height c, neck to `top` with a lip, coloured water up to `level`. bottom = lowest layer drawn."""
    hs = np.arange(c - r - 1, top + 1.01, .25); P = []
    for h in hs:
        q = r * r - (h - c) ** 2; b = math.sqrt(q) if q > 0 else 0
        P.append(max(b, nr if h > c else 0) if h < top - .6 else nr + 1)
    P = np.array(P); e, g, e2 = "e_" + col[0], "g_" + col[0], "e_" + col[1]
    f = lambda X, H, Z: np.hypot(X - cx, Z - cz) <= np.interp(H, hs, P) + .35
    def key(x, h, z):
        if h < bottom: return None
        q = math.hypot(x - cx, z - cz); t = math.degrees(math.atan2(x - cx, z - cz)) % 360
        if h == round(top): return "gold" if q > nr - .2 else None
        if abs(h - (c + math.sqrt(max(0, r * r - nr * nr)))) < .9 and q <= nr + 1.2: return "copper"
        if h <= level: return e if (int(t / 22.5) * 3 + h * 2) % 5 < 2 else e2 if (int(t / 22.5) + h) % 7 == 0 else g
        if glint and h < c + r * .8 and h > c + r * .1 and (18 < t < 18 + 200 / r or 205 < t < 205 + 160 / r): return "e_white"
        return "g_white" if (int(t / 15) + h) % 9 == 0 else "clear"
    m = int(r + 2); R.shell(f, (cx - m, cx + m, int(c - r - 1), int(top), cz - m, cz + m), key, bottom=True)
    rg = random.Random(seed)
    for x in range(-m, m + 1):                                                                 # the water's surface and bubbles
        for z in range(-m, m + 1):
            if math.hypot(x, z) <= math.sqrt(max(0, r * r - (level - c) ** 2)) - .6: R.put(cx + x, level, cz + z, g if (x * 3 + z * 5) % 11 else e, over=False)
    for _ in range(int(r * r * .6)):
        t = rg.random() * 6.283; q = rg.random() ** .6 * r * .75; h = rg.uniform(max(bottom + 1, c - r * .8), level + r * .35)
        x, z = round(cx + q * math.sin(t)), round(cz + q * math.cos(t))
        if (q * q + (h - c) ** 2) < (r - 1.2) ** 2: R.put(x, round(h), z, e2 if rg.random() < .6 else "e_white", over=False)


def pot(R, cx, cz, h0, r, top, n=12, lamp="e_orange"):
    """Copper still: a fat onion that draws in to a neck."""
    prof = [(0, .80), (.10, .95), (.25, 1.0), (.42, .90), (.58, .66), (.72, .42), (.86, .27), (1, .22)]
    hs = [h0 + a * (top - h0) for a, _ in prof]; P = [b * r for _, b in prof]
    f = lambda X, H, Z: np.hypot(X - cx, Z - cz) <= np.interp(H, hs, P) + .35
    def key(x, h, z):
        q = math.hypot(x - cx, z - cz); t = (math.degrees(math.atan2(x - cx, z - cz)) + 180 / n) % (360 / n) - 180 / n; off = abs(t) * math.pi / 180 * q; u = (h - h0) / (top - h0)
        if h == h0 or abs(u - .46) < .5 / (top - h0) or abs(u - .8) < .5 / (top - h0): return "gold"
        if off < .75: return "bronze"
        if .17 < u < .34 and off > math.pi * q / n - 1.2: return lamp
        return "copper"
    m = int(r + 2); R.shell(f, (cx - m, cx + m, h0, top, cz - m, cz + m), key)


def palace():
    R = Hall("gb10-alchemists-palace", "Distillation Tower and Chemical Reactor", name="The Alchemist's Palace"); rg = R.rg
    TW = [(-12, 12, ("red", "orange")), (12, 12, ("blue", "lblue")), (-12, -12, ("yellow", "white")), (12, -12, ("green", "lime"))]      # fire, water, air, earth
    PV = (-24, 24); hy = math.hypot
    main = lambda x, z, e=0: hy(x, z) <= 13.4 - e
    pav = lambda x, z, e=0: any(hy(x - a, z) <= 8.4 - e for a in PV)
    tow = lambda x, z, e=0: any(hy(x - a, z - b) <= 4.9 - e for a, b, _ in TW)
    wing = lambda x, z, e=0: 10 <= abs(x) <= 18 and abs(z) <= 6 - e
    porch = lambda x, z, e=0: abs(x) <= 7 - e and 11 <= z <= 18 - e
    solid = lambda x, z, e=0: main(x, z, e) or pav(x, z, e) or tow(x, z, e) or wing(x, z, e) or porch(x, z, e)
    # ---------------------------------------------------------------- ground and forecourt
    for x in range(-36, 37):
        for z in range(-20, 41):
            near = any(solid(x + a, z + b) for a, b in ((0, 0), (2, 0), (-2, 0), (0, 2), (0, -2), (1, 1), (-1, 1), (1, -1), (-1, -1)))
            court = z >= 10 and hy(x / 26, (z - 15) / 22) <= 1
            if solid(x, z): R.put(x, 0, z, "basalt")
            elif near or court: R.put(x, 0, z, "basalt")
    for (x, h, z) in [p for p in R.c if not solid(p[0], p[2])]:
        if any((x + a, 0, z + b) not in R.c for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): R.put(x, 0, z, "marble")
    # ---------------------------------------------------------------- walls: cream stone, tall onion-shaped windows, a teal band with gold studs
    def ogee(H, w=1.35, spring=5, glow=("e_purple", "g_purple", "g_magenta"), band="prism"):
        def f(u, v, hw, i):
            a = abs(u); d = v - spring; lim = w if v <= spring else w + .25 - d * .55 if d <= 2 else .35 if d == 3 else -1
            win = 2 <= v and a <= lim + .05; fr = 2 <= v <= spring + 4 and a <= lim + 1.05 and not win or v == 1 and a <= w + 1
            if v == 0: return "basalt", "marble"
            if v == H: return "marble", "marble"
            if v == H - 1: return "marble", ("mst", "inu")
            if v == H - 2: return (band if int(u + 20) % 2 else "gold"), None
            if a > hw - .7: return "marble", ("gold" if v == H - 3 else "marble" if v in (1, 2) else "qpil")
            if win: return (glow[0] if (v + int(u + 9)) % 3 == 0 else glow[1] if (v + int(u + 9)) % 3 == 1 else glow[2]), None
            return "quartz", ("marble" if fr and v != 1 else ("msl", "t") if fr else None)
        return f
    H = 13; H2 = 11
    R.round(13, 16, ogee(H, spring=6), H, phase=11.25)
    for a in PV: R.round(8, 10, ogee(H2, spring=5, glow=("e_orange", "g_orange", "g_yellow")), H2, cx=a, phase=18)
    for s in (-1, 1):
        for q in (-1, 1): R.wall("x", q * 6, min(s * 11, s * 18), max(s * 11, s * 18), q, 1, ogee(H2, spring=5, glow=("e_yellow", "g_yellow", "g_orange")), H2)
    # clear what the overlapping rings left inside each other
    for (x, h, z) in list(R.c):
        if h == 0 or h > H: continue
        if main(x, z, 1.0) or pav(x, z, 1.0) or (wing(x, z, 1) and 10 < abs(x) <= 18): R.rm(x, h, z)
    for a, b, col in TW:
        for h in range(1, 15):
            for x in range(-6, 7):
                for z in range(-6, 7):
                    d = hy(x, z)
                    if d > 5.5 or main(a + x, b + z, .0) and h > 13: continue
                    if d <= 3.6: R.rm(a + x, h, b + z); continue
                    if d > 4.5 and not (h in (0, 1, 7, 13, 14)): continue
                    if d <= 4.5:
                        t = (math.degrees(math.atan2(x, z)) + 22.5) % 45 - 22.5; c = abs(t) * math.pi / 180 * d
                        k = "basalt" if h == 1 else "marble" if h in (7, 13, 14) else "gold" if h in (6, 12) else (("e_" if h % 2 else "g_") + col[0]) if c < .75 and (3 <= h <= 5 or 9 <= h <= 11) else "marble" if c < 1.6 else "quartz"
                        R.put(a + x, h, b + z, k)
                    elif not main(a + x, b + z, .4): R.put(a + x, h, b + z, "marble" if h in (1, 14) else "mst", None if h in (1, 14) else OPP[side(x, z)] + "u", over=False)
    # ---------------------------------------------------------------- roofs: terraces with balustrades
    for x in range(-34, 35):
        for z in range(-19, 20):
            if main(x, z) and hy(x, z) > 7.4: R.put(x, H + 1, z, "marble" if hy(x, z) > 12.4 or hy(x, z) < 8.6 else "basalt")
            elif tow(x, z): R.put(x, H + 1, z, "marble")
            elif (wing(x, z) and not main(x, z)) or pav(x, z) and min(hy(x - a, z) for a in PV) > 5.6: R.put(x, H2 + 1, z, "marble" if abs(z) >= 6 and not pav(x, z) or pav(x, z) else "basalt")
    for x, z, t in R.ringcells(13):
        if not tow(x, z, 1): R.put(x, H + 2, z, "mwall" if int(t / 11.25 + .5) % 2 else "marble")
    for a in PV:
        for x, z, t in R.ringcells(8, a): R.put(x, H2 + 2, z, "mwall" if int(t / 9) % 2 else "marble") if not main(x, z) else None
    # ---------------------------------------------------------------- the domes: one great flask, four small ones, two copper stills
    flask(R, 0, 0, 22, 11, 3, 38, ("purple", "magenta"), 25, 1, bottom=11)
    for a, b, col in TW: flask(R, a, b, 18, 4.6, 1.5, 25, col, 19, a * 3 + b, bottom=15); R.disc(4.6, 15, "copper", a, b, r0=3.4)
    for i in range(12):                                                                        # claws that hold the great flask
        t = math.radians(30 * i + 15)
        for q in range(0, 18):
            u = math.radians(-46 + q * 3.2); r = 11 * math.cos(u) + .9; h = 22 + 11 * math.sin(u); R.put(r * math.sin(t), h, r * math.cos(t), "gold" if q > 13 else "copper")
    R.disc(9.6, 15, "copper", r0=7.6); R.disc(9.6, 16, "gold", r0=8.5)
    for a in PV: pot(R, a, 0, H2 + 1, 8.6, 29)
    for s in (-1, 1):                                                                         # swan necks: from the stills over to the great flask
        R.curve([(s * 24, 28, 0), (s * 23, 32, 0), (s * 19, 34.5, 0), (s * 12, 35.5, 0), (s * 4, 36, 0)], "copper", thick=1.45, n=300)
        for x, h in ((23, 32), (17, 35), (9, 36)):
            for a in range(-3, 4):
                for b in range(-3, 4):
                    if (s * x, h + a, b) in R.c and R.get(s * x, h + a, b) == "copper": R.put(s * x, h + a, b, "gold")
    for s in (-1, 1):                                                                         # a rack of test tubes along each wing
        for q in (-1, 1):
            for j, x in enumerate((12, 14, 16)):
                k = ["lime", "cyan", "pink", "orange", "magenta", "yellow"][(j + (s > 0) * 3 + (q > 0)) % 6]
                if main(s * x, q * 6, -.5): continue
                for h in range(H2 + 2, H2 + 8): R.put(s * x, h, q * 6, "copper" if h == H2 + 2 else "e_" + k if h <= H2 + 4 else "clear" if h < H2 + 7 else "gold")
            for x in (11, 13, 15, 17): R.put(s * x, H2 + 2, q * 6, "marble", over=False); 
    # ---------------------------------------------------------------- porch: a deep onion arch with stepped gold lines
    for x in range(-7, 8):
        for z in range(12, 19):
            for h in range(1, 14):
                a = abs(x); d = h - 5; lim = 2.6 if h <= 5 else 2.6 - d * .8 if d < 3 else .4 if d <= 4 else -1; op = a <= lim
                if op: R.rm(x, h, z); continue
                if main(x, z, .6): continue
                if tow(x, z): continue
                deep = a > 6 or h >= 12 or z == 18
                fr = a <= lim + 1.1 or (h == 10 and a == 0)
                if not deep and not fr and z != 18: continue
                k = "basalt" if h == 1 else "gold" if fr and z in (18, 14) else "e_purple" if fr and z == 16 else "marble" if h in (12, 13) or a >= 6 or fr else ("prism" if (x + h) % 2 else "quartz") if h >= 10 else "quartz"
                if z == 18 and not fr and 1 < h < 12:
                    if a in (6, 7): k = "gold" if h in (2, 11) else "qpil"
                    elif a == 5 and 3 <= h <= 6: k = "e_purple" if h % 2 else "g_magenta"
                    elif a in (4, 5) and h == 7: k = "gold"
                    elif a == 4 and h <= 6: k = "qpil"
                    elif h == 8: k = "marble"
                R.put(x, h, z, k)
    for x in range(-5, 6):                                                                     # a rising sun on the roof edge
        for h in range(14, 20):
            d = hy(x, h - 14)
            if d <= 5.3: t = math.degrees(math.atan2(x, h - 14.0)); R.put(x, h, 18, "gold" if d > 4.4 or 2.2 < d <= 3 else "e_yellow" if d <= 2.2 else "copper" if abs((t + 9) % 18 - 9) < 4.6 else "e_orange")
    for x in range(-8, 9):
        if R.get(x, 12, 19) is None: R.put(x, 12, 19, "mst", "nu"); R.put(x, 13, 19, "marble") if abs(x) <= 7 else None
        if abs(x) <= 7: R.put(x, 14, 18, "mwall" if x % 3 else "marble", over=False); [R.put(x, 13, z, "basalt", over=False) for z in range(12, 18)]
    for s in (-1, 1): R.put(s * 6, 15, 18, "light"); [R.put(s * 7, 14, z, "mwall", over=False) for z in range(15, 18)]
    # ---------------------------------------------------------------- inside
    def cut(x0, z0, x1, z1, h0, w=1.4, hh=3, floor=None):                                         # a passage through walls
        n = int(hy(x1 - x0, z1 - z0) * 3)
        for i in range(n + 1):
            px, pz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
            for a in range(-3, 4):
                for b in range(-3, 4):
                    x, z = round(px) + a, round(pz) + b
                    if hy(x - px, z - pz) <= w:
                        for h in range(h0 + 1, h0 + hh + 1): R.rm(x, h, z)
                        if floor: R.put(x, h0, z, floor, over=h0 > 0)
    G = 7
    for x in range(-32, 33):                                                                   # one gallery through the whole palace
        for z in range(-13, 14):
            d = hy(x, z)
            if main(x, z, 1) and d > 8.4: R.put(x, G, z, "marble" if d < 9.4 else "basalt")
            elif wing(x, z, 1) and not main(x, z, 1): R.put(x, G, z, "basalt" if abs(z) < 5 else "marble")
            elif pav(x, z, 1) and min(hy(x - a, z) for a in PV) > 4.4: R.put(x, G, z, "marble" if min(hy(x - a, z) for a in PV) < 5.4 else "basalt")
    for x, z, t in R.ringcells(9, w=.5): R.put(x, G + 1, z, "mwall" if int(t / 9) % 3 else "marble") if hy(x, z) < 9.4 else None
    for a in PV:
        for x, z, t in R.ringcells(5, a): R.put(x, G + 1, z, "mwall" if int(t / 12) % 3 else "marble") if hy(x - a, z) < 5.4 and hy(x - a, z) > 4.4 else None
    for s in (-1, 1):
        cut(s * 11, 0, s * 19, 0, 0, w=2.4, hh=5); cut(s * 11, 0, s * 19, 0, G, w=2.4, hh=3, floor="basalt")
        for x in (11, 18):
            for h0, h1 in ((0, 6), (G, 11)):
                for z in (-3, 3): [R.put(s * x, h, z, "gold" if h == h1 - 1 else "marble", over=False) for h in range(h0 + 1, h1)]
    for i in range(8):
        t = math.radians(22.5 + 45 * i); x, z = round(9 * math.sin(t)), round(9 * math.cos(t)); R.column(x, z, 1, H, k="qpil", base="basalt", cap="gold"); R.put(x, G, z, "marble")
    for a in PV:
        for i in range(6):
            t = math.radians(60 * i + 30); x, z = round(a + 5 * math.sin(t)), round(5 * math.cos(t)); [R.put(x, h, z, "basalt" if h == 1 else "gold" if h == G - 1 else "qpil") for h in range(1, G)]
    def seal(x, z):                                                                           # the squared circle on the floor
        d = hy(x, z)
        if abs(x) <= 2 and z > 8: return None
        if d <= 3.3: return "marble" if d > 2.6 else "basalt"
        if 7.4 < d <= 8.2: return "gold"
        if max(abs(x), abs(z)) == 5 and d < 7.4: return "e_magenta"
        a, b = x, -z + 0                                                                      # triangle round the square
        e = min(b + 5.6, (7.6 - b) * .5 - abs(a) * .9)
        if abs(e) < .5 and d <= 7.4: return "gold"
        return "basalt" if d <= 12.3 else None
    R.mosaic(seal, (-13, 13, -13, 13))
    for a in PV: R.mosaic(lambda x, z: "gold" if 3.4 < hy(x - a, z) <= 4.2 else "marble" if 6.4 < hy(x - a, z) <= 7.3 else ("e_orange" if int(math.degrees(math.atan2(x - a, z)) % 360 / 15) % 2 else "g_orange") if 4.2 < hy(x - a, z) <= 5.0 else None, (a - 8, a + 8, -8, 8))
    R.machine("chemical_reactor", 0, 1, 1, "s"); R.serv(0, -11, "s"); R.wires(0, 0, 0, -11, 1, ("power", "water", "h2", "acid"))
    for q in range(0, 1080, 6):                                                              # coil from the reactor into the flask
        h = 4 + q / 1080 * 7.6; x, z = polar(2.5, q); R.put(x, round(h), z, "copper" if q % 90 else "gold", over=False)
    for h in range(4, 12): R.put(0, h, 0, "e_magenta" if h % 2 else "g_purple")
    R.machine("distillation_tower", -24, 1, 1, "s"); R.serv(-24, -6, "s"); R.wires(-24, 0, -24, -6, 1, ("power", "oil"))
    for j, (k, r) in enumerate((("brown", 2.6), ("red", 2.4), ("orange", 2.2), ("yellow", 2.0), ("white", 1.7), ("lblue", 1.4))):          # trays above the tower: heavy and dark below, light and clear above
        h = 9 + j * 3; R.disc(r, h, "e_" + k, -24, 0); R.disc(r + 1.0, h, "copper", -24, 0, r0=r)
        for q in (-1, 0): [R.put(-24 + a, h + q * 1 - 0, b, "g_" + k, over=False) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0))]
        R.put(-24, h + 1, 0, "g_" + k)
    for h in range(0, 13):                                                                       # the stone every alchemist looks for
        c = 9.5; r = 3.2 - abs(h + 4 - c) * .85
        for x in range(-4, 5):
            for z in range(-4, 5):
                if r > 0 and abs(x) + abs(z) <= r + .3: R.put(24 + x, h + 4, z, "e_red" if abs(x) + abs(z) <= r - 1 or (x + z + h) % 4 == 0 else "g_red")
    for h in range(1, 5): R.disc(2.4 if h == 1 else 1.4, h, "basalt" if h == 1 else "marble", 24, 0)
    R.disc(2.4, 5, "gold", 24, 0); [R.put(24, h, 0, "gold") for h in (6,)]
    for q in range(0, 360, 6):
        x, z = polar(4.0, q); R.put(24 + x, round(10 + 1.2 * math.sin(math.radians(q))), z, "gold", over=False)
    for q in (0, 180): x, z = polar(4.0, q + 90); 
    for t in range(0, 360, 6):                                                                 # shelves full of coloured bottles
        x, z = polar(6.9, t); X, Z = round(24 + x), round(z)
        if abs(Z) <= 3 and X < 20: continue
        if R.get(X, 1, Z): continue
        if int((t + 9) / 18) % 2: continue
        for h in (1, 3, 5): R.put(X, h, Z, "darkoak")
        for h in (2, 4, 6): R.put(X, h, Z, rg.choice(["e_", "g_", "g_"]) + rg.choice(["lime", "cyan", "pink", "orange", "magenta", "yellow", "red", "blue", "purple"]))
    # round stairs: front towers up to the gallery, back towers up to the terrace under the great flask
    for a, b, col in TW:
        if b < 0:                                                                              # back towers: a small study with a lamp of its own element
            for h in range(1, 4): R.put(a, h, b, "marble" if h == 1 else "e_" + col[0])
            R.put(a, 4, b, "gold"); [R.put(a + x, G, b + z, "marble") for x in range(-3, 4) for z in range(-3, 4) if hy(x, z) <= 3.6]
            ux, uz = -a / hy(a, b), -b / hy(a, b); cut(a + ux * 2.4, b + uz * 2.4, a + ux * 7, b + uz * 7, 0, w=1.2); cut(a + ux * 2.4, b + uz * 2.4, a + ux * 6, b + uz * 6, G, w=1.2, floor="marble")
            for h in range(G + 1, G + 4): R.put(a, h, b, "marble" if h == G + 1 else "g_" + col[1] if h % 2 else "e_" + col[1])
            continue
        R.towerstair(a, b, 3.3, G, a0=math.degrees(math.atan2(-a, -b)) % 360 - 150, turn=1 if a > 0 else -1)
        ux, uz = -a / hy(a, b), -b / hy(a, b)
        cut(a + ux * 2.4, b + uz * 2.4, a + ux * 7, b + uz * 7, 0, w=1.2)
        cut(a + ux * 2.4, b + uz * 2.4, a + ux * 6, b + uz * 6, G, w=1.2, floor="marble")
    for s in (-1, 1):                                                                          # from the gallery to the wing roofs, and two steps more to the terrace round the great flask
        lo, hi = sorted((s * 15, s * 16)); R.flight(lo, hi, 4, "n", G + 1, 5, cheek=None)
        for z in range(1, 6):
            for x in (14, 17) if z < 5 else (14, 15, 16, 17): R.put(s * x, H2 + 2, z, "mwall", over=False)
        for z in (-2, -1, 0):
            R.put(s * 14, 13, z, "mst", "w" if s > 0 else "e"); R.put(s * 13, 13, z, "marble"); R.put(s * 13, 14, z, "mst", "w" if s > 0 else "e")
            for x in (12, 13, 14): [R.rm(s * x, h, z) for h in (15, 16, 17)]
            R.rm(s * 14, 14, z); R.rm(s * 14, 15, z)
    for x, z in ((-5, 10), (5, 10), (-11, -3), (11, -3), (-11, 3), (11, 3), (-5, -10), (5, -10)): R.put(x, G - 1, z, "warm", over=False)
    for x, z in ((-10, 5), (10, 5), (-10, -5), (10, -5), (0, 11), (0, -11)): R.put(x, H, z, "warm", over=False)
    # ---------------------------------------------------------------- forecourt: two basins of glowing brew, beds cut like alchemists' signs
    for s in (-1, 1):
        cx, cz = s * 14, 26
        R.pool(lambda x, z: hy(x - cx, z - cz) <= 4.3, (cx - 6, cx + 6, cz - 6, cz + 6), bed="amet", lights=3)
        for h in range(1, 5): R.disc([0, 2.2, 1.2, .5, 1.6][h], h, "marble" if h < 4 else "gold", cx, cz)
        R.disc(1.0, 4, "e_magenta", cx, cz); R.put(cx, 5, cz, "e_purple"); R.put(cx, 6, cz, "e_white")
        for t in range(0, 360, 60): x, z = polar(2.7, t); R.put(cx + x, 1, cz + z, "e_magenta"); R.put(cx + x, 2, cz + z, "g_magenta")
        for x in range(-26, 27):
            for z in range(17, 38):
                X = x * s
                if R.get(X, 0, z) != "basalt" or solid(X, z, -1.5): continue
                d = hy(X - cx, z - cz)
                if 7.2 < d <= 9.6 and abs(X) > 4 and int((math.degrees(math.atan2(X - cx, z - cz)) + 20) % 360 / 40) % 3: R.put(X, 0, z, "grass"); R.put(X, 1, z, "hedge" if d > 8.9 or d < 7.9 else rg.choice(["my_pur", "my_pin", "gl_pur", "fern"]))
        for x, z in ((23, 20), (7, 35)):
            if R.get(s * x, 0, z): R.put(s * x, 0, z, "grass"); R.rm(s * x, 1, z); R.tree(s * x, z, "crygre" if False else "cryleaf" if x > 10 else "sakleaf", "saklog", 4, 2.2)
    R.path((0, 36), (0, 4), "g_purple")
    for z in (21, 26, 31):
        for s in (-1, 1): R.lamppost(s * 4, z, post="bwall", lamp="light")
    R.marks["doors"] = [(0, 18, "s")]; R.marks["start"] = (0, 34); R.marks["pins"] = [[0, 38, 0, "The fifth element"], [-12, 25, 12, "Fire"], [12, 25, 12, "Water"], [-12, 25, -12, "Air"], [12, 25, -12, "Earth"], [-24, 24, 0, "Still house"]]
    R.marks["loose"] = lambda x, h, z: h > 11                                                   # bubbles in the flasks
    R.body = lambda x, z: solid(x, z, -1.2)
    R.fin = dict(lamp=lambda p, k: "light" if p[1] == 0 else "warm", sym="x")
    R.cams = [dict(n="hero", pos=(-44, 34, 76), at=(0, 14, 4), fov=44, sun=.8, env=.65, ex=1.2), dict(n="front", pos=(0, 16, 90), at=(0, 16, 0), fov=44, sun=.7, env=.6, ex=1.2), dict(n="in", pos=(6.5, 9.7, 8.0), at=(-1.5, 7.0, -3), fov=88, sun=.5, env=.5, ex=1.4),
              dict(n="back", pos=(44, 38, -64), at=(0, 14, -2), fov=44, sun=.8, env=.65, ex=1.2), dict(n="still", pos=(-19, 3, 5), at=(-25, 10, -2), fov=88, sun=.5, env=.5, ex=1.4), dict(n="stone", pos=(18.5, 9.5, 3), at=(26, 8, -1), fov=88, sun=.5, env=.5, ex=1.4),
              dict(n="cut", pos=(-30, 40, 64), at=(0, 12, 0), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: z > 0 and h > 0)]
    return R
