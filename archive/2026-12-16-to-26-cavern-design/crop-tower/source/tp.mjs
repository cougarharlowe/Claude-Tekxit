import { createRequire } from 'module'; import fs from 'fs'; import http from 'http'; const require = createRequire(import.meta.url);
let pw; try { pw = require('playwright'); } catch { pw = require('/opt/node22/lib/node_modules/playwright'); }
const root='/home/user/cavern/ao/web', T={js:'text/javascript',webp:'image/webp',html:'text/html'};
const srv=http.createServer((q,r)=>{const u=decodeURIComponent(q.url.split('?')[0]);fs.readFile(root+(u==='/'?'/index.html':u),(e,b)=>{if(e){r.statusCode=404;console.log('404',u);return r.end();}r.setHeader('content-type',T[(u==='/'?'x.html':u).split('.').pop()]||'text/plain');r.end(b);});}).listen(0);
const [,,which]=process.argv,phone=which.startsWith('m');
const b=await pw.chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});
const c=await b.newContext({viewport:phone?{width:380,height:820}:which.startsWith('t')?{width:700,height:900}:{width:1360,height:900},colorScheme:which.includes('d')?'dark':'light',isMobile:phone,hasTouch:phone});
const p=await c.newPage();p.on('console',m=>{if(!m.text().includes('GL Driver'))console.log('page:',m.text());});p.on('pageerror',e=>console.log('ERR',e.message));
const ff=(f,w)=>'@font-face{font-family:"'+(f[0]==='s'?'Sofia Sans Condensed':'Instrument Sans')+'";font-weight:'+w+';src:url(data:font/woff2;base64,'+fs.readFileSync('/home/user/cavern/fonts/x-fontsource-'+f+'-5.3.1.tgz/package/files/'+f+'-latin-'+w+'-normal.woff2').toString('base64')+')}';
await p.route('**/fonts.googleapis.com/**',r=>r.fulfill({contentType:'text/css',body:ff('sofia-sans-condensed',700)+ff('sofia-sans-condensed',800)+ff('instrument-sans',400)+ff('instrument-sans',600)}));
await p.goto(`http://localhost:${srv.address().port}/`);const O='/tmp/tp-'+which;await p.waitForFunction(()=>self.PLAN,null,{timeout:60000});
const snap=async n=>{await p.waitForTimeout(500);await p.screenshot({path:`${O}-${n}.png`});};
if(process.argv[3]==='all'){await snap('out');for(const k of ['cut','top','hall','feed','lab','gras']){await p.evaluate(k=>PLAN.go(k),k);await snap(k);}await p.evaluate(()=>PLAN.go('out'));await p.click('#his');await p.waitForTimeout(3500);await snap('his');await p.click('#mine');}
else{await snap('out');await p.evaluate(()=>PLAN.go('hall'));await snap('hall');}
await p.evaluate(()=>PLAN.go('hall'));await p.click('#walk');await snap('w0');
if(!phone){await p.keyboard.down('w');await p.waitForTimeout(1500);await p.keyboard.up('w');}await snap('w1');console.log(JSON.stringify(await p.evaluate(()=>PLAN.state())));
console.log('overflow',await p.evaluate(()=>document.documentElement.scrollWidth-innerWidth),'small',await p.evaluate(()=>[...document.querySelectorAll('body *')].filter(e=>e.innerText&&parseFloat(getComputedStyle(e).fontSize)<13).length));
await p.click('#walk');await p.evaluate(async()=>{for(let y=0;y<document.body.scrollHeight;y+=600){scrollTo(0,y);await new Promise(r=>setTimeout(r,60));}scrollTo(0,0)});await p.waitForTimeout(300);await p.screenshot({path:O+'-full.png',fullPage:true});
await b.close();srv.close();
