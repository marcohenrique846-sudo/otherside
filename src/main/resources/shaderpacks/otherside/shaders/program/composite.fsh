// After the world. Under the water: its look (1.64.0: the light rippling on what is seen, beams of light cut by what stands
// in their way, the far off sinking into the water's own colour, red first). Above it: the puddles of the rain mirror the
// world (1.64.0), the light of the sun in the air (volumetric, 1.64.0), the rays of the sun through whatever stands against
// the sky (the water draws itself, see water.fsh).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/water.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex4Format = RGBA16F;
const bool colortex4Clear = false;
const int colortex5Format = RGBA16F;
const bool colortex5Clear = true;
const vec4 colortex5ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
*/
// how fast the ground gets wet in the rain and dries after it (ticks to halfway)
const float wetnessHalflife = 100.0;
const float drynessHalflife = 400.0;

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 toScreen(vec3 view) {
    vec4 c = gbufferProjection * vec4(view, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

bool inside(vec2 s) {
    return s.x > 0.0 && s.x < 1.0 && s.y > 0.0 && s.y < 1.0;
}

vec3 toPlayer(vec3 view) {
    return (gbufferModelViewInverse * vec4(view, 1.0)).xyz;
}

#ifdef UNDERWATER_EFFECTS
/**
 * Under the water. The light of the waves overhead ripples on what is seen and comes down in beams (marched along the view,
 * in the shade of what stands between them and the sun); the far off sinks into the water's colour (lighter where the sky's
 * light reaches, red absorbed first, then green); darker round the edges.
 */
vec3 underwater(vec3 color, vec2 uv) {
    float depth = texture(depthtex0, uv).r;
    vec3 view = screenToView(uv, depth);
    float dist = depth >= 1.0 ? 96.0 : min(length(view), 96.0);
    vec3 dir = normalize(mat3(gbufferModelViewInverse) * view);
    float strength;
    vec3 lc = celestialLight(strength);
    float sky = float(eyeBrightnessSmooth.y) / 240.0;
    float sun = strength * (1.0 - rainStrength * 0.7);
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
#ifdef WATER_CAUSTICS
    if (depth < 1.0 && dist < 48.0 && sun > 0.001) {
        vec3 p = toPlayer(view);
        vec2 at = (p + cameraPosition).xz + toLight.xz / max(toLight.y, 0.25) * 2.0;
        float c = caustics(at) * shadowTap(p) * exp(-dist * 0.05);
        color *= 1.0 + lc * c * sun * sky * sky * 1.6 * WATER_CAUSTICS_STRENGTH;
    }
#endif
    // the water's own colour where the light scatters in it: teal by day, the biome's water tinting it a little
    float daylight = luma(toLinear(skyColor)) * 1.3 + 0.012;
    vec3 scatter = mix(vec3(0.035, 0.24, 0.30), toLinear(fogColor) * 0.9, 0.3) * daylight * (0.3 + 0.7 * sky);
    vec3 transmit = exp(-dist * vec3(0.15, 0.05, 0.036) * UNDERWATER_FOG);
    color = color * transmit + scatter * (1.0 - transmit);
    // the beams: the light of the waves overhead, along the sun's way down
    float shafts = 0.0;
    const int N = 16;
    float stepLen = min(dist, 28.0) / float(N);
    float t = stepLen * ign(gl_FragCoord.xy);
    for (int i = 0; i < N; i++) {
        vec3 p = dir * t;
        vec2 at = (p + cameraPosition).xz + toLight.xz / max(toLight.y, 0.25) * 4.0;
        shafts += caustics(at * 0.3) * shadowTap(p) * exp(-t * 0.07);
        t += stepLen;
    }
    shafts /= float(N);
    float toward = pow(max(dot(dir, toLight), 0.0), 3.0);
    color += lc * sun * shafts * sky * sky * (0.35 + 0.6 * toward) * vec3(0.7, 1.0, 1.0);
    // darker round the edges
    vec2 v = uv - 0.5;
    color *= 1.0 - dot(v, v) * 0.8;
    return color;
}
#endif

#ifdef RAIN_PUDDLES
/** The rain's rings on a puddle: how they tilt its surface at a point of the world (x, z). */
vec2 rainRings(vec2 p) {
    vec2 g = vec2(0.0);
    for (int k = 0; k < 3; k++) {
        vec2 q = p * 2.0 + float(k) * vec2(0.37, 0.71);
        vec2 cell = floor(q);
        float h = cloudHash2(cell + float(k) * 17.0);
        vec2 center = cell + 0.25 + 0.5 * vec2(h, fract(h * 13.7));
        float phase = fract(frameTimeCounter * 1.3 + h * 7.0);
        vec2 d = q - center;
        float r = length(d);
        float ringR = phase * 0.5;
        float ring = sin((r - ringR) * 30.0) * smoothstep(0.1, 0.0, abs(r - ringR)) * (1.0 - phase);
        g += d / max(r, 1.0e-3) * ring;
    }
    return g * 0.1 * rainStrength;
}

/** Marches a reflected ray across the picture (view space); the colour it meets (rgb) and how sure it is (a). */
vec4 traceReflection(vec3 start, vec3 dir) {
    float stepLen = (0.3 + length(start) * 0.02) * 40.0 / float(WATER_REFLECTION_QUALITY);
    vec3 pos = start + dir * stepLen * ign(gl_FragCoord.xy);
    for (int i = 0; i < WATER_REFLECTION_QUALITY; i++) {
        pos += dir * stepLen;
        stepLen *= 1.0 + 3.6 / float(WATER_REFLECTION_QUALITY);
        vec3 s = toScreen(pos);
        if (!inside(s.xy) || s.z > 1.0 || pos.z > -near) {
            break;
        }
        float sceneDepth = textureLod(depthtex0, s.xy, 0.0).r;
        if (sceneDepth >= 1.0) {
            continue;
        }
        float behind = screenToView(s.xy, sceneDepth).z - pos.z;
        if (behind > 0.0 && behind < stepLen * 2.5 + 0.5) {
            vec3 a = pos - dir * stepLen;
            vec3 b = pos;
            for (int j = 0; j < 5; j++) {
                vec3 m = (a + b) * 0.5;
                vec3 sm = toScreen(m);
                if (screenToView(sm.xy, textureLod(depthtex0, sm.xy, 0.0).r).z - m.z > 0.0) {
                    b = m;
                } else {
                    a = m;
                }
            }
            vec3 hit = toScreen(b);
            vec2 edge = smoothstep(0.0, 0.08, hit.xy) * (1.0 - smoothstep(0.92, 1.0, hit.xy));
            return vec4(textureLod(colortex0, hit.xy, 0.0).rgb, edge.x * edge.y);
        }
    }
    return vec4(0.0);
}

/** A puddle of the rain (marked by the terrain in colortex5): the world and the sky mirrored in it, rippled by the drops. */
vec3 puddles(vec3 color, vec2 uv) {
    vec4 mark = texture(colortex5, uv);
    if (mark.r < 0.01) {
        return color;
    }
    float depth = texture(depthtex0, uv).r;
    if (depth != texture(depthtex1, uv).r) {
        return color; // something translucent before it (water, glass)
    }
    vec3 view = screenToView(uv, depth);
    if (abs(-view.z - mark.g) > 0.06 + mark.g * 0.02) {
        return color; // something else drawn over it
    }
    vec3 worldPos = toPlayer(view) + cameraPosition;
    vec2 tilt = rainRings(worldPos.xz);
    vec3 up = normalize(mat3(gbufferModelView) * vec3(0.0, 1.0, 0.0));
    vec3 n = normalize(mat3(gbufferModelView) * normalize(vec3(-tilt.x, 1.0, -tilt.y)));
    vec3 viewDir = normalize(view);
    vec3 dir = normalize(reflect(viewDir, n));
    // the sky: the real one where that part of it is on the screen, else its colours
    vec3 refl = skyAt(dir);
    vec4 c = gbufferProjection * vec4(dir, 0.0);
    if (c.w > 0.0) {
        vec2 s = c.xy / c.w * 0.5 + 0.5;
        if (inside(s) && textureLod(depthtex0, s, 0.0).r >= 1.0) {
            vec2 edge = smoothstep(0.0, 0.1, s) * (1.0 - smoothstep(0.9, 1.0, s));
            refl = mix(refl, textureLod(colortex0, s, 0.0).rgb, edge.x * edge.y);
        }
    }
    vec4 hit = traceReflection(view + up * 0.04, dir);
    refl = mix(refl, hit.rgb, hit.a);
    float fresnel = 0.04 + 0.96 * pow(1.0 - max(dot(-viewDir, n), 0.0), 5.0);
    // 1.72.0: fainter: a thin film of water, the ground showing through it (was up to 0.95 of the mirror)
    // 1.74.0: and as strong as one likes it (PUDDLE_OPACITY; 0: no mirror at all)
    return mix(color, refl, clamp(mark.r * clamp(0.06 + fresnel * 0.55, 0.0, 0.5) * PUDDLE_OPACITY, 0.0, 0.95));
}
#endif

#ifdef VOLUMETRIC_LIGHT
#ifdef SHADOWS
/**
 * The light of the sun (or the moon) scattered by the air toward the eye: marched along the view, in the shade of what
 * stands in its way and of the clouds, thicker low down, in the morning and the evening and in the rain, brightest looking
 * toward the light (Henyey-Greenstein).
 */
vec3 volumetricLight(vec2 uv) {
    float strength;
    vec3 lc = celestialLight(strength);
    float presence = strength * (1.0 - rainStrength * 0.6);
    if (!hasSkylight || presence < 0.001) {
        return vec3(0.0);
    }
    float depth = texture(depthtex0, uv).r;
    vec3 view = screenToView(uv, depth);
    float dist = depth >= 1.0 ? shadowDistance : min(length(view), shadowDistance);
    vec3 dir = normalize(mat3(gbufferModelViewInverse) * view);
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    const float g = 0.6;
    float hg = (1.0 - g * g) / pow(1.0 + g * g - 2.0 * g * dot(dir, toLight), 1.5);
    float phase = hg * 0.6 + 0.4;
    const int N = VOLUMETRIC_SAMPLES;
    float stepLen = dist / float(N);
    float t = stepLen * ign(gl_FragCoord.xy);
    float lit = 0.0;
    for (int i = 0; i < N; i++) {
        vec3 p = dir * t;
        float dens = exp(-max(p.y + cameraPosition.y - 63.0, 0.0) * 0.008);
        lit += shadowTap(p) * cloudShadow(p) * dens;
        t += stepLen;
    }
    lit *= stepLen;
    float low = 1.0 - smoothstep(0.0, 0.3, abs(sunElevation()));
    float air = 0.0011 * (1.0 + 2.0 * low + rainStrength * 1.5);
    // deep in a cave little of it reaches
    float open = 0.25 + 0.75 * float(eyeBrightnessSmooth.y) / 240.0;
    return lc * presence * lit * air * phase * open * VOLUMETRIC_STRENGTH;
}
#endif
#endif

void main() {
    vec2 uv = texcoord;
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        // the picture wavers
        float t = frameTimeCounter;
        uv += vec2(sin(uv.y * 28.0 + t * 2.1) + sin(uv.y * 47.0 - t * 1.3) * 0.5,
                   cos(uv.x * 23.0 + t * 1.7) + cos(uv.x * 41.0 + t * 1.1) * 0.5) * 0.0012;
        uv = clamp(uv, vec2(0.001), vec2(0.999));
    }
#endif
    vec3 color = texture(colortex0, uv).rgb;
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        color = underwater(color, uv);
    }
#endif
    if (isEyeInWater == 0) {
#ifdef RAIN_PUDDLES
        if (wetness > 0.01) {
            color = puddles(color, uv);
        }
#endif
#ifdef VOLUMETRIC_LIGHT
#ifdef SHADOWS
        color += volumetricLight(uv);
#endif
#endif
    }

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
