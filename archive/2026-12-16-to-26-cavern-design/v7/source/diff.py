import pickle,numpy as np
from collections import Counter
a=pickle.load(open('../v6/design.pkl','rb')); b=pickle.load(open('design.pkl','rb')); A=np.load('../v6/design.npz'); B=np.load('design.npz')
m=(A['V']!=B['V']); print('changed',int(m.sum())); c=Counter()
for p,q in zip(A['P'][m],B['P'][m]): c[(a['plans'][p] if p else None, b['plans'][q] if q else None)]+=1
print(c.most_common(40)); print('moved to another plan, same block', int(((A['P']!=B['P'])&~m).sum()))
