import json,glob,collections as C
c=C.Counter();m=C.Counter();pads={}
for f in sorted(glob.glob('/tmp/rv/cavern-design/plans/*.json')):
    d=json.load(open(f));n=d['name'][7:]
    for q in d['cells']:
        x,y,z=q[:3];k=d['palette'][q[3]]['key']
        if 210<=x<=242 and 28<=y<=70 and 158<=z<=192:c[n]+=1
        if x>340 and 40<=y: m[n]+=1
        if k=='mstair':m['mstair '+n]+=1
print('waterfall box',c,sum(c.values()));print(m)
