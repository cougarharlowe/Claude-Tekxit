import json
exec(open('/home/user/work/build8.py').read().rsplit("\nopen('/home/user/planner/index.html','w')",1)[0])
exec(open('/home/user/work/auto_data.py').read())
js=open('/home/user/work/auto9.js').read().replace('AUTODATA',json.dumps(data(),ensure_ascii=False,separators=(',',':')))
keys={w for r in T1 for w in r[4].split(', ') if w}
for d in data():
    for g in d.get('got',[]): assert g in keys,(g,sorted(keys))
rep("const waits=p=>p.w?p.w.split(', ').filter(x=>!(st.s.got||[]).includes(x)):[];",js+"\nlet gotC=null;const waits=p=>p.w?p.w.split(', ').filter(x=>!gotC.has(x)):[];")
rep("function layout(){\n","function layout(){gotC=gotNow();\n")
rep('aria-pressed="${(s.got||[]).includes(k)}"','aria-pressed="${gotC.has(k)}"')
rep("const s=new Set(st.s.got||[]);s.has(g)?s.delete(g):s.add(g);st.s.got=[...s];changed()","const s=new Set(st.s.got||[]);if(gotC.has(g)){s.delete(g);for(const a of AUTO)if(a.got?.includes(g)&&aSt(a)===2)(st.s.auto??={})[a.id]=0}else s.add(g);st.s.got=[...s];changed()")
rep('<button role="tab" id="tab-star"','<button role="tab" id="tab-auto" aria-controls="p-auto">Automate</button><button role="tab" id="tab-star"')
assert html.count("['towers','bp','star','setup']")>=1
html=html.replace("['towers','bp','star','setup']","['towers','bp','auto','star','setup']")
rep("if(tab==='bp')drawBp(L);\n","if(tab==='bp')drawBp(L);drawAuto();\n")
rep('\n<main id="p-star"','''
<main id="p-auto" role="tabpanel" aria-labelledby="tab-auto" hidden><div class="band">
<div class="mt au3" id="auS"></div>
<h2>Building now</h2><div id="auNow"></div>
<div id="auL"></div>
<h2 style="margin-top:34px">Add your own</h2><div class="ctl auadd"><label>Process<input type="text" id="auN" placeholder="Name, e.g. Clay"></label><label>How<input type="text" id="auR" placeholder="Machine and recipe (optional)"></label><button class="pri" id="auAdd">Add</button></div>
<p class="note" style="margin-top:18px">Set a process to Running, and every pattern in the Towers tab that waits for its product turns ready. Stock is from your ME on Dec 26 at 4:39 PM.</p>
</div></main>

<main id="p-star"''')
rep("section.sp[hidden]{display:none}\n","""section.sp[hidden]{display:none}
.mt.au3{grid-template-columns:repeat(3,minmax(0,1fr));max-width:560px}
.wk{background:var(--pan);border:1px solid var(--line);border-radius:10px;padding:18px 20px;margin:10px 0 14px}.wk p{margin:6px 0;max-width:72ch}.wkh{display:flex;justify-content:space-between;gap:12px;align-items:center;flex-wrap:wrap}.wkh h2{margin:0}
.stp{display:flex;gap:10px;align-items:flex-start;cursor:pointer}.stp input{flex:none}.stp input:checked+span{color:var(--mut);text-decoration:line-through}.wk .tips{list-style:none;padding:0;margin:12px 0;display:grid;gap:8px}
#auL section{margin-top:34px}.aur{display:grid;grid-template-columns:minmax(0,1fr) auto;gap:8px 24px;padding:14px 0;border-top:1px solid var(--line);align-items:start}.aur h3{font-size:17px;margin:0 0 2px}.aur p{margin:2px 0;max-width:70ch}.aur.dn h3{color:var(--mut)}.un{font:600 13px Inter,sans-serif;color:var(--fx);margin-left:6px;white-space:nowrap}
.seg.au button{min-height:38px;padding:4px 12px;font-size:14px}.auadd{grid-template-columns:1fr 1.6fr auto;align-items:end;display:grid;gap:12px}
@media(max-width:620px){.aur{grid-template-columns:minmax(0,1fr)}.auadd{grid-template-columns:minmax(0,1fr)}.un{white-space:normal}}
""")
rep("$('undo').disabled=true;\n","""$('p-auto').addEventListener('click',e=>{const d=e.target.dataset||{};if(d.au){push();(st.s.auto??={})[d.au]=+d.v;changed();document.querySelector(`[data-au="${d.au}"][data-v="${d.v}"]`)?.focus()}
 else if(d.audel){push();st.s.autoAdd=st.s.autoAdd.filter(a=>a.id!==d.audel);changed()}});
$('p-auto').addEventListener('change',e=>{const k=e.target.dataset?.as;if(k){push();(st.s.autoStep??={})[k]=e.target.checked?1:0;changed();$(e.target.id)?.focus()}});
$('auAdd').addEventListener('click',()=>{const n=$('auN').value.trim();if(!n){$('auN').focus();return}push();(st.s.autoAdd??=[]).push({id:'own'+Date.now().toString(36),n,note:$('auR').value.trim()});$('auN').value=$('auR').value='';changed()});
$('undo').disabled=true;
""")
open('/home/user/planner/index.html','w').write(html);print(len(html))
