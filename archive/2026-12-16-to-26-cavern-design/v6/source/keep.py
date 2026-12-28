"""Which polished basalt already lying in the cavern is exactly where version 6 wants polished basalt."""
import pickle, csv, os, numpy as np
from base import *
Q=pickle.load(open('design.pkl','rb')); Z=np.load('design.npz'); V,P=Z['V'],Z['P']; pal=Q['pal']; info=Q['info']
ks=[i for i,k in enumerate(pal) if i and tuple(info[k][:2])==('quark:basalt',1)]
m=basalt&np.isin(V,ks); print('all basalt', int(basalt.sum()), 'keep', int(m.sum()))
for i in np.unique(np.nonzero(basalt)[0]):
    if basalt[i].sum()>20: print('y',i+Y0,'laid',int(basalt[i].sum()),'keep',int(m[i].sum()),'plan wants another block',int((basalt[i]&(V[i]>0)&~m[i]).sum()),'nothing planned',int((basalt[i]&(V[i]==0)).sum()))
os.makedirs('/home/user/cavern/v6/out6',exist_ok=True)
with open('out6/basalt-keep.csv','w',newline='') as f:
    w=csv.writer(f); w.writerow(['x','y','z','plan'])
    for i,j,l in np.argwhere(m): w.writerow([l+X0,i+Y0,j+Z0,'cav6-'+Q['plans'][P[i,j,l]]])
S=Q['stats']
for f in (1,2,3,4,5): print(f,S[f]['n_plots'],S[f]['plot_sizes'],S[f]['total'],{k:S[f][k] for k in('plots','paths','garden','buildings','trees','balconies','pods','gates')})
t={k:sum(S[f][k] for f in (1,2,3,4,5)) for k in ('n_plots','plots','paths','garden','buildings','total','trees','balconies','pods','gates')}; print(t, t['garden']/t['total'])
print({k:len(v) for k,v in Q['flights'].items()})
