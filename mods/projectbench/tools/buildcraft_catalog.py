"""Writes src/main/resources/assets/projectbench/sim/buildcraft.json: the machines, pipes and fluids the
Planning Document and Simulation Station know about. Numbers come from BuildCraft 8.0.x-1.12.2 source
(MPL-2.0, github.com/BuildCraft/BuildCraft):
  pipes   BCTransportConfig: fluid base 10 mB/t (cobble/wood x1, stone/sandstone x2, clay/iron/quartz x4,
          gold/diamond/diamond-wood/void x8); kinesis base 4 MJ/t (cobble 1, stone 2, wood/sandstone 4,
          quartz/iron 8, gold 32, diamond/diamond-wood 64); RF base 40 RF/t with the same multipliers.
  engines redstone 1/20 MJ/t; stirling 1 MJ/t on coal (1600 t burn); combustion: BCEnergyRecipes.addFuel
          power = multiplier MJ/t, burn time = 240000*boost/4/multiplier/amountDiff ticks per bucket;
          coolant: HEAT_PER_MJ 0.0023 and water 0.0023 per mB -> 1 mB water per MJ.
  distiller MAX_MJ_PER_TICK 6; recipes from BCEnergyRecipes.addDistillation (reduced by common factor).
  heat exchanger FLUID_MULT {5,10,20} mB/t for 3/4/5 long; 1 mB lava heats / 1 mB water cools 1 mB.
  pump 10 MJ per bucket; quarry/mining well 16 MJ*(hardness+1)*2 per block (stone 80); quarry max 512 MJ/t;
  laser 4 MJ/t; assembly chipsets 10k/20k/40k/60k/80k MJ, gates/lens/timer 500, pulsar 1000;
  auto workbench 40 MJ per craft, 0.2 MJ/t built in.
Usage: python3 tools/buildcraft_catalog.py src/main/resources/assets/projectbench/sim/buildcraft.json
"""
import json, sys

HEAT = ['', 'Hot ', 'Searing ']
R = {}
def res(rid, name, kind, colour, unit=None):
    R[rid] = {'name': name, 'kind': kind, 'colour': colour, 'unit': unit or {'fluid': 'mB/t', 'item': 'items/s', 'power': 'MJ/t', 'rf': 'RF/t', 'laser': 'MJ/t'}[kind]}

res('mj', 'MJ (power)', 'power', '#ecebe6')
res('rf', 'RF (power)', 'rf', '#d62828')
res('laser', 'Laser energy', 'laser', '#ff5fa2')
res('items', 'Items', 'item', '#a9a69e')
res('coal', 'Coal', 'item', '#5a5d63')
res('water', 'Water', 'fluid', '#24b0c4')
res('lava', 'Lava', 'fluid', '#f2661b')
OILS = [
    ('crude_oil', 'Crude Oil', '#a89282'), ('oil_distilled', 'Distilled Oil', '#c08a3e'),
    ('oil_heavy', 'Heavy Oil', '#8f6b4e'), ('oil_dense', 'Dense Oil', '#7d6a2c'),
    ('oil_residue', 'Residue', '#b08670'), ('fuel_gaseous', 'Gaseous Fuel', '#2d63d1'),
    ('fuel_light', 'Light Fuel', '#e2b800'), ('fuel_dense', 'Dense Fuel', '#b6a23a'),
    ('fuel_mixed_light', 'Mixed Light Fuel', '#5f8ad1'), ('fuel_mixed_heavy', 'Mixed Heavy Fuel', '#9b4fb0'),
]
for oid, name, col in OILS:
    for h in range(3):
        res(f'{oid}@{h}', HEAT[h] + name, 'fluid', col)
ONAME = {o[0]: o[1] for o in OILS}

def fl(oid, h):
    return f'{oid}@{h}'

