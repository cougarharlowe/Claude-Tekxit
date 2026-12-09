"""Writes the "Refinery from the map page" ready-made plan (assets/projectbench/sim/templates/refinery.json)
from the refinery map page's own data: its pipe-block list, machine boxes and pipe runs. The page is not in
this repo; pass its index.html. Positions are moved so the plan starts at 0, 0 (no world coordinates kept).

Every pipe run becomes pipes on the plan, drawn on the same blocks as in the world (seen from above).
Runs that branch (lava to three heaters, gas to five engines and the tanks, ...) get pipe junctions where
they split, so a shared pipe carries the sum, as in game.

Usage: python3 tools/refinery_template.py PAGE/index.html src/main/resources/assets/projectbench/sim/templates
"""
import json, os, re, sys
from collections import deque

html = open(sys.argv[1], encoding='utf-8').read()
OUT = sys.argv[2]

# ---- pipe blocks: "x y z pipe kind/cap fluid heat amount faces run [pulls:F]" ----
raw = html.split('<script type="text/plain" id="pipes">')[1].split('</script>')[0]
PIPES = {}
for ln in raw.strip().splitlines():
    a = ln.split()
    if len(a) < 10 or a[3] != 'pipe':
        continue
    def rng(v):
        lo, _, hi = v.partition('..')
        return range(int(lo), int(hi or lo) + 1)
    for x in rng(a[0]):
        for y in rng(a[1]):
            for z in rng(a[2]):
                PIPES[(x, y, z)] = {'faces': a[8], 'run': a[9], 'kind': a[4].split('/')[0]}

# ---- machines: cells from the page's M table (c:[[x,y,z],...] or hxc(x,y,z0,z1)) and Railcraft boxes ----
CELLS = {}
for mid, body in re.findall(r"\n (\w+):\{t:'\w+',(.*?)\},?(?=\n)", html):
    m = re.search(r"c:hxc\((\d+),(\d+),(\d+),(\d+)\)", body)
    if m:
        x, y, z0, z1 = map(int, m.groups())
        CELLS[mid] = [(x, y, z) for z in range(min(z0, z1), max(z0, z1) + 1)]
        continue
    m = re.search(r"c:\[\[(\d+),(\d+),(\d+)\]\]", body)
    if m:
        x, y, z = map(int, m.groups())
        ys = re.search(r"ys:\[(\d+),(\d+)\]", body)
        CELLS[mid] = [(x, yy, z) for yy in (range(int(ys.group(1)), int(ys.group(2)) + 1) if ys else [y])]
for rid, box in re.findall(r"\n (\w+):\{name:'Railcraft[^']*',box:\[([\d,]+)\]", html):
    x0, y0, z0, x1, y1, z1 = map(int, box.split(','))
    CELLS['rc_' + rid] = [(x, y, z) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)]

FACE = {'N': (0, 0, -1), 'S': (0, 0, 1), 'E': (1, 0, 0), 'W': (-1, 0, 0), 'U': (0, 1, 0), 'D': (0, -1, 0)}
OWNER = {c: mid for mid, cs in CELLS.items() for c in cs}

