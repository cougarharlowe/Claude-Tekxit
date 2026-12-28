"""Build portable Project Bench surveys. Does not write to the save."""
from pathlib import Path
from math import hypot,atan2,pi,sqrt
import gzip,struct,time,sys,json,csv,collections
D=Path(__file__).resolve().parent
sys.path.insert(0,str(D.parent/'patch-mod/tools'))
from forced import read_nbt
world=D.parents[1]/'Tekxit-3.14-Pi-custom/world'
registry={e['K'] for e in read_nbt(str(world/'level.dat'))['FML']['Registries']['minecraft:blocks']['ids']}
palette=[
('structure_void',0,'Ignore','000000'),('quark:marble',1,'Polished marble','eee5cf'),
('quark:basalt',1,'Polished basalt','383e48'),('stained_glass',9,'Cyan glass','478899'),
('sea_lantern',0,'Sea lantern','affff5'),('concrete',1,'Orange concrete','cc6128'),
('concrete',4,'Yellow concrete','f6ae28'),('stained_glass',3,'Light blue glass','84d4e6'),
('glowstone',0,'Glowstone','ffc668'),('stone',6,'Polished andesite','969fa7'),
('log',0,'Oak log','866043'),('leaves',4,'Oak leaves (persistent)','458941'),
('leaves',6,'Birch leaves (persistent)','8abb45'),('dirt',0,'Dirt','815235'),
('stained_glass',11,'Blue glass','2662ae'),('iron_bars',0,'Iron bars','6f767b'),
('concrete',15,'Black concrete','1e232d'),('stone_slab',0,'Stone slab','abb4ba')]
palette=[(n if ':' in n else 'minecraft:'+n,m,label,color) for n,m,label,color in palette]
assert all(p[0] in registry for p in palette)
_,M,B,G,L,C,Y,A,H,S,T,F,J,Dirt,W,R,K,Sl=range(len(palette))
v={}
def put(x,y,z,b):
    if b:v[x,y,z]=b
    else:v.pop((x,y,z),None)
def box(x,u,y,h,z,w,b):
    for i in range(x,u+1):
        for j in range(y,h+1):
            for k in range(z,w+1):put(i,j,k,b)
def pillar(x,z,lo,hi,b):box(x,x,lo,hi,z,z,b)
def entry(x,z,h=4):
    box(x-2,x+2,0,h,z,z,M)
    box(x-1,x+1,0,2,z,z,0)
    for dx in [-2,2]:
        put(x+dx,0,z,B);put(x+dx,2,z,Y)
    box(x-1,x+1,3,3,z,z,L)
def shell(heights,skin):
    for (x,z),h in heights.items():
        n=min(heights.get((x+i,z+j),-1) for i,j in ((1,0),(-1,0),(0,1),(0,-1)))
        for y in range(max(0,min(n,h)),h+1):
            put(x,y,z,skin(x,y,z,h))
    # Stitch diagonal walls into a continuous buildable perimeter.
    for x,z in list(heights):
        if (x,0,z) not in v:continue
        for dx in [-1,1]:
            if (x+dx,0,z+1) not in v:continue
            if (x+dx,0,z) in v or (x,0,z+1) in v:continue
            for u,w in [(x+dx,z),(x,z+1)]:
                if (u,w) in heights:
                    for y in range(heights[u,w]):
                        put(u,y,w,skin(u,y,w,heights[u,w]))
                    break
def arc():
    a={}
    for x in range(-18,19):
        for z in range(-18,12):
            r=hypot(x,z)
            if 9<=r<=18.4 and (z<0 or abs(x)>=9):
                t=abs(atan2(x,-z))*180/pi
                rib=min(abs(t-i) for i in [0,23,46,69,92,115])<3.3 or z==11
                a[x,z]=(6 if 11<=r<17 else 5)+int(rib)
    def skin(x,y,z,h):
        r=hypot(x,z)
        if y==h:
            if h==7 or z==11 or r<10 or r>17.4:return M
            if 13<=r<15 and h==6:return H if (x+z)%4 else C
            return B
        if y==0:return B
        if z==11 or (x*3+z*2)%9==0:return M
        if y in (2,3):return H if r<10.2 else G
        return C if y==1 and r>=17 else B
    shell(a,skin)
    for sign in [-1,1]:
        entry(sign*12,11)
        for z in [-2,5]:
            box(sign*9,sign*9,0,3,z-1,z+1,0)
            pillar(sign*8,z,0,4,B)
        box(sign*8,sign*8,4,4,-3,6,Y)
        for z in range(-5,8,4):put(sign*14,a[sign*14,z]-1,z,L)
    box(-8,8,5,5,2,2,Y)
    for x in range(-7,8,3):put(x,5,2,K)
    pillar(-2,2,3,4,R);put(-2,3,2,H)
    for x in (-5,0,5):
        z=round(-sqrt(81-x*x))+1
        box(x-1,x+1,0,2,z,z,B);put(x,1,z,H);put(x,2,z,C)
