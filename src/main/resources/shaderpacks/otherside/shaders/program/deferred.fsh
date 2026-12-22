// 1.90.0: what light is lost in corners and creases (a), and what a lit thing throws of its colour on what is beside it (rgb).
// Points on a spiral round each pixel are looked at: those that stand over its surface hide some of the sky from it and shine
// on it. Grainy here; the next pass smooths it.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const int colortex2Format = RGBA16F;
const bool colortex0MipmapEnabled = true;
*/

in vec2 texcoord;

/* RENDERTARGETS: 2 */
layout(location = 0) out vec4 outShade;

void main() {
    outShade = vec4(0.0, 0.0, 0.0, 1.0);
#ifdef AMBIENT_OCCLUSION
    float depth = texture(depthtex0, texcoord).r;
    if (depth >= 1.0 || depth < 0.56) {
        return;
    }
    vec3 pos = screenToView(texcoord, depth);
    vec4 surface = texture(colortex5, texcoord);
    float dist = -pos.z;
    if (abs(dist - surface.g) > 0.06 + surface.g * 0.02 || dist > 140.0) {
        return; // the sky, or something that shines by itself
    }
    vec3 n = unpackNormal(texture(colortex6, texcoord).xy);
    const int COUNT = 12;
    const float RADIUS = 1.6;
    float reach = min(RADIUS * gbufferProjection[1][1] * 0.5 / dist, 0.22);
    float turn = grain(gl_FragCoord.xy) * 2.0 * PI;
    float jig = fract(turn * 3.7);
    float hidden = 0.0;
    vec3 thrown = vec3(0.0);
    float aspect = viewHeight / viewWidth;
    for (int i = 0; i < COUNT; i++) {
        float r = (float(i) + 0.3 + 0.7 * jig) / float(COUNT);
        float t = float(i) * 2.39996 + turn;
        vec2 uv = texcoord + vec2(cos(t) * aspect, sin(t)) * r * reach;
        if (!onScreen(uv)) {
            continue;
        }
        float d = textureLod(depthtex0, uv, 0.0).r;
        if (d < 0.56 || d >= 1.0) {
            continue;
        }
        vec3 v = screenToView(uv, d) - pos;
        float len2 = dot(v, v);
        float up = dot(v, n) / sqrt(len2 + 1.0e-4);
        float close = max(1.0 - len2 / (RADIUS * RADIUS), 0.0);
        float over = max(up - 0.06, 0.0) * close;
        hidden += over;
#ifdef BOUNCE_LIGHT
        thrown += min(textureLod(colortex0, uv, 2.0).rgb, vec3(6.0)) * over;
#endif
    }
    float open = clamp(1.0 - hidden / float(COUNT) * 2.6 * AO_STRENGTH, 0.0, 1.0);
    outShade = vec4(thrown / float(COUNT) * 2.2 * BOUNCE_LIGHT_STRENGTH, open);
#endif
}
