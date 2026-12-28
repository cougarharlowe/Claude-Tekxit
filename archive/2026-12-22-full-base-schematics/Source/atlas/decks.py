from layout import *
from skimage.graph import MCP_Geometric
from collections import Counter
# Reuse the world-specific Project Bench serializer, never its deployment code.
codec={}
src=(t/'continuous_preview.py').read_text()
exec(src[:src.index('import numpy as np')].replace("root=Path(__file__).parent","root=None").replace("dest=Path('Tekxit-3.14-Pi-custom/world/projectbench/surveys')","dest=None"),codec)
codec['dest']=dest
layout=json.loads((base/'positions.json').read_text())
pals=[('minecraft:structure_void',0),('quark:basalt',1),('quark:marble',1),('minecraft:stone',6),('minecraft:sea_lantern',0),('minecraft:concrete',9),('minecraft:concrete',1),('minecraft:concrete',4),('minecraft:concrete',5),('minecraft:concrete',3)]
assert all(n in reg.values() for n,m in pals)
directions={27:[(0,8)],8:[(0,21),(0,-21)],16:[(44,0),(-44,0),(0,23)],18:[(x,23) for x in (-27,-9,9,27)],20:[(0,28),(0,-28),(-32,0),(32,0)],6:[(0,34),(16,-25),(-16,-25)],25:[(0,26),(0,-26),(-38,0),(38,0)],29:[(0,31),(0,-31),(37,-6),(-37,6)],9:[(0,32),(0,-31)],26:[(47,0),(-47,0),(0,19)],13:[(36,0),(-36,0),(8,25),(-8,-25)],15:[(34,0),(-34,0),(0,34),(0,-34)],24:[(-25,25),(25,25),(0,24),(-25,-31),(25,-31)],30:[(a,b) for a in [-18,18] for b in [-31,31]],1:[(44,0),(-44,0),(0,25),(0,-25)],3:[(x,z) for x in [-14,14] for z in [-35,35]]}
def transform(points,x,z,k):
 pts=np.array(points)
 for _ in range(k):pts=pts[:,::-1]*[1,-1]
 return pts+[x,z]
