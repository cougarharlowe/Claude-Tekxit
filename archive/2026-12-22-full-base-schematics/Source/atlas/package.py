"""Offline concept package. Run from the project root after exporting the atlas voxel lists."""
from pathlib import Path
import sys,struct,gzip,json,math,time,csv,collections,zipfile,io,contextlib
import numpy as np
base=Path(__file__).resolve().parent
root=base.parents[2]
assert root==Path.cwd()
sys.path.insert(0,'homebrew/patch-mod/tools')
from forced import read_nbt
g=root/'Tekxit-3.14-Pi-custom/world'
reg={e['K'] for e in read_nbt(str(g/'level.dat'))['FML']['Registries']['minecraft:blocks']['ids']}
src=(root/'homebrew/turtle-tasks/continuous_preview.py').read_text()
codec={'__file__':__file__}
exec(src[:src.index('import numpy as np')].replace("dest=Path('Tekxit-3.14-Pi-custom/world/projectbench/surveys')","dest=None"),codec)
codec['dest']=base/'hulls'
codec['dest'].mkdir(exist_ok=True)
material=[('minecraft:structure_void',0),('quark:basalt',1),('quark:marble',1),('minecraft:stained_glass',9),('minecraft:sea_lantern',0),('minecraft:concrete',1),('minecraft:glowstone',0),('minecraft:stone',6),('minecraft:leaves',4),('minecraft:leaves',6),('minecraft:log',0),('minecraft:stained_glass',11),('minecraft:stained_glass',3),('minecraft:green_glazed_terracotta',0),('minecraft:concrete',15),('minecraft:planks',0),('minecraft:stained_glass',10)]
# A stationary green surface is a stand-in for the planned beds.
material[13]=('minecraft:concrete',13)
assert all(n in reg for n,k in material)
def load(name):return json.loads((base/(name+'.json')).read_text())
def rot(x,z,k):
 for _ in range(k):x,z=z,-x
 return x,z
def check(f):
 a=read_nbt(str(f));x,y,z=a['SizeX'],a['SizeY'],a['SizeZ'];v=a['Origin']
 origin=(v>>38,v>>26&4095,v&67108863)
 palette=[(t['Name'],t['Meta']) for t in a['Palette']]
 assert palette[0]==material[0] and all(n in reg and n!='minecraft:air' for n,k in palette)
 assert len(a['Blocks'])==x*y*z<=262144 and not a['Tiles'] and a['Name']==f.stem
 b=np.array(a['Blocks']).reshape(y,z,x);assert b.max()<len(palette) and (b!=0).sum()<40000
 pts={(int(i+origin[0]),int(j+origin[1]),int(k+origin[2])):palette[b[j,k,i]] for j,k,i in np.argwhere(b!=0)}
 return pts,origin
