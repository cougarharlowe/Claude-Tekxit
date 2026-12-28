import json,subprocess,sys
W=json.load(open('world.json')); G=W['groups']; idx={(g['f'],g['l']):i for i,g in enumerate(G)}
def job(shots,out='/tmp/st.json',bg=0x0f1417):
    use=sorted({i for s in shots for i in s['show']}); m={i:k for k,i in enumerate(use)}
    for s in shots: s['show']=[m[i] for i in s['show']]
    json.dump(dict(pal=W['pal'],groups=[G[i]['g'] for i in use],floor=[k for k,i in enumerate(use) if G[i]['l'] in ('plate','walk')],bg=bg,shots=shots),open(out,'w'))
    r=subprocess.run(['node','shot.mjs',out],capture_output=True,text=True); print([l for l in (r.stdout+r.stderr).split('\n') if 'GL Driver' not in l and l])
fl=lambda f:[i for (a,b),i in idx.items() if a==f]
if __name__=='__main__':
    R='/home/user/cavern/ref/'
    f=int(sys.argv[1]); y={1:53,2:44,3:35,4:26,5:17}[f]; r={1:37,2:68,3:99,4:130,5:190}[f]
    job([dict(size=[1500,1000],show=fl(f),pos=[221-r*1.3,y+r*1.7,271+r*2.1],at=[221,y,271],fov=30,lc=[221,y,271],lr=r*1.25,out=R+f's{f}.png')],out=f'/tmp/st{f}.json')
