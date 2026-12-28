from arch import *


class Sail:
    """One shell of the roof: a pointed vault whose ridge climbs to a tip that leans out over the open end."""
    def __init__(s, cx, cz, rot, L, B, H, a, h0=0):
        s.cx, s.cz, s.c, s.s, s.L, s.B, s.H, s.a, s.h0 = cx, cz, math.cos(math.radians(rot)), math.sin(math.radians(rot)), L, B, H, a, h0
        n = int(max(L, B) + a + 3); s.box = (int(cx - n), int(cx + n), h0 + 1, h0 + H + 1, int(cz - n), int(cz + n))
    def loc(s, X, Z): dx, dz = X - s.cx, Z - s.cz; return dx * s.c - dz * s.s, -(dx * s.s + dz * s.c)       # across, distance behind the open end
    def front(s, h): return -s.a * np.clip(np.asarray(h, float) / s.H, 0, 1) ** 1.25
    def inside(s, X, Hh, Z, e=0.):
        X, Hh, Z = np.asarray(X, float), np.asarray(Hh, float), np.asarray(Z, float)
        u, w = s.loc(X, Z); h = Hh - s.h0; t = np.clip((w + s.a) / (s.L + s.a), 0, 1); q = np.clip(w / s.L, 0, 1)
        Hw = np.maximum(s.H * (1 - .28 * t - .72 * t ** 2.4) - e, .01); Bw = np.maximum(s.B * np.sqrt(np.maximum(0, 1 - q ** 2.3)) - e, .01)
        r = (Hw * Hw + Bw * Bw) / (2 * Bw); wide = np.sqrt(np.maximum(0, r * r - np.minimum(h, Hw) ** 2)) - (r - Bw)
        return (w >= s.front(h)) & (w <= s.L) & (h <= Hw) & (np.abs(u) <= wide + .3)


