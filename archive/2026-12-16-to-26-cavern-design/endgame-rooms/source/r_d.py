from kit import *


def stillhouse():
    R = Room("er11-distillation-tower", "Distillation Tower", name="The Still House")
    rg = R.rg; R.floor(13)
    oc = lambda x, z: max(abs(x), abs(z), (abs(x) + abs(z)) * .7071)                      # octagon
    r = 12.3
    for x in range(-13, 14):
        for z in range(-13, 14):
            q = oc(x, z)
            if q > r + .3: continue
            wall = q > r - .72; corner = abs(max(abs(x), abs(z)) - (abs(x) + abs(z)) * .7071) < .45
            R.put(x, 0, z, "marble" if wall else "darkoak" if q < 11.6 else "basalt")
            if wall:
                for h in range(1, 8): R.put(x, h, z, "marble" if corner or h == 7 else "basalt" if h == 1 else "g_orange" if h in (2, 3, 5, 6) else "copper")
            R.put(x, 8, z, "marble" if wall or 5.3 < q <= 6.1 or (corner and q > 5) else None if q <= 5.3 else "darkoak" if (x + z) % 5 else "warm")
    # gallery at half height, open in the middle, with a curved stair
    for x in range(-12, 13):
        for z in range(-12, 13):
            q = oc(x, z)
            if 6.0 < q <= 8.4 and not (z > 4 and abs(x) < 4): R.put(x, 4, z, "marble" if q <= 6.7 or q > 7.7 else "g_orange"); 
            if 5.4 < q <= 6.0 and not (z > 4 and abs(x) < 4): pass
    for x in range(-12, 13):
        for z in range(-12, 13):
            if R.get(x, 4, z) == "marble" and 6.0 < oc(x, z) <= 6.7 and (x + z) % 2 == 0: R.put(x, 5, z, "mwall")
    for (x, z) in ((6, 6), (-6, 6), (6, -6), (-6, -6), (8, 0), (-8, 0), (0, -8)):
        for h in (1, 2, 3): R.put(x, h, z, "copper" if h == 2 else "marble")
    # the column in the middle, wrapped in rings from pitch black at the foot to white at the top
    R.machine("distillation_tower", 0, 1, 1, "s")
    FR = [("c_black", 4.3), ("t_brown", 4.0), ("t_orange", 3.7), ("c_orange", 3.4), ("c_yellow", 3.1), ("e_yellow", 2.9), ("e_white", 2.6)]
    for h, (k, q) in enumerate(FR, 1):
        for x in range(-5, 6):
            for z in range(-5, 6):
                d = math.hypot(x, z)
                if q - .8 < d <= q + .1 and max(abs(x), abs(z)) >= 2 and not (z > 1 and abs(x) <= 1 and h <= 3) and (h % 2 == 0): R.put(x, h, z, k)
    R.disc(4.6, 0, "c_black"); R.disc(3.2, 0, "t_brown")
    # two copper pot stills with swan necks
    for sx in (-1, 1):
        cx, cz = sx * 9, -4
        for h, q in ((1, 2.2), (2, 2.6), (3, 2.2)):
            for a in range(-3, 4):
                for b in range(-3, 4):
                    if math.hypot(a, b) <= q: R.put(cx + a, h, cz + b, "copper" if h != 2 or math.hypot(a, b) < 2 or (a + b) % 2 else "bronze") if oc(cx + a, cz + b) < r - .8 else None
        R.put(cx - sx * 2, 1, cz, "e_orange"); 
        for h in (4, 5, 6): R.put(cx, h, cz, "copper")
        R.line((cx, 6, cz), (sx * 4, 6, cz + 1), "copper"); 
        R.put(cx, 7, cz, "bronze")
    # four outlet tanks, one per product
    OUT = [("Methane, 400", "lblue", (-8, 4)), ("Ethylene, 300", "yellow", (8, 4)), ("Residue, 200", "black", (-4, -9)), ("Helium, 20", "white", (4, -9))]
    for (n, c, (x, z)) in OUT:
        for h in range(1, 4):
            for (a, b) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): R.put(x + a, h, z + b, "copper" if h in (1, 3) else ("e_" + c if c != "black" else "c_black") if a == b == 0 else "clear")
        R.marks.setdefault("pins", []).append((x, 5, z, n))
    # barrels along the wall and warm lamps under the gallery
    for (x, z) in ((-11, 2), (-11, 1), (-11, -1), (11, 2), (11, 1), (11, -1)):
        R.put(x, 1, z, "spruce"); R.put(x, 2, z, "spruce") if z != 1 else None
    for (x, z) in ((7, 0), (-7, 0), (0, -7), (5, -5), (-5, -5)): R.put(x, 3, z, "lantern", "u", over=False)
    # stair up to the gallery along the east side of the door
    for i in range(4):
        for a in (0, 1): R.put(5 + a, 1 + i, 9 - i, "mst", "n"); R.box(5 + a, 5 + a, 1, i, 9 - i, 9 - i, "marble") if i else None
    for a in (0, 1): R.put(5 + a, 4, 5, "marble")
    R.door(0, 12, "s", high=5, half=2, depth=1); R.path((0, 13), (0, 4), "g_orange", lights=False); R.put(0, 0, 10, "light"); R.put(0, 0, 6, "light")
    R.service(-5, 10, "n")
    for x in range(-13, 14):
        for z in range(-13, 14):
            if oc(x, z) > r + .3 and max(abs(x), abs(z)) < 13: R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["hedge", "my_ora", "fern", "hedge", "my_yel"]))
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 10), (-5, -1, 10), (-5, 0, 10)], "power")
    R.pipe([(0, 2, -2), (0, 2, -3), (0, -1, -3), (1, -1, -3), (1, -1, 13)], "oil")
    R.cams = [dict(n="hero", pos=(-13, 19, 25), at=(0, 2.2, -.5), fov=43, sun=.5, env=.5, ex=1.15, hide=lambda x, h, z: h >= 8 or (oc(x, z) > r - .8 and h > 1 and (z > 3 or x < -7)) or (z > 2 and h > 4)),
              dict(n="door", pos=(1.2, 2.7, 10.5), at=(-.3, 3.6, -4), fov=80, sun=.3, env=.35, ex=1.3), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 8)]
    return R


