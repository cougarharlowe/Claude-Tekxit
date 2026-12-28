// ---- processes worth automating: id, group, name, machine, recipe, where, why, part it unlocks, needs first
const AG={now:'Start with these',ae:'AE2 parts',alloy:'Metals and alloys',farm:'Things to farm',care:'Keep things running',star:'For the Tekxit Star later'};
const AUTO=AUTODATA;
const AS=['To do','Building','Running'];
const allAuto=()=>[...AUTO,...(st.s.autoAdd||[]).map(a=>({id:a.id,g:'now',n:a.n,r:a.note||'',own:1}))];
const aSt=a=>st.s.auto?.[a.id]??a.s??0;
const gotNow=()=>new Set([...(st.s.got||[]),...AUTO.filter(a=>a.got&&aSt(a)===2).flatMap(a=>a.got)]);
function drawAuto(){const l=allAuto(),by=Object.fromEntries(l.map(a=>[a.id,a])),n=k=>l.filter(a=>aSt(a)===k).length;
 const uses={};for(const p of st.p)if(p.w)for(const w of p.w.split(', '))uses[w]=(uses[w]||0)+1;
 const un=a=>(a.got||[]).reduce((s,w)=>s+(uses[w]||0),0);
 $('auS').innerHTML=[[n(2),'running'],[n(1),'being built'],[n(0),'to do']].map(([b,t])=>`<div><b>${b}</b><span>${t}</span></div>`).join('');
 const seg=a=>`<div class="seg au" role="group" aria-label="Status of ${esc(a.n)}">${AS.map((t,i)=>`<button data-au="${a.id}" data-v="${i}" aria-pressed="${aSt(a)===i}">${t}</button>`).join('')}</div>`;
 const first=a=>(a.need||[]).filter(x=>by[x]&&aSt(by[x])!==2);
 const cur=l.filter(a=>aSt(a)===1);
 $('auNow').innerHTML=cur.length?cur.map(a=>`<article class="wk"><div class="wkh"><h2>${esc(a.n)}</h2>${seg(a)}</div><p>${esc(a.r)}</p>${a.why?`<p class="note">${esc(a.why)}</p>`:''}${(a.steps||[]).length?`<ol class="tips">${a.steps.map((s,i)=>`<li><label class="stp"><input type="checkbox" class="tick" id="as_${a.id}_${i}" data-as="${a.id}|${i}"${st.s.autoStep?.[a.id+'|'+i]?' checked':''}><span>${s}</span></label></li>`).join('')}</ol>`:''}${a.w?`<p class="note">Where: ${esc(a.w)}</p>`:''}</article>`).join(''):'<p class="note">Set a process to Building and its steps show up here.</p>';
 let h='';for(const [g,t] of Object.entries(AG)){const r=l.filter(a=>a.g===g&&aSt(a)!==1);if(!r.length)continue;
  h+=`<section><h2>${t}</h2>${r.map(a=>{const f=first(a),u=un(a);return `<div class="aur${aSt(a)===2?' dn':''}"><div><h3>${esc(a.n)}${u?` <span class="un">unlocks ${u} pattern${u>1?'s':''}</span>`:''}</h3><p>${esc(a.r)}</p>${a.why?`<p class="note">${esc(a.why)}</p>`:''}${a.w?`<p class="note">Where: ${esc(a.w)}</p>`:''}${f.length&&aSt(a)!==2?`<p class="note">First: ${f.map(x=>esc(by[x].n.toLowerCase())).join(', ')}</p>`:''}</div><div>${seg(a)}${a.own?`<button class="go" data-audel="${a.id}">Remove</button>`:''}</div></div>`}).join('')}</section>`}
 $('auL').innerHTML=h}
