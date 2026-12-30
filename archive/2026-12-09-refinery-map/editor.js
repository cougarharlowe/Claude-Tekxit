
/* ---- plan cards ---- */
const KINDN={hx:'heat exchanger',dist:'distiller',tank:'tank'};
function cellsTxt(u){const c=cellsOf(u);if(!c.length)return 'Not on the map';const xs=c.map(q=>q[0]),zs=c.map(q=>q[1]);const r=a=>Math.min(...a)===Math.max(...a)?a[0]:Math.min(...a)+'–'+Math.max(...a);return `At ${r(xs)}, 64, ${r(zs)}`}
function endName(w){if(!w)return 'nothing yet';if(w.k==='u'){const u=U(w.id);return u?'your planned '+KINDN[u.t]:'nothing'}if(w.k==='m')return M[w.id].name.split(':')[0];if(w.k==='r')return RC[w.id].name;if(w.k==='c')return 'another planned pipe';return `pipe run ${w.id}`}
const opt=(v,l,sel)=>`<option value="${v}"${sel?' selected':''}>${l}</option>`;
const lenSel=(attr,id,len)=>`<label>Length <select ${attr}="${id}">${[3,4,5].map(l=>opt(l,`${l} blocks · ${MULT[l]} mB/t`,len===l)).join('')}</select></label>`;
function unitCard(id,short){const u=U(id);if(!u)return '';const S=solve(PL),s=u.step&&SI[u.step];
 let h=`<h3 style="color:var(--grow)">Planned ${KINDN[u.t]}${u.t==='hx'?`, ${u.len} blocks`:''}</h3><p class="k">${cellsTxt(u)}</p>`;
 if(u.t==='tank'){const cs=unitConns(PL,u),r=cs.flatMap(c=>ends(PL,c)).flatMap(runsOf).find(e=>PE[e]);const f=r?S.x*PE[r].k:0;
  h+=`<p>Holds 16,000 mB.${r?` Joined to ${r} (${FL[PE[r].fl]}), ${fx(f)} mB/t: full in about ${f?fx(16000/f/1200):'∞'} minutes.`:' Draw a pipe from it to the line it should store.'}</p>`}
 else if(s)h+=`<p>Joins step ${s.n}, ${s.name}${u.via&&!u.manual?`, through its pipe to ${u.via}`:''}.</p><p><b>${fx(unitFlow(PL,S,u))} of ${fx(unitCap(PL,u))} mB/t</b>${unitCap(PL,u)<(u.t==='hx'?MULT[u.len]:s.rate)?' (held back by its own pipe)':''}.</p>`;
 else h+=`<p class="bad">Not connected yet. Draw a pipe from it to the line it should join${u.t==='dist'?' (E19, E9 or E17)':u.t==='hx'?' (for example E20 or E14)':''}, or pick its step below.</p>`;
 if(short)return h+'<p class="k">Click to edit it. In Move, drag it to move it.</p>';
 if(u.t!=='tank')h+=`<p><label>Step <select data-ustep="${id}">${opt('','From its pipes',!u.manual)}${STEPS.filter(x=>x.t===u.t).map(x=>opt(x.id,`${x.n}. ${x.name}`,u.manual&&u.step===x.id)).join('')}</select></label></p>`;
 if(u.t==='hx')h+=`<p>${lenSel('data-ulen',id,u.len)}</p>`;
 h+=`<p class="btns">${u.t==='hx'?`<button class="sm" data-urot="${id}">Turn it</button>`:''}<button class="sm" data-udel="${id}">Remove</button></p>`;
 if(s)h+=`<p><b>How to pipe it.</b> ${s.how}</p>`;
 return h}
