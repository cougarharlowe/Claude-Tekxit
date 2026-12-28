"""Fast light, walking and lamp passes for big buildings (numpy)."""
import sys, importlib, collections, time
import numpy as np
from scipy import ndimage as nd
from arch import *
from scene import SOLID
from check import level, top, SOIL, SWAP
SWAP = SWAP | {"lapisb", "c_blue", "c_purple", "c_lblue", "c_cyan", "c_red", "c_gray", "purpur", "pscale", "nscale", "escale", "ascale", "snbr", "snow", "qpil", "qchi", "iron", "bone", "prism", "dprism", "rsand", "magma", "rnbrick", "fiery", "graph", "steelb", "invar", "signal", "awak", "nick", "sky", "livwood", "spruce", "c_lime", "c_green", "c_magenta", "c_pink", "c_brown", "t_white", "t_orange", "t_black", "t_brown", "qlime", "silv", "lead", "tin", "cobal", "manyu", "rusty", "purpil", "coalb", "log", "dlog", "aurb", "frez", "plati", "iridi"}
_P = {}
def props(k):
    if k not in _P:
        kd = kind(k) if k in K else "s"; t = top(k) if k in K else 1
        _P[k] = (kd in SOLID and kd != "leaf", level(k) if k in K else 0, -1 if t is None else t, t in (None, .06), kd in SOLID and kd != "leaf", kd == "ladder")
    return _P[k]
class Grid:
    def __init__(s, R, ghost=True):
        c = dict(R.c); c.update(R.mach)
        if ghost:
            for p, v in R.ghost.items():
                if v: c[p] = v
        s.c = c; lo, hi = R.bounds(); s.lo = np.array([lo[0] - 1, min(lo[1], 0) - 1, lo[2] - 1]); n = np.array([hi[0] + 2, hi[1] + 5, hi[2] + 2]) - s.lo; s.n = n
        s.op = np.zeros((n[1], n[2], n[0]), bool); s.lv = np.zeros(s.op.shape, np.int8); s.top = np.full(s.op.shape, -1, np.float32); s.free = np.ones(s.op.shape, bool); s.full = np.zeros(s.op.shape, bool); s.lad = np.zeros(s.op.shape, bool)
        for (x, h, z), (k, f) in c.items():
            q = (h - s.lo[1], z - s.lo[2], x - s.lo[0]); s.op[q], s.lv[q], s.top[q], s.free[q], s.full[q], s.lad[q] = props(k)
    def light(s):
        L = s.lv.copy(); go = ~s.op
        for _ in range(15):
            M = np.zeros_like(L)
            for ax in range(3):
                a = [slice(None)] * 3; b = [slice(None)] * 3; a[ax] = slice(1, None); b[ax] = slice(None, -1); a, b = tuple(a), tuple(b); np.maximum(M[a], L[b], out=M[a]); np.maximum(M[b], L[a], out=M[b])
            M = np.where(go, M - 1, 0); N = np.maximum(L, M)
            if (N == L).all(): break
            L = N
        s.L = L; return L
    def spawn(s):
        """solid tops with two free cells above, as a mask on the block"""
        m = np.zeros_like(s.full); m[:-2] = s.full[:-2] & s.free[1:-1] & s.free[2:]; return m
    def dark(s):
        m = s.spawn(); d = np.zeros_like(m); d[:-1] = m[:-1] & (s.L[1:] < 8); return d
    def stand(s):
        S = collections.defaultdict(list); t = s.top; ny = t.shape[0]
        for h, z, x in np.argwhere((t >= 0) & (t < 2)):
            y = h + t[h, z, x]; k = int(math.ceil(y - .1))
            if k + 1 >= ny or not (s.free[k, z, x] and s.free[k + 1, z, x]): continue
            if t[h, z, x] < 1 and not s.free[h + 1, z, x]: continue
            S[(int(x) + s.lo[0], int(z) + s.lo[2])].append(float(y) + s.lo[1])
        for h, z, x in np.argwhere(s.lad): S[(int(x) + s.lo[0], int(z) + s.lo[2])].append(float(h) + s.lo[1])
        return S
def reach(S, start, up=1.05, down=3.1):
    x, z = start; st = []
    for r in range(0, 5):
        st = [(x, z + r, y) for y in sorted(S.get((x, z + r), []))][:1]
        if st: break
    seen = set(st); q = collections.deque(st)
    while q:
        x, z, y = q.popleft()
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for w in S.get((x + a, z + b), ()):
                if -down <= w - y <= up and (x + a, z + b, w) not in seen: seen.add((x + a, z + b, w)); q.append((x + a, z + b, w))
        for w in S.get((x, z), ()):
            if 0 < abs(w - y) <= 1.01 and (x, z, w) not in seen: seen.add((x, z, w)); q.append((x, z, w))
    return seen
