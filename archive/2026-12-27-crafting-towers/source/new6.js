// ---- groups, towers and layout
const GR={MC:'Minecraft',EIO:'Ender IO',TE:'Thermal',IC2:'IC2',AE2:'AE2',CC:'Computers',PIPE:'BuildCraft pipes',BLOCK:'Building blocks',STAR:'Star parts',OTH:'Other'};
const GN={'Insulated Copper Cable':'IC2','Copper Cable (bare)':'IC2','Electronic Circuit':'IC2','Machine Block (IC2)':'IC2','Glass Fibre Cable':'IC2','Gold Cable':'IC2','Insulated Gold Cable':'IC2','Advanced Circuit':'IC2','RE-Battery':'IC2','Dry Rubber':'IC2','Sugar Cane':'IC2',
'Conduit Binder Composite':'EIO','Item Conduit':'EIO','Energy Conduit':'EIO','Fluid Conduit':'EIO','Redstone Conduit':'EIO','Basic Item Filter (EnderIO)':'EIO',
'Servo':'TE','Filter':'TE','Retriever':'TE','Tin Gear':'TE','Iron Gear':'TE','Lead Gear':'TE','Machine Frame (Thermal)':'TE','Energy Cell Frame':'TE','Redstone Servo':'TE',
'Polished Andesite':'BLOCK','Networking Cable':'CC','Wired Modem':'CC','Wired Modem, full block':'CC','Wireless Modem':'CC','Computer':'CC','Disk Drive':'CC','Monitor':'CC',
'BuildCraft Tank':'PIPE','Pipe Sealant':'PIPE','Redstone Engine':'PIPE','Transfer Pipe (XU2)':'PIPE','Conveyor Belt':'OTH','Iron Chest':'OTH'};
for(const n of ['Oak Planks','Stick','Iron Bars','Torch','Chest','Hopper','Piston','Sticky Piston','Redstone Torch','Repeater','Comparator','Crafting Table','Glass Pane','Paper','Block of Quartz','Glowstone','Block of Redstone','Redstone Lamp','Lever','Track','Ladder'])GN[n]='MC';
const grp=p=>p.g||GN[p.n]||p.m||(/Stained Glass/.test(p.n)?'BLOCK':/ Pipe$/.test(p.n)?'PIPE':/(Fluxduct|Itemduct|Fluiduct)/.test(p.n)?'TE':'AE2');
const DEF_TW=[{n:'Everyday crafts',g:['MC','EIO','TE','IC2'],b:2,at:[232,42,327],af:5},{n:'AE2 and CC',g:['AE2','CC'],b:0},{n:'Pipes and blocks',g:['PIPE','BLOCK','OTH'],b:0},{n:'Star parts',g:['STAR'],b:0},...Array.from({length:8},()=>({n:'Copies',g:[],b:0}))];
const T1NOW=['Dry Rubber','Sugar Cane','Chest','Paper','BuildCraft Tank','Piston','Hopper','Oak Planks','Insulated Copper Cable'];
const lockNow=p=>({'0-6-W':T1NOW.map(n=>p.find(x=>x.n===n&&!x.k)?.id).filter(Boolean)});
const fresh=()=>({s:clone(DEF_S),p:clone(DEF_P),next:DEF_P.length,tw:clone(DEF_TW),lock:lockNow(DEF_P),pin:{}});
let st=fresh(),sel=null,tw=0,view='floor',sub='mach',tab='towers';
const DN={N:'North',E:'East',S:'South',W:'West'},DX={N:[0,-1],E:[1,0],S:[0,1],W:[-1,0]};
const craftP=()=>st.p.filter(p=>!p.k),procP=()=>st.p.filter(p=>p.k),isB=p=>p.u==='X'||p.u==='H';
function layout(){
 const s=st.s,slots=9*(1+s.exp),m=s.mode,apl=m==='f'?3:2,ifs=[],at={},T=[];
 for(let t=0;t<s.towers;t++){T.push([]);for(let f=0;f<s.floors;f++)for(const d of 'NESW'){
  const x={t,f,d,k:t+'-'+f+'-'+d,lane:(f%2===1)===(d==='N'||d==='S'),pats:[],busy:0};ifs.push(x);at[x.k]=x;T[t].push(x)}}
 const cp=craftP(),byId=Object.fromEntries(cp.map(p=>[p.id,p])),n={},hi=Array(s.towers).fill(0),tot=Array(s.towers).fill(0),over=[],hyper=new Set();
 const cnt=(id,t)=>n[id+'|'+t]||0,all={};
 const put=(p,x)=>{x.pats.push(p.id);n[p.id+'|'+x.t]=cnt(p.id,x.t)+1;all[p.id]=(all[p.id]||0)+1;tot[x.t]++;if(isB(p)){x.busy++;hi[x.t]++;if(p.u==='X')hyper.add(x)}};
 const open=x=>!x.lock&&x.pats.length<slots;
 for(const [k,ids] of Object.entries(st.lock||{})){const x=at[k];if(!x)continue;x.lock=1;for(const id of ids)if(byId[id])put(byId[id],x)}
 for(const [k,v] of Object.entries(st.pin||{})){const [id,t]=k.split('|'),x=at[t+'-'+v];if(x&&open(x)&&byId[id]&&!cnt(id,t))put(byId[id],x)}
 const best=(l,c)=>{let b=l[0];for(let i=1;i<l.length;i++)if(c(l[i],b)<0)b=l[i];return b};
 const na=x=>x.f<(st.tw[x.t]?.af||0)?1:0;
 const place=(p,t,must)=>{let c=T[t].filter(x=>open(x)&&!x.pats.includes(p.id));if(!c.length)return false;
  if(isB(p)){const free=c.filter(x=>x.lane&&!x.busy);if(free.length)c=free;else if(!must)return false;
   put(p,best(c,(a,b)=>a.busy-b.busy||na(a)-na(b)||(b.lane-a.lane)||a.pats.length-b.pats.length||b.f-a.f))}
  else{const w=p.u==='M'?x=>x.lane&&!x.busy?0:x.busy?1:2:x=>x.busy?0:x.lane?2:1;
   put(p,best(c,(a,b)=>na(a)-na(b)||a.pats.length-b.pats.length||w(a)-w(b)||b.f-a.f))}
  return true};
 const room=t=>T[t].some(open),tc=t=>st.tw[t]||{g:[]};
 const home=p=>{const g=grp(p),ts=T.map((_,t)=>t).filter(room);return ts.find(t=>tc(t).g.includes(g))??ts.find(t=>!tc(t).g.length)??ts.sort((a,b)=>tot[a]-tot[b])[0]};
 const ord=[...cp.filter(p=>p.u==='X'),...cp.filter(p=>p.u==='H'),...cp.filter(p=>p.u==='M'),...cp.filter(p=>p.u==='L')];
 for(const p of ord){
  if(p.tw){for(const t of p.tw)if(t<s.towers&&!cnt(p.id,t)&&!place(p,t,true))over.push(p.n)}
  else if(copiesOf(p)&&!all[p.id]){const h=home(p);if(h==null||!place(p,h,true))over.push(p.n)}}
 const dup=ord.filter(p=>!p.tw&&copiesOf(p)>1),mx=Math.max(0,...dup.map(copiesOf));
 for(let k=1;k<mx;k++)for(const p of dup){if((all[p.id]||0)>k||k>=copiesOf(p))continue;
  const ts=T.map((_,t)=>t).sort((a,b)=>cnt(p.id,a)-cnt(p.id,b)||(isB(p)?hi[a]-hi[b]:tot[a]-tot[b])||b-a);
  if(!ts.some(t=>place(p,t,false)))over.push(p.n)}
 const ends=f=>m==='f'?(f===0?1:0)+(f===s.floors-1?1:0):0;
 for(const x of ifs)x.a=m==='o'?(x.f>0?2:1):apl+ends(x.f);
 const asmTower=s.floors*(m==='f'?8:4)+(m==='f'?8:0),busy=ifs.filter(x=>x.busy);
 return {hyperN:hyper.size,ifs,at,T,over,slots,apl,asmTower,asmAll:asmTower*s.towers,highCopies:busy.length,highs:ord.filter(isB),highA:busy.reduce((a,x)=>a+x.a,0),tot,all,shared:busy.filter(x=>x.busy>1||!x.lane)};
}
const where=(L,id)=>L.ifs.filter(x=>x.pats.includes(id));
const fl=x=>'F'+(x.f+1)+' '+x.d;
const match=(p,q)=>(p.n+' '+(p.note||'')+' '+(p.k||'')+' '+GR[grp(p)]+(p.star?' star':'')).toLowerCase().includes(q);
const pbtn=(p,q)=>`<button class="pb ${p.u}${q&&!match(p,q)?' dim':''}" data-id="${p.id}" aria-pressed="${sel===p.id}" title="${esc(p.note||'')}">${esc(p.n)}</button>`;
function drawTowers(L){
 const s=st.s,q=$('find').value.trim().toLowerCase(),byId=Object.fromEntries(st.p.map(p=>[p.id,p]));
 if(tw!=='m'&&tw>=s.towers)tw=0;
 const pr=procP(),placed=L.ifs.reduce((a,x)=>a+x.pats.length,0);
 $('sum').textContent=`${craftP().length} patterns, ${placed} counting copies, in ${s.towers} towers (${Math.round(placed/(L.ifs.length*L.slots)*100)}% full)`+(L.over.length?`. ${L.over.length} copies don't fit a busy lane, so lower the copies in the settings.`:'.');
 const hit=q?st.p.filter(p=>match(p,q)):[],hs=new Set(hit.map(p=>p.id));
 $('hits').hidden=!q;
 $('hits').innerHTML=!q?'':hit.length?hit.slice(0,40).map(p=>`<div>${pbtn(p)}${p.k?`<button class="go" data-go="m" data-gid="${p.id}">${esc(p.k)}</button>`:where(L,p.id).slice(0,12).map(x=>`<button class="go" data-go="${x.t}" data-gid="${p.id}">Tower ${x.t+1}, ${fl(x)}</button>`).join('')}</div>`).join('')+(hit.length>40?`<span class="note">and ${hit.length-40} more</span>`:''):'<span class="note">Nothing matches. Add it on the right.</span>';
 $('tbs').innerHTML=L.T.map((list,t)=>{const c=st.tw[t]||{n:'Copies'},h=q?list.reduce((a,x)=>a+x.pats.filter(i=>hs.has(i)).length,0):0;
  let g='';for(let f=s.floors-1;f>=0;f--)for(const d of 'NESW'){const x=L.at[t+'-'+f+'-'+d];g+=`<i class="${x.lock?'k':x.pats.length>6?'b':x.pats.length?'a':''}"></i>`}
  return `<button class="tb" data-t="${t}" aria-pressed="${tw===t}" aria-label="Tower ${t+1}, ${esc(c.n)}, ${L.tot[t]} patterns"><b>${t+1}</b>${h?`<span class="hit">${h}</span>`:''}<span class="nm">${esc(c.n)}</span><span class="mini">${g}</span><span class="ct">${L.tot[t]} of ${s.floors*4*L.slots}</span></button>`}).join('')+
  `<button class="tb" data-t="m" aria-pressed="${tw==='m'}"><b>+</b>${q&&pr.some(p=>hs.has(p.id))?`<span class="hit">${pr.filter(p=>hs.has(p.id)).length}</span>`:''}<span class="nm">Machine interfaces</span><span class="ct" style="align-self:end">${pr.length} patterns</span></button>`;
 if(tw==='m'){const by={};for(const p of pr)(by[p.k]??=[]).push(p);
  $('tv').innerHTML=`<div class="th"><h2 style="margin:0">Machine interfaces</h2></div><p class="note">These recipes run in a machine, so they don't take tower slots. Put each group on an interface touching its machine, with blocking mode on.</p>`+
   Object.entries(by).sort((a,b)=>b[1].length-a[1].length).map(([k,l])=>`<div class="flr"><h3>${esc(k)} <span>${l.length} pattern${l.length>1?'s':''}, ${Math.ceil(l.length/9)} interface${l.length>9?'s':''}${MACH[k]?', '+(MACH[k][0]?MACH[k][0]+' at ':'')+esc(MACH[k][1]):''}</span></h3>${MACH[k]?.[2]?`<p class="note" style="margin:0 0 6px">${esc(MACH[k][2])}</p>`:''}<div class="ifc lst" style="display:block">${l.map(p=>pbtn(p,q)).join('')}</div></div>`).join('')}
 else{const c=st.tw[tw],list=L.T[tw],inG=list.filter(x=>x.lock).length,free=s.floors*4*L.slots-L.tot[tw],sh=L.shared.filter(x=>x.t===tw).length;
  const noA=c.af?list.filter(x=>x.f<c.af).length:0;
  let h=`<div class="th"><input type="text" id="twN" value="${esc(c.n)}" aria-label="Name of tower ${tw+1}"><select id="twB" aria-label="Status">${['Planned','Building','Linked to ME'].map((v,i)=>`<option value="${i}"${i===(c.b||0)?' selected':''}>${v}</option>`).join('')}</select>
   <div class="seg" role="group" id="viewSeg"><button data-v="floor" aria-pressed="${view==='floor'}">By floor</button><button data-v="mod" aria-pressed="${view==='mod'}">By mod</button></div></div>
   <div class="note">Tower ${tw+1}: ${L.tot[tw]} patterns, ${free} free slots, ${inG} of ${list.length} interfaces filled in game.${sh?` ${sh} busy pattern${sh>1?'s share':' shares'} an assembler.`:''}${noA?` <span class="bad">Floors 1 to ${c.af} have no assembler yet, so ${noA} interfaces can't craft.</span>`:''}</div>
   <div class="gch" role="group" aria-label="What this tower keeps"><span class="note" style="align-self:center">Keeps</span>${Object.entries(GR).map(([k,v])=>`<button data-g="${k}" aria-pressed="${c.g.includes(k)}">${v}</button>`).join('')}</div>`;
  if(view==='mod'){const by={};for(const x of list)for(const id of x.pats)(by[grp(byId[id])]??=[]).push([byId[id],x]);
   h+=Object.keys(GR).filter(k=>by[k]).map(k=>`<div class="flr"><h3>${GR[k]} <span>${by[k].length} patterns</span></h3><div class="scroll"><table class="stack"><thead><tr><th style="width:32%">Pattern</th><th>Recipe</th><th style="width:70px">Where</th></tr></thead><tbody>${by[k].sort((a,b)=>a[0].n.localeCompare(b[0].n)).map(([p,x])=>`<tr><td>${pbtn(p,q)}</td><td>${esc(p.note||'')}</td><td>${fl(x)}</td></tr>`).join('')}</tbody></table></div></div>`).join('')||'<p>This tower is empty.</p>'}
  else for(let f=s.floors-1;f>=0;f--)h+=`<div class="flr"><h3>Floor ${f+1}${c.at?` <span>y${c.at[1]+2*f}</span>`:''}${c.af&&f<c.af?' <span class="bad">no assembler yet</span>':''}</h3><div class="ifg">${[...'NESW'].map(d=>{const x=L.at[tw+'-'+f+'-'+d],[dx,dz]=DX[d];
    return `<div class="ifc${x.lane?' ln':''}${x.lock?' lk':''}"><div><b>${DN[d]}</b><span>${x.pats.length} of ${L.slots}</span><label title="Tick when these patterns are in the interface. They then stay put."><input type="checkbox" id="lk_${x.k}" data-lock="${x.k}"${x.lock?' checked':''}>In game</label>${c.at?`<span>${c.at[0]+dx}, ${c.at[1]+2*f}, ${c.at[2]+dz}</span>`:''}</div>${x.pats.map(id=>pbtn(byId[id],q)).join('')}</div>`}).join('')}</div></div>`;
  $('tv').innerHTML=h}
 drawPat(L,byId)}
function drawPat(L,byId){
 const p=byId[sel],el=$('pp');el.classList.toggle('on',!!p);
 if(!p){el.innerHTML='<h3>Pattern</h3><p class="note" style="margin:0">Tap any pattern to see its recipe, move it or copy it to another tower.</p>';return}
 const w=where(L,p.id),ts=new Set(w.map(x=>x.t)),here=tw!=='m'&&w.find(x=>x.t===tw);
 el.innerHTML=`<div style="display:flex;justify-content:space-between;gap:8px;align-items:start"><h3>${esc(p.n)}${p.star?' ★':''}</h3><button id="ppX" aria-label="Close" style="min-height:36px">Close</button></div>
 <label>Name<input type="text" id="ppN" value="${esc(p.n)}"></label><label>Recipe<textarea id="ppO">${esc(p.note||'')}</textarea></label>
 <label>Use<span class="seg" id="ppU" role="group">${[['X','Hyper'],['H','High'],['M','Medium'],['L','Low']].map(([k,v])=>`<button data-v="${k}" aria-pressed="${p.u===k}">${v}</button>`).join('')}</span></label>
 <label>Mod<select id="ppG">${Object.entries(GR).map(([k,v])=>`<option value="${k}"${grp(p)===k?' selected':''}>${v}</option>`).join('')}</select></label>`+
 (p.k?`<p class="note" style="margin:0">Made in: ${esc(p.k)}</p>`:`<div><b style="font-size:14px">In towers</b><div class="tn" id="ppT" style="margin-top:4px">${L.T.map((_,t)=>`<button data-v="${t}" aria-pressed="${ts.has(t)}">${t+1}</button>`).join('')}</div>${p.tw?'<button id="ppAuto" style="margin-top:6px;width:100%">Spread it automatically</button>':''}</div>
 ${here?`<label>Interface in tower ${tw+1}<select id="ppI"${here.lock?' disabled':''}><option value="">Automatic (${fl(here)})</option>${L.T[tw].filter(x=>!x.lock&&(x===here||x.pats.length<L.slots)).reverse().map(x=>`<option value="${x.f}-${x.d}"${st.pin[p.id+'|'+tw]===x.f+'-'+x.d?' selected':''}>Floor ${x.f+1} ${DN[x.d]}, ${x.pats.length} of ${L.slots}</option>`).join('')}</select></label>`:''}`)+
 `<button id="ppDel">Delete this pattern</button>`}
//==RENDER==
 render.L=L;drawTowers(L);
/*REND2*/
/*REND3*/
 drawStar();drawNeed();drawWiring();
}
function showTab(t,keep){tab=['towers','star','setup'].includes(t)?t:'towers';for(const k of ['towers','star','setup']){$('p-'+k).hidden=k!==tab;$('tab-'+k).setAttribute('aria-selected',String(k===tab))}
 if(!keep){try{localStorage.setItem('towerPlannerTab',tab)}catch(e){}}}
function showSub(v){sub=v;for(const k of ['mach','need','stage','hand'])$('s-'+k).hidden=k!==v;for(const b of $('subSeg').children)b.setAttribute('aria-pressed',String(b.dataset.v===v))}
//==EVENTS==
let saveT,db=null;
function changed(){render();try{localStorage.setItem('towerPlanner2',JSON.stringify(st))}catch(e){}
 clearTimeout(saveT);saveT=setTimeout(saveDb,800)}
async function saveDb(){if(!db)return;try{await db.doc('plan/current').set({json:JSON.stringify(st),at:Date.now()});$('saveMsg').textContent='Saved. Claude can read your plan.'}catch(e){$('saveMsg').textContent='Could not save online; kept in this browser.'}}
function setS(k,v){push();st.s[k]=v;changed()}
for(const k of SL){$(k).addEventListener('input',e=>{st.s[k]=+e.target.value;changed()});$(k).addEventListener('pointerdown',push);$(k).addEventListener('keydown',push)}
for(const [id,k,f] of SEGS)$(id).addEventListener('click',e=>{const v=e.target.dataset.v;if(v!=null)setS(k,f(v))});
for(const t of ['towers','star','setup'])$('tab-'+t).addEventListener('click',()=>{showTab(t);scrollTo(0,0)});
document.querySelector('.tabs').addEventListener('keydown',e=>{const o=['towers','star','setup'],i=o.indexOf(tab)+(e.key==='ArrowRight'?1:e.key==='ArrowLeft'?-1:0);if(i!==o.indexOf(tab)&&o[i]){showTab(o[i]);$('tab-'+o[i]).focus()}});
$('subSeg').addEventListener('click',e=>{if(e.target.dataset.v)showSub(e.target.dataset.v)});
const pat=()=>st.p.find(p=>p.id===sel),redraw=()=>drawTowers(render.L);
$('tbs').addEventListener('click',e=>{const b=e.target.closest('.tb');if(!b)return;tw=b.dataset.t==='m'?'m':+b.dataset.t;redraw();document.querySelector(`.tb[data-t="${tw}"]`).focus({preventScroll:true})});
$('hits').addEventListener('click',e=>{const g=e.target.closest('.go'),b=e.target.closest('.pb');if(g){tw=g.dataset.go==='m'?'m':+g.dataset.go;sel=g.dataset.gid;view='floor';redraw();$('tv').querySelector('.pb[aria-pressed=true]')?.scrollIntoView({block:'center'})}else if(b){sel=sel===b.dataset.id?null:b.dataset.id;redraw()}});
$('find').addEventListener('input',redraw);
$('tv').addEventListener('click',e=>{const b=e.target.closest('.pb'),g=e.target.closest('[data-g]'),v=e.target.closest('#viewSeg button');
 if(b){sel=sel===b.dataset.id?null:b.dataset.id;redraw();$('tv').querySelector(`.pb[data-id="${b.dataset.id}"]`)?.focus({preventScroll:true})}
 else if(v){view=v.dataset.v;redraw()}
 else if(g){push();const c=st.tw[tw],k=g.dataset.g;c.g=c.g.includes(k)?c.g.filter(x=>x!==k):[...c.g,k];changed()}});
$('tv').addEventListener('change',e=>{const k=e.target.dataset.lock;
 if(k){push();if(e.target.checked)st.lock[k]=[...render.L.at[k].pats];else delete st.lock[k];changed();$('lk_'+k)?.focus({preventScroll:true})}
 else if(e.target.id==='twN'){push();st.tw[tw].n=e.target.value.trim()||'Tower '+(tw+1);changed()}
 else if(e.target.id==='twB'){push();st.tw[tw].b=+e.target.value;changed()}});
$('pp').addEventListener('click',e=>{const p=pat();if(!p)return;const id=e.target.id,v=e.target.dataset.v,box=e.target.parentElement.id;
 if(id==='ppX'){sel=null;redraw()}
 else if(id==='ppDel'){push();st.p=st.p.filter(x=>x!==p);for(const k in st.lock)st.lock[k]=st.lock[k].filter(x=>x!==p.id);sel=null;changed()}
 else if(id==='ppAuto'){push();delete p.tw;changed()}
 else if(box==='ppU'){push();p.u=v;p.c=null;changed()}
 else if(box==='ppT'){push();const s=new Set(where(render.L,p.id).map(x=>x.t)),t=+v;
  if(s.has(t)){s.delete(t);delete st.pin[p.id+'|'+t];for(const k in st.lock)if(k.startsWith(t+'-'))st.lock[k]=st.lock[k].filter(x=>x!==p.id)}else s.add(t);p.tw=[...s].sort((a,b)=>a-b);changed()}});
$('pp').addEventListener('change',e=>{const p=pat();if(!p)return;const id=e.target.id,v=e.target.value;push();
 if(id==='ppN')p.n=v;else if(id==='ppO')p.note=v;else if(id==='ppG')p.g=v;else if(id==='ppI'){if(v)st.pin[p.id+'|'+tw]=v;else delete st.pin[p.id+'|'+tw];if(!p.tw&&v)p.tw=[...new Set(where(render.L,p.id).map(x=>x.t))]}changed()});
$('newG').innerHTML=Object.entries(GR).map(([k,v])=>`<option value="${k}">${v}</option>`).join('');
$('add').addEventListener('click',()=>{const n=$('newName').value.trim();if(!n)return;push();const id='p'+(st.next++);st.p.push({id,n,u:$('newUse').value,note:$('newNote').value.trim(),c:null,g:$('newG').value,...(tw==='m'?{k:'Other machine'}:{tw:[tw]})});$('newName').value=$('newNote').value='';sel=id;changed()});
$('tiers').addEventListener('click',e=>{const b=e.target.closest('.tier');if(b)setS('tier',b.dataset.k)});
$('useRec').addEventListener('click',()=>{const R=cpuRec(tierData(layout(),cpuInfo()));push();Object.assign(st.s,{bigN:R.bigN,bigCo:R.co,bigSt:64,smN:R.smN,smCo:1,smSt:4});changed()});
$('starT').addEventListener('change',e=>{const k=e.target.dataset.d;if(!k)return;push();st.s.done={...(st.s.done||{})};if(e.target.checked)st.s.done[k]=1;else delete st.s.done[k];changed();$('d_'+k)?.focus()});
$('stageT').addEventListener('change',e=>{const k=e.target.dataset.sp;if(!k)return;push();st.s.sp={...(st.s.sp||{})};if(e.target.checked)st.s.sp[k]=1;else delete st.s.sp[k];changed()});
for(const id of ['needT','handT'])$(id).addEventListener('change',e=>{const k=e.target.dataset.h;if(!k)return;push();st.s.have={...(st.s.have||{}),[k]:Math.max(0,Math.round(+e.target.value||0))};changed()});
$('needM').addEventListener('change',e=>setS('mach',e.target.checked?1:0));$('needK').addEventListener('change',e=>setS('mk9',e.target.checked?1:0));$('needS').addEventListener('change',e=>setS('only',e.target.checked?1:0));
$('undo').disabled=true;
$('undo').addEventListener('click',()=>{const h=hist.pop();if(h){st=JSON.parse(h);changed()}$('undo').disabled=!hist.length});
$('reset').addEventListener('click',()=>{push();st=fresh();sel=null;changed()});
$('copy').addEventListener('click',async()=>{const L=render.L,byId=Object.fromEntries(st.p.map(p=>[p.id,p]));
 const txt=L.T.map((l,t)=>'Tower '+(t+1)+': '+st.tw[t].n+'\n'+l.filter(x=>x.pats.length).map(x=>'  '+fl(x)+': '+x.pats.map(id=>byId[id].n).join(', ')).join('\n')).join('\n');
 try{await navigator.clipboard.writeText(txt);$('copy').textContent='Copied'}catch(e){$('copy').textContent='Copy was blocked here'}});
$('asm').addEventListener('change',e=>{const id=e.target.id,v=+e.target.value;if(!isFinite(v))return;push();if(id.startsWith('a_'))st.s[id.slice(2)]=v;else if(id.startsWith('k_'))st.s.stock[id.slice(2)]=v;changed()});
const OLD={'Quartz Fiber':'M','Glass Cable':'H','Covered Cable':'H','Smart Cable':'H','Quartz Glass':'H','Formation Core':'H','Annihilation Core':'H'},OLDSTOCK={pureCertus:16,silicon:2010,iron:454,ironDust:9764,gold:3451,fluix:1173};
function start(d){
 if(d&&d.s)st=d;
 else{try{const x=JSON.parse(localStorage.getItem('towerPlanner2')||'null');if(x&&x.s)st=x}catch(e){}}
 const old=st.s.ver||1;
 st.s=Object.assign(clone(DEF_S),st.s);
 if(old<VER){ // bring a plan saved by an older page up to date without touching the owner's own changes
  const have=new Map(st.p.map(p=>[p.n.toLowerCase(),p]));
  for(const d of DEF_P){const p=have.get(d.n.toLowerCase());
   if(!p)st.p.push({...clone(d),id:'q'+(st.next++)});
   else{const od=OLD[d.n];if(d.u==='X'&&(!od||p.u===od))p.u='X';if(d.k)p.k=d.k;if(d.m)p.m=d.m;if(d.star)p.star=1;if(!p.note)p.note=d.note}}
  for(const [k,v] of Object.entries(OLDSTOCK))if(st.s.stock&&st.s.stock[k]===v)st.s.stock[k]=DEF_S.stock[k];if(st.s.stock&&st.s.stock.goldDust==null)st.s.stock.goldDust=DEF_S.stock.goldDust;
  st.s.ver=VER}
 st.s.stock=Object.assign(clone(DEF_S.stock),st.s.stock);
 st.tw=DEF_TW.map((c,i)=>st.tw?.[i]||clone(c));st.lock??=lockNow(st.p);st.pin??={};
 render();
}
try{tab=localStorage.getItem('towerPlannerTab')||'towers'}catch(e){}
showTab(location.hash==='#star'?'star':tab,1);showSub(sub);
window.claude?.hot?.snapshot(()=>st);
window.claude?.hot?.ready?window.claude.hot.ready(start):start(window.claude?.hot?.data??{});
(async()=>{try{const u=window.claude&&await window.claude.use('db');if(!u)return;db=u;
 const snap=await Promise.race([db.doc('plan/current').get(),new Promise((_,r)=>setTimeout(()=>r(0),10000))]);
 if(snap&&snap.exists&&!(snap.metadata&&snap.metadata.fromCache)){const x=JSON.parse(snap.data().json);if(x&&x.s&&x.p&&x.p[0]&&String(x.p[0].id).startsWith('q')&&!hist.length){st=x;start(st)}}
 $('saveMsg').textContent='Your changes save online, so Claude can read them.'}catch(e){}})();
