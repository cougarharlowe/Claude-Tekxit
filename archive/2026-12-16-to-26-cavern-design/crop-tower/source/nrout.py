import csv,os
exec(open('nr.py').read().split("if __name__")[0])
needs=dv&(YY<77)
pwk=poolwall&~dv; opened=poolwall&dv
G=A&~curve&~poolrim&~pwk&~soil2
up=lambda m,k=1:np.concatenate([m[k:],np.zeros_like(m[:k])])
ow=wat&~pw; leak=(up(ow)|np.roll(ow,1,1)|np.roll(ow,-1,1)|np.roll(ow,1,2)|np.roll(ow,-1,2))&G
wire=up(mask(lambda n,m:n=='minecraft:redstone_wire'))&G
tor=lambda b:mask(lambda n,m:n=='minecraft:torch' and m==b)
tc=(up(tor(5))|up(tor(0))|np.roll(tor(1),-1,2)|np.roll(tor(2),1,2)|np.roll(tor(3),-1,1)|np.roll(tor(4),1,1))&G
go=G&~leak&~wire
old={tuple(map(int,r[:3])) for r in csv.reader(open('clear-now.csv')) if r[0].lstrip('-').isdigit()}
OUT='show/norock'; os.makedirs(OUT,exist_ok=True)
xyz=lambda a:(int(a[2]+WO[0]),int(a[0]+WO[1]),int(a[1]+WO[2]))
srt=lambda m:sorted(np.argwhere(m).tolist(),key=lambda t:(-t[0],t[1],t[2]))
# lone gravel/sand sitting on something that goes falls: listed too, top first
with open(OUT+'/crop-tower-clear-2.csv','w',newline='') as g:
    w=csv.writer(g); w.writerow(['x','y','z','block','meta','in_first_list','within_3_of_water','torch_on_it','deck_y44']); k=Counter()
    for a in srt(go):
        a=tuple(a); f=(int(xyz(a) in old),int(near[a]),int(tc[a]),int(a[0]+WO[1]==44)); w.writerow([*xyz(a),*u(a),*f]); k['all']+=1
        for n,v in zip(('old','water','torch','deck'),f): k[n]+=v
with open(OUT+'/crop-tower-keep.csv','w',newline='') as g:
    w=csv.writer(g); w.writerow(['x','y','z','block','meta','why'])
    for n,m in (('curved cavern wall',curve),('reactor pool: rock within 3 of its water',poolrim&~curve),('reactor pool room wall',pwk&~curve&~poolrim),('farm soil (dirt), not rock',soil2)):
        print(n,m.sum()); [w.writerow([*xyz(a),*u(tuple(a)),n]) for a in srt(m)]
with open(OUT+'/crop-tower-by-hand.csv','w',newline='') as g:
    w=csv.writer(g); w.writerow(['x','y','z','block','meta','what'])
    for n,m in (('touches the water ring at 273-275,71,281-283: dig and put cobblestone back in the same job',leak),('redstone wire lies on it: leave',wire)):
        print(n,m.sum()); [w.writerow([*xyz(a),*u(tuple(a)),n]) for a in srt(m)]
print(k,'old list cells that stay now',len(old)-k['old'],'placed-check',Counter(u(tuple(a))[0] for a in np.argwhere(go)).most_common(40))
print('fall above', [xyz(a) for a in np.argwhere(up(mask(lambda n,m:n in('minecraft:gravel','minecraft:sand')))&go&~up(go))][:10])
