import json,re,html
rows=json.load(open('rows.json'))
import importlib.util
old={}
# old row numbers: notes order, rows 1..1990
for i,r in enumerate(rows,1): old[i]=dict(id=r[1],n=html.unescape(r[2]),m=r[3],u=r[4],k=int(r[5].split()[-1]),rec=html.unescape(r[6]),tier=r[7] if len(r)>7 else '')
# note 9 rows 1991-2120, only the kept ones typed from the note
N9={1991:'quark:elder_prismarine:1|Elder Prismarine Bricks|4|9 Elder Prismarine',1996:'railcraft:infernal:2|Polished Infernal Stone|2|2 Soul Sand + 2 Nether Brick',2005:'galacticraftcore:basic_block_core:3|Tin Decoration Block|4|4 Stone + 1 Compressed Tin',2010:'railcraft:signal_lamp:0|Signal Lamp|1|3 Glass Pane + 1 Lime Pigment + 1 Yellow Pigment + 1 Glowstone Dust + 1 Red Pigment + 1 Redstone',
2020:'openblocks:sponge:0|Sponge|1|1 White Wool + 1 Slimeball',2021:'openblocks:generic:7|Map Memory Module|1|3 Redstone + 3 Gold Nugget',2022:'backpack:stick:1|Iron Stick|2|2 Iron Ingot',
2031:'quark:world_stone_bricks:4|Marble Bricks|4|4 Polished Marble',2032:'quark:world_stone_bricks:2|Andesite Bricks|4|4 Polished Andesite',2033:'quark:world_stone_bricks:1|Diorite Bricks|4|4 Polished Diorite',
2040:'bibliocraft:label:0|Oak Wood Label|1|6 Oak Wood Slab',2044:'botania:spark:0|Spark|1|2 Red Shimmering Mushroom + 2 Blaze Powder + 1 Gold Nugget',2054:'tconstruct:materials:15|Silky Cloth|1|8 String + 1 Gold Ingot',
2058:'minecraft:iron_trapdoor:0|Iron Trapdoor|1|4 Iron Ingot',2059:"openblocks:generic:11|Sketching Pencil|1|2 Stick + 1 Charcoal",2060:"openblocks:generic:9|Assistant's base|1|4 Iron Ingot + 1 Ender Pearl + 1 Redstone",2061:'simplyjetpacks:metaitemmods:0|Iron Thruster|1|5 Iron Ingot + 1 Furnace + 1 Blaze Powder',2062:'simplyjetpacks:metaitemmods:1|Gold Thruster|1|5 Gold Ingot + 1 Furnace + 1 Blaze Powder',
2070:'redstonearsenal:material:192|Obsidian Rod|1|2 Pulverized Obsidian + 1 Blaze Powder',2080:'soulshardsrespawn:materials:1|Corrupted Essence|1|2 Obsidian + 1 Lapis Lazuli + 1 Redstone',2086:'railcraft:granite:1|Granite Brick|4|4 Polished Granite',2090:'minecraft:sea_lantern:0|Sea Lantern|1|5 Prismarine Crystals + 4 Prismarine Shard',2094:'bibliocraft:maptool:0|Drafting Compass|1|3 Iron Ingot + 2 Stick',2096:'quark:stone_marble_bricks_slab:0|Marble Brick Slab|6|3 Marble Bricks',
2100:'openblocks:generic:10|Unprepared Stencil|1|4 Paper + 1 Iron Ingot',2101:'extrautils2:glasscutter:0|Glass Cutter|1|3 Iron Ingot + 1 Stick',2102:'minecraft:oak_stairs:0|Oak Wood Stairs|8|6 Oak Wood Planks',2104:'dimdoors:quartz_door:0|Quartz Door|1|6 Nether Quartz',2111:'openblocks:generic:6|Map Controller Module|1|4 Redstone + 1 Gold Ingot',2117:'playerplates:obsidian_plate:0|Obsidian Pressure Plate|1|2 Obsidian',2120:'dimdoors:gold_door:0|Golden Door|1|6 Gold Ingot'}
for k,v in N9.items():
    a,b,c,d=v.split('|'); old[k]=dict(id=a,n=b,m=a.split(':')[0],u='L',k=int(c),rec=d,tier='')
F={}
n0=open('r2n0.txt').read()
mp=[l for l in n0.split('\n') if l.startswith('1-25=')][0]
for t in mp.split('; '):
    a,b=t.split('='); a=[int(x) for x in a.split('-')]; b=[int(x) for x in b.split('-')]
    a+=a[:1] if len(a)==1 else []; b+=b[:1] if len(b)==1 else []
    assert a[1]-a[0]==b[1]-b[0],t
    for i in range(a[1]-a[0]+1):
        F[a[0]+i]=dict(old[b[0]+i],old=b[0]+i)