SY = {"x": [lambda x, z: (-x, z)], "xz": [lambda x, z: (-x, z), lambda x, z: (x, -z), lambda x, z: (-x, -z)], "4": [lambda x, z: (-z, x), lambda x, z: (-x, -z), lambda x, z: (z, -x), lambda x, z: (-x, z), lambda x, z: (x, -z), lambda x, z: (z, x), lambda x, z: (-z, -x)], "": []}
FLW = {"light": "gl_whi", "warm": "gl_ora", "e_red": "gl_red", "e_orange": "gl_ora", "e_yellow": "gl_yel", "e_lime": "gl_lim", "e_lblue": "gl_lbl", "e_cyan": "gl_cya", "e_purple": "gl_pur"}
def finish(R, lamp="light", roof=None, sym="x", cz=0, keep=None):
    """plants only on soil; then lamps, in the building's own symmetry, until no floor or roof cell is darker than 8"""
    for p, (k, f) in list(R.c.items()):
        b = (p[0], p[1] - 1, p[2])
        if kind(k) in ("plant", "gplant") and R.get(*b) not in SOIL: del R.c[p]
        elif kind(k) == "carpet" and k not in ("conv", "lily") and b not in R.c and b not in R.mach: del R.c[p]
    R.added = 0; look = getattr(R, "look", None) or {}
    for it in range(30):
        g = Grid(R); g.light(); D = g.dark(); pts = np.argwhere(D)
        if look:
            pts = np.array([q for q in pts if (int(q[2]) + g.lo[0], int(q[0]) + g.lo[1], int(q[1]) + g.lo[2]) not in R.mach]) if len(pts) else pts
        if not len(pts): break
        sc = nd.uniform_filter(D.astype(np.float32), (7, 9, 9), mode="constant"); can = []
        for h, z, x in pts:
            p = (int(x) + int(g.lo[0]), int(h) + int(g.lo[1]), int(z) + int(g.lo[2])); k = R.get(*p)
            if k is None or p in R.mach or (keep and keep(*p)): continue
            if k in SWAP: can.append((sc[h, z, x] + (.012 if k == "basalt" else 0) + (.004 if (p[0] + p[2]) % 2 == 0 else 0), p, 0))
            elif k in SOIL: can.append((sc[h, z, x] + .008, p, 1))
        if not can: break
        can.sort(key=lambda q: (-round(q[0], 3), q[1])); C = {p: s for _, p, s in can}; used = []; n0 = R.added
        for _, p, s in can:
            if p not in C or any(abs(p[0] - q[0]) + abs(p[1] - q[1]) + abs(p[2] - q[2]) < 9 for q in used): continue
            grp = [p] + [q for q in {(int(a), p[1], int(b) + cz) for a, b in (f(p[0], p[2] - cz) for f in SY[sym])} if q != p and q in C]
            for q in grp:
                if any(abs(q[0] - u[0]) + abs(q[1] - u[1]) + abs(q[2] - u[2]) < 7 for u in used if u not in grp): continue
                used.append(q); kk = (roof if roof and q[1] > 2 else lamp); kk = kk(q, R.get(*q)) if callable(kk) else kk
                if C[q]: R.put(q[0], q[1] + 1, q[2], FLW.get(kk, "gl_whi"))
                else: R.put(*q, kk)
                R.added += 1
            if len(used) > 60: break
        if R.added == n0: break
    return R