function connFlow(c,S){for(const w of ends(PL,c))if(w.k==='u'){const u=U(w.id);if(u&&live(PL,u))return unitFlow(PL,S,u)}return null}
function connFluid(c){for(const w of ends(PL,c)){if(w.k==='e'&&E[w.id])return E[w.id][3]||'empty';if(w.k==='u'){const u=U(w.id);if(u&&u.step)return SI[u.step].fl}}return 'empty'}
function connCard(id,short){const c=PL.conns.find(q=>q.id===id);if(!c)return '';const S=solve(PL),[a,b]=[endAt(PL,c,0),endAt(PL,c,c.cells.length-1)],f=connFlow(c,S);
 let h=`<h3 style="color:var(--grow)">Planned pipe, ${c.cells.length} block${c.cells.length>1?'s':''}</h3><p>${DRAWP[c.type][0]}${c.type==='void'?'':' pipe'}, up to ${DRAWP[c.type][1]} mB/t.</p><p>From ${endName(a)} to ${endName(b)}.</p>`+(f!=null?`<p><b>${fx(f)} mB/t</b> in your plan.</p>`:'');
 if(short)return h+'<p class="k">Click to change its pipe type.</p>';
 return h+`<p><label>Pipe <select data-ctype="${id}">${Object.entries(DRAWP).map(([k,[nm,r]])=>opt(k,`${nm} · ${r}`,c.type===k)).join('')}</select></label></p><p class="btns"><button class="sm" data-cdel="${id}">Remove</button></p>`}
function planEdgeCtl(id){const d=PE[id];if(!d)return '';const S=solve(PL),c=ecap(PL,id),b=S.bind.includes(id);
 let h=`<hr><p><b style="color:var(--grow)">Plan a change</b></p><p><label>Rebuild as <select data-epipe="${id}">${Object.entries(PIPES).map(([k,[nm,r]])=>opt(k,`${nm} · ${r} mB/t`,PL.pipe[id]===k)).join('')}</select></label></p>`;
 if(d.pull||d.pd)h+=`<p><label>Pulled by <select data-epull="${id}">${Object.entries(PULLS).map(([k,[nm,r]])=>opt(k,`${nm} pipe · ${r}${d.pd?' each':''}`,PL.pull[id]===k)).join('')}</select></label></p>`;
 if(id==='E10')h+=`<p><label>Residue goes to <select data-res="1">${opt('full','the 8 full tanks (distiller A stops)',PL.res==='full')}${opt('void','a void pipe (deletes it)',PL.res==='void')}${opt('tanks','new tanks',PL.res==='tanks')}</select></label></p>`;
 return h+`<p>In your plan: <b${b?' class="bad"':''}>${id==='E2'?`refills up to ${fx(c)}`:`${fx(S.x*d.k)} of ${fx(c)}`} mB/t</b>${b?' · this sets the pace':''}.</p>`}
function planMachCtl(id){const u=U(id);if(!u)return '';const S=solve(PL);let h=`<hr><p><b style="color:var(--grow)">Plan a change</b></p>`;
 if(u.t==='hx')h+=`<p>${lenSel('data-blen',id,u.len)}</p>`;
 if(id==='HX2'||id==='HX1')h+=`<p><button class="sm" data-spare="${u.on?0:1}">${u.on?'Disconnect':'Connect'} the spare pair</button></p>`;
 if(u.on&&u.step)h+=`<p>In your plan: <b>${fx(unitFlow(PL,S,u))} of ${fx(unitCap(PL,u))} mB/t</b>.</p>`;
 return h}

