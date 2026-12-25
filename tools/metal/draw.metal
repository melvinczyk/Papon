// The simulator's pictures on the GPU (tools/metal/draw.swift runs it, tools/fight_gpu.py fills it in). The same sums as tools/finale_raster.py and fight_draw.py's
// grade: every fragment looks at what is there (colour and distance, read back out of the tile), so the order and the ties are the old ones.
#include <metal_stdlib>
using namespace metal;

struct Frame {
    float4 eye, right, up, ahead;                    // ahead.w: focal
    float2 size; float bar; int black;
    float4 sun;                                      // the lightmap (fight_draw.Light): .w night
    int crimson, dead; float fires, cold;
    float4 fogColour;                                // .w: the mist
    float fogRate, dusk; int hasYear, yearTurned;
    float4 yearA, yearB, yearLine;                   // x at y0, y0, slope, soft
    float bokeh, focus, blur, dim;
    float4 tint, vignette;                           // .w: how much
    float flash, lens, junk; int out;
};
struct Vary {
    float4 at [[position]];
    float2 uv; float4 c; float z;
    uint4 tex [[flat]];                              // offset, width, height, mode
};
struct Px { float4 c [[color(0)]]; float z [[color(1)]]; float was [[color(2)]]; float him [[color(3)]]; };

constant uint CORNER[6] = {0, 1, 2, 0, 2, 3};
constant float FAR = 1e9;

static float4 thrown(float3 p, constant Frame &f, thread float &z) {
    float3 d = p - f.eye.xyz;
    z = dot(d, f.ahead.xyz);
    return float4(dot(d, f.right.xyz) * f.ahead.w * 2 / f.size.x, dot(d, f.up.xyz) * f.ahead.w * 2 / f.size.y, 0.05, z);
}
static float faceShade(float3 a, float3 b, float3 c) {
    float3 n = cross(b - a, c - a);
    n /= length(n) + 1e-12;
    return 0.6 * n.x * n.x + 0.8 * n.z * n.z + (n.y > 0 ? 1.0 : 0.5) * n.y * n.y;
}
static uint4 texOf(device const int *table, uint t) { return uint4(table[t * 3], table[t * 3 + 1], table[t * 3 + 2], 0); }

vertex Vary quadV(uint v [[vertex_id]], constant Frame &f [[buffer(0)]], device const packed_float3 *P [[buffer(1)]], device const float2 *UV [[buffer(2)]], device const float4 *C [[buffer(3)]],
                  device const uint *T [[buffer(4)]], device const int *table [[buffer(5)]]) {
    uint q = v / 6, k = q * 4 + CORNER[v % 6];
    Vary o;
    o.at = thrown(P[k], f, o.z);
    o.uv = UV[k]; o.c = C[k];
    o.tex = texOf(table, T[q] & 0xffffff);
    o.tex.w = T[q] >> 24;
    return o;
}

struct Inst { float4 r0, r1, r2, light; };          // r: a row of the turn, and where; light

// the same quads many times over (the stands): each turned and put somewhere, in the light there, shaded by which way each face looks
vertex Vary manyV(uint v [[vertex_id]], uint i [[instance_id]], constant Frame &f [[buffer(0)]], device const packed_float3 *P [[buffer(1)]], device const float2 *UV [[buffer(2)]],
                  device const float4 *C [[buffer(3)]], device const uint *T [[buffer(4)]], device const int *table [[buffer(5)]], device const Inst *I [[buffer(6)]]) {
    uint q = v / 6, k = q * 4 + CORNER[v % 6];
    Inst m = I[i];
    #define PUT(p) float3(dot(m.r0.xyz, p) + m.r0.w, dot(m.r1.xyz, p) + m.r1.w, dot(m.r2.xyz, p) + m.r2.w)
    Vary o;
    o.at = thrown(PUT(float3(P[k])), f, o.z);
    float s = m.light.w > 0 ? 0.4 + 0.6 * faceShade(PUT(float3(P[q * 4])), PUT(float3(P[q * 4 + 1])), PUT(float3(P[q * 4 + 3]))) : 1.0;
    o.uv = UV[k]; o.c = float4(C[k].rgb * m.light.rgb * s, 1);
    o.tex = texOf(table, T[q] & 0xffffff);
    return o;
}

