"""Takes the machines thread's line cells out of the build lists, moves 8 post lights up, adds the cabinet's 24 panel."""
import csv,sys,shutil,os
from collections import Counter
from ld import *
S='/mnt/project-files/tekxit-update/cavern-machines/crop-tower-lines/'; B='/mnt/project-files/tekxit-update/cavern-design/crop-tower/for-turtles/build/'
k=lambda r:tuple(int(r[a]) for a in 'xyz')
C={k(r):r for r in csv.DictReader(open(S+'cells-to-change.csv'))}; L={k(r):r for r in csv.DictReader(open(S+'leave-open.csv'))}
now=lambda c:RN.get(int(WID[c[1]-WO[1],c[2]-WO[2],c[0]-WO[0]]))
rd=lambda f:list(csv.DictReader(open(B+f)))
def wr(f,R,h):
    for d in(B,'show/build/'):
        with open(d+f,'w',newline='') as o: w=csv.DictWriter(o,h,extrasaction='ignore'); w.writeheader(); w.writerows(R)
os.makedirs('show/build-before-lines',exist_ok=True)
for f in os.listdir('show/build'): shutil.copy('show/build/'+f,'show/build-before-lines/'+f)
sk=rd('build-1-skeleton.csv'); h=list(sk[0]); out=[r for r in sk if k(r) in L]; sk=[r for r in sk if k(r) not in L]; n=0
for r in sk:
    c=C.get(k(r))
    if c and 'glowstone' in c['block']: r.update(block=c['block'],meta='0',paint_or_note='sea lantern');n+=1
have={k(r) for r in sk}; cov=[c for c,r in C.items() if r['line']=='' and 'cabinet' in r['what'] or 'cabinet' in r['line']]
print('out',len(out),'lights',n,'cover',len(cov),Counter(now(c) for c in cov),'clash',have&set(cov))
keep={k(r) for r in csv.DictReader(open('show/norock/crop-tower-keep.csv'))}; dig={k(r) for r in csv.DictReader(open('show/norock/crop-tower-clear-2.csv'))}; print('cover in keep',set(cov)&keep,'on dig list',len(set(cov)&dig))
add=[dict(x=c[0],y=c[1],z=c[2],block='chisel:marble1',meta='2',paint_or_note='',plan='grassoline-1-racks',now=now(c)) for c in cov]
sk=sorted(sk+add,key=lambda r:(int(r['y']),int(r['z']),int(r['x']))) if '--sort' in sys.argv else sorted(sk+add,key=lambda r:int(r['y']))
sw=rd('swap-floor-2-deck.csv'); hs=list(sw[0]); sw2=[r for r in sw if k(r) not in L]
lo=rd('leave-open.csv'); hl=list(lo[0]); lod={k(r) for r in lo}
new=[c for c,r in C.items() if r['block']!='open' and c not in set(cov) and 'glowstone' not in r['block']]
lo=[r for r in lo if k(r) not in C]+[dict(x=c[0],y=c[1],z=c[2],block=C[c]['block'],meta=C[c]['meta'],what='machine or line') for c in new]
print('skeleton',len(sk),'swap',len(sw),len(sw2),'open',len(lo),'dup',len(sk)-len({k(r) for r in sk}),len(lo)-len({k(r) for r in lo}),'both',len({k(r) for r in sk}&{k(r) for r in lo}))
if '--go' in sys.argv:
    wr('build-1-skeleton.csv',sk,h); wr('swap-floor-2-deck.csv',sw2,hs); wr('leave-open.csv',lo,hl)
    shutil.copy(S+'leave-open.csv',B+'taken-out-for-lines-20261230.csv'); shutil.copy(S+'cells-to-change.csv',B+'lines-cells-to-change-20261230.csv')
    print('written')
