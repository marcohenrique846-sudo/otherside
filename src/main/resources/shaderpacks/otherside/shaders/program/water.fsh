// Water: clear and tinted by the biome, moving waves (rippling harder in the rain), the sun's glint on them; it leaves its
// normal for the composite pass, which mirrors the world in it (or the sky, without reflections). Other translucent blocks
// are lit like the terrain.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 playerPos;
in vec3 viewNormal;
in vec3 worldNormal;
flat in int blockId;

/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outWater;

/** The height of the waves at a point of the world (x, z). */
float waves(vec2 p) {
    float t = frameTimeCounter;
    float h = sin(p.x * 0.55 + t * 1.1 + sin(p.y * 0.3)) * 0.30
            + sin(p.y * 0.83 - t * 0.9 + p.x * 0.27) * 0.24
            + sin((p.x + p.y) * 1.9 + t * 2.0) * 0.09
            + sin((p.x * 1.6 - p.y * 2.7) + t * 2.6) * 0.07;
    // rain: fine, quick ripples
    h += rainStrength * (sin(p.x * 6.1 + t * 7.0) * sin(p.y * 5.7 - t * 6.3)) * 0.05;
    return h;
}

void main() {
    vec4 tex = texture(gtexture, texcoord) * glcolor;
    if (blockId != 10008) {
        if (tex.a < 0.02) {
            discard;
        }
        vec3 col = toLinear(tex.rgb) * sceneLight(lmcoord, normalize(viewNormal), playerPos, worldNormal, 0.0, true);
        outColor = vec4(applyFog(col, playerPos), tex.a);
        outWater = vec4(0.0);
        return;
    }
    vec3 n = normalize(viewNormal);
    float skyL = clamp((lmcoord.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    if (worldNormal.y > 0.5) {
        vec2 p = (playerPos + cameraPosition).xz;
        float e = 0.08;
        float strength = 0.22 * WATER_WAVES;
        float dx = (waves(p + vec2(e, 0.0)) - waves(p - vec2(e, 0.0))) / (2.0 * e);
        float dz = (waves(p + vec2(0.0, e)) - waves(p - vec2(0.0, e))) / (2.0 * e);
        vec3 wn = normalize(vec3(-dx * strength, 1.0, -dz * strength));
        n = normalize(mat3(gbufferModelView) * wn);
    }
    vec3 viewDir = normalize(viewPos);
    float facing = max(dot(-viewDir, n), 0.0);
    float fresnel = 0.02 + 0.98 * pow(1.0 - facing, 5.0);

    // the water itself: its biome's tint, darker in its depths, in the light that reaches it
    vec3 tint = toLinear(glcolor.rgb);
    vec3 light = sceneLight(lmcoord, normalize(viewNormal), playerPos, worldNormal, 0.0, false);
    vec3 col = tint * vec3(0.07, 0.17, 0.20) * light * (0.85 + 0.3 * luma(tex.rgb));
    float alpha = 0.62;

#ifndef WATER_REFLECTIONS
    col = mix(col, skyAt(reflect(viewDir, n)) * skyL, fresnel);
    alpha = mix(alpha, 1.0, fresnel);
#endif
    // the glint of the sun (or the moon) on the waves, where it is not in shadow
    float strength;
    vec3 lc = celestialLight(strength);
    float spec = pow(max(dot(reflect(viewDir, n), normalize(shadowLightPosition)), 0.0), 280.0);
    if (spec > 0.001 && strength > 0.001) {
        float sh = sunShadow(playerPos, worldNormal);
        vec3 glint = lc * spec * 14.0 * strength * sh * (1.0 - rainStrength * 0.9) * skyL;
        col += glint;
        alpha = max(alpha, clamp(luma(glint), 0.0, 1.0));
    }
    outColor = vec4(applyFog(col, playerPos), alpha);
    outWater = vec4(n * 0.5 + 0.5, 0.5 + 0.5 * skyL);
}
