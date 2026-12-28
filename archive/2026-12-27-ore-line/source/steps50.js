// shared ring, all ores, stations only accept multiples of STEP raw mB. Random sieve pauses to stress it.
const K={wash:53,ferm:10,sieve:20,raw:150,fermStep:20,dose:100,wOut:8000,fIn:1000,fOut:1000,sIn:8000,duct:60};
const rnd=s=>()=>((s=Math.imul(s^s>>>15,2246822519)+0x9e3779b9|0)>>>0)/4294967296;
const tank=c=>({t:null,a:0,c}),room=(k,t)=>(!k.a||k.t===t)?k.c-k.a:0;
const put=(k,t,n,st=1)=>{n=Math.min(n,room(k,t));n-=n%st;if(n>0){k.t=t;k.a+=n;return n}return 0};
const take=(k,n)=>{n=Math.min(n,k.a);k.a-=n;if(!k.a)k.t=null;return n};
function run({W,N,STEP,pull,pipe,pause,seed,ores,kinds}){
  const r=rnd(seed),q=[];for(let i=0;i<ores;){const k=Math.floor(r()*kinds),n=1+Math.floor(r()*24);for(let j=0;j<n&&i<ores;j++,i++)q.push(k)}
  const w=Array.from({length:W},()=>({o:null,p:0,out:tank(K.wOut),rr:0})),f=Array.from({length:N},()=>({i:tank(K.fIn),o:tank(K.fOut),p:0,g:tank(2000),s:tank(K.sIn),sp:0,off:0}));
  const ring=tank(56000);let dust=0,t=0,last=0,idle=0,lock=null,rr=0;
  while(dust<ores*3&&t-last<20000){t++;
    for(const x of w){if(x.o===null&&q.length)x.o=q.shift();if(x.o!==null&&room(x.out,x.o)>=K.raw&&++x.p>=K.wash){x.p=0;put(x.out,x.o,K.raw);x.o=null}}
    if(pipe==='store'){for(const x of w)if(x.out.a&&(lock===null||lock===x.out.t)){lock=x.out.t;take(x.out,put(ring,x.out.t,Math.min(100,x.out.a)))}
      if(ring.a){idle=0;for(let j=0;j<N&&ring.a;j++)take(ring,put(f[(rr+j)%N].i,ring.t,ring.a,STEP));rr=(rr+1)%N}else if(lock!==null&&++idle>=40){lock=null;idle=0}}
    else for(const x of w)if(x.out.a){let n=Math.min(pull,x.out.a);for(let j=0;j<N&&n>0&&x.out.a;j++){const k=(x.rr+j)%N,g=put(f[k].i,x.out.t,n,STEP);if(g){take(x.out,g);n-=g;x.rr=(k+1)%N}}}
    for(const m of f){
      if(m.i.a&&room(m.o,m.i.t)>=2&&++m.p>=K.ferm){m.p=0;const k=m.i.t,n=Math.min(K.fermStep,m.i.a,room(m.o,k)>>1);take(m.i,n);put(m.o,k,2*n)}
      if(m.o.a)take(m.o,put(m.g,m.o.t,Math.min(K.duct,m.o.a)));if(m.g.a)take(m.g,put(m.s,m.g.t,Math.min(K.duct,m.g.a)));
      if(m.off>0){m.off--;continue}if(pause&&r()<pause)m.off=200+Math.floor(r()*2000);
      if(m.s.a>=K.dose&&++m.sp>=K.sieve){m.sp=0;take(m.s,K.dose);dust++;last=t}}}
  return {done:dust===ores*3,t:last,rate:Math.round(dust/3/last*72000)}}
module.exports=run;
if(require.main===module){
const T=(name,c,n=40)=>{let ok=0,rate=0;for(let s=1;s<=n;s++){const x=run({...c,seed:s*7919});if(x.done){ok++;rate+=x.rate}}console.log(name.padEnd(58),`finished ${ok} of ${n}`,ok?Math.round(rate/ok)+'/h':'')};
const b={W:16,N:16,pull:200,ores:1600,kinds:8,pause:0};const p=1/6000;
for(const pipe of ['ender','store']){for(const STEP of [1,50,100])for(const pause of [0,p])T(`${pipe} step ${STEP} ${pause?'with stoppages':'no stoppages'}`,{...b,pipe,STEP,pause},20)}
T('ender, conduit pulls 50 a tick, no step, stoppages',{...b,pipe:'ender',STEP:1,pull:50,pause:p},20);
T('ender, conduit pulls 50 a tick, no step, none',{...b,pipe:'ender',STEP:1,pull:50},20);
for(const N of [18,20,22,24])T(`ender step 50, 16 washers + ${N} stations`,{...b,N,pipe:'ender',STEP:50,ores:6000},4);
T('ender step 50, 16+16 long',{...b,pipe:'ender',STEP:50,ores:6000},4);}