/* ---- totals ---- */
function changed(){return JSON.stringify({u:PL.units.map(u=>[u.id,u.step,u.len,u.on,u.manual||0]),p:PL.pipe,q:PL.pull,r:PL.res,c:PL.conns.length})!==JSON.stringify({u:BUILT.units.map(u=>[u.id,u.step,u.len,u.on,0]),p:BUILT.pipe,q:BUILT.pull,r:BUILT.res,c:0})}
function renderTotals(){const S=solve(PL),T=totals(PL,S),T0=TOT0,ch=changed(),hrs=(amt,r)=>r>1e-9?fx(amt/(r*72000)):'∞';
 const row=(lab,k,note,cls)=>{const v=T[k],v0=T0[k];return `<tr${cls?` class="${cls}"`:''}><th scope="row">${lab}</th><td class="num">${fx(v)}</td><td class="num">${perH(v)} B</td><td>${note}</td>${ch?`<td class="num was">${Math.abs(v-v0)>1e-9?`<b class="${v>v0?'up':'dn'}">${v>v0?'+':'−'}${fx(Math.abs(v-v0))}</b>`:'same'}</td>`:''}</tr>`};
 const head=t=>`<tr class="sec"><th scope="rowgroup" colspan="${ch?5:4}">${t}</th></tr>`;
 const lav=T.lavaNet>=0?`lava tank +${perH(T.lavaNet)} B/h (E2 refills up to ${fx(T.refill)} mB/t)`:`<span class="bad">lava tank −${perH(-T.lavaNet)} B/h: empty in about ${hrs(TANK0.lava,-T.lavaNet)} h</span>`;
 const res=S.res==='full'?`<span class="bad">tanks full: distiller A stops once its own slot fills</span>`:S.res==='void'?'deleted by the void pipe':`new tanks +${perH(T.res)} B/h, 16,000 mB each lasts ${T.res?fx(16000/T.res/1200):'∞'} min`;
 $('tot').innerHTML=`<thead><tr><th></th><th scope="col">mB/t</th><th scope="col">per hour</th><th scope="col">tank change per hour</th>${ch?'<th scope="col">vs. built</th>':''}</tr></thead><tbody>`+
  head('Inputs')+row('Crude oil','x',`oil tank −${perH(T.x)} B/h (about ${hrs(TANK0.oil,T.x)} h if nothing refills it)`)+row('Lava','lava',lav)+row('Water','water','endless source')+
  row('Gaseous fuel burned by distiller engines','burn',`estimate: ${fx(T.mj)} MJ/t of distiller power`)+
  head('Outputs')+row('Gaseous fuel made','gas','distillers C and D')+row('Gaseous fuel left for your tanks','gasNet',`gas tanks +${perH(T.gasNet)} B/h`)+row('Light fuel','light',`light tanks +${perH(T.light)} B/h`)+row('Dense fuel','dense',`dense tanks +${perH(T.dense)} B/h`)+row('Residue','res',res,S.res==='full'?'warn':'')+'</tbody>';
 $('tot-sub').textContent=ch?'your plan, compared with what’s built':'what’s built now; edit the map to plan changes';
 const nx=S.L.find(l=>l.max>S.x+1e-9);
 const many=S.bind.length>1;$('pver').innerHTML=`Slowest part${many?'s':''}: <b class="bad">${S.bind.map(b=>limName(S.L.find(l=>l.id===b))).join(' and ')}</b>, which hold${many?'':'s'} the line to ${fx(S.x)} mB/t of crude.`+(nx?` Fix ${many?'them':'it'} and ${limName(nx)} is next, at ${fx(nx.max)} mB/t of crude.`:'')}

