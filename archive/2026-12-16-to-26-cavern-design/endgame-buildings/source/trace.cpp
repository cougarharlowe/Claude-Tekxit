// Small voxel path tracer for the room pictures, and a light baker for the 3D viewer.
// g++ -O3 -march=native -ffast-math -fopenmp trace.cpp -o trace
#include <cstdio>
#include <cstdlib>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <vector>
#include <string>
#include <algorithm>
#include <omp.h>
using namespace std;
struct V { float x, y, z; };
static inline V operator+(V a, V b) { return {a.x + b.x, a.y + b.y, a.z + b.z}; }
static inline V operator-(V a, V b) { return {a.x - b.x, a.y - b.y, a.z - b.z}; }
static inline V operator*(V a, V b) { return {a.x * b.x, a.y * b.y, a.z * b.z}; }
static inline V operator*(V a, float s) { return {a.x * s, a.y * s, a.z * s}; }
static inline float dot(V a, V b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
static inline V cross(V a, V b) { return {a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x}; }
static inline V norm(V a) { return a * (1.f / sqrtf(dot(a, a))); }
static inline float lum(V a) { return .2126f * a.x + .7152f * a.y + .0722f * a.z; }
static inline float &ax(V &v, int i) { return (&v.x)[i]; }
static inline float axc(const V &v, int i) { return (&v.x)[i]; }

struct Mat { V alb, em; float alpha, noise, edge; int pat; };
struct Box { V a, b; int mat; };
struct Type { int flag, mat, b0, b1; };          // flag 0 empty, 1 full opaque, 2 full glass, 3 boxes
struct Quad { V o, u, v, n; V em; float area, pw; int cell; };
int nx, ny, nz; vector<Mat> M; vector<Box> B; vector<Type> Ty; vector<uint16_t> G; vector<Quad> Q;
vector<float> cdf; vector<int> cdfAt; int NQ;
float envTop[3] = {.30f, .36f, .46f}, envBot[3] = {.05f, .06f, .08f}; V sunD = {.35f, .85f, .4f}, sunC = {0, 0, 0}; float sunR = .10f; V bgc = {.010f, .013f, .017f};

struct R { uint32_t s; float f() { s ^= s << 13; s ^= s >> 17; s ^= s << 5; return (s >> 8) * (1.f / 16777216.f); } };
static inline uint32_t hsh(uint32_t a) { a ^= a >> 16; a *= 0x7feb352d; a ^= a >> 15; a *= 0x846ca68b; a ^= a >> 16; return a; }
static inline int id(int x, int y, int z) { return (y * nz + z) * nx + x; }
static inline int ty(int x, int y, int z) { return (unsigned)x < (unsigned)nx && (unsigned)y < (unsigned)ny && (unsigned)z < (unsigned)nz ? G[id(x, y, z)] : 0; }

struct Hit { float t; V p, n; int mat, a, cell; bool full; };

static bool boxes(const Type &T, V o, V d, V inv, int x, int y, int z, float t0, float t1, Hit &h) {
  float best = t1; bool ok = false;
  for (int i = T.b0; i < T.b1; i++) {
    const Box &b = B[i]; float n0 = -1e9f, f0 = 1e9f; int a0 = 0;
    float lo[3] = {x + b.a.x, y + b.a.y, z + b.a.z}, hi[3] = {x + b.b.x, y + b.b.y, z + b.b.z};
    for (int a = 0; a < 3; a++) {
      float t1_ = (lo[a] - axc(o, a)) * axc(inv, a), t2_ = (hi[a] - axc(o, a)) * axc(inv, a);
      if (t1_ > t2_) swap(t1_, t2_);
      if (t1_ > n0) { n0 = t1_; a0 = a; }
      f0 = min(f0, t2_);
    }
    if (n0 <= f0 && n0 > t0 && n0 < best) { best = n0; ok = true; h.t = n0; h.a = a0; h.n = {0, 0, 0}; ax(h.n, a0) = axc(d, a0) > 0 ? -1.f : 1.f; h.mat = b.mat; h.full = false; }
  }
  return ok;
}
// next surface from o along d. skips the inside of the glass the ray is in.
static bool nextHit(V o, V d, float tmax, Hit &h) {
  V inv = {1.f / (fabsf(d.x) < 1e-9f ? 1e-9f : d.x), 1.f / (fabsf(d.y) < 1e-9f ? 1e-9f : d.y), 1.f / (fabsf(d.z) < 1e-9f ? 1e-9f : d.z)};
  float t = 0; float N[3] = {(float)nx, (float)ny, (float)nz}; int la = -1;
  float t0 = 0, t1 = tmax;
  for (int a = 0; a < 3; a++) { float p = (0 - axc(o, a)) * axc(inv, a), q = (N[a] - axc(o, a)) * axc(inv, a); if (p > q) swap(p, q); if (p > t0) { t0 = p; la = a; } t1 = min(t1, q); }
  if (t0 >= t1) return false;
  t = t0; V p = o + d * (t + 1e-5f); int c[3] = {min(nx - 1, max(0, (int)floorf(p.x))), min(ny - 1, max(0, (int)floorf(p.y))), min(nz - 1, max(0, (int)floorf(p.z)))}, st[3]; float tm[3], td[3];
  for (int a = 0; a < 3; a++) { st[a] = axc(d, a) > 0 ? 1 : -1; td[a] = fabsf(axc(inv, a)); tm[a] = ((c[a] + (st[a] > 0 ? 1 : 0)) - axc(o, a)) * axc(inv, a); }
  int prev = 0; bool first = true;
  int S[3] = {1, nx * nz, nx}; int k = id(c[0], c[1], c[2]);
  for (;;) {
    int g = G[k];
    if (g) {
      const Type &T = Ty[g];
      if (T.flag == 3) {
        float te = min(tm[0], min(tm[1], tm[2]));
        if (boxes(T, o, d, inv, c[0], c[1], c[2], max(t - 1e-4f, 2e-4f), min(te + 1e-4f, tmax), h)) { h.p = o + d * h.t; h.cell = k; return true; }
      } else if (!first || la >= 0) {
        if (!(T.flag == 2 && g == prev)) {
          if (t >= tmax) return false;
          h.t = t; h.a = la; h.n = {0, 0, 0}; ax(h.n, la) = -(float)st[la]; h.mat = T.mat; h.full = true; h.p = o + d * t; h.cell = k; return true;
        }
      }
    }
    prev = g; first = false;
    int a = tm[0] < tm[1] ? (tm[0] < tm[2] ? 0 : 2) : (tm[1] < tm[2] ? 1 : 2);
    t = tm[a]; if (t >= t1) return false;
    c[a] += st[a]; if (c[a] < 0 || c[a] >= (int)N[a]) return false;
    k += st[a] * S[a]; tm[a] += td[a]; la = a;
  }
}
static inline void uvOf(const Hit &h, float &u, float &v) {
  V p = h.p; if (h.a == 0) { u = p.z; v = p.y; } else if (h.a == 1) { u = p.x; v = p.z; } else { u = p.x; v = p.y; }
}
// pixel look: 16x16 texels per block with a little noise, thin dark joint, simple patterns
static V tex(const Mat &m, const Hit &h, float &al) {
  float u, v; uvOf(h, u, v); float fu = u - floorf(u), fv = v - floorf(v); int iu = (int)(fu * 16), iv = (int)(fv * 16); iu = min(iu, 15); iv = min(iv, 15);
  uint32_t q = hsh((uint32_t)((int)floorf(u) * 73856093) ^ (uint32_t)((int)floorf(v) * 19349663) ^ (uint32_t)(((int)floorf(axc(h.p, h.a) - axc(h.n, h.a) * .5f)) * 83492791));
  float n = (hsh(q ^ (iu * 131 + iv * 7919)) & 255) / 255.f - .5f, n2 = (hsh((iu / 2) * 911 + (iv / 2) * 3571 + (h.mat * 17)) & 255) / 255.f - .5f;
  V c = m.alb; float f = 1 + m.noise * (n * 1.1f + n2 * 1.1f); bool bd = iu == 0 || iv == 0 || iu == 15 || iv == 15; al = m.alpha;
  if (bd) f *= 1 - m.edge;
  if (m.pat == 1) { if (bd) al = min(1.f, m.alpha + .42f); else if (((iu + iv) == 9 || (iu + iv) == 10) && iu > 2 && iu < 7) al = min(1.f, m.alpha + .16f); }
  else if (m.pat == 2) { if (iv % 4 == 0) f *= .74f; }                                                        // planks
  else if (m.pat == 3) { if (iv % 8 == 0 || (iu + (iv / 8) * 8) % 16 == 0) f *= .70f; }                       // bricks
  else if (m.pat == 4 || m.pat == 5) {                                                                        // hatch, controller: grey casing round a coloured middle
    int e = min(min(iu, 15 - iu), min(iv, 15 - iv)); V gr = {.17f, .18f, .20f};
    if (e >= 5 || (m.pat == 4 && e == 3)) return c * f; if (e == 4 || e == 0) return gr * (.45f * f); return gr * f;
  } else if (m.pat == 6) { int s = (iu + iv) / 4 % 2; if (s) return V{.02f, .02f, .022f}; }                     // hazard
  else if (m.pat == 7) { if ((iu % 4) < 1 || (iv % 4) < 1) f *= .55f; }                                       // vents
  else if (m.pat == 8) { if (iu % 8 == 3 || iu % 8 == 4) f *= .82f; }                                          // pillar
  return c * f;
}
static V sky(V d) { float t = max(0.f, min(1.f, d.y * .5f + .5f)); t = t * t * (3 - 2 * t); return {envBot[0] + (envTop[0] - envBot[0]) * t, envBot[1] + (envTop[1] - envBot[1]) * t, envBot[2] + (envTop[2] - envBot[2]) * t}; }
static inline V tintOf(const Mat &m) { float k = max(m.alb.x, max(m.alb.y, m.alb.z)) + 1e-3f; V c = m.alb * (1.f / k); float s = .62f; return {1 - s + s * c.x, 1 - s + s * c.y, 1 - s + s * c.z}; }
static V transmit(V o, V d, float dist, R &r) {
  V T = {1, 1, 1}; float left = dist;
  for (int i = 0; i < 40; i++) {
    Hit h; if (!nextHit(o, d, left, h)) return T;
    const Mat &m = M[h.mat]; if (m.alpha >= 1) return {0, 0, 0};
    float al; tex(m, h, al); T = T * tintOf(m) * (1 - al * .8f); float s = h.t + 2e-4f; o = o + d * s; left -= s; if (left <= 0 || lum(T) < .01f) return T;
  }
  return T;
}
static inline V cosDir(V n, R &r) {
  float a = 6.2831853f * r.f(), z = r.f() * 2 - 1, s = sqrtf(max(0.f, 1 - z * z)); V v = {n.x + s * cosf(a), n.y + s * sinf(a), n.z + z}; float l = dot(v, v); return l < 1e-8f ? n : v * (1.f / sqrtf(l));
}
static V direct(V p, V n, int cell, R &r) {
  V L = {0, 0, 0};
  if (NQ) {
    int c = cdfAt[cell]; float pk; int i;
    if (c >= 0) { const float *C = &cdf[(size_t)c * NQ]; float u = r.f() * C[NQ - 1]; i = lower_bound(C, C + NQ, u) - C; if (i >= NQ) i = NQ - 1; pk = (C[i] - (i ? C[i - 1] : 0)) / C[NQ - 1]; }
    else { i = min(NQ - 1, (int)(r.f() * NQ)); pk = 1.f / NQ; }
    const Quad &q = Q[i]; V s = q.o + q.u * r.f() + q.v * r.f(); V d = s - p; float d2 = dot(d, d), l = sqrtf(d2); d = d * (1 / l); float c1 = dot(n, d), c2 = -dot(q.n, d);
    if (c1 > 0 && c2 > 0 && pk > 0) { V T = transmit(p, d, l - 2e-3f, r); if (T.x + T.y + T.z > 0) L = L + T * q.em * (c1 * c2 * q.area / (max(d2, .04f) * pk * 3.14159f)); }
  }
  if (sunC.x + sunC.y + sunC.z > 0) {
    V a = fabsf(sunD.y) < .9f ? V{0, 1, 0} : V{1, 0, 0}; V u = norm(cross(a, sunD)), w = cross(sunD, u); float t = 6.2831853f * r.f(), q = sunR * sqrtf(r.f()); V d = norm(sunD + u * (q * cosf(t)) + w * (q * sinf(t))); float c = dot(n, d);
    if (c > 0) L = L + transmit(p, d, 1e4f, r) * sunC * c;
  }
  return L;
}
struct Aov { V alb, n; float d; };
static V path(V o, V d, R &r, Aov *A, int maxb, bool camera) {
  V L = {0, 0, 0}, T = {1, 1, 1}; bool spec = true; int pass = 0, bn = 0; V pre = {1, 1, 1}; float dist = 0; bool got = false;
  for (;;) {
    Hit h; if (!nextHit(o, d, 1e6f, h)) { V s = (camera && !got && spec && bn == 0) ? bgc : sky(d); L = L + T * s; if (A && !got) { A->alb = {1, 1, 1}; A->n = {0, 0, 0}; A->d = 1e4f; got = true; } break; }
    const Mat &m = M[h.mat]; float al; V c = tex(m, h, al); float co = fabsf(dot(d, h.n)); dist += h.t;
    bool emi = m.em.x + m.em.y + m.em.z > 0;
    if (m.alpha < 1) {
      float F = .04f + .96f * powf(1 - co, 5.f); F *= .7f;
      if (emi && spec) { L = L + T * m.em * (al * .9f + .1f); }
      if (r.f() < F) { d = d - h.n * (2 * dot(d, h.n)); o = h.p + h.n * 1e-3f; spec = true; if (++pass > 30) break; continue; }
      if (r.f() >= al || emi) { V t = tintOf(m); T = T * t * (emi ? (1 - al) : 1.f); o = h.p + d * 2e-4f; if (++pass > 30 || lum(T) < .01f) break; continue; }
    } else if (emi) {
      if (spec) L = L + T * m.em * (.55f + .45f * co) ;
      if (A && !got) { A->alb = {1, 1, 1}; A->n = h.n; A->d = dist; got = true; }
      break;
    }
    if (dot(d, h.n) > 0) h.n = h.n * -1.f;
    if (A && !got) { A->alb = c; A->n = h.n; A->d = dist; got = true; }
    V p = h.p + h.n * 1.5e-3f; int cx = min(nx - 1, max(0, (int)floorf(p.x))), cy = min(ny - 1, max(0, (int)floorf(p.y))), cz = min(nz - 1, max(0, (int)floorf(p.z)));
    V D = direct(p, h.n, id(cx, cy, cz), r); V a = T * c * D; if (bn > 0) { float l = lum(a); if (l > 6) a = a * (6 / l); } L = L + a;
    T = T * c; if (++bn >= maxb) break;
    float q = min(.95f, max(T.x, max(T.y, T.z))); if (bn > 2) { if (r.f() > q) break; T = T * (1 / q); }
    d = cosDir(h.n, r); o = p; spec = false;
  }
  if (A && !got) { A->alb = {1, 1, 1}; A->n = {0, 0, 0}; A->d = 1e4f; }
  return L;
}
static void lights() {
  static const V N[6] = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
  for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
    int g = ty(x, y, z); if (!g) continue; const Type &T = Ty[g];
    auto addq = [&](V a, V b, int m) {
      V e = M[m].em; if (e.x + e.y + e.z <= 0) return;
      for (int f = 0; f < 6; f++) {
        int A = f / 2; V o = {x + a.x, y + a.y, z + a.z}, s = b - a; Quad q; q.n = N[f];
        if (T.flag != 3) { int w = ty(x + (int)N[f].x, y + (int)N[f].y, z + (int)N[f].z); if (w && (Ty[w].flag == 1 || w == g)) continue; }
        if (f & 1) ax(o, A) += axc(s, A); q.o = o; q.u = q.v = {0, 0, 0}; ax(q.u, (A + 1) % 3) = axc(s, (A + 1) % 3); ax(q.v, (A + 2) % 3) = axc(s, (A + 2) % 3);
        q.area = axc(s, (A + 1) % 3) * axc(s, (A + 2) % 3); if (q.area < 1e-4f) continue; q.o = q.o + N[f] * 1e-3f; q.em = e * (M[m].alpha < 1 ? .55f : 1.f); q.pw = lum(q.em) * q.area; q.cell = id(x, y, z); Q.push_back(q);
      }
    };
    if (T.flag == 3) { for (int i = T.b0; i < T.b1; i++) addq(B[i].a, B[i].b, B[i].mat); } else addq({0, 0, 0}, {1, 1, 1}, T.mat);
  }
  NQ = Q.size(); cdfAt.assign((size_t)nx * ny * nz, -1); if (!NQ) return;
  // one light table per 4x4x4 block of cells: power over distance, with the strongest 600 lamps tested for sight
  const int BS = 4; int bx = (nx + BS - 1) / BS, by = (ny + BS - 1) / BS, bz = (nz + BS - 1) / BS; vector<vector<int>> pts((size_t)bx * by * bz);
  for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
    int g = ty(x, y, z); if (g && Ty[g].flag == 1) continue; bool nb = g != 0;
    for (int a = -1; a <= 1 && !nb; a++) for (int b = -1; b <= 1 && !nb; b++) for (int c = -1; c <= 1; c++) if (ty(x + a, y + b, z + c)) { nb = true; break; }
    if (nb) pts[((size_t)(y / BS) * bz + z / BS) * bx + x / BS].push_back(id(x, y, z));
  }
  vector<int> blk; for (size_t i = 0; i < pts.size(); i++) if (!pts[i].empty()) { for (int k : pts[i]) cdfAt[k] = blk.size(); blk.push_back(i); }
  cdf.resize((size_t)blk.size() * NQ);
