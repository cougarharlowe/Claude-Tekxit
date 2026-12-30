"""Cut doorways (and ladders) until every room of a library building can be walked into."""
import pickle, sys
from base import *
from walk import reach

PADH = 4
C6 = nd.generate_binary_structure(3, 3)


def open_up(b, q=0, minroom=14, verbose=False):
    a = b.turned(q); s0 = solid_of(b, a); fl = b.fl
    H, Zs, Xs = s0.shape
    foot = nd.binary_fill_holes(s0.any(0))
    floats = b.n in (15, 32)
    lo = 1 if fl < 0 else 6 if floats else 0                             # row 0 = plate when the building stands on top of it
    S = np.zeros((H + lo + 2, Zs + 2 * PADH, Xs + 2 * PADH), bool)
    S[lo:lo + H, PADH:-PADH, PADH:-PADH] = s0
    F = np.zeros(S.shape[1:], bool); F[PADH:-PADH, PADH:-PADH] = foot
    g = fl + lo                                          # row of the floor plate
    S[:g + 1][:, ~F] = True
    if fl < 0: S[0] = True
    if fl > 0 and not floats:                            # rock under the hull
        low = np.where(s0.any(0), s0.argmax(0), 0)
        for h in range(fl):
            S[h + lo, PADH:-PADH, PADH:-PADH] |= foot & (h < low)
    base = S.copy(); LD = np.zeros_like(S)
    cuts, adds, lad = set(), {}, {}
    starts = [(g + 1, 0, 0), (g + 1, S.shape[1] - 1, S.shape[2] - 1)]
    extra = []; doors = []
    Lmax = 5; tried = np.zeros(S.shape[1:], bool)
    for it in range(60):
        st, seen = reach(S, starts, lad=LD)
        un = st & ~seen
        if floats: un[0] = False
        roof = np.cumsum(S[::-1], 0)[::-1] - S          # solid blocks above
        un &= (roof > 0) | ((np.arange(S.shape[0])[:, None, None] <= g) & F[None] & (fl > 0) & (not floats))
        lab, n = nd.label(nd.binary_dilation(un, np.ones((3, 1, 1), bool)) & (un | nd.binary_dilation(un, np.ones((3, 1, 1), bool))), C6)
        lab = lab * un
        if n == 0: break
        sz = np.bincount(lab.ravel()); sz[0] = 0
        done = False
        for c in np.argsort(-sz)[:12]:
            if sz[c] < minroom + it: break
            m = lab == c; best = None
            for L in range(1, Lmax + 1):
                for dz, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    for dy in (0, 1, -1):
                        T = np.roll(m, (-dy, -dz * (L + 1), -dx * (L + 1)), (0, 1, 2)) & seen
                        if not T.any(): continue
                        w3 = T & np.roll(T, (dx, dz), (1, 2)) & np.roll(T, (-dx, -dz), (1, 2))
                        U = w3 if w3.any() else T
                        w = np.argwhere(U)
                        # prefer the middle of the wall and doors on the outside
                        k = w[np.argmin(np.abs(w - w.mean(0)).sum(1) + (0 if True else 0))]
                        sc = L * 3 + (0 if w3.any() else 6) + 4 * abs(dy) - (3 if not F[k[1], k[2]] else 0)
                        if best is None or sc < best[0]: best = (sc, tuple(k), L, dz, dx, dy, bool(w3.any()))
                if best and best[0] <= L * 3: break
            if best:
                _, (y, z, x), L, dz, dx, dy, wide = best
                n0 = len(cuts)
                for k in range(1, L + 1):
                    for sd in ((-1, 0, 1) if wide else (0,)):
                        zz, xx = z + dz * k + dx * sd, x + dx * k + dz * sd
                        yb = y + (dy if (k == L and dy) else 0)
                        for h in range(0, 3):
                            if yb + h < S.shape[0] and S[yb + h, zz, xx]:
                                S[yb + h, zz, xx] = False; cuts.add((yb + h, zz, xx)); adds.pop((yb + h, zz, xx), None)
                        if yb > 0 and not S[yb - 1, zz, xx]:
                            S[yb - 1, zz, xx] = True; adds[(yb - 1, zz, xx)] = "marble"; cuts.discard((yb - 1, zz, xx))
                doors.append((y, z + dz, x + dx, dz, dx, wide))
                done = True; break
            # a deck straight above or below somewhere we can stand: ladder on a marble post
            best = None; okl = ~(tried | np.roll(LD.any(0), 1, 0) | np.roll(LD.any(0), -1, 0))[None] & np.ones_like(m)
            okl[:, 0] = False
            for up in range(3, 30):
                if up >= m.shape[0]: break
                for sgn in (1, -1):
                    OKL = okl[:-up]
                    T = np.zeros_like(m)
                    if up >= T.shape[0]: continue
                    if sgn > 0: T[:-up] = m[up:] & seen[:-up] & OKL         # room above: stand at y, climb to y + up
                    else: T[:-up] = m[:-up] & seen[up:] & OKL               # room below: its floor is at y
                    if not T.any() and sgn < 0 and up <= 12:            # ladder up the north wall of a pit
                        clear = np.ones_like(T[:-up])
                        for e in range(0, up + 2): clear &= ~S[e:e + clear.shape[0]] if e + clear.shape[0] <= S.shape[0] else True
                        T[:-up] = m[:-up] & np.roll(seen, 1, 1)[up:] & clear & okl[:-up]
                    if T.any():
                        w = np.argwhere(T); k = w[np.argmin(np.abs(w - w.mean(0)).sum(1))]; best = (tuple(k), up); break
                if best: break
            if best:
                (y, z, x), up = best; tried[z, x] = True
                for h in range(0, up):
                    p = (y + h, z, x)
                    if S[p]: S[p] = False; cuts.add(p); adds.pop(p, None)
                    lad[p] = "ladder"; LD[p] = True
                    q_ = (y + h, z - 1, x)
                    if not S[q_] and not LD[q_]: S[q_] = True; adds[q_] = "marble"
                done = True; break
        if not done:
            if Lmax == 8: break
            Lmax = 8
    st, seen = reach(S, starts, lad=LD)
    roof = np.cumsum(S[::-1], 0)[::-1] - S
    ins = st & (roof > 0) & F[None]
    if floats: ins[0] = False
    off = lambda d: {(p[0] - lo, p[1] - PADH, p[2] - PADH) for p in d}
    r = dict(cuts=off(cuts), adds={(p[0] - lo, p[1] - PADH, p[2] - PADH): k for p, k in adds.items()},
             lad={(p[0] - lo, p[1] - PADH, p[2] - PADH) for p in lad}, doors=[(d[0] - lo, d[1] - PADH, d[2] - PADH) + d[3:] for d in doors],
             reached=int((seen & ins).sum()), total=int(ins.sum()))
    st0, seen0 = reach(base, starts); ins0 = st0 & F[None] & (np.arange(S.shape[0])[:, None, None] > 0) & ((np.cumsum(base[::-1], 0)[::-1] - base) > 0)
    r["before"] = (int((seen0 & ins0).sum()), int(ins0.sum()))
    return r


if __name__ == "__main__":
    out = {}
    import time
    for n in list(range(1, 33)) + ["arc-foundry", "trident-works", "split-refinery", "seed-vault"]:
        t = time.time(); b = Lib(n); r = out[n] = open_up(b)
        print(f"{b.name:15s} {r['before'][0]:5d}/{r['before'][1]:5d} -> {r['reached']:5d}/{r['total']:5d}  doors {len(r['doors']):2d} ladders {len({(p[1], p[2]) for p in r['lad']})} cut {len(r['cuts']):3d} {time.time() - t:.1f}s", flush=True)
    pickle.dump(out, open("doors.pkl", "wb"))
