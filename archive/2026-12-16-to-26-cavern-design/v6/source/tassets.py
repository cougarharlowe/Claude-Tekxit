import random, sys, json
import assets as A
from pal import PAL
from vox import pack
from lib2 import run
r=random.Random(1)
L=[A.sawtooth(12,12,14),A.diamond(13,13,10),A.lattice(12,12,30,9),A.glassblock(12,12,24,9),A.greenslope(12,18,9),A.mill(13,13),A.zollverein(13,13,24),A.gasometer(12,20),A.habitat(13,13,22,r),A.climatron(12),A.wavehall(13,12,12),A.coolingtower(12,28,r),A.silos(13,13,20),A.teahouse(),A.moongate(),A.amphitheatre(9),A.lotus(),A.nautilus(),A.flowerdome(),A.seedpod(),A.fuller()]
keys=[k for k in PAL if k!='air']; idx={k:i+1 for i,k in enumerate(keys)}; idx['flower']=idx['fl_purple']
pal=[[[0,0,0],0]]+[[list(PAL[k][2]),PAL[k][3]] for k in keys]
def show(L,out,cols=6,step=42,size=(2000,1400),cut=False,**k):
    gr=[]
    for i,a in enumerate(L):
        ox,oz=(i%cols)*step,(i//cols)*step
        c=[(x+ox,h,z+oz,idx[key]) for (x,h,z),(key,f) in a.c.items() if key!='air' and not(cut and z>0)]
        if a.c and min(h for _,h,_ in a.c)>0:
            pass
        gr.append(pack(c,pal))
    rows=(len(L)+cols-1)//cols
    cx,cz=(cols-1)*step/2,(rows-1)*step/2
    o=k.get('ortho',rows*step*.42+18)
    run(dict(pal=pal,groups=gr,shots=[dict(size=size,pos=[cx-140,220,cz+240],at=[cx,2,cz],ortho=o,lr=max(cols,rows)*step*.75,out=out)]))
if __name__=='__main__':
    show(L,'/home/user/cavern/ref/mine.png')
