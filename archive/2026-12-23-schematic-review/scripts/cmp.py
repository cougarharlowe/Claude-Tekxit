import numpy as np,pickle,json,glob,collections as C
z=np.load('/tmp/rv/w.npz');ID,ME=z['ID'],z['ME'];ids,TE=pickle.load(open('/tmp/rv/w.pkl','rb'))
nm=lambda x,y,zz:(ids.get(int(ID[y,zz,x]),str(ID[y,zz,x]))+':'+str(ME[y,zz,x]))
print('anchors',nm(224,62,300),nm(223,62,300),nm(224,35,200),nm(230,44,250))
print('basalt-like',C.Counter({(ids.get(int(a)),int(m)):int(n) for (a,m),n in zip(*np.unique(np.stack([ID[17:63].ravel(),ME[17:63].ravel()]),axis=1,return_counts=True)[:0] or ([],[]))}) )
mk={k for k,v in ids.items() if 'marble' in v or 'basalt' in v or v in('quark:world_stone_bricks','chisel:glass')}
cn=C.Counter()
for i in mk:
    M=ID==i
    if M.any():
        for m,n in zip(*np.unique(ME[M],return_counts=True)): cn[(ids[i],int(m))]=int(n)
print(cn.most_common(25))
print('chisel marble ids',[v for v in ids.values() if v.startswith('chisel:marble')],[v for v in ids.values() if 'marble' in v and 'stair' in v][:20])
NAT=('minecraft:stone','minecraft:dirt','minecraft:grass','minecraft:gravel','minecraft:sand','minecraft:bedrock','minecraft:sandstone')
def cat(n,te):
    b=n.rsplit(':',1)[0]
    if b=='minecraft:air':return 'air'
    if te:return 'MACHINE/tile'
    if 'mushroom' in b or 'mycel' in b:return 'mushroom'
    if 'torch' in b:return 'torch'
    if 'water' in b or 'lava' in b or 'oil' in b:return 'fluid'
    if b in NAT or 'ore' in b.split(':')[1] or n in('minecraft:cobblestone:0','minecraft:obsidian:0'):return 'natural'
    return 'other'
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    d=json.load(open(f));c=C.Counter();o=C.Counter();ok=0
    for q in d['cells']:
        x,y,zz=q[:3];n=nm(x,y,zz);t=(x,y,zz) in TE;k=cat(n,t);c[k]+=1
        if k in('other','MACHINE/tile'):o[n+(' [%s]'%TE[(x,y,zz)] if t else '')]+=1
    print(d['name'][7:],len(d['cells']),dict(c),o.most_common(7))
