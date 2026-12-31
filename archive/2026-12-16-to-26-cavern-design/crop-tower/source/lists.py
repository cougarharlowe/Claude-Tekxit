"""crops.csv, metal-under.csv, deck-changes.csv for the crop tower rework."""
import csv,sys,pickle,numpy as np
D=sys.argv[1]; X0,Z0,Y0=26,76,10
Q=pickle.load(open('design.pkl','rb')); V=np.load('design.npz')['V']; q=pickle.load(open('../../v7b/design.pkl','rb')); v=np.load('../../v7b/design.npz')['V']
N={'melon':'Melon','pump':'Pumpkin','reed':'Sugar cane','wheat':'Wheat','blue':'Blue flower','coff':'Coffee','dand':'Dandelion','hops':'Hops','par':'Breeding parent (any seed)','redw':'Redwheat','rose':'Rose','veno':'Venomilia','arg':'Argentum (silver)','aur':'Aurelia (gold)','ferru':'Ferru (iron)','mala':'Malachite (copper)','nwart':'Nether wart','plum':'Plumbilia (lead)','stan':'Stannum (tin)','twart':'Terra wart'}
P=Q['pal']; p=q['pal']; c=0
with open(D+'/crops.csv','w',newline='') as fh:
    w=csv.writer(fh); w.writerow(['x','y','z','crop'])
    for i,k in enumerate(P):
        if k=='sticks' or k.startswith('c_'):
            for y,z,x in np.argwhere(V==i): w.writerow([x+X0,y+Y0,z+Z0,'Empty crossing sticks' if k=='sticks' else N[k[2:]]]); c+=1
print('crops',c)
with open(D+'/deck-changes.csv','w',newline='') as fh:
    w=csv.writer(fh); w.writerow(['floor','x','y','z','version 7','with crop tower'])
    for f,y in ((1,53),(2,44)):
        a=np.array(p,object)[v[y-Y0]]; b=np.array(P,object)[V[y-Y0]]; m=np.argwhere(a!=b); print('floor',f,len(m))
        for z,x in m: w.writerow([f,x+X0,y,z+Z0,a[z,x],b[z,x]])
