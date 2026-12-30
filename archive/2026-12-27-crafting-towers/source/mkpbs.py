import json,sys,os,ast
from collections import Counter
import numpy as np
S='/mnt/project-files/tekxit-update/cavern-design/'
sys.path.append(S+'v7/source')
import pbs,gzip,struct,time
src=open(S+'endgame-rooms/source/roomplans.py').read();T=ast.parse(src)
exec(compile(ast.Module([n for n in T.body if isinstance(n,ast.FunctionDef) and n.name in('s_','tag','write','grid','back')],[]),'rp','exec'))
C=json.load(open('/tmp/geo.json'));out='/mnt/project-files/tekxit-update/crafting-towers/';os.makedirs(out,exist_ok=True)
lo=(226,41,313);hi=(238,57,329)
I=('appliedenergistics2:interface',0);A=('appliedenergistics2:molecular_assembler',0)
for fn,name,ok in (('crafting-towers-1-first-192.pbs','Crafting towers 1: first 192',lambda x,y,z,k:k=='i' or k=='b' and (y-43)%4==0),('crafting-towers-2-full.pbs','Crafting towers 2: full grid',lambda x,y,z,k:k!='t' and (x,y,z)!=(232,49,328))):
    cells={(x,y,z):(I if k=='i' else A) for x,y,z,k,n,h in C if ok(x,y,z,k)}
    pal,idx=grid(cells,lo,hi);write(out+fn,name,idx,pal,lo)
    n,o,p,a=back(out+fn);got={(x+lo[0],y+lo[1],z+lo[2]):p[a[y,z,x]] for y,z,x in np.argwhere(a>0)}
    assert o==lo and got==cells and a.shape==idx.shape;print(fn,n,o,Counter(v[0] for v in got.values()),os.path.getsize(out+fn))
