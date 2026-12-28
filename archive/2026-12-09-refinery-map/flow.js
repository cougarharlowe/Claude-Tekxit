
/* ---- flow chart, in process order ---- */
const fsvg=$('flow'),ftip=$('ftip');
const NW=150,NH=76,GAP=66,FX=i=>20+(NW+GAP)*i,FR={L:30,C:230,D:420};
const FN=[
 ['ender1','Ender tank 1-1-1','284, 63, 336',0,'L','m:ender1'],
 ['lavaT','Lava tank','267–271, 328–332',1,'L','r:lava'],
 ['bctN','8 residue tanks','269, 63–70, 325',3,'L','m:bct'],
 ['gasN','Gas tanks + engines','273–275, 329–331',6,'L','r:gas'],
 ['oilT','Crude oil tank','276–280, 319–323',0,'C','r:oil'],
 ['HX8n','1 · Heater A','271, 64, 319–321',1,'C','m:HX8','HA'],
 ['HX7n','2 · Heater B','271, 64, 312–314',2,'C','m:HX7','HB'],
 ['Afn','3 · Distiller A','271, 64, 309',3,'C','m:distA','DA'],
 ['HX9n','4 · Cooler 1','271, 65, 301–303',4,'C','m:HX9','C1'],
 ['HX6n','5 · Cooler 2','271, 64, 296–298',5,'C','m:HX6','C2'],
 ['CDn','6 · Distillers C + D','264 and 266, 64, 299',6,'C','m:distC','DCD'],
 ['HX4n','7 · Heater C','265, 64, 301–303',7,'C','m:HX4','HC'],
 ['Bfn','8 · Distiller B','265, 64, 308',8,'C','m:distB','DB'],
 ['HX5n','9 · Light cooler','266, 64, 312–314',9,'C','m:HX5','CL'],
 ['lightN','Light fuel tanks','277–279, 325–327',10,'C','r:light'],
 ['HX3n','9 · Dense cooler','264, 64, 312–314',9,'D','m:HX3','CD'],
 ['denseN','Dense fuel tanks','277–279, 329–331',10,'D','r:dense'],
 ['HX2n','Spare coolers 1 + 2','259, 64–65, 296–303',4,'D','m:HX2','spare']
];
const fpos={};FN.forEach(f=>fpos[f[0]]={x:FX(f[3]),y:FR[f[4]]});
const fm=(id,side)=>{const p=fpos[id];return side==='r'?[p.x+NW,p.y+NH/2]:side==='l'?[p.x,p.y+NH/2]:side==='t'?[p.x+NW/2,p.y]:[p.x+NW/2,p.y+NH]};
const cxN=i=>FX(i)+NW/2,LY=FR.C-44;
const FE=[
 ['E2','lava',`M${fm('ender1','r')} H${FX(1)-3}`,[FX(0)+NW+GAP/2,FR.L+NH/2]],
 ['E5','lava',`M${cxN(1)} ${FR.L+NH} V${FR.C-3}`,[cxN(4),LY]],
 ['E5','lava',`M${cxN(1)} ${LY} H${cxN(7)} V${FR.C-3}`,null],
 ['E5','lava',`M${cxN(2)} ${LY} V${FR.C-3}`,null],
 ['E12','oil',`M${fm('oilT','r')} H${FX(1)-3}`,[FX(0)+NW+GAP/2,FR.C+NH/2]],
 ['E14','oil',`M${fm('HX8n','r')} H${FX(2)-3}`,[FX(1)+NW+GAP/2,FR.C+NH/2]],
 ['E19','oil',`M${fm('HX7n','r')} H${FX(3)-3}`,[FX(2)+NW+GAP/2,FR.C+NH/2]],
 ['E10','res',`M${cxN(3)} ${FR.C} V${FR.L+NH+3}`,[cxN(3)+30,FR.L+NH+44]],
 ['E11','dist',`M${fm('Afn','r')} H${FX(4)-3}`,[FX(3)+NW+GAP/2,FR.C+NH/2]],
 ['E25','dist',`M${fm('HX9n','r')} H${FX(5)-3}`,[FX(4)+NW+GAP/2,FR.C+NH/2]],
 ['E9','dist',`M${fm('HX6n','r')} H${FX(6)-3}`,[FX(5)+NW+GAP/2,FR.C+NH/2]],
 ['E1','gas',`M${cxN(6)} ${FR.C} V${FR.L+NH+3}`,[cxN(6)+30,FR.L+NH+44]],
 ['E20','mixh',`M${fm('CDn','r')} H${FX(7)-3}`,[FX(6)+NW+GAP/2,FR.C+NH/2]],
 ['E17','mixh',`M${fm('HX4n','r')} H${FX(8)-3}`,[FX(7)+NW+GAP/2,FR.C+NH/2]],
 ['E18','light',`M${fm('Bfn','r')} H${FX(9)-3}`,[FX(8)+NW+GAP/2,FR.C+NH/2]],
 ['E4','light',`M${fm('HX5n','r')} H${FX(10)-3}`,[FX(9)+NW+GAP/2,FR.C+NH/2]],
 ['E16','dense',`M${cxN(8)} ${FR.C+NH} V${FR.D+NH/2} H${FX(9)-3}`,[cxN(8),FR.D-30]],
 ['E3','dense',`M${fm('HX3n','r')} H${FX(10)-3}`,[FX(9)+NW+GAP/2,FR.D+NH/2]],
 ['E24','',`M${fm('HX2n','r')} H${FX(6)-26} V${FR.C+NH/2+12} H${FX(6)-3}`,null,'idle']
];
const FB=[['B1','Bfn'],['B2','bctN'],['B3','Afn'],['B4','ender1']];
function drawFlow(){const S=solve(PL),T=totals(PL,S);
 const sub={ender1:`refills up to ${fx(T.refill)} mB/t`,lavaT:`heaters use ${fx(T.lava)} mB/t`,bctN:S.res==='full'?'full: A stops':S.res==='void'?'voided':`+${fx(T.res)} mB/t`,gasN:`+${fx(T.gasNet)} mB/t after engines`,oilT:`${fx(T.x)} mB/t out`,lightN:`+${fx(T.light)} mB/t`,denseN:`+${fx(T.dense)} mB/t`};
 let o=`<defs>${['lava','oil','res','dist','gas','mixh','light','dense','empty','red'].map(f=>`<marker id="fa-${f}" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto"><path d="M0,0L10,5L0,10z" style="fill:var(--${f})"/></marker>`).join('')}</defs>`;
 o+=FE.map(([id,f,d,lp,idle])=>{const c=f||'empty',pe=PE[id],b=S.bind.includes(id),lab=pe?(id==='E2'?`≤${fx(ecap(PL,id))}`:`${fx(S.x*pe.k)} / ${fx(ecap(PL,id))}`):'';
  return `<g class="fe" data-fe="${id}" style="--c:var(--${b?'red':c})"><path class="fl${idle?' idle':''}" d="${d}" marker-end="url(#fa-${b?'red':c})"/><path class="fhit" d="${d}"/>${lp&&lab?`<rect class="fp" x="${lp[0]-29}" y="${lp[1]-11}" width="58" height="22" rx="11"/><text class="fpt" x="${lp[0]}" y="${lp[1]+4.5}">${lab}</text>`:''}</g>`}).join('');
 o+=FN.map(([id,a,b,ci,ri,ref,st])=>{const p=fpos[id];let l3=sub[id]||'',bad=false,idle=false;
  if(st==='spare'){const u=U('HX2');idle=!u.on;l3=u.on?'connected in your plan':'idle: ready for a 2nd A'}
  else if(st){const s=SI[st],c=capStep(PL,s);l3=`${fx(S.x*s.k)} of ${fx(c)} mB/t`;bad=S.bind.includes(st);const nn=PL.units.filter(u=>u.step===st&&!u.ref&&live(PL,u)).length;if(nn)l3+=` (+${nn})`}
  if(id==='bctN'&&S.res==='full')bad=true;
  return `<g class="fg" data-fn="${id}" data-ref="${ref}"><rect class="fn ${bad?'bad':''} ${idle?'idle':''}" x="${p.x}" y="${p.y}" width="${NW}" height="${NH}" rx="3"/><text class="f1" x="${p.x+10}" y="${p.y+23}">${a}</text><text class="f2" x="${p.x+10}" y="${p.y+43}">${b}</text><text class="f3 ${bad?'bad':''}" x="${p.x+10}" y="${p.y+63}">${l3}</text></g>`}).join('');
 o+=FB.map(([b,nid])=>{const p=fpos[nid];return `<g class="fg" data-fb="${b}"><circle cx="${p.x+NW}" cy="${p.y}" r="14" fill="var(--red)"/><text class="bnt" style="font-size:13px" x="${p.x+NW}" y="${p.y+4.5}">${b}</text></g>`}).join('');
 o+=`<text class="f2" x="${FX(0)}" y="${FR.D+NH/2-6}">Numbers are mB/t in your plan (flow / cap).</text><text class="f2" x="${FX(0)}" y="${FR.D+NH/2+14}">Water ducts E7, E8 and E23 feed every cooler.</text>`;
 fsvg.innerHTML=o;
 fsvg.querySelectorAll('[data-fe]').forEach(g=>{const id=g.dataset.fe;const h=()=>edgeCard(id,true)+(PE[id]?planEdgeLine(id):'');g.addEventListener('pointermove',e=>fshow(e,h(),[...fsvg.querySelectorAll(`[data-fe="${id}"]`)]));g.addEventListener('pointerleave',fhide)});
 fsvg.querySelectorAll('[data-fn]').forEach(g=>{const ref=g.dataset.ref;const [t,id]=ref.split(':');const h=()=>t==='m'?(id==='distC'?machCard('distC',false)+'<hr>'+machCard('distD',true):id==='HX2'?machCard('HX2',false)+'<hr>'+machCard('HX1',true):machCard(id,false)):rcCard(id);
  g.addEventListener('pointermove',e=>fshow(e,h(),[g]));g.addEventListener('pointerleave',fhide)});
 fsvg.querySelectorAll('[data-fb]').forEach(g=>{const id=g.dataset.fb;g.addEventListener('pointermove',e=>fshow(e,bnCard(id),[g]));g.addEventListener('pointerleave',fhide)})}
function planEdgeLine(id){const S=solve(PL);return `<hr><p>In your plan: <b>${id==='E2'?`refills up to ${fx(ecap(PL,id))}`:`${fx(S.x*PE[id].k)} of ${fx(ecap(PL,id))}`} mB/t</b>. Change its pipe on the top-down map.</p>`}
function fshow(e,h,on){ftip.innerHTML=h;ftip.style.display='block';const w=ftip.offsetWidth,hh=ftip.offsetHeight;let x=e.clientX+16,y=e.clientY+16;if(x+w>innerWidth-8)x=e.clientX-w-16;if(y+hh>innerHeight-8)y=Math.max(8,innerHeight-hh-8);ftip.style.left=x+'px';ftip.style.top=y+'px';
 fsvg.classList.add('focus');fsvg.querySelectorAll('.on').forEach(x=>x.classList.remove('on'));on.forEach(x=>x&&x.classList.add('on'))}
function fhide(){ftip.style.display='none';fsvg.classList.remove('focus')}
