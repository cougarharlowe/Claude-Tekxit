"""Walk test over the whole design, clashes, light and counts."""
import pickle, json, time
import numpy as np
from base import *
from walk import reach
import place as PL
Q = pickle.load(open("design.pkl", "rb")); Z = np.load("design.npz"); V, P = Z["V"], Z["P"]
pal = Q["pal"]; ix = {k: i for i, k in enumerate(pal)}; info = Q["info"]; plans = Q["plans"]; meta = Q["meta"]
kind = np.array([9] + [info[k][3] if k in info else 0 for k in pal[1:]])
passable = np.zeros(len(pal), bool)
for i, k in enumerate(pal[1:], 1):
    if info[k][3] in (-1, 3, 4, 5, 6) or k == "ladder": passable[i] = True
keep_now = (nat | other | basalt)
S = np.where(V > 0, ~passable[V], keep_now)
lad = V == ix["ladder"]
f1y = FL[1][0]; st = []
C1 = Q["INFO"][1]["C"]
for j, l in np.argwhere(C1)[:5]: st.append((f1y + 1 - Y0, j, l))
t = time.time(); stand, seen = reach(S, st, lad=lad)
res = {}
print("reach", round(time.time() - t, 1), "s", int(seen.sum()))
for f, (y, r) in FL.items():
    I = Q["INFO"][f]; a = stand[y + 1 - Y0] & I["M"]; b = seen[y + 1 - Y0] & a
    pth = I["path"] & stand[y + 1 - Y0]
    res[f] = dict(floor=[int(b.sum()), int(a.sum())], path=[int((pth & seen[y + 1 - Y0]).sum()), int(pth.sum())])
    print("floor", f, res[f])
bl = []
for p in Q["placed"]:
    y0, (Xs, H, Zs) = p["y"], p["size"]; i, j, l = y0 - Y0, p["z"] - Z0, p["x"] - X0
    sl = (slice(i, i + H), slice(j, j + Zs), slice(l, l + Xs)); m = np.broadcast_to(p["foot"], (H, Zs, Xs))
    s = S[sl]; roof = (np.cumsum(s[::-1], 0)[::-1] - s) > 0
    a = stand[sl] & m & roof; b = seen[sl] & a
    bl.append((p["name"], p["level"], int(b.sum()), int(a.sum())))
    if b.sum() < 0.9 * a.sum(): print("  low", bl[-1])
res["buildings"] = bl
print("rooms reached", sum(b[2] for b in bl), "/", sum(b[3] for b in bl))
for n, t_, c_ in PL.CARRY:
    c = np.array([q for q in c_ if q[1] < Y0 + NY]); a = stand[c[:, 1] - Y0, c[:, 2] - Z0, c[:, 0] - X0]; b = seen[c[:, 1] - Y0, c[:, 2] - Z0, c[:, 0] - X0]
    print("kept", n, int(b.sum()), int(a.sum()))
import arbor
H = Q["hall"]; i45, i54 = 45 - Y0, 54 - Y0
ZONES = dict(room=(45, H["li"]), room_paths=(45, H["path"] & H["LOW"]), balcony=(54, H["mi"] & H["deck"]), balcony_paths=(54, H["pth"]), field=(45, H["OP"] & H["li"]))
def arbz(sn, tag):
    for nm, (y, m) in ZONES.items():
        a = stand[y - Y0] & m; print("arboretum", tag, nm, int((sn[y - Y0] & a).sum()), int(a.sum()), "of", int(m.sum()))
    for nm, lo, hi in (("upper", 62, 70), ("canopy", 71, 75)):
        a = stand & arbor.inner & (YY > lo) & (YY <= hi); print("arboretum", tag, nm, int((sn & a).sum()), int(a.sum()))
arbz(seen, "")
stb = [(int(a_), int(b_), int(c__)) for a_, b_, c__ in np.argwhere(stand[62 - Y0:66 - Y0] & (V[62 - Y0:66 - Y0] == 0) & (XX > 236) & (XX < 312) & (ZZ > 225) & (ZZ < 300)) + [62 - Y0, 0, 0]]
_, seen2 = reach(S, stb + st, lad=lad)
for n, t_, c_ in PL.CARRY:
    c = np.array([q for q in c_ if q[1] < Y0 + NY]); a = stand[c[:, 1] - Y0, c[:, 2] - Z0, c[:, 0] - X0]; b = seen2[c[:, 1] - Y0, c[:, 2] - Z0, c[:, 0] - X0]
    print("  with the base level open:", n, int(b.sum()), int(a.sum()))
arbz(seen2, "base open")
sol = V > 0
print("on his blocks", int((sol & keep & (V != 0)).sum()), "touching water", int((sol & near_water & (V != ix["air"])).sum()))
air = V == ix["air"]; print("to dig", int((solid_now & sol).sum()), "of which only opened", int((solid_now & air).sum()))
cnt = np.bincount(V.ravel(), minlength=len(pal)); print("cells", int(cnt[1:].sum()), {info[k][4] if k in info else k: int(cnt[i]) for i, k in sorted(enumerate(pal), key=lambda q: -cnt[q[0]]) if i and cnt[i] > 300})
pickle.dump(dict(res=res, seen=seen, stand=stand), open("walk.pkl", "wb"))
json.dump(res, open("walk.json", "w"))
