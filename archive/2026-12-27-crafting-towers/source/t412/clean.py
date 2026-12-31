import json,re,collections
d=json.load(open('final_mine.json')); F={int(k):v for k,v in d['F'].items()}; P=d['P']
defp=json.load(open('defp.json')); names={p['n']:p for p in defp}
A={**{str(k):v for k,v in F.items()},**P}
print('pyro:',[(k,v['n']) for k,v in A.items() if re.search('Pyrotheum Dust|Petrotheum Dust',v['rec']) and v['rec'].count('+')<=1])
print('nugget:',[(k,v['n']) for k,v in A.items() if re.match(r'^9 .*(Nugget|Shard|Tiny)',v['rec'])])
# loops
prod=collections.defaultdict(list)
for k,v in A.items(): prod[v['n']].append(k)
def ings(r): return [re.sub(r'^\d+ ','',x) for x in r.split(' + ')]
for k,v in A.items():
    I=ings(v['rec'])
    for i in I:
        for j in prod.get(i,[]):
            if v['n'] in ings(A[j]['rec']) and k<j: print('LOOP',k,v['n'],'<=',v['rec'],'||',j,A[j]['n'],'<=',A[j]['rec'])
        if i in names and v['n'].lower() in names[i]['note'].lower() and len(I)==1: print('T13LOOP?',k,v['n'],'<=',v['rec'],'||',i,names[i]['note'])
c=collections.Counter(v['n'] for v in A.values())
print('DUPNAMES',[(n,[ (k,A[k]['id']) for k in prod[n]]) for n,x in c.items() if x>1])
print('INPLANNER',[(k,v['n'],v['id'],v['rec'][:50],names[v['n']]['note'][:50],names[v['n']]['in13']) for k,v in A.items() if v['n'] in names])
print('SINGLE',[(k,v['n'],v['rec'],v['k']) for k,v in A.items() if '+' not in v['rec'] and re.match('^1 ',v['rec'])])
