"""Cougar's own outside, cell by cell from the plan on the screen (view.pbs): {(x,y,z): key}. Steel tank wall becomes cobble painted as steel tank wall."""
import sys; sys.path[:0]=['/home/user/cavern/ao']
import scn, numpy as np
HIS = scn.pcells("view.pbs")
K = {('railcraft:tank_steel_wall',0):'ox_steel',('minecraft:stained_glass',3):'dglass',('chisel:glass',8):'shale',('chisel:glass',6):'ox_orna',('minecraft:glowstone',0):'ox_glow',('quark:basalt',1):'basalt',('minecraft:concrete',9):'ox_teal'}
LEAF = {4:'leaf',5:'leaf3',6:'leaf2'}
def build():
    E = {}; fixed = []
    for (x,y,z),(n,m) in HIS.items():
        if y < 45: continue
        k = K.get((n,m)); tower = z <= 257
        if tower:
            plane = x in (256,257,281,282) or z in (237,238,256,257) or x < 256 or x > 282 or z < 237
            if y >= 74 and k in ('ox_steel','shale','ox_orna','ox_glow'): E[x,y,z] = k; continue
            if not plane: continue
            if n == 'minecraft:leaves': E[x,y,z] = LEAF[m]
            elif k in ('ox_steel','shale','ox_orna','ox_glow','ox_teal','basalt'): E[x,y,z] = k
            elif y == 53 and (x == 282 or x == 256 or z in (237,257)): E[x,y,z] = 'ox_steel'; fixed.append((x,y,z))
        elif k in ('ox_steel','dglass'): E[x,y,z] = k
        elif k == 'basalt' and y == 57: E[x,y,z] = k
        elif (z in (260,294)) and k in ('ox_teal','basalt','ox_glow'): E[x,y,z] = k
    for (x,y,z),(n,m) in HIS.items():                                                # lamps of the dome that sit in the skin
        if z > 257 and n == 'minecraft:glowstone' and y != 53 and any(E.get((x+a,y+b,z+c)) in ('ox_steel','dglass') for a,b,c in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1))): E[x,y,z] = 'ox_glow'
    return E, fixed
if __name__ == '__main__':
    from collections import Counter
    E,f = build(); print(len(E),Counter(E.values()),len(f))
    # holes in the wall planes, with what the world holds there
    from ld import *
    def w(x,y,z): return RN.get(int(WID[y-WO[1],z-WO[2],x-WO[0]]),'?').split(':')[-1]
    def scan(t,cells):
        o={}
        for c in cells:
            if c not in E: o.setdefault((w(*c),(HIS.get(c) or ('-',0))[0].split(':')[-1]),[]).append(c)
        print(t); [print('   ',k,len(v),v[:14]) for k,v in o.items()]
    R=range
    scan('N glass',[(x,y,238) for x in R(257,282) for y in R(45,74)]); scan('S glass',[(x,y,256) for x in R(257,282) for y in R(45,74)])
    scan('W glass',[(257,y,z) for z in R(238,257) for y in R(45,74)]); scan('E glass',[(281,y,z) for z in R(238,257) for y in R(45,74)])
    for t,p in (('N posts',[(x,237) for x in (256,263,269,275,282)]),('S posts',[(x,257) for x in (256,263,269,275,282)]),('W',[(256,z) for z in (244,250)]),('E',[(282,z) for z in (244,250)])): scan(t,[(x,y,z) for x,z in p for y in R(45,75)])
    for y in (53,62): scan(f'belt {y}',[(x,y,z) for x in R(256,283) for z in (237,257)]+[(x,y,z) for z in R(237,258) for x in (256,282)])
    scan('room N',[(x,y,260) for x in R(256,283) for y in R(45,57)]); scan('room S',[(x,y,294) for x in R(256,283) for y in R(45,57)])
    scan('room W',[(253,y,z) for z in R(263,292) for y in R(45,57)]); scan('room E',[(285,y,z) for z in R(263,292) for y in R(45,57)])
