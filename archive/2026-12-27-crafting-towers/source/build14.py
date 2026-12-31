import json,re
exec(open('/home/user/work/build11.py').read().rsplit("\nopen('/home/user/planner/index.html','w')",1)[0])
J=lambda o:json.dumps(o,ensure_ascii=False,separators=(',',':'))
d=json.load(open('/home/user/work/t14.json'))
HA={}
for l in open('/home/user/work/have14.txt'):
    y,r=l.split(':');HA[y]=r.split()
assert sum(map(len,HA.values()))==152
rep('const VER=13;','const VER=14;')
# Cougar's settings of Dec 30 are the defaults now
rep("gap:4,xcopies:12,","gap:4,xcopies:6,");rep("copies:4,mcopies:1,","copies:4,mcopies:2,")
html,n=re.subn(r"(const DEF_S=[^\n]*(?:\n[^\n]*){0,3}?bigN:)2,",r"\g<1>12,",html,count=1);assert n==1
# groups
rep("GC:'Galacticraft',STAR:'Star parts',OTH:'Other'};","GC:'Galacticraft',IF:'Industrial Foregoing',XU:'Extra Utilities',PR:'ProjectRed',DE:'Draconic Evolution',BOT:'Botania',DML:'Deep Mob Learning',TC:'Tinkers\\u2019 Construct',OB:'OpenBlocks',COL:'Coloured cables and blocks',HOME:'Storage and colony',STAR:'Star parts',OTH:'Other'};")
NT=[('Star parts, Draconic and Botania',['STAR','BOT','DE','MM','DML']),('AE2 cables, computers and redstone',['AE2','PR','CC','OTH']),('IC2',['IC2']),('Ender IO and Thermal',['EIO','TE']),('Railcraft, pipes and Extra Utilities',['RC','XU','PIPE']),('Colours and OpenBlocks',['COL','OB']),('Building blocks and IC2 reactor',['BLOCK','IC2']),('Galacticraft and Industrial Foregoing',['GC','IF','EC']),('Vanilla, storage and colony',['HOME','MC','TC'])]
rep("{n:'Star parts',g:['STAR'],b:0},...Array.from({length:8},()=>({n:'Copies',g:[],b:0}))];",','.join("{n:%s,g:%s,b:2}"%(J(n),J(g)) for n,g in NT)+"];")
rep("b:2,at:[232,42,327],af:5}","b:2,at:[232,42,327]}")
assert html.count(",b:2,af:8}")==2;html=html.replace(",b:2,af:8}",",b:2}")
# new patterns, layout of towers 4 to 12
rep("const NOGO=[","const T14="+J(d['T'])+";\nconst LAY14="+J(d['L'])+""";
{for(const p of DEF_P)delete p.tw;const i=DEF_P.findIndex(p=>p.n==='Resonant Energy Cell'&&!p.k);DEF_P.splice(i,1);
 T14.forEach(([m,n,u,note,w],i)=>DEF_P.push({id:'t'+i,n,u,note,c:null,m,...(w?{w}:{})}));
 for(const [n,t] of [['Wired Modem','8 stone + 1 redstone. Chisel uses the same grid for Futura Block, so this one may give that instead']]){const p=DEF_P.find(p=>p.n===n&&!p.k);if(p){p.note=t;p.c=1}}
 for(const p of DEF_P)if(!p.k&&['Pulsating Iron Block','Dark Steel Block','End Steel Block','Electrical Steel Block','Enderium Dust','Petrotheum Dust','Resonant Upgrade Kit'].includes(p.n))p.c=1}
const NOGO=[""")
rep(" for(const p of DEF_P)if(!p.k&&TWDEF[p.n])p.tw=TWDEF[p.n].slice()}","}")
rep("const sideNow=s=>{","const newNow=s=>{const by=new Map(s.p.filter(p=>!p.k).map(p=>[p.n,p]));for(const [k,a] of Object.entries(LAY14))s.lock[k]=a.map(n=>by.get(typeof n==='number'?T14[n][1]:n)?.id).filter(Boolean)};\nconst sideNow=s=>{")
rep("sideNow(s);return s};","sideNow(s);newNow(s);return s};")
# upgrade an older plan: same ids as the page, own changes kept
rep("  st.s.ver=VER}","""  if(old<14)up14=1;
  st.s.ver=VER}""")
