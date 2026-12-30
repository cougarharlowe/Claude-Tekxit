"""Where the nearest wild examples of each plant and decor block stand, from the Dec 23 world scan."""
import json, numpy as np
import world as W
from flora import NEW
nm=W.name.astype(str); ID=W.ID; ME=W.ME; H=(228,300)
def find(n,m=None):
    w=np.flatnonzero(nm==n)
    if len(w)==0: return None
    k=np.isin(ID,w)
    if m is not None: k&=(ME==m)
    a=np.argwhere(k)
    if len(a)==0: return None
    d=np.hypot(a[:,2]-H[0],a[:,1]-H[1]); q=a[d.argmin()]
    return dict(n=len(a),x=int(q[2]),y=int(q[0]),z=int(q[1]),d=int(d.min()))
out={}
for k,v in NEW.items():
    m=v[1]
    r=find(v[0],m)
    out[k]=dict(id=v[0],m=m,name=v[4],sure=v[5],near=r)
    if r: print(k,v[0],m,r)
json.dump(out,open('found.json','w'))
mods={}
seen=[(int((ID==i).sum()),nm[i]) for i in np.unique(ID)]
want=('flower','leaves','sapling','bush','garden','mushroom','crop','hive','lantern','crystal','glow','vine','roots','coral','cloud','log')
print([ (n,c) for c,n in sorted(seen,reverse=True) if any(w in n for w in want) and not n.startswith('minecraft:')])
print(W.ID.shape)
