import json,re
rows=json.load(open('rows.json'))
note9_keep="""quark:elder_prismarine:1 railcraft:infernal:2 railcraft:signal_lamp:0 openblocks:sponge:0 backpack:stick:1 quark:world_stone_bricks:4 quark:world_stone_bricks:2 quark:world_stone_bricks:1 bibliocraft:label:0 botania:spark:0 tconstruct:materials:15 minecraft:iron_trapdoor:0 openblocks:generic:9 openblocks:generic:11 openblocks:generic:10 openblocks:generic:7 openblocks:generic:6 simplyjetpacks:metaitemmods:0 simplyjetpacks:metaitemmods:1 redstonearsenal:material:192 soulshardsrespawn:materials:1 minecraft:sea_lantern:0 bibliocraft:maptool:0 quark:stone_marble_bricks_slab:0 extrautils2:glasscutter:0 minecraft:oak_stairs:0 dimdoors:quartz_door:0 dimdoors:gold_door:0 playerplates:obsidian_plate:0 galacticraftcore:basic_block_core:3 railcraft:granite:1""".split()
modall=set('weaponmod asr balkonsexpansion hexxitgear legendgear harkenscythe natura nyx netherex atum aether_legacy twilightforest redwoods traverse oe reforged dungeontactics growthcraft_bamboo growthcraft growthcraft_milk growthcraft_bees soulshardsrespawn cfm animania'.split())
def bad(r):
    i,n,m,rec=r[1],r[2],r[3],r[6]
    p=i.split(':',1)[1]
    if m in modall: return 'mod'
    if m=='thermalfoundation' and re.match(r'(tool\.(?!(shield)?$)|armor\.|horse_armor)',p): return 'tf tool'
    if m=='thermalfoundation' and 'Shield' in n: return 'tf tool'
    if m=='minecraft' and re.match(r'(wooden|stone|golden)_(sword|pickaxe|axe|shovel|hoe|helmet|chestplate|leggings|boots)',p): return 'van tool'
    if m=='minecraft' and re.search('(spruce|birch|jungle|acacia|dark_oak)',p): return 'wood'
    if m=='ic2' and re.search(r'bronze(helmet|chestplate|legs|leggings|boots|axe|sword|pickaxe|hoe|spade|shield)',p): return 'tool'
    if m.startswith('galacticraft') and re.search(r'(desh|titanium|steel)_(pickaxe|axe|sword|hoe|shovel|spade|helmet|chestplate|leggings|boots)',p): return 'tool'
    if m=='railcraft' and re.search(r'^(armor_(?!goggles|overalls)|tool_(shovel|hoe|axe|shears|sword|pickaxe)_)',p): return 'tool'
    if m=='botania' and re.search(r'(manasteel|elementium)(helm|chest|legs|boots|sword|pick|axe|shovel|shears|hoe)|livingwoodbow|glasspick|crystalbow|manaweave|sparkupgrade|petal|dye|reveal',p): return 'tool'
    if m=='extrautils2' and re.search(r'sickle|fireaxe|compoundbow|decorativesolidwood|wateringcan',p): return 'tool'
    if m=='appliedenergistics2' and re.search(r'quartz_(axe|hoe|pickaxe|spade|sword)|charged_staff',p): return 'tool'
    if m=='xreliquary': return 'junk'
    if m=='ic2c_extras' and ('smalldust' in p or p.startswith('neardepleted')): return 'smalldust'
    if m=='enderio' and re.search(r'decoration block',n): return 'eio deco'
    if m=='alchemistry' and 'alchemistry:' in rec: return 'needs element'
    if m=='tconstruct' and 'slime_boots' in p: return 'junk'
    if i in ('ic2:itemcondensators:0','ic2:itemcondensators:1','ic2:itemreflectors:2','ic2:itemmisc:454','ic2:itemmisc:500','railcraft:creosote_block:0','railcraft:creosote_slab:0','railcraft:routing_ticket:0','railcraft:routing_ticket_gold:0','railcraft:firestone_refined:4999','railcraft:circuit:0','railcraft:circuit:1','railcraft:circuit:2','ic2:itemheatstorage:1','computercraft:command_computer:0','computercraft:computer:16384','zerocore:debugtool:0','avaritia:record_fragment:0','minecraft:leather:0','minecraft:mossy_cobblestone:0','structurize:blockcactusplank:0','structurize:blockcactusslab_half:0','quark:root_dye:2','futuremc:dye:0','botania:manaresource:11','ftbquests:book:0'): return 'bad'
    if 'Command' in n or 'DEPRECATED' in n: return 'bad'
    if re.search(r'full:\d+$|oil_canister_partial',i): return 'bad dmg'
    if 'Fir Wood' in rec or 'Fir Wood' in n: return 'fir'
    return None
if __name__=='__main__':
    import collections
    c=collections.Counter(); keep=[]
    for r in rows:
        b=bad(r)
        if b: c[b]+=1
        else: keep.append(r)
    print(c,sum(c.values()),len(keep),sum(1 for r in keep if r[4]=='M'),len(note9_keep))
    q=[r for r in keep if '(meta' in r[2] or '(meta' in r[6]]
    print(len(q)); 
    for r in q: print(r[1],r[2],r[6][:140])