ren=[l for l in n0.split('\n') if l.startswith('14|14|')][0]
for t in ren.split('; '):
    a,b,c=t.split('|'); assert F[int(a)]['old']==int(b); F[int(a)]['n']=c
print('kept',len(F),sum(1 for x in F.values() if x['u']=='M'))
def add(num,id,n,k,rec,u='L'):
    num=int(num); assert num not in F,num
    F[num]=dict(id=id,n=n,m=id.split(':')[0],u=u,k=int(k),rec=rec,tier='')
COL16=['White','Orange','Magenta','Light Blue','Yellow','Lime','Pink','Gray','Light Gray','Cyan','Purple','Blue','Brown','Green','Red','Black']
DYE=['Bone Meal','Orange Dye','Magenta Dye','Light Blue Dye','Dandelion Yellow','Lime Dye','Pink Dye','Gray Dye','Light Gray Dye','Cyan Dye','Purple Dye','Lapis Lazuli','Cocoa Beans','Cactus Green','Rose Red','Ink Sac']
handled=set()
simple=re.compile(r'^(\d+)\|([^|]+)\|([^|]+)\|(?:([ML])\|)?(?:makes )?(\d+)\|(.+)$')
left=[]
for k in '12345':
    for l in open(f'r2n{k}.txt').read().split('\n'):
        l=html.unescape(l.strip()); m=simple.match(l)
        if m: add(m[1],m[2],m[3],m[5],m[6],m[4] or 'L')
        elif re.match(r'^\d{4}',l) or '1851' in l or ' 1854' in l or '1652' in l or re.search(r'\b1[2-9]\d\d\b.*\b1[2-9]\d\d\b',l): left.append((k,l))
print(len(F),'groups',len(left))
# groups by hand
types=[('Glass',0),('Covered',20),('Smart',40),('Dense Covered',500),('Dense Smart',60)]
P={}  # part cables, number unknown: key 'p<meta>'
for t,b in types:
    for c in range(1,16): P[f'p{b+c}']=dict(id=f'appliedenergistics2:part:{b+c}',n=f'ME {t} Cable - {COL16[c]}',m='appliedenergistics2',u='L',k=8,rec=f'8 ME {t} Cable - Fluix + 1 {DYE[c]}',tier='')
for c in range(1,16): add(1329+c,f'minecraft:wool:{c}',COL16[c]+' Wool',1,f'1 {DYE[c]} + 1 White Wool','M')
def seq(start,metas,fid,fn,k,frec):
    for i,c in enumerate(metas): add(start+i,fid(c),fn(c),k,frec(c))
seq(1346,[13,14,15,0,11,12,6,10,2,7,8],lambda c:f'minecraft:stained_glass:{c}',lambda c:COL16[c]+' Stained Glass',8,lambda c:f'8 Glass + 1 {DYE[c]}')
seq(1359,[1,10,12,13,14,15,2,3,4,5,6,7,8,9],lambda c:f'minecraft:carpet:{c}',lambda c:COL16[c]+' Carpet',3,lambda c:f'2 {COL16[c]} Wool')
seq(1375,[0,1,13,10,11,12,15,2,3,4,5,6,7,8],lambda c:f'minecraft:stained_hardened_clay:{c}',lambda c:COL16[c]+' Terracotta',8,lambda c:f'8 Terracotta + 1 {DYE[c]}')
seq(1389,[1,10,11,12,13,14,15,2,3,4,6,7,8],lambda c:f'minecraft:stained_glass_pane:{c}',lambda c:COL16[c]+' Stained Glass Pane',16,lambda c:f'6 {COL16[c]} Stained Glass')
seq(1402,[0,1,10,11,12,13,14,15,2,3,4,5,6,7,8,9],lambda c:f'minecraft:concrete_powder:{c}',lambda c:COL16[c]+' Concrete Powder',8,lambda c:f'4 Sand + 4 Gravel + 1 {DYE[c]}')
for i,c in enumerate('Red, Lime, Yellow, Light Blue, Magenta, Orange, White, Green, Brown, Blue, Purple, Cyan, Light Gray, Gray, Pink'.split(', ')): add(1418+i,f'thermalfoundation:rockwool:{i+1}',c+' Rockwool',1,f'1 Black Rockwool + 1 {DYE[COL16.index(c)]}')
seq(1452,[1,10,11,12,13,14,15,2,3,4,5,6,7,8,9],lambda c:f'minecraft:bed:{c}',lambda c:COL16[c]+' Bed',1,lambda c:f'1 White Bed + 1 {DYE[c]}')
for i,t in enumerate('Black(0), Red(1), Lime(10), Yellow(11), Light Blue(12), Magenta(13), Orange(14), White(15), Green(2), Brown(3), Blue(4), Purple(5), Cyan(6), Light Gray(7), Gray(8), Pink(9)'.split(', ')):
    c,me=re.match(r'(.+)\((\d+)\)',t).groups(); add(1478+i,f'minecraft:banner:{me}',c+' Banner',1,f'6 {c} Wool + 1 Stick')
