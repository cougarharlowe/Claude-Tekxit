import numpy as np,pickle,json,glob,collections as C
z=np.load('/tmp/rv/w.npz');ID,ME=z['ID'],z['ME'];ids,TE=pickle.load(open('/tmp/rv/w.pkl','rb'))
soft=('torch','air','tallgrass','double_plant','flower','fluid','water','lava','sapling','vine','snow_layer','carpet','rail','redstone_wire','web','reeds','deadbush','speleothem','roots','glowcap')
passable=np.zeros(5000,bool)
for i,n in ids.items():
    b=n.split(':')[1]
    if any(s in b for s in soft) or n in('minecraft:brown_mushroom','minecraft:red_mushroom'): passable[i]=True
passable[0]=True
S=~passable[ID]   # y,z,x
fl=np.zeros(5000,bool)
for i,n in ids.items():
    if any(s in n.split(':')[1] for s in('water','lava','fluid')): fl[i]=True
F=fl[ID]
own=np.full(ID.shape,-1,np.int16);names=[]
airp=[]
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    d=json.load(open(f));names.append(d['name'][7:])
    for q in d['cells']:
        x,y,zz=q[:3];k=d['palette'][q[3]]['key']
        if k in('air','water'): airp.append((y,zz,x,k));continue
        S[y,zz,x]=True;F[y,zz,x]=False;own[y,zz,x]=len(names)-1
for y,zz,x,k in airp: 
    if own[y,zz,x]<0: S[y,zz,x]=False;F[y,zz,x]=False
AW='airwins' in __import__('sys').argv
if AW:
    for y,zz,x,k in airp:S[y,zz,x]=False
st=np.zeros_like(S);st[1:-1]=S[:-2]&~S[1:-1]&~S[2:]&~F[1:-1]
seen=np.zeros_like(S);q=C.deque()
s=next((18,zz,224) for zz in range(300,330) if st[18,zz,224]);seen[s]=1;q.append(s)
while q:
    y,zz,x=q.popleft()
    for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
        X,Z=x+dx,zz+dz
        if not(60<=X<400 and 100<=Z<440):continue
        for dy in(1,0,-1,-2,-3):
            Y=y+dy
            if Y<1 or Y>120 or not st[Y,Z,X] or seen[Y,Z,X]:continue
            if dy==1 and S[y+2,zz,x]:continue
            if dy<0 and S[Y:y+2,Z,X].any():continue
            seen[Y,Z,X]=1;q.append((Y,Z,X))
print('mode',AW)
for i,n in enumerate(names):
    ys,zs,xs=np.where(own==i);tot=C.Counter();r=C.Counter()
    for a,b,c in zip(ys,zs,xs):
        if a<126 and st[a+1,b,c]: tot[int(a)+1]+=1;r[int(a)+1]+=int(seen[a+1,b,c])
    if 'bio' in n or 'build' in n or 'float' in n or 'stairs' in n: print(n,{y:(r[y],tot[y]) for y in sorted(tot)})
np.save('/tmp/rv/seen%d.npy'%AW,seen);np.save('/tmp/rv/st%d.npy'%AW,st)
for lab,(x0,y0,z0,x1,y1,z1) in dict(bioA=(254,63,248,262,63,254),bioB=(272,63,244,278,63,250),tree=(265,63,265,278,63,280),green=(290,63,255,306,63,261),fuller=(312,27,206,328,27,222),vortex=(272,36,204,288,36,220),circlesA=(252,51,244,264,51,257),spiralin=(253,36,246,263,36,257)).items():
    a=st[y0:y1+1,z0:z1+1,x0:x1+1];b=seen[y0:y1+1,z0:z1+1,x0:x1+1];print(lab,int(b.sum()),'/',int(a.sum()))
# natural surface: is any surface reached
print('max reached y',np.where(seen.any(axis=(1,2)))[0].max())
