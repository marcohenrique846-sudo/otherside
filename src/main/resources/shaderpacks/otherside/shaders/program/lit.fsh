// Lit geometry: the texture, relief (parallax and its bumps, terrain only), the light with shadows, fog.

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
in vec3 viewTangent;
in vec3 viewBitangent;
in vec4 tileBounds;
flat in int blockId;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

#ifdef TERRAIN
#ifdef PARALLAX
const float PARALLAX_FAR = PARALLAX_DISTANCE;

/** The height of the texture at a point of its tile (0..1 across it): its brightness (dark cracks lie deeper). */
float heightAt(vec2 local) {
    return luma(textureLod(gtexture, tileBounds.xy + fract(local) * tileBounds.zw, 0.0).rgb);
}
#endif
#endif

void main() {
    vec2 uv = texcoord;
    vec3 n = normalize(viewNormal);
    bool foliage = blockId == 10001 || blockId == 10002 || blockId == 10004;
#ifdef TERRAIN
#ifdef PARALLAX
    float dist = length(viewPos);
    if (!foliage && dist < PARALLAX_FAR && tileBounds.z > 0.0 && tileBounds.w > 0.0
            && textureLod(gtexture, texcoord, 0.0).a > 0.99) {
        mat3 tbn = mat3(normalize(viewTangent), normalize(viewBitangent), n);
        vec3 toEye = normalize(-viewPos) * tbn; // in the surface's own frame
        float depth = PARALLAX_DEPTH * (1.0 - smoothstep(PARALLAX_FAR * 0.6, PARALLAX_FAR, dist));
        const int STEPS = PARALLAX_SAMPLES;
        vec2 step = -toEye.xy / max(toEye.z, 0.3) * depth / float(STEPS);
        vec2 local = (texcoord - tileBounds.xy) / tileBounds.zw;
        float layer = 0.0;
        float surface = 1.0 - heightAt(local);
        for (int i = 0; i < STEPS && layer < surface; i++) {
            local += step;
            layer += 1.0 / float(STEPS);
            surface = 1.0 - heightAt(local);
        }
        uv = tileBounds.xy + fract(local) * tileBounds.zw;
        // the bumps: the slope of the brightness, one texel either way
        vec2 texel = 1.0 / vec2(atlasSize) / tileBounds.zw;
        float hl = heightAt(local - vec2(texel.x, 0.0));
        float hr = heightAt(local + vec2(texel.x, 0.0));
        float hd = heightAt(local - vec2(0.0, texel.y));
        float hu = heightAt(local + vec2(0.0, texel.y));
        float bump = 2.2 * (1.0 - smoothstep(PARALLAX_FAR * 0.6, PARALLAX_FAR, dist));
        n = normalize(tbn * normalize(vec3((hl - hr) * bump, (hd - hu) * bump, 1.0)));
    }
#endif
#endif
    vec4 albedo = textureGrad(gtexture, uv, dFdx(texcoord), dFdy(texcoord)) * glcolor;
    if (albedo.a < 0.1) {
        discard;
    }
#if defined ENTITY || defined HAND
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif
    vec3 col = toLinear(albedo.rgb);
#ifdef PARTICLE
    // particles (the mod's too) keep their own colours in the game's light; bright ones glow
    vec3 light = toLinear(texture(lightmap, lmcoord).rgb) * 1.15;
    light *= 1.0 + 1.2 * smoothstep(0.9, 0.97, lmcoord.x);
#elif defined HAND
    vec3 light = sceneLight(lmcoord, n, vec3(0.0), vec3(0.0, 1.0, 0.0), 0.0, false);
#else
    vec3 light = sceneLight(lmcoord, n, playerPos, worldNormal, foliage ? 1.0 : 0.0, true);
#endif
    col *= light;
#ifndef HAND
    col = applyFog(col, playerPos);
#endif
    outColor = vec4(col, albedo.a);
}
