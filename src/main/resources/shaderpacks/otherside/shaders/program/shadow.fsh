#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

in vec2 texcoord;
in vec4 glcolor;
in vec3 straight;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.1) {
        discard;
    }
    outColor = c;
    // 1.94.0: the map is squeezed at the corners of each face only, and the middle of a large one (a whale's back) came out off
    // its place, deep enough to stand in its own shade. The depth is the one the face has where this point of the map truly lies.
    vec2 q = gl_FragCoord.xy / float(shadowMapResolution) * 2.0 - 1.0;
    vec2 off = q * (0.1 / max(1.0 - 0.9 * length(q), 0.05)) - straight.xy;
    vec3 a = dFdx(straight);
    vec3 b = dFdy(straight);
    float det = a.x * b.y - a.y * b.x;
    float z = straight.z;
    if (abs(det) > 1.0e-14) {
        vec2 way = vec2(off.x * b.y - off.y * b.x, a.x * off.y - a.y * off.x) / det;
        z += clamp(way.x * a.z + way.y * b.z, -0.03, 0.03);
    }
    gl_FragDepth = clamp(z * 0.25 + 0.5, 0.0, 1.0);
}
