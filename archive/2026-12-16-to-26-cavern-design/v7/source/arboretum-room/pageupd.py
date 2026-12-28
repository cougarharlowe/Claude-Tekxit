"""Update the version 7 page for the arboretum room (Dec 26 2026). Copies the live page folder, then changes only what the room touches."""
import json, os, pickle, re, shutil
import numpy as np
from PIL import Image
from base import *
from vox import pack
OLD, OUT = "/home/user/cavern/page_v7", "/home/user/cavern/page_v7b"; shutil.rmtree(OUT, ignore_errors=True); shutil.copytree(OLD, OUT)
Q = pickle.load(open("design.pkl", "rb")); Zd = np.load("design.npz"); V, P = Zd["V"], Zd["P"]; pal, info, plans, meta = Q["pal"], Q["info"], Q["plans"], Q["meta"]; S, H = Q["stats"], Q["hall"]
W_ = json.load(open("world.json")); PL_ = json.load(open("plans.json")); vp = W_["pal"]
s = open(OUT + "/data.js").read(); DATA = json.loads(s[len("self.DATA="):].rstrip().rstrip(";")); assert DATA["pal"] == vp

# ---------------------------------------------------------------- 3D data: floors 1, 2, 3, the arboretum with what lies round its foot, and the arboretum before the change
seen = {(tuple(c), k): i for i, (c, k) in enumerate(vp) if i}; vmap = np.array([0] + [0 if info[k][3] == -1 else seen[(tuple(info[k][2]), info[k][3])] for k in pal[1:]], np.uint8)
def grp(sel, cut):
    m = np.isin(P, [i for i, n in enumerate(plans) if i and sel(n)]) & (vmap[V] > 0) & cut; y, z, x = np.nonzero(m); return pack(np.stack([x + X0, y + Y0, z + Z0, vmap[V[m]]], 1), vp)
box = lambda x0, x1, z0, z1, y0=0, y1=99: np.broadcast_to((XX >= x0) & (XX <= x1) & (ZZ >= z0) & (ZZ <= z1), V.shape) & (YY >= y0) & (YY <= y1)
extra = {2: [dict(l="near", g=grp(lambda n: n.startswith(("arboretum-5", "arboretum-6", "arboretum-7")), box(0, 999, 0, 999, 44, 52)))],
         7: [dict(l="near", floor=1, g=grp(lambda n: n.startswith(("floor-2-1", "floor-2-2", "floor-2-3", "floor-2-5")), box(232, 312, 234, 310))), dict(l="near", g=grp(lambda n: n.startswith(("floor-2-6", "floor-2-7", "stairs-3-to-2")), box(232, 312, 234, 310))),
             dict(l="near", floor=1, g=grp(lambda n: n.startswith(("floor-3-1", "floor-3-2", "floor-3-3")), box(232, 312, 234, 326))), dict(l="near", g=grp(lambda n: n.startswith(("floor-3-6", "floor-3-7", "building-21")), box(232, 312, 234, 326)))]}
for f in (1, 2, 3, 7):
    L_ = [dict(l=g["l"], g=g["g"]) for g in W_["groups"] if g["f"] == f] + extra.get(f, [])
    open(f"{OUT}/floor-{f}.js", "w").write("(self.CAV=self.CAV||{})[%d]=%s;" % (f, json.dumps(L_, separators=(",", ":"))))
for f in (1, 7):
    t = open(f"{OLD}/floor-{f}.js").read(); assert t.startswith("(self.CAV=self.CAV||{})[%d]=" % f); open(f"{OUT}/floor-7{f}.js", "w").write(t.replace("[%d]=" % f, "[7%d]=" % f, 1))

# ---------------------------------------------------------------- data
DATA["tours"]["7"] = json.load(open("tour7.json"))
p = DATA["places"]; mv = "Kept from version 4. It moved 10 blocks north so it joins onto the arboretum."
p["1"] = [q for q in p["1"] if q["n"] != "Arch into the arboretum"] + [dict(n="Door to the arboretum", x=258, z=268, y=57, r=6, k="kept", m="", t="Floor 1 leads straight onto the balcony above the glass-floor room.")]
n2 = len(p["2"]); p["2"] = [q for q in p["2"] if not (q["n"] == "Rusted plate court" and q["x"] == 278 and q["z"] == 271)]; assert len(p["2"]) == n2 - 1
i = next(k for k, q in enumerate(p["2"]) if q.get("hide")); p["2"].insert(i, dict(n="Arboretum, glass-floor room", x=272, z=275, y=54, r=16, k="kept", m="", t="25 by 37 blocks, 13 high in the middle. The floor is glass, so you look down onto floor 3."))
keep7 = [q for q in p["7"] if q["n"] not in ("Ring of plots", "Sunken floor")]
p["7"] = keep7[:2] + [dict(n="Balcony", x=262, z=280, y=54, r=8, k="own", m="", t="Same height as floor 1, with a 3-wide path and a flowering hedge round the opening. Two stairs go down to the glass floor, two go up to the farm."),
  dict(n="Glass-floor room", x=268, z=276, y=45, r=12, k="own", m="", t="On floor 2's deck. 25 by 37 blocks, 13 high in the middle, with a gate on each side. The path runs in a ring round the glass, and there are about 230 free blocks along the walls."),
  dict(n="Prism Lab, seen from above", x=266, z=283, y=36, r=10, k="lib", m="", t="The lab's roof is open under the glass floor, so there is only one sheet of glass between the two rooms.")] + keep7[2:]
