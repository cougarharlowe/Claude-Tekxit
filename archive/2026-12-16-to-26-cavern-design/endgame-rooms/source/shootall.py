"""python3 shootall.py hero 16 [names...]  renders one camera of every room, a few at a time."""
import os, sys, time
from concurrent.futures import ProcessPoolExecutor
os.environ.setdefault("OMP_NUM_THREADS", "2")
from check import ALL, load
from shoot import shoot
def one(a):
    f, cams, spp, size, out = a; R = load(f); shoot(R, cams, spp, size, out); return f
if __name__ == "__main__":
    cams = sys.argv[1].split(","); spp = int(sys.argv[2]); names = [f for f in ALL if len(sys.argv) < 4 or any(n in f for n in sys.argv[3:])]; t = time.time()
    with ProcessPoolExecutor(max(1, os.cpu_count() // 2)) as p:
        for f in p.map(one, [(f, cams, spp, (1000, 640), "/home/user/cavern/rooms/pics/") for f in names]): pass
    print(len(names), "rooms", round(time.time() - t, 1), "s")
