"""Walk every room: door to controller and control computer, light on the floor, plants on soil, hatches free, nothing outside its pad."""
import sys, importlib, collections
from kit import *
from scene import SOLID
ALL = ["r_star:star_forge", "r_a:assembly", "r_a:cleanroom", "r_a:foundry", "r_b:cryomixer", "r_b:liquefier", "r_b:bioreactor", "r_c:powerplant", "r_c:electrolytic", "r_c:windhall", "r_d:stillhouse", "r_d:flask", "r_d:leacher",
       "r_e:launch", "r_e:energycore", "r_e:reactor", "r_f:fusionhall", "r_f:atomhall", "r_f:starbench", "r_f:chandelier", "r_f:lightwell", "r_f:wormhole"]
SOIL = {"grass", "dirt", "podzol", "vivid", "aegrass", "dirt2", "moss2"}
LV = dict(LEVEL); 
def level(k):
    kd = kind(k)
    if k in ("star", "cstar"): return 0                                      # light of the star block was not confirmed, so it does not count
    if k in LV: return LV[k]
    if k in ("sh_lim", "sh_blu"): return 3
    return {"l": 15, "e": 15, "rod": 14, "lamp": 14, "gplant": 15}.get(kd, 0)
def top(k):
    """height a player stands on, None = can be walked through, 9 = blocks the way"""
    kd = kind(k)
    if kd in ("plant", "gplant", "vine", "ladder", "air"): return None
    if k in ("rail",): return None
    if kd == "carpet": return .06
    if kd == "slab": return .5
    if kd == "stair": return 1
    if kd in SOLID or kd in ("g", "e", "grate", "anvil", "hopper", "pool", "lamp"): return 1 if kd != "lamp" else 9
    if kd in ("seat",): return .5
    if k == "cloud": return None
    return 9
LAMP = {"foundry": "warm", "reactor": "e_red", "energycore": "e_orange", "leacher": "e_yellow", "stillhouse": "warm", "cryomixer": "e_lblue", "liquefier": "light", "bioreactor": "light", "fusionhall": "e_purple", "chandelier": "light", "powerplant": "light"}
def load(f, fin=True):
    m, n = f.split(":"); R = getattr(importlib.import_module(m), n)()
    return finish(R, LAMP.get(n, "light")) if fin else R
def light(R):
    c = dict(R.c); c.update(R.mach); lo, hi = R.bounds(); lv = {}; q = collections.deque()
    for p, (k, f) in c.items():
        L = level(k) if k in K else 0
        if L: lv[p] = L; q.append(p)
    op = lambda p: p in c and kind(c[p][0]) in SOLID and kind(c[p][0]) != "leaf"
    while q:
        p = q.popleft(); L = lv[p] - 1
        if L <= 0: continue
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if not (lo[0] - 1 <= n[0] <= hi[0] + 1 and 0 <= n[1] <= hi[1] + 2 and lo[2] - 1 <= n[2] <= hi[2] + 1) or op(n): continue
            if lv.get(n, 0) < L: lv[n] = L; q.append(n)
    return lv
def walk(R):
    c = dict(R.c); c.update(R.mach)
    for p, v in R.ghost.items():
        if v: c[p] = v
    def stand(x, z):
        out = []
        for h in range(0, 18):
            t = top(c[(x, h, z)][0]) if (x, h, z) in c else None
            if t is None or t == 9: 
                if t is None and (x, h, z) in c and kind(c[(x, h, z)][0]) == "ladder": out.append((h, h))
                continue
            y = h + t; free = all((x, q, z) not in c or top(c[(x, q, z)][0]) in (None, .06) for q in range(int(math.ceil(y - .1)), int(math.ceil(y - .1)) + 2))
            if t < 1 and not ((x, h + 1, z) not in c or top(c[(x, h + 1, z)][0]) is None): free = False
            if free: out.append((h, y))
        return out
    S = {}; lo, hi = R.bounds()
    for x in range(lo[0], hi[0] + 1):
        for z in range(lo[2], hi[2] + 1): S[(x, z)] = [y for _, y in stand(x, z)]
    return c, S
def reach(R, S):
    dx, dz, _ = R.marks["doors"][0]; st = [(dx, dz, y) for y in S.get((dx, dz), [])][:1]
    if not st:
        for r in range(1, 4):
            st = [(dx, dz + r, y) for y in S.get((dx, dz + r), [])][:1]
            if st: break
    seen = set(st); q = collections.deque(st)
    while q:
        x, z, y = q.popleft()
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for w in S.get((x + a, z + b), []):
                if -3.1 <= w - y <= 1.05 and (x + a, z + b, w) not in seen: seen.add((x + a, z + b, w)); q.append((x + a, z + b, w))
    return seen
SWAP = {"basalt", "marble", "slate", "pale", "darkoak", "nbrick", "obsid", "infob", "pice", "rime", "dice", "frez", "livrock", "birch", "moss", "c_white", "c_silver", "sand", "quartz", "plate", "darkst", "c_black", "amet", "livwood", "dracon", "copper", "gold", "bronze", "elec", "sillog", "stone", "cobble", "c_yellow", "star", "alum", "c_orange", "endb", "nbrick", "livlog"}
def spawnable(R, S, c):
    """every place a monster could appear: solid top, two blocks of air"""
    out = []
    for (x, z), ys in S.items():
        for y in ys:
            h = int(round(y)) - 1; k = c.get((x, h, z), (None,))[0]
            if (x, h, z) in R.mach and getattr(R, "look", None): continue                     # a running core or a hand-built machine
            if k and kind(k) in SOLID and kind(k) not in ("leaf",) and abs(y - (h + 1)) < .01: out.append((x, h, z))
    return out
