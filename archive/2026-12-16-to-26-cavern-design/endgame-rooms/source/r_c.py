from kit import *


def powerplant():
    R = Room("er08-chemical-power-plant", "Chemical Power Plant", name="The Test Stand")
    R.floor(13); rg = R.rg
    # flame trench: brick pit floor, runs east from the plant to a curved deflector
    R.box(-4, 12, 0, 0, -8, 0, "nbrick"); R.frame(-4, 12, 0, -9, 1, "marble")
    for x in range(-3, 12):
        for z in range(-7, 0):
            if (x + z) % 2 == 0 and abs(z + 4) < 3: R.put(x, 0, z, "magma")
    for x in range(-3, 13): 
        for z in (-9, 1): R.put(x, 0, z, "c_yellow" if x % 2 else "c_black")
    # the plant, side on to the plume
    R.machine("chemical_power_plant", -8, -2, 1, "s"); R.put(-8, 2, -4, "e_orange"); R.put(-8, 3, -4, "e_yellow")
    # copper bell pointing east: four rings growing wider
    cz, ch = -4, 4
    for x, rr, k in ((-5, 1.2, "steelb"), (-4, 1.6, "copper"), (-3, 2.2, "copper"), (-2, 2.8, "copper"), (-1, 3.2, "bronze")):
        for a in range(-4, 5):
            for b in range(-4, 5):
                d = math.hypot(a, b)
                if rr - 1.0 < d <= rr + .25 or (x == -5 and d <= rr): R.put(x, ch + a, cz + b, k) if ch + a >= 1 else None
    # frozen plume with shock diamonds, white inside, orange and light blue outside
    for x10 in range(-30, 105, 5):
        x = x10 / 10; w = .55 + 2.0 * abs(math.sin((x + 3) * math.pi / 4.6)) * (1 - max(0, x) * .045); 
        for a in range(-3, 4):
            for b in range(-3, 4):
                d = math.hypot(a, b); xi = round(x)
                if d <= w * .5 or d < .3: R.put(xi, ch + a, cz + b, "e_white")
                elif d <= w and R.get(xi, ch + a, cz + b) != "e_white": R.put(xi, ch + a, cz + b, "e_orange")
                elif d <= w + .7 and R.get(xi, ch + a, cz + b) is None: R.put(xi, ch + a, cz + b, "g_lblue")
    # deflector: a brick quarter pipe that throws the steam up
    for z in range(-8, 1):
        for x, h1 in ((12, 6), (11, 2)):
            for h in range(1, h1 + 1): R.put(x, h, z, "nbrick" if h % 3 else "fiery")
        R.put(11, 3, z, "nbrick") if abs(z + 4) > 2 else None
    for i in range(34):
        x, h, z = 11 - abs(int(rg.gauss(0, 1.6))), rg.randint(5, 8), -4 + int(rg.gauss(0, 2.4))
        if R.get(x, h, z) is None and -9 <= z <= 1: R.put(x, h, z, "cloud")
    # hydrogen sphere and the half as big oxygen sphere, on legs, 2 to 1 like the recipe
    ball(R, (8, 5, 8), 3.4, "c_white", core="e_red", band=lambda a, h, b: "c_red" if h == 0 else "light" if (h == 0 and a == 0) else None)
    ball(R, (-8, 4, 5), 2.4, "c_white", core="e_lblue", band=lambda a, h, b: "c_lblue" if h == 0 else None)
    for (x, z, rr, hh) in ((8, 8, 3, 3), (-8, 5, 2, 2)):
        for a in (-1, 1):
            for b in (-1, 1):
                for h in range(1, hh + 1): R.put(x + a * (rr - 1), h, z + b * (rr - 1), "darkst", over=False)
    for x in range(4, 13): R.put(x, 0, 12, "msl") if False else None
    # frosted feed pipes over the blast wall
    for (pts, k) in (([(8, 5, 4), (8, 5, 3), (8, 7, 3), (-6, 7, 3), (-6, 7, -1), (-6, 5, -1)], "alum"), ([(-8, 6, 5), (-8, 7, 5), (-8, 7, -4), (-8, 5, -4)], "alum")):
        for a, b in zip(pts, pts[1:]): R.line(a, b, k, over=False)
    for x in (4, 0, -4): R.put(x, 7, 3, "snow")
    # blast wall with a viewing slit between the visitors and the flame
    for x in range(-4, 13):
        for h in (1, 2, 3): R.put(x, h, 3, "basalt" if h == 1 or x % 4 == 0 else "g_orange")
        R.put(x, 4, 3, "marble" if x % 4 else "light")
    # visitor side
    R.path((0, 13), (0, 5), "g_orange", lights=False)
    for x in range(-12, 5):
        if x < -4 or x > 1: pass
    for z in range(-1, 10):                                                               # way round the blast wall to the controller
        pass
    R.path((1, 6), (-4, 6), "g_orange", lights=False)
    for x in range(-12, -3):
        for z in range(-1, 3): R.put(x, 0, z, "marble" if z in (-1, 2) else "g_orange" if z == 0 else "marble") if z != 2 or True else None
    for x in range(-5, -3):
        for z in range(2, 6): R.put(x, 0, z, "marble")
    R.put(-4, 0, 4, "light"); R.put(-9, 0, 0, "light"); R.put(0, 0, 8, "light"); R.put(3, 0, 6, "light")
    # water running back out in an open channel
    for x in range(-12, -4): R.put(x, 0, -11, "g_blue"); R.put(x, 0, -10, "marble"); R.put(x, 0, -12, "marble")
    for (x, z) in ((-12, -13), (-4, -11)): pass
    R.service(-5, 11, "n")
    for x in (3, 5): pass
    for (x, z, f) in ((2, 9, "w"), (2, 11, "w")): R.put(x, 1, z, "bench", f)
    for x in range(-12, -9):
        for z in range(9, 13): R.put(x, 0, z, "grass"); R.put(x, 1, z, rg.choice(["hedge", "my_ora", "fern", "hedge"]))
    for x in range(2, 5):
        for z in (12,): R.put(x, 0, z, "grass"); R.put(x, 1, z, "hedge")
    R.marks["doors"] = [(0, 13, "s")]
    R.marks["pins"] = [(8, 9, 8, "Hydrogen, two parts"), (-8, 7, 5, "Oxygen, one part")]
    R.pipe([(-8, 0, -4), (-8, -1, -4), (-8, -1, -3), (-3, -1, -3), (-3, -1, 11), (-5, -1, 11), (-5, 0, 11)], "power")
    R.cams = [dict(n="hero", pos=(17, 19, 22), at=(0, 2.0, -1.5), fov=43, sun=.45, env=.5, ex=1.1),
              dict(n="door", pos=(1.5, 2.7, 11.5), at=(1.0, 3.6, -3), fov=78, sun=.3, env=.35, ex=1.15), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42)]
    return R


