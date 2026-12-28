"""Generate the browsing index and readable copies of the guides, using Python Markdown."""
from pathlib import Path
import markdown,html,csv
D=Path(__file__).resolve().parents[1]
head="""<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Tekxit · Schematic library</title>
<style>
:root{color-scheme:dark;--a:#98eee7;--b:#f4b965}*{box-sizing:border-box}body{background:#101821;color:#edf1f2;font:16px/1.55 system-ui,sans-serif;max-width:1100px;margin:auto;padding:4vw}
p,li{max-width:80ch}h1,h2,h3{line-height:1.18;margin:1.3em 0 .6em}h1{font-size:clamp(30px,5vw,58px);margin-top:14px;letter-spacing:-.035em}h2{font-size:24px}h3{font-size:18px}a{color:var(--a);text-underline-offset:4px}a:hover{color:var(--b)}nav,.links{display:flex;gap:9px 18px;flex-wrap:wrap;margin:1.2em 0}small{letter-spacing:.13em;color:var(--b);font-weight:600}header{display:grid;grid-template-columns:1fr 1fr;gap:30px;align-items:center}img{width:100%;border-radius:12px}.links a,summary{padding:8px 13px;border-radius:8px;background:#203142;text-decoration:none;font-weight:500}details{margin:10px 0}summary{cursor:pointer;color:var(--a)}table{border-collapse:collapse;width:100%;font-size:14px;font-variant-numeric:tabular-nums}td,th{text-align:left;padding:9px 6px;border-bottom:1px solid #35404d;vertical-align:top}th{color:var(--b)}.scroll{overflow:auto}code,pre{background:#202c38;color:#c8e7f4;white-space:pre-wrap;overflow-wrap:anywhere}pre{padding:14px}strong{color:#ffcf85}a,td{overflow-wrap:anywhere} @media(max-width:760px){header{display:block}td,th{min-width:110px}td:first-child{min-width:185px}}
</style><body>"""
def page(f,s):
 f.write_text(head+s.replace('<table>','<div class="scroll"><table>').replace('</table>','</table></div>')+'</body></html>',encoding='utf8')
for s in ['README','Fleet/Continuous-turtles','Reference/Field-guide']:
 name=D/(s+'.md')
 raw=name.read_text(encoding='utf8')
 p='../' if '/' in s else ''
 article=markdown.markdown(raw,extensions=['tables','fenced_code'])
 page(name.with_suffix('.html'),'<nav><a href="'+p+'index.html">← Library</a><a href="'+name.name+'">Markdown</a></nav>'+article)
intro="""<small>TEKXIT &nbsp; / &nbsp; PROJECT BENCH &nbsp; / &nbsp; REVIEW EDITION</small>
<header><div><h1>Cavern library</h1>
<p>36 buildings and 5 patterned decks. Explore the proposals, compare layouts and inspect machinery plans without connecting to Minecraft.</p>
<div class="links"><a href="Views/cavern-atlas.html">Open the atlas →</a><a href="Views/pad-studio.html">Original four</a><a href="README.html">Preview guide</a></div></div>
<a href="Views/Original-concepts.png"><img alt="Arc Foundry, Trident Works, Split Refinery and Seed Vault concept drawings" src="Views/Original-concepts.png"></a></header>
<h2>Planning desk</h2>
<nav><a href="Fleet/Continuous-turtles.html">Turtle operations &amp; recovery</a><a href="Fleet/Recorded-run.txt">Dispatch history</a><a href="Fleet/Map-evidence.txt">Map comparison</a><a href="Reference/Field-guide.html">Machines &amp; ME</a></nav>
<nav><a href="Reference/Equipment.csv">128 equipment zones</a><a href="Reference/Paths.csv">Path coordinates</a><a href="Combined/Materials-per-file.csv">Materials</a><a href="Catalog.csv">Full index</a><a href="Combined/Exhibition.csv">Exhibition lots</a></nav>
<h2>Project Bench plans</h2>
<p>Start with a single native section in a test copy. Anchors are the stored X, Y, Z positions. Sizes use X × Y × Z. Exhibition lots and neutral preview origins are for review only.</p>"""
with (D/'Catalog.csv').open(encoding='utf-8-sig') as f:rows=list(csv.DictReader(f))
def group(title,pattern,opened=False):
 items=[q for q in rows if q['Path'].startswith(pattern)]
 assert items
 out='<details'+(' open' if opened else '')+'><summary>'+title+' · '+str(len(items))+'</summary><table><tr><th>Plan</th><th>Anchor</th><th>Size</th><th>Targets</th></tr>'
 for r in items:
  link=html.escape(r['Path']);name=html.escape(Path(link).stem)
  out+='<tr><td><a href="'+link+'" download>'+name+'</a></td><td>'+', '.join(r['Anchor '+k] for k in 'XYZ')+'</td><td>'+' × '.join(r['Size '+k] for k in 'XYZ')+'</td><td>'+format(int(r['Target blocks']),',')+'</td></tr>'
 return out+'</table></details>'
intro+=group('Individual buildings · Pad Works','Individual/Pad-Works')+group('Individual buildings · Orbital Works','Individual/Orbital-Works')+group('Separate floor patterns','Individual/Floors')
intro+=group('Combined cavern sections','Combined/Project-Bench/cavern-',True)+group('Combined exhibition sections','Combined/Project-Bench/gallery-')
intro+="""<h2>Combined masters</h2><p><strong>Archive use only for the two complete masters.</strong> Both exceed this server’s import volume. Use the native sections above for Project Bench previews. The five-floor cavern preserves the proposed placement of 16 structures. The complete collection adds 20 models in a separate display area.</p>"""
intro+=group('Schematica files','Combined/Masters',True)
intro+='<nav><a href="Views/orbital-works.html">Earlier 24 designs</a><a href="Views/pad-works-original.html">First floor viewer</a><a href="SHA256SUMS.txt">Verification list</a></nav>'
page(D/'index.html',intro)

