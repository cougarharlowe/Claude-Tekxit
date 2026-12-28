"""The cavern as it stands in the saved world, plus the design grid everything is written into."""
import json, math, os, sys
from collections import defaultdict
import numpy as np
from scipy import ndimage as nd
import world as W
from pal import PAL
from lib import OWD, D, ow, col, glob

X0, Z0, Y0 = 26, 76, 10
N, NY = 391, 83
CX, CZ, SX, SZ = 221, 271, 225, 259
FL = {1: (53, 37), 2: (44, 68), 3: (35, 99), 4: (26, 130), 5: (17, 190)}
PAVED5 = 161
S = (slice(Y0, Y0 + NY), slice(Z0, Z0 + N), slice(X0, X0 + N))
nat, other, fluid, water, torch, basalt, soft = (getattr(W, k)[S] for k in ("NAT", "OTHER", "FLUID", "WATER", "TORCH", "BASALT", "SOFT"))
# leaves, logs and flowers lying about on the lower floors grew there; they count as loose, not as his builds
_LOOSE = ["minecraft:leaves", "minecraft:log", "botania:mushroom", "dungeontactics:flower_cinder"]
loose = np.isin(W.name[W.ID[S]].astype(str), _LOOSE) & (np.arange(Y0, Y0 + NY)[:, None, None] <= 45)
nat = nat | loose; other = other & ~loose
solid_now = nat | other | basalt
te = np.zeros_like(nat)
for (x, y, z) in W.TE:
    if X0 <= x < X0 + N and Z0 <= z < Z0 + N and Y0 <= y < Y0 + NY:
        te[y - Y0, z - Z0, x - X0] = True
ZZ, XX = np.mgrid[Z0:Z0 + N, X0:X0 + N]
RR = np.hypot(XX - CX, ZZ - CZ)
SH = np.hypot(XX - SX, ZZ - SZ)
YY = np.arange(Y0, Y0 + NY)[:, None, None]


def box3(x0, x1, y0, y1, z0, z1):
    m = np.zeros((NY, N, N), bool)
    m[max(0, y0 - Y0):y1 - Y0 + 1, max(0, z0 - Z0):z1 - Z0 + 1, max(0, x0 - X0):x1 - X0 + 1] = True
    return m


keep = other | te
WF = box3(210, 242, 28, 70, 158, 192)                  # the waterfall and the stone round it
keep |= WF
pondw = nd.binary_dilation(water & box3(222, 262, 55, 64, 266, 318), iterations=3)   # his pond: the rock within 3 of its water stays
keep |= pondw & solid_now & (YY >= 56)
keep |= box3(223, 247, 57, 62, 269, 305) | box3(223, 244, 63, 83, 269, 305)   # IC2 reactor and pond
keep |= box3(223, 257, 45, 52, 269, 305) & nat         # rock under the pond, below floor 1
keep |= box3(226, 272, 45, 52, 276, 317) & nat
keep |= box3(227, 239, 45, 52, 305, 327)               # turtle shaft landing (floor 1 passes over it)
keep |= box3(227, 239, 54, 56, 309, 327)
keep |= np.broadcast_to(SH <= 13.5, (NY, N, N))        # the round stair
real_water = nd.binary_opening(water, iterations=1)    # lakes and sea, not single leaks
near_water = nd.binary_dilation(real_water & (YY >= 22), iterations=3) & solid_now
stray = (other & ~te)                                  # placed blocks that are not machines: never overwritten, but a building may stand round one
hard = keep & ~stray
danger = keep | near_water | (real_water & (YY >= 22))
open_now = ~solid_now


