import json, subprocess
from lib import *
from vox import pack
KIND={'minecraft:stained_glass':1,'minecraft:glass':1,'chisel:glass':1,'minecraft:sea_lantern':2,'minecraft:glowstone':2,'minecraft:water':3}
def grid(files, cols, step=100, y0=0):
    pal=[[[0,0,0],0,'-']]; idx={}; groups=[]
    for i,f in enumerate(files):
        a,p,o=ow(f); ox=(i%cols)*step-a.shape[2]//2; oz=(i//cols)*step-a.shape[1]//2
        cells=[]
        for q,(n,m) in enumerate(p):
            if n in('minecraft:structure_void','minecraft:air'): continue
            if (n,m) not in idx: idx[(n,m)]=len(pal); pal.append([list(col(n,m)),KIND.get(n,0),f'{n}:{m}'])
            h,z,x=np.nonzero(a==q); cells.append(np.stack([x+ox,h+y0,z+oz,np.full(len(x),idx[(n,m)])],1))
        groups.append(pack(np.concatenate(cells),pal))
    return pal,groups
def run(job,name='job'):
    json.dump(job,open(f'/tmp/{name}.json','w')); print(subprocess.run(['node','/home/user/cavern/v5/shot.mjs',f'/tmp/{name}.json'],capture_output=True,text=True))
