from kit import *


def launch():
    R = Room("er14-launch-station", "Micro Miner Launch Station", name="The Tulip Pad")
    rg = R.rg; R.floor(13)
    R.disc(10.2, 0, "slate"); R.disc(10.2, 0, "marble", r0=9.2)
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z); b = math.degrees(math.atan2(x, z)) % 360
            if 5.2 < d <= 6.2: R.put(x, 0, z, "c_yellow" if int(b // 11.25) % 2 else "c_black")
            if d <= 5.2: R.put(x, 0, z, "darkst" if d > 4 else "basalt")
    # flame trench to the north with a brick wedge at its end
    R.box(-2, 2, 0, 0, -12, -3, "nbrick")
    for z in range(-12, -2):
        for x in (-1, 0, 1): R.put(x, 0, z, "e_orange" if x == 0 and z % 3 else "magma")
        for x in (-3, 3): R.put(x, 0, z, "marble"); R.put(x, 1, z, "bsl")
    for i in range(3): R.box(-2, 2, 1, 1 + i, -10 - i, -10 - i, "nbrick")
    # the station, with this week's miner standing on top
    R.machine("launch_station", 0, 2, 1, "s")
    R.put(0, 4, 0, "darkst"); 
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(a, 4, b, "c_red")
    R.put(0, 5, 0, "quartz"); R.put(0, 6, 0, "e_cyan"); R.put(0, 7, 0, "quartz"); R.put(0, 8, 0, "c_red")
    # four petal arms, leaning back like an opened tulip
    for b in (45, 135, 225, 315):
        ux, uz = polar(1, b)
        for i in range(70):
            t = i / 69; q = 4.6 + 4.6 * t ** 1.7; h = 1 + 6.9 * t ** .92
            R.put(ux * q, h, uz * q, "c_yellow")
            if t < .6: R.put(ux * (q + 1.15), max(1, h - 1), uz * (q + 1.15), "darkst", over=False)
        for a in (-1, 0, 1):
            for e in (-1, 0, 1):
                x, z = round(ux * 9.0) + a, round(uz * 9.0) + e
                if abs(a) + abs(e) < 2: R.put(x, 8, z, "light" if a == e == 0 else "plate")
        x, z = round(ux * 7.6), round(uz * 7.6)
        for a in (0, 1):
            for e in (0, 1): R.put(x + (a if ux > 0 else -a), 1, z + (e if uz > 0 else -e), "c_gray"); 
        R.put(x, 2, z, "c_gray")
    # umbilical tower and bridge on the west side
    for (x, z) in ((-10, -5), (-8, -5), (-10, -3), (-8, -3)):
        for h in range(1, 8): R.put(x, h, z, "darkst" if h % 3 else "c_orange")
    for h in (3, 6): R.box(-10, -8, h, h, -5, -3, "plate", over=False)
    for h in range(1, 7): R.rm(-9, h, -4); R.put(-9, h, -5, "darkst", over=False) if h < 7 else None; R.put(-9, h, -4, "ladder", "s")
    for x in range(-7, -1): R.put(x, 6, -3, "plate")
    for i, x in enumerate((-2, -1)): R.put(x, 6, -2 + i, "plate")
    R.put(-9, 8, -4, "e_red") if False else R.put(-10, 8, -5, "e_red")
    # mission control: a bunker with a planted roof, desks and screens behind the window
    R.box(-12, -5, 0, 0, 4, 12, "basalt"); R.walls(-12, -5, 1, 3, 4, 12, "marble"); R.box(-12, -5, 4, 4, 4, 12, "marble")
    for x in range(-11, -5): R.put(x, 4, 5, "grass"); [R.put(x, 4, z, "grass") for z in range(5, 12)]; [R.put(x, 5, z, rg.choice(["fern", "my_whi", "tgrass", "gl_yel"])) for z in range(5, 12) if rg.random() < .75]
    for x in range(-11, -5): R.put(x, 2, 4, "g_lblue"); R.put(x, 3, 4, "g_lblue"); R.put(x, 1, 5, "slate"); R.put(x, 2, 5, "e_lime" if x % 3 == 0 else "e_cyan" if x % 3 == 1 else "e_orange") if x not in (-6,) else None
    for x in range(-11, -5): R.put(x, 2, 5, "p_gray"); 
    for x, c in ((-11, "lime"), (-9, "cyan"), (-7, "orange")): R.put(x, 2, 5, "e_" + c)
    for z in (7, 9): R.put(-8, 3, z, "light"); R.put(-8, 4, z, "light")
    for z in (7, 8):
        for h in (1, 2): R.rm(-5, h, z)
        R.put(-5, 3, z, "marble")
    R.service(-9, 11, "n")
    for x in (-12, -11, -10, -9, -8, -7, -6): pass
    # ten miners in the rocket garden, tier 1 to tier 10
    BOD = ["copper", "bronze", "iron", "steelb", "gold", "lapisb", "cobal", "dracon", "awak", "cstar"]
    for z in range(-10, 11): R.put(12, 0, z, "grass"); R.put(11, 0, z, "marble"); R.put(12, 1, z, "my_red" if z % 2 else None) if False else None
    for i, k in enumerate(BOD):
        z = -10 + 2 * i + (1 if i > 4 else 0); t = 2 + (i + 1) // 3
        R.put(12, 1, z, "darkst")
        for h in range(2, 2 + t): R.put(12, h, z, k)
        R.put(12, 2 + t, z, "c_red"); R.put(12, 2 + t - 1, z, "e_cyan") if t > 2 else None
        if R.get(12, 1, z + 1) is None and z < 10: R.put(12, 1, z + 1, "gl_yel" if i % 2 else "fern")
        R.marks.setdefault("pins", []).append((12, 4 + t, z, f"Tier {i + 1}"))
    R.path((0, 13), (0, 4), "g_white", lights=False); R.put(0, 0, 11, "light"); R.put(0, 0, 7, "light")
    R.path((-4, 7), (-2, 7), "g_white", lights=False)
    for z in (6, 7, 8): R.put(-1, 0, z, "marble"); 
    R.path((2, 8), (10, 8), "g_white", lights=False); R.put(6, 0, 8, "light")
    R.marks["doors"] = [(0, 13, "s")]
    for x in range(4, 10):
        for z in (11, 12): R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["fern", "my_whi", "tgrass", "hedge"]))
    R.put(3, 1, 10, "bench", "n"); R.put(5, 1, 10, "bench", "n")
    R.pipe([(0, 0, 0), (0, -1, 0), (0, -1, 5), (-4, -1, 5), (-4, -1, 11), (-9, -1, 11), (-9, 0, 11)], "power")
    R.pipe([(-1, 0, 0), (-1, -1, 0), (-1, -1, -12)], "fuel")
    R.pipe([(3, 2, 0), (4, 2, 0), (4, -1, 0), (4, -1, 10), (-8, -1, 10)], "me")
    R.cams = [dict(n="hero", pos=(15, 17, 27), at=(-.5, 2.4, -.5), fov=44, sun=.7, env=.6, ex=1.05), dict(n="door", pos=(1.6, 2.7, 12.6), at=(-.2, 4, -2), fov=76, sun=.55, env=.5, ex=1.1), dict(n="top", pos=(0, 44, 10), at=(0, 1, 0), fov=40)]
    return R