rep("let side=0;","let side=0,up14=0;")
rep(" render();\n}\ntry{tab=",""" if(up14)to14();
 render();
}
function to14(){const D=fresh(),key=p=>p.n+'|'+(p.k||''),by=new Map(D.p.map(p=>[key(p),p])),nw=new Set(T14.map(t=>t[1]));let n=0;
 for(const p of st.p){const d=by.get(key(p));if(!d){if(p.n!=='Resonant Energy Cell'){const q={...p,id:'u'+n++};delete q.tw;D.p.push(q)}continue}
  if(p.c!=null)d.c=p.c;if(p.g)d.g=p.g;if(!nw.has(p.n)&&p.u!==d.u)d.u=p.u}
 D.next=Math.max(D.next,st.next||0);D.s=st.s;D.s.bp={...D.s.bp,own:1};
 D.tw.forEach((w,i)=>{const o=st.tw[i];if(!o)return;w.at=o.at||w.at;if(o.n&&!['Copies','Star parts',V13N[i]].includes(o.n))w.n=o.n});
 for(const w of D.tw)if(!w.at){const i=D.tw.indexOf(w);w.at=[POS[i][0],42,POS[i][1]]}
 st=D}
// only what differs from this page's own lists is saved, so the plan stays small
let DEFJ=null;
function pack(){DEFJ??=(()=>{const f=fresh();return {p:new Map(f.p.map(p=>[p.id,JSON.stringify(p)])),l:f.lock}})();
 const ids=new Set(st.p.map(p=>p.id)),lk={};for(const k of new Set([...Object.keys(st.lock),...Object.keys(DEFJ.l)]))if(JSON.stringify(st.lock[k])!==JSON.stringify(DEFJ.l[k]))lk[k]=st.lock[k]||0;
 return JSON.stringify({v:VER,s:st.s,tw:st.tw,next:st.next,pin:st.pin,lk,ch:st.p.filter(p=>DEFJ.p.get(p.id)!==JSON.stringify(p)),gone:[...DEFJ.p.keys()].filter(i=>!ids.has(i))})}
function unpack(x){if(!x||!x.s)return null;if(x.p)return x;if(!x.ch)return null;
 const f=fresh(),g=new Set(x.gone),c=new Map(x.ch.map(p=>[p.id,p]));f.p=f.p.filter(p=>!g.has(p.id)).map(p=>{const q=c.get(p.id);c.delete(p.id);return q||p});f.p.push(...c.values());
 for(const [k,v] of Object.entries(x.lk||{}))if(v)f.lock[k]=v;else delete f.lock[k];
 return Object.assign(f,{s:x.s,tw:x.tw,next:x.next,pin:x.pin||{}})}
try{tab=""")
rep("const V13N","const V13N") if "const V13N" in html else rep("const NOGO=[","const V13N=['Everyday crafts','AE2, computers and reactors','Pipes, blocks and more'];\nconst NOGO=[")
rep("function push(){hist.push(JSON.stringify(st))","function push(){hist.push(pack())")
rep("if(h){st=JSON.parse(h);changed()}","if(h){st=unpack(JSON.parse(h));changed()}")
rep("localStorage.setItem('towerPlanner2',JSON.stringify(st))","localStorage.setItem('towerPlanner2',pack())")
rep(".set({json:JSON.stringify(st),at:Date.now()})",".set({json:pack(),at:Date.now()})")
rep("const x=JSON.parse(localStorage.getItem('towerPlanner2')||'null');if(x&&x.s)st=x","const x=unpack(JSON.parse(localStorage.getItem('towerPlanner2')||'null'));if(x)st=x")
rep("const x=JSON.parse(snap.data().json);if(x&&x.s&&x.p&&x.p[0]&&String(x.p[0].id).startsWith('q')&&!hist.length){","const x=unpack(JSON.parse(snap.data().json));if(x&&x.p[0]&&!hist.length){")
rep("w.at??=[POS[i][0],42,POS[i][1]];if(i===0)w.af??=5}","w.at??=[POS[i][0],42,POS[i][1]]}")
# what stands in the game, Dec 30 save
a=html.index("const TRUNK={");b=html.index("\n",a);html=html[:a]+"const TRUNK=Object.fromEntries(POS.map(([x,z])=>[x+','+z,42]));"+html[b:]
rep("ANCH=new Set(['232,326','232,324','233,323','235,323'])","ANCH=new Set("+J("228,316 228,318 228,324 228,326 229,319 229,323 231,323 232,316 232,318 232,320 232,322 232,324 232,326 233,319 233,323 235,319 235,323 236,316 236,326".split())+")")
rep("// read from the Dec 26 save: lowest placed trunk cable per spot, y58 tunnel cable, anchors under it","// read from the save of Dec 29, 11:31 PM: trunks, y58 tunnel cable, anchors under it, assemblers")
a=html.index("const HAVE_I=new Set(");b=html.index("const par=",a)
html=html[:a]+"const HAVE_I=new Set();for(const [x,z] of POS)for(let y=42;y<57;y+=2)for(const [a,b] of [[1,0],[-1,0],[0,1],[0,-1]])HAVE_I.add((x+a)+','+y+','+(z+b));\nconst HAVE_A=new Set(Object.entries("+J(HA)+").flatMap(([y,l])=>l.map(q=>q.replace(',',','+y+','))));\nconst bare=x=>{const w=st.tw[x.t],c=w?.at;if(!c||w.up)return false;const [a,b]=DX[x.d],X=c[0]+a,Y=c[1]+2*x.f,Z=c[2]+b;return ![[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]].some(([i,j,k])=>HAVE_A.has((X+i)+','+(Y+j)+','+(Z+k)))};\n"+html[b:]
rep("const na=x=>x.f<(st.tw[x.t]?.af||0)?1:0;","const na=x=>bare(x)?1:0;")
rep("const noA=c.af?list.filter(x=>x.f<c.af).length:0;","const noA=list.filter(bare).length;")
rep("<span class=\"bad\">Floors 1 to ${c.af} have no assembler yet, so ${noA} interfaces can't craft.</span>","<span class=\"bad\">${noA===list.length?'This tower has no assemblers yet, so nothing in it can craft.':`${noA} interfaces have no assembler yet, so they can't craft.`}</span>")
rep("st.tw[tw].af=0;changed()","st.tw[tw].up=1;changed()")
rep("${c.af&&f<c.af?' <span class=\"bad\">no assembler yet</span>':''}","${noA&&noA<list.length&&[...'NESW'].every(d=>bare(L.at[tw+'-'+f+'-'+d]))?' <span class=\"bad\">no assembler yet</span>':''}")
a=html.index("'Tower 1 is linked and all 32 of its interfaces");b=html.index("].map(t=>",a)
html=html[:a]+"`All 384 interfaces in the 12 towers are up and linked. ${HAVE_A.size} assemblers stood in the game on Dec 29 at 11:31 PM, all of them on towers 1 to 3.`"+html[b:]
# full towers
rep("`. ${L.over.length} copies don't fit a busy lane, so lower the copies in the settings.`","`. ${L.over.length} ${placed>=L.ifs.length*L.slots?`pattern${L.over.length>1?'s':''} on the list ${L.over.length>1?'have':'has'} no free slot. Untick In game on an interface and take a pattern out, or add an Expansion Card.`:`copies don't fit a busy lane, so lower the copies in the settings.`}`")
rep("${ids.size-n} of ${ids.size} patterns have everything they need. ${n} (hollow squares) wait for one of these parts. Tap a part once you have it.","${tw<3?`${ids.size-n} of ${ids.size} patterns have everything they need. `:''}${n} pattern${n>1?'s':''} (hollow squares) ${n>1?'need':'needs'} one of these machine-made parts. Tap a part once you have it.")
a=html.index("   <div class=\"gch\" role=\"group\" aria-label=\"What this tower keeps\">");b=html.index("</div>`;",a)
html=html[:a]+"   <details class=\"kp2\" id=\"gchD\"${gchO?' open':''}><summary>Keeps ${esc(c.g.map(k=>GR[k]).join(', ')||'any mod')}</summary><div class=\"gch\" role=\"group\" aria-label=\"What this tower keeps\">${Object.entries(GR).map(([k,v])=>`<button data-g=\"${k}\" aria-pressed=\"${c.g.includes(k)}\">${v}</button>`).join('')}</div></details>`;"+html[b+len("</div>`;"):]
rep("function drawTowers(L){","let gchO=false;\nfunction drawTowers(L){")
rep("$('tv').addEventListener('click',e=>{if(e.target.id==='afUp')","$('tv').addEventListener('toggle',e=>{if(e.target.id==='gchD')gchO=e.target.open},true);\n$('tv').addEventListener('click',e=>{if(e.target.id==='afUp')")
rep("summary{cursor:pointer","details.kp2{background:none;border:0;padding:0;margin:8px 0 0}\nsummary{cursor:pointer")
# assembler layout as Cougar builds it: corners on every floor, all sides from y53 up
rep("bp:{c:1,d:1,b:1,u:1,n:1}","bp:{c:1,d:1,b:1,u:1,n:1,own:1}")
rep("if(A.d)put(X+2*a,y,Z+2*b,'d',t);if(f<F-1?A.b:A.u)put(","if(A.own?f>F-3:A.d)put(X+2*a,y,Z+2*b,'d',t);if(A.own?f>F-4:f<F-1?A.b:A.u)put(")
rep("if(A.c)for(const a of [-1,1])","if(A.c||A.own)for(const a of [-1,1])");rep("if(!f&&A.n)put(","if(!f&&A.n&&!A.own)put(")
rep("const bp=s.bp;for(const x of ifs)x.a=m==='g'?2*bp.c+bp.d+(x.f<s.floors-1?bp.b:bp.u)+(x.f?bp.b:bp.n):m==='o'","const M=m==='g'?geo():null,isA=(x,y,z)=>{const c=M.get(x+','+y+','+z);return c&&c.k!=='t'&&c.k!=='i'?1:0};for(const x of ifs)x.a=M?(w=>{const [a,b]=DX[x.d],X=w[0]+a,Y=42+2*x.f,Z=w[2]+b;return isA(X+1,Y,Z)+isA(X-1,Y,Z)+isA(X,Y+1,Z)+isA(X,Y-1,Z)+isA(X,Y,Z+1)+isA(X,Y,Z-1)})(st.tw[x.t].at):m==='o'")
rep("asmAll:m==='g'?[...geo().values()].filter","asmAll:M?[...M.values()].filter")
rep("$('bpA').innerHTML=Object.entries(AK).map(","$('bpA').innerHTML=`<label class=\"chk\"><input type=\"checkbox\" class=\"tick\" id=\"bp_own\" data-bp=\"own\"${s.bp.own?' checked':''}><span>Like towers 1 to 3${s.bp.own?': '+A.toLocaleString()+' for '+s.towers+' towers':''}<br><span class=\"note\" style=\"font-weight:400\">the 4 corners on every floor, and every other side on the top floors. 44 per tower plus the shared outer sides</span></span></label>`+(s.bp.own?'':Object.entries(AK).map(")
rep("<span class=\"note\" style=\"font-weight:400\">${w}</span></span></label>`).join('');","<span class=\"note\" style=\"font-weight:400\">${w}</span></span></label>`).join(''));")
rep("[A.toLocaleString(),`Molecular Assemblers, ${ah} placed`]","[A.toLocaleString(),`Molecular Assemblers, ${HAVE_A.size} placed and ${ASM_ME} in your ME`]")
rep("na=A-ah,cost={}","na=Math.max(0,A-ah-ASM_ME),cost={}")
rep("const HAVE_I=new Set();","const ASM_ME=83;\nconst HAVE_I=new Set();")
rep("[need1,'assemblers are enough for every interface to craft']","[nf,`more reach the ${nb} interfaces without an assembler`]")
rep("const need1=s.towers*4*Math.ceil(s.floors/2)","const nb=L.ifs.filter(bare).length,nf=L.T.reduce((a,l)=>{for(let f=0;f<s.floors;f++)a+=Math.ceil(l.filter(x=>x.f===f&&bare(x)).length/2);return a},0),need1=s.towers*4*Math.ceil(s.floors/2)")
rep("$('bpO').innerHTML=[`<b>First ${need1} assemblers:","$('bpO').innerHTML=[s.bp.own?`<b>First ${nf} assemblers:</b> two opposite corners on every floor of the new towers, 16 per tower. Each corner touches 2 interfaces, so every pattern can craft. You have ${ASM_ME} in your ME, so craft ${Math.max(0,nf-ASM_ME)} more for this, or ${Math.max(0,A-ah-ASM_ME)} for the whole layout.`:`<b>First ${need1} assemblers:")
# tower tabs: two rows, so the names stay whole
rep(".tbs{display:grid;grid-template-columns:repeat(13,minmax(0,1fr));gap:8px}",".tbs{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:8px}")
rep("@media(max-width:620px){.tbs{grid-template-columns:repeat(4,minmax(0,1fr))}}","@media(max-width:620px){.tbs{grid-template-columns:repeat(3,minmax(0,1fr))}}")
rep("so a column, a slab or a cube of the same blocks is equally fast. Its only problems are that it touches no cable and sits in the turtle drop.","so a column, a slab or a cube of the same blocks is equally fast.")
open('/home/user/planner/index.html','w').write(html);print(len(html))
