import sys, place
from place import *
def dbg(n,lvl,gx,gz,q=0):
    b=Lib(n);a=b.turned(q);s=solid_of(b,a);v=columns(s);foot=nd.binary_fill_holes(s.any(0));H,Zs,Xs=s.shape
    fl=lvl>9; y0=(lvl if fl else FL[lvl][0])-b.fl
    if not fl and b.fl>=0: v[b.fl]=False
    x=int(gx-Xs/2);z=int(gz-Zs/2);i,j,l=y0-Y0,z-Z0,x-X0
    out=[]
    def c(m):
        w=np.argwhere(m[i:i+H,j:j+Zs,l:l+Xs]&v); return len(w),[(int(k[2])+x,int(k[0])+y0,int(k[1])+z) for k in w[::max(1,len(w)//4)][:5]]
    print(b.name,q,(x,y0,z),'claim',0 if fl else int((claim[lvl][j:j+Zs,l:l+Xs]&foot).sum()),'size',s.shape)
    lv=np.zeros_like(block)
    for f,(y,r) in FL.items(): lv[y-Y0]|=(RR<=r)&(SH>13)
    st=np.zeros_like(block)
    for L in flights:
        for k in flights[L]:
            for (cx,cy,cz,*_) in k['cells']:
                for h in range(-1,4): st[cy+h-Y0,cz-Z0,cx-X0]=True
    for nme,m in(('te',te),('WF',WF),('water',real_water&(YY>=22)),('nearw',near_water),('plate',lv),('stairs',st),('hard',hard)): 
        k=c(m)
        if k[0]: print('   ',nme,k)
for t in [(9,2,184,276),(17,3,172,218,1),(30,4,158,322),(10,4,284,322),(27,5,174,200),(16,5,286,200),(14,5,116,222),(2,5,300,295),(23,5,224,425),(11,5,372,272,1),(8,5,352,350),(29,5,92,350),(5,5,142,136),(32,35,352,262)]: dbg(*t)
