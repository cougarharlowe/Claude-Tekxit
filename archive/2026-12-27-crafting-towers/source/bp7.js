// ---- blueprint: towers 4 apart share the assembler between them
const AK={c:['Corners','touch 2 interfaces of the same tower'],d:['Between towers','shared by the 2 towers they touch'],b:['Between floors','touch the interface above and the one below'],u:['On top of the tower','touch the top interface'],n:['Under the tower','touch the bottom interface']};
const POS=[[232,327],[228,327],[236,327],[232,323],[228,323],[236,323],[232,319],[228,319],[236,319],[232,315],[228,315],[236,315]];
// read from the Dec 26 save: lowest placed trunk cable per spot, y58 tunnel cable, anchors under it
const TRUNK={'232,327':42,'228,327':45,'236,327':47,'232,323':49,'228,323':56,'236,323':42,'232,319':47,'228,319':57,'236,319':42,'232,315':50,'228,315':57,'236,315':49};
const TUN=new Set(),ANCH=new Set(['232,326','232,324','233,323','235,323']),TAKEN={'232,49,328':'your glass cable is here now'};
for(const x of [228,236])for(const [a,b] of [[315,319],[323,327]])for(let z=a;z<=b;z++)TUN.add(x+','+z);for(let z=315;z<=327;z++)TUN.add('232,'+z);for(const z of [319,323])for(const x of [229,230,231,233,234,235])TUN.add(x+','+z);
const SPOT={'232,311':'your crafting CPU is here','232,331':'a glass cable column is here'};
const HAVE_I=new Set(['227,56,327','228,56,326','228,56,328','229,56,327','235,56,327']);for(let y=42;y<57;y+=2)for(const q of ['231,Y,327','232,Y,326','232,Y,328','233,Y,327'])HAVE_I.add(q.replace('Y',y));
const HAVE_A=new Set(['231,52,326','231,52,328','233,52,326','233,52,328','231,53,327','232,53,326','232,53,328','233,53,327','230,54,327','231,54,326','231,54,328','233,54,326','233,54,328','231,55,327','232,55,326','232,55,328','233,55,327','231,56,326','233,56,326','233,56,328','234,56,327','231,57,327','232,57,326','232,57,328','233,57,327']);
const par=t=>{const a=st.tw[t]?.at;return a?Math.abs((a[0]-232)/4+(a[2]-327)/4)%2:0};
function geo(){const s=st.s,A=s.bp,M=new Map(),F=s.floors,put=(x,y,z,k,t,d)=>{const q=x+','+y+','+z,c=M.get(q);if(!c)M.set(q,{x,y,z,k,t,d,n:1});else if(c.k===k)c.n++};
 const T=[];for(let t=0;t<s.towers;t++)if(st.tw[t].at)T.push([t,st.tw[t].at[0],st.tw[t].at[2]]);
 for(const [t,X,Z] of T)for(let f=0;f<F;f++){put(X,42+2*f,Z,'t',t);put(X,43+2*f,Z,'t',t);for(const d of 'NESW')put(X+DX[d][0],42+2*f,Z+DX[d][1],'i',t,d)}
 for(const [t,X,Z] of T)for(let f=0;f<F;f++){const y=42+2*f;
  if(A.c)for(const a of [-1,1])for(const b of [-1,1])put(X+a,y,Z+b,'c',t);
  for(const d of 'NESW'){const [a,b]=DX[d];if(A.d)put(X+2*a,y,Z+2*b,'d',t);if(f<F-1?A.b:A.u)put(X+a,y+1,Z+b,f<F-1?'b':'u',t);if(!f&&A.n)put(X+a,y-1,Z+b,'n',t)}}
 return M}