st = DATA["stats"]
def shift(f, **k):
    for a, b in k.items(): st[str(f)][a] += b
shift(1, plots=56, paths=9, total=65, trees=-1); st["1"]["tree_kinds"]["ball"] -= 1
shift(2, plots=-625, paths=-178, garden=-292, buildings=1095, trees=-3)
old = pickle.load(open("../v7/design.pkl", "rb"))["pal"]; V0, P0 = (np.load("../v7/design.npz")[k] for k in "VP")
b3 = [(271, 293), (281, 289), (286, 281)]
for x, z in b3:                                                                                            # which kinds they were
    c = [old[v] for v in V0[46 - Y0:50 - Y0, z - Z0 - 2:z - Z0 + 3, x - X0 - 2:x - X0 + 3].ravel() if v and "leaves" in info[old[v]][0]]; k = max(set(c), key=c.count); kd = "maple" if "maple" in info[k][4].lower() else "autumn"; st["2"]["tree_kinds"][kd] -= 1; print("tree gone", x, z, k, kd)
DATA["rows"], DATA["totals"] = PL_["rows"], PL_["totals"]
open(OUT + "/data.js", "w").write("self.DATA=" + json.dumps(DATA, separators=(",", ":")) + ";")

# ---------------------------------------------------------------- maps and pictures
R = "/home/user/cavern/ref/"
for f in (1, 2, 3):
    r = {1: 42, 2: 74, 3: 106}[f]; A_ = Image.open(f"{R}mb{f}.png"); b = [(CX - r - X0) * 3, (CZ - r - Z0) * 3, (CX + r + 1 - X0) * 3, (CZ + r + 1 - Z0) * 3]; c = Image.new("RGB", (b[2] - b[0], b[3] - b[1]), (16, 16, 16)); c.paste(A_, (-b[0], -b[1]))
    k = {1: 4, 2: 2, 3: 2}[f]; c = c.resize((c.width * k, c.height * k), 0); a = np.array(c); a[(a == 16).all(2)] = (15, 20, 23); Image.fromarray(a).save(f"{OUT}/img/map-{f}.png", optimize=True)
os.rename(OUT + "/img/arboretum-cut.webp", OUT + "/img/arboretum-cut-before.webp"); os.remove(OUT + "/img/arb-under.webp")
for n, o, w_ in (("h-cut", "arboretum-cut", 1500), ("p-room", "arb-room", 1200), ("p-down", "arb-down", 1200), ("p-up", "arb-up", 1200), ("p-balcony", "arb-balcony", 1200), ("h-out-se", "arb-out", 1200)):
    i = Image.open(f"{R}{n}.png").convert("RGB"); i.resize((w_, round(i.height * w_ / i.width)), 1).save(f"{OUT}/img/{o}.webp", quality=84)

# ---------------------------------------------------------------- texts
trees = sum(st[str(f)]["trees"] for f in FL); dn = lambda f, k: int(np.isin(P, [i for i, n in enumerate(plans) if n.startswith(f)])[k].sum()); num = lambda n: f"{n:,}"
def sub(t, *prs):
    for a, b in prs: assert t.count(a) == 1, (t.count(a), a); t = t.replace(a, b)
    return t
