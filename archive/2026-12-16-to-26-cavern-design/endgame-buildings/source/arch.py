"""Big-building tools on top of the room kit: shells of any solid, decorated walls, columns, stairs, domes, mosaics, pools, trees."""
import sys, os, math
sys.path.insert(0, "/home/user/cavern/rooms")
import numpy as np
from kit import *
import kit
R3 = "/home/user/cavern/rooms"
for a in (("pscale", "cqrepoured:purpur_scale", 0, (150, 104, 156), "s", "Purpur scales", "s"), ("escale", "cqrepoured:endstone_scale", 0, (222, 220, 164), "s", "End stone scales", "s"), ("nscale", "cqrepoured:red_netherbrick_scale", 0, (92, 16, 20), "s", "Red nether brick scales", "s"),
          ("ascale", "cqrepoured:andesite_scale", 0, (134, 135, 137), "s", "Andesite scales", "s"), ("pust", "minecraft:purpur_stairs", 0, (169, 125, 169), "stair", "Purpur stairs", "s"), ("pusl", "minecraft:purpur_slab", 0, (169, 125, 169), "slab", "Purpur slab", "s"),
          ("qst", "minecraft:quartz_stairs", 0, (238, 233, 226), "stair", "Quartz stairs", "s"), ("qsl", "minecraft:stone_slab", 7, (238, 233, 226), "slab", "Quartz slab", "s"), ("qchi", "minecraft:quartz_block", 1, (232, 226, 218), "s", "Chiseled quartz", "s"),
          ("prst", "quark:prismarine_bricks_stairs", 0, (99, 171, 158), "stair", "Prismarine brick stairs", "s"), ("prsl", "quark:prismarine_bricks_slab", 0, (99, 171, 158), "slab", "Prismarine brick slab", "s"),
          ("snst", "quark:snow_bricks_stairs", 0, (240, 248, 252), "stair", "Snow brick stairs", "s"), ("snbr", "quark:snow_bricks", 0, (240, 248, 252), "s", "Snow bricks", "s"), ("nbst", "minecraft:nether_brick_stairs", 0, (48, 24, 28), "stair", "Nether brick stairs", "s"),
          ("nbf", "minecraft:nether_brick_fence", 0, (48, 24, 28), "post", "Nether brick fence", "s"), ("aurb", "twilightforest:aurora_block", 0, (90, 200, 190), "s", "Aurora block", "s"), ("iclamp", "minecraft:lit_redstone_lamp", 0, (255, 190, 110), "l", "Lit redstone lamp", "s"),
          ("rsst", "minecraft:red_sandstone_stairs", 0, (182, 98, 32), "stair", "Red sandstone stairs", "s"), ("sdst", "minecraft:sandstone_stairs", 0, (218, 206, 158), "stair", "Sandstone stairs", "s")):
    if a[1] in REG: add(*a)
    else: print("missing", a[1])
import scene as SC
for k, v in (("pscale", 3), ("escale", 3), ("nscale", 3), ("ascale", 3), ("snbr", 3)): SC.PAT[k] = v
for k, v in (("marble", .055), ("quartz", .05), ("basalt", .12), ("slate", .10), ("gold", .10), ("copper", .10), ("bronze", .10), ("pale", .06), ("qchi", .10)): SC.EDGE[k] = v
FACE = {(1, 0): "e", (-1, 0): "w", (0, 1): "s", (0, -1): "n"}


def side(nx, nz): return ("e" if nx > 0 else "w") if abs(nx) > abs(nz) else ("s" if nz > 0 else "n")