static float curve(float level) {
    float f = clamp(level, 0.0, 15.0) / 15, b = f / (4 - 3 * f);
    return 0.5 * b + 0.5 * (1 - pow(1 - b, 4.0));
}
static float3 lit(float2 l, constant Frame &f) {
    float s = curve(l.x), b = curve(l.y), bl = l.y / 15, n = f.sun.w;
    float3 c = clamp(0.03 + (s * f.sun.xyz + b * float3(1, 0.85, 0.65)) * 0.97, 0.0, 1.0);
    c *= 1 + ((0.04 + 0.96 * pow(max(bl, 0.0), 1.5)) - 1) * n;
    float w = l.y > 0 && l.y < 15 ? bl * n : 0;
    if (f.crimson) c *= float3(1 - 0.56 * w * f.cold, (1 - 0.38 * w * f.fires) * (1 - 0.26 * w * f.cold), 1 - 0.45 * w * f.fires);
    if (f.dead) c *= float3(1 - 0.45 * w, 1 - 0.08 * w, 1);
    return c;
}

struct SetV { packed_float3 p; packed_float2 uv; packed_float2 l; packed_float3 s; };
struct SetQ { float4 when; uint tex, a, b, c; };

vertex Vary setV(uint v [[vertex_id]], constant Frame &f [[buffer(0)]], device const SetV *V [[buffer(1)]], device const SetQ *Q [[buffer(2)]], constant float &now [[buffer(3)]],
                 device const int *table [[buffer(5)]]) {
    uint q = v / 6;
    SetV c = V[q * 4 + CORNER[v % 6]];
    float4 w = Q[q].when;
    Vary o;
    if (!((now < w.x || now >= w.y) && now >= w.z && now < w.w)) { o.at = float4(2, 2, 2, 1); o.z = 0; o.uv = 0; o.c = 0; o.tex = 0; return o; }
    o.at = thrown(c.p, f, o.z);
    o.uv = c.uv; o.c = float4(lit(c.l, f) * float3(c.s), 1);
    o.tex = texOf(table, Q[q].tex);
    return o;
}

fragment Px quadF(Vary v [[stage_in]], Px d, device const uchar4 *atlas [[buffer(0)]]) {
    if (v.z >= d.z * 0.99999) return d;
    int w = v.tex.y, h = v.tex.z, x = int(floor(v.uv.x)) % w, y = clamp(int(floor(v.uv.y)), 0, h - 1);
    if (x < 0) x += w;
    float4 t = float4(atlas[v.tex.x + uint(y * w + x)]) / 255;
    if (v.tex.w == 0) {
        if (t.a <= 0.1) return d;
        d.c.rgb = t.rgb * v.c.rgb;
        d.z = v.z;
        return d;
    }
    float a = t.a * v.c.a;
    if (a <= 0.004) return d;
    float3 s = t.rgb * v.c.rgb;
    d.c.rgb = v.tex.w == 3 ? min(float3(1), d.c.rgb + s * a) : d.c.rgb * (1 - a) + s * a;
    if (v.tex.w == 2) d.z = v.z;
    return d;
}

