import numpy as np, world as W
nm=W.name.astype(str); H=(228,300)
def find(n,ms):
    w=np.flatnonzero(nm==n); k=np.isin(W.ID,w)&np.isin(W.ME,ms); a=np.argwhere(k)
    if len(a)==0: print(n,ms,None); return
    # densest natural group near the base: nearest cell
    d=np.hypot(a[:,2]-H[0],a[:,1]-H[1]); q=a[d.argmin()]; print(n,ms,len(a),'nearest x%d y%d z%d (%d away)'%(q[2],q[0],q[1],d.min()))
for n,ms in [('natura:overworld_leaves',(0,)),('natura:overworld_leaves',(1,)),('natura:overworld_leaves2',(3,)),('natura:overworld_leaves2',(1,)),('natura:overworld_leaves2',(0,)),('redwoods:redwood_leaves',(0,)),('redwoods:fir_leaves',(0,)),('tconstruct:slime_leaves',(0,)),('tconstruct:slime_leaves',(1,)),('tconstruct:slime_leaves',(0,4,8,12)),('tconstruct:slime_leaves',(1,5,9,13)),('botania:flower',tuple(range(16))),('botania:mushroom',tuple(range(16))),('quark:crystal',tuple(range(8))),('quark:glowshroom',tuple(range(16))),('natura:nether_glowshroom',tuple(range(16))),('natura:overworld_logs2',(3,)),('natura:overworld_logs2',(0,)),('harvestcraft:frostgarden',(0,)),('botania:doubleflower1',tuple(range(16)))]: find(n,ms)
w=np.flatnonzero(nm=='natura:overworld_leaves2'); k=np.isin(W.ID,w); print(np.bincount(W.ME[k])); w=np.flatnonzero(nm=='natura:overworld_leaves'); k=np.isin(W.ID,w); print(np.bincount(W.ME[k])); w=np.flatnonzero(nm=='tconstruct:slime_leaves'); k=np.isin(W.ID,w); print(np.bincount(W.ME[k]))
