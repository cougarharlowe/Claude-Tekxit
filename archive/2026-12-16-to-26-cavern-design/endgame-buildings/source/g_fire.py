from arch import *


def zwall(H, slot="e_orange", panel="nbrick", rib="basalt", band="gold"):
    """Black buttressed wall: tall glowing slots between piers, gold and marble bands on top."""
    def f(u, v, hw, i):
        a = abs(u); p = a > hw - 1.05
        if v == 0: return ("marble", "marble" if p else None)
        if v == H: return ("marble", ("mst", "inu"))
        if v == H - 1: return ("warm" if a < .6 else band, rib if p else None)
        if a < .6 and 2 <= v <= H - 3: return (slot, None)
        if a < 1.6 and v == H - 2: return (band if a < .6 else panel, ("nbst", "inu"))
        return (rib if p else panel, rib if p else ("nbst", "in") if v == 1 and a < 1.6 else None)
    return f


def flame(R, cx, cz, h0, n, r, seed=0):
    """A standing flame of coloured glass with a glowing heart."""
    for i in range(n):
        t = (i + .5) / n; q = r * 2.05 * math.sqrt(t) * (1 - t) ** .85; ox = math.sin(t * 4.2 + seed) * .9 * t * r / 3; oz = math.cos(t * 3.4 + seed) * .6 * t * r / 3
        for x in range(-int(r) - 3, int(r) + 4):
            for z in range(-int(r) - 3, int(r) + 4):
                a, b = x - ox, z - oz; d = math.hypot(a, b); w = q * (1 + .22 * math.sin(3 * math.atan2(a, b) + i * .55))
                if d <= max(.45, w): R.put(cx + x, h0 + i, cz + z, "e_yellow" if d < w - 1.7 or t < .12 else "e_orange" if d < w - .85 else "g_yellow" if t < .3 else "g_orange" if t < .66 or (i + int(math.degrees(math.atan2(a, b)) / 40)) % 3 == 0 else "g_red")


