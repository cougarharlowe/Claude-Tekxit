"""Building and garden assets for the cavern design, version 5.

Every function returns an Asset: a dict {(dx, h, dz): (key, facing)} in local coordinates.
h = 0 is the floor plate, h = 1 the first block standing on it. "air" cells must stay open.
facing on a stair = the direction you walk up. doors = [(dx, dz, ux, uz)] with the outward direction.
"""
import math
import random

PHI = (1 + 5 ** 0.5) / 2
_AX = [(0, 1, PHI), (0, 1, -PHI), (1, PHI, 0), (1, -PHI, 0), (PHI, 0, 1), (-PHI, 0, 1)]
ICO_AXES = [tuple(v / math.sqrt(sum(q * q for q in a)) for v in a) for a in _AX]


def face_of(ux, uz):
    if abs(ux) >= abs(uz):
        return "east" if ux > 0 else "west"
    return "south" if uz > 0 else "north"


class Asset:
    def __init__(self, kind, title, after):
        self.kind, self.title, self.after = kind, title, after
        self.c, self.doors, self.decks = {}, [], []

    def put(self, x, h, z, key, facing=None, force=True):
        p = (int(x), int(h), int(z))
        if force or p not in self.c:
            self.c[p] = (key, facing)

    def get(self, x, h, z):
        return self.c.get((int(x), int(h), int(z)), (None, None))[0]

    def box(self):
        xs, hs, zs = zip(*self.c)
        return (min(xs), min(hs), min(zs)), (max(xs), max(hs), max(zs))

    def turn(self, q):
        """Rotate by q quarter turns (east -> south -> west -> north)."""
        if q % 4 == 0:
            return self
        a = Asset(self.kind, self.title, self.after)
        nxt = {"east": "south", "south": "west", "west": "north", "north": "east", None: None}
        c, doors, decks = self.c, self.doors, self.decks
        for _ in range(q % 4):
            c = {(-z, h, x): (k, nxt[f]) for (x, h, z), (k, f) in c.items()}
            doors = [(-z, x, -uz, ux) for x, z, ux, uz in doors]
            decks = [(-z, h, x) for x, h, z in decks]
        a.c, a.doors, a.decks = c, doors, decks
        return a


def disc(r):
    n = int(r + 1)
    for z in range(-n, n + 1):
        for x in range(-n, n + 1):
            d = math.hypot(x, z)
            if d < r + 0.5:
                yield x, z, d


def shell(a, f, x1, x2, h1, h2, z1, z2, key, thick=1.0, fill="air"):
    """f < 0 inside. Cells within `thick` of the surface get key(x,h,z); deeper cells are air."""
    for h in range(h1, h2 + 1):
        for z in range(z1, z2 + 1):
            for x in range(x1, x2 + 1):
                v = f(x, h, z)
                if v <= 0:
                    if v > -thick:
                        a.put(x, h, z, key(x, h, z))
                    elif fill:
                        a.put(x, h, z, fill, force=False)


def cut_door(a, x, z, ux, uz, half=1, high=3, depth=3):
    """3-wide opening through whatever stands at (x, z), and record it."""
    px, pz = -uz, ux
    for d in range(-depth, depth + 1):
        for s in range(-half, half + 1):
            for h in range(1, high + 1):
                p = (x + ux * d + px * s, h, z + uz * d + pz * s)
                if p in a.c and a.c[p][0] != "air":
                    a.c[p] = ("air", None)
    a.doors.append((x, z, ux, uz))


# ---------------------------------------------------------------- trees and garden pieces
def tree(kind, rng, room=30):
    a = Asset("tree", kind, "")
    if kind == "round":
        t = rng.choice([4, 5, 6]); r = rng.choice([2.3, 2.7, 3.2])
        if t + r + 1 > room:
            t, r = 3, 2.0
        for h in range(1, t + 1):
            a.put(0, h, 0, "log")
        for h in range(int(t - 1), int(t + r + 2)):
            for x, z, d in disc(r + 0.4):
                if math.hypot(d, (h - t - 0.6) * 1.15) < r and rng.random() < 0.96:
                    a.put(x, h, z, "leaf", force=False)
    elif kind == "cloud":            # niwaki: a leaning trunk with flat leaf pads
        x = z = 0
        lx, lz = rng.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
        t = rng.choice([5, 6, 7])
        if t + 2 > room:
            t = max(3, room - 3)
        pads = []
        for h in range(1, t + 1):
            a.put(x, h, z, "log")
            if h in (2, 4):
                x += lx; z += lz
                a.put(x, h, z, "log")
                pads.append((x + lx * 2 * (1 if h == 2 else -1) + lz, h + 1, z + lz * 2 * (1 if h == 2 else -1) + lx, 1.8))
        pads.append((x, t + 1, z, 2.4))
        for (px, h, pz, r) in pads:
            for dx, dz, d in disc(r):
                if d < r:
                    a.put(px + dx, h, pz + dz, "leaf3", force=False)
                if d < r - 1.2:
                    a.put(px + dx, h + 1, pz + dz, "leaf3", force=False)
    elif kind == "broad":            # wide shade tree
        t = 5
        if room < 11:
            return tree("round", rng, room)
        for h in range(1, t + 2):
            a.put(0, h, 0, "log")
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            a.put(dx, 1, dz, "log"); a.put(dx * 1, t, dz * 1, "log"); a.put(dx * 2, t + 1, dz * 2, "log")
        for h in range(t, t + 5):
            r = {0: 3.2, 1: 4.6, 2: 4.9, 3: 3.9, 4: 2.2}[h - t]
            for x, z, d in disc(r):
                if d < r - rng.random() * 0.7:
                    a.put(x, h, z, "leaf", force=False)
    elif kind == "blossom":
        t = 4; r = 2.8
        if t + r + 2 > room:
            t, r = 3, 2.0
        for h in range(1, t + 1):
            a.put(0, h, 0, "log")
        for h in range(t, int(t + r + 2)):
            for x, z, d in disc(r + 0.6):
                if math.hypot(d, (h - t) * 1.35) < r:
                    a.put(x, h, z, "leaf2", force=False)
                    if h == t and d > r - 1.2 and rng.random() < 0.45:
                        a.put(x, h - 1, z, "leaf2", force=False)     # hanging tips
    elif kind == "bush":
        for x, z, d in disc(1.2):
            a.put(x, 1, z, "leaf")
        a.put(0, 2, 0, "leaf")
    return a


