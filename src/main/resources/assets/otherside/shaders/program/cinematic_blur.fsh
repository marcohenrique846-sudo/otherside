#version 150

// 1.53.0, the cinematic look (high): one way of a gaussian blur (9 taps, Radius texels apart).

uniform sampler2D DiffuseSampler;
uniform vec2 BlurDir;
uniform float Radius;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    vec2 offset = oneTexel * BlurDir * Radius;
    vec3 sum = texture(DiffuseSampler, texCoord).rgb * 0.2270270;
    sum += (texture(DiffuseSampler, texCoord + offset).rgb + texture(DiffuseSampler, texCoord - offset).rgb) * 0.1945946;
    sum += (texture(DiffuseSampler, texCoord + offset * 2.0).rgb + texture(DiffuseSampler, texCoord - offset * 2.0).rgb) * 0.1216216;
    sum += (texture(DiffuseSampler, texCoord + offset * 3.0).rgb + texture(DiffuseSampler, texCoord - offset * 3.0).rgb) * 0.0540541;
    sum += (texture(DiffuseSampler, texCoord + offset * 4.0).rgb + texture(DiffuseSampler, texCoord - offset * 4.0).rgb) * 0.0162162;
    fragColor = vec4(sum, 1.0);
}
