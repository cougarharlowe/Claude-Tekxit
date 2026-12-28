import sys;sys.path.insert(0,'/tmp/rv/s')
from nb import *
import glob,gzip,collections as C
D='/mnt/user-data/uploads/projectbench/surveys/'
def sh(v,d=0):
    if isinstance(v,dict): return {k:sh(x,d+1) for k,x in v.items()} if d<3 else '{..%d}'%len(v)
    if isinstance(v,list): return '[%d: %s]'%(len(v),sh(v[0],d+1) if v else '')
    if isinstance(v,bytes) : return 'bytes%d'%len(v)
    if hasattr(v,'dtype'): return 'arr%d'%len(v)
    return v
for n in('arc-foundry','deck-v8-3-2','turtle-dock-v5'):
    b=open(D+n+'.pbs','rb').read(); print(n,b[:4]); r=parse(gzip.decompress(b) if b[:2]==b'\x1f\x8b' else b); print(sh(r))