def electrolytic():
    R = Room("er09-electrolytic-cell", "Electrolytic Cell", name="The Water Molecule")
    R.floor(13); rg = R.rg
    O = (0, -4); rO, rH = 8.4, 4.7; Hs = [(-9, 3), (9, 3)]                                # angle between the bonds: 104 degrees, as in real water
    inO = lambda x, z, h=0, s=0: math.sqrt((x - O[0]) ** 2 + (z - O[1]) ** 2 + h * h) < rO - s
    inH = lambda x, z, h=0, s=0: any(math.sqrt((x - a) ** 2 + (z - b) ** 2 + h * h) < rH - s for a, b in Hs)
    for x in range(-12, 13):
        for z in range(-12, 13):
            if inO(x, z, 0, .4): R.put(x, 0, z, "basalt")
            elif inH(x, z, 0, .4): R.put(x, 0, z, "basalt")
            else: R.put(x, 0, z, "grass")
    dome(R, (0, 0, -4), rO, "marble", "g_lblue", n=12, rings=(1,), cut=lambda x, h, z: inH(x, z, h) or abs(x) > 13 or abs(z) > 13)
    for a, b in Hs: dome(R, (a, 0, b), rH, "marble", "g_red", n=8, rings=(1,), cut=lambda x, h, z: inO(x, z, h) or abs(x) > 13 or abs(z) > 13)
    # Bohr floor: two shells of electrons round the cell, 2 and 6
    R.disc(6.9, 0, "marble", cz=-4, r0=6.1); R.disc(3.6, 0, "marble", cz=-4, r0=2.9)
    for i in range(6): x, z = map(round, polar(6.5, 30 + 60 * i)); R.put(x, 0, z - 4, "light")
    for i in range(2): x, z = map(round, polar(3.2, 90 + 180 * i)); R.put(x, 0, z - 4, "light")
    R.disc(6.1, 0, "g_lblue", cz=-4, r0=5.2)
    R.machine("electrolytic_cell", 0, -2, 1, "s")
    # lightning frozen in the air above the cell
    bolt = [(0, 8, -4), (1, 7, -4), (0, 6, -5), (1, 5, -4), (0, 5, -3)]
    for (x, h, z) in ((0, 7, -4), (1, 7, -4), (1, 6, -4), (1, 6, -5), (0, 5, -5), (1, 5, -5), (2, 5, -6), (-1, 5, -4), (-1, 6, -3), (-2, 5, -3), (3, 4, -6), (-3, 4, -2)): R.put(x, h, z, "e_white" if (x + h) % 2 else "e_yellow")
    # gas columns: two tall ones of hydrogen for every short one of oxygen
    for (x, z, c, t) in ((-5, -7, "red", 5), (5, -7, "red", 5), (0, -10, "lblue", 3)):
        for h in range(1, t + 1): R.put(x, h, z, "marble" if h in (1,) else "e_" + c if (h % 2 == 0) else "g_" + c)
        R.put(x, t + 1, z, "marble") if t < 5 else R.put(x, t + 1, z, "iron")
    # one proton with its electron ring in each hydrogen dome
    for a, b in Hs:
        R.disc(2.9, 0, "marble", a, b, r0=2.1); R.disc(1.2, 0, "e_red", a, b)
        R.put(a, 1, b, "marble"); R.put(a, 2, b, "e_white"); R.put(a, 3, b, "marble")
        for q in range(0, 360, 6):
            x, z = polar(2.2, q); R.put(a + x, round(2 + math.sin(math.radians(q + 40)) * .7), b + z, "gold", over=False)
    # open the shells where domes meet, and the way in between the two hydrogens
    for x in range(-13, 14):
        for z in range(-13, 14):
            for h in range(1, 4):
                if R.get(x, h, z) in ("marble", "g_lblue", "g_red") and ((3 <= abs(x) <= 8 and -1 <= z <= 3 and inO(x, z, 0, -1.2) and inH(x, z, 0, -1.4) and abs(z - 1) < 2)): R.rm(x, h, z)
    R.path((0, 13), (0, 0), "g_lblue", lights=False); R.put(0, 0, 9, "light"); R.put(0, 0, 1, "light")
    for x in (-1, 0, 1):
        for z in range(2, 6):
            for h in (1, 2, 3): R.rm(x, h, z)
    for h in range(1, 5):
        for sx in (-2, 2): R.put(sx, h, 4, "marble")
    for x in range(-2, 3): R.put(x, 4, 4, "light" if x == 0 else "marble")
    R.marks["doors"] = [(0, 4, "s")]
    # front garden and the service wall in the open, beside the path
    for x in range(-12, 13):
        for z in range(-12, 13):
            if R.get(x, 0, z) == "grass" and R.get(x, 1, z) is None:
                if rg.random() < .7: R.put(x, 1, z, rg.choice(["fern", "tgrass", "my_cya", "my_whi", "fern", "gl_lbl"]))
    for (x, z) in ((-11, 11), (11, 11), (11, -11), (-11, -11)): R.rm(x, 1, z); R.tree(x, z, "silleaf", "sillog", 3, 1.6)
    for x in range(-7, -1):
        for z in (9, 10, 11): R.put(x, 0, z, "marble" if z < 11 or True else None); R.rm(x, 1, z)
    R.service(-4, 11, "n"); R.put(4, 1, 9, "bench", "w"); R.put(4, 1, 11, "bench", "w"); R.rm(3, 1, 9); R.rm(3, 1, 11); R.put(3, 0, 9, "marble"); R.put(3, 0, 11, "marble"); R.put(2, 0, 9, "marble"); R.put(2, 0, 11, "marble"); R.rm(2, 1, 9); R.rm(2, 1, 11)
    for (x, h, z) in list(R.c):
        if max(abs(x), abs(z)) > 13: R.rm(x, h, z)
    R.pipe([(0, 0, -3), (0, -1, -3), (-1, -1, -3), (-1, -1, 11), (-4, -1, 11), (-4, 0, 11)], "power")
    R.pipe([(0, 2, -5), (0, 2, -6), (0, -1, -6), (1, -1, -6), (1, -1, 13)], "water")
    R.pipe([(-2, 2, -3), (-3, 2, -3), (-3, -1, -3), (-3, -1, 3), (-7, -1, 3)], "h2"); R.pipe([(2, 2, -3), (3, 2, -3), (3, -1, -3), (3, -1, -10), (1, -1, -10)], "o2")
    R.cams = [dict(n="hero", pos=(-12, 19, 26), at=(0, 1.6, -1), fov=43, sun=.7, env=.65, ex=1.05), dict(n="door", pos=(.6, 2.7, 3), at=(-.2, 3.4, -6), fov=82, sun=.4, env=.45, ex=1.15), dict(n="top", pos=(0, 42, 6), at=(0, 1, 0), fov=40)]
    return R