h = open(OUT + "/index.html").read(); a = h.index('<section class="wrap" id="arb">'); b = h.index("</section>", a) + 10
deck_n = int((np.isin(P[53 - Y0], [plans.index("arboretum-3-under")]) & (V[53 - Y0] > 0)).sum())
arb = f'''<section class="wrap" id="arb"><h2>The arboretum</h2>
<p>New on Dec 26: the arboretum now stands on floor 2. The low bowl that hung under your farm cut through floor 1 and left only three blocks of space on floor 2, so it is gone. In its place is a tall glass room with a glass floor that looks down onto floor 3. No block of the arboretum shares a spot with a floor plan any more.</p>
<img class="wide" src="img/arboretum-cut.webp" alt="The arboretum cut in half: glass dome and farm on top, a balcony, the tall room with its glass floor, and floor 3 with the lab below" loading="lazy">
<div class="twin" role="table" aria-label="Levels from top to bottom"><div role="row" class="th"><span role="columnheader">From the farm up</span><span role="columnheader">Under the farm</span></div>
<div role="row"><span role="cell"><b>Garden and your farm</b> at height 62, 12 trees</span><span role="cell"><b>Lit glass ceiling</b> at height 58, with 3 free blocks above it for pipes and cables</span></div>
<div role="row"><span role="cell"><b>Two stairs up</b> on the north side</span><span role="cell"><b>Balcony</b> at height 53, level with floor 1, {num(deck_n)} blocks, with a door from floor 1</span></div>
<div role="row"><span role="cell"><b>Canopy walk</b> at height 71, 3 wide between hedges, vines over the edge</span><span role="cell"><b>Two stairs down</b> along the north wall</span></div>
<div role="row"><span role="cell"><b>Glass roof</b> at height 76</span><span role="cell"><b>Glass-floor room</b> on floor 2 at height 44, 25 by 37 blocks, 13 high in the middle and 8 under the balcony</span></div></div>
<h3>The glass floor</h3>
<p>{H["OP"].sum() and int(((V[44 - Y0] == pal.index("shale")) & (P[44 - Y0] == plans.index("arboretum-5-glass-floor"))).sum())} blocks of the same shale glass as your hallway floors, set between basalt beams with a light where they cross. The north side looks onto floor 3's garden. The south side looks straight into the Prism Lab, because I opened the lab's roof under it, so whatever machines you put in there show through the floor. From floor 3 you can look up through it as well.</p>
<div class="walks" style="grid-template-columns:repeat(auto-fit,minmax(min(100%,420px),1fr))"><img src="img/arb-room.webp" alt="The room from its south gate: glass floor, balcony with hanging greenery, two stairs at the back" loading="lazy"><img src="img/arb-down.webp" alt="Looking down through the glass floor into the lab and the garden on floor 3" loading="lazy"></div><div class="walks" style="margin-top:12px"><img src="img/arb-up.webp" alt="Looking up through the glass floor from floor 3's garden" loading="lazy"><img src="img/arb-balcony.webp" alt="On the balcony, looking over the hedge into the room" loading="lazy"><img src="img/arb-canopy.webp" alt="On the canopy walk, looking over the trees to the stairs" loading="lazy"><img src="img/arb-out.webp" alt="The arboretum from outside, standing on floor 2, with floor 1 behind it" loading="lazy"></div>
<h3 style="margin-top:26px">What it could be</h3>
<p>I would make it your wood and rubber works. The farm is right above it, there are about 230 free blocks along the walls for machines and storage, and the middle stays open so you can look down. The path rings the glass and leaves through a gate on each side, and the stairs from floor 3 come up right at the east gate.</p>
<p>The farm, its soil and pipes, your hallways and the cliff on the east side stay as they are.</p>
<details><summary>How it looked before Dec 26</summary><img class="wide" src="img/arboretum-cut-before.webp" alt="The older arboretum cut in half, with a low bowl hanging under the farm" loading="lazy"><p>You can also turn it in 3D: choose Arboretum at the top of the page, then “Before Dec 26”.</p></details></section>'''
h = h[:a] + arb + h[b:]
h = sub(h, ("670 trees, about 12,600 small plants, and 49 garden rooms and 24 ponds", f"{trees} trees, about 12,500 small plants, and 48 garden rooms and 24 ponds"),
    ("Floors, paths, machine plots, stairs and buildings are the same as version 6. Nothing here is built or loaded in your world yet.", "The arboretum got a tall room with a glass floor on floor 2 on Dec 26. Floors, paths, plots, stairs and buildings are otherwise the same as version 6."),
    ('<button class="b" id="cut" aria-pressed="true" hidden>Close it up</button>', '<button class="b" id="cut" aria-pressed="true" hidden>Close it up</button><button class="b" id="before" aria-pressed="false" hidden>Before Dec 26</button>'))
open(OUT + "/index.html", "w").write(h)

