#!/usr/bin/env python3
"""Turn a room design into turtle dig jobs.

    python3 planner/plan_room.py rooms/brain-room.json --out out/brain-room [--scan scan.npz --palette palette.json --tiles tiles.json]

Room spec (JSON):
{
  "name": "brain-room",
  "box": {"min": [x, y, z], "max": [x, y, z]},     inclusive corners of the space to dig
  "entrance": [x, y, z],                           an open spot next to the room where turtles start
  "homes": [[x, y, z, f], ...],                    one per turtle (optional; default: the entrance)
  "turtles": 2,                                    how many turtles share the room
  "split": "x" | "z" | "auto",                     strips along this axis (default auto = longest side)
  "noDig": [{"min": [...], "max": [...]}],         your base: never dig here
  "onForeign": "skip" | "stop"
}

Writes one job per turtle (<name>-<k>.json, ready for the base computer's jobs/queue or
jobs/library), plus <name>-report.md with block counts, time and fuel estimates, and any
problems found in the scan (machines, chests or lava inside the room).
"""
import argparse
import json
import math
import re
from pathlib import Path

HERE = Path(__file__).resolve().parent
BLOCKS = json.loads((HERE.parent / "shared" / "blocks.json").read_text())


def lua_pattern_to_regex(p):
    """Enough of Lua patterns for blocks.json: %w %a %d %p %. and anchors."""
    out = []
    i = 0
    while i < len(p):
        c = p[i]
        if c == "%" and i + 1 < len(p):
            n = p[i + 1]
            out.append({"w": r"[A-Za-z0-9]", "a": r"[A-Za-z]", "d": r"\d", "p": r"[^\w\s]", "s": r"\s"}.get(n, re.escape(n)))
            i += 2
            continue
        out.append(c if c in "^$*+?.[]-" else re.escape(c))
        i += 1
    return re.compile("".join(out))


NATURAL = [lua_pattern_to_regex(p) for p in BLOCKS["natural"]]
PROTECTED = [lua_pattern_to_regex(p) for p in BLOCKS["protected"]]
LIQUIDS = [lua_pattern_to_regex(p) for p in BLOCKS["liquids"]]


def classify(name):
    if name in (None, "", "minecraft:air"):
        return "air"
    if any(r.search(name) for r in LIQUIDS):
        return "liquid"
    if any(r.search(name) for r in PROTECTED):
        return "protected"
    if any(r.search(name) for r in NATURAL):
        return "natural"
    return "foreign"


def norm_box(b):
    lo = [min(b["min"][i], b["max"][i]) for i in range(3)]
    hi = [max(b["min"][i], b["max"][i]) for i in range(3)]
    return {"min": lo, "max": hi}


def size(b):
    return [b["max"][i] - b["min"][i] + 1 for i in range(3)]


def overlaps(a, b):
    return all(a["min"][i] <= b["max"][i] and b["min"][i] <= a["max"][i] for i in range(3))


def split_box(box, n, axis):
    """Cut the box into n contiguous strips along axis 0 (x) or 2 (z)."""
    lo, hi = box["min"][axis], box["max"][axis]
    length = hi - lo + 1
    n = max(1, min(n, length))
    strips = []
    start = lo
    for k in range(n):
        width = length // n + (1 if k < length % n else 0)
        b = {"min": list(box["min"]), "max": list(box["max"])}
        b["min"][axis] = start
        b["max"][axis] = start + width - 1
        strips.append(b)
        start += width
    return strips


def slabs(b):
    out, top = [], b["max"][1]
    while top >= b["min"][1]:
        bottom = max(b["min"][1], top - 2)
        out.append((top, bottom))
        top = bottom - 1
    return out


def first_cell(b):
    return b["min"][0], b["min"][2]


def corridor_from(entrance, target_xz, top_y):
    """L-shaped 1-block path from the entrance to the strip's first cell, at the entrance height,
    then straight to the room's top layer. Returned as boxes the turtle may dig through."""
    ex, ey, ez = entrance
    tx, tz = target_xz
    boxes = [
        {"min": [ex, ey, ez], "max": [ex, ey, tz]},          # along z first
        {"min": [min(ex, tx), ey, tz], "max": [max(ex, tx), ey, tz]},  # then x
        {"min": [tx, min(ey, top_y), tz], "max": [tx, max(ey, top_y), tz]},  # then up/down
    ]
    return [norm_box(b) for b in boxes]


def estimate(b):
    sx, sy, sz = size(b)
    cells = sx * sz * len(slabs(b))
    blocks = sx * sy * sz
    # Turtle timing (from craftos-mcp's notes on CC:Tweaked's command queue): one command per server
    # tick, and a move, dig or turn holds the queue for 8 ticks, so each costs 0.4 s.
    # One move per cell, one dig per block, two turns per row, plus 10% for unloading trips.
    turns = 2 * sz * len(slabs(b))
    seconds = (cells * 0.4 + blocks * 0.4 + turns * 0.4) * 1.1
    return {"blocks": blocks, "cells": cells, "seconds": round(seconds), "fuel": cells + 2 * (sx + sz + sy)}


