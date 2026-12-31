const {chromium}=require('playwright'),fs=require('fs');
(async()=>{const b=await chromium.launch();
const lay=Object.assign({},...[1,2,3].map(i=>JSON.parse(fs.readFileSync(`/home/user/work/lay${i}.json`,'utf8'))),JSON.parse(fs.readFileSync('/home/user/work/t412/lay412.json','utf8')));
const l0=fs.readFileSync('/tmp/cur.json','utf8').split('\n')[0],c0=JSON.parse(l0);const cur=(c0.data||c0).json;
const plans={fresh:null,v9:JSON.parse(fs.readFileSync('/tmp/saved.json','utf8')).json,cougar:cur};
for(const mode in plans){const pg=await b.newPage({viewport:{width:1280,height:1100}});const e=[];pg.on('pageerror',x=>e.push(x.message));
if(plans[mode])await pg.addInitScript(s=>{if(!localStorage.getItem('towerPlanner2'))localStorage.setItem('towerPlanner2',s)},plans[mode]);
await pg.goto('file:///tmp/idx-test.html');await pg.waitForTimeout(900);
const chk=()=>pg.evaluate(l=>{const by=Object.fromEntries(__t.st.p.map(p=>[p.id,p]));const bad=[],uq=[];let lk=0;
for(let t=0;t<12;t++){uq[t]=new Set(__t.L.T[t].flatMap(x=>x.pats)).size;for(const x of __t.L.T[t]){if(x.lock)lk++;const got=x.pats.map(i=>by[i].n);if(JSON.stringify([...got].sort())!==JSON.stringify([...l[x.k]].sort()))bad.push(x.k)}}
return {bad:bad.length,b0:bad.slice(0,3),uq:uq.join(),lk,ver:__t.st.s.ver,n:__t.st.p.length,ids:new Set(__t.st.p.map(p=>p.id)).size,tot:__t.L.tot.join(),over:__t.L.over.length+' '+__t.L.over.slice(0,8),tw:__t.st.tw.map(x=>[x.n,x.b,x.at.join(' ')].join('|')),shared:__t.L.shared.map(x=>x.k).join(),s:[__t.st.s.xcopies,__t.st.s.copies,__t.st.s.mcopies,__t.st.s.bigN],wm:__t.st.p.filter(p=>/^Wired Modem|Resonant Energy|^Sugar Cane$/.test(p.n)).map(p=>[p.n,p.note,p.c]),nog:__t.st.p.filter(p=>!p.k&&!__t.geo).length}},lay);
console.log(mode,JSON.stringify(await chk(),null,0),e);
console.log('ms',await pg.evaluate(()=>{const t=performance.now();document.querySelector('[data-t="4"]').click();return performance.now()-t}));
await pg.click('#tab-towers');for(const t of [3,8]){await pg.click(`[data-t="${t}"]`);await pg.waitForTimeout(150);await pg.screenshot({path:`/tmp/v14-${mode}-${t}.png`})}
await pg.click('#afUp');await pg.waitForTimeout(100);
await pg.evaluate(()=>{const p=document.querySelector('.pb[data-id]');p.click()});await pg.waitForTimeout(100);await pg.fill('#ppO','my own note');await pg.dispatchEvent('#ppO','change');await pg.waitForTimeout(100);
const sv=await pg.evaluate(()=>localStorage.getItem('towerPlanner2'));console.log('saved',sv.length,sv.slice(-600));
await pg.reload();await pg.waitForTimeout(700);const r=await chk();console.log('reload',r.bad,r.n,r.ids,r.over,e.length,await pg.evaluate(()=>[__t.st.p.find(p=>p.note==='my own note')?.n,__t.st.tw.filter(w=>w.up).length]));
await pg.setViewportSize({width:400,height:900});for(const t of ['towers','bp','auto','star','setup']){await pg.click('#tab-'+t);await pg.waitForTimeout(120);console.log(t,await pg.evaluate(()=>document.documentElement.scrollWidth))}
if(mode==='cougar'){await pg.click('#tab-towers');await pg.click('[data-t="5"]');await pg.waitForTimeout(100);await pg.screenshot({path:'/tmp/v14-phone.png'});await pg.setViewportSize({width:1280,height:1400});await pg.click('#tab-bp');await pg.waitForTimeout(200);await pg.screenshot({path:'/tmp/v14-bp.png'})}
await pg.close()}await b.close()})();
