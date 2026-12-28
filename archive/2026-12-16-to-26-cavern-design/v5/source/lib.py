import glob, os, sys, json
import numpy as np
from PIL import Image
import pbs
D='/mnt/project-files/tekxit-update/schematic-review/pc-copies/'
OWD=D+'schematics/Individual/Orbital-Works/'
RGB={('minecraft:concrete',13):(73,91,36),('minecraft:concrete',5):(94,169,24),('minecraft:concrete',1):(224,97,0),('minecraft:concrete',4):(240,175,21),
('minecraft:concrete',9):(21,137,145),('minecraft:concrete',11):(44,46,143),('minecraft:concrete',15):(12,14,18),('minecraft:concrete',0):(207,213,214),
('minecraft:concrete',3):(36,137,199),('minecraft:concrete',14):(142,33,33),('minecraft:concrete',7):(54,57,61),('minecraft:concrete',8):(125,125,115),('minecraft:concrete',12):(96,59,31),('minecraft:concrete',10):(100,31,156),('minecraft:concrete',2):(169,48,159),
('minecraft:leaves',4):(66,122,40),('minecraft:leaves',6):(120,158,86),('minecraft:leaves',5):(50,92,56),('minecraft:sea_lantern',0):(205,235,226),('minecraft:glowstone',0):(250,214,130),
('minecraft:stained_glass',3):(120,176,222),('minecraft:stained_glass',9):(70,150,176),('minecraft:stained_glass',11):(52,78,186),
('minecraft:stone',6):(146,147,148),('quark:basalt',1):(66,63,68),('quark:marble',1):(238,234,228),('minecraft:log',0):(104,82,50),('minecraft:dirt',0):(134,96,67),('minecraft:iron_bars',0):(150,150,155)}
def col(n,m):
    if (n,m) in RGB: return RGB[(n,m)]
    for (a,b),c in RGB.items():
        if a==n: return c
    return (255,0,255)
def ow(fn):
    r=pbs.load(fn); a=np.array(r['Blocks']).reshape(r['SizeY'],r['SizeZ'],r['SizeX'])
    pal=[(p['Name'],p['Meta']) for p in r['Palette']]
    o=int(r['Origin']) & ((1<<64)-1)
    x=o>>38; y=(o>>26)&4095; z=o&67108863
    if x>=1<<25: x-=1<<26
    if z>=1<<25: z-=1<<26
    if y>=2048: y-=4096
    return a,pal,(x,y,z)
def top(a,pal,s=4,shade=True):
    H,Z,X=a.shape
    solid=np.array([n!='minecraft:structure_void' and n!='minecraft:air' for n,m in pal])
    S=solid[a]
    h=np.where(S.any(0),H-1-np.argmax(S[::-1],0),-1)
    im=np.full((Z,X,3),18,np.uint8)
    cl=np.array([col(n,m) for n,m in pal],float)
    zz,xx=np.nonzero(h>=0)
    c=cl[a[h[zz,xx],zz,xx]]
    f=0.72+0.28*(h[zz,xx]/max(1,H-1))
    im[zz,xx]=np.clip(c*f[:,None],0,255)
    if shade:
        hh=np.pad(h,1,mode='edge')
        d=(h-hh[:-2,1:-1])+(h-hh[1:-1,:-2])
        im=np.clip(im.astype(float)*(1+0.10*np.clip(d,-3,3))[:,:,None],0,255).astype(np.uint8)
    return Image.fromarray(im).resize((X*s,Z*s),0)