def trident():
    a={};style={}
    for x in range(-20,21):
        for z in range(-16,21):
            r=max(abs(x),abs(z),.71*(abs(x)+abs(z)))
            if r<=7.2:
                a[x,z]=7
                style[x,z]=L if r<1 or 4.5<r<=5.2 else (A if r<=4.5 and x*z else B)
            else:
                for dx,dz in [(0,1),(.866,-.5),(-.866,-.5)]:
                    u=x*dx+z*dz;w=abs(x*dz-z*dx)
                    if 0<u<=20 and w<=4.4+max(0,u-14)*.24:
                        a[x,z]=6 if 2<=w<=3.6 else 5
                        style[x,z]=M if w>=2 or u>19 else (L if int(u)%5==0 else G)
    def skin(x,y,z,h):
        if y==h:return style[x,z]
        if y==0:return B
        if y>=5:return B if h==7 else M
        if y in (2,3):return L if (x+z)%9==0 else G
        return C if y==1 else M
    shell(a,skin)
    entry(0,20)
    for s in [-1,1]:
        for z in range(8,20,4):pillar(s*4,z,0,5,M);put(s*4,2,z,L)
        for i in range(3):
            pillar(s*(5-i),20,i,i+1,Y)
        for x,z in [(8,-5),(12,-7),(16,-9)]:
            put(s*x,a[s*x,z]-1,z,L)
    for x in [-3,3]:
        for z in [-3,3]:pillar(x,z,0,5,B);put(x,3,z,L)
def refinery():
    for mid,back,front in [(-9,-3,12),(9,-14,9)]:
        for x in range(mid-5,mid+6):
            for z in range(back,front+1):
                edge=abs(x-mid)==5
                end=z in [front,back]
                rib=(front-z)%5==0
                if edge or end:
                    for y in range(5):put(x,y,z,B if y==0 else M if rib or end or y==4 else C if y==1 else G)
                put(x,5,z,M if edge or end or rib else B)
                if not edge and z>back and z<front-1:
                    if (front-z)%5 in (2,3,4):put(x,6,z,M if abs(x-mid)==4 else G if (front-z)%5==2 else B)
                    if (front-z)%5==3:put(x,7,z,M)
        entry(mid,front)
        for s in [-1,1]:
            for y in range(4):put(mid+s*(5-y%3),y,front,Y)
        for z in range(back+2,front,5):put(mid,5,z,L)
    for x in range(-4,5):
        box(x,x,3,6,0,4,0)
        for z in range(5):
            put(x,3,z,B);put(x,6,z,M if z in [0,4] else A)
            if z in [0,4]:pillar(x,z,4,5,G if x%4 else M)
    for cx,cz,h in [(-15,-8,6),(-9,-12,7),(-3,-10,6)]:
        for dx in range(-3,4):
            for dz in range(-3,4):
                r=hypot(dx,dz)
                if r>3.2:continue
                x,z=cx+dx,cz+dz
                if r>=2.2:
                    for y in range(h):put(x,y,z,B if y in (0,h-1) else C if y==2 else H if y==h-2 else S)
                put(x,h-1,z,S if r<2.2 else B)
                if r<1.6:put(x,h,z,B if r else L)
        box(cx,cx,2,2,cz+3,-3,C)
    box(-3,4,2,2,-10,-10,C)
    pillar(-3,-3,0,2,S)
    box(-4,-3,2,2,-3,-3,C)
    box(-15,-14,2,2,-3,-3,C)

    # Two flights inside the halls reach the elevated walkway.
    for s in [-1,1]:
        for i in range(4):
            box(s*(8-i),s*(8-i),0,i,1,3,S)
            if i>=2:
                box(s*(8-i),s*(8-i),5,5,1,3,0)
                box(s*(8-i),s*(8-i),6,6,1,3,A)
def garden():
    a={};tops={}
    for x in range(-19,20):
        for z in range(-13,14):
            for cx,cz,r,peak in [(-6,0,13,7),(10,2,9,6)]:
                dx,dz=x-cx,z-cz
                d=hypot(dx,dz)
                if d>r+.25:continue
                h=round(1+(peak-1)*sqrt(max(0,1-(d/(r+.4))**2)))
                if h<=a.get((x,z),0):continue
                a[x,z]=h
                tops[x,z]=M if dx*dz==0 or abs(dx)==abs(dz) or d<2 else A
    def skin(x,y,z,h):
        if y==0:return B
        if y==1:return H if (x+z)%6==0 else C
        return tops[x,z]
    shell(a,skin)
    box(-8,-4,0,4,11,14,M)
    box(-7,-5,0,3,10,14,0)
    entry(-6,14)
    for x,z in [(-10,-1),(-3,-5),(-13,4),(11,0),(7,5)]:
        for dx in range(-2,3):
            for dz in range(-2,3):
                if abs(dx)+abs(dz)>3:continue
                u,w=x+dx,z+dz
                if a.get((u,w),0)<4:continue
                put(u,0,w,Dirt if max(abs(dx),abs(dz))<=1 else S)
                if a[u,w]>=5:put(u,3,w,J if (u+w)%3==0 else F)
                if a[u,w]>=6 and abs(dx)+abs(dz)<3:put(u,4,w,F)
        pillar(x,z,1,3,T)
    for x in range(-11,-6):
        for z in range(5,9):
            if hypot(x+9,z-6.5)<2.4:put(x,0,z,W if (x+z)%5 else L)
    for x,z in [(-2,5),(-2,8),(-14,-4),(10,7),(14,3),(5,-1),(-8,-7)]:
        box(x-1,x+1,0,0,z,z,S)
        for dx in (-1,1):put(x+dx,1,z,J)
        put(x,1,z,H)
    # Reopen the entry after landscaping.
    box(-7,-5,0,2,9,14,0)