#pragma omp parallel for schedule(dynamic, 4)
  for (size_t i = 0; i < blk.size(); i++) {
    auto &P = pts[blk[i]]; R r{hsh((uint32_t)i * 7 + 1) | 1}; V m = {0, 0, 0}; for (int k : P) m = m + V{k % nx + .5f, k / nx / nz + .5f, k / nx % nz + .5f}; m = m * (1.f / P.size());
    float *C = &cdf[i * NQ]; vector<float> w(NQ), t; float s = 0;
    for (int j = 0; j < NQ; j++) { const Quad &q = Q[j]; V c = q.o + (q.u + q.v) * .5f, d = c - m; float d2 = dot(d, d), l = sqrtf(d2) + 1e-4f, cs = -dot(q.n, d) / l; w[j] = q.pw / (d2 + 3.f) * (l < 5 ? max(cs, .35f) : cs < -.45f ? 0.f : max(cs, .06f)); }
    float lim = 0; if (NQ > 600) { t = w; nth_element(t.begin(), t.begin() + 600, t.end(), greater<float>()); lim = t[600]; }
    for (int j = 0; j < NQ; j++) if (w[j] > lim && w[j] > 0) {
      const Quad &q = Q[j]; float v = 0; V c = q.o + (q.u + q.v) * .5f;
      for (int n = 0; n < 3; n++) { int k = P[(int)(r.f() * P.size()) % P.size()]; V p = {k % nx + r.f(), k / nx / nz + r.f(), k / nx % nz + r.f()}, d = c - p; float l = sqrtf(dot(d, d)); if (l < 1) { v += 1; continue; } v += min(1.f, lum(transmit(p, d * (1 / l), l - 2e-3f, r)) * 1.2f); }
      w[j] *= .10f + .90f * v / 3;
    } else w[j] *= .45f;
    for (int j = 0; j < NQ; j++) { s += w[j]; C[j] = s; }
    if (s <= 0) for (int j = 0; j < NQ; j++) C[j] = j + 1.f;
  }
}
static bool load(const char *fn) {
  FILE *f = fopen(fn, "rb"); if (!f) return false; int32_t h[6]; if (fread(h, 4, 6, f) != 6) return false; nx = h[0]; ny = h[1]; nz = h[2]; int nt = h[3], nb = h[4], nm = h[5];
  Ty.resize(nt); B.resize(nb); M.resize(nm); G.resize((size_t)nx * ny * nz);
  size_t a = fread(Ty.data(), 16, nt, f), b = fread(B.data(), 28, nb, f), c = fread(M.data(), 40, nm, f), d = fread(G.data(), 2, G.size(), f); fclose(f); return a + b + c + d == (size_t)nt + nb + nm + G.size();
}
static float aces(float x) { return max(0.f, min(1.f, (x * (2.51f * x + .03f)) / (x * (2.43f * x + .59f) + .14f))); }

