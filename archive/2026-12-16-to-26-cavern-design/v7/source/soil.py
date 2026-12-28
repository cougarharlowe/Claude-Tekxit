import numpy as np
from collections import Counter
import world as W
from flora import NEW
nm=W.name.astype(str); ID=W.ID; ME=W.ME
out={}
for k,v in NEW.items():
    if v[3] not in (4,5): continue
    w=np.flatnonzero(nm==v[0])
    if len(w)==0: print(k,v[0],v[1],'not in scan'); continue
    m=np.isin(ID,w)
    a=np.argwhere(m); a=a[a[:,0]>0]
    me=ME[tuple(a.T)]; b=nm[ID[a[:,0]-1,a[:,1],a[:,2]]]; mb=ME[a[:,0]-1,a[:,1],a[:,2]]
    same=me==v[1]
    print(k,v[0],v[1],'n',len(a),'same meta',int(same.sum()),Counter(f'{q}:{r}' for q,r in zip(b,mb)).most_common(4))
ag=np.flatnonzero(np.char.find(nm,'aether')>=0); print([nm[i] for i in ag if (ID==i).any()])
