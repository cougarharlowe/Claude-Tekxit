"""Read-only inputs. Generate survey copies and schematic maps in this directory only."""
from pathlib import Path
import numpy as np, sys, math,json,collections,struct,gzip,time,heapq
from scipy import ndimage as nd,signal
base=Path(__file__).resolve().parent
root=base.parents[2]
assert root==Path.cwd()
t=root/'homebrew/turtle-tasks'
dest=base/'surveys'
dest.mkdir(exist_ok=True)
surveys=root/'Tekxit-3.14-Pi-custom/world/projectbench/surveys'
models=json.loads((base/'footprints.json').read_text())
levels=[53,44,35,26,17]
N=395
def unpack(f):
 a=read_nbt(str(f));k=a['Origin'];v=np.array(a['Blocks']).reshape(a['SizeY'],a['SizeZ'],a['SizeX'])
 return a, v,k>>38,k>>26&4095,k&67108863
# Read the saved region once with the fleet's 1.12 extended-ID decoder.
src=(t/'fleet/map_lanes.py').read_text()
env={'__file__':str(t/'fleet/map_lanes.py')}
exec(src[:src.index('allowed=np.load')],env)
read_nbt=env['read_nbt']; w=env['w']; reg=env['reg'];tiles=env['tiles']
def mask(pred):
 lut=np.zeros(w.max()+1,bool)
 for v in np.unique(w):lut[v]=pred(reg.get(int(v)>>4,'?'),int(v)&15)
 return lut[w]
liquid=nd.maximum_filter(env['fluid'],size=13)
sensitive=mask(lambda n,m:any(q in n for q in ('redstone','wire','cable','piston','repeater','comparator','lever','button','duct','pipe','pressure_plate','machine','reactor','rail','turtle','spawner','chest')) and 'ore' not in n)
utility=nd.maximum_filter(sensitive|tiles,size=3)
valid=mask(lambda n,m:(n in ['minecraft:air','minecraft:stone','minecraft:dirt','minecraft:grass','minecraft:gravel','minecraft:sand','minecraft:bedrock','minecraft:mycelium','minecraft:torch','minecraft:brown_mushroom','minecraft:red_mushroom','minecraft:coal_ore','minecraft:iron_ore'] or 'ore' in n or n in ('chisel:marble2','quark:marble','minecraft:stonebrick') or (n,m)==('quark:basalt',1)))
X,Z=np.mgrid[24:419,74:469]
radius=np.hypot(X+.5-221,Z+.5-271)
angle=np.arctan2(X-221,Z-271)
deck=np.zeros((5,N,N),bool)
torch=np.zeros_like(deck)
for f in sorted(surveys.glob('deck-v8-*.pbs')):
 a,b,x,y,z=unpack(f)
 for q,o in enumerate(a['Palette']):
  if o['Name'] not in ['quark:basalt','minecraft:torch']:continue
  dy,dz,dx=np.nonzero(b==q)
  for j,h in enumerate(levels):
   m=dy+y==h+int(o['Name']=='minecraft:torch')
   (deck if o['Name']=='quark:basalt' else torch)[j,x-24+dx[m],z-74+dz[m]]=True
assert np.sum(deck)==177502
a,b,x,y,z=unpack(surveys/'staircase-stairs.pbs')
stairs=np.zeros((N,N),bool)
stairs[x-24:x-24+a['SizeX'],z-74:z-74+a['SizeZ']]=np.any(b!=0,axis=0).T
stairs=nd.binary_dilation(stairs,iterations=2)
def geometry(j):
 pts=[]
 for f in sorted(surveys.glob('staircase-floor-%s-*.pbs'%(j+1))):
  a,b,x,y,z=unpack(f);assert a['Author']=='Claude'
  _,dz,dx=np.nonzero(b)
  pts.extend(zip(dx+x,dz+z))
 x,z=np.array(pts).T
 R=int(np.min(np.hypot(x+.5-221,z+.5-271)))
 assert R==37+31*j
 # Floor 5's old clearance guide is Y18. Keep v8's surface at 17.
 h=levels[j]
 edge=radius<=R
 floor=deck[j]&edge&~stairs
 # Keep the existing service shaft and the northern waterfall untouched.
 keep=((X>=229)&(X<=238)&(Z>=308)&(Z<=327))|((X-245)**2+(Z-175)**2<15**2)
 corridor=(~utility[:,h:h+4,:].any(1))&~keep
 live=env['air'][:,h,:]|env['basalt'][:,h,:]|mask_floor(h)
 safe=floor&corridor&live&~liquid[:,h,:]&~torch[j]
 # Future footprints may span withheld ore; never emit edits there.
 sites=(radius<R-2)&~stairs&~keep&~utility[:,h:h+9,:].any(1)&~env['fluid'][:,h:h+9,:].any(1)
 return R,edge,floor,safe,sites
def mask_floor(h):
 # Plan replacements only for named raw stone states. No excavation directive.
 return np.isin(w[:,h,:],[(k<<4)+m for k,v in reg.items() if v=='minecraft:stone' for m in (0,1,3,5)])
def fit(i,allowed,goal,prior,penalty):
 model=models[i]
 pts=np.array(model['pts'])
 best=None
 for k in (0,1,2,3):
  if k:pts=pts[:,::-1]*[1,-1]
  r=np.abs(pts).max(0)+3
  m=np.zeros(r*2+1,bool);m[tuple((pts+r).T)]=True
  m=nd.binary_fill_holes(m)
  pad=nd.binary_dilation(m,iterations=2)
  def corr(v,m):return np.rint(signal.fftconvolve(v.astype(float),m[::-1,::-1],mode='same'))
  valid=(corr(~allowed,m)<.5)&(corr(prior,pad)<.5)
  if not valid.any():continue
  scores=(X-goal[0])**2+(Z-goal[1])**2+180*(k!=0)+corr(penalty,m)*.85
  scores[~valid]=1e9
  (a,b)=np.unravel_index(scores.argmin(),scores.shape)
  if best is None or scores[a,b]<best[0]:
   occupied=np.zeros_like(allowed)
   occupied[tuple((np.argwhere(m)-r+[a,b]).T)]=True
   best=(scores[a,b],int(X[a,b]),int(Z[a,b]),k,occupied)
 return best
requests=[
 [(27,221,289)],
 [(8,185,275)],
 [(16,221,214),(18,171,294),(20,271,290)],
 [(6,163,209),(25,272,203),(29,163,328),(9,282,321)],
 [(26,208,160),(13,125,243),(15,320,226),(24,146,353),(30,280,368),(1,280,300),(3,232,361)]]
def place():
 out=[]
 for j,h in enumerate(levels):
  R,edge,floor,safe,sites=geometry(j)
  print(h,R,floor.sum(),safe.sum(),sites.sum(),flush=True)
  prior=np.zeros_like(floor)
  level=[]
  for i,x,z in requests[j]:
   best=fit(i,sites,(x,z),prior,~safe)
   if best is None:print('UNPLACED',i);continue
   _,x,z,k,mask=best
   prior|=nd.binary_dilation(mask,iterations=5)
   print(models[i]['name'],x,z,k,mask.sum(),(mask&~safe).sum())
   level.append([i,x,z,k])
  out.append(level)
 (base/'positions.json').write_text(json.dumps(out))
if 'place' in sys.argv:place()
