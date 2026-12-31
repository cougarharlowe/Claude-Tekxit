"""Version 7 page, update of Dec 30 2026: crop tower and grassoline plant. Copies the page folder, then changes only what the tower touches."""
import json, os, pickle, re, shutil, sys
sys.path.insert(0, "/home/user/cavern/v7b")
import numpy as np
from PIL import Image
from base import *
from vox import pack
OLD, OUT, B = "/home/user/cavern/page_v7b", "/home/user/cavern/page_v7c", "/home/user/cavern/v7b/"
shutil.rmtree(OUT, ignore_errors=True); shutil.copytree(OLD, OUT)
Q = pickle.load(open("design.pkl", "rb")); Zd = np.load("design.npz"); V, P = Zd["V"], Zd["P"]; pal, info, plans, meta = Q["pal"], Q["info"], Q["plans"], Q["meta"]
s = open(OUT + "/data.js").read(); D = json.loads(s[len("self.DATA="):].rstrip().rstrip(";")); vp = D["pal"]; n0 = len(vp)
seen = {(tuple(c), k): i for i, (c, k) in reversed(list(enumerate(vp))) if i}; vmap = np.zeros(len(pal), int)
for i, k in enumerate(pal[1:], 1):
    if info[k][3] == -1 or not (V == i).any(): continue
    t = (tuple(info[k][2]), info[k][3])
    if t not in seen: seen[t] = len(vp); vp.append([list(t[0]), t[1]])
    vmap[i] = seen[t]
assert len(vp) < 256, len(vp); vmap = vmap.astype(np.uint8); print("colours", n0, len(vp))
box = lambda x0, x1, z0, z1, y0=0, y1=99: np.broadcast_to((XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1), V.shape) & (YY >= y0) & (YY <= y1)
def grp(pre, cut=None):
    m = np.isin(P, [i for i, n in enumerate(plans) if i and n.startswith(pre)]) & (vmap[V] > 0)
    if cut is not None: m &= cut
    y, z, x = np.nonzero(m); return pack(np.stack([x + X0, y + Y0, z + Z0, vmap[V[m]]], 1), vp) if m.any() else None
def rd(f): t = open(f"{OLD}/floor-{f}.js").read(); return json.loads(t[t.index("=", t.index("[%d]" % f)) + 1:].rstrip().rstrip(";"))
wr = lambda f, L: open(f"{OUT}/floor-{f}.js", "w").write("(self.CAV=self.CAV||{})[%d]=%s;" % (f, json.dumps([g for g in L if g["g"]], separators=(",", ":"))))
now = [g for g in rd(7) if g["l"] == "now"]; now1 = [g for g in rd(1) if g["l"] == "now"]
new = ("outer", "crop-tower", "grassoline", "arboretum")
fl = lambda f: [dict(l=l, g=grp(p)) for l, p in (("plate", (f"floor-{f}-1", f"floor-{f}-2")), ("garden", f"floor-{f}-3"), ("plots", f"floor-{f}-4"), ("rim", f"floor-{f}-5"), ("trees", f"floor-{f}-6"), ("decor", f"floor-{f}-7"))]
bl = lambda f: tuple(n for n in plans[1:] if n.startswith(("building", "landmark")) and meta[n]["floor"] == f)
low = grp(new, box(236, 304, 226, 302, 44, 52)); st = lambda f: [dict(l="stairs", g=grp(f"stairs-{f}"))]
wr(1, fl(1) + st(2)[:0] + [dict(l="buildings", g=grp(bl(1)))] + now1)
wr(2, fl(2) + st(2) + [dict(l="buildings", g=grp(bl(2))), dict(l="near", g=low)])
o3 = rd(3); wr(3, [dict(l="spiral", g=grp("kept-v4-bio-spiral")) if g["l"] == "spiral" else g for g in o3])
o7 = rd(7); print([(g["l"], g.get("floor")) for g in o7], [g["l"] for g in rd(1)], [g["l"] for g in rd(2)], [g["l"] for g in o3])
nr = box(232, 312, 226, 310)
wr(7, [dict(l="tower", g=grp(new)), dict(l="domes", g=grp("kept-v4-bio-6")), dict(l="near", floor=1, g=grp(("floor-2-1", "floor-2-2", "floor-2-3", "floor-2-5"), nr)), dict(l="near", g=grp(("floor-2-6", "floor-2-7", "stairs-3", "stairs-2"), nr)),
       dict(l="near", floor=1, g=grp(("floor-3-1", "floor-3-2", "floor-3-3"), box(232, 312, 226, 326))), dict(l="near", g=grp(("floor-3-6", "floor-3-7", "building-21", "kept-v4-bio-spiral"), box(232, 312, 226, 326)))] + now)
