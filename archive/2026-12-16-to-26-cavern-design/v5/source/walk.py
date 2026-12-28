import numpy as np
from collections import deque
def reach(solid, starts, jump=1, drop=3, lad=None):
    """solid[y,z,x] bool. stand cell = feet cell free, head free, block under solid. BFS 4-neighbour."""
    H,Z,X=solid.shape
    s=np.ones((H+3,Z+2,X+2),bool); s[1:H+1,1:-1,1:-1]=solid; s[H+1:,1:-1,1:-1]=False
    free=~s
    stand=np.zeros_like(free); stand[1:-1]=free[1:-1]&free[2:]&s[:-2]
    LA=None
    if lad is not None:
        LA=np.zeros_like(s); LA[1:H+1,1:-1,1:-1]=lad; stand|=LA&free
    seen=np.zeros_like(stand); q=deque()
    for (y,z,x) in starts:
        p=(y+1,z+1,x+1)
        if stand[p] and not seen[p]: seen[p]=True; q.append(p)
    while q:
        y,z,x=q.popleft()
        if LA is not None:
            for n in (y+1,y-1):
                if 0<n<stand.shape[0] and (LA[n,z,x] or (LA[y,z,x] and free[n,z,x] and n>y)) and not seen[n,z,x]: seen[n,z,x]=True; q.append((n,z,x))
        for dz,dx in((1,0),(-1,0),(0,1),(0,-1)):
            a,b=z+dz,x+dx
            if stand[y,a,b]: n=y
            elif y+1<stand.shape[0] and stand[y+1,a,b] and (y+2>=s.shape[0] or free[min(y+2,s.shape[0]-1),z,x]): n=y+1
            elif free[y,a,b] and free[y+1,a,b]:
                n=None
                for d in range(1,drop+1):
                    if y-d<1: break
                    if stand[y-d,a,b]: n=y-d;break
                    if s[y-d,a,b]: break
                if n is None: continue
            else: continue
            if not seen[n,a,b]: seen[n,a,b]=True; q.append((n,a,b))
    return stand[1:H+1,1:-1,1:-1], seen[1:H+1,1:-1,1:-1]
