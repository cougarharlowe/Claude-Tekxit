#!/usr/bin/env python3
"""Cavern floor pads, stairs and staggered biospheres for Cougar's Tekxit cavern.

Geometry (live world, Dec 16 2026): centre 221,271; plates y 53/44/35/26 with radii
37/68/99/130; bottom floor y 17 plate to r161, wall r192. Plates 1-2 stop at z 274
(north half only). Spiral shaft centre 225,259 (keep r<=13 open). Reactor zone
x223-257 y52-83 z269-305 is never touched.

Writes plans/<name>.json (block name + meta per cell; cells not listed = keep),
pictures/*.png, and summary.json.
"""
import fnmatch, json, math, os, sys
from collections import defaultdict
import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1] if len(sys.argv) > 1 else "out"
os.makedirs(f"{OUT}/plans", exist_ok=True)
os.makedirs(f"{OUT}/pictures", exist_ok=True)
os.makedirs(f"{OUT}/padlists", exist_ok=True)

CX, CZ = 221, 271
SX, SZ, SHAFT_R = 225, 259, 13
WALL_R = 192
X0, Z0 = CX - WALL_R, CZ - WALL_R
N = 2 * WALL_R + 1
FLOORS = [  # name, plate y, radius, north only
    ("floor-1", 53, 37, True),
    ("floor-2", 44, 68, True),
    ("floor-3", 35, 99, False),
    ("floor-4", 26, 130, False),
    ("floor-5", 17, 161, False),
]
CEIL_NORTH = 61   # top open block north of z 274
CEIL_SOUTH = 42   # under the base (rock at y 43)

# ---- palette (block ids for the PC to confirm against the registry dump / ME stock)
PAL = {
    "basalt":  ("quark:world_stone_bricks", 3, "Basalt bricks (pads)"),
    "marble":  ("chisel:marble2", 7, "Marble (path sides, walls, accents) - PC picks the chisel marble variant he has most of"),
    "glass":   ("chisel:glass", 8, "Shale glass (path centre, same as the hallways)"),
    "mstair":  ("MARBLE_STAIRS", 0, "Marble stairs - PC picks an existing marble stair block; meta from 'facing'"),
    "dglass":  ("minecraft:glass", 0, "Clear glass (dome panes)"),
    "rib":     ("chisel:marble2", 7, "Marble (dome ribs)"),
    "dirt":    ("minecraft:dirt", 0, "Dirt (planting beds; grass spreads in by itself)"),
    "mossy":   ("minecraft:mossy_cobblestone", 0, "Mossy cobblestone (cloud mountain)"),
    "stone":   ("minecraft:stone", 0, "Stone (cloud mountain core)"),
    "water":   ("minecraft:water", 0, "Water source - placed by hand with a bucket"),
    "air":     ("minecraft:air", 0, "Must be air (doorways, oculus)"),
}
COL = {
    "basalt": (74, 70, 72), "marble": (236, 232, 224), "glass": (150, 214, 226),
    "mstair": (205, 198, 186), "dglass": (190, 236, 246), "rib": (250, 248, 240),
    "dirt": (121, 85, 58), "mossy": (96, 120, 84), "stone": (125, 125, 125),
    "water": (52, 110, 214), "air": (30, 30, 34),
}

xs = np.arange(N) + X0
zs = np.arange(N) + Z0
XX, ZZ = np.meshgrid(xs, zs, indexing="xy")   # array[z_i, x_i]
RR = np.hypot(XX - CX, ZZ - CZ)
SHAFT = np.hypot(XX - SX, ZZ - SZ)


def in_reactor(x, y, z):
    return 223 <= x <= 257 and 52 <= y <= 83 and 269 <= z <= 305


def plate_mask(y, r, north):
    m = RR <= r
    if north:
        m &= ZZ <= 273
    m &= SHAFT > SHAFT_R
    if 52 <= y <= 83:
        m &= ~((XX >= 223) & (XX <= 257) & (ZZ >= 269) & (ZZ <= 305))
    if y in (44, 53):   # rock kept under the bio loop / tree farm (x 251-294, z 233-274)
        m &= ~((XX >= 251) & (XX <= 294) & (ZZ >= 233) & (ZZ <= 274))
    return m


def ceiling(z):
    return CEIL_NORTH if z <= 274 else CEIL_SOUTH


def bearing_xy(b_deg, r):
    b = math.radians(b_deg)
    return CX + r * math.sin(b), CZ - r * math.cos(b)


# ---------------------------------------------------------------- pad patterns
def lab_grid(M, ox, oz):
    return (np.floor((XX - ox) / M).astype(int), np.floor((ZZ - oz) / M).astype(int))


def labels_uniform():
    i, j = lab_grid(12, 224 - 6 + 0.5 - 0.5, 259 - 6)
    return i * 100003 + j


def labels_hex(size=7.5):
    # pointy hex lattice, nearest-centre labels
    w = math.sqrt(3) * size
    h = 1.5 * size
    qz = (ZZ - SZ) / h
    best = None
    lab = None
    for dj in (-1, 0, 1):
        jj = np.floor(qz).astype(int) + dj
        off = np.where(jj % 2 == 0, 0.0, w / 2)
        for di in (-1, 0, 1):
            ii = np.floor((XX - SX - off) / w).astype(int) + di
            cx = SX + ii * w + off
            cz = SZ + jj * h
            d = (XX - cx) ** 2 + (ZZ - cz) ** 2
            if best is None:
                best, lab = d, ii * 1009 + jj
            else:
                upd = d < best
                best = np.where(upd, d, best)
                lab = np.where(upd, ii * 1009 + jj, lab)
    return lab


