// Block buildings in three.js: turns the grid into faces, puts the baked light on them, glows, cuts, walks.
(function (g) {
  'use strict';
  const T = g.THREE, LMAX = 2.2, DIR = [[-1, 0, 0], [1, 0, 0], [0, -1, 0], [0, 1, 0], [0, 0, -1], [0, 0, 1]];
  // corners of a unit face, counter-clockwise seen from outside
  const QUAD = [[[0, 0, 0], [0, 0, 1], [0, 1, 1], [0, 1, 0]], [[1, 0, 1], [1, 0, 0], [1, 1, 0], [1, 1, 1]], [[0, 0, 0], [1, 0, 0], [1, 0, 1], [0, 0, 1]], [[0, 1, 1], [1, 1, 1], [1, 1, 0], [0, 1, 0]], [[1, 0, 0], [0, 0, 0], [0, 1, 0], [1, 1, 0]], [[0, 0, 1], [1, 0, 1], [1, 1, 1], [0, 1, 1]]];

  // ---------------------------------------------------------------- reading a building's file
  let pako = null;                                                                            // only for browsers without their own unzip
  async function inflate(u) {
    if (typeof DecompressionStream === 'function') { const d = new DecompressionStream('gzip'), w = d.writable.getWriter(); w.write(u); w.close(); return new Uint8Array(await new Response(d.readable).arrayBuffer()); }
    await (pako ||= new Promise((ok, no) => { const s = document.createElement('script'); s.src = 'https://cdnjs.cloudflare.com/ajax/libs/pako/2.1.0/pako_inflate.min.js'; s.onload = ok; s.onerror = no; document.head.append(s); })); return g.pako.ungzip(u);
  }
  function unzip(s) { const b = atob(s), u = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return inflate(u); }
  function runs(r, n) {
    const a = new Uint16Array(n); let p = 0, o = 0;
    const vi = () => { let v = 0, s = 0, b; do { b = r[p++]; v |= (b & 127) << s; s += 7; } while (b & 128); return v; };
    while (p < r.length) { const c = vi(), t = vi(); if (t) a.fill(t, o, o + c); o += c; }
    return a;
  }
  async function read(d) {
    const [nx, ny, nz] = d.n, n = nx * ny * nz, a = runs(await unzip(d.g), n), L = await unzip(d.L), at = new Int32Array(n * 6).fill(-1);
    const flag = d.types.map(t => t[0]), mat = d.types.map(t => t[1]), glow = d.mats.map(m => m[7] > 0); let k = 0;
    const get = (x, y, z) => x < 0 || y < 0 || z < 0 || x >= nx || y >= ny || z >= nz ? 0 : a[(y * nz + z) * nx + x];
    for (let y = 0, c = 0; y < ny; y++) for (let z = 0; z < nz; z++) for (let x = 0; x < nx; x++, c++) {
      const t = a[c]; if (!t) continue;
      if (flag[t] === 3) { at[c * 6] = k++; continue; }
      if (glow[mat[t]]) continue;
      for (let i = 0; i < 6; i++) { const q = DIR[i], w = get(x + q[0], y + q[1], z + q[2]); if (w && (flag[w] === 1 || flag[t] === 2 && w === t)) continue; at[c * 6 + i] = k++; }
    }
    const ctx = new Set(d.ctx), sk = runs(await unzip(d.sk), nx * nz);
    return Object.assign(d, { a, L, sk, at, flag, mat, glow, get, isCtx: d.types.map((t, i) => ctx.has(i)), faces: k });
  }

  // ---------------------------------------------------------------- faces
  function sheet() {
    let cap = 2048, n = 0; const B = { p: new Float32Array(cap * 3), d: new Uint8Array(cap), c: new Uint8Array(cap * 4), l: new Uint8Array(cap * 4), m: new Uint8Array(cap * 4), i: [] };
    B.v = (x, y, z, d, c, al, l0, l1, l2, m) => {
      if (n >= cap) { cap *= 2; for (const [k, w] of [['p', 3], ['d', 1], ['c', 4], ['l', 4], ['m', 4]]) { const t = new B[k].constructor(cap * w); t.set(B[k]); B[k] = t; } }
      B.p[n * 3] = x; B.p[n * 3 + 1] = y; B.p[n * 3 + 2] = z; B.d[n] = d; B.c[n * 4] = c[0]; B.c[n * 4 + 1] = c[1]; B.c[n * 4 + 2] = c[2]; B.c[n * 4 + 3] = al; B.l[n * 4] = l0; B.l[n * 4 + 1] = l1; B.l[n * 4 + 2] = l2;
      B.m[n * 4] = c[4]; B.m[n * 4 + 1] = c[5]; B.m[n * 4 + 2] = c[6]; B.m[n * 4 + 3] = m; return n++;
    };
    B.q = (a, flip) => { if (flip) B.i.push(a + 1, a + 2, a + 3, a + 1, a + 3, a); else B.i.push(a, a + 1, a + 2, a, a + 2, a + 3); };
    B.geo = () => {
      const q = new T.BufferGeometry(); q.setAttribute('position', new T.BufferAttribute(B.p.slice(0, n * 3), 3)); q.setAttribute('aD', new T.BufferAttribute(B.d.slice(0, n), 1)); q.setAttribute('aC', new T.BufferAttribute(B.c.slice(0, n * 4), 4, true));
      q.setAttribute('aL', new T.BufferAttribute(B.l.slice(0, n * 4), 4, true)); q.setAttribute('aM', new T.BufferAttribute(B.m.slice(0, n * 4), 4)); q.setIndex(B.i); return q;
    };
    Object.defineProperty(B, 'n', { get: () => n }); return B;
  }
  // cut = {h, z}: hide everything above h and everything south of z (world numbers)
  function mesh(R, cut) {
    const { a, at, L, flag, mat, mats, glow, isCtx } = R, [nx, ny, nz] = R.n, [ox, oy, oz] = R.o, H = cut.h - oy, Z = cut.z - oz, solid = sheet(), glass = sheet(), glowg = sheet(), ctx = sheet();
    const vis = (x, y, z) => y <= H && (z <= Z || y <= -oy);                              // the front cut leaves the floor lying
    const get = (x, y, z) => vis(x, y, z) ? R.get(x, y, z) : 0;
    const buf = [0, 0, 0], cor = [0, 0, 0, 0];
    for (let y = 0, c = 0; y < ny; y++) for (let z = 0; z < nz; z++) for (let x = 0; x < nx; x++, c++) {
      const t = a[c]; if (!t || !vis(x, y, z)) continue; const f = flag[t];
      if (f === 3) {
        const k = at[c * 6] * 3, l = [L[k], L[k + 1], L[k + 2]], T_ = R.types[t];
        for (let b = T_[2]; b < T_[3]; b++) {
          const q = R.boxes[b], m = mats[q[6]], e = m[7]; const lo = [q[0] / 16, q[1] / 16, q[2] / 16], sz = [(q[3] - q[0]) / 16, (q[4] - q[1]) / 16, (q[5] - q[2]) / 16], S = e && m[3] < 100 ? glowg : m[3] < 100 ? glass : solid;
          for (let i = 0; i < 6; i++) {
            const w = [1, 1, .82, 1.12, .95, 1][i], n0 = S.n;
            for (const v of QUAD[i]) S.v(ox + x + lo[0] + v[0] * sz[0], oy + y + lo[1] + v[1] * sz[1], oz + z + lo[2] + v[2] * sz[2], i, m, m[3] * 2.55, Math.min(255, l[0] * w), Math.min(255, l[1] * w), Math.min(255, l[2] * w), Math.min(255, e * .5));
            S.q(n0);
          }
        }
        continue;
      }
      const m = mats[mat[t]], e = m[7], S = isCtx[t] ? ctx : f === 2 ? e ? glowg : glass : solid;
      for (let i = 0; i < 6; i++) {
        const D = DIR[i], w = get(x + D[0], y + D[1], z + D[2]); if (w && (flag[w] === 1 || f === 2 && w === t)) continue;
        const u = i < 2 ? 2 : 0, v = i < 2 ? 1 : i < 4 ? 2 : 1, n0 = S.n, k0 = at[c * 6 + i]; let s0 = 0;
        for (let k = 0; k < 4; k++) {
          const V = QUAD[i][k]; let l0 = 88, l1 = 90, l2 = 94;                               // a fresh cut has no baked light: plain, even grey
          if (e) l0 = l1 = l2 = 0;
          else if (k0 >= 0) {                                                                // mean of the four faces that meet in this corner
            const su = V[u] ? 1 : -1, sv = V[v] ? 1 : -1; let r = L[k0 * 3], gr = L[k0 * 3 + 1], b = L[k0 * 3 + 2], q = 1;
            const add = (du, dv) => { buf[0] = x; buf[1] = y; buf[2] = z; buf[u] += du; buf[v] += dv; if (buf[0] < 0 || buf[1] < 0 || buf[2] < 0 || buf[0] >= nx || buf[1] >= ny || buf[2] >= nz) return 0; const cc = (buf[1] * nz + buf[2]) * nx + buf[0], tt = a[cc]; if (!tt || flag[tt] !== f) return 0; const j = at[cc * 6 + i]; if (j < 0) return 0; r += L[j * 3]; gr += L[j * 3 + 1]; b += L[j * 3 + 2]; q++; return 1; };
            const A = add(su, 0), B_ = add(0, sv); if (A || B_) add(su, sv);
            l0 = r / q; l1 = gr / q; l2 = b / q;
          }
          cor[k] = l0 + l1 + l2; S.v(ox + x + V[0], oy + y + V[1], oz + z + V[2], i, m, m[3] * 2.55, l0, l1, l2, Math.min(255, e * .5));
        }
        S.q(n0, cor[0] + cor[2] < cor[1] + cor[3]);
      }
    }
    return { solid, glass, glowg, ctx };
  }
  function pipes(R) {
    const S = sheet();
    for (const p of R.pipes) for (let i = 0; i + 1 < p[4].length; i++) {
      const a = p[4][i], b = p[4][i + 1], lo = [0, 1, 2].map(j => Math.min(a[j], b[j]) + .32), hi = [0, 1, 2].map(j => Math.max(a[j], b[j]) + .68), m = [p[0], p[1], p[2], 100, 4, 0, 0, 0];
      for (let d = 0; d < 6; d++) { const n0 = S.n, l = [170, 170, 130, 205, 180, 180][d]; for (const v of QUAD[d]) S.v(lo[0] + v[0] * (hi[0] - lo[0]), lo[1] + v[1] * (hi[1] - lo[1]), lo[2] + v[2] * (hi[2] - lo[2]), d, m, 255, l, l, l, 0); S.q(n0); }
    }
    return S;
  }

  // ---------------------------------------------------------------- shading: same recipe as the still pictures
  const VS = `attribute float aD; attribute vec4 aC; attribute vec4 aL; attribute vec4 aM; varying vec3 vP; varying vec4 vC; varying vec3 vL; varying vec4 vM; varying float vD; varying vec3 vE;
  void main(){ vP = position; vC = aC; vL = pow(aL.rgb, vec3(2.2)) * ${LMAX.toFixed(3)}; vM = aM; vD = aD; vec4 w = modelMatrix * vec4(position, 1.); vE = cameraPosition - w.xyz; gl_Position = projectionMatrix * viewMatrix * w; }`;
  const FS = `precision highp float; varying vec3 vP; varying vec4 vC; varying vec3 vL; varying vec4 vM; varying float vD; varying vec3 vE;
  uniform float ex, pass, dim; uniform vec4 pad; uniform vec3 bg;
  float h1(vec2 p){ p = fract(p * vec2(.1031, .1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x); }
  vec3 aces(vec3 x){ return clamp((x * (2.51 * x + .03)) / (x * (2.43 * x + .59) + .14), 0., 1.); }
  void main(){
    float d = floor(vD + .5); vec3 N = d < .5 ? vec3(-1,0,0) : d < 1.5 ? vec3(1,0,0) : d < 2.5 ? vec3(0,-1,0) : d < 3.5 ? vec3(0,1,0) : d < 4.5 ? vec3(0,0,-1) : vec3(0,0,1);
    vec2 uv = d < 1.5 ? vP.zy : d < 3.5 ? vP.xz : vP.xy; float al = d < 1.5 ? vP.x : d < 3.5 ? vP.y : vP.z; float sl = floor(al - dot(N, vec3(1.)) * .5);
    vec2 cell = floor(uv), f = fract(uv), t = min(floor(f * 16.), 15.); vec2 fw = fwidth(uv) * 16.; float far = clamp((max(fw.x, fw.y) - .5) * .9, 0., 1.), a = vC.a;
    vec2 id = cell + vec2(sl * 17., sl * 31.) + 200.; float n = h1(id * 7.13 + t * 1.7 + .5) - .5, n2 = h1(floor(t * .5) * 3.1 + vM.x * .37 + 11.) - .5;
    float noise = vM.x * .01, edge = vM.y * .01, pt = floor(vM.z + .5), k = 1. + noise * 1.1 * (n + n2) * (1. - far), bd = (t.x < .5 || t.y < .5 || t.x > 14.5 || t.y > 14.5) ? 1. : 0.;
    vec3 c = pow(vC.rgb, vec3(2.2)); k *= 1. - edge * mix(bd, .234, far); bd = mix(bd, .234, far);
    if (pt == 1.) { float g = t.x + t.y; a = min(1., a + .42 * bd); if (bd < .5 && (g == 9. || g == 10.) && t.x > 2. && t.x < 7. && far < .5) a = min(1., a + .16); }
    else if (pt == 2.) { if (mod(t.y, 4.) < .5) k *= mix(.74, .94, far); }
    else if (pt == 3.) { if (mod(t.y, 8.) < .5 || mod(t.x + floor(t.y / 8.) * 8., 16.) < .5) k *= mix(.70, .95, far); }
    else if (pt == 4. || pt == 5.) { vec2 e2 = min(t, 15. - t); float e = min(e2.x, e2.y); vec3 gr = vec3(.17, .18, .20); if (!(e >= 5. || (pt == 4. && e == 3.))) c = (e == 4. || e == 0.) ? gr * .45 : gr; }
    else if (pt == 7.) { if (mod(t.x, 4.) < 1. || mod(t.y, 4.) < 1.) k *= mix(.55, .8, far); }
    else if (pt == 8.) { float m8 = mod(t.x, 8.); if (m8 > 2.5 && m8 < 4.5) k *= .82; }
    float e = vM.w * .02, co = abs(dot(normalize(vE), N)); vec3 L = e > 0. ? c * c * e * 1.5 * (.6 + .4 * co) * k : c * k * vL;                     // squared colour: glowing glass keeps its hue L *= ex * .82 * dim;
    float gl = e > 0. ? clamp((max(L.r, max(L.g, L.b)) - .18) * .95, 0., 1.) : 0.; if (e > 0.) a = max(a, .8);
    vec3 o = pow(aces(L), vec3(1. / 2.2));
    if (pad.z > 0.) { vec2 q = max(max(pad.xy - vP.xz, vP.xz - pad.zw), 0.); o = mix(o, bg, smoothstep(.5, 6.6, length(q))); }
    if (pass > .5) gl_FragColor = vec4(0., 0., 0., gl * a); else gl_FragColor = vec4(o, pass < -.5 ? a : gl);
  }`;
  const PV = `varying vec2 u; void main(){ u = uv; gl_Position = vec4(position.xy, 0., 1.); }`;
  const PF = {
    pick: `precision highp float; varying vec2 u; uniform sampler2D a; uniform vec2 px; void main(){ vec3 s = vec3(0.); for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) { vec4 c = texture2D(a, u + px * vec2(float(i), float(j))); s += c.rgb * c.a; } gl_FragColor = vec4(s * .25, 1.); }`,
    blur: `precision highp float; varying vec2 u; uniform sampler2D a; uniform vec2 px; void main(){ vec3 s = texture2D(a, u).rgb * .196; float w[4]; w[0] = .175; w[1] = .121; w[2] = .066; w[3] = .040; for (int i = 0; i < 4; i++) { float k = float(i) * 1.6 + 1.3; s += (texture2D(a, u + px * k).rgb + texture2D(a, u - px * k).rgb) * w[i]; } gl_FragColor = vec4(s, 1.); }`,
    mix: `precision highp float; varying vec2 u; uniform sampler2D a, b, c; uniform float k; void main(){ vec3 s = texture2D(a, u).rgb, g = texture2D(b, u).rgb * .55 + texture2D(c, u).rgb * .75; gl_FragColor = vec4(1. - (1. - s) * (1. - min(g * k, 1.)), 1.); }`
  };

  function stage(canvas, o = {}) {
    const r = new T.WebGLRenderer({ canvas, antialias: true, premultipliedAlpha: false, preserveDrawingBuffer: !!o.keep, powerPreference: 'high-performance' }), gl2 = r.capabilities.isWebGL2; r.autoClear = false; r.outputEncoding = T.LinearEncoding;
    const bg = new T.Color(o.bg ?? 0x0f1417), scene = new T.Scene(), cam = new T.PerspectiveCamera(45, 1, .1, 400), U = { ex: { value: 1.1 }, dim: { value: 1 }, bg: { value: bg }, none: new T.Vector4(0, 0, 0, 0), pad: new T.Vector4(0, 0, 0, 0) };
    const ext = { derivatives: true }, mk = (pass, x = {}, pad) => new T.ShaderMaterial({ vertexShader: VS, fragmentShader: FS, extensions: ext, uniforms: { ex: U.ex, dim: U.dim, bg: U.bg, pass: { value: pass }, pad: { value: pad || U.none } }, ...x });
    const see = { transparent: true, depthWrite: false, blending: T.CustomBlending, blendSrc: T.SrcAlphaFactor, blendDst: T.OneMinusSrcAlphaFactor, blendSrcAlpha: T.ZeroFactor, blendDstAlpha: T.OneFactor };
    const M = { solid: mk(0), ctx: mk(0, {}, U.pad), glass: mk(-1, see), glowA: mk(-1, see), glowB: mk(1, { ...see, blendSrc: T.ZeroFactor, blendDst: T.OneFactor, blendSrcAlpha: T.OneFactor, blendDstAlpha: T.OneFactor }), pipe: mk(0), ghost: mk(-1, { ...see, depthFunc: T.GreaterDepth, blendSrc: T.ConstantAlphaFactor ?? T.SrcAlphaFactor }) };
    M.ghost = new T.ShaderMaterial({ vertexShader: 'attribute vec4 aC; varying vec3 c; void main(){ c = aC.rgb; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }', fragmentShader: 'varying vec3 c; void main(){ gl_FragColor = vec4(c, .42); }', ...see, depthFunc: T.GreaterDepth });
    // post: glow
    const quad = new T.Mesh(new T.PlaneGeometry(2, 2)), ps = new T.Scene(), pc = new T.OrthographicCamera(-1, 1, 1, -1, 0, 1); quad.frustumCulled = false; ps.add(quad);
    const P = {}; for (const k in PF) P[k] = new T.ShaderMaterial({ vertexShader: PV, fragmentShader: PF[k], depthTest: false, depthWrite: false, uniforms: { a: { value: null }, b: { value: null }, c: { value: null }, px: { value: new T.Vector2() }, k: { value: 1 } } });
    let main = null, b1, b2, b3, b4, W = 0, H = 0; const tp = { minFilter: T.LinearFilter, magFilter: T.LinearFilter, format: T.RGBAFormat, depthBuffer: false, stencilBuffer: false };
    function size(w, h, dpr) {
      r.setPixelRatio(dpr); r.setSize(w, h, false); cam.aspect = w / h; cam.updateProjectionMatrix(); W = Math.round(w * dpr); H = Math.round(h * dpr); [main, b1, b2, b3, b4].forEach(t => t && t.dispose()); main = null;
      if (!gl2 || o.plain) return;
      const mo = { minFilter: T.LinearFilter, magFilter: T.LinearFilter, format: T.RGBAFormat, stencilBuffer: false }; main = new T.WebGLMultisampleRenderTarget(W, H, mo); main.samples = 4;
      const q = [Math.max(2, W >> 2), Math.max(2, H >> 2)], s = [Math.max(2, W >> 4), Math.max(2, H >> 4)]; b1 = new T.WebGLRenderTarget(...q, tp); b2 = new T.WebGLRenderTarget(...q, tp); b3 = new T.WebGLRenderTarget(...s, tp); b4 = new T.WebGLRenderTarget(...s, tp);
    }
    const run = (m, src, dst, x, y) => { quad.material = m; m.uniforms.a.value = src.texture; m.uniforms.px.value.set(x, y); r.setRenderTarget(dst); r.render(ps, pc); };
    function draw() {
      r.setClearColor(bg, main ? 0 : 1); r.setRenderTarget(main); r.clear(); r.render(scene, cam);
      if (!main) return;
      run(P.pick, main, b1, 1 / W, 1 / H); run(P.pick, { texture: b1.texture }, b3, 1.5 / b1.width, 1.5 / b1.height);
      run(P.blur, b1, b2, 1 / b1.width, 0); run(P.blur, b2, b1, 0, 1 / b1.height); for (let i = 0; i < 2; i++) { run(P.blur, b3, b4, 1 / b3.width, 0); run(P.blur, b4, b3, 0, 1 / b3.height); }
      P.mix.uniforms.b.value = b1.texture; P.mix.uniforms.c.value = b3.texture; run(P.mix, main, null, 0, 0);
    }
    const root = new T.Group(); scene.add(root); let parts = [];
    function wipe() { for (const m of parts) { root.remove(m); m.geometry.dispose(); } parts = []; }
    function show(R, cut) {
      wipe(); const m = mesh(R, cut), add = (S, mat, ord, name) => { if (!S.n) return; const q = new T.Mesh(S.g || (S.g = S.geo()), mat); q.renderOrder = ord; q.frustumCulled = false; q.name = name; root.add(q); parts.push(q); };
      U.ex.value = R.ex; U.pad.set(R.lo[0], R.lo[2], R.hi[0] + 1, R.hi[2] + 1);
      add(m.solid, M.solid, 0, 'solid'); add(m.ctx, M.ctx, 0, 'deck'); add(m.glass, M.glass, 3, 'glass'); add(m.glowg, M.glowA, 4, 'glow'); add(m.glowg, M.glowB, 5, 'glow'); return m;
    }
    let pm = []; function line(R, on) { for (const m of pm) { root.remove(m); m.geometry.dispose(); } pm = []; if (!on || !R.pipes.length) return; const g_ = pipes(R).geo(); for (const [m, k] of [[M.pipe, 1], [M.ghost, 6]]) { const q = new T.Mesh(g_, m); q.renderOrder = k; q.frustumCulled = false; root.add(q); pm.push(q); } }
    return { r, scene, cam, U, M, P, size, draw, show, line, bg, gl2 };
  }

  // ---------------------------------------------------------------- first block hit by a line of sight
  function hit(R, o, d, cut, max = 400) {
    const [nx, ny, nz] = R.n, p = [o[0] - R.o[0], o[1] - R.o[1], o[2] - R.o[2]], N = [nx, ny, nz]; let t = 0;
    for (let a = 0; a < 3; a++) if (d[a]) { const a0 = (0 - p[a]) / d[a], a1 = (N[a] - p[a]) / d[a]; t = Math.max(t, Math.min(a0, a1)); } else if (p[a] < 0 || p[a] > N[a]) return null;
    t += 1e-4; const c = p.map((v, a) => Math.floor(v + d[a] * t)), s = d.map(Math.sign), tm = [0, 1, 2].map(a => d[a] ? ((c[a] + (s[a] > 0 ? 1 : 0)) - p[a]) / d[a] : 1e9), td = d.map(v => v ? Math.abs(1 / v) : 1e9);
    for (let i = 0; i < 900 && t < max; i++) {
      const w = [c[0] + R.o[0], c[1] + R.o[1], c[2] + R.o[2]], k = R.get(...c);
      if (k && w[1] <= cut.h && (w[2] <= cut.z || w[1] <= 0)) {
        if (R.flag[k] !== 3) return { cell: w, type: k, t };
        const q = p.map((v, a) => v - c[a]); let best = 1e9;                                 // shaped block: test its boxes
        for (let b = R.types[k][2]; b < R.types[k][3]; b++) { const B = R.boxes[b]; let n0 = -1e9, f0 = 1e9; for (let a = 0; a < 3; a++) { let u = (B[a] / 16 - q[a]) / (d[a] || 1e-9), v = (B[a + 3] / 16 - q[a]) / (d[a] || 1e-9); if (u > v) [u, v] = [v, u]; n0 = Math.max(n0, u); f0 = Math.min(f0, v); } if (n0 <= f0 && f0 > 0) best = Math.min(best, n0); }
        if (best < 1e9) return { cell: w, type: k, t: best };
      }
      const a = tm[0] < tm[1] ? tm[0] < tm[2] ? 0 : 2 : tm[1] < tm[2] ? 1 : 2; t = tm[a]; tm[a] += td[a]; c[a] += s[a]; if (c[a] < 0 && s[a] < 0 || c[a] >= N[a] && s[a] > 0) return null;
    }
    return null;
  }

  // ---------------------------------------------------------------- walking: a body .5 wide and 1.8 high that steps up one block
  function walker(R) {
    const boxes = (x, y, z) => { const t = R.get(x - R.o[0], y - R.o[1], z - R.o[2]); if (!t) return []; const n = R.names[t]; if (R.flag[t] !== 3) return n[0].startsWith('Cloud') || n[1].includes('aercloud') ? [] : [[0, 0, 0, 1, 1, 1]]; if (/flower|mushroom|tallgrass|vine|rail|ladder|carpet|snow_layer/.test(n[1])) return []; const T_ = R.types[t], o = []; for (let b = T_[2]; b < T_[3]; b++) o.push(R.boxes[b].slice(0, 6).map(v => v / 16)); return o; };
    const W = .28, free = (x, y, z, h = 1.8) => { for (let X = Math.floor(x - W); X <= Math.floor(x + W); X++) for (let Z = Math.floor(z - W); Z <= Math.floor(z + W); Z++) for (let Y = Math.floor(y); Y <= Math.floor(y + h); Y++) for (const b of boxes(X, Y, Z)) if (x + W > X + b[0] && x - W < X + b[3] && y + h > Y + b[1] && y < Y + b[4] - .001 && z + W > Z + b[2] && z - W < Z + b[5]) return false; return true; };
    const under = (x, y, z) => { let best = -99; for (let X = Math.floor(x - W); X <= Math.floor(x + W); X++) for (let Z = Math.floor(z - W); Z <= Math.floor(z + W); Z++) for (let Y = Math.floor(y + .01); Y >= Math.max(R.o[1], Math.floor(y) - 24); Y--) { let got = false; for (const b of boxes(X, Y, Z)) if (x + W > X + b[0] && x - W < X + b[3] && z + W > Z + b[2] && z - W < Z + b[5] && Y + b[4] <= y + .011) { best = Math.max(best, Y + b[4]); got = true; } if (got) break; } return best; };
    const inside = (x, z) => x > R.o[0] + 2.2 && z > R.o[2] + 2.2 && x < R.o[0] + R.n[0] - 2.2 && z < R.o[2] + R.n[2] - 2.2;
    return { free, under, move(p, dx, dz) { for (const [a, b] of [[dx, 0], [0, dz]]) { if (!a && !b) continue; const x = p.x + a, z = p.z + b; if (!inside(x, z)) continue; for (const up of [0, .55, 1.02]) if (free(x, p.y + up + .001, z) && (up === 0 || free(p.x, p.y + up + .001, p.z))) { p.x = x; p.z = z; if (up) { const u = under(x, p.y + up + .01, z); if (u > p.y) p.y = u; } break; } } const u = under(p.x, p.y + .02, p.z); p.to = u > -50 ? u : p.y; } };
  }
  g.View = { read, inflate, mesh, stage, hit, walker };
})(self);