def report(R, quiet=False):
    t0 = time.time(); g = Grid(R); g.light(); D = g.dark(); S = g.stand(); dx, dz, _ = R.marks["doors"][0]; seen = reach(S, (dx, dz)); flat = {(x, z) for x, z, y in seen if y < 4}; msg = []; lo, hi = R.bounds(); lk = getattr(R, "look", None)
    for m in R.machines:
        if m.get("hand") or "face" not in m: continue
        q = D8[m["face"]]; sp = (m["x"] + q[0], m["z"] + q[1])
        if not any(abs(x - sp[0]) + abs(z - sp[1]) <= 1 for x, z, y in seen if abs(y - m["h"]) < 3): msg.append(f"controller of {m['name']} at {sp} not reachable")
    for p, (k, fc) in R.mach.items():
        if k.startswith("H|"):
            fr = [n for n in ((p[0] + a, p[1] + b, p[2] + d) for a, b, d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))) if n not in R.mach]
            if not [n for n in fr if n not in R.c or R.c[n][0] == "air" or n in getattr(R, "pipes", {})]: msg.append(f"hatch {k} at {p} has no open side")
    sv = R.marks.get("services", []) + ([R.marks["service"]] if "service" in R.marks else [])
    for sx, sz, d in sv:
        u = D8[d]; spots = [(sx + u[0] * 2 + a, sz + u[1] * 2 + b) for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))]
        if not any(t in flat for t in spots): msg.append(f"service wall at {sx, sz}: no standing room in front")
        for s in (-1, 0, 1):
            for h in (1, 2, 3):
                q = (sx + abs(u[1]) * s, h, sz + abs(u[0]) * s)
                if R.get(*q) != "slate": msg.append(f"service wall block {q} is {R.get(*q)}")
        if R.get(sx + u[0], 0, sz + u[1]) != "air": msg.append(f"service wall at {sx, sz}: hatch block is {R.get(sx + u[0], 0, sz + u[1])}")
        for h in (1, 2):
            if (sx + u[0], h, sz + u[1]) in R.c: msg.append(f"service wall at {sx, sz}: something stands where the computer goes")
    if not sv: msg.append("no service wall")
    bad = [p for p, (k, f) in R.c.items() if kind(k) in ("plant", "gplant") and R.get(p[0], p[1] - 1, p[2]) not in SOIL]
    if bad: msg.append(f"{len(bad)} plants without soil {bad[:3]}")
    fl = [p for p, (k, f) in R.c.items() if kind(k) == "carpet" and k not in ("conv", "lily") and (p[0], p[1] - 1, p[2]) not in R.c and (p[0], p[1] - 1, p[2]) not in R.mach]
    if fl: msg.append(f"{len(fl)} carpets in the air {fl[:3]}")
    ld = [p for p, (k, f) in R.c.items() if kind(k) == "ladder" and R.get(p[0] - D8[f][0], p[1], p[2] - D8[f][1]) is None]
    if ld: msg.append(f"{len(ld)} ladders without a wall {ld[:3]}")
    occ = np.zeros(g.op.shape, bool)
    for (x, h, z), (k, f) in g.c.items():
        if k != "air": occ[h - g.lo[1], z - g.lo[2], x - g.lo[0]] = True
    lab, n = nd.label(occ, np.ones((3, 3, 3))); base = set(np.unique(lab[:2 - g.lo[1]])) - {0}; sz_ = nd.sum(occ, lab, range(1, n + 1)); fl = [(int(sz_[i - 1]), tuple(int(v) + int(w) for v, w in zip(np.argwhere(lab == i)[0][[2, 0, 1]], (g.lo[0], g.lo[1], g.lo[2])))) for i in range(1, n + 1) if i not in base]
    fl = [q for q in fl if tuple(q[1]) not in R.mach and not (R.marks.get("loose") and R.marks["loose"](*q[1]))]                 # a building may say which parts float on purpose
    if fl: msg.append(f"{len(fl)} loose parts {sorted(fl, reverse=True)[:4]}")
    dk = [tuple(int(v) for v in (x + g.lo[0], h + g.lo[1], z + g.lo[2])) for h, z, x in np.argwhere(D)]; dk = [p for p in dk if p not in R.mach]
    up = collections.Counter(int(y) for x, z, y in seen); lev = " ".join(f"h{h}:{n}" for h, n in sorted(up.items()) if n >= 40)
    print(f"{R.slug:24s} {hi[0]-lo[0]+1}x{hi[2]-lo[2]+1} top {hi[1]} blocks {len([1 for v in R.c.values() if v[0] != 'air'])} machine {len(R.mach)} walk {len(seen)} [{lev}] lamps added {getattr(R, "added", 0)} dark {len(dk)} {dk[:3] if dk else ''}" + ("" if not msg else "\n   ! " + "\n   ! ".join(msg[:12])), f"{time.time()-t0:.1f}s", flush=True)
    R.seen = seen; return dk, msg
def load(f, fin=True):
    m, n = f.split(":"); R = getattr(importlib.import_module(m), n)()
    if fin and hasattr(R, "fin"): finish(R, **R.fin)
    return R
if __name__ == "__main__":
    for f in sys.argv[1:]: report(load(f))
