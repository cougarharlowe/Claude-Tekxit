import json,collections,re
p=json.load(open('pre.json'));B=p['B'];E=p['E'];r=json.load(open('/tmp/copies412.json'));lanes=set(r['lanes'])
TW=[('Star parts, Draconic and Botania',['STAR','DE','DML','MM','BOT']),('AE2 cables, computers and redstone',['AE2','CC','PR','MISC']),('IC2',['IC2a']),('Ender IO and Thermal',['EIO','TE']),('Railcraft, pipes and Extra Utilities',['RC','PIPE','XU']),('Colours and OpenBlocks',['COL','OB']),('Building blocks and IC2 reactor',['BLOCK','IC2b']),('Galacticraft and Industrial Foregoing',['GC','IF','EC2']),('Vanilla, storage and colony',['MC','HOME','TC'])]
def react(v):
    return re.search(r'cell|itemheat|itemreactor|reactor|itemcondens|itemreflect|heatvent|itemmisc:50|singlep|quad|double|mox|plutonium|containment|uranium',v['id']) is not None
ic=[k for k,v in B.items() if v['g']=='IC2']; rb=[k for k in ic if react(B[k])]
print('ic2 reactor',len(rb)); 
for k in ic: B[k]['g']='IC2a'
for k in rb[:70]: B[k]['g']='IC2b'
for k in rb[70:]: B[k]['g']='IC2a'
ent=[] # (key,u,copies,hometower)
g2t={g:i for i,(n,gs) in enumerate(TW) for g in gs}
items={}
for k,v in B.items(): items[k]=dict(n=v['n'],u=v['u'],c=2 if v['u']=='M' else 1,h=g2t[v['g']],code=k)
for n,e in E.items(): items['E:'+n]=dict(n=n,u=e['u'],c=e['c'],h=0 if e['home'] else None,code=e['code'])
cap=[288]*9; at=[[] for _ in range(9)]
def put(t,k): at[t].append(k); cap[t]-=1
for k,x in items.items():
    if x['h'] is not None: put(x['h'],k); x['c']-=1
print('first',[len(a) for a in at])
busy=[0]*9
for t in range(9): busy[t]=sum(items[k]['u'] in 'XH' for k in at[t])
rest=[k for k,x in items.items() if x['c']>0]
rest.sort(key=lambda k:('XHML'.index(items[k]['u']),-items[k]['c']))
for k in rest:
    x=items[k]
    for _ in range(x['c']):
        ts=[t for t in range(9) if cap[t]>0 and k not in at[t]]
        t=min(ts,key=lambda t:(busy[t],-cap[t]) if x['u'] in 'XH' else (-cap[t],t)); put(t,k); busy[t]+=x['u'] in 'XH'
print('full',[len(a) for a in at],busy)
lay={};codes={}
for t in range(9):
    T=t+3; ifs=[f'{T}-{f}-{d}' for f in range(7,-1,-1) for d in 'NESW']; box={i:[] for i in ifs}
    byu=lambda u:[k for k in at[t] if items[k]['u'] in u]
    ln=[i for i in ifs if i in lanes]; assert len(ln)==16
    # busy patterns spread over the lanes, high and low floors mixed
    o=[ln[j] for j in (0,9,4,13,2,11,6,15,1,8,5,12,3,10,7,14)]
    for j,k in enumerate(byu('XH')): box[o[j]].append(k)
    nb=[i for i in ifs if not box[i]]; bb=[i for i in ifs if box[i]]
    def fill(L,seq):
        for k in L:
            m=min(seq,key=lambda i:(len(box[i]),seq.index(i))); box[m].append(k)
    M=byu('M'); mc=collections.Counter()
    for k in M:
        m=min(ifs,key=lambda i:(mc[i]+(1.5 if i in bb else 0),ifs.index(i))); box[m].append(k); mc[m]+=1
    fill(byu('L'),ifs)
    for i in ifs: assert len(box[i])==9 and len(set(box[i]))==9,(i,len(box[i]))
    for i in ifs: lay[i]=[items[k]['n'] for k in box[i]]; codes[i]=[items[k]['code'] for k in box[i]]
assert all(len({n for i in lay if i.startswith(f'{t}-') for n in lay[i]})==288 for t in range(3,12))
json.dump(lay,open('lay412.json','w'),ensure_ascii=False,indent=0); json.dump(dict(codes=codes,tw=[n for n,_ in TW]),open('codes.json','w'),ensure_ascii=False)
json.dump(p,open('pre2.json','w'),ensure_ascii=False)
XZ=[(232,323),(228,323),(236,323),(232,319),(228,319),(236,319),(232,315),(228,315),(236,315)]
D={'N':(0,-1),'E':(1,0),'S':(0,1),'W':(-1,0)}
txt=[]
def rng(c): return ','.join(c)
for t in range(9):
    txt.append(f'T{t+4} trunk {XZ[t][0]},{XZ[t][1]}')
    for f in range(8):
        for d in 'NESW': txt.append(f"{42+2*f}{d} "+' '.join(codes[f'{t+3}-{f}-{d}']))
s='\n'.join(txt); open('slots.txt','w').write(s); print(len(s)); print(s[:900])
print(sum(c.startswith('=') for a in codes.values() for c in a))
