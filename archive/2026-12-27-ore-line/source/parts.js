/* close-up of a jam */
$('close').innerHTML=`
<rect x="16" y="24" width="528" height="252" rx="18" fill="var(--bg)"/>
<path d="M96 96H400" stroke="${ORE.copper[1]}" stroke-width="22" stroke-linecap="round"/>
<circle cx="96" cy="96" r="40" fill="var(--tile)" stroke="var(--ink)" stroke-width="10"/><circle cx="96" cy="96" r="22" fill="${ORE.iron[1]}"/>
<rect x="386" y="56" width="104" height="148" rx="12" fill="var(--tile)" stroke="var(--red)" stroke-width="8"/>
<rect x="394" y="118" width="88" height="78" rx="4" fill="${ORE.iron[1]}"/><path d="M386 70h104" stroke="var(--ink)" stroke-width="2" stroke-dasharray="6 5"/>
<text x="438" y="164" text-anchor="middle" font-size="20" font-weight="800" fill="#fff">60 mB</text>
<text x="438" y="232" text-anchor="middle" font-size="16" font-weight="800" fill="var(--ink)">Sieve</text><text x="438" y="254" text-anchor="middle" font-size="15" fill="var(--mute)">needs 100 mB of iron</text>
<text x="96" y="164" text-anchor="middle" font-size="16" font-weight="800" fill="var(--ink)">Station</text><text x="106" y="186" text-anchor="middle" font-size="15" fill="var(--mute)">holds the last iron</text>
<text x="254" y="72" text-anchor="middle" font-size="16" font-weight="800" fill="var(--ink)">Pipe full of copper</text><text x="254" y="134" text-anchor="middle" font-size="15" fill="var(--mute)">the sieve refuses it,</text><text x="254" y="154" text-anchor="middle" font-size="15" fill="var(--mute)">the iron can't pass it</text>`;

/* spare station A from the side, looking north */
(()=>{const U=44,SX=x=>(x-203.5)*U+58,SY=y=>(72.6-y)*U+30;
  const blk=(x,y,f,s='var(--ink)',w=2.5,r=6)=>`<rect x="${SX(x)-U/2+3}" y="${SY(y)-U/2+3}" width="${U-6}" height="${U-6}" rx="${r}" fill="${f}" stroke="${s}" stroke-width="${w}"/>`;
  const line=(pts,c,w,d='')=>`<path d="${pts.map((p,i)=>(i?'L':'M')+SX(p[0])+' '+SY(p[1])).join('')}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linejoin="round" stroke-linecap="round" ${d}/>`;
  const t=(x,y,s,a='start',c='var(--ink)',w=600,z=14)=>`<text style="paint-order:stroke;stroke:var(--bg);stroke-width:7;stroke-linejoin:round" x="${x}" y="${y}" text-anchor="${a}" font-size="${z}" font-weight="${w}" fill="${c}">${s}</text>`;
  let h='';
  for(const y of [71,70,69,67,64,63,60])h+=`<path d="M46 ${SY(y)}H${SX(212.5)}" stroke="var(--rule)" stroke-width="1"/>`+t(6,SY(y)+5,'y'+y,'start','var(--mute)',400,13);
  for(const x of [204,205,206,207,208,209,210,211,212])h+=t(SX(x),SY(59.25)+8,x,'middle','var(--mute)',400,13);
  // what stands there already
  h+=line([[207.6,72],[212.5,72]],'var(--pipe)',9);
  for(const x of [208,209,210,212])h+=blk(x,71,'var(--tile)','var(--pipe)');
  h+=blk(207,67,'var(--tile)','var(--pipe)',2.5,19);
  h+=line([[212.5,70],[207,70],[207,69],[212.5,69]],'var(--band)',22);
  h+=line([[206,62.4],[206,60],[212.5,60]],'var(--pipe)',9);
  h+=blk(207,64,'#e2c98a','none',0,4)+t(SX(207)+26,SY(64)+5,'sand duct','start','var(--mute)',400,13);
  h+=t(SX(209.3),SY(60)-10,'dust to the ME','start','var(--mute)',400,13);
  // new
  h+=line([[206.4,69],[205,69],[205,67.8]],'var(--blue)',28)+line([[207,69],[205,69],[205,67.6]],'var(--band)',20);
  h+=line([[210,70.5],[210,70],[207,70],[207,69],[205,69],[205,67.6]],ORE.iron[1],5);
  h+=line([[204.5,67],[204,67],[204,64],[205.4,64]],'var(--blue)',9);
  h+=line([[205.6,67],[206.45,67]],'var(--red)',4,'stroke-dasharray="2 7"');
  h+=line([[206,63.4],[206,62.6]],'var(--blue)',9);
  h+=blk(205,67,'var(--tile)','var(--blue)',5,19)+blk(205,66,'#d9601f','none',0,5)+blk(206,64,'var(--tile)','var(--blue)',5);
  for(const [x,y] of [[205,67],[206,64]])h+=t(SX(x),SY(y)+6,'A','middle','var(--ink)',800,17).replace(/style="[^"]*" /,'');
  h+=t(SX(205)+24,SY(66)+5,'magma','start','var(--ink)',600,13)+t(SX(207.4),SY(71)+5,'Layer 1, washers','end')+t(SX(212.5),SY(68.3)+5,'ring','end','var(--mute)',600,13)+t(SX(207.7),SY(67)+5,'Layer 2, stations')+t(SX(212.5),SY(64)+5,'Layer 3, sieves','end')+t(SX(210),SY(72)-10,'ore from the chest','middle','var(--mute)',400,13);
  $('side').innerHTML=h})();

