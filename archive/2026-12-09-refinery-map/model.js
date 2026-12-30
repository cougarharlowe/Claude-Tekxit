
/* ---- names in process order ---- */
const SN={HX8:['Heater A','crude oil, heat 0 → 1','Heat A'],HX7:['Heater B','crude oil, heat 1 → 2','Heat B'],HX4:['Heater C','mixed heavy, heat 0 → 1','Heat C'],HX9:['Cooler 1','distilled oil, heat 2 → 1','Cool 1'],HX6:['Cooler 2','distilled oil, heat 1 → 0','Cool 2'],HX5:['Light cooler','light fuel, heat 1 → 0','Cool L'],HX3:['Dense cooler','dense fuel, heat 1 → 0','Cool D'],HX2:['Spare cooler 1','heat 2 → 1, not connected','Spare 1'],HX1:['Spare cooler 2','heat 1 → 0, not connected','Spare 2']};
for(const [k,[a,b,l]] of Object.entries(SN)){M[k].name=`${a} (${k}): ${b}`;M[k].l=l}
const rn=s=>typeof s==='string'?s.replace(/\bHX(\d)\b(?: \((?:dense|light) cooler\))?/g,(m,d)=>SN['HX'+d][0]):s;
for(const e of Object.values(E)){e[0]=rn(e[0]);e[9]=rn(e[9])}
for(const m of Object.values(M)){m.lines=m.lines.map(rn);m.state=rn(m.state);m.grow=rn(m.grow)}
for(const b of Object.values(BN))for(const k of ['mech','ev','eff','fix'])b[k]=rn(b[k]);

/* ---- plan model ---- */
const MULT={3:5,4:10,5:20};
const PIPES={cobble:['Cobblestone',10],stone:['Stone',20],sandstone:['Sandstone',20],clay:['Clay',40],iron:['Iron',40],quartz:['Quartz',40],gold:['Gold',80],diamond:['Diamond',80]};
const DRAWP={...PIPES,void:['Void (deletes fluid)',80]};
const PULLS={wood:['Wooden',10],dwood:['Diamond-wood',80]};
const STEPS=[
 {id:'HA',n:1,name:'Heating A',what:'crude oil, heat 0 → 1',t:'hx',fl:'oil',k:1,how:'Crude into the start’s bottom from E12, lava from E5 into the end’s outer face, hot oil out of the end’s top into E14.'},
 {id:'HB',n:2,name:'Heating B',what:'crude oil, heat 1 → 2',t:'hx',fl:'oil',k:1,how:'Oil into the start’s bottom from E14, lava from E5 into the end’s outer face, searing oil out of the end’s top into E19.'},
 {id:'DA',n:3,name:'Distilling crude',what:'8 searing crude → 8 distilled + 1 residue',t:'dist',rate:4,fl:'oil',k:1,how:'Feed it from E19 on a side face. A wooden pipe on top into E11, one underneath into E10, and an iron engine on gaseous fuel.'},
 {id:'C1',n:4,name:'Cooling 1',what:'distilled oil, heat 2 → 1',t:'hx',fl:'dist',k:1,how:'Hot oil from E11 into the end’s outer face, water into the start’s bottom, out of the start’s outer face into E25.'},
 {id:'C2',n:5,name:'Cooling 2',what:'distilled oil, heat 1 → 0',t:'hx',fl:'dist',k:1,how:'Oil from E25 into the end’s outer face, water underneath, out into E9.'},
 {id:'DCD',n:6,name:'Distilling fuel',what:'8 distilled → 16 gaseous + 5 mixed heavy',t:'dist',rate:2,fl:'dist',k:1,how:'Feed it from E9. A wooden pipe on top into E1, one underneath into E20, and an iron engine.'},
 {id:'HC',n:7,name:'Heating C',what:'mixed heavy, heat 0 → 1',t:'hx',fl:'mixh',k:5/8,how:'Mixed heavy into the start’s bottom from E20, lava from E5, hot fuel out of the end’s top into E17.'},
 {id:'DB',n:8,name:'Distilling products',what:'5 hot mixed heavy → 4 light + 2 dense',t:'dist',rate:1.875,fl:'mixh',k:5/8,how:'Feed it from E17. A wooden pipe on top into E18, one underneath into E16, and an iron engine.'},
 {id:'CL',n:9,name:'Cooling light fuel',what:'light fuel, heat 1 → 0',t:'hx',fl:'light',k:1/2,how:'Light fuel from E18 into the end’s outer face, water underneath, out into E4.'},
 {id:'CD',n:9,name:'Cooling dense fuel',what:'dense fuel, heat 1 → 0',t:'hx',fl:'dense',k:1/4,how:'Dense fuel from E16 into the end’s outer face, water underneath, out into E3.'}
];
const SI=Object.fromEntries(STEPS.map(s=>[s.id,s]));
const PE={
 E12:{k:1,pull:1,fl:'oil',from:'crude oil tank',to:'Heater A'},
 E14:{k:1,fl:'oil',from:'Heater A',to:'Heater B'},
 E19:{k:1,fl:'oil',from:'Heater B',to:'distiller A'},
 E11:{k:1,pd:'DA',fl:'dist',from:'distiller A (top)',to:'Cooler 1'},
 E10:{k:1/8,pd:'DA',fl:'res',from:'distiller A (bottom)',to:'residue tanks'},
 E25:{k:1,fl:'dist',from:'Cooler 1',to:'Cooler 2'},
 E9:{k:1,fl:'dist',from:'Cooler 2',to:'distillers C and D'},
 E1:{k:2,pd:'DCD',fl:'gas',from:'distillers C and D (top)',to:'engines and gas tanks'},
 E20:{k:5/8,pd:'DCD',fl:'mixh',from:'distillers C and D (bottom)',to:'Heater C'},
 E17:{k:5/8,fl:'mixh',from:'Heater C',to:'distiller B'},
 E18:{k:1/2,pd:'DB',fl:'light',from:'distiller B (top)',to:'light cooler'},
 E16:{k:1/4,pd:'DB',fl:'dense',from:'distiller B (bottom)',to:'dense cooler'},
 E4:{k:1/2,fl:'light',from:'light cooler',to:'light tanks'},
 E3:{k:1/4,fl:'dense',from:'dense cooler',to:'dense tanks'},
 E5:{k:21/8,fl:'lava',from:'lava tank',to:'Heaters A, B and C'},
 E2:{k:0,pull:1,fl:'lava',from:'ender tank 1-1-1',to:'lava tank'}
};
const RIN={E12:'HA',E14:'HB',E19:'DA',E11:'C1',E25:'C2',E9:'DCD',E20:'HC',E17:'DB',E18:'CL',E16:'CD'};
const ROUT={E14:'HA',E19:'HB',E11:'DA',E10:'DA',E25:'C1',E9:'C2',E1:'DCD',E20:'DCD',E17:'HC',E18:'DB',E16:'DB',E4:'CL',E3:'CD'};
const MSTEP={HX8:'HA',HX7:'HB',distA:'DA',HX9:'C1',HX2:'C1',HX6:'C2',HX1:'C2',distC:'DCD',distD:'DCD',HX4:'HC',distB:'DB',HX5:'CL',HX3:'CD'};
const BUILT={units:Object.entries(MSTEP).map(([ref,step])=>({id:ref,ref,step,t:M[ref].t,len:3,on:!(ref==='HX2'||ref==='HX1')})),
 pipe:{E12:'cobble',E14:'cobble',E19:'cobble',E11:'stone',E10:'stone',E25:'stone',E9:'stone',E1:'cobble',E20:'stone',E17:'cobble',E18:'cobble',E16:'cobble',E4:'cobble',E3:'cobble',E5:'stone',E2:'cobble'},
 pull:{E12:'wood',E11:'wood',E10:'wood',E1:'wood',E20:'wood',E18:'wood',E16:'wood',E2:'dwood'},
 res:'full',conns:[],next:1};
