import json, pickle, sys, math
import numpy as np
from lib2 import *
from pal import PAL
from PIL import Image
which=sys.argv[1]
keys=[k for k in PAL if k!='air']; ix={k:i+1 for i,k in enumerate(keys)}; ix['flower']=ix['fl_purple']
pal=[[[0,0,0],0]]+[[list(PAL[k][2]),PAL[k][3]] for k in keys]; pid={}
import base as B
items=[]
if which=='own':
    for n,a in pickle.load(open('own.pkl','rb')).items():
        c=[(x,h,z,ix[k]) for (x,h,z),(k,f) in a.c.items() if k!='air']; items.append((n,np.array(c)))
else:
    L=list(range(1,33))+['arc-foundry','trident-works','split-refinery','seed-vault']; L=L[:18] if which=='a' else L[18:]
    for n in L:
        b=B.Lib(n); m=[0]
        for k in b.pal[1:] if b.pal[0] is None else b.pal:
            if k is None: m.append(0); continue
            if k not in pid:
                _,nm,mt=k.split('|'); kd=1 if 'glass' in nm else 2 if 'lantern' in nm or 'glowstone' in nm else 0
                pid[k]=len(pal); pal.append([[int(v) for v in B.col(nm,int(mt))],kd])
            m.append(pid[k])
        if b.pal[0] is not None: m=m[1:]
        v=np.array(m)[b.a]; h,z,x=np.nonzero(v); items.append((b.slug.replace('ow-',''),np.stack([x,h,z,v[h,z,x]],1)))
gr=[];sh=[]
for i,(n,c) in enumerate(items):
    c=c.copy(); lo=c[:,:3].min(0); hi=c[:,:3].max(0); c[:,0]-=(lo[0]+hi[0])//2; c[:,2]-=(lo[2]+hi[2])//2; c[:,1]-=lo[1]
    w,h,d=(hi-lo+1).tolist(); gr.append(pack([tuple(int(q) for q in r) for r in c],pal)); 
    R=(w+d)*.5; o=max((w+d)*.707*.5/1.5*1.08, ((w+d)*.707*.5*.62+h*.80)*.55)*1.12
    sh.append(dict(size=[960,640],pos=[-200,170,240],at=[0,h*.42,0],ortho=o,lr=max(w,d,h)*.85,show=[i],out=f'/tmp/th_{n}.png'))
json.dump(dict(pal=pal,groups=gr,bg=0xdfe3e4,shots=sh),open(f'/tmp/th{which}.json','w'))
r=subprocess.run(['node','shot.mjs',f'/tmp/th{which}.json'],capture_output=True,text=True); print([l for l in (r.stdout+r.stderr).split('\n') if l and 'GL Driver' not in l][-3:])
import os; os.makedirs('pics',exist_ok=True)
for n,_ in items: Image.open(f'/tmp/th_{n}.png').convert('RGB').resize((480,320),1).save(f'pics/t-{n}.webp',quality=82)
