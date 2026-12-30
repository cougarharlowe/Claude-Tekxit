# id, group, name, recipe/route, where, why, unlocks(waits keys), needs first, check JEI, steps
A=[
('sand','now','Sand','1 cobblestone makes 1 sand in a Rotary Macerator.','2 Rotary Macerators at 245,64,339 and 245,64,340','They make about 6,000 an hour each. You have 244,735 cobblestone. The 16 Ore Sieves, glass, steel and seared bricks all use it.',[],[],0,
 ['Take the 64 sand out of each macerator. They look full, so they have stopped.','Put an ME Import Bus on each one (or a servo on an itemduct) to pull sand out all the time.','Feed cobblestone in with an ME Export Bus set to cobblestone.','Put a Level Emitter set to sand on the export, so it stops at 20,000 sand. That leaves cobblestone for the painted basalt, which still takes about 100,000.','Replace the cobblestone later with an Igneous Extruder: 3,600 an hour for a basic one, with no lava or water used up.']),
('glass','now','Glass','1 sand makes 1 glass in a furnace.','2 empty Induction Furnaces at 243,64,341 and 244,64,341, next to the sand','Cavern floors need about 13,400 blocks, mostly stained. You have 1,381, and Quartz Glass and blank patterns use it too.',[],['sand'],0,
 ['Send part of the sand straight into the two Induction Furnaces.','Pull the glass into the ME with an Import Bus.','Add stained glass patterns (8 glass + 1 dye makes 8): light blue 6,689, lime 3,045, yellow 2,147, orange 725, cyan 252.']),
('ingot','now','Ingots from your dusts','1 dust makes 1 ingot in a furnace or Induction Smelter.','3 Induction Smelters at 290,64,299 and 291,64,295-296','9,508 iron and 11,102 gold dust sit in the ME, with only 261 iron ingots.',[],[],0,
 ['Export iron and gold dust to a bank of furnaces.','Import the ingots back into the ME.','Use a Level Emitter to stop at 5,000 ingots of each metal.']),
('steel','now','Steel','1 iron makes 1 steel in a Railcraft Blast Furnace, about 56 an hour for each furnace.','None built yet','You have 0, and it blocks IC2 circuits, machine blocks and the Thermal machine frame. This is the route that stays once steel becomes its own tier. Until that goes live, any furnace still smelts an iron ingot into steel.',['steel'],['ingot'],0,
 ['Get 36 soul sand, 36 nether brick and 9 magma cream for one furnace. You have no soul sand or magma cream left.','Craft 34 blast furnace bricks: 4 soul sand + 4 nether brick + 1 magma cream makes 4.','Build it 3 wide, 3 long and 4 high, with the 2 middle blocks empty.','Feed iron ingots and charcoal. 1 charcoal makes a bit more than 1 steel, and you have 114,951.','Import the steel into the ME, and add more furnaces when 56 an hour is too slow.']),
('silicon','now','Silicon','Smelt certus or nether quartz dust.','','Processors and Ender IO alloys both use it. You have 29, plus 1,297 raw silicon that counts for the alloys.',[],['qdust'],0,['Grind quartz into dust, then send it to a furnace.','Import the silicon back into the ME.']),
('proc','now','Processors','Printed circuit + printed silicon + redstone in an Inscriber.','6 Inscribers around 232-236,61-62,322-325','You have 0. Every interface and every Molecular Assembler needs a logic processor: about 1,386 for the towers.',['processors'],['silicon'],1,
 ['Give each press its own Inscriber, so they never need swapping.','Put the three printing patterns and three final patterns in interfaces touching them.','Turn blocking mode on.']),
('qdust','ae','Certus, nether quartz and fluix dust','1 crystal makes 1 dust in a Macerator.','3 Rotary Macerators, or a new Macerator','You have 365, 308 and 160.',[],[],0,[]),
('charged','ae','Charged certus','1 certus crystal in a Charger.','Charger at 233,62,329','1,949 in stock, so this one can wait.',[],[],1,[]),
('fluix','ae','Fluix crystals','1 charged certus + 1 redstone + 1 nether quartz in water makes 2.','None yet','313 in stock. All ME cable uses them. A Formation Plane drops the three items and an Annihilation Plane picks up the crystals.',[],['charged'],1,[]),
('pure','ae','Pure crystals','Seeds grow in water next to Growth Accelerators.','4 accelerators at 236-238,62,332-334','1,040 pure certus in stock. They make processors and crafting storage cheaper.',[],['qdust'],0,[]),
('qglass','ae','Quartz Glass','5 quartz dust + 4 glass makes 4, in tower 1.','Tower 1','105 in stock. Each blank pattern takes 2, so it limits how many patterns you can make.',[],['glass','qdust'],0,[]),
('refined','alloy','Refined iron','1 IC2 Machine Block takes apart into 8. This pack has no way to smelt it from iron.','Crafting grid','0 in stock. Makes the crafting hammer and wire cutters, so you only need a little.',['refined iron'],['steel'],0,[]),
('esteel','alloy','Electrical steel','1 iron + 1 coal dust + 1 silicon in the Alloy Smelter.','4 Simple Alloy Smelters at 287,63-65,297 and 288,64,299','The alloy most Ender IO machines need. Do this one first.',['electrical steel'],['silicon','ingot','grind'],0,[]),
('chassis','alloy','Industrial Machine Chassis','1 simple machine chassis + 1 industrial dye blend in the Alloy Smelter.','The same Alloy Smelters','One per Molecular Assembler: 1,039 for the full grid. You have 297 dye blend.',['industrial machine chassis'],['grains'],0,[]),
('energ','alloy','Energetic and vibrant alloy','Energetic: 1 redstone + 1 gold + 1 glowstone dust. Vibrant: 1 energetic + 1 ender pearl.','The same Alloy Smelters','Capacitors and faster conduits. Vibrant is held back by ender pearls (74).',['energetic alloy','vibrant alloy'],['glow','pearl'],0,[]),
('puls','alloy','Pulsating iron','1 iron + 1 ender pearl in the Alloy Smelter.','The same Alloy Smelters','Item conduits and pulsating crystals.',['pulsating iron'],['pearl'],0,[]),
('ralloy','alloy','Redstone alloy and conductive iron','1 redstone + 1 silicon, or 1 redstone + 1 iron.','The same Alloy Smelters','Redstone and energy conduits.',['redstone alloy','conductive iron'],['silicon'],0,[]),
('dark','alloy','Dark steel','1 iron + 1 coal dust + 1 obsidian in the Alloy Smelter.','The same Alloy Smelters','13 in stock. Obsidian is fine at 20,691.',[],['grind'],0,[]),
('soul','alloy','Soularium','1 soul sand + 1 gold in the Alloy Smelter.','The same Alloy Smelters','Needs soul sand from the Nether. You have none, and Blast Furnace bricks need it too.',['soularium'],[],0,[]),
('binder','alloy','Conduit Binder','1 binder composite makes 2 in a furnace.','Any furnace','Every Ender IO conduit takes 6. Tower 1 makes the composite from gravel, clay and sand.',['conduit binder'],['sand'],0,[]),
('talloy','alloy','Bronze, electrum, invar, constantan','Make the blend in tower 1, then smelt it.','3 Induction Smelters','Only constantan is at 0. The others are fine: 229, 321 and 1,684.',['constantan'],[],1,[]),
('plate','alloy','Metal plates','1 ingot makes 1 plate in a Compactor.','3 Compactors at 281,63-65,297','Skips the forge hammer, which wears out. Steel plates go in the machine frame.',['lead plates'],['steel'],1,[]),
('hglass','alloy','Hardened glass','1 lead dust + 4 obsidian dust makes 2 in the Induction Smelter.','3 Induction Smelters','0 in stock. Ducts, upgrade kits and the Star machines use a lot.',[],['grind'],1,[]),
('grind','alloy','Coal and obsidian dust','Coal makes 1 dust, obsidian makes 4, in a Pulverizer.','4 Pulverizers at 286,63-65,288 and 289,65,298','Feeds steel, dark steel and hardened glass.',[],[],1,[]),
('brick','alloy','Seared bricks','Smelt grout (sand + gravel + clay).','Any furnace','One per Thermal machine frame, and 15 machines in tower 1 wait for that frame.',['seared bricks'],['sand'],1,[]),
('grains','farm','Grains of Infinity','Fire burning on bedrock drops them.','None yet','113 in stock. The full tower grid needs 1,039, one per assembler.',[],[],0,[]),
('pearl','farm','Ender pearls','Mob farm or Deep Mob Learning.','None yet','74 in stock. Vibrant alloy and pulsating iron use one each.',[],[],0,[]),
('glow','farm','Glowstone dust','Mined in the Nether for now.','None yet','875 in stock. Each blank pattern takes 3, and the cavern needs 2,811 lamps.',[],[],0,[]),
('blaze','farm','Blaze, blizz and basalz rods','Mob farm or spawners.','None yet','Pyrotheum, cryotheum and petrotheum. 2 blaze rods and no blizz or basalz.',['blizz powder'],[],0,[]),
('slime','farm','Slimeballs','Slime farm.','None yet','85 in stock. Pipe sealant, sticky pistons and dyes.',[],[],0,[]),
('stone','farm','Smooth stone','1 cobblestone in a furnace.','Any furnace','358 in stock. Repeaters, stone bricks and computers.',[],[],0,[]),
('fuel','care','Reactor fuel and an alarm','A computer reads the fuel level and warns you, or refills it.','Reactor at 218,69,284','The ME went dark on Dec 26 because the reactor was off. Fuel lasts about 4 days of server time.',[],[],0,[]),
('paint','care','Cobblestone painted as basalt','Turtle 17 feeds the painting machine.','','About 1,440 an hour. The machine is the limit, so a second one doubles it.',[],[],0,[]),
('char','care','Charcoal','Turtles 3 and 4 run it.','','114,951 in stock.',[],[],0,[]),
('rubber','care','Rubber','Tree tappers and extractors.','x258 z278-288, tappers at 262,64,268 and 273,64,268','9,800 in stock.',[],[],1,[]),
('ore','care','Ore washing','16 washers, then the 16 Ore Sieves. The sieves use sand.','x206-218 y64 z298-310','Keep sand coming, or the sieves stop.',[],['sand'],0,[]),
('star','star','Nether stars','Wither farm.','None yet','The Star takes 523, machines and miners included.',[],[],0,[]),
('neut','star','Neutron piles','Neutron Collectors, 1 pile about every 6 minutes each.','None yet','The Star takes 47,125 piles. Three collectors get there in 90 days of server time.',[],[],0,[]),
('sing','star','Metal and gem blocks for singularities','9 ingots or gems make a block, then the Singularity Compressor.','Compressor at 258,64,284','About 223,300 blocks for the Star, and you have around 16%.',[],[],0,[]),
]
RUN={'charged':0,'paint':2,'char':2,'rubber':2,'ore':2,'sand':1}
def data():
    out=[]
    ids={a[0] for a in A}
    for i,g,n,r,w,why,got,need,chk,steps in A:
        assert all(x in ids for x in need),i
        d=dict(id=i,g=g,n=n,r=r+(' Check it in JEI.' if chk and g!='care' else ''),why=why)
        if w:d['w']=w
        if got:d['got']=got
        if need:d['need']=need
        if steps:d['steps']=steps
        if RUN.get(i):d['s']=RUN[i]
        out.append(d)
    return out
