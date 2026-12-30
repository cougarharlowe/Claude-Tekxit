"""python3 dbg.py module:fn h x0 x1 z0 z1 : map of one height: o = can be walked to, # = block, . = free but not reached"""
import sys
from gcheck import *
f, h, x0, x1, z0, z1 = sys.argv[1], *map(int, sys.argv[2:7])
R = load(f); R = R[0] if isinstance(R, tuple) else R
import io, contextlib
with contextlib.redirect_stdout(io.StringIO()): report(R)
S = {(x, z, float(y)) for x, z, y in R.seen}
print("     " + "".join(str(abs(x) % 10) for x in range(x0, x1 + 1)))
for z in range(z0, z1 + 1):
    print(f"{z:4d} " + "".join("o" if any((x, z, h + d) in S for d in (0, .5)) else "#" if R.get(x, h, z) or (x, h, z) in R.mach else "_" if R.get(x, h - 1, z) else "." for x in range(x0, x1 + 1)))
