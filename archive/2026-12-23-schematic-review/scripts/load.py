import sys;sys.path.insert(0,'/tmp/rv/s')
from nb import *
import pickle
U='/mnt/user-data/uploads/'
lv=parse(gzip.open(U+'analysis/refinery-review-20261212/C2_line_mid/s11/level.dat').read())
ids={}
R=lv['FML']['Registries']['minecraft:blocks']['ids']
for e in R: ids[e['V']]=e['K']
b=open(U+'region/r.0.0.mca','rb').read()
ID=np.zeros((128,512,512),np.uint16);ME=np.zeros((128,512,512),np.uint8);TE={}
print(len(ids),len(b))
keys=set();miss=0
for i in range(1024):
    o=int.from_bytes(b[4*i:4*i+3],'big')
    if not o: miss+=1;continue
    n=int.from_bytes(b[o*4096:o*4096+4],'big');c=zlib.decompress(b[o*4096+5:o*4096+4+n])
    L=parse(c)['Level'];cx,cz=L['xPos']*16,L['zPos']*16
    for t in L['TileEntities']:
        TE[(t['x'],t['y'],t['z'])]=t.get('id')
    for s in L['Sections']:
        y=s['Y']*16;keys|=set(s)
        if y>=128:continue
        a=np.frombuffer(s['Blocks'],np.uint8).astype(np.uint16)
        nib=lambda d:np.stack([np.frombuffer(d,np.uint8)&15,np.frombuffer(d,np.uint8)>>4],1).ravel()
        if 'Add' in s:a=a+(nib(s['Add']).astype(np.uint16)<<8)
        if 'Add2' in s:a=a+(nib(s['Add2']).astype(np.uint16)<<12)
        m=nib(s['Data'])
        if 'Palette' in s and len(s['Palette']):
            q=np.asarray(s['Palette'])[(a.astype(int)<<4)|m];a=(q>>4);m=q&15
        ID[y:y+16,cz:cz+16,cx:cx+16]=a.reshape(16,16,16)
        ME[y:y+16,cz:cz+16,cx:cx+16]=m.reshape(16,16,16)
print(keys,'missing chunks',miss)
np.savez('/tmp/rv/w.npz',ID=ID,ME=ME);pickle.dump((ids,TE),open('/tmp/rv/w.pkl','wb'))
from collections import Counter
u,c=np.unique(ID[17:57,150:350,150:350],return_counts=True)
for a,n in sorted(zip(u,c),key=lambda t:-t[1])[:45]:print(n,a,ids.get(int(a)))
