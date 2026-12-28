#!/usr/bin/env python3
"""Builds every Modular Machinery multiblock on a throwaway test server through RCON and checks it.

Phase "rotate":  17 machines x 4 directions; does the controller find its structure?
                 Then one block of each north-facing one is broken (control: it must stop being found).
Phase "recipes": one structure per recipe (65), smallest hatch tier that fits, RF from Draconic creative sources,
                 exactly one batch of inputs; are the outputs right?
Only ever run this against the throwaway test server (127.0.0.1, its own port), never the real server.
"""
import argparse, json, math, os, re, socket, struct, sys, threading, time
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))

class Rcon:
    def __init__(self, port, pw):
        self.s = socket.create_connection(("127.0.0.1", port), 30); self.s.settimeout(60); self.i = 1
        self._send(3, pw)
        if self._recv()[0] == -1: raise SystemExit("RCON password refused")
    def _send(self, t, body):
        self.i += 1; b = body.encode("utf-8")
        if len(b) > 1400: raise ValueError("command too long: %d" % len(b))
        self.s.sendall(struct.pack("<iii", len(b) + 10, self.i, t) + b + b"\0\0"); return self.i
    def _n(self, n):
        d = b""
        while len(d) < n:
            c = self.s.recv(n - len(d))
            if not c: raise SystemExit("server closed the RCON connection")
            d += c
        return d
    def _recv(self):
        n = struct.unpack("<i", self._n(4))[0]; d = self._n(n)
        i, t = struct.unpack("<ii", d[:8]); return i, d[8:-2]
    def cmd(self, c):
        self._send(2, c); out = self._recv()[1]
        while len(out) and len(out) % 4096 == 0:          # vanilla splits long replies in 4096-byte packets
            out += self._recv()[1]
        return out.decode("utf-8", "replace")

HMETA = {"S": 0, "W": 1, "N": 2, "E": 3}; ROT = ["N", "W", "S", "E"]
DIRS = [(1,0,0), (-1,0,0), (0,0,1), (0,0,-1), (0,1,0), (0,-1,0)]
E_LIM = [128, 512, 512, 2048, 8192, 32768, 131072, 131072]; E_CAP = [2048, 4096, 8192, 16384, 32768, 131072, 524288, 2097152]
F_CAP = [100, 400, 1000, 2000, 4500, 8000, 16000, 32000]
TYPES = ["MISSING_STRUCTURE", "CHUNK_UNLOADED", "NO_RECIPE", "IDLE", "CRAFTING"]
ORES = {"pristineMatter": "deepmoblearning:pristine_matter_zombie:0", "dustSulfur": "thermalfoundation:material:771",
        "itemSilicon": "galacticraftcore:basic_item:2", "ingotIridium": "thermalfoundation:material:135"}

def rot(p, k):
    x, y, z = p
    for _ in range(k): x, z = z, -x
    return (x, y, z)

def blk(el):
    b, _, m = el.partition("@"); return b, (int(m) if m else 0)

class T:
    """Block and tile commands. The server answers about one command per tick per connection, so every thread gets its own."""
    def __init__(self, port, pw): self.port, self.pw = port, pw; self.l = threading.local(); self.bad = []; self.pool = ThreadPoolExecutor(10)
    @property
    def r(self):
        for i in range(20):                      # the server drops some connections that arrive together
            if hasattr(self.l, "r"): break
            try: self.l.r = Rcon(self.port, self.pw)
            except OSError: time.sleep(0.3 + i / 10)
        return self.l.r
    def each(self, f, xs): return list(self.pool.map(f, xs))
    def set(self, p, b, m=0, nbt=""):
        a = self.r.cmd("setblock %d %d %d %s %d replace %s" % (*p, b, m, nbt))
        if "placed" not in a.lower() and "could not" not in a.lower() or "could not" in a.lower():
            self.bad.append(dict(pos=p, block="%s@%d" % (b, m), reply=a.strip()[:300]))
    def data(self, p): return self.r.cmd("blockdata %d %d %d {}" % p)
    def merge(self, p, nbt): return self.r.cmd("blockdata %d %d %d %s" % (*p, nbt))
    def ctrl(self, p):
        d = self.data(p); m = re.search(r'\bmachine:"([^"]+)"', d); s = re.search(r'statusTag:\{([^}]*)\}', d)
        t = re.search(r'type:(\d)b', s.group(1)) if s else None; msg = re.search(r'message:"([^"]*)"', s.group(1)) if s else None
        return (m.group(1) if m else None, TYPES[int(t.group(1))] if t else None, msg.group(1) if msg else "", d)

def order(cells):   # liquids last so they do not run out of an open shell
    return sorted(cells, key=lambda c: c[1] in ("minecraft:lava", "minecraft:water"))

