import pickle
from check import *
DO=pickle.load(open("doors.pkl","rb"))
def tr(p,b,q):
    h,z,x=q; zs,xs=b.a.shape[1:]
    for _ in range(p["q"]%4): z,x,zs,xs=x,zs-1-z,xs,zs
    return h,z,x
for p in Q["placed"]:
    if p["slug"][0]=="#": continue
    if p["name"] not in("Crucible","Event Horizon","Echo Vault"): continue
    b=Lib(p["n"] or p["slug"]); d=DO[p["n"] or p["slug"]]; a=b.turned(p["q"]); s=solid_of(b,a).copy()
    for q in d["cuts"]: s[tr(p,b,q)]=False
    for q in d["adds"]:
        h,z,x=tr(p,b,q)
        if 0<=h<s.shape[0] and 0<=z<s.shape[1] and 0<=x<s.shape[2]: s[h,z,x]=True
    for q in d["lad"]:
        h,z,x=tr(p,b,q)
        if 0<=h<s.shape[0]: s[h,z,x]=False
    H,Zs,Xs=s.shape;i,j,l=p["y"]-Y0,p["z"]-Z0,p["x"]-X0
    g=S[i:i+H,j:j+Zs,l:l+Xs]; vol=columns(solid_of(b,a))
    e1=g&~s&vol; e2=~g&s
    print(p["name"],"extra solid",int(e1.sum()),"missing solid",int(e2.sum()))
    for nm,e in(("extra",e1),("missing",e2)):
        for h,z,x in np.argwhere(e)[::max(1,e.sum()//4)][:4]:
            print("   ",nm,(x+p["x"],h+p["y"],z+p["z"]),info.get(pal[V[h+i,z+j,x+l]],pal[V[h+i,z+j,x+l]]),W.name[W.ID[h+p["y"],z+p["z"],x+p["x"]]],bool(keep[h+i,z+j,x+l]),bool(near_water[h+i,z+j,x+l]), "torch" if torch[h+i,z+j,x+l] else "")
    # doors facing outside: is there ground?
    un=stand[i:i+H,j:j+Zs,l:l+Xs]&~seen[i:i+H,j:j+Zs,l:l+Xs]&vol
    print("   unreached by level",{int(h+p["y"]):int(un[h].sum()) for h in range(H) if un[h].sum()>10}, 'fl',b.fl,'doors',[(int(q[0]+p["y"]),) for q in d["doors"]][:12],'lad levels',sorted({(tr(p,b,q)[2]+p["x"],tr(p,b,q)[1]+p["z"]) for q in d["lad"]})[:6])