def ziggurat():
    R = Hall("gb04-fire-ziggurat", "Hyperalloy Foundry", name="The Fire Ziggurat")
    T = [(27, 23, 0, 8), (19, 15, 8, 15), (12, 9, 15, 21)]                                     # half widths, floor, top of every step
    # ---------------------------------------------------------------- ground, moat of fire
    for x in range(-34, 35):
        for z in range(-30, 44):
            ax = abs(x); az = abs(z); f = z > 28
            if ax <= 27 and az <= 23: k = "basalt"
            elif ax <= 28 and az <= 24: k = "marble"
            elif 29 <= ax <= 31 and -27 <= z <= 27 or 25 <= az <= 27 and ax <= 31 and (z < 0 or ax >= 16): k = "e_orange" if (x * 7 + z * 3) % 6 else "e_yellow"
            elif ax <= 32 and -28 <= z <= 28: k = "marble" if ax == 32 or az == 28 or ax in (15,) else "basalt"
            elif f and ax <= 24 and z <= 42: k = "marble" if ax == 24 or z == 42 else "basalt"
            else: continue
            R.put(x, 0, z, k)
    for (x, h, z), (k, _) in list(R.c.items()):
        if k in ("e_orange", "e_yellow") and (x * 5 + z * 11) % 13 == 0: R.put(x, 0, z, "magma")
    # ---------------------------------------------------------------- the three steps
    for i, (a, b, h0, h1) in enumerate(T):
        H = h1 - h0; st = zwall(H, slot="e_orange" if i < 2 else "e_yellow"); nx, nz = (2 * a) // 4 | 1, (2 * b) // 4 | 1
        R.wall("x", b, -a, a, 1, nx, st, H, h0); R.wall("x", -b, -a, a, -1, nx, st, H, h0); R.wall("z", a, -b, b, 1, nz, st, H, h0); R.wall("z", -a, -b, b, -1, nz, st, H, h0)
        for sx in (-1, 1):                                                                    # corner piers with fire bowls
            for sz in (-1, 1):
                for u in range(-1, 2):
                    for w in range(-1, 2):
                        for h in range(h0, h1 + 3): R.put(sx * a + u, h, sz * b + w, "marble" if h in (h0, h1, h1 + 2) else "basalt" if u * w else "nbrick" if h % 3 else "gold")
                R.put(sx * a, h1 + 3, sz * b, "magma"); R.put(sx * a, h1 + 4, sz * b, "brazier")
                for u, w, f in ((1, 0, "w"), (-1, 0, "e"), (0, 1, "n"), (0, -1, "s")): R.put(sx * a + u, h1 + 3, sz * b + w, "gold")
        # terrace floor with a lit walk, beds on the edge and leaves hanging over it
        a2, b2 = (T[i + 1][0], T[i + 1][1]) if i < 2 else (0, 0)
        for x in range(-a, a + 1):
            for z in range(-b, b + 1):
                if abs(x) < a2 and abs(z) < b2: continue
                e = min(a - abs(x), b - abs(z)); w = max(abs(x) - a2, abs(z) - b2)
                R.put(x, h1, z, "marble" if e == 0 or w == 0 else "basalt")
        if i < 2:
            for x in range(-a + 2, a - 1):
                for z in range(-b + 2, b - 1):
                    e = min(a - abs(x), b - abs(z))
                    if e > 3 or (z > 0 and b - z <= 3 and abs(x) < (18 if i == 0 else 9)) or (abs(z) < 3 and a - abs(x) <= 3) or (z < 0 and abs(x) < 3 and b + z <= 3): continue
                    R.put(x, h1, z, "grass"); r = R.rg.random()
                    if r < .72: R.put(x, h1 + 1, z, R.rg.choice(["fern", "gl_ora", "my_red", "my_ora", "gl_red", "fern", "tgrass"]))
            step = 7 if i == 0 else 6
            for x in range(-a + 5, a - 4, step):
                for z in (-b + 2, b - 2):
                    if z > 0 and abs(x) < (19 if i == 0 else 10): continue
                    if R.get(x, h1, z) == "grass": R.tree(x, z, "golleaf" if (x // step) % 2 else "oraaut", "dlog", 4 + (i == 0), 2.1 if i else 2.4, h1)
            for z in range(-b + 6, b - 4, step):
                for x in (-a + 2, a - 2):
                    if R.get(x, h1, z) == "grass": R.tree(x, z, "redaut" if (z // step) % 2 else "golleaf", "dlog", 4 + (i == 0), 2.1 if i else 2.4, h1)
            for x, z in R.rectcells(-a - 1, a + 1, -b - 1, b + 1):                                   # hanging gardens
                if (z > 0 and abs(x) < (19 if i == 0 else 10)) or R.rg.random() < .5: continue
                n = R.rg.choice([1, 2, 2, 3, 4]); lf = R.rg.choice(["oraaut", "redaut", "oraaut", "golleaf"])
                R.put(x, h1 + 1, z, lf, over=False)
                for q in range(n): R.put(x, h1 - q, z, lf)
            for x, z in R.rectcells(-a, a, -b, b): R.put(x, h1 + 1, z, "leaf" if False else "bwall" if (x + z) % 4 else "marble", over=False)
        else:
            for x, z in R.rectcells(-a, a, -b, b): R.put(x, h1 + 1, z, "bwall" if (x + z) % 4 else "marble", over=False)
    # ---------------------------------------------------------------- streams of fire from the top: down every step, along the terrace, into the moat
    fire = lambda x, h, z: R.put(x, h, z, "e_orange" if (x * 3 + h * 5 + z * 7) % 5 else "e_yellow")
    for s in (-1, 1):
        for q in (6, 7):
            for z in range(3, 10): fire(s * q, 21, z)
            for h in range(15, 22): fire(s * q, h, 10)
            for z in range(10, 17): fire(s * q, 15, z)
            for h in range(8, 16): fire(s * q, h, 16)
            for z in range(16, 19): fire(s * q, 8, z)
        for x in range(6, 18):
            for z in (17, 18): fire(s * x, 8, z)
        for q in (16, 17):
            for z in range(17, 24): fire(s * q, 8, z)
            for h in range(0, 9): fire(s * q, h, 24)
            for z in (25, 26): R.put(s * q, 0, z, "e_yellow")
        for z in range(-1, 2):                                                                # one wide fall in the middle of every side
            for x in range(4, 13): fire(s * x, 21, z)
            for h in range(15, 22): fire(s * 13, h, z)
            for x in range(13, 21): fire(s * x, 15, z)
            for h in range(8, 16): fire(s * 20, h, z)
            for x in range(20, 29): fire(s * x, 8, z)
            for h in range(0, 9): fire(s * 28, h, z)
    for x in range(-1, 2):
        for z in range(4, 10): fire(x, 21, -z)
        for h in range(15, 22): fire(x, h, -10)
        for z in range(10, 17): fire(x, 15, -z)
        for h in range(8, 16): fire(x, h, -16)
        for z in range(16, 25): fire(x, 8, -z)
        for h in range(0, 9): fire(x, h, -24)
    # ---------------------------------------------------------------- stairs: two flights beside the gate, then one long line to the temple
    for s in (-1, 1):
        x0, x1 = (10, 14) if s > 0 else (-14, -10); R.flight(x0, x1, 31, "n", 1, 8, body="basalt", lamp="warm")
        for x in range(min(x0, x1) - 1, max(x0, x1) + 2):
            for z in (22, 23): [R.rm(x, h, z) for h in range(9, 13)]
            R.put(x, 8, 23, "marble")
    # ---------------------------------------------------------------- the gate: two towers of red and gold tile, a deep glowing arch
    for s in (-1, 1):
        for x in range(4, 9):
            for z in range(22, 29):
                for h in range(0, 14):
                    e = x in (4, 8) or z in (22, 28)
                    if not e and h not in (0, 13): continue
                    c = x in (4, 8) and z in (22, 28)
                    k = "marble" if h in (0, 8, 13) or c else "gold" if h in (2, 7, 12) else "e_orange" if (x == 6 and z == 28 or z == 25 and x in (4, 8)) and h in (4, 5, 10) else "rnbrick"
                    R.put(s * x, h, z, k)
        for x in range(3, 10):
            for z in range(21, 30):
                if x in (3, 9) or z in (21, 29): R.put(s * x, 13, z, "mst", OPP["s" if z == 29 else "n" if z == 21 else ("e" if (x == 9) == (s > 0) else "w")] + "u", over=False)
                if (x in (4, 8) or z in (22, 28)) and 4 <= x <= 8 and 22 <= z <= 28: R.put(s * x, 14, z, "marble" if (x + z) % 2 == 0 else "msl")
        R.put(s * 6, 14, 25, "magma"); R.put(s * 6, 15, 25, "brazier"); [R.put(s * 6 + a, 14, 25 + b, "gold") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    for x in range(-3, 4):
        for z in range(22, 28):
            for h in range(1, 12):
                if in_arch(x, h, 2, 1, 5, .4): R.rm(x, h, z)
                else: R.put(x, h, z, "marble" if h == 11 or z == 27 and in_arch(x, h, 3, 1, 5, .4) else "e_orange" if z in (23, 25) and h > 1 else "gold" if h == 10 else "rnbrick")
        R.put(x, 12, 27, "bwall" if x % 2 else "marble"); R.put(x, 11, 28, "mst", "nu")
    # over the gate the stairs meet: three steps in from both sides, then one long line up to the temple
    for x in range(-3, 4):
        for z in range(19, 22): R.put(x, 11, z, "marble" if z == 19 else "basalt"); [R.put(x, h, z, "basalt") for h in (9, 10)]
        for z in range(19, 27): [R.rm(x, h, z) for h in range(12, 17)]
        for z in range(22, 27): R.put(x, 11, z, "marble" if abs(x) == 3 else "basalt")
    for s in (-1, 1):
        for i, x in enumerate((6, 5, 4)):
            for z in (19, 20, 21): R.put(s * x, 9 + i, z, "mst", "w" if s > 0 else "e"); [R.put(s * x, h, z, "basalt") for h in range(9, 9 + i)]; [R.rm(s * x, h, z) for h in range(10 + i, 15)]
    R.flight(-3, 3, 18, "n", 12, 4, body="basalt", lamp="warm"); R.flight(-3, 3, 14, "n", 16, 6, body="basalt", lamp="warm")
    for x in range(-3, 4):
        for z in (15, 16, 17, 18):
            for h in (9, 10, 11): R.put(x, h, z, "basalt", over=False)
    for x in range(-5, 6):
        for h in range(16, 20): R.rm(x, h, 15)
        if abs(x) > 3: R.put(x, 15, 15, "marble")
        for h in range(22, 26): R.rm(x, h, 9), R.rm(x, h, 8)
    # ---------------------------------------------------------------- the temple on top, and the flame over it
    for x in range(-7, 8):
        for z in range(-6, 7):
            R.put(x, 22, z, "marble" if abs(x) == 7 or abs(z) == 6 else "rnbrick" if (x + z) % 2 else "basalt")
            e = abs(x) in (6,) and abs(z) <= 5 or abs(z) == 5 and abs(x) <= 6
            col = (abs(x), abs(z)) in ((6, 5), (6, 2), (2, 5), (6, 1)) and (abs(x), abs(z)) != (6, 1)
            if col:
                for h in range(23, 28): R.put(x, h, z, "marble" if h in (23, 27) else "gold")
            if e or abs(x) <= 6 and abs(z) <= 5: R.put(x, 28, z, "marble" if e else "basalt")
            if abs(x) == 7 or abs(z) == 6: R.put(x, 28, z, "mst", OPP[side(x * 6, z * 7)] + "u")
            if abs(x) <= 5 and abs(z) <= 4: R.put(x, 29, z, "gold" if abs(x) == 5 or abs(z) == 4 else "marble")
            if abs(x) <= 3 and abs(z) <= 3: R.put(x, 30, z, "nbrick" if max(abs(x), abs(z)) == 3 else "magma")
    for z in (6, 7): [R.put(x, 22, z, "mst", "n") for x in range(-3, 4)] if z == 7 else None
    flame(R, 0, 0, 30, 10, 3.4)
    for h in range(9, 30): R.put(0, h, 0, "e_yellow")
    for h in range(22, 28):
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(a, h, b, "g_orange")
    # ---------------------------------------------------------------- inside: arcades under the second step, four great columns, the copper hood
    ar = lambda u, v, hw, i: (None if in_arch(u, v, hw - .8, 0, 3.4) else "marble" if in_arch(u, v, hw - .1, 0, 3.4) else "nbrick" if v < 7 else "marble",)
    for z in (-15, 15): R.wall("x", z, -19, 19, 1, 7, ar, 7, 1)
    for x in (-19, 19): R.wall("z", x, -15, 15, 1, 5, ar, 7, 1)
    for sx in (-1, 1):
        for sz in (-1, 1): R.column(sx * 14, sz * 11, 1, 14, "basalt", r=2, cap="gold")
    for x in range(-18, 19):
        for z in range(-14, 15):
            if abs(x) <= 11 and abs(z) <= 8: continue
            if x % 4 == 0 or z % 4 == 0: R.put(x, 14, z, "bronze" if x % 4 or z % 4 else "warm")
    hood = lambda r0, r1, h0, h1: (lambda X, H, Z: np.hypot(X, Z) <= r0 + (r1 - r0) * np.clip((H - h0) / (h1 - h0), 0, 1) ** .62)
    R.shell(hood(8.6, 2.0, 10, 20), (-10, 10, 10, 20, -10, 10), lambda x, h, z: "warm" if h == 10 and (round(math.degrees(math.atan2(x, z))) % 45 < 6) else "bronze" if h in (10, 13, 17) or round(math.degrees(math.atan2(x, z)) / 45 * 2) % 2 == 0 and abs(math.degrees(math.atan2(x, z)) / 45 - round(math.degrees(math.atan2(x, z)) / 45)) < .10 else "copper")
    import r_a
    q = r_a.foundry(); hx = lambda x, z: max(abs(z), abs(x) * math.sqrt(3) / 2 + abs(z) / 2)
    R.embed(q, keep=lambda x, h, z: hx(x, z) < 11.0 and h < 6 and not (z in (7, 8, 9) and h >= 4) or (h == 0 and hx(x, z) < 12.1) or (h in (1, 2, 3) and z <= -10 and abs(x) <= 1))
    R.box(-1, 1, 1, 3, -11, -11, "slate"); 
    for x in range(-2, 3):
        for h in range(1, 5):
            if abs(x) == 2 or h == 4: R.put(x, h, -11, "marble")
            R.put(x, h, -12, "marble")
    R.path((0, 43), (0, 8), "g_orange")
    for x in range(-12, 13): R.put(x, 0, 14, R.get(x, 0, 14) or "basalt")
    # forecourt: gold trees in black beds, fire bowls along the way
    for s in (-1, 1):
        for x in range(16, 23):
            for z in range(31, 41):
                e = x in (16, 22) or z in (31, 40); R.put(s * x, 0, z, "grass")
                if e: R.put(s * x, 1, z, "bwall")
                elif R.rg.random() < .7: R.put(s * x, 1, z, R.rg.choice(["gl_ora", "my_red", "fern", "my_ora", "fern", "gl_red"]))
        R.tree(s * 19, 34, "golleaf", "dlog", 5, 2.6); R.tree(s * 19, 38, "redaut", "dlog", 5, 2.4)
        for z in (34, 39):
            R.box(s * 5 - 1, s * 5 + 1, 0, 0, z - 1, z + 1, "marble"); R.box(s * 5, s * 5, 1, 2, z, z, "basalt"); R.put(s * 5, 3, z, "gold"); R.put(s * 5, 4, z, "magma"); R.put(s * 5, 5, z, "brazier")
    R.marks["doors"] = [(0, 27, "s")]; R.marks["pins"] = [list(p) for p in q.marks.get("pins", [])] + [[0, 25, 5, "Temple"]]
    R.body = lambda x, z: abs(x) <= 28 and abs(z) <= 24 or (abs(x) <= 15 and 24 <= z <= 31)
    R.fin = dict(lamp="warm", sym="x")
    R.cams = [dict(n="hero", pos=(-50, 40, 74), at=(0, 12, 4), fov=44, sun=.8, env=.7, ex=1.3), dict(n="front", pos=(0, 13, 84), at=(0, 15, 0), fov=44, sun=.6, env=.6, ex=1.3), dict(n="top", pos=(0, 130, 34), at=(0, 5, 5), fov=42, sun=.9, env=.7, ex=1.2),
              dict(n="in", pos=(-13, 6, 6), at=(3, 8, -4), fov=84, sun=.4, env=.4, ex=1.5), dict(n="back", pos=(60, 44, -62), at=(0, 11, 0), fov=42, sun=.8, env=.7, ex=1.3), dict(n="cut", pos=(-46, 62, 66), at=(0, 3, 4), fov=44, sun=1.0, env=.8, ex=1.25, hide=lambda x, h, z: h > 7),
              dict(n="half", pos=(58, 34, 40), at=(0, 12, -2), fov=44, sun=.9, env=.8, ex=1.3, hide=lambda x, h, z: x > 0 and z > -2 and h > 0)]
    return R