for f in (1, 7): open(f"{OUT}/floor-7{f}.js", "w").write(open(f"{OLD}/floor-{f}.js").read().replace("[%d]=" % f, "[7%d]=" % f, 1))

# ---------------------------------------------------------------- tours
import heapq, math
K = pickle.load(open("walk.pkl", "rb")); stand = K["stand"] & K["seen"]
def leg(st, a, b, up=1):
    a, b = [(y - Y0, z - Z0, x - X0) for x, y, z in (a, b)]; D_ = {a: 0}; Bk = {}; h = [(0, a)]
    while h:
        d, q = heapq.heappop(h)
        if q == b: break
        if d > D_[q]: continue
        i, j, l = q
        for dj in (-1, 0, 1):
            for dl in (-1, 0, 1):
                if not (dj or dl): continue
                for di in ((0, 1, -1) if up else (0,)):
                    r = (i + di, j + dj, l + dl)
                    if not st[r] or dj and dl and (di or not (st[i, j + dj, l] and st[i, j, l + dl])): continue
                    n = st[max(0, r[0] - 1):r[0] + 2, r[1] - 1:r[1] + 2, r[2] - 1:r[2] + 2].any(0).sum(); c = math.hypot(dj, dl) * (1 + .12 * (9 - n)) + .2 * abs(di)
                    if d + c < D_.get(r, 1e9): D_[r] = d + c; Bk[r] = q; heapq.heappush(h, (d + c, r))
    if b not in Bk and a != b: return None
    R = [b]
    while R[-1] != a: R.append(Bk[R[-1]])
    return R[::-1]
def near(st, x, y, z): c = np.argwhere(st[y - Y0]); j, l = c[np.argmin(np.hypot(c[:, 0] - (z - Z0), c[:, 1] - (x - X0)))]; return int(l) + X0, y, int(j) + Z0
# floor 2: the old walk crossed the spot where the tower stands now, so that stretch is found again
t = D["tours"]["2"]; i44 = 44 - Y0; blk = np.isin(P, [i for i, n in enumerate(plans) if n.startswith("crop-tower") or n.startswith("outer")]) & (V > 0); foot = nd.binary_dilation(blk[45 - Y0:48 - Y0].any(0), iterations=1)
bad = [i for i, p in enumerate(t) if foot[int(p[1]) - Z0, int(p[0]) - X0] or 252 <= p[0] <= 286 and 233 <= p[1] <= 260]; a, b = min(bad), max(bad); print("floor 2 walk, stretch", a, b, len(t), len(bad))
s2 = stand & box(0, 999, 0, 999, 45, 45); s2 &= ~np.broadcast_to(box(255, 283, 236, 258)[0:1], s2.shape)
R = None
for a_ in range(a - 1, max(-1, a - 12), -1):
    for b_ in range(b + 1, b + 12):
        q0, q1 = near(s2, t[a_][0] - .5, 45, t[a_][1] - .5), near(s2, t[b_][0] - .5, 45, t[b_][1] - .5); R = leg(s2, q0, q1, 0)
        if R: break
    if R: break
assert R, "no way round"; A = nd.gaussian_filter1d(np.array(R, float), 2, axis=0, mode="nearest"); d = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(A[:, 1:], axis=0).T))]); u = np.arange(2, d[-1] - 1, 2.)
mid = [[round(float(np.interp(k, d, A[:, 2])) + X0 + .5, 1), round(float(np.interp(k, d, A[:, 1])) + Z0 + .5, 1)] for k in u]; D["tours"]["2"] = t[:a_ + 1] + mid + t[b_:]; print("way round", a_, b_, len(mid))
s7 = stand & box(244, 294, 234, 300, 45, 76)
W7 = [(272, 45, 292), (268, 45, 288), (272, 45, 276), (277, 45, 266), (272, 45, 261), (269, 45, 253), (263, 45, 247), (269, 54, 251), (262, 54, 247), (269, 54, 240), (276, 54, 247), (269, 63, 251), (262, 63, 247), (269, 63, 240), (276, 63, 247),
      (269, 72, 251), (262, 72, 247), (269, 72, 240), (276, 72, 247), (269, 63, 254), (269, 63, 260), (254, 63, 266), (252, 63, 272), (251, 72, 278), (252, 72, 284)]