def windhall():
    R = Room("er10-air-separation-plant", "Air Separation Plant", name="The Wind Hall")
    X = 13; R.floor(X)
    hall(R, -X, X, -X, X, 8, step=4, off=1, base="basalt", glass="shale", roof=lambda x, z: "marble" if max(abs(x), abs(z)) == X or z % 4 == 0 else "basalt" if x in (-6, 6) else None if z % 2 else "bsl")
    # six great fans: three push the air in from the west, three pull it out to the east
    for sx in (-1, 1):
        for cz in (-8, 0, 8):
            for a in range(-4, 5):
                for b in range(-3, 4):
                    d = math.hypot(a, b); h, z = 4 + b, cz + a
                    if abs(a) > 3: R.put(sx * 13, h, z, "marble"); continue
                    if d > 3.7: R.put(sx * 13, h, z, "marble"); continue
                    if d > 2.75: R.put(sx * 13, h, z, "basalt" if d < 3.4 else "marble"); continue
                    R.rm(sx * 13, h, z)
                    t = (math.degrees(math.atan2(a * sx, b)) + d * 14) % 72
                    if d < .6: R.put(sx * 13, h, z, "darkst")
                    elif min(t, 72 - t) * math.pi / 180 * d < .62: R.put(sx * 13, h, z, "birch" if d < 2.3 else "c_yellow")
                    else: R.put(sx * 13, h, z, "bars")
            for a in range(-4, 5):
                for b in range(-3, 4):
                    if 2.8 < math.hypot(a, b) <= 3.75: R.put(sx * 12, 4 + b, cz + a, "marble" if abs(a) + abs(b) != 3 else "light" if a == 0 or b == 0 else "marble")
            R.put(sx * 12, 4, cz, "e_lblue" if sx < 0 else "e_white")
    # streamlines: from fan to fan, bending round the plant. in the floor and as glass ribbons overhead
    GAS = ["c_blue", "c_blue", "c_blue", "c_lblue", "c_blue", "c_blue", "c_blue"]
    for z0 in range(-11, 12, 2):
        for i in range(-120, 121):
            x = i / 10; bump = 4.4 * math.exp(-(x / 5.0) ** 2) * math.exp(-(z0 / 6.5) ** 2); s = 1 if z0 >= 0 else -1
            z = z0 + s * bump * (1 if z0 else 0)
            if abs(z) < 12.4 and R.get(round(x), 0, round(z)) == "basalt": R.put(x, 0, z, "g_lblue" if abs(z0) % 4 == 1 else "slate")
    for z0, k in ((-8, "pane_white"), (-3, "pane_lblue"), (3, "pane_lblue"), (8, "pane_white")):
        last = None
        for i in range(-115, 116):
            x = i / 10; s = 1 if z0 > 0 else -1; z = z0 + s * 3.0 * math.exp(-(x / 4.6) ** 2) * math.exp(-((abs(z0) - 3) / 4) ** 2); h = 6 if abs(z0) == 3 else 5
            p = (round(x), h, round(z))
            if last and p[0] != last[0] and p[2] != last[2]: R.put(p[0], h, last[2], k, over=False)
            R.put(*p, k, over=False); last = p
    R.machine("air_separation_plant", 0, 1, 1, "s")
    R.box(-3, 3, 0, 0, -3, 3, "marble"); R.box(-2, 2, 0, 0, -2, 2, "basalt")
    R.put(0, 8, 0, "light"); R.put(0, 5, 0, "e_lblue")
    # noble gas lamps on the north wall: the plant bottles two of these itself
    for i, (n, k) in enumerate((("Helium", "helium"), ("Neon", "neon"), ("Argon", "argon"), ("Krypton", "krypton"), ("Xenon", "xenon"))):
        x = -8 + 4 * i
        for h in range(1, 7): R.put(x, h, -12, "marble" if h in (1, 6) else k)
        for sx in (-1, 1): R.put(x + sx, 1, -12, "msl")
        R.marks.setdefault("pins", []).append((x, 7, -12, n + " lamp"))
    # four gas flasks for the four outputs, as tall as their share of the air
    for i, (c, t, n) in enumerate((("blue", 5, "Nitrogen"), ("lblue", 4, "Oxygen"), ("purple", 2, "Argon"), ("yellow", 1, "Helium"))):
        x = 5 + 2 * i
        for h in range(1, t + 1): R.put(x, h, 12, "e_" + c)
        R.put(x, t + 1, 12, "marble"); R.marks["pins"].append((x, t + 2, 12, n + " out"))
    R.door(0, X, "s", high=5, half=2, depth=0); R.path((0, 13), (0, 4), "g_lblue", lights=False); R.put(0, 0, 10, "light"); R.put(0, 0, 5, "light")
    R.service(-6, 12, "n"); R.put(-10, 1, 12, "bench", "n"); R.put(-11, 1, 12, "bench", "n")
    for sx in (-1, 1):
        for z in (-4, 4): R.put(sx * 12, 0, z, "light")
        R.put(sx * 6, 0, -9, "light"); R.put(sx * 6, 0, 9, "light") if sx > 0 else R.put(-9, 0, 8, "light")
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 12), (-6, -1, 12), (-6, 0, 12)], "power")
    for (a, hh, col, x1) in ((-2, 2, "n2", 5), (2, 2, "ar", 9)):
        s = 1 if a > 0 else -1; q = 3 * s
        R.pipe([(a, hh, 0), (q, hh, 0), (q, -1, 0), (q, -1, 10 if s < 0 else 11), (x1, -1, 10 if s < 0 else 11), (x1, -1, 12)], col)
    R.cams = [dict(n="hero", pos=(-15, 19, 26), at=(0, 1.6, -.5), fov=42, sun=.6, env=.6, ex=1.05, hide=lambda x, h, z: h >= 8 or (z >= 12 and h > 2 and x < 4 and not (-9 < x < -3)) or (x <= -12 and h > 1 and z > 3) or (z == 13 and h > 1)),
              dict(n="door", pos=(4, 2.7, 11), at=(-3.4, 3.4, -5), fov=80, sun=.3, env=.4, ex=1.1), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 8)]
    return R
