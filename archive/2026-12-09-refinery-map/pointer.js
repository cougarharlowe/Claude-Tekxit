const ptr=new Map();let moved=0,last=null,pdist=0,pinned=false,mv=null,stroke=null;
const cellOf=e=>{const w=toW(e.clientX,e.clientY);return [Math.floor(w.x),Math.floor(w.y),w]};
svg.addEventListener('pointerdown',e=>{svg.setPointerCapture(e.pointerId);ptr.set(e.pointerId,{x:e.clientX,y:e.clientY});moved=0;last={x:e.clientX,y:e.clientY};
 if(ptr.size===2){const [a,b]=[...ptr.values()];pdist=Math.hypot(a.x-b.x,a.y-b.y);stroke=null;mv=null;ghostG().innerHTML='';return}
 const [cx,cz]=cellOf(e);
 if(tool==='pipe'){stroke={cells:[[cx,cz]]};drawStroke(stroke);return}
 if(tool==='move'){const it=whatAt(PL,cx,cz);if(it&&it.k==='u'){const u=U(it.id);mv={u,ox:cx-u.x,oz:cz-u.z,start:clone(PL)}}}});
svg.addEventListener('pointermove',e=>{
 if(ptr.has(e.pointerId)){ptr.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(ptr.size===2){const [a,b]=[...ptr.values()];const d=Math.hypot(a.x-b.x,a.y-b.y);if(pdist){zoomAt(toW((a.x+b.x)/2,(a.y+b.y)/2),pdist/d)}pdist=d;moved=99;return}
  const dx=e.clientX-last.x,dy=e.clientY-last.y;moved+=Math.abs(dx)+Math.abs(dy);last={x:e.clientX,y:e.clientY};
  const [cx,cz]=cellOf(e);
  if(stroke){extend(stroke,cx,cz);drawStroke(stroke);return}
  if(mv){if(moved>5){const nx=cx-mv.ox,nz=cz-mv.oz;if(nx!==mv.u.x||nz!==mv.u.z){mv.u.x=nx;mv.u.z=nz;mv.moved=1;tip.style.display='none';schedDraw()}}return}
  if(moved>5){svg.classList.add('drag');const m=svg.getScreenCTM();V.x-=dx/m.a;V.y-=dy/m.d;setV();tip.style.display='none'}return}
 if(e.pointerType!=='mouse')return;
 const [cx,cz,w]=cellOf(e);
 if(tool==='hx'||tool==='dist'||tool==='tank'){showGhost(tool,cx,cz);return}
 if(pinned||tool!=='move'&&tool!=='erase')return;
 const d=describe(w,true);
 if(!d){tip.style.display='none';focus();return}
 tip.innerHTML=d.h;tip.style.display='block';const r=$('stage').getBoundingClientRect();
 let lx=e.clientX-r.left+16,ly=e.clientY-r.top+16;if(lx+tip.offsetWidth>r.width)lx=e.clientX-r.left-tip.offsetWidth-16;if(ly+tip.offsetHeight>r.height)ly=Math.max(4,r.height-tip.offsetHeight-4);
 tip.style.left=lx+'px';tip.style.top=ly+'px';focus(...d.f)});
function clickAt(w){const d=describe(w,false);
 if(d){pin.innerHTML=d.h;pinned=true;pinState=d.pk||null;tip.style.display='none';focus(...d.f);const s=$('selr');if(d.x!==undefined){s.setAttribute('x',d.x);s.setAttribute('y',d.z);s.setAttribute('width',1);s.setAttribute('height',1)}if(matchMedia('(max-width:980px)').matches)pin.scrollIntoView({block:'nearest',behavior:'smooth'})}
 else{pinned=false;pinState=null;focus();const s=$('selr');s.setAttribute('width',0)}}
svg.addEventListener('pointerup',e=>{ptr.delete(e.pointerId);if(ptr.size<2)pdist=0;svg.classList.remove('drag');
 const [cx,cz,w]=cellOf(e);
 if(stroke){const s=stroke;stroke=null;ghostG().innerHTML='';if(s.cells.length>1||moved>5)addConn(s.cells);return}
 if(mv){const m=mv;mv=null;if(m.moved){hist.push(m.start);commit({pin:{t:'u',id:m.u.id}})}else if(moved<=5)clickAt(w);return}
 if(moved>5)return;
 if(tool==='hx'||tool==='dist'||tool==='tank'){placeUnit(tool,cx,cz);return}
 if(tool==='erase'){eraseAt(cx,cz);return}
 clickAt(w)});
svg.addEventListener('pointercancel',e=>{ptr.delete(e.pointerId);stroke=null;mv=null;ghostG().innerHTML=''});
svg.addEventListener('pointerleave',()=>{tip.style.display='none';if(!stroke)ghostG().innerHTML='';if(!pinned)focus()});
