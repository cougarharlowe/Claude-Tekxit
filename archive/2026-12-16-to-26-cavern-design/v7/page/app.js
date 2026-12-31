(function () {
  const D = self.DATA, $ = q => document.querySelector(q), $$ = q => [...document.querySelectorAll(q)];
  const el = (t, a = {}, ...k) => { const e = document.createElement(t); for (const n in a) n === 'text' ? e.textContent = a[n] : n.startsWith('on') ? e.addEventListener(n.slice(2), a[n]) : e.setAttribute(n, a[n]); e.append(...k.filter(x => x != null)); return e; };
  const F = [
    { f: 4, n: 'Floor 4', c: '#8cce3c', y: 26, r: 134 }, { f: 1, n: 'Floor 1', c: '#2ca0b0', y: 53, r: 50 }, { f: 2, n: 'Floor 2', c: '#f08028', y: 44, r: 72 }, { f: 3, n: 'Floor 3', c: '#f4c83c', y: 35, r: 104 },
    { f: 5, n: 'Floor 5', c: '#5caae8', y: 17, r: 190 }, { f: 6, n: 'Sky walk', c: '#f4c83c', y: 35, r: 185 }, { f: 7, n: 'Crop tower', c: '#8cce3c', y: 57, r: 44, C: [268, 264] }].sort((a, b) => (b.f === 7) - (a.f === 7) || a.f - b.f);
  const C = [221, 271], small = matchMedia('(max-width:760px)').matches, num = n => Math.round(n).toLocaleString('en-US');

  // ------------------------------------------------------------ text
  const TXT = {
    1: ['clipped and cool', 'The top floor stays calm and even. Silverbell trees are clipped into blocks and stand in a row round the rim, over white, cyan and glowing flowers. The garden strip is only two blocks deep here, so everything is low and neat and the machine squares keep all their room.', ['The clipped row on the rim', 'Along the centre hole']],
    2: ['autumn at the works', 'Red, orange, yellow and brown trees over podzol, fallen leaves and red flowers. Squares of rusty iron plate with a brazier sit between them, so the garden looks like part of a factory. Where the pond rock hangs low there are only small trees.', ['Rusted plate court', 'Campfire with benches', 'Lanterns under the maples']],
    3: ['the stroll garden', 'Sakura, maples and firs pruned flat like old garden pines. The long yellow path hides what comes next: a raked stone garden, a tunnel of blossom, a pond with a lantern on an island, a hedge maze. Low hills behind the path make it feel deeper than it is.', ['Blossom tunnel', 'Raked stone garden', 'Hedge maze', 'Pond with a lantern island']],
    4: ['the enchanted wood', 'Tall canopy trees and rainbow oaks from the Twilight Forest in the north and east, blue and purple slime trees in the west, willows over the ponds. Fireflies, crystals and giant glowshrooms light it, so it can stay a bit dark.', ['Slime trees over the path', 'Mushroom hollow', 'Crystal garden', 'Supertree']],
    5: ['four gardens in one', 'The widest floor is split by compass. North is redwoods and firs by your waterfall. East is a palm beach with coral under the ponds. South is an orchard with cotton, barley and bees. West is a pale sky meadow of crystal and golden trees from the Aether.', ['North: redwoods and the mushroom hollow', 'East: palms on shell sand', 'South: orchard path', 'West: crystal garden', 'Walled beds, best seen from above', 'Supertree']]
  };
  const TK = { ball: 'clipped silverbell', silver: 'silverbell', maple: 'maple', autumn: 'autumn', sakura: 'sakura', pine: 'garden pine', canopy: 'canopy', rainbow: 'rainbow oak', willow: 'willow', slimeb: 'blue slime', slimep: 'purple slime', redwood: 'redwood', fir: 'fir', palm: 'palm', fruit: 'fruit', crystal: 'crystal', golden: 'golden oak' };
  const PLU = { 'Hedge maze': 'hedge mazes', 'Rusted plate court': 'rusted plate courts', 'Walled beds': 'sets of walled beds' };
  const roomsOf = P => { const c = {}; P.filter(p => p.k === 'gard').forEach(p => c[p.n] = (c[p.n] || 0) + 1); const t = Object.entries(c).sort((a, b) => b[1] - a[1]).map(([n, k]) => k === 1 ? '1 ' + (n === 'Walled beds' ? 'set of walled beds' : n.toLowerCase()) : k + ' ' + (PLU[n] || n.toLowerCase() + 's')).join(', '); return t && t + '.'; };
  const fl = $('#fl');
  for (const f of [1, 2, 3, 4, 5]) {
    const s = D.stats[f], P = D.places[f], R = D.maps[f], c = F.find(q => q.f === f).c;
    const m = el('div', { class: 'map' }, el('img', { src: `img/map-${f}.png`, alt: `Floor ${f} seen from above`, loading: 'lazy' })), ol = el('ol');
    P.filter(p => !p.hide).forEach((p, i) => {
      const x = (p.x - C[0] + R + .5) / (2 * R + 1) * 100, z = (p.z - C[1] + R + .5) / (2 * R + 1) * 100;
      const on = x > 1 && x < 99 && z > 1 && z < 99; if (on) m.append(el('b', { style: `left:${x.toFixed(1)}%;top:${z.toFixed(1)}%`, text: i + 1 }));
      ol.append(el('li', {}, el('span', { text: i + 1 }), p.n + (on ? '' : ', off this map')));
    });
    const sz = s.plot_sizes, sh = n => Math.round(100 * n / s.total) + '%';
    fl.append(el('article', { class: 'floor' }, el('figure', {}, m), el('div', {}, el('h3', {}, el('i', { class: 'chip', style: `--c:${c}` }), `Floor ${f}: ${TXT[f][0].toLowerCase()}`), el('div', { class: 'facts' },
      el('span', {}, el('b', { text: s.n_plots }), ' plots, about ' + num(sz[0]) + ' to ' + num(sz[3]) + ' blocks'), el('span', {}, el('b', { text: sh(s.plots) }), ' plots'), el('span', {}, el('b', { text: sh(s.garden) }), ' garden'), el('span', {}, el('b', { text: sh(s.paths) }), ' paths'), el('span', {}, el('b', { text: sh(s.buildings) }), ' buildings'), el('span', {}, el('b', { text: s.trees }), ' trees')),
      el('p', { text: TXT[f][1] }), el('p', { class: 'rooms' }, el('b', { text: 'Trees: ' }), Object.entries(s.tree_kinds).sort((a, b) => b[1] - a[1]).map(([k, n]) => n + ' ' + TK[k]).join(', ') + '.'), roomsOf(P) ? el('p', { class: 'rooms' }, el('b', { text: 'Garden rooms: ' }), roomsOf(P)) : null, el('button', { class: 'b', style: 'color:#fff', onclick: () => { go(f); $('#view').scrollIntoView(); } }, el('i', { style: `--c:${c}` }), 'See it in 3D'), ol), el('div', { class: 'shots', style: `--n:${TXT[f][2].length === 6 ? 3 : TXT[f][2].length}` }, ...TXT[f][2].map((t, i) => el('figure', {}, el('img', { src: `img/g${f}-${i + 1}.webp`, alt: `Floor ${f}: ${t.toLowerCase()}`, loading: 'lazy', width: 900, height: 567, style: 'height:auto' }), el('figcaption', { text: t }))))));
  }
  fl.append(el('article', { class: 'floor' }, el('div', { style: 'grid-column:1/-1' }, el('h3', {}, el('i', { class: 'chip', style: '--c:#f4c83c' }), 'Sky walk: hanging gardens'), el('p', { style: 'margin-top:8px', text: 'Sakura, purple and green leaves hang one to six blocks under the edges of the walkway, with firefly jars among them. You see them from floors 4 and 5 below. Their colour changes per quarter.' }), el('button', { class: 'b', style: 'color:#fff', onclick: () => { go(6); $('#view').scrollIntoView(); } }, el('i', { style: '--c:#f4c83c' }), 'See it in 3D')),
    el('div', { class: 'shots', style: '--n:2' }, ...['From under the south-west corner', 'Along the south side'].map((t, i) => el('figure', {}, el('img', { src: `img/g6-${i + 1}.webp`, alt: 'Sky walk with hanging leaves and lamps', loading: 'lazy', width: 900, height: 567, style: 'height:auto' }), el('figcaption', { text: t }))))));
  const asks = [
    ['Complete floor 1\'s circle', 'Done. 3,761 blocks of floor all round the hole, 14 plots, four stairs down. About 430 blocks of leftover rock on top of it get cleared.'],
    ['An arboretum that works like a biosphere, with room to build underneath', 'One glass dome round the rubber farm, and a tall glass room below it that stands on floor 2.'],
    ['Your crop tower and the grassoline plant, with your own outside kept', 'In the plan since Dec 30. Your exterior on both buildings, block for block, and my rework inside: four levels round the giant tree with 650 crops, and the grassoline plant on the glass floor under the rubber farm.'],
    ['Steel tank wall as the bracing accent, in painted cobble', '1,860 blocks of cobble painted as steel tank wall. Paint those in their own batch, because painted basalt uses the same block.'],
    ['No rock inside the borders of the crop tower plan', 'The turtles have a list of 6,681 blocks. Only the curved cavern wall and the reactor pool with its rock stay.'],
    ['No collisions between the arboretum and the floor plans, and a real room at the bottom', 'The room goes all the way down to floor 2, 13 high in the middle, outside floor 1\'s circle. No plan shares a block with it.'],
    ['Glass floor in the bottom room, to see through to the next floor', '357 blocks of shale glass between basalt beams. You look down onto the garden and into the Prism Lab on floor 3.'],
    ['Placed polished basalt is only a placeholder', 'The turtles have a list of about 7,200 blocks that already sit where this plan wants polished basalt. The other 8,300 or so on these floors can come up.'],
    ['Go into depth on each floor, with unique trees, plants and mod items as decoration', 'New in this version. Five themes, 661 trees, about 12,500 small plants, 469 lanterns and firefly jars, and benches or bird baths every ten steps or so along the paths.'],
    ['Use the decor items effectively', 'Each item has one job. Lanterns mark the path edge, glowstone hides under leaf carpet to light the beds, boulders come in threes, and rusty plate and braziers appear only on the factory floor.'],
    ['Mix wandering paths and rigid plots, with room for gardens and unique builds', 'Straight 30-block squares near the hole, wandering loops outside them. Gardens cover about 18% of the five floors, with ponds, pavilions, an amphitheatre and ten moon gates.'],
    ['Use a lot of the new buildings', '27 of 36 are placed. Every one has a path running round it. The nine spares are marked below.'],
    ['Keep the Fuller sphere', 'Same shell, now the end point of the east path on floor 4. I added doorways, a garden floor and a stair.'],
    ['Paths 3 wide, glass centre, marble sides', 'Every path. The glass colour changes per floor so you always know where you are.'],
    ['Marble dent along the paths, marble panel for the rest of the white', '32,008 marble dent for the edges of the paths, the sides of the stairs and the outer row of the sky walk. 76,209 marble panel for all other white. The platforms alone take about 24,700 dent and 16,000 panel.'],
    ['Painted cobble for the basalt you don\'t have yet', '126,840 of the 143,454 polished basalt blocks are now cobble painted as polished basalt in the Ender IO painting machine. Real basalt goes on floors 1 to 3 and the arboretum, painted cobble on floors 4 and 5, the sky walk and the library buildings.'],
    ['Real marble, and glowstone for the lights', 'All the marble is real, chiseled from the raw marble in your black hole controller. The 8,215 lights are glowstone painted as sea lantern, which still glows.'],
    ['Basalt pads, marble walls and accents', 'Pads are polished basalt, as you switched to on Dec 20. Walls, borders and edges are marble panel.'],
    ['Top floor uniform, lower floors more unique', 'Floor 1 is one even grid of squares, now a full circle. Each floor below gets looser and larger.'],
    ['Line up with the centre hole, then flow into something abstract', 'The squares are centred on the hole, the main paths cross there, and landmarks stand where they end.'],
    ['Big squares as the base, big and small plots, unique shapes only sprinkled in', '229 plots. About four in ten squares stay whole. The rest split into quarters, ninths, diagonals like your brain room, or a round-cornered pod.'],
    ['Curves around single buildings', 'The path round each building follows its outline.'],
    ['Stairs throughout', '27 stairs between the floors, the stair round the tree in the crop tower and the stairs in the arboretum.'],
    ['Biospheres by the tree farm', 'The arboretum stands over the farm. On Dec 30 the crop tower took the place of the two bio domes north of it. The stepped greenhouse stays where it was.'],
    ['No spires, random courtyards', 'No obelisks or posts. Courtyards became gardens in random places. The Signal Crown from your library still has three short masts.'],
    ['Factories based on real ones', 'Zollverein, the Vienna Gasometers, CopenHill, Bombay Sapphire, Van Nelle and others, listed further down.'],
    ['Build up into the open space, float things off the platforms', 'Six buildings hover at floor 3 height, joined by a walkway. There are also 18 balconies and two hanging pods.'],
    ['Separate plans per layer', '92 files. Ground, trees and garden rooms are separate now, so you can plant a floor later without touching the rest.']];
  $('#asks').append(...asks.flatMap(([a, b]) => [el('dt', { text: a }), el('dd', { text: b })]));
  const li = (h, t) => el('li', {}, el('b', { text: h + ' ' }), t);
  $('#rev1').append(
    li('Thirteen had no way in.', 'Nautilus, Trillium, Tidal Lens, Helios, Event Horizon, Dynamo Reef, Signal Crown, Prism Lab, Echo Vault, Atlas Loom, Night Ferry, Tessera and Aurora were sealed. I cut doorways and added ladders in my copies. Your originals are unchanged.'),
    li('One is still partly closed.', 'Event Horizon opens up to about half of its rooms. The inner core chamber stays sealed.'),
    li('They fit your floors well.', 'Most are 8 blocks high, which is exactly the gap between two floors.'));
  $('#rev2').append(
    li('Four want to be sunk.', 'Sunken Orchard, Crucible, Echo Vault and Tidal Lens go below floor level, so they only work on floor 5, where there is rock to dig.'),
    li('Nine did not fit.', 'Manta, Eden Lantern, Tidal Lens, Stillwater, Helios, Switchyard, Glasswing, Hammerhead and Arc Foundry are spare. The big ones need more open floor than is left.'),
    li('Not checked:', 'power, network channels and machine spacing inside the buildings. The library plans 110 channels for 16 of them, and moving a building changes its cable run.'));
  for (const a of D.own) a.from = /^set at/.test(a.after) ? 'S' + a.after.slice(1) : 'After ' + a.after;
  const L = $('#lib'), filt = $('#filt'); let cur = 'all';
  const sets = { all: ['All 36', () => 1], used: ['Placed (27)', b => b.f], spare: ['Spare (9)', b => !b.f], door: ['Needed a door (13)', b => b.before === 0] };
  const draw = () => {
    L.replaceChildren(...D.lib.filter(sets[cur][1]).map(b => el('article', { class: 'card' }, el('img', { src: PICS[b.img], alt: b.n, loading: 'lazy' }), el('div', {}, el('h3', { text: b.n }), el('p', { class: 'at', text: b.at ? 'On ' + (b.f === 6 ? 'the sky walk' : b.at) : 'Spare' }),
      el('p', { text: `${b.mod[0].toUpperCase() + b.mod.slice(1)}. ${b.size[0]} by ${b.size[1]}, ${b.size[2]} high.` }), b.doors || b.lad ? el('p', { text: `Added ${[b.doors && b.doors + (b.doors > 1 ? ' doorways' : ' doorway'), b.lad && b.lad + (b.lad > 1 ? ' ladders' : ' ladder')].filter(Boolean).join(' and ')}.` }) : null))));
    filt.replaceChildren(...Object.entries(sets).map(([k, v]) => el('button', { 'aria-pressed': k === cur, onclick: () => { cur = k; draw(); }, text: v[0] })));
  }; draw();
  $('#own').append(...D.own.map(a => el('article', { class: 'card' }, el('img', { src: PICS[a.img], alt: a.n, loading: 'lazy' }), el('div', {}, el('h3', { text: a.n }), el('p', { class: 'at', text: a.from }), el('p', { text: a.t })))));
  $('#ideas').append(...[
    ['Ring railway.', 'A Railcraft line round floor 5 with stations at the flower dome, cooling tower and gas holder.'],
    ['Gardens that work.', 'Put Botania mana flowers among the drifts and let the orchard feed your kitchen, so the paths run through your farms.'],
    ['Glowing river.', 'Run water under the glass on one floor 5 loop, lit from below.'],
    ['Harbour in the wall.', 'Dig bays into the cavern wall for the spare ships: Manta, Hammerhead and Glasswing.'],
    ['Sky gardens.', 'Plant the roofs of the long library halls and bridge between them.'],
    ['Waterfall terrace.', 'A stepped viewing garden at the north edge of floor 3, facing your waterfall.']].map(([a, b]) => li(a, b)));
  $('#qs').append(
    li('Which way do the machines face?', 'A plan can\'t set which seed goes in, or which way machines and dynamos face. Tell me if you want a step by step list for setting up the crop tower and the grassoline plant.'),
    li('Do the masts on the Signal Crown stay?', 'You asked for no spires, and that library building has three short masts. I can cut them off in my copy.'));
  const ft = (id, h, rows) => $(id).append(el('tr', {}, ...h.map(x => el('th', { text: x }))), ...rows.map(([n, c, w, u]) => el('tr', {}, el('td', {}, el('i', { class: 'chip', style: `--c:${c}` }), n), el('td', { text: w }), el('td', { text: u }))));
  ft('#near', ['What', 'Where, as x, y, z', 'Where I used it'], D.found.near); ft('#far', ['What', 'Comes from', 'Where I used it'], D.found.far);
  const src = (t, u) => el('a', { href: u, text: t });
  $('#gi').append(...[
    ['Supertrees', src('Gardens by the Bay, Singapore', 'https://ingenia.org.uk/articles/singapores-supertrees/'), 'Their hollow cores carry ducts and exhaust from the plant rooms, with planting on the outside. Yours do the same job: the trunk has a one-block shaft for a pipe or cable. Two on floor 4 and five on floor 5.'],
    ['Walled beds seen from above, and rusty plates', src('Duisburg-Nord steelworks park', 'https://www.gooood.cn/en/landschaftspark-duisburg-nord-by-latz-partner.htm'), 'Old ore bunkers became gardens you look down into, and a square was paved with worn iron plates. This is the closest match to your factory look, so floor 2 has the plate courts and floors 4 and 5 have the walled beds.'],
    ['Valley of trees with paths through it', src('Jewel, Changi Airport', 'https://dirt.asla.org/2019/04/08/singapores-new-garden-airport/'), 'A forest that climbs in terraces round a waterfall. The redwoods and firs on floor 5 gather by your waterfall, with low hills behind the paths.'],
    ['Hide and reveal', src('Japanese garden design', 'https://www.bbg.org/article/authenticity_in_japanese_landscape_design'), 'Curves hide the next view, and rocks and trees sit in uneven triangles. Boulders and garden pines on floor 3 follow that, and tunnels and moon gates sit on the bends.'],
    ['A path that goes from formal to loose', src('The garden path', 'https://najga.org/reference/the-garden-path'), 'Straight squares near the hole, wandering paths in the garden belt.'],
    ['Drifts instead of rows', document.createTextNode('Meadow planting, as Piet Oudolf does it'), 'A base of fern and grass, long drifts of one flower through it, and single glowing flowers scattered on top.']
  ].flatMap(([a, s, t]) => [el('dt', {}, a, el('br'), el('span', { style: 'font-weight:400;font-size:15px' }, s)), el('dd', { text: t })]));
  const T = D.rows.reduce((a, r) => a + r.blocks, 0);
  $('#files').textContent = `${D.rows.length} layers, about ${num(T / 1000)}k blocks if you built everything. They use the same .pbs format as your library, and I read each one back to check it. A floor is up to seven files: plots, paths, garden ground, plot buildings, rim, trees and flowers, and garden rooms. Build them in that order. The crop tower and arboretum together are 17. Each library building and landmark is its own file.`;
  const tr = (c, h) => el('tr', {}, ...c.map((x, i) => el(h ? 'th' : 'td', typeof x === 'number' || h && i > 1 ? { class: 'n' } : {}, typeof x === 'number' ? num(x) : x)));
  $('#rows').append(tr(['Plan', 'What it is', 'Corner x, y, z', 'Blocks'], 1), ...D.rows.map(r => tr([r.plan, r.title, `${r.x}, ${r.y}, ${r.z}`, r.blocks])));
  $('#blocks').append(tr(['Block', 'Meta', 'Count', 'Stacks'], 1), ...D.totals.map(([a, b, c]) => tr([a, String(b), c, Math.ceil(c / 64)])));

  // ------------------------------------------------------------ 3D
  const stage = $('#stage'), msg = $('#msg'), pinsBox = $('#pins'), info = $('#info');
  const bar = $('#floors'); let mode = 0, want = 0;
  for (const q of [{ f: 0, n: 'Whole cavern' }, ...F]) bar.append(el('button', { class: 'b', 'data-f': q.f, 'aria-pressed': 'false', onclick: () => go(q.f) }, q.c ? el('i', { style: `--c:${q.c}` }) : null, q.n));
  const dead = t => { msg.textContent = t; };
  let S, ctl; const G = {}, layers = { garden: true, buildings: true, trees: true }; let names = false, walking = false, wt = 0, last = 0, yaw = 0, spread = 0, dirty = true;
  try {
    if (!self.THREE || !THREE.OrbitControls) throw 0; if (!self.DecompressionStream) throw 0;
    S = Stage($('#c'), { bg: 0x0f1417, map: small ? 2048 : 4096, fov: 34 });
  } catch (e) { dead('The 3D view could not start in this browser. The maps below show every floor.'); self.go = () => { }; }
  function go(f) { if (S) show(f); }
  const tick = () => new Promise(r => setTimeout(r));
  function script(f) { return new Promise((ok, no) => { if (self.CAV && CAV[f]) return ok(); const s = el('script', { src: `floor-${f}.js` }); s.onload = ok; s.onerror = no; document.head.append(s); }); }
  async function load(f, lite) {
    if (G[f] && !(G[f].lite && !lite)) return;
    if (G[f]) drop(f);
    await script(f); const o = { lite, m: [] };
    for (const g of CAV[f]) { if (lite && ['garden', 'trees', 'decor'].includes(g.l)) continue; const m = Vox.mesh(await Vox.decode(g.g), D.pal), q = S.group(m, g.floor || g.l === 'plate' || g.l === 'walk'); q.visible = false; o.m.push({ l: g.l, q }); await tick(); }
    G[f] = o;
  }
  function drop(f) { if (!G[f]) return; for (const { q } of G[f].m) { q.children.forEach(c => c.geometry.dispose()); S.s.remove(q); } delete G[f]; }
  const kind = l => l === 'garden' || l === 'decor' ? 'garden' : l === 'trees' ? 'trees' : ['buildings', 'plots', 'domes', 'spiral'].includes(l) ? 'buildings' : '';
  const lift = f => mode === 0 ? spread * ({ 1: 4, 2: 3, 3: 2, 6: 2, 4: 1, 5: 0, 7: 5 })[f] : 0;
  function vis() {
    for (const f in G) for (const { l, q } of G[f].m) { const on = mode === 0 ? +f < 10 && l !== 'near' : mode === 7 ? before ? +f > 10 : +f === 1 || +f === 7 : +f === mode || mode === 6 && +f === 3; q.visible = on && (kind(l) ? layers[kind(l)] : true); q.position.y = lift(f); }
    S.r.shadowMap.needsUpdate = true; dirty = true;
  }
  async function show(f) {
    const my = ++want; stopWalk(); info.hidden = true;
    $$('#floors .b').forEach(b => b.setAttribute('aria-pressed', +b.dataset.f === f));
    const list = f === 0 ? [5, 4, 3, 2, 1, 7, 6] : f === 6 ? [3, 6] : f === 7 ? before ? [71, 77] : [1, 7] : [f];
    try {
      if (small || f !== 0) for (const g in G) if (!list.includes(+g) && (small || Object.keys(G).length > 3)) drop(+g);
      for (const g of list) { if (my !== want) return; if (!G[g] || G[g].lite && f !== 0) msg.textContent = f === 0 ? `Drawing ${({ 6: 'the sky walk', 7: 'the crop tower' })[g] || 'floor ' + g}…` : 'Drawing…'; await tick(); await load(g, small && f === 0); }
    } catch (e) { dead('This floor did not load. Reload the page to try again.'); return; }
    if (my !== want) return;
    mode = f; msg.textContent = f === 0 && small ? 'Gardens are left out of this view on small screens.' : ''; stage.classList.add('live');
    $('#spr').hidden = f !== 0; $('#walk').hidden = f === 0 || f === 7 && before; $('#cut').hidden = $('#before').hidden = f !== 7; cutAt(f === 7 && opened);
    frame(); vis(); pins();
  }
  let opened = true, before = false; const plane = S && new THREE.Plane(new THREE.Vector3(-1, 0, 0), 273.02);
  function cutAt(on) { S.r.clippingPlanes = on ? [plane] : []; $('#cut').setAttribute('aria-pressed', opened); $('#cut').textContent = opened ? 'Close it up' : 'Cut it open'; S.r.shadowMap.needsUpdate = true; dirty = true; }
  function frame(top, keep) {
    const q = F.find(x => x.f === mode) || { y: 30, r: 190 }, K = q.C || C, a = stage.clientWidth / stage.clientHeight, up = mode === 0 ? spread * 2 : 0, R = q.r + up * .75;
    const d = R * (a > 1.35 ? 2.5 : 3.2 / Math.max(a, .55)), dir = keep ? S.cam.position.clone().sub(ctl.target).normalize() : top ? new THREE.Vector3(0, 1, .002) : (mode === 7 ? opened ? new THREE.Vector3(.93, .24, .3) : new THREE.Vector3(-.62, .5, .66) : new THREE.Vector3(-.42, .56, .72)).normalize();
    S.cam.fov = 34; S.cam.near = 1; ctl.enabled = true;
    ctl.target.set(K[0], q.y + up - (top ? 0 : q.r * .03), K[1] + (top || keep || q.C ? 0 : q.r * .09));
    S.cam.position.copy(ctl.target).addScaledVector(dir, top ? R * (a > 1 ? 3.45 : 3.5 / a) : d);
    ctl.maxDistance = R * 7; S.cam.updateProjectionMatrix(); S.light([K[0], q.y + up * .5, K[1]], R * 1.25, mode === 7 && opened ? [.8, 1, .3] : undefined); ctl.update(); dirty = true;
  }
  let pinned = [];
  function pins() {
    pinsBox.replaceChildren(); pinned = []; if (!names || walking) { dirty = true; return; }
    for (const f of mode === 0 ? [1, 2, 3, 4, 5, 6, 7] : mode === 6 ? [6] : [mode]) for (const p of f === 7 && before ? [] : D.places[f] || []) {
      if (mode === 0 && p.r < 22 || p.n === 'Pond' || mode === 7 && opened && p.x > 273) continue;
      const b = el('button', { class: p.k, text: p.n, onclick: () => tell(p) }); pinsBox.append(b); pinned.push([b, p, f]);
    } dirty = true;
  }
  function tell(p) {
    const b = D.lib.find(x => x.n === p.n), a = D.own.find(x => x.n === p.n); info.replaceChildren(); info.hidden = false;
    if (b || a) info.append(el('img', { src: PICS[(b || a).img], alt: '' }));
    info.append(el('h3', { text: p.n }), el('p', { text: b ? `For ${b.mod}: ${b.use.join(', ').toLowerCase()}.` : a ? `${a.from}. ${a.t}` : p.t || 'Kept from version 4.' }), el('button', { text: 'Close', onclick: () => { info.hidden = true; } }));
  }
  const V = S && new THREE.Vector3();
  function place() {
    const w = stage.clientWidth, h = stage.clientHeight, used = [];
    const o = pinned.map(([b, p, f]) => { V.set(p.x, p.y + 2 + lift(f), p.z).project(S.cam); return [b, V.z, (V.x + 1) / 2 * w, (1 - V.y) / 2 * h]; }).sort((a, b) => a[1] - b[1]);
    for (const [b, z, x, y] of o) {
      const bw = b.offsetWidth, bh = b.offsetHeight, X = Math.round(x - bw / 2), Y = Math.round(y - bh), hit = z > 1 || X < 2 || Y < 2 || X + bw > w - 2 || Y + bh > h - 2 || used.some(u => X < u[0] + u[2] + 3 && X + bw + 3 > u[0] && Y < u[1] + u[3] + 2 && Y + bh + 2 > u[1]);
      b.style.visibility = hit ? 'hidden' : 'visible'; b.style.transform = `translate(${X}px,${Y}px)`; if (!hit) used.push([X, Y, bw, bh]);
    }
  }
  // walking
  const at = t => { const T = D.tours[mode], n = T.length, k = Math.floor(t), a = T[Math.min(k, n - 1)], b = T[Math.min(k + 1, n - 1)], u = t - k; return a.map((v, i) => v + (b[i] - v) * u); };
  function startWalk() {
    walking = true; wt = 0; yaw = 0; ctl.enabled = false; cutAt(false); S.cam.fov = small ? 74 : 62; S.cam.near = .1; S.cam.updateProjectionMatrix(); S.r.setClearColor(0x223038); S.s.fog = new THREE.Fog(0x223038, 40, 330);
    S.mS.needsUpdate = S.mG.needsUpdate = S.mP.needsUpdate = true; $('#walk').setAttribute('aria-pressed', 'true'); $('#walk').textContent = 'Stop walking'; $('#spd').hidden = false; info.hidden = true; pins(); last = performance.now();
    msg.textContent = 'Drag to look around.'; setTimeout(() => { if (walking) msg.textContent = ''; }, 4000);
  }
  function stopWalk() {
    if (!walking) return; walking = false; cutAt(mode === 7 && opened); S.s.fog = null; S.r.setClearColor(0x0f1417); S.mS.needsUpdate = S.mG.needsUpdate = S.mP.needsUpdate = true; $('#walk').setAttribute('aria-pressed', 'false'); $('#walk').textContent = 'Walk the path'; $('#spd').hidden = true; msg.textContent = '';
  }
  function step(now) {
    const dt = Math.min(.1, (now - last) / 1000); last = now; const T = D.tours[mode], n = T.length - 1; wt += dt * $('#spd input').value / 2;
    if (wt >= n) wt = 0; const p = at(wt), y = p.length > 2 ? p[2] + 1.65 : F.find(q => q.f === mode).y + (mode === 6 ? 3.6 : 2.65), q = at(Math.min(n, wt + (mode === 7 ? 2 : 5))), r = at(Math.min(n, wt + (mode === 7 ? 4 : 9)));
    const dir = Math.atan2((q[0] + r[0]) / 2 - p[0], (q[1] + r[1]) / 2 - p[1]) + yaw; if (step.d === undefined || wt < .1) step.d = dir;
    let e = dir - step.d; e = Math.atan2(Math.sin(e), Math.cos(e)); step.d += e * Math.min(1, dt * 3.2);
    S.cam.position.set(p[0], y, p[1]); S.cam.lookAt(p[0] + Math.sin(step.d) * 10, y - .35 - (p[3] || 0) * 7.5 + (p.length > 2 ? (r[2] - p[2]) * .55 : 0), p[1] + Math.cos(step.d) * 10); S.cam.updateMatrixWorld(); dirty = true;
  }
  if (S) {
    ctl = new THREE.OrbitControls(S.cam, $('#c')); ctl.enableDamping = true; ctl.dampingFactor = .09; ctl.maxPolarAngle = 1.54; ctl.minDistance = 12; ctl.screenSpacePanning = false; ctl.enableZoom = matchMedia('(pointer:coarse)').matches; $('#c').addEventListener('focus', () => { ctl.enableZoom = true; }); $('#c').addEventListener('pointerdown', () => { ctl.enableZoom = true; }); stage.addEventListener('pointerleave', e => { if (e.pointerType === 'mouse') ctl.enableZoom = false; }); ctl.addEventListener('change', () => { dirty = true; });
    const size = () => { const w = stage.clientWidth, h = stage.clientHeight; S.r.setPixelRatio(Math.min(devicePixelRatio, small ? 1.75 : 2)); S.r.setSize(w, h, false); S.cam.aspect = w / h; S.cam.updateProjectionMatrix(); dirty = true; };
    new ResizeObserver(size).observe(stage); size();
    let vis_ = true; new IntersectionObserver(e => { vis_ = e[0].isIntersecting; last = performance.now(); }).observe(stage);
    const loop = now => { requestAnimationFrame(loop); if (!vis_) return; if (walking) step(now); else if (stage.classList.contains('live')) ctl.update(); if (dirty) { dirty = false; S.r.render(S.s, S.cam); if (pinned.length) place(); } };
    requestAnimationFrame(loop);
    let px = null; const cv = $('#c');
    cv.addEventListener('pointerdown', e => { px = e.clientX; }); addEventListener('pointerup', () => { px = null; }); addEventListener('pointercancel', () => { px = null; });
    cv.addEventListener('pointermove', e => { if (walking && px !== null) { yaw -= (e.clientX - px) * .006; px = e.clientX; } });
    cv.addEventListener('keydown', e => { const k = e.key, o = ctl.target, v = S.cam.position.clone().sub(o); if (walking) { if (k === 'ArrowLeft') yaw += .15; else if (k === 'ArrowRight') yaw -= .15; else return; e.preventDefault(); return; }
      const s = new THREE.Spherical().setFromVector3(v); if (k === 'ArrowLeft') s.theta -= .12; else if (k === 'ArrowRight') s.theta += .12; else if (k === 'ArrowUp') s.phi = Math.max(.05, s.phi - .08); else if (k === 'ArrowDown') s.phi = Math.min(1.53, s.phi + .08); else if (k === '+' || k === '=') s.radius *= .88; else if (k === '-') s.radius *= 1.13; else return;
      e.preventDefault(); S.cam.position.copy(o).add(v.setFromSpherical(s)); dirty = true; });
    $('#walk').onclick = () => { if (!mode) return; if (walking) { stopWalk(); frame(); pins(); } else startWalk(); };
    $('#cut').onclick = () => { opened = !opened; if (walking) { stopWalk(); } cutAt(opened); frame(); pins(); };
    $('#before').onclick = () => { before = !before; $('#before').setAttribute('aria-pressed', before); show(7); };
    $('#top').onclick = () => { stopWalk(); frame(true); pins(); };
    $('#names').onclick = e => { names = !names; e.currentTarget.setAttribute('aria-pressed', names); if (names && walking) { stopWalk(); frame(); } pins(); };
    $$('[data-l]').forEach(b => b.onclick = () => { layers[b.dataset.l] = !layers[b.dataset.l]; b.setAttribute('aria-pressed', layers[b.dataset.l]); vis(); });
    $('#spr input').oninput = e => { spread = +e.target.value; vis(); frame(false, true); };
    self.go = go; self.CAVE = { S, jump: t => { wt = t; step.d = undefined; dirty = true; }, get ctl() { return ctl; }, G, state: () => ({ mode, walking, wt, names }) };
    const start = () => show(3); 'IntersectionObserver' in self ? new IntersectionObserver((e, o) => { if (e[0].isIntersecting) { o.disconnect(); start(); } }).observe(stage) : start();
  }
})();