# ---- the plan's machines: page id -> (machine, mode, label, extra) ----
NODES = {
    'rc_oil': ('source_fluid', 'crude_oil@0', 'Crude oil tank', {'param': 80}),
    'HX8': ('heat_exchanger', 'heat:crude_oil@0', 'Heater A', {'param': 3}),
    'HX7': ('heat_exchanger', 'heat:crude_oil@1', 'Heater B', {'param': 3}),
    'distA': ('distiller', 'crude_oil@2', 'Distiller A', {}),
    'bct': ('tank', 'fill', 'Residue tanks x8 (full in game)', {}),
    'HX9': ('heat_exchanger', 'cool:oil_distilled@2', 'Cooler 1', {'param': 3}),
    'HX6': ('heat_exchanger', 'cool:oil_distilled@1', 'Cooler 2', {'param': 3}),
    'HX2': ('heat_exchanger', 'cool:oil_distilled@2', 'Spare cooler 1', {'param': 3, 'on': False}),
    'HX1': ('heat_exchanger', 'cool:oil_distilled@1', 'Spare cooler 2', {'param': 3, 'on': False}),
    'distC': ('distiller', 'oil_distilled@0', 'Distiller C', {}),
    'distD': ('distiller', 'oil_distilled@0', 'Distiller D', {}),
    'HX4': ('heat_exchanger', 'heat:fuel_mixed_heavy@0', 'Heater C', {'param': 3}),
    'distB': ('distiller', 'fuel_mixed_heavy@1', 'Distiller B', {}),
    'HX5': ('heat_exchanger', 'cool:fuel_light@1', 'Light cooler', {'param': 3}),
    'HX3': ('heat_exchanger', 'cool:fuel_dense@1', 'Dense cooler', {'param': 3}),
    'rc_lava': ('storage_tank', 'pass', 'Lava tank', {}),
    'ender1': ('source_fluid', 'lava', 'Ender tank 1-1-1', {'param': 80}),
    'rc_gas': ('storage_tank', 'fill', 'Gas tanks', {}),
    'rc_light': ('storage_tank', 'fill', 'Light fuel tanks', {}),
    'rc_dense': ('storage_tank', 'fill', 'Dense fuel tanks', {}),
    'engA': ('engine_combustion', 'fuel_gaseous', 'Engine for A', {}),
    'engB1': ('engine_combustion', 'fuel_gaseous', 'Engine for B (west)', {}),
    'engB2': ('engine_combustion', 'fuel_gaseous', 'Engine for B (east)', {}),
    'engC': ('engine_combustion', 'fuel_gaseous', 'Engine for C', {}),
    'engD': ('engine_combustion', 'fuel_gaseous', 'Engine for D', {}),
}
# Pipe runs: run -> (resource, pipe, sources, sinks). A source of None means "comes in from outside the
# scanned area at the run's open end" (water), which becomes a fluid source there.
RUNS = {
    'E12': ('crude_oil@0', 'cobblestone', ['rc_oil'], ['HX8']),
    'E14': ('crude_oil@1', 'cobblestone', ['HX8'], ['HX7']),
    'E19': ('crude_oil@2', 'cobblestone', ['HX7'], ['distA']),
    'E11': ('oil_distilled@2', 'stone', ['distA'], ['HX9']),
    'E10': ('oil_residue@2', 'stone', ['distA'], ['bct']),
    'E25': ('oil_distilled@1', 'stone', ['HX9'], ['HX6']),
    'E9': ('oil_distilled@0', 'stone', ['HX6', 'HX1'], ['distC', 'distD']),
    'E1': ('fuel_gaseous@0', 'cobblestone', ['distC', 'distD'], ['engA', 'engB1', 'engB2', 'engC', 'engD', 'rc_gas']),
    'E20': ('fuel_mixed_heavy@0', 'stone', ['distC', 'distD'], ['HX4']),
    'E17': ('fuel_mixed_heavy@1', 'cobblestone', ['HX4'], ['distB']),
    'E18': ('fuel_light@1', 'cobblestone', ['distB'], ['HX5']),
    'E16': ('fuel_dense@1', 'cobblestone', ['distB'], ['HX3']),
    'E4': ('fuel_light@0', 'cobblestone', ['HX5'], ['rc_light']),
    'E3': ('fuel_dense@0', 'cobblestone', ['HX3'], ['rc_dense']),
    'E5': ('lava', 'stone', ['rc_lava'], ['HX8', 'HX7', 'HX4']),
    'E2': ('lava', 'cobblestone', ['ender1'], ['rc_lava']),
    'E24': ('oil_distilled@1', 'stone', ['HX2'], ['HX1']),
    'E7': ('water', 'cobblestone', [None], ['HX9', 'HX6', 'engA', 'engB2', 'engD']),
    'E8': ('water', 'stone', [None], ['HX1', 'HX2', 'engB1', 'engC']),
    'E23': ('water', 'stone', [None], ['HX3', 'HX5']),
}
POWER = [('engA', 'distA'), ('engB1', 'distB'), ('engB2', 'distB'), ('engC', 'distC'), ('engD', 'distD')]


def touches(block, mid):
    """Pipe block connects to machine mid through one of its faces."""
    x, y, z = block
    for f in PIPES[block]['faces']:
        dx, dy, dz = FACE[f]
        if OWNER.get((x + dx, y + dy, z + dz)) == mid:
            return True
    return False


def neighbours(block, run):
    x, y, z = block
    for f in PIPES[block]['faces']:
        dx, dy, dz = FACE[f]
        nb = (x + dx, y + dy, z + dz)
        if nb in PIPES and PIPES[nb]['run'] == run:
            yield nb


