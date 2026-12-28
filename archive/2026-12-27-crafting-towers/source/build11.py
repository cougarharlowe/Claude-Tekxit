import json,os
exec(open('/home/user/work/build10.py').read().rsplit("\nopen('/home/user/planner/index.html','w')",1)[0])
rep('const VER=10;','const VER=13;')
def rd(f): return [[m,n,u,note,w] for m,n,u,note,w in (l.rstrip('\n').split('|') for l in open('/home/user/work/'+f))]
T2,T3=rd('t2.txt'),rd('t3.txt')
SIDE=[json.load(open(f'/home/user/work/lay{i}.json')) if os.path.exists(f'/home/user/work/lay{i}.json') else {} for i in(2,3)]
J=lambda o:json.dumps(o,ensure_ascii=False,separators=(',',':'))
rep("STAR:'Star parts',OTH:'Other'};","ER:'Reactors',EC:'Extended Crafting and PackagedAuto',MM:'Modular Machinery',RC:'Railcraft',GC:'Galacticraft',STAR:'Star parts',OTH:'Other'};")
rep("{n:'AE2 and CC',g:['AE2','CC'],b:0}","{n:'AE2, computers and reactors',g:['AE2','CC','ER','EC','MM'],b:2,af:8}")
rep("{n:'Pipes, blocks and rare parts',g:['PIPE','BLOCK','OTH'],b:0}","{n:'Pipes, blocks and more',g:['PIPE','BLOCK','OTH','RC','GC'],b:2,af:8}")
# new patterns join the list, known ones get the checked recipe
rep("const TWDEF={};","const T23="+J(T2+T3)+""";
const SIDE="""+J({**SIDE[0],**SIDE[1]})+""";
{const by=new Map(DEF_P.filter(p=>!p.k).map(p=>[p.n,p]));for(const [m,n,u,note,w] of T23){let p=by.get(n);if(!p){p={id:'s'+DEF_P.length,n,c:null};DEF_P.push(p)}p.u=u;p.note=note;p.m??=m;if(!p.m)p.m=m;if(w)p.w=w;else delete p.w}
 const i=DEF_P.findIndex(p=>p.n==='Cable Anchor'&&!p.k);if(i>=0)DEF_P.splice(i,1)}
const TWDEF={};""")
rep("const pinNow=p=>Object.fromEntries(","const sideNow=s=>{const by=new Map(s.p.filter(p=>!p.k).map(p=>[p.n,p]));for(const k in s.pin)if(/\\|[12]$/.test(k))delete s.pin[k];for(const [k,a] of Object.entries(SIDE))s.lock[k]=a.map(n=>by.get(n)?.id).filter(Boolean)};\nconst pinNow=p=>Object.fromEntries(")
rep("for(const [n,t] of Object.entries({...T1NEW,...T1OPEN.redo})){const p=DEF_P","const fresh0=fresh;\nfor(const [n,t] of Object.entries({...T1NEW,...T1OPEN.redo})){const p=DEF_P")
rep("const fresh=()=>({s:clone(DEF_S),p:clone(DEF_P),next:DEF_P.length,tw:clone(DEF_TW),lock:lockNow(DEF_P),pin:pinNow(DEF_P)});","const fresh=()=>{const s={s:clone(DEF_S),p:clone(DEF_P),next:DEF_P.length,tw:clone(DEF_TW),lock:lockNow(DEF_P),pin:pinNow(DEF_P)};sideNow(s);return s};")
html=html.replace("const fresh0=fresh;\n","")
rep("  st.s.ver=VER}","""  if(old<13){const by=new Map(st.p.filter(p=>!p.k).map(p=>[p.n,p]));for(const [m,n,u,note,w] of T23){const p=by.get(n);if(!p)continue;p.u=u;p.note=note;if(!p.m)p.m=m;if(w)p.w=w;else delete p.w}
   const g=st.p.findIndex(p=>p.n==='Cable Anchor'&&!p.k);if(g>=0)st.p.splice(g,1);
   for(const [i,o] of [[1,'AE2 and CC'],[2,'Pipes, blocks and rare parts']])if(!st.tw?.[i]||st.tw[i].n===o)(st.tw??=[])[i]={...clone(DEF_TW[i]),at:st.tw[i]?.at};
   for(const i of [1,2])if(st.tw?.[i]){st.tw[i].b=2;st.tw[i].af=8}
   st.p=st.p.filter(p=>p.k||!NOGO.includes(p.n));st.pin??={};st.lock??={};side=1}
  st.s.ver=VER}""")
rep("if(i===0)w.af=5})","if(i===0)w.af??=5})")
rep("const TWDEF={};","const NOGO=['Controller Circuit','Receiver Circuit','Signal Circuit','30k Coolant Cell'];\nconst TWDEF={};")
rep("so ${noA} interfaces can't craft.</span>`","so ${noA} interfaces can't craft.</span> <button id=\"afUp\">They're up now</button>`")
rep(" else if(e.target.id==='twB'){"," else if(e.target.id==='twB'){",1)
rep("$('undo').disabled=true;\n","$('tv').addEventListener('click',e=>{if(e.target.id==='afUp'){push();st.tw[tw].af=0;changed()}});\n$('undo').disabled=true;\n")
rep(" const old=st.s.ver||1;"," const old=st.s.ver||1;let side=0;")
rep(" if(old<10){t1Now(st)"," if(side)sideNow(st);\n if(old<10){t1Now(st)")
rep("Tower 1 already has an assembler on an outer face, at 230,54,327. A tower centred at 228 on the same row would touch it with its interface at 229,54,327, so move that assembler first.","Towers 2 and 3 stand 4 blocks west and east of tower 1, so the assemblers at x 230 and x 234 (z 327) serve two towers at once. The one at 230,54,327, for example, touches the interfaces at 229,54,327 and 231,54,327.")
open('/home/user/planner/index.html','w').write(html);print(len(html))
