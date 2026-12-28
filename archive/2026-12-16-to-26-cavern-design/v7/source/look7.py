import sys
from stills import *
import json, pickle
T=json.load(open('tours.json')); Y={1:53,2:44,3:35,4:26,5:17,6:35}; R='/home/user/cavern/ref/g'
Q=pickle.load(open('design.pkl','rb'))['stats']
f=int(sys.argv[1]); y=Y[f]
sh=[]
if len(sys.argv)>2 and sys.argv[2]=='rooms':
    want=sys.argv[3].split(',')
    for w in want:
        rr=[r for r in Q[f]['rooms'] if r[0].startswith(w)]
        k=0
        if ':' in w: w,k=w.split(':'); rr=[r for r in Q[f]['rooms'] if r[0].startswith(w)]; k=int(k)
        r=rr[k]; d=max(12,r[3]*2.9)
        sh.append(dict(size=[1000,700],show=fl(f),pos=[r[1]-d*.35,y+d*1.5,r[2]+d*.8],at=[r[1],y+2,r[2]],fov=42,lc=[r[1],y,r[2]],lr=60,out=f"{R}{f}-{w.replace(' ','')}.png"))
else:
    r={1:37,2:68,3:99,4:130,5:190}[f]
    sh=[dict(size=[1800,1300],show=fl(f),pos=[221-r*.5,y+r*2.0,271+r*1.7],at=[221,y,271+r*.08],fov=33,lc=[221,y,271],lr=r*1.25,out=R+f'{f}.png')]
job(sh,out=f'/tmp/lk{f}.json')
