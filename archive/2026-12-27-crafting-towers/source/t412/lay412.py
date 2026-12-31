import json,re,collections,random
W='/home/user/work/'
s=json.load(open('sel.json'));B=s['B'];star=s['star'];A0=json.load(open('final_mine.json'));A={**A0['F'],**A0['P']}
B={k:v for k,v in B.items() if k not in set('34 609 701 707 708 725 732 736 738 739 741 743 1040 1178 1239 1248 1249 1540 1576 1585 1586 1618 1629 1788 1820 1905 2081 566'.split())}
B['292'].update(rec='1 Self-resetting Lever (1 Minute) + 1 Redstone',k=1); B['1636'].update(rec='8 Linen Thread')
X=json.load(open('r2c.json'))
defp={p['n']:p for p in json.load(open('defp.json'))}
r=json.load(open('/tmp/copies412.json'));out=dict(r['out'])
L13={**json.load(open(W+'lay1.json')),**json.load(open(W+'lay2.json')),**json.load(open(W+'lay3.json'))}
src={}
for k,a in L13.items():
    for i,n in enumerate(a): src.setdefault(n,(k,i+1))
out.pop('Resonant Energy Cell')
Scode={'Signalum Dust':'S1','Enderium Dust':'S2','Aerotheum Dust':'S3','Petrotheum Dust':'S4','Neutron Nugget':'S6','Neutronium Ingot':'S7','Crystal Matrix Ingot':'S8'}
# entries: name -> dict(code,u,n copies,group)
E={}
for n,v in out.items():
    code=Scode.get(n) or star.get(n)
    if not code:
        k,i=src[n]; t,f,d=k.split('-'); x,z=[(232,327),(228,327),(236,327)][int(t)]; dx,dz={'N':(0,-1),'E':(1,0),'S':(0,1),'W':(-1,0)}[d]
        code=f"={x+dx},{42+2*int(f)},{z+dz}:{i}"
    E[n]=dict(code=code,u=v['u'],c=v['n'],home='STAR' if n in Scode or n in star else None)
used=sum(e['c'] for e in E.values()); print('fixed',used)
def grp(v):
    m=v['m'];n=v['n'];i=v['id']
    if m=='minecraft' and re.search(r'wool:|stained_|carpet|concrete|bed:|banner|dye:',i): return 'COL'
    if m=='thermalfoundation' and 'rockwool' in i: return 'COL'
    if m=='projectred-illumination': return 'COL'
    if 'vertical_stained' in i or 'vertical_planks' in i: return 'COL'
    if m in('quark','chisel','backpack') : return 'BLOCK'
    if m=='railcraft' and re.search(r'(andesite|diorite|granite|abyssal|badlands|bleachedbone|bloodstained|frostbound|infernal|jaded|nether|pearlized|quarried|sandy|red_nether):',i): return 'BLOCK'
    if m=='minecraft': return 'MC'
    return {'ic2':'IC2','ic2c_extras':'IC2','gravisuit':'IC2','advancedsolars':'IC2','energycontrol':'EC2','enderio':'EIO','appliedenergistics2':'AE2','ae2stuff':'AE2','packagedauto':'AE2','packagedexcrafting':'AE2','computercraft':'CC','plethora':'CC','turtlelens':'CC','projectbench':'CC','wrcbe':'CC','rswires':'PR','galacticraftcore':'GC','galacticraftplanets':'GC','industrialforegoing':'IF','teslacorelib':'IF','extrautils2':'XU','openblocks':'OB','thermalfoundation':'TE','thermalexpansion':'TE','thermaldynamics':'TE','simplyjetpacks':'TE','redstonearsenal':'TE','draconicevolution':'DE','extendedcrafting':'DE','contenttweaker':'DE','avaritia':'DE','bigreactors':'DE','modularmachinery':'MM','deepmoblearning':'DML','tconstruct':'TC','alchemistry':'IF','energyconverters':'IF','bibliocraft':'HOME','ironchest':'HOME','yabba':'HOME','minecolonies':'HOME','structurize':'HOME','enderstorage':'HOME','railcraft':'RC'}.get(m) or ('PR' if m.startswith('projectred') else 'PIPE' if m.startswith('buildcraft') else 'BOT' if m=='botania' else 'MISC')
for k,v in B.items(): v['g']=grp(v)
for v in X.values(): v['g']=grp(v)
need=2592-used-len(B)-sum(v['u']=='M' for v in B.values()); print('room for',need,'of',len(X))
low=[k for k in X if 2327<=int(k)<=2342]+['2264','2265','2263','2249','2247','2248','2260','2317','2307','2308']
order=[k for k in X if k not in low]+low[16:]+low[:16]
pick=order[:need]; spare=[k for k in order if k not in pick]; print('picked',len(pick),'spare',len(spare))
for k in pick: B[k]=X[k]
print(collections.Counter(v['g'] for v in B.values()).most_common())
json.dump(dict(B=B,E=E,spare={k:X[k] for k in spare}),open('pre.json','w'),ensure_ascii=False)
