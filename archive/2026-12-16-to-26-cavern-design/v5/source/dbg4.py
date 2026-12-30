from doors import *
b=Lib(15); r=open_up(b); a=b.a; s=solid_of(b,a).copy(); lo=6
S=np.zeros((a.shape[0]+lo+2,a.shape[1]+8,a.shape[2]+8),bool); S[lo:lo+a.shape[0],4:-4,4:-4]=s; F=np.zeros(S.shape[1:],bool); F[4:-4,4:-4]=nd.binary_fill_holes(s.any(0))
g=b.fl+lo; S[:g+1][:,~F]=True
LD=np.zeros_like(S)
for q in r['cuts']: S[q[0]+lo,q[1]+4,q[2]+4]=False
for q in r['adds']: S[q[0]+lo,q[1]+4,q[2]+4]=True
for q in r['lad']: S[q[0]+lo,q[1]+4,q[2]+4]=False; LD[q[0]+lo,q[1]+4,q[2]+4]=True
st,seen=reach(S,[(g+1,0,0)],lad=LD); un=st&~seen; un[0]=False; roof=np.cumsum(S[::-1],0)[::-1]-S; un&=roof>0
lab,n=nd.label(un,np.ones((3,3,3))); sz=np.bincount(lab.ravel()); 
for c in np.argsort(-sz)[1:9]:
    w=np.argwhere(lab==c); print(sz[c],'rows',w[:,0].min()-lo,w[:,0].max()-lo,'z',w[:,1].min()-4,w[:,1].max()-4,'x',w[:,2].min()-4,w[:,2].max()-4)
print(sorted({(q[1],q[2]) for q in r['lad']}))
h=20
for z in range(0,71,2): print(''.join('#' if S[h+lo,z+4,x+4] else ('o' if seen[h+lo,z+4,x+4] else ('u' if st[h+lo,z+4,x+4] else '.')) for x in range(0,71,1)))
