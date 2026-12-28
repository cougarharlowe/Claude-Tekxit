import sys, time, importlib
from scene import Scene
def shoot(R, only=None, spp=24, size=(1000, 640), out="/home/user/cavern/rooms/pics/"):
    for c in R.cams:
        if only and c["n"] not in only: continue
        t = time.time(); s = Scene(R, hide=c.get("hide")); s.render(f"{out}{R.slug}-{c['n']}.png", c["pos"], c["at"], c.get("size", size), spp, c.get("fov", 45), c.get("ex", 1.2), c.get("env", .6), c.get("sun", .6), tag=R.slug + c["n"])
        print(R.slug, c["n"], tuple(s.n), "types", len(s.types), round(time.time() - t, 1), "s", flush=True)
if __name__ == "__main__":
    from check import load; R = load(sys.argv[1]); shoot(R, sys.argv[2].split(",") if len(sys.argv) > 2 else None, int(sys.argv[3]) if len(sys.argv) > 3 else 24)