def energycore():
    R = Room("er15-draconic-energy-core", "Draconic Energy Core, tier 8", name="The Accretion Disc")
    rg = R.rg; H = 17; C = 9; R.floor(H, round_=6)
    import machines
    # floor: a dark well under the core with a bright ring of light round it, spiral arms outside
    for x in range(-16, 17):
        for z in range(-16, 17):
            d = math.hypot(x, z); t = math.degrees(math.atan2(x, z)) % 360; k = R.get(x, 0, z)
            if k is None or k == "marble": continue
            if d < 4.4: R.put(x, 0, z, "c_black")
            elif d < 5.4: R.put(x, 0, z, "e_white")
            elif d < 14 and (t + d * 21) % 90 < 16: R.put(x, 0, z, "slate" if d > 9 else "e_orange" if (x + z) % 2 else "g_orange")
    # the disc: a walkway of fire at the height of the core, brighter on the side that spins towards you
    for x in range(-16, 17):
        for z in range(-16, 17):
            d = math.hypot(x, z); t = math.atan2(x, z)
            if not 9.6 < d <= 15.6: continue
            q = d + .9 * math.sin(2 * t + d * .9) ; near = x < 2
            k = "e_white" if q < 10.8 else "e_yellow" if q < 12 else "e_orange" if q < 13.6 else "c_red" if q < 14.8 else "nbrick"
            if not near and (x * 3 + z * 7) % 5 < 3: k = {"e_white": "g_white", "e_yellow": "g_yellow", "e_orange": "g_orange", "c_red": "g_red"}.get(k, k)
            if d > 14.7: k = "marble"
            R.put(x, 7, z, k)
            if d > 14.8 and (x + z) % 2 == 0: R.put(x, 8, z, "mwall")
    # the halo: light from behind the core bent up and over it, as in the pictures of black holes
    for r, k0, k1, lo in ((11.4, "e_yellow", "e_orange", 8), (12.4, "e_orange", "c_red", 8), (10.6, "g_orange", "g_red", 1)):
        for i in range(720):
            t = math.pi * 2 * i / 720; x, h = r * math.sin(t), C - 1 + r * math.cos(t)
            if (h >= lo and lo > 2) or (lo == 1 and 1 <= h < 7): R.put(x, h, 0, k0 if x < 3 else k1, over=False)
    # core, four big stabilizers, four pylons
    core = {(x, C + h, z): v for (x, h, z), v in machines.core8().items()}
    st = {}
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            st[(a, C + b, 9)] = st[(a, C + b, -9)] = st[(9, C + b, a)] = st[(-9, C + b, a)] = "X|dstab"
    py = {}
    for (x, z) in ((6, 6), (-6, 6), (6, -6), (-6, -6)):
        py[(x, 2, z)] = "X|dpyl"; py[(x, 3, z)] = "X|dglass"; R.put(x, 1, z, "marble")
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(x + a, 1, z + b, "msl")
    ball_ = {}
    for x in range(-6, 7):
        for h in range(-6, 7):
            for z in range(-6, 7):
                d = math.sqrt(x * x + h * h + z * z)
                if 4.2 < d <= 5.3: n = math.sin(x * 1.3 + h * .7) + math.sin(z * 1.1 - h) ; ball_[(x, C + h, z)] = "awak" if n > .9 else "e_orange" if n > -.7 else "e_red"
    R.hand("energy_core", {**core, **st, **py}, {**ball_, **st, **py})
    for q in (9.6,):                                                                      # brackets that carry the stabilizers
        for (x, z) in ((0, 9), (0, -9), (9, 0), (-9, 0)): R.put(x, 7, z, "marble"); R.put(x + (z == 0) * 0 + (x == 0), 7, z + (z == 0), "marble"); R.put(x - (x == 0), 7, z - (z == 0), "marble")
    # eight marble ribs under the disc
    for i in range(8):
        b = 22.5 + 45 * i; ux, uz = polar(1, b)
        for s in range(40):
            t = s / 39; q = 15.6 - 2.6 * math.sin(t * math.pi / 2) ** 2; R.put(ux * q, 1 + 5.4 * t, uz * q, "marble")
        x, z = round(ux * 12.6), round(uz * 12.6); R.put(x, 6, z, "light")
    # front stair, cut through the disc
    for x in range(-3, 4):
        for z in range(11, 17):
            if abs(x) <= 1: R.rm(x, 7, z); R.rm(x, 8, z)
            elif abs(x) == 2 and R.get(x, 7, z): R.put(x, 7, z, "marble"); R.put(x, 8, z, "mwall") if z < 16 else None
    for i in range(7):
        z = 16 - i
        for x in (-1, 0, 1): R.put(x, 1 + i, z, "mst", "n"); 
        for x in (-2, 2): R.box(x, x, 1, min(7, 1 + i), z, z, "marble")
        for x in (-1, 0, 1):
            for h in range(1, 1 + i): R.put(x, h, z, "marble" if h == i else "basalt")
    for x in (-1, 0, 1):
        for z in (10, 9): R.put(x, 7, z, "marble") if R.get(x, 7, z) else None
    R.path((0, 17), (0, 17), "g_orange", lights=False)
    # ground level ring path, reached on both sides of the stair
    for x in range(-15, 16):
        for z in range(-15, 16):
            d = math.hypot(x, z)
            if 10.4 < d <= 13.4 and R.get(x, 1, z) is None and R.get(x, 0, z) not in (None, "marble"): R.put(x, 0, z, "g_orange" if 11.4 < d <= 12.4 else "marble")
    for i in range(12):
        x, z = map(round, polar(11.9, 15 + 30 * i)); R.put(x, 0, z, "light") if R.get(x, 1, z) is None else None
    for sx in (-1, 1): R.path((sx * 5, 16), (sx * 5, 13), "g_orange", lights=False)
    for x in range(-7, 8): R.put(x, 0, 17, "marble")
    R.service(-9, 14, "n") if False else None
    # service wall under the disc, back to the west rib
    R.service(-13, 3, "e")
    for sx in (-1, 1):
        for sz in (-1, 1):
            for x in range(9, 17):
                for z in range(9, 17):
                    if math.hypot(x, z) > 16.4 and R.get(sx * x, 0, sz * z) in ("basalt", "slate"): R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, rg.choice(["gl_ora", "fern", "gl_red", "my_red", "tgrass"]), over=False)
    R.marks["doors"] = [(0, 17, "s")]; R.marks["pins"] = [(0, 16, 0, "Core, shown running"), (6, 5, 6, "Energy pylon"), (0, 12, 9, "Stabilizer, 3 by 3")]
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 17: R.rm(x, h, z)
    R.pipe([(6, 1, 6), (6, -1, 6), (-1, -1, 6), (-1, -1, 13), (-13, -1, 13), (-13, -1, 3), (-13, 0, 3)], "power")
    R.pipe([(-6, 1, 6), (-6, -1, 6), (-6, -1, 2), (-13, -1, 2)], "power")
    R.cams = [dict(n="hero", pos=(-21, 20, 37), at=(0, 7.6, 0), fov=42, sun=.35, env=.4, ex=1.1), dict(n="door", pos=(1.2, 2.7, 22), at=(0, 8.4, 0), fov=72, sun=.2, env=.3, ex=1.15), dict(n="top", pos=(0, 58, 12), at=(0, 2, 0), fov=40)]
    return R


