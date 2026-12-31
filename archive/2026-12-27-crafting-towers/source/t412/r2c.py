import json,re
R="""2193|appliedenergistics2:part:420|ME Conversion Monitor|1|1 Formation Core + 1 ME Storage Monitor + 1 Annihilation Core
2194|appliedenergistics2:part:400|ME Storage Monitor|1|1 ME Level Emitter + 1 Illuminated Panel
2195|appliedenergistics2:part:341|ME Extended Processing Pattern Terminal|1|4 Calculation Processor + 2 ME Pattern Terminal + 1 ME Glass Cable - Fluix
2196|appliedenergistics2:part:522|ME Fluid Interface Configuration Terminal|1|1 ME Interface Terminal + 1 Bucket
2197|appliedenergistics2:material:58|Pattern Expansion Card|1|1 Advanced Card + 1 ME Interface
2198|appliedenergistics2:material:61|Sticky Card|1|1 Slimeball + 1 Basic Card
2199|ic2:itemmachinetool:0|Machine Tool|1|4 Advanced Circuit + 2 Carbon Plate + 1 Electric Wrench + 1 EU-Reader + 1 Redstone Comparator
2200|ic2:itemmetascanners:2|Ranged OD Scanner|1|1 Ranged OV Scanner + 1 Electronic Circuit
2201|ic2:itemmetascanners:4|Big Ranged OD Scanner|1|1 Big Ranged OV Scanner + 1 Electronic Circuit
2202|ic2:itemchargepadupgrade:0|Crystalizor Upgrade Kit|1|1 Electric Wrench + 1 Electronic Circuit + 1 MFE
2203|ic2:itemchargepadupgrade:1|MFS Unit Upgrade Kit|1|1 Wrench + 1 MFSU
2204|ic2:itemchargepadupgrade:2|Lapotronic Upgrade Kit|1|2 Advanced Circuit + 2 Carbon Plate + 1 Electric Wrench + 1 MFS Unit Upgrade Kit
2205|ic2:itemheatvent:21|Electric Reactor Heat Vent|1|2 Advanced Circuit + 1 Reactor Heat Vent + 1 RE-Battery
2206|ic2:itemheatvent:23|Electric Advanced Heat Vent|1|2 Advanced Circuit + 1 Advanced Heat Vent + 1 RE-Battery
2207|thermaldynamics:duct_0:7|Signalum Fluxduct (empty)|3|3 Redstone Energy Fluxduct (empty) + 3 Redstone + 1 Signalum Ingot
2208|thermaldynamics:duct_0:8|Resonant Fluxduct (empty)|3|3 Signalum Fluxduct (empty) + 3 Redstone + 1 Enderium Ingot
2209|thermaldynamics:duct_0:9|Cryo-Stabilized Fluxduct (empty)|1|4 Electrum Ingot + 4 Fused Quartz + 1 Resonant Fluxduct
2210|thermaldynamics:duct_32:5|Signalum-Plated Itemduct, opaque|3|3 Itemduct, opaque + 1 Signalum Ingot + 1 Electrum Ingot
2211|thermaldynamics:duct_32:7|Signalum-Plated Impulse Itemduct, opaque|3|3 Impulse Itemduct, opaque + 1 Signalum Ingot + 1 Electrum Ingot
2212|thermaldynamics:duct_16:5|Signalum-Plated Fluiduct, opaque|3|3 Hardened Fluiduct, opaque + 1 Signalum Ingot + 1 Electrum Ingot
2213|thermaldynamics:duct_16:7|Super-Laminar Fluiduct, opaque|1|4 Bronze Ingot + 4 Fused Quartz + 1 Hardened Fluiduct, opaque
2214|draconicevolution:entity_detector:1|Advanced Entity Detector|1|2 Block of Redstone + 2 Lapis Block + 2 Draconium Ingot + 1 Wither Skeleton Skull + 1 Diamond + 1 Entity Detector
2215|draconicevolution:draconium_capacitor:1|Draconic Flux Capacitor|1|4 Draconic Energy Core + 3 Awakened Draconium Block + 1 Awakened Core + 1 Wyvern Flux Capacitor
2216|draconicevolution:energy_crystal:6|Basic Wireless Energy Crystal|1|4 Draconic Core + 2 Particle Generator + 2 Eye of Ender + 1 Basic Energy Relay Crystal
2217|draconicevolution:energy_crystal:7|Wyvern Wireless Energy Crystal|1|4 Draconic Core + 2 Particle Generator + 2 Eye of Ender + 1 Wyvern Energy Relay Crystal
2218|draconicevolution:energy_crystal:8|Draconic Wireless Energy Crystal|1|4 Draconic Core + 2 Particle Generator + 2 Eye of Ender + 1 Draconic Energy Relay Crystal
2219|draconicevolution:reactor_part:3|Reactor Stabilizer Rotor Assembly|1|2 Inner Rotor + 2 Outer Rotor + 2 Awakened Draconium Ingot + 1 Awakened Core
2220|industrialforegoing:water_resources_collector:0|Resources Fisher|1|2 Plastic + 2 Bucket + 2 Iron Gear + 1 Fishing Rod + 1 Machine Case + 1 Redstone
2221|extendedcrafting:material:3|Black Iron Rod|1|2 Black Iron Ingot
2222|botania:distributor:0|Mana Splitter|1|6 Livingrock + 2 Manasteel Ingot
2223|botania:manavoid:0|Mana Void|1|6 Livingrock + 2 Obsidian
2224|botania:pump:0|Mana Pump|1|6 Livingrock + 2 Manasteel Ingot + 1 Bucket
2225|botania:manadetector:0|Mana Detector|1|4 Redstone + 4 Livingrock + 1 Redstone Comparator
2226|botania:rfgenerator:0|Mana Fluxfield|1|4 Livingrock + 4 Block of Redstone + 1 Manasteel Ingot
2227|botania:turntable:0|Spreader Turntable|1|8 Livingwood + 1 Sticky Piston
2228|botania:prism:0|Mana Prism|1|6 Glass + 2 Prismarine Shard + 1 Spectral Platform
2229|botania:opencrate:1|Crafty Crate|1|6 Dreamwood Planks + 1 Crafting Table
2230|botania:corporeaspark:0|Corporea Spark|1|1 Spark + 1 Pixie Dust + 1 Ender Air Bottle
2231|botania:corporeaspark:1|Master Corporea Spark|1|1 Corporea Spark + 1 Dragonstone
2232|botania:corporeafunnel:0|Corporea Funnel|1|1 Dropper + 1 Corporea Spark
2233|botania:corporeainterceptor:0|Corporea Interceptor|1|1 Block of Redstone + 1 Corporea Spark
2234|botania:corporearetainer:0|Corporea Retainer|1|1 Oak Chest + 1 Corporea Spark
2235|botania:corporeaindex:0|Corporea Index|1|4 Obsidian + 2 Ender Air Bottle + 2 Dragonstone + 1 Corporea Spark
2236|botania:corporeacrystalcube:0|Corporea Crystal Cube|1|1 Corporea Spark + 1 Alfglass + 1 Dreamwood
2237|botania:lightrelay:0|Luminizer|1|2 Glowstone Dust + 1 Red String + 1 Dragonstone
2238|botania:lightrelay:1|Detector Luminizer|1|1 Luminizer + 1 Redstone
2239|botania:lightrelay:2|Fork Luminizer|1|1 Luminizer + 1 Redstone Torch
2240|botania:lightrelay:3|Toggle Luminizer|1|1 Luminizer + 1 Lever
2241|botania:pylon:0|Mana Pylon|1|2 Gold Ingot + 2 Manasteel Ingot + 1 Mana Diamond
2242|botania:pylon:1|Natura Pylon|1|3 Terrasteel Nugget + 1 Mana Pylon + 1 Eye of Ender
2243|botania:pylon:2|Gaia Pylon|1|2 Pixie Dust + 2 Elementium Ingot + 1 Mana Pylon
2244|botania:alchemycatalyst:0|Alchemy Catalyst|1|4 Livingrock + 2 Gold Ingot + 2 Brewing Stand + 1 Mana Pearl
2245|botania:conjurationcatalyst:0|Conjuration Catalyst|1|4 Livingrock + 3 Elementium Ingot + 1 Pixie Dust + 1 Alchemy Catalyst
2246|botania:brewery:0|Botanical Brewery|1|6 Livingrock + 1 Brewing Stand + 1 Rune of Mana + 1 Block of Manasteel
2247|botania:avatar:0|Livingwood Avatar|1|5 Livingwood + 1 Mana Diamond
2248|botania:hourglass:0|Hovering Hourglass|1|4 Gold Ingot + 2 Managlass + 2 Redstone + 1 Manasteel Ingot
2249|botania:animatedtorch:0|Animated Torch|1|1 Mana Powder + 1 Redstone Torch
2250|botania:endereyeblock:0|Ender Overseer|1|4 Redstone + 4 Eye of Ender + 1 Obsidian
2251|botania:foresteye:0|Eye of the Ancients|1|4 Manasteel Ingot + 4 Livingrock + 1 Eye of Ender
2252|botania:sparkchanger:0|Spark Tinkerer|1|3 Livingrock + 2 Elementium Ingot + 1 Redstone
2253|botania:sparkupgrade:0|Spark Augment: Dispersive|1|1 Pixie Dust + 1 Manasteel Ingot + 1 Rune of Water
2254|botania:sparkupgrade:1|Spark Augment: Dominant|1|1 Pixie Dust + 1 Manasteel Ingot + 1 Rune of Fire
2255|botania:sparkupgrade:2|Spark Augment: Recessive|1|1 Pixie Dust + 1 Manasteel Ingot + 1 Rune of Earth
2256|botania:sparkupgrade:3|Spark Augment: Isolated|1|1 Pixie Dust + 1 Manasteel Ingot + 1 Rune of Air
2257|botania:spreader:1|Pulse Mana Spreader|1|1 Mana Spreader + 1 Redstone
2258|botania:spreader:3|Gaia Mana Spreader|1|1 Gaia Spirit + 1 Elven Mana Spreader + 1 Dragonstone
2259|botania:manatablet:0|Mana Tablet|1|8 Livingrock + 1 Mana Diamond
2260|botania:starfield:0|Starfield Creator|1|4 Elementium Ingot + 1 Pixie Dust + 1 Obsidian
2261|botania:platform:0|Abstruse Platform|2|2 Framed Livingwood + 2 Livingwood + 1 Pattern Framed Livingwood + 1 Mana Pearl
2262|botania:platform:1|Spectral Platform|2|2 Framed Dreamwood + 2 Dreamwood + 1 Pattern Framed Dreamwood + 1 Pixie Dust
2263|botania:poolminecart:0|Minecart with Mana Pool|1|1 Minecart + 1 Mana Pool
2264|botania:phantomink:0|Phantom Ink|4|4 Glass Bottle + 1 Mana Pearl + 1 Lapis Lazuli + 1 Glass
2265|botania:temperancestone:0|Stone of Temperance|1|4 Stone + 1 Rune of Earth
2266|botania:lexicon:0|Lexica Botania|1|1 Oak Sapling + 1 Book
2305|quark:sandy_bricks:0|Sandy Bricks|1|1 Bricks + 1 Sand
2306|quark:magma_bricks:0|Magma Bricks|4|2 Stone Bricks + 2 Magma Block
2307|quark:charred_nether_bricks:0|Charred Nether Brick|3|3 Nether Brick + 1 Fire Charge
2308|quark:paper_wall:0|Paper Wall|6|6 Stick + 3 Paper
2309|quark:duskbound_block:0|Duskbound Block|16|8 Purpur Block + 1 Obsidian
2310|chisel:factory:0|Factory Block|32|4 Iron Ingot + 4 Stone
2311|chisel:laboratory:0|Laboratory Block|8|8 Stone + 1 Nether Quartz
2312|chisel:futura:0|Futura Block|8|8 Stone + 1 Redstone
2313|chisel:temple:0|Temple Block|8|8 Stone + 1 Cyan Dye
2314|railcraft:badlands:2|Polished Badlands Stone|1|2 Brick + 2 Red Sand
2315|railcraft:frostbound:2|Polished Frost Bound Stone|8|8 Packed Ice + 1 Lapis Lazuli
2316|railcraft:pearlized:2|Polished Pearlized Stone|8|8 End Stone + 1 Ender Powder
2317|railcraft:bloodstained:2|Polished Blood Stained Stone|1|1 Cut Sandstone + 1 Rotten Flesh
2318|extendedcrafting:lamp:0|Black Iron Lamp|1|1 Black Iron Frame + 1 Glowstone Dust
2319|extendedcrafting:lamp:1|Luminessence Lamp|1|1 Black Iron Frame + 1 Luminessence
2321|quark:blaze_lantern:0|Blaze Lantern|1|5 Blaze Powder + 4 Blaze Rod
2322|quark:elder_sea_lantern:0|Elder Sea Lantern|1|1 Elder Prismarine + 1 Sea Lantern
2323|quark:duskbound_lantern:0|Duskbound Lantern|4|8 Duskbound Block + 1 Ender Pearl
2324|minecraft:lit_pumpkin:0|Jack o'Lantern|1|1 Pumpkin + 1 Torch"""
X={}
for l in R.split('\n'):
    n,i,nm,k,r=l.split('|'); X[n]=dict(id=i,n=nm,m=i.split(':')[0],u='L',k=int(k),rec=r)
for i,nm in enumerate('Velocity, Potency, Resistance, Efficiency, Bounce, Gravity, Bore, Damaging, Phantom, Magnetizing, Entropic, Influence, Weight, Paintslinger, Kindle, Force, Flash, Warp, Redirective, Celebratory, Flare, Messenger, Tripwire'.split(', ')): X[str(2276+i)]=dict(id=f'botania:lens:{i+1}',n='Mana Lens: '+nm,m='botania',u='L',k=1,rec='1 Mana Lens + its rune or item')
for i,c in enumerate('White, Orange, Magenta, Light Blue, Yellow, Lime, Pink, Gray, Light Gray, Cyan, Purple, Blue, Brown, Green, Red, Black'.split(', ')): X[str(2327+i)]=dict(id=f'projectred-illumination:cage_lamp:{i}',n=c+' Cage Lamp',m='projectred-illumination',u='L',k=1,rec=f'3 Iron Bars + 2 Circuit Plate + 1 {c} Illumar + 1 Conductive Plate')
json.dump(X,open('r2c.json','w'),ensure_ascii=False); print(len(X))
