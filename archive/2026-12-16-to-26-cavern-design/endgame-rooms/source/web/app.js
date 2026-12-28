'use strict';
{
const $ = s => document.querySelector(s), byId = Object.fromEntries(ROOMS.map(r => [r.id, r]));
const el = (tag, props = {}, ...kids) => { const e = document.createElement(tag); for (const k in props) k in e ? e[k] = props[k] : e.setAttribute(k, props[k]); e.append(...kids); return e; };
const file = {}, script = src => file[src] ||= new Promise((ok, no) => { const s = el('script', { src }); s.onload = ok; s.onerror = () => { delete file[src]; no(new Error('Could not load ' + src)); }; document.head.append(s); });
const roomData = {}, floorData = {}; self.ROOM = d => { roomData[d.id] = d; }; self.FLOOR = d => { floorData[d.f] = d; };
const still = matchMedia('(prefers-reduced-motion: reduce)').matches, VERD = { keep: 'Keep', change: 'Change', skip: 'Skip' }, FACING = ['south', 'west', 'north', 'east'];
const say = t => { $('#msg').textContent = t; clearTimeout(say.t); if (t) say.t = setTimeout(() => { $('#msg').textContent = ''; }, 6000); };
let cur = byId[location.hash.slice(1)] || ROOMS[0];

// ------------------------------------------------------------------ what you picked: kept on this device at once, and in the page's store
const KEY = 'endgame-rooms-v1'; let mine = {}, db = null; const busy = {}, again = {};
try { mine = JSON.parse(localStorage.getItem(KEY)) || {}; } catch (e) { mine = {}; }
const keepLocal = () => { try { localStorage.setItem(KEY, JSON.stringify(mine)); } catch (e) { /* no storage here: the page still works */ } };
const pick = id => mine[id] || {};
function change(id, part) { mine[id] = { ...pick(id), ...part, u: Date.now(), open: 1 }; keepLocal(); push(id); marks(); list(); if (id === cur.id) mineNow(); }
async function push(id) {
  if (!db) { sync(); return; } if (busy[id]) { again[id] = 1; return; } busy[id] = 1; const m = mine[id], u = m.u; sync('Saving…');
  try { await db.doc('rooms/' + id).set({ v: m.v || '', n: m.n || '', p: m.p || null, u }); if (mine[id].u === u) { delete mine[id].open; keepLocal(); } sync(); }
  catch (e) { sync('Could not save just now. Your list is still on this device, and Copy my list always works.'); }
  busy[id] = 0; if (again[id]) { again[id] = 0; push(id); }
}
function sync(t) { const s = t || (db ? 'Saved with this page. I can read your list from here.' : 'Saved on this device only. Copy your list and paste it to me when you are done.'); $('#sync').textContent = s; $('#saved').textContent = pick(cur.id).u ? t || (db ? 'Saved.' : 'Saved on this device.') : ''; }
(async () => {
  try { db = self.claude && await claude.use('db'); } catch (e) { db = null; } sync(); if (!db) return;
  db.collection('rooms').onSnapshot(s => {
    const was = JSON.stringify(pick(cur.id).p || null); for (const d of s.docs) { const v = d.data(), m = mine[d.id]; if (!byId[d.id] || !v || typeof v !== 'object' || m && (m.u || 0) >= (v.u || 0)) continue; mine[d.id] = { v: VERD[v.v] ? v.v : '', n: String(v.n || ''), p: v.p && floorOk(v.p) ? { f: +v.p.f, x: +v.p.x, z: +v.p.z, t: +v.p.t } : null, u: +v.u || 0 }; }
    keepLocal(); marks(); list(); mineNow(); paint(); sync(); if (R && was !== JSON.stringify(pick(cur.id).p || null)) mapRoom();
    if (!s.metadata || !s.metadata.fromCache) for (const id in mine) if (mine[id].open && byId[id]) push(id);
  }, () => sync('Could not load the saved list. What you pick now stays on this device.'));
})();
const floorOk = p => [1, 2, 3, 4, 5].includes(+p.f) && isFinite(p.x) && isFinite(p.z) && [0, 1, 2, 3].includes(+p.t);
const placeText = p => p ? `Floor ${p.f}, middle at x ${p.x}, z ${p.z}, door facing ${FACING[p.t]}` : '';

// ------------------------------------------------------------------ strip of rooms
const strip = $('#strip'), tile = {};
for (const r of ROOMS) { const b = el('button', { type: 'button', onclick: () => { location.hash = r.id; if (r === cur) $('#view').scrollIntoView({ block: 'nearest' }); } }, el('img', { src: 'img/thumbs.webp', alt: '', style: `object-position:0 ${ROOMS.indexOf(r) / (ROOMS.length - 1) * 100}%` }), el('b', { textContent: r.n }), el('span', { textContent: r.m })); tile[r.id] = b; strip.append(b); }
function marks() { for (const r of ROOMS) { const b = tile[r.id], m = pick(r.id), t = [VERD[m.v], m.p && 'floor ' + m.p.f].filter(Boolean).join(', '); let i = b.querySelector('i'); if (!t) { if (i) i.remove(); continue; } if (!i) b.append(i = el('i')); i.textContent = t; } }
const slide = d => strip.scrollBy({ left: d * strip.clientWidth * .85, behavior: still ? 'auto' : 'smooth' });
$('#prev').onclick = () => slide(-1); $('#next').onclick = () => slide(1);
strip.addEventListener('keydown', e => { const d = { ArrowRight: 1, ArrowLeft: -1 }[e.key]; if (!d) return; e.preventDefault(); const q = [...strip.children], i = q.indexOf(document.activeElement); const n = q[Math.max(0, Math.min(q.length - 1, i + d))]; n.focus(); n.scrollIntoView({ inline: 'nearest', block: 'nearest' }); });
$('#all').onclick = e => { const on = strip.classList.toggle('all'); e.currentTarget.setAttribute('aria-pressed', on); if (on) strip.scrollIntoView({ block: 'start' }); };

// ------------------------------------------------------------------ 3D
const stage = $('#stage'), canvas = $('#c'), T = self.THREE; let S = null, orbit = null, R = null, cut = { h: 99, z: 99 }, mode = 'orbit', raf = 0, dirty = 1, labels = [], look = null, last = 0;
const keys = new Set(), stick = { x: 0, y: 0 }, V3 = T && new T.Vector3(); let walker = null, me = null;
function make() {
  if (S) return S; if (!T || !self.View) throw new Error('no 3D'); S = View.stage(canvas); orbit = new T.OrbitControls(S.cam, canvas); Object.assign(orbit, { enableDamping: !still, dampingFactor: .12, minDistance: 3, maxDistance: 110, maxPolarAngle: 1.54, zoomSpeed: .8, rotateSpeed: .75 });
  orbit.addEventListener('change', wake); new ResizeObserver(fit).observe(stage); return S;
}
function fit() { if (!S) return; const w = stage.clientWidth, h = stage.clientHeight; if (!w || !h) return; S.size(w, h, Math.min(devicePixelRatio || 1, 2, Math.sqrt(2.4e6 / (w * h)))); lens(); wake(); }
function lens() { if (!S || !look) return; const a = S.cam.aspect, v = look.fov * Math.PI / 180; S.cam.fov = a >= 1.5 ? look.fov : Math.min(mode === 'walk' ? 92 : 78, 2 * Math.atan(Math.tan(v / 2) * Math.pow(1.5 / a, mode === 'walk' ? .5 : .92)) * 180 / Math.PI); S.cam.updateProjectionMatrix(); }
const wake = () => { dirty = 1; if (!raf) raf = requestAnimationFrame(frame); };
function frame(t) {
  raf = 0; if (!S || !R) return; const dt = Math.min(.05, (t - last) / 1000 || .016); last = t; let more = false;
  if (mode === 'walk') more = step(dt); else more = orbit.update();
  if (dirty || more) { dirty = 0; S.draw(); tags(); } if (more || dirty) raf = requestAnimationFrame(frame);
}
function view(name) {
  const c = R.cams[name]; look = { fov: c[6] }; mode = 'orbit'; orbit.enabled = true; S.cam.position.set(c[0] + .5, c[1], c[2] + .5); orbit.target.set(c[3] + .5, c[4], c[5] + .5); lens(); orbit.update(); walkOff(); wake();
}
function rebuild() { if (!R) return; S.show(R, cut); wake(); }
async function room(id) { if (!roomData[id]) await script(`rooms/${id}.js`); const d = roomData[id]; if (!d.a) await View.read(d); return d; }
async function open() {
  const r = cur; stage.classList.remove('live'); $('#poster').src = `img/${r.id}-hero.webp`; $('#poster').alt = `${r.n}, seen from outside`; say('Loading the 3D model…'); R = null; words();
  try {
    make(); const d = await room(r.id); if (cur !== r) return; R = d; if (!S.r.domElement.width || stage.clientWidth) fit();
    cut = r.cut ? { h: r.cut[0], z: r.cut[1] } : { h: 99, z: 99 }; const full = r.cut || [Math.ceil(r.size[2] * .6), 99]; $('#cr').max = r.size[2]; $('#cf').max = R.hi[2] - R.lo[2]; $('#cr').value = full[0]; $('#cf').value = Math.min(full[1], R.hi[2]) - R.lo[2]; press('#cut', !!r.cut); $('#cuts').hidden = !r.cut;
    walker = View.walker(R); S.show(R, cut); S.line(R, on('#pipes')); pinsFor(); view('hero'); S.draw(); stage.classList.add('live'); say(''); materials(); mapRoom();
  } catch (e) { if (cur === r) { say('The 3D model did not load here. The pictures below still show the room.'); materials(); } console.error(e); }
}
const on = s => $(s).getAttribute('aria-pressed') === 'true', press = (s, v) => $(s).setAttribute('aria-pressed', !!v);

// names on the model
function pinsFor() { $('#pins').textContent = ''; labels = !on('#names') ? [] : [...(R.pins || []), ...cur.pins].map(p => { const e = el('span', { textContent: p[3] }); $('#pins').append(e); return { e, p: [p[0] + .5, p[1] + .4, p[2] + .5] }; }); wake(); }
function tags() { const w = stage.clientWidth, h = stage.clientHeight; for (const q of labels) { V3.set(...q.p).project(S.cam); const off = V3.z > 1 || Math.abs(V3.x) > 1.1 || Math.abs(V3.y) > 1.1; q.e.style.visibility = off ? 'hidden' : ''; if (!off) q.e.style.transform = `translate(${((V3.x + 1) * w / 2).toFixed(1)}px,${((1 - V3.y) * h / 2).toFixed(1)}px) translate(-50%,-100%)`; } }

// walking
function walkOn() {
  const d = R.doors[0]; if (on('#cut')) { press('#cut', false); $('#cuts').hidden = true; cut = { h: 99, z: 99 }; rebuild(); }
  mode = 'walk'; orbit.enabled = false; look = { fov: 68 }; me = { p: { x: .5 + d[0], y: 1, z: d[1] + 3.2, to: 1 }, yaw: 0, pitch: .04, eye: 2.62 }; for (let i = 0; i < 6 && !walker.free(me.p.x, me.p.y + .001, me.p.z); i++) me.p.z += .5;
  S.U.dim.value = 1.4; press('#walk', true); $('#walk').textContent = 'Stop walking'; $('#stick').hidden = !matchMedia('(any-pointer: coarse)').matches; hints(); lens(); aim(); canvas.focus({ preventScroll: true }); wake();
}
function walkOff() { S.U.dim.value = 1; press('#walk', false); $('#walk').textContent = 'Walk inside'; $('#stick').hidden = true; keys.clear(); stick.x = stick.y = 0; hints(); }
function aim() { const c = S.cam; c.position.set(me.p.x, me.eye, me.p.z); V3.set(me.p.x + Math.sin(me.yaw) * Math.cos(me.pitch), me.eye + Math.sin(me.pitch), me.p.z - Math.cos(me.yaw) * Math.cos(me.pitch)); c.lookAt(V3); }
function step(dt) {
  let f = -stick.y, s = stick.x; const k = (...a) => a.some(x => keys.has(x)); if (k('w', 'arrowup')) f = 1; if (k('s', 'arrowdown')) f = -1; if (k('a')) s = -1; if (k('d')) s = 1; if (k('arrowleft')) me.yaw -= 1.9 * dt; if (k('arrowright')) me.yaw += 1.9 * dt;
  const n = Math.hypot(f, s), go = n > .08; if (go) { const v = (k('shift') ? 7 : 4.6) * dt * Math.min(1, n) / n, x = (Math.sin(me.yaw) * f + Math.cos(me.yaw) * s) * v, z = (-Math.cos(me.yaw) * f + Math.sin(me.yaw) * s) * v; walker.move(me.p, x, z); }
  if (me.p.to < me.p.y) me.p.y = Math.max(me.p.to, me.p.y - 9 * dt); const e = me.p.y + 1.62, d = e - me.eye; me.eye += Math.abs(d) < .004 ? d : d * Math.min(1, dt * 14); aim();
  const more = go || me.eye !== me.p.y + 1.62 || k('arrowleft', 'arrowright'); if (more) dirty = 1; return more;
}
canvas.addEventListener('keydown', e => { const k = e.key.toLowerCase(); if (mode === 'walk') { if (/^(w|a|s|d|shift|arrow(up|down|left|right))$/.test(k)) { e.preventDefault(); keys.add(k); wake(); } return; } const t = { arrowleft: [-.12, 0], arrowright: [.12, 0], arrowup: [0, -.08], arrowdown: [0, .08] }[k], z = { '+': .88, '=': .88, '-': 1.14 }[k]; if (!R || !t && !z) return; e.preventDefault(); V3.copy(S.cam.position).sub(orbit.target); const q = new T.Spherical().setFromVector3(V3); if (t) { q.theta += t[0]; q.phi = Math.max(.05, Math.min(1.54, q.phi + t[1])); } if (z) q.radius *= z; S.cam.position.setFromSpherical(q).add(orbit.target); orbit.update(); wake(); });
addEventListener('keyup', e => keys.delete(e.key.toLowerCase())); addEventListener('blur', () => keys.clear());
{ // thumb stick, and dragging to look while walking; a short tap names the block
  const st = $('#stick'), dot = st.firstElementChild; let id = null; const set = e => { const b = st.getBoundingClientRect(); let x = (e.clientX - b.left - b.width / 2) / 44, y = (e.clientY - b.top - b.height / 2) / 44; const n = Math.hypot(x, y); if (n > 1) { x /= n; y /= n; } stick.x = x; stick.y = y; dot.style.transform = `translate(${x * 36}px,${y * 36}px)`; wake(); };
  st.addEventListener('pointerdown', e => { id = e.pointerId; st.setPointerCapture(id); set(e); }); st.addEventListener('pointermove', e => { if (e.pointerId === id) set(e); }); const end = e => { if (e.pointerId !== id) return; id = null; stick.x = stick.y = 0; dot.style.transform = ''; }; st.addEventListener('pointerup', end); st.addEventListener('pointercancel', end);
  let a = null; const fingers = new Set();
  canvas.addEventListener('pointerdown', e => { fingers.add(e.pointerId); a = fingers.size === 1 ? { id: e.pointerId, x: e.clientX, y: e.clientY, x0: e.clientX, y0: e.clientY, t: e.timeStamp } : null; if (mode === 'walk') canvas.setPointerCapture(e.pointerId); });
  canvas.addEventListener('pointermove', e => { if (mode !== 'walk' || !a || e.pointerId !== a.id) return; me.yaw += (e.clientX - a.x) * -.0052; me.pitch = Math.max(-1.35, Math.min(1.35, me.pitch + (e.clientY - a.y) * .0052)); a.x = e.clientX; a.y = e.clientY; aim(); wake(); });
  const up = e => { fingers.delete(e.pointerId); if (!a || e.pointerId !== a.id) return; if (e.type === 'pointerup' && R && Math.hypot(e.clientX - a.x0, e.clientY - a.y0) < 7 && e.timeStamp - a.t < 450) block(e); a = null; }; addEventListener('pointerup', up); addEventListener('pointercancel', up);
}
function block(e) {
  const b = canvas.getBoundingClientRect(), c = S.cam; c.updateMatrixWorld(); V3.set((e.clientX - b.left) / b.width * 2 - 1, 1 - (e.clientY - b.top) / b.height * 2, .5).unproject(c).sub(c.position).normalize();
  const q = View.hit(R, c.position.toArray(), V3.toArray(), cut); if (!q) return say(''); const n = R.names[q.type]; say(R.isCtx[q.type] ? 'The deck round the room' : n[0] + (q.cell[1] > 0 ? `, ${q.cell[1]} up` : ', in the floor'));
}
$('#walk').onclick = () => { if (!R) return; if (mode !== 'walk') return walkOn(); if (cur.cut) { press('#cut', true); $('#cuts').hidden = false; cut = cutNow(); rebuild(); } view('hero'); }; $('#top').onclick = () => { if (!R) return; view('hero'); if (!on('#cut')) { press('#cut', true); $('#cuts').hidden = false; } $('#cf').value = $('#cf').max; cut = cutNow(); rebuild(); const h = Math.max(...cur.size) * 1.28; S.cam.position.set(.5, h, .6); orbit.target.set(.5, 1, .5); lens(); orbit.update(); wake(); };
$('#names').onclick = () => { press('#names', !on('#names')); if (R) pinsFor(); }; $('#pipes').onclick = () => { press('#pipes', !on('#pipes')); if (!R) return; S.line(R, on('#pipes')); say(on('#pipes') ? 'Lines shown: ' + join([...new Set(R.pipes.map(p => p[3]))]) + '.' : ''); wake(); };
const cutNow = () => ({ h: +$('#cr').value, z: +$('#cf').value + R.lo[2] });
$('#cut').onclick = () => { if (!R) return; const v = !on('#cut'); press('#cut', v); $('#cuts').hidden = !v; cut = v ? cutNow() : { h: 99, z: 99 }; if (v && mode === 'walk') view('hero'); rebuild(); };
for (const s of ['#cr', '#cf']) $(s).oninput = () => { if (!R) return; cut = cutNow(); rebuild(); };
function hints() { const touch = matchMedia('(any-pointer: coarse)').matches; $('#hint').textContent = mode === 'walk' ? (touch ? 'Left thumb walks, drag anywhere else to look round. Tap a block to see what it is.' : 'W, A, S and D walk, Shift runs, drag to look round. Click a block to see what it is.') : `Drag to turn, ${touch ? 'pinch to zoom, two fingers to move' : 'scroll to zoom, right-drag to move'}. ${touch ? 'Tap' : 'Click'} a block to see what it is.`; }

// ------------------------------------------------------------------ notes
const li = a => a.map(t => el('li', { textContent: t }));
function words() {
  const r = cur, [w, d, h] = r.size, fl = [1, 2, 3, 4, 5].filter(f => r.fit[f][0] > 0); $('#rn').textContent = r.n; $('#rm').textContent = 'for the ' + r.m; $('#idea').textContent = r.idea; $('#see').replaceChildren(...li(r.see)); $('#tips').replaceChildren(...li(r.tip)); $('#tipbox').hidden = !r.tip.length;
  $('#facts').replaceChildren(...[[`${w} by ${d}`, 'blocks'], [h, 'high'], ['Chapter ' + r.ch, 'in the quest book'], [r.g[0].toUpperCase() + r.g.slice(1), 'path glass']].map(([a, b]) => el('span', {}, el('b', { textContent: a }), ' ' + b)));
  $('#s1').src = $('#s2').src = `img/${r.id}-two.webp`; $('#s1').alt = r.n + ' from the door'; $('#s2').alt = r.n + ' from above'; $('#mats').textContent = ''; $('#mh').textContent = 'Place ' + r.n.replace(/^The /, 'the ');
  for (const q of ROOMS) tile[q.id].setAttribute('aria-current', q === r); if (!strip.classList.contains('all')) { const b = tile[r.id], x = b.offsetLeft - strip.offsetLeft; if (x < strip.scrollLeft || x + b.offsetWidth > strip.scrollLeft + strip.clientWidth) strip.scrollTo({ left: x - 8, behavior: 'auto' }); }
  $('#note').value = pick(r.id).n || ''; mineNow(); hints(); r.floors = fl;
}
function mineNow() { const m = pick(cur.id); for (const b of $('#verd').children) b.setAttribute('aria-pressed', b.dataset.v === m.v); if (document.activeElement !== $('#note')) $('#note').value = m.n || ''; $('#where').textContent = m.p ? placeText(m.p) + '.' : 'Not placed yet.'; $('#off').disabled = !m.p; sync(); }
$('#verd').onclick = e => { const v = e.target.closest('button')?.dataset.v; if (v) change(cur.id, { v: pick(cur.id).v === v ? '' : v }); };
$('#note').oninput = e => { const id = cur.id, n = e.target.value; mine[id] = { ...pick(id), n, u: Date.now(), open: 1 }; keepLocal(); clearTimeout(push.t); push.t = setTimeout(() => { push(id); list(); }, 700); };
$('#note').onblur = () => list();
function materials() { if (!R) return; const n = {}; for (let i = 0; i < R.a.length; i++) { const t = R.a[i]; if (t && !R.isCtx[t]) n[R.names[t][0]] = (n[R.names[t][0]] || 0) + 1; } const q = Object.entries(n).sort((a, b) => b[1] - a[1]); $('#mats').replaceChildren(...q.map(([a, b]) => el('li', {}, el('span', { textContent: a }), el('b', { textContent: b.toLocaleString('en-US') })))); }

// ------------------------------------------------------------------ map
const map = $('#map'), g = map.getContext('2d'), CX = 221, CZ = 271; let F = null, floor = 0, spot = null, eye = { s: 3, x: CX, z: CZ }, shape = null, found = null, drag = null; const pics = {}, touch = new Map();
const bytes = async s => { const b = atob(s), u = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return View.inflate(u); };
async function layer(s, n) { const r = await bytes(s), a = new Uint8Array(n); let p = 0, o = 0; const vi = () => { let v = 0, k = 0, b; do { b = r[p++]; v |= (b & 127) << k; k += 7; } while (b & 128); return v; }; while (p < r.length) { const c = vi(), v = vi(); if (v) a.fill(v, o, o + c); o += c; } return a; }
async function floorOf(f) {
  if (!floorData[f]) await script(`map/f${f}.js`); const d = floorData[f]; if (d.ready) return d; const n = d.w * d.h; await Promise.all(['c', 'b', 'free', 'rock', 'low', 'over'].map(async k => { d[k] = await layer(d[k], n); }));
  const sum = {}; for (let i = 0; i < n; i++) { const b = d.b[i]; if (b) { const q = sum[b] ||= [0, 0, 0]; q[0]++; q[1] += i % d.w; q[2] += i / d.w | 0; } } d.tags = Object.entries(sum).filter(([, q]) => q[0] > 60).map(([b, q]) => [d.names[b], d.x0 + q[1] / q[0], d.z0 + q[2] / q[0], q[0]]);
  if (!pics[f]) { const im = new Image(); im.onload = paint; im.src = `map/f${f}.webp`; pics[f] = im; } d.ready = 1; return d;
}
function shapeOf(R) { // tallest block of every column, and its colour from above
  const [nx, ny, nz] = R.n, [ox, oy, oz] = R.o, C = [], W = R.hi[0] - R.lo[0] + 1, D = R.hi[2] - R.lo[2] + 1, cv = el('canvas', { width: W, height: D }), q = cv.getContext('2d'), im = q.createImageData(W, D);
  for (let z = 0; z < nz; z++) for (let x = 0; x < nx; x++) for (let y = ny - 1; y >= 0; y--) { const t = R.get(x, y, z); if (!t) continue; if (R.isCtx[t]) break; const X = x + ox, Y = y + oy, Z = z + oz, m = R.mats[R.flag[t] === 3 ? R.boxes[R.types[t][2]][6] : R.mat[t]], k = .72 + .28 * Math.min(1, Y / 8), i = ((Z - R.lo[2]) * W + X - R.lo[0]) * 4; C.push([X, Z, Y]); im.data[i] = m[0] * k; im.data[i + 1] = m[1] * k; im.data[i + 2] = m[2] * k; im.data[i + 3] = 255; break; }
  q.putImageData(im, 0, 0); C.sort((a, b) => Math.abs(b[0]) + Math.abs(b[1]) - Math.abs(a[0]) - Math.abs(a[1])); return { C, cv, lo: R.lo, W, D };
}
const turnXZ = (x, z, t) => t === 0 ? [x, z] : t === 1 ? [-z, x] : t === 2 ? [-x, -z] : [z, -x];
const turned = t => shape['t' + t] ||= (() => { const q = shape.C.map(([x, z, h]) => [...turnXZ(x, z, t), h]); return { dx: Int16Array.from(q, c => c[0]), dz: Int16Array.from(q, c => c[1]), h: Uint8Array.from(q, c => c[2]) }; })();
function boxOf(id, p) { const [w, d] = byId[id].size, r = roomData[id], lo = r ? r.lo : [-(w >> 1), 0, -(d >> 1)]; const a = turnXZ(lo[0], lo[2], p.t), b = turnXZ(lo[0] + w - 1, lo[2] + d - 1, p.t); return [p.x + Math.min(a[0], b[0]), p.z + Math.min(a[1], b[1]), p.x + Math.max(a[0], b[0]) + 1, p.z + Math.max(a[1], b[1]) + 1]; }
function test(p) { // what the room meets at this spot
  const { dx, dz, h } = turned(p.t), n = dx.length, o = { n, off: 0, low: 0, stairs: 0, own: 0, path: 0, garden: 0, plot: 0, rock: 0, bld: 0, gone: new Set(), keep: new Set(), gap: 99 };
  for (let i = 0; i < n; i++) { const x = p.x + dx[i] - F.x0, z = p.z + dz[i] - F.z0; if (x < 0 || z < 0 || x >= F.w || z >= F.h) { o.off++; continue; } const k = z * F.w + x, c = F.c[k]; if (!c) { o.off++; continue; }
    if (c === 5) o.stairs++; else if (c === 6) o.own++; else if (c === 4) { o.bld++; const b = F.b[k]; if (b) (F.keep.includes(b) ? o.keep : o.gone).add(F.names[b]); } else if (c === 2) o.path++; else if (c === 3) o.garden++; else o.plot++;
    if (h[i] > F.free[k]) o.low++; if (h[i]) { o.gap = Math.min(o.gap, F.free[k] - h[i]); if (h[i] > F.rock[k]) o.rock += h[i] - F.rock[k]; } const v = F.over[k]; if (v && h[i] > F.low[k]) o.gone.add(F.names[v]); }
  const B = boxOf(cur.id, p); o.others = ROOMS.filter(r => r !== cur && pick(r.id).p?.f === F.f).filter(r => { const b = boxOf(r.id, pick(r.id).p); return b[0] < B[2] && b[2] > B[0] && b[1] < B[3] && b[3] > B[1]; }).map(r => r.n);
  o.bad = o.stairs > 0 || o.own > 0 || o.keep.size > 0 || o.off > n * .03 || o.low > n * .01; return o;
}
function hunt(t) { // every spot on this floor for one turn, best first
  const { dx, dz, h } = turned(t), n = dx.length, st = F.f > 3 ? 2 : 1, mo = n * .03, ml = n * .01, out = [], keep = new Set(F.keep);
  for (let cz = F.z0; cz < F.z0 + F.h; cz += st) next: for (let cx = F.x0; cx < F.x0 + F.w; cx += st) { let off = 0, low = 0, cost = 0, hit = 0;
    for (let i = 0; i < n; i++) { const x = cx + dx[i] - F.x0, z = cz + dz[i] - F.z0, k = z * F.w + x, c = x < 0 || z < 0 || x >= F.w || z >= F.h ? 0 : F.c[k]; if (!c) { cost += 4; if (++off > mo) continue next; continue; } if (c > 4) continue next; const e = h[i]; if (c === 4) { if (keep.has(F.b[k])) continue next; cost += 3; hit = 1; } else if (c === 2) cost += 1; else if (c === 3) cost += .5; if (e > F.free[k]) { cost += 4; hit = 1; if (++low > ml) continue next; } if (F.over[k] && e > F.low[k]) { cost += 3; hit = 1; } if (e > F.rock[k]) cost += .3 * (e - F.rock[k]); }
    out.push([hit ? cost + 1e4 : cost, cx, cz]); }                    // spots that touch no building come first
  out.sort((a, b) => a[0] - b[0]); const best = [], gap = Math.min(...cur.size.slice(0, 2)) * .8; for (const q of out) { if (best.length > 11) break; if (best.every(b => Math.hypot(b[1] - q[1], b[2] - q[2]) > gap)) best.push(q); } return best;
}
function findSpot() {
  if (!F || !shape) return; const key = `${cur.id} ${F.f}`; if (!found || found.key !== key) { let q = []; for (let t = 0; t < 4; t++) q.push(...hunt(t).map(b => [...b, t])); q.sort((a, b) => a[0] - b[0]); const best = [], gap = Math.min(...cur.size.slice(0, 2)) * .8; for (const b of q) if (best.length < 12 && best.every(c => Math.hypot(c[1] - b[1], c[2] - b[2]) > gap)) best.push(b); found = { key, best, i: -1 }; }
  if (!found.best.length) { $('#say').textContent = `No spot for it on floor ${F.f}`; $('#say').className = 'no'; return; } found.i = (found.i + 1) % found.best.length; const b = found.best[found.i]; spot = { f: F.f, x: b[1], z: b[2], t: b[3] }; focus(); told();
}
function focus() { const s = Math.min(map.clientWidth, map.clientHeight); eye.s = Math.max(s / (F.w + 6), Math.min(9, s / (Math.max(...cur.size.slice(0, 2)) * 2.6))); eye.x = spot.x; eye.z = spot.z; paint(); }
const join = a => a.length < 2 ? a.join('') : a.slice(0, -1).join(', ') + ' and ' + a[a.length - 1], num = (n, w) => `${n.toLocaleString('en-US')} ${w}${n === 1 ? '' : 's'}`;
function told() {
  if (!F || !shape || !spot) return; const o = test(spot), S_ = $('#say'), w = []; $('#find').textContent = found && found.key === `${cur.id} ${F.f}` && found.best.length > 1 ? 'Show the next good spot' : 'Show a good spot'; spot.bad = o.bad; spot.gone = o.gone.size > 0 || o.others.length > 0;
  S_.className = o.bad ? 'no' : spot.gone ? 'mid' : 'ok'; S_.textContent = o.bad ? 'Does not fit here' : o.gone.size ? `Fits if ${join([...o.gone])} makes way` : 'Fits here';
  w.push(`${placeText(spot)}. The deck is at y ${F.y}.`);
  if (o.stairs) w.push(`It cuts into the stairs (${num(o.stairs, 'block')}).`); if (o.own) w.push(`It touches ${num(o.own, 'block')} you have placed yourself.`); if (o.keep.size) w.push(`${join([...o.keep])} ${o.keep.size > 1 ? 'are' : 'is'} in the way, and you asked for ${o.keep.size > 1 ? 'those' : 'that'}.`);
  if (o.gone.has('Fuller sphere')) w.push('You asked to keep the Fuller sphere.'); if (o.others.length) w.push(`It overlaps ${join(o.others)}, which you put here.`);
  if (o.off) w.push(o.off > o.n * .03 ? `${num(o.off, 'block')} would hang over the edge of the floor.` : `${num(o.off, 'block')} stick${o.off === 1 ? 's' : ''} out over the edge of the floor.`);
  if (o.low) w.push(o.low > o.n * .01 ? `Not high enough: it needs ${cur.size[2]} blocks, and ${num(o.low, 'column')} would hit what is above.` : `${num(o.low, 'column')} would touch what is above, so I would trim ${o.low === 1 ? 'it' : 'them'}.`);
  const c = [[o.plot, 'plot'], [o.path, 'path'], [o.garden, 'garden'], [o.bld, 'building floor']].filter(q => q[0]).map(q => q[0].toLocaleString('en-US') + ' ' + q[1]); if (c.length) w.push(`It covers ${join(c)} block${o.n === 1 ? '' : 's'}.${o.path ? ' The path has to run through or round it.' : ''}`); if (o.rock) w.push(`About ${num(o.rock, 'block')} of rock to dig first.`);
  $('#why').replaceChildren(...li(w)); paint();
}
function size() { const k = Math.min(2, devicePixelRatio || 1), w = map.clientWidth, h = map.clientHeight; if (map.width !== Math.round(w * k) || map.height !== Math.round(h * k)) { map.width = Math.round(w * k); map.height = Math.round(h * k); } g.setTransform(k, 0, 0, k, 0, 0); return [w, h]; }
function paint() {
  if (!F) return; const [w, h] = size(), s = eye.s, X = x => (x - eye.x - .5) * s + w / 2, Z = z => (z - eye.z - .5) * s + h / 2; g.fillStyle = '#0f1417'; g.fillRect(0, 0, w, h); const im = pics[F.f]; if (im && im.complete && im.naturalWidth) { g.imageSmoothingEnabled = s < 5; g.drawImage(im, X(F.x0), Z(F.z0), F.w * s, F.h * s); }
  const plate = (t, x, y, c = '#fff', b = '#0f1417d9') => { const q = g.measureText(t).width; g.fillStyle = b; g.beginPath(); g.roundRect ? g.roundRect(x - q / 2 - 6, y - 11, q + 12, 22, 5) : g.rect(x - q / 2 - 6, y - 11, q + 12, 22); g.fill(); g.fillStyle = c; g.fillText(t, x, y + 1); };
  g.font = '600 14px "Instrument Sans",system-ui,sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; for (const [t, x, z, n] of F.tags) if (Math.sqrt(n) * s > 58) plate(t, X(x + .5), Z(z + .5));
  for (const r of ROOMS) { const p = pick(r.id).p; if (r === cur || !p || p.f !== F.f) continue; const b = boxOf(r.id, p); g.fillStyle = '#e8ecead0'; g.fillRect(X(b[0]), Z(b[1]), (b[2] - b[0]) * s, (b[3] - b[1]) * s); plate(r.n, X((b[0] + b[2]) / 2), Z((b[1] + b[3]) / 2)); }
  if (spot && shape && spot.f === F.f) { const c = spot.bad ? '#ff6a55' : spot.gone ? '#f7b23c' : '#7be08f', b = boxOf(cur.id, spot); g.save(); g.translate(X(spot.x + .5), Z(spot.z + .5)); g.rotate(spot.t * Math.PI / 2); g.imageSmoothingEnabled = false; g.drawImage(shape.cv, (shape.lo[0] - .5) * s, (shape.lo[2] - .5) * s, shape.W * s, shape.D * s); const y = (shape.lo[2] + shape.D - .5) * s; g.fillStyle = c; g.strokeStyle = '#0f1417'; g.lineWidth = 2; g.beginPath(); g.moveTo(-9, y + 5); g.lineTo(9, y + 5); g.lineTo(0, y + 18); g.closePath(); g.fill(); g.stroke(); g.restore(); g.strokeStyle = c; g.lineWidth = 3; g.strokeRect(X(b[0]) - 1.5, Z(b[1]) - 1.5, (b[2] - b[0]) * s + 3, (b[3] - b[1]) * s + 3); }
}
async function setFloor(f, go) { floor = f; for (const b of $('#fl').children) b.setAttribute('aria-pressed', +b.dataset.f === f); const d = await floorOf(f); if (floor !== f) return; F = d; found = null; if (go) { spot = { ...go }; focus(); told(); } else findSpot(); if (!spot || spot.f !== f) { spot = { f, x: CX, z: CZ + 20, t: 0 }; eye = { s: Math.min(map.clientWidth, map.clientHeight) / (F.w + 6), x: CX, z: CZ }; const m = $('#say').textContent; told(); if (/^No spot/.test(m)) $('#say').textContent = m; } }
function mapRoom() { shape = R.shape ||= shapeOf(R); found = null; const p = pick(cur.id).p, r = cur; $('#fl').replaceChildren(...[1, 2, 3, 4, 5].map(f => { const q = r.fit[f]; return el('button', { className: 'c', type: 'button', 'data-f': f, onclick: () => setFloor(f) }, 'Floor ' + f, el('small', { textContent: q[0] ? 'free spots' : q[1] ? 'replaces a building' : 'no spot' })); })); const f = p ? p.f : [3, 4, 5, 2, 1].find(f => r.fit[f][0]) || 5; if (near) setFloor(f, p); else later = [f, p]; }
let near = false, later = null; new IntersectionObserver((e, o) => { if (!e.some(x => x.isIntersecting)) return; near = true; o.disconnect(); if (later) setFloor(...later); }, { rootMargin: '700px' }).observe($('#place'));
new ResizeObserver(paint).observe(map); if (document.fonts) document.fonts.ready.then(paint);
{ // dragging, zooming, keys
  const at = e => { const b = map.getBoundingClientRect(); return [(e.clientX - b.left - b.width / 2) / eye.s + eye.x + .5, (e.clientY - b.top - b.height / 2) / eye.s + eye.z + .5]; };
  const zoom = (k, x = eye.x, z = eye.z) => { const lo = F ? Math.min(map.clientWidth, map.clientHeight) / (F.w + 30) : 1, s = Math.max(lo, Math.min(22, eye.s * k)); k = s / eye.s; eye.x = x + (eye.x - x) / k; eye.z = z + (eye.z - z) / k; eye.s = s; paint(); };
  map.addEventListener('pointerdown', e => { if (!F) return; map.setPointerCapture(e.pointerId); touch.set(e.pointerId, [e.clientX, e.clientY]); const [x, z] = at(e); if (touch.size === 2) { drag = null; return; } const b = spot && boxOf(cur.id, spot), m = 6 / eye.s; drag = b && x > b[0] - m && x < b[2] + m && z > b[1] - m && z < b[3] + m ? { k: 'room', dx: spot.x - x, dz: spot.z - z } : { k: 'pan', x, z, x0: e.clientX, y0: e.clientY }; map.style.cursor = 'grabbing'; });
  map.addEventListener('pointermove', e => { if (!touch.has(e.pointerId) || !F) return; if (touch.size === 2) { const [a, b] = [...touch.values()], d0 = Math.hypot(a[0] - b[0], a[1] - b[1]); touch.set(e.pointerId, [e.clientX, e.clientY]); const [c, d] = [...touch.values()], d1 = Math.hypot(c[0] - d[0], c[1] - d[1]), m = { clientX: (c[0] + d[0]) / 2, clientY: (c[1] + d[1]) / 2 }; if (d0 > 4) zoom(d1 / d0, ...at(m).map(v => v - .5)); return; }
    touch.set(e.pointerId, [e.clientX, e.clientY]); if (!drag) return; const [x, z] = at(e); if (drag.k === 'room') { const nx = Math.round(x + drag.dx), nz = Math.round(z + drag.dz); if (nx !== spot.x || nz !== spot.z) { spot.x = nx; spot.z = nz; told(); } } else { eye.x += drag.x - x; eye.z += drag.z - z; paint(); } });
  const end = e => { if (!touch.delete(e.pointerId)) return; if (e.type === 'pointerup' && drag?.k === 'pan' && Math.hypot(e.clientX - drag.x0, e.clientY - drag.y0) < 5) { const [x, z] = at(e); spot = { f: F.f, x: Math.floor(x), z: Math.floor(z), t: spot ? spot.t : 0 }; told(); } drag = null; map.style.cursor = ''; }; map.addEventListener('pointerup', end); map.addEventListener('pointercancel', end);
  map.addEventListener('wheel', e => { if (!F || !e.ctrlKey && document.activeElement !== map) return; e.preventDefault(); zoom(Math.exp(-e.deltaY * .0016), ...at(e).map(v => v - .5)); }, { passive: false });
  map.addEventListener('keydown', e => { const d = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[e.key]; if (!F || !spot) return; if (d) { e.preventDefault(); const n = e.shiftKey ? 5 : 1; spot.x += d[0] * n; spot.z += d[1] * n; told(); } else if (/^r$/i.test(e.key)) $('#turn').click(); else if (e.key === '+' || e.key === '=') zoom(1.25); else if (e.key === '-') zoom(.8); });
  $('#zi').onclick = () => zoom(1.4); $('#zo').onclick = () => zoom(1 / 1.4);
}
$('#find').onclick = findSpot; $('#turn').onclick = () => { if (spot) { spot.t = (spot.t + 1) % 4; told(); } };
$('#put').onclick = () => { if (!spot) return; told(); const S_ = $('#say'), w = S_.textContent, c = S_.className; change(cur.id, { p: { f: spot.f, x: spot.x, z: spot.z, t: spot.t }, v: pick(cur.id).v || 'keep' }); S_.textContent = c === 'ok' ? 'Saved here' : `Saved. ${w}`; S_.className = c; };
$('#off').onclick = () => change(cur.id, { p: null });

// ------------------------------------------------------------------ your list
function list() {
  const q = ROOMS.filter(r => { const m = pick(r.id); return m.v || m.p || m.n; }); $('#none').hidden = q.length > 0; $('#copy').hidden = !q.length;
  $('#list').replaceChildren(...q.map(r => { const m = pick(r.id), b = el('button', { className: 'c', type: 'button', textContent: 'Open', onclick: () => { location.hash = r.id; $('#view').scrollIntoView(); } }); b.setAttribute('aria-label', 'Open ' + r.n); return el('li', {}, el('div', {}, el('b', { textContent: r.n }), el('br'), el('span', { textContent: r.m })), el('b', { textContent: VERD[m.v] || '' }), el('span', { className: 'w', textContent: placeText(m.p) || 'Not placed' }), b, ...(m.n ? [el('span', { className: 'q', textContent: m.n })] : [])); }));
}
const asText = () => ['My endgame rooms', ...ROOMS.filter(r => { const m = pick(r.id); return m.v || m.p || m.n; }).map(r => { const m = pick(r.id); return `${r.n} (${r.m}): ` + [VERD[m.v]?.toLowerCase(), m.p && placeText(m.p).replace(/^F/, 'f'), m.n && 'note: ' + m.n.replace(/\s+/g, ' ')].filter(Boolean).join('; '); })].join('\n');
$('#copy').onclick = async () => { const t = asText(); try { await navigator.clipboard.writeText(t); $('#sync').textContent = 'Copied. Paste it to me in the thread.'; } catch (e) { const o = $('#out'); o.value = t; o.hidden = false; o.select(); $('#sync').textContent = 'Select the text below and copy it.'; } };

$('#srcs').replaceChildren(...ROOMS.flatMap(r => r.src.map(([t, u]) => el('li', {}, el('a', { href: u, textContent: t }), `, for ${r.n.replace(/^The /, 'the ')}`))));
addEventListener('hashchange', () => { const r = byId[location.hash.slice(1)]; if (r && r !== cur) { cur = r; open(); } });
marks(); list(); open();
}
