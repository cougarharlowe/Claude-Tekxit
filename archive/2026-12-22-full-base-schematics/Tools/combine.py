"""Rebuild Project Bench preview tiles and Schematica masters from the saved Individual folder.
Run with Python 3.10+ and NumPy. No live world, mod install or network required.
"""
from pathlib import Path
import collections,csv,json,math,struct,gzip,sys
import numpy as np
sys.dont_write_bytecode=True
from forced import read_nbt
root=Path(__file__).resolve().parents[1]
ind=root/'Individual'
dest=root/'Combined'
registry=json.loads((root/'Source/blocks.json').read_text())
maps=json.loads((root/'Source/atlas/maps.json').read_text())
VOID=('minecraft:structure_void',0)
index=[]; manifests={}; material_rows=[]; display=[]
def bound(n,bits):return (n+(1<<(bits-1)))%(1<<bits)-(1<<(bits-1))
def xyz(k):return bound(k>>38,26),bound(k>>26,12),bound(k,26)
def origin(p):
 x,y,z=map(int,p)
 return bound(((x&67108863)<<38)|((y&4095)<<26)|(z&67108863),64)
def pack(fmt,*a):return struct.pack('>'+fmt,*a)
def string(s):
 b=s.encode('utf8')
 return pack('H',len(b))+b
def tag(n,key,p):return bytes([n])+string(key)+p
def txt(k,s):return tag(8,k,string(s))
def integer(k,n):return tag(3,k,pack('i',int(n)))
def short(k,n):return tag(2,k,pack('h',int(n)))
def blob(k,a):return tag(7,k,pack('i',len(a))+a.tobytes())
def empty(k):return tag(9,k,pack('Bi',10,0))
def save(f,n,data):
 f.parent.mkdir(parents=True,exist_ok=True)
 f.write_bytes(gzip.compress(tag(10,n,data+b'\0'),mtime=0))
def read(f):
 a=read_nbt(str(f))
 assert not a.get('Tiles') and not a.get('Entities')
 x,y,z=xyz(a['Origin'])
 pal=[(e['Name'],e['Meta']) for e in a['Palette']]
 assert pal[0]==VOID and all(n in registry and 0<=m<16 for n,m in pal)
 b=np.array(a['Blocks']).reshape(a['SizeY'],a['SizeZ'],a['SizeX'])
 assert b.max()<len(pal) and b.min()>=0
 py,pz,px=np.nonzero(b)
 q=dict(zip(zip((x+px).tolist(),(y+py).tolist(),(z+pz).tolist()),[pal[k] for k in b[py,pz,px]]))
 assert not any(n in ('minecraft:air','minecraft:structure_void') for n,m in q.values())
 return q
def join(q,a):
 if not q.keys().isdisjoint(a):raise ValueError('Duplicate construction target')
 q.update(a)
def dims(q):
 p=np.array(list(q),dtype=np.int32)
 lo=p.min(axis=0);size=p.max(axis=0)-lo+1
 return tuple(map(int,lo)),tuple(map(int,size))
def record(f,q,kind,parts=None):
 lo,size=dims(q);vol=math.prod(size)
 if parts is None:parts=[]
 anchor=xyz(read_nbt(str(f))['Origin']) if f.suffix=='.pbs' else lo
 row=[kind,f.relative_to(root).as_posix(),*lo,*size,vol,len(q),*anchor]
 index.append(row);manifests[row[1]]=parts
 for (n,m),count in sorted(collections.Counter(q.values()).items()):material_rows.append([row[1],n,m,count])
def pbs(f,q):
 lo,size=dims(q);x,y,z=size
 pal=[VOID]+sorted(set(q.values()))
 codes={m:i for i,m in enumerate(pal)}
 data=np.zeros((y,z,x),dtype='>i4')
 u,v,w=(np.array(list(q))-lo).T
 data[v,w,u]=[codes[m] for m in q.values()]
 assert len(q)<40000 and data.size<=262144
 entry=b''.join(txt('Name',n)+integer('Meta',m)+b'\0' for n,m in pal)
 hdr=integer('Version',1)+txt('Name',f.stem)+txt('Author','Codex')+tag(4,'Created',pack('q',0))
 hdr+=b''.join(integer('Size'+k,n) for k,n in zip('XYZ',size))
 hdr+=tag(4,'Origin',pack('q',origin(lo)))+integer('Dimension',0)
 hdr+=tag(9,'Palette',pack('Bi',10,len(pal))+entry)
 save(f,'',hdr+tag(11,'Blocks',pack('i',data.size)+data.tobytes())+empty('Tiles')+empty('Entities'))
 assert read(f)==q
