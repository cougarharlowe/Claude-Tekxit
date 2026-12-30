"""Stage 1: reserve arteries and stairs, then fit the library buildings into the real cavern."""
from base import *
import pickle, time


def xz(b, r, cx=CX, cz=CZ):
    a = math.radians(b); return cx + r * math.sin(a), cz - r * math.cos(a)


STAIRS = {1: [-25, 25, 75], 2: [-158, -90, -24, 24, 90, 158], 3: [-172, -97, -22, 22, 97, 172],
          4: [-172, -97, -58, -20, 20, 58, 97, 172]}


def flight(b, uy, ur, ly):
    """Straight 3-wide flight outward from the upper rim, marble side walls. -> cells, footprint, landing, rim, u, p"""
    x, z = xz(b, 1, 0, 0)
    ux, uz = ((1 if x > 0 else -1), 0) if abs(x) >= abs(z) else (0, (1 if z > 0 else -1))
    px, pz = -uz, ux
    # last cell of the upper disc on this line
    rx, rz = map(lambda v: int(round(v)), xz(b, ur))
    while math.hypot(rx - CX, rz - CZ) <= ur: rx += ux; rz += uz
    while math.hypot(rx - CX, rz - CZ) > ur: rx -= ux; rz -= uz
    face = {(1, 0): 4, (-1, 0): 3, (0, 1): 1, (0, -1): 2}[(ux, uz)]
    cells, foot, land = [], [], []
    # fill between the curved rim and the straight top step so all three lanes meet it
    for s in (-2, -1, 0, 1, 2):
        for k in range(-3, 1):
            x, z = rx + ux * k + px * s, rz + uz * k + pz * s
            cells.append((x, uy, z, "marble", 0, k))
    for k in range(1, uy - ly + 1):
        y = uy - k + 1 - 1 + 0
        y = uy - k + 0
        for s in (-2, -1, 0, 1, 2):
            x, z = rx + ux * k + px * s, rz + uz * k + pz * s
            foot.append((x, z))
            if y <= ly: continue
            if abs(s) == 2:
                for yy in range(ly + 1, y + 2): cells.append((x, yy, z, "marble", 0, k))
            else:
                for yy in range(ly + 1, y): cells.append((x, yy, z, "slate", 0, k))
                cells.append((x, y, z, "mstair", face, k))
    n = uy - ly
    for k in range(n, n + 4):
        for s in (-1, 0, 1): land.append((rx + ux * k + px * s, rz + uz * k + pz * s))
    return dict(cells=cells, foot=foot, land=land, rim=(rx, rz), u=(ux, uz), p=(px, pz), b=b)


class Mine:
    """One of our own assets in the same clothes as a library building."""
    def __init__(self, a, name, fl=0):
        self.asset = a; self.slug = "#" + name; self.name = a.title; self.mod = ""; self.n = 0
        (x0, h0, z0), (x1, h1, z1) = a.box(); h0 = min(h0, 0)
        fw = lambda k: "fl_purple" if k == "flower" else k
        a.c = {p: (fw(k), f) for p, (k, f) in a.c.items()}
        ks = sorted({k for k, _ in a.c.values() if k != "air"}); self.pal = [None] + ks
        ix = {k: i + 1 for i, k in enumerate(ks)}
        self.a = np.zeros((h1 - h0 + 1, z1 - z0 + 1, x1 - x0 + 1), np.uint8)
        for (x, h, z), (k, f) in a.c.items():
            if k != "air": self.a[h - h0, z - z0, x - x0] = ix[k]
        self.fl = -h0; self.o = (x0, h0, z0)

    turned = Lib.turned


import assets as A


def mine(n):
    import random
    mk = {"#fuller": A.fuller, "#spiral": lambda: A.nautilus(15), "#lotus": lambda: A.lotus(17, 20), "#flower": lambda: A.flowerdome(19, 21),
          "#cooling": lambda: A.coolingtower(14, 34, random.Random(4)), "#gas": lambda: A.gasometer(15, 24)}[n]
    return Mine(mk(), n[1:])


def line_mask(x0, x1, z0, z1):
    return (XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1)


