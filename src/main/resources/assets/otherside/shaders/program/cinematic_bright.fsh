#version 150

// 1.53.0, the cinematic look (high): what glows. The bright parts of the picture (lights, lava, glowing things, the sun);
// the sky glows less, or it would wash the whole picture over.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float sky = step(0.99999, texture(DepthSampler, texCoord).r);
    float k = smoothstep(0.68, 0.98, max(l, max(c.r, max(c.g, c.b)) * 0.9)) * mix(1.0, 0.3, sky);
    fragColor = vec4(c * k, 1.0);
}
