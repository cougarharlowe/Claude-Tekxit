from kit import *


def cryomixer():
    R = Room("er05-cryogenic-mixer", "Cryogenic Mixer", name="The Crystal Cave")
    R.floor(13, round_=4)
    rg = R.rg; F = 12.4 / 8.2
    def nz(x, h, z): return math.sin(x * .9 + h * 1.7) + math.sin(z * 1.1 - h * .8) + math.sin((x + z) * .53)
    door = lambda x, h, z: z > 7 and abs(x) <= 2 and h <= 4
    crack = lambda x, h, z: h >= 4 and abs(z * .8 + x * .45 + 1.2 * math.sin(x * .7)) < 1.5 and abs(x) < 10                 # a long split in the roof, glazed
    # the geode: basalt rind, a band of pale stone, then ice and amethyst
    for h in range(1, 9):
        for x in range(-13, 14):
            for z in range(-13, 14):
                d = math.sqrt(x * x + z * z + (h * F) ** 2) + nz(x, h, z) * .16
                if d > 12.9 or d < 10.9 or door(x, h, z): continue
                if crack(x, h, z): R.put(x, h, z, "g_lblue" if d > 11.9 else None); continue
                R.put(x, h, z, "basalt" if d > 11.9 else ["pice", "frez", "pice", "amet", "rime", "pice", "dice"][int((nz(x * .7, h * .7, z * .7) + 3) / 6 * 6.99)])
    # frozen floor
    for x in range(-12, 13):
        for z in range(-12, 13):
            d = math.hypot(x, z)
            if d < 11.6:
                n = nz(x, 0, z); R.put(x, 0, z, "pice" if n > .9 else "g_lblue" if n < -1.3 else "dice" if n < -.5 else "rime" if n > .3 else "pice")
                if d > 9.2 and rg.random() < .55 and not (abs(x) < 3 and z > 0): R.put(x, 1, z, "snowl", str(rg.choice([2, 4, 6])), over=False)
    # crossed crystal beams, as thick as tree trunks
    BE = [((-10, 0, -6), (2, 7, -10), "crywhi", 1.0), ((10, 0, -7), (-1, 8, -6), "crywhi", 1.0), ((-11, 1, 3), (-5, 7, -5), "crywhi", .9), ((11, 1, 2), (4, 8, -4), "crywhi", 1.0),
          ((7, 0, 8), (11, 5, 0), "cryblu", .72), ((-8, 0, -9), (-11, 5, -1), "cryblu", .72), ((3, 0, -10), (9, 6, -7), "cryind", .72), ((-6, 6, 7), (-10, 1, 6), "cryvio", .72)]
    for a, b, k, t in BE:
        L = math.dist(a, b); n = int(L * 3)
        for i in range(n + 1):
            s = i / n; p = [q + (w - q) * s for q, w in zip(a, b)]; tt = t * (1 if .12 < s < .88 else .75)
            for dx in (-1, 0, 1):
                for dh in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        q = (round(p[0] + dx), round(p[1] + dh), round(p[2] + dz)); dd = math.dist(q, p)
                        if dd <= tt and 1 <= q[1] <= 8 and math.hypot(q[0], q[2]) < 12.2 and max(abs(q[0]), abs(q[2])) > 3 and not (abs(q[0]) < 3 and q[2] > 3):
                            R.put(*q, k if s < .8 else "pice")
    # small crystal clusters growing from the ice
    for (x, z, k) in ((-8, 3, "cryblu"), (-7, 8, "cryvio"), (7, 6, "crywhi"), (8, -4, "cryind"), (5, -9, "cryblu"), (-4, -10, "crywhi"), (-9, -7, "cryvio"), (4, 9, "cryblu"), (-4, 9, "cryind")):
        for (a, b, t) in ((0, 0, 3), (1, 0, 1), (0, 1, 2), (-1, 0, 1)):
            for h in range(1, t + 1): R.put(x + a, h, z + b, k) if math.hypot(x + a, z + b) < 11 else None
    # icicles
    for i in range(70):
        x, z = polar(rg.uniform(3.5, 9.5), rg.uniform(0, 360)); x, z = round(x), round(z)
        top = next((h for h in range(8, 2, -1) if R.get(x, h, z) in ("pice", "frez", "rime", "amet", "dice")), None)
        if top and top > 4 and not (abs(x) < 3 and z > 0):
            for h in range(top - 1, max(3, top - 1 - rg.randint(1, 2)), -1): R.put(x, h, z, "pane_lblue" if h < top - 1 else "pice", over=False)
    # the mixer on a marble island, two tanks beside it: cryotheum and liquid helium
    R.disc(4.6, 0, "marble"); R.disc(3.7, 0, "e_cyan", r0=2.9); R.disc(2.9, 0, "basalt")
    R.clear(-4, 4, 1, 6, -4, 4)
    R.machine("cryogenic_mixer", 0, 1, 1, "s")
    for sx, c in ((-1, "e_cyan"), (1, "e_yellow")):
        for h in range(1, 5):
            for (a, b) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): R.put(sx * 6 + a, h, b, "clear" if (a or b) and h in (2, 3) else "iron" if h in (1, 4) else c)
        for (a, b) in ((1, 1), (-1, 1), (1, -1), (-1, -1)): R.rm(sx * 6 + a, 1, b)
    R.path((0, 13), (0, 5), "g_cyan", lights=False)
    for z in (4, 3): R.put(0, 0, z, "g_cyan"); R.put(-1, 0, z, "marble"); R.put(1, 0, z, "marble")
    for x in (-3, 3):
        for h in range(1, 6): R.put(x, h, 11, "marble"); R.put(x, h, 12, "marble") if h < 5 else None
    for x in range(-3, 4): R.put(x, 5, 11, "light" if x == 0 else "marble"); R.put(x, 5, 12, None)
    R.marks["doors"] = [(0, 11, "s")]
    R.clear(-7, -2, 1, 5, 8, 10); R.service(-5, 10, "n")
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 10), (-5, -1, 10), (-5, 0, 10)], "power")
    R.pipe([(-2, 2, 0), (-4, 2, 0)], "cryo"); R.pipe([(2, 2, 0), (4, 2, 0)], "he")
    R.pipe([(0, 2, -2), (0, 2, -3), (0, -1, -3), (2, -1, -3), (2, -1, 11), (-4, -1, 11), (-4, -1, 10), (-4, 0, 10)], "cryo")
    R.cams = [dict(n="hero", pos=(-6, 11, 27), at=(0, 2.4, -1), fov=44, sun=.35, env=.45, ex=1.15, hide=lambda x, h, z: z > 5 and h > 1 and not (z == 10 and x < -2) or h == 8 or (h > 5 and z > 0) or (z > 2 and h > 3)),
              dict(n="door", pos=(1, 2.7, 10), at=(-.6, 3.2, -4), fov=80, sun=.2, env=.3, ex=1.2), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 5)]
    return R