def floor_mask(f):
    y, r = FL[f]
    m = (RR <= r) & (SH > 13.5)
    if f == 1:                                         # the whole circle; only his own blocks lying in it stay as they are
        return m & ~(other | te)[y - Y0]
    k = keep[y - Y0] & ~cob[y - Y0]
    m &= ~k
    # standing rock you can't walk through (kept columns), and water close by
    up = nd.binary_opening((solid_now | keep)[y - Y0 + 1] & (solid_now | keep)[y - Y0 + 3], iterations=2)
    up = nd.binary_dilation(up, iterations=2) & (solid_now | keep)[y - Y0 + 1]
    m &= ~(up & (nd.binary_dilation(keep, iterations=0)[y - Y0 + 1] | near_water[y - Y0 + 1]))
    m &= ~near_water[y - Y0]
    return m


cob = np.zeros_like(keep)                                  # cobble plugs lying in a floor plate: swapped 1:1, never opened
for f, (y, r) in FL.items():
    c = np.isin(W.name[W.ID[y, Z0:Z0 + N, X0:X0 + N]], ["minecraft:cobblestone", "minecraft:mossy_cobblestone"]) & (RR <= r)
    cob[y - Y0] = c
keep &= ~cob

MASK = {f: floor_mask(f) for f in FL}
claim = {f: np.zeros((N, N), bool) for f in FL}
flights = {lv: [] for lv in (1, 2, 3, 4)}
PLAZA = 24
for f in FL:
    claim[f] |= SH <= {1: 16, 2: 21, 3: 22}.get(f, PLAZA + 2)
    claim[f] |= line_mask(221, 227, 0, 999) & (RR <= min(FL[f][1], PAVED5 if f == 5 else 999))
    if f >= 4:
        claim[f] |= line_mask(0, 999, 256, 262) & (RR <= PAVED5)
    claim[f] |= ~MASK[f]
claim[5] |= RR > 187

plugs = np.isin(W.name[W.ID[S]].astype(str), ["minecraft:cobblestone", "minecraft:mossy_cobblestone"]) & other & ~cob      # his water plugs stay whole
block = hard | (real_water & (YY >= 22)) | near_water | (nd.binary_opening(plugs | near_water, iterations=1) & plugs) | (plugs & (RR > 100))
for f, (y, r) in FL.items():
    block[y - Y0] |= (RR <= r) & (SH > 13)                 # nobody pokes through a floor
import carry
CARRY = carry.carried(); CF = {f: np.zeros((N, N), bool) for f in FL}
for n_, t_, c_ in CARRY:                                    # version 4 biospheres keep their place
    for (x, y, z) in c_:
        if Y0 <= y < Y0 + NY:
            block[y - Y0, z - Z0 - 1:z - Z0 + 2, x - X0 - 1:x - X0 + 2] = True
            for f in (1, 2, 3):
                if FL[f][0] <= y <= FL[f][0] + 7: CF[f][z - Z0, x - X0] = True
for f in (1, 2, 3):
    CF[f] = nd.binary_fill_holes(CF[f]); claim[f] |= nd.binary_dilation(CF[f], iterations=5)
digcost = nat.astype(np.float32) + 6 * stray.astype(np.float32)
FY = {y: f for f, (y, r) in FL.items()}

# library jobs: number, base floor (or float level), goal x, z, quarter turns allowed, search radius
ALL = (0, 1, 2, 3)
JOBS = [
    (28, 1, 201, 270, (0, 2), 14), (9, 2, 184, 276, (0, 2), 20), 
    (19, 3, 172, 307, ALL, 26), (21, 3, 272, 300, (0, 1), 30), ("split-refinery", 3, 172, 214, ALL, 24), ("trident-works", 3, 274, 214, ALL, 24),
    # landmarks that close the axes: they may stand on the axis itself
    ("#fuller", 4, 333, 259, (0,), -10), ("#spiral", 4, 109, 259, ALL, -12), ("#lotus", 4, 224, 382, (0,), -10),
    ("#flower", 5, 224, 108, (1,), -14), ("#cooling", 5, 378, 259, (0,), -16), ("#gas", 5, 60, 259, (0,), -16), (11, 5, 224, 424, (0, 1), -24),
    (7, 4, 160, 206, (0, 2), 30), (26, 4, 284, 206, (0, 2), 30), (30, 4, 160, 322, (0, 2), 34), (10, 4, 284, 322, (0, 2), 34),
    # the open outer ring of floor 5: the tall and sunken ones first
    (29, 5, 100, 372, ALL, 60), (23, 5, 340, 372, (0, 1), 60), (12, 5, 104, 150, ALL, 60), (6, 5, 340, 150, ALL, 60), (8, 5, 352, 330, ALL, 60),
    (5, 5, 352, 200, (0, 1), 60), (22, 5, 158, 412, (0, 1), 60), (13, 5, 62, 200, ALL, 60),
    # floor 5, under floor 4
    (27, 5, 150, 214, (1, 3), 50), (16, 5, 286, 200, (0, 1), 50), (14, 5, 116, 306, ALL, 50),
    (2, 5, 312, 294, (0, 2), 50), (4, 5, 252, 345, (0, 2), 50), (25, 5, 158, 352, (0, 2), 50), (17, 5, 272, 136, (0, 2), 60),
    ("arc-foundry", 2, 206, 316, ALL, 40), ("seed-vault", 4, 206, 176, ALL, 40), (31, 5, 160, 345, (0, 1), 60), (25, 5, 170, 340, ALL, 60), (13, 5, 170, 340, ALL, 60),
    # floating, decks level with floor 3 (y 35)
    (15, 35, 224, 122, (0, 1), 34), (3, 35, 108, 336, (0, 1), 44), (32, 35, 72, 256, ALL, 60),
    (20, 35, 335, 340, ALL, 50), (24, 35, 224, 404, ALL, 60), (18, 35, 180, 392, ALL, 60), (1, 35, 330, 372, ALL, 80),
]


