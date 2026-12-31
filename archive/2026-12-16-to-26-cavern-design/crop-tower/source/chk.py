"""walk, light, reach of the crop machines, collisions with the newest save"""
import sys; sys.path[:0]=['/home/user/cavern/ao']
from view import *
sys.path.insert(0,'/home/user/cavern/v7b')
import os; os.chdir('/home/user/cavern/v7b')
from walk import reach
from collections import Counter, deque
C=q['crop']; X0,Z0,Y0=26,76,10
kind=np.array([9]+[info[k][3] if k in info else 0 for k in pal[1:]]); ps=np.zeros(len(pal),bool)
for i,k in enumerate(pal[1:],1):
    if info[k][3] in (-1,3,4,5,6) or k=='ladder': ps[i]=True
y0,y1,z0,z1,x0,x1=26,92,226,304,236,304
I,M=wbox(x0,x1,y0,y1,z0,z1); nm=np.vectorize(lambda i:RN.get(int(i),'?'))(np.unique(I)); u=np.unique(I)
SOFT=('minecraft:air','minecraft:torch','minecraft:water','minecraft:flowing_water','minecraft:redstone_wire','minecraft:tallgrass','minecraft:sapling')
sf=np.isin(I,[a for a,n in zip(u,nm) if n in SOFT or 'torch' in n or 'sapling' in n or 'flower' in n or 'mushroom' in n and 'block' not in n])
import cls
v=V[y0-Y0:y1-Y0+1,z0-Z0:z1-Z0+1,x0-X0:x1-X0+1]; p=P[y0-Y0:y1-Y0+1,z0-Z0:z1-Z0+1,x0-X0:x1-X0+1]
NATN=('minecraft:stone','minecraft:dirt','minecraft:gravel','minecraft:grass','minecraft:cobblestone')
# collisions: new cells on placed blocks
newpl=[i for i,n in enumerate(pl) if n.startswith(('crop-tower','grassoline','arboretum'))]
def natural(n): return n in NATN or 'ore' in n or n in('ic2:blockmetal','galacticraftcore:basic_block_core','chisel:marble2','chisel:limestone2','appliedenergistics2:sky_stone_block','minecraft:monster_egg','quark:basalt') or 'leaves' in n or 'mushroom' in n or 'log' in n
col=Counter(); ex={}
for a,b,c in np.argwhere(np.isin(p,newpl)&(v>0)&~sf&(I>0)):
    n=RN.get(int(I[a,b,c])); m=int(M[a,b,c]); k=pal[v[a,b,c]]
    if n==info[k][0]: continue
    t=(pl[p[a,b,c]],n,k if not natural(n) else 'natural'); col[t]+=1; ex.setdefault(t,(int(c)+x0,int(a)+y0,int(b)+z0))
print('COLLISIONS (plan, world, design)'); [print('  ',t,n,ex[t]) for t,n in col.most_common(40)]
import csv
sf=sf.copy()
for r in csv.reader(open('/home/user/cavern/ao/clear-now.csv')):
    if r[0].lstrip('-').isdigit():
        a_=(int(r[1])-y0,int(r[2])-z0,int(r[0])-x0)
        if all(0<=a_[i]<I.shape[i] for i in range(3)): sf[a_]=True
S=np.where(v>0,~ps[v],~sf&(I>0))
if '-clean' in sys.argv or 1:   # natural rock in the box counted as cleared
    cl=np.load('/home/user/cavern/ao/clear.npy') if 0 else None
j=lambda x,y,z:(y-y0,z-z0,x-x0)
st=[j(272,46-1,290)]
stand,seen=reach(S,st)
def rep(t,ys,mask):
    s=stand[ys-y0]&mask; r=seen[ys-y0]&mask; print(f'{t:28s} standing {int(s.sum()):4d} reached {int(r.sum()):4d}')
