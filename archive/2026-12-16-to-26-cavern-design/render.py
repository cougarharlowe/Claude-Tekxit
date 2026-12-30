#!/usr/bin/env python3
"""Pictures from the plan files: floor maps (top down) and isometric views."""
import json, sys, glob, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1]
P = f"{OUT}/plans"
PIC = f"{OUT}/pictures"
CX, CZ, WALL_R = 221, 271, 192
COL = {
    "basalt": (66, 62, 66), "marble": (232, 228, 218), "glass": (126, 204, 222),
    "mstair": (196, 186, 170), "dglass": (140, 200, 226), "rib": (250, 248, 238),
    "dirt": (110, 86, 52), "mossy": (92, 122, 78), "stone": (128, 128, 128),
    "water": (54, 116, 220), "air": (40, 40, 44),
}
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONTR = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"


def font(sz, bold=True):
    try:
        return ImageFont.truetype(FONT if bold else FONTR, sz)
    except Exception:
        return ImageFont.load_default()


def load(name):
    d = json.load(open(f"{P}/{name}.json"))
    keys = [p["key"] for p in d["palette"]]
    return d, [(c[0], c[1], c[2], keys[c[3]], c[4] if len(c) > 4 else None) for c in d["cells"]]


summary = json.load(open(f"{OUT}/summary.json"))
all_plans = {os.path.basename(f)[:-5]: load(os.path.basename(f)[:-5]) for f in glob.glob(f"{P}/cavern-*.json") }


# ------------------------------------------------------------ floor maps
FLOOR_Y = {f["name"]: f["y"] for f in summary["floors"]}
NEXT_Y = {"floor-1": 62, "floor-2": 53, "floor-3": 44, "floor-4": 35, "floor-5": 26}


def floor_map(fname, s=3):
    y0 = FLOOR_Y[fname]
    r = [f for f in summary["floors"] if f["name"] == fname][0]["radius"]
    R = r + 31 if fname == "floor-5" else r + 4
    x0, z0 = CX - R, CZ - R
    W = 2 * R + 1
    top = {}
    for name, (d, cells) in all_plans.items():
        for (x, y, z, k, f) in cells:
            if y0 - 2 <= y < NEXT_Y[fname] and abs(x - CX) <= R and abs(z - CZ) <= R:
                if (x, z) not in top or y >= top[(x, z)][0]:
                    top[(x, z)] = (y, k)
    img = Image.new("RGB", (max(W * s, 620), W * s + 60), (24, 25, 29))
    px = img.load()
    dr = ImageDraw.Draw(img)
    # outer wall circle + rock
    for (x, z), (y, k) in top.items():
        c = COL[k]
        lift = (y - y0)
        if lift > 0:
            c = tuple(min(255, int(v * 1.0 + 18 * lift)) for v in c)
        if lift < 0:
            c = tuple(int(v * 0.75) for v in c)
        X, Z = (x - x0) * s, (z - z0) * s + 60
        for a in range(s):
            for b in range(s):
                px[X + a, Z + b] = c
    # wall ring and reactor box
    dr.ellipse([(CX - WALL_R - x0) * s, (CZ - WALL_R - z0) * s + 60, (CX + WALL_R - x0 + 1) * s, (CZ + WALL_R - z0 + 1) * s + 60], outline=(120, 120, 128), width=2)
    if fname == "floor-1":
        dr.rectangle([(223 - x0) * s, (269 - z0) * s + 60, (258 - x0) * s, (306 - z0) * s + 60], outline=(230, 60, 110), width=2)
        dr.text(((226 - x0) * s, (276 - z0) * s + 60), "reactor zone", fill=(240, 90, 130), font=font(14))
    # labels for domes and pads
    for dm in summary["domes"]:
        if dm["floor"] == fname:
            x, _, z = dm["centre"]
            dr.text(((x - x0) * s, (z - z0) * s + 60), dm["title"], fill=(255, 255, 255), font=font(15), anchor="mm", stroke_width=3, stroke_fill=(0, 0, 0))
    pads = json.load(open(f"{OUT}/padlists/{fname}.json"))
    fs = font(9 if s <= 3 else 11, False)
    for p in pads:
        cx = (p["min"][0] + p["max"][0]) / 2; cz = (p["min"][1] + p["max"][1]) / 2
        dr.text(((cx - x0 + .5) * s, (cz - z0 + .5) * s + 60), p["id"].split("-")[1].lstrip("0"), fill=(200, 196, 186), font=fs, anchor="mm")
    fl = [f for f in summary["floors"] if f["name"] == fname][0]
    dr.text((12, 10), f"{fname.replace('-', ' ').title()} (plate y {y0}): {fl['pattern']}", fill=(244, 236, 216), font=font(24))
    dr.text((12, 38), f"{fl['pads']} numbered pads. North is up. 1 block = {s} px", fill=(200, 196, 186), font=font(14, False))
    img.save(f"{PIC}/map-{fname}.png")
    return img


