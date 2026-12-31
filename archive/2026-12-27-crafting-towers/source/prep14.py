import json,re,collections
W='/home/user/work/t412/'
pre=json.load(open(W+'pre2.json'));B,Ex=pre['B'],pre['E'];lay=json.load(open(W+'lay412.json'))
idn={x['id']:x['n'] for x in B.values()}
H={'ic2c_extras:iridiumshard:1':'Iridium Shard','ic2c_extras:uranium238:0':'Uranium 238','ic2c_extras:plutoniumtinydust:0':'Tiny Pile of Plutonium','ic2c_extras:denseironplate:0':'Dense Iron Plate','ic2c_extras:coil:0':'Coil','ic2c_extras:refinedironcasing:0':'Refined Iron Casing','ic2c_extras:heatconductor:0':'Heat Conductor','ic2c_extras:steelcasing:0':'Steel Casing','ic2c_extras:leadcasing:0':'Lead Casing','ic2c_extras:emptyfuelrod:0':'Empty Fuel Rod','ic2c_extras:obsidiansmalldust:0':'Small Pile of Obsidian Dust','ic2c_extras:stonedust:0':'Stone Dust','ic2c_extras:diamonddust:0':'Diamond Dust','ic2c_extras:uranium235tinydust:0':'Tiny Pile of Uranium 235','packagedauto:package_component:0':'Package Component','packagedauto:me_package_component:0':'ME Package Component','packagedauto:distributor_marker:0':'Distributor Marker','packagedauto:proxy_marker:0':'Proxy Marker','contenttweaker:hyperalloy_ingot:0':'Hyperalloy Ingot','contenttweaker:omnium_ingot:0':'Omnium Ingot','contenttweaker:stellar_circuit:0':'Stellar Circuit','contenttweaker:micro_miner_t9:0':'Micro Miner Mk9','turtlelens:lens:0':'Turtle Lens','openblocks:generic:9 (OpenBlocks part)':'Assistant Base','openblocks:generic:10':'Unprepared Stencil','openblocks:generic:11':'Sketching Pencil','Battery (meta 100?)':'empty Battery','Heavy Oxygen Tank (meta 2700?)':'empty Heavy Oxygen Tank','Medium Oxygen Tank (meta 1800?)':'empty Medium Oxygen Tank','Bow (meta 349?)':'Bow','Illumar0':'White Illumar','Bundled Cable (projectred-transmission:wire:17)':'Bundled Cable'}
GV={'advancedelectricjetpack':'Advanced Electric Jetpack','engineboost':'Engine Booster','advancedlappack':'Advanced Lappack','ultimatelappack':'Ultimate Lappack','advancednanochestplate':'Advanced NanoChestplate','advancednuclearnanochestplate':'Advanced Nuclear NanoChestplate','superconductor':'Superconductor','coolingcore':'Cooling Core','gravitationengine':'Gravitation Engine','advanceddrill':'Advanced Drill','vajracore':'Vajra Core','advancedchainsaw':'Advanced Chainsaw','magnetron':'Magnetron','orewashingplant':'Ore Washing Plant','impellerizedroller':'Impellerized Roller','liquescentextruder':'Liquescent Extruder','roller':'Roller','extruder':'Extruder'}
def ing(n):
    if n in H: return H[n]
    if n in idn: return idn[n]
    m=re.match(r'^[a-z0-9_-]+:([a-z0-9_]+):\d+$',n)
    if not m: return n
    k=m.group(1)
    if k in GV: return GV[k]
    k2=re.sub(r'^(reenriched|single|double|quad)(uranium|plutonium|thorium|mox)(\d*)cell$',lambda q:f"{'Re-enriched' if q[1]=='reenriched' else q[1].title()} {'MOX' if q[2]=='mox' else q[2].title()} {q[3]} Cell".replace('  ',' '),k)
    if k2!=k: return k2
    print('RAW',n);return k.replace('_',' ').title()
W1=[(r'(Logic|Calculation|Engineering) Processor','processors'),(r'^(Steel|Compressed Steel|Steel Ingot|Steel Plate|Steel Gear)','steel'),(r'^Industrial Machine Chassis','industrial machine chassis'),(r'^Conduit Binder$','conduit binder'),(r'^Pulsating Iron','pulsating iron'),(r'^Conductive Iron','conductive iron'),(r'^Redstone Alloy','redstone alloy'),(r'^Vibrant Alloy','vibrant alloy'),(r'^Energetic Alloy','energetic alloy'),(r'^Electrical Steel','electrical steel'),(r'^Soularium','soularium'),(r'^Lumium','lumium'),(r'^Constantan','constantan'),(r'^Enderium','enderium'),(r'^Machine Frame$','machine frame'),(r'Wafer$','wafers'),(r'^Compressed (?!Steel)','compressed metals'),(r'^Dense .*Plate','dense plates'),(r'^Seared Brick','seared bricks'),(r'^Refined Iron','refined iron'),(r'^(Manasteel|Terrasteel|Elementium|Livingrock|Livingwood|Mana Pearl|Pixie Dust|Dragonstone|Mana Diamond)','Botania parts'),(r'^Draconium','draconium'),(r'^Dark Steel','dark steel'),(r'^End Steel','end steel'),(r'^Signalum','signalum'),(r'^Plastic$','plastic'),(r'^Water Bucket$','water buckets or cells'),(r'^Creosote|^Creosote','creosote')]
GM={'IC2a':'IC2','IC2b':'IC2','EC2':'EC','MISC':'OTH'}
T=[];ix={}
for k,x in B.items():
    ps=[]
    for t in x['rec'].split(' + '):
        m=re.match(r'^(\d+) (.*)$',t.strip());ps.append((m.group(1),ing(m.group(2))) if m else (None,ing(t.strip())))
    note=' + '.join(f'{a} {b}' if a else b for a,b in ps)+(f" makes {x['k']}" if x['k']>1 else '')
    w=[]
    for a,b in ps:
        for r,v in W1:
            if re.search(r,b) and v not in w: w.append(v)
    ix[x['n']]=len(T);T.append([GM.get(x['g'],x['g']),x['n'],x['u'],note,', '.join(w)])
L={k:[ix.get(n,n) for n in a] for k,a in lay.items()}
json.dump({'T':T,'L':L,'E':{n:e['u'] for n,e in Ex.items()}},open('/home/user/work/t14.json','w'),ensure_ascii=False,separators=(',',':'))
print(len(T),collections.Counter(w for t in T for w in t[4].split(', ') if w).most_common())
print([t for t in T if t[1] in('Null','Plate')], [x for x in B.values() if x['n']=='Null'])
used=collections.Counter(n for a in lay.values() for n in a);print(sum(used.values()),len(used),[t[1] for t in T if t[1] not in used])
print('M not twice',[t[1] for t in T if t[2]=='M' and used[t[1]]!=2],'L not once',[t[1] for t in T if t[2]=='L' and used[t[1]]!=1])