const have=c=>c.k==='i'?HAVE_I.has(c.x+','+c.y+','+c.z):c.k==='w'||c.k==='p'?1:c.k==='t'?c.y>=(TRUNK[c.x+','+c.z]??99):HAVE_A.has(c.x+','+c.y+','+c.z);
const KN={t:'Dense smart cable',i:'ME Interface',w:'Tunnel cable',p:'ME P2P output'},cn=k=>KN[k]||'Molecular Assembler',col=k=>k==='t'?'--w-t':k==='w'||k==='p'?'--w-w':k==='i'?'--w-i':'--w-a';
let ly=46,rot=0,mv=null,cell=null;
function drawBp(L){const s=st.s,M=geo(),cs=[...M.values()],asm=cs.filter(c=>c.k!=='t'&&c.k!=='i'),ints=cs.filter(c=>c.k==='i'),top=42+2*s.floors,trk=cs.filter(c=>c.k==='t');for(const q of TUN){const [x,z]=q.split(',').map(Number),c={x,y:58,z,k:TRUNK[q]?'p':'w',n:1};if(top===58){cs.push(c);M.set(x+',58,'+z,c)}}
 const anc=asm.filter(c=>c.y===57&&TUN.has(c.x+','+c.z)),anL=anc.filter(c=>!ANCH.has(c.x+','+c.z));
 const A=asm.length,ah=asm.filter(have).length,ih=ints.filter(have).length,sh=asm.reduce((a,c)=>a+(c.k==='d'?c.n-1:0),0),cabL=trk.filter(c=>!have(c)).length;
 const need1=s.towers*4*Math.ceil(s.floors/2),cr=cpuInfo().total;
 $('bpS').innerHTML=[[ints.length,`ME Interfaces, ${ih} placed`],[A.toLocaleString(),`Molecular Assemblers, ${ah} placed`],[sh,'assemblers saved by sharing between towers'],[need1,'assemblers are enough for every interface to craft']].map(([b,l])=>`<div><b>${b}</b><span>${l}</span></div>`).join('');
 $('bpA').innerHTML=Object.entries(AK).map(([k,[n,w]])=>`<label class="chk"><input type="checkbox" class="tick" id="bp_${k}" data-bp="${k}"${s.bp[k]?' checked':''}><span>${n}: ${asm.filter(c=>c.k===k).length}<br><span class="note" style="font-weight:400">${w}</span></span></label>`).join('');
 ly=Math.max(41,Math.min(top,ly));$('ly').max=top;$('ly').value=ly;$('lyO').textContent='y'+ly;
 const cur=cs.filter(c=>c.y===ly),n=k=>cur.filter(c=>k==='a'?!'tiwp'.includes(c.k):c.k===k),todo=l=>l.filter(c=>!have(c)).length;
 const ln=[['i','ME Interface'],['a','Molecular Assembler'],['t','dense smart cable'],['p','P2P output'],['w','tunnel cable']].map(([k,w])=>[n(k),w]).filter(x=>x[0].length);
 $('lyT').innerHTML=`<b>${ly===58?'Tunnel layer':ly%2?ly===41?'Under the towers':ly===57?'On top':'Between floors '+(ly-41)/2+' and '+((ly-41)/2+1):'Floor '+(ly-40)/2}, y${ly}</b><br>`+(ln.map(([l,w])=>`${l.length} ${w}${l.length>1?'s':''}${todo(l)===0?' (all placed)':todo(l)<l.length?` (${todo(l)} left to place)`:''}`).join(', ')||'Nothing on this layer.')+(ly===58?`. ${anL.length} of these still need a Cable Anchor on the bottom, marked with a ring.`:'');
 // flat plan of this layer
 const xs=cs.map(c=>c.x),zs=cs.map(c=>c.z),x0=Math.min(...xs)-1,x1=Math.max(...xs)+1,z0=Math.min(...zs)-1,z1=Math.max(...zs)+1,c=10,W=(x1-x0+1)*c,H=(z1-z0+1)*c;let g='';
 for(let x=x0;x<=x1;x++)if((x-232)%4===0)g+=`<text x="${(x-x0)*c+5}" y="-2.5" text-anchor="middle">${x}</text>`;
 for(let z=z0;z<=z1;z++)if((z-327)%4===0)g+=`<text x="-2.5" y="${(z-z0)*c+7}" text-anchor="end">${z}</text>`;
 for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const q=M.get(x+','+ly+','+z),on=cell===x+','+z;
  g+=`<rect data-c="${x},${z}" x="${(x-x0)*c+.5}" y="${(z-z0)*c+.5}" width="9" height="9" rx="1.2" fill="${q?`var(${col(q.k)})`:'transparent'}" stroke="${on?'var(--ink)':q?'none':'var(--line)'}" stroke-width="${on?1.2:.5}"/>`;
  if(q&&ly===58&&anL.some(a=>a.x===x&&a.z===z))g+=`<circle cx="${(x-x0)*c+5}" cy="${(z-z0)*c+5}" r="2.8" fill="none" stroke="var(--warn)" stroke-width="1.5" pointer-events="none"/>`;
  else if(q&&q.k==='t')g+=`<text x="${(x-x0)*c+5}" y="${(z-z0)*c+7}" text-anchor="middle" style="fill:var(--bg)" pointer-events="none">${q.t+1}</text>`+(have(q)?`<circle cx="${(x-x0)*c+8}" cy="${(z-z0)*c+2}" r="1" fill="var(--pan)" pointer-events="none"/>`:'');
  else if(q&&q.k!=='w'&&q.k!=='p'&&have(q))g+=`<circle cx="${(x-x0)*c+5}" cy="${(z-z0)*c+5}" r="1.7" fill="var(--pan)" pointer-events="none"/>`;}
 $('plan').innerHTML=`<svg viewBox="-16 -9 ${W+18} ${H+11}" role="img" aria-label="Plan of layer y${ly}, seen from above, north at the top">${g}</svg>`;
 if(cell){const [x,z]=cell.split(',').map(Number),q=M.get(x+','+ly+','+z);$('cellT').textContent=`${x}, ${ly}, ${z}: `+(q?cn(q.k)+(q.k==='i'?`, tower ${q.t+1} ${DN[q.d].toLowerCase()} side`:q.k==='t'?`, tower ${q.t+1} trunk`:', '+AK[q.k][0].toLowerCase()+(q.n>1&&q.k==='d'?', shared by 2 towers':''))+(have(q)?', already placed':'')+(TAKEN[x+','+ly+','+z]?', '+TAKEN[x+','+ly+','+z]:'')+(ly===58&&ANCH.has(x+','+z)?', anchor placed':ly===58&&anL.some(a=>a.x===x&&a.z===z)?', needs a Cable Anchor on the bottom':''):'leave empty')}
 else $('cellT').textContent='Tap a square for its coordinates. North is up.';
 // tower spots
 const at=Object.fromEntries(st.tw.slice(0,s.towers).map((w,i)=>[w.at?w.at[0]+','+w.at[2]:'-'+i,i]));let b='<i></i>';
 for(let x=220;x<=244;x+=4)b+=`<i>${x}</i>`;
 for(let z=311;z<=335;z+=4){b+=`<i>${z}</i>`;for(let x=220;x<=244;x+=4){const k=x+','+z,i=at[k],w=SPOT[k];b+=`<button data-p="${k}" class="${i!=null?'on':w?'no':TRUNK[k]?'dig':''}" aria-pressed="${i!=null&&mv===i}" title="${esc(i!=null?'Tower '+(i+1):w||(TRUNK[k]?'tunnel output here':''))}" aria-label="${i!=null?'Tower '+(i+1):'Spot'} at ${k}${w?', '+esc(w):''}">${i!=null?i+1:''}</button>`}}
 $('spots').innerHTML=b;
 $('spotT').textContent=mv!=null?`Tap a free spot to move tower ${mv+1}.`:'These are the 12 spots where your tunnel outputs already sit. To move a tower, tap it, then a free spot.';
 // cost of what is left
 const ni=ints.length-ih,na=A-ah,cost={};for(const [k,q] of [['iface',ni],['asm',na]])for(const [r,a] of Object.entries(COST[k]))cost[r]=(cost[r]||0)+a*q;
 const hv=r=>r==='iron'?s.stock.iron+s.stock.ironDust:r==='gold'?s.stock.gold+(s.stock.goldDust||0):s.stock[r]??0;
 $('bpC').tBodies[0].innerHTML=[['Logic Processor',ni+na,0],...Object.keys(NAMES).filter(r=>cost[r]).map(r=>[NAMES[r]+(r==='iron'||r==='gold'?' (incl. dust to smelt)':''),Math.ceil(cost[r]),hv(r)])].map(([l,a,h])=>`<tr><td>${esc(l)}</td><td class="n">${big(a)}</td><td class="n">${big(h)}</td><td class="n ${a>h?'bad':'ok'}">${big(Math.max(0,a-h))}</td></tr>`).join('');
 const g1=Math.max(0,need1-asm.filter(q=>q.k==='b'&&(q.y-43)%4===0&&have(q)).length);
 $('bpO').innerHTML=[`<b>First ${need1} assemblers:</b> y43, 47, 51 and 55, on top of the interfaces. Each one serves the floor above and the floor below, so every interface can craft. ${g1} left to place, and you have ${s.stock.grains} Grains of Infinity (1 each).`,
  `<b>Then the busy lanes:</b> fill every side of the interfaces that hold hyper and high-use patterns. The Towers tab marks them with a purple border, and neighbouring towers use opposite sides, so two busy patterns never share an assembler.`,
  `<b>The rest</b> only helps once your CPUs can keep up. The CPUs in this plan hand out ${fmt(cr)} crafts a second, which ${big(cr/2)} assemblers with no cards already cover.`,
  anc.length&&`<b>Before the top assemblers (y57):</b> put a Cable Anchor on the bottom of every y58 tunnel cable above one. That is ${anc.length} spots, ${anc.length-anL.length} done, ${anL.length} left. Without it the tunnel network joins your main network and both controllers shut down. Layer y58 marks them.`,
  cabL&&`<b>Trunks:</b> ${cabL} dense smart cables left to reach y42 in every tower.`,
  M.has('232,49,328')&&`<b>One spot is taken:</b> a glass cable runs through 232, 49, 328, where a tower 1 assembler goes. Leave that spot out or move the cable.`].filter(Boolean).map(x=>`<li>${x}</li>`).join('');
 drawIso(cs,x0,x1,z0,z1)}