def pack(fmt,*args):return struct.pack('>'+fmt,*args)
def string(s):return pack('H',len(s))+s.encode('ascii')
def tag(t,n,data):return bytes([t])+string(n)+data
def integer(n,i):return tag(3,n,pack('i',i))
def label(n,s):return tag(8,n,string(s))
def compoundlist(n,items):return tag(9,n,pack('Bi',10,len(items))+b''.join(i+b'\0' for i in items))
def serialize(name,size,blocks):
    data=integer('Version',1)+label('Name',name)+label('Author','Codex')+tag(4,'Created',pack('q',int(time.time()*1000)))
    for axis,d in zip('XYZ',size):data+=integer('Size'+axis,d)
    data+=tag(4,'Origin',pack('q',54<<26))+integer('Dimension',0)
    data+=compoundlist('Palette',[label('Name',n)+integer('Meta',m) for n,m,*rest in palette])
    data+=tag(11,'Blocks',pack('i',len(blocks))+pack(str(len(blocks))+'i',*blocks))
    return gzip.compress(tag(10,'',data+compoundlist('Tiles',[])+compoundlist('Entities',[])+b'\0'))
def walk(start):
    def valid(x,y,z):
        return (y==0 or (x,y-1,z) in v) and (x,y,z) not in v and (x,y+1,z) not in v
    assert valid(*start)
    seen={start};q=[start]
    for x,y,z in q:
        for dx,dz in ((1,0),(-1,0),(0,1),(0,-1)):
            for dy in (0,1,-1):
                t=(x+dx,y+dy,z+dz)
                if t in seen or not valid(*t) or not (-21<=t[0]<=21 and -19<=t[2]<=21):continue
                if dy==1 and (x,y+2,z) in v:continue
                if dy==-1 and (t[0],y+2,t[2]) in v:continue
                seen.add(t);q.append(t)
    return seen
def save(fn,name,x0,x1,z0,z1,start,checks):
    v.clear();fn()
    seen=walk(start)
    for p in checks:assert p in seen,(name,p)
    sx,sy,sz=x1-x0+1,max(y for x,y,z in v)+1,z1-z0+1
    assert sy<=8
    blocks=[v.get((x,y,z),0) for y in range(sy) for z in range(z0,z1+1) for x in range(x0,x1+1)]
    assert len(v)==sum(bool(i) for i in blocks)
    path=D/(name+'.pbs')
    path.write_bytes(serialize(name,(sx,sy,sz),blocks))
    s=read_nbt(str(path))
    assert s['Name']==name and list(s['Blocks'])==blocks
    assert [(e['Name'],e['Meta']) for e in s['Palette']]==[p[:2] for p in palette]
    assert all(s['Blocks'][(y*sz+z-z0)*sx+x-x0]==b for (x,y,z),b in v.items())
    print(name,sx,sy,sz,len(v),'walkable',len(seen))
    return dict(name=name,size=[sx,sy,sz],offset=[-x0,-z0],blocks=blocks)
plans=[
 save(arc,'arc-foundry',-18,18,-18,11,(12,0,11),[(-12,0,11),(0,0,-14),(0,0,0)]),
 save(trident,'trident-works',-20,20,-16,20,(0,0,20),[(0,0,0),(-15,0,-9),(15,0,-9)]),
 save(refinery,'split-refinery',-18,18,-15,12,(-9,0,12),[(0,4,2),(9,0,9),(-9,0,0)]),
 save(garden,'seed-vault',-19,19,-13,14,(-6,0,14),[(-6,0,0),(10,0,3)])]
with (D/'materials.csv').open('w',newline='') as f:
    w=csv.writer(f);w.writerow(['Material','ID','Meta']+[p['name'] for p in plans])
    for i,(n,m,l,c) in enumerate(palette):
        counts=[p['blocks'].count(i) for p in plans]
        if i and sum(counts):w.writerow([l,n,m]+counts)
if (D/'viewer.template').exists():
    (D/'review.html').write_text((D/'viewer.template').read_text(encoding='utf8').replace('DATA_HERE',json.dumps([palette,plans])),encoding='utf8')