W7 = [near(s7, *q) for q in W7]; R = []; stops = [0]; ok = [W7[0]]
for b in W7[1:]:
    r = leg(s7, ok[-1], b)
    if not r: print("no way", ok[-1], b); continue
    R += r[1:] if R else r; ok.append(b)
A = np.array(R, float); look = nd.gaussian_filter1d(np.array([.35 if y + Y0 in (45, 54, 63, 72) else 0. for y, z, x in R]), 3, mode="nearest"); A_ = nd.gaussian_filter1d(A, 1.2, axis=0, mode="nearest"); d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(A_, axis=0), axis=1))]); u = np.arange(0, d[-1], 2.)
f_ = lambda v, k: float(np.interp(k, d, v)); D["tours"]["7"] = [[round(f_(A_[:, 2], k) + X0 + .5, 1), round(f_(A_[:, 1], k) + Z0 + .5, 1), round(f_(A_[:, 0], k) + Y0, 1), round(f_(look, k), 2)] for k in u]; print("tower walk", len(u) * 2, "blocks,", len(ok), "of", len(W7), "stops")

# ---------------------------------------------------------------- data
o = np.load(B + "design.npz"); q_ = pickle.load(open(B + "design.pkl", "rb"))["plans"]
def cnt(V_, P_, pp, n, y): return int(((P_[y - Y0] == pp.index(n)) & (V_[y - Y0] > 0)).sum())
st_ = D["stats"]
for f in (1, 2):
    y = FL[f][0]; s_ = 0
    for k, n in (("plots", "1-plots"), ("paths", "2-paths")) + ((("garden", "3-gardens"),) if f == 2 else ()):
        dd = cnt(V, P, plans, f"floor-{f}-{n}", y) - cnt(o["V"], o["P"], q_, f"floor-{f}-{n}", y); st_[str(f)][k] += dd; s_ += dd
    st_[str(f)]["buildings"] -= s_; print("floor", f, "deck change", s_)
p = D["places"]
p["2"].insert(next(k for k, q in enumerate(p["2"]) if q.get("hide")), dict(n="Crop tower", x=269, z=247, y=54, r=15, k="own", m="", t="Seed lab at the foot of the tree, with a small garden round it. It stands on floor 2 and goes up through four levels."))
for q in p["2"]:
    if q["n"] == "Arboretum, glass-floor room": q.update(n="Grassoline plant", k="own", t="Two racks of machines on either side of the glass floor, under your rubber farm. The middle stays open, so you still look down onto floor 3.")
for q in p["3"]:
    if q["n"].startswith("Round stair"): q.update(n="Round court", y=40, t="A ring of glass and marble below the crop tower. The round stair that stood here is gone.")
p["1"] = [q for q in p["1"] if q["n"] != "Door to the arboretum"] + [dict(n="Door to the arboretum", x=258, z=268, y=57, r=6, k="kept", m="", t="Floor 1 leads onto the balcony above the grassoline plant. From there a door goes into the crop tower's feed level.")]
own = lambda n, x, z, y, r, t: dict(n=n, x=x, z=z, y=y, r=r, k="own", m="", t=t)
p["7"] = [own("Rubber farm", 270, 275, 70, 12, "Your farm as it stands. Its trees, soil, pipes and hallways are not touched."),
  own("Grassoline plant", 268, 276, 47, 12, "Sawmills, fabricators, crucibles and stills on the west rack, 18 dynamos on the east rack, a pipe bridge between them. The glass floor stays."),
  own("Metal crops", 268, 247, 74, 11, "Iron, gold, copper, tin, silver and lead, plus nether wart and terra wart. 216 spots, height 71."),
  own("Breeding, coffee and flowers", 268, 247, 65, 11, "Level with your hallway, height 62. The breeding bed has no harvester, so nothing gets picked by accident. 218 spots."),
  own("Feed crops", 268, 247, 56, 11, "Sugar cane, pumpkins, wheat and melons for the grassoline plant. 216 spots, level with floor 1."),
  own("Seed lab", 268, 247, 47, 11, "Seed store, libraries and scanners round the foot of the tree, on floor 2."),
  own("Balcony", 262, 280, 54, 8, "Same height as floor 1. It looks down into the grassoline plant."), own("Canopy walk", 252, 278, 72, 8, "Three wide between hedges, at treetop height. A stair in the west garden goes up to it."),
  dict(n="Prism Lab, seen from above", x=266, z=283, y=36, r=10, k="lib", m="", t="The lab's roof is open under the glass floor, so there is only one sheet of glass between the two rooms."), dict(n="Stepped greenhouse", x=298, z=258, y=78, r=11, k="kept", m="", t="Kept from version 4, in the same place.")]
