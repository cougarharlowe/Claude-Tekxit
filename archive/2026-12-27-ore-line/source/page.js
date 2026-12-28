const $=i=>document.getElementById(i),fmt=n=>Math.round(n).toLocaleString('en-US');
const ORE={iron:['Iron','#d6402f','Fe'],copper:['IC2 copper','#f08a24','Cu'],gccopper:['Galacticraft copper','#f08a24','Cu'],tin:['Tin','#2f7de1','Sn'],aluminum:['Aluminum','#8a5cd6','Al'],silver:['Silver','#7f8b98','Ag'],gold:['Gold','#e0ac00','Au']};
const amounts={iron:640,copper:192,gccopper:128,tin:160,aluminum:160,silver:160,gold:320};
const SAND=11703,MEAT=(1271712+33702761)/200;
const STOPS=[
 {id:'now',name:'Now',cfg:{faults:1,filters:'now'},say:'Five sieves at z298 fill up with dust and stop, washer 208, 304 is switched off, and most washers wait for an ore that isn\'t in the order.'},
 {id:'fixed',name:'Blockages fixed',cfg:{filters:'now'},say:'The z298 sieves reach the dust line and washer 208, 304 takes ore. The order finishes, but the filters still leave most columns idle.'},
 {id:'open',name:'Filters open',cfg:{filters:'open'},say:'Every washer takes whatever comes. Each column has its own pipes, so it finishes one ore before it starts the next.'},
 {id:'ring',name:'One ring for every ore',cfg:{filters:'open',ring:50},ring:1,say:'Every washer feeds every station through one ring of Ender Fluid Conduit. The patch on your server only lets whole steps through, so different ores share it and no sieve ends up with a part dose.'},
 {id:'more',name:'Four spare stations on the ring',cfg:{filters:'open',ring:50,n:20},ring:1,say:'A, B, C and D are a station and a sieve each, with no washer of their own. They take meat from whichever washer has some.'},
 {id:'shared',name:'The same ring without the patch',cfg:{filters:'open',ring:1},ring:1,bad:1,say:'Meat gets split into odd amounts. Sieves are left holding part doses of one ore, and the next ore can\'t get past them.'}];
const orderList=()=>Object.keys(ORE).filter(k=>amounts[k]>0).map(k=>[k,amounts[k]]);
const mmss=t=>{const s=Math.floor(t/20);return Math.floor(s/60)+':'+String(s%60).padStart(2,'0')};
let pick='more',sim,playing=!matchMedia('(prefers-reduced-motion: reduce)').matches,hold=0;
const stop=()=>STOPS.find(s=>s.id===pick);

$('stops').innerHTML=STOPS.map((s,i)=>`<li class="${i===4?'end':''}${s.bad?'off':''}"><label for="s-${s.id}"><input type="radio" name="stop" id="s-${s.id}" value="${s.id}"${s.id===pick?' checked':''}><span class="dot"></span><span><b>${s.name}</b><span class="r" id="r-${s.id}"></span></span></label></li>`).join('');
$('order').innerHTML=Object.keys(ORE).map(k=>`<label for="o-${k}"><span><i style="background:${ORE[k][1]}"></i>${ORE[k][0]}</span><input id="o-${k}" type="number" inputmode="numeric" min="0" max="20000" step="16" value="${amounts[k]}"></label>`).join('');

function solve(){
  const o=orderList(),ores=o.reduce((a,x)=>a+x[1],0);
  for(const st of STOPS){const s=make(st.cfg,o);while(s.dust<s.total&&s.tick-s.last<9000)step(s);
    const done=s.dust===s.total,jam=s.F.filter((f,i)=>stuck(s,i)).length,min=s.tick/1200;
    const t=min<1?Math.round(min*60)+' seconds':min.toFixed(1)+' minutes';
    let h;if(!ores)h='Add some ore below.';
    else if(done)h=st.id==='more'?`Done in ${t}. A long mixed run makes about 18,300 ores an hour, not 14,900.`:`Done in ${t}.`;
    else h=`<span class="bad">${jam?'Freezes':'Never finishes'}.</span> Stops at ${fmt(s.dust)} of ${fmt(s.total)} dust${jam?`, with ${jam} of 16 sieves jammed`:''}.`;
    $('r-'+st.id).innerHTML=h}
  const need=ores*3;$('need').innerHTML=`This order is ${fmt(ores)} ores and takes ${fmt(need)} sand. `+(need>SAND?`<span class="bad">You have ${fmt(SAND)}, so it stops after ${fmt(SAND/3)} ores.</span>`:`You have ${fmt(SAND)}.`);
}

