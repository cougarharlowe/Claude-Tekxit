from arch import *


def fan(u, v, r, n=8, rim="marble", bar="marble", cols=("e_white", "e_lblue", "g_lblue", "shale"), rings=(.30, .62)):
    """Half-round sun window: u across, v up from the springing line."""
    d = math.hypot(u, v); t = math.degrees(math.atan2(v, abs(u) if False else u)) % 180
    if d > r - .75: return rim
    if d < 1.3: return cols[0]
    st = 180 / n; off = min(t % st, st - t % st) * math.pi / 180 * d
    if off < .5 and d > r * rings[0]: return bar
    for q in rings:
        if abs(d - r * q) < .5: return bar
    return cols[1] if d < r * rings[0] else cols[2] if d < r * rings[1] else cols[3]


def palace():
    R = Hall("gb03-crystal-palace", "Assembly Line and Cleanroom", name="The Crystal Palace"); L = 41
    cyl_x = lambda r, h0: lambda X, H, Z: (Z * Z + np.maximum(H - h0, 0) ** 2 <= (r + .35) ** 2) & (np.abs(X) <= L)
    def cyl_z(cx, w, h0, D): return lambda X, H, Z: ((X - cx) ** 2 + np.maximum(H - h0, 0) ** 2 <= (w + .35) ** 2) & (np.abs(Z) <= D)
    nave = union(block(-L, L, 0, 7, -17, 17), block(-L, L, 0, 12, -13, 13), cyl_x(9, 15)); tr = cyl_z(0, 11, 17, 23); pa = union(cyl_z(31, 6, 12, 21), cyl_z(-31, 6, 12, 21))
    # ---------------------------------------------------------------- skin
    def key(x, h, z):
        ax, az = abs(x), abs(z)
        T = ax <= 11 and (ax * ax + max(h - 17, 0) ** 2 <= 11.35 ** 2) and az <= 23; q = min(abs(ax - 31), 99); Pv = q <= 6 and q * q + max(h - 12, 0) ** 2 <= 6.35 ** 2 and az <= 21
        if h == 1 and (az in (17, 21, 23) or ax == L): return "basalt"
        if T and (az > 17 or ax == 11 or h > 15) and not (ax < 11 and h <= 17 and az < 23):
            if az == 23:
                if h > 17: return fan(x, h - 17, 11.35, 8, cols=("e_white", "e_yellow", "g_yellow", "g_lblue"))
                return "marble" if ax in (11, 7, 3) or h in (17, 12, 7) else "shale" if h > 7 else "clear"
            if az % 4 == 3 or h in (17, 7) and ax == 11 or ax <= .5: return "light" if az % 8 == 7 and (h == 17 or h == 23 and ax in (9, 10) or h == 28 and ax == 0) else "marble"
            return "g_blue" if h > 26 else "g_lblue" if h > 22 else "shale"
        if Pv and (az > 17 or h > 7) and (az > 13 or h > 12):
            if az == 21: return fan(ax - 31, h - 12, 6.35, 6, cols=("e_white", "e_lblue", "g_lblue", "shale")) if h > 12 else "marble" if q in (6, 2) or h in (12, 7) else "clear"
            if az % 4 == 1 or h == 12 and q == 6 or q == 0: return "light" if az % 8 == 1 and (h == 12 and q == 6 or q == 0) else "marble"
            return "g_lblue" if h > 15 else "shale"
        if ax == L and az < 17:
            if h > 15: return fan(z, h - 15, 9.35, 6, cols=("e_white", "e_lblue", "g_lblue", "shale"))
            return "marble" if az in (17, 13, 9, 5, 1) or h in (15, 12, 7) else "shale" if h > 7 else "clear"
        if ax % 4 == 1 or (h, az) in ((7, 17), (12, 13), (15, 9)) or az == 0: return "light" if ax % 8 == 1 and ((h, az) in ((7, 17), (12, 13), (15, 9)) or h == 21 and az in (6, 7) or az == 0) else "marble"
        return "g_blue" if h > 22 else "g_lblue" if h > 19 else "shale" if h > 7 else "clear"
    roof = R.shell(union(nave, tr, pa), (-42, 42, 1, 29, -24, 24), key)
    # ---------------------------------------------------------------- floors, ridge rails, terrace
    ins = lambda x, z: (abs(x) <= L and abs(z) <= 17) or (abs(x) <= 11 and abs(z) <= 23) or (abs(abs(x) - 31) <= 6 and abs(z) <= 21)
    for x in range(-45, 46):
        for z in range(-28, 37):
            if ins(x, z): R.put(x, 0, z, "marble" if abs(z) in (13, 17) or abs(x) == 11 or abs(x) == L else "basalt")
            elif any(ins(x + a, z + b) for a in (-2, 0, 2) for b in (-2, 0, 2)) or any(ins(x + a, z) or ins(x, z + a) for a in (-3, 3)): R.put(x, 0, z, "marble" if not any(ins(x + a, z + b) for a in (-1, 0, 1) for b in (-1, 0, 1)) else "basalt")
    for x in range(-L, L + 1):
        if abs(x) > 11 and not 28 <= abs(x) <= 34: R.put(x, 25, 0, "light" if abs(x) % 8 == 1 else "mwall")
    for z in range(-23, 24): R.put(0, 29, z, "light" if abs(z) % 8 == 7 else "mwall")
    for sx in (-1, 1):
        for z in list(range(-21, -9)) + list(range(10, 22)): R.put(sx * 31, 19, z, "light" if abs(z) % 8 == 5 else "mwall")
    # deep arches round the end windows, and piers with lanterns at the corners of the great transept
    for sz in (-1, 1):
        for cx, r, h0, z in ((0, 11, 17, 24), (31, 6, 12, 22), (-31, 6, 12, 22)):
            for x in range(cx - r - 1, cx + r + 2):
                for h in range(h0, h0 + r + 3):
                    d = math.hypot(x - cx, h - h0)
                    if r - .5 <= d < r + (1.45 if r > 8 else .6): R.put(x, h, sz * z, "light" if h > h0 and round(math.degrees(math.atan2(h - h0, x - cx))) % 45 < (3 if r > 8 else 5) and r > 8 else "marble")
        for sx in (-1, 1):
            R.box(sx * 13 - 1, sx * 13 + 1, 0, 0, sz * 24 - 1, sz * 24 + 1, "marble"); R.box(sx * 13 - 1, sx * 13 + 1, 1, 1, sz * 24 - 1, sz * 24 + 1, "basalt")
            for h in range(2, 20):
                for a in (-1, 0, 1):
                    for b in (-1, 0, 1):
                        if h in (2, 8, 16, 19) or a == 0 or b == 0: R.put(sx * 13 + a, h, sz * 24 + b, ("e_lblue" if h % 4 == 0 and a * b == 0 and (a or b) and h not in (8, 16) else "marble"))
            R.box(sx * 13 - 1, sx * 13 + 1, 20, 20, sz * 24 - 1, sz * 24 + 1, "mwall"); R.box(sx * 13, sx * 13, 20, 21, sz * 24, sz * 24, "light"); R.put(sx * 13, 22, sz * 24, "msl")
            for x in (cxx for cxx in (31 * sx - 7, 31 * sx + 7)):
                for h in range(1, 14): R.put(x, h, sz * 22, "basalt" if h == 1 else "marble")
                R.put(x, 14, sz * 22, "light"); R.put(x, 0, sz * 22, "marble")
    # flower beds in the bays between the wings, on both long sides
    for sz in (-1, 1):
        for sx in (-1, 1):
            R.garden(lambda x, z: 14 <= sx * x <= 22 and 20 <= sz * z <= 25, (-24, 24, -27, 27), mix=("fern", "my_whi", "gl_lbl", "tgrass", "my_yel"), dens=.75, hedge="hedge"); R.tree(sx * 18, sz * 22 + (1 if sz > 0 else 0), "silleaf", "sillog", 5, 2.6)
            R.edge([(sx * x, sz * z) for x in range(13, 24) for z in (19, 26)] + [(sx * x, sz * z) for x in (13, 23) for z in range(19, 27)], 0, "marble")
    # ---------------------------------------------------------------- front: porch of five arches with a balcony, forecourt with two basins
    for x in range(-9, 10):
        for h in range(1, 8):
            for z in (24, 25):
                b = (abs(x) % 4) - 2 if abs(x) > 1 else None; ax = abs(x); c = min((abs(x - q), q) for q in (-8, -4, 0, 4, 8))[0]
                if z == 25: R.put(x, h, z, None) if in_arch(c, h, 1.2, 1, 4) and ax < 10 else R.put(x, h, z, "marble" if h != 1 else "basalt")
        for z in (24, 25): R.put(x, 7, z, "marble")
        R.put(x, 8, 25, "mwall" if x % 4 else "marble")
    for x in (-10, -6, -2, 2, 6, 10):
        for h in range(1, 7): R.put(x, h, 26, "basalt" if h == 1 else "marble" if h == 6 else "qpil")
        R.put(x, 7, 26, "marble"); R.put(x, 8, 26, "light"); R.put(x, 7, 25, "marble"); R.put(x, 0, 26, "marble")
    for sx in (-1, 1):
        for h in range(1, 8): R.put(sx * 10, h, 25, "marble"); R.put(sx * 10, h, 24, "marble")
    for x in range(-24, 25):
        for z in range(26, 38):
            if R.get(x, 0, z) is None: R.put(x, 0, z, "marble" if abs(x) == 24 or z == 37 else "basalt")
    for sx in (-1, 1):
        W = R.pool(lambda x, z: 5 <= sx * x <= 20 and 29 <= z <= 34, (-22, 22, 28, 35), bed="prism", lights=3)
        for x, n in ((8, 3), (12, 6), (17, 3)): R.jet(sx * x, 32 if False else 31, 0, n, "g_lblue", "e_lblue"); [R.put(sx * x + a, n - 1, 31 + b, "g_lblue") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))] if n > 4 else None
        for z in (28, 32, 36): R.lamppost(sx * 3, z)
        for x in (23,): R.box(min(sx * x, sx * x), max(sx * x, sx * x), 1, 1, 27, 36, "leaf")
    # ---------------------------------------------------------------- inside: columns, braces, crossing with a crystal fountain and two great elms
    for x in range(-37, 38, 8):
        for sx in (1,):
            for sz in (-1, 1):
                if abs(x) < 12: continue
                R.column(x, sz * 13, 1, 8, "qpil"); 
                for q, h in ((12, 9), (11, 10), (10, 11), (9, 12), (13, 9), (12, 10), (11, 11), (10, 12)): R.put(x, h, sz * q, "marble")
    for sx in (-1, 1):
        for sz in (-1, 1):
            R.column(sx * 11, sz * 9, 1, 15, "qpil", r=1); R.column(sx * 11, sz * 16, 1, 8, "qpil")
    f = star(8, 9.6, 5.6, 22.5)
    R.mosaic(lambda x, z: ("g_lblue" if f(x, z) > .55 else "marble" if f(x, z) > .42 else "c_lblue" if f(x, z) > 0 else None), (-10, 10, -10, 10))
    W = R.pool(lambda x, z: math.hypot(x, z) < 4.2, (-6, 6, -6, 6), bed="light", lights=0)
    for r, h, k in ((2.3, 2, "e_lblue"), (1.5, 5, "g_lblue"), (1.0, 8, "g_white")):
        R.disc(r, h, "clear"); R.disc(r, h, k, r0=r - .9)
    for h in range(0, 11): R.put(0, h, 0, "e_white" if h in (2, 5, 8, 10) else "g_lblue")
    for sz in (-1, 1):
        for sx in (-1, 1):
            if sz > 0: continue
        if sz < 0: R.garden(lambda x, z: abs(x) <= 8 and -21 <= z <= -13, (-9, 9, -22, -12), mix=("fern", "gl_whi", "my_whi", "tgrass"), dens=.8, hedge="hedge"); R.bigtree(0, -17, 11, 6.5, "log", "leaf", arms=6)
    for sx in (-1, 1): R.garden(lambda x, z: 5 <= sx * x <= 9 and 13 <= z <= 20, (-10, 10, 12, 21), mix=("fern", "gl_whi", "my_yel", "tgrass"), dens=.8, hedge="hedge"); R.tree(sx * 7, 17, "silleaf", "sillog", 6, 2.6)
    R.edge([(x, z) for x in range(-9, 10) for z in (-12, -22) if abs(x) < 10], 0, "marble")
    # machine halls: line to the west, clean room to the east
    sys.path.insert(0, R3); import r_a
    a = r_a.assembly(); R.embed(a, dx=-25, keep=lambda x, h, z: abs(x) <= 12 and abs(z) <= 9 and h < 8 and not (abs(z) == 10) and (h > 0 or True))
    b = r_a.cleanroom(); R.embed(b, dx=25, turn=1, keep=lambda x, h, z: (max(abs(x), abs(z)) <= 8 or (h == 0 and max(abs(x), abs(z)) <= 12) or (max(abs(x), abs(z)) == 11 and h in (6, 7)) or (z == 12 and h > 0 and -7 <= x <= -3)) and not (h >= 1 and max(abs(x), abs(z)) == 12 and z < 12))
    # ways: from the door round the fountain, west along the line, east to the airlock
    R.path((0, 37), (0, 9), "g_lblue"); R.ringpath(7, "g_lblue"); R.path((-12, 6), (-6, 6), "g_white", lights=False); R.path((8, 0), (13, 0), "g_lblue", lights=False)
    R.clear(-1, 1, 1, 5, 23, 25); R.marks["doors"] = [(0, 25, "s")]
    R.marks["pins"] = [[-25, 6, 0, "Assembly Line"], [25, 8, 0, "Cleanroom"], [0, 12, 0, "Crystal fountain"]]
    R.body = lambda x, z: ins(x, z) or abs(x) <= 11 and 23 < z <= 26  # the ledge and piers outside the walls may be cut back where they meet something
    R.fin = dict(lamp="light", sym="xz" if False else "x")
    R.cams = [dict(n="hero", pos=(-56, 34, 78), at=(-2, 9, 0), fov=44, sun=.8, env=.7, ex=1.25), dict(n="front", pos=(0, 9, 78), at=(0, 12, 0), fov=52, sun=.6, env=.6, ex=1.25), dict(n="top", pos=(0, 130, 30), at=(0, 5, 4), fov=44, sun=.9, env=.7, ex=1.2),
              dict(n="in", pos=(0, 6, 21), at=(0, 9, -8), fov=80, sun=.5, env=.5, ex=1.35), dict(n="back", pos=(66, 40, -60), at=(0, 8, 0), fov=44, sun=.8, env=.7, ex=1.25), dict(n="cut", pos=(-50, 70, 70), at=(0, 2, 0), fov=44, sun=1.0, env=.8, ex=1.2, hide=lambda x, h, z: h > 6),
              dict(n="hall", pos=(-9, 10, 0), at=(-38, 8, 0), fov=78, sun=.5, env=.5, ex=1.35)]
    return R
