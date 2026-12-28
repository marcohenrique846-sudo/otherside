// 1.90.0: every smooth surface (polished stone, metal, gems, wet ground, the rain's puddles) mirrors the world: sharp where it
// is smooth, blurred where it is rough (a ray each frame, leaning at random as far as its roughness lets it; TAA gathers them).
// Then a copy of the picture so far (the sky, the clouds, the terrain, the creatures), which the water reads to show what lies
// under it and to mirror the world.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#define TRACE_DEPTH depthtex0
#define TRACE_COLOR colortex0
#include "/lib/screentrace.glsl"

/*
const bool colortex0MipmapEnabled = true;
*/

in vec2 texcoord;

/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outScene;

#ifdef PBR_REFLECTIONS
vec3 mirrorOn(vec3 color) {
    float depth = texture(depthtex0, texcoord).r;
    if (depth >= 1.0) {
        return color;
    }
    vec4 material = texture(colortex6, texcoord);
    vec2 skin = unpack2(material.w);
    if (skin.x < 0.40) {
        return color;
    }
    vec4 surface = texture(colortex5, texcoord);
    vec3 view = screenToView(texcoord, depth);
    bool hand = depth < 0.56;
    if (!hand && abs(-view.z - surface.g) > 0.06 + surface.g * 0.02) {
        return color; // something else drawn over it
    }
    float metal = skin.y > 0.5 ? (skin.y - 0.5) * 2.0 : 0.0;
    vec3 base = unpackColor(material.z);
    // 1.98.0: brightened without changing its hue (each channel cut by itself, gold came out lemon green)
    vec3 bright = base * 1.5;
    bright /= max(1.0, max(bright.r, max(bright.g, bright.b)));
    vec3 f0 = mix(vec3(min(skin.y, 0.5)), bright, metal);
    float rough = 1.0 - skin.x;
    vec3 n = unpackNormal(material.xy);
    vec3 toEye = normalize(-view);
    float a = rough * rough;
    // the little mirror this ray meets (leaning by the roughness)
    float u = grain(gl_FragCoord.xy);
    float v = fract(grain(gl_FragCoord.yx + 37.0) + 0.618);
    float cosT = sqrt((1.0 - u * 0.55) / (1.0 + (a * a - 1.0) * u * 0.55));
    float sinT = sqrt(max(1.0 - cosT * cosT, 0.0));
    vec3 t1 = normalize(cross(n, abs(n.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
    vec3 t2 = cross(n, t1);
    vec3 h = normalize((t1 * cos(v * 2.0 * PI) + t2 * sin(v * 2.0 * PI)) * sinT + n * cosT);
    vec3 dir = reflect(-toEye, h);
    if (dot(dir, n) < 0.02) {
        dir = normalize(dir + n * (0.04 - dot(dir, n)));
    }
    float graze = pow(1.0 - max(dot(toEye, n), 0.0), 5.0);
    vec3 f = f0 + (max(vec3(skin.x), f0) - f0) * graze;
    // the duller, the less of it
    float keep = smoothstep(0.40, 0.72, skin.x) * surface.a;
    if (luma(f) * keep < 0.008) {
        return color;
    }
    // where the ray meets nothing: the sky if it is open there, else the light of the place itself
    float open = surface.b * surface.b;
    vec3 place = textureLod(colortex0, texcoord, 6.0).rgb * 0.6;
    vec3 refl = open > 0.01 ? mix(place, mirroredSky(dir), open) : place;
    if (!hand) {
        vec4 hit = traceScreen(view + n * (0.02 - view.z * 0.002), dir, WATER_REFLECTION_QUALITY, fract(u + 0.37), rough * 7.0);
        refl = mix(refl, hit.rgb, hit.a);
    }
    // 1.98.0: a coloured metal keeps its colour under a blue sky (gold went green)
    float hue = max(base.r, max(base.g, base.b)) - min(base.r, min(base.g, base.b));
    refl = mix(refl, vec3(luma(refl)), metal * clamp(hue * 2.0, 0.0, 0.85));
    return color * (1.0 - f * keep) + refl * f * keep;
}
#endif

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;
#ifdef PBR_REFLECTIONS
    color = mirrorOn(color);
#endif
    outColor = vec4(color, 1.0);
    outScene = vec4(color, 1.0);
}