def liquefier():
    R = Room("er06-cryogenic-liquefier", "Cryogenic Liquefier", name="The Frozen Organ")
    X = 13
    R.floor(X)
    hall(R, -X, X, -X, X, 8, step=5, off=2, base="basalt", glass="g_lblue", roof=lambda x, z: "marble" if max(abs(x), abs(z)) == X or abs(x) in (4, 5) or z % 6 == 1 else "basalt" if abs(x) > 5 else "shale")
    # a snowflake in the floor, eight arms with side branches
    for x in range(-12, 13):
        for z in range(-12, 13):
            u, w = abs(x), abs(z - 1); lo, hi = min(u, w), max(u, w)
            arm = hi <= 11 and lo == 0 or lo == hi <= 8
            br = hi <= 11 and ((lo > 0 and hi - lo in (4, 7) and lo <= 2) or (hi - lo == 1 and lo in (4, 7)) or (hi - lo == 2 and lo == 5)) 
            if arm or br: R.put(x, 0, z, "e_lblue" if (lo == hi and hi in (4, 8)) or (lo == 0 and hi in (4, 7, 11)) else "c_white")
            elif hi <= 2: R.put(x, 0, z, "pice")
    # organ: six ranks of pipes, one for every recipe
    RK = [("Liquid nitrogen", "blue"), ("Liquid oxygen", "lblue"), ("Liquid hydrogen", "red"), ("Liquid helium", "yellow"), ("Rocket fuel", "orange"), ("Superconducting wire", "purple")]
    for x in range(-12, 13):
        for h in range(1, 8): R.put(x, h, -13, "basalt" if h < 7 else "marble")
    for x in range(-12, 13):
        i = min(5, (x + 12) // 4); n, c = RK[i]; wing = abs(x) / 12
        if x % 2 == 0:                                                                    # back rank: tall pipes with gaps between them
            hb = round(5 + 2 * abs(math.cos(wing * math.pi)) ** 1.2)
            for h in range(1, hb + 1): R.put(x, h, -12, "silv" if h < hb else "snow")
            R.put(x, 3, -12, "darkst")
        else:                                                                             # front rank, shorter, in copper and frost
            hf = round(3 + 1.6 * abs(math.cos(wing * math.pi)))
            for h in range(1, hf + 1): R.put(x, h, -11, "copper" if h < hf else "snow")
            R.put(x, 2, -11, "darkst"); R.put(x, 0, -12, "e_" + c); R.put(x, 1, -12, "e_" + c)
    for i, (n, c) in enumerate(RK): R.marks.setdefault("pins", []).append((-10 + 4 * i, 8, -12, n))
    for x in range(-12, 13): R.put(x, 0, -10, "marble"); R.put(x, 0, -11, "marble")
    # the liquefier stands where the organist would sit
    R.box(-3, 3, 0, 0, -8, -2, "marble"); R.box(-2, 2, 0, 0, -7, -3, "e_lblue"); R.box(-1, 1, 0, 0, -6, -4, "basalt")
    R.machine("cryogenic_liquefier", 0, -4, 1, "s")
    # six dewars down the nave with a glowing gauge and frost on top
    for sx in (-1, 1):
        for i, z in enumerate((-6, 0, 6)):
            c = RK[i if sx < 0 else 3 + i][1]
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    for h in range(1, 6): R.put(sx * 9 + a, h, z + b, "darkst" if h == 1 else ("e_" + c if h in (2, 3) else "alum") if (a == 0) != (b == 0) else "alum" if h < 5 else None)
            R.put(sx * 9, 5, z, "snow")
            R.put(sx * 9, 6, z, "bars"); R.put(sx * 9, 7, z, "iron")
    # icicles along the roof ribs, drifts of cold fog on the floor between the tanks
    for x in (-5, -4, 4, 5):
        for z in range(-9, 12):
            if (x * 7 + z * 5) % 4 == 0: R.put(x, 7, z, "pice"); R.put(x, 6, z, "pane_lblue") if (x + z) % 3 else None
    for sx in (-1, 1):
        for (a, z) in ((9, -3), (10, -3), (8, -3), (9, 3), (10, 3), (8, 3), (11, 2), (11, -4), (7, 3)): R.put(sx * a, 1, z, "cloud")
        for z in (-9, 9): R.put(sx * 12, 1, z, "snow"); R.put(sx * 11, 1, z, "snowl", "6"); R.put(sx * 12, 2, z, "snowl", "4")
    R.door(0, X, "s", high=5, half=2, depth=0); R.path((0, 13), (0, 0), "g_lblue", lights=False)
    for z in (12, 5): R.put(0, 0, z, "light")
    # frost rose window over the way in is not needed under a low floor, so the door gets a light instead
    R.put(0, 6, 13, "e_lblue")
    R.service(-6, 12, "n")
    for x in (5, 8): R.put(x, 1, 12, "bench", "n")
    R.pipe([(0, 0, -5), (0, -1, -5), (-1, -1, -5), (-1, -1, 12), (-6, -1, 12), (-6, 0, 12)], "power")
    R.pipe([(-2, 2, -5), (-4, 2, -5), (-4, -1, -5), (-4, -1, 12), (-5, -1, 12)], "n2")
    R.pipe([(2, 2, -5), (4, 2, -5), (4, -1, -5), (4, -1, 13)], "h2")
    R.pipe([(0, 2, -7), (0, 2, -8), (0, -1, -8), (5, -1, -8), (5, -1, 13)], "cryo")
    R.cams = [dict(n="hero", pos=(-14, 19, 27), at=(0, 1.8, -1.5), fov=42, sun=.45, env=.5, ex=1.05, hide=lambda x, h, z: h >= 8 or (z >= 12 and h > 2) or (x <= -12 and h > 2) or (h >= 6 and z > -10)),
              dict(n="door", pos=(.8, 2.7, 12), at=(-.3, 3.2, -8), fov=76, sun=.25, env=.35, ex=1.1), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 6)]
    return R


