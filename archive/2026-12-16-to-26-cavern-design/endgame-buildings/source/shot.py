"""python3 shot.py module:function cam[,cam] [spp] [width]  -> /tmp/g-<slug>-<cam>.jpg"""
import sys, time, os
from gcheck import *
import scene; scene.HERE = "/home/user/cavern/grand"
from scene import Scene
f, cams = sys.argv[1], sys.argv[2].split(","); spp = int(sys.argv[3]) if len(sys.argv) > 3 else 20; W = int(sys.argv[4]) if len(sys.argv) > 4 else 1000
t = time.time(); R = load(f); print("built", round(time.time() - t, 1), "s"); report(R)
for n in cams:
    c = next(q for q in R.cams if q["n"] == n); t = time.time(); s = Scene(R, hide=c.get("hide"), pipes=False)
    s.render(f"/tmp/g-{R.slug[:4]}-{n}.jpg", c["pos"], c["at"], (W, int(W * c.get("asp", .634))), spp, c.get("fov", 45), c.get("ex", 1.2), c.get("env", .6), c.get("sun", .6), tag=R.slug + n); print(n, round(time.time() - t, 1), "s", flush=True)