def open_end(run):
    """Where water comes into a run from outside the scanned area: a dead-end block touching no machine,
    else the lowest block. Returns that block and a free cell beside it (seen from above) for the source."""
    blocks = sorted(b for b, p in PIPES.items() if p['run'] == run)
    pick = None
    for b in blocks:
        if len(list(neighbours(b, run))) == 1 and not any(touches(b, m) for m in CELLS):
            pick = b
            break
    if pick is None:
        pick = min(blocks, key=lambda b: (b[1], b[2], b[0]))
    used = {(c[0], c[2]) for c in OWNER} | {(b[0], b[2]) for b in PIPES}
    for dx, dz in ((0, -1), (-1, 0), (0, 1), (1, 0)):
        cell = (pick[0] + dx, pick[1], pick[2] + dz)
        if (cell[0], cell[2]) not in used:
            return pick, cell
    return pick, pick


nodes = []
ids = {}
links = []
next_id = [1]


def new_id():
    i = next_id[0]
    next_id[0] += 1
    return i


xs = [c[0] for c in OWNER] + [b[0] for b in PIPES]
zs = [c[2] for c in OWNER] + [b[2] for b in PIPES]
X0, Z0 = min(xs), min(zs)


def add_node(key, machine, mode, label, cells, extra):
    px = sorted({(c[0], c[2]) for c in cells})
    x0, z0 = min(p[0] for p in px), min(p[1] for p in px)
    x1, z1 = max(p[0] for p in px), max(p[1] for p in px)
    n = {'id': new_id(), 'machine': machine, 'mode': mode, 'x': x0 - X0, 'y': z0 - Z0, 'label': label}
    if machine == 'heat_exchanger' and x0 == x1 and z1 > z0:
        n['rot'] = 1
    if machine in ('storage_tank', 'source_fluid') and (x1 > x0 or z1 > z0):
        n['w'], n['h'] = x1 - x0 + 1, z1 - z0 + 1
    n.update(extra)
    nodes.append(n)
    ids[key] = n['id']
    return n


for key, (machine, mode, label, extra) in NODES.items():
    add_node(key, machine, mode, label, CELLS[key], extra)


def flat(blocks, skip):
    """Blocks in order -> x, y pairs seen from above, without repeats or cells inside the end machines."""
    out = []
    for b in blocks:
        c = (b[0] - X0, b[2] - Z0)
        if c in skip or (out and out[-1] == c):
            continue
        out.append(c)
    return [v for c in out for v in c]


KIND = {'cobble': 'cobblestone', 'stone': 'stone', 'sandstone': 'sandstone', 'iron': 'iron', 'gold': 'gold', 'quartz': 'quartz',
        'clay': 'clay', 'diamond': 'diamond', 'wood': 'wood', 'diamond_wood': 'diamond_wood'}
ORDER = ['wood', 'cobblestone', 'stone', 'sandstone', 'clay', 'iron', 'quartz', 'gold', 'diamond', 'diamond_wood']


def slowest(blocks):
    """The slowest BuildCraft pipe among these blocks; ducts from other mods only: 'other' (no limit)."""
    kinds = [KIND[PIPES[b]['kind']] for b in blocks if PIPES[b]['kind'] in KIND]
    return min(kinds, key=ORDER.index) if kinds else 'other'


def footprint(key):
    return {(c[0] - X0, c[2] - Z0) for c in CELLS.get(key, [])}