W=lambda m:m[z0-Z0:z1-Z0+1,x0-X0:x1-X0+1]
rep('tower ground path',45,W(C['PATH0']))
for f in (53,62,71): rep(f'tower ring y{f}',f+1,W(C['RING'])); rep(f'tower south path y{f}',f+1,W(C['SP'][f]))
XX,ZZ=np.meshgrid(np.arange(x0,x1+1),np.arange(z0,z1+1))
H=q['hall']
rep('room',45,W(H['li'])); rep('balcony',54,W(H['mi']&H['deck'])); rep('hallway y63',63,(ZZ>=257)&(ZZ<=259)&(XX>=253)&(XX<=285)); rep('bridge/canopy',72,(ZZ>=257)&(ZZ<=292)&(XX>=246)&(XX<=292))
rep('floor 2 outside',45,(ZZ<237)&(XX<285))
# light: flood from glowing blocks
LV_={2:15}
lit=np.zeros(S.shape,int); Q_=deque()
opq=np.where(v>0,np.isin(kind[v],[0])&~np.isin(v,[i for i,k in enumerate(pal) if k in('farm','tread') or i and 'leaf' in k]),~sf&(I>0))
for a,b,c in np.argwhere((v>0)&(kind[v]==2)&~np.isin(v,[pal.index('cell')])): lit[a,b,c]=15; Q_.append((a,b,c))
while Q_:
    a,b,c=Q_.popleft(); l=lit[a,b,c]-1
    if l<=0: continue
    for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
        n=(a+d[0],b+d[1],c+d[2])
        if all(0<=n[i]<S.shape[i] for i in range(3)) and not opq[n] and lit[n]<l: lit[n]=l; Q_.append(n)
need9=Counter(); low=Counter()
for a,b,c in np.argwhere((v>0)&np.isin(v,[i for i,k in enumerate(pal) if k.startswith('c_') or k=='sticks'])):
    k=pal[v[a,b,c]]; need9[(a+y0,k)]+=1; low.setdefault((a+y0,k),99); low[(a+y0,k)]=min(low[(a+y0,k)],lit[a,b,c])
print('crop count',sum(need9.values())); print('lowest light per crop',{f'{k[1]}@{k[0]}':(need9[k],int(low[k])) for k in sorted(need9)})
print('dark standing cells (<8) in the tower/room', int(((lit<8)&stand&seen&((ZZ<=294)&(ZZ>=237)&(XX>=256)&(XX<=286))[None]&(np.arange(y0,y1+1)[:,None,None]<77)).sum()))
dk=Counter((int(a)+y0) for a,b,c in np.argwhere((lit<8)&stand&seen&((ZZ<=294)&(ZZ>=237)&(XX>=256)&(XX<=286))[None]&(np.arange(y0,y1+1)[:,None,None]<77))); print('dark by y',sorted(dk.items()))
print('DARKPOS',[(int(c_)+x0,int(a)+y0,int(b)+z0) for a,b,c_ in np.argwhere((lit<8)&stand&seen&((ZZ<=294)&(ZZ>=237)&(XX>=256)&(XX<=286))[None]) if 45<=a+y0<=61 or (a+y0>=62 and b+z0<257)])
# reach
ma=[(int(c)+x0,int(a)+y0,int(b)+z0) for a,b,c in np.argwhere(v==pal.index('matron'))]; ha=[(int(c)+x0,int(a)+y0,int(b)+z0) for a,b,c in np.argwhere(v==pal.index('harv'))]
mm=hh=tot=0; miss=[]
for a,b,c in np.argwhere((v>0)&np.isin(v,[i for i,k in enumerate(pal) if k.startswith('c_') or k=='sticks'])):
    x,y,z=int(c)+x0,int(a)+y0,int(b)+z0; tot+=1
    m=any(abs(x-A)<=4 and abs(y-B)<=2 and abs(z-C_)<=4 for A,B,C_ in ma); h=any(max(abs(x-A),abs(y-B),abs(z-C_))<=5 for A,B,C_ in ha); mm+=m; hh+=h
    if not m: miss.append((x,y,z))
    if h and pal[v[a,b,c]] in('sticks','c_par'): miss.append(('breeding harvested',x,y,z))
print('matrons',len(ma),'harvesters',len(ha),'crops',tot,'matron',mm,'harvester',hh,miss[:12],len(miss))
np.save('/tmp/seen.npy',seen)
np.save('/tmp/stand.npy',stand)
inr=(C['inner'][y0-Y0:y1-Y0+1,z0-Z0:z1-Z0+1,x0-X0:x1-X0+1])|(W(C['TIN'])[None]&((np.arange(y0,y1+1)>=45)&(np.arange(y0,y1+1)<=74))[:,None,None])
d=np.argwhere((lit<8)&stand&seen&inr); print('INSIDE dark',Counter(int(a)+y0 for a,b,c in d),[(int(c_)+x0,int(a)+y0,int(b)+z0) for a,b,c_ in d if a+y0<63][:30])