const clone=o=>JSON.parse(JSON.stringify(o));
const PKEY='refinery-plan-v2';
function loadPlan(){try{const s=JSON.parse(localStorage.getItem(PKEY));if(s&&Array.isArray(s.units)&&Array.isArray(s.conns)&&s.pipe)return s}catch(_){}return null}
let PL=loadPlan()||clone(BUILT);
const U=id=>PL.units.find(u=>u.id===id);
const fx=v=>!isFinite(v)?'∞':String(+(+v).toFixed(Math.abs(v)<10?2:1));
const perH=v=>n(Math.round(v*72));

/* built cells, for finding what a drawn pipe touches */
const BIDX={};
const bput=(x,z,it)=>{(BIDX[x+','+z]??=[]).push(it)};
for(const p of P)bput(p.x,p.z,{k:'e',id:p.e,y:p.y});
for(const [id,m] of Object.entries(M))if(['hx','dist','bct','ender'].includes(m.t))for(const c of m.c)bput(c[0],c[2],{k:'m',id,y:c[1]});
for(const [id,r] of Object.entries(RC)){const b=r.box;for(let x=b[0];x<=b[3];x++)for(let z=b[2];z<=b[5];z++)bput(x,z,{k:'r',id,y:b[1]})}
function cellsOf(u){if(u.x==null)return [];if(u.t!=='hx')return [[u.x,u.z]];const o=[];for(let i=0;i<u.len;i++)o.push(u.rot?[u.x+i,u.z]:[u.x,u.z+i]);return o}
function whatAt(pl,x,z,skipConn){
 for(const u of pl.units)if(!u.ref&&cellsOf(u).some(c=>c[0]===x&&c[1]===z))return {k:'u',id:u.id};
 for(const c of pl.conns)if(c.id!==skipConn&&c.cells.some(q=>q[0]===x&&q[1]===z))return {k:'c',id:c.id};
 const b=BIDX[x+','+z];if(!b)return null;
 const m=b.find(i=>i.k==='m');if(m)return m;const r=b.find(i=>i.k==='r');if(r)return r;
 const es=b.filter(i=>i.k==='e').sort((a,c)=>(PE[c.id]?1:0)-(PE[a.id]?1:0)||Math.abs(a.y-64)-Math.abs(c.y-64));const all=[...new Set(es.map(i=>i.id))];return {k:'e',id:all[0],all}}
