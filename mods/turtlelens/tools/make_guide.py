"""Turn a /lens sweep results.jsonl into
  - guide.json  (the screen guide built into the Turtle Lens jar: assets/turtlelens/screens/guide.json)
  - machines.md (a readable list of every machine: what the lens can do with it and what its numbers mean)
  - machines.csv

python make_guide.py <results.jsonl> <out-folder>
Standard library only.
"""
import csv
import json
import os
import re
import sys
from collections import Counter, OrderedDict, defaultdict

# plain meanings for the names machines give their saved numbers (lower case, exact or pattern)
MEANINGS = [
    (r'^(stored)?energy(stored)?(rf|eu|fe)?$|^storedenergy(rf)?$|^power(stored)?$|^rf$|^eu$|^energybuffer$|^charge$', 'stored energy'),
    (r'^(max|maximum)(energy|power|storage|charge)|capacity$', 'energy capacity'),
    (r'^(progress|cooktime|processtime|worktime|progresstime|craftprogress|recipeprogress|crafttime|currentprogress|process|timer|ticks)$', 'work done on the current item'),
    (r'^(maxprogress|totalcooktime|cooktimetotal|cooktotal|operationlength|processtimemax|maxprocesstime|recipeduration|worktimemax|maxworktime|totaltime|maxtime|requiredprogress)$', 'work needed per item'),
    (r'^(fuel|burntime|furnaceburntime|fuelleft|burn|fueltime|remainingburntime)$', 'fuel left (ticks)'),
    (r'^(maxfuel|currentitemburntime|maxburntime|fuelmax|totalburntime)$', 'fuel value of the last fuel item'),
    (r'^(facing|rotation|direction|dir|orientation|front)$', 'which way it faces'),
    (r'redstone', 'redstone setting'),
    (r'^(active|isactive|working|isworking|running|isrunning|on|enabled|ison)$', 'working right now'),
    (r'heat|temperature|^temp$', 'heat'),
    (r'^(tier|level|upgrade(s)?|speed(upgrade)?)$', 'tier / level / upgrades'),
    (r'owner', 'owner'),
    (r'^(amount|fluidamount|tankamount|liquid|fluid)$', 'fluid amount'),
    (r'^(storedcount|count|itemcount|stored)$', 'items stored'),
    (r'^(lock|locked)$', 'locked'),
    (r'^(access|accessmode)$', 'who may use it'),
    (r'^enable(in|out)', 'auto input/output setting'),
    (r'^(creative)$', 'creative version'),
    (r'paint', 'painted look (cosmetic)'),
    (r'^(mode|workmode|machinemode)$', 'mode'),
    (r'^(energyf|storage|internalcurrentpower|mana|pow|chg|storedexp)$', 'stored energy (or mana/XP for that machine)'),
    (r'^(paused|isdisabled|disabled)$', 'switched off'),
    (r'^(powered)$', 'getting redstone power'),
    (r'^(tick_work|smeltingticks|progressticks|itemprogress|uranprogress)$', 'work done on the current item'),
    (r'^(tick_lastwork)$', 'ticks the last job took'),
    (r'^procrem$', 'work left on the current item'),
    (r'^procmax$', 'work needed per item'),
    (r'^(shulkerboxsize|inventorysize|size|tank_count)$', 'size'),
    (r'^(casingcolor|colou?r)$', 'colour (cosmetic)'),
    (r'^(frequency)$', 'frequency / channel'),
    (r'^(hasmaster|master|main)$', 'part of a multiblock'),
    (r'^(angle|rot|mirror|shift|position)$', 'placement detail'),
]
CUR = {'tick_work', 'itemprogress', 'progressticks', 'progress', 'cooktime', 'processtime', 'worktime', 'progresstime', 'craftprogress', 'recipeprogress', 'crafttime', 'currentprogress'}
MAX = {'maxprogress', 'totalcooktime', 'cooktimetotal', 'cooktotal', 'operationlength', 'processtimemax', 'maxprocesstime',
       'recipeduration', 'worktimemax', 'maxworktime', 'totaltime', 'maxtime', 'requiredprogress'}


def meaning(key):
    k = key.lower().rstrip('-+')
    for pat, m in MEANINGS:
        if re.search(pat, k):
            return m
    return None


def progress_pair(names):
    cur = [n for n in names if n.lower() in CUR]
    mx = [n for n in names if n.lower() in MAX]
    return [cur[0], mx[0]] if cur and mx else None


