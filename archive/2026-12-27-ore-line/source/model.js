// Ore line model, one step = one game tick (20 a second).
// Every number comes from the mod code with the four add-ons that are in each machine.
const K={wash:53,ferm:10,sieve:20,raw:150,fermStep:20,dose:100,wOut:8000,fIn:1000,fOut:1000,sIn:8000,pull:200,oldPull:100,duct:60,slot:64};
// washer x,z  station x,z  sieve x,z  ores its filter lets in now  priority now  dust can't leave now
const LINES=[
 [208,301,207,301,206,301,['lapis','uranium','emerald','platinum','iridium'],0,0],
 [209,301,207,299,206,298,['silver','lead','sulfur','iridium'],0,1],
 [210,301,209,299,209,298,['silver','lead','sulfur'],0,1],
 [212,301,212,299,212,298,['redstone','uranium','emerald','platinum','iridium'],0,1],
 [214,301,215,299,215,298,['iron','tin','aluminum','copper'],3,1],
 [215,301,217,299,218,298,['iron','tin','aluminum','copper'],2,1],
 [216,301,217,301,218,301,['iron','tin','aluminum','copper'],1,0],
 [208,304,207,304,206,304,[],0,0],
 [216,304,217,304,218,304,['certus'],0,0],
 [208,307,207,307,206,307,['gold','coal','diamond','lead','nickel'],0,0],
 [209,307,207,309,206,310,['gold','coal','diamond','nickel','platinum'],0,0],
 [210,307,209,309,209,310,['gold','coal','diamond','emerald','iridium'],0,0],
 [212,307,212,309,212,310,['redstone'],0,0],
 [214,307,215,309,215,310,['iron','tin','aluminum','copper'],3,0],
 [215,307,217,309,218,310,['iron','tin','aluminum','copper'],2,0],
 [216,307,217,307,218,307,['iron','tin','aluminum','copper'],1,0],
 // the four spare stations with their sieves; no washer of their own
 [211,301,205,300,206,300,[],0,0],
 [213,301,219,300,218,300,[],0,0],
 [211,307,205,308,206,308,[],0,0],
 [213,307,219,308,218,308,[],0,0]];
// which washers hang on each of the chest's four conduit faces, nearest first
const NETS=[[3,2,1,0,7],[4,5,6],[13,12,14,15,11,10,9],[8]];
const fl=o=>o==='gccopper'?'copper':o;
const tank=c=>({t:null,a:0,c}),room=(k,t)=>(!k.a||k.t===t)?k.c-k.a:0;
const put=(k,t,n,st=1)=>{n=Math.min(n,room(k,t));n-=n%st;if(n>0){k.t=t;k.a+=n;return n}return 0};
const take=(k,n)=>{n=Math.min(n,k.a);k.a-=n;if(!k.a)k.t=null;return n};
function make(cfg,order){
  const N=cfg.n||16,WN=16;
  const s={tick:0,cfg,N,chest:order.map(o=>[...o]),total:order.reduce((a,o)=>a+3*o[1],0),dust:0,by:{},last:0};
  const open=cfg.filters==='open';
  s.W=LINES.slice(0,WN).map((l,i)=>({i,slot:null,n:0,p:0,out:tank(K.wOut),ok:open?null:l[6],pr:open?0:l[7],off:i===7&&!!cfg.faults,any:i===7&&!open}));
  s.nets=NETS.map(a=>({l:a.map(i=>s.W[i]),rr:0}));
  if(!open)for(const n of s.nets)n.l.sort((a,b)=>b.pr-a.pr);
  s.F=LINES.slice(0,N).map(()=>({in:tank(K.fIn),out:tank(K.fOut),p:0}));
  s.G=s.F.map(()=>tank(2000));
  s.S=s.F.map((f,i)=>({t:tank(K.sIn),p:0,slot:0,dead:!!cfg.faults&&LINES[i][8]}));
  for(const w of s.W)w.rr=w.i%N;
  return s}
const takes=(w,o)=>!w.off&&(w.any||!w.ok||w.ok.includes(o));
function feed(s){ // each face pulls 4 items of one stack every 10 ticks
  if(s.tick%10)return;
  for(const n of s.nets){const L=n.l.length;
    for(const c of s.chest){if(!c[1])continue;let left=Math.min(4,c[1]),got=0;
      for(let j=0;j<L&&left;j++){const w=n.l[(n.rr+j)%L];if(!takes(w,c[0])||(w.n&&w.slot!==c[0]))continue;
        const m=Math.min(left,K.slot-w.n);if(m>0){w.slot=c[0];w.n+=m;left-=m;got+=m;if(s.cfg.filters==='open'){n.rr=(n.rr+j+1)%L;j=-1;if(got)break}}}
      if(got){c[1]-=got;break}}}}
function step(s){
  s.tick++;feed(s);
  for(const w of s.W)if(w.n&&room(w.out,fl(w.slot))>=K.raw&&++w.p>=K.wash){w.p=0;put(w.out,fl(w.slot),K.raw);if(!--w.n)w.slot=null}
  if(s.cfg.ring)for(const w of s.W){ // Ender conduit: straight from the washer to the next station with room, in whole steps
    if(!w.out.a)continue;let n=Math.min(K.pull,w.out.a);const L=s.F.length;
    for(let j=0;j<L&&n>0&&w.out.a;j++){const q=(w.rr+j)%L,g=put(s.F[q].in,w.out.t,n,s.cfg.ring);if(g){take(w.out,g);n-=g;w.rr=(q+1)%L}}}
  else for(const w of s.W)if(w.out.a)take(w.out,put(s.F[w.i].in,w.out.t,Math.min(K.pull,w.out.a)));
  for(let i=0;i<s.F.length;i++){const f=s.F[i],g=s.G[i],v=s.S[i];
    if(f.in.a&&room(f.out,f.in.t)>=2&&++f.p>=K.ferm){f.p=0;const t=f.in.t,n=Math.min(K.fermStep,f.in.a,room(f.out,t)>>1);take(f.in,n);put(f.out,t,2*n)}
    if(f.out.a)take(f.out,put(g,f.out.t,Math.min(K.duct,f.out.a)));
    if(g.a)take(g,put(v.t,g.t,Math.min(K.duct,g.a)));
    if(v.t.a>=K.dose&&v.slot<64&&++v.p>=K.sieve){v.p=0;const t=v.t.t;take(v.t,K.dose);v.slot++;if(!v.dead){v.slot=0;s.dust++;s.by[t]=(s.by[t]||0)+1;s.last=s.tick}}}
}
// stuck: the sieve holds a part dose of one ore while another ore waits behind it
const stuck=(s,i)=>{const v=s.S[i].t,g=s.G[i],f=s.F[i];return v.a>0&&v.a<K.dose&&((g.a>0&&g.t!==v.t)||(!g.a&&f.out.a>0&&f.out.t!==v.t))};
const full=(s,i)=>s.S[i].slot>=64;
if(typeof module!=='undefined')module.exports={K,LINES,make,step,stuck,full,fl};
