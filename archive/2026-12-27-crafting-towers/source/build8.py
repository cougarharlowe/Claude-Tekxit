import json
exec(open('/home/user/work/build7.py').read().rsplit("\nopen('/home/user/planner/index.html','w')",1)[0])
rep('const VER=7;','const VER=8;')
rows=[l.rstrip('\n').split('|') for f in('t1a.txt','t1b.txt') for l in open('/home/user/work/'+f) if l[0].isupper()]
T1=[[m,n,u[0],note,w] for m,n,u,note,w in rows]
# star-only parts live in tower 4, rare ones in tower 3, so tower 1 stays everyday
STARP=['Signalum Dust','Enderium Dust','Aerotheum Dust','Petrotheum Dust','End Steel Block','Pulsating Iron Block','Dark Steel Block','Electrical Steel Block','End Iron Bars','End Steel Chassis','Enhanced Machine Dye','Soul Machine Dye','Resonant Energy Cell','Weather Crystal','Resonant Upgrade Kit']
RARE=json.load(open('/home/user/work/rare.json'))
rep("const COST={","const T1="+json.dumps(T1,ensure_ascii=False,separators=(',',':'))+""";
const TWDEF={};for(const n of """+json.dumps(STARP)+""")TWDEF[n]=[3];for(const n of """+json.dumps(RARE)+""")TWDEF[n]=[2];
const OD={};{const by=new Map(DEF_P.filter(p=>!p.k).map(p=>[p.n,p]));for(const [m,n,u,note,w] of T1){let p=by.get(n==='Rail'?'Track':n);if(p){OD[n]=[p.u,p.note];p.n=n;p.u=u;p.note=note}else{p={id:'q'+DEF_P.length,n,u,note,c:null};DEF_P.push(p)}if(m!=='STAR'&&!p.m)p.m=m;if(w)p.w=w}
 for(const p of DEF_P)if(!p.k&&TWDEF[p.n])p.tw=TWDEF[p.n].slice()}
const waits=p=>p.w?p.w.split(', ').filter(x=>!(st.s.got||[]).includes(x)):[];
const COST={""")
rep("  st.s.ver=VER}","""  if(old<8){const by=new Map(st.p.filter(p=>!p.k).map(p=>[p.n,p])),df=new Map(DEF_P.filter(p=>!p.k).map(p=>[p.n,p]));
   for(const [m,n,u,note,w] of T1){const p=by.get(n);if(!p)continue;if(!OD[n]||p.u===OD[n][0])p.u=u;p.note=note;if(w)p.w=w;if(!p.m)p.m=m}
   for(const [n,t] of Object.entries(TWDEF)){const p=by.get(n);if(p&&!p.tw)p.tw=t.slice()}}
  st.s.ver=VER}""")
rep("  for(const d of DEF_P){const p=have.get(d.n.toLowerCase());","  {const p=have.get('track');if(p&&!have.has('rail')){p.n='Rail';have.set('rail',p)}}\n  for(const d of DEF_P){const p=have.get(d.n.toLowerCase());")
rep(" const ord=[...cp.filter(p=>p.u==='X'),...cp.filter(p=>p.u==='H'),...cp.filter(p=>p.u==='M'),...cp.filter(p=>p.u==='L')];"," const ord=[p=>p.u==='X',p=>p.u==='H',p=>p.u==='M'&&!waits(p).length,p=>p.u==='L'&&!waits(p).length,p=>p.u==='M'&&waits(p).length,p=>p.u==='L'&&waits(p).length].flatMap(f=>cp.filter(f));")
rep("const pbtn=(p,q)=>`<button class=\"pb ${p.u}${","const pbtn=(p,q)=>`<button class=\"pb ${p.u}${waits(p).length?' wt':''}${")
rep("title=\"${esc(p.note||'')}\">${esc(p.n)}</button>`;","title=\"${esc((p.note||'')+(waits(p).length?'. Waits for: '+waits(p).join(', '):''))}\">${esc(p.n)}</button>`;")
rep(".pb.H,.pb.X{font-weight:700}",".pb.wt::before{background:none!important;border:2px solid var(--lo)}.pb.M.wt::before{border-color:var(--md)}.pb.H.wt::before{border-color:var(--hi)}.pb.X.wt::before{border-color:var(--hy)}.wtl{display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin:0 0 12px}.wtl button{min-height:34px;padding:2px 10px;font-size:14px}.wtl button[aria-pressed=true]{text-decoration:line-through;opacity:.6}\n.pb.H,.pb.X{font-weight:700}")
rep("   <div class=\"gch\" role=\"group\" aria-label=\"What this tower keeps\">","""   ${(()=>{const c={},ids=new Set(list.flatMap(x=>x.pats));let n=0;for(const id of ids){const p=byId[id];if(!p.w)continue;if(waits(p).length)n++;for(const w of p.w.split(', '))c[w]=(c[w]||0)+1}const l=Object.entries(c).sort((a,b)=>b[1]-a[1]);
    return l.length?`<p class="note" style="margin:8px 0 6px">${ids.size-n} of ${ids.size} patterns have everything they need. ${n} (hollow squares) wait for one of these parts. Tap a part once you have it.</p><div class="wtl" role="group" aria-label="Parts the patterns wait for">${l.slice(0,12).map(([k,v])=>`<button data-got="${esc(k)}" aria-pressed="${(s.got||[]).includes(k)}">${esc(k[0].toUpperCase()+k.slice(1))} ${v}</button>`).join('')}</div>`:''})()}
   <div class="gch" role="group" aria-label="What this tower keeps">""")
rep("$('undo').disabled=true;\n","$('tv').addEventListener('click',e=>{const g=e.target.dataset?.got;if(!g)return;push();const s=new Set(st.s.got||[]);s.has(g)?s.delete(g):s.add(g);st.s.got=[...s];changed()});\n$('undo').disabled=true;\n")
rep(" (p.k?`<p class=\"note\" style=\"margin:0\">Made in:"," (waits(p).length?`<p class=\"note\" style=\"margin:0\"><b>Waits for:</b> ${esc(waits(p).join(', '))}</p>`:'')+(p.k?`<p class=\"note\" style=\"margin:0\">Made in:")
rep("'Track','Ladder'","'Rail','Ladder'")
rep("{n:'Pipes and blocks',","{n:'Pipes, blocks and rare parts',")
rep('Busy lane: shares no assembler with another lane</span></div>','Busy lane: shares no assembler with another lane</span><span><i style="display:inline-block;width:11px;height:11px;border:2px solid var(--md);border-radius:2px"></i>Hollow: waits for a part you need first</span></div>')
rep("L.T[tw].filter(x=>!x.lock&&(x===here||x.pats.length<L.slots))","L.T[tw].filter(x=>!x.lock&&(x===here||x.pats.length<L.slots||x.pats.filter(i=>st.pin[i+'|'+tw]).length<L.slots))")
rep(" for(const p of ord){\n  if(p.tw)"," for(const p of [...ord.filter(p=>p.tw),...ord.filter(p=>!p.tw)]){\n  if(p.tw)")
open('/home/user/planner/index.html','w').write(html);print(len(html))
