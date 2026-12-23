#version 150

// The finale's hall in the show's light, worked out on the card: finale/Lamps.light, a corner at a time (keep the two alike).
in vec3 Position;
in vec4 Color;      // its own colour in the ordinary light; a: how much of what the lamps add it takes, by the side it is on
in vec2 UV0;
in ivec2 UV2;       // x: 0 out on the street, 1 on the stage, 2 at the bar, 3 in the hall

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Corner;
uniform vec4 House;     // the house's, the bar's and the stage's light; how it goes: 0 nobody in yet, 1 plain, 2 the show, 3 the blackout
uniform vec3 Wash;
uniform float Lamps;
uniform mat4 At0, At1, At2, At3;        // four lamps each: place, one over the reach squared
uniform mat4 Hue0, Hue1, Hue2, Hue3;    // colour, how tall it is (1 a ball; a wisp's is less, and only inside)

out vec4 vertexColor;
out vec2 texCoord0;

vec3 add = vec3(0.0);

void lamp(vec4 at, vec4 hue, vec3 p) {
    if (hue.w < 0.9 && UV2.x == 0) return;
    vec3 d = p - at.xyz;
    float k = 1.0 - (d.x * d.x + hue.w * d.y * d.y + d.z * d.z) * at.w;
    if (k > 0.0) add += k * k * hue.rgb;
}

void four(mat4 at, mat4 hue, vec3 p) {
    lamp(at[0], hue[0], p);
    lamp(at[1], hue[1], p);
    lamp(at[2], hue[2], p);
    lamp(at[3], hue[3], p);
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vec3 p = Position + Corner;
    if (Lamps > 0.0) four(At0, Hue0, p);
    if (Lamps > 4.0) four(At1, Hue1, p);
    if (Lamps > 8.0) four(At2, Hue2, p);
    if (Lamps > 12.0) four(At3, Hue3, p);
    vec3 times = vec3(1.0);
    if (UV2.x != 0 && House.w > 0.5) {
        bool plain = House.w < 1.5, stage = UV2.x == 1;
        if (plain) times = vec3(House.x);
        else {
            times = stage ? House.z * Wash : UV2.x == 2 ? House.y * vec3(1.0, 0.96, 0.88) : House.x + clamp((p.z - 588.0) / 11.0, 0.0, 1.0) * 0.35 * House.z * Wash;
            add += House.w > 2.5 ? vec3(0.03, 0.045, 0.09) : (stage ? 1.0 : clamp((p.z - 580.0) / 19.0, 0.0, 1.0) * 0.75 + 0.12) * 0.24 * House.z * Wash;
        }
    }
    vertexColor = vec4(min(vec3(1.0), Color.rgb * times + add * Color.a), 1.0);
    texCoord0 = UV0;
}
