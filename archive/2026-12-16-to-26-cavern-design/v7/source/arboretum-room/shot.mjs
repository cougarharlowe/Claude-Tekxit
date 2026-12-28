// node shot.mjs scene.json out.png : renders {pal, groups:[packed], cam:{pos,at,fov}, size:[w,h], bg, light:{c,r}}; or list of shots
import { createRequire } from 'module'; import fs from 'fs'; import http from 'http'; import path from 'path';
const require = createRequire(import.meta.url);
let pw; try { pw = require('playwright'); } catch { pw = require('/opt/node22/lib/node_modules/playwright'); }
const root = path.dirname(new URL(import.meta.url).pathname);
const job = process.argv[2];
const srv = http.createServer((q, r) => { const u = decodeURIComponent(q.url.split('?')[0]); const f = u === '/three.js' ? root + '/node_modules/three/build/three.min.js' : u === '/job.json' ? job : u === '/' ? null : root + '/page' + u;
  if (!f) { r.setHeader('content-type', 'text/html'); return r.end('<!DOCTYPE html><body style="margin:0"><canvas id=c></canvas><script src=/three.js></script><script src=/vox.js></script><script src=/scene.js></script>'); }
  fs.readFile(f, (e, b) => { if (e) { r.statusCode = 404; return r.end(); } r.setHeader('content-type', f.endsWith('.js') ? 'text/javascript' : 'application/json'); r.end(b); }); }).listen(0);
const port = srv.address().port;
const b = await pw.chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const p = await b.newPage(); p.on('console', m => console.log('page:', m.text())); p.on('pageerror', e => console.log('ERR', e.message));
await p.goto(`http://localhost:${port}/`);
const n = await p.evaluate(async () => {
  const j = await (await fetch('/job.json')).json(); window.J = j; const t0 = performance.now();
  window.ST = Stage(document.getElementById('c'), { keep: true, bg: j.bg ?? 0xe9e4da, map: 8192, ...j.stage });
  if (j.ground) { const h = ST.s.children.find(c => c.isHemisphereLight); h.groundColor.set(j.ground); } let q = 0; window.G = [];
  for (const [k, g] of j.groups.entries()) { const m = Vox.mesh(await Vox.decode(g), j.pal); q += (m[0]?.q || 0) + (m[1]?.q || 0); window.G.push(ST.group(m, (j.floor || []).includes(k))); }
  console.log('quads', q, 'ms', Math.round(performance.now() - t0)); return j.shots.length;
});
for (let i = 0; i < n; i++) {
  const [w, h, out] = await p.evaluate(i => { const s = J.shots[i], [w, h] = s.size; ST.r.setSize(w, h, true); ST.r.setPixelRatio(1);
    G.forEach((g, k) => g.visible = !s.show || s.show.includes(k));
    let cam = ST.cam; if (s.ortho) { const a = w / h, H = s.ortho; cam = new THREE.OrthographicCamera(-H * a, H * a, H, -H, -2000, 4000); } else { cam.fov = s.fov ?? 35; cam.aspect = w / h; cam.updateProjectionMatrix(); }
    cam.position.set(...s.pos); cam.up.set(...(s.up || [0, 1, 0])); cam.lookAt(...s.at); ST.light(s.lc || s.at, s.lr || 120, s.ld); ST.r.render(ST.s, cam); return [w, h, s.out]; }, i);
  const d = await p.evaluate(() => document.getElementById('c').toDataURL('image/png'));
  fs.writeFileSync(out, Buffer.from(d.split(',')[1], 'base64'));
}
await b.close(); srv.close();