P = {
    'fluid': [
        {'id': 'direct', 'name': 'Touching (no pipe)', 'cap': 0},
        {'id': 'wood', 'name': 'Wooden (pulls)', 'cap': 10},
        {'id': 'cobblestone', 'name': 'Cobblestone', 'cap': 10},
        {'id': 'stone', 'name': 'Stone', 'cap': 20},
        {'id': 'sandstone', 'name': 'Sandstone', 'cap': 20},
        {'id': 'clay', 'name': 'Clay', 'cap': 40},
        {'id': 'iron', 'name': 'Iron (one way)', 'cap': 40},
        {'id': 'quartz', 'name': 'Quartz', 'cap': 40},
        {'id': 'gold', 'name': 'Golden', 'cap': 80},
        {'id': 'diamond', 'name': 'Diamond (sorts)', 'cap': 80},
        {'id': 'diamond_wood', 'name': 'Wooden Diamond (pulls)', 'cap': 80},
        {'id': 'void', 'name': 'Void (deletes)', 'cap': 80, 'void': True},
        {'id': 'other', 'name': "Other mod's pipe or duct (no limit set)", 'cap': 0},
    ],
    'power': [
        {'id': 'direct', 'name': 'Touching (no pipe)', 'cap': 0},
        {'id': 'cobblestone', 'name': 'Cobblestone Kinesis', 'cap': 4},
        {'id': 'stone', 'name': 'Stone Kinesis', 'cap': 8},
        {'id': 'wood', 'name': 'Wooden Kinesis (from engines)', 'cap': 16},
        {'id': 'sandstone', 'name': 'Sandstone Kinesis', 'cap': 16},
        {'id': 'quartz', 'name': 'Quartz Kinesis', 'cap': 32},
        {'id': 'iron', 'name': 'Iron Kinesis', 'cap': 32},
        {'id': 'gold', 'name': 'Golden Kinesis', 'cap': 128},
        {'id': 'diamond', 'name': 'Diamond Kinesis', 'cap': 256},
        {'id': 'diamond_wood', 'name': 'Wooden Diamond Kinesis', 'cap': 256},
    ],
    'rf': [
        {'id': 'direct', 'name': 'Touching (no pipe)', 'cap': 0},
        {'id': 'cobblestone', 'name': 'Cobblestone RF', 'cap': 40},
        {'id': 'stone', 'name': 'Stone RF', 'cap': 80},
        {'id': 'wood', 'name': 'Wooden RF', 'cap': 160},
        {'id': 'sandstone', 'name': 'Sandstone RF', 'cap': 160},
        {'id': 'quartz', 'name': 'Quartz RF', 'cap': 320},
        {'id': 'iron', 'name': 'Iron RF', 'cap': 320},
        {'id': 'gold', 'name': 'Golden RF', 'cap': 1280},
        {'id': 'diamond', 'name': 'Diamond RF', 'cap': 2560},
        {'id': 'diamond_wood', 'name': 'Wooden Diamond RF', 'cap': 2560},
        {'id': 'other', 'name': "Other mod's cable (no limit set)", 'cap': 0},
    ],
    'item': [{'id': 'direct', 'name': 'Touching (no pipe)', 'cap': 0}] + [
        {'id': i, 'name': n, 'cap': 0, **({'void': True} if i == 'void' else {})} for i, n in [
            ('wood', 'Wooden (pulls)'), ('cobblestone', 'Cobblestone'), ('stone', 'Stone'), ('sandstone', 'Sandstone'),
            ('quartz', 'Quartz'), ('iron', 'Iron (one way)'), ('gold', 'Golden (faster)'), ('diamond', 'Diamond (sorts)'),
            ('diamond_wood', 'Wooden Diamond (pulls, filters)'), ('clay', 'Clay (prefers inventories)'),
            ('obsidian', 'Obsidian (picks up items)'), ('lapis', 'Lazuli (colours)'), ('daizuli', 'Daizuli (sorts colours)'),
            ('emzuli', 'Emzuli (pulls colours)'), ('stripes', 'Stripes (places, breaks)'), ('void', 'Void (deletes)')]],
    'laser': [{'id': 'beam', 'name': 'Laser beam', 'cap': 0}],
}