def bioreactor():
    R = Room("er07-bio-reactor", "Bio-Reactor", name="The Living Reactor")
    rg = R.rg; R.floor(13, round_=5)
    r = 12.3
    # round house: living wood ribs, walls of algae panels, clear roof
    for h in range(1, 9):
        for x in range(-13, 14):
            for z in range(-13, 14):
                d = math.hypot(x, z); rr = r if h <= 4 else r * math.sqrt(max(0, 1 - ((h - 4) / 4.45) ** 2))
                nxt = r if h < 4 else r * math.sqrt(max(0, 1 - ((h - 3) / 4.45) ** 2)) if h < 8 else 0
                if not (min(rr - 1.0, nxt - .4) < d - .35 <= rr): continue
                b = math.degrees(math.atan2(x, -z)) % 30; on = min(b, 30 - b) * math.pi / 180 * d < .62
                if h == 8 or on: R.put(x, h, z, "livwood" if on or d < 1.6 else "clear"); continue
                if h == 1: R.put(x, h, z, "livrock"); continue
                if h == 4 : R.put(x, h, z, "livwood"); continue
                R.put(x, h, z, ("e_lime" if rg.random() < .17 else "g_lime" if (x + h) % 2 else "g_green") if h < 4 else "clear")
    R.disc(11.4, 0, "livrock", r0=10.4); R.disc(10.4, 0, "vivid")
    R.ringpath(6.6, "g_lime", lights=True)
    for b in (90, 270, 0): 
        for q in range(8, 11): x, z = map(round, polar(q, b)); [R.put(x + a * (b % 180 == 0), 0, z + a * (b % 180 != 0), "g_lime" if a == 0 else "marble") for a in (-1, 0, 1)]
    # heart: the reactor on a mossy root plate with eight roots climbing over it
    R.disc(5.0, 0, "moss"); R.disc(3.4, 0, "livrock")
    R.machine("bio_reactor", 0, 1, 1, "s")
    for i in range(8):
        b = 22.5 + 45 * i; bend = 24 * (1 if i % 2 else -1)
        if i in (3, 4): b, bend = (128, 26) if i == 3 else (232, -26)
        for s in range(60):
            t = s / 59; q = 5.6 * (1 - t) ** .8 + 1.0 * t; hh = 1 + 4.4 * math.sin(t * math.pi * .5) ** 1.1; x, z = polar(q, b + bend * t)
            p = (round(x), round(hh), round(z))
            if max(abs(p[0]), abs(p[2])) >= 2 or p[1] >= 5: R.put(*p, "sillog", over=False)
    R.disc(1.6, 6, "leaf"); R.put(0, 7, 0, "leaf"); R.put(0, 5, 0, None)
    for (x, z) in ((2, 1), (-2, -1), (1, -2), (-1, 2)): R.put(x, 6, z, "leaf")
    # eight algae columns standing in the beds, bubbles rising
    for i in range(8):
        x, z = map(round, polar(9.0, 22.5 + 45 * i))
        for h in range(1, 5): R.put(x, h, z, "livrock" if h == 1 else "e_lime" if (h + i) % 2 else "g_lime")
        R.put(x, 5, z, "livrock")
    # mana pools at the four corners of the root plate
    for (x, z) in ((4, 4), (-4, 4), (4, -4), (-4, -4)): R.put(x, 0, z, "livrock"); R.rm(x, 1, z); R.c[(x, 1, z)] = ("bpool", None)
    # planting
    for x in range(-11, 12):
        for z in range(-11, 12):
            d = math.hypot(x, z)
            if R.get(x, 0, z) == "vivid" and R.get(x, 1, z) is None and d < 10.6:
                R.put(x, 1, z, rg.choice(["fern", "tgrass", "fern", "gl_lim", "my_lim", "sh_lim", "gl_cya", "my_whi", "fern"])) if rg.random() < .8 else None
    # double helix gate posts
    for sx in (-1, 1):
        cx, cz = sx * 4, 10
        for h in range(1, 7):
            for s, k in ((0, "c_lime"), (180, "c_cyan")):
                x, z = polar(1, h * 60 + s); R.put(cx + round(x), h, cz + round(z), k)
            R.put(cx, h, cz, "light" if h % 3 == 0 else "c_white")
    for sx in (-1, 1):
        for sz in (-1, 1):
            for x in range(8, 13):
                for z in range(8, 13):
                    if math.hypot(x, z) > 13.1 and R.get(sx * x, 0, sz * z) == "basalt": R.put(sx * x, 0, sz * z, "vivid"); R.put(sx * x, 1, sz * z, rg.choice(["fern", "tgrass", "sh_lim", "hedge"]))
    # hanging vines and leaves
    for i in range(46):
        b = rg.uniform(0, 360); q = rg.uniform(4, 10); x, z = map(round, polar(q, b))
        top = next((h for h in range(8, 4, -1) if R.get(x, h, z) in ("livwood",)), None)
        if top and R.get(x, top - 1, z) is None:
            for h in range(top - 1, max(4, top - 3), -1): R.put(x, h, z, "leaf" if h == top - 1 else "leafb", over=False)
    R.path((0, 13), (0, 3), "g_lime", lights=False)
    for z in (12, 11): 
        for x in range(-1, 2):
            for h in range(1, 5): R.rm(x, h, z)
    for h in range(1, 6):
        for sx in (-2, 2): R.put(sx, h, 12, "marble")
    for x in range(-2, 3): R.put(x, 5, 12, "light" if x == 0 else "marble")
    R.marks["doors"] = [(0, 12, "s")]
    R.clear(-8, -4, 1, 4, 6, 9); [R.put(x, 0, z, "livrock") for x in range(-8, -3) for z in (7, 8, 9)]
    R.service(-6, 9, "n")
    for (x, z, f) in ((9, 2, "w"), (9, -2, "w"), (-9, 0, "e")): R.rm(x, 1, z); R.put(x, 0, z, "livrock"); R.put(x, 1, z, "bench", f)
    R.pipe([(0, 0, 0), (0, -1, 0), (-1, -1, 0), (-1, -1, 9), (-6, -1, 9), (-6, 0, 9)], "power")
    R.pipe([(-2, 2, 0), (-3, 2, 0), (-3, -1, 0), (-3, -1, 9), (-5, -1, 9), (-5, 0, 9)], "me")
    R.pipe([(0, 2, -2), (0, 2, -3), (0, -1, -3), (1, -1, -3), (1, -1, 13)], "water")
    R.cams = [dict(n="hero", pos=(-13, 16, 25), at=(0, 2, 0), fov=43, sun=.7, env=.65, ex=1.05, hide=lambda x, h, z: (z > 2 or x < -4) and h > 4 and math.hypot(x, z) > 3 or (math.hypot(x, z) > 10.9 and h > 1 and (z > 4 or x < -8)) or h == 8),
              dict(n="door", pos=(1, 2.7, 11), at=(-.4, 3.2, -3), fov=80, sun=.5, env=.5, ex=1.15), dict(n="top", pos=(0, 40, 10), at=(0, 1, 0), fov=42, hide=lambda x, h, z: h >= 5)]
    return R