HOR = np.zeros((3, 3, 3), bool); HOR[1] = nd.generate_binary_structure(2, 1)


def fit_all(jobs, step=2):
    placed = []; onlyb = {f: np.zeros((N, N), bool) for f in FL}
    for (n, lvl, gx, gz, rots, rad) in jobs:
        b = mine(n) if isinstance(n, str) and n[0] == "#" else Lib(n); best = None
        floating = lvl > 9
        for q in rots:
            a = b.turned(q); s = solid_of(b, a); vol = columns(s); foot = s.any(0)
            foot = nd.binary_fill_holes(foot)
            H, Zs, Xs = s.shape
            y0 = (lvl if floating else FL[lvl][0]) - b.fl
            blk = block
            v = vol.copy()
            if not floating and b.fl >= 0:
                v[b.fl] = False                         # the floor course replaces the plate
                if b.fl > 0 and lvl != 5: continue
            cl = (np.zeros((N, N), bool) if floating else ~MASK[lvl] | (SH <= PLAZA + 2) | onlyb[lvl] if rad < 0 else claim[lvl])
            for r in range(0, abs(rad) + 1, step):
                if best and best[0] < r * r: break
                for t in range(max(1, int(2 * math.pi * r / step))):
                    th = t * step / max(r, 1)
                    x = int(round(gx + r * math.cos(th) - Xs / 2)); z = int(round(gz + r * math.sin(th) - Zs / 2))
                    c = try_fit(v, x, y0, z, blk, digcost, cl, foot)
                    if c is None: continue
                    sc = r * r + c * 0.6
                    if best is None or sc < best[0]: best = (sc, x, y0, z, q, c)
        if best is None:
            print("NO ROOM", n, b.name); continue
        sc, x, y0, z, q, c = best
        a = b.turned(q); s = solid_of(b, a); vol = columns(s); foot = nd.binary_fill_holes(s.any(0))
        H, Zs, Xs = s.shape
        i, j, l = y0 - Y0, z - Z0, x - X0
        fat = nd.binary_dilation(np.pad(vol, 3), HOR, iterations=3)
        ii, jj, ll = np.nonzero(fat); ii += i - 3; jj += j - 3; ll += l - 3
        g = (ii >= 0) & (jj >= 0) & (ll >= 0) & (ii < NY) & (jj < N) & (ll < N)
        block[ii[g], jj[g], ll[g]] = True
        if not floating:
            m = np.zeros((N, N), bool); m[j:j + Zs, l:l + Xs] = foot
            m = nd.binary_dilation(m, iterations=7 if lvl < 5 else 8); claim[lvl] |= m; onlyb[lvl] |= m
        placed.append(dict(n=n, slug=b.slug, name=b.name, mod=b.mod, level=lvl, x=x, y=y0, z=z, q=q, dig=c, size=[Xs, H, Zs], foot=foot, fl=b.fl))
        print(f"{b.name:15s} lvl {lvl} at {x},{y0},{z} turn {q} moved {math.hypot(x + Xs / 2 - gx, z + Zs / 2 - gz):.0f} dig {c:.0f}")
    return placed


