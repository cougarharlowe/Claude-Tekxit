"""Read only. Run from the Tekxit-update repository with Python and NumPy.
This diagnostic reads the local planner's imports. Never uses the hub or emits work.
"""
from pathlib import Path
import sys,datetime,collections
import numpy as np
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2]
f=root/'homebrew/turtle-tasks/fleet'
if not (f/'lanes.py').exists():raise SystemExit('Keep schematics inside Tekxit-update for this optional comparison.')
sys.path.insert(0,str(f))
from lanes import committed,world,loader,safe_neighbors,LOADED
get=loader(world/'region/r.0.0.mca')
old=np.load(f/'lanes.npz')
air=old['air'];rock=old['rock'];meta=old['meta']
jobs=list(committed())
print('Read-only map comparison',datetime.datetime.now().isoformat(timespec='seconds'))
print('Region snapshot',datetime.datetime.fromtimestamp((world/'region/r.0.0.mca').stat().st_mtime))
print('Static mask',datetime.datetime.fromtimestamp((f/'lanes.npz').stat().st_mtime))
for fill in [True,False]:
    pts={tuple(p) for _,j in jobs if j['fill']==fill for p in j['cells']}
    match=('quark:basalt',1) if fill else ('minecraft:air',0)
    print('Saved',match,'matches',sum(get(*p)==match for p in pts),'of',len(pts))
print('Confirmed cut cells still marked non-air by the original mask',sum(not air[x-24,y,z-74] and get(x,y,z)==('minecraft:air',0) for x,y,z in pts))
new=collections.Counter()
for x,y,z in pts:
    if not rock[x-24,y+1,z-74] or air[x-24,y,z-74] or air[x-24,y+2,z-74] or (x>>4,z>>4) not in LOADED:continue
    if 222<=x<=240 and 297<=z<=334 or (x-224)**2+(z-259)**2<16**2:continue
    if 170<=x<=275 and 275<=z<=345 and y+1>=58:continue
    if get(x,y,z)==('minecraft:air',0) and get(x,y+1,z)==('minecraft:stone',int(meta[x-24,y+1,z-74])) and safe_neighbors(get,x,y+1,z):
        new[y+1]+=1
print('Potential next cells excluded by the stale standing-space check',sum(new.values()))
for h,count in sorted(new.items()):print(' Y%d %d'%(h,count))
print('This is a screening count. It does not validate a fresh hazard radius, current approvals, route, live block, funding, worker or loaded chunk.')
print('Former blockage at X235 Y45 Z302 reads',get(235,45,302),'in this save.')
