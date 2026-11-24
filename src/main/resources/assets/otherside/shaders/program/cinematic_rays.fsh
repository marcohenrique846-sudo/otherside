#version 150

// 1.53.0, the cinematic look (high): sun rays. From each pixel toward the sun on the screen, the bright sky that shows
// between the things in the way is summed, fading with the distance: light shafts through leaves, past mountains and
// round the edges of anything against the sun.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform float SunX;
uniform float SunY;
uniform float SunVis;

in vec2 texCoord;

out vec4 fragColor;

const int SAMPLES = 32;

void main() {
    if (SunVis <= 0.001) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    vec2 sun = vec2(SunX, SunY);
    vec2 toSun = sun - texCoord;
    float len = max(length(toSun), 0.0001);
    // short steps (at most 0.4 of the screen in all), or the things in the way would be repeated in faint copies
    vec2 delta = toSun / float(SAMPLES) * min(1.0, 0.4 / len);
    float n = fract(sin(dot(floor(texCoord * 1024.0), vec2(12.9898, 78.233))) * 43758.5453);
    vec2 uv = texCoord + delta * n;
    float decay = 1.0;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < SAMPLES; i++) {
        uv += delta;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
            break;
        }
        float sky = step(0.99999, texture(DepthSampler, uv).r);
        vec3 c = texture(DiffuseSampler, uv).rgb;
        float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
        // only the sky round the sun shines down the rays, not the whole blue sky
        float glare = exp(-distance(uv, sun) * 6.0);
        sum += c * sky * smoothstep(0.5, 1.0, l) * glare * decay;
        decay *= 0.96;
    }
    // brighter nearer the sun
    float near = 1.0 - smoothstep(0.0, 0.9, distance(texCoord, sun));
    fragColor = vec4(sum / float(SAMPLES) * 4.0 * SunVis * (0.35 + 0.65 * near), 1.0);
}
