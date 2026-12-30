const { chromium } = require('playwright'); const http = require('http'), fs = require('fs'), path = require('path');
(async () => { const root = path.join(__dirname, 'web'), T = { '.html': 'text/html', '.js': 'text/javascript', '.webp': 'image/webp' };
  const s = http.createServer((q, r) => { const f = path.join(root, decodeURIComponent(q.url.split(/[?#]/)[0]).replace(/\/$/, '/index.html')); fs.readFile(f, (e, b) => { r.writeHead(e ? 404 : 200, { 'content-type': T[path.extname(f)] || 'text/plain' }); r.end(b); }); }).listen(0); const port = s.address().port;
  const b = await chromium.launch(); const errs = [];
  for (const [w, h, n] of [[1280, 900, 'd'], [390, 844, 'p']]) { const p = await b.newPage({ viewport: { width: w, height: h }, colorScheme: n === 'd' ? 'light' : 'dark' }); p.on('pageerror', e => errs.push(String(e))); await p.goto(`http://localhost:${port}/#er16`); await p.waitForFunction(() => document.querySelector('#stage').classList.contains('live'), null, { timeout: 60000 });
    await p.locator('#notes summary').click(); await p.waitForTimeout(300); await p.locator('#notes').screenshot({ path: `/tmp/n-${n}.png` });
    await p.locator('section:has(h2:text("Before you build one"))').screenshot({ path: `/tmp/b-${n}.png` }); await p.close(); }
  console.log('errors', errs); await b.close(); s.close(); })();