for i,s in enumerate(['Andesite','Diorite','Granite']): add(1517+i,f'quark:stone_{s.lower()}_bricks_slab:0',s+' Brick Slab',6,f'3 {s} Bricks')
def sh(num,id,base,ing,s): add(num,id,base+' '+{'slab':'Slab','stairs':'Stairs','wall':'Wall'}[s],{'slab':6,'stairs':8,'wall':6}[s],f"{3 if s=='slab' else 6} {ing}")
for i,s in enumerate(['slab','stairs','wall']): sh(1531+i,f'quark:prismarine_bricks_{s}:0','Prismarine Brick','Prismarine Bricks',s)
for i,s in enumerate(['slab','stairs']): sh(1534+i,f'quark:prismarine_dark_{s}:0','Dark Prismarine','Dark Prismarine',s)
sh(1536,'quark:prismarine_rough_wall:0','Prismarine','Prismarine','wall');sh(1537,'quark:prismarine_slab:0','Prismarine','Prismarine','slab');sh(1538,'quark:prismarine_stairs:0','Prismarine','Prismarine','stairs')
for i,s in enumerate(['slab','stairs']):
    sh(1541+i,f'quark:red_nether_brick_{s}:0','Red Nether Brick','Red Nether Brick',s); sh(1543+i,f'quark:red_sandstone_bricks_{s}:0','Red Sandstone Brick','Red Sandstone Bricks',s); sh(1547+i,f'quark:sandstone_bricks_{s}:0','Sandstone Brick','Sandstone Bricks',s)
t=[l for k,l in left if l.startswith('1551-1573')][0]
for num,nm in re.findall(r'(15[5-7]\d) ([A-Z][A-Za-z ]+?(?:Stairs|Wall|Slab))',t):
    mat=nm.split()[0]; s=nm.split()[-1].lower(); br=' Brick ' in nm
    sh(num,f"quark:stone_{mat.lower()}{'_bricks' if br else ''}_{s}:0",mat+(' Brick' if br else ''),mat+(' Bricks' if br else ''),s)
