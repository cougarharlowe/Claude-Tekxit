from base import *
from collections import Counter
D1=RR<=37.4
def nm(y,j,l): return W.name[W.ID[y,Z0+j,X0+l]]
for y in range(44,64):
    i=y-Y0; r=D1
    c=Counter()
    for j,l in np.argwhere(other[i]&r): c[nm(y,j,l)]+=1
    print(y,'nat',int((nat[i]&r).sum()),'bas',int((basalt[i]&r).sum()),'water',int((water[i]&r).sum()),'other',int((other[i]&r).sum()),'open',int((~solid_now[i]&~water[i]&r).sum()),'| south',int((nat[i]&r&(ZZ>=269)).sum()), c.most_common(5))
from PIL import Image
im=[]
def sl(y):
    i=y-Y0; a=np.zeros((N,N,3),np.uint8)+18
    a[nat[i]]=(120,110,100); a[basalt[i]]=(60,60,200); a[other[i]]=(240,160,40); a[water[i]]=(40,140,255); a[te[i]]=(255,40,40); a[torch[i]]=(255,255,0)
    b=np.abs(RR-37)<.5; a[b]=(0,255,120)
    return a[224-76:344-76,170-26:300-26]
ys=[52,53,54,55,56,57,58,59,60,61,62,63]
rows=[np.concatenate([np.pad(sl(y),((2,2),(2,2),(0,0)),constant_values=255) for y in ys[k:k+4]],1) for k in (0,4,8)]
A=np.concatenate(rows,0); Image.fromarray(A).resize((A.shape[1]*3,A.shape[0]*3),0).save('/home/user/cavern/ref/l1.png'); print(A.shape)