M = []
SHORT = {
    'engine_redstone': 'Eng R', 'engine_stirling': 'Eng S', 'engine_combustion': 'Eng', 'engine_creative': 'Eng C',
    'pump': 'Pump', 'mining_well': 'Well', 'distiller': 'Dist', 'heat_exchanger': 'HX', 'tank': 'Tank', 'flood_gate': 'Flood',
    'chute': 'Chute', 'auto_workbench': 'AWB', 'quarry': 'Quarry', 'filler': 'Fill', 'builder': 'Build',
    'architect_table': 'Arch', 'electronic_library': 'Lib', 'replacer': 'Repl', 'frame': 'Frame', 'laser': 'Laser',
    'assembly_table': 'Asm', 'advanced_crafting_table': 'ACT', 'integration_table': 'Int', 'charging_table': 'Chg',
    'programming_table': 'Prog', 'stamping_table': 'Stamp', 'filtered_buffer': 'Buf', 'zone_planner': 'Zone',
    'requester': 'Req', 'landmark': 'Mark', 'source_fluid': 'In', 'source_items': 'In', 'source_power': 'Pwr',
    'storage_tank': 'Tank', 'chest': 'Chest', 'void': 'Void', 'pipe_junction': '',
}
# Footprint on the map in blocks (w along east, h along south). The heat exchanger's length comes from
# its Length setting; resizable ones (other mods' tanks, sources, chests) can be resized on the map.
SIZE = {'storage_tank': [3, 3]}
RESIZABLE = {'storage_tank', 'source_fluid', 'source_items', 'source_power', 'chest', 'void'}

def machine(mid, name, group, modes, note=''):
    d = {'id': mid, 'name': name, 'group': group, 'short': SHORT.get(mid, name[:5]), 'size': SIZE.get(mid, [1, 1]), 'modes': modes}
    if mid in RESIZABLE:
        d['resizable'] = True
    if mid == 'heat_exchanger':
        d['length_from_param'] = True
    if note:
        d['note'] = note
    M.append(d)

def mode(mid, name, i=None, o=None, rate=1.0, **kw):
    d = {'id': mid, 'name': name, 'in': i or {}, 'out': o or {}, 'rate': rate}
    d.update(kw)
    return d

# ---- engines ----
machine('engine_redstone', 'Redstone Engine', 'Engines', [mode('run', 'Redstone on: 0.05 MJ/t', o={'mj': 0.05})])
machine('engine_stirling', 'Stirling Engine', 'Engines', [mode('coal', 'Coal: 1 MJ/t', i={'coal': 1 / 1600}, o={'mj': 1})])
FUELS = [  # (fluid id, amountDiff, multiplier, boostOver4, dirty residue per bucket)
    ('fuel_gaseous', 16, 8, 4, 0), ('fuel_light', 4, 6, 6, 0), ('fuel_dense', 2, 4, 12, 0),
    ('fuel_mixed_light', 10, 3, 5, 0), ('fuel_mixed_heavy', 5, 5, 8, 0), ('oil_distilled', 8, 1, 5, 0),
    ('oil_heavy', 3, 2, 4, 1000 / 3), ('crude_oil', 8, 3, 4, 1000 / 8),
]
cm = []
for fid, diff, mult, boost, resid in FUELS:
    ticks = 240000 * boost / 4 / mult / diff
    per_t = 1000 / ticks
    outs = {'mj': mult}
    if resid:
        outs['oil_residue@0'] = resid / ticks
    cm.append(mode(fid, f'{ONAME[fid]}: {mult} MJ/t', i={fl(fid, 0): per_t, 'water': mult}, o=outs))
machine('engine_combustion', 'Combustion Engine (iron)', 'Engines', cm, note='Burns only cool fuel. Needs about 1 mB of water per MJ to stay cool.')
machine('engine_creative', 'Creative Engine', 'Engines', [mode('run', 'Set output', o={'mj': 1}, rate=64, param={'label': 'MJ/t', 'default': 64, 'min': 1, 'max': 1024, 'target': 'rate'})])

# ---- factory ----
machine('pump', 'Pump', 'Factory', [mode(f, f'Pumps {R[f if f in R else fl(f, 0)]["name"]}', i={'mj': 0.01}, o={f if f in R else fl(f, 0): 1}, rate=1000)
                                       for f in ['water', 'lava', 'crude_oil']], note='10 MJ per bucket.')
machine('mining_well', 'Mining Well', 'Factory', [mode('dig', 'Digs down', i={'mj': 80}, o={'items': 1}, rate=1,
                                                       param={'label': 'MJ per block', 'default': 80, 'min': 16, 'max': 1000, 'target': 'in:mj'})],
        note='MJ per block = 32 x (hardness + 1): dirt 48, stone 80, ores 128.')
