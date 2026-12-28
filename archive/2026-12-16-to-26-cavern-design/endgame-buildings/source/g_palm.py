from arch import *


def palm(R, x, z, h, k="leaf", log="log", lean=(0, 0), nut=None, h0=0):
    """A palm: slim leaning trunk, eight long drooping fronds."""
    for i in range(1, h + 1): R.put(round(x + lean[0] * (i / h) ** 2), h0 + i, round(z + lean[1] * (i / h) ** 2), log)
    x, z = round(x + lean[0]), round(z + lean[1]); R.put(x, h0 + h + 1, z, k)
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)):
        n = 3 if a * b == 0 else 2
        for q in range(1, n + 1): R.put(x + a * q, h0 + h + (1 if q < n else 0), z + b * q, k, over=False)
        if a * b == 0: R.put(x + a * 3, h0 + h - 1, z + b * 3, k, over=False) if (x + z) % 2 else None
    if nut: R.put(x + 1, h0 + h, z, nut, over=False); R.put(x - 1, h0 + h, z, nut, over=False)


def house():
    R = Hall("gb06-palm-house", "Bio-Reactor", name="The Palm House"); rg = R.rg
    cush = lambda ax, az, r, h0, rh: (lambda X, H, Z: (np.maximum(np.abs(X) - ax, 0) / (r + .35)) ** 2 + (np.maximum(np.abs(Z) - az, 0) / (r + .35)) ** 2 + (np.maximum(H - h0, 0) / (rh + .35)) ** 2 <= 1)
    wing, low, neck, top = cush(27, 0, 9, 3, 8), cush(9, 7, 8, 5, 8), block(-11, 11, 9, 18, -9, 9), cush(4, 2, 7, 18, 8)
    porch = lambda X, H, Z: (X * X + np.maximum(H - 7, 0) ** 2 <= 6.4 ** 2) & (Z <= 20) & (Z >= -18)
    def rib(x, z, ax, az, st=4):
        a, b = abs(x), abs(z)
        if a <= ax and b > az: return (a % st == 0)
        if b <= az and a > ax: return (b % st == 0) if az else b == 0
        t = math.degrees(math.atan2(a - ax, max(b - az, .01))) % 90; q = math.hypot(a - ax, b - az); return any(abs(t - u) * math.pi / 180 * q < .55 for u in (0, 30, 60, 90))
    def key(x, h, z):
        a, b = abs(x), abs(z)
        if h == 1: return "marble"
        inlow = a <= 17.4 and b <= 15.4
        if a <= 11 and b <= 9 and h >= 14 or h > 13:                                           # lantern and top vault
            if h <= 18:
                if h in (18, 14): return "marble"
                return "marble" if (a in (11, 7, 3) and b == 9) or (b in (9, 5, 1) and a == 11) else "e_lime" if h == 16 else "g_lime"
            if h >= 26 and b <= 1: return "light" if x % 4 == 0 else "marble"
            return "marble" if rib(x, z, 4, 2) or h == 19 else "g_green" if h in (21, 22) else "g_lime" if h == 24 else "shale"
        if (z > 15.4 or z < -15.4) and a <= 7:                                                 # deep porches front and back
            if z in (20, -18):
                d = math.hypot(a, max(h - 7, 0)); t = math.degrees(math.atan2(max(h - 7, 0), x)) % 180
                if d > 5.5 or h == 7: return "marble"
                if h > 7: return "e_yellow" if d < 1.6 else "marble" if min(t % 30, 30 - t % 30) * math.pi / 180 * d < .5 else "g_yellow" if d < 3.4 else "g_lime"
                return "marble" if a in (2, 5) or h == 1 else "g_lime"
            return "marble" if z % 3 == 1 else "g_lime" if h > 11 else "shale"
        if inlow and (b > 9.4 or h > 11.4 or (a <= 17.4 and h > 3 + 8.35 * math.sqrt(max(0, 1 - (b / 9.35) ** 2)) - .5)):
            if rib(x, z, 9, 7) or h == 13 and (a in (9,) or b in (7,)): return "marble"
            return "marble" if h == 5 else "g_green" if h in (2, 3) else "g_lime" if h in (4, 9) else "shale"
        if b == 0 and h == 11: return "light" if a % 4 == 0 else "marble"
        if rib(x, z, 27, 0): return "marble"
        return "marble" if h == 4 else "g_green" if h in (2,) else "g_lime" if h in (3, 8) else "shale"
    U = union(wing, low, neck, top, porch); R.shell(U, (-38, 38, 1, 27, -20, 21), key)
    ins = {(int(x) - 39, int(z) - 21) for z, x in np.argwhere(R.cells(U, (-38, 38, 0, 27, -20, 20))[2])}; near = lambda x, z, n: any((x + a, z + b) in ins for a in range(-n, n + 1) for b in range(-n, n + 1) if a * a + b * b <= n * n + 1)
    # cresting on the ridges
    for x in range(-34, 35):
        if 17 < abs(x) <= 28: R.put(x, 12, 0, "mwall" if x % 4 else "marble", over=False)
    for x in range(-4, 5): R.put(x, 27, 0, "mwall" if x % 4 else "light")
    # ---------------------------------------------------------------- terrace and the garden in front
    for x in range(-41, 42):
        for z in range(-23, 41):
            if (x, z) in ins: R.put(x, 0, z, "basalt")
            elif near(x, z, 1): R.put(x, 0, z, "marble")
            elif near(x, z, 3): R.put(x, 0, z, "basalt" if not near(x, z, 2) else "basalt")
            elif near(x, z, 4): R.put(x, 0, z, "marble")
            elif 19 <= z <= 39 and abs(x) <= 25: R.put(x, 0, z, "marble" if abs(x) == 25 or z == 39 else "basalt")
    cols = (("my_red", "gl_red"), ("my_yel", "gl_yel"), ("my_whi", "gl_whi"), ("my_pin", "gl_pur"))
    for s in (-1, 1):                                                                           # two flower wheels with a fountain, hedge round each
        for x in range(-9, 10):
            for z in range(-9, 10):
                d = math.hypot(x, z); X, Z = s * 14 + x, 29 + z; t = math.degrees(math.atan2(x, z)) % 360
                if d > 9.3: continue
                k = int(t // 45); e = abs(t % 45 - 22.5) > 22.5 - 34 / max(d, 1)
                if d > 8.4: R.put(X, 0, Z, "marble")
                elif d < 3.4: R.put(X, 0, Z, "marble" if d > 2.5 else "water"); R.put(X, -1, Z, "prism" if d > 1 else "light") if d <= 2.5 else None
                elif e or d < 4.3: R.put(X, 0, Z, "basalt")
                else: R.put(X, 0, Z, "grass"); R.put(X, 1, Z, "hedge" if d > 7.5 else rg.choice(cols[k % 4]))
        R.jet(s * 14, 29, 0, 4, "g_lblue", "e_lblue"); [R.put(s * 14 + a, 2, 29 + b, "g_lblue") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        for z in (22, 26, 30, 34, 38): R.lamppost(s * 3, z, post="mwall")
        for x, z in ((23, 21), (23, 37), (5, 38) if False else (23, 29)): palm(R, s * x, z, 6, "leaf" if z != 29 else "golleaf", "log")
    # ---------------------------------------------------------------- wings: a path down the middle, jungle on both sides, a round pond at each end
    for (x, z) in ins:
        a, b = abs(x), abs(z)
        if a > 17 and b >= 3 and near(x, z, 0) and all((x + u, z + v) in ins for u, v in ((1, 0), (-1, 0), (0, 1), (0, -1), (2, 0), (-2, 0), (0, 2), (0, -2))):
            R.put(x, 0, z, "vivid")
            if rg.random() < .82: R.put(x, 1, z, rg.choice(["fern", "fern", "tgrass", "gl_lim", "my_pin", "sh_lim", "gl_cya", "my_whi", "fern", "my_ora", "gl_pur"]))
    for s in (-1, 1):
        for i, x in enumerate((19, 23, 27)):
            for b in (-1, 1): palm(R, s * x, b * 5, (7, 6, 7)[i], ("leaf", "leafb", "golleaf")[(i + (b > 0)) % 3], "log", (0, -b * 1.2), "bampil" if i == 1 else None)
        R.pool(lambda x, z: math.hypot(x - s * 31, z) < 3.7, (s * 31 - 4, s * 31 + 4, -4, 4), bed="prism", lights=2)
        for a, b in ((2, 1), (-1, 2), (0, -2), (-2, -1)): R.put(s * 31 + a, 1, b, "lily")
        R.jet(s * 31, 0, 0, 3, "g_lblue", "e_cyan"); R.path((s * 9, 0), (s * 26, 0), "g_lime")
        for z in (-1, 0, 1): R.put(s * 27, 0, z, "marble")
        for x in (18, 25):
            for b in (-1, 1): R.put(s * x, 1, b * 3, "marble"); R.put(s * x, 2, b * 3, "mwall"); R.put(s * x, 3, b * 3, "light")
    # ---------------------------------------------------------------- the great tree: roots over the reactor, trunk through the lantern, crown under the top vault
    R.disc(9.6, 0, "vivid"); R.disc(8.2, 0, "marble", r0=7.2); R.disc(5.4, 0, "moss"); R.disc(3.4, 0, "livrock"); R.disc(7.2, 0, "basalt", r0=5.4)
    R.machine("bio_reactor", 0, 1, 1, "s"); lg = "log"
    for i in range(8):
        b = 22.5 + 45 * i; bend = 26 * (1 if i % 2 else -1); m = 90
        for j in range(m):
            t = j / (m - 1); q = 7.4 * (1 - t) ** .75 + 1.2 * t; hh = 1 + 6.2 * math.sin(t * math.pi * .5) ** 1.15; x, z = polar(q, b + bend * t); w = 1.15 - .35 * t
            for a in (-1, 0, 1):
                for v in (-1, 0, 1):
                    for c in (-1, 0, 1):
                        p = (round(x + a * .7), round(hh + v * .7), round(z + c * .7))
                        if math.dist(p, (x, hh, z)) <= w * .8 and p[1] >= 1 and (max(abs(p[0]), abs(p[2])) >= 2 or p[1] >= 5) and not (abs(p[0]) <= 2 and p[2] > 0 and p[1] < 6): R.put(*p, lg, over=False)
    for h in range(6, 23):
        w = 2.1 if h < 9 else 1.6 if h < 15 else 1.1; ox = .5 * math.sin(h * .4)
        for a in range(-3, 4):
            for c in range(-3, 4):
                if math.hypot(a - ox, c) <= w: R.put(a, h, c, lg)
    def cloud(x, h, z, r, flat=1.45, lam=True):
        n = int(r + 1)
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                for c in range(-n, n + 1):
                    if math.sqrt(a * a + b * b + (c * flat) ** 2) < r + rg.random() * .5 - .2: R.put(round(x) + a, round(h) + c, round(z) + b, "leafb" if rg.random() < .16 else "leaf", over=False)
        if lam: R.put(round(x), round(h - r / flat), round(z), "e_lime")
    for i in range(6):
        t = math.radians(60 * i + 15); x, z = 9.2 * math.sin(t), 7.4 * math.cos(t); h = 9.2 + (i % 2) * 1.2; R.line((0, 7.5, 0), (x, h, z), lg); cloud(x, h, z, 2.9)
    for i in range(4): t = math.radians(90 * i + 45); x, z = 6.4 * math.sin(t), 4.8 * math.cos(t); R.line((0, 16, 0), (x, 19.6, z), lg); cloud(x, 19.8, z, 3.0, lam=False)
    cloud(0, 22.6, 0, 3.6, 1.5, False)
    for i in range(34):                                                                         # firefly lights hanging in the crown
        t = rg.random() * 2 * math.pi; q = rg.uniform(3.4, 10.5); x, z = round(q * math.sin(t)), round(q * .8 * math.cos(t))
        hh = next((h for h in range(6, 13) if R.get(x, h, z) in ("leaf", "leafb")), None)
        if hh and hh > 5: n = rg.choice([1, 1, 2]); [R.put(x, hh - v, z, "vine" if False else "iron" if False else "pane_lime", over=False) for v in range(1, n)]; R.put(x, hh - n, z, "warm", over=False)
    # algae columns round the tree, a gallery with two round stairs
    for i in range(8):
        x, z = (round(v) for v in ((11.6 * math.sin(math.radians(22.5 + 45 * i))), (10.0 * math.cos(math.radians(22.5 + 45 * i)))))
        for h in range(1, 7): R.put(x, h, z, "livrock" if h == 1 else "e_lime" if (h + i) % 2 else "g_lime"); 
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(x + a, 1, z + b, "mst", {(1, 0): "w", (-1, 0): "e", (0, 1): "n", (0, -1): "s"}[(a, b)], over=False)
        R.put(x, 7, z, "marble")
    for x in range(-17, 18):
        for z in range(-15, 16):
            a, b = abs(x), abs(z); e = max(a - 12, b - 10)
            if not (0 <= e <= 3) or (x, z) not in ins or R.get(x, 8, z) == "marble" or a > 15 or b > 13: continue
            q = np.hypot(max(a - 9, 0), max(b - 7, 0))
            if q > 7.2: continue
            R.put(x, 8, z, "marble" if e in (0,) else "basalt", over=False)
            if e == 0: R.put(x, 9, z, "mwall" if (x + z) % 6 else "marble", over=False)
    for s in (-1, 1): R.towerstair(s * 11, -9, 3, 8, 0 if s < 0 else 0, s, floor="basalt", st="mst"); R.clear(s * 11 - 1, s * 11 + 1, 1, 3, -6, -5)
    for s in (-1, 1):                                                                           # wings meet the middle under open arches
        for z in range(-8, 9):
            for h in range(2, 11):
                if R.get(s * 17, h, z) and z * z + max(h - 3, 0) ** 2 < 7.6 ** 2: R.rm(s * 17, h, z)
    for (x, z) in ((5, 5), (-5, 5), (5, -5), (-5, -5)): R.put(x, 0, z, "livrock"); R.c[(x, 1, z)] = ("bpool", None)
    for x in range(-16, 17):
        for z in range(-14, 15):
            if R.get(x, 0, z) in ("vivid", "moss") and R.get(x, 1, z) is None and rg.random() < .7: R.put(x, 1, z, rg.choice(["fern", "tgrass", "gl_lim", "my_lim", "sh_lim", "gl_cya", "fern"]))
    R.path((0, 38), (0, 3), "g_lime"); R.ringpath(8, "g_lime", lights=False) if False else None
    for z in range(15, 22): [R.rm(x, h, z) for x in (-1, 0, 1) for h in range(1, 6)]
    for x in range(-2, 3): R.put(x, 6, 20, "e_lime" if x == 0 else "marble")
    for x in range(-8, 9):                                                                      # a deep front arch with lamps, and two piers with palms
        for h in range(1, 16):
            d = math.hypot(x, max(h - 7, 0))
            if 6.3 < d <= 7.6: R.put(x, h, 21, "light" if (abs(x) * 3 + h) % 7 == 0 else "marble"); R.put(x, h, 20, "marble")
    for s in (-1, 1):
        R.box(s * 9 - 1, s * 9 + 1, 0, 1, 20, 22, "marble")
        for h in range(2, 9): R.box(s * 9 - 1, s * 9 + 1, h, h, 20, 22, "marble" if h in (2, 8) else "e_lime" if h == 5 else "marble")
        R.box(s * 9 - 1, s * 9 + 1, 9, 9, 20, 22, "mwall"); R.put(s * 9, 9, 21, "podzol"); palm(R, s * 9, 21, 3, "leaf", "log", h0=9)
    R.clear(-9, -5, 1, 4, 8, 12); R.serv(-7, 11, "n"); R.wires(0, 0, -7, 11, -1, ("power", "me"))
    [R.put(x, 0, z, "basalt") for x in range(-9, -4) for z in range(8, 11) if R.get(x, 0, z) != "air"]
    R.marks["doors"] = [(0, 21, "s")]; R.marks["start"] = (0, 37); R.marks["pins"] = [[0, 12, 0, "Tree over the reactor"], [31, 5, 0, "Pond"], [-31, 5, 0, "Pond"]]
    R.body = lambda x, z: near(x, z, 1) and abs(z) <= 20
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-52, 32, 68), at=(0, 7, 4), fov=42, sun=.9, env=.75, ex=1.2), dict(n="front", pos=(0, 9, 78), at=(0, 9, 0), fov=46, sun=.7, env=.65, ex=1.2), dict(n="top", pos=(0, 118, 30), at=(0, 4, 7), fov=42, sun=.9, env=.7, ex=1.2),
              dict(n="in", pos=(0, 4, 14), at=(0, 8, -6), fov=84, sun=.6, env=.6, ex=1.35), dict(n="back", pos=(58, 34, -52), at=(0, 7, 0), fov=40, sun=.8, env=.7, ex=1.2), dict(n="cut", pos=(-40, 62, 60), at=(0, 2, 4), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: h > 7),
              dict(n="wing", pos=(14, 4, 0), at=(34, 4, 0), fov=80, sun=.6, env=.6, ex=1.3)]
    return R
