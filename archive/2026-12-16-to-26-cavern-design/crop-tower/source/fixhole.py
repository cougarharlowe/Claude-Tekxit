"""Runs after crop.py. The old round stair is gone, so its leftover opening in floor 2 closes: every floor 2 cell of that plan becomes plot basalt."""
import pickle,numpy as np
Q=pickle.load(open('design.pkl','rb'));Z=dict(np.load('design.npz'));V,P=Z['V'],Z['P'];pl=Q['plans'];i=pl.index('kept-v4-bio-spiral')
m=P[34]==i; print('cells',int(m.sum()),{Q['pal'][k]:int((V[34][m]==k).sum()) for k in np.unique(V[34][m])},'other levels',[y+10 for y in range(P.shape[0]) if y not in(34,) and (P[y]==i).any()])
V[34][m]=Q['pal'].index('basalt');P[34][m]=pl.index('floor-2-1-plots')
Q['meta']['kept-v4-bio-spiral']['title']='Round court on floor 3, below the crop tower'
np.savez_compressed('design.npz',**Z);pickle.dump(Q,open('design.pkl','wb'))
