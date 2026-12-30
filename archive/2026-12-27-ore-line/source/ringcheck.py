from collections import deque
old=set()
for z,xs in {299:[207,208,209,210,212,214,215,216,217],300:[208,209,210,212,214,215,216],301:[207,208,209,210,212,214,215,216,217],304:[207,208,216,217],307:[207,208,209,210,212,214,215,216,217],308:[208,209,210,212,214,215,216,217],309:[207,208,209,210,212,214,215,217]}.items():
    for x in xs: old.add((x,70,z))
st=[(x,z) for z in(299,309) for x in(207,209,212,215,217)]+[(x,z) for x in(207,217) for z in(301,304,307)]
for x,z in st: old|={(x,69,z),(x,68,z)}
print('old',len(old),'stations',len(st))
ring={(x,70,z) for z in(301,307) for x in range(207,218)}|{(x,69,z) for z in(299,309) for x in range(207,218)}|{(x,69,z) for x in(207,217) for z in range(300,309)}|{(x,70,304) for x in(207,208,216,217)}|{(x,68,z) for x,z in st}
arms=set()
for x,m,z in((205,206,300),(219,218,300),(205,206,308),(219,218,308)): arms|={(x,68,z),(x,69,z),(m,69,z)}
priv=set()
for x,o,z in((205,204,300),(219,220,300),(205,204,308),(219,220,308)):
    priv|={(o,y,z) for y in(67,66,65,64)}|{(x,64,z)}
def comps(s):
    s=set(s);n=[]
    while s:
        q=deque([s.pop()]);c=1
        while q:
            x,y,z=q.popleft()
            for d in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
                p=(x+d[0],y+d[1],z+d[2])
                if p in s: s.remove(p);q.append(p);c+=1
        n.append(c)
    return n
print('ring',len(ring),comps(ring),'+arms',len(ring|arms),comps(ring|arms),'all',len(ring|arms|priv),comps(ring|arms|priv))
print('swap',len(ring&old),'on air',len(ring-old),'old unused',len(old-ring))
wash=[(x,70,z) for z in(301,307) for x in(208,209,210,212,214,215,216)]+[(208,70,304),(216,70,304)]
print('washers on ring',all(w in ring for w in wash),len(wash))
