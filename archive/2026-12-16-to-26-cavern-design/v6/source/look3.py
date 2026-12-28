from base import *
from carry import carried
from collections import Counter
for n,t,c in carried():
    P=np.array(list(c)); print(n,t,len(c),P.min(0),P.max(0),Counter(k for k,_ in c.values()).most_common(6))
    ys=sorted(set(P[:,1])); print('  ',[(int(y),P[P[:,1]==y][:,0].min(),P[P[:,1]==y][:,0].max(),P[P[:,1]==y][:,2].min(),P[P[:,1]==y][:,2].max()) for y in ys[::3]])
def ch(y,z,x):
    q=str(W.name[W.ID[y,z,x]]); 
    if q=='minecraft:air': return '.'
    s=q.split(':')[1]
    return {'stone':'s','dirt':'d','water':'~','basalt':'b','world_stone_bricks':'W','glass':'G','block_painted_stone':'P','marble':'M','marble1':'M','marble2':'m','limestone2':'m','duct_0':'0','duct_16':'1','duct_32':'2','pipe_holder':'p','torch':'t','leaves':'L','blockrubwood':'R','sapling':'j','blockrubsapling':'j','stonebrick2':'B','brown_mushroom':',','tree_fluid_extractor':'X','blockcable':'c','gravel':'s','grass':'s','brown_mushroom_block':'%','log':'l'}.get(s,'?')
for y in (56,59,61,62,63,66,69):
    print('y',y,'x 246..294'); 
    for z in range(250,302): print(z,''.join(ch(y,z,x) for x in range(244,296)))
