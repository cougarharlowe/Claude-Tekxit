from check import *
import doors as DR
DO=pickle.load(open("doors.pkl","rb"))
for nm in ("Crucible","Echo Vault"):
    p=[q for q in Q["placed"] if q["name"]==nm][0]; b=Lib(p["n"]); d=DO[p["n"]]
    print(nm,p["q"],p["y"],b.fl,"lads",sorted(d["lad"])[:20])
    i,j,l=p["y"]-Y0,p["z"]-Z0,p["x"]-X0
    assert p["q"]==0
    for h,z,x in sorted(d["lad"]):
        print((h,z,x),"V",pal[V[h+i,z+j,x+l]],"seen",bool(seen[h+i,z+j,x+l]),"stand",bool(stand[h+i,z+j,x+l]))
    h,z,x=max(d["lad"]); 
    print("above", [ (dh, pal[V[h+dh+i,z+j,x+l]], bool(S[h+dh+i,z+j,x+l]), bool(stand[h+dh+i,z+j,x+l]), bool(seen[h+dh+i,z+j,x+l])) for dh in (1,2,3)])
    print("doors",d["doors"][:3])
