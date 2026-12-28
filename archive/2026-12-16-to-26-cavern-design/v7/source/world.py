import pickle, numpy as np
_w=np.load('/home/user/cavern/v7/w.npz'); ID=_w['ID']; ME=_w['ME']
ids,TE=pickle.load(open('/home/user/cavern/v7/w.pkl','rb'))
name=np.array([ids.get(i,'?') for i in range(max(ids)+1)],dtype=object)
def lut(pred):
    L=np.zeros((ID.max()+1,16),bool)
    for a in np.unique(ID):
        n=ids.get(int(a),'?')
        for m in range(16): L[a,m]=pred(n,m)
    return L[ID,ME]
AIRN={'minecraft:air'}
PLANTS=('minecraft:brown_mushroom','minecraft:red_mushroom','minecraft:tallgrass','quark:roots','quark:roots_blue_flower','quark:roots_white_flower','quark:roots_black_flower','quark:glowshroom','minecraft:deadbush','minecraft:vine','minecraft:snow_layer','minecraft:double_plant','minecraft:yellow_flower','minecraft:red_flower')
AIR=lut(lambda n,m:n in AIRN)
SOFT=lut(lambda n,m:n in PLANTS or 'mushroom_block' in n or n=='minecraft:mycelium' or n.startswith('dungeontactics:mushroom') or 'speleothem' in n)
TORCH=lut(lambda n,m:n=='minecraft:torch')
WATER=lut(lambda n,m:n in('minecraft:water','minecraft:flowing_water'))
FLUID=lut(lambda n,m:'fluid' in n and 'ore_fluid' not in n or n in('minecraft:water','minecraft:lava','minecraft:flowing_water','minecraft:flowing_lava'))
BASALT=lut(lambda n,m:n=='quark:basalt' and m==1)
NATN={'minecraft:stone','minecraft:dirt','minecraft:grass','minecraft:gravel','minecraft:sand','minecraft:bedrock','minecraft:clay','minecraft:sandstone','minecraft:coal_ore','minecraft:iron_ore','minecraft:gold_ore','minecraft:diamond_ore','minecraft:redstone_ore','minecraft:lapis_ore','minecraft:emerald_ore','minecraft:monster_egg','minecraft:obsidian','minecraft:lit_redstone_ore'}
NAT=lut(lambda n,m:n in NATN or 'ore' in n.split(':')[-1] and 'core' not in n or n in('railcraft:abyssal_stone','railcraft:quarried_stone','quark:limestone','quark:marble','quark:basalt','quark:crystal','quark:glowcelium','nyx:meteorite_rock') and not (n=='quark:basalt' and m==1) or (n=='chisel:marble2' and m==15) or (n=='chisel:limestone2' and m==15) or n.startswith('ic2:blockmetal') or (n=='quark:basalt' and m==0) or n.startswith('galacticraftcore:basic_block_core') and m in(5,6,7,8))
OTHER=~(AIR|SOFT|TORCH|FLUID|BASALT|NAT)