def reactor():
    R = Room("er16-draconic-reactor", "Draconic Reactor", name="The Dragon's Claw")
    rg = R.rg; C = 9; H = 15; R.floor(H, round_=5)
    import machines
    for x in range(-14, 15):
        for z in range(-14, 15):
            d = math.hypot(x, z); k = R.get(x, 0, z)
            if k in (None, "marble"): continue
            if d < 3.4: R.put(x, 0, z, "e_red" if d < 1.6 else "obsid")
            elif 6.2 < d < 7.3: R.put(x, 0, z, "e_orange" if (x + z) % 3 else "e_red")
            elif d < 11.4: R.put(x, 0, z, "obsid" if (x * 5 + z * 3) % 7 < 5 else "infob")
    # four talons, dark scales with a burning inner edge
    for b in (45, 135, 225, 315):
        ux, uz = polar(1, b); P = [(13.4, 0), (14.6, 4), (14.2, 9), (11.2, 13.4), (6.6, 15.8), (4.2, 15.2)]
        pts = [(ux * q, h, uz * q) for q, h in P]
        for i in range(260):
            t = i / 259 * (len(P) - 1); j = min(int(t), len(P) - 2); f = t - j; p0, p1, p2, p3 = pts[max(0, j - 1)], pts[j], pts[j + 1], pts[min(len(P) - 1, j + 2)]
            c = [.5 * (2 * p1[n] + (p2[n] - p0[n]) * f + (2 * p0[n] - 5 * p1[n] + 4 * p2[n] - p3[n]) * f * f + (3 * p1[n] - p0[n] - 3 * p2[n] + p3[n]) * f ** 3) for n in range(3)]
            w = 1.75 * (1 - i / 259) ** .7 + .35
            for dx in (-2, -1, 0, 1, 2):
                for dh in (-2, -1, 0, 1, 2):
                    for dz in (-2, -1, 0, 1, 2):
                        q = (round(c[0]) + dx, round(c[1]) + dh, round(c[2]) + dz)
                        if math.dist(q, c) <= w and q[1] >= 1 and max(abs(q[0]), abs(q[2])) <= 15: R.put(*q, "infob" if (q[1] + (q[0] + q[2]) // 2) % 3 else "obsid", over=False)
            R.put(c[0] - ux * w, c[1], c[2] - uz * w, "awak" if i % 9 < 6 else "e_red") if 30 < i < 240 and c[1] >= 1.5 else None
        R.put(ux * 4.0, 14, uz * 4.0, "e_red"); R.put(ux * 4.0, 13, uz * 4.0, "e_orange")
    # gantry ring at stabilizer height, on four bridges between the talons
    for x in range(-12, 13):
        for z in range(-12, 13):
            d = math.hypot(x, z)
            if 7.6 < d <= 10.4: R.put(x, 7, z, "marble" if d <= 8.5 or d > 9.5 else "g_red")
            if 9.6 < d <= 10.4 and (x + z) % 2 == 0: R.put(x, 8, z, "mwall")
    for i in range(8): x, z = map(round, polar(9, 22.5 + 45 * i)); R.put(x, 7, z, "light")
    core = {(0, C, 0): "X|drcore"}
    for (x, z, f) in ((0, 6, "n"), (0, -6, "s"), (6, 0, "w"), (-6, 0, "e")): core[(x, C, z)] = ("X|drstab", f); R.put(x, C - 1, z, "darkst"); R.put(x + (x > 0) - (x < 0), C - 1, z + (z > 0) - (z < 0), "darkst"); R.put(x + (x > 0) - (x < 0), C - 2, z + (z > 0) - (z < 0), "darkst")
    core[(0, C - 6, 0)] = "X|drinj"; R.box(0, 0, 1, C - 7, 0, 0, "obsid"); 
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(a, 1, b, "infob")
    ball_ = {}
    for x in range(-3, 4):
        for h in range(-3, 4):
            for z in range(-3, 4):
                d = math.sqrt(x * x + h * h + z * z)
                if 1.7 < d <= 2.9: ball_[(x, C + h, z)] = "e_orange" if (x * 3 + h * 5 + z * 7) % 4 else "e_yellow"
    R.hand("draconic_reactor", core, {**ball_, **{k: v for k, v in core.items() if k != (0, C, 0)}})
    # stair to the gantry on the north side, way in from the south under a jaw of teeth
    for i in range(7):
        x = -3 + i if False else None
    for i in range(7):
        for x in (-1, 0, 1):
            R.put(x, 1 + i, -14 + i - 0 if False else -(15 - i) + 0, "mst", "s"); 
            for h in range(1, 1 + i): R.put(x, h, -(15 - i), "marble" if h == i else "basalt")
    for x in (-1, 0, 1):
        for z in (-10, -9): R.rm(x, 8, z)
    for z in range(-15, -8):
        i = 15 + z
        for x in (-2, 2): R.box(x, x, 1, 1 + i, z, z, "marble")
    R.path((0, 15), (0, 4), "g_red", lights=False)
    for z in (13, 8, 4): R.put(0, 0, z, "light")
    for sx in (-1, 1):
        for h in range(1, 7): R.put(sx * 3, h, 14, "marble"); R.put(sx * 3, h, 13, "infob") if h < 6 else None
    for x in range(-3, 4): R.put(x, 7, 14, "marble"); R.put(x, 6, 14, "bone" if x % 2 else "marble") if abs(x) < 3 else None; R.put(x, 5, 14, "bone") if x in (-1, 1) else None
    R.marks["doors"] = [(0, 14, "s")]; R.service(-6, 12, "n")
    R.put(-6, 5, 12, "e_red")
    for sx in (-1, 1):
        for (x, z) in ((12, 3), (12, -3)): R.put(sx * x, 1, z, "brazier"); R.put(sx * x, 0, z, "marble")
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 15: R.rm(x, h, z)
    R.marks["pins"] = [(0, 14, 0, "Core, shown running"), (6, 11, 0, "Stabilizer"), (0, 4, 1, "Injector")]
    R.pipe([(-6, C, 1), (-7, C, 1), (-7, C - 1, 1), (-7, -1, 1), (-7, -1, 12), (-6, -1, 12), (-6, 0, 12)], "power")
    R.pipe([(0, 0, 0), (0, -1, 0), (1, -1, 0), (1, -1, 12), (-5, -1, 12)], "power")
    R.cams = [dict(n="hero", pos=(-7, 20, 38), at=(0, 7.4, 0), fov=43, sun=.45, env=.45, ex=1.25), dict(n="door", pos=(1.6, 2.7, 19), at=(0, 8, 0), fov=74, sun=.25, env=.3, ex=1.25), dict(n="top", pos=(0, 56, 12), at=(0, 2, 0), fov=40)]
    return R
