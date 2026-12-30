const HAND=[['Chaotic Core',3,'Chaos Guardian shards, then Draconic fusion'],['Awakened Core',1,'Draconic fusion, for the Mk8 miner'],['Dragon Heart',2,'Ender Dragon. The Mk9 launch gives 1 back'],['Pristine dragon matter',2,'Deep Mob Learning, or the Ender Dragon'],['Pristine wither matter',2,'Deep Mob Learning, or the Wither'],['Gaia Spirit',2,'Botania, Guardian of Gaia'],["King's Crown",2,'Chocolate Quest boss'],['Twilight Forest trophy set',2,'All 7 bosses, twice'],['Dimension item sets',118,'One of each of the 10 kinds. An extra Mk5 launch gives 16 sets'],['Ultimate Singularity',2,'34 kinds of item, 4,096 of each'],['Star Fragments',18,'Two sets of 9, on the Assembly Line'],['Mk9 miner launch',1,'Gives the 16 Ultimate Ingots'],['Star Core',1,'One run of 1 billion RF in the Star Forge'],['Tekxit Star',1,'Star Bench']];
const big=n=>Math.ceil(n).toLocaleString();
const onHand=(k,d)=>st.s.have?.[k]??d;
const hvi=(k,v)=>`<input type="number" min="0" class="hv" id="h_${k.replace(/\W+/g,'_')}" data-h="${esc(k)}" value="${v}" aria-label="${esc(k)} on hand">`;
const bar=f=>`<div class="pr${f>=1?' full':''}"><i style="width:${Math.min(100,f*100)}%"></i></div>`;
function drawStar(){const d=st.s.done||{},ok=m=>m[6].every(x=>d[x]),nm=Object.fromEntries(STARM.map(m=>[m[0],m[1]]));
 const next=STARM.filter(m=>!d[m[0]]&&ok(m)),n=STARM.filter(m=>d[m[0]]).length;
 $('starNext').innerHTML=`<b class="big">${next.length?'Ready to build now':'Everything is built'}</b><p class="note" style="margin:6px 0 0">${next.length?next.map(m=>esc(m[1].split(',')[0])).join(', ')+'.':'Make the fragments, the Star Core and the Star.'}</p>`;
 $('starT').tBodies[0].innerHTML=STARM.map((m,i)=>{const on=!!d[m[0]],rd=!on&&ok(m),miss=m[6].filter(x=>!d[x]).map(x=>nm[x].split(',')[0]);
  return `<tr class="${on?'dn':rd?'rd':''}"><td><input type="checkbox" class="tick" id="d_${m[0]}" data-d="${m[0]}" ${on?'checked':''} aria-label="${esc(m[1])} is built"></td><td><b>${i+1}. ${esc(m[1])}</b><br><span class="note">${m[5]?'Placed at '+esc(m[5]):on?'Built':rd?'<span class="ok">Ready to build</span>':'After: '+esc(miss.join(', '))}</span></td><td>${esc(m[2])}</td><td>${esc(m[3])}</td><td class="n">${m[4]?m[4].toLocaleString():''}</td></tr>`}).join('');
 drawStar.n=n}
function drawNeed(){const s=st.s,c=55,mm=s.mach?1:0,k9=s.mk9?1:0,q=r=>r[1]+r[2]*c+r[3]*mm+(BV[r[0]]||0)*k9;
 $('needM').checked=!!s.mach;$('needS').checked=!!s.only;$('needK').checked=!!s.mk9;
 let rows='',head='',blocks=0,got=0,pn=0,pd0=0;
 for(const r of NEED){if(r.length===1){head=`<tr class="g"><td colspan="6" data-l="">${esc(r[0])}</td></tr>`;continue}
  const n=Math.ceil(q(r)-1e-6),h=onHand(r[0],r[4]),sh=Math.max(0,n-h),pd=sh/s.days;if(r[6]){blocks+=n;got+=Math.min(n,h)}else if(n){pn++;pd0+=Math.min(1,h/n)}
  if(!n||(s.only&&!sh))continue;
  rows+=head+`<tr><td><b>${esc(r[0])}</b>${bar(h/n)}</td><td class="n">${big(n)}</td><td class="n">${hvi(r[0],h)}</td><td class="n ${sh?'bad':'ok'}">${big(sh)}</td><td class="n">${!sh?'':pd<.1?'one-off':pd<10?(Math.round(pd*10)/10).toLocaleString():big(pd)}</td><td>${esc(r[5])}</td></tr>`;head=''}
 $('needT').tBodies[0].innerHTML=rows;
 const piles=q(NK['Pile of Neutrons']),nc=Math.max(1,Math.ceil(piles*7111/20/86400/s.days)),stars=q(NK['Nether Star']),pb=(blocks-got)/s.days;
 $('needRec').innerHTML=`<b class="big">To finish in ${s.days} days: ${big(Math.round(pb/10)*10)} metal and gem blocks a day</b><p class="note" style="margin:6px 0 0">About ${big(pb*9/1440)} ingots or gems a minute, day and night, with ${nc} Neutron Collector${nc===1?'':'s'} running and ${(Math.round(stars/s.days*10)/10).toLocaleString()} nether stars a day.</p>`;
 let g=0,t='',sn=0,sd=0;for(const x of SP){const [a,b,m,o,k=0]=x[5],n=a+b*c+m*mm+k*k9,hand=x[4].startsWith('hand:'),on=s.sp?.[x[1]];if(!n)continue;if(!hand){sn++;if(on)sd++}
  if(x[0]!==g){g=x[0];t+=`<tr class="g"><td colspan="5" data-l="">Stage ${g}: ${esc(STAGE[g-1])}</td></tr>`}
  t+=`<tr class="${on?'dn':''}"><td>${hand?'':`<input type="checkbox" class="tick" id="sp_${esc(x[1].replace(/\W+/g,'_'))}" data-sp="${esc(x[1])}" ${on?'checked':''} aria-label="${esc(x[1])} pattern is in ME">`}</td><td><b>${esc(x[1])}</b></td><td>${esc(x[3])}</td><td>${hand?esc(x[4].slice(5))+' <span class="mut">by hand</span>':esc(x[4]||'Assembler')}</td><td class="n">${big(n/o)}</td></tr>`}
 $('stageT').tBodies[0].innerHTML=t;
 $('handT').tBodies[0].innerHTML=HAND.map(([n,k,w])=>{const h=onHand(n,0);return `<tr><td><b>${esc(n)}</b>${bar(h/k)}</td><td class="n">${k}</td><td class="n">${hvi(n,h)}</td><td>${esc(w)}</td></tr>`}).join('');
 const hd=HAND.filter(([n,k])=>onHand(n,0)>=k).length,M=[[`${drawStar.n} of ${STARM.length}`,'machines built',drawStar.n/STARM.length],[Math.floor(got/blocks*100)+'%','of the metal and gem blocks',got/blocks],[Math.floor(pd0/pn*100)+'%','of the parts and materials',pd0/pn],[`${sd} of ${sn}`,'Star patterns in ME',sd/sn]];
 $('mt4').innerHTML=M.map(([b,l,f])=>`<div><b>${b}</b>${bar(f)}<span>${l}</span></div>`).join('')}
