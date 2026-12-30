"""Straight-down maps of each floor, 3 pixels a block."""
import pickle, numpy as np
from PIL import Image
from base import *
Q=pickle.load(open('design.pkl','rb')); Z=np.load('design.npz'); V,P=Z['V'],Z['P']; pal,info,meta,plans=Q['pal'],Q['info'],Q['meta'],Q['plans']
col_=np.array([[0,0,0]]+[list(info[k][2]) if k in info and info[k][2] is not None else [150,150,150] for k in pal[1:]],float); kd=np.array([-1]+[info[k][3] if k in info else 0 for k in pal[1:]])
al=np.where(kd==-1,0,np.where((kd==1)|(kd==3),.55,np.where(kd==4,.9,1.0))); al[0]=0
fl_of=np.array([0]+[meta[n]['floor'] for n in plans[1:]])
fl_of[[plans.index(n) for n in ('arboretum-5-glass-floor','arboretum-6-walls','arboretum-7-bottom-room')]]=2
arb=np.array([False]+[n.startswith('arboretum') and n[10] not in '567' or n.startswith('kept') for n in plans[1:]])
for f in FL:
    m=(fl_of[P]==f)&~arb[P]; y=FL[f][0]; m&=~(np.isin(P,[plans.index('arboretum-6-walls'),plans.index('arboretum-7-bottom-room')])&(YY>52)); img=np.full((N,N,3),16.); hh=np.zeros((N,N))
    for i in range(max(0,y-1-Y0),NY):
        g=(kd[V[i]]==1)|(kd[V[i]]==3); a=np.where(m[i],np.where(g&(img.max(2)<=16),.96,al[V[i]]),0)[...,None]; c=col_[V[i]]; img=img*(1-a)+c*a; hh=np.where(a[...,0]>.8,i,hh)
    d=hh-np.roll(np.roll(hh,1,0),1,1); sh=np.clip(1+.07*np.clip(d,-4,3),.66,1.18); on=m.any(0); img=np.where(on[...,None],np.clip(img*sh[...,None],0,255),16)
    Image.fromarray(img.astype(np.uint8)).resize((N*3,N*3),0).save(f'/home/user/cavern/ref/mb{f}.png')