def alpha(f,q,parts):
 # Match Project Bench SchematicFormats.writeAlpha, including high nibble first.
 lo,size=dims(q);x,y,z=size
 ids=np.full((y,z,x),registry[VOID[0]],np.uint16)
 meta=np.zeros((y,z,x),np.uint8)
 u,v,w=(np.array(list(q),dtype=np.int32)-lo).T
 ids[v,w,u]=np.fromiter((registry[n] for n,m in q.values()),np.uint16)
 meta[v,w,u]=np.fromiter((m for n,m in q.values()),np.uint8)
 ids=ids.ravel();meta=meta.ravel()
 assert ids.max()<4096
 names=sorted(set(n for n,m in q.values())|{VOID[0]})
 hdr=short('Width',x)+short('Height',y)+short('Length',z)+txt('Materials','Alpha')+txt('Author','Codex')
 hdr+=tag(4,'ProjectBenchOrigin',pack('q',origin(lo)))+tag(10,'SchematicaMapping',b''.join(short(n,registry[n]) for n in names)+b'\0')
 hdr+=empty('TileEntities')+empty('Entities')
 high=(ids>>8).astype('u1');nib=high[::2]<<4;nib[:len(high)//2]|=high[1::2]
 save(f,'Schematic',hdr+blob('Blocks',ids.astype('u1'))+blob('Data',meta)+blob('AddBlocks',nib))
 # Decode every entry independently from the compressed file.
 a=read_nbt(str(f))
 assert xyz(a['ProjectBenchOrigin'])==lo and (a['Width'],a['Height'],a['Length'])==size
 assert a['SchematicaMapping']=={n:registry[n] for n in names}
 seen=np.frombuffer(a['Blocks'],np.uint8).astype(np.uint16)
 high=np.frombuffer(a['AddBlocks'],np.uint8).astype(np.uint16)
 seen[::2]|=(high>>4)<<8;seen[1::2]|=(high[:len(seen)//2]&15)<<8
 assert np.array_equal(seen,ids) and np.array_equal(np.frombuffer(a['Data'],np.uint8),meta)
 record(f,q,'Archive master' if ids.size>4194304 else 'Combined Alpha',parts)
def slices(q):
 lo,size=dims(q)
 if math.prod(size)<=262144 and len(q)<=38000:
  yield q;return
 axis=max([0,2],key=lambda k:size[k]);cut=lo[axis]+size[axis]//2
 a={};b={}
 for p,v in q.items():(a if p[axis]<cut else b)[p]=v
 assert a and b
 yield from slices(a);yield from slices(b)
def combined(name,q,sources):
 before=len(index)
 verify={}
 for k,tile in enumerate(slices(q),1):
  f=dest/'Project-Bench'/name/(name+'-%02d.pbs'%k)
  pbs(f,tile);record(f,tile,'Native section',sources);join(verify,read(f))
 assert q==verify
 alpha(dest/'Masters'/(name+'.schematic'),q,sources)
 print(name,len(index)-before-1,'native sections',len(q),'blocks')
def write(name,rows):
 with (root/name).open('w',encoding='utf-8-sig',newline='') as f:csv.writer(f).writerows(rows)
def main():
 files=sorted(ind.rglob('*.pbs'))
 assert len(files)==43
 shapes={}
 for f in files:
  q=read(f);record(f,q,'Original')
  shapes[f.stem]=q
 placed=set();cavern={};allparts=[]
 for deck in maps:
  keys=deck['plans']+[next(k for k in shapes if k.startswith('ow-%02d-'%(b['id']+1))) for b in deck['buildings']]
  level={}
  for k in keys:join(level,shapes[k])
  assert min(y for x,y,z in level)==deck['y'] and max(y for x,y,z in level)<=deck['y']+8
  combined('cavern-y%d'%deck['y'],level,keys)
  join(cavern,level);allparts.extend(keys);placed.update(keys)
 assert len(placed)==23
 alpha(dest/'Masters'/'cavern-all-five.schematic',cavern,allparts)
 # The neutral plans share origins. Give each a distinct dry exhibition lot in the archive.
 # Preserve local geometry and embedded rotations; no real-world site is implied.
 extra=sorted(set(shapes)-placed)
 extra=sorted([k for k in extra if not k.startswith('ow-')])+[k for k in extra if k.startswith('ow-')]
 assert len(extra)==20
 total=dict(cavern)
 for row in range(5):
  group={};keys=extra[4*row:4*(row+1)]
  for col,k in enumerate(keys):
   q=shapes[k];lo,size=dims(q)
   loc=(410+col*105+(100-size[0])//2,17,115+row*100+(95-size[2])//2)
   moved={(x-lo[0]+loc[0],y-lo[1]+loc[1],z-lo[2]+loc[2]):v for (x,y,z),v in q.items()}
   display.append([k,row+1,col+1,*loc,*size]);join(group,moved)
  combined('gallery-%02d'%(row+1),group,keys);join(total,group)
 assert len(total)==sum(map(len,shapes.values()))
 alpha(dest/'Masters'/'all-43-with-exhibition.schematic',total,allparts+extra)
 write('Catalog.csv',[['Role','Path','Min X','Min Y','Min Z','Size X','Size Y','Size Z','Volume','Target blocks','Anchor X','Anchor Y','Anchor Z']]+index)
 write('Combined/Exhibition.csv',[['Asset','Row','Lot','Min X','Min Y','Min Z','Size X','Size Y','Size Z']]+display)
 write('Combined/Materials-per-file.csv',[['Path','Block','Metadata','Count']]+material_rows)
 (dest/'Membership.json').write_text(json.dumps(manifests,indent=2))
 print('Exact round trip for all files.',len(cavern),'cavern targets.',len(total),'collection targets.')
if __name__=='__main__':main()
