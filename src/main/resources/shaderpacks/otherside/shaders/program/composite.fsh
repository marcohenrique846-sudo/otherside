// After the world. Under the water: its look (1.64.0: the light rippling on what is seen, beams of light cut by what stands
// in their way, the far off sinking into the water's own colour, red first). Above it: the light of the sun in the air
// (volumetric, 1.64.0; 1.90.0: the morning's mist lying low), the rays of the sun through whatever stands against the sky (the
// water draws itself, see water.fsh; the puddles are mirrored with every other smooth thing by deferred2).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/water.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA16F;
const bool colortex1Clear = false;
const int colortex4Format = RGBA16F;
const bool colortex4Clear = false;
const int colortex5Format = RGBA16F;
const bool colortex5Clear = true;
const vec4 colortex5ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const int colortex6Format = RGBA16;
const bool colortex6Clear = true;
const vec4 colortex6ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
*/
// how fast the ground gets wet in the rain and dries after it (ticks to halfway)
const float wetnessHalflife = 100.0;
const float drynessHalflife = 400.0;

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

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
        float c = (caustics(at, 2.5) - 1.0) * shadowTap(p) * exp(-dist * 0.05) * sun * sky * sky;
        color *= max(vec3(1.0) + lc * c * 0.9 * WATER_CAUSTICS_STRENGTH, vec3(0.4));
    }
#endif
    // the water's own colour where the light scatters in it: teal by day, the biome's water tinting it a little
    float daylight = luma(toLinear(skyColor)) * 1.5 + 0.012;
    // brighter looking up to the light, dark looking down into the deep
    float lookUp = mix(0.45, 1.35, smoothstep(-0.8, 0.8, dir.y));
    vec3 scatter = mix(vec3(0.020, 0.19, 0.25), toLinear(fogColor) * 0.9, 0.25) * daylight * (0.25 + 0.75 * sky) * lookUp;
    vec3 transmit = exp(-dist * vec3(0.15, 0.05, 0.036) * UNDERWATER_FOG);
    color = color * transmit + scatter * (1.0 - transmit);
    // the beams: the light of the waves overhead, along the sun's way down
    float shafts = 0.0;
    const int N = 16;
    float stepLen = min(dist, 28.0) / float(N);
    float t = stepLen * grain(gl_FragCoord.xy);
    for (int i = 0; i < N; i++) {
        vec3 p = dir * t;
        vec2 at = (p + cameraPosition).xz + toLight.xz / max(toLight.y, 0.25) * 4.0;
        float ray = smoothstep(-0.05, 0.42, waves(at * 0.55, 5));
        shafts += ray * ray * shadowTap(p) * exp(-t * 0.07);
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
    // the mist of the early morning (the sun just up), gone in the rain
    float e = sunElevation();
    float mist = sunAngle < 0.25 || sunAngle > 0.9 ? 5.0 * smoothstep(-0.12, 0.05, e) * (1.0 - smoothstep(0.18, 0.5, e)) * (1.0 - rainStrength) : 0.0;
    const int N = VOLUMETRIC_SAMPLES;
    float stepLen = dist / float(N);
    float t = stepLen * grain(gl_FragCoord.xy);
    float lit = 0.0;
    for (int i = 0; i < N; i++) {
        vec3 p = dir * t;
        float height = p.y + cameraPosition.y - 63.0;
        float dens = exp(-max(height, 0.0) * 0.008);
#ifdef MORNING_MIST
        dens += mist * exp(-abs(height) * 0.07) * (0.35 + 0.65 * cloudNoise2((p.xz + cameraPosition.xz) * 0.035 + frameTimeCounter * 0.03));
#endif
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
            vec2 p = texcoord + stepUv * grain(gl_FragCoord.xy);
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
            color += lc * open * glare * onScreen * strength * (1.0 - rainStrength) * 0.38 * GODRAYS_STRENGTH;
        }
    }
#endif
    outColor = vec4(color, 1.0);
}