/* ---- your plan (side) ---- */
function renderSide(){const S=solve(PL),items=[];
 for(const u of PL.units){const b=BUILT.units.find(v=>v.id===u.id);
  if(!b)items.push(`<button class="item" data-pu="${u.id}"><span class="bn gr">+</span><span>Planned ${KINDN[u.t]}${u.t==='hx'?`, ${u.len} blocks`:''}</span><small>${u.t==='tank'?cellsTxt(u):u.step?`Step ${SI[u.step].n}, ${SI[u.step].name} · ${fx(unitFlow(PL,S,u))} mB/t`:'Not connected yet'}</small></button>`);
  else{if(b.len!==u.len)items.push(`<button class="item" data-pm="${u.id}"><span class="bn gr">↔</span><span>${SN[u.id][0]} lengthened</span><small>${u.len} blocks, ${MULT[u.len]} mB/t</small></button>`);
   if(u.id==='HX2'&&b.on!==u.on)items.push(`<button class="item" data-pm="HX2"><span class="bn gr">✓</span><span>Spare cooler pair connected</span><small>Adds 5 mB/t to Cooling 1 and 2</small></button>`)}}
 for(const c of PL.conns)items.push(`<button class="item" data-pc="${c.id}"><span class="bn gr">┅</span><span>Planned ${DRAWP[c.type][0].toLowerCase()} pipe</span><small>${c.cells.length} blocks · ${endName(endAt(PL,c,0))} to ${endName(endAt(PL,c,c.cells.length-1))}</small></button>`);
 for(const e of Object.keys(PE)){if(PL.pipe[e]!==BUILT.pipe[e]||(PL.pull[e]||'')!==(BUILT.pull[e]||''))items.push(`<button class="item" data-ed2="${e}"><span class="bn gr">${e}</span><span>Rebuilt as ${PIPES[PL.pipe[e]][0].toLowerCase()}${PL.pull[e]&&PL.pull[e]!==BUILT.pull[e]?`, pulled by ${PULLS[PL.pull[e]][0].toLowerCase()}`:''}</span><small>${PE[e].from} → ${PE[e].to}</small></button>`)}
 if(PL.res!==BUILT.res)items.push(`<button class="item" data-ed2="E10"><span class="bn gr">E10</span><span>Residue: ${PL.res==='void'?'void pipe':'new tanks'}</span><small>Distiller A keeps running</small></button>`);
 $('pside').innerHTML=`<p class="k">${items.length?'Click one to edit it.':'Nothing planned yet. Use the tools above the map: place machines, draw pipes, or click a pipe or heater to upgrade it.'}</p>`+(items.length?`<div class="list">${items.join('')}</div>`:'')+`<p class="btns"><button class="sm" data-undo>Undo</button><button class="sm" data-reset>Reset plan</button></p>`}

/* ---- commit, history, pins ---- */
let hist=[];
const pushHist=(snap)=>{hist.push(snap||clone(PL));if(hist.length>80)hist.shift()};
let drawQ=0;const schedDraw=()=>{if(!drawQ)drawQ=requestAnimationFrame(()=>{drawQ=0;draw()})};
function commit(o={}){try{localStorage.setItem(PKEY,JSON.stringify(PL))}catch(_){}
 if(o.pin){pinState=o.pin;pinned=true}draw();renderTotals();renderSide();drawFlow();refreshPin()}
function cardFor(s,short){if(!s)return '';return s.t==='u'?unitCard(s.id,short):s.t==='c'?connCard(s.id,short):s.t==='e'?edgeCard(s.id,short):s.t==='p'?pipeCard(s.p,short):s.t==='m'?machCard(s.id,short):''}
function refreshPin(){if(!pinState)return;const s=pinState;if((s.t==='u'&&!U(s.id))||(s.t==='c'&&!PL.conns.some(c=>c.id===s.id))){pinState=null;pinned=false;pin.innerHTML=PIN0;focus();return}
 pin.innerHTML=cardFor(s,false);
 if(s.t==='u')focus([],['pu-'+s.id]);else if(s.t==='c')focus([],['pc-'+s.id]);else if(s.t==='e')focus([s.id]);else if(s.t==='p')focus([s.p.e]);else if(s.t==='m')focus(M[s.id].e,[s.id])}
const PIN0=pin.innerHTML;

/* ---- tools ---- */
let tool='move',rot=0;
const HINT={move:'Drag to move around, scroll or pinch to zoom, click anything for its stats. Drag a planned machine to move it.',hx:'Click a block to place a heat exchanger. Press R or Turn to rotate it. Esc goes back to Move.',dist:'Click a block to place a distiller. Esc goes back to Move.',tank:'Click a block to place a tank (16,000 mB). Esc goes back to Move.',pipe:'Press on a machine or pipe and drag to draw a pipe. Let go on the machine or pipe it should join. Esc goes back to Move.',erase:'Click something you planned to remove it. Built blocks can’t be erased.'};
function setTool(t){tool=t;document.querySelectorAll('[data-tool]').forEach(b=>b.setAttribute('aria-pressed',b.dataset.tool===t?'true':'false'));$('t-hint').textContent=HINT[t];
 $('stage').dataset.tool=t;const g=svg.querySelector('#ghost');if(g)g.innerHTML='';if(t!=='move'){tip.style.display='none'}}