DIST = [  # (in fluid, heat, in amt, gas out, gas amt, liquid out, liquid amt, MJ)
    ('crude_oil', 0, 8, 'fuel_gaseous', 16, 'oil_heavy', 3, 32), ('crude_oil', 1, 4, 'fuel_mixed_light', 5, 'oil_dense', 1, 8),
    ('crude_oil', 2, 8, 'oil_distilled', 8, 'oil_residue', 1, 12), ('oil_distilled', 0, 8, 'fuel_gaseous', 16, 'fuel_mixed_heavy', 5, 24),
    ('oil_distilled', 1, 4, 'fuel_mixed_light', 5, 'fuel_dense', 1, 8), ('fuel_mixed_light', 0, 5, 'fuel_gaseous', 8, 'fuel_light', 2, 12),
    ('oil_heavy', 1, 3, 'fuel_light', 4, 'oil_dense', 2, 16), ('oil_heavy', 2, 3, 'fuel_mixed_heavy', 5, 'oil_residue', 1, 12),
    ('fuel_mixed_heavy', 1, 5, 'fuel_light', 4, 'fuel_dense', 2, 16), ('oil_dense', 2, 2, 'fuel_dense', 2, 'oil_residue', 1, 12),
]
dm = []
for fin, h, a, g, ga, l, la, mj in DIST:
    dm.append(mode(f'{fin}@{h}', f'{R[fl(fin, h)]["name"]} > {R[fl(g, h)]["name"]} + {R[fl(l, h)]["name"]}',
                   i={fl(fin, h): a, 'mj': mj}, o={fl(g, h): ga, fl(l, h): la}, rate=6 / mj))
machine('distiller', 'Distiller', 'Factory', dm, note='Up to 6 MJ/t. Gas comes out of the top, liquid out of the bottom; outputs are not pushed, use wooden pipes.')
hm = []
for oid, name, _ in OILS:
    for a in range(2):
        hm.append(mode(f'heat:{oid}@{a}', f'Heat {name} {a} > {a + 1}', i={fl(oid, a): 1, 'lava': 1}, o={fl(oid, a + 1): 1}, rate=5,
                       param={'label': 'Length', 'default': 3, 'choices': [[3, 5], [4, 10], [5, 20]], 'target': 'rate'}))
for oid, name, _ in OILS:
    for a in range(2, 0, -1):
        hm.append(mode(f'cool:{oid}@{a}', f'Cool {name} {a} > {a - 1}', i={fl(oid, a): 1, 'water': 1}, o={fl(oid, a - 1): 1}, rate=5,
                       param={'label': 'Length', 'default': 3, 'choices': [[3, 5], [4, 10], [5, 20]], 'target': 'rate'}))
machine('heat_exchanger', 'Heat Exchanger', 'Factory', hm, note='Start + middle + end: 3 long 5 mB/t, 4 long 10, 5 long 20. Lava heats, water cools.')
machine('tank', 'Tank', 'Factory', [mode('pass', 'Passes fluid on', passthrough=True), mode('fill', 'Fills up (stores)', sink=True)], note='16 buckets per block, stacks.')
machine('flood_gate', 'Flood Gate', 'Factory', [mode('fill', 'Floods the area', sink=True)])
machine('chute', 'Chute', 'Factory', [mode('pass', 'Passes items down', passthrough=True)])
machine('auto_workbench', 'Auto Workbench', 'Factory', [mode('craft', 'Crafts 9 items > 1', i={'items': 9, 'mj': 40}, o={'items': 1}, rate=1, free={'mj': 0.2})],
        note='40 MJ per craft; makes 0.2 MJ/t by itself (one craft every 10 s).')

# ---- builders ----
machine('quarry', 'Quarry', 'Builders', [mode('dig', 'Digs the area', i={'mj': 80}, o={'items': 1}, rate=6.4,
                                              param={'label': 'MJ per block', 'default': 80, 'min': 16, 'max': 1000, 'target': 'in:mj'})],
        note='Up to 512 MJ/t. MJ per block = 32 x (hardness + 1).')
for mid, name in [('filler', 'Filler'), ('builder', 'Builder')]:
    machine(mid, name, 'Builders', [mode('place', 'Places blocks', i={'items': 1, 'mj': 20}, sink=True,
                                         param={'label': 'MJ per block (estimate)', 'default': 20, 'min': 1, 'max': 1000, 'target': 'in:mj'}, rate=1000)])
for mid, name in [('architect_table', 'Architect Table'), ('electronic_library', 'Electronic Library'), ('replacer', 'Replacer'),
                  ('frame', 'Quarry Frame')]:
    machine(mid, name, 'Builders', [mode('none', 'No flow', layout=True)])