class Design:
    def __init__(self):
        self.V = np.zeros((NY, N, N), np.uint16)       # palette index, 0 = leave as it is
        self.P = np.zeros((NY, N, N), np.uint16)       # plan index
        self.F = np.zeros((NY, N, N), np.uint8)        # stair facing 1 N 2 S 3 E 4 W
        self.pal = ["-"] + [k for k in PAL]
        self.info = {k: PAL[k] for k in PAL}
        self.ix = {k: i for i, k in enumerate(self.pal)}
        self.plans = ["-"]; self.meta = {}
        self.log = []

    def key(self, k):
        if k not in self.ix:
            _, name, meta = k.split("|")
            c = col(name, int(meta))
            kind = 1 if "glass" in name else 2 if name.split(":")[1] in ("sea_lantern", "glowstone") else 0
            self.info[k] = (name, int(meta), c, kind, name.split(":")[1].replace("_", " "))
            self.ix[k] = len(self.pal); self.pal.append(k)
        return self.ix[k]

    def plan(self, name, title="", **m):
        if name not in self.plans:
            self.plans.append(name); self.meta[name] = dict(title=title, **m)
        return self.plans.index(name)

    def put(self, p, x, y, z, k, f=0, over=False):
        i, j, l = y - Y0, z - Z0, x - X0
        if not (0 <= i < NY and 0 <= j < N and 0 <= l < N) or keep[i, j, l]:
            return False
        if self.V[i, j, l] and not over:
            return False
        if k != "air" and near_water[i, j, l]:
            return False
        self.V[i, j, l] = self.key(k); self.P[i, j, l] = p; self.F[i, j, l] = f
        return True


FC = {"north": 1, "south": 2, "east": 3, "west": 4, None: 0}
TURNF = [0, 3, 4, 2, 1]                                # quarter turn: north->east, south->west, east->south, west->north

# ---------------------------------------------------------------- library buildings
MODS = {}
import csv
for r in csv.DictReader(open(D + "schematics/Reference/Equipment.csv", encoding="utf-8-sig")):
    MODS.setdefault(r["Design"], r["Mod"].replace("\u00e2\u20ac\u2122", "'"))
KIND = {1: "F", 3: "F", 5: "F", 6: "I", 8: "I", 11: "T", 12: "I", 13: "T", 15: "F", 18: "F", 20: "F", 22: "I", 23: "T", 24: "F", 29: "T", 32: "F"}
FLUSH = {5: -1, 6: 2, 8: 2, 12: 5, 15: 13, 22: 3, 32: 9}   # layer that becomes the floor (level with the plate)
PADW = {"arc-foundry": ("Arc Foundry", "smelting"), "trident-works": ("Trident Works", "assembly"),
        "split-refinery": ("Split Refinery", "BuildCraft oil"), "seed-vault": ("Seed Vault", "plants")}


class Lib:
    def __init__(self, n):
        if isinstance(n, int):
            f = [q for q in glob.glob(OWD + "*.pbs") if f"ow-{n:02d}-" in q][0]
            self.slug = os.path.basename(f)[:-4]
            self.name = self.slug[6:].replace("-", " ").title(); self.mod = MODS.get(self.slug, "")
            self.fl = FLUSH.get(n, 0); self.n = n
        else:
            f = D + f"projectbench/surveys/{n}.pbs"; self.slug = n
            self.name, self.mod = PADW[n]; self.fl = -1; self.n = 0
        a, p, o = ow(f)
        self.pal = [None if q[0] in ("minecraft:structure_void", "minecraft:air") else f"lib|{q[0]}|{q[1]}" for q in p]
        self.a = a

    def turned(self, q):
        a = self.a
        for _ in range(q % 4):
            a = np.rot90(a, -1, axes=(1, 2))           # clockwise seen from above
        return a


def solid_of(b, a):
    return np.array([k is not None for k in b.pal])[a]


def try_fit(vol, x, y, z, block, soft_cost, claim, foot, lim=None):
    """vol: bool [h,z,x] filled columns; (x,y,z) = low corner. Returns cost or None."""
    H, Zs, Xs = vol.shape
    i, j, l = y - Y0, z - Z0, x - X0
    if i < 0 or j < 0 or l < 0 or i + H > NY or j + Zs > N or l + Xs > N:
        return None
    if (claim[j:j + Zs, l:l + Xs] & foot).any():
        return None
    if (block[i:i + H, j:j + Zs, l:l + Xs] & vol).any():
        return None
    return float(soft_cost[i:i + H, j:j + Zs, l:l + Xs][vol].sum())


def columns(s):
    """Fill every column from its lowest to its highest block."""
    up = np.maximum.accumulate(s, 0); dn = np.maximum.accumulate(s[::-1], 0)[::-1]
    return up & dn
