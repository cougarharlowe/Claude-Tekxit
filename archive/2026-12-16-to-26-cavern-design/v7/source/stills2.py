import sys,json
from stills import *
T=json.load(open('tours.json')); R='/home/user/cavern/v7/pics/raw-'
Y={1:53,2:44,3:35,4:26,5:17,6:35}
def walk(f,i,out,look=14,dy=0,fov=62,size=(1500,900),up=2.7):
    p=T[str(f)]; a=p[i]; b=p[min(i+look,len(p)-1)]
    return dict(size=list(size),show=fl(f),pos=[a[0],Y[f]+up,a[1]],at=[b[0],Y[f]+up+dy,b[1]],fov=fov,lc=[a[0],Y[f],a[1]],lr=90,out=out)
allf=[i for (a,b),i in idx.items()]
J={'a':[dict(size=[1800,1100],show=allf,pos=[-190,300,650],at=[221,24,275],fov=30,lc=[221,30,271],lr=235,out=R+'whole.png')],
 'b':[walk(5,k,R+f'w5-{k}.png') for k in (60,200,330,470,600,760,900)],
 'c':[walk(4,k,R+f'w4-{k}.png') for k in (60,180,300,420)]+[walk(3,k,R+f'w3-{k}.png') for k in (100,300)]+[walk(3,k,R+f'w3-{k}.png') for k in (40,160,220,380)],
 'd':[walk(6,k,R+f'w6-{k}.png') for k in (60,180,250)]+[dict(size=[1500,1000],show=fl(6)+[idx[3,'plate'],idx[3,'buildings'],idx[3,'garden'],idx[3,'plots'],idx[3,'rim']],pos=[20,210,620],at=[215,30,280],fov=32,lc=[221,30,271],lr=215,out=R+'sky.png')]}
if __name__=='__main__': job(J[sys.argv[1]],out=f'/tmp/s2{sys.argv[1]}.json')