def pick_flights():
    """Stairs go where the buildings leave room, in mirrored pairs where they can."""
    for lv in (1, 2, 3, 4):
        uy, ur = FL[lv]; ly = FL[lv + 1][0]
        want = {1: [25, -25, 72, 100], 2: [90, -90, 150, -150, 32, -32], 3: [97, -97, 160, -160, 22, -22, 60, -60],
                4: [97, -97, 160, -160, 20, -20, 60, -60, 130, -130]}[lv]
        gap = {1: 30, 2: 40, 3: 32, 4: 28}[lv]
        for b0 in want:
            for d in [0] + [q * s_ for q in range(2, 20, 2) for s_ in (1, -1)]:
                b = b0 + d
                if any(abs((b - g["b"] + 180) % 360 - 180) < gap * 0.7 for g in flights[lv]): continue
                fl = flight(b, uy, ur, ly)
                cells = [(x, z) for x, z in fl["foot"] + fl["land"]]
                if not all(MASK[lv + 1][z - Z0, x - X0] and not claimB[lv + 1][z - Z0, x - X0] for x, z in cells): continue
                rx, rz = fl["rim"]
                if not MASK[lv][rz - fl["u"][1] - Z0, rx - fl["u"][0] - X0] or claimB[lv][rz - Z0 - 3:rz - Z0 + 4, rx - X0 - 3:rx - X0 + 4].any(): continue
                if any(block3[y + h - Y0, z - Z0, x - X0] for (x, y, z, k, _, kk) in fl["cells"] if kk > 0 for h in (0, 1, 2, 3)): continue
                flights[lv].append(fl)
                for x, z in cells: claim[lv + 1][z - Z0 - 2:z - Z0 + 3, x - X0 - 2:x - X0 + 3] = True
                break
        print("flights", lv, [g["b"] for g in flights[lv]])


def claims_without_arteries():
    out = {}
    for f in FL:
        m = np.zeros((N, N), bool)
        for p in PLACED:
            if p["level"] == f:
                Zs, Xs = p["foot"].shape
                j, l = p["z"] - Z0, p["x"] - X0
                q = np.zeros((N, N), bool); q[j:j + Zs, l:l + Xs] = p["foot"]; m = m | nd.binary_dilation(q, iterations=3)
        out[f] = m
    return out


ALLOW = None


if __name__ == "__main__":
    t = time.time()
    PLACED = placed = fit_all(JOBS)
    claimB = claims_without_arteries()
    for f in (1, 2, 3): claimB[f] |= nd.binary_dilation(CF[f], iterations=3)
    block3 = block.copy()
    for f, (y, r) in FL.items(): block3[y - Y0] = False
    pick_flights()
    pickle.dump((placed, flights), open("placed.pkl", "wb"))
    print(len(placed), "placed", round(time.time() - t, 1), "s")
    from PIL import Image, ImageDraw
    sh = Image.new("RGB", (391 * 3, 391 * 2 + 0), (20, 20, 24))
    for k, lv in enumerate([1, 2, 3, 4, 5, 35]):
        im = np.zeros((N, N, 3), np.uint8)
        if lv < 9:
            im[MASK[lv]] = (70, 66, 72); im[claim[lv] & MASK[lv]] = (110, 60, 60)
        else:
            im[RR <= 99] = (60, 60, 64)
        I = Image.fromarray(im)
        for p in placed:
            if p["level"] == lv:
                b = mine(p["slug"]) if p["slug"][0] == "#" else Lib(p["n"] or p["slug"]); a = b.turned(p["q"])
                from lib import top
                tp = top(a, [q if q else ("minecraft:air", 0) for q in [(None if s is None else ((s.split("|")[1], int(s.split("|")[2])) if "|" in s else PAL[s][:2])) for s in b.pal]], 1)
                mk = Image.fromarray((solid_of(b, a).any(0) * 255).astype(np.uint8))
                I.paste(tp, (p["x"] - X0, p["z"] - Z0), mk)
        if lv in FL:
            d = ImageDraw.Draw(I)
            for L in flights.get(lv - 1, []):
                for (x, z) in L["foot"]: d.point((x - X0, z - Z0), (255, 220, 60))
            for L in flights.get(lv, []): d.ellipse((L["rim"][0] - X0 - 2, L["rim"][1] - Z0 - 2, L["rim"][0] - X0 + 2, L["rim"][1] - Z0 + 2), (60, 255, 120))
        sh.paste(I, ((k % 3) * 391, (k // 3) * 391))
    sh.resize((391 * 3 * 2 // 1, 391 * 4), 0).save("/home/user/cavern/ref/place.png")