def labels_pinwheel(M=11):
    i, j = lab_grid(M, 224 - M // 2, 259 - M // 2)
    I, J = i // 3, j // 3
    a, b = i % 3, j % 3
    # mirror every other super-square so neighbours lock the other way round
    flip = (I + J) % 2 == 1
    a2 = np.where(flip, 2 - a, a)
    part = np.full(a.shape, 4)
    part = np.where((b == 0) & (a2 <= 1), 0, part)
    part = np.where((a2 == 2) & (b <= 1), 1, part)
    part = np.where((b == 2) & (a2 >= 1), 2, part)
    part = np.where((a2 == 0) & (b >= 1), 3, part)
    return (I * 1009 + J) * 8 + part


def labels_radial(r0=14, ring_w=15, arc=24):
    ang = (np.degrees(np.arctan2(XX - CX, -(ZZ - CZ))) + 360) % 360
    ring = np.floor((RR - r0) / ring_w).astype(int)
    rmid = r0 + (ring + 0.5) * ring_w
    nsec = np.maximum(4, np.round(2 * np.pi * rmid / arc)).astype(int)
    shift = np.where(ring % 2 == 1, 0.5, 0.0)
    sec = np.floor(ang / 360 * nsec + shift).astype(int) % nsec
    return ring * 1000 + sec


def labels_uniform_big(P=16):
    i, j = lab_grid(P, 224 - P // 2, 259 - P // 2)
    return i * 100003 + j


def labels_cross(M=9):
    """Interlocking plus-shaped pads (X-pentomino tiling): each cross is 3 modules across."""
    i, j = lab_grid(M, 224 - M // 2, 259 - M // 2)
    k = (i + 2 * j) % 5
    ci = np.where(k == 1, i - 1, np.where(k == 4, i + 1, i))
    cj = np.where(k == 2, j - 1, np.where(k == 3, j + 1, j))
    return ci * 100003 + cj


def labels_L(M=10):
    """Interlocking L pads: two Ls per 2x4 block, blocks set in brick bond, every other one mirrored."""
    i, j = lab_grid(M, 224 - M // 2, 259 - M // 2)
    bi = np.floor_divide(i, 2)
    jj = j + 2 * (bi % 2)
    bj = np.floor_divide(jj, 4)
    a = i % 2
    b = jj % 4
    a = np.where((bi + bj) % 2 == 1, 1 - a, a)
    part = np.where(((a == 0) & (b <= 2)) | ((a == 1) & (b == 0)), 0, 1)
    return (bi * 10007 + bj) * 2 + part


_T = np.array([[0, 0, 0, 1], [3, 0, 1, 1], [3, 3, 2, 1], [3, 2, 2, 2]])


def labels_T(M=11):
    """Interlocking T pads: four Ts lock into each 4x4 block, rows of blocks shifted half a block."""
    i, j = lab_grid(M, 224 - M // 2, 259 - M // 2)
    bj = np.floor_divide(j, 4)
    ii = i + 2 * (bj % 2)
    bi = np.floor_divide(ii, 4)
    part = _T[j % 4, ii % 4]
    return (bi * 10007 + bj) * 4 + part


def labels_octagon(P=34, k=0.7):
    """Big octagon pads with small diamond pads between (truncated square tiling)."""
    fx = (XX - 224) / P
    fz = (ZZ - 259) / P
    li, lj = np.round(fx), np.round(fz)
    dx, dz = fx - li, fz - lj
    octo = (np.abs(dx) + np.abs(dz)) <= k
    sx = np.where(dx >= 0, 1, -1)
    sz = np.where(dz >= 0, 1, -1)
    oi = np.where(octo, 2 * li, 2 * li + sx).astype(int)
    oj = np.where(octo, 2 * lj, 2 * lj + sz).astype(int)
    return oi * 100003 + oj


PITCH = 30   # big squares: 27x27 pads between 3-wide paths, same grid on every floor so they line up


def labels_squares(P=PITCH):
    """Big square pads on one grid for every floor; path lines run through x 224 (the spine)
    and z 259 (the hole), so the grid is symmetric about the stair hole."""
    i, j = lab_grid(P, 224, 259)
    return i * 100003 + j


SHAPE_LOG = {}
SKY_BRIDGES = []
DBG = []


def labels_mixed(fi, P=PITCH):
    """Big squares stay the base. A seeded sprinkle of cells changes shape: big plots (2x1, and 2x2 on
    the bottom floors), small plots (a square split in 2 or 4), diagonal cuts like the base's diagonal
    artery, and octagon pods with a round shale centre like the brain-room pods."""
    import random
    i, j = lab_grid(P, 224, 259)
    lab = i * 100003 + j
    log = SHAPE_LOG.setdefault(fi, [])
    if fi == 0:
        return lab
    rng = random.Random(7310 + fi * 101)
    used = set()
    cells = [(gi, gj) for gi in range(-8, 8) for gj in range(-8, 8)]
    rng.shuffle(cells)
    for gi, gj in cells:
        if (gi, gj) in used or (gi in (-1, 0) and gj in (-1, 0)):
            continue
        ox, oz = 224 + gi * P, 259 + gj * P
        R = (i == gi) & (j == gj)
        u, v = XX - ox, ZZ - oz
        roll = rng.random()
        if roll < 0.10:                              # big: merge with a neighbour (2x1), or 2x2 low down
            two = fi >= 3 and rng.random() < 0.4
            nbrs = [(gi + 1, gj), (gi, gj + 1)] + ([(gi + 1, gj + 1)] if two else [])
            if two:
                nbrs = [(gi + 1, gj), (gi, gj + 1), (gi + 1, gj + 1)]
            else:
                nbrs = [rng.choice([(gi + 1, gj), (gi, gj + 1)])]
            if any(n in used or (n[0] in (-1, 0) and n[1] in (-1, 0)) for n in nbrs):
                continue
            for n in nbrs:
                lab[(i == n[0]) & (j == n[1])] = gi * 100003 + gj
                used.add(n)
            used.add((gi, gj))
            log.append(("big 2x2" if two else "big 2x1", gi, gj))
        elif roll < 0.20:                            # small: split in 4 (about 12x12) or in 2
            if rng.random() < 0.6:
                q = (u >= P // 2).astype(int) * 2 + (v >= P // 2).astype(int)
                lab[R] += (60000 + q[R] * 1000)
                log.append(("small x4", gi, gj))
            else:
                lab[R & (u >= P // 2)] += 60000
                log.append(("small x2", gi, gj))
            used.add((gi, gj))
        elif roll < 0.28:                            # diagonal cut
            side = (u > v) if rng.random() < 0.5 else (u + v > P)
            lab[R & side] += 50000
            used.add((gi, gj))
            log.append(("diagonal", gi, gj))
        elif roll < 0.34:                            # octagon pod
            cu, cv = u - (P / 2 - 0.5), v - (P / 2 - 0.5)
            oc = np.maximum(np.maximum(np.abs(cu), np.abs(cv)), (np.abs(cu) + np.abs(cv)) / 1.414)
            inside = R & (oc < 10.5)
            q = (cu >= 0).astype(int) * 2 + (cv >= 0).astype(int)
            lab[R & ~inside] += (80000 + q[R & ~inside] * 1000)
            lab[inside] += 70000
            used.add((gi, gj))
            log.append(("pod", gi, gj))
    return lab


PLAZA_IN, PLAZA_OUT = SHAFT_R + 3, SHAFT_R + 11      # rose-window plaza round the hole (r 16-24)


def labels_flow(k=8, r0=PLAZA_OUT + 1, ring_w=14, arc=24, wave=0.0, wave_n=8, twist=0.0, alt=True):
    """Rings and sectors centred on the stair hole, k-fold symmetric. Further out the ring
    lines ripple (wave, growing with distance) and the sector lines curve into spirals
    (twist, turning the other way on every other ring) - so it starts strict and flows."""
    dx, dz = XX - SX, ZZ - SZ
    rho = np.hypot(dx, dz)
    th = np.arctan2(dx, -dz)                      # bearing from north, mirror-symmetric about N-S
    grow = np.clip((rho - r0) / 100.0, 0, None)
    rw = rho - r0 + wave * grow * 10 * np.sin(wave_n * th)
    ring = np.floor(rw / ring_w).astype(int)
    rmid = r0 + (ring + 0.5) * ring_w
    nsec = k * np.maximum(1, np.round(2 * np.pi * np.maximum(rmid, 1) / (k * arc))).astype(int)
    sign = np.where(ring % 2 == 0, 1.0, -1.0) if alt else 1.0
    tw = th + sign * twist * grow
    sec = np.floor((tw / (2 * np.pi)) * nsec + 0.5 * (ring % 2) + 1000 * nsec).astype(int) % nsec
    lab = ring * 1000 + sec
    return np.where(rho < r0, -7, lab)


def labels_herringbone(M=13):
    i, j = lab_grid(M, 224 - M // 2, 259 - M // 2)
    t = (i - j) % 4
    # t0 pairs with right neighbour (t1); t2 pairs with the cell above (t3)
    ai = np.where(t == 1, i - 1, i)
    aj = np.where(t == 3, j + 1, j)
    return ai * 100003 + aj


def path_from_labels(lab, mask):
    """glass = 1-wide line where labels change (one-sided), marble = 1 around it."""
    g = np.zeros_like(mask)
    g[:, :-1] |= lab[:, :-1] != lab[:, 1:]
    g[:-1, :] |= lab[:-1, :] != lab[1:, :]
    g &= mask
    d = g.copy()
    for dz in (-1, 0, 1):
        for dx in (-1, 0, 1):
            d |= np.roll(np.roll(g, dz, 0), dx, 1)
    m = d & ~g & mask
    return g, m


def stamp_path_line(g, m, mask, pts):
    """3-wide path along a polyline of (x,z) points (marble|glass|marble)."""
    cen = np.zeros_like(mask)
    for (x1, z1), (x2, z2) in zip(pts, pts[1:]):
        n = int(max(abs(x2 - x1), abs(z2 - z1)) * 2) + 1
        for t in np.linspace(0, 1, n):
            x = int(round(x1 + (x2 - x1) * t)) - X0
            z = int(round(z1 + (z2 - z1) * t)) - Z0
            if 0 <= x < N and 0 <= z < N:
                cen[z, x] = True
    side = np.zeros_like(cen)
    for dz in (-1, 0, 1):
        for dx in (-1, 0, 1):
            side |= np.roll(np.roll(cen, dz, 0), dx, 1)
    g |= cen & mask
    m |= side & ~g & mask
    m &= ~g
    return g, m


def ring_path(g, m, mask, cx, cz, r):
    """3-wide ring at radius r (glass on r, marble at r +-1)."""
    d = np.hypot(XX - cx, ZZ - cz)
    cen = (np.abs(d - r) < 0.5) & mask
    side = (np.abs(d - r) < 1.5) & mask & ~cen
    g |= cen
    m = (m | side) & ~g
    return g, m


# ---------------------------------------------------------------- stairs
def stair_flight(b_deg, upper_y, upper_r, lower_y):
    """Radial 3-wide flight from the lower plate up to the upper plate's rim.
    Returns list of (x,y,z,key,facing) and the footprint (x,z) cells on the lower plate."""
    rise = upper_y - lower_y            # 9
    steps = rise - 1                    # stair blocks at lower_y+1 .. upper_y-1? top step lands on rim
    out = []
    foot = []
    b = math.radians(b_deg)
    ux, uz = math.sin(b), -math.cos(b)  # outward unit
    # snap direction to the nearest axis so the flight is a clean straight stair
    if abs(ux) >= abs(uz):
        ux, uz = (1 if ux > 0 else -1), 0
    else:
        ux, uz = 0, (1 if uz > 0 else -1)
    px, pz = -uz, ux                    # sideways
    rx, rz = bearing_xy(b_deg, upper_r)
    rx, rz = int(round(rx)), int(round(rz))
    # walk inward from the rim point until on the plate
    face = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[(ux, uz)]
    for k in range(1, steps + 1):       # k=1 is next to the rim (highest)
        y = upper_y - k + 0              # stair block height: top step at upper_y-? -> walk onto rim at upper_y+1
        # step k sits at y = upper_y - k + 1 ... keep the top stair one below the rim top
        y = upper_y - k
        cx, cz = rx + ux * k, rz + uz * k
        for s in (-2, -1, 0, 1, 2):
            x, z = cx + px * s, cz + pz * s
            if abs(s) == 2:
                for yy in range(lower_y + 1, y + 2):
                    out.append((x, yy, z, "marble", None))     # side wall, 1 above the step
            else:
                for yy in range(lower_y + 1, y):
                    out.append((x, yy, z, "marble", None))     # solid under the step
                out.append((x, y, z, "mstair", face))
            foot.append((x, z))
    # landing 3 wide x 3 long at the bottom, on the lower plate (part of the path)
    land = []
    for k in range(steps + 1, steps + 4):
        for s in (-1, 0, 1):
            land.append((rx + ux * k + px * s, rz + uz * k + pz * s))
    return out, foot, land, (rx, rz), (ux, uz), (px, pz)


# ---------------------------------------------------------------- biospheres
def shell_cells(fn, box, thick=1.0):
    """Cells where implicit fn changes sign within the cell neighbourhood (a 1-thick shell)."""
    (x1, y1, z1), (x2, y2, z2) = box
    res = []
    for y in range(y1, y2 + 1):
        for z in range(z1, z2 + 1):
            for x in range(x1, x2 + 1):
                v = fn(x, y, z)
                if v <= 0 and v > -thick:
                    res.append((x, y, z))
    return res


PHI = (1 + 5 ** 0.5) / 2
_AX = [(0, 1, PHI), (0, 1, -PHI), (1, PHI, 0), (1, -PHI, 0), (PHI, 0, 1), (-PHI, 0, 1)]
ICO_AXES = [tuple(v / math.sqrt(sum(q * q for q in a)) for v in a) for a in _AX]


def geodesic_rib(x, y, z, cx, cy, cz, R, n=7, axes=None):
    """Geodesic-style frame: rib where the cell is within half a block of one of a set of
    evenly spaced parallel planes around each icosahedron axis (circles round 6 axes
    cross into triangles and pentagons, like Fuller's and Eden's frames)."""
    dx, dy, dz = x - cx, y - cy, z - cz
    sp = 2 * R / n
    for (ax, ay, az) in (axes or ICO_AXES):
        d = dx * ax + dy * ay + dz * az
        if abs(d / sp - round(d / sp)) * sp < 0.5:
            return True
    return False


def tri_rib(x, y, z, cx, cz, sp, rot=0, ring=None, y0=0):
    """Triangle/diamond frame from three families of vertical planes 60 degrees apart
    (crisp in blocks); optional horizontal ring every `ring` blocks."""
    dx, dz = x - cx, z - cz
    for ang in (0, 60, 120):
        a = math.radians(ang + rot)
        d = dx * math.cos(a) + dz * math.sin(a)
        if abs(d / sp - round(d / sp)) * sp < 0.5:
            return True
    return bool(ring) and (y - y0) % ring == 0


def merid_rib(x, y, z, cx, cz, n, ring, y0):
    dx, dz = x - cx, z - cz
    for k in range(n):
        a = math.pi * k / n
        if abs(dx * math.sin(a) - dz * math.cos(a)) < 0.5:
            return True
    return (y - y0) % ring == 0


class Build:
    def __init__(self, name, title):
        self.name, self.title = name, title
        self.cells = {}
        self.notes = []

    def put(self, x, y, z, key, facing=None, force=True):
        x, y, z = int(x), int(y), int(z)
        if in_reactor(x, y, z):
            return
        if not force and (x, y, z) in self.cells:
            return
        self.cells[(x, y, z)] = (key, facing)

    def dump(self):
        keys = sorted({k for k, _ in self.cells.values()})
        idx = {k: i for i, k in enumerate(keys)}
        cells = []
        for (x, y, z), (k, f) in sorted(self.cells.items(), key=lambda c: (c[0][1], c[0][2], c[0][0])):
            row = [x, y, z, idx[k]]
            if f:
                row.append(f)
            cells.append(row)
        xs_ = [c[0] for c in self.cells]; ys_ = [c[1] for c in self.cells]; zs_ = [c[2] for c in self.cells]
        counts = defaultdict(int)
        for k, _ in self.cells.values():
            counts[k] += 1
        doc = {
            "name": self.name, "title": self.title, "status": "off",
            "format": "cells: [x, y, z, paletteIndex, facing?]; cells not listed = keep whatever is there",
            "box": {"min": [min(xs_), min(ys_), min(zs_)], "max": [max(xs_), max(ys_), max(zs_)]},
            "palette": [{"key": k, "block": PAL[k][0], "meta": PAL[k][1], "what": PAL[k][2]} for k in keys],
            "counts": {k: counts[k] for k in keys},
            "notes": self.notes,
            "cells": cells,
        }
        only = os.environ.get("ONLY")
        if only and not any(fnmatch.fnmatch(self.name, p) for p in only.split(",")):
            return doc   # regenerating other layers only: leave this plan's file as it is
        with open(f"{OUT}/plans/{self.name}.json", "w") as f:
            json.dump(doc, f, separators=(",", ":"))
        return doc


# ---------------------------------------------------------------- dome definitions
# Back where the Dec 10 base plan put them, by the tree farm, then staggered down into the cavern.
BASE_Y = 62   # base-level floor (walk y 63), as in the Dec 10 draft
DOMES = [
    # key, title, floor index (None = base level), floor y, centre x, z, footprint r on a cavern floor, door r
    ("eden", "Eden bubbles (Bio dome A)", None, BASE_Y, 258, 251, 0, 8),
    ("spheres", "Triple spheres (Bio dome B)", None, BASE_Y, 275, 247, 0, 6),
    ("cloud", "Cloud forest (Tree dome)", None, BASE_Y, 271, 272, 0, 12),
    ("ziggurat", "Stepped greenhouse (Greenhouse dome)", None, BASE_Y, 298, 258, 0, 5),
    ("spiral", "Spiral stair from Bio dome A to floor 3", 2, 35, 258, 251, 9, 5),
    ("vortex", "Rain vortex (floor 3)", 2, 35, 280, 212, 14, 10),
    ("fuller", "Fuller sphere (floor 4)", 3, 26, 320, 214, 17, 12),
]
DINFO = {d[0]: {"title": d[1], "fi": d[2], "y": d[3], "c": (d[4], d[5]), "fp": d[6], "door": d[7]} for d in DOMES}
ROCK_BLOCK = (251, 294, 233, 274)   # rock kept under the bio loop / tree farm at floors 1-2 (y 45-61)


def fill_air(b, inside, box, keep=()):
    """Mark every cell where inside(x,y,z) is true as air (dig), unless already set."""
    (x1, y1, z1), (x2, y2, z2) = box
    for y in range(y1, y2 + 1):
        for z in range(z1, z2 + 1):
            for x in range(x1, x2 + 1):
                if (x, y, z) not in b.cells and inside(x, y, z):
                    b.put(x, y, z, "air")


def spiral_stair(b, cx, cz, y_top, y_bot, r_in=2, r_out=4, wall=None):
    """Round stair: marble newel r<r_in, 3-wide steps r_in..r_out, one block down per step
    going clockwise; air above each step; optional wall(y) -> block key for r_out+1 ring."""
    steps = []
    ang = 0.0
    y = y_top
    circ = 2 * math.pi * (r_in + r_out) / 2
    dang = 2 * math.pi / circ * 1.15
    while y > y_bot:
        steps.append((ang, y))
        ang += dang
        y -= 1
    for z in range(cz - r_out - 1, cz + r_out + 2):
        for x in range(cx - r_out - 1, cx + r_out + 2):
            d = math.hypot(x - cx, z - cz)
            for yy in range(y_bot + 1, y_top + 1):
                if d < r_in - 0.5:
                    b.put(x, yy, z, "marble")
                elif d < r_out + 0.5:
                    b.put(x, yy, z, "air", force=False)
                elif d < r_out + 1.5 and wall:
                    k = wall(yy)
                    if k:
                        b.put(x, yy, z, k, force=False)
    for (a, y) in steps:
        for rr in np.arange(r_in, r_out + 0.51, 0.5):
            for da in (-0.12, 0, 0.12):
                x = cx + int(round(rr * math.cos(a + da))); z = cz + int(round(rr * math.sin(a + da)))
                face = None
                # facing = direction of climb (back toward smaller angle = up)
                tx, tz = -math.sin(a), math.cos(a)   # direction of travel going down
                ux, uz = -tx, -tz
                face = ("east" if ux > 0 else "west") if abs(ux) >= abs(uz) else ("south" if uz > 0 else "north")
                b.put(x, y, z, "mstair", face)
                for h in range(1, 4):
                    if b.cells.get((x, y + h, z), ("",))[0] == "mstair":
                        continue
                    b.put(x, y + h, z, "air", force=False)
    return steps


def build_domes():
    domes = {}

    # ---- Bio dome A: Eden bubbles at base level, crown y 73 under the meteorite
    b = Build("cavern-bio-1-eden", "Eden bubbles, Bio dome A (base level)")
    cx, cz = DINFO["eden"]["c"]; y0 = BASE_Y
    bub = [(cx, cz, 8, 11 / 8), (cx - 6, cz - 6, 5, 1.6), (cx + 6, cz - 7, 4, 1.75)]
    def inb(x, y, z, k=None, shrink=0.0):
        for i, (bx, bz, r, hs) in enumerate(bub):
            if i == k:
                continue
            if ((x - bx) ** 2 + (z - bz) ** 2) / (r - shrink) ** 2 + ((y - y0) / ((r - shrink) * hs)) ** 2 < 1:
                return True
        return False
    for i, (bx, bz, r, hs) in enumerate(bub):
        f = lambda x, y, z, bx=bx, bz=bz, r=r, hs=hs: math.sqrt(((x - bx) ** 2 + (z - bz) ** 2) / r ** 2 + ((y - y0) / (r * hs)) ** 2) * r - r
        for (x, y, z) in shell_cells(f, ((bx - r - 1, y0 + 1, bz - r - 1), (bx + r + 1, y0 + int(r * hs) + 1, bz + r + 1)), 1.0):
            if inb(x, y, z, i):
                continue
            b.put(x, y, z, "rib" if (tri_rib(x, y, z, bx, bz, 5, rot=15 * i) or y == y0 + 1) else "dglass")
    for (bx, bz, r, hs) in bub:
        for z in range(bz - r, bz + r + 1):
            for x in range(bx - r, bx + r + 1):
                d = math.hypot(x - bx, z - bz)
                if d < r - 0.5:
                    dc = math.hypot(x - cx, z - cz)
                    if dc <= 6.5:
                        continue   # stairwell down to Bio circle A
                    b.put(x, y0, z, "glass" if abs(dc - 8) < 0.5 else ("marble" if abs(dc - 8) < 1.5 else "dirt"), force=False)
    fill_air(b, lambda x, y, z: inb(x, y, z, shrink=1.0), ((cx - 14, y0 + 1, cz - 16), (cx + 14, y0 + 15, cz + 9)))
    b.notes.append("Bio dome A from the Dec 10 plan, now three merged geodesic bubbles after the Eden Project. Crown y 73, under the AE2 meteorite. Soil beds, a ring walk, and the round stairwell down in the middle.")
    domes["eden"] = (b, (cx, cz), 0)

    # ---- Bio dome B: triple spheres at base level
    b = Build("cavern-bio-2-spheres", "Triple spheres, Bio dome B (base level)")
    cx, cz = DINFO["spheres"]["c"]; y0 = BASE_Y
    sph = [(cx, y0 + 4, cz, 7), (cx + 6, y0 + 2, cz - 7, 5), (cx + 8, y0 + 2, cz + 5, 5)]
    def ins2(x, y, z, k, shrink=0.5):
        return any(((x - sx) ** 2 + (y - sy) ** 2 + (z - sz) ** 2) < (r - shrink) ** 2 for i, (sx, sy, sz, r) in enumerate(sph) if i != k)
    for i, (sx, sy, sz, r) in enumerate(sph):
        f = lambda x, y, z, sx=sx, sy=sy, sz=sz, r=r: math.sqrt((x - sx) ** 2 + (y - sy) ** 2 + (z - sz) ** 2) - r
        for (x, y, z) in shell_cells(f, ((sx - r - 1, y0 + 1, sz - r - 1), (sx + r + 1, sy + r + 1, sz + r + 1)), 1.0):
            if ins2(x, y, z, i):
                continue
            b.put(x, y, z, "rib" if tri_rib(x, y, z, sx, sz, 5, rot=20 * i, ring=6, y0=y0) else "dglass")
    for (qx, qy, qz, qr) in sph:
        for z in range(qz - qr, qz + qr + 1):
            for x in range(qx - qr, qx + qr + 1):
                if (x - qx) ** 2 + (z - qz) ** 2 + (y0 - qy) ** 2 < (qr - 1) ** 2:
                    if math.hypot(x - cx, z - cz) > 4.5:
                        b.put(x, y0, z, "dirt", force=False)
    fill_air(b, lambda x, y, z: ins2(x, y, z, -1, shrink=1.5), ((cx - 8, y0 + 1, cz - 13), (cx + 14, y0 + 12, cz + 11)))
    b.notes.append("Bio dome B from the Dec 10 plan, now three glass spheres pushed into each other after Amazon's Seattle Spheres. Crown y 73. A small round stair in the big sphere goes down to Bio circle B.")
    domes["spheres"] = (b, (cx, cz), 0)

    # ---- Round chambers under A and B (y 51-58, inside the kept rock), as in the Dec 10 plan
    ch = Build("cavern-bio-circles", "Bio circles A and B (y 51-58) and their round stairs")
    for (key, rr, deep) in (("eden", 7, True), ("spheres", 6, False)):
        cx, cz = DINFO[key]["c"]
        for z in range(cz - rr - 1, cz + rr + 2):
            for x in range(cx - rr - 1, cx + rr + 2):
                d = math.hypot(x - cx, z - cz)
                if d < rr + 0.5:
                    if d > (6.5 if deep else 4.5):
                        ch.put(x, 50, z, "glass" if abs(d - (rr - 1)) < 0.5 else "marble")
                    for y in range(51, 59):
                        ch.put(x, y, z, "air", force=False)
                elif d < rr + 1.5 and x >= 251:
                    for y in range(50, 60):
                        ch.put(x, y, z, "marble")      # marble lining in the rock
        if not deep:
            spiral_stair(ch, cx, cz, BASE_Y, 50, r_in=1, r_out=3)
    domes["circles"] = (ch, DINFO["eden"]["c"], 0)

    # ---- Spiral stair from Bio dome A down through circle A and out of floor 2's underside onto floor 3
    st = Build("cavern-bio-spiral", "Spiral stair: Bio dome A to floor 3")
    cx, cz = DINFO["spiral"]["c"]
    def wall(y):
        if y <= 43:
            return "rib" if (y - 36) % 4 == 0 else "dglass"   # glass tube in the open cavern
        if y == 44:
            return "marble"
        return None                                          # rock does the walling above
    steps = spiral_stair(st, cx, cz, BASE_Y, 35, r_in=2, r_out=5, wall=wall)
    for z in range(cz - 9, cz + 10):
        for x in range(cx - 9, cx + 10):
            d = math.hypot(x - cx, z - cz)
            if 6.5 <= d < 9.5:
                st.put(x, 35, z, "glass" if abs(d - 8) < 0.5 else "marble")   # landing ring on floor 3
    # doorway out of the glass tube onto the landing (south side, 3 wide, 3 high)
    for dx in (-1, 0, 1):
        for y in (36, 37, 38):
            st.put(cx + dx, y, cz + 6, "air")
    st.notes.append(f"Round stair {len(steps)} steps from the Bio dome A floor (y 62) through Bio circle A (y 51-58) and the rock, out of floor 2's underside in a glass tube, onto floor 3 at y 35.")
    domes["spiral"] = (st, (cx, cz), 9)

    # ---- Tree dome: cloud forest shell over the tree farm (interior kept: the farm stays)
    b = Build("cavern-bio-3-treedome", "Cloud forest shell, Tree dome over the tree farm (base level)")
    cx, cz = DINFO["cloud"]["c"]; y0 = BASE_Y
    RX, RZ, H = 12, 15, 24
    f = lambda x, y, z: math.sqrt(((x - cx) / RX) ** 2 + ((z - cz) / RZ) ** 2 + ((y - y0) / H) ** 2) * min(RX, RZ) - min(RX, RZ)
    for (x, y, z) in shell_cells(f, ((cx - RX - 1, y0 + 1, cz - RZ - 1), (cx + RX + 1, y0 + H + 1, cz + RZ + 1)), 1.0):
        rib = merid_rib(x, y, z, cx, cz, 8, 6, y0)
        b.put(x, y, z, "rib" if rib else "dglass")
    # a skywalk ring round the inside, 10 up, so the farm stays untouched below
    for z in range(cz - RZ, cz + RZ + 1):
        for x in range(cx - RX, cx + RX + 1):
            e = math.sqrt(((x - cx) / (RX - 2)) ** 2 + ((z - cz) / (RZ - 2)) ** 2)
            if 0.80 <= e < 1.0:
                b.put(x, y0 + 10, z, "glass" if 0.88 <= e < 0.93 else "marble", force=False)
    b.notes.append("Tree dome from the Dec 10 plan, after the Cloud Forest at Gardens by the Bay: a tall glass shell over the tree farm, crown ~y 86 breaking the surface, a skywalk ring 10 up. Inside is left as it is (the farm). The PC checks the farm room's shape before this is switched on.")
    domes["cloud"] = (b, (cx, cz), 0)

    # ---- Greenhouse: stepped glass hall (Biosphere 2) at base level
    b = Build("cavern-bio-6-greenhouse", "Stepped greenhouse (base level)")
    cx, cz = DINFO["ziggurat"]["c"]; y0 = BASE_Y
    tiers = [(10, 5, 5), (8, 4, 4), (5, 3, 3), (2, 2, 2)]   # half-length x, half-width z, height of tier
    yb = y0 + 1
    for t, (hx, hz, th) in enumerate(tiers):
        for y in range(yb, yb + th):
            for z in range(cz - hz, cz + hz + 1):
                for x in range(cx - hx, cx + hx + 1):
                    edge = abs(x - cx) == hx or abs(z - cz) == hz
                    if edge:
                        frame = (x - cx) % 3 == 0 or y == yb or (abs(x - cx) == hx and abs(z - cz) == hz)
                        b.put(x, y, z, "rib" if frame else "dglass")
                    else:
                        b.put(x, y, z, "air", force=False)
        yr = yb + th
        nx, nz = (tiers[t + 1][0], tiers[t + 1][1]) if t + 1 < len(tiers) else (-1, -1)
        for z in range(cz - hz, cz + hz + 1):
            for x in range(cx - hx, cx + hx + 1):
                if abs(x - cx) > nx or abs(z - cz) > nz:
                    b.put(x, yr, z, "rib" if (abs(x - cx) == hx or abs(z - cz) == hz or (x - cx) % 3 == 0) else "dglass")
        yb = yr
    for z in range(cz - 4, cz + 5):
        for x in range(cx - 9, cx + 10):
            b.put(x, y0, z, "glass" if z == cz else ("marble" if abs(z - cz) == 1 else "dirt"))
    b.notes.append("Greenhouse dome from the Dec 10 plan, now a stepped glass hall after Biosphere 2's ziggurat: four tiers, 25 by 11, 15 high, soil beds either side of a glass centre path for the IF sower and gatherer.")
    domes["ziggurat"] = (b, (cx, cz), 0)

    # ---- Rain vortex down in the cavern on floor 3 (open to the y 61 ceiling)
    b = Build("cavern-bio-4-rainvortex", "Rain vortex (floor 3)")
    cx, cz = DINFO["vortex"]["c"]; y0 = 35
    R, H, OC = 11, 23, 3
    def roof(d):
        t = (R - d) / (R - OC - 2)
        return H * math.sin(min(1, max(0, t)) * math.pi / 2) ** 0.8
    for z in range(cz - R - 1, cz + R + 2):
        for x in range(cx - R - 1, cx + R + 2):
            d = math.hypot(x - cx, z - cz)
            if d > R + 0.5:
                continue
            if d > OC + 0.5:
                top = y0 + int(round(roof(d)))
                lo = y0 + int(round(roof(d + 1)))
                for y in range(max(y0 + 1, min(lo, top)), top + 1):
                    ang = (math.degrees(math.atan2(z - cz, x - cx)) + 360) % 360
                    rib = (ang % 30) < (30 / max(d, 1)) or (y - y0) % 8 == 0 or d < OC + 1.5
                    b.put(x, y, z, "rib" if rib else "dglass")
            if d < R - 0.5:
                if d < 4.5:
                    b.put(x, y0, z, "water"); b.put(x, y0 - 1, z, "water"); b.put(x, y0 - 2, z, "marble")
                elif d < 5.5:
                    b.put(x, y0, z, "marble")
                elif abs(d - 7) < 1.5:
                    b.put(x, y0, z, "glass" if abs(d - 7) < 0.5 else "marble")
                else:
                    b.put(x, y0, z, "dirt")
                    b.put(x, y0 + 1, z, "dirt")
    for z in range(cz - 1, cz + 2):
        for x in range(cx - 1, cx + 2):
            b.put(x, CEIL_NORTH + 1, z, "marble")
            b.put(x, CEIL_NORTH, z, "water")
    b.notes.append("After Jewel Changi's Rain Vortex: a doughnut glass roof with an open oculus; a 3x3 waterfall drops 26 blocks from the cavern ceiling through it into a pool on floor 3. The pool is dug 2 deep into floor 3's plate. Water is placed by hand last.")
    domes["vortex"] = (b, (cx, cz), DINFO["vortex"]["fp"])

    # ---- Fuller sphere on floor 4
    b = Build("cavern-bio-5-fuller", "Fuller sphere (floor 4)")
    cx, cz = DINFO["fuller"]["c"]; y0 = 26
    R = 13; cy = y0 + 9
    f = lambda x, y, z: math.sqrt((x - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2) - R
    for (x, y, z) in shell_cells(f, ((cx - R - 1, y0 + 1, cz - R - 1), (cx + R + 1, cy + R + 1, cz + R + 1)), 1.0):
        b.put(x, y, z, "rib" if merid_rib(x, y, z, cx, cz, 6, 5, y0) else "dglass")
    for z in range(cz - R, cz + R + 1):
        for x in range(cx - R, cx + R + 1):
            d2 = (x - cx) ** 2 + (z - cz) ** 2
            if d2 + (y0 - cy) ** 2 < (R - 0.5) ** 2:
                b.put(x, y0, z, "dirt")
            for dy, rr in ((7, 9), (14, 7)):
                if (rr - 4) ** 2 < d2 < rr ** 2:
                    b.put(x, y0 + dy, z, "glass" if abs(math.sqrt(d2) - (rr - 2)) < 0.5 else "marble")
    b.notes.append("After Buckminster Fuller's Montreal Biosphere: a near-whole sphere with two ring decks inside. Linked to the rain vortex by a glass tube.")
    domes["fuller"] = (b, (cx, cz), DINFO["fuller"]["fp"])
    return domes


# ---------------------------------------------------------------- skywalk tubes
def tube_seg(b, A, C, piers):
    """Straight glass tube; walking floor rises/falls linearly from A to C (x,y,z floor blocks)."""
    (x1, y1, z1), (x2, y2, z2) = A, C
    L = max(1e-6, math.hypot(x2 - x1, z2 - z1))
    ux, uz = (x2 - x1) / L, (z2 - z1) / L
    px, pz = -uz, ux
    n = max(2, int(L * 3))
    stair_face = None
    if y2 != y1:
        # ascending direction is from C to A when A is higher
        dx_, dz_ = (-ux, -uz) if y1 > y2 else (ux, uz)
        stair_face = ("east" if dx_ > 0 else "west") if abs(dx_) >= abs(dz_) else ("south" if dz_ > 0 else "north")
    prev_y = None
    for i in range(n + 1):
        t = i / n
        y = int(round(y1 + (y2 - y1) * t))
        bx, bz = x1 + (x2 - x1) * t, z1 + (z2 - z1) * t
        for s_ in (-1, 0, 1):
            x = int(round(bx + px * s_)); z = int(round(bz + pz * s_))
            key = "glass" if s_ == 0 else "marble"
            if stair_face and y != y1 and y != y2:
                key = "mstair"
            b.put(x, y, z, key, stair_face if key == "mstair" else None, force=False)
            for h in range(1, 4):
                b.cells.pop((x, y + h, z), None) if b.cells.get((x, y + h, z), ("",))[0] in ("glass", "marble", "mstair", "dglass", "rib") else None
        for s_ in (-2, 2):
            x = int(round(bx + px * s_)); z = int(round(bz + pz * s_))
            b.put(x, y, z, "marble", force=False)
            for h in range(1, 4):
                b.put(x, y + h, z, "dglass", force=False)
        for s_ in (-1, 0, 1):
            x = int(round(bx + px * s_)); z = int(round(bz + pz * s_))
            b.put(x, y + 4, z, "rib" if s_ == 0 else "dglass", force=False)
        if i % 30 == 15:
            piers.append((int(round(bx)), y - 1, int(round(bz))))


def tube(b, A, C, upper_r, piers):
    """Level straight out past the upper plate's rim, then a flight of 9 down toward the next
    dome, then level into it."""
    (x1, y1, z1), (x2, y2, z2) = A, C
    ra = math.hypot(x1 - CX, z1 - CZ)
    if ra < upper_r + 1.5:
        f = (upper_r + 1.5) / ra
        P = (int(round(CX + (x1 - CX) * f)), y1, int(round(CZ + (z1 - CZ) * f)))
    else:
        P = A
    L = math.hypot(x2 - P[0], z2 - P[2])
    run = 11
    if L < run + 2:
        raise SystemExit(f"tube {A}->{C} too short after the rim: {L:.1f}")
    ux, uz = (x2 - P[0]) / L, (z2 - P[2]) / L
    Q = (int(round(P[0] + ux * run)), y2, int(round(P[2] + uz * run)))
    if P != A:
        tube_seg(b, A, P, piers)
    tube_seg(b, P, Q, piers)
    tube_seg(b, Q, C, piers)
    return math.hypot(P[0] - x1, P[2] - z1), math.hypot(P[0] - x1, P[2] - z1) + L


# ---------------------------------------------------------------- factory buildings (round 4)
# Real-world models: sawtooth-roof weaving sheds (north-light glazing), Shukhov's hyperboloid lattice
# towers, the Van Nelle / Fagus glass-curtain factories (glass corners, floor slabs showing), and the
# diamond-footprint Gigafactory hall. Each returns [(x, y, z, key)] relative to plate level y.

def bld_sawtooth(cx, cz, hx, hz, H):
    out = []
    Hw = H - 3
    if Hw < 4:
        return out
    x0, x1, z0, z1 = cx - hx, cx + hx, cz - hz, cz + hz
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            p = (z - z0) % 6
            if edge:
                door = (abs(x - cx) <= 1 and z in (z0, z1)) or (abs(z - cz) <= 1 and x in (x0, x1))
                col = ((x - x0) % 4 == 0 if z in (z0, z1) else (z - z0) % 4 == 0) or (x in (x0, x1) and z in (z0, z1))
                for h in range(1, Hw + 1):
                    if door and h <= 3:
                        continue
                    if col or h == 1 or h == Hw:
                        out.append((x, h, z, "marble"))
                    else:
                        out.append((x, h, z, "glass"))
            out.append((x, Hw + 1 + (p * 3) // 6, z, "marble"))
            if p == 5:
                for h in range(Hw + 1, Hw + 1 + 2):
                    out.append((x, h, z, "dglass"))
    return out


def bld_diamond(cx, cz, hx, hz, H):
    out = []
    Rd = min(hx, hz)
    Hw = min(H, 9)
    if Hw < 4:
        return out
    for x in range(cx - Rd, cx + Rd + 1):
        for z in range(cz - Rd, cz + Rd + 1):
            d = abs(x - cx) + abs(z - cz)
            if d > Rd:
                continue
            if d > Rd - 1:
                tip = min(abs(x - cx), abs(z - cz)) <= 1
                for h in range(1, Hw):
                    if tip and h <= 3:
                        continue
                    out.append((x, h, z, "marble" if (h in (1, Hw - 1) or (x + z) % 4 == 0) else "glass"))
            sky = (abs(x - cx) <= 1 or abs(z - cz) <= 1) and d < Rd - 2
            out.append((x, Hw, z, "dglass" if sky else "marble"))
    return out


def bld_tower(cx, cz, hx, hz, H, deck_h=None):
    """Shukhov hyperboloid: two families of straight struts between a wide base ring and a narrower
    top ring, twisted 100 degrees, with ring beams every 7 blocks and a glass tank on top."""
    out = {}
    r0 = min(hx, hz) - 1
    rt = r0 * 0.62
    H = min(H, 40)
    if H < 12:
        return []
    n = 14
    phi = math.radians(100)
    def at(h):
        return h / H
    for sgn in (1, -1):
        for k in range(n):
            th0 = 2 * math.pi * k / n
            th1 = th0 + sgn * phi
            p0 = (cx + r0 * math.cos(th0), cz + r0 * math.sin(th0))
            p1 = (cx + rt * math.cos(th1), cz + rt * math.sin(th1))
            steps = H * 4
            for s_ in range(steps + 1):
                t = s_ / steps
                x = p0[0] + (p1[0] - p0[0]) * t; z = p0[1] + (p1[1] - p0[1]) * t
                out[(int(round(x)), int(round(1 + t * (H - 2))), int(round(z)))] = "marble"
    # radius of the waist at height h: distance of a strut point from the axis
    def rad(h):
        t = (h - 1) / (H - 2)
        th1 = phi
        x = r0 + (rt * math.cos(th1) - r0) * t; z = rt * math.sin(th1) * t
        return math.hypot(x, z)
    for h in list(range(1, H, 7)) + [H - 1]:
        rr = rad(h)
        for x in range(int(cx - rr - 2), int(cx + rr + 3)):
            for z in range(int(cz - rr - 2), int(cz + rr + 3)):
                if abs(math.hypot(x - cx, z - cz) - rr) < 0.6:
                    out[(x, h, z)] = "marble"
    rr = rad(H - 1)
    for x in range(int(cx - rr - 1), int(cx + rr + 2)):
        for z in range(int(cz - rr - 1), int(cz + rr + 2)):
            d = math.hypot(x - cx, z - cz)
            if d < rr - 0.4:
                out[(x, H, z)] = "dglass"
                out[(x, H - 1, z)] = "marble" if d > rr - 1.5 else "dglass"
    if deck_h and 1 < deck_h < H - 1:
        rr = rad(deck_h)
        for x in range(int(cx - rr - 1), int(cx + rr + 2)):
            for z in range(int(cz - rr - 1), int(cz + rr + 2)):
                if math.hypot(x - cx, z - cz) < rr + 0.2 and (x, deck_h, z) not in out:
                    out[(x, deck_h, z)] = "glass"
    return [(x, h, z, k) for (x, h, z), k in out.items()]


def bld_glassblock(cx, cz, hx, hz, H, deck_h=None):
    out = []
    hx, hz = min(hx, 10), min(hz, 7)
    if hz > hx:
        hx, hz = hz, hx
    Hb = min(H, 26)
    Hb -= (Hb - 1) % 5
    if Hb < 6:
        return out
    x0, x1, z0, z1 = cx - hx, cx + hx, cz - hz, cz + hz
    slabs = set(range(5, Hb + 1, 5))
    if deck_h:
        slabs.add(deck_h)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            for h in range(1, Hb + 1):
                if h in slabs:
                    out.append((x, h, z, "marble" if (edge or h == Hb) else ("glass" if (x + z) % 7 == 0 else "marble")))
                elif edge:
                    door = h <= 3 and abs(x - cx) <= 1 and z in (z0, z1)
                    if door:
                        continue
                    col = (not corner) and z in (z0, z1) and (x - x0) % 5 == 0 and x not in (x0, x1)
                    out.append((x, h, z, "marble" if col else "dglass"))
    return out


def bridge(b, A, C, y, gaps=None):
    """3-wide bridge (marble | shale glass | marble) with an edge beam and rail on each side."""
    (x1, z1), (x2, z2) = A, C
    L = max(1e-6, math.hypot(x2 - x1, z2 - z1))
    ux, uz = (x2 - x1) / L, (z2 - z1) / L
    pts = [(x1 + ux * t * 0.25, z1 + uz * t * 0.25) for t in range(int(L * 4) + 1)]
    for o, k, ys in ((0, "glass", (0,)), (1, "marble", (0,)), (-1, "marble", (0,)), (2, "marble", (0, 1)), (-2, "marble", (0, 1))):
        for (bx, bz) in pts:
            x, z = int(round(bx - uz * o)), int(round(bz + ux * o))
            for dy in ys:
                b.put(x, y + dy, z, k, force=False)
    return L


def main():
    summary = {"floors": [], "domes": [], "stairs": [], "tubes": []}
    domes = build_domes()
    # floors
    patterns = {
        "floor-1": ("Big squares, mixed", labels_mixed(0)),
        "floor-2": ("Big squares, mixed", labels_mixed(1)),
        "floor-3": ("Big squares, mixed", labels_mixed(2)),
        "floor-4": ("Big squares, mixed", labels_mixed(3)),
        "floor-5": ("Big squares, mixed", labels_mixed(4)),
    }
    floor_layers = {}
    stairs_all = Build("cavern-stairs", "Stairs between the floors")
    stair_spec = {  # bearings of flights from floor i+1 up to floor i
        0: [-62, 0, 62],
        1: [-80, -30, 28, 78],
        2: [-150, -100, -48, 12, 60, 110, 160],
        3: [-170, -128, -86, -40, 30, 72, 115, 150, 196],
    }
    landings = defaultdict(list)
    stairs_lv = {}
    floor_builds = []
    footprints = defaultdict(list)
    footprints_xy = defaultdict(list)
    for i, pins in stair_spec.items():
        uy, ur = FLOORS[i][1], FLOORS[i][2]
        ly = FLOORS[i + 1][1]
        for bdeg in pins:
            # skip flights that would hit a dome footprint on the lower floor
            out, foot, land, rim, u, p = stair_flight(bdeg, uy, ur, ly)
            bad = False
            for key, (bb, (dx, dz), dr) in domes.items():
                if any(math.hypot(x - dx, z - dz) < dr + 2 for x, z in foot + land):
                    bad = True
            if FLOORS[i][3] and rim[1] > 270:
                bad = True
            if bad:
                continue
            if i not in stairs_lv:
                stairs_lv[i] = Build(f"cavern-stairs-f{i + 2}-to-f{i + 1}", f"Stairs from floor {i + 2} up to floor {i + 1}")
                stairs_lv[i].notes.append("Radial 3-wide flights with marble side walls; facing = direction you walk up.")
            for (x, y, z, k, f) in out:
                stairs_all.put(x, y, z, k, f)
                stairs_lv[i].put(x, y, z, k, f)
            footprints[i + 1] += foot
            landings[i + 1].append((land, rim, u, p))
            summary["stairs"].append({"from": FLOORS[i + 1][0], "to": FLOORS[i][0], "bearing": bdeg,
                                      "top": [rim[0], uy, rim[1]]})
            landings[("rim", i)].append((rim, p))
            footprints_xy[i].append(rim)

    for fi, (fname, y, r, north) in enumerate(FLOORS):
        title, lab = patterns[fname]
        mask = plate_mask(y, r, north)
        g, m = path_from_labels(lab, mask)
        # rim walk: 3-wide ring just inside the plate edge, low marble wall on the edge
        if fi > 0:
            g, m = ring_path(g, m, mask, CX, CZ, r - 2)
        # shaft ring and the N/S spine through the helix doorways (x 223-225)
        g, m = ring_path(g, m, mask, SX, SZ, SHAFT_R + 2)
        g, m = stamp_path_line(g, m, mask, [(224, SZ - SHAFT_R - 1), (224, CZ - r)])
        if not north:
            g, m = stamp_path_line(g, m, mask, [(224, SZ + SHAFT_R + 1), (224, CZ + r)])
        # floor 1 also gets the inner ring as in the uniform reading
        # stair landings: connect each landing outward/inward to the nearest path
        for (land, rim, u, p) in landings.get(fi, []):
            ux, uz = u
            # continue outward from the landing until hitting glass
            sx_, sz_ = land[1]
            pts = [(sx_ - ux * 2, sz_ - uz * 2)]
            k = 0
            while k < 40:
                x, z = int(sx_ + ux * k), int(sz_ + uz * k)
                if not (0 <= x - X0 < N and 0 <= z - Z0 < N) or not mask[z - Z0, x - X0]:
                    break
                if k > 2 and g[z - Z0, x - X0]:
                    break
                k += 1
            pts.append((sx_ + ux * k, sz_ + uz * k))
            g, m = stamp_path_line(g, m, mask, pts)
        # courtyards at a random third of the crossroads: the paths open out into a marble court
        # (square, diamond, or a round garden bed with a low planter ring). No spires.
        import random as _rnd
        crng = _rnd.Random(9011 + fi * 37)
        dirtm = np.zeros_like(mask)
        rbs = []
        for gi in range(-8, 9):
            for gj in range(-8, 9):
                x0_, z0_ = 224 + gi * PITCH, 259 + gj * PITCH
                a_, c_ = z0_ - Z0, x0_ - X0
                if not (0 <= a_ < N and 0 <= c_ < N) or not mask[a_, c_]:
                    continue
                if math.hypot(x0_ - SX, z0_ - SZ) < PLAZA_OUT + 9 or RR[a_, c_] > r - 11:
                    continue
                if any(DINFO.get(k_, {}).get("fi") == fi and dr_ and math.hypot(x0_ - dx_, z0_ - dz_) < dr_ + 10
                       for k_, (bb_, (dx_, dz_), dr_) in domes.items()):
                    continue
                if crng.random() > 0.33:
                    continue
                kind = crng.choice(["square", "diamond", "garden"])
                du, dv = np.abs(XX - x0_), np.abs(ZZ - z0_)
                if kind == "square":
                    R_ = crng.choice([6, 7, 8]); dd = np.maximum(du, dv)
                elif kind == "diamond":
                    R_ = crng.choice([8, 9, 10]); dd = (du + dv)
                else:
                    R_ = crng.choice([5, 6]); dd = np.hypot(du, dv)
                g &= ~(dd < R_ + 1.5)
                m &= ~(dd < R_ + 1.5)
                g |= mask & (np.abs(dd - R_) < 0.5)
                m |= mask & (np.abs(dd - R_) < 1.5) & ~g
                court = mask & (dd < R_ - 0.5)
                if kind == "garden":
                    dirtm |= court & (dd < R_ - 1.5)
                    m |= court & ~(dd < R_ - 1.5)
                else:
                    m |= court
                    if kind == "square":     # glass cross in the middle of square courts
                        g |= court & ((du == 0) | (dv == 0)) & (dd < R_ - 2)
                rbs.append((x0_, z0_, kind, R_))
        # octagon pods get a round shale-glass centre, like the brain-room pods
        for (kind_, gi_, gj_) in SHAPE_LOG.get(fi, []):
            if kind_ == "pod":
                pcx, pcz = 224 + gi_ * PITCH + PITCH / 2 - 0.5, 259 + gj_ * PITCH + PITCH / 2 - 0.5
                g |= mask & (np.hypot(XX - pcx, ZZ - pcz) < 3.6)
        # stair footprints are not pad
        fp = np.zeros_like(mask)
        for (x, z) in footprints.get(fi, []):
            if 0 <= x - X0 < N and 0 <= z - Z0 < N:
                fp[z - Z0, x - X0] = True
        # dome footprints (dome plans own those cells) get a 3-wide ring path round them
        dome_fp = np.zeros_like(mask)
        for key, (bb, (dx, dz), dr) in domes.items():
            dfl = DINFO.get(key, {}).get("fi")
            if dfl != fi or not dr:
                continue
            d = np.hypot(XX - dx, ZZ - dz)
            dome_fp |= d < dr - 3.5
            g = g & ~(d < dr - 0.5)
            m = m & ~(d < dr - 0.5)
            g, m = ring_path(g, m, mask, dx, dz, dr - 2)
        plaza = mask & (SHAFT > SHAFT_R + 2.5) & (SHAFT < PLAZA_OUT + 0.5)
        if fi == 0:   # floor 1: a square terrace round the hole instead of the rose
            CHEB = np.maximum(np.abs(XX - SX), np.abs(ZZ - SZ))
            plaza = mask & (SHAFT > SHAFT_R + 2.5) & (CHEB < PLAZA_OUT + 0.5)
        g &= ~plaza
        m &= ~plaza
        m |= mask & (lab == -7) & ~g & ~plaza & ~dome_fp & ~fp
        g &= ~dirtm
        m &= ~dirtm
        pad = mask & ~g & ~m & ~fp & ~dome_fp & ~plaza & ~dirtm
        # tiny pad scraps become marble
        lab_pad = np.where(pad, lab, -1)
        ids, inv, cnt = np.unique(lab_pad, return_inverse=True, return_counts=True)
        cnt_map = cnt[inv].reshape(lab_pad.shape)
        scrap = pad & (cnt_map < 40)
        m |= scrap
        pad &= ~scrap
        floor_layers[fname] = (mask, g, m, pad, fp, dome_fp)

        bld = Build(f"cavern-{fname}-pads", f"{fname.replace('-', ' ').title()} pads: {title}")
        zi, xi = np.nonzero(mask & ~dome_fp & ~fp)
        for a, c in zip(zi, xi):
            x, z = c + X0, a + Z0
            if plaza[a, c] and fi == 0:
                dx_, dz_ = abs(x - SX), abs(z - SZ)
                ch_ = max(dx_, dz_)
                k = "glass" if (ch_ in (18, PLAZA_OUT) or (dx_ == dz_ and ch_ > 18) or (min(dx_, dz_) == 0 and ch_ < 18)) else "marble"
            elif plaza[a, c]:
                dx_, dz_ = x - SX, z - SZ
                rr_ = math.hypot(dx_, dz_); th_ = math.atan2(dx_, -dz_)
                rel = (rr_ - (SHAFT_R + 3.5)) / (PLAZA_OUT - SHAFT_R - 3)
                petal = 0.12 < rel < 0.92 * abs(math.cos(4 * th_)) ** 4
                ring_ = abs(rr_ - PLAZA_OUT) < 0.5
                k = "glass" if (petal or ring_) else "marble"
            else:
                k = "glass" if g[a, c] else ("marble" if m[a, c] else ("dirt" if dirtm[a, c] else "basalt"))
            bld.put(x, y, z, k)
        # low marble wall on the plate edge and round the shaft (1 high), gaps at stair tops
        edge = mask & ~(np.roll(mask, 1, 0) & np.roll(mask, -1, 0) & np.roll(mask, 1, 1) & np.roll(mask, -1, 1))
        gaps = set()
        for (rim, p) in landings.get(("rim", fi), []):
            for s in (-2, -1, 0, 1, 2):
                for o in (-1, 0, 1):
                    gaps.add((rim[0] + p[0] * s + o * (1 if p[0] == 0 else 0), rim[1] + p[1] * s + o * (1 if p[1] == 0 else 0)))
        zi, xi = np.nonzero(edge & ~dome_fp)
        for a, c in zip(zi, xi):
            x, z = c + X0, a + Z0
            if (x, z) in gaps:
                continue
            if fi == 4 and RR[a, c] > r - 1.5:
                continue   # floor 5's outer plate edge is a 1-block step, no wall
            bld.put(x, y + 1, z, "marble")
        # pad list
        cap = np.where(ZZ <= 274, CEIL_NORTH + 1, CEIL_SOUTH + 1)
        for (_, uy, ur, un) in FLOORS:
            if uy > y:
                cap = np.where(plate_mask(uy, ur, un) & (uy < cap), uy, cap)
        room = cap - y - 1
        structs = defaultdict(int)
        def room_at(x, z):
            a_, c_ = z - Z0, x - X0
            return int(room[a_, c_]) if (0 <= a_ < N and 0 <= c_ < N) else 0
        def on_plate(x, z):
            a_, c_ = z - Z0, x - X0
            return 0 <= a_ < N and 0 <= c_ < N and mask[a_, c_] and not dome_fp[a_, c_] and not fp[a_, c_]
        # 0. courtyards: garden beds get a 1-high marble planter ring; no spires anywhere
        posts = 0
        for (x0_, z0_, kind, R_) in rbs:
            if kind != "garden" or room_at(x0_, z0_) < 3:
                continue
            for zz in range(z0_ - R_, z0_ + R_ + 1):
                for xx in range(x0_ - R_, x0_ + R_ + 1):
                    dd = math.hypot(xx - x0_, zz - z0_)
                    if R_ - 1.5 <= dd < R_ - 0.5 and on_plate(xx, zz):
                        bld.put(xx, y + 1, zz, "marble")
            structs["garden courts"] += 1
        structs["square courts"] = sum(1 for r_ in rbs if r_[2] == "square")
        structs["diamond courts"] = sum(1 for r_ in rbs if r_[2] == "diamond")
        # 2. arches over the spine wherever it crosses a ring line (gateways), 5 wide x 5 high
        if (y == 53 or y == 44) or True:
            crossings = [SZ + PITCH // 2 + PITCH * j for j in range(-8, 8)]
            last = -99
            for z in crossings:
                if z - last < 6 or abs(z - SZ) <= SHAFT_R + 2:
                    continue
                if not (on_plate(222, z) and on_plate(226, z)) or room_at(224, z) < 6:
                    continue
                last = z
                for yy in range(y + 1, y + 5):
                    bld.put(222, yy, z, "marble"); bld.put(226, yy, z, "marble")
                for xx in range(222, 227):
                    bld.put(xx, y + 5, z, "marble")
                bld.put(223, y + 4, z, "marble"); bld.put(225, y + 4, z, "marble")
                structs["arches"] += 1
        # 3. rim balconies: half-round glass-floored lookouts hanging off the plate edge, 8-fold
        if fi < 4:
            for q in range(16):
                ang = math.radians(11.25 + 22.5 * q)
                bx = CX + (r + 0.5) * math.sin(ang); bz = CZ - (r + 0.5) * math.cos(ang)
                ix, iz = int(round(bx)), int(round(bz))
                if not on_plate(int(round(CX + (r - 2) * math.sin(ang))), int(round(CZ - (r - 2) * math.cos(ang)))):
                    continue
                if any(math.hypot(ix - sx_, iz - sz_) < 8 for (sx_, sz_) in footprints_xy.get(fi, [])):
                    continue
                ux_, uz_ = math.sin(ang), -math.cos(ang)
                cells_ = []
                for zz in range(iz - 6, iz + 7):
                    for xx in range(ix - 6, ix + 7):
                        dd = math.hypot(xx - bx, zz - bz)
                        out_ = (xx - CX) * ux_ + (zz - CZ) * uz_ > r + 0.5
                        if dd < 5.5 and out_ and not on_plate(xx, zz):
                            cells_.append((xx, zz, dd))
                if len(cells_) < 20:
                    continue
                for (xx, zz, dd) in cells_:
                    bld.put(xx, y, zz, "marble" if dd > 4.5 else "glass")
                    if dd > 4.5:
                        bld.put(xx, y + 1, zz, "marble")
                structs["balconies"] += 1
        doc_structs = dict(structs)
        lab_pad = np.where(pad, lab, -1)
        pads = []
        for lv in np.unique(lab_pad):
            if lv == -1:
                continue
            zz, xx = np.nonzero(lab_pad == lv)
            if len(zz) < 24:
                continue
            pads.append({"cells": int(len(zz)), "min": [int(xx.min() + X0), int(zz.min() + Z0)],
                         "max": [int(xx.max() + X0), int(zz.max() + Z0)],
                         "headroom": int(room[zz, xx].min()), "headroom_max": int(room[zz, xx].max())})
        pads.sort(key=lambda p: (p["min"][1], p["min"][0]))
        for n_, p in enumerate(pads, 1):
            p["id"] = f"{fname[-1]}-{n_:03d}"
        # ---- factory buildings sprinkled on pads, rising into the open space where there is room
        import random as _rnd
        brng = _rnd.Random(5150 + fi * 13)
        n_ = fname[-1]
        bl = Build(f"cavern-f{n_}-5-buildings", f"Floor {n_} layer 5: factory buildings on the pads")
        bl.notes.append("Shells only, standing on their pad: sawtooth hall (north-light roof), diamond hall (Gigafactory footprint, glass skylight cross), Shukhov lattice tower (glass tank on top), glass-curtain block (Van Nelle / Fagus: glass corners, floor slabs every 5). Doors 3 wide.")
        uy_ = FLOORS[fi - 1][1] if fi > 0 else None
        ur_ = FLOORS[fi - 1][2] if fi > 0 else None
        placed_b = []
        bcount = defaultdict(int)
        order_ = list(range(len(pads))); brng.shuffle(order_)
        order_.sort(key=lambda q: pads[q]["headroom"] < 22)   # tall spaces first
        lvs = [lv for lv in np.unique(lab_pad) if lv != -1]
        for pi in order_:
            p = pads[pi]
            w_, h_ = p["max"][0] - p["min"][0] + 1, p["max"][1] - p["min"][1] + 1
            if min(w_, h_) < 20 or p["cells"] < 380 or brng.random() > (0.7 if p["headroom"] >= 22 else 0.2):
                continue
            cx_, cz_ = (p["min"][0] + p["max"][0]) // 2, (p["min"][1] + p["max"][1]) // 2
            if any(math.hypot(cx_ - a_, cz_ - b_) < 36 for a_, b_ in placed_b):
                continue
            a0, c0 = cz_ - Z0, cx_ - X0
            lvp = lab_pad[a0, c0]
            if lvp == -1:
                continue
            pm = lab_pad == lvp
            rm_ = p["headroom"]
            hx_, hz_ = w_ // 2 - 1, h_ // 2 - 1
            tall_ok = rm_ >= 22
            kinds = (["tower", "glassblock"] if tall_ok else []) + (["sawtooth", "diamond"] if rm_ >= 7 else [])
            if not kinds:
                continue
            kind = brng.choice(kinds) if not tall_ok else brng.choice(["tower", "tower", "glassblock", "glassblock", "sawtooth"])
            H_ = rm_ - 1 if kind in ("tower", "glassblock") else min(rm_ - 1, 13)
            deck = None
            near_rim = fi > 0 and RR[a0, c0] > ur_ + 2 and RR[a0, c0] - ur_ < 28 and (not FLOORS[fi - 1][3] or cz_ < 262)
            if kind in ("tower", "glassblock") and near_rim and uy_ - y + 3 <= H_:
                deck = uy_ - y
            gen_ = {"sawtooth": bld_sawtooth, "diamond": bld_diamond, "tower": bld_tower, "glassblock": bld_glassblock}[kind]
            cells_ = gen_(cx_, cz_, hx_, hz_, H_, deck) if kind in ("tower", "glassblock") else gen_(cx_, cz_, hx_, hz_, H_)
            ok_ = []
            for (x, h, z, k) in cells_:
                a_, c_ = z - Z0, x - X0
                if not (0 <= a_ < N and 0 <= c_ < N) or not pm[a_, c_] or h >= room[a_, c_]:
                    continue
                if 45 <= y + h <= 61 and 251 <= x <= 294 and 233 <= z <= 274:
                    continue
                if (x, y + h, z) in bld.cells:
                    continue
                ok_.append((x, y + h, z, k))
            if len(ok_) < 60:
                continue
            for (x, yy, z, k) in ok_:
                bl.put(x, yy, z, k)
            placed_b.append((cx_, cz_))
            bcount[kind] += 1
            p["building"] = kind
            if deck:
                # skybridge from the deck straight in to the upper floor's rim
                ux_, uz_ = (SX - cx_), (SZ - cz_)
                L_ = math.hypot(ux_, uz_); ux_ /= L_; uz_ /= L_
                rr0 = min(hx_, hz_) - 2
                start = (cx_ + ux_ * rr0, cz_ + uz_ * rr0)
                um = plate_mask(uy_, ur_, FLOORS[fi - 1][3])
                t_ = rr0
                while t_ < 40:
                    bx_, bz_ = int(round(cx_ + ux_ * t_)), int(round(cz_ + uz_ * t_))
                    if um[bz_ - Z0, bx_ - X0]:
                        break
                    t_ += 0.5
                end = (cx_ + ux_ * (t_ - 0.5), cz_ + uz_ * (t_ - 0.5))
                if t_ < 40:
                    SKY_BRIDGES.append((start, end, uy_, (cx_ + ux_ * t_, cz_ + uz_ * t_)))
        structs.update({f"{k} buildings": v for k, v in bcount.items()})
        doc_structs = dict(structs)
        bld.notes.append(f"{title}. Pads are basalt bricks, paths 3 wide (marble | shale glass | marble), 1-high marble wall on the plate edge and round the shaft, roundabouts at the crossroads (obelisk courts and garden circles, alternating) with the paths curving round them, marble arches over the spine halfway between crossroads.")
        # split the floor into 4 layer plans that stack without overlapping (each can be edited and
        # regenerated alone): 1 pads (basalt), 2 paths (glass + marble + garden dirt on the plate),
        # 3 plaza (rose window round the hole), 4 features (everything above the plate + balconies)
        n_ = fname[-1]
        layers = {
            "pads": Build(f"cavern-f{n_}-1-pads", f"Floor {n_} layer 1: basalt pads (big squares)"),
            "paths": Build(f"cavern-f{n_}-2-paths", f"Floor {n_} layer 2: paths, roundabout courts, garden beds"),
            "plaza": Build(f"cavern-f{n_}-3-plaza", f"Floor {n_} layer 3: rose-window plaza round the hole"),
            "features": Build(f"cavern-f{n_}-4-features", f"Floor {n_} layer 4: rim wall, garden planters, arches, balconies"),
            "buildings": bl,
        }
        for (x, yy, z), (k, f) in bld.cells.items():
            a_, c_ = z - Z0, x - X0
            onp = yy == y and 0 <= a_ < N and 0 <= c_ < N and mask[a_, c_]
            if onp and plaza[a_, c_]:
                L_ = "plaza"
            elif onp and k == "basalt":
                L_ = "pads"
            elif onp:
                L_ = "paths"
            else:
                L_ = "features"
            layers[L_].cells[(x, yy, z)] = (k, f)
        layers["pads"].notes.append(f"Plate y {y}. 1 block thick basalt bricks; pad ids and headroom in padlists/{fname}.json.")
        layers["paths"].notes.append("3-wide paths (marble | shale glass | marble) on the 30-block grid, curving round each roundabout; garden beds are dirt.")
        layers["plaza"].notes.append("Rose window: shale glass petals in marble, r 16-24 round the hole.")
        layers["features"].notes.append("Sits on top of layers 1-3: rim wall, obelisks, garden planters, spine arches, rim balconies.")
        floor_builds.append((fname, layers))
        layer_info = []
        doc = {"counts": {}}
        floor_layers[fname] += (pads,)
        summary["floors"].append({"name": fname, "plan": f"cavern-f{n_}-*", "pattern": title, "y": y, "radius": r,
                                  "cells": len(bld.cells), "counts": doc["counts"], "pads": len(pads),
                                  "pad_sizes": sorted([p["cells"] for p in pads])[::-1][:5],
                                  "posts": posts, "structures": doc_structs, "layers": layer_info})
        with open(f"{OUT}/padlists/{fname}.json", "w") as f:
            json.dump(pads, f)

    sc_ = defaultdict(int)
    for i in sorted(stairs_lv):
        for k, v in stairs_lv[i].dump()["counts"].items():
            sc_[k] += v
    summary["stairs_counts"] = dict(sc_)
    summary["stair_plans"] = [stairs_lv[i].name for i in sorted(stairs_lv)]

    # skywalk tubes between domes (cascade)
    tb = Build("cavern-bio-skywalks", "Glass skywalks between the biospheres")
    tb.notes_piers = []
    tb.notes.append("Four glass tubes: level while over the upper floor, then a 9-step flight past its rim, then level into the next dome. Marble piers hold them up.")
    def edge_point(key, toward, extra=0):
        dx, dz = DINFO[key]["c"]
        tx, tz = toward
        L = math.hypot(tx - dx, tz - dz)
        rr = DINFO[key]["door"] + extra
        return (int(round(dx + (tx - dx) / L * rr)), DINFO[key]["y"], int(round(dz + (tz - dz) / L * rr)))
    def dig_tube(A, C):
        """Level tube through rock at base level: also marks its inside as air."""
        tube_seg(tb, A, C, tb.notes_piers)
        (x1, y1, z1), (x2, y2, z2) = A, C
        L = max(1e-6, math.hypot(x2 - x1, z2 - z1))
        ux, uz = (x2 - x1) / L, (z2 - z1) / L
        for i in range(int(L * 3) + 1):
            t = i / max(1, int(L * 3))
            bx, bz = x1 + (x2 - x1) * t, z1 + (z2 - z1) * t
            for s_ in (-1, 0, 1):
                for h in range(1, 4):
                    tb.put(int(round(bx - uz * s_)), y1 + h, int(round(bz + ux * s_)), "air", force=False)
    # base level, as drawn on Dec 10: A <-> B, B <-> tree dome, tree dome <-> greenhouse, tree dome -> north artery
    base_links = [("eden", "spheres"), ("spheres", "cloud"), ("cloud", "ziggurat")]
    for a_, c_ in base_links:
        A = edge_point(a_, DINFO[c_]["c"], -1); C = edge_point(c_, DINFO[a_]["c"], -1)
        dig_tube(A, C)
        summary["tubes"].append({"from": a_, "to": c_, "start": A, "end": C, "length": round(math.hypot(C[0] - A[0], C[2] - A[2])), "drop": 0})
    dig_tube((268, BASE_Y, 286), (268, BASE_Y, 292))
    summary["tubes"].append({"from": "cloud", "to": "north artery", "start": [268, BASE_Y, 286], "end": [268, BASE_Y, 292], "length": 6, "drop": 0})
    # down in the cavern: rain vortex (floor 3) -> Fuller sphere (floor 4)
    for a_, c_ in [("vortex", "fuller")]:
        A = edge_point(a_, DINFO[c_]["c"]); C = edge_point(c_, DINFO[a_]["c"])
        t_out, L = tube(tb, A, C, FLOORS[DINFO[a_]["fi"]][2], tb.notes_piers)
        summary["tubes"].append({"from": a_, "to": c_, "start": A, "end": C,
                                 "length": round(L), "drop": A[1] - C[1], "flight_starts": t_out})
    # doorways: clear dome glass where the tube meets it
    for key, (bb, (dx, dz), dr) in domes.items():
        for (x, y, z) in list(bb.cells):
            if (x, y, z) in tb.cells and tb.cells[(x, y, z)][0] in ("glass", "marble") and False:
                pass
    # piers
    for (x, y, z) in tb.notes_piers:
        # find the plate below
        for fname, fy_, fr, north in FLOORS:
            if fy_ < y and math.hypot(x - CX, z - CZ) <= fr and not (north and z > 273):
                for yy in range(fy_ + 1, y + 1):
                    tb.put(x, yy, z, "marble", force=False)
                break
    # cut doorways through dome shells where tubes enter (3 wide, 3 high)
    for key, (bb, (dx, dz), dr) in domes.items():
        for (x, y, z), (k, f) in list(tb.cells.items()):
            if (x, y, z) in bb.cells and k in ("glass", "marble"):
                for h in range(1, 4):
                    if (x, y + h, z) in bb.cells:
                        bb.cells[(x, y + h, z)] = ("air", None)
    tdoc = tb.dump()
    summary["tube_counts"] = tdoc["counts"]

    for key, (bb, (dx, dz), dr) in domes.items():
        info = DINFO.get(key)
        fy_ = info["y"] if info else None
        if not info or info["fi"] is None or key == "spiral":
            dr = 0
        for z in range(int(dz - dr), int(dz + dr) + 1):
            for x in range(int(dx - dr), int(dx + dr) + 1):
                if math.hypot(x - dx, z - dz) < dr - 3.5 and (x, fy_, z) not in bb.cells:
                    covered = any((x, yy, z) in bb.cells for yy in range(fy_ + 1, fy_ + 40))
                    bb.put(x, fy_, z, "dirt" if covered else "basalt")
        d = bb.dump()
        info = DINFO.get(key, {"title": bb.title, "fi": None, "y": 50})
        summary["domes"].append({"key": key, "title": info["title"], "plan": bb.name,
                                 "floor": FLOORS[info["fi"]][0] if info["fi"] is not None else f"base level y {info['y']}",
                                 "centre": [dx, info["y"], dz], "box": d["box"], "counts": d["counts"],
                                 "cells": len(bb.cells), "notes": bb.notes})
    # ---- floating platforms over the open ring between each floor and the one above, joined by
    # skybridges to the upper rim and to each other; plus the bridges from the tall buildings
    import random as _rnd
    fl = Build("cavern-floating", "Floating platforms and skybridges")
    fl.notes.append("Hexagon platforms hanging in the open air over the floor below, level with the floor above, each tied to that floor's rim by a 3-wide bridge; neighbours are linked. Tall buildings that pass a rim get a bridge from a deck inside them. Rim wall cut where a bridge lands.")
    occupied = set(tb.cells) | set(stairs_all.cells)
    for key, (bb, _c, _r) in domes.items():
        occupied |= set(bb.cells)
    for _f, layers in floor_builds:
        for lb in layers.values():
            occupied |= set(lb.cells)
    gaps = set()
    def rim_gap(px, pz, y_, ux_, uz_):
        for t in (0, 1, 2):
            for o in (-2, -1, 0, 1, 2):
                gx, gz = int(round(px + ux_ * t - uz_ * o)), int(round(pz + uz_ * t + ux_ * o))
                gaps.add((gx, y_ + 1, gz))
    for (A, C, uy_, land) in SKY_BRIDGES:
        bridge(fl, A, C, uy_)
        L_ = math.hypot(C[0] - A[0], C[1] - A[1])
        rim_gap(land[0], land[1], uy_, (C[0] - A[0]) / L_, (C[1] - A[1]) / L_)
    nplat = 0
    for fi in range(1, 5):
        uy_, ur_, un_ = FLOORS[fi - 1][1], FLOORS[fi - 1][2], FLOORS[fi - 1][3]
        ly_, lr_, ln_ = FLOORS[fi][1], FLOORS[fi][2], FLOORS[fi][3]
        um = plate_mask(uy_, ur_, un_)
        prng = _rnd.Random(880 + fi)
        angs = [k * 22.5 for k in range(16)]
        prng.shuffle(angs)
        made = []
        for ang in angs:
            if len(made) >= 2 + fi:
                break
            rp = ur_ + prng.choice([13, 15, 17])
            if rp > lr_ - 7:
                DBG.append((fi, ang, "rp")); continue
            a = math.radians(ang)
            px, pz = CX + rp * math.sin(a), CZ - rp * math.cos(a)
            hr = prng.choice([6, 7])
            cells_ = []
            for x in range(int(px - hr - 1), int(px + hr + 2)):
                for z in range(int(pz - hr - 1), int(pz + hr + 2)):
                    dx, dz = abs(x - px), abs(z - pz)
                    if dz <= hr * 0.866 and dx * 0.866 + dz * 0.5 <= hr * 0.866:
                        cells_.append((x, z, max(dz / 0.866, (dx * 0.866 + dz * 0.5) / 0.866 * 1.0)))
            bad = False
            for (x, z, d) in cells_:
                if ceiling(z) < uy_ + 5 or um[z - Z0, x - X0] or in_reactor(x, uy_, z):
                    bad = "ceil/plate"; break
                if 251 <= x <= 294 and 233 <= z <= 274 and uy_ >= 45:
                    bad = "rock"; break
                if any((x, yy, z) in occupied for yy in range(uy_ - 3, uy_ + 6)):
                    bad = ("occ", x, z, [yy for yy in range(uy_-3,uy_+6) if (x,yy,z) in occupied]); break
            if bad or any(math.hypot(px - mx, pz - mz) < 2 * hr + 8 for mx, mz, _ in made):
                DBG.append((fi, ang, "bad", bad)); continue
            # bridge path to the rim must be clear too
            ux_, uz_ = -math.sin(a), math.cos(a)
            t_ = hr - 1
            path_ok = True
            while t_ < 40:
                bx_, bz_ = int(round(px + ux_ * t_)), int(round(pz + uz_ * t_))
                if um[bz_ - Z0, bx_ - X0]:
                    break
                if any((bx_ + o, yy, bz_ + o2) in occupied and not um[bz_ + o2 - Z0, bx_ + o - X0]
                       for o in (-2, 0, 2) for o2 in (-2, 0, 2) for yy in range(uy_ - 1, uy_ + 3)):
                    path_ok = False; break
                t_ += 0.5
            if not path_ok or t_ >= 40:
                DBG.append((fi, ang, "path", t_)); continue
            kind = prng.choice(["lookout", "pavilion", "garden"])
            room_up = min(ceiling(z) for (x, z, d) in cells_) - uy_
            if kind == "pavilion" and room_up < 8:
                kind = "lookout"
            for (x, z, d) in cells_:
                if d > hr - 1:
                    fl.put(x, uy_, z, "marble"); fl.put(x, uy_ + 1, z, "marble")
                elif kind == "garden" and d < hr - 2.5:
                    fl.put(x, uy_, z, "dirt")
                else:
                    fl.put(x, uy_, z, "glass" if (d < 2.2 or abs(d - (hr - 2.5)) < 0.5) else "marble")
                fl.put(x, uy_ - 1, z, "marble") if d < 1.5 else None   # hanging boss under the centre
            if kind == "pavilion":
                for q in range(6):
                    qa = math.radians(60 * q + 30)
                    qx, qz = int(round(px + (hr - 2.5) * math.cos(qa))), int(round(pz + (hr - 2.5) * math.sin(qa)))
                    for h in range(1, 5):
                        fl.put(qx, uy_ + h, qz, "marble")
                for (x, z, d) in cells_:
                    if d <= hr - 1.5:
                        fl.put(x, uy_ + 5, z, "dglass" if d < hr - 2.5 else "marble")
            # bridge to the rim (cuts the platform rail and the rim wall where it lands)
            start = (px + ux_ * (hr - 1.5), pz + uz_ * (hr - 1.5))
            end = (px + ux_ * (t_ - 0.5), pz + uz_ * (t_ - 0.5))
            for tt in range(int(hr) - 2, int(hr) + 1):
                for o in (-1, 0, 1):
                    fl.cells.pop((int(round(px + ux_ * tt - uz_ * o)), uy_ + 1, int(round(pz + uz_ * tt + ux_ * o))), None)
            bridge(fl, start, end, uy_)
            rim_gap(px + ux_ * t_, pz + uz_ * t_, uy_, ux_, uz_)
            made.append((px, pz, hr))
            nplat += 1
            summary.setdefault("floating", []).append({"over": FLOORS[fi][0], "level_with": FLOORS[fi - 1][0],
                                                       "centre": [round(px), uy_, round(pz)], "kind": kind})
        # link neighbouring platforms on the same ring
        made.sort(key=lambda m: math.atan2(m[0] - CX, -(m[1] - CZ)))
        for (p1, p2) in zip(made, made[1:]):
            dd = math.hypot(p1[0] - p2[0], p1[1] - p2[1])
            if dd > 46:
                continue
            ux_, uz_ = (p2[0] - p1[0]) / dd, (p2[1] - p1[1]) / dd
            A = (p1[0] + ux_ * (p1[2] - 1.5), p1[1] + uz_ * (p1[2] - 1.5)); C = (p2[0] - ux_ * (p2[2] - 1.5), p2[1] - uz_ * (p2[2] - 1.5))
            midok = True
            L_ = math.hypot(C[0] - A[0], C[1] - A[1])
            for s_ in range(int(L_) + 1):
                bx_, bz_ = int(round(A[0] + ux_ * s_)), int(round(A[1] + uz_ * s_))
                if um[bz_ - Z0, bx_ - X0] or any((bx_, yy, bz_) in occupied for yy in range(uy_ - 1, uy_ + 3)):
                    midok = False; break
            if not midok:
                continue
            for P_, sg in ((p1, 1), (p2, -1)):
                for tt in range(int(P_[2]) - 2, int(P_[2]) + 1):
                    for o in (-1, 0, 1):
                        fl.cells.pop((int(round(P_[0] + sg * ux_ * tt - uz_ * o)), uy_ + 1, int(round(P_[1] + sg * uz_ * tt + ux_ * o))), None)
            bridge(fl, A, C, uy_)
            summary.setdefault("floating_links", []).append([round(p1[0]), round(p1[1]), round(p2[0]), round(p2[1])])
    summary["floating_count"] = nplat
    # bridges replace bits of rim wall and balcony rail where they land
    for (x, y_, z) in list(gaps):
        if (x, y_, z) in fl.cells and fl.cells[(x, y_, z)][0] == "marble" and (x, y_ - 1, z) not in fl.cells:
            pass
    for c in [c for c in fl.cells if c in stairs_all.cells or c in tb.cells or any(c in bb.cells for bb, _c, _r in domes.values())]:
        del fl.cells[c]
    fdoc = fl.dump()
    summary["floating_counts"] = fdoc["counts"]

    # floor layers yield to the domes, stairs, skywalks and floating bridges (those plans own their cells), then dump
    taken = set(tb.cells) | set(stairs_all.cells) | set(fl.cells) | gaps
    for key, (bb, _c, _r) in domes.items():
        taken |= set(bb.cells)
    for fname, layers in floor_builds:
        fs = next(f for f in summary["floors"] if f["name"] == fname)
        counts_ = defaultdict(int)
        for L_, lb in layers.items():
            for c in [c for c in lb.cells if c in taken]:
                del lb.cells[c]
            if not lb.cells:
                continue
            d_ = lb.dump()
            for k, v in d_["counts"].items():
                counts_[k] += v
            fs["layers"].append({"layer": L_, "plan": lb.name, "cells": len(lb.cells), "counts": d_["counts"]})
        fs["counts"] = dict(counts_)
        fs["cells"] = sum(counts_.values())

    # ---- checks: nothing cuts an upper plate, pokes into the ceiling, the shaft or another dome
    problems = []
    masks = {fy_: plate_mask(fy_, fr_, fn_) for (_, fy_, fr_, fn_) in FLOORS}
    owned = {}
    for key, (bb, (dx, dz), dr) in list(domes.items()) + [("skywalks", (tb, (0, 0), 0)), ("stairs", (stairs_all, (0, 0), 0))]:
        own_y = DINFO[key]["y"] if key in DINFO else None
        for (x, y, z), (k, f) in bb.cells.items():
            if k == "air":
                continue
            if y in masks and y != own_y and masks[y][z - Z0, x - X0] if (0 <= z - Z0 < N and 0 <= x - X0 < N) else False:
                if key != "skywalks" or k not in ("marble", "glass"):
                    problems.append((key, "cuts plate y%d" % y, (x, y, z)))
            base_level = key in DINFO and DINFO[key]["fi"] is None or key in ("circles", "spiral", "skywalks")
            if y > ceiling(z) and not base_level and not (key == "vortex" and y == CEIL_NORTH + 1):
                problems.append((key, "above the ceiling", (x, y, z)))
            if in_reactor(x, y, z):
                problems.append((key, "in the reactor zone", (x, y, z)))
            if math.hypot(x - SX, z - SZ) <= SHAFT_R:
                problems.append((key, "in the shaft", (x, y, z)))
            if key not in ("skywalks",):
                if (x, y, z) in owned and owned[(x, y, z)] != key:
                    problems.append((key, "overlaps " + owned[(x, y, z)], (x, y, z)))
                owned[(x, y, z)] = key
    byk = defaultdict(list)
    for p in problems:
        byk[(p[0], p[1])].append(p[2])
    summary["problems"] = {f"{a}: {b}": {"count": len(v), "first": v[:3]} for (a, b), v in byk.items()}
    print("PROBLEMS", json.dumps(summary["problems"], indent=0))
    with open(f"{OUT}/summary.json", "w") as f:
        json.dump(summary, f, indent=1)
    np.savez_compressed(f"{OUT}/layers.npz", **{f"{k}_{n}": v for k, vals in floor_layers.items() for n, v in zip(("mask", "g", "m", "pad", "fp", "dome"), vals[:6])})
    print(json.dumps({k: v for k, v in summary.items() if k in ("floors", "stairs_counts", "tube_counts")}, indent=1))
    print(len(summary["stairs"]), "flights;", [(d["key"], d["cells"], d["box"]) for d in summary["domes"]])


if __name__ == "__main__":
    main()
