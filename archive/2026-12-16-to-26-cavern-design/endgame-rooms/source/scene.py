"""Turn a Room into voxels with real shapes (stairs, slabs, rods, bars...) for the path tracer and the 3D page."""
import json, math, os, struct, subprocess, sys
import numpy as np
from PIL import Image
from kit import *
import machines

SOLID = {"s", "l", "leaf", "hatch", "ctrl"}
GLASS = {"g", "e", "water"}
P16 = 1 / 16.0
SPECIAL = {"M|ic2:blockutility@2": (.07, .22, 0)}


def lin(c): return tuple(((v / 255.0) / 12.92) if v <= 10 else (((v / 255.0) + .055) / 1.055) ** 2.4 for v in c)


NOISE = {"marble": .035, "basalt": .07, "slate": .06, "quartz": .02, "qpil": .02, "snow": .02, "iron": .04, "gold": .05, "c_white": .02, "leaf": .3, "grass": .16, "cobble": .2, "moss": .2, "stone": .1, "gravel": .2, "pice": .05}
EDGE = {"marble": .13, "basalt": .20, "slate": .16, "pale": .12, "quartz": .10, "iron": .16, "gold": .18, "copper": .18, "bronze": .18, "plate": .2, "rusty": .16, "purpur": .12, "quartz ": .1}
PAT = {"birch": 2, "darkoak": 2, "spruce": 2, "livwood": 2, "dreamw": 2, "M|botania:livingwood@1": 2, "nbrick": 3, "rnbrick": 3, "stoneb": 3, "livrock": 3, "endb": 3, "M|tconstruct:seared@3": 3, "M|botania:livingrock@1": 3, "fiery": 3, "walkw": 7, "siliB": 4, "tindeco": 4, "grate": 7, "qpil": 8, "purpil": 8}


def material(k):
    """rgb linear, emission, alpha, noise, edge, pattern"""
    b, m, rgb, kd = K[k][:4]; c = lin(rgb); em = (0, 0, 0); al = 1.0; no = NOISE.get(k, .09); ed = EDGE.get(k, .07 if k[1] != "_" else .03); pt = PAT.get(k, 0)
    if kd in ("g", "pane"): al, no, ed, pt = (.46 if k[:2] in ("g_", "pa") else .13), .02, 0, 1
    if kd == "water": al, no, ed, pt = .34, .04, 0, 0
    if kd == "leaf": no, ed = .34, .0
    if kd == "hatch": pt = 4
    if kd == "ctrl": pt = 5
    if kd in GLOW:
        s = {"l": 2.3, "e": 1.35, "rod": 4.5, "lamp": 5.0, "gplant": .9}[kd] * DIM.get(k, 1.0); mx = max(c) or 1
        em = tuple(s * (v / mx) ** .9 for v in c)
        if kd == "e": al, no, ed, pt = (.86 if k[:3] == "cry" else .55), .02, 0, 1
    return (*c, *em, al, no, ed, pt)


def b16(*v): return tuple(q * P16 for q in v)


def rotb(b, f):
    """Box drawn facing south (+z) turned to face f."""
    x0, y0, z0, x1, y1, z1 = b
    if f == "s": return b
    if f == "n": return (1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0)
    if f == "e": return (z0, y0, 1 - x1, z1, y1, 1 - x0)
    return (1 - z1, y0, x0, 1 - z0, y1, x1)


DIRS = {"n": (0, 0, -1), "s": (0, 0, 1), "e": (1, 0, 0), "w": (-1, 0, 0), "u": (0, 1, 0), "d": (0, -1, 0)}


