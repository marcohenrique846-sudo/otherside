#version 150

#moj_import <fog.glsl>

// Other Side: the Spirit Dimension's roots (client/SpiritRoots). The vanilla translucent terrain shader with a slow
// life of its own: the roots sway and writhe by a pixel or two, pulses of light run along them, and their knots and
// spores (the brightest pixels) throb. GameTime runs 0..1 over a day (24000 ticks); every period divides 24000, so
// nothing jumps when the day wraps.

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float GameTime;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

const float TAU = 6.2831853;

void main() {
    float ticks = GameTime * 24000.0;
    vec2 p = texCoord0;
    // sway: two slow swells (8 s and 10 s) and a quicker writhe (3 s), out of step across the tile
    float a = TAU * ticks / 160.0;
    float b = TAU * ticks / 200.0;
    float c = TAU * ticks / 60.0;
    vec2 sway = vec2(sin(a + p.y * 25.0), cos(b + p.x * 25.0)) * 1.4
              + vec2(sin(c + p.y * 61.0 + p.x * 17.0), cos(c * 0.8 + p.x * 53.0 - p.y * 13.0)) * 0.6;
    vec2 uv = p + sway / 128.0;
    vec4 color = texture(Sampler0, fract(uv));
    // light running along the roots: a broad glow every 6 s and sharp pulses every 4 s, crossing at an angle
    float wave = 0.5 + 0.5 * sin(TAU * ticks / 120.0 - (p.x + p.y) * 18.0);
    float pulse = pow(0.5 + 0.5 * sin(TAU * ticks / 80.0 - (p.x * 1.3 - p.y * 0.7) * 30.0), 10.0);
    // the knots and spores throb, each in its own time
    float bright = smoothstep(0.8, 0.95, color.r / max(color.g, 0.001));
    float throb = 0.5 + 0.5 * sin(TAU * ticks / 50.0 + dot(floor(p * 128.0), vec2(1.7, 2.3)));
    color.rgb *= 0.8 + 0.35 * wave + 0.45 * pulse + bright * 0.6 * throb;
    color.a *= 0.7 + 0.25 * wave + 0.35 * pulse + bright * 0.4 * throb;
    color *= vertexColor * ColorModulator;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
