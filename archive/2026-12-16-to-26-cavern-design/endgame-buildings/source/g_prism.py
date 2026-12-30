from arch import *
SEVEN = ["red", "orange", "yellow", "lime", "lblue", "blue", "purple"]


def baths():
    R = Hall("gb11-prism-baths", "Ore Leacher and Laser Drill", name="The Prism Baths"); rg = R.rg
    hy = math.hypot; RI, RO, W, G = 17, 19, 14, 11; AZ = -20
    ang = lambda x, z: math.degrees(math.atan2(x, z)) % 360
    sec = lambda x, z: int(((ang(x, z) + 22.5) % 360) // 45)                                    # 0 = the way in, 1..7 = the seven colours
    off = lambda x, z: ((ang(x, z) + 22.5) % 45 - 22.5) * math.pi / 180 * hy(x, z)
    # ---------------------------------------------------------------- ground
    for x in range(-24, 25):
        for z in range(-34, 49):
            d = hy(x, z); a = hy(x, z - AZ)
            if d <= 19.5 or a <= 10.5 or (abs(x) <= 15 and 12 <= z <= 23) or (abs(x) <= 18 and 20 <= z <= 33): k = "basalt"
            elif d <= 22.5 or a <= 12.5 or abs(x) <= 20 and 20 <= z <= 36 or abs(x) <= 14 and z <= 47 and z > 30: k = "basalt"
            else: continue
            R.put(x, 0, z, k)
    for (x, h, z) in list(R.c):
        if any((x + a, 0, z + b) not in R.c for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): R.put(x, 0, z, "marble")
    # ---------------------------------------------------------------- drum: 24 bays outside, each lit in the colour of its side of the rainbow
    def outer(u, v, hw, i):
        a = abs(u); t = (i + .5) * 15; s = int(((t + 22.5) % 360) // 45); c = SEVEN[s - 1] if s else "white"; p = a > hw - .8
        if v in (0, 1): return "basalt", "basalt" if v == 0 or p else None
        if v in (10, W): return "marble", "marble"
        if v in (9, W - 1): return "marble", "gold" if p else ("mst", "inu")
        if v > 10: return ("e_" + c if a < .6 and v in (11, 12) else "quartz"), "qpil" if p else None
        if p: return "marble", "marble" if v in (2, 8) else "qpil"
        if in_arch(u, v, .8, 3, 6): return ("e_" if (v + int(u + 9)) % 2 else "g_") + c, None
        return ("marble" if in_arch(u, v, 1.8, 3, 6) else "quartz"), None
    R.round(RO, 24, outer, W)
    def inner(u, v, hw, i):
        a = abs(u); s = i % 8; c = SEVEN[s - 1] if s else None; nic = in_arch(u, v, 2.6, 1, 6.4)
        if v == 0: return None, None
        if nic: return None, None
        if v == 10: return "marble", "gold" if a < 3.6 else ("mst", "inu")
        if v == W: return "marble", ("mst", "inu")
        if in_arch(u, v, 3.6, 1, 6.4) and v <= 9: return "gold", None
        if v > 10: return ("e_" + c if c and a in (0, 1, 2) and False else "marble" if a > hw - 1.2 or v == 13 else "quartz"), None
        return "marble", ("qpil" if a > hw - .9 and v < 9 else "marble" if a > hw - .9 else None)
    R.round(RI, 8, inner, W, phase=22.5, out=-1)
    # ---------------------------------------------------------------- dome: seven rings of coffers, one colour each, open eye at the top
    def coffer(R0, glow):
        def f(x, h, z):
            q = hy(x, z); e = math.degrees(math.atan2(h - W, q)); t = ang(x, z)
            if q < 4.4: return None
            if q < 5.6: return "gold"
            row = (e - 3) / 8.9; j = int(row); n = 24 if j < 4 else 16 if j < 6 else 12; c = (t / (360 / n)) % 1
            if row < 0 or j > 6: return "marble"
            if .22 < row - j < .86 and .24 < c < .80: return glow + SEVEN[j]
            return "marble"
        return f
    R.shell(ell(0, W, 0, RO, 18.4), (-20, 20, W + 1, W + 19, -20, 20), coffer(RO, "g_"))
    R.shell(ell(0, W, 0, RI + .6, 17), (-20, 20, W + 1, W + 18, -20, 20), coffer(RI, "e_"), over=False)
    for r, h in ((20, W + 1), (19.4, W + 2), (18.8, W + 4)): R.disc(r + .3, h, "marble", r0=r - .9, over=False)
    # the lens over the eye
    R.disc(5.4, 33, "gold", r0=4.4)
    for i in range(4):
        x, z = polar(4.6, 45 + 90 * i); [R.put(x, h, z, "gold") for h in range(33, 37)]
    R.disc(4.9, 36, "gold", r0=3.7); R.disc(3.7, 36, "g_white"); R.disc(2.4, 37, "clear"); R.disc(2.4, 35, "clear"); R.disc(1.2, 36, "e_white"); R.disc(.6, 37, "e_white")
    # ---------------------------------------------------------------- apse for the leacher
    def aw(u, v, hw, i):
        a = abs(u); c = SEVEN[(i * 7) // 14 % 7]
        if v == 0: return "basalt", "basalt"
        if v == 9: return "marble", "marble"
        if v == 8: return "marble", ("mst", "inu")
        if a > hw - .7: return "marble", "qpil"
        return (("e_" if v % 2 else "g_") + "lime" if in_arch(u, v, .7, 3, 6) else "quartz"), None
    tmp = Hall("tmp", "tmp"); tmp.round(10, 14, aw, 9, cz=AZ); tmp.shell(ell(0, 9, AZ, 10, 9), (-11, 11, 10, 19, AZ - 11, AZ + 11), domekey((0, 9, AZ), 12, "gold", "marble", rings=(1, 5), w=.5, eye=1.4, eyek="e_lime", alt=lambda x, h, z, i: "g_lime" if (h + i) % 3 == 0 else "marble"))
    tmp.disc(11, 9, "marble", 0, AZ, r0=9.4)
    for (x, h, z), v in tmp.c.items():
        if hy(x, z) > RO + .4: R.c[(x, h, z)] = v
    for x in range(-6, 7):                                                                    # wide arch between the two rooms
        for z in range(-21, -14):
            for h in range(1, 11):
                if in_arch(x, h, 5, 1, 5) and hy(x, z) > 15.6 and z > -20.5: R.rm(x, h, z)
                elif in_arch(x, h, 6, 1, 5) and RI - .5 < hy(x, z) <= RO + 1.5: R.put(x, h, z, "gold" if hy(x, z) < RI + .6 or hy(x, z) > RO + .4 else "marble")
    # ---------------------------------------------------------------- the block between porch and drum, and the porch
    X1 = 15
    for x in range(-X1, X1 + 1):
        for z in range(12, 24):
            if hy(x, z) <= RO + .5: continue
            for h in range(1, W + 3):
                e = abs(x) == X1 or z == 23
                if not e and h != W + 2: continue
                slit = abs(x) == X1 and z in (17, 20) and 3 <= h <= 7 or z == 23 and abs(x) in (7, 13) and 3 <= h <= 7
                R.put(x, h, z, "basalt" if h == 1 else "marble" if h in (10, W, W + 2) or abs(x) == X1 and z in (23, 18, 19, 15, 16, 21, 22) else "gold" if h == W + 1 and x % 2 else ("e_" if h % 2 else "g_") + ("purple" if x < 0 else "red") if slit else "quartz")
            R.put(x, G, z, "basalt", over=False)
    CX = (4, 10, 16)
    for s in (-1, 1):
        for x in CX: R.column(s * x, 32, 1, 12, k="qpil", r=1, base="basalt", cap="marble")
        for x in (10, 16): R.column(s * x, 27, 1, 12, k="qpil", r=1, base="basalt", cap="marble")
    top = lambda x: 23 - abs(x) * .47                                                          # roof line of the gable
    for x in range(-19, 20):
        for z in range(22, 35):
            if abs(x) <= 18 and z <= 33:
                R.put(x, 13, z, "marble" if z in (33, 22) or abs(x) == 18 or x % 6 == 1 and z % 5 == 0 else "quartz")
                if z in (32, 33) or abs(x) in (17, 18): R.put(x, 14, z, "marble")
            t = top(x); hh = int(math.floor(t))
            if hh >= 14: R.put(x, hh, z, "marble" if z < 34 else "gold"); R.put(x, hh - 1, z, "marble") if hh - 1 > 14 else None
            if abs(x) <= 18 and z == 34: R.put(x, 14, z, "marble"); R.put(x, 13, z, "mst", "nu")
    for x in range(-18, 19):                                                                   # white light comes in at the peak and leaves as seven colours
        for h in range(15, 24):
            if h >= math.floor(top(x)) - 1: continue
            t = math.degrees(math.atan2(x, 24.2 - h)); j = int((t + 68) // 19.5); e = ((t + 68) % 19.5)
            if h >= 20 and abs(x) <= 22 - h: k = "e_white"
            elif 0 <= j < 7: k = "marble" if e * math.pi / 180 * hy(x, 24.2 - h) < .55 and h < 19 else ("e_" if (x + h) % 3 else "g_") + SEVEN[j]
            else: k = "marble"
            R.put(x, h, 33, k)
    for z in range(22, 34): R.put(0, 23, z, "gold")
    for x in range(-18, 19): R.put(x, 24 - 0, 33, "gold") if x == 0 else None
    for x in (-13, -7, 0, 7, 13): R.put(x, 12, 29, "light"); R.put(x, 12, 25, "light")
    # way in: a tall bronze door frame through both walls
    for x in range(-4, 5):
        for z in range(13, 24):
            for h in range(1, 12):
                if abs(x) <= 3 and h <= 8: R.rm(x, h, z)
                elif z > 14 and (hy(x, z) > RI - .6): R.put(x, h, z, "bronze" if z in (23, 19) and (abs(x) == 4 or h == 9) else "marble") if h <= 9 else None
    for z in (17, 20, 22):
        for x in (-3, 3): pass
    # ---------------------------------------------------------------- inside: ring walk, seven baths, seven falls, seven rays from one prism
    def floor(x, z):
        d = hy(x, z); s = sec(x, z); u = abs(off(x, z))
        if d <= 5.2: return "marble" if d > 4.3 else None
        if s == 0 and u <= 3.4 and d < 14: return "marble" if u > 1.5 else None
        if d <= 13.2 and d > 5.2:
            edge = min(d - 5.2, 13.2 - d, d * math.radians(22.5) - u - 1.0)
            if edge < 0: return "basalt"
            return "marble" if edge < 1 else "pool"
        if d <= 16.6: return "marble" if d < 14.2 or d > 15.8 else "basalt"
        return None
    POOL = set()
    for x in range(-17, 18):
        for z in range(-17, 18):
            k = floor(x, z)
            if k == "pool": POOL.add((x, z)); s = sec(x, z); R.put(x, 0, z, "water"); R.put(x, -1, z, ("e_" if (x + z) % 2 == 0 else "g_") + SEVEN[s - 1])
            elif k: R.put(x, 0, z, k)
    for s in range(1, 8):
        c = SEVEN[s - 1]; t = math.radians(45 * s); ux, uz = math.sin(t), math.cos(t); px, pz = uz, -ux
        if s != 4:
            for x in range(-19, 20):                                                         # a fall of coloured light in every niche
                for z in range(-19, 20):
                    d = hy(x, z); u = x * px + z * pz
                    if x * ux + z * uz <= 0 or not (RI + .5 < d <= RO - .5) or abs(u) > 3.4: continue
                    for h in range(1, 10): R.put(x, h, z, ("e_" if (round(u) * 3 + h) % 4 < 2 else "g_") + c)
            for q in range(13, 18): R.put(q * ux, 0, q * uz, "e_" + c)
        for i in range(60):                                                                    # the ray
            f = i / 59; r = 3.4 + (13.8 if s != 4 else 13.4) * f; R.put(r * ux, 14 - 4.6 * f, r * uz, "e_" + c, over=False)
        for q in ((9.4),):
            x, z = round(q * ux), round(q * uz); R.put(x, 1, z, "e_" + c) if False else None
    for x in range(-5, 6):                                                                     # the prism, hanging in the beam
        for h in range(11, 19):
            for z in range(-2, 3):
                w = (18.4 - h) * .62
                if abs(x) > w: continue
                e = abs(x) > w - 1 or h == 11; R.put(x, h, z, "e_white" if e and abs(z) == 2 else "clear" if e or abs(z) == 2 else None) if e or abs(z) == 2 else None
    for h in range(3, 33):                                                                     # the beam
        R.put(0, h, 0, "e_white" if h % 3 else "vibgl")
        if h > 18 or h < 11:
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if h > 18 or h > 5: R.put(a, h, b, "g_white" if h % 2 else "clear", over=False)
    from r_f import lightwell
    R.embed(lightwell(), keep=lambda x, h, z: h == 0 and hy(x, z) <= 4.3); R.marks.get("services", []).clear(); R.ghost.clear()
    R.serv(-10, 19, "s"); R.pipe([(0, 0, 0), (0, -2, 0), (0, -2, 18), (-10, -2, 18), (-10, -2, 19), (-10, 0, 19)], "power")
    # leacher on an island in a hot spring
    for x in range(-9, 10):
        for z in range(-30, -16):
            d = hy(x, z + 21); a = hy(x, z - AZ)
            if a > 9.4 or hy(x, z) < 16.6: continue
            R.put(x, 0, z, "marble" if a > 8.4 else "basalt")
            if 2.9 < d <= 7.0 and not (abs(x) <= 1 and z > -21) and not (abs(x) <= 2 and z < -23) and a <= 8.2:
                k = "blue" if d < 4.0 else "lblue" if d < 4.9 else "lime" if d < 5.6 else "yellow" if d < 6.3 else "orange"; R.put(x, 0, z, "water"); R.put(x, -1, z, ("e_" if (x + z) % 2 else "g_") + k)
    R.machine("ore_leacher", 0, -20, 1, "s"); R.put(0, 4, -21, "rod", "u"); R.serv(0, -28, "s"); R.wires(0, -21, 0, -28, 1, ("power", "acid", "me"))
    for x, z in ((-7, -19), (7, -19)): R.put(x, 1, z, "marble"); R.put(x, 2, z, "warm")
    # ---------------------------------------------------------------- gallery round the hall, stairs beside the way in
    for x in range(-17, 18):
        for z in range(-17, 18):
            d = hy(x, z)
            if 13.4 < d <= 16.6: R.put(x, G, z, "marble" if d < 14.4 else "basalt"); (R.put(x, G + 1, z, "mwall" if int(ang(x, z) / 5) % 3 else "marble") if d < 14.4 else None)
    for s in (-1, 1):                                                                          # rooms left and right of the way in
        for z in range(15, 23):
            for h in range(1, G):
                if hy(s * 4, z) > RO: R.put(s * 4, h, z, "marble" if h > 8 or True else "quartz")
        for z in (20, 21): [R.rm(s * 4, h, z) for h in (1, 2, 3)]
        for x in range(5, X1):
            for z in range(12, 23):
                if hy(x, z) > RO + .5: R.put(s * x, G, z, "basalt")
    R.flight(20, 21, 5, "e", 1, G, body="basalt", cheek=None)
    for x in range(5, 15):
        for z in (19, 22): R.put(x, G + 1, z, "mwall", over=False) if x < 15 and z == 19 and x > 8 and x < 15 else None
    for x in range(9, 15): R.put(x, G + 1, 19, None); R.put(x, G + 1, 19, "mwall") if x < 14 else None
    R.cut(13.5, 19, 11.2, 11.2, G, w=1.3, floor="marble")
    for x in (-13, -9, -6, 6, 9, 13): R.put(x, G - 1, 18 if abs(x) > 8 else 20, "warm", over=False); R.put(x, W + 1, 18, "warm", over=False)
    for i in range(16):
        x, z = polar(15.6, 22.5 * i + 11.25); R.put(x, G - 1, z, "warm", over=False)
    for i in range(24):
        x, z = polar(16.6, 15 * i + 7.5); R.put(x, W, z, "light", over=False)
    # ---------------------------------------------------------------- forecourt: a rainbow of flowers beside the way in
    FL = [("my_red", "gl_red"), ("my_ora", "gl_ora"), ("my_yel", "gl_yel"), ("my_lim", "gl_lim"), ("my_cya", "gl_cya"), ("gl_lbl", "gl_lbl"), ("my_pur", "gl_pur")]
    for s in (-1, 1):
        for i in range(7):
            for x in range(4, 13):
                z = 38 + i
                if x in (4, 12): R.put(s * x, 0, z, "marble"); continue
                R.put(s * x, 0, z, "grass"); R.put(s * x, 1, z, FL[i][(x + i) % 2] if x not in (5, 11) else "hedge")
        for x in range(4, 13): R.put(s * x, 0, 37, "marble"); R.put(s * x, 0, 45, "marble")
        for z in (37, 45): R.lamppost(s * 3, z, post="mwall", lamp="light")
    R.path((0, 47), (0, 6), "g_white")
    R.marks["doors"] = [(0, 33, "s")]; R.marks["start"] = (0, 46); R.marks["pins"] = [[0, 38, 0, "Lens"], [0, 19, 0, "Prism"], [0, 19, -21, "Hot spring"], [0, 25, 33, "White light in, seven colours out"]]
    R.body = lambda x, z: hy(x, z) <= 20.4 or hy(x, z - AZ) <= 11.4 or abs(x) <= 19 and 12 <= z <= 34
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-50, 38, 88), at=(1, 11, 9), fov=44, sun=.8, env=.65, ex=1.2), dict(n="front", pos=(0, 14, 92), at=(0, 15, 0), fov=40, sun=.7, env=.6, ex=1.2), dict(n="high", pos=(-10, 13.4, 10.5), at=(2, 11, -5), fov=92, sun=.5, env=.5, ex=1.35),
              dict(n="back", pos=(46, 40, -62), at=(0, 12, -2), fov=44, sun=.8, env=.65, ex=1.2), dict(n="in", pos=(1.5, 3, 15.5), at=(-1, 9, -6), fov=92, sun=.5, env=.5, ex=1.35), dict(n="cut", pos=(-44, 44, 44), at=(0, 10, 0), fov=46, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: x < 0 and h > 0 and z > -8),
              dict(n="spring", pos=(5, 4, -13), at=(-1, 4, -24), fov=88, sun=.5, env=.5, ex=1.35)]
    return R
