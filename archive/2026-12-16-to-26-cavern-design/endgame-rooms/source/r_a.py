from kit import *


def assembly():
    R = Room("er02-assembly-line", "Assembly Line", name="The Glass Works")
    X, Z, H = 13, 10, 8
    R.floor(X)
    # garden strips north and south of the glass hall: the trees that stand round the real Transparent Factory
    for sz in (-1, 1):
        for x in range(-12, 13):
            for z in (11, 12): R.put(x, 0, sz * z, "grass"); 
            if abs(x) > 2 or sz < 0: R.put(x, 1, sz * 12, "hedge") if x % 6 else None; R.put(x, 1, sz * 11, R.rg.choice(["fern", "my_whi", "tgrass", "gl_yel", "fern"]))
        for x in (-11, -5, 5, 11): R.rm(x, 1, sz * 12); R.tree(x, sz * 12, "silleaf", "sillog", 3, 1.7)
    for x in range(-13, 14):
        for z in range(-13, 14):
            for h in range(1, 9):
                if (abs(x) > 13 or abs(z) > 13): R.rm(x, h, z)
    for (x, h, z) in list(R.c):
        if h and (abs(x) > 13 or abs(z) > 13 or abs(z) <= 10): R.rm(x, h, z)
    hall(R, -X, X, -Z, Z, H, step=4, off=1, roof=lambda x, z: "marble" if abs(x) == X or abs(z) == Z or (x + X + 1) % 4 == 0 else "basalt" if z in (-5, 5) else "clear")
    # birch floor under the line, yellow and black lines round it
    R.box(-11, 11, 0, 0, -4, 4, "birch"); R.frame(-11, 11, 0, -4, 4, "c_yellow")
    for x in range(-11, 12):
        for z in (-4, 4): R.put(x, 0, z, "c_black" if x % 2 else "c_yellow")
    R.machine("assembly_line", -4, 0, 1, "w")
    # eight orange robot arms in different poses
    def arm(x, s, pose):
        z = 4 * s
        R.put(x, 1, z, "darkst"); R.put(x, 2, z, "c_orange"); R.put(x, 3, z, "c_orange")
        if pose == 0:                                                      # reaching over the line
            R.put(x, 4, z, "c_orange"); R.put(x, 5, z, "darkst"); R.put(x, 5, z - s, "c_orange"); R.put(x, 5, z - 2 * s, "c_orange"); R.put(x, 5, z - 3 * s, "darkst"); R.put(x, 4, z - 3 * s, "bars")
        elif pose == 1:                                                    # folded back, tool up
            R.put(x, 4, z, "darkst"); R.put(x, 4, z + s, "c_orange"); R.put(x, 5, z + s, "c_orange"); R.put(x, 6, z + s, "darkst"); R.put(x, 6, z, "c_orange"); R.put(x, 6, z - s, "c_orange"); R.put(x, 5, z - s, "bars")
        else:                                                              # welding low at the glass
            R.put(x, 4, z, "darkst"); R.put(x, 4, z - s, "c_orange"); R.put(x, 3, z - s, "c_orange"); R.put(x, 2, z - s, "e_lblue")
    for i, x in enumerate((-6, -2, 2, 6)): arm(x, 1, (2, 0, 2, 1)[i]); arm(x, -1, (1, 0, 2, 0)[i])
    # eleven part bins on the north wall, one for every item slot, with a belt in front
    CO = ["yellow", "cyan", "orange", "lime", "blue", "green", "red", "purple", "white", "pink", "lblue"]
    for i, c in enumerate(CO):
        x = -10 + 2 * i
        for h in (1, 2, 3): R.put(x, h, -9, "c_" + c); R.put(x + 1, h, -9, "slate") if i < 10 else None
        R.put(x, 2, -9, "e_" + c)
    R.box(-11, 11, 4, 4, -9, -9, "marble")
    for x in range(-11, 12): R.put(x, 1, -8, "conv")
    for z in range(-7, 0): R.put(-9, 1, z, "conv")
    # visitor gallery over the bins, stair at the east end
    R.box(-12, 8, 5, 5, -9, -7, "g_lime")
    for x in range(-12, 9):
        for z in (-9, -7): R.put(x, 5, z, "marble")
        R.put(x, 6, -7, "pane_white")
    for i in range(5):
        for z in (-9, -8, -7): R.put(12 - i, 1 + i, z, "mst", "w"); R.box(12 - i, 12 - i, 1, i, z, z, "marble") if i else None
    # overhead crane
    for z in (-6, 7): R.box(-12, 12, 7, 7, z, z, "darkst")
    R.box(8, 9, 7, 7, -5, 6, "c_yellow"); R.put(8, 6, 2, "darkst"); R.put(8, 5, 2, "bars"); R.put(8, 4, 2, "hopper"); R.put(8, 3, 2, "bronze")
    # tower of finished fragments at the output end
    cyl(R, 10, 0, 2, 0, 7, "clear", None, None)
    for h in range(1, 8):
        for a, b in ((-2, 0), (2, 0), (0, 2), (0, -2)): R.put(10 + a, h, b, "marble")
    for i, c in enumerate(CO[:9]):
        t = i * 80; x, z = polar(1, t); R.put(10 + round(x), 1 + i * 6 // 8, round(z), "e_" + c)
    # ways: door, path, visitor path along the line
    R.door(0, Z, "s", high=4, half=2); R.path((0, 13), (0, 6), "g_white", lights=False)
    for x in range(-12, 13):
        for z, k in ((5, "marble"), (6, "light" if x % 8 == 0 else "g_white"), (7, "marble")): R.put(x, 0, z, k)
    R.service(-9, 9, "n")
    for x in (5, 8): R.put(x, 1, 9, "bench", "n")
    for x in (-12, 12, 11): R.put(x, 1, 9, "leafb"); R.put(x, 2, 9, "leafb") if abs(x) == 12 else None
    R.pipe([(0, 0, 0), (0, -1, 0), (0, -1, 5), (-8, -1, 5), (-8, -1, 9), (-9, -1, 9), (-9, 0, 9)], "power")
    R.pipe([(-1, 2, -2), (-1, 2, -3), (-1, -1, -3), (-10, -1, -3), (-10, -1, 9), (-10, 0, 9)], "me")
    R.cams = [dict(n="hero", pos=(-20, 17, 29), at=(0, 1.5, 0), fov=43, sun=.7, env=.7, hide=lambda x, h, z: h >= 7 or (z == Z and h > 1) or (x <= -X and h > 1) or (z > Z and h > 1 and x < 9)),
              dict(n="door", pos=(-9.5, 3.2, 8.4), at=(3, 2.6, -2), fov=74, sun=.5, env=.6), dict(n="top", pos=(0, 38, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 7)]
    return R


def cleanroom():
    R = Room("er03-cleanroom", "Cleanroom", name="The White Room")
    X, H = 13, 8
    R.floor(X, k="marble")
    hall(R, -X, X, -X, X, H, step=13, off=0, sill=0, glass="shale", roof=lambda x, z: "marble" if max(abs(x), abs(z)) in (13, 8) or x == 0 or z == 0 and max(abs(x), abs(z)) > 8 else "shale" if max(abs(x), abs(z)) > 8 else None)
    # visitor corridor all the way round
    for x in range(-12, 13):
        for z in range(-12, 13):
            m = max(abs(x), abs(z))
            if m == 10: R.put(x, 0, z, "light" if (x + z) % 8 == 2 else "g_lblue")
            if m == 12: R.put(x, 0, z, "basalt")
    # the lab: white, raised floor with vents, ceiling of filters and lamps
    for x in range(-8, 9):
        for z in range(-8, 9):
            m = max(abs(x), abs(z))
            if m == 8:
                for h in range(1, 7): R.put(x, h, z, "c_white" if abs(x) == abs(z) or h == 6 or (x % 4 == 0 and z % 4 == 0) else "clear")
                R.put(x, 0, z, "c_white")
            else: R.put(x, 0, z, "grate" if x % 2 and z % 2 else "c_white")
            R.put(x, 7, z, "c_white" if m == 8 or x % 3 == 0 or z % 3 == 0 else "light" if (x // 3 + z // 3) % 2 == 0 else "c_silver")
    # a silicon wafer, chip by chip, with the lab standing on it
    IR = ["c_lblue", "c_cyan", "c_lime", "c_yellow", "c_pink", "c_magenta", "c_purple", "c_blue"]
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z)
            if d <= 7.4: R.put(x, 0, z, "siliB" if d > 6.6 else "c_silver" if x % 3 == 0 or z % 3 == 0 else IR[int((math.degrees(math.atan2(x, z)) + d * 24) // 45) % 8])
    R.machine("cleanroom", 0, -1, 1, "s"); R.put(0, 2, -3, "e_white")
    # three laser benches: red burns logic, blue memory, yellow processors
    for (x, z, c) in ((-6, -3, "red"), (6, -3, "yellow"), (-6, 3, "blue")):
        for a in (-1, 0, 1): R.put(x, 1, z + a, "quartz" if a else "iron")
        R.put(x, 2, z, "p_silver"); R.put(x, 6, z, "sky"); R.put(x, 5, z, "e_" + c)
        for h in (3, 4): R.put(x, h, z, "pane_" + c)
        R.put(x, 0, z, "e_" + c)
        for a in (-1, 1): R.put(x, 0, z + a, "c_" + c)
    # yellow bay for the lithography bench
    for x in range(4, 8):
        for z in range(-7, 0):
            if R.get(x, 7, z) == "light": R.put(x, 7, z, "e_yellow")
    for z in range(-7, 1):
        for h in range(1, 7): R.put(8, h, z, "g_yellow") if z % 4 else None
    # wafer pods riding a ceiling rail round the lab, as in a real chip plant
    for x in range(-11, 12):
        for z in (-11, 11): R.put(x, 7, z, "iron")
    for z in range(-11, 12):
        for x in (-11, 11): R.put(x, 7, z, "iron")
    for (x, z) in ((-11, -8), (-11, -1), (-11, 7), (11, -5), (11, 3), (-6, -11), (2, -11), (8, -11), (7, 11), (-7, 11)): R.put(x, 6, z, "c_orange")
    # airlock with a blue air shower
    for z in range(4, 8):
        for h in range(1, 5):
            for x in (-2, 2): R.put(x, h, z, "clear" if z in (5, 6) else "c_white")
        for x in (-2, -1, 0, 1, 2): R.put(x, 5, z, "e_lblue" if x == 0 else "c_white")
        for x in (-1, 0, 1): R.put(x, 0, z, "e_lblue" if x == 0 else "grate" if z % 2 else "c_white")
    R.door(0, 8, "s", high=3, frame="c_white", depth=0); R.door(0, X, "s", high=4, half=1, depth=0)
    R.path((0, 13), (0, 9), "g_lblue", lights=False)
    R.service(-5, 12, "n")
    for x in (5, 8): R.put(x, 1, 12, "bench", "n")
    for sx in (-1, 1):
        for sz in (-1, 1): 
            for h in (1, 2, 3): R.put(sx * 12, h, sz * 12, "silleaf")
    R.pipe([(0, 0, -3), (0, -1, -3), (-1, -1, -3), (-1, -1, 12), (-5, -1, 12), (-5, 0, 12)], "power")
    R.pipe([(1, 2, -6), (1, 2, -7), (1, -1, -7), (3, -1, -7), (3, -1, 11), (-4, -1, 11)], "n2")
    R.pipe([(-3, 2, -3), (-4, 2, -3), (-4, -1, -3), (-4, -1, 10), (-6, -1, 10), (-6, -1, 12), (-6, 0, 12)], "me")
    R.cams = [dict(n="hero", pos=(-15, 24, 21), at=(0, .5, -.5), fov=42, sun=.5, env=.55, ex=1.0, hide=lambda x, h, z: h >= 7 or (h >= 6 and max(abs(x), abs(z)) < 9) or (z >= 12 and h > 2) or (x <= -12 and h > 2) or (z > 8 and h == 6)),
              dict(n="door", pos=(.6, 2.7, 9.6), at=(-1.2, 2.6, -6), fov=78, sun=.3, env=.4, ex=1.0), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 6)]
    return R


def foundry():
    R = Room("er04-hyperalloy-foundry", "Hyperalloy Foundry", name="The Six Crucibles")
    A = 13.45; ap = A * math.sqrt(3) / 2
    def hx(x, z): return max(abs(z), abs(x) * math.sqrt(3) / 2 + abs(z) / 2)             # corners east and west
    N = 14
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            q = hx(x, z)
            if q > ap + .4: continue
            wall = q > ap - .6
            R.put(x, 0, z, "marble" if wall else "basalt"); R.put(x, 8, z, "marble" if wall else None if q < 4.4 else "basalt" if q < 10.6 else "marble")
            if wall:
                for h in range(1, 8): R.put(x, h, z, "basalt" if h == 1 else "nbrick" if h in (2, 6) or (abs(x) + abs(z)) % 4 == 0 else "g_orange" if h < 6 else "marble")
    for b in (30, 90, 150, 210, 270, 330):
        x, z = polar(A - .4, b); x, z = round(x * .985), round(z * .985)
        for a in (-1, 0, 1):
            for e in (-1, 0, 1):
                if hx(x + a, z + e) <= ap + 1.4 and abs(a) + abs(e) < 2 and abs(x + a) < 14:
                    for h in range(0, 9): R.put(x + a, h, z + e, "marble")
        for t in range(100):                                                              # roof ribs with lamps
            r = 4.6 + (A - 5.2) * t / 99; p = (round(x / A * r), round(z / A * r)); R.put(p[0], 8, p[1], "marble"); R.put(p[0], 7, p[1], "warm" if t in (33, 66) else R.get(p[0], 7, p[1]))
    # six metals, six crucibles, six pours into one ring
    MET = [("Enderium", "cyan", "ender"), ("End steel", "yellow", "endst"), ("Desh", "orange", "bronze"), ("Manyullyn", "purple", "manyu"), ("Iridium", "white", "iridi"), ("Tungsten", "lblue", "steelb")]
    R.disc(6.6, 0, "marble"); R.disc(5.7, 0, "e_orange", r0=4.3); R.disc(4.3, 0, "darkst")
    for (n, c, rim), b in zip(MET, (210, 270, 330, 30, 90, 150)):
        ux, uz = polar(1, b); cx, cz = round(ux * 9.6), round(uz * 9.6)
        for r2 in range(11, 16):                                                          # the runner in the floor
            x, z = round(ux * r2 / 2), round(uz * r2 / 2)
            if R.get(x, 0, z) != "e_orange": R.put(x, 0, z, "e_" + c)
        for a in range(-2, 3):
            for e in range(-2, 3):
                d = math.hypot(a, e)
                if d > 2.5: continue
                in_ = d < 1.5
                R.put(cx + a, 1, cz + e, "graph"); R.put(cx + a, 2, cz + e, "e_" + c if in_ and d < .5 else "graph"); R.put(cx + a, 3, cz + e, "e_" + c if in_ else rim)
        for r2 in range(13, 19):                                                          # the lip: melt running over the edge
            x, z = round(ux * r2 / 2), round(uz * r2 / 2); d = math.hypot(x - cx, z - cz)
            if 1.5 <= d <= 2.5: R.put(x, 3, z, "e_" + c)
            elif 2.5 < d < 3.6:
                for h in (1, 2): R.put(x, h, z, "e_" + c)
        R.marks.setdefault("pins", []).append((cx, 5, cz, n))
    R.ringpath(8, "g_orange", lights=False) if False else None
    R.machine("hyperalloy_foundry", 0, 2, 1, "s"); R.put(0, 2, 0, "e_orange"); R.put(0, 3, 0, "e_yellow")
    # copper hood hanging from the open eye of the roof
    for h, r0, r1 in ((6, 3.9, 5.0), (7, 3.2, 4.2), (8, 2.6, 3.8)): R.disc(r1, h, "copper" if h != 7 else "rusty", r0=r0)
    for b in (0, 60, 120, 180, 240, 300):
        x, z = map(round, polar(4.4, b)); R.put(x, 6, z, "warm")
    for sx in (-4, 4):
        for z in (-1, 1): R.put(sx, 7, z, "warm")
    # ladle on its crane beam
    for x in range(-11, 12):
        if hx(x, 8) < ap - .8: R.put(x, 7, 8, "c_yellow")
    R.put(-3, 6, 8, "bars"); R.put(-3, 5, 8, "bars")
    for a in (-1, 0, 1):
        for e in (-1, 0, 1): R.put(-3 + a, 4, 8 + e, "e_orange" if a == e == 0 else "graph")
    # ingot stacks and anvils
    for (x, z, k) in ((10, 5, "ender"), (10, 6, "manyu"), (-10, 5, "bronze"), (-10, 6, "iridi"), (10, -5, "steelb"), (-10, -5, "endst")): R.put(x, 1, z, k); R.put(x, 2, z, "asl")
    R.put(9, 1, -6, "anvil", "e"); R.put(-9, 1, -6, "anvil", "e")
    zz = int(ap); R.door(0, zz, "s", high=4, half=2, depth=1); R.path((0, zz), (0, 7), "g_orange", lights=False)
    for z in (5, 6): R.put(-1, 0, z, "marble"); R.put(1, 0, z, "marble"); R.put(0, 0, z, "g_orange")
    R.service(0, -11, "s")
    R.pipe([(0, 0, 0), (0, -1, 0), (0, -1, -11), (0, 0, -11)], "power")
    R.pipe([(-3, 2, 0), (-4, 2, 0), (-4, -1, 0), (-4, -1, -11), (-1, -1, -11), (-1, 0, -11)], "me")
    R.pipe([(0, 2, -3), (0, 2, -4), (0, 1, -4), (1, 1, -4), (1, -1, -4), (1, -1, -11), (1, 0, -11)], "cryo")
    R.cams = [dict(n="hero", pos=(-13, 20, 25), at=(0, .5, -.5), fov=42, sun=.45, env=.5, ex=1.2, hide=lambda x, h, z: h >= 6 or (hx(x, z) > ap - .7 and h > 1 and (z > 3 or x < -6)) or (z in (7, 8, 9) and h >= 4) or (h == 6)),
              dict(n="door", pos=(1.2, 2.7, 11), at=(-.4, 3, -4), fov=78, sun=.2, env=.3, ex=1.35), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 5)]
    return R