struct Glow { float4 at, c; };                       // at.w: how big; c.a
struct GlowV { float4 at [[position]]; float2 mid [[flat]]; float r [[flat]], z [[flat]]; float4 c [[flat]]; };
vertex GlowV glowV(uint v [[vertex_id]], uint i [[instance_id]], constant Frame &f [[buffer(0)]], device const Glow *G [[buffer(1)]]) {
    float3 d = G[i].at.xyz - f.eye.xyz;
    float z = dot(d, f.ahead.xyz);
    GlowV o;
    o.at = float4(2, 2, 2, 1); o.mid = 0; o.r = 0; o.z = z; o.c = G[i].c;
    if (z <= 0.05) return o;
    o.mid = float2(f.size.x / 2 + f.ahead.w * dot(d, f.right.xyz) / z, f.size.y / 2 - f.ahead.w * dot(d, f.up.xyz) / z);
    o.r = f.ahead.w * G[i].at.w / z;
    if (o.r < 0.5) return o;
    uint k = CORNER[v];
    float2 p = o.mid + (o.r + 1) * float2(k == 1 || k == 2 ? 1 : -1, k >= 2 ? 1 : -1);
    o.at = float4(p.x / f.size.x * 2 - 1, 1 - p.y / f.size.y * 2, 0.5, 1);
    return o;
}
fragment Px glowF(GlowV v [[stage_in]], Px d) {
    float k = distance(v.at.xy, v.mid) / v.r;
    if (k < 1 && v.z < d.z) d.c.rgb = min(float3(1), d.c.rgb + v.c.rgb * (1 - k) * v.c.a);
    return d;
}

// ---- all of the picture at once

struct Whole { int what; float n; float2 _; float4 a, b; };
vertex float4 wholeV(uint v [[vertex_id]]) { return float4(v == 1 ? 3 : -1, v == 2 ? 3 : -1, 0.5, 1); }
fragment Px wholeF(float4 at [[position]], Px d, constant Whole &w [[buffer(0)]], constant Frame &f [[buffer(1)]]) {
    switch (w.what) {
        case 0: {                                    // the sky's own colour
            float3 r = f.ahead.xyz + (at.x - f.size.x / 2) / f.ahead.w * f.right.xyz - (at.y - f.size.y / 2) / f.ahead.w * f.up.xyz;
            float up = pow(clamp(r.y / length(r), 0.0, 1.0), 0.6);
            d.c.rgb = w.a.rgb * (1 - up) + w.b.rgb * up;
            break;
        }
        case 1: d.c.rgb = d.c.rgb * (1 - w.n) + w.a.rgb * w.n; break;
        case 2: d.z = FAR; break;
        case 3: d.was = d.z; break;                  // before him
        case 4: d.him = d.z < d.was - 1e-6 ? d.z : INFINITY; break;
        case 5: {                                    // what is over him now
            bool seen = d.him < 1e8, over = d.z < d.him - 0.02;
            d.was = (seen ? 1 : 0) + (over ? 2 : 0) + (over && d.z < f.junk ? 4 : 0);
            break;
        }
    }
    return d;
}

// ---- after it is drawn (fight_draw.Picture.grade)

kernel void countK(texture2d<float> was [[texture(0)]], constant Frame &f [[buffer(0)]], device atomic_uint *n [[buffer(1)]], uint2 g [[thread_position_in_grid]]) {
    uint2 p = g * 4;
    int b = int(f.size.y * f.bar);
    if (int(p.y) < b || int(p.y) >= int(f.size.y) - b) return;
    int v = int(was.read(p).r + 0.5);
    atomic_fetch_add_explicit(&n[0], 1, memory_order_relaxed);
    if (v & 1) atomic_fetch_add_explicit(&n[1], 1, memory_order_relaxed);
    if ((v & 3) == 3) atomic_fetch_add_explicit(&n[2], 1, memory_order_relaxed);
    if (v & 4) atomic_fetch_add_explicit(&n[3], 1, memory_order_relaxed);
}