PL_ = json.load(open("plans.json")); D["rows"], D["totals"] = PL_["rows"], PL_["totals"]
json.dump(D, open("/tmp/data30.json", "w")); open(OUT + "/data.js", "w").write("self.DATA=" + json.dumps(D, separators=(",", ":")) + ";")

# ---------------------------------------------------------------- pictures
for n, o_ in (("cut", "tower-cut"), ("out", "tower-out"), ("feed", "tower-feed"), ("gras", "tower-gras"), ("room", "tower-room")): shutil.copy(f"/home/user/cavern/ao/web/img/{n}.webp", f"{OUT}/img/{o_}.webp")
for n in ("arb-out", "arb-canopy", "arb-balcony", "arb-up"): os.path.exists(f"{OUT}/img/{n}.webp") and os.remove(f"{OUT}/img/{n}.webp")

# ---------------------------------------------------------------- texts
def sub(t, *prs):
    for a, b in prs: assert t.count(a) == 1, (t.count(a), a[:90]); t = t.replace(a, b)
    return t
num = lambda n: f"{n:,}"
h = open(OUT + "/index.html").read(); a = h.index('<section class="wrap" id="arb">'); b = h.index("</section>", a) + 10
arb = '''<section class="wrap" id="arb"><h2>Crop tower, arboretum and grassoline plant</h2>
<p>New on Dec 30: your crop tower stands north of the arboretum, with your own outside on both buildings. The two bio domes that stood there are gone. The glass-floor room under your rubber farm is now the grassoline plant.</p>
<img class="wide" src="img/tower-cut.webp" alt="The crop tower and the arboretum cut open: four crop levels round a giant tree on the left, your rubber farm with the grassoline plant below it on the right" loading="lazy">
<div class="twin" role="table" aria-label="Levels from top to bottom"><div role="row" class="th"><span role="columnheader">Crop tower</span><span role="columnheader">Arboretum</span></div>
<div role="row"><span role="cell"><b>Metal crops</b> at height 71, 216 spots</span><span role="cell"><b>Canopy walk</b> at height 71, with a stair in the west garden</span></div>
<div role="row"><span role="cell"><b>Breeding, coffee and flowers</b> at height 62, 218 spots, with a door to your hallway</span><span role="cell"><b>Garden and your farm</b> at height 62</span></div>
<div role="row"><span role="cell"><b>Feed crops</b> at height 53, 216 spots</span><span role="cell"><b>Balcony</b> at height 53, level with floor 1</span></div>
<div role="row"><span role="cell"><b>Seed lab</b> on floor 2, at height 44</span><span role="cell"><b>Grassoline plant</b> on the glass floor, at height 44</span></div></div>
<div class="walks" style="grid-template-columns:repeat(auto-fit,minmax(min(100%,420px),1fr))"><img src="img/tower-out.webp" alt="The crop tower beside the round arboretum, from outside" loading="lazy"><img src="img/tower-feed.webp" alt="The feed level of the tower from above" loading="lazy"></div><div class="walks" style="margin-top:12px;grid-template-columns:repeat(auto-fit,minmax(min(100%,420px),1fr))"><img src="img/tower-gras.webp" alt="The grassoline plant: a rack of machines on each side of the glass floor" loading="lazy"><img src="img/tower-room.webp" alt="Inside the grassoline plant, looking toward the tower" loading="lazy"></div>
<h3 style="margin-top:26px">How it works</h3>
<p>12 Crop-Matrons feed and water the 650 crops, and 11 harvesters pick them. The lines for power, ME and water climb inside the tree trunk. Sugar cane and pumpkins go down to the plant, which turns them into grassoline for 18 dynamos. The <a href="https://claude.ai/artifact/CBgsErYDxguMumRE2qcKkx">crop tower page</a> has each level in 3D, the crop list and what to check in the game first.</p>
<p>All the steel bracing is cobble painted as steel tank wall. It has its own plan file, because the basalt paint uses the same block.</p>
<p><b>Rock:</b> every rock block inside the borders comes out, except the curved cavern wall in the northwest corner and the reactor pool with its rock.</p>
<details><summary>How it looked before Dec 30</summary><img class="wide" src="img/arboretum-cut.webp" alt="The arboretum before the crop tower: glass dome and farm on top, a balcony, and an empty room with a glass floor" loading="lazy"><p>You can also turn it in 3D: choose Crop tower at the top of the page, then “Before Dec 30”. The version with the low bowl under the farm is on the <a href="https://claude.ai/artifact/WUYLBkkCM4awo3bM9z5iuK">version 6 page</a>.</p></details></section>'''
h = h[:a] + arb + h[b:]; T0 = 666; T1 = T0 - 6 + 1
h = sub(h, (f"{T0} trees", f"{T1} trees"), ("The arboretum got a tall room with a glass floor on floor 2 on Dec 26. Floors, paths, plots, stairs and buildings are otherwise the same as version 6.", "Your crop tower and the grassoline plant went in on Dec 30, next to and under the rubber farm. Floors, paths, plots, stairs and buildings are otherwise the same as version 6."), (">Before Dec 26</button>", ">Before Dec 30</button>"))
open(OUT + "/index.html", "w").write(h)
j = open(OUT + "/app.js").read(); rd_ = lambda f: open(f).read().strip().split("\n")[-1].split(","); BS, MS = rd_("/tmp/bs2.csv"), rd_("/tmp/ms2.csv"); lights = next(c for n, m, c in PL_["totals"] if n == "enderio:block_painted_glowstone_solid")
print([l for l in j.split("\n") if "n: 'Arboretum'" in l])
j = sub(j, ("n: 'Arboretum', c: '#8cce3c', y: 55, r: 42, C: [264, 270] }", "n: 'Crop tower', c: '#8cce3c', y: 57, r: 44, C: [268, 264] }"), (f"{T0} trees", f"{T1} trees"),
  ("'32,201 marble dent for", f"'{num(int(MS[3]))} marble dent for"), ("80,440 marble panel for", f"{num(int(MS[4]))} marble panel for"), ("126,542 of the 143,727", f"{num(int(BS[5]))} of the {num(int(BS[2]))}"), ("The 8,126 lights", f"The {num(lights)} lights"),
  ("27 stairs between the floors, six inside the arboretum, and the round stair from the bio domes to floor 3.", "27 stairs between the floors, the stair round the tree in the crop tower and the stairs in the arboretum."),
  ("The arboretum now stands over the farm. Bio domes A and B, their circles and the round stair moved 10 blocks north so they join onto it. The stepped greenhouse stays where it was.", "The arboretum stands over the farm. On Dec 30 the crop tower took the place of the two bio domes north of it. The stepped greenhouse stays where it was."),
  (f"'{86} files.", f"'{len(PL_['rows'])} files."), ("7: 'the arboretum' }", "7: 'the crop tower' }"))
