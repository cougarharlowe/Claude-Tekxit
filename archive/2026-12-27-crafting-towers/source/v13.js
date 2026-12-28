const {chromium}=require('playwright'),fs=require('fs');
(async()=>{const b=await chromium.launch();const lay=Object.assign({},...[1,2,3].map(i=>JSON.parse(fs.readFileSync(`/home/user/work/lay${i}.json`,'utf8'))));
// plan saved by the live version 12
let v12=null;const old=process.argv[2];
if(old){const pg=await b.newPage();await pg.goto('file://'+old);await pg.waitForTimeout(500);await pg.click('#tab-towers');await pg.click('[data-t="1"]');await pg.waitForTimeout(200);await pg.selectOption('#twB','2');await pg.selectOption('#twB','1');await pg.waitForTimeout(500);v12=await pg.evaluate(()=>localStorage.getItem('towerPlanner2'));console.log('v12 saved',v12&&v12.length,JSON.parse(v12).s.ver)}
const plans={fresh:null,v9:JSON.parse(fs.readFileSync('/tmp/saved.json','utf8')).json,v12};
for(const mode in plans){if(mode!=='fresh'&&!plans[mode])continue;const pg=await b.newPage({viewport:{width:1280,height:1100}});const e=[];pg.on('pageerror',x=>e.push(x.message));
if(plans[mode])await pg.addInitScript(s=>{if(!localStorage.getItem('towerPlanner2'))localStorage.setItem('towerPlanner2',s)},plans[mode]);
await pg.goto('file:///tmp/idx-test.html');await pg.waitForTimeout(600);
const chk=()=>pg.evaluate(l=>{const by=Object.fromEntries(__t.st.p.map(p=>[p.id,p]));const bad=[],uq=[0,0,0];let lk=0;
for(const t of [0,1,2]){uq[t]=new Set(__t.L.T[t].flatMap(x=>x.pats)).size;for(const x of __t.L.T[t]){if(x.lock)lk++;const got=x.pats.map(i=>by[i].n);if(JSON.stringify(t?got:[...got].sort())!==JSON.stringify(t?l[x.k]:[...l[x.k]].sort()))bad.push(x.k)}}
return {bad,uq,lk,ver:__t.st.s.ver,n:__t.st.p.length,tot:__t.L.tot,over:__t.L.over.length,tw:__t.st.tw.slice(0,3).map(x=>[x.n,x.b,x.af]),shared:__t.L.shared.filter(x=>x.t<3).length,nogo:__t.st.p.filter(p=>/Coolant Cell|(Controller|Receiver|Signal) Circuit/.test(p.n)).length}},lay);
console.log(mode,JSON.stringify(await chk()),e);
await pg.click('#tab-towers');for(const t of [1,2]){await pg.click(`[data-t="${t}"]`);await pg.waitForTimeout(150);await pg.screenshot({path:`/tmp/v13-${mode}-${t}.png`})}
await pg.click('#afUp');await pg.waitForTimeout(100);console.log('af',await pg.evaluate(()=>[__t.st.tw[2].af,!!document.getElementById('afUp')]));
await pg.setViewportSize({width:400,height:900});console.log('w',await pg.evaluate(()=>document.documentElement.scrollWidth));await pg.reload();await pg.waitForTimeout(500);const r=await chk();console.log('reload',r.bad.length,JSON.stringify(r.tw))}await b.close()})();