for i,s in enumerate(['slab','stairs','wall']): sh(1576+i,f'quark:stonebrick_mossy_{s}:0','Mossy Stone Brick','Mossy Stone Bricks',s)
for i,s in enumerate(['Granite','Diorite','Andesite','Basalt','Marble']): add(1580+i,f'quark:world_stone_carved:{i}',f'Chiseled {s} Bricks',1,f'2 {s} Brick Slab')
def blk(num,id,n,ing): add(num,id,n,1,'9 '+ing)
blk(1591,'avaritia:block_resource:0','Neutronium Block','Neutronium Ingot')
for i,s in enumerate(['Manasteel','Terrasteel','Elementium','Mana Diamond','Dragonstone']): blk(1592+i,f'botania:storage:{i}','Block of '+s,s+(' Ingot' if i<3 else ''))
blk(1597,'deepmoblearning:infused_ingot_block:0','Glitch Infused Block','Glitch Infused Ingot');blk(1598,'draconicevolution:draconium_block:0','Draconium Block','Draconium Ingot');blk(1599,'draconicevolution:draconic_block:0','Awakened Draconium Block','Awakened Draconium Ingot')
for num,me,s in [(1600,6,'Dark Steel'),(1601,5,'Pulsating Iron'),(1602,0,'Electrical Steel'),(1603,1,'Energetic Alloy'),(1604,2,'Vibrant Alloy'),(1605,3,'Redstone Alloy'),(1606,7,'Soularium'),(1607,8,'End Steel'),(1608,9,'Iron Alloy')]: blk(num,f'enderio:block_alloy:{me}',s+' Block',s+' Ingot')
blk(1609,'enderio:block_infinity:0','Infinity Dust Block','Grains of Infinity');blk(1610,'enderio:block_infinity:1','Compressed Infinity Dust Block','Infinity Dust Block');blk(1617,'enderio:block_infinity:2','Double Compressed Infinity Dust Block','Compressed Infinity Dust Block')
for num,me,s in [(1611,0,'Crude Steel'),(1612,1,'Crystalline Alloy'),(1613,2,'Melodic Alloy'),(1614,3,'Stellar Alloy'),(1615,5,'Energetic Silver'),(1616,6,'Vivid Alloy')]: blk(num,f'enderio:block_alloy_endergy:{me}',s+' Block',s+' Ingot')
for i,(s,g) in enumerate([('Block of Nether Stars','Nether Star'),('Crystaltine Block','Crystaltine Ingot'),('The Ultimate Block','The Ultimate Ingot'),('Ender Block','Ender Ingot'),('Block of Ender Stars','Ender Star'),('Enhanced Ender Block','Enhanced Ender Ingot')]): blk(1618+i,f'extendedcrafting:storage:{i+2}',s,g)
for i,s in enumerate(['Enchanted Metal','Demon Metal','Evil Infused Iron']): blk(1624+i,f'extrautils2:simpledecorative:{i}','Block of '+s,s+' Ingot')
blk(1627,'futuremc:netherite_block:0','Block of Netherite','Netherite Ingot');blk(1628,'ic2:blockmetal:10','Uranium Block','Refined Uranium Ingot');blk(1629,'ic2:blockmetal:12','Charcoal Block','Charcoal')
blk(1638,'railcraft:metal:8','Block of Zinc','Zinc Ingot');blk(1639,'railcraft:metal:9','Block of Brass','Brass Ingot');blk(1640,'railcraft:coke_block:0','Block of Coal Coke','Coal Coke')
blk(1643,'redstonearsenal:storage:0','Fluxed Electrum Block','Fluxed Electrum Ingot');blk(1644,'redstonearsenal:storage:1','Flux Crystal Block','Flux Crystal')
for i,(me,s) in enumerate([(0,'Cobalt'),(4,'Pigiron'),(1,'Ardite'),(2,'Manyullyn'),(5,'Aluminum Brass')]): blk(1645+i,f'tconstruct:metal:{me}','Block of '+s,s+' Ingot')
TF=[(1651,'storage:3','Lead'),(1652,'storage_alloy:3','Bronze'),(1653,'storage_alloy:7','Enderium'),(1654,'storage:0','Copper'),(1655,'storage:1','Tin'),(1656,'storage:2','Silver'),(1657,'storage:4','Aluminum'),(1658,'storage:5','Nickel'),(1659,'storage:6','Platinum'),(1660,'storage:7','Iridium'),(1661,'storage:8','Mana Infused Metal'),(1662,'storage_alloy:1','Electrum'),(1663,'storage_alloy:2','Invar'),(1664,'storage_alloy:4','Constantan'),(1665,'storage_alloy:5','Signalum'),(1666,'storage_alloy:6','Lumium')]
for a,b,c in TF: blk(a,'thermalfoundation:'+b,'Block of '+c,('Mana Infused' if 'Mana' in c else c)+' Ingot')
g={l[:20]:l for k,l in left if k=='4'}
t=[l for k,l in left if l.startswith('Vertical')]
t=t[0] if t else [l for l in open('r2n4.txt').read().split('\n') if l.strip().startswith('Vertical')][0]
for num,c,me in re.findall(r'(\d{4}) ([A-Z][A-Za-z ]+)\((\d+)\)',t): add(num,f'quark:vertical_stained_planks:{me}',f'Vertical {c} Stained Planks',3,f'3 {c} Stained Planks')
n4=[l.strip() for l in open('r2n4.txt').read().split('\n')]
t=[l for l in n4 if l.startswith('EnderIO ingots')][0]
for num,me,c in re.findall(r'(\d{4}) (?:enderio:item_alloy_endergy_ingot)?:(\d) ([A-Z][A-Za-z ]+?)(?: Ingot)?(?=[,;])',t): add(num,f'enderio:item_alloy_endergy_ingot:{me}',c+' Ingot',1,f'9 {c} Nugget')
add(1913,'enderio:block_alloy_endergy:4','Crystalline Pink Slime Block',1,'9 Crystalline Pink Slime Ingot')
TM={1:('Small','Modularium','Tiny'),2:('Normal','Invar Ingot','Small'),3:('Reinforced','Electrum Ingot','Normal'),4:('Big','Signalum Ingot','Reinforced'),5:('Huge','Enderium Ingot','Big'),6:('Ludicrous','Hyperalloy Ingot','Huge'),7:('Vacuum','Awakened Draconium Ingot','Ludicrous')}
def mm(num,kind,me,label,part):
    s,mt,pr=TM[me]
    if me==7 and 'energy' in kind: s='Ultimate'
    if me==2 and 'bus' in kind: pass
    add(num,f'modularmachinery:{kind}:{me}',f'{s} {label}',1,(f'3 Modularium + 2 Bucket + 1 Hopper + 1 Tiny {label}' if me==1 else f'4 {mt} + 2 {part} + 2 Modularium + 1 {pr} {label}'))
