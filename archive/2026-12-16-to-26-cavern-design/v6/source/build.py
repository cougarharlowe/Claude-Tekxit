"""Version 5 of the cavern: strict squares in the middle, wandering paths and gardens toward the edge.

Reads placed.pkl (where the library buildings and landmarks stand) and doors.pkl, writes design.npz + design.json.
"""
import json, pickle, random, sys, time
import numpy as np
from scipy import ndimage as nd
from skimage.graph import route_through_array
import assets as A
import place as PL
from base import *

T0 = time.time()
placed, flights = pickle.load(open("placed.pkl", "rb"))
DOORS = pickle.load(open("doors.pkl", "rb"))
MASK = PL.MASK
D = Design(); put = D.put
rng = random.Random(1223)
GL = {1: "cyan", 2: "orange", 3: "yellow", 4: "lime", 5: "blue"}                # path centre per floor, as on the library's floors
FLW = {1: ("fl_blue", "fl_white"), 2: ("fl_red", "fl_yellow"), 3: ("fl_yellow", "fl_white"), 4: ("fern", "fl_white"), 5: ("fl_purple", "fl_blue")}
STRICT = {1: 99, 2: 46, 3: 62, 4: 74, 5: 92}
EDGE = {1: 37, 2: 68, 3: 99, 4: 130, 5: 185}
SQ = np.ones((3, 3), bool); CR = nd.generate_binary_structure(2, 1)
stats = {f: {} for f in FL}
NAMES = {1: "Floor 1", 2: "Floor 2", 3: "Floor 3", 4: "Floor 4", 5: "Floor 5"}


def edt(m): return nd.distance_transform_edt(~m) if m.any() else np.full(m.shape, 999.0)


def noise(seed, s):
    r = np.random.RandomState(seed); n = nd.gaussian_filter(r.randn(N, N), s, mode="wrap")
    return (n - n.min()) / (n.max() - n.min())


def xz(b, r, cx=CX, cz=CZ):
    a = math.radians(b); return cx + r * math.sin(a), cz - r * math.cos(a)


# ---------------------------------------------------------------- buildings first: they own their cells
def set_building(p):
    """Write one placed building, its new doorways and ladders. Returns footprint mask."""
    lvl = p["level"]
    own = p["slug"][0] == "#"
    b = PL.mine(p["slug"]) if own else Lib(p["n"] or p["slug"])
    a = b.turned(p["q"]); H, Zs, Xs = a.shape
    pl = D.plan(("landmark-" if own else "building-") + p["slug"].strip("#").replace("ow-", ""), p["name"], floor=lvl, kind="own" if own else "library", mod=p["mod"], at=[p["x"], p["y"], p["z"]], turn=p["q"], n=p["n"])
    keys = [None] + b.pal[1:] if own else b.pal
    fl = b.fl
    dr = None if own else DOORS[p["n"] or p["slug"]]
    cut, adds, lad = set(), {}, set()
    if dr:
        def tr(q):
            h, z, x = q; zs, xs = b.a.shape[1:]
            for _ in range(p["q"] % 4): z, x, zs, xs = x, zs - 1 - z, xs, zs
            return h, z, x
        cut = {tr(q) for q in dr["cuts"]}; adds = {tr(q): k for q, k in dr["adds"].items()}; lad = {tr(q) for q in dr["lad"]}
    vol = columns(np.array([k is not None for k in keys])[a])
    X, Y, Z = p["x"], p["y"], p["z"]
    for h, z, x in np.argwhere(vol | (a > 0)):
        k = keys[a[h, z, x]]; q = (h, z, x)
        if q in cut: k = None
        if q in adds: k = adds[q]
        if q in lad: k = "ladder"
        if k is None:
            i, j, l = Y + h - Y0, Z + z - Z0, X + x - X0
            if 0 <= i < NY and 0 <= j < N and 0 <= l < N and solid_now[i, j, l]: put(pl, X + x, Y + h, Z + z, "air")
        else: put(pl, X + x, Y + h, Z + z, k, 2 if k == "ladder" else 0)
    for q, k in list(adds.items()) + [(q, "ladder") for q in lad]:
        h, z, x = q
        if not (0 <= h < H and 0 <= z < Zs and 0 <= x < Xs and vol[h, z, x]): put(pl, X + x, Y + h, Z + z, k, 2 if k == "ladder" else 0)
    m = np.zeros((N, N), bool); m[Z - Z0:Z - Z0 + Zs, X - X0:X - X0 + Xs] = p["foot"]
    if not own and fl < 0 and lvl in FL: p["ontop"] = True
    return m


import arbor
ARB = arbor.build(D); INS = arbor.INS; ARBF = INS[53 - Y0:59 - Y0].any(0)
print('arboretum', {k: v for k, v in ARB.items() if not hasattr(v, 'shape')})
INSF = nd.binary_dilation(INS, iterations=1)
for n_, t_, c_ in PL.CARRY:
    pl = D.plan("kept-v4-" + n_, t_, kind="kept", floor=7)
    for (x, y, z), (k, fc) in c_.items():
        if y - Y0 < NY and (arbor.inner | arbor.SHELL)[y - Y0, z - Z0, x - X0]: continue
        if 254 <= x <= 256 and 244 <= z <= 252 and 62 <= y <= 65: continue
        if k != "air" or solid_now[y - Y0, z - Z0, x - X0]: put(pl, x, y, z, k, fc)
BF = {f: np.zeros((N, N), bool) for f in list(FL) + [35]}
ONTOP = {f: np.zeros((N, N), bool) for f in FL}
for p in placed:
    m = set_building(p); BF[p["level"]] |= m; p["mask"] = m
    if p.get("ontop"): ONTOP[p["level"]] |= m
for f in (1, 2, 3): BF[f] |= PL.CF[f]
print("buildings", int((D.V > 0).sum()), round(time.time() - T0, 1))

# ---------------------------------------------------------------- stairs between floors
LAND = {f: np.zeros((N, N), bool) for f in FL}; FOOT = {f: np.zeros((N, N), bool) for f in FL}; RIMOPEN = {f: [] for f in FL}
for lv, L in flights.items():
    pl = D.plan(f"stairs-{lv + 1}-to-{lv}", f"Stairs between floor {lv + 1} and floor {lv}", kind="stairs", floor=lv + 1)
    for g in L:
        for (x, y, z, k, fc, kk) in g["cells"]:
            put(pl, x, y, z, k, fc)
            if kk > 0:
                for h in (1, 2, 3):
                    i, j, l = y + h - Y0, z - Z0, x - X0
                    if k == "mstair" and solid_now[i, j, l]: put(pl, x, y + h, z, "air")
        for x, z in g["foot"]: FOOT[lv + 1][z - Z0, x - X0] = True
        for x, z in g["land"]: LAND[lv + 1][z - Z0, x - X0] = True
        RIMOPEN[lv].append(g["rim"])


