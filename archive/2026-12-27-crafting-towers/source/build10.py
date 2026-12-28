import json
exec(open('/home/user/work/build9.py').read().rsplit("\nopen('/home/user/planner/index.html','w')",1)[0])
LAY=json.load(open('/home/user/work/lay1.json'))
OPEN=json.load(open('/home/user/work/open1.json'))  # what is still missing in the game: {"empty":[interface keys],"redo":{name:note}}
rep('const VER=8;','const VER=10;')
i=html.index("const T1NOW=[");j=html.index("const fresh=()=>")
html=html[:i]+"""// tower 1 as it stands in the game, read back from the save of Dec 26 at 11:46 PM
const T1NOW="""+json.dumps(LAY,ensure_ascii=False,separators=(',',':'))+""";
const T1OPEN="""+json.dumps(OPEN,ensure_ascii=False,separators=(',',':'))+""";
const T1NEW={'BuildCraft Tank':'8 glass','Insulated Copper Cable':'6 rubber + 3 copper makes 6','Chest':'8 planks','Hopper':'5 iron + 1 chest','Sugar Cane':'6 UU-matter makes 48','Dry Rubber':'','Paper':'3 sugar cane makes 3','Piston':'3 planks + 4 cobblestone + 1 iron + 1 redstone','Wood Gear':'4 stick, one in each corner','Iron Furnace':'5 iron + 1 furnace','Overclocker Upgrade':'4 heat vent + 1 electronic circuit'};
const idsOf=(p,a)=>a.map(n=>p.find(x=>x.n===n&&!x.k)?.id).filter(Boolean);
const lockNow=p=>Object.fromEntries(Object.entries(T1NOW).filter(([k])=>!T1OPEN.empty.includes(k)).map(([k,a])=>[k,idsOf(p,a)]));
const pinNow=p=>Object.fromEntries(T1OPEN.empty.flatMap(k=>idsOf(p,T1NOW[k]).map(id=>[id+'|0',k.slice(2)])));
const t1Now=s=>{for(const k in s.lock)if(k.startsWith('0-'))delete s.lock[k];for(const k in s.pin)if(k.endsWith('|0'))delete s.pin[k];Object.assign(s.lock,lockNow(s.p));Object.assign(s.pin,pinNow(s.p))};
"""+html[j:]
rep("lock:lockNow(DEF_P),pin:{}});","lock:lockNow(DEF_P),pin:pinNow(DEF_P)});\nfor(const [n,t] of Object.entries({...T1NEW,...T1OPEN.redo})){const p=DEF_P.find(p=>p.n===n&&!p.k);if(p)p.note=t}")
rep("st.lock??=lockNow(st.p);st.pin??={};","st.lock??={};st.pin??={};\n if(old<10){t1Now(st);const by=new Map(st.p.filter(p=>!p.k).map(p=>[p.n,p]));for(const [n,t] of Object.entries({...T1NEW,...T1OPEN.redo})){const p=by.get(n);if(p)p.note=t}}")
open('/home/user/planner/index.html','w').write(html);print(len(html))
