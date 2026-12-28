s=open('/home/user/work/index-v5.html').read()
def cut(a,b,inc=False):
    i=s.index(a);j=s.index(b,i+len(a));return s[i:j+(len(b) if inc else 0)]
head=cut('<!DOCTYPE','@media(max-width:600px){table')
tail_css=cut('@media(max-width:600px){table','</head>',True)
wire=cut('<section class="band" id="wire">','</section>',True)
cpu=cut('<section class="band" id="cpu">','</section>',True)
cards=cut('<section class="band" id="cards">','</section>',True)
power=cut('<section class="band" id="power">','</section>',True)
data=cut("const TICKS=","let st={s:clone(DEF_S)")
helpers=cut("const hist=[];let sel=null;","const craftP=()=>")
star_js=cut("function drawStar(){","function gapInfo(){")
mid=cut("function gapInfo(){","function render(){")
rend=cut("function render(){"," const byId=Object.fromEntries(st.p.map(p=>[p.id,p]));\n $('towersGrid')")
rend2=cut(" $('cpuRec').innerHTML="," const ptKey=")
rend3=cut(" const A=[['mainIdle'"," const canAsm=")
css='''
.top .band{padding-block:18px 0;display:flex;flex-wrap:wrap;gap:10px 28px;align-items:flex-end}
.top h1{font-size:clamp(22px,2.6vw,30px);margin:0 0 14px}
.tabs{display:flex;gap:4px;flex:1 1 auto;overflow-x:auto}
.tabs button{background:none;border:0;border-bottom:4px solid transparent;border-radius:0;color:#c4c8d4;padding:0 14px;min-height:48px;flex:none}
.tabs button[aria-selected=true]{color:#fff;border-color:#a98bff}
.top .act{display:flex;gap:8px;margin-bottom:10px}.top .act button{background:none;color:#eef0f6;border-color:#4a4f5c}
main[hidden]{display:none}main>.band:first-child{padding-top:24px}
.bar1{display:flex;flex-wrap:wrap;gap:10px 20px;align-items:center;margin-bottom:14px}
.bar1 input[type=search]{flex:1 1 220px;max-width:380px;min-height:44px;padding:6px 12px;border:1px solid var(--line);border-radius:6px;background:var(--pan)}
.tbs{display:grid;grid-template-columns:repeat(13,minmax(0,1fr));gap:8px}
@media(max-width:1100px){.tbs{grid-template-columns:repeat(7,minmax(0,1fr))}}
@media(max-width:620px){.tbs{grid-template-columns:repeat(4,minmax(0,1fr))}}
.tb{display:grid;gap:5px;align-content:start;padding:8px;text-align:left;position:relative;min-height:0}
.tb b{font:700 22px/1 "Space Grotesk",sans-serif}
.tb .nm{font-size:13px;line-height:1.2;font-weight:600;min-height:2.4em;overflow-wrap:break-word}
.tb .ct{font-size:13px;color:var(--mut);font-weight:500}
.tb[aria-pressed=true]{background:#6a3fd6;border-color:#6a3fd6;color:#fff}.tb[aria-pressed=true] .ct{color:#e3d9ff}
.tb .hit{position:absolute;top:6px;right:6px;background:var(--hi);color:var(--bg);border-radius:9px;padding:0 7px;font-size:13px}
.mini{display:grid;grid-template-columns:repeat(4,1fr);gap:2px}.mini i{height:5px;border-radius:1px;background:color-mix(in srgb,currentColor 14%,transparent)}
.mini i.a{background:color-mix(in srgb,currentColor 42%,transparent)}.mini i.b{background:currentColor}.mini i.k{background:light-dark(#2f9e5b,#5fd08c)}
.tv{display:grid;grid-template-columns:minmax(0,1fr) 300px;gap:24px;margin-top:22px;align-items:start}
.tv aside{position:sticky;top:12px;display:grid;gap:14px}
.pnl{background:var(--pan);border:1px solid var(--line);border-radius:10px;padding:14px;display:grid;gap:10px}
.pnl h3{margin:0}.pnl label{display:grid;gap:4px;font-size:14px;font-weight:600}
.pnl textarea{font:inherit;font-size:15px;color:inherit;background:var(--bg);border:1px solid var(--line);border-radius:6px;padding:8px 10px;width:100%;min-height:84px;resize:vertical}
.tn{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:4px}.tn button{padding:0;min-height:40px}.tn button[aria-pressed=true]{background:#6a3fd6;border-color:#6a3fd6;color:#fff}
.th{display:flex;flex-wrap:wrap;gap:8px 16px;align-items:center;margin-bottom:6px}
.th input[type=text]{font:700 24px "Space Grotesk",sans-serif;border-color:transparent;background:none;padding-left:0;flex:1 1 240px;max-width:420px}.th input[type=text]:hover{border-color:var(--line)}
.th select{width:auto}
.gch{display:flex;flex-wrap:wrap;gap:6px;margin:8px 0 4px}.gch button{min-height:36px;padding:0 12px;font-size:14px;border-radius:18px}.gch button[aria-pressed=true]{background:var(--ink);color:var(--bg);border-color:var(--ink)}
.flr{margin-top:16px}.flr h3{font-size:16px;margin-bottom:6px;display:flex;gap:10px;align-items:baseline}.flr h3 span{font:500 13px Inter,sans-serif;color:var(--mut)}
.ifg{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:8px}
@media(max-width:760px){.ifg{grid-template-columns:repeat(2,minmax(0,1fr))}}
.ifc{background:var(--pan);border:1px solid var(--line);border-radius:8px;padding:8px;display:grid;gap:2px;align-content:start}
.ifc.ln{border-color:var(--fx)}.ifc.lk{background:color-mix(in srgb,var(--lo) 12%,var(--pan))}
.ifc>div{display:flex;flex-wrap:wrap;justify-content:space-between;gap:2px 8px;font-size:13px;color:var(--mut);align-items:center;margin-bottom:2px}.ifc>div b{color:var(--ink);font-size:14px}
.ifc>div label{display:inline-flex;gap:5px;align-items:center;min-height:28px;cursor:pointer}.ifc>div input{width:18px;height:18px;margin:0;accent-color:#7c5cf0}
.pb{display:flex;gap:7px;align-items:baseline;text-align:left;border:0;background:none;padding:3px 4px;min-height:28px;font-size:14px;font-weight:500;line-height:1.25;border-radius:4px;width:100%;overflow-wrap:anywhere}
.pb::before{content:"";flex:none;width:9px;height:9px;border-radius:2px;background:var(--lo)}.pb.M::before{background:var(--md)}.pb.H::before{background:var(--hi)}.pb.X::before{background:var(--hy)}
.pb.H,.pb.X{font-weight:700}.pb:hover{background:color-mix(in srgb,var(--fx) 14%,transparent)}.pb[aria-pressed=true]{background:#6a3fd6;color:#fff}.pb.dim{opacity:.28}
.lst{columns:260px;column-gap:20px}.lst .pb{break-inside:avoid}
.hits{display:grid;gap:2px;margin:0 0 14px;max-height:300px;overflow-y:auto}
.hits>div{display:flex;flex-wrap:wrap;gap:4px 8px;align-items:center;border-bottom:1px solid var(--line);padding:3px 0}.hits .pb{width:auto;flex:1 1 180px}.hits .go{min-height:32px;padding:0 9px;font-size:13px}
@media(max-width:900px){.tv{grid-template-columns:minmax(0,1fr)}.tv aside{position:static}#pp.on{position:fixed;inset:auto 0 0 0;z-index:5;border-radius:14px 14px 0 0;max-height:72vh;overflow-y:auto;box-shadow:0 -8px 30px #0006}}
.mt{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:22px;margin-bottom:22px}@media(max-width:760px){.mt{grid-template-columns:repeat(2,minmax(0,1fr))}}
.mt b{display:block;font:700 clamp(28px,4vw,40px)/1 "Space Grotesk",sans-serif}.mt span{font-size:15px;color:var(--mut)}
.pr{height:10px;border-radius:5px;background:color-mix(in srgb,var(--ink) 12%,transparent);overflow:hidden;margin:8px 0 6px}.pr i{display:block;height:100%;background:var(--fx)}.pr.full i{background:var(--lo)}
td .pr{margin:4px 0 0;height:6px;min-width:70px}
.hv{width:100px!important;min-height:38px!important;text-align:right;padding:4px 8px!important}
.sub{margin-bottom:20px;max-width:640px}
#stageT tr.dn td{color:var(--mut)}
section.sp[hidden]{display:none}
@media(max-width:620px){.top h1{flex:1 1 auto;margin:0}.top .act{margin:0}.tabs{order:3;flex:1 1 100%}.tabs button{padding:0 9px;font-size:15px}.sub button{padding:0 7px;font-size:14px}}
'''
towers='''
<main id="p-towers" role="tabpanel" aria-labelledby="tab-towers"><div class="band">
<div class="bar1"><input type="search" id="find" placeholder="Find a pattern in any tower" aria-label="Find a pattern in any tower"><span class="note" id="sum" role="status"></span></div>
<div class="hits" id="hits" hidden></div>
<div class="tbs" id="tbs"></div>
<div class="tv">
<section id="tv" aria-live="off"></section>
<aside>
<div class="pnl" id="pp"></div>
<div class="pnl"><h3>Add a pattern here</h3>
<input type="text" id="newName" placeholder="Name, e.g. Ender Chest" aria-label="Pattern name"><input type="text" id="newNote" placeholder="Recipe (optional)" aria-label="Recipe">
<div class="row" style="grid-template-columns:1fr 1fr"><select id="newUse" aria-label="Use"><option value="X">Hyper</option><option value="H">High</option><option value="M">Medium</option><option value="L" selected>Low</option></select><select id="newG" aria-label="Mod"></select></div>
<button class="pri" id="add">Add</button></div>
<div class="pnl"><h3>Colours</h3><div class="leg" style="display:grid;margin:0"><span><i class="chip X" style="width:12px"></i>Hyper important, copied in every tower</span><span><i class="chip H" style="width:12px"></i>High use, copied in several towers</span><span><i class="chip M"></i>Medium use</span><span><i class="chip L"></i>Low use</span><span><i class="ifc ln" style="width:22px;height:14px;padding:0"></i>Busy lane: shares no assembler with another lane</span></div></div>
<details><summary>Settings for all towers</summary><div class="ctl" style="border:0;padding:10px 0 0">
<label>Towers <span class="row"><input type="range" id="towers" min="1" max="12"><output id="towersO"></output></span></label>
<label>Floors per tower <span class="row"><input type="range" id="floors" min="1" max="12"><output id="floorsO"></output></span></label>
<label>Assemblers <span class="seg" role="group" id="modeSeg"><button data-v="o">1 per interface</button><button data-v="c">Corners</button><button data-v="f">Every free face</button></span></label>
<label>Pattern Expansion Cards per interface <span class="seg" role="group" id="expSeg"><button data-v="0">0</button><button data-v="1">1</button><button data-v="2">2</button><button data-v="3">3</button></span></label>
<label>Copies of each hyper pattern <span class="row"><input type="range" id="xcopies" min="1" max="24"><output id="xcopiesO"></output></span></label>
<label>Copies of each high-use pattern <span class="row"><input type="range" id="copies" min="1" max="24"><output id="copiesO"></output></span></label>
<label>Copies of each medium pattern <span class="row"><input type="range" id="mcopies" min="1" max="6"><output id="mcopiesO"></output></span></label>
<div class="btns"><button id="copy">Copy plan as text</button><button id="reset">Start over</button></div></div></details>
</aside></div></div></main>
'''
star='''
<main id="p-star" role="tabpanel" aria-labelledby="tab-star" hidden><div class="band">
<div class="mt" id="mt4"></div>
<div class="seg sub" role="group" id="subSeg"><button data-v="mach">Machines</button><button data-v="need">Ingredients</button><button data-v="stage">Patterns by stage</button><button data-v="hand">By hand</button></div>
<section class="sp" id="s-mach"><div class="rec" id="starNext"></div>
<div class="scroll"><table class="stack" id="starT"><thead><tr><th>Done</th><th>Machine</th><th>What it gives you</th><th>What to build</th><th class="n">RF/t</th></tr></thead><tbody></tbody></table></div>
<p class="note">"Up to" blocks fill the spots that hatches don't use. Every multiblock controller also needs 1 engineering processor, 1 Industrial Machine Chassis, 1 IC2 advanced circuit and 1 diamond, and most need a Thermal Machine Frame.</p></section>
<section class="sp" id="s-need" hidden><div class="main"><div class="ctl sticky">
<label>Days of server time to finish <span class="row"><input type="range" id="days" min="10" max="365" step="5"><output id="daysO"></output></span></label>
<label class="chk"><input type="checkbox" class="tick" id="needM">Count the machines too</label><label class="chk"><input type="checkbox" class="tick" id="needK">Count the Mk9 miner launch</label><label class="chk"><input type="checkbox" class="tick" id="needS">Show only what I'm short of</label>
<p class="note" style="margin:0">Type over any "On hand" number as you make things. Server time means hours with the server on.</p></div>
<div><div class="rec" id="needRec" role="status"></div>
<div class="scroll"><table class="stack" id="needT"><thead><tr><th>Item</th><th class="n">Needed</th><th class="n">On hand</th><th class="n">Short</th><th class="n">Per day</th><th>Where it comes from</th></tr></thead><tbody></tbody></table></div>
<p class="note">Recipes from your live server, at 11 Infinity Catalysts per Infinity Ingot. Starting stock from the 3:55 AM save on Dec 26. Ore counts as 2 dusts each and 9 dusts or ingots as 1 block, so metal blocks are close, not exact. Your diamonds show in both diamond rows.</p></div></div></section>
<section class="sp" id="s-stage" hidden><p>Tick a pattern once it's in an interface. Each stage only needs things from the stages above it.</p>
<div class="scroll"><table class="stack" id="stageT"><thead><tr><th>In ME</th><th>Makes</th><th>Recipe</th><th>Made in</th><th class="n">Runs</th></tr></thead><tbody></tbody></table></div></section>
<section class="sp" id="s-hand" hidden><p>Autocrafting can't get you these. Spend your first set of Star Fragments on the Omnium and launch the Mk9 before you make the second set, because the launch gives back a dragon heart, 4 chaos shards, 16 nether stars and 8 neutronium.</p>
<div class="scroll"><table class="stack" id="handT"><thead><tr><th>Item</th><th class="n">Needed</th><th class="n">On hand</th><th>Where it comes from</th></tr></thead><tbody></tbody></table></div></section>
</div></main>
'''
setup='''
<main id="p-setup" role="tabpanel" aria-labelledby="tab-setup" hidden>
<div class="band" style="padding-bottom:0"><div class="kp ink" id="kp"></div><div class="status ink" id="status"></div>
<nav class="nav ink"><a href="#cpu">CPUs</a><a href="#cards">Card tiers</a><a href="#power">Power</a><a href="#parts">Materials</a><a href="#wire">Spacing and wiring</a></nav></div>
'''+cpu+cards+power+wire+'''
<div class="band" style="padding-top:0"><details><summary>Numbers this page assumes</summary><div class="asm" id="asm"></div></details></div></main>
'''
css+='.ink b{color:var(--ink)!important}.ink span,.ink div{color:var(--mut)!important}.nav.ink{margin-top:16px}.nav.ink a{color:var(--fx)}\n'
body='''<body>
<header class="top"><div class="band"><h1>Crafting tower planner</h1>
<div class="tabs" role="tablist"><button role="tab" id="tab-towers" aria-controls="p-towers">Towers</button><button role="tab" id="tab-star" aria-controls="p-star">Star progress</button><button role="tab" id="tab-setup" aria-controls="p-setup">Speed and power</button></div>
<div class="act"><button id="undo">Undo</button></div></div></header>
'''
data=data.replace('const VER=5;','const VER=6;')
assert 'const VER=6;' in data
newjs=open('/home/user/work/new6.js').read()
A,B=newjs.split('//==RENDER==\n');B,C=B.split('//==EVENTS==\n')
import re
star_js=open('/home/user/work/star6.js').read()
rend=rend.replace("'Nothing can craft yet. The controller cube is finished and powered (3:19 AM save), but no tower is linked. Each one needs its tunnel cable, a Cable Anchor over its top assembler, then a Memory Card link.'","'Tower 1 is linked and all 32 of its interfaces are on your ME network (4:04 PM save on Dec 26). Floors 1 to 5 still have no assembler, so patterns there can\\'t craft until you add 20.'")
assert 'Tower 1 is linked' in rend
html=head+css+tail_css+body+towers+star+setup+'<div class="band" style="padding-top:0"><div class="save" id="saveMsg">Changes stay in this browser.</div></div>\n<script>\n{\n'+data+A+helpers.replace('let sel=null;','')+star_js+mid+rend+B.replace('/*REND2*/',rend2).replace('/*REND3*/',rend3)+C+'\n}\n</script>\n</body></html>\n'
html=re.sub(r'<meta name="claude:search" content="[^"]*">','<meta name="claude:search" content="An interactive planner for Applied Energistics 2 autocrafting towers in Minecraft 1.12. One tab has a button for each tower and shows every pattern inside its ME Interfaces, with search, moving, copying and in-game ticks. Another tracks progress toward the Tekxit Star: machines, ingredients, patterns by stage and boss items. A third sizes crafting CPUs, acceleration cards and power.">',html)
open('/home/user/planner/index.html','w').write(html)
print(len(html))