def grid(n, sx, sz, step, y):
    w = math.ceil(math.sqrt(n)); h = math.ceil(n / w)
    for i in range(n): yield (int(sx + (i % w - (w - 1) / 2) * step), y, int(sz + (i // w - (h - 1) / 2) * step))

def phase_rotate(t, M, sx, sz, y):
    jobs = [(n, k) for n in M for k in range(4)]; pos = list(grid(len(jobs), sx, sz, 18, y)); res = []
    def build(a):
        (n, k), o = a; cells = []
        for x, yy, z, el in M[n]["cells"]:
            q = rot((x, yy, z), k); b, m = blk(el[0]); cells.append((tuple(a + c for a, c in zip(o, q)), b, m))
        for c in order(cells): t.set(*c)
        t.set(o, "modularmachinery:%s_controller" % n, HMETA[ROT[k]])
    t.each(build, zip(jobs, pos))
    print("rotate: built", len(jobs)); time.sleep(20)
    for (n, k), o in zip(jobs, pos):
        m, s, msg, d = t.ctrl(o); res.append(dict(machine=n, facing=ROT[k], pos=o, found=m, ok=m == "modularmachinery:" + n, status=s, message=msg, raw=None if m else d[:600]))
    ctl = []
    for (n, k), o in zip(jobs, pos):
        if k: continue
        x, yy, z, el = M[n]["cells"][0]; t.set((o[0] + x, o[1] + yy, o[2] + z), "minecraft:dirt"); ctl.append((n, o))
    time.sleep(25)
    ctl = [dict(machine=n, pos=o, still_found=t.ctrl(o)[0]) for n, o in ctl]
    return dict(forming=res, broken_block_control=ctl)

def tier(caps, need, lims=None):
    for i, c in enumerate(caps):
        if c >= need and (lims is None or lims[i] >= need): return i
    return len(caps) - 1

def it(i, slot, ores):
    if i["kind"] == "ore":
        a = ores[i["id"]].split(":"); i = dict(id=a[0] + ":" + a[1], meta=int(a[2]) if len(a) > 2 else 0, n=i["n"])
    return '{holderId:%d,id:"%s",Count:%db,Damage:%ds%s}' % (slot, i["id"], i["n"], i["meta"], ",tag:" + i["tag"] if i.get("tag") else "")

def phase_recipes(t, M, R, sx, sz, y, ores, only=None, small=False, tmax=900):
    R = [r for r in R if not only or r["name"] in only]; pos = list(grid(len(R), sx, sz, 14, y)); jobs = []
    def build(a):
        r, o = a
        cells = {tuple(c[:3]): c[3] for c in M[r["machine"]]["cells"]}; solid = set(cells) | {(0, 0, 0)}
        slots = [p for p, el in cells.items() if any("hatch" in e or "bus" in e for e in el)]
        free = lambda p: [d for d in DIRS if tuple(a + b for a, b in zip(p, d)) not in solid]
        slots.sort(key=lambda p: -len(free(p)))
        hatches = []       # (kind, payload)
        if r["rf_in"]: hatches.append(("ein", r["rf_in"]))
        if r["rf_out"]: hatches.append(("eout", r["rf_out"] * r["ticks"]))
        if r["mana"]: hatches.append(("mana", r["mana"]))
        fi = [i for i in r["inp"] if i["kind"] == "fluid"]; ii = [i for i in r["inp"] if i["kind"] != "fluid"]
        fo = [i for i in r["out"] if i["kind"] == "fluid"]; io = [i for i in r["out"] if i["kind"] != "fluid"]
        hatches += [("fin", i) for i in fi] + [("fout", i) for i in fo]
        hatches += [("iin", ii[k:k + 6]) for k in range(0, len(ii), 6)] + ([("iout", io)] if io else [])
        if small and not r["mana"]:      # only Tiny/Small hatches: split fluids over several, fill what is left with energy hatches
            cut = lambda n: [min(400, n - a) for a in range(0, n, 400)]
            hatches = [("fin", dict(i, n=c)) for i in fi for c in cut(i["n"])] + [("fout", dict(i, n=c, part=1)) for i in fo for c in cut(i["n"])]
            hatches += [("iin", ii[k:k + 4]) for k in range(0, len(ii), 4)] + [("iout", io[k:k + 4]) for k in range(0, len(io), 4)]
            e = [("ein", 512)] if r["rf_in"] else [("eout", 512)]
            hatches += e * max(1, min(len(slots) - len(hatches), math.ceil(max(r["rf_in"], r["rf_out"]) / 512)))
        job = dict(r=r, o=o, h=[], err=None, need=len(hatches), slots=len(slots)); jobs.append(job)
        if len(hatches) > len(slots): job["err"] = "needs %d hatches, has %d positions" % (len(hatches), len(slots)); return
        use = dict(zip(slots, hatches)); ab = lambda p: tuple(a + b for a, b in zip(o, p))
        for p, el in cells.items():
            if p not in use: b, m = blk(el[0]); t.set(ab(p), b, m)
        for p, (k, v) in use.items():
            allowed = cells[p]; P = "modularmachinery:block"
            if k == "ein":
                b, m = P + "energyinputhatch", 1 if small else tier(E_CAP, v, E_LIM); t.set(ab(p), b, m)
                d = free(p)[0]; t.set(ab(tuple(a + c for a, c in zip(p, d))), "draconicevolution:creative_rf_source", 0)
            elif k == "eout": b, m = P + "energyoutputhatch", 1 if small else tier(E_CAP, v); t.set(ab(p), b, m)
            elif k == "mana": b, m = P + "manaproviderinput", 0; t.set(ab(p), b, m); t.merge(ab(p), "{mana:%d}" % v)
            elif k == "fin":
                b, m = P + "fluidinputhatch", 1 if small else tier(F_CAP, v["n"])
                t.set(ab(p), b, m, '{input:1b,size:%d,tank:{FluidName:"%s",Amount:%d}}' % (m, v["id"], v["n"]))
            elif k == "fout": b, m = P + "fluidoutputhatch", 1 if small else tier(F_CAP, max(i["n"] for i in fo)); t.set(ab(p), b, m)   # one size for all: with mixed sizes a small fluid can take the big hatch and the recipe never starts
            elif k == "iin":
                b, m = P + "inputbus", 1 if small else 2; t.set(ab(p), b, m); size = 4 if small else 6
                arr = [it(i, s, ores) for s, i in enumerate(v)] + ["{holderId:%d,holderEmpty:1b}" % s for s in range(len(v), size)]
                a = t.merge(ab(p), "{inventory:{inventoryArray:[%s]}}" % ",".join(arr))
                job.setdefault("fill", []).append(a[:900])
            elif k == "iout": b, m = P + "outputbus", 1 if small else 4; t.set(ab(p), b, m)
            if b not in [blk(e)[0] for e in allowed]: job["err"] = "%s not allowed at %s" % (b, p)
            job["h"].append(dict(kind=k, pos=ab(p), block="%s@%d" % (b, m), want=v))
        t.set(o, "modularmachinery:%s_controller" % r["machine"], HMETA["N"])
    t.each(build, zip(R, pos)); jobs.sort(key=lambda j: j["r"]["name"])
    print("recipes: built", len(jobs)); t0 = time.time(); left = [j for j in jobs if not j["err"]]
    for j in left: j["seen"] = []; j["ok"] = False
    while left and time.time() - t0 < tmax:
        time.sleep(5)
        def look(j):
            m, s, msg, d = t.ctrl(j["o"]); st = [m, s, msg]
            if not j["seen"] or j["seen"][-1][1:] != st: j["seen"].append([round(time.time() - t0)] + st)
            j["check"] = check(t, j)
            if all(c["ok"] for c in j["check"]): j["ok"] = True; j["secs"] = round(time.time() - t0); j["left"] = leftover(t, j); return False
            if time.time() - t0 < j["r"]["ticks"] / 20 * 1.6 + 60: return True
            j["raw_controller"] = d[:1500]; j["raw_hatches"] = {str(h["pos"]): t.data(h["pos"])[:700] for h in j["h"]}; return False
        keep = [j for j, k in zip(left, t.each(look, left)) if k]
        left = keep; print("  %4ds, %d still running" % (time.time() - t0, len(left)), flush=True)
    for j in left: j["raw_controller"] = t.data(j["o"])[:1500]
    return [dict(recipe=j["r"]["name"], machine=j["r"]["machine"], pos=j["o"], ok=j.get("ok", False), secs=j.get("secs"), error=j["err"], hatches=[h["block"] for h in j["h"]],
                 left_in_inputs=j.get("left"), states=j.get("seen"), check=j.get("check"), fill=None if j.get("ok") else j.get("fill"), raw_controller=j.get("raw_controller"), raw_hatches=j.get("raw_hatches")) for j in jobs]

def items(d):
    got = {}
    for s in re.findall(r'\{(?:[^{}]|\{[^{}]*\})*\}', d[d.find("inventoryArray"):]):
        i = re.search(r'\bid:"([^"]+)"', s); c = re.search(r'\bCount:(\d+)', s); m = re.search(r'\bDamage:(\d+)', s)
        if i: k = "%s:%d" % (i.group(1), int(m.group(1)) if m else 0); got[k] = got.get(k, 0) + int(c.group(1))
    return got

def leftover(t, j):     # what is still in the input hatches after the batch (only laser lenses should be)
    out = {}
    for h in j["h"]:
        d = t.data(h["pos"])
        if h["kind"] == "iin": out.update(items(d))
        if h["kind"] == "fin":
            f = re.search(r'FluidName:"([^"]+)"', d); a = re.search(r'Amount:(\d+)', d)
            if f: out[f.group(1)] = int(a.group(1))
    return out

def check(t, j):
    out = []; fl = {}
    for h in j["h"]:        # each fluid may land in any output hatch
        if h["kind"] == "fout":
            d = t.data(h["pos"]); f = re.search(r'FluidName:"([^"]+)"', d); a = re.search(r'Amount:(\d+)', d)
            if f and a: fl[f.group(1)] = fl.get(f.group(1), 0) + int(a.group(1))
    want = {}
    for h in j["h"]:
        if h["kind"] == "fout": want[h["want"]["id"]] = want.get(h["want"]["id"], 0) + h["want"]["n"]
    out += [dict(want=[f, n], got=[f, fl.get(f, 0)]) for f, n in want.items()]
    allgot = {}
    for h in j["h"]:
        if h["kind"] == "iout":
            for k, n in items(t.data(h["pos"])).items(): allgot[k] = allgot.get(k, 0) + n
    for h in j["h"]:
        if h["kind"] == "fout": pass
        elif h["kind"] == "eout":
            e = re.search(r'\benergy:(\d+)', t.data(h["pos"])); out.append(dict(want=["RF", h["want"]], got=["RF", int(e.group(1)) if e else 0]))
        elif h["kind"] == "iout":
            got = allgot
            for w in h["want"]:
                k = "%s:%d" % (w["id"], w["meta"]); out.append(dict(want=[k, w["n"]], got=[k, got.get(k, 0)], chance=w.get("chance")))
    for c in out: c["ok"] = c["want"] == c["got"] or c.get("chance") is not None
    return out

def main():
    a = argparse.ArgumentParser(); a.add_argument("--port", type=int, required=True); a.add_argument("--password", required=True)
    a.add_argument("--spawn", default="0,0", help="x,z of the test world's spawn"); a.add_argument("--y", type=int, default=150)
    a.add_argument("--ore", action="append", default=[], help="dustSalt=modid:item:meta"); a.add_argument("--phase", default="rotate,recipes"); a.add_argument("--only", default=""); a.add_argument("--tmax", type=int, default=900, help="stop waiting after this many seconds"); a.add_argument("--small", action="store_true", help="use only the hatch sizes that have a crafting recipe")
    a.add_argument("--out", default=os.path.join(HERE, "results.json")); x = a.parse_args()
    if x.port in (25565, 25566, 25575): raise SystemExit("refusing: that port belongs to the real server or staging")
    M = json.load(open(os.path.join(HERE, "machines.json"))); R = json.load(open(os.path.join(HERE, "recipes.json")))
    ores = dict(ORES, **dict(o.split("=", 1) for o in x.ore)); sx, sz = map(int, x.spawn.split(","))
    t = T(x.port, x.password); res = {}
    for c in ("gamerule doMobSpawning false", "gamerule randomTickSpeed 0", "gamerule doTileDrops false"): t.r.cmd(c)
    if "rotate" in x.phase: res["rotate"] = phase_rotate(t, M, sx, sz, x.y + 25)
    if "recipes" in x.phase:
        miss = sorted({i["id"] for r in R for i in r["inp"] if i["kind"] == "ore"} - set(ores))
        if miss: raise SystemExit("give --ore for " + ", ".join(miss))
        res["recipes"] = phase_recipes(t, M, R, sx, sz, x.y, ores, set(x.only.split(",")) if x.only else None, x.small, x.tmax)
    res["setblock_problems"] = t.bad; json.dump(res, open(x.out, "w"), indent=1)
    if "rotate" in res:
        f = res["rotate"]["forming"]; print("forming: %d of %d" % (sum(q["ok"] for q in f), len(f))); [print("  NOT FORMED", q["machine"], q["facing"], q["status"], q["message"]) for q in f if not q["ok"]]
        [print("  CONTROL FAILED (still formed with a broken block)", q["machine"]) for q in res["rotate"]["broken_block_control"] if q["still_found"]]
    if "recipes" in res:
        f = res["recipes"]; print("recipes: %d of %d" % (sum(q["ok"] for q in f), len(f)))
        [print("  FAILED", q["machine"], q["recipe"], q["error"] or (q["states"] or [None])[-1], [c for c in q["check"] or [] if not c["ok"]]) for q in f if not q["ok"]]
    print("setblock problems:", len(t.bad)); [print("  ", b) for b in t.bad[:20]]

if __name__ == "__main__": main()
