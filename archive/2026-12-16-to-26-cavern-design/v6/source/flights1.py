"""Version 6: the first floor is a whole circle now, so its stairs are picked again."""
from place import *
import arbor
placed, fl = pickle.load(open("../v5/placed.pkl", "rb"))
import builtins
PLACED = placed
B2 = np.zeros((N, N), bool)
for p in placed:
    if p["level"] in (2,):
        Zs, Xs = p["foot"].shape; j, l = p["z"] - Z0, p["x"] - X0; B2[j:j + Zs, l:l + Xs] |= p["foot"]
B2 = nd.binary_dilation(B2, iterations=3) | nd.binary_dilation(CF[2], iterations=3)
for g in fl[2]: B2[g["rim"][1] - Z0 - 4:g["rim"][1] - Z0 + 5, g["rim"][0] - X0 - 4:g["rim"][0] - X0 + 5] = True
busy = (solid_now & ~nat) | keep | arbor.INS | near_water
busy[44 - Y0] = False
M1 = [g for g in fl[1] if abs(g["b"]) == 25]
for b0 in (-160, 180, 160, -120, 120):
    for d in [0] + [q * s for q in range(2, 14, 2) for s in (1, -1)]:
        b = b0 + d
        if any(abs((b - g["b"] + 180) % 360 - 180) < 18 for g in M1): continue
        q = flight(b, 53, 37, 44); c = q["foot"] + q["land"]
        if not all(MASK[2][z - Z0, x - X0] and not B2[z - Z0, x - X0] for x, z in c): continue
        if any(busy[y + h - Y0, z - Z0, x - X0] for (x, y, z, k, _, kk) in q["cells"] if kk > 0 for h in (0, 1, 2, 3)): continue
        rx, rz = q["rim"]
        M1.append(q); break
fl[1] = M1; print([(g["b"], g["rim"], g["u"]) for g in M1])
pickle.dump((placed, fl), open("placed.pkl", "wb"))