function drawIso(cs,x0,x1,z0,z1){const v=$('iso'),w=v.clientWidth;if(!w)return;const dpr=Math.min(2,devicePixelRatio||1),n=(x1-x0)+(z1-z0)-1,X=Math.min(24,w/n),hh=X*.5,vh=X*1.08,H=n*hh+18*vh+14;
 v.width=w*dpr;v.height=H*dpr;v.style.height=H+'px';const k=v.getContext('2d');k.scale(dpr,dpr);k.clearRect(0,0,w,H);
 const css=getComputedStyle(v),dark=matchMedia('(prefers-color-scheme:dark)').matches&&document.documentElement.dataset.theme!=='light'||document.documentElement.dataset.theme==='dark';
 const C={t:dark?[125,131,149]:[107,112,128],i:dark?[90,169,234]:[47,127,196],a:dark?[150,118,240]:[122,84,224],w:dark?[222,160,60]:[214,146,36]};C.p=C.w,sh=(c,f)=>`rgb(${c.map(q=>Math.round(Math.min(255,q*f))).join()})`;
 const cx=(x0+x1)/2,cz=(z0+z1)/2,R=(x,z)=>{x-=cx;z-=cz;return rot===0?[x,z]:rot===1?[z,-x]:rot===2?[-x,-z]:[-z,x]};
 const P=cs.filter(c=>c.y<=ly).map(c=>{const [a,b]=R(c.x,c.z);return {c,a,b}}).sort((p,q)=>p.c.y-q.c.y||(p.a+p.b)-(q.a+q.b));
 const set=new Set(P.map(p=>p.a+','+p.c.y+','+p.b)),q=(pts,f)=>{k.fillStyle=f;k.beginPath();pts.forEach((p,i)=>i?k.lineTo(p[0],p[1]):k.moveTo(p[0],p[1]));k.closePath();k.fill();k.strokeStyle=dark?'rgba(0,0,0,.45)':'rgba(255,255,255,.55)';k.lineWidth=.6;k.stroke()};
 for(const {c,a,b} of P){const sx=w/2+(a-b)*X,sy=n*hh*.5+17*vh+4+(a+b)*hh-(c.y-41)*vh,K=C[c.k]||C.a;
  const up=!set.has(a+','+(c.y+1)+','+b),l=!set.has(a+','+c.y+','+(b+1)),r=!set.has((a+1)+','+c.y+','+b);
  if(l)q([[sx-X,sy],[sx,sy+hh],[sx,sy+hh+vh],[sx-X,sy+vh]],sh(K,.72));if(r)q([[sx+X,sy],[sx,sy+hh],[sx,sy+hh+vh],[sx+X,sy+vh]],sh(K,.88));
  if(up)q([[sx,sy-hh],[sx+X,sy],[sx,sy+hh],[sx-X,sy]],sh(K,1.12))}}