function endAt(pl,c,i){const [x,z]=c.cells[i];const own=whatAt(pl,x,z,c.id);if(own)return own;
 for(const [dx,dz] of [[1,0],[-1,0],[0,1],[0,-1]]){const nb=[x+dx,z+dz];if(c.cells.some(q=>q[0]===nb[0]&&q[1]===nb[1]))continue;const w=whatAt(pl,nb[0],nb[1],c.id);if(w)return w}return null}
function ends(pl,c){return [endAt(pl,c,0),endAt(pl,c,c.cells.length-1)].filter(Boolean)}
const runsOf=w=>w.k==='e'?(w.all||[w.id]):w.k==='m'?(M[w.id].e||[]):w.k==='r'?(RC[w.id].e||[]):[];
function unitConns(pl,u){return pl.conns.filter(c=>ends(pl,c).some(w=>w.k==='u'&&w.id===u.id))}
function flat(pl,w,seen){if(w.k!=='c')return [w];if(seen.has(w.id))return [];seen.add(w.id);const c=pl.conns.find(q=>q.id===w.id);return c?ends(pl,c).flatMap(v=>flat(pl,v,seen)):[]}
function infer(pl){
 for(const u of pl.units){if(u.ref||u.t==='tank'||u.manual)continue;u.step=null;u.via=null;
  for(const c of unitConns(pl,u))for(const w of ends(pl,c).flatMap(v=>flat(pl,v,new Set([c.id])))){if(w.k==='u')continue;for(const r of runsOf(w)){for(const s of [RIN[r],ROUT[r]])if(s&&SI[s].t===u.t&&!u.step){u.step=s;u.via=r}}}}
 let res=pl.res;const touch=c=>ends(pl,c).some(w=>(w.k==='e'&&w.id==='E10')||(w.k==='m'&&w.id==='bct'));
 if(pl.conns.some(c=>c.type==='void'&&touch(c)))res='void';
 else if(pl.units.some(u=>u.t==='tank'&&unitConns(pl,u).some(touch)))res='tanks';
 pl.resNow=res}
const live=(pl,u)=>u.on&&u.step&&u.t!=='tank';
function unitCap(pl,u){const s=SI[u.step];let c=u.t==='hx'?MULT[u.len]:s.rate;if(!u.ref)for(const k of unitConns(pl,u))c=Math.min(c,DRAWP[k.type][1]);return c}
function capStep(pl,s){let c=0;for(const u of pl.units)if(u.step===s.id&&live(pl,u))c+=unitCap(pl,u);return c}
function ecap(pl,e){const d=PE[e];let c=PIPES[pl.pipe[e]][1];if(d.pull)c=Math.min(c,PULLS[pl.pull[e]][1]);
 if(d.pd)c=Math.min(c,PULLS[pl.pull[e]][1]*Math.max(1,pl.units.filter(u=>u.step===d.pd&&u.t==='dist'&&live(pl,u)).length));return c}
function solve(pl){infer(pl);const L=[];
 for(const s of STEPS){const c=capStep(pl,s);L.push({id:s.id,cap:c,k:s.k,max:c/s.k})}
 for(const [e,d] of Object.entries(PE))if(d.k){const c=ecap(pl,e);L.push({id:e,cap:c,k:d.k,max:c/d.k})}
 L.sort((a,b)=>a.max-b.max);const x=L[0].max;return {x,L,bind:L.filter(l=>l.max<=x+1e-9).map(l=>l.id),res:pl.resNow}}
const limName=l=>SI[l.id]?`step ${SI[l.id].n}, ${SI[l.id].name}`:`pipe ${l.id} (${PE[l.id].from} → ${PE[l.id].to})`;
const TANK0={oil:1.21e6,lava:3.30e6,gas:3.44e6,light:2.32e6,dense:2.14e6};
function totals(pl,S){const x=S.x,burn=6.5*x/15,lavaUse=21/8*x,refill=ecap(pl,'E2');
 return {x,lava:lavaUse,water:2.75*x,mj:6.5*x,burn,gas:2*x,gasNet:2*x-burn,light:x/2,dense:x/4,res:x/8,refill,lavaNet:refill-lavaUse}}
const SOLVE0=solve(clone(BUILT)),TOT0=totals(BUILT,SOLVE0);
function unitFlow(pl,S,u){if(!live(pl,u))return 0;const s=SI[u.step],c=capStep(pl,s);return c?S.x*s.k*unitCap(pl,u)/c:0}

let pinState=null;
