from arch import *


def temple():
    R = Hall("gb14-ring-temple", "Draconic Fusion Crafting", name="The Ring Temple"); rg = R.rg
    hy = math.hypot; ang = lambda x, z: math.degrees(math.atan2(x, z)) % 360
    TR = ((28.5, 2), (25.5, 4), (22.5, 6)); PIT = 15; WALL = 19; T = 6
    slot = lambda x, z: abs(x) <= 2 and z > 0
    # ---------------------------------------------------------------- square court for the earth, round terraces for heaven
    for x in range(-33, 34):
        for z in range(-33, 50):
            d = hy(x, z); sq = max(abs(x), abs(z)) <= 32 and hy(max(0, abs(x) - 26), max(0, abs(z) - 26)) <= 6.3; fr = abs(x) <= 15 and 30 <= z <= 48
            if not (sq or fr): continue
            e = not fr and (max(abs(x), abs(z)) == 32 or hy(max(0, abs(x) - 26), max(0, abs(z) - 26)) > 5.3) or fr and z > 32 and (abs(x) == 15 or z == 48)
            R.put(x, 0, z, "marble" if e else "basalt")
            if d <= 28.5 and d > PIT and not slot(x, z):
                h1 = max(h for r, h in TR if d <= r)
                for h in range(1, h1 + 1):
                    face = any(hy(x + a, z + b) > r and d <= r and h <= hh and h > hh - 2 for r, hh in TR for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    if h == h1 or face or d < PIT + 1.2 or abs(x) == 3 and z > 0: R.put(x, h, z, "marble" if face or h < h1 or d > [r for r, q in TR if q == h1][0] - 1 else "basalt")
    for s in (-1, 1):                                                                          # planted corners of the court
        for q in (-1, 1):
            for x in range(20, 31):
                for z in range(20, 31):
                    if hy(x, z) < 30.6 or R.get(s * x, 0, q * z) != "basalt": continue
                    R.put(s * x, 0, q * z, "grass"); R.put(s * x, 1, q * z, "hedge" if hy(x, z) < 31.7 else rg.choice(["my_pur", "my_pin", "gl_pur", "fern"]))
            R.rm(s * 25, 1, q * 25); R.tree(s * 25, q * 25, "sakleaf", "saklog", 5, 2.7)
    for r, h in TR:                                                                            # carved railings with lamps
        for x, z, t in R.ringcells(r - .6):
            if slot(x, z) or hy(x, z) > r + .01: continue
            i = round(t / 360 * round(2 * math.pi * r)); R.put(x, h + 1, z, "marble" if i % 4 == 0 else "mwall")
            if i % 16 == 0: R.put(x, h + 2, z, "light")
    for x in (-3, 3):
        for z in range(15, 29):
            h = max([h for r, h in TR if hy(x, z) <= r] or [0])
            if h: R.put(x, h + 1, z, "mwall", over=False)
    # stairs up on every side; in front they leave room for the sunken way in
    def climb(sd, a0, a1):
        u, w = {"n": (0, 1), "s": (0, -1), "e": (-1, 0), "w": (1, 0)}[sd]                       # direction of climbing is sd, outward is (u, w)
        for a in range(a0, a1 + 1):
            e = a in (a0, a1)
            for r, h in TR:
                m = min(abs(a0), abs(a1)) if a0 * a1 > 0 else 0; q0 = int(math.sqrt(max(0, r * r - max(a0 * a0, a1 * a1)))) + 0
                for i in range(2):
                    q = q0 + 2 - i; x, z = (a, w * q) if u == 0 else (u * q, a)
                    for hh in range(h - 1, h + 5): R.rm(x, hh, z) if hh > h - 1 + i else None
                    R.put(x, h - 1 + i, z, "marble" if e else "mst", None if e else sd)
                    for hh in range(1, h - 1 + i): R.put(x, hh, z, "marble", over=False)
                    if e: R.put(x, h + i, z, "mwall")
                for q in (q0, q0 - 1):
                    x, z = (a, w * q) if u == 0 else (u * q, a); [R.rm(x, hh, z) for hh in range(h + 1, h + 4)] if not e else None; R.put(x, h, z, "marble", over=False)
    climb("n", 6, 12); climb("n", -12, -6); climb("s", -3, 3); climb("e", -3, 3); climb("w", -3, 3)
    # ---------------------------------------------------------------- the way in at ground level ends in a round moon gate
    for x in range(-7, 8):
        for z in (29, 30, 31):
            for h in range(1, 13):
                d = hy(x, h - 5.0)
                if d > 6.6 or d <= 3.9 or (abs(x) <= 2 and h <= 3): continue
                if z == 30: R.put(x, h, z, "e_magenta" if d <= 4.7 else "gold" if d <= 5.7 else "c_red")
                elif 4.7 < d <= 5.7 and int((ang(x, h - 5.0) + 11.25) // 22.5) % 2 == 0: R.put(x, h, z, "gold")
    for z in range(15, 29):
        for h in range(1, 6):
            for x in (-2, -1, 0, 1, 2):
                if z < 22: R.rm(x, h, z)
        if z < 22:
            for x in range(-2, 3): R.put(x, T, z, "marble" if abs(x) == 2 else "basalt")
            for x in (-3, 3): [R.put(x, h, z, "marble" if h in (1, 5) else "c_red" if z % 3 else "gold") for h in range(1, 6)]
            if z % 3 == 0: R.put(0, T - 1, z, "warm") if z > 16 else None
    # ---------------------------------------------------------------- the hall: red columns, lattice screens, painted beams
    def lattice(H, doors=False):
        def f(u, v, hw, i):
            a = abs(u); p = a > hw - .75; door = doors and i % 6 == 0
            if v == 0: return None, None
            if v >= H - 1: return ("lapisb" if (int(u + 30) + v) % 3 == 0 else "gold" if (int(u + 30) + v) % 3 == 1 else "prism"), ("gold" if p else None)
            if p: return "c_red", ("gold" if v in (1, H - 2) else "c_red")
            if door and v <= 5: return None, None
            if door and v == 6: return "gold", None
            if v == 1: return "c_red", None
            if v == 2: return "gold" if a < .6 else "c_red", None
            return ("e_magenta" if (v + int(u + 30)) % 2 else "g_purple") if a < 1.6 else "c_red", None
        return f
    R.round(WALL, 24, lattice(9, True), 9, h0=T, phase=7.5)
    R.round(13, 24, lattice(5), 5, h0=18, phase=7.5); R.round(9, 16, lattice(5), 5, h0=25, phase=11.25)
    # three round roofs, tile rows running down, gold on the edges
    def roof(r0, r1, h0, h1, p, n, ri, ribs=16):
        f = lambda d: h0 + (h1 - h0) * max(0, (r0 - d) / (r0 - r1)) ** p
        m = int(r0 + 2)
        for x in range(-m, m + 1):
            for z in range(-m, m + 1):
                d = hy(x, z)
                if d > r0 + .3 or d < r1 - .7: continue
                a, b = round(f(d)), round(f(min(r0, d + 1))); t = ang(x, z); row = int(t / 360 * n) % 2
                rib = abs(((t + 180 / ribs) % (360 / ribs)) - 180 / ribs) * math.pi / 180 * d < .62
                for h in range(min(a, b + 1), a + 1): R.put(x, h, z, "gold" if d > r0 - .7 or h == round(h1) and d < r1 + .4 else "e_purple" if rib else "dracon" if row else "pscale")
                if d > ri: 
                    q = int(t / 360 * n * 1.0) % 2; R.put(x, a - 1, z, "gold" if q and d < ri + 1.8 else "spruce" if q else "c_red", over=False) if d < r0 - 1 else None
        for i in range(12):
            t = math.radians(30 * i + 15); x, z = round((r0 - .8) * math.sin(t)), round((r0 - .8) * math.cos(t)); R.put(x, h0 - 1, z, "e_magenta", over=False); R.put(x, h0 + 1, z, "gold", over=False)
    roof(23.4, 13, T + 9, 19, 1.55, 72, WALL + .5); roof(17.6, 9, 22, 26, 1.5, 60, 13.5, 12); roof(13.2, 1.0, 29, 37, 1.45, 48, 9.5, 8)
    for h, r in ((37, 1.6), (38, 2.0), (39, 1.2)): R.disc(r, h, "gold")
    R.disc(13.4, 18, "gold", r0=12.4); R.disc(9.4, 25, "gold", r0=8.4)
    # ---------------------------------------------------------------- inside: the ring stands in a round pit, you look down on it from a gallery
    for x in range(-19, 20):
        for z in range(-19, 20):
            d = hy(x, z)
            if d > WALL - .5: continue
            if d <= PIT: R.put(x, 0, z, "marble" if d > 14.2 else "basalt")
            if PIT < d <= 16 and not (abs(x) <= 2 and z > 0):
                for h in range(1, T): R.put(x, h, z, "basalt" if h == 1 else "gold" if h == 5 else "e_purple" if h == 3 and int(ang(x, z) / 7.5) % 3 == 0 else "marble")
                R.put(x, T, z, "marble"); R.put(x, T + 1, z, "mwall" if int(ang(x, z) / 5) % 4 else "gold")
            elif d > 16: R.put(x, T, z, "marble" if 17.6 < d or int(ang(x, z) / 15) % 2 == 0 and d < 17 else "basalt")
            elif d > PIT: R.put(x, T, z, "marble"); R.put(x, T + 1, z, "mwall")
    from r_f import fusionhall
    room = fusionhall(); R.embed(room, keep=lambda x, h, z: hy(x, z) <= 14.3 and not (h == 0 and z > 12))
    for sx in (-1, 1):                                                                         # four great columns carry the upper roofs
        for sz in (-1, 1):
            R.column(sx * 8, sz * 8, 1, 21, k="c_red", r=1, base="gold", cap="gold")
            for h in range(3, 20, 4):
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): R.put(sx * 8 + (a if (h // 4) % 2 else b), h, sz * 8 + (b if (h // 4) % 2 else a), "gold")
    for h, r, k in ((12, 9.4, "e_magenta"), (17, 8.0, "e_purple"), (22, 6.4, "e_magenta")):          # three rings of light, one under each roof
        for x, z, t in R.ringcells(r, w=.55): R.put(x, h, z, k if int(t / 15) % 4 else "gold", over=False)
        for i in range(4):
            t = math.radians(45 + 90 * i)
            for q in np.arange(r, 11.2, .4): R.put(q * math.sin(t), h, q * math.cos(t), "gold", over=False)
    for h in range(9, 34): R.put(0, h, 0, "e_purple" if h % 4 else "e_magenta", over=False)
    for x in range(-9, 10):                                                                    # painted ceiling under the top roof
        for z in range(-9, 10):
            d = hy(x, z); t = ang(x, z)
            if d <= 8.6 and d > 1.2: h = 30 + int(min(3, (8.6 - d) * .55)); R.put(x, h, z, "gold" if 3.2 < d <= 4 or d > 7.8 else "e_magenta" if int((t + d * 9) / 22.5) % 4 == 0 else "prism" if int((t + d * 9) / 22.5) % 2 else "lapisb", over=False)
    for sd in (-1, 1):                                                                        # stairs from the gallery down to the ring
        for i in range(T):
            for x in (13, 14):
                R.put(sd * x, 1 + i, 3 - i, "mst", "n"); [R.put(sd * x, h, 3 - i, "marble") for h in range(1, 1 + i)]; [R.rm(sd * x, h, 3 - i) for h in range(2 + i, 6 + i)]
        for x in (13, 14, 15):
            for z in (-3, -4): R.put(sd * x, T, z, "marble") if hy(x, z) > 13 else None; [R.rm(sd * x, T + q, z) for q in (1, 2, 3)]
            [R.rm(sd * x, T + q, z) for q in (1, 2, 3) for z in (-3, -4)]
        for z in (-3, -4): [R.rm(sd * 15, T + q, z) for q in (1, 2)]
        for z in range(-4, 1): R.put(sd * 12, T + 1, z, "mwall") if z < -2 else None
        for x in (12, 13, 14): R.put(sd * x, T + 1, -5, "mwall") if hy(x, -5) <= 15.2 else None
        for x in (12,): [R.put(sd * x, T, z, "marble") for z in (-3, -4)]
    # ---------------------------------------------------------------- gate of honour at the front
    for x in (-12, -6, 6, 12):
        for h in range(1, 14 if abs(x) == 6 else 10): R.put(x, h, 43, "marble" if h == 1 else "gold" if h == 2 else "c_red")
        for a, b, f in ((0, 1, "n"), (0, -1, "s")): R.put(x, 1, 43 + b, "marble"); R.put(x, 2, 43 + b, "mst", f)
    for x0, x1, h in ((-6, 6, 11), (-12, -6, 7), (6, 12, 7)):
        for x in range(x0, x1 + 1):
            for q, k in ((0, "c_red"), (1, "e_magenta" if x % 2 else "lapisb"), (2, "gold")): R.put(x, h + q, 43, k)
        for x in range(x0 - 1, x1 + 2):
            up = x in (x0 - 1, x1 + 1)
            for z in (41, 42, 43, 44, 45): R.put(x, h + 3 + (1 if z == 43 else 0) + (1 if up and False else 0), z, "gold" if z in (41, 45) or up else "pscale" if x % 2 else "dracon")
            R.put(x, h + 3, 43, "dracon")
    R.path((0, 48), (0, 4), "g_purple")
    for z in (32, 37): 
        for s in (-1, 1): R.lamppost(s * 9, z + 3, post="bwall", lamp="light")
    for s in (-1, 1):                                                                          # bronze fire bowls beside the way in
        for x, z in ((s * 5, 38),):
            R.disc(1.6, 1, "bronze", x, z); R.put(x, 2, z, "bronze"); R.disc(1.6, 3, "gold", x, z); R.put(x, 4, z, "magma"); R.put(x, 5, z, "brazier")
    R.marks["doors"] = [(0, 30, "s")]; R.marks["start"] = (0, 46); R.marks["pins"] = [[0, 9, 0, "Fusion ring"], [0, 40, 0, "Third roof"], [0, 13, 30, "Moon gate"], [0, 18, 43, "Gate of honour"]]
    R.body = lambda x, z: hy(x, z) <= 28.6
    R.fin = dict(lamp="light", sym="x")
    R.cams = [dict(n="hero", pos=(-34, 36, 92), at=(0, 13, 6), fov=45, sun=.8, env=.65, ex=1.2), dict(n="front", pos=(0, 18, 100), at=(0, 16, 0), fov=40, sun=.7, env=.6, ex=1.2), dict(n="in", pos=(.8, 10.2, 17.2), at=(0, 8.6, -4), fov=94, sun=.5, env=.5, ex=1.35),
              dict(n="back", pos=(50, 40, -68), at=(0, 14, 0), fov=44, sun=.8, env=.65, ex=1.2), dict(n="pit", pos=(1.5, 2.8, 14), at=(0, 9, -4), fov=92, sun=.5, env=.5, ex=1.35), dict(n="gate", pos=(-9, 6, 52), at=(0, 9, 22), fov=72, sun=.7, env=.6, ex=1.2),
              dict(n="cut", pos=(-50, 34, 40), at=(0, 14, 0), fov=46, sun=1.0, env=.8, ex=1.15, hide=lambda x, h, z: x < 0 and h > 0 and z > -4 and hy(x, z) > 14.5)]
    return R
