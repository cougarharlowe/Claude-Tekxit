"""plans/marble-split.csv: dent and panel per plan. python3 msplit.py out.csv"""
import csv, sys
import numpy as np
import marble as M
mar, dent, V, P, Q = M.split(); rows = []
for i, n in enumerate(Q["plans"]):
    if not i: continue
    m = int((mar & (P == i)).sum()); d = int((dent & (P == i)).sum())
    if m: rows.append(("cav7-" + n, Q["meta"][n]["floor"], m, d, m - d))
rows.sort(key=lambda r: (r[1], r[0]))
with open(sys.argv[1], "w", newline="") as fh:
    w = csv.writer(fh); w.writerow(["plan", "floor", "marble", "dent", "panel"]); w.writerows(rows); w.writerow(["total", "", sum(r[2] for r in rows), sum(r[3] for r in rows), sum(r[4] for r in rows)])
print(rows[:2], sum(r[2] for r in rows), sum(r[3] for r in rows), sum(r[4] for r in rows))
