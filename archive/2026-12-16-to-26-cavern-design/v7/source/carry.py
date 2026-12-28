"""Pieces kept from version 4: the biospheres next to the tree farm at base level, and the round stair down from them."""
import json
import numpy as np
P4 = "/home/user/cavern/out_v4/plans/cavern-"
KEEP4 = [("bio-spiral", "Round stair from Bio dome A down to floor 3"), ("bio-circles", "Bio circles A and B under the domes"),
         ("bio-1-eden", "Eden bubbles, Bio dome A"), ("bio-2-spheres", "Triple spheres, Bio dome B"), ("bio-6-greenhouse", "Stepped greenhouse")]
DZ = -10                                                  # version 6: ten blocks north, so they bud off the arboretum
F = {"north": 1, "south": 2, "east": 3, "west": 4}


def carried():
    out = []
    for n, t in KEEP4:
        j = json.load(open(P4 + n + ".json")); pal = [None] * len(j["palette"]) if isinstance(j["palette"], list) else None
        names = [p.get("key") if isinstance(p, dict) else p for p in j["palette"]]
        m_ = 0 if "greenhouse" in n else DZ
        cells = {(c[0], c[1], c[2] + m_): (names[c[3]], F.get(c[4], 0) if len(c) > 4 else 0) for c in j["cells"]}
        for (x, y, z), (k, f) in list(cells.items()):
            if k == "dirt" and cells.get((x, y + 1, z), ("air",))[0] == "air": cells[(x, y, z)] = ("grass", 0)
        out.append((n, t, cells))
    return out