function footAt(t,cx,cz,len){if(t!=='hx')return {x:cx,z:cz};const o=Math.floor((len-1)/2);return rot?{x:cx-o,z:cz}:{x:cx,z:cz-o}}
function placeUnit(t,cx,cz){const len=t==='hx'?+$('t-len').value:3,p=footAt(t,cx,cz,len);pushHist();const u={id:'n'+PL.next++,ref:null,step:null,t,len,on:true,x:p.x,z:p.z,rot:t==='hx'?rot:0};PL.units.push(u);commit({pin:{t:'u',id:u.id}})}
function eraseAt(cx,cz){const w=whatAt(PL,cx,cz);if(!w||(w.k!=='u'&&w.k!=='c')){$('t-hint').textContent='That’s part of your build. Only planned things can be erased.';return}
 pushHist();if(w.k==='u')PL.units=PL.units.filter(u=>u.id!==w.id);else PL.conns=PL.conns.filter(c=>c.id!==w.id);commit()}
function ghostG(){let g=svg.querySelector('#ghost');if(!g){svg.insertAdjacentHTML('beforeend','<g id="ghost" pointer-events="none"></g>');g=svg.querySelector('#ghost')}return g}
function showGhost(t,cx,cz){const len=t==='hx'?+$('t-len').value:1,p=footAt(t,cx,cz,len),w=t==='hx'&&rot?len:1,h=t==='hx'&&!rot?len:1;
 ghostG().innerHTML=`<rect class="plan ghostr" x="${p.x+.06}" y="${p.z+.06}" width="${w-.12}" height="${h-.12}" rx=".12"/>`}
function extend(s,cx,cz){let [lx,lz]=s.cells[s.cells.length-1],g=0;
 while((lx!==cx||lz!==cz)&&g++<300){if(Math.abs(cx-lx)>=Math.abs(cz-lz))lx+=Math.sign(cx-lx);else lz+=Math.sign(cz-lz);
  const pv=s.cells[s.cells.length-2];if(pv&&pv[0]===lx&&pv[1]===lz)s.cells.pop();else if(!s.cells.some(q=>q[0]===lx&&q[1]===lz))s.cells.push([lx,lz])}}
const cpath=cells=>cells.map((c,i)=>`${i?'L':'M'}${c[0]+.5} ${c[1]+.5}`).join('');
function drawStroke(s){const ty=$('t-pipe').value;ghostG().innerHTML=`<path class="strk${ty==='void'?' void':''}" d="${cpath(s.cells)}"/>`+s.cells.map(c=>`<circle class="strkd" cx="${c[0]+.5}" cy="${c[1]+.5}" r=".14"/>`).join('')}
function addConn(cells){pushHist();const c={id:'c'+PL.next++,type:$('t-pipe').value,cells};PL.conns.push(c);commit({pin:{t:'c',id:c.id}})}
document.querySelectorAll('[data-tool]').forEach(b=>b.addEventListener('click',e=>{if(b.dataset.dragged){delete b.dataset.dragged;return}setTool(tool===b.dataset.tool&&b.dataset.tool!=='move'?'move':b.dataset.tool)}));
$('t-pipe').innerHTML=Object.entries(DRAWP).map(([k,[nm,r]])=>opt(k,`${nm} · ${r} mB/t`,k==='stone')).join('');
$('t-pipe').addEventListener('change',()=>setTool('pipe'));$('t-len').addEventListener('change',()=>setTool('hx'));
$('t-rot').onclick=()=>rotate();
function rotate(){rot=rot?0:1;if(pinState&&pinState.t==='u'){const u=U(pinState.id);if(u&&u.t==='hx'){pushHist();u.rot=u.rot?0:1;commit();return}}$('t-hint').textContent=`New heat exchangers now run ${rot?'east–west':'north–south'}.`}
function undo(){if(!hist.length)return;PL=hist.pop();commit()}
addEventListener('keydown',e=>{if(e.target.closest&&e.target.closest('select,input,textarea'))return;if(e.key==='Escape')setTool('move');else if(e.key==='r'||e.key==='R')rotate();else if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='z'){e.preventDefault();undo()}});
/* drag a machine from the toolbar onto the map */
let tdrag=null;
document.querySelectorAll('[data-drag]').forEach(b=>b.addEventListener('pointerdown',e=>{if(e.button>0)return;tdrag={t:b.dataset.drag,b,x0:e.clientX,y0:e.clientY,el:null};
 const mvf=ev=>{if(!tdrag)return;if(!tdrag.el){if(Math.hypot(ev.clientX-tdrag.x0,ev.clientY-tdrag.y0)<6)return;tdrag.el=document.createElement('div');tdrag.el.className='dghost';tdrag.el.textContent=KINDN[tdrag.t];document.body.append(tdrag.el);document.body.classList.add('dragging')}
  tdrag.el.style.left=ev.clientX+'px';tdrag.el.style.top=ev.clientY+'px';const over=document.elementFromPoint(ev.clientX,ev.clientY)?.closest('#map');$('stage').classList.toggle('over',!!over);
  if(over){const w=toW(ev.clientX,ev.clientY);showGhost(tdrag.t,Math.floor(w.x),Math.floor(w.y))}else ghostG().innerHTML=''};
 const up=ev=>{removeEventListener('pointermove',mvf);removeEventListener('pointerup',up);removeEventListener('pointercancel',up);const d=tdrag;tdrag=null;if(!d||!d.el)return;
  d.el.remove();document.body.classList.remove('dragging');$('stage').classList.remove('over');ghostG().innerHTML='';d.b.dataset.dragged='1';setTimeout(()=>delete d.b.dataset.dragged,400);
  if(ev.type==='pointerup'&&document.elementFromPoint(ev.clientX,ev.clientY)?.closest('#map')){const w=toW(ev.clientX,ev.clientY);placeUnit(d.t,Math.floor(w.x),Math.floor(w.y))}};
 addEventListener('pointermove',mvf);addEventListener('pointerup',up);addEventListener('pointercancel',up)}));