/* the map: real x and z, seen from above */
const C=40,X=x=>(x-203.6)*C+34,Z=z=>(z-296.6)*C+34;
const P=(...a)=>a.map((p,i)=>(i?'L':'M')+X(p[0])+' '+Z(p[1])).join('');
const RAW=LINES.map(l=>{const [wx,wz,fx,fz]=l,dx=fx-wx,dz=fz-wz,m=Math.min(Math.abs(dx),Math.abs(dz));return P([wx,wz],[fx-Math.sign(dx)*m,fz-Math.sign(dz)*m],[fx,fz])});
// the ring seen from above: y69 around the outside, y70 under the washers. One lane per ore, always in the same place
const LANES=['iron','copper','tin','aluminum','silver','gold'];
const loop=d=>`${P([207-d,299-d],[217+d,299-d],[217+d,309+d],[207-d,309+d])}Z`,cross=d=>P([207,301+d],[217,301+d])+P([207,307+d],[217,307+d])+P([207,304+d],[208,304+d])+P([217,304+d],[216,304+d]);
const arms=d=>LINES.slice(16).map(l=>P([l[2]<212?207:217,l[3]+(l[3]===308?-.17:.17)+d],[l[2],l[3]+(l[3]===308?-.17:.17)+d])).join('');
const NEW=[16,17,18,19];
function drawMap(){
  const T=(x,y,t,a='')=>`<text x="${x}" y="${y}" fill="var(--mute)" font-size="13" text-anchor="middle" ${a}>${t}</text>`;
  let h=`<rect x="${X(206.5)}" y="${Z(298.5)}" width="${11*C}" height="${11*C}" rx="26" fill="var(--floor)"/>`;
  for(const x of [206,209,212,215,218])h+=T(X(x),56,'x'+x);
  for(const z of [298,301,304,307,310])h+=T(2,Z(z)+4,z).replace('"middle"','"start"');
  // dust line under the floor
  h+=`<g fill="none" stroke-width="7" stroke-linejoin="round" stroke-linecap="round"><path d="${P([206,301],[206,310],[218,310],[218,301])}" stroke="var(--rule)"/><path d="${P([218,310],[219.2,311.2],[220,311.2])}" stroke="var(--rule)"/><path id="join" d="${P([206,301],[206,298],[218,298],[218,301])}"/></g>`;
  h+=LINES.map((l,i)=>l[8]?`<path class="deadend" d="${P([l[4],l[5]],[l[4],l[5]-.62])}M${X(l[4])-9} ${Z(l[5]-.62)}h18" stroke="var(--red)" stroke-width="5" fill="none"/>`:'').join('');
  h+=T(X(219.75),Z(311.2)-12,'to the ME');
  // the ring and what flows in it
  h+=`<g id="halves" fill="none"><g stroke="var(--band)" stroke-width="28" stroke-linejoin="round"><path d="${loop(0)}"/><path d="${cross(0)}"/><path class="more" d="${arms(0)}"/></g>`+
    LANES.map((o,k)=>{const d=(k-2.5)*4.3/C;return `<g class="lane" id="lane-${o}" stroke="${ORE[o][1]}"><path d="${loop(d)}"/><path d="${cross(d)}"/><path class="more" d="${arms(d)}"/></g>`}).join('')+`</g>`;
  h+=RAW.map((d,i)=>i>15?'':`<path id="p${i}" d="${d}" fill="none" stroke-width="9" stroke-linejoin="round"/>`).join('');
  h+=LINES.map((l,i)=>{const o=i>15?.17:0,z=l[3]+(l[3]===308?-o:o);return `<path id="q${i}" class="${i>15?'more':''}" d="${i>15?P([l[2],z],[l[4],z]):P([l[2],l[3]],[l[4],l[5]])}" fill="none" stroke-width="7"/>`}).join('');
  h+=`<g><rect x="${X(214)-15}" y="${Z(304)-13}" width="30" height="26" rx="4" fill="#5b8f86"/><path d="M${X(214)-15} ${Z(304)-2}h30" stroke="#fff" stroke-width="2"/><rect x="${X(214)-3}" y="${Z(304)-5}" width="6" height="7" fill="#fff"/></g>`+T(X(214),Z(304)+30,'Ore chest');
  h+=`<g><rect x="${X(210.6)-13}" y="${Z(304)-15}" width="26" height="30" rx="6" fill="#d9487a"/><ellipse cx="${X(210.6)}" cy="${Z(304)-13}" rx="13" ry="4" fill="#f08bab"/></g>`+T(X(210.6),Z(304)+30,'Meat tank');
  h+=`<g id="halo" fill="none" stroke="var(--blue)" stroke-width="4"></g>`;
  h+=LINES.map((l,i)=>{const [wx,wz,fx,fz,sx,sz]=l;
    return `<g class="${i>15?'more':''}"><rect x="${X(sx)-15}" y="${Z(sz)-15}" width="30" height="30" rx="5" fill="var(--tile)" stroke="var(--ink)" stroke-width="2.5" id="s${i}"/><rect x="${X(sx)-12}" width="24" id="sf${i}"/><text id="st${i}" x="${X(sx)}" y="${Z(sz)+5}" text-anchor="middle" font-size="13" font-weight="800" fill="var(--ink)" class="in"></text>
<circle cx="${X(fx)}" cy="${Z(fz)}" r="15" fill="var(--tile)" stroke="var(--ink)" stroke-width="5" id="f${i}"/><circle cx="${X(fx)}" cy="${Z(fz)}" id="ff${i}"/>${i>15?'':`
<rect x="${X(wx)-16}" y="${Z(wz)-16}" width="32" height="32" rx="7" fill="var(--tile)" stroke="var(--ink)" stroke-width="2.5" id="w${i}"/><rect x="${X(wx)-13}" width="26" rx="3" id="wf${i}"/><text id="wt${i}" x="${X(wx)}" y="${Z(wz)+5}" text-anchor="middle" font-size="14" font-weight="800" fill="var(--ink)" class="in"></text>`}</g>`}).join('');
  h+=NEW.map((i,k)=>{const l=LINES[i],left=l[2]<212;return `<text class="more" x="${X(l[2])+(left?-34:34)}" y="${Z(l[3])+7}" text-anchor="middle" font-size="19" font-weight="800" fill="var(--blue)">${'ABCD'[k]}</text>`}).join('');
  $('map').innerHTML=h}
