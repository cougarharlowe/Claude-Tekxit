
/* ---- plan on the map ---- */
const RUNPOS={};
for(const e of Object.keys(PE)){const ps=P.filter(p=>p.e===e);const fl=ps.filter(p=>p.y>=63&&p.y<=65&&/[NS].*[NS]|[EW].*[EW]/.test(p.faces));const pool=fl.length?fl:ps;if(pool.length)RUNPOS[e]=pool[Math.floor(pool.length/2)]}
const PLAB={HA:'Heat A',HB:'Heat B',HC:'Heat C',C1:'Cool 1',C2:'Cool 2',CL:'Cool L',CD:'Cool D',DA:'A',DCD:'C/D',DB:'B'};
function planItems(items,S,lbl){
 for(const c of PL.conns){const f=connFluid(c),fl=connFlow(c,S),m=c.cells[Math.floor((c.cells.length-1)/2)];
  items.push([299,`<g class="el" data-m="pc-${c.id}" style="--c:var(--${f})"><path class="pcn" d="${cpath(c.cells)}"/><path class="pcn2${c.type==='void'?' void':''}" d="${cpath(c.cells)}"/>${c.cells.map(q=>`<circle class="dot" cx="${q[0]+.5}" cy="${q[1]+.5}" r=".13"/>`).join('')}${lbl&&fl!=null?`<text class="flw" x="${m[0]+.5}" y="${m[1]+.2}">${fx(fl)}</text>`:''}</g>`]);
  for(const q of c.cells)add(q[0],q[1],{t:'c',id:c.id,y:299})}
 for(const u of PL.units){if(u.ref||u.x==null)continue;const cs=cellsOf(u),xs=cs.map(q=>q[0]),zs=cs.map(q=>q[1]);const x0=Math.min(...xs),x1=Math.max(...xs)+1,z0=Math.min(...zs),z1=Math.max(...zs)+1;
  const lab=u.t==='tank'?'T':u.step?PLAB[u.step]:'?',f=live(PL,u)?unitFlow(PL,S,u):null,cxm=(x0+x1)/2,czm=(z0+z1)/2;let t='';
  if(u.t==='hx')t=u.rot?`<text class="planl" x="${cxm}" y="${czm+.15}">+ ${lab}${lbl&&f!=null?' · '+fx(f):''}</text>`:`<text class="planl" x="${cxm}" y="${czm+.15}" transform="rotate(-90 ${cxm} ${czm})">+ ${lab}${lbl&&f!=null?' · '+fx(f):''}</text>`;
  else t=`<text class="planl big" x="${cxm}" y="${z0+.7}">${lab}</text>`+(lbl&&f!=null?`<text class="flw" x="${cxm}" y="${z0-.12}">${fx(f)}</text>`:'');
  items.push([300,`<g class="el" data-m="pu-${u.id}"><rect class="plan${u.step||u.t==='tank'?'':' loose'}" x="${x0+.06}" y="${z0+.06}" width="${x1-x0-.12}" height="${z1-z0-.12}" rx="${u.t==='dist'?.1:.12}"/>${t}</g>`]);
  for(const q of cs)add(q[0],q[1],{t:'u',id:u.id,y:300})}}
function runLabels(S){let o='';for(const [e,p] of Object.entries(RUNPOS)){if(!inLv(p.y))continue;const d=PE[e],c=ecap(PL,e),b=S.bind.includes(e);
 o+=`<g class="el" data-${e}="1"><text class="flw run${b?' bad':''}" x="${p.x+.5}" y="${p.z+.2}">${e==='E2'?'≤'+fx(c):`${fx(S.x*d.k)}/${fx(c)}`}</text></g>`}return o}
$('legend').insertAdjacentHTML('beforeend',`<span><span class="sw" style="background:transparent;border:1.5px dashed var(--grow)"></span>Your plan</span><span><span class="sw" style="background:transparent;border-top:2px dashed var(--grow);border-radius:0;height:0;margin-top:0"></span>Pipe you plan to rebuild</span><span><b style="font:700 13px 'Barlow Condensed'">3/10</b>&nbsp;mB/t now / pipe cap</span>`);
