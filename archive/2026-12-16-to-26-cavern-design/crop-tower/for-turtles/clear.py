"""Which rock and mushrooms in the plan's box can go. Writes clear.npy (y,z,x mask) and csv."""
from cls import *
from collections import Counter
YY,ZZ,XX=np.mgrid[WO[1]:WO[1]+WID.shape[0],WO[2]:WO[2]+WID.shape[1],WO[0]:WO[0]+WID.shape[2]]
wat=mask(lambda n,m:n in('minecraft:water','minecraft:flowing_water','minecraft:lava','minecraft:flowing_lava'))
near=nd.binary_dilation(wat,np.ones((7,7,7),bool))
nat=BOX&NAT&~MUSH; mu=BOX&MUSH
farm=(XX>=254)&(XX<=283)&(ZZ>=259)&(ZZ<=291)
soil=nat&mask(lambda n,m:n in('minecraft:dirt','minecraft:grass','minecraft:clay'))&(XX>=256)&(XX<=282)&(ZZ>=259)&(ZZ<=291)&(YY>=62)&(YY<=66)
slab=nat&farm&(YY>=61)&(YY<=62)                       # the floor he walks on under the farm
deck=nat&(YY==44)                                     # floor 2's own deck cells: the platform job swaps those
hall=nat&(YY==61)&(mask(lambda n,m:n in('quark:world_stone_bricks','chisel:glass'))[np.r_[1:WID.shape[0],0]])  # one block under his hallway floor
fall=mask(lambda n,m:n in('minecraft:sand','minecraft:gravel'))
up_=lambda m:np.r_[m[1:],np.zeros_like(m[:1])]
loose=slab&(YY==61)&fall&~up_(fall); slab&=~loose             # gravel in the slab's lower row goes, or it would drop
tor=lambda b:mask(lambda n,m:n=='minecraft:torch' and m==b)
def sh(m,ax,d): return np.roll(m,d,ax)
hold=up_(mask(lambda n,m:n=='minecraft:torch' and m in(0,5) or n in('minecraft:redstone_wire','minecraft:sapling')))|sh(tor(1),2,-1)|sh(tor(2),2,1)|sh(tor(3),1,-1)|sh(tor(4),1,1)
keepf=slab|hall|soil; hold|=up_(fall&keepf)
hold&=nat&(YY>=54)
rest=nat&~soil&~slab&~deck&~hall&~hold
R={'near water':rest&near,'free':rest&~near}
if __name__=='__main__':
    print('nat',nat.sum(),'soil',soil.sum(),'slab',slab.sum(),'deck',deck.sum(),'hall',hall.sum(),{k:int(v.sum()) for k,v in R.items()},'hold',hold.sum(),'mush',mu.sum(),'mush near water',(mu&near).sum())
    f=R['free']
    print('per y',[(y,int(f[y-WO[1]].sum())) for y in range(44,77)])
    # what sits right on it
    up=np.zeros_like(f); up[1:]=f[:-1]; c=Counter()
    for y,z,x in np.argwhere(up&~NAT&~MUSH&~AIR&~f): c[lut[(int(WID[y,z,x]),int(WM[y,z,x]))]]+=1
    print('stands on it',c.most_common(30))
    fall=mask(lambda n,m:n in('minecraft:sand','minecraft:gravel')); print('gravel above y76',[(int(b)+WO[0],int(a)+WO[1],int(z)+WO[2]) for a,z,b in np.argwhere(up&fall&~f)][:20])
    t=77-WO[1]; a=np.argwhere(f[76-WO[1]]); print('y77 above y76 cut',Counter(lut[(int(WID[t,z,x]),int(WM[t,z,x]))] for z,x in a).most_common(8)); t+=1; print('y78',Counter(lut[(int(WID[t,z,x]),int(WM[t,z,x]))] for z,x in a).most_common(8))
    fr=f|(mu&~near); inn=(XX>=257)&(XX<=281)&(ZZ>=262)&(ZZ<=289)
    print('inside the farm by y',[(y,int((f&inn)[y-WO[1]].sum())) for y in range(57,77)])
    import csv
    for nme,m in (('clear-now',fr),('hold-near-water',R['near water']|(mu&near)),('hold-support',hold)):
        with open(nme+'.csv','w',newline='') as g:
            w=csv.writer(g); w.writerow(['x','y','z','block','meta'])
            for y,z,x in sorted(np.argwhere(m).tolist(),key=lambda t:(-t[0],t[1],t[2])): w.writerow([x+int(WO[0]),y+int(WO[1]),z+int(WO[2]),*lut[(int(WID[y,z,x]),int(WM[y,z,x]))]])
        print(nme,int(m.sum()))
    print('fluids near',Counter((int(x)+int(WO[0]))//8*8 for y,z,x in np.argwhere(wat&nd.binary_dilation(BOX,iterations=4))))
    np.save('clear.npy',f|(mu&~near))