def coord(pos):return [int(pos[0])+24,int(pos[1])+74]
def make(j,h):
 R,edge,floor,safe,sites=geometry(j)
 buildings=[]
 taken=np.zeros_like(edge)
 ids=np.zeros_like(X)
 for i,x,z,k in layout[j]:
  mask=np.zeros_like(edge)
  pts=transform(models[i]['pts'],x,z,k)
  mask[tuple((pts-[24,74]).T)]=True
  mask=nd.binary_fill_holes(mask)
  assert not (mask&(~sites|taken)).any()
  taken|=mask
  ids[mask]=i+1
  doors=transform(directions[i],x,z,k)
  buildings.append(dict(id=i,x=x,z=z,k=k,doors=doors,withheld=int((mask&~safe).sum()),area=int(mask.sum()),obstructed=int((mask&~env['air'][:,h+1:h+9,:].all(1)).sum())))
 # District-specific motif. Use flush blocks exclusively.
 tint=5+j
 pattern=np.ones((N,N),np.uint8)
 r=radius
 def band(test,material):pattern[test]=material
 edgeDist=R-r
 u=X-221;v=Z-271
 if j==0:
  band((abs(u)%9==0)&(abs(v)%8<5),3)
  band(abs(r-24)<.65,2)
  band((abs(u)==abs(v))&(r>23),tint)
 elif j==1:
  band(((u+v)%22<2)|((u-v)%22<2),3)
  band((abs(r-45)<.9)|(abs(r-47)<.6),2)
  band((abs(u)%22==0)&(abs(v)%22==0),4)
 elif j==2:
  band(((Z-8)%17<2)&(X%28<21),3)
  band((abs((X-221)%44-22)==2)&(Z%35<24),2)
  band((abs((X-221)%44-22)==1)&(Z%35<5),tint)
 elif j==3:
  for xx,zz in [(163,210),(273,204),(165,330),(280,316)]:
   d=np.hypot(X-xx,Z-zz)
   band((d%16<1.25)&(d<61),3)
   band((abs(d-43)<.65)&(abs(X-xx)>10),2)
  band((abs(u+round(0)-6*np.sin(v/15))<.7)&(abs(v)>38),tint)
 else:
  band(((u+v)%41<2)|((u-v)%41<2),3)
  band((abs(r%31-14)<.6)&(np.cos(angle*16)>.3),2)
  band((abs(r%31-14)<.6)&(np.cos(angle*16)>.96),tint)
 band(edgeDist<4,1)
 band((edgeDist>1)&(edgeDist<2.2),2)
 band((edgeDist<1.1)&(np.cos(angle*(j+2)*6)>.85),tint)
 band((abs(edgeDist-3)<.65)&(np.cos(angle*(j+2)*6)>.988),4)
 # Each local border follows the outline, including non-rectangular wings.
 outside=nd.distance_transform_edt(~taken)
 inside=nd.distance_transform_edt(taken)
 band(taken,1)
 band((inside>2)&(inside<3.1),3)
 band(taken&(inside>5)&((u%12==0)|(v%12==0)),3)
 band((outside>0)&(outside<=1.45),2)
 band((outside>1.45)&(outside<=2.3)&((X+Z)%10<5),tint)
 band((outside>2.3)&(outside<=3.2)&((X-Z)%17==0),4)
 walk=safe&~taken
 width=nd.distance_transform_edt(walk)
 # Four-connected centerlines from a common stair apron. Paths never cross hulls.
 startScore=(X-224)**2+(Z-281)**2+20*np.maximum(0,3-width)**2
 st=np.unravel_index(np.where(walk,startScore,1e10).argmin(),walk.shape)
 main=np.zeros_like(walk)
 main[st]=True
 flow=1+np.maximum(0,3.2-width)**2*1.8
 if j==0:flow+=np.minimum(abs(r-25)*.09,2)
 if j==1:flow+=np.minimum(abs(r-46)*.07,3)
 if j==2:flow+=np.minimum(abs(Z-265)*.04,2)
 if j==3:flow+=np.minimum(abs(u-6*np.sin(v/15))*.035,2)
 if j==4:flow+=np.minimum(abs(r-68)*.027,2)
 for q in buildings:
  cost=np.where(walk,np.where(main,.18,flow),-1)
  graph=MCP_Geometric(cost,fully_connected=False)
  dist,_=graph.find_costs([st])
  candidates=[]
  for dx,dz in q.pop('doors'):
   d=np.hypot(X-dx,Z-dz)
   k=dist+d*32
   pos=np.unravel_index(k.argmin(),walk.shape)
   candidates.append((k[pos],pos,int(dx),int(dz),float(d[pos])))
  score,pos,dx,dz,d=min(candidates)
  if d>1.01 or len(graph.traceback(pos))>2.2*math.dist(st,pos)+40:
   # Place a side vestibule where the protected route actually reaches the hull.
   hull=ids==q['id']+1
   border=nd.binary_dilation(hull)&np.isfinite(dist)
   if border.any():
    cost=np.where(border,dist+np.hypot(X-dx,Z-dz)*1.25,1e10)
    pos=np.unravel_index(cost.argmin(),walk.shape)
    dx,dz=next(coord((pos[0]+u,pos[1]+v)) for u,v in [(1,0),(-1,0),(0,1),(0,-1)] if hull[pos[0]+u,pos[1]+v])
    d=1
    q['vestibule']=True
  assert np.isfinite(score)
  line=graph.traceback(pos)
  main[tuple(np.array(line).T)]=True
  q.update(path=[coord(p) for p in line],door=[dx,dz],gap=round(d,1))
  print(h,models[q['id']]['name'],q['door'],coord(pos),'gap',q['gap'],'route',len(line))
 # Add a second prominent public promenade on each floor.
 extras=[[(248,275),(219,299)],[(263,274),(220,219)],[(303,261),(138,264)],[(223,377),(229,164)],[(235,413),(365,271),(236,136)]]
 for gx,gz in extras[j]:
  graph=MCP_Geometric(np.where(walk,np.where(main,.3,flow),-1),fully_connected=False)
  dist,_=graph.find_costs([st])
  p=np.unravel_index((dist*.2+(X-gx)**2+(Z-gz)**2).argmin(),walk.shape)
  line=graph.traceback(p);main[tuple(np.array(line).T)]=True
 dist,near=nd.distance_transform_edt(~main,return_indices=True)
 route=walk&(dist<=(2.25 if j<2 else 3.15))
 axis=np.where(j%2==0,X+Z,X-Z)
 band(route,3)
 band(route&(dist>=(1.9 if j<2 else 2.8)),2)
 band(route&(dist>=(1.9 if j<2 else 2.8))&(axis%10<3),tint)
 band(main,tint)
 band(main&((X+Z)%9==0),4)
 band(route&(abs(dist-1)<.01)&(axis%16<3),1)
 for xx,zz in [coord(st)]+[q['path'][-1] for q in buildings]:
  ring=np.maximum(abs(X-xx),abs(Z-zz))
  band(walk&(ring<=2),2);band(walk&(ring<=1),tint);band(walk&(ring==0),4)
 pattern[~safe]=0
 assert np.all(pattern[main]!=0)
 # Keep each plan under the legacy renderer's model cap.
 partnames=[]
 for suffix,part in ([('',safe)] if safe.sum()<=38000 else [('-west',safe&(X<221)),('-east',safe&(X>=221))]):
  name='orbit-y'+str(h)+suffix
  Q={(int(xx),h,int(zz)):pals[b] for xx,zz,b in zip(X[part],Z[part],pattern[part])}
  assert len(Q)<40000
  codec['write'](name,Q)
  a,blocks,x,y,z=unpack(dest/(name+'.pbs'))
  for (xx,hh,zz),val in Q.items():
   p=a['Palette'][blocks[hh-y,zz-z,xx-x]]
   assert (p['Name'],p['Meta'])==val
  partnames.append(name)
 def encode(matrix):
  from itertools import groupby
  arr=matrix[221-24-R:221-24+R+1,271-74-R:271-74+R+1].T
  return [int(val)*200000+len(list(g)) for val,g in groupby(arr.ravel())]
 flags=np.where(~edge,0,np.where(safe,pattern,10))
 flags[stairs&edge]=11
 for q in buildings:assert len(q['path'])>0 and np.all(pattern[tuple((np.array(q['path'])-[24,74]).T)]>0)
 return dict(y=h,r=R,root=coord(st),buildings=buildings,plans=partnames,colors=encode(flags),hulls=encode(ids),streets=encode(main),counts={str(k):int(v) for k,v in Counter(pattern[safe]).items()},blocks=int(safe.sum()),held=int((edge&~safe).sum()))
rows=[make(j,h) for j,h in enumerate(levels)]
(base/'maps.json').write_text(json.dumps(rows,separators=(',',':')))
