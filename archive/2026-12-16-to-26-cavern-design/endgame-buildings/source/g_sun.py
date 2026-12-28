from arch import *


def colosseum():
    R = Hall("gb13-sun-colosseum", "Draconic Energy Core, tier 8", name="The Sun Colosseum"); rg = R.rg
    hy = math.hypot; ang = lambda x, z: math.degrees(math.atan2(x, z)) % 360; F = 7; N = 32
    away = lambda t: abs((t + 180) % 360 - 180)                                                 # degrees away from the front
    def tiers(t):                                                                             # the ring climbs in four steps from the front to the back
        a = away(t); return 1 if a < 39.4 else 2 if a < 67.5 else 3 if a < 101.2 else 4
    bay = lambda t: int(((t + 180 / N) % 360) // (360 / N))
    lev = lambda t: tiers(bay(t) * 360 / N)
    # ---------------------------------------------------------------- ground: arena, ring, apron with sun rays
    for x in range(-33, 34):
        for z in range(-33, 46):
            d = hy(x, z); t = ang(x, z)
            if d <= 29.6: k = "basalt"
            elif d <= 32.6: k = "marble" if d > 31.6 else "gold" if int((t + 2.8125) // 5.625) % 2 == 0 and d < 30.7 else "basalt"
            elif abs(x) <= 13 and z <= 44 and z > 20: k = "marble" if abs(x) == 13 or z == 44 else "basalt"
            else: continue
            R.put(x, 0, z, k)
    # ---------------------------------------------------------------- outer wall: three orders of columns and a closed top storey
    CAP = ["marble", "gold", "copper", "gold"]
    def order(s):
        def f(u, v, hw, i):
            t = i * 360 / N; top = lev(t)
            if s >= top: return None, None
            a = abs(u); p = a > hw - .75
            if v == 0: return ("basalt", "marble") if s == 0 else (None, None)
            if v == F: return "marble", "marble"
            if v == F - 1: return "marble", ("mst", "inu") if not p else CAP[s]
            if s == 3:                                                                         # top storey: small lit windows and gold shields in turn
                if p: return "marble", "qpil"
                if i % 2 and a < .6 and v in (2, 3, 4): return "e_orange" if v != 3 else "e_yellow", None
                if i % 2 == 0 and a < 1.6 and 2 <= v <= 4 and a + abs(v - 3) < 2.2: return "marble", "gold" if a + abs(v - 3) < 1.2 else "copper"
                return "quartz", None
            if p: return "marble", ("marble" if v in (1,) else "qpil")
            if in_arch(u, v, 1.35, 1, 3.4): return (("e_orange" if a < .8 else "e_yellow") if v >= 4 else None), None      # every arch has a glowing half moon
            return "marble" if in_arch(u, v, 2.35, 1, 3.4) else "quartz", ("gold" if v == F - 2 and a < .6 else None)
        return f
    for s in range(4): R.round(28, N, order(s), F, h0=F * s, phase=180 / N)
    # floors of the ring walks, inner wall with openings, balustrades where a storey ends
    for x in range(-30, 31):
        for z in range(-30, 31):
            d = hy(x, z); t = ang(x, z); T = lev(t)
            if 23.5 < d <= 27.6:
                for s in range(1, T + 1): R.put(x, F * s, z, "marble" if d < 24.5 or d > 26.9 else "basalt")
            if 23.5 < d <= 24.5:
                for s in range(T):
                    u = ((t + 180 / N) % (360 / N) - 180 / N) * math.pi / 180 * 24
                    for v in range(1, F):
                        if s == 0: k = "basalt" if v == 1 else "quartz"
                        elif in_arch(u, v, 1.2, 1, 3.4): continue
                        else: k = "marble" if abs(u) > 1.6 or v > 4 else "quartz"
                        R.put(x, F * s + v, z, k)
            if T < 4 and 26.9 < d <= 28.5: R.put(x, F * T + 1, z, "mwall" if (x + z) % 5 else "marble", over=False); (R.put(x, F * T + 2, z, "light", over=False) if (x + z) % 5 == 0 and (x * 3 + z) % 2 == 0 else None)
            if 23.5 < d <= 24.5 and T < 4: R.put(x, F * T + 1, z, "mwall", over=False)
            if T == 4 and (23.5 < d <= 24.5 or 27.5 < d <= 28.5): R.put(x, F * 4 + 1, z, "marble" if bay(t) % 2 else "gold")
    for x in range(-30, 31):                                                                   # ends of the storeys: straight walls with a gold edge and a door to the open walk
        for z in range(-30, 31):
            d = hy(x, z); t = ang(x, z); T = lev(t)
            if not 24.5 < d <= 27.6: continue
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                T2 = lev(ang(x + a, z + b))
                if T2 < T and 23.5 < hy(x + a, z + b) <= 28.5:
                    for v in range(1, F + 1): R.put(x, F * T2 + v, z, "gold" if v == F else "marble")
    for sd in (-1, 1):
        for edge, s in ((39.4, 1), (67.5, 2), (101.2, 3)):
            for q in range(-6, 7):
                x, z = (26 * math.sin(math.radians(edge * sd + q)), 26 * math.cos(math.radians(edge * sd + q))); [R.rm(round(x) + a, F * s + v, round(z) + b) for a in (0, 1) for b in (0, 1) for v in (1, 2, 3) if 24.6 < hy(round(x) + a, round(z) + b) <= 27.4]
    # ---------------------------------------------------------------- seats: eight rows from the arena wall up to the second walk, tunnels through them
    for x in range(-25, 26):
        for z in range(-25, 26):
            d = hy(x, z); t = ang(x, z)
            if not 16.6 < d <= 23.5: continue
            row = int(d - 16.6)
            if row == 0:
                for h in range(1, 6): R.put(x, h, z, "basalt" if h == 1 else "gold" if h == 5 else ("e_orange" if h == 3 and int(t / 5.625) % 2 else "marble"))
                R.put(x, 6, z, "mwall"); continue
            aisle = min((t - 22.5) % 45, 45 - (t - 22.5) % 45) * math.pi / 180 * d < .9
            R.put(x, 5 + row, z, ("mst" if aisle else "qst"), side(x, z)); R.put(x, 4 + row, z, "marble")
    for i in range(8):                                                                          # mouths of the tunnels, level with the second walk
        t = 45 * i
        if i == 0: continue
        ux, uz = math.sin(math.radians(t)), math.cos(math.radians(t))
        if lev(t) >= 2 or True:
            for q in np.arange(18.6, 26.0, .3):
                for w in np.arange(-2.4, 2.45, .3):
                    x, z = round(q * ux + w * uz), round(q * uz - w * ux); d = hy(x, z)
                    if d > 25.4 or d < 18.2: continue
                    if abs(w) <= 1.3:
                        for h in range(F + 1, F + 4): R.rm(x, h, z)
                        R.put(x, F, z, "marble" if abs(w) > .6 else "g_orange")
                    else:
                        for h in range(F + 1, F + 5):
                            if R.get(x, h, z) is None and d < 24: R.put(x, h, z, "marble")
                    if d < 24.5 and d > 20.4: R.put(x, F + 4, z, "gold" if d < 21.4 else "marble", over=False)
    # ---------------------------------------------------------------- the sun: the whole core room stands in the arena
    from r_e import energycore
    room = energycore(); R.embed(room, keep=lambda x, h, z: hy(x, z) <= 16.5)
    for x in range(-17, 18):
        for z in range(-17, 18):
            if hy(x, z) <= 16.6 and R.get(x, 0, z) is None: R.put(x, 0, z, "basalt")
    # ---------------------------------------------------------------- awning like the one the Romans pulled over the seats: strips of light toward a gold ring
    for x in range(-26, 27):
        for z in range(-26, 27):
            d = hy(x, z); t = ang(x, z)
            if d > 24.6 or d < 11.9: continue
            s = (24.6 - d) / 12.0; h = 28 + 5.5 * s - 2.2 * math.sin(math.pi * s); q = ((t + 180 / N) % (360 / N) - 180 / N) * math.pi / 180 * d
            if d <= 13.3: R.put(x, 33, z, "gold"); (R.put(x, 34, z, "gold") if d <= 12.6 else None); continue
            if away(t) < 104: continue
            i = bay(t); rope = abs(q) > 360 / N * math.pi / 360 * d - .5
            k = "gold" if rope and i % 2 == 0 else ("g_orange", "g_yellow", "g_red", "g_yellow")[i % 4] if abs(q) < 360 / N * math.pi / 360 * d - .4 else None
            if k and (int(d) % 5 == 0) and not rope: k = {"g_orange": "e_orange", "g_yellow": "e_yellow", "g_red": "e_red"}[k]
            if k: R.put(x, round(h), z, k, over=False)
    for i in range(4):                                                                         # four gold ropes carry the front of the ring
        for sd in (-1, 1):
            t = math.radians(sd * (72 + i * 9)); r0, r1 = 25, 12.6
            for q in range(60): f = q / 59; r = r0 + (r1 - r0) * f; R.put(r * math.sin(t), 22 + 11 * f ** .8, r * math.cos(t), "gold", over=False)
    # ---------------------------------------------------------------- main gate: an arch of triumph with three openings
    for x in range(-11, 12):                                                                   # kept low, so the real sun stands above it
        for z in range(24, 34):
            for h in range(1, 13):
                a = abs(x); mid = a <= 2 and h <= 7 - (a == 2); sm = 6 <= a <= 8 and h <= 4 + (a == 7)
                if mid or sm:
                    R.rm(x, h, z); continue
                if hy(x, z) < 24.5 or a > 10 and h not in (9, 12): continue
                f = z in (24, 33) or a == 10 or h in (9, 12) or a in (3, 5, 9) and h <= 8 or (h == 8 and a <= 3)
                if not f and z != 32: continue
                if a == 11 or h in (9, 12): k = "marble"
                elif z == 33 and a in (4, 10): k = "marble" if h == 1 else "qpil" if h < 8 else "gold"
                elif z == 33 and h in (10, 11): k = "e_orange" if (abs(x) + h) % 3 else "gold"
                elif z == 33 and in_arch(x, h, 3, 1, 5) and h > 5: k = "gold"
                elif z == 33 and 6 <= a <= 8 and h in (6, 7): k = "e_yellow" if a == 7 and h == 6 else "gold"
                else: k = "basalt" if h == 1 else "marble" if h > 7 or a in (3, 5, 9, 10) else "quartz"
                R.put(x, h, z, k)
    for x in range(-11, 12): R.put(x, 8, 34, "mst", "nu"); R.put(x, 9, 34, "marble")
    for s in (-1, 1):
        for z in (26, 31): R.put(s * 9, 13, z, "marble"); R.put(s * 9, 14, z, "magma"); R.put(s * 9, 15, z, "brazier")
        for x in (-8, -7, -6, -5, -4, -3, -2, -1, 0) if s > 0 else (1, 2, 3, 4, 5, 6, 7, 8): R.put(x, 13, 33, "mwall" if x % 4 else "gold")
    # passage from the gate to the arena
    for x in range(-3, 4):
        for z in range(16, 28):
            d = hy(x, z)
            if d < 16.6: continue
            for h in range(1, 6 - (abs(x) == 2)): 
                if abs(x) <= 2: R.rm(x, h, z)
            if abs(x) == 3: [R.put(x, h, z, "marble" if h != 5 else "gold") for h in range(1, 6)]
            elif d > 17.6: R.put(x, 6, z, "marble" if z % 3 else "warm")
            else: R.put(x, 5, z, "gold"); R.put(x, 6, z, "mwall")
    R.path((0, 44), (0, 16), "g_orange")
    # ---------------------------------------------------------------- stairs in the ring walk, east and west, one above the other
    for sd in (-1, 1):
        for s in range(3):
            for q in range(F):
                z = 3 - q
                for x in (26, 27):
                    if hy(x, z) > 27.7: continue
                    R.put(sd * x, F * s + 1 + q, z, "mst", "n"); R.put(sd * x, F * s + q, z, "marble") if q else None
                    for h in range(F * s + q + 2, F * s + q + 5): R.rm(sd * x, h, z)
            if s:
                for z in range(-3, 1): R.put(sd * 25, F * s + 1, z, "mwall", over=False) if False else None
    # doors at ground level from the ring walk to the arena, east and west
    for sd in (-1, 1): 
        R.cut(sd * 27, 6, sd * 14, 6, 0, w=1.2, hh=4); R.cut(sd * 27, -9, sd * 13, -9, 0, w=1.2, hh=4)
        for x in range(17, 25):
            for z0 in (6, -9):
                for z in (z0 - 2, z0 + 2):
                    if 17.5 < hy(x, z) < 23.6: [R.put(sd * x, h, z, "marble", over=False) for h in range(1, 5)]
                for z in range(z0 - 1, z0 + 2):
                    if 17.5 < hy(x, z) < 23.6: R.put(sd * x, 5, z, "marble" if z != z0 or x % 3 else "warm", over=False)
    for i in range(N):                                                                          # warm lamp in every bay of every walk
        t = math.radians(i * 360 / N)
        for s in range(lev(i * 360 / N)):
            x, z = round(26 * math.sin(t)), round(26 * math.cos(t))
            if R.get(x, F * (s + 1), z) and R.get(x, F * (s + 1) - 1, z) is None: R.put(x, F * (s + 1) - 1, z, "warm")
    # ---------------------------------------------------------------- forecourt
    for s in (-1, 1):
        for x in range(5, 12):
            for z in range(36, 43):
                e = x in (5, 11) or z in (36, 42); R.put(s * x, 0, z, "marble" if e else "grass")
                if not e: R.put(s * x, 1, z, rg.choice(["gl_yel", "my_yel", "gl_ora", "my_ora", "fern"]))
        R.rm(s * 8, 1, 39); R.tree(s * 8, 39, "golleaf", "dlog", 5, 2.5)
        for z in (36, 42): R.lamppost(s * 3, z, post="mwall", lamp="warm")
    R.marks["doors"] = [(0, 33, "s")]; R.marks["start"] = (0, 43); R.marks["pins"] = [[0, 16, 0, "The sun: your energy core"], [0, 35, -12, "Awning"], [0, 23, 32, "Main gate"], [-27, 23, 0, "Ring walks"]]
    R.body = lambda x, z: hy(x, z) <= 29.5 or abs(x) <= 11 and 20 <= z <= 34
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-46, 42, 84), at=(1, 9, 6), fov=45, sun=.7, env=.6, ex=1.2), dict(n="front", pos=(0, 20, 96), at=(0, 15, 0), fov=40, sun=.6, env=.55, ex=1.2), dict(n="in", pos=(-17.5, 13.5, 8), at=(3, 11, -3), fov=88, sun=.5, env=.5, ex=1.3),
              dict(n="back", pos=(52, 34, -66), at=(0, 12, 0), fov=44, sun=.8, env=.65, ex=1.2), dict(n="top", pos=(0, 110, 40), at=(0, 5, 4), fov=42, sun=.8, env=.7, ex=1.15), dict(n="cut", pos=(-56, 36, 40), at=(0, 11, 0), fov=44, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: x < -1 and h > 0 and hy(x, z) > 16.5),
              dict(n="walk", pos=(26.2, 3, 12), at=(25, 4.5, -10), fov=80, sun=.5, env=.5, ex=1.3)]
    return R
