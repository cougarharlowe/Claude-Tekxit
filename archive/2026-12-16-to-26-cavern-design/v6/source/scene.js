// Lighting, materials and mesh building shared by the page and the still pictures.
(function (g) {
  const T = g.THREE;
  function patch(mat) {
    mat.onBeforeCompile = s => {
      s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute float glow; varying float vGlow; varying vec3 vW; varying vec3 vNn;')
        .replace('#include <begin_vertex>', '#include <begin_vertex>\nvGlow = glow; vW = position * .0625; vNn = normal;');
      s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying float vGlow; varying vec3 vW; varying vec3 vNn;')
        .replace('#include <dithering_fragment>', `
          vec3 an = abs(vNn); vec2 gp = an.y > .5 ? vW.xz : (an.x > .5 ? vW.zy : vW.xy);
          vec2 fw = fwidth(gp); vec2 gd = abs(fract(gp - .5) - .5) / max(fw, 1e-4);
          float ln = 1. - min(min(gd.x, gd.y), 1.); float fade = clamp(1.1 - max(fw.x, fw.y) * 4., 0., 1.);
          gl_FragColor.rgb *= 1. - ln * fade * .16;
          gl_FragColor.rgb = mix(gl_FragColor.rgb, diffuseColor.rgb * 1.18, vGlow > .9 ? 1. : 0.);
          #include <dithering_fragment>`);
    };
    return mat;
  }
  const solid = () => patch(new T.MeshLambertMaterial({ vertexColors: true }));
  const glass = (o = .42) => patch(new T.MeshLambertMaterial({ vertexColors: true, transparent: true, opacity: o, depthWrite: false, side: T.DoubleSide }));
  function geo(b) {
    const q = new T.BufferGeometry();
    q.setAttribute('position', new T.BufferAttribute(b.p, 3));
    q.setAttribute('normal', new T.BufferAttribute(b.n, 3));
    q.setAttribute('color', new T.BufferAttribute(b.c, 3, true)); q.setAttribute('glow', new T.BufferAttribute(b.g, 1));
    q.setIndex(new T.BufferAttribute(b.i, 1)); return q;
  }
  function stage(canvas, o = {}) {
    const r = new T.WebGLRenderer({ canvas, antialias: true, alpha: !!o.alpha, preserveDrawingBuffer: !!o.keep, powerPreference: 'high-performance' });
    r.outputEncoding = T.LinearEncoding;
    r.setClearColor(o.bg ?? 0x101417, o.alpha ? 0 : 1);
    const s = new T.Scene(), cam = new T.PerspectiveCamera(o.fov ?? 35, 1, 1, 3000);
    s.add(new T.HemisphereLight(0xdfeaf2, 0x5a4e46, o.hemi ?? .68));
    const sun = new T.DirectionalLight(0xfff0dc, o.sun ?? .52); s.add(sun); s.add(sun.target);
    if (o.shadow !== false) {
      r.shadowMap.enabled = true; r.shadowMap.type = T.PCFSoftShadowMap; r.shadowMap.autoUpdate = false;
      sun.castShadow = true; sun.shadow.mapSize.set(o.map ?? 4096, o.map ?? 4096); sun.shadow.bias = -.0006; sun.shadow.normalBias = .6;
    }
    const mS = solid(), mG = glass(), mP = glass(.8);
    function light(c, rad, dir = [-.55, 1, .42]) {
      sun.target.position.set(...c); const L = Math.hypot(...dir);
      sun.position.set(c[0] + dir[0] / L * rad * 2, c[1] + dir[1] / L * rad * 2, c[2] + dir[2] / L * rad * 2);
      const k = sun.shadow.camera; k.left = k.bottom = -rad; k.right = k.top = rad; k.near = 1; k.far = rad * 4; k.updateProjectionMatrix(); r.shadowMap.needsUpdate = true;
    }
    function group(m, floor) {
      const G = new T.Group();
      m.forEach((b, i) => { if (!b) return; const q = new T.Mesh(geo(b), i ? floor ? mP : mG : mS); q.scale.setScalar(1 / 16); if (i) q.renderOrder = 2; else { q.castShadow = q.receiveShadow = true; } G.add(q); });
      s.add(G); return G;
    }
    return { r, s, cam, sun, light, group, mS, mG, mP };
  }
  g.Stage = stage;
})(self);
