"""Which marble goes where (Cougar, Dec 26 2026: "for the linings of the pathways use marble dent, and then use marble panel for filling in any white gaps that you might need as well").
Dent: the outer row of every path on the five decks (the turtle lists in for-turtles/marble), the sides of the stairs between the floors, the outer row of the sky walk,
and the two rows beside the glass on the paths in the arboretum and the bio circles. Panel: every other marble cell of the plan."""
import os, pickle
import numpy as np
from scipy import ndimage as nd
from base import *

DENT, PANEL = ("chisel:marble", 11), ("chisel:marble1", 2)
LISTS = "/mnt/project-files/tekxit-update/cavern-design/v7/for-turtles/marble"
K8 = np.ones((3, 3), bool)


def lists():
    """floor -> (dent, panel) as the turtles lay them"""
    out = {}
    for f in FL:
        got = {}
        for line in open(f"{LISTS}/floor-{f}.txt"):
            if line.startswith("#"): continue
            name, rest = line.split(" ", 1); cnt, cells = rest.split(":", 1); m = np.zeros((N, N), bool)
            for t in cells.split():
                a, b = ([int(q) for q in s.split("-")] for s in t.split("/")); m[b[0] - Z0:b[-1] - Z0 + 1, a[0] - X0:a[-1] - X0 + 1] = True
            assert m.sum() == int(cnt), (f, name, int(m.sum()), cnt); got[name] = m
        out[f] = got["marble_dent"], got["marble_panel"]
    return out


def split():
    Q = pickle.load(open("design.pkl", "rb")); Z = np.load("design.npz"); V, P = Z["V"], Z["P"]; pal, plans, info = Q["pal"], Q["plans"], Q["info"]
    is_ = lambda *ks: np.isin(V, [i for i, k in enumerate(pal) if k in ks])
    old = np.load("../v7/design.npz"); same3 = (V == old["V"]) & (P == old["P"])             # decks as the lists were made from
    mar = np.isin(V, [k for k, p in enumerate(pal) if k and info[p][:2] == ("quark:marble", 1)]); dent = np.zeros_like(mar); L = lists()
    for f, (y, _) in FL.items():
        j = y - Y0; pa = P[j] == plans.index(f"floor-{f}-2-paths"); pl = P[j] == plans.index(f"floor-{f}-1-plots"); same = same3[j]; d, p = L[f][0] & same, L[f][1] & same   # cells changed since follow the rule below
        assert not ((d | p) & ~(mar[j] & (pa | pl))).any()                                   # every listed cell is a marble deck cell of the plan
        dent[j] |= mar[j] & np.where(d | p, d, pa & ~nd.binary_erosion(pa, K8))              # cells the lists leave open follow the same rule
    for n in plans:
        if n.startswith("stairs-"): dent |= mar & (P == plans.index(n))
    j = 35 - Y0; sk = P[j] == plans.index("floating-walkways"); dent[j] |= mar[j] & sk & ~nd.binary_erosion(sk, K8)
    for n, ys, ks in (("arboretum-2-upper", (62, 71), ("lime",)), ("arboretum-3-under", (53,), ("lime",)), ("arboretum-5-glass-floor", (44,), ("lime",)), ("kept-v4-bio-circles", (50,), ("glass", "cyan"))):
        for y in ys:
            j = y - Y0; own = P[j] == plans.index(n); mid = is_(*ks)[j] & own; mid |= is_("light")[j] & own & nd.binary_dilation(mid, K8); dent[j] |= mar[j] & own & nd.binary_dilation(mid, K8)
    return mar, dent, V, P, Q


if __name__ == "__main__":
    mar, dent, V, P, Q = split(); print("marble", int(mar.sum()), "dent", int(dent.sum()), "panel", int((mar & ~dent).sum()))
    for i, n in enumerate(Q["plans"]):
        if i and (dent & (P == i)).any(): print(f"  {n}: dent {int((dent & (P == i)).sum())} panel {int((mar & ~dent & (P == i)).sum())}")
