#version 330 compatibility
// After the world: the water mirrors what is round it (screen-space reflections, the sky where they find nothing), then
// the rays of the sun through whatever stands against the sky.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex2Format = RGBA16;
const vec4 colortex2ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
*/

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 viewToScreen(vec3 p) {
    vec4 c = gbufferProjection * vec4(p, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

#ifdef WATER_REFLECTIONS
/** Marches the reflected ray across the screen; the colour it meets (rgb) and how sure it is (a: 0 nothing met). */
vec4 reflection(vec3 start, vec3 dir) {
    float stepLen = 0.4 + length(start) * 0.02;
    vec3 pos = start + dir * stepLen * ign(gl_FragCoord.xy);
    for (int i = 0; i < 40; i++) {
        pos += dir * stepLen;
        stepLen *= 1.09;
        vec3 s = viewToScreen(pos);
        if (s.x < 0.0 || s.x > 1.0 || s.y < 0.0 || s.y > 1.0 || s.z > 1.0 || pos.z > -near) {
            break;
        }
        float sceneDepth = textureLod(depthtex1, s.xy, 0.0).r;
        if (sceneDepth >= 1.0) {
            continue;
        }
        vec3 scene = screenToView(s.xy, sceneDepth);
        float behind = scene.z - pos.z;
        if (behind > 0.0 && behind < stepLen * 2.5 + 0.5) {
            // refine between the last step and this one
            vec3 a = pos - dir * stepLen;
            vec3 b = pos;
            for (int j = 0; j < 5; j++) {
                vec3 m = (a + b) * 0.5;
                vec3 sm = viewToScreen(m);
                vec3 sc = screenToView(sm.xy, textureLod(depthtex1, sm.xy, 0.0).r);
                if (sc.z - m.z > 0.0) {
                    b = m;
                } else {
                    a = m;
                }
            }
            vec3 hit = viewToScreen(b);
            vec2 edge = smoothstep(0.0, 0.08, hit.xy) * (1.0 - smoothstep(0.92, 1.0, hit.xy));
            return vec4(textureLod(colortex0, hit.xy, 0.0).rgb, edge.x * edge.y);
        }
    }
    return vec4(0.0);
}
#endif

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;
    float depth = texture(depthtex0, texcoord).r;

#ifdef WATER_REFLECTIONS
    vec4 water = texture(colortex2, texcoord);
    if (water.a > 0.25 && isEyeInWater == 0 && depth < 1.0) {
        vec3 n = normalize(water.rgb * 2.0 - 1.0);
        float skyL = clamp((water.a - 0.5) * 2.0, 0.0, 1.0);
        vec3 vp = screenToView(texcoord, depth);
        vec3 viewDir = normalize(vp);
        vec3 dir = normalize(reflect(viewDir, n));
        float fresnel = 0.02 + 0.98 * pow(1.0 - max(dot(-viewDir, n), 0.0), 5.0);
        vec3 sky = skyAt(dir) * skyL;
        vec4 hit = reflection(vp, dir);
        vec3 refl = mix(sky, hit.rgb, hit.a);
        color = mix(color, refl, fresnel * 0.95);
    }
#endif

#ifdef GODRAYS
    float strength;
    vec3 lc = celestialLight(strength);
    if (sunElevation() > 0.0 && isEyeInWater == 0) {
        vec4 sc = gbufferProjection * vec4(sunPosition, 1.0);
        if (sc.w > 0.0) {
            vec2 sun = sc.xy / sc.w * 0.5 + 0.5;
            vec2 toSun = sun - texcoord;
            float len = length(toSun);
            const int N = 28;
            vec2 stepUv = toSun * min(1.0, 0.45 / max(len, 1.0e-4)) / float(N);
            vec2 p = texcoord + stepUv * ign(gl_FragCoord.xy);
            float open = 0.0;
            for (int i = 0; i < N; i++) {
                open += textureLod(depthtex0, p, 0.0).r >= 1.0 ? 1.0 : 0.0;
                p += stepUv;
            }
            open /= float(N);
            float aspect = viewWidth / viewHeight;
            float d = length(toSun * vec2(aspect, 1.0));
            float onScreen = 1.0 - smoothstep(0.6, 1.4, max(abs(sun.x - 0.5), abs(sun.y - 0.5)) * 2.0);
            float glare = exp(-d * 3.2);
            color += lc * open * glare * onScreen * strength * (1.0 - rainStrength) * 0.55 * GODRAYS_STRENGTH;
        }
    }
#endif
    outColor = vec4(color, 1.0);
}