def scan_box(scan, b):
    """Count block classes inside a box using the base scan (ids[y][z][x] + palette)."""
    ids, palette, origin = scan
    ox, oy, oz = origin
    counts, notable = {}, []
    for y in range(b["min"][1], b["max"][1] + 1):
        for z in range(b["min"][2], b["max"][2] + 1):
            for x in range(b["min"][0], b["max"][0] + 1):
                iy, iz, ix = y - oy, z - oz, x - ox
                if not (0 <= iy < ids.shape[0] and 0 <= iz < ids.shape[1] and 0 <= ix < ids.shape[2]):
                    counts["outside scan"] = counts.get("outside scan", 0) + 1
                    continue
                name = palette.get(str(int(ids[iy, iz, ix])), "unknown")
                cls = classify(name)
                counts[cls] = counts.get(cls, 0) + 1
                if cls in ("protected", "foreign", "liquid") and len(notable) < 200:
                    notable.append((x, y, z, name, cls))
    return counts, notable


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("spec")
    ap.add_argument("--out", default="out")
    ap.add_argument("--scan")
    ap.add_argument("--palette")
    ap.add_argument("--tiles")
    a = ap.parse_args()

    spec = json.loads(Path(a.spec).read_text())
    box = norm_box(spec["box"])
    n = int(spec.get("turtles", 1))
    axis = {"x": 0, "z": 2}.get(spec.get("split", "auto"))
    if axis is None:
        sx, _, sz = size(box)
        axis = 0 if sx >= sz else 2
    strips = split_box(box, n, axis)
    entrance = spec["entrance"]
    homes = spec.get("homes") or [list(entrance) + [0]]
    no_dig = [norm_box(b) for b in spec.get("noDig", [])]

    scan = None
    if a.scan and a.palette:
        import numpy as np
        data = np.load(a.scan)
        ids = data["ids"]
        origin = tuple(int(v) for v in data["origin"]) if "origin" in data else tuple(spec.get("scanOrigin", (100, 0, 180)))
        palette = json.loads(Path(a.palette).read_text())
        scan = (ids, palette, origin)
    tiles = json.loads(Path(a.tiles).read_text()) if a.tiles else []

    out = Path(a.out)
    out.mkdir(parents=True, exist_ok=True)
    report = [f"# Dig plan: {spec['name']}", ""]
    sx, sy, sz = size(box)
    report.append(f"Room {sx} x {sy} x {sz} (x, y, z) = {sx * sy * sz} blocks, corners {box['min']} to {box['max']}, "
                  f"split into {len(strips)} strip(s) along {'x' if axis == 0 else 'z'}.")
    report.append("")
    problems = []
    for b in no_dig:
        if overlaps(box, b):
            problems.append(f"The room overlaps a no-dig zone {b['min']} to {b['max']}.")
    for t in tiles:
        x, y, z = t["x"], t["y"], t["z"]
        if box["min"][0] <= x <= box["max"][0] and box["min"][1] <= y <= box["max"][1] and box["min"][2] <= z <= box["max"][2]:
            problems.append(f"Machine or container inside the room: {t.get('id')} at {x}, {y}, {z}.")

    report.append("| Job | Strip corners | Blocks | Time (one turtle) | Fuel |")
    report.append("| --- | --- | --- | --- | --- |")
    for k, strip in enumerate(strips):
        fx, fz = first_cell(strip)
        corridor = corridor_from(entrance, (fx, fz), strip["max"][1])
        home = homes[k % len(homes)]
        job = {
            "id": f"{spec['name']}-{k + 1}",
            "type": "dig_box",
            "box": strip,
            "approach": [
                {"x": entrance[0], "y": entrance[1], "z": entrance[2], "order": "yxz"},
                {"x": fx, "y": entrance[1], "z": fz, "order": "zxy"},
                {"x": fx, "y": strip["max"][1], "z": fz, "order": "yxz"},
            ],
            "corridor": [box] + corridor,
            "home": {"x": home[0], "y": home[1], "z": home[2], "f": home[3] if len(home) > 3 else 0},
            "onForeign": spec.get("onForeign", "skip"),
            "room": spec["name"],
        }
        (out / f"{job['id']}.json").write_text(json.dumps(job, indent=2))
        e = estimate(strip)
        report.append(f"| {job['id']} | {strip['min']} to {strip['max']} | {e['blocks']} | "
                      f"{e['seconds'] // 60} min | {e['fuel']} |")
        if scan:
            counts, notable = scan_box(scan, strip)
            report.append("")
            report.append(f"Scan of {job['id']}: " + ", ".join(f"{v} {k}" for k, v in sorted(counts.items())))
            for (x, y, z, name, cls) in notable[:20]:
                problems.append(f"{cls} block {name} at {x}, {y}, {z} (job {job['id']}).")
    report.append("")
    total = estimate(box)
    report.append(f"Whole room with {len(strips)} turtle(s): about {math.ceil(total['seconds'] / len(strips) / 60)} minutes, "
                  f"{total['blocks']} blocks into AE2 through the ender chest.")
    report.append("")
    report.append("## Check before digging")
    report.extend([f"- {p}" for p in problems] or ["- Nothing found in the way."])
    (out / f"{spec['name']}-report.md").write_text("\n".join(report) + "\n")
    print("\n".join(report))


if __name__ == "__main__":
    main()
