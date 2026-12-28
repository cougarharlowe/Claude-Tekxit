import json,glob,os,collections as C
P={}
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    P[os.path.basename(f)[5+2:-5]]=json.load(open(f))
own=C.defaultdict(list); tot=C.Counter()
hexp=C.defaultdict(C.Counter)
for n,d in P.items():
    pal=d['palette']; seen=set(); bad=dup=oob=0; reac=shaft=0; cnt=C.Counter(); noface=0
    lo,hi=d['box']['min'],d['box']['max']
    for c in d['cells']:
        x,y,z,i=c[:4]
        if not(0<=i<len(pal)): bad+=1;continue
        k=pal[i]['key'];cnt[k]+=1
        if (x,y,z) in seen: dup+=1
        seen.add((x,y,z)); own[(x,y,z)].append((n,k))
        if any(not(lo[j]<=c[j]<=hi[j]) for j in range(3)): oob+=1
        if 223<=x<=257 and 52<=y<=83 and 269<=z<=305: reac+=1
        if 'stair' in k and len(c)<5: noface+=1
    tot+=cnt
    print(f"{n:22} {len(d['cells']):6} status={d['status']} bad{bad} dup{dup} oob{oob} reactor{reac} noface{noface} countsok={dict(cnt)==d['counts']}",lo,hi)
print(tot, sum(tot.values()), 'unique',len(own))
ov=C.Counter();ex={}
for p,l in own.items():
    if len(l)>1:
        same=len({k for _,k in l})==1
        key=(tuple(n for n,_ in l),'same' if same else 'CONFLICT '+'/'.join(k for _,k in l)); ov[key]+=1; ex.setdefault(key,p)
for k,v in ov.most_common(): print(v,k,ex[k])
palall=C.Counter((q['key'],q['block'],q['meta']) for d in P.values() for q in d['palette']);print(palall)
