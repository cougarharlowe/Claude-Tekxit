"""Read the saved world region (r.0.0, server stopped 2026-12-23) into block id/meta arrays."""
import gzip, zlib, pickle, sys
from collections import Counter
import numpy as np
from pbs import parse, load
D='/mnt/project-files/tekxit-update/schematic-review/pc-copies/'
lv=load(D+'analysis/level.dat')
ids={e['V']:e['K'] for e in lv['FML']['Registries']['minecraft:blocks']['ids']}
b=open(D+'region/r.0.0.mca','rb').read()
Y0,Y1=0,96
ID=np.zeros((96,512,512),np.uint16);ME=np.zeros((96,512,512),np.uint8);TE={}
nib=lambda d:np.stack([np.frombuffer(d,np.uint8)&15,np.frombuffer(d,np.uint8)>>4],1).ravel()
miss=0
for i in range(1024):
    o=int.from_bytes(b[4*i:4*i+3],'big')
    if not o: miss+=1;continue
    n=int.from_bytes(b[o*4096:o*4096+4],'big')
    L=parse(zlib.decompress(b[o*4096+5:o*4096+4+n]))['Level'];cx,cz=(L['xPos']&31)*16,(L['zPos']&31)*16
    for t in L['TileEntities']: TE[(t['x'],t['y'],t['z'])]=t.get('id')
    for s in L['Sections']:
        y=s['Y']*16
        if y>=96:continue
        a=np.frombuffer(s['Blocks'],np.uint8).astype(np.uint16)
        if 'Add' in s:a=a+(nib(s['Add']).astype(np.uint16)<<8)
        if 'Add2' in s:a=a+(nib(s['Add2']).astype(np.uint16)<<12)
        m=nib(s['Data'])
        if 'Palette' in s and len(s['Palette']):
            q=np.asarray(s['Palette'])[(a.astype(int)<<4)|m];a=(q>>4);m=q&15
        ID[y:y+16,cz:cz+16,cx:cx+16]=np.asarray(a).reshape(16,16,16)
        ME[y:y+16,cz:cz+16,cx:cx+16]=np.asarray(m).reshape(16,16,16)
print('missing',miss,'tiles',len(TE))
np.savez('/home/user/cavern/v5/w.npz',ID=ID,ME=ME);pickle.dump((ids,TE),open('/home/user/cavern/v5/w.pkl','wb'))
# every state in the cavern volume
sub=(slice(12,62),slice(76,467),slice(26,417))
c=Counter(zip(ID[sub].ravel().tolist(),ME[sub].ravel().tolist()))
for (a,m),n in c.most_common(400): print(n,ids.get(a,a),m)
