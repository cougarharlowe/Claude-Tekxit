const {make,step,stuck,full}=require('./model.js');
const O=[['iron',640],['copper',192],['gccopper',128],['tin',160],['aluminum',160],['silver',160],['gold',320]];
const C={now:{faults:1,filters:'now'},fixed:{filters:'now'},open:{filters:'open'},ring:{filters:'open',ring:50},more:{filters:'open',ring:50,n:20},m22:{filters:'open',ring:50,n:20},nopatch:{filters:'open',ring:1},ringNow:{filters:'now',ring:50}};
const run=(c,o)=>{const s=make(c,o);while(s.dust<s.total&&s.tick-s.last<8000)step(s);const ores=o.reduce((a,x)=>a+x[1],0);const done=s.dust===s.total;
 return `${done?'done':'STOP'} ${s.dust}/${s.total} ${(s.tick/1200).toFixed(1)} min ${done?Math.round(ores/s.tick*72000)+'/h':''} jam ${s.F.filter((f,i)=>stuck(s,i)).length} full ${s.F.filter((f,i)=>full(s,i)).length} left ${s.W.reduce((a,w)=>a+w.out.a,0)+s.F.reduce((a,f)=>a+f.in.a+f.out.a,0)+s.S.reduce((a,v)=>a+v.t.a,0)}`};
for(const k in C)console.log(k.padEnd(11),run(C[k],O));
for(const [n,o] of [['iron 10k',[['iron',10000]]],['8 ores x 1000',['iron','copper','gccopper','tin','aluminum','silver','gold','iridium'].map(x=>[x,1000])]])
 for(const k of ['fixed','open','ring','more','nopatch'])console.log(n,k,run(C[k],o));
// random orders with the patch must always finish, and without it nearly never
let r=7;const rnd=()=>(r=(r*16807)%2147483647)/2147483647;let a=0,b=0,c=0;const T=60;
for(let i=0;i<T;i++){const o=['iron','copper','gccopper','tin','aluminum','silver','gold'].map(x=>[x,Math.floor(rnd()*400)]).filter(x=>x[1]);
 for(const [k,f] of [['ring',0],['more',1],['nopatch',2]]){const s=make(C[k],o);while(s.dust<s.total&&s.tick-s.last<8000)step(s);if(s.dust===s.total){if(!f)a++;else if(f===1)b++;else c++}}}
console.log('random orders finished: ring',a,'more',b,'no patch',c,'of',T);
