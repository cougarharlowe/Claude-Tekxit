"""What stands where on every floor of the version 7 plan, for the placing map: class, free height, first rock."""
import sys, pickle
sys.path.insert(0, "/home/user/cavern/v7")
import os; os.chdir("/home/user/cavern/v7")
import numpy as np
from base import *
Z = np.load("design.npz"); Q = pickle.load(open("design.pkl", "rb"))
V, P = Z["V"], Z["P"]; plans = Q["plans"]; air = Q["pal"].index("air") if "air" in Q["pal"] else -1
NAMES = {1: "open plot", 2: "path", 3: "garden", 4: "building", 5: "stairs", 6: "your own build", 7: "hole"}
def floor(f):
    y = FL[f][0]; i = y - Y0; I = Q["INFO"][f]; own = f"floor-{f}-"
    soft = np.array([p.startswith(own) and p[len(own)] in "0123567" for p in plans])
    build = np.array([(p.startswith(("building-", "landmark-", "arboretum", "kept-")) or p == own + "4-plot-buildings") for p in plans])
    stair = np.array([p.startswith("stairs-") for p in plans]); solid = (V != 0) & (V != air)
    top = min(NY, i + 60); c = np.zeros((N, N), np.uint8)
    c[I["C"]] = 1; c[I["plot"]] = 1; c[I["garden"]] = 3; c[I["path"]] = 2
    deck = solid[i] | solid[i - 1]; c[(c > 0) & ~deck & ~I["C"]] = 0
    b = (build[P[i - 1:i + 9]] & solid[i - 1:i + 9]).any(0); s = (stair[P[i:i + 9]] & solid[i:i + 9]).any(0)
    c[b & ((c > 0) | solid[i])] = 4; c[s & (c > 0)] = 5
    o = (other | te)[i + 1:i + 5].any(0); c[o & (c > 0)] = 6
    hard = (solid & ~soft[P]) | other | te
    free = np.full((N, N), 60, np.uint8); rock = np.full((N, N), 60, np.uint8)
    for h in range(min(59, NY - i - 1), 0, -1):
        free[hard[i + h]] = h - 1; rock[nat[i + h] & (V[i + h] == 0)] = h - 1
    return c, free, rock
if __name__ == "__main__":
    F = {}
    for f in range(1, 6):
        c, fr, ro = floor(f); F[f] = (c, fr, ro); print(f, {NAMES[k]: int((c == k).sum()) for k in range(1, 7)}, "free over plots", np.percentile(fr[c == 1], [0, 10, 50, 90, 100]), "rock", np.percentile(ro[c == 1], [0, 10, 50, 90]))
        S = np.pad((c != 1).astype(np.int64).cumsum(0).cumsum(1), ((1, 0), (1, 0)))
        for w, H in ((17, 8), (27, 8), (27, 13), (27, 16), (31, 16), (35, 20), (39, 17)):
            L = np.pad((fr < H).astype(np.int64).cumsum(0).cumsum(1), ((1, 0), (1, 0)))
            r = lambda A: A[w:, w:] - A[:-w, w:] - A[w:, :-w] + A[:-w, :-w]
            ok = (r(S) == 0) & (r(L) == 0); near = (r(S) <= w * w * .06) & (r(L) == 0); lab, n = nd.label(ok); l2, n2 = nd.label(near); q = np.argwhere(ok)
            print("   ", w, "x", w, "h", H, "exact", n, "nearly (94% open)", n2, [(int(a[1]) + X0 + w // 2, int(a[0]) + Z0 + w // 2) for a in q[:5]])
    np.savez_compressed("/home/user/cavern/rooms/floors.npz", **{f"{n}{f}": F[f][i] for f in F for i, n in enumerate(("c", "free", "rock"))})
