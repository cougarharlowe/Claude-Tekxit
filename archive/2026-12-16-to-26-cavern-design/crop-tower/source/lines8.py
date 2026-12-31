"""Runs after fixhole.py: puts the machines thread's joined lines (Dec 30) into the crop tower and grassoline plans."""
import csv,pickle,numpy as np
from collections import Counter
X0,Y0,Z0=26,10,76
Q=pickle.load(open('design.pkl','rb'));Z=dict(np.load('design.npz'));V,P,F=Z['V'],Z['P'],Z['F'];pal,info,pl=Q['pal'],Q['info'],Q['plans']
NEW={'fluid2':('thermaldynamics:duct_16',2,(70,140,200),0,'Hardened fluiduct'),'etank':('enderstorage:ender_storage',1,(60,110,150),0,'Ender tank'),'euprod':('energyconverters:energy_producer_eu',0,(206,150,70),0,'Energy converter, EU producer')}
for k,v in NEW.items():
    if k not in pal: pal.append(k); info[k]=v
K={('thermaldynamics:duct_16','2'):'fluid2',('enderstorage:ender_storage','1'):'etank',('energyconverters:energy_producer_eu','0'):'euprod',('thermaldynamics:duct_0','4'):'flux',('thermaldynamics:duct_32','0'):'itemd',('appliedenergistics2:cable_bus','0'):'me',('ic2:blockcable','0'):'lv'}
light=next(p for p in pal[1:] if info[p][0]=='minecraft:sea_lantern' or 'glowstone_solid' in info[p][0])
wp=lambda x,y,z:V[y-Y0,z-Z0,x-X0]
panel=pal[V[45-Y0,276-Z0,280-X0]]; lamp=pal[V[47-Y0,276-Z0,280-X0]]; print('panel',panel,info[panel],'lamp',lamp,info[lamp])
st=Counter(); bad=[]
for r in csv.DictReader(open('/mnt/project-files/tekxit-update/cavern-machines/crop-tower-lines/cells-to-change.csv')):
    x,y,z=(int(r[a]) for a in 'xyz'); c=(y-Y0,z-Z0,x-X0); old=pal[V[c]] if V[c] else 'open'; op=pl[P[c]] if P[c] else ''
    if (old=='open')!=(r['in_plan_now']=='open') or (r['plan'] and 'cav7-'+op!=r['plan']): bad.append((x,y,z,old,op,r['in_plan_now'],r['plan']))
    mach='crop-tower-5-machines' if z<=262 else 'grassoline-2-machines'
    if r['block']=='open' or r['block'].startswith('projectred'): n,p=None,None
    elif 'cabinet' in r['line'] or 'cabinet' in r['what']: n,p=panel,'grassoline-1-racks'
    elif 'glowstone' in r['block']: n,p=lamp,'grassoline-1-racks'
    else: n,p=K[r['block'],r['meta']],mach
    st[old,n]+=1
    V[c]=pal.index(n) if n else 0; P[c]=pl.index(p) if p else 0; F[c]=0
print('mismatch',bad); print(st)
np.savez_compressed('design.npz',**Z);pickle.dump(Q,open('design.pkl','wb'))
