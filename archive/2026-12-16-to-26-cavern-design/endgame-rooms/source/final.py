"""python3 final.py cams spp [names]  final pictures at 1200x760 into final/ as webp"""
import os, sys, time
from concurrent.futures import ProcessPoolExecutor
os.environ["OMP_NUM_THREADS"] = "2"
from check import ALL, load
from scene import Scene
def one(a):
    f, n, spp = a; R = load(f); c = [q for q in R.cams if q["n"] == n]
    if not c: return
    c = c[0]; s = Scene(R, hide=c.get("hide"))
    im = s.render(f"/home/user/cavern/rooms/final/{R.slug}-{n}.png", c["pos"], c["at"], (1200, 760), spp, c.get("fov", 45), c.get("ex", 1.2), c.get("env", .6), c.get("sun", .6), tag=R.slug + n)
    im.save(f"/home/user/cavern/rooms/final/{R.slug}-{n}.webp", quality=84, method=6); os.remove(f"/home/user/cavern/rooms/final/{R.slug}-{n}.png"); print(R.slug, n, flush=True)
if __name__ == "__main__":
    cams, spp = sys.argv[1].split(","), int(sys.argv[2]); fs = [f for f in ALL if len(sys.argv) < 4 or any(n in f for n in sys.argv[3:])]; t = time.time()
    with ProcessPoolExecutor(2) as p: list(p.map(one, [(f, n, spp) for n in cams for f in fs]))
    print("done", round(time.time() - t), "s", flush=True)