t = open(OUT + "/app.js").read(); BS = open("/tmp/bs.csv").read().strip().split("\n")[-1].split(","); MS = open("/tmp/ms.csv").read().strip().split("\n")[-1].split(","); tb, pb = int(BS[2]), int(BS[5]); lights = next(c for n, m, c in PL_["totals"] if n == "enderio:block_painted_glowstone_solid")
t = sub(t, ("n: 'Arboretum', c: '#8cce3c', y: 60, r: 40, C: [262, 268] }", "n: 'Arboretum', c: '#8cce3c', y: 55, r: 42, C: [264, 270] }"),
    ("['An arboretum that works like a biosphere, with the space on top repeated underneath', 'One glass shell round the rubber farm. The same shape is mirrored below it, empty, for whatever you want to build.'],",
     "['An arboretum that works like a biosphere, with room to build underneath', 'One glass dome round the rubber farm, and a tall glass room below it that stands on floor 2.'],\n    ['No collisions between the arboretum and the floor plans, and a real room at the bottom', 'The low bowl under the farm is gone. The new room goes all the way down to floor 2, 13 high in the middle, outside floor 1\\'s circle. 227 blocks of floor 1 used to run through the old bowl. Now no plan shares a block with it.'],\n    ['Glass floor in the bottom room, to see through to the next floor', '357 blocks of shale glass between basalt beams. You look down onto the garden and into the Prism Lab on floor 3.'],"),
    ("Done. 3,701 blocks of floor all round the hole", f"Done. {num(st['1']['total'])} blocks of floor all round the hole"),
    ("670 trees, about 12,600 small plants", f"{trees} trees, about 12,500 small plants"),
    ("32,172 marble dent for", f"{num(int(MS[3]))} marble dent for"), ("80,251 marble panel for", f"{num(int(MS[4]))} marble panel for"), ("about 24,600 dent and 16,200 panel", "about 24,700 dent and 16,000 panel"),
    ("126,689 of the 144,257", f"{num(pb)} of the {num(tb)}"), ("The 8,085 lights", f"The {num(lights)} lights"),
    ("'27 stairs between the floors, four inside the arboretum, and", "'27 stairs between the floors, six inside the arboretum, and"),
    ("['Separate plans per layer', '83 files.", f"['Separate plans per layer', '{len(PL_['rows'])} files."),
    ("li('Is the arboretum in the right place?', 'You asked for the space on top to be repeated underneath, and I took the space on top to be your rubber farm. If you meant the pond or another spot, tell me and I will move it.'),", "li('What goes into the glass-floor room?', 'I would make it your wood and rubber works, with the machines along the walls. If you have something else in mind, tell me and I will plan the machines and pipes for it.'),"),
    ("The arboretum is five. Each", "The arboretum is eight. Each"),
    # viewer: what stands round the arboretum's foot, and the version before the change
    ("q = S.group(m, g.l === 'plate' || g.l === 'walk');", "q = S.group(m, g.floor || g.l === 'plate' || g.l === 'walk');"),
    ("const on = mode === 0 || +f === mode || mode === 6 && +f === 3 || mode === 7 && +f === 1;", "const on = mode === 0 ? +f < 10 && l !== 'near' : mode === 7 ? before ? +f > 10 : +f === 1 || +f === 7 : +f === mode || mode === 6 && +f === 3;"),
    ("f === 7 ? [1, 7] : [f];", "f === 7 ? before ? [71, 77] : [1, 7] : [f];"),
    ("$('#cut').hidden = f !== 7; cutAt", "$('#cut').hidden = $('#before').hidden = f !== 7; cutAt"),
    ("let opened = true; const plane = S && new THREE.Plane(new THREE.Vector3(-1, 0, 0), 269);", "let opened = true, before = false; const plane = S && new THREE.Plane(new THREE.Vector3(-1, 0, 0), 273.02);"),
    ("for (const p of D.places[f] || []) {", "for (const p of f === 7 && before ? [] : D.places[f] || []) {"),
    ("mode === 7 && opened && p.x > 270", "mode === 7 && opened && p.x > 273"),
    ("$('#top').onclick", "$('#before').onclick = () => { before = !before; $('#before').setAttribute('aria-pressed', before); show(7); };\n    $('#top').onclick"),
    ("S.cam.lookAt(p[0] + Math.sin(step.d) * 10, y - .35 +", "S.cam.lookAt(p[0] + Math.sin(step.d) * 10, y - .35 - (p[3] || 0) * 7.5 +"),
    ("$('#walk').hidden = f === 0;", "$('#walk').hidden = f === 0 || f === 7 && before;"))
t = sub(t, ("q = at(Math.min(n, wt + 5)), r = at(Math.min(n, wt + 9));", "q = at(Math.min(n, wt + (mode === 7 ? 2 : 5))), r = at(Math.min(n, wt + (mode === 7 ? 4 : 9)));"),
        ("self.CAVE = { S,", "self.CAVE = { S, jump: t => { wt = t; step.d = undefined; dirty = true; },"))
open(OUT + "/app.js", "w").write(t); shutil.copy("page/vox.js", OUT); shutil.copy("page/scene.js", OUT)
print("trees", trees, "balcony", deck_n, "lights", lights, {f: (st[str(f)]["plots"], st[str(f)]["paths"], st[str(f)]["garden"], st[str(f)]["buildings"], st[str(f)]["total"]) for f in FL}); print({n: os.path.getsize(OUT + "/" + n) for n in os.listdir(OUT) if n.endswith((".js", ".html"))})
