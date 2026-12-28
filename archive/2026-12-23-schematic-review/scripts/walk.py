import json,glob,os,collections as C
W={};src={}
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    d=json.load(open(f));n=d['name'][7:]
    for c in d['cells']:
        k=d['palette'][c[3]]['key'];p=tuple(c[:3])
        if p in W and k=='air': continue   # solid wins? track both ways below
        W[p]=k;src[p]=n
solid={p for p,k in W.items() if k not in('air','water')}
print('solid',len(solid))
# doorway-air wins variant
airs=set()
for f in glob.glob('/tmp/rv/cavern-design/plans/cavern-bio*.json'):
    d=json.load(open(f))
    for c in d['cells']:
        if d['palette'][c[3]]['key']=='air': airs.add(tuple(c[:3]))
def comps(S):
    S=set(S);out=[]
    while S:
        s=S.pop();q=[s];co=[s]
        while q:
            x,y,z=q.pop()
            for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                t=(x+d[0],y+d[1],z+d[2])
                if t in S:S.discard(t);q.append(t);co.append(t)
        out.append(co)
    return sorted(out,key=len,reverse=True)
for co in comps(solid)[:60]:
    if len(co)<1:break
    print(len(co),C.Counter(src[p] for p in co).most_common(4),min(co),max(co))
def walk(S,start_y):
    st=lambda p:(p[0],p[1]-1,p[2]) in S and p not in S and (p[0],p[1]+1,p[2]) not in S
    start=[(x,y+1,z) for x,y,z in S if y==start_y and st((x,y+1,z))][:1]
    # choose from spine path x224
    start=[(224,start_y+1,z) for z in range(300,320) if st((224,start_y+1,z))][:1] or start
    seen=set(start);q=C.deque(start)
    while q:
        x,y,z=q.popleft()
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            for dy in(0,1,-1,-2,-3):
                t=(x+dx,y+dy,z+dz)
                if t in seen or not st(t):continue
                if dy==1 and (x,y+2,z) in S:continue
                if dy<0 and any((x+dx,yy,z+dz) in S for yy in range(y+dy,y+2)):continue
                seen.add(t);q.append(t);break
    return seen,st
for lab,S in(('solid wins',solid),('air wins',solid-airs)):
    seen,st=walk(S,17)
    print(lab,'reach by floor',{y:(sum(1 for p in seen if p[1]==y+1),sum(1 for p in S if p[1]==y and st((p[0],y+1,p[2])))) for y in(17,26,35,44,53,62)})
    un=C.Counter()
    for p in S:
        q=(p[0],p[1]+1,p[2])
        if st(q) and q not in seen: un[src[p]]+=1
    print(' unreachable standing cells by plan',un.most_common(20))
def inbox(b):return C.Counter((src[p],W[p]) for p in W if all(b[0][i]<=p[i]<=b[1][i] for i in range(3)))
print('rubber farm',inbox(((255,59,260),(282,78,291))))
print('his basalt box',inbox(((163,44,241),(286,53,330))))
print('floor cells: y44 south z>273',sum(1 for p in W if p[1]==44 and p[2]>273),'y53',sum(1 for p in W if p[1]==53 and p[2]>273))
print('shaft',C.Counter(src[p] for p in W if (p[0]-225)**2+(p[2]-259)**2<169))
print('pond col',C.Counter(src[p] for p in W if 229<=p[0]<=266 and 279<=p[2]<=314 and p[1]>=47))
bricks=C.Counter(p[1] for p in W if W[p]=='basalt');print(bricks)
print('=====')
for lab,S in(('solid',solid),('air',solid-airs)):
    seen,st=walk(S,17)
    for n in ('bio-spiral','bio-circles','bio-5-fuller','bio-4-rainvortex','bio-1-eden','bio-skywalks','bio-2-spheres','floating','f3-5-buildings','f4-5-buildings','f5-5-buildings'):
        r=C.Counter(p[1] for p in seen if src.get((p[0],p[1]-1,p[2]))==n)
        a=C.Counter(p[1]+1 for p in S if src[p]==n and st((p[0],p[1]+1,p[2])))
        print(lab,n,{y:(r[y],a[y]) for y in sorted(a)})