class Hall(Room):
    """A big building. Same grid as a room: x east, z south, h up, door in the south."""

    def embed(self, r, dx=0, dz=0, turn=0, dh=0, keep=None, over=True, machine=True, name=None):
        """Set a finished room (or part of it) into this building. turn = quarter turns clockwise. keep(x, h, z) in the room's own grid."""
        def mv(x, z):
            for _ in range(turn): x, z = -z, x
            return x + dx, z + dz
        def tf(f):
            if not f: return f
            for _ in range(turn): f = "".join(TURN.get(ch, ch) for ch in f)
            return f
        for (x, h, z), (k, f) in r.c.items():
            if keep and not keep(x, h, z): continue
            a, b = mv(x, z); self.put(a, h + dh, b, k, tf(f), over)
        if machine:
            for (x, h, z), (k, f) in r.mach.items(): a, b = mv(x, z); self.mach[(a, h + dh, b)] = (k, tf(f)); self.c.pop((a, h + dh, b), None)
            if hasattr(r, "look"):
                if not hasattr(self, "look"): self.look = {}
                for (x, h, z), (k, f) in r.look.items(): a, b = mv(x, z); self.look[(a, h + dh, b)] = (k, tf(f))
            else:
                if hasattr(self, "look"): self.look.update({k: v for k, v in self.mach.items() if k not in self.look})
            for (x, h, z), v in r.ghost.items(): a, b = mv(x, z); self.ghost[(a, h + dh, b)] = v
            for m in r.machines:
                m = dict(m)
                if "x" in m: m["x"], m["z"] = mv(m["x"], m["z"]); m["h"] += dh; m["face"] = tf(m["face"])
                self.machines.append(m)
            if "service" in r.marks: x, z, d = r.marks["service"]; self.marks.setdefault("services", []).append((*mv(x, z), tf(d)))
            for col, pts in getattr(r, "runs", []):
                if not hasattr(self, "pipes"): self.pipes = {}; self.runs = []
                self.runs.append((col, [(mv(x, z)[0], h + dh, mv(x, z)[1]) for x, h, z in pts]))
            for c, (col, ds) in getattr(r, "pipes", {}).items():
                a, b = mv(c[0], c[2]); self.pipes[(a, c[1] + dh, b)] = (col, {tf(d) for d in ds}); 
        return self

    # ---------------------------------------------------------------- machines set straight into a building
    def serv(self, x, z, d):
        """Service wall that joins the building's list."""
        self.service(x, z, d); self.marks.setdefault("services", []).append((x, z, d))

    def wires(self, mx, mz, sx, sz, side=1, lines=("power", "me"), low=-1):
        """The lines from a small factory machine to its service wall, one block under the floor: power from below, the rest from its side."""
        def go(P, col):
            Q = [P[0]]
            for p in P[1:]:
                if p != Q[-1]: Q.append(p)
            self.pipe(Q, col)
        go([(mx, 0, mz), (mx, low, mz), (mx, low, sz), (sx, low, sz), (sx, 0, sz)], lines[0])
        a = side
        for i, c in enumerate(lines[1:]): e = mx + side * (2 + i); go([(mx + side * 2, 2, mz), (e, 2, mz), (e, low - i, mz), (e, low - i, sz), (sx + a, low - i, sz), (sx + a, 0, sz)], c); a = -a

    # ---------------------------------------------------------------- solids and shells
    def grid(self, box):
        x0, x1, h0, h1, z0, z1 = box
        return np.arange(x0 - 1, x1 + 2, dtype=float)[None, None, :], np.arange(h0 - 1, h1 + 2, dtype=float)[:, None, None], np.arange(z0 - 1, z1 + 2, dtype=float)[None, :, None]

    def cells(self, inside, box):
        X, H, Z = self.grid(box); M = np.array(np.broadcast_to(inside(X, H, Z), (H.shape[0], Z.shape[1], X.shape[2])), bool); return M

    def solid(self, inside, box, key, over=True):
        M = self.cells(inside, box)[1:-1, 1:-1, 1:-1]; self._put(M, box, key, over)

    def _put(self, M, box, key, over):
        x0, _, h0, _, z0, _ = box; const = isinstance(key, (str, tuple)); out = []
        for h, z, x in np.argwhere(M):
            p = (int(x) + x0, int(h) + h0, int(z) + z0); k = key if const else key(*p)
            if not k: continue
            k, f = k if isinstance(k, tuple) else (k, None)
            if over or p not in self.c: self.c[p] = (k, f); out.append(p)
        return out

    def shell(self, inside, box, key, over=True, thick=1, bottom=False, top=False):
        """One-thick skin of a solid. No floor is made unless bottom is set (then the lowest layer closes too)."""
        M = self.cells(inside, box)
        if not bottom: M[0] = M[1]
        if top: M[-1] = M[-2]
        S = np.zeros_like(M); Q = M.copy()
        for _ in range(thick):
            E = Q.copy()
            for ax in range(3): E &= np.roll(Q, 1, ax) & np.roll(Q, -1, ax)
            S |= Q & ~E; Q = E
        return self._put(S[1:-1, 1:-1, 1:-1], box, key, over)

    def carve(self, inside, box, only=None):
        x0, _, h0, _, z0, _ = box
        for h, z, x in np.argwhere(self.cells(inside, box)[1:-1, 1:-1, 1:-1]):
            p = (int(x) + x0, int(h) + h0, int(z) + z0)
            if p in self.c and (only is None or self.c[p][0] in only): del self.c[p]

    def smooth(self, cells, stair, under=None, skip=()):
        """Stairs in the inner corners of a stepped roof: half the step size, twice as soft. cells = the roof blocks."""
        S = set(cells); add_ = {}
        for x, h, z in S:
            p = (x, h + 1, z)
            if p in S or p in self.c: continue
            d = [f for (a, b), f in FACE.items() if (x + a, h + 1, z + b) in S]
            if len(d) == 1 and d[0] not in skip: add_[p] = (stair, d[0])
            elif len(d) == 2 and OPP[d[0]] != d[1]: add_[p] = (stair, d[0])
        if under:
            for x, h, z in S:
                p = (x, h - 1, z)
                if p in S or p in self.c or p in add_ or h <= 1: continue
                d = [f for (a, b), f in FACE.items() if (x + a, h - 1, z + b) in S]
                if d: add_[p] = (under, d[0] + "u")
        self.c.update(add_); return list(add_)

    # ---------------------------------------------------------------- decorated walls
    def wall(self, axis, at, a0, a1, out, n, style, H, h0=0):
        """Straight wall along x (at = z) or along z (at = x), n bays, looking toward out = +1 / -1.
        style(u, v, hw, i) -> (block in the wall, block one step in front). u from the bay's middle, v up from h0."""
        L = a1 - a0; w = L / n; d = {("x", 1): "s", ("x", -1): "n", ("z", 1): "e", ("z", -1): "w"}[(axis, out)]
        for a in range(a0, a1 + 1):
            t = (a - a0) / w; i = min(n - 1, int(t)); u = (a - a0) - (i + .5) * w
            for v in range(H + 1):
                for q, k in enumerate(style(u, v, w / 2, i)):
                    if not k: continue
                    p = at + out * q; self.put(a if axis == "x" else p, h0 + v, p if axis == "x" else a, *self._f(k, d))

    @staticmethod
    def _f(k, d):
        """key or (key, 'in' | 'out' | 'inu' | 'outu' | 'l' | 'r' | fixed)"""
        if isinstance(k, str): return k, None
        k, f = k; u = "u" if f.endswith("u") and f != "u" else ""; g = f[:-1] if u else f
        return k, {"in": OPP[d], "out": d, "l": TURN[TURN[TURN[d]]], "r": TURN[d]}.get(g, g) + u

    def round(self, r, n, style, H, h0=0, cx=0, cz=0, a0=0, a1=360, phase=0, out=1):
        """The same on a circle: wall blocks at radius r, the front layer just outside (out = 1) or inside (-1). Angle 0 = south, 90 = east."""
        m = int(r + 3); arc = 2 * math.pi * r / n
        for z in range(-m, m + 1):
            for x in range(-m, m + 1):
                d = math.hypot(x, z); q = 0 if r - .5 < d <= r + .5 else 1 if (r + .5 < d <= r + 1.5 if out > 0 else r - 1.5 < d <= r - .5) else None
                if q is None: continue
                t = math.degrees(math.atan2(x, z)) % 360; g = (t - a0) % 360
                if a1 - a0 < 360 and g > a1 - a0 + 1e-6: continue
                s = ((t + phase) / 360 * n) % n; i = int(s); u = (s - i - .5) * arc
                dd = side(x * out, z * out)
                for v in range(H + 1):
                    k = style(u, v, arc / 2, i)
                    k = k[q] if len(k) > q else None
                    if k: self.put(cx + x, h0 + v, cz + z, *self._f(k, dd))

    # ---------------------------------------------------------------- pieces
    def column(self, x, z, h0, h1, k="qpil", r=0, base="marble", cap="marble", st="mst", foot=True, glow=None):
        """r 0: one block with a spread foot and head. r 1: plus shape on a 3x3 plate. r 2: round, 5 across."""
        near = [(1, 0, "w"), (-1, 0, "e"), (0, 1, "n"), (0, -1, "s")]
        if r == 0:
            for h in range(h0, h1 + 1): self.put(x, h, z, base if h == h0 else cap if h == h1 else k)
            for a, b, f in near:
                if foot: self.put(x + a, h0, z + b, st, f, over=False)
                self.put(x + a, h1, z + b, st, f + "u", over=False)
            return
        n = r + 1
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                d = math.hypot(a, b); shaft = d <= r + .25; plate = max(abs(a), abs(b)) <= r and (r < 2 or d <= r + .9)
                if shaft:
                    for h in range(h0, h1 + 1): self.put(x + a, h, z + b, base if h == h0 else cap if h >= h1 else k)
                elif plate: self.put(x + a, h0, z + b, base, over=False); self.put(x + a, h1, z + b, cap, over=False); self.put(x + a, h1 - 1, z + b, st, OPP[side(a, b)] + "u", over=False) if r > 1 or a == 0 or b == 0 else None
                elif max(abs(a), abs(b)) == n and min(abs(a), abs(b)) <= r - (1 if r > 1 else 0): self.put(x + a, h1, z + b, st, OPP[side(a, b)] + "u", over=False)
        if glow:
            for a, b, f in near: self.put(x + a * n, h1 - 2, z + b * n, glow, over=False) if r > 1 else None

    def ringcells(self, r, cx=0, cz=0, w=.5):
        m = int(r + 2); o = [(math.atan2(x, z) % (2 * math.pi), x, z) for x in range(-m, m + 1) for z in range(-m, m + 1) if r - w < math.hypot(x, z) <= r + w]
        return [(cx + x, cz + z, math.degrees(t)) for t, x, z in sorted(o)]

    def rail(self, cells, h, post="mwall", every=6, lamp="light", cap=None):
        """Balustrade: low wall with a lit post every few blocks. cells = [(x, z)] in order."""
        for i, q in enumerate(cells):
            x, z = q[0], q[1]
            if every and i % every == 0: self.put(x, h, z, "marble"); self.put(x, h + 1, z, lamp)
            else: self.put(x, h, z, post)

    def flight(self, x0, x1, z0, d, h0, n, st="mst", body="marble", cheek="marble", lamp=None, solid=True):
        """n steps climbing in direction d. For d in n/s: x0..x1 wide, first step at z0. For e/w: x0..x1 is the z range and z0 the first x."""
        ux, uz = D8[d]
        for i in range(n):
            for a in range(x0, x1 + 1):
                x, z = (a, z0 + uz * i) if ux == 0 else (z0 + ux * i, a)
                self.put(x, h0 + i, z, st, d)
                for h in range(h0 + i + 1, h0 + i + 5): self.rm(x, h, z)
                for h in range(h0 if solid else h0 + i - 1, h0 + i): self.put(x, h, z, body)
            if cheek:
                for a in (x0 - 1, x1 + 1):
                    x, z = (a, z0 + uz * i) if ux == 0 else (z0 + ux * i, a)
                    for h in range(h0 if solid else h0 + i, h0 + i + 1): self.put(x, h, z, cheek)
                    self.put(x, h0 + i + 1, z, st if False else cheek if lamp and i % 6 == 0 else st, None if lamp and i % 6 == 0 else d)
                    if lamp and i % 6 == 0: self.put(x, h0 + i + 2, z, lamp)

    def spiral(self, cx, cz, r, h0, h1, core="marble", st="mst", turn=1, a0=0, inner=1, land="marble"):
        """Round stair between radius inner and r, one step per arc block at mid radius. Climbs clockwise seen from above when turn = 1."""
        mid = (inner + r) / 2 + .3; per = max(8, round(2 * math.pi * mid)); n = int(r + 1); last = {}
        for x in range(-n, n + 1):
            for z in range(-n, n + 1):
                d = math.hypot(x, z)
                if d > r + .35: continue
                if d < inner - .2:
                    for h in range(h0, h1 + 1): self.put(cx + x, h, cz + z, core)
                    continue
                t = ((math.degrees(math.atan2(x, z)) * -turn - a0) % 360) / 360 * per
                for lap in range(0, 12):
                    h = h0 + int(t) + lap * per
                    if h > h1: break
                    tx, tz = -z * -turn, x * -turn; self.put(cx + x, h, cz + z, st, side(tx, tz))
                    for q in (1, 2, 3): self.rm(cx + x, h + q, cz + z) if (cx + x, h + q, cz + z) in self.c and h + q <= h1 + 3 and self.c[(cx + x, h + q, cz + z)][0] != st else None
        return per

    def towerstair(self, cx, cz, r, h1, a0=0, turn=1, floor="basalt", rim="marble", core="marble", h0=1, st="mst"):
        """Round stair from the ground to a landing at h1 that fills the rest of the circle. a0 = compass start (0 south, 90 east)."""
        per = self.spiral(cx, cz, r, h0, h1, core=core, turn=turn, a0=a0 if turn < 0 else -a0, st=st); n = int(r + 1)
        for x in range(-n, n + 1):
            for z in range(-n, n + 1):
                d = math.hypot(x, z)
                if d > r + .35 or d < .8: continue
                t = ((math.degrees(math.atan2(x, z)) * -turn - (a0 if turn < 0 else -a0)) % 360) / 360 * per + h0
                if t >= h1 + 1 or t < h1 - 5: self.put(cx + x, h1, cz + z, floor if d < r - .6 else rim)
        return per

    def cut(self, x0, z0, x1, z1, h0, w=1.4, hh=3, floor=None, over=None):
        """A passage hh high through walls from (x0, z0) to (x1, z1), standing on floor level h0."""
        n = int(math.hypot(x1 - x0, z1 - z0) * 3) + 1; m = int(w + 2)
        for i in range(n + 1):
            px, pz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
            for a in range(-m, m + 1):
                for b in range(-m, m + 1):
                    x, z = round(px) + a, round(pz) + b
                    if math.hypot(x - px, z - pz) <= w:
                        for h in range(h0 + 1, h0 + hh + 1): self.rm(x, h, z)
                        if floor: self.put(x, h0, z, floor, over=h0 > 0 if over is None else over)

    def mosaic(self, fn, box, h=0, only=None):
        """Floor pattern: fn(x, z) -> key or None."""
        x0, x1, z0, z1 = box
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                k = fn(x, z)
                if k and (only is None or self.get(x, h, z) in only): self.put(x, h, z, k)

    def rose(self, c, r, n, cols, plane="z", frame="marble", spoke="marble", eye="light", hub=1.6, back=None):
        """Round window in the x-h plane (plane z) or the z-h plane (plane x)."""
        cx, ch, cz = c; m = int(r + 2)
        for a in range(-m, m + 1):
            for b in range(-m, m + 1):
                d = math.hypot(a, b)
                if d > r + .5: continue
                t = (math.degrees(math.atan2(a, b)) % 360) / 360 * n; off = abs(t - round(t)) * 2 * math.pi * d / n; i = int(t + .5) % n
                if d > r - .5: k = frame
                elif d < hub: k = eye
                elif off < .5 and d < r * .97: k = spoke
                else:
                    ring = 0 if d < r * .42 else 1 if d < r * .72 else 2; lob = math.cos((t - math.floor(t) - .5) * math.pi)
                    k = cols[ring % len(cols)] if not (r > 5 and abs(d - r * .45) < .5) else frame
                p = (cx + a, ch + b, cz) if plane == "z" else (cx, ch + b, cz + a)
                self.put(*p, k)

    def pool(self, fn, box, depth=1, rim="marble", bed="prism", lights=5, h=0):
        """Water level with the floor. fn(x, z) -> True inside. The bed lies one under the floor plate."""
        x0, x1, z0, z1 = box; W = {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if fn(x, z)}
        for x, z in W:
            self.put(x, h, z, "water"); self.put(x, h - 1, z, "light" if lights and (x % lights == 0 and z % lights == 0) else bed)
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)):
                if (x + a, z + b) not in W: self.put(x + a, h, z + b, rim)
        for (x, h_, z) in [p for p in self.c if p[1] in (h + 1,) and (p[0], p[2]) in W and kind(self.c[p][0]) in ("plant", "gplant")]: self.rm(x, h_, z)
        return W

    def jet(self, x, z, h0, n, k="g_lblue", top="e_lblue"):
        """A fountain: standing column of glass with a glowing head."""
        for h in range(h0, h0 + n): self.put(x, h, z, k)
        self.put(x, h0 + n, z, top)

    def lamppost(self, x, z, h=0, n=4, post="bwall", lamp="light", cap="msl"):
        self.put(x, h + 1, z, "marble")
        for i in range(2, n + 1): self.put(x, h + i, z, post)
        self.put(x, h + n + 1, z, lamp); self.put(x, h + n + 2, z, cap)

    def urn(self, x, z, h, k="marble", plant="leaf", lamp=None):
        self.put(x, h + 1, z, k); self.put(x, h + 2, z, lamp or plant)

    def bigtree(self, x, z, h, r, log="log", leaf="leaf", flat=1.3, h0=0, arms=6, lamp=None):
        """Trunk with branches that carry separate leaf clouds."""
        for i in range(1, h + 1):
            w = 1 if i < h * .35 else 0
            for a in range(-w, w + 1):
                for b in range(-w, w + 1):
                    if abs(a) + abs(b) <= w: self.put(x + a, h0 + i, z + b, log)
        rg = self.rg; clouds = [(x, h0 + h + r * .25, z, r * .62)]
        for i in range(arms):
            t = 2 * math.pi * (i + rg.random() * .5) / arms; q = r * (.56 + .12 * rg.random()); hh = h0 + h * (.78 + .2 * rg.random()); p = (x + q * math.cos(t), hh, z + q * math.sin(t))
            self.line((x, h0 + h * .6, z), p, log); clouds.append((*p, r * (.44 + .1 * rg.random())))
        for cx, ch, cz, cr in clouds:
            n = int(cr + 2)
            for a in range(-n, n + 1):
                for b in range(-n, n + 1):
                    for c in range(-n, n + 1):
                        if math.sqrt(a * a + b * b + (c * flat) ** 2) < cr + rg.random() * .55 - .2: self.put(round(cx) + a, round(ch) + c, round(cz) + b, leaf, over=False)
            if lamp: self.put(round(cx), round(ch) - int(cr / flat) - 0, round(cz), lamp)

    def garden(self, fn, box, soil="grass", mix=("fern", "tgrass", "my_whi"), dens=.5, h=0, hedge=None, lamp=None, gap=6):
        """Beds where fn is true: soil, plants, a hedge on the edge, glowing flowers on a loose grid."""
        x0, x1, z0, z1 = box; W = {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if fn(x, z)}
        for x, z in W:
            self.put(x, h, z, soil); edge = any((x + a, z + b) not in W for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if hedge and edge: self.put(x, h + 1, z, hedge)
            elif lamp and x % gap == 0 and z % gap == 0: self.put(x, h + 1, z, lamp)
            elif self.rg.random() < dens: self.put(x, h + 1, z, self.rg.choice(mix))
        return W

    def edge(self, cells, h, k, f=None):
        for x, z in cells: self.put(x, h, z, k, f)

    def rectcells(self, x0, x1, z0, z1):
        """Outline of a rectangle in order, starting at the south-west corner going east."""
        return [(x, z1) for x in range(x0, x1)] + [(x1, z) for z in range(z1, z0, -1)] + [(x, z0) for x in range(x1, x0, -1)] + [(x0, z) for z in range(z0, z1)]

    def cornice(self, x0, x1, z0, z1, h, k="marble", st="mst", dentil=True, top=None):
        """Two courses round a rectangular block: dentils, then a plate one block out. (x0..z1 = the wall line)"""
        for x in range(x0 - 1, x1 + 2):
            for z in range(z0 - 1, z1 + 2):
                if x0 <= x <= x1 and z0 <= z <= z1: continue
                d = "s" if z > z1 else "n" if z < z0 else "e" if x > x1 else "w"
                self.put(x, h, z, st, OPP[d] + "u")
                if top: self.put(x, h + 1, z, top)


# -------------------------------------------------------------------- wall styles: (u, v, half width, bay) -> (wall, front)
def in_arch(u, v, w, sill, spring, pointy=0.):
    """Inside an arch opening w wide each way from the middle, from sill up, round above spring."""
    if abs(u) > w + .01 or v < sill: return False
    if v <= spring: return True
    if pointy: r = w * (1 + pointy); q = abs(u) + w * pointy; return q * q + (v - spring) ** 2 <= (r + .35) ** 2
    return u * u + (v - spring) ** 2 <= (w + .4) ** 2


def arcade(H, w=1.6, sill=2, spring=5, glass="shale", wall="marble", base="basalt", pil="qpil", frieze="light", mull=None, key="marble", pw=.6, corn=True, bars=None, spandrel=None, cst="mst", pointy=0.):
    """Pilasters, a round-headed window with a raised frame, frieze lights and a cornice."""
    def f(u, v, hw, i):
        pl = abs(u) > hw - pw - .01; win = in_arch(u, v, w, sill, spring, pointy); fr = not win and in_arch(u, v, w + 1, sill - 1, spring, pointy)
        if v == 0: return base, base
        if v == H: return wall, (wall if corn else None)
        if v == H - 1: return (frieze if frieze and abs(u) < .6 else wall), ((cst, "inu") if corn else None)
        a = wall
        if win: a = mull if mull and (abs(u) < .3 or (bars and (v - sill) % bars == bars - 1)) else glass
        elif spandrel and v == int(spring + w + 1) and abs(abs(u) - w) < .5: a = spandrel
        b = None
        if pl: b = "marble" if v in (1, H - 2) else pil
        elif fr and v >= sill: b = key
        elif v == sill - 1 and abs(u) <= w + .01: b = ("msl", "t") if v > 1 else None
        return a, b
    return f


def curtain(H, glass="shale", rib="marble", bars=4, base="basalt", pw=.6, band="marble", frieze=None, corn=False, lamp=None):
    """Glass wall between ribs with cross bars."""
    def f(u, v, hw, i):
        pl = abs(u) > hw - pw - .01
        if v == 0: return base, (base if pl else None)
        if v == H: return band, (band if corn else None)
        if pl: return rib, (rib if v < H - 1 else ("mst", "inu") if corn else None)
        if v % bars == 0: return (lamp if lamp and abs(u) < .6 else band), None
        return (frieze if frieze and v == H - 1 else glass), None
    return f


def plain(H, k="marble", base="basalt"):
    return lambda u, v, hw, i: (base if v == 0 else k, None)


# -------------------------------------------------------------------- dome skins: key functions for shell()
def domekey(c, n=8, rib="marble", fill="shale", rings=(), ring="marble", lamp=None, every=5, w=.62, eye=0, eyek="light", phase=0, alt=None):
    """Meridian ribs, level rings, lamps where they cross. alt(x, h, z, i) may choose the fill."""
    cx, ch, cz = c
    def f(x, h, z):
        X, Z = x - cx, z - cz; q = math.hypot(X, Z); t = (math.degrees(math.atan2(X, Z)) + phase) % (360 / n); off = min(t, 360 / n - t) * math.pi / 180 * q; on = off < w
        if q < eye: return eyek
        if h - ch in rings: return lamp if lamp and on else ring
        if on: return lamp if lamp and (h - ch) % every == every - 1 and off < .5 else rib
        return alt(x, h, z, int((math.degrees(math.atan2(X, Z)) + phase) % 360 // (360 / n))) if alt else fill
    return f


def ell(cx, ch, cz, r, rise, rz=None):
    """Inside of a half ball: radius r, rise high (rz = radius along z)."""
    rz = rz or r; return lambda X, H, Z: ((X - cx) / (r + .35)) ** 2 + ((Z - cz) / (rz + .35)) ** 2 + (np.maximum(H - ch, 0) / (rise + .35)) ** 2 <= 1


def drum(cx, cz, r, h0, h1): return lambda X, H, Z: ((X - cx) ** 2 + (Z - cz) ** 2 <= (r + .35) ** 2) & (H >= h0) & (H <= h1)
def block(x0, x1, h0, h1, z0, z1): return lambda X, H, Z: (X >= x0) & (X <= x1) & (H >= h0) & (H <= h1) & (Z >= z0) & (Z <= z1)
def union(*f): return lambda X, H, Z: np.logical_or.reduce([np.broadcast_to(g(X, H, Z), np.broadcast(X, H, Z).shape) for g in f])
def both(*f): return lambda X, H, Z: np.logical_and.reduce([np.broadcast_to(g(X, H, Z), np.broadcast(X, H, Z).shape) for g in f])
def minus(a, *b): return lambda X, H, Z: np.broadcast_to(a(X, H, Z), np.broadcast(X, H, Z).shape) & ~union(*b)(X, H, Z)


def star(n, r, inner, phase=0):
    """(x, z) -> depth inside an n-pointed star (1 at the middle, 0 at the edge, negative outside)."""
    def f(x, z):
        d = math.hypot(x, z); t = ((math.degrees(math.atan2(x, z)) + phase) % (360 / n)) / (360 / n); t = abs(t - .5) * 2
        a = math.radians(180 / n); px, pz = r, 0; qx, qz = inner * math.cos(a), inner * math.sin(a); ang = (1 - t) * a; dx, dz = math.cos(ang), math.sin(ang)
        den = dx * (qz - pz) - dz * (qx - px); lim = (px * (qz - pz) - pz * (qx - px)) / den if abs(den) > 1e-9 else r
        return 1 - d / max(lim, 1e-6)
    return f


# -------------------------------------------------------------------- anything that follows a line: dragons, pipes, vaulted walks
from scipy.spatial import cKDTree


def spline(P, n=400):
    """Catmull-Rom through points of any dimension, n samples."""
    P = np.array(P, float); Q = np.vstack([2 * P[0] - P[1], P, 2 * P[-1] - P[-2]]); m = len(P) - 1; t = np.linspace(0, m, n); i = np.minimum(t.astype(int), m - 1); f = (t - i)[:, None]
    a, b, c, d = Q[i], Q[i + 1], Q[i + 2], Q[i + 3]
    return .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f ** 2 + (3 * b - a - 3 * c + d) * f ** 3)


class Tube:
    """Cells near a path. path: (n, 3) samples as (x, h, z); w: radius per sample."""
    def __init__(s, path, w):
        s.p = np.asarray(path, float); s.w = np.broadcast_to(np.asarray(w, float), (len(s.p),)).copy(); lo = np.floor((s.p - s.w[:, None]).min(0)).astype(int) - 2; hi = np.ceil((s.p + s.w[:, None]).max(0)).astype(int) + 2
        G = np.stack(np.meshgrid(*[np.arange(a, b + 1) for a, b in zip(lo, hi)], indexing="ij"), -1).reshape(-1, 3); D, I = cKDTree(s.p).query(G, k=1, distance_upper_bound=s.w.max() + 1.5)
        ok = np.isfinite(D) & (I < len(s.p)); G, D, I = G[ok], D[ok], I[ok]; ok = D <= s.w[I] + .3; s.G, s.D, s.I = G[ok], D[ok], I[ok]
        T = np.gradient(s.p, axis=0); s.T = T / np.maximum(1e-6, np.linalg.norm(T, axis=1))[:, None]; s.len = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(s.p, axis=0), axis=1))])

    def cells(s):
        """(x, h, z), depth below the skin (0 = skin), sample, offset from the middle"""
        for g, d, i in zip(s.G, s.D, s.I): yield tuple(int(v) for v in g), float(s.w[i] - d), int(i), g - s.p[i]


