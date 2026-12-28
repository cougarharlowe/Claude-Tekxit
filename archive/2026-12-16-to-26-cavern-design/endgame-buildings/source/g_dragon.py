from arch import *


def keep():
    R = Hall("gb02-dragon-keep", "Draconic Reactor", name="The Dragon Keep")
    TR = 16
    # ---------------------------------------------------------------- moat of fire, bridge, ground
    for x in range(-30, 31):
        for z in range(-30, 41):
            d = math.hypot(x, z)
            if d <= TR + .5: k = "basalt"
            elif d <= 23.5: k = "basalt" if d > 17.6 else "marble"
            elif d <= 24.5 or 28.5 < d <= 29.5: k = "marble"
            elif d <= 28.5: k = "e_orange" if (x * 7 + z * 3) % 5 else "e_yellow"
            else: continue
            R.put(x, 0, z, k)
    for x in range(-29, 30):
        for z in range(-29, 30):
            if R.get(x, 0, z) in ("e_orange", "e_yellow") and (x * 5 + z * 11) % 17 == 0: R.put(x, 0, z, "magma"); R.put(x, 1, z, "obsid") if (x + z) % 3 == 0 else None
    # ---------------------------------------------------------------- keep: base, two rows of windows, crown
    lo = arcade(10, w=1.4, sill=3, spring=6, glass="e_orange", wall="marble", base="basalt", frieze="light", key="nbrick", corn=True, pointy=.5)
    hi = arcade(11, w=1.0, sill=2, spring=6, glass="g_orange", wall="marble", base="basalt", frieze=None, key="nbrick", corn=False, pointy=.5)
    R.round(TR, 16, lo, 10, 0); R.round(TR, 16, hi, 11, 10)
    for h, r, k in ((21, 17, None), (22, 18, None)):
        for x, z, t in R.ringcells(r): R.put(x, h, z, "bst", OPP[side(x, z)] + "u")
    R.disc(18.4, 23, "basalt", r0=8.5); R.disc(18.4, 23, "marble", r0=17.4); R.disc(9.4, 23, "marble", r0=8.4)
    for i, (x, z, t) in enumerate(R.ringcells(18)):
        a = (t / 360 * 24) % 1
        R.put(x, 24, z, "marble"); 
        if a < .62: R.put(x, 25, z, "marble"); R.put(x, 26, z, "basalt" if .16 < a < .46 else "msl")
    R.shell(ell(0, 23, 0, 9, 5), (-10, 10, 24, 30, -10, 10), domekey((0, 23, 0), 8, "obsid", "g_orange", rings=(1,), w=.6, eye=1.4, eyek="e_yellow"))
    # ---------------------------------------------------------------- the dragon's line: tail on the ground, one and two thirds of a turn, neck over the crown
    P = []
    for deg, y, r, w in ((52, .6, 22.6, .5), (75, 1.0, 22.2, 1.1), (100, 1.9, 21.6, 2.0), (130, 3.5, 20.6, 2.9), (165, 5.0, 19.9, 3.5), (210, 6.7, 19.8, 3.7), (255, 8.4, 19.8, 3.8), (300, 10.1, 19.8, 3.8), (345, 11.8, 19.8, 3.8), (390, 13.5, 19.8, 3.8), (435, 15.3, 19.8, 3.8), (480, 17.3, 19.9, 3.9), (525, 19.7, 20.2, 4.0), (560, 22.0, 20.2, 3.9), (590, 24.4, 19.6, 3.6), (615, 27.2, 17.8, 3.2)):
        t = math.radians(deg); P.append((r * math.sin(t), y, r * math.cos(t), w))
    P += [(-13.5, 30.6, -.5, 2.9), (-8.6, 33.0, 5.5, 2.7), (-3.4, 33.6, 11.5, 2.6), (-.6, 32.2, 17.5, 2.6), (0, 30.4, 22.0, 2.6)]
    S = spline(P, 1500); tb = Tube(S[:, :3], S[:, 3]); body = {}; L = tb.len
    for p, dep, i, v in tb.cells():
        if p[1] < 0: continue
        T = tb.T[i]; O = np.array([S[i, 0], 0, S[i, 2]]); O /= max(1e-6, np.linalg.norm(O)); U = np.cross(T, O); U = U / max(1e-6, np.linalg.norm(U)); U = U if U[1] > 0 else -U
        up, out = float(v @ U), float(v @ O); body[p] = (dep, i, up, out)
    hollow = lambda p, dep, i, up: S[i, 3] > 3.3 and dep > 1.15 and i < 1190
    for p, (dep, i, up, out) in body.items():
        if hollow(p, dep, i, up): R.rm(*p); continue
        w = S[i, 3]; a = math.atan2(up, out); row = int(L[i] / 2.2)
        if up < -.62 * w: k = "escale" if row % 3 else "gold"                                 # belly plates
        elif up < -.42 * w: k = "awak" if row % 2 else "obsid"
        else: k = "pscale" if (int(L[i] * .8 + abs(a) * 2.2)) % 4 == 0 else "dracon" if (int(L[i] * .8 + abs(a) * 2.2)) % 4 != 2 else "infob"
        R.put(*p, k)
    # back fin: a row of small sails
    def frame(i):
        T = tb.T[i]; O = np.array([S[i, 0], 0, S[i, 2]]); O /= max(1e-6, np.linalg.norm(O)); U = np.cross(T, O); U = U / np.linalg.norm(U); U = U if U[1] > 0 else -U
        if i > 1190: U = np.array([0, 1, 0]) - T * T[1]; U /= np.linalg.norm(U)
        D = U + O * (.45 if i < 1190 else 0); return T, D / np.linalg.norm(D)
    last = -9
    for i in range(60, len(S) - 30):
        if L[i] - last < 3.4: continue
        last = L[i]; T, D = frame(i); w = S[i, 3]
        for j, n in ((-1, 1), (0, max(2, int(w * .95))), (1, .8)):
            for q in range(int(n)): R.put(*(S[i, :3] + T * j + D * (w + .5 + q)), "gold" if j == 0 and q == int(n) - 1 else "awak", over=False)
    # ---------------------------------------------------------------- stair inside the dragon: from the hall up to the crown
    for p, (dep, i, up, out) in sorted(body.items()):
        if not hollow(p, dep, i, up): continue
        f2 = round((S[i, 1] - 1.7) * 2) / 2; h = p[1]                                         # floor height in half blocks
        if h < f2 - .01: R.put(*p, "basalt" if h + 1 <= f2 else "bsl")
    for i in range(300, 1180, 48):
        x, y, z = S[i, :3]; q = (round(x), round(y + S[i, 3] - 1), round(z)); R.put(*q, "e_orange")
        O = np.array([x, 0, z]) / math.hypot(x, z); R.put(*(S[i, :3] + O * (S[i, 3] - .2) + np.array([0, .4, 0])), "g_orange")
    # way in from the hall, way out on the crown
    for deg, r0, r1, f0, f1 in ((160, 13, 19, 0, 3.0), (596, 13.5, 19.4, 23, 23)):
        t = math.radians(deg); ux, uz = math.sin(t), math.cos(t)
        for x in range(-24, 25):
            for z in range(-24, 25):
                p, q = x * ux + z * uz, x * uz - z * ux
                if r0 <= p <= r1 and abs(q) <= 1.3:
                    f = f0 + (f1 - f0) * min(1, max(0, (p - r0 - .5) / max(.1, 17.6 - r0)))
                    for h in range(int(f0) + 1, int(f1) + 5): R.rm(x, h, z)
                    n = math.floor(f + .001); R.box(x, x, int(f0), n, z, z, "marble"); R.put(x, n + 1, z, "msl") if f - n >= .5 else None
                elif r0 + 1.5 <= p <= 17.5 and abs(q) <= 2.4:
                    for h in range(int(f0) + 1, int(f0) + 6): R.put(x, h, z, "obsid" if h % 2 else "infob")
                if r0 + 1.5 <= p <= 17.5 and abs(q) <= 2.4: R.put(x, int(f0) + 6 if f0 else 27, z, "obsid") if p < 17 and f0 == 0 else None
    # ---------------------------------------------------------------- head: skull, long jaws, teeth, horns, fire in the throat
    E = np.array([0, 30.2, 22.6]); F = np.array([0, -.36, .933]); U = np.array([0, .933, .36]); lp = lambda a, b, t: a + (b - a) * min(1, max(0, t))
    for x in range(-9, 10):
        for h in range(18, 41):
            for z in range(12, 42):
                u, v, w = x, float((np.array([x, h, z]) - E) @ U), float((np.array([x, h, z]) - E) @ F); a = abs(u); k = None
                if (u / 4.3) ** 2 + ((v - .9) / 3.5) ** 2 + ((w - 2.2) / 4.6) ** 2 <= 1: k = "dracon" if (h + z + a) % 4 else "pscale"
                t = (w - 4) / 10
                if 3 <= w <= 14.4 and a <= lp(3.7, 2.2, t) and -.9 <= v <= lp(3.0, 1.2, t) + (.9 if 11.6 < w < 13.6 and 0 < a < 2.4 else 0): k = "infob" if a < .6 else "dracon" if (int(w) + int(a)) % 3 else "pscale"
                if k and w > 3 and v < 0 and a > lp(3.7, 2.2, t) - 1.1: k = "obsid"
                jv = -2.0 - (w - 1) * .30
                if 1 <= w <= 12.6 and a <= lp(3.4, 1.9, (w - 1) / 11.6) and abs(v - jv) <= .95: k = "escale" if v < jv else "obsid" if a > lp(3.4, 1.9, (w - 1) / 11.6) - 1.0 else "nwart"
                if .5 <= w <= 4.6 and a <= 2.3 and jv + .9 < v < -.9: k = "e_yellow" if a < 1.1 and w < 3 else "e_orange"
                if 2.6 <= w <= 7.6 and 2.3 <= a <= 4.4 and 2.4 <= v <= 3.7 + (1 if w < 5 else 0): k = "infob"
                if 4.6 <= w <= 6.5 and 2.9 <= a <= 4.3 and 1.2 <= v <= 2.4: k = "e_yellow"
                if 13.4 < w <= 14.6 and .6 < a < 1.7 and .2 < v < 1.3: k = "e_orange"
                if k: R.put(x, h, z, k)
    for sx in (-1, 1):
        at = lambda u, v, w: tuple(E + np.array([sx * u, 0, 0]) + U * v + F * w)
        for w in (5, 7, 9, 11, 13): R.put(*at(lp(3.6, 2.2, (w - 4) / 10), -1.7, w), "bone", over=False)
        R.put(*at(2.2, -2.6, 13), "bone"); R.put(*at(3.5, -2.6, 6), "bone")
        for w in (4, 6, 8, 10, 12): R.put(*at(lp(3.2, 1.8, (w - 1) / 11.6), -2.0 - (w - 1) * .30 + 1.6, w), "bone", over=False)
        for pts, w0 in (([(2.5, 3.0, 2), (4.0, 5.2, -1), (5.4, 5.9, -5), (5.8, 5.4, -9), (5.0, 5.6, -13)], 1.45), ([(3.8, .6, 0), (6.4, .8, -3), (7.8, 1.6, -7)], .9), ([(3.6, -1.6, 1), (5.6, -2.6, -2), (6.6, -3.0, -5)], .8)):
            C = spline([at(*q) for q in pts], 90)
            for i, c in enumerate(C): R.line(tuple(c), tuple(c), "gold" if i > 74 else "bone", thick=w0 * (1 - i / 110))
    # ---------------------------------------------------------------- wings behind the crown
    for sx in (-1, 1):
        P3 = lambda x, h, z: (sx * x, h, z); Sh, El, Wr = P3(5, 25, -20), P3(13, 32, -22), P3(20, 38, -21); Tp = [P3(33, 33, -17), P3(33, 23, -15), P3(27, 15, -15), P3(18, 11, -18)]; Bt = P3(9, 13, -21)
        def skin(u, v, q):
            r = u + v; t = v / r if r else 0
            if r > 1 - .26 * math.sin(math.pi * t): return None
            return "e_purple" if abs(t - .5) < .04 and r > .2 else "g_magenta" if r > .62 else "g_purple"
        for a, b in zip(Tp, Tp[1:] + [Bt]): tri(R, Wr if b is not Bt else El, a, b, skin, over=False)
        tri(R, El, Wr, Tp[3], lambda u, v, q: "g_purple", over=False); tri(R, Sh, El, Bt, lambda u, v, q: "g_purple", over=False)
        for a, b, w0, w1 in ((Sh, El, 1.7, 1.3), (El, Wr, 1.3, 1.1), *((Wr, t, .9, .4) for t in Tp), (El, Bt, .7, .4)):
            for i in range(60): t = i / 59; c = tuple(p + (q - p) * t for p, q in zip(a, b)); R.line(c, c, "infob" if i % 9 else "dracon", thick=w0 + (w1 - w0) * t)
        for t in Tp: R.put(*t, "gold")
        R.line(Wr, P3(20, 40, -19), "gold")
    # ---------------------------------------------------------------- forelegs beside the gate
    for deg in (328, 392):
        i = int(np.argmin(np.abs(np.degrees(np.unwrap(np.arctan2(S[:1180, 0], S[:1180, 2]))) - (deg - 360 if False else deg - 0)))) if False else None
    for sx, y in ((-1, 10.6), (1, 12.0)):
        for a, b, w0, w1 in (((sx * 10, y, 18), (sx * 10.5, 6, 20.6), 2.5, 1.7), ((sx * 10.5, 6, 20.6), (sx * 9.6, 1.6, 20.2), 1.6, 1.3)):
            for i in range(40): t = i / 39; c = tuple(p + (q - p) * t for p, q in zip(a, b)); R.line(c, c, "dracon" if i % 5 else "infob", thick=w0 + (w1 - w0) * t, over=False)
        for j in (-1, 0, 1):
            R.line((sx * 9.6, 1.4, 20.2), (sx * 9.6 + j * 2.4, 1, 22.6 - abs(j) * .6), "infob", thick=.7); R.put(sx * 9.6 + j * 2.8, 1, 23.6 - abs(j), "bone")
    # ---------------------------------------------------------------- gate and bridge
    for x in range(-5, 6):
        for h in range(1, 10):
            for z in range(15, 19):
                if in_arch(x, h, 2, 1, 4, .5): R.rm(x, h, z)
                elif in_arch(x, h, 3, 1, 4, .5) and z < 19: R.put(x, h, z, "e_orange" if z == 17 else "nbrick")
                elif z in (17, 18) and in_arch(x, h, 4, 1, 4, .5) and h < 9: R.put(x, h, z, "marble" if z == 17 else "gold" if h % 3 == 0 else "marble")
    R.box(-3, 3, 0, 0, 23, 30, "basalt"); R.path((0, 41), (0, 13), "g_red")
    for z in range(24, 30):
        for sx in (-1, 1): R.put(sx * 3, 1, z, "marble" if z in (24, 29) else "nbf"); R.put(sx * 3, 2, z, "light") if z in (24, 29) else None
    # forecourt with fire bowls and black trees
    for x in range(-15, 16):
        for z in range(27, 42):
            if math.hypot(x, z) > 29.5 and (abs(x) < 15 or z < 41) and R.get(x, 0, z) not in ("marble", "light", "g_red"): R.put(x, 0, z, "marble" if abs(x) == 15 or z == 41 or abs(x) == 14 and z == 41 else "basalt")
    for sx in (-1, 1):
        for x in range(6, 14):
            for z in range(34, 40):
                R.put(sx * x, 0, z, "podzol"); e = x in (6, 13) or z in (34, 39)
                if e: R.put(sx * x, 1, z, "bwall")
                elif R.rg.random() < .6: R.put(sx * x, 1, z, R.rg.choice(["gl_red", "my_red", "fern", "gl_ora", "fern"]))
        R.tree(sx * 11, 37, "redaut" if sx < 0 else "oraaut", "dlog", 5, 2.3)
        for z in (32, 40): R.box(sx * 4, sx * 4, 1, 2, z, z, "marble"); R.put(sx * 4, 3, z, "magma"); R.put(sx * 4, 4, z, "brazier")
    # ---------------------------------------------------------------- the reactor hall
    import r_e
    q = r_e.reactor(); R.embed(q, keep=lambda x, h, z: math.hypot(x, z) <= 15.2 and not (h <= 7 and z >= 13 and abs(x) <= 3))
    R.marks["pins"] = [list(p) for p in q.marks["pins"]] + [[6, 5, -17, "Way up inside the dragon"]]; R.marks["doors"] = [(0, 17, "s")]
    for x, z, t in R.ringcells(9): R.put(x, 23, z, "marble")
    R.body = lambda x, z: math.hypot(x, z) <= 24.6
    R.fin = dict(lamp="warm", roof=lambda p, k: "e_magenta" if k in ("dracon", "pscale", "infob", "awak") else "warm", sym="")
    R.cams = [dict(n="hero", pos=(-44, 26, 80), at=(0, 17, 4), fov=43, sun=.8, env=.7, ex=1.25), dict(n="front", pos=(0, 8, 78), at=(0, 19, 0), fov=44, sun=.6, env=.6, ex=1.25), dict(n="top", pos=(0, 125, 30), at=(0, 5, 4), fov=40, sun=.9, env=.7, ex=1.2),
              dict(n="in", pos=(-3, 9.6, 11), at=(1, 10, -8), fov=78, sun=.4, env=.4, ex=1.5), dict(n="back", pos=(56, 46, -62), at=(0, 16, 0), fov=42, sun=.8, env=.7, ex=1.25), dict(n="cut", pos=(-40, 62, 66), at=(0, 4, 0), fov=42, sun=1.0, env=.8, ex=1.2, hide=lambda x, h, z: h > 11),
              dict(n="head", pos=(-16, 24, 58), at=(0, 28, 24), fov=46, sun=.7, env=.7, ex=1.3)]
    return R
