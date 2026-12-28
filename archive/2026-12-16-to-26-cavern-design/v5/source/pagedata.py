import csv, json, math, os, pickle, shutil
import numpy as np
from PIL import Image
from base import *
Q = pickle.load(open("design.pkl", "rb")); S = Q["stats"]; DO = pickle.load(open("doors.pkl", "rb")); PL_ = json.load(open("plans.json")); T = json.load(open("tours.json"))
OUT = "/home/user/cavern/page_v5"; shutil.rmtree(OUT, ignore_errors=True); os.makedirs(OUT + "/img")
fix = lambda s: s.replace("\u00e2\u20ac\u2122", "'").replace("â€™", "'")
eq = {}
for r in csv.DictReader(open(D + "schematics/Reference/Equipment.csv", encoding="utf-8-sig")): eq.setdefault(r["Design"], []).append(fix(r["Purpose"]))
where = {p["n"] or p["slug"]: p for p in Q["placed"] if p["slug"][0] != "#"}
FN = {1: "floor 1", 2: "floor 2", 3: "floor 3", 4: "floor 4", 5: "floor 5", 35: "sky walk"}
lib = []
for n in list(range(1, 33)) + ["arc-foundry", "trident-works", "split-refinery", "seed-vault"]:
    b = Lib(n); d = DO[n]; p = where.get(n); sl = b.slug.replace("ow-", "")
    lib.append(dict(n=b.name, img=f"t-{sl}.webp", mod=fix(b.mod), use=eq.get(b.slug, []), at=FN[p["level"]] if p else "", f=(6 if p["level"] == 35 else p["level"]) if p else 0, size=[b.a.shape[2], b.a.shape[1], b.a.shape[0]],
                    doors=len(d["doors"]), lad=len({(q[1], q[2]) for q in d["lad"]}), before=round(100 * d["before"][0] / max(1, d["before"][1])), after=round(100 * d["reached"] / max(1, d["total"]))))
own_txt = dict(fuller=("Fuller sphere", "Montreal Biosphere", "The shell is the version 4 one, block for block. New: four doorways, a garden floor and a stair to its decks."),
  flowerdome=("Flower dome", "Gardens by the Bay, Singapore", "Leaning glass hall held by arched marble ribs."), lotus=("Lotus hall", "ArtScience Museum, Singapore", "Nine petals of different heights round a pool."),
  ammonite=("Ammonite greenhouse", "an ammonite shell", "You walk in at the wide mouth and spiral to the middle."), coolingtower=("Cooling tower garden", "power station cooling towers", "Open at the top, planted inside."),
  gasholder=("Gas holder", "Vienna Gasometers", "Round brick-style drum with a glass and basalt dome."), geodesic=("Low geodesic greenhouse", "the Climatron, St. Louis", "A flat dome that fits under the next floor."),
  shafthall=("Shaft hall", "Zollverein coal mine, Essen", "Framed cubes under a winding tower."), mill=("Glasshouse mill", "Bombay Sapphire distillery", "Old mill hall with two glasshouses pouring out of it."),
  modules=("Stacked modules", "Habitat 67 and the Nakagin Capsule Tower", "Boxes with round windows and a garden on every roof."), greenslope=("Green-roof hall", "CopenHill, Copenhagen", "Factory hall you can walk over: the roof is a garden path."),
  silos=("Silo row", "converted grain silos", "Eight silos with a glass gallery on top."), lattice=("Lattice tower", "Shukhov's lattice towers", "From version 4, now with a stair inside."), glassblock=("Glass block", "Van Nelle factory, Rotterdam", "From version 4, now with stairs between its storeys."),
  sawtooth=("Sawtooth hall", "north-light factory roofs", "From version 4, the everyday machine hall."), diamond=("Diamond hall", "set at 45 degrees like your brain room", "From version 4."), wavehall=("Wave hall", "curved-roof assembly halls", "Roof rolls in a wave, open sides."),
  pavilion=("Garden pavilion", "Japanese tea houses", "A quiet stop in the gardens."), amphitheatre=("Garden amphitheatre", "stepped turf rings", "Seats of grass round a small stage."), moongate=("Moon gate", "Chinese garden gates", "A round doorway over a wandering path."), seedpod=("Hanging seed pod", "suspended capsule greenhouses", "Glass pod off the edge of floor 4, reached from a balcony."))
own = [dict(k=k, n=v[0], after=v[1], t=v[2], img=f"t-{k}.webp") for k, v in own_txt.items()]
for f_ in [q["img"] for q in lib + own]: shutil.copy("pics/" + f_, OUT + "/img/" + f_)
places = {}
for p in Q["placed"]:
    f = 6 if p["level"] == 35 else p["level"]; zc, xc = np.array(nd.center_of_mass(p["mask"])) + [Z0, X0]
    places.setdefault(f, []).append(dict(n=p["name"], x=round(float(xc), 1), z=round(float(zc), 1), y=p["y"] + p["size"][1], r=round(max(p["size"][0], p["size"][2]) / 2), k="own" if p["slug"][0] == "#" else "lib", m=fix(p["mod"])))