models,systems,decks=map(load,['footprints','systems','maps'])
placement={b['id']:(d,b,j) for d in decks for j,b in enumerate(d['buildings'])}
def used(i):return sum(systems[i]['devices'])+2*(i==2)
deviceNames=['ME interface','Import bus','Export bus','Storage bus','Terminal','Level emitter','ME drive']
doc=['# Orbital Works | design register','','32 architectural models, 5 revised deck surfaces, 128 equipment zones. Review edition.','',
'The 16 on-pad models use the proposed world anchors below. They sit above the patterned surface. Their ground courses are part of the hull. The remaining 16 models use a neutral origin for inspection in a separate test area. Reposition these before use. The saved-world comparison found obstructions. No model is cleared for automatic printing, mining or placement. All air in the files is marked as ignored. No existing block is authorized for removal.','',
'## Floor references','',
'Claude’s staircase-floor outlines define the five radii. The stair volume from staircase-stairs is reserved. The current deck-v8 basalt targets set the surface limits, including Y17 below the old Y18 clearance guide. Water buffers, the service shaft, planned lighting, utility buffers and non-target patches produce intentional holes. Dark omissions and purple stairs in the map have no replacement order. The floor plans include no machine, wire, track, fluid or excavation orders. A dashed network link is a proposed connection, not an instruction to tunnel.','',
'## ME distribution','',
'The save contains an existing ME controller cluster at X229–235, Y61–67, Z313–319. The channels already in use, available faces and power reserve are unverified. Start from tested spare capacity on that network. Keep the existing turtle route clear. Reserve an independent dense feed for each row below, with no return connections between branches. Use insulated or color-separated runs at crossings. Keep the vertical drop in a surveyed service chase, outside the stairs. No hole is specified through a floor.','',
'Run the branch along the marked approach to the proposed handoff, then use normal smart cable inside the building. Use local ducts or conduits after the listed ME endpoints. The pack configuration enables channels with limits of 8 and 32. Budgets count the listed endpoints only. Devices added later, including directly connected third-party machines, need a separate count. Keep ME item routing independent from power, fluid and reactor protection.','',
'| Feed | Building numbers | Channels | Free |','|---|---|---:|---:|']
counts=[]
for d in decks:
 for j in range(0,len(d['buildings']),4):
  group=[q['id'] for q in d['buildings'][j:j+4]];count=sum(map(used,group));assert count<=32
  doc.append('| Y%d %s | %s | %d | %d |'%(d['y'],'AB'[j//4],', '.join('%02d'%(a+1) for a in group),count,32-count))
  counts.append(count)
doc+=['','Proposed total for the 16 deck buildings is %d channels. This excludes all unassigned designs. Install and verify one branch at a time with a smart cable and the terminal. Use a stock limit and a return bin before adding automated inputs.'%sum(counts),'','## Deck schedule','','| Floor | Survey copies | Pattern | Stair apron X/Z | Targets |','|---|---|---|---|---:|']
materials=[];files=[];zones=[];routes=[];inventory=collections.Counter()
for d,title in zip(decks,['Cyan rings','Orange crosshatch','Gold freight lanes','Lime garden arcs','Blue diamond grid']):
 pts={}
 for name in d['plans']:
  f=base/'surveys'/(name+'.pbs')
  q,_=check(f);assert not (pts.keys() & q.keys())
  pts.update(q);files.append(f)
  c=collections.Counter(q.values());inventory.update(c)
  materials.extend(['Floor',name,n,m,val] for (n,m),val in sorted(c.items()))
 assert len(pts)==d['blocks']
 for b in d['buildings']:
  assert b['path'][0]==d['root'] and math.dist(b['door'],b['path'][-1])<=1.01
  for j,(x,z) in enumerate(b['path']):
   assert (x,d['y'],z) in pts
   if j:assert math.dist((x,z),b['path'][j-1])==1
   routes.append([d['y'],models[b['id']]['name'],j,x,z])
 doc.append('| Y%d | %s | %s | %s | %s |'%(d['y'],', '.join(d['plans']),title,' / '.join(map(str,d['root'])),format(len(pts),',')))
doc+=['','## Reading the building sheets','','Load one .pbs at a time in Project Bench in a test copy. The southwest and northeast directions are determined by the world axes, north is negative Z. Hull station coordinates are zone centers, not verified machine faces. Some need a doorway, equipment clearance or a change to a decorative block. The hull sketches use colored materials for tracks, tanks, power hardware, soil and water. An actual mod machine, live fluid, cable or power connection must be designed separately. The zone CSV includes both local markers and transformed world X/Z for the 16 assigned footprints. The routes CSV contains successive floor blocks, not movement commands.','']
for i,(q,info) in enumerate(zip(systems,models)):
 name='ow-%02d-%s'%(i+1,info['name'].lower().replace(' ','-'))
 if i in placement:
  d,b,j=placement[i];k=b['k'];x,y,z=b['x'],d['y']+1,b['z']
  place='Y%d %s · local origin at X%d Y%d Z%d · %d° counterclockwise.'%(d['y'],'AB'[j//4],x,y,z,90*k)
  place+=' The path ends at X%d Z%d after %d steps. The proposed entry is X%d Z%d. %d of %d footprint columns contain a non-air block above the deck. %d floor positions under the footprint are omitted.'%(*b['path'][-1],len(b['path'])-1,*b['door'],b['obstructed'],b['area'],b['withheld'])
 else:
  x,y,z,k=0,80,0,0;place='Unassigned · '+info['site']+'. Inspect at a new anchor in a test world only.'
 data={}
 for a,h,c,m in load('model-'+str(i)):
  u,v=rot(a,c,k);data[x+u,y+h,z+v]=material[m]
 with contextlib.redirect_stdout(io.StringIO()):codec['write'](name,data)
 f=base/'hulls'/(name+'.pbs');files.append(f)
 pts,origin=check(f)
 # BlockPos wraps negative coordinates in its 26-bit fields.
 pts={(u-(1<<26) if u>=1<<25 else u,h,v-(1<<26) if v>=1<<25 else v):val for (u,h,v),val in pts.items()}
 assert pts==data
 materials.extend(['Hull',name,n,m,val] for (n,m),val in sorted(collections.Counter(pts.values()).items()))
 doc+=['## %02d  %s | %s'%(i+1,info['name'],info['mod']),'',place,'','Survey `%s` · %s model blocks · %d of 8 channels.'%(name,format(len(data),','),used(i)),'','| Zone | Equipment | Local X/Z | Proposed world X/Z |','|---|---|---|---|']
 for marker,(u,v),station in zip('ABCD',q['xz'],q['stations']):
  xx,zz=rot(u,v,k);xx+=x;zz+=z
  doc.append('| %s | %s | %d / %d | %s |'%(marker,station,u,v,('%d / %d'%(xx,zz)) if i in placement else 'Open'))
  zones.append([name,info['mod'],marker,station,u,v,xx if i in placement else '',zz if i in placement else '',used(i)])
 devices=', '.join('%s × %d'%(n,c) for n,c in zip(deviceNames,q['devices']+[2 if i==2 else 0]) if c)
 doc+=['',devices,'',q['system'],'','**Commissioning check**  '+q['test'],'']
doc+=['## Design references','','The paired bays of [Lorenncz’s Spaceport](https://www.planetminecraft.com/project/spaceport-v10/) informed Glasswing. [Grimshaw’s Eden Project biomes](https://grimshaw.global/projects/culture-and-exhibition/the-eden-project-the-biomes/) informed the linked glass roofs of Calyx. [Liège-Guillemins station](https://dev.calatrava.com/projects/guillemins-tgv-railway-station-liege.html) informed the transverse arches over Parallax. All models were generated for this cavern.','','Channel planning uses the [AE2 channel guide](https://appliedenergistics.org/ae2-site-archive/Channels/index.html) and the installed pack configuration. The separate processing return in Heat Harrier follows [Team CoFH’s 1.12 pulverizer documentation](https://teamcofh.com/docs/1.12/thermal-expansion/pulverizer/).']
for filename,table in [('Materials.csv',[['Group','Plan','Block','Meta','Count']]+materials),('Equipment.csv',[['Design','Mod','Zone','Purpose','Local X','Local Z','World X','World Z','Whole building channels']]+zones),('Paths.csv',[['Floor Y','Building','Step','X','Z']]+routes)]:
 f=base/filename;files.append(f)
 with f.open('w',newline='',encoding='utf-8-sig') as stream:csv.writer(stream).writerows(table)
readme=base/'Field-guide.md';readme.write_text('\n'.join(doc),encoding='utf8');files.append(readme)
out=base/'Orbital-Works.zip'
with zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zf:
 for f in files:zf.write(f,f.relative_to(base))
with zipfile.ZipFile(out) as zf:assert zf.testzip() is None and len(zf.namelist())==43
print(len(zones),counts,sum(counts),inventory,sum(inventory.values()),out.stat().st_size)