def flask():
    R = Room("er12-chemical-reactor", "Chemical Reactor", name="The Flask")
    rg = R.rg; R.floor(13, round_=3)
    # Erlenmeyer flask: wide foot, sloping shoulders, straight neck, rolled lip
    prof = {1: 9.2, 2: 9.2, 3: 8.6, 4: 7.8, 5: 7.0, 6: 6.2, 7: 5.4, 8: 4.6, 9: 3.8, 10: 3.2, 11: 3.2, 12: 3.2, 13: 4.1}
    cz = -2
    for h, q in prof.items():
        up = prof.get(h + 1, q)
        for x in range(-10, 11):
            for z in range(-10, 11):
                d = math.hypot(x, z)
                if min(q, up) - .95 < d <= q + .1:
                    b = math.degrees(math.atan2(x, z)) % 360
                    k = "g_lime" if h <= 4 else "clear"
                    if h == 13: k = "marble"
                    if 26 < b < 44 and h in (3, 5, 7): k = "marble"                         # graduation marks
                    if h == 5 and k == "clear": k = "e_lime" if int(b // 9) % 4 == 0 else "g_lime"
                    R.put(x, h, z + cz, k)
    R.disc(9.2, 0, "marble", cz=cz); R.disc(8.2, 0, "g_lime", cz=cz)
    # a benzene ring in the floor: six corners, every second bond double
    P = [polar(6.4, 60 * i) for i in range(6)]; Pi = [polar(5.0, 60 * i) for i in range(6)]
    for i in range(6):
        a, b = P[i], P[(i + 1) % 6]; R.line((a[0], 0, a[1] + cz), (b[0], 0, b[1] + cz), "basalt")
        if i % 2 == 0: a, b = Pi[i], Pi[(i + 1) % 6]; R.line((a[0], 0, a[1] + cz), (b[0], 0, b[1] + cz), "basalt")
    for a in P:
        for dx in (0, 1): R.put(a[0], 0, a[1] + cz, "light")
    R.disc(3.2, 0, "basalt", cz=cz)
    R.machine("chemical_reactor", 0, 0, 1, "s")
    # bubbles climbing towards the neck
    for i in range(44):
        h = rg.randint(4, 12); q = max(0, prof[h] - 1.8); x, z = polar(rg.uniform(0, q), rg.uniform(0, 360)); x, z = round(x), round(z) + cz
        if h == 4 and max(abs(x), abs(z - cz)) < 2 or (abs(x) < 2 and z > 2 and h < 5): continue
        R.put(x, h, z, rg.choice(["e_lime", "g_lime", "vibgl"]), over=False)
    # eleven reagent tubes in a rack round the back, one for every recipe
    TU = [("Brine", "white"), ("Sulfur dioxide", "yellow"), ("Sulfuric acid", "lime"), ("Hydrochloric acid", "green"), ("Ammonia", "lblue"), ("Nitric acid", "orange"), ("Aqua regia", "red"), ("Liquid polyethylene", "silver"), ("Polyethylene sheet", "gray"), ("Trichlorosilane", "pink"), ("Ammonium nitrate", "purple")]
    for i, (n, c) in enumerate(TU):
        b = -100 + 20 * i; x, z = polar(11.2, b); x, z = round(max(-12, min(12, x))), round(max(-12, z + cz + 1.2))
        R.put(x, 0, z, "e_" + c); R.put(x, 1, z, "darkst"); R.put(x, 2, z, "e_" + c); R.put(x, 3, z, "e_" + c); R.put(x, 4, z, "clear"); R.put(x, 5, z, "msl")
        R.marks.setdefault("pins", []).append((x, 6, z, n))
    # way in through the glass
    R.path((0, 13), (0, 2), "g_lime", lights=False); R.put(0, 0, 11, "light"); R.put(0, 0, 4, "light")
    for x in (-1, 0, 1):
        for z in range(2, 9):
            for h in range(1, 4): R.rm(x, h, z)
    for z in (6, 7):
        for h in range(1, 5):
            for sx in (-2, 2): R.put(sx, h, z, "marble")
        for x in range(-2, 3): R.put(x, 4, z, "light" if x == 0 and z == 7 else "marble")
    R.marks["doors"] = [(0, 7, "s")]
    # front beds in the two corners, service wall beside the path
    for x in range(5, 13):
        for z in range(9, 13):
            if R.get(x, 0, z) == "basalt": R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["fern", "my_lim", "tgrass", "sh_lim", "gl_lim"]))
    R.tree(9, 11, "leafb", "log", 3, 1.7); R.put(4, 1, 11, "bench", "w"); R.put(4, 1, 10, "bench", "w")
    R.service(-5, 11, "n")
    for x in range(-12, -8):
        for z in range(9, 13):
            if R.get(x, 0, z) == "basalt": R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["fern", "my_lim", "tgrass", "hedge"]))
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 13: R.rm(x, h, z)
    R.pipe([(0, 0, -1), (0, -1, -1), (-1, -1, -1), (-1, -1, 11), (-5, -1, 11), (-5, 0, 11)], "power")
    R.pipe([(-2, 2, -1), (-3, 2, -1), (-3, -1, -1), (-3, -1, 13)], "water"); R.pipe([(2, 2, -1), (3, 2, -1), (3, -1, -1), (3, -1, 13)], "h2"); R.pipe([(0, 2, -3), (0, 2, -4), (0, -1, -4), (4, -1, -4), (4, -1, 13)], "acid")
    R.cams = [dict(n="hero", pos=(-13, 17, 29), at=(0, 4.4, -1), fov=43, sun=.6, env=.6, ex=1.05), dict(n="door", pos=(.6, 2.7, 6.4), at=(-.2, 4.4, -5), fov=84, sun=.45, env=.5, ex=1.1), dict(n="top", pos=(0, 44, 10), at=(0, 1, 0), fov=40, hide=lambda x, h, z: h >= 9)]
    return R