def tri(R, a, b, c, k, over=True, step=.45, thick=0):
    """Filled triangle between three points; k may be a function of the weights."""
    a, b, c = map(np.array, (a, b, c)); n = int(max(np.linalg.norm(b - a), np.linalg.norm(c - a), np.linalg.norm(c - b)) / step) + 1
    for i in range(n + 1):
        for j in range(n + 1 - i):
            u, v = i / n, j / n; p = a * (1 - u - v) + b * u + c * v; q = tuple(int(round(w)) for w in p); kk = k(u, v, q) if callable(k) else k
            if kk and (over or q not in R.c): R.put(*q, kk)


def polarcell(x, z, n=6, phase=0):
    """(along, across, arm) of the nearest of n arms; arm 0 points south, then east."""
    d = math.hypot(x, z); t = (math.degrees(math.atan2(x, z)) - phase) % 360; w = 360 / n; i = round(t / w) % n; o = math.radians((t - i * w + 180) % 360 - 180); return d * math.cos(o), d * math.sin(o), i


def flake(x, z, R, n=6, w=.55, br=((.30, .34), (.55, .28), (.78, .17)), hub=.12, phase=0):
    """Is this cell on a line of a snowflake with radius R?"""
    p, s, _ = polarcell(x, z, n, phase); s = abs(s)
    if math.hypot(x, z) < R * hub: return True
    if p > R + .3: return False
    if s <= w: return True
    c, q = math.cos(math.radians(60)), math.sin(math.radians(60))
    return any(abs((p - a * R) * q - s * c) <= w and 0 <= (p - a * R) * c + s * q <= b * R for a, b in br)
