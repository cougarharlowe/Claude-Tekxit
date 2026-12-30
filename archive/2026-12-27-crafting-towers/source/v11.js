const {chromium}=require('playwright'),fs=require('fs');
(async()=>{const b=await chromium.launch();const lay=Object.assign({},...[1,2,3].map(i=>JSON.parse(fs.readFileSync(`/home/user/work/lay${i}.json`,'utf8'))));
for(const mode of ['fresh','saved']){const pg=await b.newPage({viewport:{width:1280,height:1100}});const e=[];pg.on('pageerror',x=>e.push(x.message));
if(mode==='saved'){const s=JSON.parse(fs.readFileSync('/tmp/saved.json','utf8')).json;await pg.addInitScript(s=>{if(!localStorage.getItem('towerPlanner2'))localStorage.setItem('towerPlanner2',s)},s)}
await pg.goto('file:///tmp/idx-test.html');await pg.waitForTimeout(600);
const chk=()=>pg.evaluate(l=>{const by=Object.fromEntries(__t.st.p.map(p=>[p.id,p]));const bad=[],w=[0,0,0];const uq=[0,0,0];
for(const t of [0,1,2]){uq[t]=new Set(__t.L.T[t].flatMap(x=>x.pats)).size;for(const x of __t.L.T[t]){const got=x.pats.map(i=>by[i].n);w[t]+=x.pats.filter(i=>__t.waits(by[i]).length).length;if(JSON.stringify(t?got:[...got].sort())!==JSON.stringify(t?l[x.k]:[...l[x.k]].sort()))bad.push(x.k)}}
return {bad,uq,w,ver:__t.st.s.ver,n:__t.st.p.length,tot:__t.L.tot,over:__t.L.over.length,tw:__t.st.tw.slice(0,3).map(x=>x.n),shared:__t.L.shared.filter(x=>x.t<3).length}},lay);
console.log(mode,JSON.stringify(await chk()),e);
await pg.click('#tab-towers');for(const t of [1,2]){await pg.click(`[data-t="${t}"]`);await pg.waitForTimeout(150);await pg.screenshot({path:`/tmp/v11-${mode}-${t}.png`,fullPage:true})}
await pg.click('#viewSeg [data-v=mod]');await pg.waitForTimeout(100);await pg.screenshot({path:`/tmp/v11-${mode}-mod.png`,fullPage:true});
await pg.setViewportSize({width:400,height:900});console.log('w',await pg.evaluate(()=>document.documentElement.scrollWidth));await pg.reload();await pg.waitForTimeout(500);console.log('reload',(await chk()).bad.length)}await b.close()})();
