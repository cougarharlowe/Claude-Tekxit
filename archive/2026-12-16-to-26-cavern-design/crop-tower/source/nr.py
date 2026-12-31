"""Cougar, Dec 30 06:15 UTC: no rock inside the borders, except the reactor pool and the main curved cavern wall."""
from clear import *
import pickle
exec(open('rk3.py').read().split("A=(nat|mu)")[0].split("from clear import *")[1])
u=lambda a:lut[(int(WID[a]),int(WM[a]))]
A=nat|mu
pw=wat&(XX<=256)&(ZZ>=270)&(YY<=63)
curve=nat&(XX<=254)&(ZZ<=262)&(YY>=62)
poolrim=nat&nd.binary_dilation(pw,np.ones((7,7,7),bool))&(YY<=63)
poolwall=nat&(XX<=258)&(ZZ>=276)&(ZZ<=291)&(YY>=63)&(XX<=256)
soil2=(nat&mask(lambda n,m:n in('minecraft:dirt','minecraft:grass','minecraft:clay'))&(XX>=256)&(XX<=282)&(ZZ>=259)&(ZZ<=291)&(YY>=62)&(YY<=66))
if __name__=='__main__':
    print('curve',curve.sum(),'rim',poolrim.sum(),'wall',poolwall.sum(),'soil',soil2.sum())
    G=A&~curve&~poolrim&~poolwall&~soil2; print('goes',G.sum(),'of all',A.sum())
    s62=slab&G
    up=lambda m,k=1:np.concatenate([m[k:],np.zeros_like(m[:k])])
    for y in (61,62):
        t=s62&(YY==y); print('slab',y,t.sum(),'design',(t&dv).sum(),'above',Counter(u((a+1,b,c))[0] for a,b,c in np.argwhere(t)).most_common(12),'below',Counter(u((a-1,b,c))[0] for a,b,c in np.argwhere(t)).most_common(6))
    h=hall&G; print('hall',h.sum(),'design',(h&dv).sum(),Counter(Q['pal'][v] for v in V[h&dv]),'above',Counter(u((a+1,b,c))[0] for a,b,c in np.argwhere(h)).most_common(6))
    d=deck&G; print('deck',d.sum(),Counter(Q['pal'][v]+'/'+Q['plans'][p] for v,p in zip(V[d],P[d])))
    # things that need the rock: anything standing on / hanging at it which isn't a full block
    dep=mask(lambda n,m:any(k in n for k in('torch','redstone_wire','repeater','comparator','lever','button','sign','ladder','rail','door','sapling','vine','carpet','flower','plate','tallgrass','roots','crop','reeds','snow_layer','bed','tripwire','item_frame','lantern','chandelier')))
    c=Counter()
    for a,b,e in np.argwhere(G):
        for da,db,de,t in((1,0,0,'up'),(0,0,1,'side'),(0,0,-1,'side'),(0,1,0,'side'),(0,-1,0,'side'),(-1,0,0,'down')):
            q=(a+da,b+db,e+de)
            if dep[q] : c[(t,)+u(q)]+=1
    print(c.most_common(60))
    ow=wat&~pw; leak=np.zeros_like(G)
    leak|=up(ow)|np.roll(ow,1,1)|np.roll(ow,-1,1)|np.roll(ow,1,2)|np.roll(ow,-1,2); leak&=G
    print('leak',[(int(b[2])+int(WO[0]),int(b[0])+int(WO[1]),int(b[1])+int(WO[2]),u(tuple(b))) for b in np.argwhere(leak)])
    pl=np.zeros_like(G); pl|=up(pw)|np.roll(pw,1,1)|np.roll(pw,-1,1)|np.roll(pw,1,2)|np.roll(pw,-1,2); print('pool touching and going',(pl&G).sum())
    wr=mask(lambda n,m:n=='minecraft:redstone_wire'); print('wire on',[(int(b[2])+int(WO[0]),int(b[0])+int(WO[1]),int(b[1])+int(WO[2])) for b in np.argwhere(up(wr)&G)])
    print('sapling on',Counter(u(tuple(b))[0]+str(b[0]+WO[1]) for b in np.argwhere(up(mask(lambda n,m:n=='minecraft:sapling'))&G)))