const col=t=>t?ORE[t][1]:null;
function dress(){ // what a layout adds, drawn in blue
  const st=stop(),n=st.cfg.n||16,box=(x,z,r)=>`<rect x="${X(x)-r}" y="${Z(z)-r}" width="${2*r}" height="${2*r}" rx="${r/2.4}"/>`;
  document.querySelectorAll('#map .more').forEach(e=>e.style.display=n>16?'':'none');
  document.querySelectorAll('#map .deadend').forEach(e=>e.style.display=st.cfg.faults?'':'none');
  $('halves').style.display=st.ring===1?'':'none';
  $('kC').style.display=st.ring===1?'':'none';$('kN').style.display=st.id==='fixed'||st.id==='more'?'':'none';$('join').setAttribute('stroke',st.cfg.faults?'none':st.id==='fixed'?'var(--blue)':'var(--rule)');
  $('halo').innerHTML=st.id==='fixed'?box(208,304,21):st.id==='more'?NEW.map(i=>{const l=LINES[i];return box((l[2]+l[4])/2,l[3],21).replace(/x="[^"]+" (y="[^"]+") width="[^"]+"/,`x="${X(Math.min(l[2],l[4]))-22}" $1 width="${C+42}"`)}).join(''):''}
function paint(){
  const st=stop();let work=0,dead=0;
  const set=(id,a)=>{const e=$(id);for(const k in a)if(e.getAttribute(k)!==String(a[k]))e.setAttribute(k,a[k])};
  if(st.ring)for(const o of LANES)$('lane-'+o).style.display=sim.W.some(w=>w.out.t===o||(w.slot&&fl(w.slot)===o))?'':'none';
  sim.W.forEach((w,i)=>{const l=LINES[i],off=w.off,wt=w.slot?fl(w.slot):w.out.t;
    set('w'+i,{stroke:off?'var(--red)':'var(--ink)','stroke-dasharray':off?'4 4':'none'});
    set('wf'+i,{fill:wt?col(wt):'none',y:Z(l[1])-13+26*(1-Math.min(1,.35+w.n/24)),height:wt?26*Math.min(1,.35+w.n/24):0,opacity:.85});
    $('wt'+i).textContent=off?'off':wt?ORE[wt][2]:'';
    const f=sim.F[i];set('p'+i,{stroke:st.ring?'none':w.out.a||f.in.a?col(w.out.t||f.in.t):'var(--pipe)'})});
  for(let i=0;i<sim.N;i++){const f=sim.F[i],g=sim.G[i],s=sim.S[i],l=LINES[i];
    const jam=stuck(sim,i),fullUp=full(sim,i);
    if(jam||fullUp)dead++;else if(f.in.a||f.p)work++;
    const ft=f.out.t||f.in.t||g.t,lev=Math.min(1,(f.in.a+f.out.a/2)/600);
    set('ff'+i,{r:ft?5+7.5*lev:0,fill:ft?col(ft):'none'});
    set('f'+i,{stroke:jam||fullUp?'var(--red)':'var(--ink)'});
    set('q'+i,{stroke:g.t||f.out.t?col(g.t||f.out.t):s.t.a?col(s.t.t):'var(--pipe)'});
    const sl=Math.min(1,s.t.a/300);
    set('s'+i,{stroke:jam||fullUp?'var(--red)':'var(--ink)','stroke-width':jam||fullUp?5:2.5});
    set('sf'+i,{fill:s.t.t?col(s.t.t):'none',y:Z(l[5])+12-24*sl,height:24*sl,opacity:.85});
    $('st'+i).textContent=fullUp?'full':jam?s.t.a:''}
  $('rDust').textContent=fmt(sim.dust);$('rOf').textContent='of '+fmt(sim.total)+' dust made';$('rTime').textContent=mmss(sim.tick);
  $('rWork').textContent=work;$('rN').textContent=`of ${sim.N} stations working`;$('rStuck').textContent=dead}
function restart(){sim=make(stop().cfg,orderList());hold=0;$('say').textContent=stop().say;dress();paint()}
let prev=0,acc=0;
function frame(t){const dt=Math.min(100,t-prev);prev=t;
  if(playing&&!document.hidden){
    const over=sim.dust>=sim.total||sim.tick-sim.last>9000;
    if(over){hold+=dt;if(hold>6000&&sim.total)restart()}
    else{acc+=dt/50*$('speed').value;let n=Math.min(400,Math.floor(acc));acc-=n;while(n-->0)step(sim);paint()}}
  requestAnimationFrame(frame)}

$('stops').addEventListener('change',e=>{pick=e.target.value;restart()});
$('order').addEventListener('input',e=>{const k=e.target.id.slice(2);amounts[k]=Math.max(0,Math.min(20000,Math.floor(+e.target.value||0)));solve();restart()});
const setPlay=p=>{playing=p;$('play').textContent=p?'Pause':'Play';$('map').classList.toggle('still',!p)};
$('play').addEventListener('click',()=>setPlay(!playing));
$('again').addEventListener('click',restart);
