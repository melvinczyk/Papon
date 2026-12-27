#version 150

// client/ImpactFx: the picture as a great blow lands. Mode 0 ink on white, 1 white on ink, 2 the world again, the blow going out through it.

uniform sampler2D Sampler0;
uniform vec2 Size;
uniform vec2 At;
uniform float Mode;
uniform float K;
uniform float Power;
uniform float Seed;
uniform vec3 Hue;

in vec2 uv;

out vec4 fragColor;

float lum(vec2 p) { return dot(texture(Sampler0, p).rgb, vec3(0.30, 0.59, 0.11)); }

float hash(float n) { return fract(sin(n * 12.9898 + Seed * 78.233) * 43758.5453); }

void main() {
    vec2 wide = vec2(Size.x / Size.y, 1.0);
    if (Mode < 1.5) {
        // drawn in the game's own fat pixels
        vec2 px = vec2(1.0 / 300.0) / wide;
        vec2 q = (floor(uv / px) + 0.5) * px;
        float all = 0.0;
        for (int i = 0; i < 6; i++) for (int j = 0; j < 4; j++) all += lum((vec2(i, j) + 0.5) / vec2(6.0, 4.0));
        float cut = clamp(all / 24.0 * 1.15 + 0.03, 0.06, 0.42);
        float lit = step(cut, lum(q));
        float edge = step(0.34, abs(lum(q + vec2(px.x, 0.0)) - lum(q - vec2(px.x, 0.0))) + abs(lum(q + vec2(0.0, px.y)) - lum(q - vec2(0.0, px.y))));
        float v = Mode < 0.5 ? 1.0 - lit : lit;
        v = mix(v, 1.0 - v, edge);
        // the lines of it, in from the sides of the picture, and the star where it hit
        vec2 d = (q - At) * wide;
        float r = length(d), turn = (atan(d.y, d.x) / 6.2831853 + 0.5) * 140.0, n = floor(turn), f = abs(fract(turn) - 0.5) * 2.0;
        float from = mix(0.42, 1.0, hash(n)) / (0.8 + 0.2 * Power);
        float line = step(0.5, hash(n + 200.0)) * step(f, smoothstep(from, from + 1.0, r)) * step(from, r);
        float m = floor(turn / 5.0), g = abs(fract(turn / 5.0) - 0.5) * 2.0;
        float star = step(r, (0.03 + 0.03 * Power) * (0.5 + 1.8 * hash(m + 400.0) * (1.0 - g)));
        float ink = max(line, star);
        v = Mode < 0.5 ? v * (1.0 - ink) : max(v, ink);
        fragColor = vec4(mix(vec3(0.02, 0.01, 0.03), Mode < 0.5 ? vec3(1.0) : mix(vec3(1.0), Hue, 0.25), v), 1.0);
        return;
    }
    float left = 1.0 - K;
    vec2 d = (uv - At) * wide;
    float r = length(d);
    vec2 out1 = d / max(r, 0.001) / wide;
    float ring = exp(-pow((r - K * 1.5) / 0.08, 2.0)) * left;
    vec2 p = uv - out1 * ring * 0.045 * Power;
    vec3 c = vec3(0.0);
    float pull = 0.035 * Power * left * left * left, split = 0.004 * Power * left * left;
    for (int i = 0; i < 7; i++) {
        vec2 s = p + (At - p) * pull * float(i) / 6.0;
        c += vec3(texture(Sampler0, s + out1 * split).r, texture(Sampler0, s).g, texture(Sampler0, s - out1 * split).b);
    }
    c /= 7.0;
    c += mix(vec3(1.0), Hue, 0.6) * (ring * 0.16 + 0.35 * pow(left, 5.0) * exp(-r * 2.2)) * min(Power, 1.6);
    fragColor = vec4(c, 1.0);
}
