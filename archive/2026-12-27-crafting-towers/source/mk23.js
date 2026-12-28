const {chromium}=require('playwright'),fs=require('fs');
(async()=>{const b=await chromium.launch();const pg=await b.newPage();const e=[];pg.on('pageerror',x=>e.push(x.message));await pg.goto('file:///tmp/idx-test.html');await pg.waitForTimeout(500);
const rd=f=>fs.readFileSync('/home/user/work/'+f,'utf8').trim().split('\n').map(l=>l.split('|')[1]);
const c=JSON.parse(fs.readFileSync('/home/user/work/copies.json','utf8'));
const r=await pg.evaluate(({t2,t3,c})=>{const st=__t.st;const by=new Map(st.p.filter(p=>!p.k).map(p=>[p.n,p]));const miss=[];
 const W=[...c.lead,...c.w,...t2],E=[...c.lead,...c.e,...t3];for(const [L,o] of [[W,t2],[E,t3]])for(const n of c.m){if(new Set(L).size>=288)break;if(!L.includes(n))L.push(n)}
 for(const p of st.p)p.tw=undefined;for(const k in st.pin)if(/\|[12]$/.test(k))delete st.pin[k];
 for(const [t,L] of [[1,W],[2,E]])for(const n of new Set(L)){const p=by.get(n);if(!p){miss.push(n);continue}(p.tw??=[]).push(t)}
 const L=__t.layout();const nm=Object.fromEntries(st.p.map(p=>[p.id,p]));const out={};
 for(const t of [1,2])for(const x of L.T[t])out[x.k]=x.pats.map(i=>nm[i].n);
 const sh=L.shared.filter(x=>x.t<3).map(x=>[x.k,x.busy,x.lane]);
 return {out,miss,tot:L.tot,busy:[1,2].map(t=>L.T[t].map(x=>x.busy).join('')),sh,over:L.over.slice(0,10)}},{t2:rd('t2.txt'),t3:rd('t3.txt'),c});
for(const t of [1,2])fs.writeFileSync(`/home/user/work/lay${t+1}.json`,JSON.stringify(Object.fromEntries(Object.entries(r.out).filter(([k])=>k[0]==t))));
console.log(r.miss,r.tot,r.busy,r.sh,r.over,e);await b.close()})();