for f in FL:
    for m in S[f]["mine"]: places[f].append(dict(n=m["name"], x=m["x"], z=m["z"], y=m["y"] + m["size"][1], r=round(max(m["size"][0], m["size"][2]) / 2), k="own", m=""))
    for nm, x, z in S[f]["special"]:
        if nm in ("teahouse", "amphitheatre"): places[f].append(dict(n={"teahouse": "Garden pavilion", "amphitheatre": "Garden amphitheatre"}[nm], x=x, z=z, y=FL[f][0] + 7, r=9, k="own", m=""))
places[1] += [dict(n="Bio dome A, Eden bubbles", x=258, z=250, y=74, r=11, k="kept", m=""), dict(n="Bio dome B, triple spheres", x=278, z=246, y=74, r=12, k="kept", m=""), dict(n="Stepped greenhouse", x=298, z=258, y=78, r=11, k="kept", m="")]
places[3].append(dict(n="Round stair to the biospheres", x=258, z=251, y=60, r=10, k="kept", m=""))
im_ = {}
for f in FL:
    r = {1: 42, 2: 74, 3: 106, 4: 146, 5: 190}[f]; A_ = Image.open(f"/home/user/cavern/ref/f{f}.png")
    b = [(CX - r - X0) * 3, (CZ - r - Z0) * 3, (CX + r + 1 - X0) * 3, (CZ + r + 1 - Z0) * 3]; c = Image.new("RGB", (b[2] - b[0], b[3] - b[1]), (16, 16, 16)); c.paste(A_, (-b[0], -b[1]))
    if f <= 3: k = {1: 4, 2: 2, 3: 2}[f]; c = c.resize((c.width * k, c.height * k), 0)
    a = np.array(c); a[(a == 16).all(2)] = (15, 20, 23); Image.fromarray(a).save(f"{OUT}/img/map-{f}.png", optimize=True); im_[f] = r
Image.open("pics/raw-whole.png").convert("RGB").crop((130, 230, 1610, 1000)).save(OUT + "/img/whole.webp", quality=86)
for n, o in (("w5-60", "walk-5"), ("w4-180", "walk-4"), ("w5-600", "walk-5b"), ("w3-300", "walk-3")): Image.open(f"pics/raw-{n}.png").convert("RGB").resize((900, 540), 1).save(f"{OUT}/img/{o}.webp", quality=84)
W_ = json.load(open("world.json"))
for f in range(1, 7):
    open(f"{OUT}/floor-{f}.js", "w").write("(self.CAV=self.CAV||{})[%d]=%s;" % (f, json.dumps([dict(l=g["l"], g=g["g"]) for g in W_["groups"] if g["f"] == f], separators=(",", ":"))))
data = dict(pal=W_["pal"], tours=T, places=places, lib=lib, own=own, maps=im_, stats={f: {k: S[f][k] for k in ("plots", "paths", "garden", "pond", "buildings", "trees", "total", "balconies", "pods", "gates", "n_plots", "plot_sizes")} for f in FL}, rows=PL_["rows"], totals=PL_["totals"])
open(OUT + "/data.js", "w").write("self.DATA=" + json.dumps(data, separators=(",", ":"), default=float) + ";")
shutil.copy("page/vox.js", OUT); shutil.copy("page/scene.js", OUT)
z = [q["n"] for q in lib if q["before"] == 0]; print("no way in:", len(z), z); print("below 90 after:", [(q["n"], q["after"]) for q in lib if q["after"] < 90]); print("spare:", [q["n"] for q in lib if not q["f"]])
print("plots", sum(S[f]["n_plots"] for f in FL), "trees", sum(S[f]["trees"] for f in FL), "balconies", sum(S[f]["balconies"] for f in FL), {f: len(Q["flights"].get(f, [])) for f in FL}); t = {k: sum(S[f][k] for f in FL) for k in ("plots", "paths", "garden", "buildings", "total")}; print(t)
print({f: (S[f]["n_plots"], S[f]["plot_sizes"], [q["n"] for q in places[f]]) for f in FL})
for n in ("index.html", "app.js"): shutil.copy("page/" + n, OUT)
import base64, glob, os
T = {os.path.basename(p): "data:image/webp;base64," + base64.b64encode(open(p, "rb").read()).decode() for p in sorted(glob.glob(OUT + "/img/t-*.webp"))}
open(OUT + "/thumbs.js", "w").write("// Building pictures, by file name\nself.PICS = " + json.dumps(T, indent=0) + ";\n")
for p in glob.glob(OUT + "/img/t-*.webp"): os.remove(p)