/* ---- control changes inside cards and the side panel ---- */
document.addEventListener('change',e=>{const t=e.target,d=t.dataset;if(!d)return;const snap=clone(PL);let ok=1;
 if(d.epipe)PL.pipe[d.epipe]=t.value;else if(d.epull)PL.pull[d.epull]=t.value;else if(d.res)PL.res=t.value;
 else if(d.blen)U(d.blen).len=+t.value;else if(d.ulen)U(d.ulen).len=+t.value;
 else if(d.ustep){const u=U(d.ustep);u.manual=!!t.value;u.step=t.value||null}
 else if(d.ctype)PL.conns.find(c=>c.id===d.ctype).type=t.value;else ok=0;
 if(ok){pushHist(snap);commit()}});
document.addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;const d=b.dataset;
 if(d.spare!==undefined){pushHist();for(const u of PL.units)if(u.id==='HX1'||u.id==='HX2')u.on=d.spare==='1';commit()}
 else if(d.urot){pushHist();const u=U(d.urot);u.rot=u.rot?0:1;commit()}
 else if(d.udel){pushHist();PL.units=PL.units.filter(u=>u.id!==d.udel);commit()}
 else if(d.cdel){pushHist();PL.conns=PL.conns.filter(c=>c.id!==d.cdel);commit()}
 else if(d.undo!==undefined||b.id==='t-undo')undo();
 else if(d.reset!==undefined||b.id==='t-reset'){if(!changed()&&!PL.conns.length)return;pushHist();PL=clone(BUILT);commit()}
 else if(d.pu){pinState={t:'u',id:d.pu};pinned=true;refreshPin()}
 else if(d.pc){pinState={t:'c',id:d.pc};pinned=true;refreshPin()}
 else if(d.pm){pinState={t:'m',id:d.pm};pinned=true;refreshPin()}
 else if(d.ed2){pinState={t:'e',id:d.ed2};pinned=true;refreshPin()}
 else return;
 if(matchMedia('(max-width:980px)').matches&&(d.pu||d.pc||d.pm||d.ed2))pin.scrollIntoView({block:'nearest',behavior:'smooth'})});