def boxes(k, f, nb):
    """Shape as a list of (box, material key). nb(dir) -> key of the neighbour."""
    kd = kind(k); f = f or ""
    if kd == "stair":
        u = "u" in f; a = (f.replace("u", "") or "s")[0]
        lo = (0, .5, 0, 1, 1, 1) if u else (0, 0, 0, 1, .5, 1); hi = (0, 0, .5, 1, .5, 1) if u else (0, .5, .5, 1, 1, 1)
        return [(lo, k), (rotb(hi, a), k)]
    if kd == "slab": return [((0, .5, 0, 1, 1, 1) if "t" in f else (0, 0, 0, 1, .5, 1), k)]
    if kd == "carpet": return [((0, 0, 0, 1, (float(f) if f and f[0].isdigit() else 1) * P16, 1), k)]
    if kd == "grate": return [((0, .875, 0, 1, 1, 1), k)]
    if kd in ("pane", "bars", "post"):
        w = 1 if kd != "post" else 4; h = 16 if kd != "post" else 14; o = [(b16(8 - w, 0, 8 - w, 8 + w, 16, 8 + w), k)]; aw = w if kd != "post" else 3; any_ = False
        for d in "nsew":
            q = nb(d)
            if q and (kind(q) in SOLID or kind(q) == kd or (kd != "post" and kind(q) in ("g", "e", "pane", "bars"))):
                any_ = True; o.append((rotb(b16(8 - aw, 0, 8 + w, 8 + aw, h, 16), d), k))
        if kd == "bars" and not any_: o += [(b16(0, 0, 7, 16, 16, 9), k)] if "x" in f else [(b16(7, 0, 0, 9, 16, 16), k)] if "z" in f else []
        return o
    if kd == "rod":
        a = (f or "u")[0]
        if a in "ud": return [(b16(7, 0, 7, 9, 16, 9), k), (b16(6, 0, 6, 10, 1, 10) if a == "u" else b16(6, 15, 6, 10, 16, 10), "slate")]
        return [(b16(7, 7, 0, 9, 9, 16) if a in "ns" else b16(0, 7, 7, 16, 9, 9), k)]
    if kd == "ladder": return [(rotb(b16(1, 0, 15, 15, 16, 16), (f or "n")[0]), k)]
    if kd == "vine": return [(rotb(b16(0, 0, 15, 16, 16, 16), (f or "n")[0]), "leaf")]
    if kd == "lamp": u = 9 if "u" in f else 0; return [(b16(5, u, 5, 11, u + 6, 11), k), (b16(6, u + 6, 6, 10, u + 7, 10), "slate")]
    if kd in ("plant", "gplant"):
        g = "leaf"; o = [(b16(7, 0, 7, 9, 8, 9), g), (b16(4, 0, 5, 7, 5, 8), g), (b16(9, 0, 8, 12, 4, 11), g)]
        if k in ("fern", "tgrass"): return [(b16(2, 0, 3, 5, 9, 5), k), (b16(7, 0, 6, 9, 12, 9), k), (b16(10, 0, 9, 13, 8, 12), k), (b16(5, 0, 10, 7, 7, 13), k), (b16(11, 0, 3, 13, 6, 5), k)]
        return o + [(b16(5, 7, 5, 11, 12, 11), k)]
    if kd == "ped": return [(b16(1, 0, 1, 15, 3, 15), k), (b16(4, 3, 4, 12, 11, 12), k), (b16(2, 11, 2, 14, 14, 14), k)]
    if kd == "pool": return [(b16(0, 0, 0, 16, 1, 16), k), (b16(0, 1, 0, 1, 8, 16), k), (b16(15, 1, 0, 16, 8, 16), k), (b16(1, 1, 0, 15, 8, 1), k), (b16(1, 1, 15, 15, 8, 16), k), (b16(1, 5, 1, 15, 6, 15), "e_cyan")]
    if kd == "hopper": return [(b16(0, 10, 0, 16, 16, 16), k), (b16(4, 4, 4, 12, 10, 12), k), (b16(6, 0, 6, 10, 4, 10), k)]
    if kd == "anvil": z = (f or "e")[0] in "ns"; o = [b16(2, 0, 2, 14, 4, 14), b16(4, 4, 5, 12, 10, 11), b16(0, 10, 3, 16, 16, 13)]; return [(rotb(b, "e") if z else b, k) for b in o]
    if kd == "seat": a = (f or "s")[0]; return [(rotb(b16(0, 6, 3, 16, 8, 13), a), k), (rotb(b16(0, 9, 2, 16, 15, 4), a), k), (rotb(b16(1, 0, 4, 3, 6, 12), a), "slate"), (rotb(b16(13, 0, 4, 15, 6, 12), a), "slate")]
    raise KeyError(kd)


def pipe_boxes(col, dirs, r=3):
    o = [(b16(8 - r, 8 - r, 8 - r, 8 + r, 8 + r, 8 + r), col)]
    for d in dirs:
        x, y, z = DIRS[d]; lo = [8 - r] * 3; hi = [8 + r] * 3
        for i, v in enumerate((x, y, z)):
            if v > 0: lo[i], hi[i] = 8 + r, 16
            if v < 0: lo[i], hi[i] = 0, 8 - r
        o.append((b16(*lo, *hi), col))
    return o


