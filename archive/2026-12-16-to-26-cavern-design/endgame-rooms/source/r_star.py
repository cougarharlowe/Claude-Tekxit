from kit import *


def star_forge():
    R = Room("er01-star-forge", "Star Forge", name="The Star Cradle")
    R.floor(19, round_=5)
    # night floor: rings of basalt and andesite, sprinkled stars
    for z in range(-18, 19):
        for x in range(-18, 19):
            d = math.hypot(x, z)
            if d <= 17.5: R.put(x, 0, z, "basalt")
            if 17.5 < d <= 18.5: R.put(x, 0, z, "marble")
    R.ringpath(12, "g_blue", lights=False)
    # nine rays, nine shrines: one per star fragment
    FR = [("Power", "yellow"), ("Logic", "cyan"), ("Industry", "orange"), ("Fission", "lime"), ("Space", "blue"), ("Life", "green"), ("Adventure", "red"), ("Chaos", "purple"), ("Matter", "white")]
    order = [180 + 20 + 40 * i for i in range(9)]
    for (n, c), b in zip(FR, order):
        b %= 360
        for r10 in range(80, 156, 5):
            x, z = polar(r10 / 10, b); x, z = round(x), round(z)
            if R.get(x, 0, z) in ("basalt",): R.put(x, 0, z, "e_" + c)
        x, z = map(round, polar(15.6, b))
        for a in (-1, 0, 1):
            for e in (-1, 0, 1):
                if abs(a) + abs(e) < 2: R.put(x + a, 1, z + e, "marble" if a == e == 0 else "msl")
        R.put(x, 2, z, "e_" + c); R.put(x, 3, z, "e_" + c); R.put(x, 4, z, "marble")
        R.marks.setdefault("pins", []).append((x, 5, z, n + " fragment"))
    # constellations between the rays: Big Dipper, Cassiopeia, Orion, Cygnus, Leo, Lyra, Scorpius, Taurus
    CON = [[(0, 0), (2, 0), (2.4, 1.6), (.4, 1.8), (-1.2, 2.4), (-2.6, 2.8), (-4, 2.2)], [(-3, 0), (-1.5, 1.6), (0, .3), (1.5, 1.8), (3, .4)], [(-1.6, -2.4), (1.6, -2.4), (-.8, 0), (0, 0), (.8, 0), (-1.6, 2.6), (1.6, 2.6)],
           [(0, -3), (0, -1.4), (0, 0), (0, 1.8), (-1.8, -.8), (1.8, -.8), (3, -1.8)], [(-2.6, 0), (-1.2, -1.2), (.2, -1), (1.6, -2), (2.6, -1), (-2.8, 1.6), (.6, 1.4)], [(0, -2), (-1, -.6), (1, -.6), (-1, 1.4), (1, 1.4)],
           [(-2.4, -2), (-.8, -1.6), (.4, -.4), (.8, 1), (0, 2.2), (-1.4, 2.6), (-2.4, 1.8)], [(0, 0), (-1.2, -.9), (-2.6, -1.8), (1.4, -1), (2.8, -2), (.2, 1.4)]]
    for i, pts in enumerate(CON):
        b = order[i] + 20; cx, cz = polar(9.9, b)
        t = math.radians(b); ex, ez = (math.cos(t), math.sin(t)), (math.sin(t), -math.cos(t))
        for u, w in pts:
            x, z = round(cx + u * ex[0] * 1.0 + w * ez[0] * .9), round(cz + u * ex[1] * 1.0 + w * ez[1] * .9)
            if R.get(x, 0, z) == "basalt" and math.hypot(x, z) > 8: R.put(x, 0, z, "cstar")
    for i in range(46):
        x, z = polar(R.rg.uniform(13.8, 17.2), R.rg.uniform(0, 360)); x, z = round(x), round(z)
        if R.get(x, 0, z) == "basalt" and R.get(x, 1, z) is None: R.put(x, 0, z, "star" if i % 2 else "slate")
    # round dais
    R.disc(7.4, 1, "basalt"); R.disc(7.4, 1, "marble", r0=6.4); R.disc(5.6, 1, "e_yellow", r0=4.9)
    for x in range(-2, 3):
        for (px, pz, f) in ((x, 8, "n"), (x, -8, "s"), (8, x, "w"), (-8, x, "e")): R.put(px, 1, pz, "mst", f)
    # forge on a black plinth, a small sun inside it
    R.machine("star_forge", -3, 0, 2, "w")
    for x in range(-1, 2):
        for h in range(4, 7):
            for z in range(-1, 2):
                n = abs(x) + abs(h - 5) + abs(z)
                if n <= 2: R.put(x, h, z, "warm" if n == 0 else "e_yellow" if n < 2 else "e_orange")
    # an armillary sphere: a great marble ring seen face on from the door, a tilted gold one, a halo on top
    wheel(R, "z", (0, 5, 0), 11.5, "marble", 1.5, lamp="e_yellow", n=12)
    for sx in (-1, 1): R.box(sx * 11 - 1, sx * 11 + 1, 1, 1, -1, 1, "marble")
    t = math.radians(24); ring3(R, (0, 6, 0), 9.0, (1, 0, 0), (0, -math.sin(t), math.cos(t)), "gold", lamp="e_white", every=30, minh=1, over=False)
    R.put(0, 16, 0, "cstar"); R.put(0, 17, 0, "cstar"); R.put(0, 9, 0, "e_yellow")
    # arcade
    for i in range(18):
        b = 10 + 20 * i; x, z = map(round, polar(18, b))
        if abs(b - 180) < 12: continue
        for h in range(1, 7): R.put(x, h, z, "marble")
        R.put(x, 4, z, "light")
    for z in range(-20, 21):
        for x in range(-20, 21):
            d = math.hypot(x, z)
            if 17.4 < d <= 18.5: R.put(x, 7, z, "marble"); 
            if 17.4 < d <= 18.5 and R.get(x, 1, z) is None and not (abs(x) < 3 and z > 0): R.put(x, 1, z, "bwall")
    for i in range(9):
        x, z = map(round, polar(18, order[i])); R.put(x, 7, z, "light")
    # way in
    R.path((0, 19), (0, 14), "g_blue"); R.path((0, 10), (0, 9), "g_blue", lights=False)
    for x in range(-3, 4): R.rm(x, 1, 18); R.rm(x, 1, 17)
    for sx in (-3, 3):
        for h in range(1, 7): R.put(sx, h, 18, "marble")
    for x in range(-2, 3): R.put(x, 6, 18, "marble")
    R.put(0, 6, 18, "cstar"); R.marks["doors"] = [(0, 18, "s")]
    R.service(-11, 10, "e")
    # corner gardens under a dark sky
    for sx in (-1, 1):
        for sz in (-1, 1):
            for x in range(12, 19):
                for z in range(12, 19):
                    if math.hypot(x, z) > 19.2 and R.get(sx * x, 0, sz * z) == "basalt": 
                        R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, R.rg.choice(["fern", "gl_pur", "gl_lbl", "tgrass", "sh_blu", "fern"]))
            R.tree(sx * 16, sz * 16, "slipurp" if sx * sz > 0 else "cryleaf", "sillog", 4, 2.3)
    # lines: power and items under the path edges, coolant down the back
    R.pipe([(0, 1, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 10), (-11, -1, 10), (-11, 0, 10)], "power")
    R.pipe([(0, 4, -4), (0, 4, -5), (0, -1, -5), (1, -1, -5), (1, -1, 11), (-11, -1, 11), (-11, 0, 11)], "me")
    R.pipe([(4, 5, 0), (5, 5, 0), (5, -1, 0), (5, -1, 6), (-2, -1, 6), (-2, -1, 9), (-11, -1, 9), (-11, 0, 9)], "cryo")
    R.cams = [dict(n="hero", pos=(-19, 21, 31), at=(0, 4.5, 0), fov=44, sun=.55, env=.55, ex=1.25), dict(n="door", pos=(1.6, 2.7, 23.5), at=(0, 5.6, 0), fov=68, sun=.35, env=.5, ex=1.35), dict(n="top", pos=(0, 60, 14), at=(0, 2, 0), fov=42, sun=.6, env=.6, ex=1.2)]
    return R