def port():
    R = Hall("gb12-sail-port", "Micro Miner Launch Station", name="The Sail Port"); rg = R.rg
    hy = math.hypot; T = 3
    MID = [Sail(0, 17, 0, 16, 11, 19, 6), Sail(0, 4, 0, 22, 15, 32, 9), Sail(0, -17, 180, 17, 12, 20, 6)]
    SIDE = []
    for s in (-1, 1): SIDE += [Sail(s * 26, 13, s * 9, 13, 8, 13, 4, T), Sail(s * 25, 4, s * 9, 16, 10, 21, 6, T), Sail(s * 23, -11, 180 + s * 5, 12, 8, 13, 4, T)]
    ALL = MID + SIDE
    # ---------------------------------------------------------------- quay, water, terraces under the side sails
    def terrace(x, z): a = abs(x); return 15 <= a <= 37 and -21 <= z <= 15 and hy(max(0, a - 31), max(0, z - 9)) <= 6.3 and hy(max(0, a - 31), max(0, -15 - z)) <= 6.3
    nave = lambda x, z: abs(x) <= 15 and -26 <= z <= 26
    for x in range(-38, 39):
        for z in range(-28, 46):
            if terrace(x, z):
                e = not all(terrace(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                R.put(x, 0, z, "basalt")
                for h in range(1, T): 
                    if e: R.put(x, h, z, "marble" if h == 2 else "slate")
                R.put(x, T, z, "marble" if e else "basalt")
            elif nave(x, z) or abs(x) <= 6 and z <= 44: R.put(x, 0, z, "basalt")
            elif abs(x) <= 37 and 14 <= z <= 42 and hy(x / 38, (z - 12) / 31) <= 1: R.put(x, 0, z, "pool" if False else "water"); R.put(x, -1, z, "light" if x % 5 == 0 and z % 5 == 0 else "prism")
    for (x, h, z), (k, _) in list(R.c.items()):                                                   # quay walls round all water, rim round the rest
        if h == 0 and k == "basalt" and not terrace(x, z) and any(R.get(x + a, 0, z + b) in (None, "water") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): R.put(x, 0, z, "marble")
        if h == 0 and k == "water":
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if R.get(x + a, 0, z + b) is None: R.put(x + a, 0, z + b, "marble")
    # ---------------------------------------------------------------- the sails
    def tile(S, side):
        def f(x, h, z):
            u, w = S.loc(x, z); y = h - S.h0; fr = float(S.front(y)); t = math.degrees(math.atan2(y, w + S.a * .55)) if w > -S.a * .55 else 180 + math.degrees(math.atan2(y, w + S.a * .55))
            if w < fr + .8: return "gold"                                                    # the lip
            if abs(u) < .6 and y > S.H * .3: return "gold" if False else "silv"                 # the ridge
            D = hy(y, w + S.a * .55); q = (t % 18); off = min(q, 18 - q) * math.pi / 180 * D
            if off < .6 and y > 1: return "e_lblue" if int(D) % 7 == 3 else "silv"               # ribs that fan out from the foot
            return "marble"
        return f
    skins = []
    for i, S in enumerate(ALL):
        fam = MID if S in MID else SIDE; tmp = Hall("t", "t")
        tmp.shell(lambda X, H, Z: S.inside(X, H, Z), S.box, tile(S, i))
        for (x, h, z), v in tmp.c.items():
            if any(O is not S and bool(O.inside(x, h, z, .9)) for O in ALL): continue
            u, w = S.loc(x, z)
            if w < float(S.front(h - S.h0)) + .95 and bool(S.inside(x, h, z, 1.6)): continue      # leave the mouth open
            if w > S.L - .6 and False: continue
            skins.append(((x, h, z), v))
    for p, v in skins: R.c.setdefault(p, v)
    # timber lining inside, with lit ribs that follow the ones outside
    LIN = []
    for S in ALL:
        tmp = Hall("t", "t"); tmp.shell(lambda X, H, Z: S.inside(X, H, Z, 1.15), S.box, "birch")
        for (x, h, z) in tmp.c:
            if (x, h, z) in R.c or any(O is not S and bool(O.inside(x, h, z, 1.4)) for O in ALL): continue
            u, w = S.loc(x, z); y = h - S.h0; g = float(S.front(y))
            if w < g + 3.6 or w > S.L - 2 and y < 4: continue
            D = hy(y, w + S.a * .55); q = math.degrees(math.atan2(y, w + S.a * .55)) % 18; off = min(q, 18 - q) * math.pi / 180 * D
            LIN.append(((x, h, z), ("marble" if y <= 1 else "warm" if off < .6 and int(D) % 6 == 2 else "marble" if off < .6 else "birch", None)))
    for p, v in LIN: R.c.setdefault(p, v)
    # amber glass in the mouths, set back under the lip
    for S in ALL:
        x0, x1, h0, h1, z0, z1 = S.box; back = 3.0 if S in MID else 2.4
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                for h in range(h0, h1 + 1):
                    if (x, h, z) in R.c or not bool(S.inside(x, h, z)): continue
                    u, w = S.loc(x, z); y = h - S.h0; g = float(S.front(y)) + back
                    if not (g - .5 <= w < g + .62): continue
                    if any(O is not S and bool(O.inside(x, h, z, -.4)) for O in ALL): continue
                    m = abs(u) % 4 < .75 or y % 6 == 0
                    R.put(x, h, z, "bronze" if m else "e_yellow" if y <= 2 or (round(u) * 3 + y * 5) % 17 == 0 else "g_orange" if (round(u) + y) % 3 else "g_yellow")
    # ---------------------------------------------------------------- one big hall in the middle: pad, miner rocket, gantries, walkway at terrace height
    def floor(x, z):
        d = hy(x, z); b = math.degrees(math.atan2(x, z)) % 360
        if d <= 3.6: return None
        if 6.0 < d <= 7.0: return "c_yellow" if int(b // 10) % 2 else "c_black"
        if d <= 6.0: return "darkst" if d > 4.6 else "basalt"
        if 9.4 < d <= 10.2: return "e_lblue" if int(b // 6) % 3 == 0 else "marble"
        return None
    R.mosaic(floor, (-11, 11, -11, 11), only=("basalt", "marble"))
    R.machine("launch_station", 0, 2, 1, "s")
    for h in range(4, 19):                                                                      # the rocket
        r = 1.5 if h < 5 else 2.3 if h < 13 else 2.3 - (h - 12) * .4
        for x in range(-3, 4):
            for z in range(-3, 4):
                d = hy(x, z)
                if d <= r + .3 and d > r - .95: R.put(x, h, z, "darkst" if h == 4 else "c_red" if h >= 15 or h in (6, 11) else "e_lblue" if h in (9, 13) and (x == 0 or z == 0) else "silv" if h in (5, 16) else "snbr")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for i, h in enumerate(range(4, 10)): 
            for q in range(3, 6 - i // 2): R.put(ux * q, h + (1 if q == 5 else 0) * 0, uz * q, "c_red") if q <= 5 - i * .55 + .5 else None
    for h, w in ((5, "e_orange"), (4, "e_yellow")): 
        for x, z in ((2, 2), (-2, 2), (2, -2), (-2, -2)): R.put(x, h, z, w, over=False)
    for s in (-1, 1):                                                                         # gantry towers with arms to the rocket
        for x in (6, 8):
            for z in (-5, -3):
                for h in range(1, 13): R.put(s * x, h, z, "c_orange" if h % 4 == 0 else "darkst")
        for h in (4, 8, 12): R.box(min(s * 6, s * 8), max(s * 6, s * 8), h, h, -5, -3, "plate", over=False)
        for h in (8, 12): 
            for x in range(3, 6): R.put(s * x, h, -3 if x > 4 else -2 if x > 3 else -1, "plate", over=False); R.put(s * x, h, -2 if x > 4 else -1, "plate", over=False)
        R.put(s * 7, 13, -4, "e_red")
        for z in range(-13, 13):                                                              # walkway along the wall, level with the terraces
            for x in range(11, 16):
                if x >= 14 and (not nave(s * x, z) or R.get(s * x, T, z)): continue
                R.put(s * x, T, z, "marble" if x == 11 else "basalt", over=False)
            R.put(s * 11, T + 1, z, "mwall" if z % 5 else "marble", over=False); R.put(s * 11, T + 2, z, "warm", over=False) if z % 10 == 0 else None
        R.flight(min(s * 12, s * 13), max(s * 12, s * 13), 15, "n", 1, 3, cheek=None); R.flight(min(s * 12, s * 13), max(s * 12, s * 13), -16, "s", 1, 3, cheek=None)
        for z in range(-3, 4):                                                                 # doors to the terraces and the side halls
            for x in range(13, 24):
                for h in range(T + 1, T + (5 if abs(z) < 3 else 4)):
                    if abs(z) <= 2 and x < 19: R.rm(s * x, h, z)
        for z in (-3, 3):
            for h in range(T + 1, T + 5): R.put(s * 15, h, z, "gold" if h == T + 4 else "marble", over=True)
        for z in range(-3, 4): R.put(s * 15, T + 5, z, "gold")
        for z in range(-2, 3): R.put(s * 16, T, z, "marble" if abs(z) == 2 else "basalt")
    # side halls: flight control on the left, workshop on the right
    for S in SIDE[0:6]: pass
    for s in (-1, 1):
        cx = s * 25
        for z in range(-1, 2):
            for x in range(15, 26): R.put(s * x, T, z, "marble" if z else "g_lblue")
        for x in range(15, 19): 
            for z in (-1, 0, 1): [R.rm(s * x, h, z) for h in (T + 1, T + 2, T + 3)]
    for i, r in enumerate((3.4, 5.4, 7.4)):                                                       # rows of desks in half circles, facing the glass earth
        for q in range(-60, 61, 4):
            x, z = -25 - r * math.sin(math.radians(q + 0)) * 0 + r * math.sin(math.radians(q)), -1 + r * math.cos(math.radians(q))
            if hy(x + 25, z) < 9 and abs(z) > 1.6: R.put(x, T + 1, z, "qst", "n", over=False) if False else R.put(x, T + 1, z, "slate" if round(q / 4) % 3 else "c_white", over=False); (R.put(x, T + 2, z, "e_lime" if round(q / 4) % 2 else "e_cyan", over=False) if round(q / 4) % 3 == 0 else None)
    for x in range(-3, 4):
        for h in range(-3, 4):
            for z in range(-3, 4):
                d = math.sqrt(x * x + h * h + z * z)
                if 1.9 < d <= 2.8: R.put(-25 + x, T + 6 + h, -3 + z, "e_blue" if math.sin(x * 1.3 + h) + math.cos(z * 1.1 - h * .7) < .55 else "e_lime")
    for h in range(T + 1, T + 4): R.put(-25, h, -3, "marble" if h < T + 2 else "silv")
    R.box(23, 27, T + 1, T + 1, -6, -4, "slate")                                                  # a satellite on the bench
    for h in range(T + 2, T + 7): R.box(24, 26, h, h, -6, -4, "gold" if h in (T + 3, T + 5) else "silv")
    for x in (21, 22, 23, 27, 28, 29): R.box(x, x, T + 3, T + 6, -5, -5, "lapisb" if x % 2 else "e_blue"); 
    R.put(25, T + 7, -5, "silv"); R.disc(2.2, T + 8, "marble", 25, -5); R.put(25, T + 9, -5, "e_red")
    for x, z in ((20, 6), (30, 5), (28, 8)): R.box(x, x + 1, T + 1, T + 2, z, z + 1, "darkoak" if x % 4 else "bronze"); R.put(x, T + 3, z, "e_orange")
    # ---------------------------------------------------------------- steps up to the terraces from the front, rails and lamps on their edges
    for s in (-1, 1):
        R.flight(min(s * 16, s * 21), max(s * 16, s * 21), 18, "n", 1, 3, body="slate") if False else None
    for (x, h, z), (k, _) in list(R.c.items()):
        if h == T and k == "marble" and terrace(x, z) and not all(terrace(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) and abs(x) > 16:
            if (x, T + 1, z) not in R.c: R.put(x, T + 1, z, "mwall" if (x + z) % 6 else "marble"); (R.put(x, T + 2, z, "light", over=False) if (x + z) % 6 == 0 else None)
    for s in (-1, 1):
        for x0, x1, z0, z1 in ((18, 25, -19, -15), (30, 35, -14, -4)):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    X = s * x
                    if R.get(X, T, z) != "basalt" or R.get(X, T + 1, z): continue
                    e = x in (x0, x1) or z in (z0, z1); R.put(X, T, z, "marble" if e else "grass"); (R.put(X, T + 1, z, rg.choice(["hedge", "my_whi", "gl_lbl", "fern", "my_cya"])) if not e else None)
        for x, z in ((21, -17), (32, -7), (33, -11)):
            if R.get(s * x, T, z) == "grass": R.rm(s * x, T + 1, z); R.tree(s * x, z, "cryleaf" if x == 21 else "sakleaf", "saklog", 4, 2.2, T)
    # way in: a causeway over the water, small boats on both sides
    for x in range(-3, 4):
        for z in range(13, 23):
            for h in range(1, 7 - (abs(x) == 3) * 2): 
                if R.get(x, h, z) and abs(x) <= 2: R.rm(x, h, z)
    for x in range(-3, 4):
        for h in range(1, 8):
            if abs(x) == 3 or h == 7: 
                for z in range(12, 18):
                    S = MID[0]; w = S.loc(x, z)[1]; g = float(S.front(h)) + 3
                    if g - .5 <= w < g + .62: R.put(x, h, z, "gold" if h == 7 else "marble")
    R.path((0, 44), (0, 4), "g_lblue"); R.path((0, -24), (0, -8), "g_lblue")
    for x in range(-2, 3):
        for z in range(-23, -12):
            for h in range(1, 6): 
                if R.get(x, h, z): R.rm(x, h, z)
    for z in (28, 34, 40):
        for s in (-1, 1): R.lamppost(s * 4, z, post="mwall", lamp="light")
    for bx, bz, k in ((-15, 26, "c_red"), (14, 30, "c_white"), (-23, 21, "c_white"), (23, 22, "c_red"), (11, 36, "c_white"), (-12, 36, "c_white")):
        if R.get(bx, 0, bz) != "water": continue
        for a in range(-2, 3):
            for b in (-1, 0, 1):
                if abs(a) + abs(b) <= 2: R.put(bx + a, 1, bz + b, "darkoak" if abs(b) or abs(a) == 2 else "birch")
        for h in range(2, 7): R.put(bx, h, bz, "spruce"); [R.put(bx + a, h, bz, k) for a in range(1, 4) if a <= (7 - h) * .75]
    R.serv(-7, -10, "s") if False else R.serv(8, -11, "s")
    R.pipe([(0, 0, 0), (0, -1, 0), (0, -1, -11), (8, -1, -11), (8, 0, -11)], "power"); R.pipe([(3, 2, 0), (4, 2, 0), (4, -2, 0), (4, -2, -11), (7, -2, -11), (7, 0, -11)], "me"); R.pipe([(-1, 0, 0), (-1, -1, 0), (-1, -1, -12)], "fuel")
    R.marks["doors"] = [(0, 15, "s")]; R.marks["start"] = (0, 42); R.marks["pins"] = [[0, 33, 4, "Launch hall"], [-25, 25, 4, "Flight control"], [25, 25, 4, "Workshop"], [0, 21, -17, "North sail"]]
    R.body = lambda x, z: terrace(x, z) or abs(x) <= 15 and -24 <= z <= 24
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-50, 30, 80), at=(0, 11, 4), fov=46, sun=.85, env=.7, ex=1.2), dict(n="front", pos=(0, 15, 96), at=(0, 13, 0), fov=42, sun=.7, env=.65, ex=1.2), dict(n="in", pos=(-5.5, 3.2, -12.5), at=(.8, 8.6, 1), fov=94, sun=.5, env=.55, ex=1.35),
              dict(n="back", pos=(56, 34, -70), at=(0, 10, 0), fov=44, sun=.85, env=.7, ex=1.2), dict(n="side", pos=(-92, 22, 6), at=(0, 12, 0), fov=42, sun=.8, env=.7, ex=1.2), dict(n="cut", pos=(-40, 40, 60), at=(0, 9, 0), fov=46, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: h > 0 and x < 0 and z > -30 and False or h > 9),
              dict(n="cut2", pos=(-46, 34, -8), at=(0, 9, -2), fov=50, sun=1.0, env=.8, ex=1.2, hide=lambda x, h, z: h > 0 and x < 1),
              dict(n="ctl", pos=(-20, 6, 3), at=(-27, 9, -5), fov=88, sun=.5, env=.55, ex=1.35)]
    return R
