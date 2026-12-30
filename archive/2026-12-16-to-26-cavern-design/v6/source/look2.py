from base import *
from collections import Counter
from PIL import Image
x0,x1,z0,z1=236,312,236,316
def nm(y,z,x): return W.name[W.ID[y,z,x]]
for y in range(44,93):
    a=W.ID[y,z0:z1,x0:x1]; c=Counter(W.name[a].ravel()); c.pop('minecraft:air',0); print(y,sum(c.values()),[(k.split(':')[-1] if k.startswith('mine') else k,v) for k,v in c.most_common(9)])
def colr(sl):
    n,o,w,b,t,to,f=sl; a=np.zeros(n.shape+(3,),np.uint8)+18
    a[n]=(120,110,100); a[o]=(240,160,40); a[b]=(60,60,200); a[w]=(40,140,255); a[t]=(255,40,40); a[f]=(60,170,60); a[to]=(255,255,0); return a
leaf=np.array([('leaves' in str(q) or 'log' in str(q) or 'sapling' in str(q) or 'rubber' in str(q)) for q in W.name])[W.ID][S]
arr=[nat,other,water,basalt,te,torch,leaf]
P=[]
for y in (58,60,61,62,63,64,66,69,72,75,78,82):
    P.append(np.pad(colr([q[y-Y0,z0-Z0:z1-Z0,x0-X0:x1-X0] for q in arr]),((1,1),(1,1),(0,0)),constant_values=255))
g=np.concatenate([np.concatenate(P[k:k+4],1) for k in (0,4,8)],0); Image.fromarray(g).resize((g.shape[1]*5,g.shape[0]*5),0).save('/home/user/cavern/ref/l2.png')
Q=[]
for x in (262,269,276): Q.append(np.pad(colr([q[40-Y0:92-Y0,z0-Z0:z1-Z0,x-X0][::-1] for q in arr]),((1,1),(1,1),(0,0)),constant_values=255))
for z in (266,276,284): Q.append(np.pad(colr([q[40-Y0:92-Y0,z-Z0,x0-X0:x1-X0][::-1] for q in arr]),((1,1),(1,5),(0,0)),constant_values=255))
g=np.concatenate([np.concatenate(Q[:3],1),np.concatenate(Q[3:],1)],0); Image.fromarray(g).resize((g.shape[1]*6,g.shape[0]*6),0).save('/home/user/cavern/ref/l3.png')
