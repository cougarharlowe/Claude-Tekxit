"""Which basalt cells are real polished basalt and which are cobble painted as polished basalt (Cougar, Dec 23 2026).
Real: every polished basalt already lying on its own cell, plus everything on floors 1 to 3 that is not a library building, the arboretum and Meridian.
Painted: all other polished basalt cells (floors 4 and 5, sky walk, library buildings, landmarks)."""
import csv, pickle, sys
import numpy as np
from base import *

REAL = ("floor-1-", "floor-2-", "floor-3-", "arboretum-", "building-28-meridian")
STOCK = dict(picked_up_by_turtles=8254, polished_in_chests=745, raw_to_chisel=2926 + 398)


def split():
    Q = pickle.load(open("design.pkl", "rb")); Z = np.load("design.npz"); V, P = Z["V"], Z["P"]
    pal, plans, info = Q["pal"], Q["plans"], Q["info"]
    b = np.isin(V, [k for k, p in enumerate(pal) if k and info[p][:2] == ("quark:basalt", 1)])
    there = b & basalt
    realp = np.isin(P, [k for k, n in enumerate(plans) if n.startswith(REAL)])
    painted = b & ~there & ~realp
    return Q, V, P, b, there, painted


if __name__ == "__main__":
    out = sys.argv[1]; Q, V, P, b, there, painted = split(); plans = Q["plans"]; rows = []
    for k in np.unique(P[b]):
        m = P == k; a, t, p = int((b & m).sum()), int((there & m).sum()), int((painted & m).sum())
        rows.append(dict(plan="cav7-" + plans[k], floor=Q["meta"][plans[k]]["floor"], polished_basalt_cells=a, already_there=t, real_to_place=a - t - p, painted_cobble=p))
    rows.sort(key=lambda r: (r["painted_cobble"] > 0, r["floor"], r["plan"]))
    tot = {k: sum(r[k] for r in rows) for k in ("polished_basalt_cells", "already_there", "real_to_place", "painted_cobble")}
    with open(out, "w", newline="") as fh:
        w = csv.DictWriter(fh, rows[0].keys()); w.writeheader(); w.writerows(rows); w.writerow(dict(plan="total", floor="", **tot))
    have = sum(STOCK.values()); print(tot, "real stock to place", have, "spare", have - tot["real_to_place"])
    by = {}
    for r in rows: by.setdefault(r["floor"], [0, 0, 0]); by[r["floor"]][0] += r["already_there"]; by[r["floor"]][1] += r["real_to_place"]; by[r["floor"]][2] += r["painted_cobble"]
    print(by); ch = {}
    for y, z, x in np.argwhere(painted): c = ((x + X0) >> 4, (z + Z0) >> 4); ch[c] = ch.get(c, 0) + 1
    print("painted per chunk: most", max(ch.values()), "average", round(sum(ch.values()) / len(ch)), "chunks", len(ch))
