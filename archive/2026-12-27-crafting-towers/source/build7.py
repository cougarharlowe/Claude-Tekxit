exec(open('/home/user/work/build6.py').read().split("open('/home/user/planner/index.html','w')")[0])
def rep(a,b,n=1):
    global html
    assert html.count(a)==n,(html.count(a),a[:90])
    html=html.replace(a,b)
rep('const VER=6;','const VER=7;')
rep("mode:'o',","mode:'g',bp:{c:1,d:1,b:1,u:1,n:1},")
rep("const DN={N:'North'",open('/home/user/work/bp7.js').read()+"const DN={N:'North'")
rep("lane:(f%2===1)===(d==='N'||d==='S')","lane:((f+par(t))%2===1)===(d==='N'||d==='S')")
rep("for(const x of ifs)x.a=m==='o'?","const bp=s.bp;for(const x of ifs)x.a=m==='g'?2*bp.c+bp.d+(x.f<s.floors-1?bp.b:bp.u)+(x.f?bp.b:bp.n):m==='o'?")
rep("asmAll:asmTower*s.towers,","asmAll:m==='g'?[...geo().values()].filter(c=>c.k!=='t'&&c.k!=='i').length:asmTower*s.towers,")
rep('<button data-v="o">1 per interface</button><button data-v="c">Corners</button>','<button data-v="g">Shared grid (yours)</button><button data-v="o">1 per interface</button><button data-v="c">Corners</button>')
rep("L.ifs.length-31)","L.ifs.length-37)");rep("L.asmAll-24)","L.asmAll-25)")
rep("const s=st.s,ext=s.mode==='f'?2:1,","const s=st.s;if(s.mode==='g')return {ext:2,need:4,free:0,ok:true,head:'Neighbouring towers share the assembler between them.',fix:'That is your grid, 4 blocks apart.'};const ext=s.mode==='f'?2:1,")
rep("cells[q]=cells[q]&&cells[q]!==k?'x':(cells[q]===k&&k==='a'?'x':k)","cells[q]=cells[q]&&cells[q]!==k?'x':(cells[q]===k&&k==='a'&&s.mode!=='g'?'x':k)")
rep("if(s.mode==='f')put(o+2*x,2*z,'a')","if(s.mode==='f'||s.mode==='g')put(o+2*x,2*z,'a')")
rep('aria-controls="p-towers">Towers</button>','aria-controls="p-towers">Towers</button><button role="tab" id="tab-bp" aria-controls="p-bp">Blueprint</button>')
html=html.replace("['towers','star','setup']","['towers','bp','star','setup']")
rep(";try{localStorage.setItem('towerPlannerTab',tab)}",";try{localStorage.setItem('towerPlannerTab',tab)}") if 0 else None
rep("$('tab-'+k).setAttribute('aria-selected',String(k===tab))}","$('tab-'+k).setAttribute('aria-selected',String(k===tab))}if(tab==='bp'&&render.L)drawBp(render.L);")
rep(" drawStar();drawNeed();drawWiring();\n"," drawStar();drawNeed();drawWiring();if(tab==='bp')drawBp(L);\n")
rep("st.tw=DEF_TW.map((c,i)=>st.tw?.[i]||clone(c));","if(old<7){st.s.mode='g';st.s.gap=4}st.tw=DEF_TW.map((c,i)=>st.tw?.[i]||clone(c));st.tw.forEach((w,i)=>{w.at??=[POS[i][0],42,POS[i][1]];if(i===0)w.af=5});")
rep("$('undo').disabled=true;\n","""$('ly').addEventListener('input',e=>{ly=+e.target.value;drawBp(render.L)});
for(const [id,d] of [['lyD',-1],['lyU',1]])$(id).addEventListener('click',()=>{ly+=d;drawBp(render.L)});
$('rot').addEventListener('click',()=>{rot=(rot+1)%4;drawBp(render.L)});
$('bpA').addEventListener('change',e=>{const k=e.target.dataset.bp;if(k){push();st.s.bp={...st.s.bp,[k]:e.target.checked?1:0};st.s.mode='g';changed();$('bp_'+k).focus()}});
$('plan').addEventListener('click',e=>{const c=e.target.dataset.c;if(c){cell=cell===c?null:c;drawBp(render.L)}});
$('spots').addEventListener('click',e=>{const p=e.target.dataset.p;if(!p)return;const [x,z]=p.split(',').map(Number),i=st.tw.slice(0,st.s.towers).findIndex(w=>w.at&&w.at[0]===x&&w.at[2]===z);
 if(i>=0){mv=mv===i||i===0?null:i;drawBp(render.L)}else if(mv!=null){push();st.tw[mv].at=[x,42,z];mv=null;changed()}});
new ResizeObserver(()=>{if(tab==='bp'&&render.L)drawBp(render.L)}).observe($('isoW'));
$('undo').disabled=true;
""")
bpsec='''
<main id="p-bp" role="tabpanel" aria-labelledby="tab-bp" hidden><div class="band">
<div class="mt" id="bpS"></div>
<div class="bpg">
<div><div class="lyr"><button id="lyD" aria-label="One layer down">Down</button><label>Layer <span class="row"><input type="range" id="ly" min="41" max="58"><output id="lyO"></output></span></label><button id="lyU" aria-label="One layer up">Up</button></div>
<p id="lyT" role="status"></p><div id="plan"></div><p class="note" id="cellT" role="status"></p>
<div class="leg"><span><i class="sw" style="background:var(--w-t)"></i>Trunk cable, with tower number</span><span><i class="sw" style="background:var(--w-i)"></i>ME Interface</span><span><i class="sw" style="background:var(--w-a)"></i>Molecular Assembler</span><span><i class="sw" style="background:var(--w-a);display:grid;place-items:center"><i style="width:6px;height:6px;border-radius:3px;background:var(--pan)"></i></i>Already placed</span><span><i class="sw" style="background:var(--w-w)"></i>Tunnel cable, y58</span></div></div>
<div><div id="isoW"><canvas id="iso" role="img" aria-label="3D view of the towers up to the chosen layer" style="width:100%;display:block"></canvas></div><button id="rot">Turn the view</button></div>
</div>
<div class="two" style="margin-top:34px"><div><h2>Which sides get an assembler</h2><div class="ctl" id="bpA"></div></div>
<div><h2>Where the towers stand</h2><div class="spots" id="spots"></div><p class="note" id="spotT" role="status"></p></div></div>
<h2 style="margin-top:34px">Order to build it in</h2><ol class="tips" id="bpO"></ol>
<h2 style="margin-top:34px">What the rest costs</h2><p class="note">Raw items for the interfaces and assemblers you haven't placed yet, against your ME.</p>
<div class="scroll"><table id="bpC"><thead><tr><th>Item</th><th class="n">Needed</th><th class="n">In your ME</th><th class="n">Short</th></tr></thead><tbody></tbody></table></div>
</div></main>
'''
rep('\n<main id="p-star"',bpsec+'\n<main id="p-star"')
rep("section.sp[hidden]{display:none}\n","""section.sp[hidden]{display:none}
#p-bp{--w-w:light-dark(#d69224,#dea03c)}
.bpg{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:28px;align-items:start}@media(max-width:860px){.bpg{grid-template-columns:minmax(0,1fr)}}
.lyr{display:flex;gap:10px;align-items:end}.lyr label{flex:1;font-size:14px;font-weight:600}#lyT{margin:12px 0}
#plan{max-width:560px}#plan svg{display:block;width:100%;height:auto}#plan text{font:600 5.4px Inter,sans-serif;fill:var(--mut)}#plan rect{cursor:pointer}
.spots{display:grid;grid-template-columns:34px repeat(7,minmax(0,1fr));gap:3px;max-width:480px}.spots i{font:500 13px Inter,sans-serif;color:var(--mut);text-align:center;align-self:center}
.spots button{padding:0;min-height:36px;background:none}.spots .on{background:#6a3fd6;color:#fff;border-color:#6a3fd6}.spots .on[aria-pressed=true]{outline:3px solid var(--q);outline-offset:1px}.spots .dig{border:2px dashed var(--mut)}.spots .no{background:color-mix(in srgb,var(--warn) 34%,transparent)}
@media(max-width:620px){.spots i{font-size:11px}}
""")
open('/home/user/planner/index.html','w').write(html);print(len(html))
