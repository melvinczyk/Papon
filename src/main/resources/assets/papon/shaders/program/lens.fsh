#version 150

// The cutscenes' lens (client/LensFx): depth of field gathered in one spiral, a point lit up by what is out of focus round it, never by what is
// sharp in front of it. Focus: blocks to what is sharp. Bokeh: 0..1 how open the lens is. Soft: the whole picture out of focus, pixels of 1080.
uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 InSize;
uniform float Focus;
uniform float Bokeh;
uniform float Soft;
uniform float Far;

in vec2 texCoord;
out vec4 fragColor;

const float GOLDEN = 2.39996323;
const float MOST = 15.0;

float away(vec2 uv) {
    float d = texture(DepthSampler, uv).r * 2.0 - 1.0;
    return 2.0 * 0.05 * Far / (Far + 0.05 - d * (Far - 0.05));
}

// how wide a point is smeared, pixels of a 1080 picture: nothing round the subject (his own depth stays sharp), then as a real lens does
float circle(float z) {
    float off = max(0.0, abs(z - Focus) - 0.7 - 0.14 * Focus);
    return clamp(Bokeh * 13.0 * off / z + Soft, 0.0, MOST);
}

void main() {
    vec2 px = vec2(1.0) / InSize * (InSize.y / 1080.0);
    float z = away(texCoord), own = circle(z);
    vec3 sum = texture(DiffuseSampler, texCoord).rgb;
    float n = 1.0, r = 1.4;
    for (float a = 0.0; r < MOST; a += GOLDEN) {
        vec2 uv = texCoord + vec2(cos(a), sin(a)) * px * r;
        float zs = away(uv), c = circle(zs);
        if (zs > z) c = min(c, own * 2.0);
        sum += mix(sum / n, texture(DiffuseSampler, uv).rgb, smoothstep(r - 0.6, r + 0.6, c));
        n += 1.0;
        r += 2.6 / r;
    }
    fragColor = vec4(sum / n, 1.0);
}