const bar=(n,sub,v,max,c,label)=>{const p=v/max*100,inn=p>70;return `<div class="row"><div><b>${n}</b>${sub?`<small>${sub}</small>`:''}</div><div class="track"><i style="width:${p}%;${c?'background:'+c:''}"></i><span class="val${inn?' on':''}" style="${inn?`right:${100-p}%`:`left:${p}%`}">${label||fmt(v)}</span></div></div>`};
$('layers').innerHTML=bar('Sand today','both macerators stand still',0,21736,'var(--red)','0')+bar('Sand, both macerators on','about 11,000 sand an hour',3700,21736,'var(--red)','3,700')+bar('16 stations','75 ticks an ore',15360,21736)+bar('16 sieves','60 ticks an ore',19200,21736)+bar('16 washers','53 ticks an ore',21736,21736);
$('ores').innerHTML=bar('Iron','4 columns that work',3840,15360)+bar('IC2 copper, tin, aluminum','share the same 4 columns',3840,15360)+bar('Gold','3 columns',2880,15360)+bar('Silver','2 columns, both blocked',0,15360,0,'0')+bar('Galacticraft copper','its only washer is off',0,15360,0,'0')+bar('Thermal copper, tin, aluminum','no filter and no pattern',0,15360,0,'0');
$('ringat').innerHTML='<thead><tr><th>Height</th><th>Where</th><th>Conduits</th></tr></thead><tbody>'+RINGAT.map(r=>`<tr><td>${r[0]}</td><td>${r[1]}</td><td>${r[2]}</td></tr>`).join('')+'<tr><td><b>All together</b></td><td></td><td><b>'+RINGAT.reduce((a,r)=>a+r[2],0)+'</b></td></tr></tbody>';
$('todo').innerHTML=TODO.map(([t,b])=>`<li><div><h3>${t}</h3>${b}</div></li>`).join('');
$('ringdo').innerHTML=RINGDO.map(b=>`<li><div>${b}</div></li>`).join('');
$('kit').innerHTML=KIT.map(r=>`<tr>${r.map((c,i)=>i?`<td data-l="${KH[i]}">${c}</td>`:`<th scope="row">${c}</th>`).join('')}</tr>`).join('');
$('kit').insertAdjacentHTML('beforebegin',`<thead><tr>${KH.map(x=>`<th>${x}</th>`).join('')}</tr></thead>`);
drawMap();solve();restart();setPlay(playing);requestAnimationFrame(frame);