EXTRA = {f: [] for f in FL}; EXTRA[1].append((255, 268))
for p in placed:                                             # where the walkways to the floating buildings leave floor 3
    if p["level"] != 35: continue
    zc, xc = np.array(nd.center_of_mass(p["mask"])) + [Z0, X0]; b0 = math.degrees(math.atan2(xc - CX, -(zc - CZ)))
    for d in [0] + [s_ * k for k in range(3, 60, 3) for s_ in (1, -1)]:
        x, z = xz(b0 + d, 97.5); j, l = int(z - Z0), int(x - X0)
        if not MASK[3][j - 1:j + 2, l - 1:l + 2].all() or BF[3][j - 4:j + 5, l - 4:l + 5].any(): continue
        if min(math.hypot(x - q[0], z - q[1]) for q in RIMOPEN[3]) < 7 or min([99] + [math.hypot(x - q[0], z - q[1]) for q in EXTRA[3]]) < 9: continue
        xo, zo = xz(b0 + d, 102); 
        if (solid_now | keep)[35 - Y0:39 - Y0, int(zo - Z0) - 1:int(zo - Z0) + 2, int(xo - X0) - 1:int(xo - X0) + 2].any(): continue
        EXTRA[3].append((x, z)); p["exit"] = (b0 + d); break


# ---------------------------------------------------------------- floors
def smooth_route(pts, ok, s=3.2):
    P = np.array(pts, float)
    if len(P) < 6: return pts
    Q = np.stack([nd.gaussian_filter1d(P[:, 0], s, mode="nearest"), nd.gaussian_filter1d(P[:, 1], s, mode="nearest")], 1)
    Q[0], Q[-1] = P[0], P[-1]
    out = []
    for a_, b_ in zip(Q[:-1], Q[1:]):
        n = max(1, int(np.ceil(np.abs(b_ - a_).max() * 1.5)))
        for t in range(n):
            c = tuple(np.round(a_ + (b_ - a_) * t / n).astype(int))
            if not out or out[-1] != c: out.append(c)
    out.append(tuple(int(v) for v in P[-1]))
    return out if all(ok[c] for c in out) else pts


def meander(pts, ok, rg, amp=4.0, wl=38):
    """Push a route from side to side in a slow wave, as far as the ground allows."""
    P = np.array(pts, float)
    if len(P) < 24: return pts
    d = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(P, axis=0).T))]); u = np.arange(0, d[-1], 1.0)
    Q = np.stack([np.interp(u, d, P[:, 0]), np.interp(u, d, P[:, 1])], 1); Q = nd.gaussian_filter1d(Q, 5, axis=0, mode="nearest")
    t = np.gradient(Q, axis=0); t /= np.maximum(np.hypot(t[:, 0], t[:, 1])[:, None], 1e-6); nrm = np.stack([-t[:, 1], t[:, 0]], 1)
    taper = np.clip(np.minimum(u, u[-1] - u) / 10, 0, 1); ph = rg.random() * 6.28; w2 = wl * rg.uniform(0.8, 1.25)
    for A_ in (amp, -amp, amp * 0.6, -amp * 0.6, amp * 0.35):
        R_ = Q + nrm * (A_ * taper * np.sin(u / w2 * 2 * math.pi + ph))[:, None]
        R_[0], R_[-1] = P[0], P[-1]
        c = np.round(R_).astype(int)
        if ((c >= 1) & (c < N - 1)).all() and ok[c[:, 0], c[:, 1]].all(): return [tuple(int(v) for v in q) for q in c]
    return pts


def draw(C, pts):
    for a_, b_ in zip(pts[:-1], pts[1:]):
        n = max(abs(b_[0] - a_[0]), abs(b_[1] - a_[1]), 1)
        for t in range(n + 1): C[round(a_[0] + (b_[0] - a_[0]) * t / n), round(a_[1] + (b_[1] - a_[1]) * t / n)] = True


def near(ok, x, z, R=14):
    j, l = int(round(z - Z0)), int(round(x - X0)); best = None
    j0, l0 = max(0, j - R), max(0, l - R)
    w = np.argwhere(ok[j0:j + R + 1, l0:l + R + 1])
    if len(w) == 0: return None
    k = w[np.argmin(np.hypot(w[:, 0] + j0 - j, w[:, 1] + l0 - l))]
    return int(k[0] + j0), int(k[1] + l0)


INFO = {}


ROCK = nd.binary_opening(nat, np.ones((1, 3, 3), bool)) | keep | near_water | (nat & real_water)


def ceiling(f):
    """How many blocks stand free above the plate, per column (1 = nothing fits)."""
    y = FL[f][0]; top = np.full((N, N), 60 if f == 1 else 0); h = np.zeros((N, N), int); alive = np.ones((N, N), bool)
    for k in range(1, 44):
        i = y + k - Y0
        if i >= NY: break
        alive &= ~(ROCK[i] | (D.V[i] > 0)); h[alive] = k
        if y + k in (53, 44, 35, 26): 
            u = {53: 1, 44: 2, 35: 3, 26: 4}[y + k]
            alive &= ~(MASK[u])
    return h


LUMP = np.zeros_like(nat); LUMP[54 - Y0:57 - Y0] = nat[54 - Y0:57 - Y0] & ~keep[54 - Y0:57 - Y0] & (RR <= 38.4)     # rock left standing on floor 1
OB1 = ((solid_now | keep) & ~LUMP)[54 - Y0:56 - Y0].any(0)