PIPE = {}


def pipe_key(rgb, name, glow=False):
    from kit import DIM
    k = "P|" + name
    if k not in K: K[k] = ("ghost:pipe", 0, rgb, "l" if glow else "s", name, "s"); NOISE[k] = .04; EDGE[k] = 0
    if glow: DIM[k] = .5
    return k


class Scene:
    def __init__(self, room, hide=None, machine=True, pipes=True, ghost=True, pad=1):
        c = dict(room.c)
        for p in [p for p, (k, f) in c.items() if k == "air"]: del c[p]
        if ghost:
            for p, v in room.ghost.items():
                if v: c[p] = v
        if machine: c.update(getattr(room, "look", None) or room.mach)
        if hide: c = {p: v for p, v in c.items() if not hide(*p)}
        pp = getattr(room, "pipes", {}) if pipes else {}
        if hide: pp = {p: v for p, v in pp.items() if not hide(*p)}
        pts = np.array(list(c) + list(pp)); lo = pts.min(0) - pad; hi = pts.max(0) + pad + 1
        self.o = lo; self.n = hi - lo; nx, ny, nz = self.n
        self.types = [(0, 0, 0, 0)]; self.boxes = []; self.mats = []; self.mix = {}; self.keys = []; self.tkey = [""]; tc = {}
        g = np.zeros((ny, nz, nx), np.uint16)
        get = lambda q: (c.get(q) or (None,))[0]
        for (x, h, z), (k, f) in c.items():
            kd = kind(k)
            if kd in SOLID: t = ("full", k)
            elif kd in GLASS: t = ("glass", k)
            else: t = tuple((b, m) for b, m in boxes(k, f, lambda d: get((x + DIRS[d][0], h, z + DIRS[d][2]))))
            if (x, h, z) in pp and t[0] not in ("full",): pass
            if t not in tc: tc[t] = self._type(t, k)
            g[h - lo[1], z - lo[2], x - lo[0]] = tc[t]
        for (x, h, z), (col, dirs) in pp.items():
            k = pipe_key(*PCOL[col], glow=False)
            if (x, h, z) in c and kind(c[x, h, z][0]) in SOLID | GLASS: continue
            t = tuple(pipe_boxes(k, sorted(dirs)))
            if t not in tc: tc[t] = self._type(t, k)
            g[h - lo[1], z - lo[2], x - lo[0]] = tc[t]
        self.g = g; self.c = c; self.pp = pp

    def _mat(self, k):
        if k not in self.mix: self.mix[k] = len(self.mats); self.mats.append(material(k)); self.keys.append(k)
        return self.mix[k]

    def _type(self, t, k):
        self.tkey.append(k)
        if t[0] == "full": self.types.append((1, self._mat(t[1]), 0, 0))
        elif t[0] == "glass": self.types.append((2, self._mat(t[1]), 0, 0))
        else:
            b0 = len(self.boxes)
            for b, m in t: self.boxes.append((*b, self._mat(m)))
            self.types.append((3, 0, b0, len(self.boxes)))
        return len(self.types) - 1

    def save(self, fn):
        nx, ny, nz = self.n
        with open(fn, "wb") as f:
            f.write(struct.pack("<6i", nx, ny, nz, len(self.types), len(self.boxes), len(self.mats)))
            f.write(np.array(self.types, "<i4").tobytes())
            for b in self.boxes: f.write(struct.pack("<6fi", *b))
            for m in self.mats: f.write(struct.pack("<9fi", *m[:9], int(m[9])))
            f.write(self.g.astype("<u2").tobytes())

    def render(self, out, pos, at, size=(1200, 760), spp=48, fov=45, ex=1.0, env=1.0, sun=1.2, tag="", bg=None):
        t = f"/tmp/sc{os.getpid()}{tag}.bin"; self.save(t); p = [a - b for a, b in zip(pos, self.o)]; q = [a - b for a, b in zip(at, self.o)]; ppm = t + ".ppm"
        r = subprocess.run([HERE + "/trace", t, "render", ppm, *map(str, (*size, spp, *p, *q, fov, ex, env, sun, *(bg or [])))], capture_output=True, text=True)
        if r.returncode: raise RuntimeError(r.stderr)
        im = Image.open(ppm).convert("RGB"); os.makedirs(os.path.dirname(out), exist_ok=True); im.save(out, quality=88) if not out.endswith(".png") else im.save(out); os.remove(ppm); os.remove(t); return im
