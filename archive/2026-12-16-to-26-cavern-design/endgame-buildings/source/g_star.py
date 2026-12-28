from arch import *


def basilica():
    R = Hall("gb01-star-basilica", "Star Forge", name="The Star Basilica")
    A = [(0, -15), (15, 0), (-15, 0)]                                                        # apse middles
    inA = lambda x, z, r: any(math.hypot(x - a, z - b) <= r + .35 for a, b in A)
    T = [(sx * 19, sz * 19) for sx in (-1, 1) for sz in (-1, 1)]
    inT = lambda x, z, r: any(math.hypot(x - a, z - b) <= r + .35 for a, b in T)
    inside = lambda x, z: (abs(x) <= 15 and abs(z) <= 15) or inA(x, z, 12) or inT(x, z, 6) or (abs(x) <= 14 and 15 <= z <= 26)
    near = lambda x, z, n: any(inside(x + a, z + b) for a in range(-n, n + 1) for b in range(-n, n + 1) if a * a + b * b <= n * n + 1)
    # ---------------------------------------------------------------- ground: plinth, corner gardens, forecourt with two pools
    for x in range(-30, 31):
        for z in range(-30, 42):
            if inside(x, z): R.put(x, 0, z, "basalt")
            elif near(x, z, 2): R.put(x, 0, z, "marble")
            elif z < 26 and abs(x) <= 27 and math.hypot(x, z) < 33: R.put(x, 0, z, "vivid"); (R.put(x, 1, z, R.rg.choice(["fern", "gl_lbl", "gl_pur", "my_whi", "tgrass", "fern"])) if R.rg.random() < .7 else None)
    for sx in (-1, 1):
        for x, z, k in ((27, 12, "cryleaf"), (27, -13, "slipurp"), (13, -28, "cryleaf")): R.tree(sx * x, z, k, "sillog", 4, 2.4)
    R.box(-20, 20, 0, 0, 28, 41, "basalt"); R.frame(-20, 20, 0, 28, 41, "marble")
    for sx in (-1, 1):
        R.pool(lambda x, z: 5 <= sx * x <= 17 and 31 <= z <= 38, (-18, 18, 30, 39), bed="lapisb", lights=3)
        f = star(8, 3.6, 1.9, 22.5)
        for x in range(-4, 5):
            for z in range(-4, 5):
                if f(x, z) >= 0: R.put(sx * 11 + x, 0, 34 + z + (1 if False else 0), "gold" if f(x, z) < .3 else "marble")
        for h, k in ((1, "marble"), (2, "e_lblue"), (3, "e_lblue"), (4, "g_lblue"), (5, "e_white")): R.put(sx * 11, h, 34, k)
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(sx * 11 + a, 1, 34 + b, "msl"); R.put(sx * 11 + a, 5, 34 + b, "g_lblue")
        for z in (30, 35, 40): R.lamppost(sx * 3, z)
        for x in (4, 9, 14, 18): R.put(sx * x, 1, 40, "leaf"); R.put(sx * x, 1, 29, "leaf")
    # ---------------------------------------------------------------- apses: two rows of windows and a ribbed half dome
    lo = arcade(8, w=1.3, sill=2, spring=4, glass="g_blue", frieze="light"); gl = ("g_purple", "g_blue", "g_lblue", "g_blue")
    def glassy(u, v, hw, i):
        a, b = lo(u, v, hw, i)
        return ("e_lblue" if abs(u) < .6 and v in (3, 5) else gl[i % 4]) if a == "g_blue" else a, b
    hi = arcade(5, w=1.0, sill=1, spring=2, glass="g_lblue", frieze="gold", base="marble")
    for (cx, cz), a0 in zip(A, (90, 0, 180)):
        R.round(12, 16, glassy, 8, 0, cx, cz, a0, a0 + 180); R.round(12, 16, hi, 5, 8, cx, cz, a0, a0 + 180)
        for x, z, t in R.ringcells(13, cx, cz):
            if abs(x) > 15 or abs(z) > 15: R.put(x, 14, z, "msl")
        key = domekey((cx, 13, cz), 8, "gold", "c_blue", rings=(0,), w=.6)
        def half(x, h, z, cx=cx, cz=cz):
            if abs(x) <= 15 and abs(z) <= 15: return None
            k = key(x, h, z); return "g_lblue" if k == "c_blue" and h in (15, 16) else k
        R.shell(both(ell(cx, 12, cz, 12, 7), lambda X, H, Z: (np.abs(X) > 14) | (np.abs(Z) > 14)), (cx - 14, cx + 14, 13, 21, cz - 14, cz + 14), half, over=False)
    # ---------------------------------------------------------------- the square: walls, great arches, pendentives, roof
    for a in range(-15, 16):
        for h in range(1, 21):
            for x, z in ((a, -15), (a, 15), (-15, a), (15, a)):
                if in_arch(a, h, 10, 1, 8): R.rm(x, h, z); continue
                rim = in_arch(a, h, 11, 1, 8); R.put(x, h, z, "gold" if rim and h % 4 == 0 else "marble")
    R.solid(minus(block(-14, 14, 8, 19, -14, 14), lambda X, H, Z: X * X + Z * Z + (H - 7) ** 2 <= 19.9 ** 2), (-14, 14, 8, 19, -14, 14), lambda x, h, z: "gold" if abs(abs(x) - abs(z)) < 1 and h % 3 == 0 else "c_blue" if (x + z + h) % 5 == 0 else "marble")
    for sx in (-1, 1):
        for sz in (-1, 1):
            R.box(min(sx * 12, sx * 14), max(sx * 12, sx * 14), 1, 19, min(sz * 12, sz * 14), max(sz * 12, sz * 14), "marble")
            for h in range(1, 19): R.put(sx * 12, h, sz * 12, "e_lblue" if h % 6 else "gold")
    for x in range(-15, 16):
        for z in range(-15, 16):
            if math.hypot(x, z) > 13.4: R.put(x, 20, z, "marble" if max(abs(x), abs(z)) >= 14 else "basalt")
    R.cornice(-15, 15, -15, 15, 19, top="marble"); R.rail([(x, z) for x, z in R.rectcells(-16, 16, -16, 16)], 21, every=8)
    # ---------------------------------------------------------------- drum and star dome
    R.round(14, 16, arcade(6, w=1.2, sill=1, spring=3, glass="e_yellow", frieze="gold", base="marble"), 6, 20)
    for x, z, t in R.ringcells(15): R.put(x, 27, z, "msl")
    rg = random.Random(11)
    def sky(x, h, z, i):
        return "cstar" if rg.random() < .055 else "c_blue"
    R.shell(ell(0, 26, 0, 14, 11), (-15, 15, 27, 38, -15, 15), domekey((0, 26, 0), 8, "gold", "c_blue", rings=(1,), w=.75, eye=2.3, eyek="gold", alt=sky))
    for x in range(-2, 3):
        for z in range(-2, 3):
            d = math.hypot(x, z)
            if d < 2.3: R.put(x, 38, z, "marble")
            if d < 1.1: R.put(x, 39, z, "light")
    # ---------------------------------------------------------------- four round towers
    tw = curtain(21, glass="g_lblue", rib="marble", bars=7, corn=True, lamp="light")
    for cx, cz in T:
        R.round(6, 8, tw, 21, 0, cx, cz)
        for x, z, t in R.ringcells(7, cx, cz): R.put(x, 21, z, "marble"); R.put(x, 22, z, "msl", over=False)
        R.shell(ell(cx, 21, cz, 6, 7), (cx - 7, cx + 7, 22, 30, cz - 7, cz + 7), domekey((cx, 21, cz), 8, "gold", "c_blue", rings=(1,), eye=1.2, eyek="gold", w=.5)); R.put(cx, 29, cz, "light")
    # ---------------------------------------------------------------- the great portal: five arches one inside the other, blue mosaic round them
    W = lambda z: 7 + (z - 19) // 2; sp = 8
    for z in range(16, 27):
        for x in range(-14, 15):
            for h in range(1, 21):
                if z >= 19 and in_arch(x, h, W(z), 1, sp): R.rm(x, h, z); continue
                if z < 18 and in_arch(x, h, 10, 1, 8): continue
                rim = z >= 19 and in_arch(x, h, W(z) + 1, 1, sp); face = z in (20, 22, 24) and rim; k = "marble"
                if face: k = "gold" if h % 5 == 0 else "e_lblue"
                elif z == 26 and rim: k = "gold"
                elif z == 26 and abs(x) <= 11 and h <= 18:
                    a, b = x % 6, (h + 1) % 6; k = "gold" if a == 0 and b == 0 else "c_lblue" if (a in (1, 5) and b == 0) or (a == 0 and b in (1, 5)) else "c_white" if a == 3 and b == 3 else "c_blue"
                R.put(x, h, z, k)
    for x in range(-14, 15):
        for z in range(16, 27): R.put(x, 20, z, "basalt" if abs(x) < 13 and z < 25 else "marble")
    for x in range(-15, 16): R.put(x, 19, 27, "mst", "nu"); R.put(x, 20, 27, "marble")
    for sx in (-1, 1):
        for x in (12, 13, 14):
            for h in range(1, 20): R.put(sx * x, h, 27, "basalt" if h == 1 else "marble" if h in (2, 18, 19) else ("e_lblue" if h % 4 else "gold") if x == 13 else "qpil")
        for x, h0, h1 in ((13, 21, 22), (7, 21, 24)): R.box(min(sx * x, sx * (x + 1)), max(sx * x, sx * (x + 1)), h0, h1, 26, 27, "marble"); R.put(sx * x, h1 + 1, 27, "light")
    R.rail([(x, 27) for x in range(-12, 13) if abs(x) > 8], 21, every=0)
    for x in range(-6, 7):                                                                  # crest with the forge's star
        for h in range(21, 29):
            if x * x + (h - 21) ** 2 * .82 <= 45: R.put(x, h, 26, "marble" if x * x + (h - 21) ** 2 * .82 > 33 else "c_blue"); R.put(x, h, 25, "marble")
    f = star(8, 4.4, 1.9, 0)
    for x in range(-5, 6):
        for y in range(-5, 6):
            if f(x, y) >= 0 and 24 + y > 20: R.put(x, 24 + y, 27, "e_yellow" if f(x, y) > .45 else "gold")
    # rose window: glowing petals in dark tracery
    for x in range(-7, 8):
        for h in range(1, 17):
            if in_arch(x, h, 6, 7, 8): R.put(x, h, 18, "g_blue")
    for x in range(-6, 7):                                                                  # an eight-petalled flower of light
        for h in range(5, 18):
            d = math.hypot(x, h - 11); c = math.cos(4 * math.atan2(x, h - 11))
            if d <= 5.7: R.put(x, h, 18, "gold" if d > 4.75 else "e_white" if d < 1.2 else "e_yellow" if d < 2.3 else "e_purple" if c < -.35 else "e_lblue" if c > .3 else "marble")
    for x in range(-7, 8): R.put(x, 6, 19, "mst", "nu"); R.put(x, 6, 18, "marble")
    for x in (-5, -4, 4, 5):
        for h in range(2, 5): R.put(x, h, 18, "g_blue" if h < 4 else "e_lblue")
    for sx in (-3, 3, -7, 7):
        for h in range(1, 6): R.put(sx, h, 19, "gold" if h in (1, 5) else "qpil")
    R.door(0, 18, "s", high=4, half=1, frame="gold", depth=0); R.clear(-1, 1, 1, 4, 16, 19)
    # ---------------------------------------------------------------- inside: gallery in the apses on columns
    for (cx, cz) in A:
        for x in range(cx - 13, cx + 14):
            for z in range(cz - 13, cz + 14):
                d = math.hypot(x - cx, z - cz)
                if abs(x) <= 15 and abs(z) <= 15: continue
                if 8.5 < d < 11.5: R.put(x, 8, z, "basalt")
                if 7.5 < d <= 8.5: R.put(x, 8, z, "marble"); R.put(x, 9, z, "mwall")
        base = 90 if cz else 0 if cx > 0 else 180
        for i in range(1, 6):
            t = math.radians(base + 30 * i); x, z = round(cx + 8 * math.sin(t)), round(cz + 8 * math.cos(t)); R.column(x, z, 1, 8, "qpil"); R.put(x, 9, z, "marble"); R.put(x, 10, z, "light")
    for sx in (-1, 1):                                                                      # stair towers with doors to the apses on both levels
        R.towerstair(sx * 19, -19, 5, 8, 0, -sx); R.towerstair(sx * 19, 19, 5, 8, 180, sx)
        for h0 in (1, 9):
            R.clear(min(sx * 11, sx * 14), max(sx * 11, sx * 14), h0, h0 + 2, -19, -18); R.clear(min(sx * 18, sx * 19), max(sx * 18, sx * 19), h0, h0 + 2, -14, -10); R.clear(min(sx * 18, sx * 19), max(sx * 18, sx * 19), h0, h0 + 2, 10, 14)
            for q in range(10, 15): R.box(min(sx * 18, sx * 19), max(sx * 18, sx * 19), h0 - 1, h0 - 1, q, q, "marble"); R.box(min(sx * 18, sx * 19), max(sx * 18, sx * 19), h0 - 1, h0 - 1, -q, -q, "marble"); R.box(min(sx * q, sx * q), max(sx * q, sx * q), h0 - 1, h0 - 1, -19, -18, "marble")
    import r_star
    q = r_star.star_forge(); R.embed(q, keep=lambda x, h, z: math.hypot(x, z) <= 17.4 and not (h == 7 and math.hypot(x, z) > 17) and not (z >= 16 and h > 0))
    R.marks["pins"] = [list(p) for p in q.marks["pins"]]
    R.path((0, 41), (0, 14), "g_blue"); R.marks["doors"] = [(0, 18, "s")]
    R.body = lambda x, z: z <= 27 and near(x, z, 1)
    R.fin = dict(lamp="light", roof="light", sym="x")
    R.cams = [dict(n="hero", pos=(-46, 27, 78), at=(0, 13, 4), fov=42, sun=.8, env=.7, ex=1.25), dict(n="front", pos=(0, 7, 74), at=(0, 15, 0), fov=44, sun=.6, env=.6, ex=1.25),
              dict(n="top", pos=(0, 120, 30), at=(0, 5, 4), fov=38, sun=.9, env=.7, ex=1.2), dict(n="in", pos=(4, 11, 13), at=(-2, 10, -14), fov=78, sun=.4, env=.4, ex=1.5), dict(n="cut", pos=(-40, 60, 66), at=(0, 4, 0), fov=40, sun=1.0, env=.8, ex=1.2, hide=lambda x, h, z: h > 10), dict(n="back", pos=(60, 40, -58), at=(0, 12, 0), fov=42, sun=.8, env=.7, ex=1.25)]
    return R
