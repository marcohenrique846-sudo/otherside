#version 330 compatibility
// After the world: the rays of the sun through whatever stands against the sky (the water draws itself, see water.fsh).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex4Format = RGBA16F;
const bool colortex4Clear = false;
*/

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;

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