for num,me in [(1854,4),(1863,5),(1871,6),(2016,7)]: mm(num,'blockfluidinputhatch',me,'Fluid Input Hatch','Bucket')
for num,me in [(1880,1),(1889,2),(1898,3),(1907,4),(1916,5),(1923,6),(2022,7)]: mm(num,'blockfluidoutputhatch',me,'Fluid Output Hatch','Bucket')
for num,me in [(1932,2),(1941,3),(1950,4),(1959,5),(2027,6)]: mm(num,'blockinputbus',me,'Item Input','Oak Chest')
for num,me in [(1968,2),(1977,3),(1985,4),(1993,5),(2032,6)]: mm(num,'blockoutputbus',me,'Item Output','Oak Chest')
mm(2001,'blockenergyinputhatch',7,'Energy Input Hatch','Redstone Reception Coil');mm(2008,'blockenergyoutputhatch',7,'Energy Output Hatch','Redstone Transmission Coil')
t=[l for l in n4 if l.startswith('MineColonies huts')][0].split(': ',1)[1]
for num,bid,nm,mk,key in re.findall(r"(\d{4}) (blockhut\w+) ([A-Z][A-Za-z' ]+?)( makes 2)? \(([^)]+)\)",t):
    key=key if re.match(r'^\d',key) else '1 '+key; w=5 if re.match(r'^[23] ',key) else 7
    add(num,f'minecolonies:{bid}:0',nm,2 if mk else 1,f'{w} Oak Wood Planks + 1 Building Tool + {key}')
for num,p,nm in [(1856,'bloodstained','Blood Stained'),(1873,'frostbound','Frost Bound'),(1882,'jaded','Jaded'),(1891,'pearlized','Pearlized'),(1900,'quarried','Quarried')]: add(num,f'railcraft:{p}:0',nm+' Stone Paver',2,f'2 {nm} Paver Slab')
for num,p in [(1943,'Andesite'),(1986,'Diorite'),(2009,'Granite')]: add(num,f'railcraft:{p.lower()}:0',p+' Paver',4,f'4 {p} Brick')
for num,p,nm in [(1925,'abyssal','Abyssal Stone'),(1952,'andesite','Andesite'),(1961,'badlands','Badlands Stone'),(1970,'bleachedbone','Bleached Bone Stone'),(1978,'bloodstained','Blood Stained Stone'),(1994,'diorite','Diorite'),(2002,'frostbound','Frost Bound Stone'),(2017,'granite','Granite'),(2023,'infernal','Infernal Stone'),(2028,'jaded','Jaded Stone'),(2049,'nether','Nether Stone')]: add(num,f'railcraft:{p}:4','Etched '+nm,8,f'8 Polished {nm} + 1 Gunpowder')
for num,me,c in [(2031,1,'Orange'),(2036,10,'Purple'),(2040,11,'Blue'),(2044,12,'Brown'),(2048,13,'Green')]: add(num,f'projectred-illumination:lamp:{me}',c+' Lamp',1,f'6 Glass Pane + 2 {c} Illumar + 1 Redstone')
add(1853,'projectred-transmission:wire:8','Gray Insulated Wire',1,'1 Gray Dye + 1 White Insulated Wire');add(1862,'projectred-transmission:wire:9','Light Gray Insulated Wire',1,'1 Light Gray Dye + 1 White Insulated Wire')
for i,s in enumerate(['Granite','Diorite','Andesite','Basalt','Marble','Limestone','Jasper','Slate']): add(2136+2*i,f'quark:world_stone_pavement:{i}',s+' Pavement',9,'9 '+s)
miss=[i for i in range(1250,2193) if i not in F and not 1255<=i<=1329]
print(len(F)+len(P),'missing',miss)
json.dump(dict(F={str(k):v for k,v in F.items()},P=P),open('final_mine.json','w'),ensure_ascii=False)
