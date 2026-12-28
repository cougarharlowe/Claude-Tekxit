// saving a spot keeps the word on whether it fits
const { chromium } = require('playwright'); const http=require('http'),fs=require('fs'),path=require('path');
(async()=>{ const root=path.join(__dirname,'web'); const srv=http.createServer((q,s)=>{const f=path.join(root,decodeURIComponent(q.url.split('?')[0].replace(/\/$/,'/index.html'))); fs.readFile(f,(e,d)=>{ if(e){s.writeHead(404);s.end();return} s.writeHead(200,{'content-type':{'.html':'text/html','.js':'text/javascript','.webp':'image/webp'}[path.extname(f)]||'application/octet-stream'}); s.end(d)})}).listen(0);
 const b=await chromium.launch(); const p=await b.newPage({viewport:{width:390,height:844}}); p.on('pageerror',e=>console.log('ERR',e.message));
 await p.goto(`http://localhost:${srv.address().port}/#er16`); await p.waitForFunction(()=>document.querySelector('#stage').classList.contains('live'),null,{timeout:60000}); await p.locator('#place').scrollIntoViewIfNeeded(); await p.waitForTimeout(1500);
 const say=async w=>console.log(w,'|',await p.locator('#say').innerText(),'|',await p.locator('#say').getAttribute('class'));
 await say('first spot'); await p.click('#put'); await say('saved'); await p.click('#put'); await say('saved twice');
 for(let i=0;i<3;i++) await p.click('#find'); await say('later spot'); await p.click('#put'); await say('saved'); await p.waitForTimeout(400); await p.locator('.map').screenshot({path:'/tmp/s7.png'});
 await b.close(); srv.close(); })().catch(e=>{console.log('FAIL',e.message);process.exit(1)});