# ------------------------------------------------------------ isometric
def iso(cells, path, t=4, view="nw", bg=(24, 25, 29), title=None, crop=True, hide_under=False):
    # camera from the north-west looking south-east (or north-east)
    occ = {}
    for (x, y, z, k, f) in cells:
        if k == "air":
            continue
        occ[(x, y, z)] = k
    if not occ:
        return
    def proj(x, y, z):
        if view == "nw":
            return (z - x) * t, -(x + z) * t * 0.5 - y * t * 1.15
        return (x + z) * t, -(z - x) * t * 0.5 - y * t * 1.15
    pts = [proj(x, y, z) for (x, y, z) in occ]
    minx = min(p[0] for p in pts) - 2 * t; maxx = max(p[0] for p in pts) + 2 * t
    miny = min(p[1] for p in pts) - 3 * t; maxy = max(p[1] for p in pts) + 3 * t
    off_top = 50 if title else 0
    W, H = int(maxx - minx) + 1, int(maxy - miny) + 1 + off_top
    img = Image.new("RGB", (W, H), bg)
    dr = ImageDraw.Draw(img)
    if view == "nw":
        order = sorted(occ, key=lambda c: -(c[0] + c[2]) + 0.87 * c[1])
        lnb = lambda x, y, z: (x, y, z - 1)
        rnb = lambda x, y, z: (x - 1, y, z)
    else:
        order = sorted(occ, key=lambda c: -(c[2] - c[0]) + 0.87 * c[1])
        lnb = lambda x, y, z: (x, y, z - 1)
        rnb = lambda x, y, z: (x + 1, y, z)
    h = t * 1.15
    for (x, y, z) in order:
        k = occ[(x, y, z)]
        c = COL[k]
        sx, sy = proj(x, y, z)
        sx -= minx; sy -= miny - off_top
        if (x, y + 1, z) not in occ:
            dr.polygon([(sx, sy - t * 0.5), (sx + t, sy), (sx, sy + t * 0.5), (sx - t, sy)], fill=c)
        if lnb(x, y, z) not in occ:
            dr.polygon([(sx - t, sy), (sx, sy + t * 0.5), (sx, sy + t * 0.5 + h), (sx - t, sy + h)], fill=tuple(int(v * 0.72) for v in c))
        if rnb(x, y, z) not in occ:
            dr.polygon([(sx + t, sy), (sx, sy + t * 0.5), (sx, sy + t * 0.5 + h), (sx + t, sy + h)], fill=tuple(int(v * 0.86) for v in c))
    if title:
        dr.text((14, 12), title, fill=(244, 236, 216), font=font(24))
    img.save(path)
    return img


if __name__ == "__main__":
    for f in summary["floors"]:
        floor_map(f["name"], s=4 if f["name"] in ("floor-1", "floor-2") else 3)
    # each biosphere alone, big
    for dm in summary["domes"]:
        d, cells = all_plans[dm["plan"]]
        iso(cells, f"{PIC}/bio-{dm['key']}.png", t=9, title=None)
    # everything together, north half (z <= 274), seen from the north-west
    cells = []
    for name, (d, cs) in all_plans.items():
        cells += cs
    north = [c for c in cells if c[2] <= 276 or c[1] >= 62]
    iso(north, f"{PIC}/cavern-north-iso.png", t=4, view="nw")
    iso(north, f"{PIC}/cavern-north-ne.png", t=3, view="ne")
    cluster = [c for c in cells if 236 <= c[0] <= 340 and 192 <= c[2] <= 296 and (c[1] >= 26)]
    cluster = [c for c in cluster if not (c[1] in (26, 35, 44, 53) and c[3] in ("basalt",))]
    iso(cluster, f"{PIC}/bio-cluster.png", t=7, view="ne")
    allc = cells
    iso(allc, f"{PIC}/cavern-all-iso.png", t=3, view="nw")
    # close-up of the north side: towers, glass blocks, floating platforms and bridges
    close = [c for c in cells if 140 <= c[0] <= 290 and 110 <= c[2] <= 215 and c[1] >= 17]
    iso(close, f"{PIC}/factory-closeup.png", t=6, view="nw")
    # exploded view: floor 4's four layer plans pulled apart so you can see how they stack
    ex = []
    for li, ln in enumerate(["cavern-f4-1-pads", "cavern-f4-2-paths", "cavern-f4-3-plaza", "cavern-f4-4-features", "cavern-f4-5-buildings"]):
        if ln in all_plans:
            ex += [(x, y + li * 14, z, k, f) for (x, y, z, k, f) in all_plans[ln][1] if 150 <= x <= 300 and 160 <= z <= 300]
    iso(ex, f"{PIC}/layers-exploded-f4.png", t=3, view="nw")
    south_floor = [c for c in cells if c[1] <= 40]
    print("done")