def main(results, out):
    rows = [json.loads(l) for l in open(results, encoding='utf-8') if l.strip()]
    os.makedirs(out, exist_ok=True)
    screens = OrderedDict()
    by_block = OrderedDict()
    numbers_by_container = defaultdict(set)
    for r in rows:
        names = r.get('numberNames') or []
        if r['result'] == 'screen' and r.get('container'):
            numbers_by_container[r['container']].update(names)
    for r in rows:
        names = r.get('numberNames') or []
        if r['result'] == 'screen' and r.get('container'):
            c = r['container']
            le = r.get('learned') or {}
            e = screens.setdefault(c, OrderedDict())
            if le.get('bars') and not e.get('bars'):
                e['bars'] = le['bars']
            if le.get('slots') and len(le['slots']) > len(e.get('slots', {})):
                sl = OrderedDict()
                plain = sum(1 for x in r.get('slots', []) if x['class'] == 'Slot')
                for k, v in le['slots'].items():
                    if v == 'special input':
                        v = 'output or special item'
                    if v == 'any item':
                        v = 'storage' if plain >= 9 else 'input'
                    sl[k] = v
                if re.search(r'ContainerFurnace|FurnaceContainer', c) and len(sl) >= 3:
                    sl['0'], sl['1'], sl['2'] = 'input', 'fuel', 'output'
                e['slots'] = sl
            if le.get('progress') and not e.get('progress'):
                e['progress'] = le['progress']
            allnames = sorted(numbers_by_container[c])
            m = OrderedDict((n, meaning(n)) for n in allnames if meaning(n))
            if m:
                e['numbers'] = m
            p = progress_pair(allnames)
            if p:
                e['progressNumbers'] = p
            e.setdefault('machines', [])
            label = '%s (%s:%d)' % (r.get('name'), r['block'], r['meta'])
            if label not in e['machines'] and len(e['machines']) < 12:
                e['machines'].append(label)
        elif r['result'] == 'data':
            m = OrderedDict((n, meaning(n)) for n in names if meaning(n))
            if m or progress_pair(names):
                e = by_block.setdefault(r['block'], OrderedDict())
                e['numbers'] = m
                p = progress_pair(names)
                if p:
                    e['progressNumbers'] = p
                e['machine'] = r.get('name')
    guide = OrderedDict()
    guide['about'] = ('Turtle Lens screen guide for Tekxit 3.14 Pi, made from a /lens sweep of every block with data. '
                      'Keys: screen container class, or block id for machines with no screen. Hand fixes go in '
                      'world/turtlelens/screens-guide.json.')
    allscreens = OrderedDict(screens)
    for b, e in by_block.items():
        if b not in allscreens:
            allscreens[b] = e
    guide['screens'] = allscreens
    with open(os.path.join(out, 'guide.json'), 'w', encoding='utf-8') as f:
        json.dump(guide, f, indent=1)

    # readable list
    res = Counter(r['result'] for r in rows)
    lines = ['# What Turtle Lens can do with each machine (Tekxit 3.14 Pi)', '',
             'Made by `/lens sweep` on a test copy: every block of the pack that holds data was placed, given energy, '
             'and looked at the way a lens turtle looks at it.', '',
             '- **screen**: the lens opens its screen: slots (with roles), and what it can read of bars, synced fields and saved numbers; it can move items in and out.',
             '- **data**: no screen it can open, but it reads energy, tanks, item slots and saved numbers.',
             '- **none**: nothing to read (decorative blocks, cables, multiblock parts, things with no screen and no stores).',
             '- **error**: the block failed when placed on its own.', '',
             'Totals: ' + ', '.join('%s %d' % (k, v) for k, v in res.most_common()), '']
    understood = Counter()
    for r in rows:
        if r['result'] != 'screen':
            continue
        le = r.get('learned') or {}
        c = screens.get(r.get('container'), {})
        if le.get('bars'):
            understood['bars named'] += 1
        elif c.get('numbers'):
            understood['meaning from named saved numbers'] += 1
        elif r.get('slots'):
            understood['slots only (storage, crafting grids)'] += 1
        else:
            understood['raw only'] += 1
    lines.append('Screens, by how much the lens understands: ' + ', '.join('%s %d' % (k, v) for k, v in understood.most_common()))
    lines.append('')
    bymod = defaultdict(list)
    for r in rows:
        bymod[r['mod']].append(r)
    with open(os.path.join(out, 'machines.csv'), 'w', newline='', encoding='utf-8') as cf:
        w = csv.writer(cf)
        w.writerow(['mod', 'block', 'meta', 'name', 'result', 'slots', 'roles', 'meanings', 'why'])
        for mod in sorted(bymod, key=lambda m: -len(bymod[m])):
            rs = bymod[mod]
            cnt = Counter(r['result'] for r in rs)
            lines.append('## %s (%s)' % (mod, ', '.join('%s %d' % (k, v) for k, v in cnt.most_common())))
            lines.append('')
            lines.append('| Machine | Result | Slots (roles) | Numbers it understands |')
            lines.append('|---|---|---|---|')
            for r in sorted(rs, key=lambda r: (r['result'] != 'screen', r['result'] != 'data', str(r.get('name')))):
                plain = sum(1 for x in r.get('slots', []) if x['class'] == 'Slot')
                roles = Counter({'special input': 'output or special item',
                                 'any item': 'storage' if plain >= 9 else 'input'}.get(s['role'], s['role']) for s in r.get('slots', []))
                rtxt = ', '.join('%d %s' % (v, k) for k, v in roles.most_common())
                names = r.get('numberNames') or []
                mt = sorted(set(meaning(n) for n in names if meaning(n)))
                lines.append('| %s `%s:%d` | %s | %s | %s |' % (str(r.get('name')).replace('|', '/'), r['block'], r['meta'], r['result'],
                                                             rtxt or '-', ', '.join(mt) or '-'))
                w.writerow([mod, r['block'], r['meta'], r.get('name'), r['result'], len(r.get('slots', [])), rtxt, '; '.join(mt),
                            r.get('why') or ''])
            lines.append('')
    with open(os.path.join(out, 'machines.md'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    print('guide entries', len(allscreens), '| results', dict(res), '| understood', dict(understood))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
