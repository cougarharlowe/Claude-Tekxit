from arch import *


def engine():
    R = Hall("gb08-engine-house", "Chemical Power Plant", name="The Engine House"); rg = R.rg
    A = 18                                                                                    # height of the engine's axis; it lies along x, bell to the east
    xs = np.arange(-17, 33.01, .25)
    def _r(x):
        if x < -8: return 10 * math.sqrt(max(0, 1 - ((x + 8) / 8.4) ** 2))
        if x <= 8: return 10.
        if x <= 13: return 10 - 4.5 * (1 - math.cos(math.pi * (x - 8) / 5)) / 2
        return 5.5 + 9.2 * ((x - 13) / 19) ** .62
    RR = np.array([_r(x) for x in xs]); rad = lambda x: float(np.interp(x, xs, RR))
    body = lambda X, H, Z: (np.sqrt((H - A) ** 2 + Z ** 2) <= np.interp(X, xs, RR) + .35) & (X >= -16.4) & (X <= 32)
    # ---------------------------------------------------------------- ground
    for x in range(-22, 36):
        for z in range(-20, 34):
            a = abs(z)
            if abs(x) <= 17 and a <= 16: k = "basalt"
            elif 17 < x <= 34 and a <= 17: k = "marble" if x == 34 or a in (17, 10) else "e_orange" if a <= 9 and (x + z) % 5 == 0 and (x - z) % 5 == 0 else "nbrick" if a < 10 else "basalt"
            elif abs(x) <= 20 and a <= 18: k = "marble" if abs(x) == 20 or a == 18 else "basalt"
            elif z > 16 and abs(x) <= 20 and z <= 32: k = "marble" if abs(x) == 20 or z == 32 else "basalt"
            else: continue
            R.put(x, 0, z, k)
    # ---------------------------------------------------------------- the hall under the engine: black and white, gold bands, windows of flame
    def deco(H, big=False):
        def f(u, v, hw, i):
            a = abs(u); p = a > hw - .95; w = hw - 1.4
            if v == 0: return "basalt", "basalt"
            if v == H: return "marble", "marble"
            if v == H - 1: return "marble", "gold" if a < .6 or p else ("mst", "inu")
            if p: return "marble", ("basalt" if v == 1 else "gold" if v == H - 2 else "qpil")
            top = H - 2 - int(a * 1.0)
            if v == 1: return "basalt", ("mst", "in")
            if 2 <= v < top:                                                                   # a flame made of chevrons
                c = (v - int(a * 1.5)) % 5
                return ("e_yellow" if c == 0 else "e_orange" if c == 1 else "g_orange" if c < 4 else "g_red"), None
            return ("gold" if v == top else "marble"), None
        return f
    X0, Z0 = 15, 14; H = 10
    R.wall("x", Z0, -X0, X0, 1, 7, deco(H), H); R.wall("x", -Z0, -X0, X0, -1, 7, deco(H), H); R.wall("z", X0, -Z0, Z0, 1, 6, deco(H), H); R.wall("z", -X0, -Z0, Z0, -1, 6, deco(H), H)
    for x in range(-X0, X0 + 1):                                                               # roof terrace, open in the middle so the hall looks up into the engine
        for z in range(-Z0, Z0 + 1):
            if abs(x) <= 7 and abs(z) <= 4: continue
            R.put(x, H + 1, z, "marble" if abs(x) == X0 or abs(z) == Z0 or (abs(x) <= 8 and abs(z) <= 5) else "basalt")
    R.cornice(-X0, X0, -Z0, Z0, H + 1)
    for i, (x, z) in enumerate(R.rectcells(-X0, X0, -Z0, Z0)): R.put(x, H + 2, z, "bwall" if i % 5 else "marble"); R.put(x, H + 3, z, "warm") if i % 10 == 0 else None
    for sx in (-1, 1):                                                                         # four stepped corner blocks
        for sz in (-1, 1):
            cx, cz = sx * X0, sz * Z0
            for n, h0, h1 in ((3, 0, 6), (2, 7, 13), (1, 14, 16)):
                for a in range(-n, n + 1):
                    for b in range(-n, n + 1):
                        if max(abs(a), abs(b)) < n and h1 not in (13, 16, 6): continue
                        for h in range(h0, h1 + 1):
                            if max(abs(a), abs(b)) < n and h != h1: continue
                            c = abs(a) == n and abs(b) == n
                            R.put(cx + a, h, cz + b, "basalt" if h == 0 or c and h < h1 else "gold" if h == h1 - 1 else "e_orange" if (a == 0 or b == 0) and n < 3 and h0 + 1 < h < h1 - 1 else "marble")
            R.put(cx, 17, cz, "gold"); R.put(cx, 18, cz, "magma"); R.put(cx, 19, cz, "brazier"); [R.put(cx + a, 17, cz + b, "mst", f) for a, b, f in ((1, 0, "w"), (-1, 0, "e"), (0, 1, "n"), (0, -1, "s"))]
    # ---------------------------------------------------------------- the engine
    def skin(x, h, z):
        q = math.hypot(h - A, z); t = math.degrees(math.atan2(z, h - A)) % 360
        if x <= 8 and h <= H + 1: return None
        if x == 32 and q < rad(32) - .9: return None
        if x < -8:
            s = (t % 45); off = min(s, 45 - s) * math.pi / 180 * q
            return "gold" if x in (-9, -13) else "steelb" if x <= -16 else "bronze" if off < .8 else "copper"
        if x <= 8:
            if x in (-8, 8, -3, 3): return "gold" if x in (-8, 8) else "copper"
            s = (t + 15) % 30 - 15; off = abs(s) * math.pi / 180 * 10
            if off < 1.1: return "e_yellow" if abs(x) in (5, 6) or x == 0 else "e_orange"
            return "copper" if off > 2.1 else "marble"
        if x in (13, 18, 24, 32): return "gold"
        s = (t + 11.25) % 22.5 - 11.25; off = abs(s) * math.pi / 180 * q
        return "bronze" if off < .75 or x in (16, 21, 28) else "copper"
    R.shell(body, (-18, 33, 3, 34, -16, 16), skin)
    for x in range(13, 33):                                                                    # inside of the bell: white hot at the throat, red at the lip
        for h in range(3, 34):
            for z in range(-15, 16):
                q = math.hypot(h - A, z); r = rad(x)
                if r - 1.75 < q <= r - .62 and R.get(x, h, z) is None:
                    t = int((math.degrees(math.atan2(z, h - A)) % 360) / 18) % 2
                    R.put(x, h, z, "e_white" if x < 16 else "e_yellow" if x < 21 - t else "e_orange" if x < 28 - t * 2 else ("g_orange" if t else "e_red") if x < 31 else "g_red")
    for x, k in ((18, "gold"), (24, "gold"), (32, "marble")):                                    # stiffening rings round the bell
        for h in range(1, 36):
            for z in range(-18, 19):
                q = math.hypot(h - A, z)
                if rad(x) + .35 < q <= rad(x) + 1.35 and R.get(x, h, z) is None: R.put(x, h, z, k)
    for (cx, tr, rr) in ((11, 8.6, 1.5),):                                                       # ring pipe round the throat
        for x in range(cx - 2, cx + 3):
            for h in range(6, 31):
                for z in range(-12, 13):
                    q = math.hypot(math.hypot(h - A, z) - tr, x - cx)
                    if q <= rr + .1 and h > H + 1: R.put(x, h, z, "e_orange" if q < .5 or (x == cx and int(math.degrees(math.atan2(z, h - A)) % 360 / 30) % 2 == 0 and q > 1.2 and math.hypot(h - A, z) > tr) else "bronze")
    # turbopumps on both sides of the chamber, with pipes to the injector and to the ring
    for s in (-1, 1):
        cx, cz = -2, s * 11
        for h in range(H + 2, 22):
            r = 2.4 if h not in (13, 17, 21) else 2.9
            for a in range(-3, 4):
                for b in range(-3, 4):
                    if math.hypot(a, b) <= r and abs(cz + b) < Z0: R.put(cx + a, h, cz + b, "gold" if h in (13, 17) else "steelb" if h > 17 else "alum")
        for h in (22, 23): R.disc(2.2 if h == 22 else 1.2, h, "copper", cx, cz)
        R.curve([(cx, 23, cz), (cx - 4, 26, s * 10), (-10, 25, s * 8), (-15, 21, s * 3)], "alum", thick=1.0)
        R.curve([(cx + 2, 15, cz + s * 0), (5, 15, s * 12), (9, 15, s * 10), (11, 16, s * 9)], "bronze", thick=1.0)
    # gimbal cross at the far end
    for a in range(-3, 4): R.put(-17, A + a, 0, "steelb"); R.put(-17, A, a, "steelb"); R.put(-18, A + a, 0, "gold") if abs(a) < 2 else None; R.put(-18, A, a, "gold") if abs(a) < 2 else None
    # ---------------------------------------------------------------- frozen exhaust with shock diamonds, falling as rain into a basin
    for x in range(14, 47):
        p = ((x - 14) % 8.25) / 8.25; tri = 1 - abs(2 * p - 1); size = min(1, (x - 10) / 14) * (1 if x < 32 else max(.3, 1 - (x - 32) / 19)); w = 1.0 + 4.6 * size * tri ** .8
        for h in range(8, 29):
            for z in range(-10, 11):
                q = math.hypot(h - A, z)
                if (q > w + 1.1 and x != 14) or R.get(x, h, z): continue
                if x == 14 and q <= 4.4: R.put(x, h, z, "e_white" if q < 2.6 else "e_yellow"); continue
                k = "e_white" if q <= w * .5 else "e_yellow" if q <= w * .78 else "e_orange" if q <= w else "g_lblue" if q > w + .1 and x > 20 and (h * 3 + z * 5 + x) % 4 == 0 and q <= w + 1.1 else None
                if k: R.put(x, h, z, k)
    # ---------------------------------------------------------------- two cradles of marble carry the bell
    for x0, x1 in ((20, 21), (29, 30)):
        m = rad((x0 + x1) / 2)
        for x in range(x0 - 1, x1 + 2):
            core = x in (x0, x1); r = m + .95
            for z in range(-19, 20):
                for h in range(0, 18):
                    q = math.hypot(h - A, z); a = abs(z); out = min(17, round(m) + 3) + (1 if h <= 1 else 0) - (h > 7) - (h > 13)
                    if q <= r or a > out or (R.get(x, h, z) and h): continue
                    if in_arch(z, h, 4 if x0 < 25 else 2, 1, 2 if x0 < 25 else 1): continue
                    lip = q <= r + 1.0; foot = h <= 1; band = h in (7, 13); edge = a >= out - 1 + 0
                    if not core and not (lip or foot or band or edge or a <= 4): continue
                    k = "basalt" if h <= 1 else "gold" if lip or band else "marble" if edge or not core or a <= 4 else ("e_orange" if (h + a) % 4 == 0 else "g_orange" if (h + a) % 4 == 1 else "nbrick")
                    R.put(x, h, z, k)
        for s in (-1, 1):
            z = s * (min(17, round(m) + 3) - 2)
            for x in range(x0 - 1, x1 + 2): R.put(x, 18, z, "marble")
            for x in (x0, x1): R.put(x, 19, z, "warm"); R.put(x, 20, z, "msl")
    # ---------------------------------------------------------------- the entrance: three frames set into each other, a rising sun of gold above the door
    for i, (w, h1, z1) in enumerate(((8, 15, 16), (6, 13, 18), (4, 10, 20))):
        for x in range(-w, w + 1):
            for h in range(0, h1 + 1):
                for z in range(Z0 if i == 0 else z1 - 2, z1 + 1):
                    if abs(x) <= 2 and 1 <= h <= 6 - (abs(x) == 2): R.rm(x, h, z); continue
                    edge = abs(x) == w or h == h1
                    if not edge and z < z1: 
                        if h > 10 or abs(x) > 3: continue
                    k = "basalt" if h == 0 or (abs(x) == w and h < h1 - 1) else "marble"
                    if z == z1 and not edge:
                        t = math.degrees(math.atan2(x, h - 6)); 
                        if i == 0: k = "gold" if h > 10 and abs((t + 7.5) % 15 - 7.5) < 3.6 else "e_orange" if h > 10 else "marble"
                        elif abs(x) == w - 1 or h == h1 - 1: k = "gold" if i % 2 else "e_orange"
                        elif abs(x) == 3 and h < 8 or h == 7 - (abs(x) == 2) * 0 and abs(x) <= 3: k = "gold"
                        elif i == 2 and h in (8,) and abs(x) <= 2: k = "e_yellow"
                    R.put(x, h, z, k)
    for x in range(-2, 3):
        for h in range(1, 7 - (abs(x) == 2)): [R.rm(x, h, z) for z in range(Z0 - 1, 22)]
        for z in range(Z0, 21): R.put(x, 0, z, "marble" if abs(x) == 2 else "basalt")
    # two hydrogen spheres and gardens on the forecourt; the smaller oxygen sphere stands behind, because the recipe is two to one
    def ball(cx, ch, cz, r, main, band, glow):
        def key(x, h, z):
            if h == round(ch): return band
            t = math.degrees(math.atan2(x - cx, z - cz)) % 45; off = min(t, 45 - t) * math.pi / 180 * math.hypot(x - cx, z - cz)
            return "gold" if off < .5 and abs(h - ch) < r - 1 else glow if h in (round(ch) + 2, round(ch) - 2) and 18 < t < 27 else main
        R.shell(lambda X, H_, Z: np.sqrt((X - cx) ** 2 + (H_ - ch) ** 2 + (Z - cz) ** 2) <= r + .3, (int(cx - r - 1), int(cx + r + 1), max(1, int(ch - r - 1)), int(ch + r + 1), int(cz - r - 1), int(cz + r + 1)), key, bottom=True)
        for q in range(8):
            x, z = polar(r - .2, q * 45 + 22.5); [R.put(cx + x, h, cz + z, "marble" if h == 1 else "steelb", over=False) for h in range(1, int(ch))]
    for s in (-1, 1):
        for x in range(8, 20):
            for z in range(19, 31):
                d = math.hypot(x - 14, z - 25); R.put(s * x, 0, z, "marble" if 5.2 < d <= 6.2 else "basalt" if d <= 5.2 else "grass")
                if d > 6.2: R.put(s * x, 1, z, "hedge" if x in (8, 19) or z in (19, 30) else rg.choice(["my_ora", "gl_ora", "fern", "my_red", "fern"]))
        ball(s * 14, 8, 25, 4.6, "c_white", "c_red", "e_red")
        R.curve([(s * 14, 13, 25), (s * 14, 15, 22), (s * 14, 14, 19), (s * 14, 10, 17)], "alum", thick=.6)
    ball(-14, 6, -21, 3, "c_white", "c_lblue", "e_lblue") if False else None
    # ---------------------------------------------------------------- inside: fire rises from the plant through the open ceiling into the chamber
    def floor(x, z):
        d = math.hypot(x, z); t = math.degrees(math.atan2(x, z)) % 30
        if abs(x) >= 14 or abs(z) >= 13: return "marble"
        if abs(x) <= 2 and z > 3: return None
        if 4.6 < d <= 5.6: return "marble"
        if 5.6 < d <= 12.4 - 2.4 * (abs(t - 15) / 15): return "e_orange" if abs(t - 15) < 2.6 and d < 10 else "g_orange" if abs(t - 15) < 6 else "marble" if abs(t - 15) > 12 else "basalt"
        return "basalt"
    R.mosaic(floor, (-14, 14, -13, 13), only=("basalt", "marble"))
    for x in (-12, -8, 8, 12):
        for z in (-9, 9): R.column(x, z, 1, H, k="qpil", base="basalt", cap="gold")
    for x in (-12, 12): R.column(x, 0, 1, H, k="qpil", base="basalt", cap="gold")
    for x in range(-13, 14):                                                                   # beams under the terrace
        for z in (-9, 9): R.put(x, H, z, "marble", over=False)
    for x in range(-13, 14):
        for z in range(-13, 14):
            if (abs(x) in (8, 12) or abs(z) in (5, 9, 12)) and not (abs(x) <= 7 and abs(z) <= 4) and not (abs(x) >= 12 and -7 <= z <= 7): R.put(x, H, z, "gold" if (abs(x) in (8, 12) and abs(z) in (5, 9, 12)) else "marble", over=False)
    for x, z in ((-8, 0), (8, 0), (0, -9), (-4, 9), (4, 9), (-12, 5), (12, 5), (-12, -5), (12, -5)): R.put(x, H, z, "gold", over=False); R.put(x, H - 1, z, "warm", over=False)
    R.machine("chemical_power_plant", 0, 1, 1, "s"); R.put(0, 2, -1, "e_orange"); R.put(0, 3, -1, "e_yellow")
    for h in range(5, 28):                                                                     # column of fire
        w = .9 + 1.5 * abs(math.sin((h - 5) * math.pi / 7)) * (1 if h < 20 else .7)
        for a in range(-3, 4):
            for b in range(-3, 4):
                d = math.hypot(a, b)
                if d <= w + .6: R.put(a, h, -1 + b, "e_white" if d <= w * .4 else "e_yellow" if d <= w * .75 else "e_orange" if d <= w else "g_orange", over=False) if (d <= w or h % 7 in (1, 2)) else None
    R.serv(10, -12, "s"); R.pipe([(0, 0, -1), (0, -1, -1), (0, -1, -12), (10, -1, -12), (10, 0, -12)], "power")
    # stairs to the terrace, a door into the chamber and a gallery round the fire
    for s in (-1, 1):
        R.flight(min(s * 12, s * 13), max(s * 12, s * 13), 6, "n", 1, H + 1, body="basalt", cheek=None)
        for z in range(-3, 2): R.put(s * 11, H + 2, z, "bwall")
        for x in (12, 13): R.put(s * x, H + 2, 1, "bwall")
        for z in range(-3, 1): [R.rm(s * x, H + 1, z) for x in (12, 13)]
        for z in range(-3, 4): R.put(s * 14, H + 1, z, "marble", over=False)
        for x in (-5, -6, 5, 6):
            for h in (H + 2, H + 3, H + 4):
                for z in (7, 8, 9, 10): R.rm(x, h, s * z)
            R.put(x, H + 5, s * 8, "gold"); 
        for x in range(-7, 8): R.put(x, H + 2, s * 5, "bwall" if x % 7 else "light")
    R.marks["doors"] = [(0, 20, "s")]; R.marks["start"] = (0, 30)
    R.path((0, 32), (0, 6), "g_orange"); 
    for z in (22, 26, 30):
        for s in (-1, 1): R.lamppost(s * 5, z, post="bwall", lamp="warm")
    R.marks["pins"] = [[0, 30, 0, "Combustion chamber"], [26, 33, 0, "Bell"], [14, 13, 25, "Hydrogen"], [38, 24, 0, "Exhaust"]]
    R.body = lambda x, z: x <= 34 and abs(z) <= 18 and x >= -20
    R.fin = dict(lamp=lambda p, k: "light" if p[1] == 0 else "warm", sym="x")
    R.cams = [dict(n="hero", pos=(56, 34, 66), at=(9, 13, 4), fov=44, sun=.75, env=.6, ex=1.2), dict(n="front", pos=(6, 18, 88), at=(9, 14, 0), fov=44, sun=.6, env=.55, ex=1.2), dict(n="west", pos=(-50, 34, 52), at=(4, 12, 0), fov=44, sun=.75, env=.6, ex=1.2),
              dict(n="in", pos=(-7, 4, 11), at=(1, 9, -4), fov=86, sun=.5, env=.5, ex=1.4), dict(n="back", pos=(46, 40, -60), at=(8, 12, 0), fov=44, sun=.8, env=.65, ex=1.2), dict(n="cut", pos=(-26, 40, 60), at=(4, 8, 0), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: z > 5 and h > 0),
              dict(n="up", pos=(4, 13, 6), at=(-1, 20, -3), fov=90, sun=.5, env=.5, ex=1.4)]
    return R
