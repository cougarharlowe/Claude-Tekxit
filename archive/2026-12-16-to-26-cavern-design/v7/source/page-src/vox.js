// Voxel groups -> three.js meshes. Greedy meshing with per-corner ambient occlusion.
// kind: 0 solid, 1 glass, 2 glowing, 3 water, 4 plant, 5 glowing plant, 6 flat cover, 7 small lamp, 8 small furniture
(function (g) {
  const b64 = s => { const b = atob(s), u = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return u; };
  async function gunzip(u8) {
    const ds = new DecompressionStream('gzip'), w = ds.writable.getWriter();
    w.write(u8); w.close();
    return new Uint8Array(await new Response(ds.readable).arrayBuffer());
  }
  // run-length pairs (count as LEB128 varint, value byte) in y, z, x order
  async function decode(gr) {
    const r = await gunzip(b64(gr.d)), [nx, ny, nz] = gr.n, out = new Uint8Array(nx * ny * nz);
    let p = 0, o = 0;
    while (p < r.length) {
      let n = 0, s = 0, b;
      do { b = r[p++]; n |= (b & 127) << s; s += 7; } while (b & 128);
      const v = r[p++]; if (v) out.fill(v, o, o + n); o += n;
    }
    return { nx, ny, nz, o: gr.o, a: out };
  }
  function mesh(vx, pal) {
    const { nx, ny, nz, a } = vx, [ox, oy, oz] = vx.o, sx = 1, sz = nx, sy = nx * nz;
    const kind = new Uint8Array(256); pal.forEach((p, i) => kind[i] = p[1]);
    const at = (x, y, z) => x < 0 || y < 0 || z < 0 || x >= nx || y >= ny || z >= nz ? 0 : a[y * sy + z * sz + x];
    const op = (x, y, z) => { const v = at(x, y, z); return v && (kind[v] === 0 || kind[v] === 2) ? 1 : 0; };
    const buf = [mk(), mk()];
    function mk() {
      let cap = 4096; const B = { p: new Int16Array(cap * 3), n: new Int8Array(cap * 3), c: new Uint8Array(cap * 3), g: new Uint8Array(cap), i: new Uint32Array(cap * 1.5 | 0), q: 0, k: 0 };
      B.v = (x, y, z, nx, ny, nz, r, gr, b, gl) => {
        if (B.q >= cap) { cap *= 2; for (const [k, m] of [['p', 3], ['n', 3], ['c', 3], ['g', 1], ['i', 1.5]]) { const t = new B[k].constructor(cap * m | 0); t.set(B[k]); B[k] = t; } }
        const a = B.q * 3; B.p[a] = x * 16; B.p[a + 1] = y * 16; B.p[a + 2] = z * 16; B.n[a] = nx; B.n[a + 1] = ny; B.n[a + 2] = nz;
        B.c[a] = r; B.c[a + 1] = gr; B.c[a + 2] = b; B.g[B.q++] = gl;
      };
      B.t = (...e) => { for (const x of e) B.i[B.k++] = x; };
      return B;
    }
    const N = [nx, ny, nz];
    const AO = [0.52, 0.70, 0.86, 1];
    for (let ax = 0; ax < 3; ax++) {
      const u = (ax + 1) % 3, v = (ax + 2) % 3, nu = N[u], nv = N[v], mask = new Int32Array(nu * nv);
      const P = [0, 0, 0], Q = [0, 0, 0];
      for (let dir = -1; dir <= 1; dir += 2) for (let s = 0; s < N[ax]; s++) {
        let any = false;
        for (let j = 0; j < nv; j++) for (let i = 0; i < nu; i++) {
          P[ax] = s; P[u] = i; P[v] = j;
          const c = at(P[0], P[1], P[2]); let m = 0;
          if (c && kind[c] < 4) {
            Q[ax] = s + dir; Q[u] = i; Q[v] = j;
            const d = at(Q[0], Q[1], Q[2]), kc = kind[c], kd = d ? kind[d] : -1;
            const show = !d || kd >= 4 || (kc === 0 || kc === 2 ? (kd === 1 || kd === 3) : (kd === 1 || kd === 3) && kd !== kc);
            if (show) {
              if (kc === 1 || kc === 3) m = c | (0xFF << 8);
              else {
                const t = (di, dj) => { Q[ax] = s + dir; Q[u] = i + di; Q[v] = j + dj; return op(Q[0], Q[1], Q[2]); };
                const l = t(-1, 0), r = t(1, 0), dn = t(0, -1), up = t(0, 1);
                const f = (e1, e2, cr) => e1 && e2 ? 0 : 3 - e1 - e2 - cr;
                m = c | (f(l, dn, t(-1, -1)) | f(r, dn, t(1, -1)) << 2 | f(r, up, t(1, 1)) << 4 | f(l, up, t(-1, 1)) << 6) << 8;
              }
              any = true;
            }
          }
          mask[j * nu + i] = m;
        }
        if (!any) continue;
        for (let j = 0; j < nv; j++) for (let i = 0; i < nu;) {
          const m = mask[j * nu + i]; if (!m) { i++; continue; }
          let w = 1; while (i + w < nu && mask[j * nu + i + w] === m) w++;
          let h = 1; out: for (; j + h < nv; h++) for (let k = 0; k < w; k++) if (mask[(j + h) * nu + i + k] !== m) break out;
          for (let y = 0; y < h; y++) mask.fill(0, (j + y) * nu + i, (j + y) * nu + i + w);
          const c = m & 255, ao = m >> 8, kc = kind[c], B = buf[kc === 1 || kc === 3 ? 1 : 0], col = pal[c][0];
          const cor = [[i, j], [i + w, j], [i + w, j + h], [i, j + h]], q = [0, 1, 2, 3].map(k => AO[(ao >> (2 * k)) & 3]);
          for (let k = 0; k < 4; k++) {
            const e = [0, 0, 0]; e[ax] = s + (dir > 0 ? 1 : 0); e[u] = cor[k][0]; e[v] = cor[k][1];
            if (kc === 3 && ax === 1 && dir > 0) e[1] -= 0.12;
            const f = kc === 2 ? (ax === 1 ? (dir > 0 ? 1 : .72) : ax ? .84 : .92) : q[k];
            B.v(e[0] + ox, e[1] + oy, e[2] + oz, ax === 0 ? dir : 0, ax === 1 ? dir : 0, ax === 2 ? dir : 0, col[0] * f, col[1] * f, col[2] * f, kc === 2 ? 1 : 0);
          }
          const b = B.q - 4, flip = q[0] + q[2] < q[1] + q[3];
          const t = flip ? [1, 2, 3, 1, 3, 0] : [0, 1, 2, 0, 2, 3];
          if (dir < 0) t.reverse();
          for (const k of t) B.t(b + k);
          i += w;
        }
      }
    }
    // small things: plants, carpets, lamps and seats, drawn as a few boxes inside their block
    for (let y = 0, k = 0; y < ny; y++) for (let z = 0; z < nz; z++) for (let x = 0; x < nx; x++, k++) if (kind[a[k]] >= 4) {
      const kd = kind[a[k]], col = pal[a[k]][0], B = buf[0], r = (x * 7 + z * 13 + y * 5) % 8;
      const box = (x0, y0, z0, x1, y1, z1, c, f, gl) => {
        x0 += x; x1 += x; y0 += y; y1 += y; z0 += z; z1 += z;
        const F = [[[1, 0, 0], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1], [x1, y0, z1]], [[-1, 0, 0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0], [x0, y0, z0]],
        [[0, 1, 0], [x0, y1, z0], [x0, y1, z1], [x1, y1, z1], [x1, y1, z0]], [[0, 0, 1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1], [x0, y0, z1]], [[0, 0, -1], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0], [x1, y0, z0]]];
        for (const [n, ...vs] of F) { const o = B.q; for (const e of vs) B.v(e[0] + ox, e[1] + oy, e[2] + oz, n[0], n[1], n[2], c[0] * f, c[1] * f, c[2] * f, gl ? 1 : 0); B.t(o, o + 1, o + 2, o, o + 2, o + 3); }
      };
      if (kd < 6) {
        const h = 0.34 + 0.05 * r, g = [70, 118, 52], gl = kd === 5;
        box(.42, 0, .42, .58, h, .58, g, .9);
        box(.28, h - .05, .28, .72, h + .30, .72, col, 1, gl);
        if (r & 1) { box(.08, 0, .16, .30, h * .7, .38, g, .8); box(.05, h * .6, .13, .33, h * .6 + .2, .41, col, .88, gl); }
        if (r & 2) box(.64, 0, .62, .90, h * .75, .88, col, .8, gl);
      } else if (kd === 6) box(0, 0, 0, 1, .07, 1, col, 1);
      else if (kd === 7) { box(.38, .72, .38, .62, .98, .62, [70, 60, 48], 1); box(.24, .12, .24, .76, .74, .76, col, 1, true); }
      else { box(.08, .34, .08, .92, .5, .92, col, 1); box(.38, 0, .38, .62, .34, .62, col, .75); }
    }
    return buf.map(B => B.q ? { p: B.p.slice(0, B.q * 3), n: B.n.slice(0, B.q * 3), c: B.c.slice(0, B.q * 3), g: B.g.slice(0, B.q), i: B.i.slice(0, B.k), q: B.q } : null);
  }
  g.Vox = { decode, mesh };
})(self);
