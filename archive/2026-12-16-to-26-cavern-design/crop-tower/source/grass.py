# run inside crop.py: the grassoline plant in the bottom room
g1 = D.plan("grassoline-1-racks", "Grassoline plant: racks, plinths and lights", kind="arboretum", floor=7)
g2 = D.plan("grassoline-2-machines", "Grassoline plant: machines, dynamos, tanks and ducts", kind="arboretum", floor=7)
ZP = (268, 272, 276, 280, 284)                                                          # marble posts between the four bays of a rack
BAYW = [("saw", "saw", "saw", "chest", "saw", "ifc"), ("fabr", "trans", "trans", "fabr", "trans", "trans"), ("cruc", "cruc", "tkb", "cruc", "cruc", "tkb"), ("still",) * 6]
for side, x, back in ((0, 264, 265), (1, 280, 279)):
    for z in range(268, 285):
        for xx in (x, back): put(p5, xx, 44, z, "basalt")
        post = z in ZP; b = (z - 269) // 4; a = (z - 269) % 4
        for y in range(45, 50):
            if post: k = "light" if y == 47 else "panel"
            elif y == 45: k = "fluid" if side else "basalt"                             # east: water for the dynamos below the lower and above the upper row
            elif y == 49: k = "fluid" if side else "basalt"
            elif y == 47: k = ("itemd" if b < 2 else "fluid") if side == 0 else "flux"
            else: k = BAYW[b][a + (3 if y == 48 else 0)] if side == 0 else "insol" if b == 0 else "dyn"
            put(g2 if not post and k != "basalt" else g1, x, y, z, k)
            k = "panel" if post or y == 49 else "basalt" if y == 45 else ("itemd" if not side and b < 2 else "fluid") if y in (46, 48) else "shale"
            put(g2 if k in ("fluid", "itemd") else g1, back, y, z, k)                   # the side toward the glass: ducts between marble lines
        put(g1, x, 50, z, "light" if post else "leaf" if (z * 7) % 5 < 3 else "leaf2")
# pipe bridge over the glass
for x in range(265, 280):
    put(g2, x, 51, 276, "fluid"); put(g1, x, 50, 276, "light" if x % 4 == 0 else "panel")
    for z in (275, 277): put(g1, x, 51, z, "panel" if x in (268, 272, 276) else "basalt")
for x in (265, 266, 278, 279):
    for z in (275, 276, 277): put(g1, x, 50, z, "panel")
# four tall tanks at the south end of the glass, two for biocrude and two for grassoline
for x0, k in ((267, "tkb"), (276, "tkg")):
    for x in (x0, x0 + 1):
        for z in (283, 284):
            put(p5, x, 44, z, "basalt"); put(g1, x, 45, z, "basalt")
            for y in range(46, 51): put(g2, x, y, z, k)
            put(g1, x, 51, z, "light" if (x + z) % 2 else "panel")
# cell bank and control desk by the south gate
for x in range(275, 280):
    put(g1, x, 45, 293, "basalt"); put(g2, x, 46, 293, "cell"); put(g1, x, 47, 293, "panel" if x % 2 else "light")
for x in range(265, 270): put(g2, x, 45, 293, "chest" if x != 267 else "ifc"); put(g1, x, 46, 293, "panel" if x % 2 else "light")
