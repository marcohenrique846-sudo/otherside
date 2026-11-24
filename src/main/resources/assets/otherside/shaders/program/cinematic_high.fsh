#version 150

// 1.53.0, the cinematic look (high): contact shadows (ambient occlusion from the depth), a bluish haze far off, the glow of
// the lights (bloom) and the sun rays, then the colours of the simple look.

uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;
uniform sampler2D RaysSampler;
uniform sampler2D DepthSampler;
uniform vec2 OutSize;
uniform float Time;
uniform float Near;
uniform float Far;
uniform float View;
uniform float ProjScale;
uniform float FogR;
uniform float FogG;
uniform float FogB;
uniform float Haze;
uniform float SunVis;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

// Film colours: shadows a little cool, lights a little warm, a gentle S-curve that keeps the darks readable, a touch more
// saturation, a soft vignette and a faint moving grain.
vec3 grade(vec3 c, vec2 uv) {
    float l = dot(c, LUMA);
    c = mix(c, c * vec3(0.95, 0.99, 1.07), (1.0 - smoothstep(0.0, 0.45, l)) * 0.7);
    c = mix(c, c * vec3(1.05, 1.0, 0.93), smoothstep(0.55, 1.0, l) * 0.7);
    c = clamp(c, 0.0, 1.0);
    vec3 s = c * c * (3.0 - 2.0 * c);
    c = mix(c, s, 0.22) + 0.008;
    l = dot(c, LUMA);
    c = mix(vec3(l), c, 1.12);
    vec2 d = uv - 0.5;
    d.x *= OutSize.x / OutSize.y;
    c *= mix(0.74, 1.0, smoothstep(0.95, 0.3, length(d)));
    float n = fract(sin(dot(floor(uv * OutSize) + Time * 911.0, vec2(12.9898, 78.233))) * 43758.5453);
    c += (n - 0.5) * 0.012;
    return clamp(c, 0.0, 1.0);
}

float linear(float depth) {
    float z = depth * 2.0 - 1.0;
    return 2.0 * Near * Far / (Far + Near - z * (Far - Near));
}

// The occlusion of a pixel: pairs of samples on opposite sides. On a flat face the inverse depth halfway between them is
// what the pixel has (it is affine on the screen), so only a crease (the pixel deeper than the plane of its neighbours)
// darkens; pairs across a jump in depth (an edge in front of the sky or a far wall) are left out.
float occlusion(vec2 uv, float z0) {
    float radius = clamp(0.55 * ProjScale / z0, 2.0, 36.0);
    float n = fract(sin(dot(floor(uv * OutSize), vec2(12.9898, 78.233))) * 43758.5453);
    float occ = 0.0;
    const int PAIRS = 8;
    for (int i = 0; i < PAIRS; i++) {
        float a = (float(i) + n) * 2.3999632;
        float r = radius * (0.25 + 0.75 * fract(float(i) * 0.618034 + n));
        vec2 o = vec2(cos(a), sin(a)) * r * oneTexel;
        float zp = linear(texture(DepthSampler, uv + o).r);
        float zm = linear(texture(DepthSampler, uv - o).r);
        float plane = 2.0 / (1.0 / zp + 1.0 / zm);
        float crease = z0 - plane;
        float jump = abs(zp - z0) + abs(zm - z0);
        occ += smoothstep(0.015, 0.18, crease) * (1.0 - smoothstep(0.9, 2.2, jump));
    }
    return occ / float(PAIRS);
}

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    if (depth < 0.99999) {
        float z = linear(depth);
        // the shadows fade out far away, where a pixel spans whole blocks and the game's fog takes over (View: how far the
        // player sees; the depth runs on to four times that)
        c *= 1.0 - 0.5 * occlusion(texCoord, z) * (1.0 - smoothstep(View * 0.12, View * 0.4, z));
        // the air between: toward the fog's own colour, so it meets the game's fog without a seam
        float haze = Haze * smoothstep(View * 0.08, View * 0.75, z) * 0.3;
        c = mix(c, vec3(FogR, FogG, FogB), haze);
    }
    vec3 bloom = texture(BloomSampler, texCoord).rgb;
    c += bloom * 0.42 * (1.0 - c * 0.5);
    c += texture(RaysSampler, texCoord).rgb * vec3(1.0, 0.86, 0.62) * 0.55;
    fragColor = vec4(grade(c, texCoord), 1.0);
}
