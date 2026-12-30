"""Hanging planters on the sky walk, and mod trees and details in the arboretum."""
import math, random
import numpy as np
from base import *
import arbor


def run(D, IN, Q):
    V, P, put = D.V, D.P, D.put; rg = random.Random(77)
    # ---- sky walk, y 35: hanging gardens under the marble edges, lamps on top
    path = IN["sky"]["path"]; C = IN["sky"]["C"]; y = 35; iy = y - Y0
    pw = D.plan("floating-walkways"); ph = D.plan("floating-hanging-gardens", "Sky walk: hanging gardens and lamps", kind="decor", floor=35)
    walk = (P[iy] == pw) & (V[iy] > 0); edge = walk & ~nd.binary_erosion(walk, nd.generate_binary_structure(2, 1)); nh = 0
    for j, l in np.argwhere(edge):
        x, z = l + X0, j + Z0; a = math.sin(x * .21 + 1.3 * math.sin(z * .13)) + .6 * math.sin(z * .37)
        if a > .45 and not V[iy - 6:iy, j, l].any() and not solid_now[iy - 6:iy, j, l].any():
            k = ["sakleaf", "slipurp", "leaf", "sakleaf"][int((math.atan2(x - CX, z - CZ) + math.pi) / 1.571) % 4]
            for h in range(1, rg.choice([2, 3, 3, 4, 5, 6])): put(ph, x, y - h, z, k if rg.random() < .85 else "eucleaf"); nh += 1
            if rg.random() < .06: put(ph, x, y - 6, z, "firefly")
    # ---- arboretum: each tree becomes a mod tree, then the small things
    pa = D.plan("arboretum-2-upper"); pd = D.plan("arboretum-4-details", "Arboretum: orchids, lanterns and seats", kind="arboretum", floor=7)
    ia = P == pa; logm = ia & (V == D.ix["log"]); lab, n = nd.label(logm, np.ones((3, 3, 3))); SP = [("euclog", "eucleaf"), ("saklog", "sakleaf"), ("canlog", "canleaf"), ("maplog", "mapleaf"), ("sillog", "silleaf"), ("wilog", "wileaf"), ("twilog", "rb2")]
    if n:
        d, ind = nd.distance_transform_edt(~logm, return_indices=True); lf = ia & np.isin(V, [D.ix[k] for k in ("leaf", "leaf2", "leaf3")]) & (d <= 6.5)
        lf[71 - Y0:73 - Y0] = False; near = lab[tuple(ind)]
        order = list(range(n)); 
        for k in range(1, n + 1):
            lo, le = SP[(k - 1) % len(SP)]; V[lab == k] = D.key(lo); V[lf & (near == k)] = D.key(le)
    g = ia[62 - Y0] & np.isin(V[62 - Y0], [D.ix["grass"]]); FL_ = ["my_pin", "my_pur", "gl_pin", "gl_whi", "fern", "fern", "shadeg", "bluebell", "gl_cya", "my_whi"]
    for j, l in np.argwhere(g):                                      # orchid drifts in place of the plain flowers
        i = 63 - Y0; w = int((math.sin(l * .7 + j * .3) + 1) * 2.49)
        if ia[i, j, l] and D.info[D.pal[V[i, j, l]]][3] == 4: V[i, j, l] = D.key(FL_[w * 2 + (rg.random() < .4)])
        elif V[i, j, l] == 0 and not solid_now[i, j, l]:
            r = rg.random()
            if r < .22: put(pd, l + X0, 63, j + Z0, FL_[w * 2 + (rg.random() < .4)])
            elif r < .27: put(pd, l + X0, 63, j + Z0, "carpd")
        if rg.random() < .16: V[62 - Y0, j, l] = D.key("moss" if rg.random() < .5 else "vivid")
    can = arbor.INFO["can"] if hasattr(arbor, "INFO") else None
    hd = ia[72 - Y0] & (V[72 - Y0] == D.ix["leaf"])
    for j, l in np.argwhere(hd):                                     # canopy hedge in bloom, fireflies under the walk
        r = rg.random()
        if r < .20: V[72 - Y0, j, l] = D.key("sakleaf")
        elif r < .30: V[72 - Y0, j, l] = D.key("slipurp")
        if rg.random() < .07 and V[73 - Y0, j, l] == 0 and not solid_now[73 - Y0, j, l]: put(pd, l + X0, 73, j + Z0, "firefly")
        if rg.random() < .06 and V[70 - Y0, j, l] == 0 and not solid_now[70 - Y0, j, l]: put(pd, l + X0, 70, j + Z0, "paperl")
    pu = D.plan("arboretum-3-under"); pl = (P[54 - Y0] == pu) & (V[54 - Y0] == D.ix["leaf"])
    for j, l in np.argwhere(pl):
        if rg.random() < .5: V[54 - Y0, j, l] = D.key(rg.choice(["sakleaf", "eucleaf", "silleaf"]))
    print("hanging cells", nh, "arboretum trees", n)
