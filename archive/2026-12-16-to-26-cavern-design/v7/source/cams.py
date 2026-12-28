"""Close-up stills of garden rooms: pick the camera that sees most of the room, then render."""
import json, math, pickle, sys
import numpy as np
from base import *
Q=pickle.load(open('design.pkl','rb')); Z=np.load('design.npz'); V=Z['V']; pal=Q['pal']; info=Q['info']
kd=np.array([9]+[info[k][3] if k in info else 0 for k in pal[1:]]); solid=np.isin(kd[V],(0,2,7,8)) & (V>0)
P=Z['P']; fl_of=np.array([0]+[Q['meta'][n]['floor'] for n in Q['plans'][1:]])
def vis(a,b):
    a,b=np.array(a,float),np.array(b,float); n=int(np.linalg.norm(b-a)/.4); 
    for t in np.linspace(0,1,n)[2:-3]:
        p=a+(b-a)*t; i,j,l=int(p[1]-Y0),int(p[2]-Z0),int(p[0]-X0)
        if 0<=i<NY and 0<=j<N and 0<=l<N and S_[i,j,l]: return False
    return True
def cam(f,x,z,r,top=2.5,elevs=(.35,.55,.8,1.1),dist=2.3,md=9):
    global S_; S_=solid&(fl_of[P]==f); y=FL[f][0]; best=None; rg=np.random.default_rng(3)
    pts=[(x+a,y+h,z+b) for a,b,h in zip(rg.uniform(-r*.8,r*.8,26),rg.uniform(-r*.8,r*.8,26),np.tile([1.6,top],13))]
    for e in elevs:
        for q in range(20):
            t=q*math.pi/10; d=max(md,r*dist); c=(x+d*math.cos(e)*math.cos(t),y+1.5+d*math.sin(e),z+d*math.cos(e)*math.sin(t))
            i,j,l=int(c[1]-Y0),int(c[2]-Z0),int(c[0]-X0)
            if S_[max(0,i-1):i+2,j-1:j+2,l-1:l+2].any(): continue
            s=sum(vis(c,p) for p in pts)/26-e*.22
            if best is None or s>best[0]: best=(s,c)
    return [round(v,1) for v in best[1]],best[0]
if __name__=='__main__':
    from stills import job,fl
    f=int(sys.argv[1]); sh=[]; R='/home/user/cavern/ref/r'
    for w in sys.argv[2].split(','):
        if w[0]=='@':
            x,z,r_,n=w[1:].split('/'); c,s=cam(f,int(x),int(z),float(r_),5,(.2,.35,.5),2.2,14); print(w,c,round(s,2))
            sh.append(dict(size=[1080,680],show=fl(f),pos=c,at=[int(x),FL[f][0]+3.5,int(z)],fov=56,lc=[int(x),FL[f][0],int(z)],lr=70,out=R+f'{f}-{n}.png')); continue
        w,k=(w.split(':')+['0'])[:2]; rr=[r for r in Q['stats'][f]['rooms'] if r[0].startswith(w)]
        r=rr[int(k)]; H={'Supertree':9}.get(r[0],2.5); rad=r[3]
        c,s=cam(f,r[1],r[2],rad,H,dist=2.6,md=12) if r[0]!='Supertree' else cam(f,r[1],r[2],7,12,(.12,.3,.5),3.6,24)
        ty=FL[f][0]+(1.8 if r[0]!='Supertree' else 8); print(r,c,round(s,2))
        sh.append(dict(size=[1080,680],show=fl(f),pos=c,at=[r[1]+.5,ty,r[2]+.5],fov=52,lc=[r[1],FL[f][0],r[2]],lr=60,out=R+f'{f}-{w.split()[0]}{k}.png'))
    job(sh,out=f'/tmp/r{f}.json',bg=0x1b262c)
