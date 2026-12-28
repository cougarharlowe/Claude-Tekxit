// node wk.mjs d|m[d] : pictures along the arboretum walk
import { createRequire } from 'module'; import fs from 'fs'; import http from 'http'; const require = createRequire(import.meta.url);
let pw; try { pw = require('playwright'); } catch { pw = require('/opt/node22/lib/node_modules/playwright'); }
const root = '/home/user/cavern/page_v7b', nm = '/home/user/cavern/v5/node_modules/three/';
const srv = http.createServer((q, r) => { const u = decodeURIComponent(q.url.split('?')[0]); fs.readFile(root + (u === '/' ? '/index.html' : u), (e, b) => { if (e) { r.statusCode = 404; console.log('404', u); return r.end(); } r.setHeader('content-type', u.endsWith('.js') ? 'text/javascript' : u.endsWith('.webp') ? 'image/webp' : u.endsWith('.png') ? 'image/png' : 'text/html'); r.end(b); }); }).listen(0);
const [, , which] = process.argv; const phone = which.startsWith('m');
const b = await pw.chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const c = await b.newContext({ viewport: phone ? { width: 390, height: 844 } : { width: 1360, height: 900 }, colorScheme: which.includes('d') ? 'dark' : 'light', isMobile: phone, hasTouch: phone });
const p = await c.newPage(); p.on('console', m => { if (!m.text().includes('GL Driver')) console.log('page:', m.text()); }); p.on('pageerror', e => console.log('ERR', e.message));
await p.route('**/three.min.js', r => r.fulfill({ path: nm + 'build/three.min.js', contentType: 'text/javascript' })); await p.route('**/OrbitControls.js', r => r.fulfill({ path: nm + 'examples/js/controls/OrbitControls.js', contentType: 'text/javascript' })); const ff=(f,w)=>'@font-face{font-family:"'+(f[0]==='s'?'Sofia Sans Condensed':'Instrument Sans')+'";font-weight:'+w+';src:url(data:font/woff2;base64,'+fs.readFileSync('/home/user/cavern/fonts/x-fontsource-'+f+'-5.3.1.tgz/package/files/'+f+'-latin-'+w+'-normal.woff2').toString('base64')+')}'; await p.route('**/fonts.googleapis.com/**', r => r.fulfill({contentType:'text/css',body:ff('sofia-sans-condensed',700)+ff('sofia-sans-condensed',800)+ff('instrument-sans',400)+ff('instrument-sans',600)}));
await p.goto(`http://localhost:${srv.address().port}/`); const O = '/home/user/cavern/ref/pb-' + which;
const wait = m => p.waitForFunction(m => window.CAVE && CAVE.state().mode === m, m, { timeout: 60000 });
const snap = async n => { await p.waitForTimeout(700); await p.screenshot({ path: `${O}-${n}.png` }); };
await p.evaluate(() => document.querySelector('#view').scrollIntoView()); await wait(3);
await p.click('#floors [data-f="7"]'); await wait(7); await p.click('#walk'); await p.evaluate(() => { const i = document.querySelector('#spd input'); i.min = 0; i.value = 0; });
const el = await p.$('#c'); let k = 0; for (const t of process.argv.slice(3).map(Number)) { await p.evaluate(t => CAVE.jump(t), t); await p.waitForTimeout(350); await el.screenshot({ path: `/home/user/cavern/ref/wk-${String(k++).padStart(2, '0')}.png` }); }
await b.close(); srv.close();
