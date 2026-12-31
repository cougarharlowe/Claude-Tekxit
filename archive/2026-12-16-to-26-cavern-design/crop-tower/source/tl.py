"""Turtle lists for merging the crop tower: deck cells of floors 1 and 2, old and new. python3 tl.py OUT"""
import re,sys
s=open('/home/user/cavern/v7b/lists_h.py').read().split('tag = lambda')[0]; exec(s)
A='/mnt/project-files/tekxit-update/cavern-design/v7/plans'; B='/tmp/pl/out'
tag=lambda b:f"{b[0]}:{b[1]}"
for f,y in ((1,53),(2,44)):
    isd=lambda n:n.startswith((f'floor-{f}-1',f'floor-{f}-2')) or (f==2 and n.startswith('arboretum-5'))
    old=deck(A,y,isd); new=deck(B,y,isd); alln=deck(B,y,lambda n:True)
    # building blocks that now stand in the deck level: turtles leave these open
    g,o,t,h=[defaultdict(list) for _ in range(4)]
    for c,b in new.items():
        if old.get(c)!=b: g[tag(b)].append(c)
    for c,b in old.items():
        if new.get(c)!=b:
            o[tag(b)].append(c)
            if alln.get(c)!=b: t[tag(b)].append(c)
            if c not in new: h['open'].append(c)
    n=lambda q:sum(map(len,q.values()))
    write(f'floor-{f}-new-cells.txt',[f'floor {f} deck y={y}: every deck cell that changed, with the block it gets now ({n(g)} cells)','painted cobble counts as quark:basalt:1; enderio:block_painted_glowstone_solid:0 = glowstone painted as sea lantern'],g)
    write(f'floor-{f}-old-cells.txt',[f'floor {f} deck y={y}: strike these cells from every older list ({n(o)} cells)'],o)
    write(f'floor-{f}-laid-out.txt',[f'floor {f} deck y={y}: older list block that has to come out if it is already laid, because the cell gets something else ({n(t)} cells)'],t)
    write(f'floor-{f}-no-longer-deck.txt',[f'floor {f} deck y={y}: older deck cells that belong to the tower or a garden now. Turtles lay nothing here ({n(h)} cells)'],h)