i = j.index("const asks = [") if "const asks = [" in j else None
print("asks at", i); open(OUT + "/app.js", "w").write(j)
print({n: os.path.getsize(OUT + "/" + n) for n in os.listdir(OUT) if n.endswith((".js", ".html"))})
j = open(OUT + "/app.js").read()
a = j.index("    ['No collisions between the arboretum and the floor plans"); b = j.index("\n", a)
j = j[:a] + """    ['Your crop tower and the grassoline plant, with your own outside kept', 'In the plan since Dec 30. Your exterior on both buildings, block for block, and my rework inside: four levels round the giant tree with 650 crops, and the grassoline plant on the glass floor under the rubber farm.'],
    ['Steel tank wall as the bracing accent, in painted cobble', '1,860 blocks of cobble painted as steel tank wall. Paint those in their own batch, because painted basalt uses the same block.'],
    ['No rock inside the borders of the crop tower plan', 'The turtles have a list of 6,681 blocks. Only the curved cavern wall and the reactor pool with its rock stay.'],
    ['No collisions between the arboretum and the floor plans, and a real room at the bottom', 'The room goes all the way down to floor 2, 13 high in the middle, outside floor 1\\'s circle. No plan shares a block with it.'],""" + j[b:]
a = j.index("    li('What goes into the glass-floor room?'"); b = j.index("\n", a); j = j[:a] + "    li('Which way do the machines face?', 'A plan can\\'t set which seed goes in, or which way machines and dynamos face. Tell me if you want a step by step list for setting up the crop tower and the grassoline plant.')," + j[b:]
j = sub(j, ("The arboretum is eight.", "The crop tower and arboretum together are 17."))
open(OUT + "/app.js", "w").write(j)
import subprocess
col_ = np.array([[0, 0, 0]] + [list(info[k][2]) if info[k][2] is not None else [150] * 3 for k in pal[1:]], float); kd = np.array([-1] + [info[k][3] for k in pal[1:]])
al = np.where(kd == -1, 0, np.where((kd == 1) | (kd == 3), .55, np.where(kd == 4, .9, 1.))); al[0] = 0
fo = np.array([0] + [meta[n]["floor"] for n in plans[1:]]); tw = np.array([False] + [n.startswith(("outer", "crop-tower", "grassoline", "arboretum-5", "arboretum-7")) for n in plans[1:]]); fo[tw] = 2
sk = np.array([False] + [n.startswith(("arboretum", "kept")) and not tw[i + 1] for i, n in enumerate(plans[1:])])
for f, r, k in ((1, 42, 4), (2, 74, 2)):
    m = (fo[P] == f) & ~sk[P]; m &= ~(tw[P] & (YY > 47)); img = np.full((N, N, 3), 16.); hh = np.zeros((N, N)); y = FL[f][0]
    for i in range(y - 1 - Y0, NY):
        g = (kd[V[i]] == 1) | (kd[V[i]] == 3); a_ = np.where(m[i], np.where(g & (img.max(2) <= 16), .96, al[V[i]]), 0)[..., None]; img = img * (1 - a_) + col_[V[i]] * a_; hh = np.where(a_[..., 0] > .8, i, hh)
    dd = hh - np.roll(np.roll(hh, 1, 0), 1, 1); sh = np.clip(1 + .07 * np.clip(dd, -4, 3), .66, 1.18); on = m.any(0); img = np.where(on[..., None], np.clip(img * sh[..., None], 0, 255), 16).astype(np.uint8)
    A_ = Image.fromarray(img).resize((N * 3, N * 3), 0); b = [(CX - r - X0) * 3, (CZ - r - Z0) * 3, (CX + r + 1 - X0) * 3, (CZ + r + 1 - Z0) * 3]; c = Image.new("RGB", (b[2] - b[0], b[3] - b[1]), (16, 16, 16)); c.paste(A_, (-b[0], -b[1])); c = c.resize((c.width * k, c.height * k), 0)
    a_ = np.array(c); old = Image.open(f"{OLD}/img/map-{f}.png"); assert old.size == c.size, (old.size, c.size); a_[(a_ == 16).all(2)] = (15, 20, 23); Image.fromarray(a_).save(f"{OUT}/img/map-{f}.png", optimize=True)
G, fl_ = [], []
for f in range(1, 8):
    t = open(f"{OUT}/floor-{f}.js").read(); L = json.loads(t[t.index("=", t.index("[%d]" % f)) + 1:].rstrip().rstrip(";"))
    for g in L:
        if g["l"] == "near": continue
        if g["l"] in ("plate", "walk"): fl_.append(len(G))
        G.append(g["g"])
json.dump(dict(pal=vp, groups=G, floor=fl_, bg=0x0f1417, shots=[dict(size=[1800, 1100], show=list(range(len(G))), pos=[-190, 300, 650], at=[221, 24, 275], fov=30, lc=[221, 30, 271], lr=235, out="/tmp/whole30.png")]), open("/tmp/w30.json", "w"))
r = subprocess.run(["node", B + "shot.mjs", "/tmp/w30.json"], capture_output=True, text=True, cwd=B); print([l for l in (r.stdout + r.stderr).split("\n") if l and "GL Driver" not in l])
Image.open("/tmp/whole30.png").convert("RGB").crop((130, 230, 1610, 1000)).save(OUT + "/img/whole.webp", quality=86)
