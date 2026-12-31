import json,re,collections
d=json.load(open('final_mine.json')); F=d['F']; P=d['P']
defp=json.load(open('defp.json')); names={p['n']:p for p in defp}
A={**F,**P}
COL16=['White','Orange','Magenta','Light Blue','Yellow','Lime','Pink','Gray','Light Gray','Cyan','Purple','Blue','Brown','Green','Red','Black']
FIX={'Wire/0':'White Insulated Wire (ProjectRed)','Wire Framed/0':'Framed White Wire','Module #2':'Module Scanner','Module':'Module Introspection','Neuralconnector':'Neural Connector','Neuralinterface':'Neural Interface',
'Moxfuel':'MOX Fuel','Plutoniumrtg':'Plutonium RTG','Orewashingplant':'Ore Washing Plant','Fluidcanningmachine':'Fluid Canning Machine','Thermalwasher':'Thermal Washer','Impellerizedroller':'Impellerized Roller','Liquescentextruder':'Liquescent Extruder','Autocraftingtable':'Auto Crafting Table (IC2)','Thermalcentrifuge':'Thermal Centrifuge','Metalbender':'Metal Bender','Advancedelectricjetpack':'Advanced Electric Jetpack','Engineboost':'Engine Boost','Advancedlappack':'Advanced Lappack','Morb (info.cofh.empty)':'Morb (empty)','Florb (info.cofh.empty)':'Florb (empty)','Magmatic Florb (info.cofh.empty)':'Magmatic Florb (empty)','Obsidiansmalldust':'Small Obsidian Dust','Stonedustblock':'Stone Dust Block','Machine2/0':'Block Breaker (ProjectRed)','Doubleenricheduraniumingot':'Double Enriched Uranium Ingot','Electricdisenchanter':'Electric Disenchanter','Energiumdust':'Energium Dust','Containmentbox':'Containment Box','Treetapper':'Tree Tapper','Reinforcedencasedcable':'Reinforced Encased Cable','Thermoelectricgenerator':'Thermoelectric Generator','Electricheatgenerator':'Electric Heat Generator','Advanceddrill':'Advanced Drill','Advancedchainsaw':'Advanced Chainsaw','Ultimatelappack':'Ultimate Lappack','Gravitationengine':'Gravitation Engine','Coolingcore':'Cooling Core','Gravisuit':'GraviSuit','Vajracore':'Vajra Core','Extruder':'Extruder (IC2)','Roller':'Roller (IC2)',
'Heavy Oxygen Tank (meta 2700?)':'Heavy Oxygen Tank','Medium Oxygen Tank (meta 1800?)':'Medium Oxygen Tank','CF Sprayer (meta 1601?)':'CF Sprayer','Ender Pouch (meta 1?)':'Ender Pouch','Single Solar Module (meta 15?)':'Dehydrated Apples','Single Solar Module (meta 16?)':'Dehydrated Carrots','Single Solar Module (meta 17?)':'Dehydrated Melons','Single Solar Module (meta 18?)':'Dehydrated Potatoes','Sealable HV Cable (meta 13?)':'Sealable ME Cable','Sealable HV Cable (meta 7?)':'Sealable Stone Item Pipe','Sealable HV Cable (meta 8?)':'Sealable Cobblestone Item Pipe','Sealable HV Cable (meta 9?)':'Sealable Stone Fluid Pipe','Sealable HV Cable (meta 10?)':'Sealable Cobblestone Fluid Pipe',
'Energy Sensor Card (meta 71?)':'Energy Sensor Card','Energy Sensor Kit (meta 15?)':'Energy Sensor Kit 2','Energy Sensor Kit (meta 70?)':'Energy Sensor Kit 3'}
def nm(v):
    n=v['n']
    m=re.match(r'rswires:insulated_wire:(\d+)',v['id'])
    if m: return COL16[int(m[1])]+' Insulated Wire (RS)'
    m=re.match(r'^(Single|Double|Quad)(uranium|plutonium|mox|thorium)(\d*)cell$',n,re.I)
    if m:
        e={'uranium':'Uranium','plutonium':'Plutonium','mox':'MOX','thorium':'Thorium'}[m[2].lower()]
        return f"{m[1].title()} {e}{' '+m[3] if m[3] else ''} Cell"
    m=re.match(r'^(Diamond|Uranium)dust$',n)
    if m: return m[1]+' Dust'
    return FIX.get(n,n)
