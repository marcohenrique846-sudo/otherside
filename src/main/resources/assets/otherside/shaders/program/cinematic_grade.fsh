#version 150

// 1.53.0, the cinematic look (simple): colour grading and vignette.

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Time;

in vec2 texCoord;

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

void main() {
    fragColor = vec4(grade(texture(DiffuseSampler, texCoord).rgb, texCoord), 1.0);
}
