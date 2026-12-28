import sys
from stills import *
T=json.load(open('tours.json')); Y={1:53,2:44,3:35,4:26,5:17,6:35}; R='/home/user/cavern/ref/e'
f=int(sys.argv[1]); p=T[str(f)]; n=int(sys.argv[2]); sh=[]
for q in range(n):
    k=int((q+.5)*len(p)/n); a,b=p[k],p[(k+7)%len(p)]
    sh.append(dict(size=[1080,680],show=fl(f),pos=[a[0],Y[f]+3.0,a[1]],at=[b[0],Y[f]+2.6,b[1]],fov=72,lc=[a[0],Y[f],a[1]],lr=70,out=R+f'{f}-{q:02d}-{k}.png'))
job(sh,out=f'/tmp/e{f}.json',bg=0x1b262c)
