import sys; sys.path[:0]=['/home/user/cavern/ao']
from scn import *
import pickle
from PIL import Image
q=pickle.load(open('/home/user/cavern/ao/v8/design.pkl','rb')); D=np.load('/home/user/cavern/ao/v8/design.npz'); V,P=D['V'],D['P']; pal=q['pal']; info=q['info']; pl=q['plans']
VM=np.zeros(len(pal),int); USED=set(np.unique(V[25:,150:228,205:280]).tolist())
for i,k in enumerate(pal[1:],1):
    if i in USED and k in info and info[k][3]!=-1:
        c=(tuple(info[k][2]),info[k][3])
        if c not in vi: vi[c]=len(vp); vp.append([list(c[0]),c[1]])
        VM[i]=vi[c]
def grp(pre,cut=None,box=(236,304,226,302,17,92)):
    m=np.isin(P,[i for i,n in enumerate(pl) if i and n.startswith(pre)])&(VM[V]>0); y,z,x=np.nonzero(m); x=x+26;y=y+10;z=z+76
    s=(x>=box[0])&(x<=box[1])&(z>=box[2])&(z<=box[3])&(y>=box[4])&(y<=box[5])
    if cut is not None: s&=cut(x,y,z)
    v=VM[V[y-10,z-76,x-26]]; a=np.stack([x,y,z,v],1)[s]
    return pack([tuple(map(int,t)) for t in a],vp)
def run(G,S,tag,w=2):
    G=[g for g in G]; ok=[i for i,g in enumerate(G) if g]; mp={i:j for j,i in enumerate(ok)}
    S=[dict(s,show=[mp[i] for i in s['show'] if i in mp]) for s in S]
    shoot([G[i] for i in ok],S,tag)
    I_=[Image.open(s['out']).convert('RGB') for s in S]; W,H=I_[0].size; o=Image.new('RGB',(W*w,H*(-(-len(I_)//w)))); [o.paste(im,((i%w)*W,(i//w)*H)) for i,im in enumerate(I_)]; o.save(f'{tag}.jpg',quality=86)
def sh(s,p,at,f,i,size=(1000,760),lc=(269,58,262)): return dict(size=list(size),show=s,pos=p,at=at,fov=f,lc=list(lc),lr=60,out=f'/tmp/v{i}.png')