def floor(f):
    y, r = FL[f]; R = EDGE[f]; g = GL[f]
    M = MASK[f] & (RR <= R + 0.4)
    B = BF[f]; dB = edt(B); T = FOOT[f] | LAND[f]
    dT = edt(FOOT[f])
    n1, n2, n3 = noise(f * 7 + 1, 9), noise(f * 7 + 2, 6), noise(f * 7 + 3, 14)
    Min = nd.binary_erosion(M, iterations=2)
    walk_ok = Min & (dB >= 3) & (dT >= 3)
    if f == 1: walk_ok &= ~nd.binary_dilation(OB1, iterations=2)
    C = np.zeros((N, N), bool)                                       # glass centre lines
    st_ = np.zeros((N, N), bool)                                      # strict (rigid) part
    if f == 1:
        pc = D.plan("floor-1-0-dig", "Floor 1: rock left standing on the circle", kind="plots", floor=1)
        for i, j, l in np.argwhere(LUMP): put(pc, l + X0, i + Y0, j + Z0, "air")
    # 1 plaza ring round the shaft
    pr = {1: 16, 2: 18, 3: 18, 4: 19, 5: 19}[f]
    C |= (np.abs(SH - pr) < 0.55) & walk_ok
    # 2 axes
    spine = (XX == 224) & (SH > pr) & walk_ok; C |= spine
    if f >= 4 or f == 1: C |= (ZZ == 259) & (SH > pr) & walk_ok & (RR < PAVED5 + 8)
    # 3 the square grid near the centre
    rg = random.Random(f * 31)
    xs = [224 + 30 * k for k in range(-6, 7)]; zs = [259 + 30 * k for k in range(-6, 7)]
    S0 = STRICT[f]
    for i, x in enumerate(xs):
        for z in zs[:-1]:
            if math.hypot(x - SX, z + 15 - SZ) < S0:
                j, l = z - Z0, x - X0
                c = np.zeros((N, N), bool); c[max(0, j):j + 31, l] = True
                if (walk_ok & (dB >= 6) | C)[c].all() and (f == 1 or x == 224 or rg.random() < 0.8): C |= c
    for z in zs:
        for x in xs[:-1]:
            if math.hypot(x + 15 - SX, z - SZ) < S0:
                j, l = z - Z0, x - X0
                c = np.zeros((N, N), bool); c[j, max(0, l):l + 31] = True
                if (walk_ok & (dB >= 6) | C)[c].all() and (f == 1 or rg.random() < 0.8): C |= c
    rigid = C.copy()
    # 4 a ring path hugging every building
    ring = (dB >= 3) & (dB < 4) & Min & (dT >= 2)
    C |= ring
    # my own buildings: the tall ones go first, so the paths wind round them
    used = np.zeros((N, N), bool); mine_here = []; doors_ = []

    def place_assets(mk, want_n, blocked, dP_):
        order_ = list(range(len(mk))); cnt = 0; ceil = ceiling(f)
        for k in order_ * 3:
            if cnt >= want_n: break
            nm, fn = mk[k]; a0 = fn(rg); best = None
            bl = np.pad((blocked | used).astype(np.int32), ((1, 0), (1, 0))).cumsum(0).cumsum(1)
            for q in range(4):
                a = a0.turn(q); (x0, h0, z0), (x1, h1, z1) = a.box()
                low = np.pad((ceil < h1).astype(np.int32), ((1, 0), (1, 0))).cumsum(0).cumsum(1)
                w_, d_ = x1 - x0 + 3, z1 - z0 + 3
                box = lambda I: I[d_:, w_:] - I[:-d_, w_:] - I[d_:, :-w_] + I[:-d_, :-w_]
                okp = np.argwhere((box(bl) == 0) & (box(low) == 0))
                if len(okp) == 0: continue
                pj, pl_ = okp[:, 0] + 1 - z0, okp[:, 1] + 1 - x0               # where the asset's own (0, 0) lands
                X_, Z_ = pl_ + X0, pj + Z0
                off = np.hypot((X_ - 224 - 15 + 15) % 30 - 15, (Z_ - 259 - 15 + 15) % 30 - 15)      # stay centred on the grid squares
                far = np.min([np.hypot(X_ - m_["x"], Z_ - m_["z"]) for m_ in mine_here], 0) if mine_here else np.full(len(X_), 99.0)
                s_ = off * 2.0 - np.minimum(far, 90) * 0.5 + (0 if h1 > 9 else -0.1 * np.hypot(X_ - SX, Z_ - SZ)) + dP_[pj, pl_] * 0.4
                i_ = int(np.argmin(s_))
                if best is None or s_[i_] < best[0]: best = (s_[i_], q, int(X_[i_]), int(Z_[i_]))
            if best is None: continue
            _, q, X, Z = best; a = a0.turn(q); (x0, h0, z0), (x1, h1, z1) = a.box()
            j0, j1, l0, l1 = Z + z0 - Z0, Z + z1 - Z0 + 1, X + x0 - X0, X + x1 - X0 + 1
            cnt += 1
            pl = D.plan(f"floor-{f}-4-plot-buildings", f"{NAMES[f]}: buildings on the plots", kind="plots", floor=f)
            for (dx, h, dz), (k, fc) in a.c.items():
                k = rg.choice(FLW[f]) if k == "flower" else k
                if k == "air":
                    if solid_now[y + h - Y0, Z + dz - Z0, X + dx - X0]: put(pl, X + dx, y + h, Z + dz, "air")
                else: put(pl, X + dx, y + h, Z + dz, k, FC[fc])
            used[j0:j1, l0:l1] = True
            mine_here.append(dict(name=a.title, after=a.after, x=X, z=Z, y=y, size=[x1 - x0 + 1, h1, z1 - z0 + 1]))
            for (x_, z_, ux, uz) in a.doors: doors_.append((X + x_, Z + z_, round(ux), round(uz)))
    if TALL_N[f]:
        place_assets(TALL_ASSETS[f], TALL_N[f], B | ~M | nd.binary_dilation(C, iterations=3) | nd.binary_dilation(FOOT[f] | LAND[f], iterations=4) | (dB < 7) | (RR > R - 6), edt(rigid))
        dB = np.minimum(dB, edt(used) + 1.0); walk_ok &= dB >= 3
    # 5 wandering loops
    W_ = np.zeros((N, N), bool)
    cost = 1 + 9 * n1 ** 2 + 5 * np.abs(n3 - 0.5) + 14 * np.exp(-np.maximum(dB - 4, 0) / 2.5) + 6 * np.exp(-edt(rigid) / 3)
    cost = np.where(walk_ok & (dB >= 5), cost, np.where(walk_ok, cost + 40, 5000))
    loops = {1: [], 2: [(56, 14, 7)], 3: [(86, 18, 8), (56, 9, 6)], 4: [(116, 22, 9), (84, 12, 9)], 5: [(172, 30, 9), (140, 20, 12), (100, 13, 11)]}[f]
    wps = []
    for (lr, n, amp) in loops:
        ph = rg.random() * 360; P_ = []
        for k in range(n):
            b = ph + 360 * k / n + rg.uniform(-5, 5); rr = min(R - 5, lr + rg.uniform(-amp, amp))
            q = near(walk_ok & (dB >= 5), *xz(b, rr))
            if q: P_.append(q)
        for a_, b_ in zip(P_, P_[1:] + P_[:1]):
            if math.hypot(a_[0] - b_[0], a_[1] - b_[1]) > 75: continue
            pts, w = route_through_array(cost, a_, b_, fully_connected=True, geometric=True)
            if w > 5000: continue
            pts = meander(smooth_route(pts, walk_ok), walk_ok & (dB >= 4), rg, {2: 2.5, 3: 3.2, 4: 4.2, 5: 5.0}[f]); draw(W_, pts)
            for q in pts[::3]: cost[q] *= 0.4                       # later loops like to join earlier ones
        wps += P_
    C |= W_
    # 6 join every stair landing, stair top and stray piece to the network
    def near_net(q):
        lab, n = nd.label(C, SQ); sz = np.bincount(lab.ravel()); sz[0] = 0; main = lab == sz.argmax()
        return main
    want = []
    for gt in flights.get(f - 1, []):
        lx, lz = np.mean(gt["land"], 0); want.append(near(walk_ok, lx + gt["u"][0] * 1.0, lz + gt["u"][1] * 1.0, 6))
    for gt in flights.get(f, []):
        want.append(near(walk_ok, gt["rim"][0] - gt["u"][0] * 4, gt["rim"][1] - gt["u"][1] * 4, 6))
    for (px, pz, ux, uz) in doors_:
        if abs(ux) + abs(uz) == 1: want.append(near(walk_ok, px + ux * 4, pz + uz * 4, 5))
    for q in EXTRA[f]: want.append(near(walk_ok, *q, 8))
    c2 = np.where(walk_ok, 1 + 5 * n1 ** 2 + 6 * np.exp(-np.maximum(dB - 4, 0) / 2), 5000)
    for q in want:
        if q is None: continue
        main = near_net(q); d, ind = nd.distance_transform_edt(~main, return_indices=True)
        cc = np.where(main, 0.3, c2); tgt = (int(ind[0][q]), int(ind[1][q]))
        pts, w = route_through_array(cc, q, tgt, fully_connected=True, geometric=True)
        if w < 5000: draw(W_, smooth_route(pts, walk_ok, 2)); C |= W_
    for _ in range(40):
        lab, n = nd.label(C, SQ); sz = np.bincount(lab.ravel()); sz[0] = 0
        if n < 2: break
        main = lab == sz.argmax(); c = [k for k in np.argsort(-sz) if sz[k] and k != sz.argmax()]
        d, ind = nd.distance_transform_edt(~main, return_indices=True)
        w = np.argwhere(lab == c[0]); q = w[np.argmin(d[w[:, 0], w[:, 1]])]
        cc = np.where(main, 0.3, c2)
        pts, cst = route_through_array(cc, tuple(q), (int(ind[0][tuple(q)]), int(ind[1][tuple(q)])), fully_connected=True, geometric=True)
        if cst < 5000: draw(W_, pts); C |= W_ | (lab == 0) & False
        else: C &= lab != c[0]
    C |= W_; C &= M & ~B & ~FOOT[f]
    prot = np.zeros((N, N), bool)
    for q in want:
        if q: prot[max(0, q[0] - 2):q[0] + 3, max(0, q[1] - 2):q[1] + 3] = True
    prot |= (XX == 224) | ring
    for _ in range(45):
        nb = nd.convolve(C.astype(np.uint8), np.ones((3, 3), np.uint8), mode="constant") - 1
        end = C & (nb <= 1) & ~prot
        if not end.any(): break
        C &= ~end
    W_ &= C
    sides = nd.binary_dilation(C, SQ) & M & ~B & ~C & ~FOOT[f]
    path = C | sides
    dB = edt(B); apron = (dB > 0) & (dB < 3) & M & ~path & ~FOOT[f] & ~used
    dW = edt(W_)
    free = M & ~B & ~path & ~apron & ~FOOT[f] & ~LAND[f] & ~used
    # 7 low buildings of my own on the squares that are left
    place_assets(PLOT_ASSETS[f], PLOT_N[f], B | ~M | path | FOOT[f] | LAND[f] | (dB < 3), edt(path))
    for (px, pz, ux, uz) in doors_:                                  # a short marble walk from each door to the nearest path
        if abs(ux) + abs(uz) != 1: continue
        cells = []
        for k in range(0, 14):
            j, l = pz + uz * k - Z0, px + ux * k - X0
            if not (0 <= j < N and 0 <= l < N): break
            if path[j, l]:
                for (jj, ll) in cells:
                    for s in (-1, 0, 1):
                        a_, b_ = jj + (s if ux else 0), ll + (s if uz else 0)
                        if free[a_, b_] and not used[a_, b_]:
                            (C if s == 0 else sides)[a_, b_] = True
                break
            if used[j, l] or free[j, l]: cells.append((j, l))
            else: break
    path = C | sides; dU = edt(used)
    free = M & ~B & ~path & ~apron & ~FOOT[f] & ~LAND[f] & ~used
    # 8 gardens: belts of changing width along the wandering paths, and whole garden rooms
    outer = np.clip((SH - S0 * 0.7) / 40, 0, 1) if f > 1 else (RR > 27).astype(float)
    gw = 1.5 + 13 * np.clip((n2 - 0.38) * 2.2, 0, 1) * (0.35 + 0.65 * outer)
    garden = free & (dW < gw) & (n2 > 0.40) & (outer > 0.02)
    if f == 1: garden = free & (RR > 34) & ~nd.binary_dilation(INS[54 - Y0], iterations=2) & ~OB1
    lab, n = nd.label(free)
    for k, sl in enumerate(nd.find_objects(lab), 1):
        m = lab[sl] == k; ar = int(m.sum()); th = nd.distance_transform_edt(np.pad(m, 1)).max()
        zc, xc = np.array(nd.center_of_mass(m)) + [sl[0].start + Z0, sl[1].start + X0]
        out_ = math.hypot(xc - SX, zc - SZ) > S0 * 0.8
        if th < 4.2 or (ar < 420 and out_ and rg.random() < 0.65) or (420 <= ar < 1500 and out_ and rg.random() < 0.22):
            garden[sl] |= m
    if f == 5: garden |= free & (RR > PAVED5 + 6 * (n1 - 0.5)) & (n3 > 0.36)
    garden = nd.binary_opening(garden, CR) & free
    small, n = nd.label(garden); sz = np.bincount(small.ravel()); garden &= sz[small] > 14
    plot = free & ~garden
    kerb = plot & nd.binary_dilation(garden, SQ)
    # 9 write the plate
    p1 = D.plan(f"floor-{f}-1-plots", f"{NAMES[f]}: machine plots", kind="plots", floor=f)
    p2 = D.plan(f"floor-{f}-2-paths", f"{NAMES[f]}: paths", kind="paths", floor=f)
    p3 = D.plan(f"floor-{f}-3-gardens", f"{NAMES[f]}: gardens", kind="gardens", floor=f)
    L_ = {}
    gx, gz = (XX - 224), (ZZ - 259)
    cellx, cellz = np.floor_divide(gx, 30), np.floor_divide(gz, 30)
    lx, lz = np.mod(gx, 30), np.mod(gz, 30)
    lamp = np.mod(gx * 6 + gz * 7, 85) == 0                          # knight-like lattice: every spot within 6 of a lamp
    lx7 = np.mod(gx * 13 + gz, 85) == 0
    dpl = nd.distance_transform_edt(plot)
    kinds = {}
    for j, l in np.argwhere(plot):
        x, z = l + X0, j + Z0
        if kerb[j, l]: k = "marble"
        else:
            c = (int(cellx[j, l]), int(cellz[j, l]))
            if c not in kinds:
                h_ = random.Random(c[0] * 977 + c[1] * 31 + f * 5).random()
                kinds[c] = "big" if h_ < 0.42 else "quad" if h_ < 0.62 else "nine" if h_ < 0.70 else "diag" if h_ < 0.82 else "pod" if h_ < 0.92 else "frame"
            t = "uniform" if f == 1 else kinds[c]; u, v = int(lx[j, l]), int(lz[j, l]); k = "basalt"
            if t == "uniform": k = "marble" if (u % 10 == 0 or v % 10 == 0) else "basalt"
            elif u == 0 or v == 0:                                      # the 30-grid stays readable everywhere
                nb = kinds.get((c[0] - (u == 0), c[1] - (v == 0)))
                k = "basalt" if (t == "big" and nb == "big" and (u == 0) != (v == 0)) else "marble"
            elif t == "quad" and (u == 15 or v == 15): k = "marble"
            elif t == "nine" and (u in (10, 20) or v in (10, 20)): k = "slate"
            elif t == "diag" and (u == v or u + v == 30): k = "marble"
            elif t == "diag" and abs(u - 15) + abs(v - 15) == 9: k = g
            elif t == "pod":
                q = max(abs(u - 15), abs(v - 15), (abs(u - 15) + abs(v - 15)) * 0.72)
                k = "marble" if 9.5 <= q < 10.5 else g if 4.5 <= q < 5.5 else "slate" if q >= 10.5 else "basalt"
            elif t == "frame" and (min(u, 30 - u, v, 30 - v) == 4): k = "slate"
        if lx7[j, l] and dpl[j, l] > 1: k = "light"
        put(p1, x, y, z, k)
    dS = edt(rigid)
    for j, l in np.argwhere(path):
        x, z = l + X0, j + Z0
        k = g if C[j, l] else "marble"
        if f != 1 and C[j, l] and rigid[j, l] and not ring[j, l] and XX[j, l] == 224: k = "shale"
        if C[j, l] and ((x + z) % 9 == 0 if not ring[j, l] else (x * 3 + z * 5) % 17 == 0): k = "light"
        put(p2, x, y, z, k)
    for j, l in np.argwhere(apron): put(p2, l + X0, y, j + Z0, "slate" if (l + j) % 7 else "light")
    for j, l in np.argwhere(LAND[f] & M & ~path): put(p2, l + X0, y, j + Z0, "marble")
    for j, l in np.argwhere((FOOT[f] | ONTOP[f] | used) & M): put(p1, l + X0, y, j + Z0, "basalt")   # plate under stairs and buildings that stand on it
    # 10 plant the gardens
    dG = nd.distance_transform_edt(garden); ceil = ceiling(f)
    pond = np.zeros((N, N), bool); garden_u = garden.copy(); special = []
    def disc_free(j, l, rr):
        return dG[j, l] > rr
    spots = np.argwhere(dG > 4.5); order = rg.sample(range(len(spots)), len(spots)) if len(spots) else []
    taken = np.zeros((N, N), bool); npond = {1: 0, 2: 2, 3: 4, 4: 7, 5: 12}[f]
    pieces = {1: [], 2: ["teahouse"], 3: ["teahouse", "amphitheatre"], 4: ["amphitheatre", "teahouse", "amphitheatre"], 5: ["amphitheatre", "teahouse", "climatron", "amphitheatre", "teahouse", "climatron"]}[f]
    need = {"teahouse": 7.2, "amphitheatre": 9.8, "climatron": 11.8}
    dT2 = np.full((N, N), 99.0)
    for nm in pieces:
        for o in order:
            j, l = spots[o]
            if dG[j, l] < need[nm] or dT2[j, l] < need[nm] + 6: continue
            a = {"teahouse": A.teahouse, "amphitheatre": A.amphitheatre, "climatron": lambda: A.climatron(10)}[nm]()
            (x0, h0, z0), (x1, h1, z1) = a.box()
            if ceil[j + z0:j + z1 + 1, l + x0:l + x1 + 1].min() < h1: continue
            d, ind = nd.distance_transform_edt(~path[max(0, j - 30):j + 31, max(0, l - 30):l + 31], return_indices=True)
            jj, ll = ind[0][min(30, j), min(30, l)] - min(30, j), ind[1][min(30, j), min(30, l)] - min(30, l)
            q = 0 if abs(jj) >= abs(ll) and jj > 0 else 2 if abs(jj) >= abs(ll) else 3 if ll > 0 else 1
            a = a.turn(q)
            for (dx, h, dz), (k, fc) in a.c.items():
                k = rg.choice(FLW[f]) if k == "flower" else k
                if k != "air": put(p3, l + X0 + dx, y + h, j + Z0 + dz, k, FC[fc])
                if h == 0 or h == 1: taken[j + dz, l + dx] = True
            for (x_, z_, ux, uz) in a.doors[:1]:                     # stepping path to the door
                w, cst = route_through_array(np.where(garden & ~taken | path, 1 + 3 * n1, 900.0), (j + z_ + round(uz), l + x_ + round(ux)), (j + jj, l + ll), fully_connected=True, geometric=True)
                for (a_, b_) in w: put(p3, b_ + X0, y, a_ + Z0, "pale", over=False); taken[a_, b_] = True
            special.append((nm, l + X0, j + Z0)); dT2 = np.minimum(dT2, np.hypot(np.arange(N)[:, None] - j, np.arange(N)[None] - l)); break
    for o in order:
        if npond == 0: break
        j, l = spots[o]; rr = min(dG[j, l] - 2.2, 7)
        if rr < 2.6 or dT2[j, l] < rr + 11 or taken[j, l]: continue
        yy_, xx_ = np.mgrid[0:N, 0:N]; q = np.hypot((yy_ - j) * (1 + 0.35 * n1), (xx_ - l) * (1.35 - 0.5 * n3)) + 2.2 * (n2 - 0.5)
        m = (q < rr) & (dG > 2) & ~taken
        if f != 5 and (D.V[y - 1 - Y0][m] > 0).any(): continue
        if m.sum() < 18: continue
        pond |= m; npond -= 1; special.append(("pond", l + X0, j + Z0)); dT2 = np.minimum(dT2, np.hypot(np.arange(N)[:, None] - j, np.arange(N)[None] - l))
    for j, l in np.argwhere(pond):
        put(p3, l + X0, y, j + Z0, "water"); put(p3, l + X0, y - 1, j + Z0, "shale" if (l + j) % 5 else "light")
    bank = garden & ~pond & nd.binary_dilation(pond, SQ)
    gates = []                                                       # moon gates where a path runs straight through a garden
    if f >= 3:
        gc = np.argwhere(W_ & (nd.uniform_filter(garden.astype(float), 13) > 0.35))
        for o in rg.sample(range(len(gc)), len(gc)):
            j, l = gc[o]
            if len(gates) >= {3: 2, 4: 3, 5: 5}[f]: break
            if any(math.hypot(j - a_, l - b_) < 55 for a_, b_ in gates) or dB[j, l] < 12 or not (8 < j < N - 9 and 8 < l < N - 9): continue
            q = 0 if C[j - 2:j + 3, l].all() else 1 if C[j, l - 2:l + 3].all() else None
            if q is None: continue
            sl = (slice(j, j + 1), slice(l - 7, l + 8)) if q == 0 else (slice(j - 7, j + 8), slice(l, l + 1))
            if ceil[sl].min() < 8 or taken[sl].any() or pond[sl].any() or used[sl].any() or not (M[sl]).all() or FOOT[f][sl].any(): continue
            gates.append((j, l))
            for (dx, h, dz), (k, _) in A.moongate().turn(q).c.items():
                if k != "air": put(p3, l + X0 + dx, y + h, j + Z0 + dz, k)
            taken[max(0, j - 7 * (q == 1)):j + 7 * (q == 1) + 1, max(0, l - 7 * (q == 0)):l + 7 * (q == 0) + 1] = True; special.append(("moon gate", l + X0, j + Z0))
    trees = np.zeros((N, N), bool); tl = []
    kinds_t = {1: ["bush", "round"], 2: ["blossom", "round", "bush"], 3: ["round", "cloud", "blossom"], 4: ["cloud", "round", "broad", "cloud"], 5: ["broad", "round", "blossom", "cloud", "broad"]}[f]
    for o in rg.sample(range(int((dG > 1.4).sum())), int((dG > 1.4).sum())):
        pass
    tsp = np.argwhere(dG > 2.2)
    for o in (rg.sample(range(len(tsp)), len(tsp)) if len(tsp) else []):
        j, l = tsp[o]
        if pond[j, l] or taken[j, l] or bank[j, l] or ceil[j, l] < 6: continue
        kd = rg.choice(kinds_t); sp = {"broad": 10, "round": 7, "cloud": 8, "blossom": 7.5, "bush": 5}[kd]
        if any((j - a_) ** 2 + (l - b_) ** 2 < ((sp + s_) / 2 + 3 * n3[j, l]) ** 2 for a_, b_, s_ in tl): continue
        t = A.tree(kd, rg, int(ceil[j, l])); okk = True
        cells = [(dx, h, dz, k) for (dx, h, dz), (k, _) in t.c.items()]
        for dx, h, dz, k in cells:
            a_, b_ = j + dz, l + dx
            if not (0 <= a_ < N and 0 <= b_ < N) or y + h - Y0 >= NY or D.V[y + h - Y0, a_, b_] or solid_now[y + h - Y0, a_, b_] or keep[y + h - Y0, a_, b_]: okk = okk and k != "log"
        if not okk: continue
        tl.append((j, l, sp))
        for dx, h, dz, k in cells:
            a_, b_ = j + dz, l + dx
            if h <= 3 and k != "log" and path[a_, b_]: continue           # keep head room over the paths
            if not solid_now[y + h - Y0, a_, b_]: put(p3, b_ + X0, y + h, a_ + Z0, k)
    fa, fb = FLW[f]
    for j, l in np.argwhere(garden & ~pond):
        x, z = l + X0, j + Z0
        if lx7[j, l] and not taken[j, l]: put(p3, x, y, z, "warm"); continue
        put(p3, x, y, z, "slate" if bank[j, l] and (x * 7 + z * 3) % 4 == 0 else "grass")
        if taken[j, l] or D.V[y + 1 - Y0, j, l] or D.V[y - Y0, j, l] != D.ix["grass"] or solid_now[y + 1 - Y0, j, l]: continue
        q = n2[j, l] * 0.6 + rg.random() * 0.6; w_ = math.sin(x * 0.42 + 2.5 * math.sin(z * 0.23)) # drifts of flowers
        if w_ > 0.62 and q > 0.5: put(p3, x, y + 1, z, fa)
        elif w_ < -0.86 and q > 0.5: put(p3, x, y + 1, z, fb)
        elif rg.random() < 0.05: put(p3, x, y + 1, z, "fern")
        elif dG[j, l] < 1.5 and rg.random() < 0.06: put(p3, x, y + 1, z, "leaf")
    # 11 rim: a low marble wall with openings at the stairs, balconies, and the wall round the shaft
    p5 = D.plan(f"floor-{f}-5-rim", f"{NAMES[f]}: rim walls and balconies", kind="rim", floor=f)
    if f < 5:
        rim = M & (RR > r - 1.6) & ~nd.binary_erosion(M | (RR > r), CR) | (M & (RR > r - 1.0))
        opens = RIMOPEN[f] + EXTRA[f]
        bal = []; pods = []
        for k in range({1: 2, 2: 4, 3: 7, 4: 10}[f]):
            for _ in range(30):
                b = rg.uniform(0, 360); x, z = xz(b, r)
                if min([99] + [math.hypot(x - q[0], z - q[1]) for q in opens]) < 13 or min([99] + [math.hypot(x - q[0], z - q[1]) for q in bal]) < 26: continue
                j, l = int(z - Z0), int(x - X0)
                if not M[max(0, j - 3):j + 4, max(0, l - 3):l + 4].any() or B[max(0, j - 7):j + 8, max(0, l - 7):l + 8].any(): continue
                ok_ = True; cs = []
                for dx, dz, d in A.disc(6):
                    a_, b_ = j + dz, l + dx
                    if not (0 <= a_ < N and 0 <= b_ < N): ok_ = False; break
                    if RR[a_, b_] > r:
                        if solid_now[y - Y0:y + 4 - Y0, a_, b_].any() or D.V[y - Y0:y + 4 - Y0, a_, b_].any() or keep[y - Y0, a_, b_]: ok_ = False; break
                        cs.append((a_, b_, d))
                if ok_: bal.append((x, z)); break
            else: continue
            podline = []                                             # some balconies carry a hanging glass pod at the end of a short bridge
            if f >= 3 and len(pods) < 3 and k % 2 == 0:
                ux, uz = (x - CX) / r, (z - CZ) / r; cxp, czp = round(x + ux * 14), round(z + uz * 14); jj, ll = czp - Z0, cxp - X0
                box_ = (slice(y - 6 - Y0, y + 10 - Y0), slice(jj - 6, jj + 7), slice(ll - 6, ll + 7))
                if 7 < jj < N - 8 and 7 < ll < N - 8 and not (solid_now | keep | (D.V > 0))[box_].any():
                    podline = [(x + ux * t * 0.5, z + uz * t * 0.5) for t in range(8, 26)]; pods.append((cxp, czp)); pod = A.seedpod()
                    for (dx, h, dz), (kk_, fc) in pod.c.items():
                        if kk_ in ("air", None) or (1 <= h <= 3 and any(math.hypot(cxp + dx - q[0], czp + dz - q[1]) < 1.9 for q in podline)): continue
                        put(p5, cxp + dx, y + h, czp + dz, kk_)
                    for qx, qz in podline:
                        for s in range(-4, 5):
                            wx, wz = round(qx - uz * s * 0.5), round(qz + ux * s * 0.5)
                            if D.V[y - Y0, wz - Z0, wx - X0] == 0 and not solid_now[y - Y0:y + 3 - Y0, wz - Z0, wx - X0].any():
                                put(p5, wx, y, wz, g if abs(s) < 1 else "marble")
                                if abs(s) == 4 and math.hypot(wx - cxp, wz - czp) > 6 and math.hypot(wx - x, wz - z) > 6: put(p5, wx, y + 1, wz, "marble")
            for a_, b_, d in cs:
                put(p5, b_ + X0, y, a_ + Z0, "shale" if d < 3 else g if d < 4 else "marble")
                if d > 5.4 and not any(math.hypot(b_ + X0 - q[0], a_ + Z0 - q[1]) < 2.6 for q in podline): put(p5, b_ + X0, y + 1, a_ + Z0, "marble")
        for j, l in np.argwhere(rim):
            x, z = l + X0, j + Z0
            if f == 1 and INS[54 - Y0, j, l]: continue              # floor 1 runs on into the arboretum
            if min([99] + [max(abs(x - q[0]), abs(z - q[1])) for q in opens]) < 2 or min([99] + [math.hypot(x - q[0], z - q[1]) for q in bal]) < 5.5: continue
            put(p5, x, y + 1, z, "marble")
            if (round(math.degrees(math.atan2(x - CX, z - CZ)) * r / 57.3) % 11) == 0: put(p5, x, y + 2, z, "light")
    if f < 5:
        hole = M & (SH < 15) & ~nd.binary_erosion(M | (SH > 16), CR)
        for j, l in np.argwhere(hole):
            x, z = l + X0, j + Z0
            if abs(x - 224) <= 1: continue
            put(p5, x, y + 1, z, "marble")
    rest = M & (D.V[y - Y0] == 0) & (~B | solid_now[y - Y0] if f == 5 else True)
    if f == 5: rest &= (nd.binary_dilation(D.V[y - Y0 - 1] == 0, iterations=1))
    for j, l in np.argwhere(rest): put(p1, l + X0, y, j + Z0, "basalt")
    s = stats[f]
    s.update(plots=int(plot.sum()), paths=int((C | sides).sum()), garden=int(garden.sum()), pond=int(pond.sum()), buildings=int((B & M).sum()), trees=len(tl), special=special, mine=mine_here, total=int(M.sum()), balconies=len(bal) if f < 5 else 0, pods=len(pods) if f < 5 else 0, gates=len(gates))
    lab, n = nd.label(plot & (D.V[y - Y0] != D.ix["marble"])); sz = np.bincount(lab.ravel())[1:]; sz = sz[sz >= 30]
    s["n_plots"] = int(len(sz)); s["plot_sizes"] = [int(v) for v in np.percentile(sz, [10, 50, 90, 100])] if len(sz) else []
    INFO[f] = dict(C=C, sides=sides, W=W_, garden=garden, plot=plot, path=path, M=M, wps=wps)
    print(f, {k: v for k, v in s.items() if k not in ("mine", "special")}, [m["name"] for m in mine_here], [q[0] for q in special], round(time.time() - T0, 1), flush=True)