# ---- silicon ----
machine('laser', 'Laser', 'Silicon', [mode('beam', 'Up to 4 MJ/t', i={'mj': 1}, o={'laser': 1}, rate=4)])
am = [mode(k, f'{n}: {c:,} MJ', i={'laser': c, 'items': 1}, o={'items': 1}, rate=1000) for k, n, c in [
    ('redstone_chipset', 'Redstone Chipset', 10000), ('iron_chipset', 'Iron Chipset', 20000), ('gold_chipset', 'Gold Chipset', 40000),
    ('quartz_chipset', 'Quartz Chipset', 60000), ('diamond_chipset', 'Diamond Chipset', 80000), ('gate', 'Gates, lenses, timers', 500),
    ('pulsar', 'Pipe Pulsar', 1000)]]
machine('assembly_table', 'Assembly Table', 'Silicon', am)
for mid, name, n in [('advanced_crafting_table', 'Advanced Crafting Table', 9), ('integration_table', 'Integration Table', 2),
                     ('charging_table', 'Charging Table', 1), ('programming_table', 'Programming Table', 1), ('stamping_table', 'Stamping Table', 1)]:
    machine(mid, name, 'Silicon', [mode('craft', 'Crafts with laser energy', i={'laser': 500, 'items': n}, o={'items': 1}, rate=1000,
                                        param={'label': 'MJ per item (estimate)', 'default': 500, 'min': 1, 'max': 100000, 'target': 'in:laser'})])

# ---- transport, robotics ----
machine('filtered_buffer', 'Filtered Buffer', 'Transport', [mode('pass', 'Passes items on', passthrough=True)])
machine('pipe_junction', 'Pipe junction', 'Transport', [mode('pass', 'Joins pipes: splits or merges what flows', passthrough=True)],
        note='Where one pipe joins another. Made for you when you draw a pipe onto a pipe.')
for mid, name in [('zone_planner', 'Zone Planner'), ('requester', 'Requester'), ('landmark', 'Land Mark')]:
    machine(mid, name, 'Robotics and markers', [mode('none', 'No flow', layout=True)])

# ---- sources and storage (any mod) ----
srcf = [mode(f, R[f]['name'], o={f: 1}, rate=10, param={'label': 'mB/t', 'default': 10, 'min': 0.1, 'max': 10000, 'target': 'rate'})
        for f in ['water', 'lava', fl('crude_oil', 0)]]
machine('source_fluid', 'Fluid source', 'Sources and storage', srcf, note='Oil well, aqueous accumulator, ender tank, ... Set its rate.')
machine('source_items', 'Item source', 'Sources and storage',
        [mode('items', 'Items', o={'items': 1}, rate=0.05, param={'label': 'items/s', 'default': 1, 'min': 0.05, 'max': 1000, 'target': 'rate', 'scale': 0.05}),
         mode('coal', 'Coal', o={'coal': 1}, rate=0.05, param={'label': 'items/s', 'default': 1, 'min': 0.05, 'max': 1000, 'target': 'rate', 'scale': 0.05})])
machine('source_power', 'Power source', 'Sources and storage', [mode('mj', 'MJ', o={'mj': 1}, rate=8, param={'label': 'MJ/t', 'default': 8, 'min': 0.05, 'max': 10000, 'target': 'rate'}),
                                                               mode('rf', 'RF', o={'rf': 1}, rate=80, param={'label': 'RF/t', 'default': 80, 'min': 1, 'max': 100000, 'target': 'rate'})])
machine('storage_tank', 'Tank (other mod)', 'Sources and storage', [mode('pass', 'Passes fluid on', passthrough=True), mode('fill', 'Fills up (stores)', sink=True)],
        note='Railcraft tanks, ender tanks, drums...')
machine('chest', 'Chest', 'Sources and storage', [mode('fill', 'Stores items', sink=True), mode('pass', 'Passes items on', passthrough=True)])
machine('void', 'Trash / void', 'Sources and storage', [mode('void', 'Deletes everything', sink=True)])

out = {'version': 1, 'source': 'BuildCraft 8.0.x-1.12.2 (see tools/buildcraft_catalog.py)', 'resources': R, 'pipes': P, 'machines': M}
with open(sys.argv[1], 'w') as fh:
    json.dump(out, fh, indent=1)
print(len(R), 'resources,', len(M), 'machines,', sum(len(m['modes']) for m in M), 'modes')
