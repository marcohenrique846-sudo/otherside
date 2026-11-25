#version 330 compatibility
// After the world: under the water its look (the picture wavering, beams of light, the far off fading to blue); the rays of
// the sun through whatever stands against the sky (the water draws itself, see water.fsh).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/water.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex4Format = RGBA16F;
const bool colortex4Clear = false;
*/

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

#ifdef UNDERWATER_EFFECTS
/** Under the water: beams of light coming down through the waves (marched along the view), the far off sinking into blue. */
vec3 underwater(vec3 color, vec2 uv) {
    float depth = texture(depthtex0, uv).r;
    vec3 view = screenToView(uv, depth);
    float dist = depth >= 1.0 ? 64.0 : min(length(view), 64.0);
    vec3 dir = normalize(mat3(gbufferModelViewInverse) * view);
    float strength;
    vec3 lc = celestialLight(strength);
    float sky = float(eyeBrightnessSmooth.y) / 240.0;
    vec3 deep = toLinear(fogColor) * 0.8 + vec3(0.006, 0.03, 0.045);
    // red goes first, then green
    vec3 transmit = exp(-dist * vec3(0.12, 0.05, 0.035) * UNDERWATER_FOG);
    color = color * transmit + deep * (1.0 - transmit) * (0.4 + 0.6 * sky);
    // the beams: the light of the waves overhead, along the sun's way down
    vec3 toLight = mat3(gbufferModelViewInverse) * normalize(shadowLightPosition);
    float shafts = 0.0;
    const int N = 16;
    float stepLen = min(dist, 24.0) / float(N);
    float t = stepLen * ign(gl_FragCoord.xy);
    for (int i = 0; i < N; i++) {
        vec3 p = cameraPosition + dir * t;
        // the point of the surface (some blocks up) the light reaching here came through
        vec2 at = p.xz + toLight.xz / max(toLight.y, 0.25) * 4.0;
        shafts += caustics(at * 0.3) * exp(-t * 0.08);
        t += stepLen;
    }
    shafts /= float(N);
    color += lc * strength * shafts * sky * sky * 0.45 * (1.0 - rainStrength * 0.7);
    // darker round the edges
    vec2 v = uv - 0.5;
    color *= 1.0 - dot(v, v) * 0.6;
    return color;
}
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
