from view import *
BOX=(236,302,226,303,40,92)
mine=grp(('outer','crop-tower','grassoline','arboretum'),None,BOX)
decks=grp(('floor-1','floor-2'),None,BOX)
C=q['crop']
# the world as it stands: placed blocks only (loose rock and mushrooms are on the clearing list), minus what the design fills
def placed(n): return n not in('minecraft:stone','minecraft:dirt','minecraft:gravel','minecraft:grass','minecraft:water','minecraft:flowing_water') and 'mushroom' not in n and 'ore' not in n and n not in('ic2:blockmetal','galacticraftcore:basic_block_core','chisel:marble2','chisel:limestone2','appliedenergistics2:sky_stone_block')
w=wcells(246,292,57,76,234,297,placed)
his=pcells('view.pbs')
a={k:v for k,v in w.items() if V[k[1]-10,k[2]-76,k[0]-26]==0}; b={k:v for k,v in w.items() if k not in his}
soil={k:v for k,v in wcells(254,286,61,63,258,292,lambda n:n=='minecraft:dirt').items()}
a.update({k:v for k,v in soil.items() if V[k[1]-10,k[2]-76,k[0]-26]==0}); b.update(soil)
D7=dict(decks=decks); 
hd={k:v for k,v in wcells(238,300,44,44,228,302).items() if k not in his}; hd.update({k:v for k,v in wcells(238,300,53,53,228,302,placed).items() if k not in his})
G=dict(mine=mine,decks=decks,now=cells(a),his=cells(his),hisnow=cells(b),hisdeck=cells(hd))
json.dump(vp,open('/tmp/vp.json','w')) if 0 else None
open('/home/user/cavern/ao/web/data.js','w').write('const DATA='+json.dumps(dict(pal=vp,groups=G),separators=(',',':'))+';\n')
print({k:len(g['d']) for k,g in G.items()},len(vp))
