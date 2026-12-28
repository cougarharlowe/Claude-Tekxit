"""Pack voxels for the viewer: dense box, run-length pairs, gzip, base64."""
import base64, gzip, io, json
import numpy as np


def pack(cells, pal):
    """cells: iterable of (x, y, z, palette index >= 1)."""
    a = np.asarray(list(cells), dtype=np.int32)
    if len(a) == 0:
        return None
    o = a[:, :3].min(0); n = a[:, :3].max(0) - o + 1
    d = np.zeros((n[1], n[2], n[0]), np.uint8)
    d[a[:, 1] - o[1], a[:, 2] - o[2], a[:, 0] - o[0]] = a[:, 3]
    f = d.ravel()
    cut = np.flatnonzero(np.diff(f)) + 1
    st = np.concatenate([[0], cut]); en = np.concatenate([cut, [len(f)]])
    out = bytearray()
    for s, e in zip(st.tolist(), en.tolist()):
        k = e - s
        while k > 127:
            out.append(k & 127 | 128); k >>= 7
        out.append(k); out.append(int(f[s]))
    return {"o": o.tolist(), "n": n.tolist(), "d": base64.b64encode(gzip.compress(bytes(out), 9, mtime=0)).decode()}
