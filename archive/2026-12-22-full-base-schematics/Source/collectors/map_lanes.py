import numpy as np, csv
import sys, json, gzip, struct, time, io, zlib, os
from collections import Counter, deque
S = None
sys.path.insert(0, r'C:/Users/Cougar/Desktop/Tekxit-update/homebrew/patch-mod/tools')
from forced import read_tag, read_nbt
lvl = read_nbt('Tekxit-3.14-Pi-custom/world/level.dat'); reg = {e['V']: e['K'] for e in lvl['FML']['Registries']['minecraft:blocks']['ids']}
from scipy import ndimage as nd
from pathlib import Path
root=Path(__file__).parent.parent
tiles=np.zeros((395,91,395),bool)
X0,X1,Y0,Y1,Z0,Z1=24,418,0,90,74,468
w=np.zeros((X1-X0+1,Y1-Y0+1,Z1-Z0+1),np.int32)
def arr(v): return np.frombuffer(bytes(x&255 for x in v) if not isinstance(v,(bytes,bytearray)) else v,np.uint8)
def nibs(v):
    a=arr(v); o=np.empty(4096,np.int32); o[0::2]=a&15; o[1::2]=a>>4; return o
data=open('Tekxit-3.14-Pi-custom/world/region/r.0.0.mca','rb').read()
for cx in range(X0>>4,(X1>>4)+1):
    for cz in range(Z0>>4,(Z1>>4)+1):
        i=(cx&31)+(cz&31)*32; off=struct.unpack('>I',data[4*i:4*i+4])[0]>>8
        assert off
        o=off*4096; ln=struct.unpack('>I',data[o:o+4])[0]; b=io.BytesIO(zlib.decompress(data[o+5:o+4+ln]))
        t=b.read(1)[0]; nl=struct.unpack('>H',b.read(2))[0]; b.read(nl)
        chunk=read_tag(b,t)["Level"]
        for te in chunk.get("TileEntities",[]):
            x,y,z=te["x"],te["y"],te["z"]
            if X0<=x<=X1 and 0<=y<=Y1 and Z0<=z<=Z1: tiles[x-X0,y,z-Z0]=True
        for s in chunk["Sections"]:
            sy=s['Y']
            if sy<0 or sy*16>Y1: continue
            idx=(arr(s['Blocks']).astype(np.int32)<<4)|nibs(s['Data'])
            if 'Add' in s: idx|=nibs(s['Add'])<<12
            if 'Palette' in s: p=np.array(s['Palette']); idx=p[np.minimum(idx,len(p)-1)]
            c=idx.reshape(16,16,16).transpose(2,0,1)
            xa,za=cx*16,cz*16; xs0,zs0=max(xa,X0),max(za,Z0); xs1,zs1=min(xa+16,X1+1),min(za+16,Z1+1); ys1=min(sy*16+16,Y1+1)
            w[xs0-X0:xs1-X0,sy*16:ys1,zs0-Z0:zs1-Z0]=c[xs0-xa:xs1-xa,:ys1-sy*16,zs0-za:zs1-za]

x,y,z=np.ogrid[24:419,0:91,74:469]
r=(x+.5-221)**2+(z+.5-271)**2

def mask(fn):
 lut=np.zeros(w.max()+1,bool)
 for v in np.unique(w):lut[v]=fn(reg.get(int(v)>>4,'?'),int(v)&15)
 return lut[w]
air=mask(lambda n,m:n=='minecraft:air')
basalt=mask(lambda n,m:n=='quark:basalt' and m==1)
fluid=mask(lambda n,m:any(t in n for t in ('water','lava','oil','fluid','liquid','sewage')))
sensitive=mask(lambda n,m:any(t in n for t in ('redstone','wire','cable','piston','repeater','lever','button','torch','duct','pipe')))
allowed=np.load(root/'continuous.npz')
swap=np.zeros_like(air)
swap[tuple((allowed['swap']-[24,0,74]).T)]=True
safe=swap&air&np.roll(air,-1,axis=1)&~nd.maximum_filter(fluid,size=13)&~nd.maximum_filter(tiles|sensitive,size=3)
safe &= (r<120**2)&(z>195)&~((x>=175)&(x<=252)&(z>=287)&(z<=356)&(y>=40))
print('total',swap.sum(),'basalt',(swap&basalt).sum(),'remaining',(swap&~basalt).sum(),'dry',safe.sum())
for h in [17,26,35,44,53]:
 print(h,(swap&basalt)[:,h,:].sum(),safe[:,h,:].sum())

clear=np.zeros_like(air);clear[tuple((allowed["clear"]-[24,0,74]).T)]=True
rock=mask(lambda n,m:n=="minecraft:stone" and m in (0,1,3,5))
avoid=mask(lambda n,m:n in ("minecraft:gravel","minecraft:sand","minecraft:concrete_powder"))
dry=clear&rock&~nd.maximum_filter(fluid,size=13)&~nd.maximum_filter(tiles|sensitive|avoid,size=3)
dry &= (r<125**2)&(z>195)&(y<62)&~((x>=175)&(x<=252)&(z>=287)&(z<=356)&(y>=40))
cuts=dry&np.roll(air,1,axis=1)
print("stone",dry.sum(),"exposed below",cuts.sum(),[(h,int(cuts[:,h,:].sum())) for h in range(18,62) if cuts[:,h,:].sum()>25])
np.savez_compressed(root/"fleet/lanes.npz",air=air,fill=safe,rock=dry,meta=w&15)
for h in range(70,76):print(h,[(i,"".join("." if v else "#" for v in air[i-24,h,308-74:329-74])) for i in range(231,236)])