int main(int c, char **v) {
  // trace scene.bin render out.ppm w h spp px py pz ax ay az fov exposure env sun [bg r g b]
  // trace scene.bin bake faces.bin out.bin n env sun
  if (c < 4 || !load(v[1])) { fprintf(stderr, "bad input\n"); return 1; }
  string mode = v[2]; sunD = norm(sunD);
  if (mode == "render") {
    int W = atoi(v[4]), H = atoi(v[5]), spp = atoi(v[6]); V p = {(float)atof(v[7]), (float)atof(v[8]), (float)atof(v[9])}, at = {(float)atof(v[10]), (float)atof(v[11]), (float)atof(v[12])}; float fov = atof(v[13]), ex = atof(v[14]), env = atof(v[15]), sun = atof(v[16]);
    for (int i = 0; i < 3; i++) envTop[i] *= env, envBot[i] *= env; sunC = V{1.f, .93f, .82f} * sun; if (c > 19) bgc = {(float)atof(v[17]), (float)atof(v[18]), (float)atof(v[19])};
    lights(); fprintf(stderr, "lights %d\n", NQ);
    V fw = norm(at - p), rt = norm(cross(fw, {0, 1, 0})), up = cross(rt, fw); float k = tanf(fov * .5f * 3.14159265f / 180);
    vector<V> I(W * H), Al(W * H), Nn(W * H); vector<float> D(W * H), Va(W * H);
#pragma omp parallel for schedule(dynamic, 2)
    for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
      R r{hsh(y * W + x + 12345) | 1}; V s = {0, 0, 0}, sa = {0, 0, 0}, sn = {0, 0, 0}; float sd = 0, m1 = 0, m2 = 0;
      for (int i = 0; i < spp; i++) {
        float u = (2 * (x + r.f()) / W - 1) * k * W / H, w = (1 - 2 * (y + r.f()) / H) * k; V d = norm(fw + rt * u + up * w); Aov A; V L = path(p, d, r, &A, 5, true);
        float l = lum(L); if (!(l == l)) continue; if (l > 24) L = L * (24 / l);
        V q = {L.x / max(A.alb.x, .02f), L.y / max(A.alb.y, .02f), L.z / max(A.alb.z, .02f)}; float ql = min(lum(q), 60.f); s = s + q; sa = sa + A.alb; sn = sn + A.n; sd += A.d; m1 += ql; m2 += ql * ql;
      }
      float j = 1.f / spp; int o = y * W + x; I[o] = s * j; Al[o] = sa * j; Nn[o] = sn * j; D[o] = sd * j; m1 *= j; m2 *= j; Va[o] = max(0.f, m2 - m1 * m1) * j;
    }
    // edge-aware filter on light without colour
    vector<V> J(W * H); vector<float> Vb(W * H); const float K5[3] = {.375f, .25f, .0625f};
    for (int it = 0; it < 4; it++) {
      int st = 1 << it;
#pragma omp parallel for schedule(dynamic, 8)
      for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
        int o = y * W + x; V s = {0, 0, 0}; float w = 0, sv = 0; float l0 = lum(I[o]); float vs = 0, vw = 0; for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) { int X = x + a, Y = y + b; if (X < 0 || Y < 0 || X >= W || Y >= H) continue; float q = (a ? .5f : 1) * (b ? .5f : 1); vs += Va[Y * W + X] * q; vw += q; } float sl = 3.2f * sqrtf(vs / vw) + .015f * l0 + 1e-3f;
        for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) {
          int X = x + a * st, Y = y + b * st; if (X < 0 || Y < 0 || X >= W || Y >= H) continue; int q = Y * W + X; float g = K5[abs(a)] * K5[abs(b)];
          V dn = Nn[o] - Nn[q], da = Al[o] - Al[q]; float wn = expf(-dot(dn, dn) * 24), wd = expf(-fabsf(D[o] - D[q]) / (.06f * D[o] * .1f * st + .25f)), wl = expf(-fabsf(l0 - lum(I[q])) / sl); (void)da; float e = g * wn * wd * wl;
          s = s + I[q] * e; sv += Va[q] * e * e; w += e;
        }
        J[o] = s * (1 / w); Vb[o] = sv / (w * w);
      }
      I.swap(J); Va.swap(Vb);
    }
    for (int i = 0; i < W * H; i++) I[i] = I[i] * V{max(Al[i].x, .02f), max(Al[i].y, .02f), max(Al[i].z, .02f)} * ex;
    // bloom
    auto blur = [&](vector<V> &a, int w, int h, int r) { vector<V> b(a.size()); vector<float> g(r + 1); float sg = r / 2.4f, gs = 0; for (int i = 0; i <= r; i++) { g[i] = expf(-i * i / (2 * sg * sg)); gs += i ? 2 * g[i] : g[i]; }
#pragma omp parallel for
      for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { V s = {0, 0, 0}; for (int i = -r; i <= r; i++) s = s + a[y * w + min(w - 1, max(0, x + i))] * g[abs(i)]; b[y * w + x] = s * (1 / gs); }
#pragma omp parallel for
      for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { V s = {0, 0, 0}; for (int i = -r; i <= r; i++) s = s + b[min(h - 1, max(0, y + i)) * w + x] * g[abs(i)]; a[y * w + x] = s * (1 / gs); } };
    int w2 = W / 4, h2 = H / 4; vector<V> S(w2 * h2); for (int y = 0; y < h2; y++) for (int x = 0; x < w2; x++) { V s = {0, 0, 0}; for (int b = 0; b < 4; b++) for (int a = 0; a < 4; a++) { V q = I[(y * 4 + b) * W + x * 4 + a]; float l = lum(q), f = max(0.f, l - .85f) / (l + 1e-3f); f = min(f, 4.f / (l + 1e-3f)); s = s + q * f; } S[y * w2 + x] = s * (1 / 16.f); }
    vector<V> S1 = S, S2 = S; blur(S1, w2, h2, max(2, W / 260)); blur(S2, w2, h2, max(4, W / 70));
    FILE *f = fopen(v[3], "wb"); fprintf(f, "P6\n%d %d\n255\n", W, H); vector<uint8_t> o(W * H * 3);
    for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
      float fx = max(0.f, min(w2 - 1.001f, x / 4.f - .375f)), fy = max(0.f, min(h2 - 1.001f, y / 4.f - .375f)); int X = fx, Y = fy; float a = fx - X, b = fy - Y; auto smp = [&](vector<V> &q) { return (q[Y * w2 + X] * (1 - a) + q[Y * w2 + X + 1] * a) * (1 - b) + (q[(Y + 1) * w2 + X] * (1 - a) + q[(Y + 1) * w2 + X + 1] * a) * b; };
      V q = I[y * W + x] + smp(S1) * .16f + smp(S2) * .22f; float e[3] = {q.x, q.y, q.z}; for (int i = 0; i < 3; i++) o[(y * W + x) * 3 + i] = (uint8_t)(powf(aces(e[i] * .82f), 1 / 2.2f) * 255 + .5f);
    }
    fwrite(o.data(), 1, o.size(), f); fclose(f);
  } else {
    // faces.bin: int32 n, then n * (int32 cell, int32 dir) ; dir 0..5 = -x +x -y +y -z +z, 6 = whole cell average
    int n = atoi(v[5]); float env = atof(v[6]), sun = atof(v[7]); for (int i = 0; i < 3; i++) envTop[i] *= env, envBot[i] *= env; sunC = V{1.f, .93f, .82f} * sun; lights();
    FILE *f = fopen(v[3], "rb"); int32_t k; if (fread(&k, 4, 1, f) != 1) return 1; vector<int32_t> F(2 * (size_t)k); if (fread(F.data(), 8, k, f) != (size_t)k) return 1; fclose(f); vector<V> out(k);
    static const V N[6] = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
#pragma omp parallel for schedule(dynamic, 64)
    for (int i = 0; i < k; i++) {
      int q = F[2 * i], dr = F[2 * i + 1], x = q % nx, z = q / nx % nz, y = q / nx / nz; R r{hsh(i + 99) | 1}; V s = {0, 0, 0};
      for (int j = 0; j < n; j++) {
        V p = {x + r.f(), y + r.f(), z + r.f()}, nn; if (dr < 6) { nn = N[dr]; int A = dr / 2; ax(p, A) = (A == 0 ? x : A == 1 ? y : z) + ((dr & 1) ? 1.f + 1.5e-3f : -1.5e-3f); } else { nn = N[(int)(r.f() * 5.999f)]; }
        int cx = min(nx - 1, max(0, (int)floorf(p.x))), cy = min(ny - 1, max(0, (int)floorf(p.y))), cz = min(nz - 1, max(0, (int)floorf(p.z)));
        V L = direct(p, nn, id(cx, cy, cz), r); V d = cosDir(nn, r); V I2 = path(p, d, r, nullptr, 3, false); 
        Hit h; if (nextHit(p, d, 1e6f, h) && M[h.mat].em.x + M[h.mat].em.y > 0) I2 = {0, 0, 0};      // seen lamps are already counted by direct()
        float l = lum(I2); if (l > 8) I2 = I2 * (8 / l); l = lum(L); if (l > 30) L = L * (30 / l); if (l == l) s = s + L + I2;
      }
      out[i] = s * (1.f / n);
    }
    f = fopen(v[4], "wb"); fwrite(out.data(), 12, k, f); fclose(f);
  }
}