for run, (res, pipe, sources, sinks) in RUNS.items():
    blocks = [b for b, p in PIPES.items() if p['run'] == run]
    terms = []  # (key, attach block, is_source)
    for s in sources:
        if s is None:
            b, beyond = open_end(run)
            key = 'water_' + run
            add_node(key, 'source_fluid', 'water', 'Water in', [beyond], {'param': 20})
            CELLS[key] = [beyond]
            terms.append((key, b, True))
        else:
            terms.append((s, next(b for b in blocks if touches(b, s)), True))
    for s in sinks:
        att = [b for b in blocks if touches(b, s)]
        if not att:
            print('warning:', run, 'does not touch', s)
            continue
        terms.append((s, att[0], False))
    # BFS tree from the first terminal's block; union of the paths to every other terminal.
    root = terms[0][1]
    parent = {root: None}
    q = deque([root])
    while q:
        b = q.popleft()
        for nb in neighbours(b, run):
            if nb not in parent:
                parent[nb] = b
                q.append(nb)
    tree = {}  # block -> set of neighbour blocks in the union tree
    for _, b, _ in terms:
        if b not in parent:
            print('warning:', run, 'terminal block not reachable', b)
            continue
        while parent[b] is not None:
            tree.setdefault(b, set()).add(parent[b])
            tree.setdefault(parent[b], set()).add(b)
            b = parent[b]
        tree.setdefault(b, set())
    attach = {}  # block -> terminals attached there
    for t in terms:
        attach.setdefault(t[1], []).append(t)
    # Junctions: blocks where the tree branches (counting attached machines as branches).
    def degree(b):
        return len(tree.get(b, ())) + len(attach.get(b, []))
    junction = {}
    for b in tree:
        if degree(b) >= 3:
            j = add_node('j_%s_%d' % (run, len(junction)), 'pipe_junction', 'pass', '', [b], {})
            junction[b] = j['id']
    # Split the tree into segments between "stops" (junction blocks and terminal attachments).
    def stop_nodes(b):
        """Plan nodes sitting at block b: its junction, else the terminals attached to it."""
        if b in junction:
            return [junction[b]]
        return [ids[t[0]] for t in attach.get(b, [])]
    # Each terminal attached at a junction block gets a direct link to the junction (no path).
    seen = set()
    segments = []  # (start node, end node, [blocks])
    for b in tree:
        if not stop_nodes(b):
            continue
        for nb in tree[b]:
            if (b, nb) in seen:
                continue
            path = [b, nb]
            prev, cur = b, nb
            while not stop_nodes(cur):
                nxt = [v for v in tree[cur] if v != prev]
                if not nxt:
                    break
                prev, cur = cur, nxt[0]
                path.append(cur)
            seen.add((b, nb))
            seen.add((cur, prev))
            if stop_nodes(cur):
                segments.append((stop_nodes(b)[0], stop_nodes(cur)[0], path))
    for b, j in junction.items():
        for t in attach.get(b, []):
            segments.append((ids[t[0]], j, [b]) if t[2] else (j, ids[t[0]], [b]))
    # A junction right where a source's own pipe splits (a distiller's top pipe feeding its engine and the
    # line) is just the source: send the branches straight from it.
    for b, j in list(junction.items()):
        at = attach.get(b, [])
        if len(at) == 1 and at[0][2]:
            src = ids[at[0][0]]
            segments = [(src if a == j else a, src if c == j else c, path) for a, c, path in segments
                        if not (a == src and c == j) and not (a == j and c == src)]
            nodes[:] = [n for n in nodes if n['id'] != j]
            del junction[b]
    # Terminals that share a block without a junction (two machines on one pipe end) are rare; skip.
    # Direction: from the side holding a source to the side holding a sink.
    src_ids = {ids[t[0]] for t in terms if t[2]}
    adj = {}
    for a, c, _ in segments:
        adj.setdefault(a, set()).add(c)
        adj.setdefault(c, set()).add(a)
    def side_has_source(start, banned):
        stack, seen2 = [start], {banned, start}
        while stack:
            v = stack.pop()
            if v in src_ids:
                return True
            for w in adj.get(v, ()):
                if w not in seen2:
                    seen2.add(w)
                    stack.append(w)
        return False
    for a, c, path in segments:
        if a == c:
            continue
        if side_has_source(c, a) and not side_has_source(a, c):
            a, c, path = c, a, path[::-1]
        node_a = next(n for n in nodes if n['id'] == a)
        node_c = next(n for n in nodes if n['id'] == c)
        skip = set()
        for n in (node_a, node_c):
            key = next(k for k, v in ids.items() if v == n['id'])
            skip |= footprint(key)
        p = flat(path, skip if node_a['machine'] != 'pipe_junction' or node_c['machine'] != 'pipe_junction' else set())
        # A junction sits on its own block: keep it off the pipe's path.
        for n in (node_a, node_c):
            if n['machine'] == 'pipe_junction':
                cells = [(p[i], p[i + 1]) for i in range(0, len(p), 2)]
                cells = [q for q in cells if q != (n['x'], n['y'])]
                p = [v for q in cells for v in q]
        links.append({'id': new_id(), 'from': a, 'to': c, 'res': res, 'pipe': slowest(path), 'path': p})

for eng, dist in POWER:
    links.append({'id': new_id(), 'from': ids[eng], 'to': ids[dist], 'res': 'mj', 'pipe': 'direct', 'path': []})

plan = {'title': 'Refinery (from the map page)', 'nodes': nodes, 'links': links}
os.makedirs(OUT, exist_ok=True)
with open(os.path.join(OUT, 'refinery.json'), 'w') as fh:
    json.dump(plan, fh, separators=(',', ':'))
with open(os.path.join(OUT, 'index.json'), 'w') as fh:
    json.dump([{'name': 'Refinery from the map page', 'file': 'refinery.json',
                'description': 'The oil refinery as surveyed on 7 December: heaters, distillers A to D, coolers, '
                               'engines and tanks, with every pipe on its real blocks.'}], fh, indent=1)
print(len(nodes), 'machines,', len(links), 'pipes,', sum(1 for n in nodes if n['machine'] == 'pipe_junction'), 'junctions')