def leacher():
    R = Room("er13-ore-leacher", "Ore Leacher", name="The Prismatic Pool")
    rg = R.rg; R.floor(13, round_=5)
    def wob(b): return .55 * math.sin(3 * math.radians(b) + 1) + .4 * math.sin(7 * math.radians(b)) + .3 * math.sin(11 * math.radians(b) + 2)
    for x in range(-12, 13):
        for z in range(-12, 13):
            d = math.hypot(x, z); b = math.degrees(math.atan2(x, -z)); w = wob(b); q = d + w * min(1, d / 9)
            if d > 12.4: continue
            if q < 3.4: k = "marble"
            elif q < 5.2: k = "e_blue" if (x * 3 + z * 5) % 4 == 0 else "g_blue"
            elif q < 6.6: k = "e_lblue" if (x + z) % 2 else "g_lblue"
            elif q < 7.5: k = "e_cyan" if (x + z) % 2 else "g_cyan"
            elif q < 8.4: k = "e_lime" if (x * 2 + z) % 3 == 0 else "c_lime"
            elif q < 9.3: k = "e_yellow" if (x + 2 * z) % 3 == 0 else "c_yellow"
            elif q < 10.4: k = "e_orange" if (x + z) % 4 == 0 else "c_orange"
            elif q < 11.6 or (int(b // 6) % 3 == 0 and q < 12.6): k = "t_orange" if (x + z) % 2 else "t_brown"
            else: k = "sand"
            R.put(x, 0, z, k)
    # mineral terraces stepping up at the back, little pools in every step
    for x in range(-13, 14):
        for z in range(-13, 14):
            d = math.hypot(x, z); b = math.degrees(math.atan2(x, -z)); w = wob(b)
            if z > 5 or R.get(x, 0, z) is None and max(abs(x), abs(z)) < 13 and d < 13: continue
            if abs(b) > 128: continue
            lift = (1 - (abs(b) / 128) ** 2) * 4.2
            hh = int(max(0, min(lift, (d + w * .8 - 10.6) * 1.9)))
            if max(abs(x), abs(z)) <= 13 and R.get(x, 0, z):
                for h in range(1, hh + 1): R.put(x, h, z, "quartz" if h == hh else "sand")
                if hh >= 1:
                    k = {1: "g_yellow", 2: "g_cyan", 3: "g_lblue", 4: "g_lblue"}[hh]
                    if (x * 7 + z * 3) % 5 < 2: R.put(x, hh, z, k)
    # steam over the hot middle
    for i in range(26):
        x, z = polar(rg.uniform(4.4, 9.4), rg.uniform(0, 360)); x, z = round(x), round(z)
        if abs(x) > 2 or z < 3: R.put(x, rg.choice([3, 4, 4, 5]), z, "cloud", over=False)
    # the leacher on its island
    R.disc(2.9, 0, "basalt"); R.machine("ore_leacher", 0, 1, 1, "s"); R.put(0, 4, -1, "rod", "u")
    # ten boulders, one for each ore it dissolves
    ORE = [("Iron", "ironore"), ("Gold", "goldore"), ("Copper", "ore0"), ("Tin", "ore1"), ("Silver", "ore2"), ("Lead", "ore3"), ("Aluminum", "ore4"), ("Nickel", "ore5"), ("Platinum", "ore6"), ("Iridium", "ore7")]
    for i, (n, k) in enumerate(ORE):
        b = 38 + 284 / 9 * i + 0 if i < 5 else 0
        b = 180 + (26 + 25 * (i + .4)) * (1 if i < 5 else 0) + (-(26 + 25 * (i - 5 + .4))) * (1 if i >= 5 else 0)
        x, z = map(round, polar(9.4, b)); g = next((h for h in range(6, 0, -1) if R.get(x, h, z)), 0)
        for (a, h, e) in ((0, 1, 0), (1, 1, 0), (0, 1, 1), (0, 2, 0), (-1, 1, 0)):
            R.put(x + a, g + h, z + e, k if (a + h + e) % 2 else "stone")
            for q in range(g + h - 1, 0, -1):                                             # stands on the step below instead of hanging over it
                if R.get(x + a, q, z + e) is None: R.put(x + a, q, z + e, "stone")
        R.marks.setdefault("pins", []).append((x, g + 4, z, n + " ore"))
    # bridge in, a mine cart line for the ore on its west side
    R.path((0, 13), (0, 4), "g_yellow", lights=False); R.put(0, 0, 11, "light"); R.put(0, 0, 6, "light"); R.put(0, 0, 3, "light")
    for z in range(3, 14):
        for sx in (-2, 2): 
            if z % 2 == 0 and z < 11: R.put(sx, 1, z, "mwall"); R.put(sx, 0, z, "marble")
    for z in range(1, 13): R.put(-3, 0, z, "cobble"); R.put(-3, 1, z, "rail")
    R.put(-3, 1, 0, "hopper"); R.put(-3, 0, 0, "cobble")
    R.marks["doors"] = [(0, 13, "s")]
    for x in range(-8, -3):
        for z in (9, 10, 11): R.put(x, 0, z, "marble") if R.get(x, 0, z) else None; [R.rm(x, h, z) for h in range(1, 6)]
    R.service(-6, 11, "n"); R.put(4, 1, 11, "bench", "w"); R.put(3, 0, 11, "marble"); R.put(2, 0, 11, "marble"); R.put(4, 0, 11, "marble")
    # palms are too tall for a low floor, so dry grass and yellow flowers mark the rim
    for x in range(-13, 14):
        for z in range(-13, 14):
            if R.get(x, 0, z) == "basalt" and 12.4 < math.hypot(x, z) and max(abs(x), abs(z)) < 13 and R.get(x, 1, z) is None: R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["tgrass", "my_yel", "fern", "my_ora"]))
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 11), (-6, -1, 11), (-6, 0, 11)], "power")
    R.pipe([(0, 2, -2), (0, 2, -3), (0, -1, -3), (1, -1, -3), (1, -1, 13)], "acid")
    R.pipe([(2, 2, 0), (3, 2, 0), (3, -1, 0), (3, -1, 11), (-5, -1, 11)], "me")
    R.cams = [dict(n="hero", pos=(-12, 19, 26), at=(0, 1, -.5), fov=43, sun=.8, env=.7, ex=1.0), dict(n="door", pos=(1, 3.0, 13), at=(-.4, 2.0, -3), fov=74, sun=.7, env=.6, ex=1.05), dict(n="top", pos=(0, 42, 6), at=(0, 1, 0), fov=40)]
    return R
