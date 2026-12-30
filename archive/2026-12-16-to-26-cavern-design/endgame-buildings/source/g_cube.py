from arch import *


def cube():
    R = Hall("gb17-quantum-cube", "Quantum Quarry and Quantum Bridge", name="The Quantum Cube"); rg = R.rg
    hy = math.hypot; W, HH, D, IW, IH = 22, 39, 20, 13, 31; WORD = "COUGARBASE"
    GLOW = ["e_magenta", "e_magenta", "e_purple", "e_purple", "e_blue", "e_blue", "e_lblue", "e_lblue"]
    # ---------------------------------------------------------------- court, with the bottom face of the cube drawn in it
    def on(x, z): return abs(x) <= 28 and -27 <= z <= 24 and hy(max(0, abs(x) - 24), max(0, abs(z + 1) - 22)) <= 4.6 or abs(x) <= 17 and 20 <= z <= 42
    for x in range(-29, 30):
        for z in range(-28, 44):
            if not on(x, z): continue
            e = not all(on(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1))); R.put(x, 0, z, "marble" if e else "basalt")
    # ---------------------------------------------------------------- the hollow cube
    zf = lambda x, h: D - int(min(W - abs(x), HH - h) / 2)
    wave = lambda z, h: math.cos(math.hypot(z - 9, h - 8) * 2 * math.pi / 6.4) + math.cos(math.hypot(z + 9, h - 24) * 2 * math.pi / 6.4)
    def circuit(a, h):
        """a = 0 at the outer edge of a front face, 8 at the inner edge; h runs along it: three wires with gates"""
        if a in (2, 4, 6):
            w = a // 2; g = {1: (4, 13, 22, 30), 2: (8, 17, 26), 3: (4, 12, 21, 30)}[w]
            if any(abs(h - q) <= 1 for q in g): return "e_purple" if h in g else "gold"
            return "gold"
        if a in (3, 5) and h in ((10, 19, 28) if a == 3 else (6, 15, 24)): return "e_lblue"
        if a in (1, 3, 5) and any(abs(h - q) <= 1 for q in ((4, 13, 22, 30) if a == 1 else (8, 17, 26) if a == 3 else ())) and a == 1: return "gold"
        return "marble"
    for x in range(-W, W + 1):
        for h in range(1, HH + 1):
            if abs(x) <= IW and h <= IH: continue
            zm = zf(x, h); m = min(W - abs(x), HH - h)
            for z in range(-zm, zm + 1):
                k = None; ax = abs(x)
                if abs(z) == zm or any(zf(x + a, h + b) < abs(z) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (abs(x + a) > IW or h + b > IH) and abs(x + a) <= W and h + b <= HH and h + b > 0):
                    if m == 0: k = "e_magenta"
                    elif m == 8 or ax == IW + 1 and h <= IH or h == IH + 1 and ax <= IW: k = "e_lblue"
                    elif W - ax == HH - h: k = "e_magenta"
                    elif HH - h < W - ax: k = circuit(HH - h, abs(x) if abs(x) < 31 else 0)
                    else: k = circuit(W - ax, h)
                elif ax == W:
                    c = (z + D) // 4 if x < 0 else 9 - (z + D) // 4; fr = (z + D) % 4 == 0
                    if h == HH: k = "e_magenta"
                    elif h < 3 or h > 35: k = "marble" if h not in (37,) else "gold"
                    elif fr or (h - 3) % 4 == 0: k = "marble"
                    else: r = (34 - h) // 4; k = GLOW[r] if (ord(WORD[min(9, max(0, c))]) >> (7 - r)) & 1 else "g_black"
                elif h == HH:
                    a, b = W - ax, D - abs(z); q = min(a, b); k = "e_purple" if a == b and a < 8 else "e_lblue" if q == 8 else "marble" if q < 1 else "e_blue" if q > 8 and x % 5 == 0 and z % 5 == 0 else "g_blue" if q > 8 and (x % 5 == 0 or z % 5 == 0) else "basalt"
                elif ax == IW + 1 and h <= IH:
                    v = wave(z, h); k = "e_magenta" if v > 1.55 else "e_purple" if v > 1.05 else "g_purple" if v > .55 else "infob" if v > -.6 else "c_black"
                elif h == IH + 1:
                    k = ("clear" if 3 < hy(x, z) <= 11 and int((math.degrees(math.atan2(x, z)) + 7.5) % 45) >= 15 else "marble") if hy(x, z) <= 12 else "marble" if ax in (IW + 1, 21) or abs(z) == zm - 1 or (x % 7 == 0 or z % 7 == 0) else "basalt"
                elif ax > IW and h in (8, 16, 24): k = "marble" if ax in (15, 21) else "basalt"
                if k: R.put(x, h, z, k)
                else: R.rm(x, h, z)
    # stairs in both side walls, four storeys up to the hall in the top beam
    for s in (-1, 1):
        for f in range(4):
            h0 = 8 * f
            for i in range(8):
                for x in (19, 20):
                    for h in range(h0 + 1, h0 + 13):
                        if h > h0 + 1 + i and h < h0 + 6 + i and h <= 37 and not (h % 8 == 0 and i < 2 and h > h0 + 8): R.rm(s * x, h, 8 - i)
                    R.put(s * x, h0 + 1 + i, 8 - i, "mst", "n")
                x = 18
                if h0 + 8 <= 32 and i < 7: R.put(s * x, h0 + 9, 8 - i, "mwall")
            for x in (18, 19, 20): R.put(s * x, h0 + 9, 9, "mwall", over=False) if False else None
        for h in range(1, 6):                                                                  # doors from the hollow into the side walls
            for z in (10, 11, 12): R.rm(s * 14, h, z) if h <= 4 else R.put(s * 14, h, z, "gold")
            for z in (9, 13): R.put(s * 14, h, z, "gold")
        for f in (1, 2, 3):                                                                    # balconies looking at the chandelier
            h0 = 8 * f
            for z in range(-3, 4):
                for x in (11, 12, 13): R.put(s * x, h0, z, "marble" if x == 11 or abs(z) == 3 else "g_magenta")
                R.put(s * 11, h0 + 1, z, "mwall"); [R.rm(s * 14, h0 + q, z) for q in (1, 2, 3)] if abs(z) <= 2 else [R.put(s * 14, h0 + q, z, "gold") for q in (1, 2, 3, 4)]
                R.put(s * 14, h0 + 4, z, "gold")
            for x in (12, 13): [R.put(s * x, h0 + 1, z, "mwall") for z in (-3, 3)]
        for f in range(4):
            for z in (-14, -9, 14): R.put(s * 18, 8 * f + 1, z, "bench", "s" if z < 0 else "n")
            for z in (-16, -5): R.put(s * 16, 8 * f + 1, z, "marble"); R.put(s * 16, 8 * f + 2, z, "e_purple")
    # ---------------------------------------------------------------- floor of the hollow: machine room, and the cube's lines
    from r_f import chandelier, wormhole
    for x in range(-IW, IW + 1):
        for z in range(-D, D + 1): R.put(x, 0, z, "marble" if abs(x) == IW else "basalt")
    room = chandelier(); R.embed(room, keep=lambda x, h, z: 1 <= h <= 14 and hy(x, z) <= 7.4 or h == 0 and abs(x) <= 12 and abs(z) <= 12 and not (hy(x, z) > 10 and room.get(x, h, z) in ("vivid", "marble")) or -8 <= x <= -4 and 9 <= z <= 13 and h <= 5 and (x, h, z) != (-8, 4, 9))
    for i in range(9):
        t = i / 8; x, z = round(W + (IW + 1 - W) * t), round(D + (16 - D) * t)
        for a in (-1, 1):
            for b in (-1, 1): R.put(a * x, 0, b * z, "e_purple") if R.get(a * x, 1, b * z) is None else None
    # ---------------------------------------------------------------- the chandelier goes on up to the top beam
    def plate(h, r, n):
        for x in range(-13, 14):
            for z in range(-13, 14):
                d = hy(x, z)
                if d > r + .3 or d < r * .38: continue
                t = (math.degrees(math.atan2(x, z)) + 180 / n) % (360 / n) - 180 / n; R.put(x, h, z, "gold" if d > r - 1.2 or d < r * .38 + 1.2 or abs(t) * math.pi / 180 * d < .6 else "elec" if (x + z) % 2 == 0 else "clear")
        for i in range(n): t = math.radians(360 / n * (i + .5)); R.put(r * math.sin(t), h - 1, r * math.cos(t), "e_yellow")
    PL = [(14, 6.4), (18, 7.7), (22, 9.0), (26, 10.3), (30, 11.6)]
    for (h0, r0), (h1, r1) in zip(PL, PL[1:]):
        plate(h1, r1, 8 if h1 < 24 else 12)
        for i in range(8):
            t = math.radians(45 * i + 22.5); x, z = round((r0 - .8) * math.sin(t)), round((r0 - .8) * math.cos(t)); [R.put(x, h, z, "gold") for h in range(h0 + 1, h1)]
        for i in range(12):                                                                    # looped signal lines
            t0 = 30 * i
            for h in range(h0 + 1, h1): t = math.radians(t0 + 18 * math.sin((h - h0) / (h1 - h0) * math.pi)); q = r0 * .62; R.put(round(q * math.sin(t)), h, round(q * math.cos(t)), "copper" if i % 3 else "e_magenta", over=False)
    for h in range(14, IH + 1): R.put(0, h, 0, "copper"); [R.put(a, h, b, "gold", over=False) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))] if h % 4 == 2 else None
    for i in range(12):
        t = math.radians(30 * i); x, z = round(10.6 * math.sin(t)), round(10.6 * math.cos(t)); R.put(x, 31, z, "gold")
    # ---------------------------------------------------------------- behind it a wormhole that opens out of the quantum ring
    QX = 12.4
    def fz(q): return -18 if q <= 2.3 else -18 + 6 * min(1, (q - 2.3) / (QX - 2.3)) ** .62
    qq = lambda x, h: (x * x + h * h - 1.4 * h + .49) / (2 * h - 1.4)
    for x in range(-IW, IW + 1):
        for h in range(1, IH + 1):
            q = qq(x, h); z0 = round(fz(q)); lo = min([round(fz(qq(x + a, h + b))) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if h + b >= 1] + [z0])
            t = math.degrees(math.atan2(x, h - q - .7)) if q < 60 else 0; arm = ((t + 150 * math.log(max(.6, q))) % 72) / 72
            for z in range(lo + (1 if lo < z0 else 0), z0 + 1):
                if q > QX: k = "e_white" if rg.random() < .03 else "star" if rg.random() < .08 else "c_black"
                elif q > QX - 1.1: k = "e_lblue"
                elif q <= 1.9: k = "star" if rg.random() < .25 else "c_black"
                else: k = ("e_magenta" if q < 4.6 else "e_purple" if q < 8 else "e_blue") if arm < .24 else "g_purple" if arm < .4 else "infob" if arm < .8 else "g_blue"
                R.put(x, h, z, k)
    w = wormhole(); R.embed(w, dz=-13, keep=lambda x, h, z: z <= -6 and abs(x) <= 2)
    for z in range(-16, -11): [R.put(x, 0, z, "marble" if x else "g_magenta") for x in (-1, 0, 1)]
    # ---------------------------------------------------------------- the hall in the top beam: samples of everything the quarry digs
    ores = ["ore0", "ore1", "ore2", "ore3", "ore4", "ore5", "ore6", "ore7", "goldore", "ironore", "lapore", "copore", "redsb", "emerb"]
    P = [(x, z) for z in (-13, 13) for x in range(-18, 19, 6)]
    for (x, z), k in zip(P, ores): R.put(x, 33, z, "marble"); R.put(x, 34, z, k); R.put(x, 35, z, "clear")
    for sx in (-1, 1):                                                                         # four big cubes of ore, broken open
        for sz in (-1, 1):
            for x in range(-2, 3):
                for h in range(0, 4):
                    for z in range(-2, 3):
                        m = max(abs(x), abs(z)); cx, cz = sx * 16, sz * 6
                        if m == 2 and h == 0: R.put(cx + x, 33, cz + z, "msl")
                        elif m < 2 and not (h == 3 and x * sx < 0 and z * sz < 0): R.put(cx + x, 33 + h, cz + z, "marble" if h == 0 else ("e_purple" if rg.random() < .16 else rg.choice(ores)))
        for z in (-9, 0, 9): R.put(sx * 12, 33, z, "bench", "e" if sx < 0 else "w")
    # ---------------------------------------------------------------- forecourt: two small cubes that always look the same
    for s in (-1, 1):
        cx, cz = s * 10, 31
        for x in range(-4, 5):
            for z in range(-4, 5):
                m = max(abs(x), abs(z)); R.put(cx + x, 0, cz + z, "grass" if m >= 3 else "marble"); R.put(cx + x, 1, cz + z, "hedge" if m == 4 else rg.choice(["my_pur", "my_pin", "gl_pur", "fern"]) if m == 3 else "marble" if m < 2 else "msl")
        for h in (2, 3): R.put(cx, h, cz, "gold")
        for x in range(-3, 4):
            for h in range(-3, 4):
                for z in range(-3, 4):
                    a = sorted((abs(x), abs(h), abs(z))); y = 7 + h
                    if a[1] == 3: R.put(cx + x, y, cz + z, "gold" if a[0] < 3 else "e_white")
                    elif a[0] == a[1] == a[2] and a[0] == 2: R.put(cx + x, y, cz + z, "copper")
                    elif a[2] == 1: R.put(cx + x, y, cz + z, "e_magenta" if a[1] == 1 else "e_purple")
        R.put(cx, 4, cz, "gold"); R.put(cx, 5, cz, "gold")
    for i in range(61):                                                                        # the thread of light that links them, high over the path
        t = i / 60; x = -7 + 14 * t; h = 10 + 5.2 * math.sin(math.pi * t); R.put(x, h, 31, "e_magenta" if int(t * 14) % 3 == 0 else "g_magenta")
    for s in (-1, 1):                                                                          # gardens along the side walls
        for z in range(-20, 21):
            for x in (24, 25, 26):
                if not on(s * x, z) or R.get(s * x, 0, z) != "basalt" or z in (-1, 0, 1): continue
                R.put(s * x, 0, z, "grass"); R.put(s * x, 1, z, "hedge" if x == 24 and z % 4 == 0 else rg.choice(["my_pur", "my_pin", "gl_pur", "my_whi", "fern", "tgrass"]))
        for z in (-15, -5, 5, 15): R.rm(s * 25, 1, z); R.tree(s * 25, z, "sakleaf", "saklog", 5, 1.6)
    R.path((0, 42), (0, 8), "g_magenta")
    R.marks["doors"] = [(0, 24, "s")]; R.marks["start"] = (0, 40)
    R.marks["pins"] = [[0, 3, 2, "Quarry and six actuators"], [0, 6, -16, "Quantum ring, 3 by 3"], [0, 20, 8, "Gold plates"], [0, 42, 0, "Hall over the hollow"], [-22, 20, 0, "Code in the windows"]]
    R.body = lambda x, z: abs(x) <= 22 and -21 <= z <= 20
    R.marks["loose"] = lambda x, h, z: hy(x, z) <= 5.5 and 1 <= h <= 6                       # ore drifting up out of the well
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-54, 36, 78), at=(0, 17, 2), fov=46, sun=.75, env=.6, ex=1.2), dict(n="front", pos=(0, 17, 92), at=(0, 18.5, 0), fov=42, sun=.6, env=.55, ex=1.2), dict(n="in", pos=(7.2, 3.0, 16.5), at=(-1.2, 12.5, -5), fov=98, sun=.4, env=.5, ex=1.35),
              dict(n="back", pos=(58, 40, -70), at=(0, 16, 0), fov=44, sun=.8, env=.65, ex=1.2), dict(n="ring", pos=(0, 3.4, -7.4), at=(0, 5.5, -18), fov=98, sun=.4, env=.5, ex=1.35), dict(n="hall", pos=(-15, 35.4, 9), at=(3, 31, -3), fov=96, sun=.5, env=.55, ex=1.3),
              dict(n="cut", pos=(-60, 34, 40), at=(0, 18, 0), fov=46, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: h > 0 and x < -12)]
    return R