kernel void fogK(texture2d<float> colour [[texture(0)]], texture2d<float> depth [[texture(1)]], texture2d<float, access::write> to [[texture(2)]], texture2d<float, access::write> soft [[texture(3)]],
                 constant Frame &f [[buffer(0)]], uint2 p [[thread_position_in_grid]]) {
    float3 c = colour.read(p).rgb;
    float z = depth.read(p).r;
    float far = z > 1e8 ? 0.12 * f.fogColour.w : z < 100 || !f.hasYear ? 1 - exp(-clamp(z, 0.0, 160.0) * f.fogRate) : 0;
    c = c * (1 - far) + f.fogColour.rgb * far;
    if (f.hasYear) {
        float on = clamp((float(p.x) - (f.yearLine.x + f.yearLine.z * (float(p.y) - f.yearLine.y))) / f.yearLine.w + 0.5, 0.0, 1.0);
        if (f.yearTurned) on = 1 - on;
        c *= f.yearA.rgb * (1 - on) + f.yearB.rgb * on;
    }
    to.write(float4(c, 1), p);
    soft.write(float4(clamp(f.bokeh * abs(1 - f.focus / clamp(z, 0.05, 300.0)) * f.size.y / 60, 0.0, f.size.y / 60)), p);
}

struct Blur { int2 way; int r; float sigma; };
kernel void blurK(texture2d<float> from [[texture(0)]], texture2d<float, access::write> to [[texture(1)]], constant Blur &b [[buffer(0)]], device const float *w [[buffer(1)]], uint2 p [[thread_position_in_grid]]) {
    int2 n = int2(from.get_width(), from.get_height());
    float4 s = 0;
    for (int i = -b.r; i <= b.r; i++) {
        int2 q = abs(int2(p) + b.way * i);
        q = select(q, 2 * (n - 1) - q, q >= n);      // (the edge mirrored: cv2's)
        s += from.read(uint2(clamp(q, int2(0), n - 1))) * w[abs(i)];
    }
    to.write(s, p);
}
kernel void bokehK(texture2d<float> sharp [[texture(0)]], texture2d<float> soft [[texture(1)]], texture2d<float> much [[texture(2)]], texture2d<float, access::write> to [[texture(3)]],
                   constant float &s [[buffer(0)]], uint2 p [[thread_position_in_grid]]) {
    float k = clamp((much.read(p).r - s * 0.5) / (s * 0.6), 0.0, 1.0);
    to.write(sharp.read(p) * (1 - k) + soft.read(p) * k, p);
}

kernel void lastK(texture2d<float> from [[texture(0)]], constant Frame &f [[buffer(0)]], device uchar *out [[buffer(1)]], device const uchar4 *lens [[buffer(2)]], constant int2 &lensSize [[buffer(3)]],
                  uint2 g [[thread_position_in_grid]]) {
    int aa = int(f.size.x) / f.out, b = int(f.size.y * f.bar);
    float3 sum = 0;
    for (int j = 0; j < aa; j++) for (int i = 0; i < aa; i++) {
        uint2 p = g * uint(aa) + uint2(i, j);
        if (int(p.y) < b || int(p.y) >= int(f.size.y) - b) continue;
        float3 c = from.read(p).rgb;
        if (!f.black) {
            c = c * (1 - f.tint.w) + f.tint.rgb * f.tint.w;
            if (f.vignette.w > 0) {
                float2 q = -1 + 2 * float2(p) / (f.size - 1);
                float k = pow(clamp(dot(q, q) / 1.6, 0.0, 1.0), 1.2) * f.vignette.w;
                c = c * (1 - k) + f.vignette.rgb * k;
            }
            if (f.lens > 0) {
                int2 q = min(int2(float2(p) * float2(lensSize) / f.size), lensSize - 1);
                float4 l = float4(lens[q.y * lensSize.x + q.x]) / 255;
                float k = l.a * f.lens;
                c = c * (1 - k) + l.rgb * k;
            }
            c *= 1 - f.dim;
            c = c * (1 - f.flash) + f.flash;
        }
        sum += floor(clamp(c, 0.0, 1.0) * 255);
    }
    uint o = (g.y * uint(f.out) + g.x) * 3;
    uchar3 v = uchar3(floor(sum / float(aa * aa) + 0.5));
    out[o] = v.x; out[o + 1] = v.y; out[o + 2] = v.z;
}