def sky():
    """Walkways at y 35 from floor 3's edge out to every floating building, and between neighbours."""
    y = 35; g = GL[3]; rg = random.Random(77); n1 = noise(501, 9)
    F_ = [p for p in placed if p["level"] == 35]
    allm = np.zeros((N, N), bool)
    for p in F_: allm |= p["mask"]
    busy = (solid_now | keep | near_water | (D.V > 0))[y - Y0:y + 5 - Y0].any(0)
    plate3 = MASK[3] | (RR <= 99.5)
    ok = ~busy & ~allm & ~plate3 & (RR < 189)
    okw = nd.binary_erosion(ok | allm | plate3, iterations=2) & ok
    C = np.zeros((N, N), bool); docks = {}
    pl = D.plan("floating-walkways", "Sky walk: docks and walkways at floor 3 height", kind="walkways", floor=3)
    for p in F_:
        d = edt(p["mask"]); C |= (d >= 2) & (d < 3) & ok
        p["dm"] = d
    dA = edt(allm); cost = np.where(okw & (dA > 3), 1 + 7 * n1 ** 2, np.where(ok, 14.0, 6000.0))
    rimopen = []
    def go(a_, b_):
        pts, w = route_through_array(cost, a_, b_, fully_connected=True, geometric=True)
        if w >= 6000 * 3: return False
        pts = meander(pts, okw | ~ok & plate3, rg, 5.0, 46); draw(C, pts); return True
    for p in F_:
        w = np.argwhere((p["dm"] >= 2) & (p["dm"] < 3) & ok)
        if len(w) == 0: print("no dock", p["name"]); continue
        p["dock"] = w
        if "exit" not in p: print("no exit", p["name"]); continue
        ex, ez = xz(p["exit"], 100.8); a_ = near(ok, ex, ez, 5)
        if a_ is None: print("no rim", p["name"]); continue
        i_ = np.argmin(np.hypot(w[:, 0] - a_[0], w[:, 1] - a_[1])); r_ = go(a_, tuple(w[i_]))
        p["linked"] = bool(r_); rimopen.append(a_)
        if not r_: print("no way to", p["name"])
    Q = sorted([p for p in F_ if "dock" in p], key=lambda p: math.atan2(p["x"] + p["size"][0] / 2 - CX, p["z"] + p["size"][2] / 2 - CZ))
    for p, q in zip(Q, Q[1:] + Q[:1]):                              # neighbours, if they are near enough
        d = np.hypot(p["dock"][:, None, 0] - q["dock"][None, ::3, 0], p["dock"][:, None, 1] - q["dock"][None, ::3, 1])
        i_, j_ = np.unravel_index(d.argmin(), d.shape)
        if d.min() < 75: go(tuple(p["dock"][i_]), tuple(q["dock"][::3][j_]))
    C &= ok; sides = nd.binary_dilation(C, SQ) & ok & ~C; path = C | sides
    rail = nd.binary_dilation(path, SQ) & ok & ~path
    dR = min_d(rimopen)
    for j, l in np.argwhere(path | rail):
        x, z = l + X0, j + Z0
        put(pl, x, y, z, ("light" if (x + z) % 9 == 0 else g) if C[j, l] else "marble")
        if rail[j, l] and dR[j, l] > 2.5 and not nd_any(plate3, j, l): put(pl, x, y + 1, z, "marble")
    for (a_, b_) in rimopen:                                         # let the walkway through the rim wall
        for dj in range(-3, 4):
            for dl in range(-3, 4):
                j, l = a_ + dj, b_ + dl
                if D.V[y + 1 - Y0, j, l] and D.plans[D.P[y + 1 - Y0, j, l]] in ("floor-3-5-rim", "floating-walkways") and math.hypot(dj, dl) < 2.6: D.V[y + 1 - Y0, j, l] = 0; D.V[y + 2 - Y0, j, l] = 0
    stats["sky"] = dict(cells=int((path | rail).sum()), linked=sum(p.get("linked", False) for p in F_), of=len(F_))
    INFO["sky"] = dict(C=C, path=path)
    print("sky", stats["sky"])