# ---------------------------------------------------------------- factory buildings
def sawtooth(hx, hz, H):
    a = Asset("sawtooth", "Sawtooth hall", "north-light weaving sheds")
    Hw = min(8, H - 4)
    for x in range(-hx, hx + 1):
        for z in range(-hz, hz + 1):
            edge = abs(x) == hx or abs(z) == hz
            p = (z + hz) % 6
            if edge:
                col = ((x + hx) % 4 == 0 if abs(z) == hz else (z + hz) % 4 == 0) or (abs(x) == hx and abs(z) == hz)
                for h in range(1, Hw + 1):
                    a.put(x, h, z, "slate" if h == 1 else ("marble" if col or h == Hw else "glass"))
            else:
                for h in range(1, Hw + 1):
                    a.put(x, h, z, "air")
            a.put(x, Hw + 1 + p // 2, z, "marble")
            if p == 5:
                for h in (Hw + 1, Hw + 2):
                    a.put(x, h, z, "dglass")
            elif edge and abs(x) == hx:
                for h in range(Hw + 1, Hw + 1 + p // 2):
                    a.put(x, h, z, "marble")
    for s in (-1, 1):
        cut_door(a, 0, s * hz, 0, s)
        cut_door(a, s * hx, 0, s, 0)
    return a


def diamond(hx, hz, H):
    a = Asset("diamond", "Diamond hall", "Tesla's Nevada Gigafactory footprint")
    R = min(hx, hz); Hw = min(H, 9)
    for x in range(-R, R + 1):
        for z in range(-R, R + 1):
            d = abs(x) + abs(z)
            if d > R:
                continue
            for h in range(1, Hw):
                if d > R - 1:
                    a.put(x, h, z, "slate" if h == 1 else ("marble" if (h == Hw - 1 or (x + z) % 4 == 0) else "glass"))
                else:
                    a.put(x, h, z, "air")
            a.put(x, Hw, z, "dglass" if (min(abs(x), abs(z)) <= 1 and d < R - 2) else "marble")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cut_door(a, ux * R, uz * R, ux, uz)
    return a


def lattice(hx, hz, H, deck=None):
    a = Asset("lattice", "Lattice tower", "Shukhov's hyperboloid towers")
    r0 = min(hx, hz) - 1; rt = r0 * 0.62; H = min(H, 34); n = 14; phi = math.radians(100)
    for sgn in (1, -1):
        for k in range(n):
            t0 = 2 * math.pi * k / n; t1 = t0 + sgn * phi
            p0 = (r0 * math.cos(t0), r0 * math.sin(t0)); p1 = (rt * math.cos(t1), rt * math.sin(t1))
            for s in range(H * 4 + 1):
                t = s / (H * 4)
                a.put(round(p0[0] + (p1[0] - p0[0]) * t), round(1 + t * (H - 2)), round(p0[1] + (p1[1] - p0[1]) * t), "marble")

    def rad(h):
        t = (h - 1) / (H - 2)
        return math.hypot(r0 + (rt * math.cos(phi) - r0) * t, rt * math.sin(phi) * t)
    for h in list(range(1, H, 7)) + [H - 1]:
        rr = rad(h)
        for x, z, d in disc(rr + 1):
            if abs(d - rr) < 0.6:
                a.put(x, h, z, "steel")
    rr = rad(H - 1)
    for x, z, d in disc(rr):
        if d < rr - 0.4:
            a.put(x, H, z, "dglass"); a.put(x, H - 1, z, "steel" if d > rr - 1.5 else "dglass")
    if deck and 1 < deck < H - 1:
        rr = rad(deck)
        for x, z, d in disc(rr):
            if d < rr + 0.2:
                a.put(x, deck, z, "marble" if d > rr - 1.4 else "glass")
        a.decks.append((0, deck, 0))
        for h in range(1, 4):                       # openings through the lattice at deck level
            for x, z, d in disc(rr + 1):
                if d > rr - 1.8 and (abs(x) <= 1 or abs(z) <= 1) and a.get(x, deck + h, z):
                    a.put(x, deck + h, z, "air")
        ladder_stair(a, 0, 0, deck, 3)
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cut_door(a, ux * r0, uz * r0, ux, uz, depth=2)
    return a


def ladder_stair(a, cx, cz, top, r=3, start=0.0, clear=4):
    """Round stair, 16 steps a turn, from the plate up to a deck whose floor is at h = top.
    Treads are stairs on the leading edge and full blocks behind, 2 wide round a marble post."""
    n = 16
    steps = top
    for x, z, d in disc(r):
        th = (math.atan2(z, x) - start) % (2 * math.pi)
        sec = int(th / (2 * math.pi) * n)
        if d < 0.7:
            for h in range(1, top + 1):
                a.put(cx + x, h, cz + z, "marble")
            continue
        if d >= r + 0.5:
            continue
        cols = [k for k in range(1, steps + 1) if (k - 1) % n == sec]
        for h in range(1, top + clear):
            a.put(cx + x, h, cz + z, "air")
        for k in cols:                               # tread k has its top at h = k
            up = (-math.sin(th + start), math.cos(th + start))   # climbing direction (angle grows)
            f = face_of(*up)
            du = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}[f]
            bx, bz = x - du[0], z - du[1]
            thb = (math.atan2(bz, bx) - start) % (2 * math.pi)
            secb = int(thb / (2 * math.pi) * n)
            lead = secb != sec
            a.put(cx + x, k, cz + z, "mstair" if lead else "marble", f if lead else None)


def glassblock(hx, hz, H, deck=None):
    a = Asset("glassblock", "Glass block", "Van Nelle and Fagus factories")
    hx, hz = min(hx, 10), min(hz, 7)
    H = min(H, 26); H -= (H - 1) % 5
    slabs = set(range(5, H + 1, 5))
    if deck:
        slabs = {s for s in slabs if abs(s - deck) > 3} | {deck}
    for x in range(-hx, hx + 1):
        for z in range(-hz, hz + 1):
            edge = abs(x) == hx or abs(z) == hz; corner = abs(x) == hx and abs(z) == hz
            for h in range(1, H + 1):
                if h in slabs or h == H:
                    a.put(x, h, z, "marble" if edge or (x % 5 and z % 4) else "light" if h < H and x % 5 == 0 and z % 4 == 0 else "marble")
                elif edge:
                    a.put(x, h, z, "steel" if (not corner and abs(z) == hz and (x + hx) % 5 == 0) else "dglass")
                else:
                    a.put(x, h, z, "air")
    top = max(s for s in slabs)
    ladder_stair(a, hx - 4, 0, deck or top, 3)
    if deck:
        a.decks.append((0, deck, 0))
        for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for s in (-1, 0, 1):
                for h in (1, 2, 3):
                    a.put(ux * hx - uz * s, deck + h, uz * hz + ux * s, "air")
    cut_door(a, 0, hz, 0, 1); cut_door(a, 0, -hz, 0, -1)
    return a


def greenslope(hx, hz, H=9, rng=None):
    """CopenHill / Ford Rouge: a hall whose whole roof is a planted slope you can walk up to a terrace
    level with the floor above."""
    a = Asset("greenslope", "Green-roof hall", "CopenHill and Ford Rouge")
    L = 2 * hz + 1
    flat = 7                                          # terrace depth at the high end (z = -hz)
    run = L - flat - 1

    def top(z):
        u = (hz - z) / run                            # 0 at the low end
        return max(0, min(H, int(math.floor(u * H + 1e-6)) ))

    def lane(z):                                      # S-curve across the slope
        u = (hz - z) / run
        return (hx - 5) * 0.75 * math.sin(u * 2 * math.pi)
    for z in range(-hz, hz + 1):
        t = top(z); below = top(z + 1)
        for x in range(-hx, hx + 1):
            edge = abs(x) == hx or z == -hz
            on = abs(x - lane(z)) < 1.6 + 0.9 * abs(math.cos((hz - z) / run * 2 * math.pi))
            terrace = t == H and z < hz - run
            if t == 0:
                a.put(x, 0, z, "marble" if on else "grass")
                continue
            if terrace:
                key = "glass" if (abs(x) <= hx - 3 and z == -hz + 3) else "marble"
            elif on:
                key = "mstair" if t > below else "marble"
            elif edge:
                key = "marble"
            else:
                key = "grass"
            a.put(x, t, z, key, "north" if key == "mstair" else None)
            if key == "mstair" and t > 1:
                a.put(x, t - 1, z, "marble")
            if key == "grass":
                a.put(x, t - 1, z, "dirt") if t > 1 else None
            for h in range(1, t - (1 if key in ("grass", "mstair") else 0)):
                if edge:                              # stacked-brick facade: long windows, staggered
                    row = (h - 1) // 1
                    u = (z + row * 2) % 6 if abs(x) == hx else (x + row * 2) % 6
                    a.put(x, h, z, "slate" if h == 1 else ("dglass" if u < 3 and h < t - 1 else "marble"))
                else:
                    a.put(x, h, z, "air")
            if edge and t > 1 and abs(x) == hx:
                a.put(x, t + 1, z, "marble") if (z + hz) % 4 == 0 else None
            if terrace and (abs(x) == hx or z == -hz):
                a.put(x, t + 1, z, "marble")
    a.decks.append((0, H, -hz + 3))
    cut_door(a, 0, -hz, 0, -1, depth=1)
    for s in (-1, 1):
        cut_door(a, s * hx, -hz + 5, s, 0, depth=1)
    rng = rng or random.Random(4)
    for z in range(-hz + flat + 1, hz - 3, 4):
        for s in (-1, 1):
            x = int(round(lane(z))) + s * rng.choice([5, 6, 7])
            t = top(z)
            if abs(x) < hx - 1 and a.get(x, t, z) == "grass" and t >= 1:
                a.put(x, t + 1, z, "leaf"); 
                if rng.random() < 0.6:
                    a.put(x, t + 2, z, "leaf")
    a.up_dir = (0, -1)
    return a


def mill(hx, hz, H=11):
    """Bombay Sapphire distillery: a plain gabled mill with two glasshouses pouring out of its side."""
    a = Asset("mill", "Glasshouse mill", "Bombay Sapphire distillery, Heatherwick")
    zb = -hz + 5                                       # the hall is 11 deep along the north side
    z0, z1 = -hz, -hz + 10
    zm = (z0 + z1) // 2; Hw = 6
    for x in range(-hx, hx + 1):
        for z in range(z0, z1 + 1):
            roof = Hw + 5 - abs(z - zm)
            edge = abs(x) == hx or z in (z0, z1)
            for h in range(1, roof + 1):
                if h == roof:
                    a.put(x, h, z, "slate" if (x + hx) % 6 else "marble")
                elif abs(x) == hx or (z in (z0, z1) and h < roof):
                    win = h in (3, 4) and ((x + hx) % 4 in (1, 2) if z in (z0, z1) else (z - z0) % 4 in (1, 2))
                    a.put(x, h, z, "dglass" if win else "marble")
                else:
                    a.put(x, h, z, "air")
    bulbs = [(-hx // 2 - 1, z1 + (hz - z1) * 0.52, 5.4, 9.5), (hx // 2 + 1, z1 + (hz - z1) * 0.40, 6.2, 12.0)]
    for (bx, bz, r, hh) in bulbs:
        def f(x, h, z, bx=bx, bz=bz, r=r, hh=hh):
            v = (math.sqrt((x - bx) ** 2 + (z - bz) ** 2) / r) ** 2 + (h / hh) ** 2
            bulb = (math.sqrt(v) - 1) * r
            t = max(0, min(1, (z - z1) / max(1, bz - z1)))    # the neck pouring out of the wall
            nr = 1.8 + 1.6 * t
            neck = max(math.sqrt((x - (bx + 3.0 * math.sin((1 - t) * math.pi) * (1 if bx < 0 else -1))) ** 2 + (h - 1.2) ** 2) - nr - 0.9,
                       z1 - z, z - bz)
            return min(bulb, neck)

        def key(x, h, z, bx=bx, bz=bz):
            ang = math.degrees(math.atan2(z - bz, x - bx))
            d = math.hypot(x - bx, z - bz)
            return "steel" if (h == 1 or (ang % 30) < min(29, 34 / max(d, 1.0))) else "dglass"
        R = int(r + 5)
        shell(a, f, int(bx - R), int(bx + R), 1, int(hh + 1), z1 + 1, min(hz, int(bz + r + 2)), key)
        for x, z, d in disc(r - 1):
            a.put(int(round(bx)) + x, 0, int(round(bz)) + z, "marble" if abs(x) <= 1 or d > r - 1.6 else "grass")
        for x, z, d in disc(r - 2):
            if d > 2.2 and (x * 3 + z * 5) % 4 == 0:
                a.put(int(round(bx)) + x, 1, int(round(bz)) + z, "leaf")
        for s in (-1, 0, 1):
            for h in (1, 2, 3):
                a.put(int(round(bx)) + s, h, z1, "air")
        cut_door(a, int(round(bx)), int(round(bz + r)) - 1, 0, 1, depth=2)
    cut_door(a, 0, z0, 0, -1, depth=1)
    cut_door(a, 0, z1, 0, 1, depth=1)
    for s in (-1, 1):
        cut_door(a, s * hx, zm, s, 0, depth=1)
    return a


def zollverein(hx, hz, H):
    """Zollverein shaft XII: strict cubes on one axis, steel grid with infill, and the twin-strut headframe."""
    a = Asset("zollverein", "Shaft hall", "Zollverein shaft XII, Essen")
    H = min(H, 24)
    main = (min(6, hx - 5), hz - 1, min(11, H - 6))

    def cube(x1, x2, z1, z2, hh):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                ed = x in (x1, x2) or z in (z1, z2)
                for h in range(1, hh + 1):
                    if h == hh:
                        a.put(x, h, z, "steel" if ed else "marble")
                    elif ed:
                        c = (x in (x1, x2) and z in (z1, z2)) or (((x - x1) % 4 == 0) if z in (z1, z2) else ((z - z1) % 4 == 0))
                        band = hh - 4 <= h <= hh - 2
                        a.put(x, h, z, "steel" if c or h == 1 or h % 4 == 1 and not band else ("dglass" if band else "marble"))
                    else:
                        a.put(x, h, z, "air")
    mx, mz, mh = main
    cube(-hx, -mx, -hz + 4, hz - 6, 7)
    cube(mx, hx, -hz + 4, hz - 6, 7)
    cube(-mx, mx, -hz, hz - 3, mh)
    for s in (-1, 1):                                  # openings between the cubes
        for z in range(-1, 2):
            for h in (1, 2, 3):
                a.put(s * mx, h, z, "air")
    if H >= mh + 6:                                    # headframe: two A-frames over the main hall, sheave wheels
        for zz in (-2, 2):
            for h in range(mh + 1, H + 1):
                t = (h - mh - 1) / max(1, H - mh - 1)
                off = (1 - t) * (mx - 0.5)
                a.put(round(off), h, zz, "steel"); a.put(-round(off), h, zz, "steel")
        for z in range(-2, 3):
            for x in range(-1, 2):
                a.put(x, H, z, "steel")
            for q in (0.45, 0.75):
                h = int(mh + (H - mh) * q); o = round((1 - (h - mh - 1) / max(1, H - mh - 1)) * (mx - 0.5))
                a.put(o, h, z, "steel"); a.put(-o, h, z, "steel")
        for zz in (-1, 1):
            for k in range(24):
                an = k * math.pi / 12
                a.put(round(2.3 * math.cos(an)), H + 3 + round(2.3 * math.sin(an)) - 0, zz, "steel")
    cut_door(a, 0, hz - 3, 0, 1, depth=1); cut_door(a, 0, -hz, 0, -1, depth=1)
    for s in (-1, 1):
        cut_door(a, s * hx, 0, s, 0, depth=1)
    return a


def gasometer(R, H):
    a = Asset("gasometer", "Gas holder", "Vienna Gasometers")
    dome = max(3, int(R * 0.45)); W = max(7, min(H - dome - 1, 15)); sp = max(6, round(2 * math.pi * R / 12))
    for x, z, d in disc(R):
        th = math.atan2(z, x); arc = (th * R) % sp
        if d >= R - 0.5:
            for h in range(1, W + 1):
                pil = arc < 1.05
                mid = abs(arc - 1 - (sp - 1) / 2)
                win = not pil and 3 <= h <= W - 4 + (1 if mid < 1 else 0) and mid < (sp - 1) / 2 - 0.6 and h % 6 != 2
                a.put(x, h, z, "slate" if h == 1 else ("marble" if pil or h >= W - 1 or not win else "glass"))
        else:
            for h in range(1, W + 1):
                a.put(x, h, z, "air")
        hd = W + int(round(dome * math.sqrt(max(0, 1 - (d / (R + 0.3)) ** 2))))
        hn = W + int(round(dome * math.sqrt(max(0, 1 - (min(R, d + 1) / (R + 0.3)) ** 2))))
        if d < R - 0.5:
            for h in range(min(hn + 1, hd), hd + 1):
                rib = (math.degrees(th) % 30) < min(29.5, 60 / max(d, 0.6)) or abs(d - R * 0.55) < 0.5
                if h > W:
                    a.put(x, h, z, "steel" if rib else "dglass")
    if W >= 10:                                        # gallery ring half way, with a round stair up to it
        g = 6 if W < 12 else 7
        for x, z, d in disc(R - 1):
            if R - 4.5 < d < R - 0.5:
                a.put(x, g, z, "marble")
            elif R - 5.5 < d <= R - 4.5:
                pass
        ladder_stair(a, 0, -(R - 6), g, 3)
        for s in range(-1, 2):
            a.put(s, g, -(R - 3), "marble"); a.put(s, g, -(R - 2), "marble")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cut_door(a, ux * R, uz * R, ux, uz, depth=1)
    return a


def habitat(hx, hz, H, rng):
    """Habitat 67 / Nakagin: stacked modules; every roof is the garden of the module above."""
    a = Asset("habitat", "Stacked modules", "Habitat 67 and the Nakagin capsules")
    levels = max(2, min(5, (H - 1) // 5))
    mods = []
    for lv in range(levels):
        ex, ez = hx - 3 - lv * 3, hz - 3 - lv * 3
        if ex < 2 or ez < 2:
            break
        for mx in range(-ex, ex + 1, 7):
            for mz in range(-ez, ez + 1, 7):
                jx, jz = rng.choice([-1, 0, 1]), rng.choice([-1, 0, 1])
                if lv and rng.random() < 0.28:
                    continue
                x, z = mx + jx, mz + jz
                if lv and not any(abs(x - q[0]) < 5 and abs(z - q[1]) < 5 and q[2] == lv - 1 for q in mods):
                    continue
                if abs(x) + 3 > hx or abs(z) + 3 > hz:
                    x, z = mx, mz
                mods.append((x, z, lv, rng.random() < 0.5))
    for (mx, mz, lv, along) in mods:
        b = lv * 5
        for x in range(mx - 3, mx + 4):
            for z in range(mz - 3, mz + 4):
                ed = abs(x - mx) == 3 or abs(z - mz) == 3
                for h in range(b + (1 if lv == 0 else 0), b + 5):
                    if h == b and lv:
                        a.put(x, h, z, "marble"); continue
                    if ed:
                        end = (abs(x - mx) == 3 and along) or (abs(z - mz) == 3 and not along)
                        q = (z - mz) if along else (x - mx)
                        rr = math.hypot(q, h - b - 2.5)
                        a.put(x, h, z, ("dglass" if rr < 1.7 else ("steel" if rr < 2.4 else "marble")) if end else "marble", force=False)
                    else:
                        a.put(x, h, z, "air", force=False)
                a.put(x, b + 5, z, "marble" if ed or lv + 1 >= levels and abs(x - mx) < 3 and (x + z) % 5 == 0 else "grass", force=False)
    for (mx, mz, lv, along) in mods:                   # a shrub or two on open roofs
        for _ in range(3):
            x, z = mx + rng.randint(-2, 2), mz + rng.randint(-2, 2)
            if a.get(x, lv * 5 + 5, z) == "grass" and a.get(x, lv * 5 + 6, z) is None:
                a.put(x, lv * 5 + 6, z, "leaf")
    for ux, uz in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        x, z = ux * (hx + 1), uz * (hz + 1)
        for d in range(0, max(hx, hz)):
            p = (x - ux * d, 2, z - uz * d)
            if a.c.get(p, ("air", None))[0] != "air":
                cut_door(a, p[0], p[2], ux, uz, depth=0)
                break
    return a


def climatron(R):
    a = Asset("climatron", "Low geodesic greenhouse", "the Climatron, St. Louis")
    Hh = R * 0.8; Rs = (R * R + Hh * Hh) / (2 * Hh); cy = Hh - Rs
    sp = Rs / 1.75

    def f(x, h, z):
        return math.sqrt(x * x + z * z + (h - cy) ** 2) - Rs

    def key(x, h, z):
        if h == 1:
            return "marble"
        for (ax, ay, az) in ICO_AXES:
            d = x * ax + (h - cy) * ay + z * az
            if abs(d / sp - round(d / sp)) * sp < 0.5:
                return "rib"
        return "dglass"
    shell(a, f, -R - 1, R + 1, 1, int(Hh + 1), -R - 1, R + 1, key)
    for x, z, d in disc(R - 1):
        ring = abs(d - R * 0.55)
        spoke = min(abs(x), abs(z)) <= 1 and d > R * 0.55
        k = "glass" if ring < 0.5 or (min(abs(x), abs(z)) == 0 and d > R * 0.55) else ("marble" if ring < 1.5 or spoke else "grass")
        a.put(x, 0, z, k)
    rng = random.Random(R)
    for (tx, tz, kind) in ((0, 0, "broad" if R >= 11 else "round"),):
        for (dx, h, dz), (k, fc) in tree(kind, rng, int(Hh) - 1).c.items():
            if f(tx + dx, h, tz + dz) < -1.2:
                a.put(tx + dx, h, tz + dz, k)
    for x, z, d in disc(R - 2):
        if a.get(x, 0, z) == "grass" and a.get(x, 1, z) == "air" and rng.random() < 0.18:
            a.put(x, 1, z, "leaf" if rng.random() < 0.6 else "flower")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cut_door(a, ux * R, uz * R, ux, uz, depth=3)
    return a


def wavehall(hx, hz, H):
    """Heydar Aliyev Center: the roof is one sheet that rises out of the ground and rolls over."""
    a = Asset("wavehall", "Wave hall", "Heydar Aliyev Center, Zaha Hadid")
    H = min(H, 12)

    def top(x, z):
        u = (x + hx) / (2 * hx); v = z / hz
        crest = 0.62 + 0.14 * v
        s = math.sin(min(1, u / crest) * math.pi / 2) ** 2 if u < crest else 0.42 + 0.58 * math.cos((u - crest) / (1 - crest) * math.pi / 2) ** 2
        return max(0, (H - 1) * s * (0.80 + 0.20 * math.cos(v * math.pi * 0.9)))
    for x in range(-hx, hx + 1):
        for z in range(-hz, hz + 1):
            t = int(round(top(x, z)))
            if t < 1:
                a.put(x, 0, z, "marble"); continue
            lo = min(int(round(top(min(hx, max(-hx, x + dx)), min(hz, max(-hz, z + dz))))) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            stripe = (z + hz + int(4 * math.sin((x + hx) / hx * 1.7))) % 7 == 0
            for h in range(max(1, min(lo + 1, t)), t + 1):
                a.put(x, h, z, "glass" if stripe and t > 2 else "marble")
            ed = abs(z) == hz or x == hx
            for h in range(1, max(1, min(lo + 1, t))):
                if ed:
                    a.put(x, h, z, "steel" if ((x + hx) % 5 == 0 if abs(z) == hz else (z + hz) % 5 == 0) else "dglass")
                else:
                    a.put(x, h, z, "air")
    cut_door(a, int(hx * 0.45), hz, 0, 1, depth=1); cut_door(a, int(hx * 0.45), -hz, 0, -1, depth=1)
    cut_door(a, hx, 0, 1, 0, depth=1)
    return a


def coolingtower(R, H, rng):
    """A cooling tower opened at the foot, with a garden inside."""
    a = Asset("coolingtower", "Cooling tower garden", "hyperboloid cooling towers")
    H = min(H, 30); hw = H * 0.72; rw = R * 0.62; cc = hw / math.sqrt((R / rw) ** 2 - 1)

    def rad(h):
        return rw * math.sqrt(1 + ((h - hw) / cc) ** 2)
    for h in range(1, H + 1):
        rr = rad(h); rn = rad(h + 1)
        for x, z, d in disc(R + 1):
            th = math.degrees(math.atan2(z, x))
            if min(rr, rn) - 0.55 < d < max(rr, rn) + 0.55 or abs(d - rr) < 0.55:
                if h <= 4:                             # raking legs, zigzag
                    ph = (th % 24) / 24; leg = h / 5
                    if abs(ph - leg / 2) < 0.11 or abs(ph - 1 + leg / 2) < 0.11:
                        a.put(x, h, z, "marble")
                    else:
                        a.put(x, h, z, "air")
                else:
                    a.put(x, h, z, "steel" if h in (5, H) else ("glass" if (th % 30) < 9 else "marble"))
            elif d < rr:
                a.put(x, h, z, "air")
    for x, z, d in disc(R - 2):
        spoke = min(abs(x), abs(z)) <= 1
        k = "glass" if min(abs(x), abs(z)) == 0 and d > 3 or abs(d - 4) < 0.5 else ("marble" if spoke or abs(d - 4) < 1.5 else "grass")
        a.put(x, 0, z, k)
    for x, z, d in disc(2):
        a.put(x, 0, z, "grass")
    for (dx, h, dz), (k, fc) in tree("broad", rng, 14).c.items():
        if math.hypot(dx, dz) < R * 0.55 or k == "log":
            a.put(dx, h, dz, k)
    for x, z, d in disc(R - 3):
        if a.get(x, 0, z) == "grass" and a.get(x, 1, z) == "air" and rng.random() < 0.3:
            a.put(x, 1, z, "flower" if rng.random() < 0.6 else "leaf")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cut_door(a, ux * R, uz * R, ux, uz, depth=2)
    return a


def silos(hx, hz, H):
    a = Asset("silos", "Silo row", "grain silos, Zeitz MOCAA and Quaker Square")
    H = min(H, 22); r = 4
    nx = max(1, (hx - r) // (2 * r)); nz = 1 if hz >= 9 else 0
    xs = [q * 2 * r for q in range(-nx, nx + 1)]
    zs = [-r, r] if nz else [0]
    W = H - 5
    for cx in xs:
        for cz in zs:
            for x, z, d in disc(r):
                th = math.degrees(math.atan2(z, x)) % 90
                for h in range(1, W + 1):
                    if d >= r - 0.5:
                        slot = 40 < th < 50 and h > 3
                        a.put(cx + x, h, cz + z, "glass" if slot else ("slate" if h <= 1 else "marble"))
                    elif a.get(cx + x, h, cz + z) in (None, "air"):
                        a.put(cx + x, h, cz + z, "air" if h < W else "marble")
    X = xs[-1] + r; Z = zs[-1] + (r if nz else 2)       # headhouse gallery over the silos
    zz = 3
    for x in range(-X, X + 1):
        for z in range(-zz, zz + 1):
            for h in range(W + 1, H + 1):
                ed = abs(x) == X or abs(z) == zz
                if h == H or h == W + 1:
                    a.put(x, h, z, "steel" if ed else "marble")
                elif ed:
                    a.put(x, h, z, "steel" if (x + X) % 4 == 0 and abs(z) == zz or abs(x) == X and abs(z) == zz else "dglass")
                else:
                    a.put(x, h, z, "air")
    # through passages at the foot, both ways
    for x in range(-X, X + 1):
        for cz in zs:
            for s in (-1, 0, 1):
                for h in (1, 2, 3):
                    if a.get(x, h, cz + s):
                        a.put(x, h, cz + s, "air")
    for cx in xs:
        for z in range(-Z, Z + 1):
            for s in (-1, 0, 1):
                for h in (1, 2, 3):
                    if a.get(cx + s, h, z):
                        a.put(cx + s, h, z, "air")
    for cz in zs:
        a.doors += [(X, cz, 1, 0), (-X, cz, -1, 0)]
    for cx in xs:
        a.doors += [(cx, Z, 0, 1), (cx, -Z, 0, -1)]
    return a


# ---------------------------------------------------------------- garden rooms and unique builds
def teahouse(rng=None):
    a = Asset("teahouse", "Garden pavilion", "a stroll-garden tea house")
    for x in range(-4, 5):
        for z in range(-4, 5):
            a.put(x, 0, z, "marble" if max(abs(x), abs(z)) > 2 or x == 0 or z == 0 else "basalt")
            for h in range(1, 5):
                a.put(x, h, z, "air")
    for x in (-3, 3):
        for z in (-3, 3):
            for h in range(1, 5):
                a.put(x, h, z, "log")
    for x in range(-3, 4):                               # back wall with a round moon window
        for h in range(1, 5):
            rr = math.hypot(x, h - 2.5)
            a.put(x, h, -3, "dglass" if rr < 1.8 else "marble")
    for t, r in enumerate((5, 4, 2, 1)):
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                m = max(abs(x), abs(z))
                if t < 3 and m < r - (1 if t != 1 else 2) and not t == 0:
                    continue
                if t == 0 and m < 3:
                    continue
                a.put(x, 5 + t, z, "slate")
    for x in (-5, 5):
        for z in (-5, 5):
            a.put(x, 6, z, "slate")                      # upturned corners
    a.put(0, 4, 0, "light")
    a.doors = [(0, 4, 0, 1), (4, 0, 1, 0), (-4, 0, -1, 0)]
    return a


def moongate():
    """Round doorway: a wall across the path (path runs along z) with a circle cut through it."""
    a = Asset("moongate", "Moon gate", "Chinese garden moon gates")
    for x in range(-7, 8):
        for h in range(1, 9):
            d = math.hypot(x, h - 4)
            if d < 3.9:
                a.put(x, h, 0, "air")
            elif d < 4.9:
                a.put(x, h, 0, "steel")
            elif h <= 8 - max(0, abs(x) - 4):
                a.put(x, h, 0, "marble")
    a.doors = [(0, 0, 0, 1), (0, 0, 0, -1)]
    return a


def amphitheatre(R=9):
    a = Asset("amphitheatre", "Garden amphitheatre", "a stepped turf ring")
    for x, z, d in disc(R):
        th = math.degrees(math.atan2(x, z))              # open toward +z
        if d < R - 4.5:
            a.put(x, 0, z, "glass" if abs(d - (R - 5.5)) < 0.5 else "marble")
            for h in range(1, 4):
                a.put(x, h, z, "air")
        elif abs(th) > 42:
            t = int(d - (R - 4.5)) // 1
            t = min(3, 1 + t // 2 + (t % 2) * 0)
            for h in range(1, t):
                a.put(x, h, z, "slate")
            aisle = abs(abs(th) - 90) < 60 / max(d, 1) or abs(th) > 180 - 60 / max(d, 1)
            a.put(x, t, z, "marble" if aisle or d < R - 3.5 and False else "grass")
            if d > R - 0.5:
                a.put(x, t, z, "marble"); 
        else:
            a.put(x, 0, z, "marble")
    a.doors = [(0, R, 0, 1)]
    return a


def lotus(R=13, H=15):
    """ArtScience Museum: petals of different heights opening round a pool."""
    a = Asset("lotus", "Lotus hall", "ArtScience Museum, Safdie")
    n = 9
    for k in range(n):
        th = 2 * math.pi * k / n
        Lk = R * (0.78 + 0.22 * math.cos(th * 1.0 + 0.6)); Hk = H * (0.62 + 0.38 * math.cos(th + 0.6))
        for s in range(0, 90):
            t = s / 89
            rr = 3.6 + (Lk - 3.6) * t; hh = 1 + (Hk - 1) * t ** 1.7
            wd = (1.6 + 2.3 * math.sin(min(1, t * 1.15) * math.pi * 0.62)) * R / 13
            for w in range(-8, 9):
                off = w * 0.5
                if abs(off) > wd:
                    continue
                lift = (abs(off) / max(wd, 0.1)) ** 2 * 1.6 * t
                x = rr * math.cos(th) - off * math.sin(th); z = rr * math.sin(th) + off * math.cos(th)
                kk = "dglass" if t > 0.9 else "marble"
                a.put(round(x), round(hh + lift), round(z), kk)
                if t < 0.9 and abs(off) < wd - 0.7 and round(hh + lift) > 2:
                    a.put(round(x), round(hh + lift) - 1, round(z), "slate", force=False)
    for x, z, d in disc(R - 1):
        if d < 3.2:
            a.put(x, 0, z, "water")
        elif d < 4.4:
            a.put(x, 0, z, "marble")
        elif d < R - 1:
            a.put(x, 0, z, "marble" if abs(d - 7) < 1.5 and abs(d - 7) >= .5 else ("glass" if abs(d - 7) < 0.5 else "grass"))
    for h in range(1, 4):                                # keep the ring walk under the petals open
        for x, z, d in disc(R):
            if 5.4 < d < 8.6 and a.get(x, h, z):
                a.put(x, h, z, "air")
    a.doors = [(R - 3, 0, 1, 0), (-(R - 3), 0, -1, 0), (0, R - 3, 0, 1), (0, -(R - 3), 0, -1)]
    return a


def nautilus(R=15, turns=2.05):
    """A greenhouse grown on a logarithmic spiral: you walk in at the wide mouth and round to the middle."""
    a = Asset("ammonite", "Ammonite greenhouse", "a nautilus shell's logarithmic spiral")
    b = math.log(R / 3.2) / (2 * math.pi * turns)

    def whorl(x, z):
        rho = math.hypot(x, z)
        if rho < 0.5:
            return None
        th = math.atan2(z, x) % (2 * math.pi)
        r0 = 3.2 * math.exp(b * th)
        k = math.floor((math.log(rho / r0)) / (2 * math.pi * b)) if rho > r0 else -1
        ang = th + 2 * math.pi * k                      # total angle of the wall just inside this point
        if ang + 2 * math.pi > 2 * math.pi * turns:
            return None
        lo = 3.2 * math.exp(b * ang) if ang >= 0 else 0.0
        hi = 3.2 * math.exp(b * (ang + 2 * math.pi))
        return lo, hi, ang
    top = {}
    for x, z, d in disc(R + 1):
        w = whorl(x, z)
        if not w:
            continue
        lo, hi, ang = w
        t = (d - lo) / (hi - lo)
        hh = (hi - lo) * 1.02 + 1.5
        if lo == 0:
            top[(x, z)] = (hi * 1.0 * math.sqrt(max(0, 1 - (d / hi) ** 2)) + 3.4, t, ang, True)
        else:
            top[(x, z)] = (hh * math.sin(math.pi * min(1, max(0, t * 0.94 + 0.06))) ** 0.55 + 1.2, t, ang, False)
    for (x, z), (h_, t, ang, core) in top.items():
        hi_ = int(round(h_))
        nb = [top.get((x + dx, z + dz)) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        outer = any(n_ is None for n_ in nb)
        turnjump = any(n_ is not None and abs(n_[2] - ang) > 3 for n_ in nb) and t > 0.5
        lo_ = min([int(round(n_[0])) if n_ else 0 for n_ in nb])
        rib = (math.degrees(ang) % 36) < min(35, 58 / max(1.5, math.hypot(x, z)))
        for h in range(1, hi_ + 1):
            if outer or turnjump:
                a.put(x, h, z, "rib" if h == 1 or rib else "dglass")
            elif h > min(lo_, hi_ - 1):
                a.put(x, h, z, "rib" if rib else "dglass")
            else:
                a.put(x, h, z, "air")
        mid = abs(t - 0.5) * (1 if core else 1) 
        lo_r, hi_r = whorl(x, z)[0], whorl(x, z)[1]
        off = (t - 0.5) * (hi_r - lo_r)
        a.put(x, 0, z, "glass" if abs(off) < 0.5 and not core else ("marble" if abs(off) < 1.5 or outer or turnjump or core else "grass"))
    rng = random.Random(8)
    for (x, z), (h_, t, ang, core) in top.items():
        if a.get(x, 0, z) == "grass" and a.get(x, 1, z) == "air" and rng.random() < 0.4:
            a.put(x, 1, z, rng.choice(["leaf", "flower", "flower"]))
            if a.get(x, 2, z) == "air" and a.get(x, 3, z) == "air" and rng.random() < 0.18:
                a.put(x, 1, z, "leaf"); a.put(x, 2, z, "leaf")
    # open the mouth (outer end of the spiral) and a door between whorls into the core
    end = 2 * math.pi * (turns - 1); r1, r2 = 3.2 * math.exp(b * end), 3.2 * math.exp(b * (end + 2 * math.pi))
    ea = end % (2 * math.pi); rm = (r1 + r2) / 2
    for da in range(-6, 10):
        an = ea + da * 0.03
        for q in range(-3, 4):
            x, z = round((rm + q * 0.5) * math.cos(an)), round((rm + q * 0.5) * math.sin(an))
            for h in (1, 2, 3):
                if (x, h, z) in a.c:
                    a.put(x, h, z, "air")
    a.doors = [(round(rm * math.cos(ea)), round(rm * math.sin(ea)), -math.sin(ea), math.cos(ea))]
    for an in (0.35,):                                   # core door
        for q in range(3, 14):
            r_ = q * 0.5
            for s in (-1, 0, 1):
                x, z = round(r_ * math.cos(an) - s * math.sin(an)), round(r_ * math.sin(an) + s * math.cos(an))
                for h in (1, 2, 3):
                    if (x, h, z) in a.c and h < int(round(top.get((x, z), (9,))[0])):
                        a.put(x, h, z, "air")
    return a


def flowerdome(R=15, H=17):
    """Gardens by the Bay Flower Dome: a leaning glass shell carried by arched ribs outside it."""
    a = Asset("flowerdome", "Flower dome", "Gardens by the Bay cooled conservatory")
    rx, rz = R, R - 3

    def f(x, h, z, g=0.0):
        lean = 0.32 * h
        q = math.sqrt(((x + lean * 0.55 - 1) / (rx + g)) ** 2 + (z / (rz + g)) ** 2 + (h / (H + g)) ** 2)
        return (q - 1) * (rz + g)

    def key(x, h, z):
        return "marble" if h == 1 else "dglass"
    shell(a, f, -R - 7, R + 3, 1, H + 1, -R, R, key)
    for k in range(-3, 4):                               # ribs: arched frames one block outside the glass
        zz = round(k * rz / 3.6)
        for h in range(1, H + 2):
            for x in range(-R - 8, R + 4):
                v = f(x, h, zz, 1.0)
                if -1.0 < v <= 0 and a.get(x, h, zz) != "air":
                    a.put(x, h, zz, "rib")
    pts = [(-9, 4), (-3, -3), (3, 3), (9, -3)]
    for x, z, d in disc(R):
        if f(x, 0, z) < -0.9:
            u = (x + R) / (2 * R)
            lane = 4.2 * math.sin(u * 2 * math.pi)
            q = abs(z - lane) * 0.86
            a.put(x, 0, z, "glass" if q < 0.5 else ("marble" if q < 1.5 else ("water" if math.hypot(x - 6, (z - 4) * 1.2) < 3 and q > 2 else "grass")))
    rng = random.Random(3)
    for (tx, tz, kind) in ((-8, -5, "blossom"), (0, 6, "round"), (-1, -6, "round"), (8, -6, "blossom"), (-7, 6, "cloud")):
        if a.get(tx, 0, tz) != "grass":
            continue
        for (dx, h, dz), (k, _) in tree(kind, rng, 9).c.items():
            if a.get(tx + dx, h, tz + dz) == "air" and f(tx + dx, h, tz + dz) < -1.0:
                a.put(tx + dx, h, tz + dz, k)
    for x, z, d in disc(R):
        if a.get(x, 0, z) == "grass" and a.get(x, 1, z) == "air" and rng.random() < 0.42:
            a.put(x, 1, z, "flower" if rng.random() < 0.8 else "leaf")
    for ux in (-1, 1):
        x = ux * R
        while a.get(x, 2, 0) in (None, "air") and abs(x) > 3:
            x -= ux
        for d in range(-3, 4):
            for s in (-1, 0, 1):
                for h in (1, 2, 3):
                    if a.get(x + ux * d, h, s) not in (None, "air"):
                        a.put(x + ux * d, h, s, "air")
        for d in range(0, 5):
            for s in (-1, 0, 1):
                a.put(x + ux * (d - 3), 0, s, "marble" if s else "glass")
        a.doors.append((x, 0, ux, 0))
    return a


def seedpod(r=5, up=8, down=5):
    """Hanging glass pod: a teardrop with a planted floor, entered from a bridge. h = 0 is its floor."""
    a = Asset("seedpod", "Hanging seed pod", "suspended capsule greenhouses")
    for h in range(-down, up + 1):
        q = h / up if h >= 0 else -h / down
        rr = r * (math.sqrt(max(0, 1 - q ** 2)) if h < 0 else math.cos(q * math.pi / 2) ** 0.75)
        qn = (h + 1) / up if h >= 0 else -(h - 1) / down
        rn = 0 if qn >= 1 else r * (math.sqrt(1 - qn ** 2) if h < 0 else math.cos(qn * math.pi / 2) ** 0.75)
        for x, z, d in disc(max(rr, 0.4)):
            if d >= min(rr, rn) - 0.5:
                th = math.degrees(math.atan2(z, x))
                a.put(x, h, z, "rib" if (th % 45) < min(44, 58 / max(d, 0.7)) or h == 0 else "dglass")
            elif h == 0:
                a.put(x, h, z, "marble" if min(abs(x), abs(z)) <= 1 else "grass")
            elif h > 0:
                a.put(x, h, z, "air")
            else:
                a.put(x, h, z, "dirt" if h == -1 else "air")
    for (x, z) in ((2, 2), (-2, 2), (2, -2), (-2, -2), (3, 2), (-2, 3)):
        if a.get(x, 0, z) == "grass":
            a.put(x, 1, z, "leaf")
            if (x + z) % 2 == 0:
                a.put(x, 2, z, "leaf")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for s in (-1, 0, 1):
            for h in (1, 2, 3):
                p = (ux * r - uz * s, h, uz * r + ux * s)
                for back in (0, 1):
                    q = (p[0] - ux * back, h, p[2] - uz * back)
                    if q in a.c and a.c[q][0] not in ("air",):
                        a.c[q] = ("air", None)
        a.doors.append((ux * r, uz * r, ux, uz))
    return a


def fuller():
    """The Fuller sphere from version 4, unchanged (Montreal Biosphere). R 13, two ring decks."""
    a = Asset("fuller", "Fuller sphere", "Montreal Biosphere, Buckminster Fuller")
    R, cy = 13, 9

    def merid(x, h, z):
        for k in range(6):
            q = math.pi * k / 6
            if abs(x * math.sin(q) - z * math.cos(q)) < 0.5:
                return True
        return h % 5 == 0
    for h in range(1, cy + R + 2):
        for z in range(-R - 1, R + 2):
            for x in range(-R - 1, R + 2):
                v = math.sqrt(x * x + (h - cy) ** 2 + z * z) - R
                if -1 < v <= 0:
                    a.put(x, h, z, "rib" if merid(x, h, z) else "dglass")
    for z in range(-R, R + 1):
        for x in range(-R, R + 1):
            d2 = x * x + z * z
            if d2 + cy * cy < (R - 0.5) ** 2:
                a.put(x, 0, z, "dirt")
            for dh, rr in ((7, 9), (14, 7)):
                if (rr - 4) ** 2 < d2 < rr ** 2:
                    a.put(x, dh, z, "glass" if abs(math.sqrt(d2) - (rr - 2)) < 0.5 else "marble")
    for ux, uz in ((1, 0), (-1, 0), (0, 1), (0, -1)):    # new in version 5: four doorways and a stair to the decks
        cut_door(a, ux * 10, uz * 10, ux, uz, depth=2)
    for z in range(-R, R + 1):
        for x in range(-R, R + 1):
            if (x, 0, z) in a.c:
                d = math.hypot(x, z); m = min(abs(x), abs(z))
                a.put(x, 0, z, "glass" if m == 0 or abs(d - 6) < 0.5 else ("marble" if m == 1 or abs(d - 6) < 1.5 else "grass"))
    ladder_stair(a, 0, 0, 14, r=3)
    for u in (4, 5):                                     # gangways from the stair to the lower ring
        for w in (-1, 0, 1):
            for (x, z) in ((u, w), (-u, w), (w, u), (w, -u)):
                a.put(x, 7, z, "glass" if w == 0 else "marble")
    return a
