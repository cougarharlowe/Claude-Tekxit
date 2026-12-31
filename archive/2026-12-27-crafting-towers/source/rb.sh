cd /home/user/work && python3 build14.py && python3 - <<'P'
h=open('/home/user/planner/index.html').read()
k="$('undo').disabled=true;\n";assert h.count(k)==1
open('/tmp/idx-test.html','w').write(h.replace(k,k+"window.__t={get st(){return st},grp,geo,layout,have,DX,waits,get L(){return render.L}};\n"))
P
