"""Turtle build lists for the crop tower + arboretum: skeleton, tree, other design blocks. No glass, no machines (Cougar, Dec 30 06:22 UTC)."""
import csv,glob,os,sys
from collections import Counter,defaultdict
exec(open('nr.py').read().split("if __name__")[0])
sys.path.insert(0,'/home/user/cavern/v7b'); import lib
rd=lambda f:{tuple(int(r[k]) for k in 'xyz'):r for r in csv.DictReader(open('show/norock/'+f))}
KEEP,DIG,HAND=rd('crop-tower-keep.csv'),rd('crop-tower-clear-2.csv'),rd('crop-tower-by-hand.csv')
OUT='show/build'; os.makedirs(OUT,exist_ok=True)
GLASS=lambda n,m:n in('minecraft:stained_glass','chisel:glass')
MACH=('ic2:','thermalexpansion','thermaldynamics','appliedenergistics2','ironchest')
LEAF=lambda n:'leaves' in n
SMALL=('tallgrass','flower','lantern','carpet','firefly','shadedgarden','waterlily','bluebells')
rows,open_=[],[]
for f in sorted(glob.glob('/tmp/pl/out/layers/*.pbs')):
    n=os.path.basename(f)[5:-4]
    if not n.startswith(('outer','crop-tower','grassoline','arboretum')) or n.endswith('0-dig'): continue
    a=pbs.load(f); B=np.array(a['Blocks']).reshape(a['SizeY'],a['SizeZ'],a['SizeX']); pal_=[(p['Name'],p['Meta']) for p in a['Palette']]; _,_,org=lib.ow(f)
    for i,j,l in np.argwhere(B>0):
        c=(int(l)+org[0],int(i)+org[1],int(j)+org[2]); b,m=pal_[B[i,j,l]]
        if b in('minecraft:air','minecraft:structure_void'): continue
        paint={'enderio:block_painted_stone':'steel tank wall' if n=='outer-1-steel-frame' else 'polished basalt','enderio:block_painted_glowstone_solid':'sea lantern'}.get(b,'')
        if GLASS(b,m): open_.append((*c,b,m,'glass')); continue
        if b.startswith('ic2:blockcrop'): open_.append((*c,b,m,'crop')); continue
        if b.startswith(MACH): open_.append((*c,b,m,'machine or line')); continue
        if b=='minecraft:water' or 'waterlily' in b: open_.append((*c,b,m,'water')); continue
        small=any(s in b for s in SMALL)
        if small: ph=4
        elif n=='crop-tower-4-tree': ph=2
        elif b in('minecraft:dirt','minecraft:grass','minecraft:farmland','minecraft:soul_sand','minecraft:iron_block','minecraft:gold_block','thermalfoundation:storage','botania:altgrass','minecraft:mossy_cobblestone') or LEAF(b) or 'log' in b: ph=3
        else: ph=1
        if b=='minecraft:log' and m in(12,13): b,m='quark:bark',m-12          # all-round bark can't be placed as a log
        if b=='minecraft:farmland': b,m='minecraft:dirt',0; paint='hoe later'
        if b in('minecraft:iron_block','minecraft:gold_block','thermalfoundation:storage'): ph=5
        rows.append((ph,*c,b,int(m),paint,n))
cur=lambda c:lut.get((int(WID[c[1]-WO[1],c[2]-WO[2],c[0]-WO[0]]),int(WM[c[1]-WO[1],c[2]-WO[2],c[0]-WO[0]])))
SOFT=('minecraft:air','minecraft:torch','minecraft:brown_mushroom','minecraft:red_mushroom','minecraft:tallgrass')
tree=[]; swap=[]; way,kept,done,st=[],[],[],Counter(); good=[]
for r in rows:
    c=r[1:4]; w=cur(c)
    if c in KEEP and not KEEP[c]['why'].startswith('farm soil'): kept.append((*r,KEEP[c]['why'])); st['in the wall or pool rock: skipped']+=1; continue
    if c in KEEP: kept.append((*r,KEEP[c]['why'])); st['farm soil: skipped']+=1; continue
    if w[0]=='minecraft:air': s='free'
    elif c in DIG: s='rock on the dig list'
    elif w==(r[4],r[5]) : s='already there'; done.append(r)
    elif w[0] in SOFT: s='small plant or torch'
    elif w in(('quark:basalt',1),('enderio:block_painted_stone',0)) and (r[4]=='quark:basalt' or r[6]=='polished basalt'): s='already there'; done.append(r)
    elif 'leaves' in w[0] or 'log' in w[0]: s='farm tree: left alone'; tree.append((*r,*w)); st[s]+=1; continue
    elif c[1]==44 and w[0] in('quark:basalt','enderio:block_painted_stone','chisel:marble','chisel:marble1','enderio:block_painted_glowstone_solid'): s='floor 2 deck block to swap'; swap.append((*r,*w)); st[s]+=1; continue
    else: s='SOMETHING ELSE'; way.append((*r,*w)); st[s]+=1; continue
    st[s]+=1
    if s!='already there': good.append(r)
print(st); print('way',Counter((w[9-1],w[9],w[4],w[7]) for w in way).most_common(40)); print('kept',Counter((k[-1],k[4]) for k in kept))
print('open',Counter(o[-1] for o in open_)); oc=Counter(cur(o[:3])[0] for o in open_); print('open cells now',oc.most_common(12))
N={1:'build-1-skeleton',2:'build-2-tree',3:'build-3-other-design',4:'build-4-small-things-last',5:'build-5-metal-under-crops'}
for ph,n in N.items():
    R=sorted([r for r in good if r[0]==ph],key=lambda r:(r[2],r[3],r[1]))
    with open(f'{OUT}/{n}.csv','w',newline='') as g:
        w=csv.writer(g); w.writerow(['y','x','z','block','meta','paint_or_note','plan','now']); [w.writerow([r[2],r[1],r[3],r[4],r[5],r[6],r[7],cur(r[1:4])[0]]) for r in R]
    print(n,len(R),Counter((r[4],r[5],r[6]) for r in R).most_common(45)); print('   levels',sorted(Counter(r[2] for r in R).items()))
def dump(f,h,R):
    with open(f'{OUT}/{f}','w',newline='') as g: w=csv.writer(g); w.writerow(h); w.writerows(R)
dump('leave-open.csv',['x','y','z','block','meta','what'],sorted(open_,key=lambda o:(o[1],o[2],o[0])))
dump('in-the-way.csv',['phase','x','y','z','block','meta','paint','plan','stands_there','stands_meta'],way)
dump('swap-floor-2-deck.csv',['phase','x','y','z','block','meta','paint','plan','stands_there','stands_meta'],swap)
dump('farm-trees-left-alone.csv',['phase','x','y','z','block','meta','paint','plan','stands_there','stands_meta'],tree); print('tree',Counter((t[7],t[8]) for t in tree)); print('steel by trees',[t[1:4] for t in tree if t[7].startswith('outer-1')])
dump('skipped-wall-pool-farm.csv',['phase','x','y','z','block','meta','paint','plan','why'],kept)
M=defaultdict(Counter)
for r in good: M[(r[4],r[5],r[6])][r[0]]+=1
dump('materials.csv',['block','meta','paint','skeleton','tree','other','small','metal','total'],[[*k,*[c[p] for p in(1,2,3,4,5)],sum(c.values())] for k,c in sorted(M.items(),key=lambda q:-sum(q[1].values()))])
print(sorted((( k[0],k[1],k[2]),sum(c.values())) for k,c in M.items()))
print('way',way[:12])