def finish(R, lamp="light", keep=lambda x, h, z: False):
    """last pass: plants only on soil, snow only where it can lie, lamps until no floor or roof cell is darker than 8"""
    for p, (k, f) in list(R.c.items()):
        b = (p[0], p[1] - 1, p[2])
        if kind(k) in ("plant", "gplant") and R.get(*b) not in SOIL: del R.c[p]
        if k == "snowl" and R.get(*b) == "pice": R.c[b] = ("snow", None)
        if kind(k) == "carpet" and k != "conv" and b not in R.c and b not in R.mach: del R.c[p]
    added = 0
    for it in range(60):
        c, S = walk(R); lv = light(R); dk = [p for p in spawnable(R, S, c) if lv.get((p[0], p[1] + 1, p[2]), 0) < 8]
        if not dk: break
        D = set(dk); best = None
        for p in dk:
            x, h, z = p; k = R.get(*p)
            if p in getattr(R, "keep", ()): continue
            can = k in SWAP and not keep(*p) and p not in R.mach
            soil = k in SOIL
            if not (can or soil): continue
            n = sum(1 for q in dk if abs(q[0] - x) + abs(q[2] - z) + abs(q[1] - h) <= 6); m = R.get(-x, h, z) == k and (-x, h, z) in D and x != 0
            sc = n + (3 if m else 0) + (0 if soil else 2) + (1.5 if k == "basalt" else 0) - .01 * (abs(x) % 2)
            if best is None or sc > best[0]: best = (sc, p, k, m, soil)
        if best is None: break
        _, (x, h, z), k, m, soil = best
        for xx in ({x, -x} if m else {x}):
            if soil: R.c[(xx, h + 1, z)] = ("gl_whi" if lamp == "light" else {"warm": "gl_ora", "e_red": "gl_red", "e_orange": "gl_ora", "e_yellow": "gl_yel", "e_lime": "gl_lim"}.get(lamp, "gl_whi"), None)
            else: R.c[(xx, h, z)] = (lamp, None)
            added += 1
    R.added = added; return R
def report(f, fix=True):
    R = load(f); msg = []; lo, hi = R.bounds()
    c, S = walk(R); seen = reach(R, S); flat = {(x, z) for x, z, y in seen}
    # controller of the factory machines and hatches
    for m in R.machines:
        if m.get("hand"): continue
        q = {"n": (0, -1), "s": (0, 1), "e": (1, 0), "w": (-1, 0)}[m["face"]]
        sp = (m["x"] + q[0], m["z"] + q[1]); 
        if sp not in flat: msg.append(f"controller front {sp} not reachable")
    for p, (k, fc) in R.mach.items():
        if k.startswith("H|"):
            fr = [n for n in ((p[0] + a, p[1] + b, p[2] + d) for a, b, d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))) if n not in R.mach]
            ok = [n for n in fr if n not in R.c or R.c[n][0] == "air" or n in getattr(R, "pipes", {})]
            if not ok: msg.append(f"hatch {k} at {p} has no open side")
    sx, sz, d = R.marks["service"]; u = D8[d]
    spots = [(sx + u[0] * 2 + a, sz + u[1] * 2 + b) for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))]
    if not any(t in flat for t in spots): msg.append("no standing room in front of the control computer")
    if all((sx + u[0], h, sz + u[1]) not in R.c or h == 0 for h in (0, 1, 2)) is False: msg.append("something stands where the computer goes")
    for s in (-1, 0, 1):
        for h in (1, 2, 3):
            q = (sx + abs(u[1]) * s, h, sz + abs(u[0]) * s)
            if R.get(*q) != "slate": msg.append(f"service wall block {q} is {R.get(*q)}")
    # planting and loose blocks
    bad = [p for p, (k, f_) in R.c.items() if kind(k) in ("plant", "gplant") and R.get(p[0], p[1] - 1, p[2]) not in SOIL]
    if bad: msg.append(f"{len(bad)} plants without soil {[(p, R.get(*p), R.get(p[0], p[1] - 1, p[2])) for p in bad[:4]]}")
    fl = [p for p, (k, f_) in R.c.items() if kind(k) == "carpet" and k != "conv" and (p[0], p[1] - 1, p[2]) not in R.c and (p[0], p[1] - 1, p[2]) not in R.mach]
    if fl: msg.append(f"{len(fl)} carpets, snow or rails in the air {fl[:3]}")
    sn = [p for p, (k, f_) in R.c.items() if k == "snowl" and R.get(p[0], p[1] - 1, p[2]) == "pice"]
    if sn: msg.append(f"{len(sn)} snow layers on packed ice")
    gr = [p for p, (k, f_) in R.c.items() if k in ("gravel",)]
    if gr: msg.append(f"{len(gr)} gravel")
    ld = [p for p, (k, f_) in R.c.items() if kind(k) == "ladder" and R.get(p[0] - D8[f_][0], p[1], p[2] - D8[f_][1]) is None]
    if ld: msg.append(f"{len(ld)} ladders without a wall {ld[:3]}")
    lv = light(R); dark = [p for p in spawnable(R, S, c) if lv.get((p[0], p[1] + 1, p[2]), 0) < 8]; tot = len(seen)
    gl = sum(1 for (x, z, y) in seen if y > 2)
    print(f"{R.slug:26s} size {hi[0]-lo[0]+1}x{hi[2]-lo[2]+1} top h{hi[1]} blocks {len([1 for v in R.c.values() if v[0] != 'air'])} machine {len(R.mach)} walk {tot} (upstairs {gl}) lamps added {R.added} dark {len(dark)}{" " + str(dark[:3]) if dark else ""}" + ("" if not msg else "\n   ! " + "\n   ! ".join(msg)))
    return R, dark, msg
if __name__ == "__main__":
    fs = sys.argv[1:] or ALL
    for f in fs: report(f)
