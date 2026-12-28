from arch import *


def palace():
    R = Hall("gb09-palace-of-winds", "Air Separation Plant", name="The Palace of Winds"); rg = R.rg
    P, WH = "t_pink", "marble"; H = 7
    zf = lambda i: [0, 1, 3, 6, 10][min(4, abs(i))]                                              # the front steps forward toward both ends, like open arms
    zb = lambda i: [-9, -9, -6, -6, -2][min(4, abs(i))]                                          # the back wall
    EXT = [4, 4, 3, 2, 1]                                                                      # bays left and right of the middle, storey by storey
    ib = lambda x: int(math.floor((abs(x) + 3) / 6)) * (1 if x >= 0 else -1) if abs(x) % 6 != 3 else int((abs(x) - 3) / 6) * (1 if x >= 0 else -1)
    drum = lambda x, z: math.hypot(x, z + 9)
    # what the air is made of, in windows: 25 nitrogen, 7 oxygen, 1 argon
    def gas(s, i): return ("e_blue", "g_blue") if s < 3 else ("e_lblue", "g_lblue") if s == 3 or i else ("e_magenta", "g_magenta")
    def inside(x, z, s, e=0):
        i = ib(x); n = EXT[s]
        if drum(x, z) <= 9.5 - e and s < 4: return True
        if abs(x) > 6 * n + 3 - e: return False
        return zb(i) + e <= z <= zf(i) - e if abs(i) >= 2 else -9 <= z <= zf(i) - e
    # ---------------------------------------------------------------- plaza, pools, garden
    for x in range(-31, 32):
        for z in range(-22, 34):
            d = math.hypot(x, z - 14); f = drum(x, z)
            if inside(x, z, 0): k = "basalt"
            elif math.hypot(x / 28, (z - 10) / 24) <= 1 and z > -2 or f <= 12.5 or (abs(x) <= 31 and z > -2 and z <= 12 and abs(x) >= 22 and d < 33): k = "marble" if 11.5 < f <= 12.5 and z < -8 else "basalt"
            else: continue
            R.put(x, 0, z, k)
    for x in range(-31, 32):
        for z in range(-22, 36):
            if R.get(x, 0, z) == "basalt" and not inside(x, z, 0) and any(R.get(x + a, 0, z + b) is None for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): R.put(x, 0, z, "marble")
    for s in (-1, 1):                                                                         # two pools shaped like drops the wind pushes along, and beds round them
        W = lambda x, z, e=0: (math.hypot((x * s - 13) / (6.5 - e), (z - 18) / (8.0 - e)) <= 1 or (6 + e <= x * s <= 13 and 10 + e <= z <= 18 and math.hypot(x * s - 13, z - 18) <= 11 - e and x * s - 6 + z - 10 > 5))
        R.pool(lambda x, z: W(x, z, 1), (-24, 24, 6, 30), bed="prism", lights=4)
        for i in range(4): R.jet(s * (11 + (i % 2) * 4), 14 + i * 3, 0, [6, 4, 5, 3][i], "g_lblue", "e_lblue")
        for x in range(-3, 4):
            for z in range(-3, 4):
                if math.hypot(x, z) <= 3.2: R.put(s * 22 + x, 0, 21 + z, "marble" if math.hypot(x, z) > 2.4 else "grass"); (R.put(s * 22 + x, 1, 21 + z, rg.choice(["my_pin", "my_cya", "gl_pur", "fern"])) if math.hypot(x, z) <= 2.4 else None)
        R.rm(s * 22, 1, 21)                                                                    # a big pinwheel on a gold post
        for h in range(1, 9): R.put(s * 22, h, 21, "marble" if h < 3 else "gold")
        for a in range(-6, 7):
            for b in range(-6, 7):
                d = math.hypot(a, b); t = (math.degrees(math.atan2(a, b)) % 360) / 45; j = int(t); q = t - j
                if d <= 1.1: R.put(s * 22 + a, 10 + b, 22, "gold"); continue
                if d <= 5.6 and q <= .62 + .1 * (d < 3) and d <= 5.8 - 2.0 * q: R.put(s * 22 + a, 10 + b, 22, [("c_pink", "e_lblue"), ("marble", "c_pink")][j % 2][int(q > .34)] if s > 0 else [("c_pink", "e_lblue"), ("marble", "c_pink")][j % 2][int(q > .34)])
        R.put(s * 22, 9, 21, "gold"); R.put(s * 22, 10, 21, "gold"); R.put(s * 22, 10, 23, "light")
    # ---------------------------------------------------------------- floors
    lane = lambda s: -5 if s % 2 == 0 else -3                                                    # two stair lanes take turns, so nobody bumps a head
    for s in range(1, 6):
        for x in range(-28, 29):
            for z in range(-19, 11):
                if not inside(x, z, s - 1): continue
                e = not inside(x, z, s - 1, 1)
                if abs(x) <= 5 and -18 <= z <= -4 and drum(x, z) <= 8.6 and s < 5 or (s == 4 and drum(x, z) <= 8.6 and z < -4 and abs(x) <= 5): continue
                if s == 5 and drum(x, z) <= 9.5 and z < -4: continue
                R.put(x, H * s, z, "marble" if e or (abs(x) == 6 and z < -3) or (z == -3 and abs(x) <= 6) else "basalt")
    # ---------------------------------------------------------------- the front: 33 bay windows with lattice, sun hoods and little domes
    for s, n in enumerate(EXT):
        h0 = H * s
        for i in range(-n, n + 1):
            cx, f = 6 * i, zf(i); e, g = gas(s, i)
            for u in range(-3, 4):
                pier = abs(u) == 3
                for h in range(0 if s == 0 else 1, H + 1):
                    x = cx + u
                    if pier: k = WH if h in (H, 0) else "basalt" if s == 0 and h == 1 else "gold" if h == H - 1 else "t_white" if h in (3, 4) else P
                    elif h <= 4: continue
                    else: k = WH if h == H else P
                    R.put(x, h0 + h, f, k)
                if pier: R.put(cx + u, h0 + H, f + 1, "mst", "nu", over=False); R.put(cx + u, h0 + 5, f + 1, "gold" if False else "mst", "nu", over=False)
                if pier and s and not (abs(i) == 0): R.put(cx + u, h0 + 1, f + 1, "mwall", over=False)
            for sd in (-1, 1):                                                                # the small side walls where the front steps
                f2 = zf(i + sd)
                if abs(i + sd) <= n and f2 > f:
                    for z in range(f, f2 + 1):
                        for h in range(1, H + 1): R.put(cx + sd * 3, h0 + h, z, WH if h in (H,) else "basalt" if h0 + h == 1 else P)
            if i == 0 and s < 2: continue
            o = [(u, 2) for u in (-1, 0, 1)] + [(-2, 1), (2, 1)]
            for u, w in o:
                x, z = cx + u, f + w; c = abs(u) == 2
                R.put(x, h0, z, "marble" if s == 0 else "mst", None if s == 0 else ("nu" if not c else ("w" if u > 0 else "e") + "u"))
                R.put(x, h0 + 1, z, "gold" if u == 0 else P)
                for h in (2, 3): R.put(x, h0 + h, z, "qpil" if c else e if (u + h) % 2 == 0 else g)
                R.put(x, h0 + 4, z, WH if c else P if u else e)
                R.put(x, h0 + 5, z, WH)
            for u in (-1, 0, 1): R.put(cx + u, h0, f + 1, "basalt"); R.put(cx + u, h0 + 5, f + 1, WH); 
            for u, w, fc in ((-1, 3, "n"), (0, 3, "n"), (1, 3, "n"), (-2, 2, "e"), (2, 2, "w"), (-3, 1, "e"), (3, 1, "w")): R.put(cx + u, h0 + 5, f + w, "mst", fc, over=False)
            for u, w in ((-1, 1), (0, 1), (1, 1), (0, 2), (-2, 1), (2, 1), (-1, 2), (1, 2)): R.put(cx + u, h0 + 6, f + w, P if u else "gold" if w == 2 else P)
            if s == n or s == 4 or abs(i) > EXT[min(4, s + 1)]: R.put(cx, h0 + 7, f + 1, "gold")
    # ---------------------------------------------------------------- end walls and back walls
    def back(u, v, hw, i):
        a = abs(u); win = in_arch(u, v, .9, 2, 3); fr = not win and in_arch(u, v, 1.9, 2, 3)
        if v == 0: return None, None
        if v == H: return WH, ("mst", "inu")
        if a > hw - .6: return P, WH if v < H - 1 else "gold"
        if win: return "g_pink" if (v + int(u + 5)) % 2 else "e_pink", None
        return WH if fr else P, ("msl", "t") if v == 1 and a <= 1.5 else None
    for s, n in enumerate(EXT):
        h0 = H * s
        for i in range(-n, n + 1):
            if abs(i) < 2: continue
            R.wall("x", zb(i), 6 * i - 3, 6 * i + 3, -1, 1, back, H, h0)
        for i in range(2, n + 1):                                                             # steps in the back
            for sd in (-1, 1):
                for z in (range(zb(i - 1), zb(i) + 1) if zb(i - 1) != zb(i) else ()):
                    for h in range(1, H + 1): R.put(sd * (6 * i - 3), h0 + h, z, WH if h == H else P, over=i > 2)
        x1 = 6 * n + 3
        for sd in (-1, 1):
            if s < 4: R.wall("z", sd * x1, zb(n), zf(n), sd, 2, back, H, h0)
    # the crown storey: closed at the back, doors to the high terraces
    for x in range(-9, 10):
        for h in range(29, 36):
            for z in (-3,):
                a = (abs(x) + 1) % 6
                R.put(x, h, z, WH if h in (35,) or abs(x) == 9 else "g_magenta" if in_arch(abs(x) - 6 * round(abs(x) / 6), h, 1.4, 30, 31) else P)
    for sd in (-1, 1):
        for z in range(-3, 2):
            for h in range(29, 36): R.put(sd * 9, h, z, WH if h == 35 or z in (-3, 1) else P)
        for z in (-1, 0):
            for h in (29, 30, 31): R.rm(sd * 9, h, z)
        for z in (-3, 1): R.put(sd * 10, 35, z, "mst", ("w" if sd > 0 else "e") + "u", over=False)
    # ---------------------------------------------------------------- round tower behind: tall lights in the three colours, glass dome
    def tower(u, v, hw, i):
        a = abs(u)
        if v == 0: return "basalt", "marble"
        if v % H == 0: return WH, ("mst", "inu")
        if a > hw - .8: return P, WH if v % H != H - 1 else "gold"
        if a > 1.35: return P, None
        if v in (1, 27): return WH, None
        return ("e_blue" if i % 3 == 0 else "e_lblue" if i % 3 == 1 else "e_magenta") if (v + i * 2) % 5 < 2 else ("g_blue" if i % 3 == 0 else "g_lblue" if i % 3 == 1 else "g_magenta"), None
    keep = dict(R.c); R.round(9, 12, tower, 28, 0, 0, -9)
    for p in list(R.c):
        if p[2] > -9 and p not in keep: del R.c[p]
        elif p[2] > -9 and p in keep: R.c[p] = keep[p]
    dk = domekey((0, 28, -9), 12, "gold", "g_lblue", rings=(1, 6), ring=WH, w=.5, eye=1.6, eyek="e_white", alt=lambda x, h, z, i: [("g_blue", "e_blue"), ("g_lblue", "e_lblue"), ("g_magenta", "e_magenta")][i % 3][h % 3 == 0])
    R.shell(ell(0, 28, -9, 9, 9), (-10, 10, 29, 37, -19, 1), lambda x, h, z: dk(x, h, z) if z < -3 else None)
    R.disc(9.9, 28, WH, 0, -9, r0=8.6)
    # ---------------------------------------------------------------- kiosks on the terraces, domes on the crown
    def chhatri(cx, h, cz, r, col=4):
        for a in (-r, r):
            for b in (-r, r):
                for q in range(1, col + 1): R.put(cx + a, h + q, cz + b, WH if q in (1, col) else "qpil")
        for a in range(-r - 1, r + 2):
            for b in range(-r - 1, r + 2):
                e = max(abs(a), abs(b)); c = abs(a) == abs(b) == r + 1
                if c: continue
                if e == r + 1: R.put(cx + a, h + col + 1, cz + b, "mst", OPP[side(a, b)])
                else: R.put(cx + a, h + col + 1, cz + b, WH)
        R.solid(ell(cx, h + col + 1, cz, r + .3, r + .6), (cx - r - 1, cx + r + 1, h + col + 2, h + col + r + 3, cz - r - 1, cz + r + 1), lambda x, y, z: P if y == h + col + 2 else WH)
        R.put(cx, h + col + r + 2, cz, "gold"); R.put(cx, h + col, cz, "warm")
    for s, i in ((2, 4), (3, 3), (4, 2)):
        for sd in (-1, 1): chhatri(sd * 6 * i, H * s, zf(i) - (5 if i != 2 else 7), 2 if i > 2 else 1, 4 if i > 2 else 3)
    for i in (-1, 0, 1):
        r = 3 if i == 0 else 2; R.solid(ell(6 * i, 35, zf(i) - 1.5, r + .3, r + .8), (6 * i - 4, 6 * i + 4, 36, 40, -6, 5), lambda x, y, z: "gold" if y == 36 and False else P if (x - 6 * i) % 2 and y < 36 + r else WH)
        R.put(6 * i, 36 + r + (1 if i == 0 else 0), round(zf(i) - 1.5), "gold")
    for s, n in enumerate(EXT[:4]):                                                             # balustrades on every terrace
        m = EXT[s + 1]
        if m == n: continue
        h = H * (s + 1) + 1
        for sd in (-1, 1):
            for x in range(6 * m + 4, 6 * n + 4):
                i = round(x / 6) if x % 6 != 3 else (x - 3) // 6
                for z in (zf(i), zb(i)): R.put(sd * x, h, z, "mwall" if x % 6 != 3 else "marble"); R.put(sd * x, h + 1, z, "light") if x % 6 == 3 else None
            for z in range(zb(n), zf(n) + 1): R.put(sd * (6 * n + 3), h, z, "mwall" if z % 3 else "marble")
    # ---------------------------------------------------------------- the gate: one tall cusped arch over two storeys
    for x in range(-5, 6):
        for h in range(0, 16):
            for z in range(0, 5):
                a = abs(x); op = a <= 2 and h <= 8 and not (a == 2 and h >= 7) or (a == 0 and h == 9)
                if op and h: R.rm(x, h, z); continue
                if z < 4 and not (a == 5 or h in (0, 15) or (a == 3 and h <= 9) or (h == 10 and a <= 3)): continue
                isop = lambda a, h: a <= 2 and h <= 8 and not (a == 2 and h >= 7) or (a == 0 and h == 9)
                fr = any(isop(abs(x + q), h + w) for q in (-1, 0, 1) for w in (-1, 0, 1))
                k = "basalt" if h <= 1 and a > 2 else WH if a == 5 or h in (15, 11) else "gold" if fr or h == 14 and a % 2 == 0 else "e_lblue" if (h == 13 and a in (0, 2, 4)) else P
                R.put(x, h, z, k)
    for x in range(-6, 7): R.put(x, 15, 5, "mst", "nu") if abs(x) < 6 else None; R.put(x, 16, 4, "mwall" if x % 3 else "marble") if abs(x) < 6 else None
    for x in range(-4, 5):
        for z in range(1, 4): R.put(x, 15, z, "basalt")
    for s in (-1, 1): R.put(s * 5, 16, 4, "marble"); R.put(s * 5, 17, 4, "light"); [R.put(s * 5, 16, z, "mwall") for z in (1, 2, 3)]
    for x in range(-2, 3):
        for h in range(15 if False else 16, 20): [R.rm(x, h, z) for z in (0, 1, 2) if abs(x) <= 1 and h <= 18]
    for x in range(-1, 2):
        for h in (15, 16, 17, 18): pass
    # ---------------------------------------------------------------- inside: the tall well with the plant and three ribbons of wind
    R.mosaic(lambda x, z: None if drum(x, z) > 8.5 or drum(x, z) < 3 else [("g_blue"), ("g_lblue"), ("g_magenta"), "marble"][int((math.degrees(math.atan2(x, z + 9)) + drum(x, z) * 16) % 360 // 30) % 4] if 3.6 < drum(x, z) <= 7.6 else "marble", (-9, 9, -18, 0))
    R.machine("air_separation_plant", 0, -8, 1, "s")
    for j, (e, g, w) in enumerate((("e_blue", "g_blue", 1), ("e_lblue", "g_lblue", 0), ("e_magenta", "g_magenta", 0))):
        for q in range(0, 1500):
            h = 5 + q * .021; t = math.radians(120 * j + q * .46); r = min(3.9 + .6 * math.sin(q * .006), 1.2 + (h - 5) * .75, 1 + (37 - h) * .8)
            if h > 36: break
            for k in range(w + 1): R.put(round(r * math.sin(t)), round(h) + k, round(-9.5 + r * math.cos(t)), e if q % 60 < 20 else g, over=False)
    for s in range(0, 4):                                                                      # thin columns, rails and lamps round the well
        h0 = H * s
        for x, z in ((-6, -4), (6, -4), (-6, -9), (6, -9)):
            for h in range(1, H): R.put(x, h0 + h, z, "gold" if h in (1, H - 1) else "qpil")
        if s:
            for x in range(-5, 6): R.put(x, h0 + 1, -3, "mwall" if x else "light")
            for z in range(-14, -3):
                for x in (-6, 6):
                    if R.get(x, h0, z) and drum(x, z) <= 8.6: R.put(x, h0 + 1, z, "mwall", over=False)
        for x, z in ((-3, -1), (3, -1), (-7, -6), (7, -6), (-12, 0), (12, 0), (-18, 3), (18, 3), (-24, 6), (24, 6), (-18, -1), (18, -1), (-24, 3), (24, 3)):
            if R.get(x, h0 + H, z) and abs(x) <= 6 * EXT[s] + 3: R.put(x, h0 + H - 1, z, "warm", over=False)
    # stairs: each side has a flight per storey, in two lanes that take turns; the last one climbs outward to the high terrace
    for s in range(0, 4):
        h0 = H * s; z0 = lane(s)
        for sd in (-1, 1):
            X = [sd * (15 - q) for q in range(H)] if s < 3 else [sd * (8 + q) for q in range(H)]; up = ("w" if sd > 0 else "e") if s < 3 else ("e" if sd > 0 else "w")
            for q, x in enumerate(X):
                for z in (z0, z0 + 1):
                    R.put(x, h0 + 1 + q, z, "mst", up)
                    for h in range(1, q + 1): R.put(x, h0 + h, z, "marble")
                    for h in range(h0 + q + 2, h0 + q + 6): R.rm(x, h, z)
            gap = [x for x in X if R.get(x, h0 + H, z0) is None]
            for x in gap:
                for z in (z0 - 1, z0 + 2):
                    if R.get(x, h0 + H, z): R.put(x, h0 + H + 1, z, "mwall", over=False)
            x = max(gap, key=abs) + sd if s < 3 else min(gap, key=abs) - sd
            for z in (z0, z0 + 1): R.put(x, h0 + H + 1, z, "mwall", over=False) if R.get(x, h0 + H, z) else None
            if s < 3:
                for z in (z0, z0 + 1): [R.rm(sd * 9, h0 + H + q, z) for q in (1, 2, 3)]
    for sd in (-1, 1):                                                                        # doors from the storeys to their terraces
        for h0, x, zs in ((14, 21, (1, 2)), (21, 15, (0, 1))):
            for z in zs: [R.rm(sd * x, h0 + q, z) for q in (1, 2, 3)]
    R.serv(-6, -13, "e") if False else R.serv(0, -16, "s"); R.wires(0, -9, 0, -16, 1, ("power", "n2", "o2"))
    R.path((0, 34), (0, -2), "g_lblue")
    for z in (9, 15, 21, 27):
        for s in (-1, 1): R.lamppost(s * 4, z, post="mwall", lamp="light")
    R.marks["doors"] = [(0, 4, "s")]; R.marks["start"] = (0, 32); R.marks["pins"] = [[0, 38, -9, "Wind tower"], [-12, 12, 4, "Nitrogen windows"], [9, 27, 6, "Oxygen windows"], [0, 34, 4, "Argon window"]]
    R.body = lambda x, z: inside(x, z, 0) or drum(x, z) <= 10.6 or (abs(x) <= 30 and z <= 13 and z >= zf(ib(x)) and z <= zf(ib(x)) + 4)
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-48, 32, 74), at=(0, 15, 4), fov=44, sun=.8, env=.7, ex=1.2), dict(n="front", pos=(0, 20, 86), at=(0, 17, 0), fov=44, sun=.7, env=.6, ex=1.2), dict(n="close", pos=(-13, 14, 32), at=(-6, 17, 0), fov=60, sun=.8, env=.65, ex=1.2),
              dict(n="in", pos=(-4, 9.7, -2), at=(1.5, 15, -14), fov=88, sun=.5, env=.5, ex=1.4), dict(n="back", pos=(44, 34, -66), at=(0, 16, -4), fov=44, sun=.8, env=.7, ex=1.2), dict(n="hall", pos=(0, 3, 4), at=(0, 12, -12), fov=84, sun=.5, env=.5, ex=1.4),
              dict(n="cut", pos=(-44, 44, 50), at=(0, 13, 0), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: x < -1 and z > -9 and h > 0 and False or (h > 0 and z >= zf(ib(x)) - 1))]
    return R
