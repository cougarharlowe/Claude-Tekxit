import numpy as np,pickle,json,glob,collections as C
z=np.load('/tmp/rv/w.npz');ID,ME=z['ID'],z['ME'];ids,TE=pickle.load(open('/tmp/rv/w.pkl','rb'))
nm=lambda x,y,q:ids.get(int(ID[y,q,x]),'?')+':'+str(ME[y,q,x])
own=C.defaultdict(list);kinds=C.Counter()
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    d=json.load(open(f))
    for q in d['cells']: own[tuple(q[:3])].append((d['name'][7:],d['palette'][q[3]]['key']))
c=[v for v in own.values() if len(v)>1];print('shared',len(c),'conflict',sum(len({k for _,k in v})>1 for v in c))
print('conf by plan',C.Counter(tuple(n for n,_ in v) for v in c if len({k for _,k in v})>1))
print('spiral steps cut',C.Counter('/'.join(k for _,k in v) for v in c if {n for n,_ in v}=={'bio-circles','bio-spiral'}))
obs=C.Counter()
for (x,y,q),v in own.items():
    n=ids.get(int(ID[y,q,x]),'?')
    if 'torch' in n:obs['torch']+=1
    if 'mushroom' in n:obs['mushroom']+=1
print(obs)
for r in((245,40,310,265,48,330),(245,40,290,259,45,304)):
    a=ID[r[1]:r[4]+1,r[2]:r[5]+1,r[0]:r[3]+1];print(r,'air',int((a==0).sum()),'of',a.size,C.Counter(ids.get(int(i)) for i in a.ravel()).most_common(6))
P=lambda n:json.load(open('/tmp/rv/cavern-design/plans/cavern-%s.json'%n))
w=C.Counter()
for q in P('f5-5-buildings')['cells']:
    x,y,s=q[:3]
    if nm(x,y,s)=='minecraft:water:0':w[(x//10*10,s//10*10,y//10*10)]+=1
print(w.most_common(12))
fl=C.Counter()
d=json.load(open('/mnt/project-files/computercraft/plan-page/draft.json'))
print(type(d),len(d))
L=d if isinstance(d,list) else list(d.items())
for e in L[:60]: print(str(e)[:260])
sj=json.load(open('/tmp/rv/cavern-design/summary.json'));print(sj.keys());print(json.dumps(sj.get('buildings',''))[:2500])
