import numpy as np,sys
exec(open('sim.py').read().split("print('mode'")[0])
def show(y,x0,x1,z0,z1):
    print('y',y,'x',x0,'-',x1)
    for zz in range(z0,z1+1):
        print(zz,''.join('R' if seen[y,zz,x] else 's' if st[y,zz,x] else (names[own[y,zz,x]].split('-')[1][:1].upper() if own[y,zz,x]>=0 else 'x') if S[y,zz,x] else '.' for x in range(x0,x1+1)))
for y in(62,63,64,65): show(y,250,270,241,259)
for y in(27,28,29): show(y,305,335,199,229)
for y in(63,64):show(y,286,310,252,264)
