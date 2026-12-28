import numpy as np,pickle,json,collections as C
z=np.load('/tmp/rv/w.npz');ID,ME=z['ID'],z['ME'];ids,TE=pickle.load(open('/tmp/rv/w.pkl','rb'))
P=lambda n:json.load(open('/tmp/rv/cavern-design/plans/cavern-%s.json'%n))
nm=lambda x,y,q:ids.get(int(ID[y,q,x]),'?')+':'+str(ME[y,q,x])
for n in('bio-3-treedome','bio-skywalks','bio-6-greenhouse','bio-2-spheres','bio-1-eden'):
    d=P(n)
    print('##',n)
    for c in d['cells']:
        x,y,q=c[:3]
        if (x,y,q) in TE: print('  TE',(x,y,q),TE[(x,y,q)],'->',d['palette'][c[3]]['key'])
# TEs inside tree dome bounding circle
t=C.Counter(v for (x,y,q),v in TE.items() if (x-271)**2+(q-272)**2<=11**2 and 62<=y<=86);print('TE inside tree dome',t)
i=lambda n:[k for k,v in ids.items() if v==n][0]
pb=(ID==i('quark:basalt'))&(ME==1)
print('polished basalt total by y',{int(y):int(pb[y].sum()) for y in range(128) if pb[y].sum()>20})
# plan non-pad cells on his polished basalt; pads already done
tot=C.Counter()
import glob
for f in glob.glob('/tmp/rv/cavern-design/plans/*.json'):
    d=json.load(open(f))
    for c in d['cells']:
        x,y,q=c[:3]
        if pb[y,q,x]: tot[(d['name'][7:],d['palette'][c[3]]['key'])]+=1
g=C.Counter()
for (n,k),v in tot.items(): g[k]+=v
print('plan block over his polished basalt',g)
# y44/y53 south of 274
ZZ,XX=np.mgrid[0:512,0:512]
for y,r in((53,37),(44,68),(35,99),(26,130),(17,161)):
    m=(XX-221)**2+(ZZ-271)**2<=r*r
    for lab,mm in(('north',m&(ZZ<=273)),('south',m&(ZZ>273))):
        a=ID[y][mm]==0;ab=ID[y+1][mm]==0
        print(y,lab,int(mm.sum()),'air at plate',int(a.sum()),'polished',int(pb[y][mm].sum()),'solid with air above',int((~a&ab).sum()))
# polished basalt at 50+ location
for y in range(44,64):
    if pb[y].sum()>20:
        a,b=np.where(pb[y]);print(y,pb[y].sum(),b.min(),b.max(),a.min(),a.max())
fl={k for k,v in ids.items() if any(s in v.split(':')[1] for s in('water','lava','fluid'))}
for n in('f5-5-buildings','f4-5-buildings'):
    c=C.Counter();b=[]
    for q in P(n)['cells']:
        x,y,w=q[:3]
        if int(ID[y,w,x]) in fl:c[nm(x,y,w)]+=1;b.append((x,y,w))
    b=np.array(b);print(n,c,b.min(0),b.max(0))
print('mush blocks',int(((ID==99)|(ID==100)).sum()))
