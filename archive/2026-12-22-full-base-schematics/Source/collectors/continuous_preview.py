import sys,struct,gzip,time,csv,math
from pathlib import Path
sys.path.insert(0,'homebrew/patch-mod/tools')
from forced import read_nbt
root=Path(__file__).parent
dest=Path('Tekxit-3.14-Pi-custom/world/projectbench/surveys')
names=[]
GG=globals()
def tag(t, name, payload): nb = name.encode(); return bytes([t]) + struct.pack('>H', len(nb)) + nb + payload
def t_str(name, s): sb = s.encode(); return tag(8, name, struct.pack('>H', len(sb)) + sb)
def t_int(name, v): return tag(3, name, struct.pack('>i', v))
def t_long(name, v): return tag(4, name, struct.pack('>q', v))
def t_ints(name, a): return tag(11, name, struct.pack('>i', len(a)) + struct.pack('>%di' % len(a), *a))
def t_comp(name, items): return tag(10, name, b''.join(items) + b'\0')
def t_list_comp(name, comps): return tag(9, name, bytes([10]) + struct.pack('>i', len(comps)) + b''.join(c + b'\0' for c in comps))
def bpl(x, y, z):
    v = ((x & (2**26 - 1)) << 38) | ((y & (2**12 - 1)) << 26) | (z & (2**26 - 1)); return v - 2**64 if v >= 2**63 else v

def write(name,Q):
    lo=[min(c[i] for c in Q) for i in range(3)]; s=[max(c[i] for c in Q)-lo[i]+1 for i in range(3)]
    pal=[('minecraft:structure_void',0)]+sorted(set(Q.values())); bl=[0]*(s[0]*s[1]*s[2]); ix={v:i for i,v in enumerate(pal)}
    for (x,y,z),v in Q.items(): bl[((y-lo[1])*s[2]+z-lo[2])*s[0]+x-lo[0]]=ix[v]
    t=GG['t_comp']('',[GG['t_int']('Version',1),GG['t_str']('Name',name),GG['t_str']('Author','Codex'),GG['t_long']('Created',int(time.time()*1000)),GG['t_int']('SizeX',s[0]),GG['t_int']('SizeY',s[1]),GG['t_int']('SizeZ',s[2]),GG['t_long']('Origin',GG['bpl'](*lo)),GG['t_int']('Dimension',0),
      GG['t_list_comp']('Palette',[GG['t_str']('Name',n)+GG['t_int']('Meta',m) for n,m in pal]),GG['t_ints']('Blocks',bl),GG['t_list_comp']('Tiles',[])])

    assert len(bl)<=262144
    path=dest/(name+'.pbs')
    path.write_bytes(gzip.compress(t))
    check=read_nbt(str(path))
    assert sum(bool(v) for v in check['Blocks'])==len(Q)
    names.append(name)
    print(name,len(Q),lo,s)

import numpy as np
data=np.load(root/'continuous.npz')
groups={}
for key in ('clear','swap','light'):
    for pt in data[key].tolist():
        x,y,z=pt
        g=groups.setdefault(((x-29)//64,(z-79)//77),{})
        assert tuple(pt) not in g
        g[tuple(pt)]=('minecraft:air',0) if key=='clear' else ('minecraft:torch',5) if key=='light' else ('quark:basalt',1)
assert len(groups)<=32
for (i,j),g in sorted(groups.items()):
    assert sum(b[1] for b in g.values())<40000
    write('deck-v8-%d-%d'%(i,j),g)
(root/'deck_names.txt').write_text('\n'.join(names))





approved=np.load(root/'entrance.npz')
assert np.array_equal(approved['clear'],data['clear'])
counts={'minecraft:air':0,'quark:basalt':0,'minecraft:torch':0}
for n in names:
    tag=read_nbt(str(dest/(n+'.pbs')))
    v=tag['Origin']
    x,y,z=v>>38,(v>>26)&4095,v&67108863
    blocks=np.array(tag['Blocks']).reshape(tag['SizeY'],tag['SizeZ'],tag['SizeX'])
    for ix,e in enumerate(tag['Palette']):
        if e['Name']=='minecraft:structure_void':continue
        for dy,dz,dx in np.argwhere(blocks==ix).tolist():
            p=x+dx,y+dy,z+dz
            assert groups[((p[0]-29)//64,(p[2]-79)//77)][p]==(e['Name'],e['Meta'])
            counts[e['Name']]+=1
assert sum(counts.values())==sum(map(len,groups.values()))
print(len(names),counts)