def min_d(pts):
    d = np.full((N, N), 999.0)
    for a_, b_ in pts: d = np.minimum(d, np.hypot(np.arange(N)[:, None] - a_, np.arange(N)[None] - b_))
    return d


def nd_any(m, j, l): return m[j - 1:j + 2, l - 1:l + 2].any()


R1 = lambda g: random.Random(g.random())
TALL_ASSETS = {
    3: [("lat", lambda g: A.lattice(9, 9, 18, None))],
    4: [("silo", lambda g: A.silos(12, 12, 18)), ("hab", lambda g: A.habitat(13, 13, 16, R1(g))), ("glass", lambda g: A.glassblock(10, 9, 21, 9))],
    5: [("zol", lambda g: A.zollverein(13, 13, 24)), ("silo", lambda g: A.silos(13, 13, 20)), ("lat", lambda g: A.lattice(12, 12, 30, 9)), ("hab", lambda g: A.habitat(13, 13, 22, R1(g))),
        ("green", lambda g: A.greenslope(12, 18, 9)), ("mill", lambda g: A.mill(13, 13)), ("wave", lambda g: A.wavehall(13, 12, 12)), ("glass", lambda g: A.glassblock(12, 12, 24, 9))],
}
TALL_N = {1: 0, 2: 0, 3: 1, 4: 3, 5: 10}
PLOT_ASSETS = {
    1: [], 2: [("dia", lambda g: A.diamond(7, 7, 7)), ("saw", lambda g: A.sawtooth(8, 8, 7))],
    3: [("saw", lambda g: A.sawtooth(11, 11, 7)), ("wave", lambda g: A.wavehall(12, 11, 7)), ("dia", lambda g: A.diamond(11, 11, 7)), ("cli", lambda g: A.climatron(9))],
    4: [("saw", lambda g: A.sawtooth(12, 12, 7)), ("dia", lambda g: A.diamond(12, 12, 7)), ("wave", lambda g: A.wavehall(13, 12, 7)), ("hab", lambda g: A.habitat(13, 13, 7, R1(g))), ("flo", lambda g: A.flowerdome(12, 7)), ("cli", lambda g: A.climatron(10))],
    5: [("dia", lambda g: A.diamond(12, 12, 7)), ("saw", lambda g: A.sawtooth(12, 12, 7)), ("wave", lambda g: A.wavehall(13, 12, 7))],
}
PLOT_N = {1: 0, 2: 2, 3: 4, 4: 6, 5: 5}

