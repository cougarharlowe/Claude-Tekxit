s=open('../v8a/crop.py').read()
def r(a,b,n=1):
    global s; assert s.count(a)>=1,(a[:80],s.count(a)); s=s.replace(a,b) if n==0 else s.replace(a,b,n)
def cut(a,b,new=''):
    global s; i=s.index(a); j=s.index(b,i); s=s[:i]+new+s[j:]
r(' "dent": ("chisel:marble"',''' "ox_steel": ("enderio:block_painted_stone", 0, (150, 156, 166), 0, "Cobble painted as steel tank wall"), "ox_orna": ("chisel:glass", 6, (150, 180, 200), 1, "Ornate steel glass"),
 "ox_glow": ("minecraft:glowstone", 0, (250, 214, 130), 2, "Glowstone"), "ox_teal": ("minecraft:concrete", 9, (21, 137, 145), 0, "Cyan concrete"),
 "dent": ("chisel:marble"''')
r('TX0, TX1, TZ0, TZ1 = 256, 282, 237, 256','TX0, TX1, TZ0, TZ1 = 256, 282, 237, 257')
r('CHAM = (np.minimum(XX - TX0, TX1 - XX) + (ZZ - TZ0)) < 3 ','import ext; EXT, FIXED = ext.build(); os.chdir(V7) ')
r('TOW = box2(TX0, TX1, TZ0, TZ1) & ~CHAM; TIN = nd.binary_erosion(TOW, CR)','TOW = box2(TX0, TX1, TZ0, TZ1); TIN = box2(258, 280, 239, 255)            # two skins of his: steel posts outside, glass inside')
# dome section replaced
cut('AX, AZ, AY, RA','# ------------------------------------------------ 3. the tower','''from scipy.spatial import ConvexHull
SK = np.zeros((NY, N, N), bool)
for (x, y, z) in EXT:
    if z > 257 and 0 <= y - Y0 < NY: SK[I_(y), z - Z0, x - X0] = True
RIN = np.zeros_like(SK)                                                                 # everything inside his skin, level by level
for y in range(45, 77):
    lay = SK[I_(y)].copy()
    if y == 53: lay = SK[I_(52)] | SK[I_(54)]
    if y in (62,): lay |= SK[I_(61)] 
    lay &= ZZ >= 260
    if lay.sum() < 20: continue
    eq = ConvexHull(np.argwhere(lay)).equations; hul = (eq[:, 0, None, None] * np.arange(N)[None, :, None] + eq[:, 1, None, None] * np.arange(N)[None, None] + eq[:, 2, None, None] <= 1e-6).all(0)
    RIN[I_(y)] = nd.binary_erosion(hul, CR) & ~SK[I_(y)]                              # every level of the dome is convex, so its hull is the inside
for y in range(45, 57): RIN[I_(y)] &= box2(254, 284, 261, 293)
SKIN2 = nd.binary_dilation(RIN, nd.generate_binary_structure(3, 1)) & ~RIN
inner = RIN
arb_ = own("arboretum"); wipe(own("arboretum-1", "arboretum-6"))
hi = np.broadcast_to((YY >= 45), arb_.shape)
wipe(arb_ & hi & ~RIN)
# the four stairs that stood on the north wall go: the stair round the tree joins all levels now
st_ = np.zeros_like(arb_); st_[I_(45):I_(62)] = box2(250, 290, 250, 260); wipe(arb_ & st_)
p0, p2, p3 = (D.plan(n) for n in ("arboretum-0-dig", "arboretum-2-upper", "arboretum-3-under")); p5 = D.plan("arboretum-5-glass-floor"); p7 = D.plan("arboretum-7-bottom-room")
# leaves that lost their tree
tree_ = own("arboretum-2") & np.isin(V, [i for i, k in enumerate(D.pal) if i and ("lea" in k or "log" in k)]) & (YY >= 64); lab, q = nd.label(tree_, C26)
logs = np.isin(V, [i for i, k in enumerate(D.pal) if i and k.endswith("log")])
for k in np.unique(lab[tree_]):
    if k and not (logs & (lab == k)).any(): wipe(lab == k)
wcell = lambda x, y, z: scn.RN.get(int(scn.WID[y - scn.WO[1], z - scn.WO[2], x - scn.WO[0]]), "?")
import scn
free = lambda x, y, z: wcell(x, y, z) == "minecraft:air" or bool(nat[I_(y), z - Z0, x - X0])
for x, z in cells(RIN[I_(53)] & (V[I_(53)] == 0) & (~H["MID"] | H["wm"] | (ZZ <= 261))):                       # the balcony grows out to his wall
    if free(x, 53, z): put(p3, x, 53, z, "light" if (x * 3 + z * 5) % 23 == 0 else "panel")
for x, z in cells(RIN[I_(45)] & (V[I_(44)] == 0)): put(p7, x, 44, z, "basalt")

''')
r('"Crop tower: walls, beams and roof"','"Crop tower: floor beams inside the walls"')
r('SP = {53: box2(267, 270, 251, 255),','SP = {53: box2(268, 270, 251, 255),')
r('(f == 53 and x == 268)','(False)')
r('for z in (240, 244, 249, 253)','for z in (240, 244, 249, 253)') if 0 else None
r('''    for xb in (259, 263, 275, 279):
        for z in range(239, 255):''','''    for xb in (259, 263, 275, 279):
        for z in range(239, 256):
            if f == 71:                                                               # his roof sits low here: lamps hang right under it
                if (xb, f + 2, z) not in openc: put(q2, xb, f + 2, z, "light" if z in (240, 244, 249, 253) else "ox_steel")
                continue''')
