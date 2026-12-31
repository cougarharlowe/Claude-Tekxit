from view import *
from collections import Counter
m=np.isin(P,[i for i,n in enumerate(pl) if n.startswith(('outer','crop-tower','grassoline'))])&(V>0)
REN={'Polished basalt':'Cobble painted as basalt','Sea lantern':'Glowstone painted as sea lantern','Light blue glass':'Light blue stained glass','Lime glass':'Lime stained glass','Oak leaves (placed)':'Oak leaves','Birch leaves (placed)':'Birch leaves','Spruce leaves (placed)':'Spruce leaves','Copper cable (low voltage)':'Copper cable','Tank: biocrude':'Portable tank','Tank: grassoline':'Portable tank','Tank: water':'Portable tank','Marble dent (path lining)':'Marble dent'}
c=Counter()
for i,n in zip(*np.unique(V[m],return_counts=True)):
    k=pal[i]; nm,mt,_,kd,t=info[k][:5]
    if k.startswith('c_') or k in('sticks','water','air','dirt','grass','farm','ssand','lilypad') or kd in (4,5): continue
    c[REN.get(t,t)]+=int(n)
import html
M=''.join(f'<li><span>{html.escape(k)}</span><b>{v:,}</b></li>' for k,v in c.most_common())
s=open('tpl.html').read().replace('@@BODY@@',open('body.html').read().replace('@@MATS@@',M)); open('../web/index.html','w').write(s); print(c.most_common())
if __name__=='__main__' and len(sys.argv)>1:
    B=(236,302,226,303,40,92); A=('outer','crop-tower','grassoline','arboretum')
    N=lambda f=lambda k:True: cells({k:v for k,v in wcells(246,292,57,76,234,297,lambda n:n not in('minecraft:stone','minecraft:dirt','minecraft:gravel','minecraft:grass','minecraft:water','minecraft:flowing_water') and 'mushroom' not in n and 'ore' not in n and n not in('ic2:blockmetal','galacticraftcore:basic_block_core','chisel:marble2','chisel:limestone2','appliedenergistics2:sky_stone_block')).items() if V[k[1]-10,k[2]-76,k[0]-26]==0 and f(k)})
    G=[grp(A,None,B),grp(('floor-1','floor-2'),None,B),N(),grp(A,lambda x,y,z:x<=269,B),grp(('floor-1','floor-2'),lambda x,y,z:x<=269,B),N(lambda k:k[0]<=269),grp(A,lambda x,y,z:(y<=55)&(z<=256),B),grp(A,lambda x,y,z:(y<=51)&(z>=256),B),grp(('floor-3','building-21'),None,(236,302,226,303,17,43))]
    Z=lambda s,p,a,f,i:dict(size=[1500,1000],show=s,pos=p,at=a,fov=f,lc=[269,58,264],lr=62,out=f'/tmp/{i}.png')
    S=[Z([0,1,2],[345,92,196],[269,57,264],27,'out'),Z([3,4,5],[392,78,262],[269,59,266],22,'cut'),Z([6],[269,94,206],[269,53,247],30,'feed'),Z([7],[318,88,316],[271,45,275],26,'gras'),Z([0,1,2,8],[272.5,47,292.2],[272,48.4,262],72,'room')]
    shoot(G,S,'pw',0x141b20)
    for i in('out','cut','feed','gras','room'): Image.open(f'/tmp/{i}.png').convert('RGB').save(f'../web/img/{i}.webp',quality=84)
    I_=[Image.open(f'/tmp/{i}.png').convert('RGB').resize((750,500)) for i in('out','cut','feed','gras','room')]; o=Image.new('RGB',(1500,1500)); [o.paste(im,((i%2)*750,(i//2)*500)) for i,im in enumerate(I_)]; o.save('pw.jpg',quality=85)