if __name__ == "__main__":
    # floors 4, 5 and the sky walk did not change in version 6: take them over cell by cell from version 5
    q5 = pickle.load(open("../v5/design.pkl", "rb")); z5 = np.load("../v5/design.npz"); V5, P5, F5 = z5["V"], z5["P"], z5["F"]
    same = [n for n in q5["plans"][1:] if n.startswith(("floor-4", "floor-5", "floating-walk"))]
    vmap = np.array([0] + [D.key(k) if k in D.ix or "|" in k else D.ix[k] for k in q5["pal"][1:]], np.uint16)
    lost = 0
    for n in same:
        i_ = D.plan(n, **q5["meta"][n]); m = P5 == q5["plans"].index(n); bad = m & (D.V > 0); lost += int(bad.sum()); m &= ~bad
        D.V[m] = vmap[V5[m]]; D.P[m] = i_; D.F[m] = F5[m]
    print("taken over from version 5:", len(same), "plans, cells in conflict", lost)
    for f in (4, 5, "sky"): stats[f] = q5["stats"][f]; INFO[f] = q5["INFO"][f]
    e5 = {p["name"]: p for p in q5["placed"]}
    for p in placed:
        if p["level"] == 35: print("  exit", p["name"], round(p.get("exit", -999), 1), round(e5[p["name"]].get("exit", -999), 1)); p.update({k: v for k, v in e5[p["name"]].items() if k in ("exit", "linked", "dock", "dm")})
    fs = [1, 2, 3]
    for f in fs: floor(f)
    for (a_, b_) in [(int(q[1] - Z0), int(q[0] - X0)) for q in EXTRA[3]]:      # the walkways come through floor 3's rim wall here
        for dj in range(-7, 8):
            for dl in range(-7, 8):
                j, l = a_ + dj, b_ + dl
                if INFO["sky"]["path"][max(0, j - 2):j + 3, max(0, l - 2):l + 3].any() and D.V[36 - Y0, j, l] and D.plans[D.P[36 - Y0, j, l]] == "floor-3-5-rim":
                    for h in (36, 37):
                        if D.plans[D.P[h - Y0, j, l]] == "floor-3-5-rim": D.V[h - Y0, j, l] = 0; D.P[h - Y0, j, l] = 0
    fs = [1, 2, 3, 4, 5]
    np.savez_compressed("design.npz", V=D.V, P=D.P, F=D.F)
    pickle.dump(dict(pal=D.pal, info=D.info, plans=D.plans, meta=D.meta, stats=stats, INFO=INFO, placed=placed, flights=flights, arb={k: v for k, v in arbor.INFO.items() if k in ("trees", "pad", "gallery", "upper")}), open("design.pkl", "wb"))
    from PIL import Image
    ims = []
    if len(fs) == 5:
        im = np.full((N, N, 3), 16, np.uint8); im[RR <= 99] = 34; ids_ = [i for i, n in enumerate(D.plans) if i and (D.meta[n]["floor"] == 35 or n == "floating-walkways")]
        for h in range(20, 62):
            v = D.V[h - Y0]; pm = np.isin(D.P[h - Y0], ids_) & (v > 0) & (v != D.ix.get("air", -1))
            col_ = np.array([(D.info[k][2] or (0, 0, 0)) if k in D.info else (0, 0, 0) for k in D.pal], np.uint8); im[pm] = col_[v[pm]]
        Image.fromarray(im).resize((N * 3, N * 3), 0).save("/home/user/cavern/ref/fsky.png")
    for f in fs:
        y = FL[f][0]; im = np.full((N, N, 3), 16, np.uint8)
        for h in range(0, 34):
            if y + h - Y0 >= NY or (h and y + h in (53, 44, 35, 26)) and False: break
            v = D.V[y + h - Y0]; 
            pm = np.isin(D.P[y + h - Y0], [i for i, n in enumerate(D.plans) if i and D.meta[n]["floor"] == f])
            col_ = np.array([(D.info[k][2] or (0, 0, 0)) if k in D.info else (0, 0, 0) for k in D.pal], np.uint8)
            vis = (v > 0) & (v != D.ix.get("air", -1)) & pm
            im[vis] = np.clip(col_[v[vis]] * (0.82 + min(h, 10) * 0.018), 0, 255)
        if f == 1: m_ = (RR <= 37.4) & (SH > 13.5) & (D.V[y - Y0] == 0) & (other | te)[y - Y0]; im[m_] = (150, 146, 140)
        ims.append(Image.fromarray(im).resize((N * 3, N * 3), 0))
        ims[-1].save(f"/home/user/cavern/ref/f{f}.png")