r('        for z in (242, 251):\n            for y in range(f + 4','        for z in (242, 251) if f < 71 else ():\n            for y in range(f + 4')
r('for z in (238, 239, *range(251, 256))','for z in (239, *range(251, 256))')
r('put(q5, x, 63, 238, k); put(q2, x, 62, 238, "basalt"); put(q2, x, 62, 239, "dent")','put(q5, x, 63, 239, k); put(q2, x, 62, 239, "basalt")')
# walls: his outside
cut('PX, PZ = (256, 263','# ---------------- the tree','''PX, PZ = (256, 263, 269, 275, 282), (237, 244, 250, 257)
x1 = D.plan("outer-1-steel-frame", "Outside: cobble painted as steel tank wall", kind="arboretum", floor=7)
x2 = D.plan("outer-2-glass-and-lamps", "Outside: glass, glowstone and the dark ring", kind="arboretum", floor=7)
x3 = D.plan("outer-3-leaves", "Outside: hanging leaves", kind="arboretum", floor=7)
FILL = {}
for x in (258, 259, 260):                                                             # the door between the buildings moves to the middle, so the old one gets the pattern of its neighbours
    for y in range(54, 58): FILL[x, y, 256] = EXT.get((x + 6, y, 256))
    for y in range(54, 57): FILL[x, y, 260] = EXT.get((x + 8, y, 260))
    FILL[x, 53, 256] = "ox_orna"; FILL[x, 53, 257] = "ox_steel"; FILL[x, 53, 260] = "ox_steel"
for x in (265, 266, 267, 268):
    for y in (61, 62): FILL[x, y, 256] = "ox_orna" if y == 62 else "shale" if x % 2 else "ox_orna"
for z in range(239, 257): FILL[281, 53, z] = FILL[257, 53, z] = "ox_orna"
for x in range(257, 282): FILL[x, 53, 238] = FILL[x, 53, 256] = "ox_orna"
for x in (281, 282): FILL[x, 53, 260] = "ox_steel"
for x in (274, 275): FILL[x, 62, 237] = "ox_steel"
for c in ((282, 62, 237), (282, 62, 238), (282, 62, 239), (282, 62, 246), (282, 62, 247), (275, 61, 237), (282, 61, 237), (253, 54, 277)): FILL[c] = "ox_steel" if c[1] > 54 else "dglass"
for c, k in FILL.items():
    if k and c not in EXT: EXT[c] = k
# doors: the middle one at floor 1 height, his own two at the hallway, and one in the glass where each floor 2 path arrives
OPEN = [(x, y, z) for x in (268, 269, 270) for y in (54, 55, 56) for z in (256, 257, 260)] + [(x, y, z) for z in (252, 253, 254) for y in (45, 46, 47) for x in (256, 257)] \\
     + [(x, y, z) for z in (246, 247, 248) for y in (45, 46, 47) for x in (281, 282)] + [(x, y, z) for x in (276, 277, 278) for y in (45, 46, 47) for z in (237, 238)] \\
     + [(x, y, z) for x in (268, 269, 270) for y in (63, 64, 65) for z in (256, 257)] \\
     + [(x, y, z) for x in (252, 253, 254, 283, 284, 285) for y in (63, 64, 65) for z in (260, 261)]        # his hallway passes through the dome at these two corners
for c in OPEN: EXT.pop(c, None); V[I_(c[1]), c[2] - Z0, c[0] - X0] = P[I_(c[1]), c[2] - Z0, c[0] - X0] = 0
for (x, y, z), k in EXT.items():
    i, j, l = I_(y), z - Z0, x - X0
    if i >= NY: continue
    V[i, j, l] = P[i, j, l] = F[i, j, l] = 0
    put(x1 if k == "ox_steel" else x3 if k.startswith("leaf") else x2, x, y, z, k)
for x in (268, 269, 270):                                                             # the short link between the buildings at floor 1 height, and the hallway door
    for z in range(256, 261): D.V[I_(53), z - Z0, x - X0] = 0; put(p3, x, 53, z, "dent" if x != 269 else "light" if z == 258 else "lime")
    D.V[I_(62), 256 - Z0, x - X0] = 0; put(q2, x, 62, 256, "lime" if x == 269 else "dent")
for x in (267, 271):
    for z in (258, 259):
        put(p3, x, 53, z, "ox_steel")
        for y in (54,): put(p3, x, y, z, "shale")

''')
r('for y in range(45, 76):                                                               # the trunk','for y in range(45, 75):                                                               # the trunk')
r('for y, R in ((74, 3.4), (75, 8.6)):','for y, R in ((73, 2.6), (74, 8.8)):')
r('if d <= R and not have(x, y, z):','if d <= R and not have(x, y, z) and (y < 74 or have(x, 75, z)):')
r('box2(279, 281, 246, 248)','box2(279, 280, 246, 248) | box2(258, 259, 252, 254)')
r('((ZZ == 253) & (XX == 257))','((ZZ == 253) & (XX >= 258) & (XX <= 259))')
cut('    if not TIN[j, l]:\n        g =','    elif PATH0[j, l]:','''    if not TIN[j, l]:
        ga = x in (256, 257) and 252 <= z <= 254 or x in (281, 282) and 246 <= z <= 248 or z in (237, 238) and 276 <= x <= 278
        mid = x in (256, 257) and z == 253 or x in (281, 282) and z == 247 or z in (237, 238) and x == 277
        put(q2, x, 44, z, "orange" if mid and ga else "dent" if ga else "basalt")
''')
r('elif 279 <= x <= 281 and z <= 245 or x == 257 and z < 252 or z == 238:','elif 279 <= x <= 280 and z <= 245 or x == 258 and z < 252:')
r('put(q5, 257, 45, z, "chest" if z % 4 else "ifc"); put(q5, 257, 46, z, "chest" if z % 4 else "light")','put(q5, 258, 45, z, "chest" if z % 4 else "ifc"); put(q5, 258, 46, z, "chest" if z % 4 else "light")')
r('put(q5, 281, 45, z, "basalt"); put(q5, 281, 46, z, k)','put(q5, 280, 45, z, "basalt"); put(q5, 280, 46, z, k)')
r('put(q2, 281, 47, z,','put(q2, 280, 47, z,')
r('for z in (249, 250, 251, 252, 253, 254): put(q5, 281, 45, z, "tkw"); put(q5, 281, 46, z, "tkw"); put(q5, 281, 47, z, "tkw")','for z in (249, 250, 251, 252, 253, 254): put(q5, 280, 45, z, "tkw"); put(q5, 280, 46, z, "tkw"); put(q5, 280, 47, z, "tkw")')
r('((258, 243), (258, 251), (279, 243), (279, 251))','((259, 243), (259, 250), (279, 243), (279, 251))')
cut('# ---------------- bridge from','np.savez_compressed("/tmp/mid.npz"','''# ---------------- a stair in the west garden strip up to the canopy walk (the old one stood where the tower is now)
for z in range(271, 277):
    for x in (249, 250, 251, 252):
        for y in (70, 71, 72): V[I_(y), z - Z0, x - X0] = P[I_(y), z - Z0, x - X0] = 0
for k in range(8):
    y, z = 63 + k, 269 + k
    for x in (250, 251) if k < 7 else (251, 252):
        for h in range(4 if k < 7 else 3): V[I_(y + h), z - Z0, x - X0] = P[I_(y + h), z - Z0, x - X0] = 0
        put(p2, x, y, z, "mstair", 2)
        if y > 63 and not have(x, y - 1, z): put(p2, x, y - 1, z, "panel")

''')
r('INS=INS, inner=inner','inner=inner')
r('# ------------------------------------------------ dig list and save','P[V == D.ix["ox_steel"]] = x1                                                          # every steel-painted block in one plan file, so the two paints never mix\n# ------------------------------------------------ dig list and save')
open('crop.py','w').write(s)