ML={'minecraft':'Vanilla','enderio':'Ender IO','thermalfoundation':'Thermal','thermalexpansion':'Thermal','thermaldynamics':'Thermal','ic2':'IC2','ic2c_extras':'IC2','gravisuit':'IC2','advancedsolars':'IC2','extrautils2':'Extra Utilities','projectred-expansion':'ProjectRed','projectred-core':'ProjectRed','galacticraftcore':'Galacticraft','galacticraftplanets':'Galacticraft','buildcraftfactory':'BuildCraft','buildcraftcore':'BuildCraft','buildcraftsilicon':'BuildCraft','industrialforegoing':'Industrial Foregoing','quark':'Quark','openblocks':'OpenBlocks','railcraft':'Railcraft','futuremc':'Future MC','enderstorage':'Ender Storage','alchemistry':'Alchemistry','minecolonies':'MineColonies','packagedexcrafting':'Packaged','bibliocraft':'BiblioCraft','wrcbe':'Wireless Redstone','rswires':'RS Wires','draconicevolution':'Draconic','tconstruct':'Tinkers','energycontrol':'Energy Control'}
drop=set(map(str,[1,3,4,7,28,41,224,226,318,472,509,527,1034,1035,1036,1037,206,229,486,176,205,213,455,456,465,466,1433,1434,1671,1675,1687,1691,1703,1706,1718,1722,1733,1747,1821,1832,1842,1851,1860,1868,1877,1886,1895,1904,1795,1805,1826,1836,1847,1856,1873,1882,1891,1900,1740,1634,286]))
# star parts that the new list already has: planner name -> number
star={'Dark Steel Block':'1600','Pulsating Iron Block':'1601','Electrical Steel Block':'1602','End Steel Block':'1607','Weather Crystal':'1929','Diamond Lattice':'40','Resonant Upgrade Kit':'143','Record Fragment':'373','End Steel Chassis':'546'}
for k,v in A.items():
    if v['n']=='End Steel Bars': star['End Iron Bars']=k
    if v['n']=='Soul Attuned Dye Blend': star['Soul Machine Dye']=k
    if v['n']=='Enhanced Dye Blend': star['Enhanced Machine Dye']=k
    m=re.match(r'Micro Miner T(\d+)$',v['n'])
    if m and int(m[1])<10: star['Micro Miner Mk'+m[1]]=k
for a,b in star.items(): assert A[b],(a,b)
B={k:v for k,v in A.items() if k not in drop and k not in star.values()}
for v in B.values(): v['n']=nm(v)
c=collections.Counter(v['n'] for v in B.values())
for v in B.values():
    if (c[v['n']]>1 or v['n'] in names) : v['n0']=v['n']; v['n']=f"{v['n']} ({ML.get(v['m'],v['m'])})"
fixes={'minecraft:snow_layer:0':'Snow Layer','minecraft:snow:0':'Snow Block','bibliocraft:maptool:0':'Drafting Compass, small'}
for v in B.values():
    if v['id'] in fixes: v['n']=fixes[v['id']]
c=collections.Counter(v['n'] for v in B.values()); print('dup',[n for n,x in c.items() if x>1],[v['n'] for v in B.values() if v['n'] in names])
print(len(B),sum(1 for v in B.values() if v['u']=='M'),len(B)+sum(1 for v in B.values() if v['u']=='M'))
print([ (v['n'],v['id']) for v in B.values() if 'n0' in v])
json.dump(dict(B=B,star=star),open('sel.json','w'),ensure_ascii=False)
