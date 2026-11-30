// Lit geometry: the texture, relief (parallax and its bumps, terrain only, from a texture pack's height and normal maps), the
// light with shadows, fog. 1.64.0: in the rain the ground open to the sky darkens, wet, and puddles gather on it: their
// amount and depth go to colortex5, and the composite pass mirrors the world in them (every lit program writes it, so a
// creature or the hand in front of a puddle hides it).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/spirit.glsl"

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

/* RENDERTARGETS: 0,5 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outPuddle;

#ifdef TERRAIN
#ifdef PARALLAX
const float PARALLAX_FAR = PARALLAX_DISTANCE;

uniform sampler2D normals;

/**
 * The height of the surface at a point of its tile (0..1 across it), from the height map a texture pack gives in its normal
 * maps' alpha (LabPBR). The game's own textures have none (Iris lends them a flat one, all 1), so they are left as they are
 * (1.56.0: their brightness used to be taken for height, which tore the grass's edge across its side).
 */
float heightAt(vec2 local) {
    return textureLod(normals, tileBounds.xy + fract(local) * tileBounds.zw, 0.0).a;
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
        // the bumps: the texture pack's own normal map
        vec3 nm = textureLod(normals, uv, 0.0).xyz * 2.0 - 1.0;
        nm.z = sqrt(max(1.0 - dot(nm.xy, nm.xy), 0.0));
        float fade = 1.0 - smoothstep(PARALLAX_FAR * 0.6, PARALLAX_FAR, dist);
        n = normalize(tbn * normalize(mix(vec3(0.0, 0.0, 1.0), nm, fade)));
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
    float puddle = 0.0;
#ifdef TERRAIN
#ifdef RAIN_PUDDLES
    if (wetness > 0.01 && worldNormal.y > 0.9 && !foliage && blockId != 10008) {
        float skyL = clamp((lmcoord.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
        float open = smoothstep(0.86, 0.97, skyL); // only where the rain falls
        if (open > 0.0) {
            vec2 w = (playerPos + cameraPosition).xz;
            float n = cloudNoise2(w * 0.16) * 0.6 + cloudNoise2(w * 0.43 + 3.1) * 0.28 + cloudNoise2(w * 1.3 - 7.7) * 0.12;
            // the longer it rains the more they spread
            float fill = clamp(wetness * 0.5 * PUDDLE_AMOUNT, 0.0, 0.9);
            puddle = smoothstep(1.0 - fill, 1.0 - fill + 0.07, n) * open;
            // wet ground is darker; under a puddle darker still
            col *= 1.0 - wetness * open * 0.2 - puddle * 0.15 * PUDDLE_OPACITY; // (1.72.0: lighter, was 0.28 and 0.3)
        }
    }
#endif
#endif
#ifdef PARTICLE
    // particles (the mod's too) keep their own colours in the game's light; bright ones glow
#ifdef PARTICLE_SHADOWS
    // lit like a leaf (whatever way it faces), in the shade of what stands between it and the sun
    vec3 light = sceneLight(lmcoord, n, playerPos, vec3(0.0, 1.0, 0.0), 1.0, true) * 1.1;
#else
    vec3 light = toLinear(texture(lightmap, lmcoord).rgb) * 1.15;
#endif
    light *= 1.0 + 1.2 * smoothstep(0.9, 0.97, lmcoord.x);
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        // 1.64.0: under the water the specks floating in it are dim and soft, not bright squares
        light *= 0.45;
        albedo.a *= 0.7;
    }
#endif
#elif defined HAND
    vec3 light = sceneLight(lmcoord, n, vec3(0.0), vec3(0.0, 1.0, 0.0), 0.0, false);
#else
    vec3 light = sceneLight(lmcoord, n, playerPos, worldNormal, foliage ? 1.0 : 0.0, true);
#endif
    col *= light;
#ifdef TERRAIN
    if (blockId >= 10010 && blockId <= 10019) {
        // the bright parts of a light (a flame, a lamp's glass) shine in their own colour
        col += col * emitterColor(blockId) * 2.2 * smoothstep(0.45, 0.85, luma(albedo.rgb));
    }
#endif
#ifdef SPIRIT_WORLD
#ifdef SPIRIT_GHOSTS
#ifdef TERRAIN
    if (blockId != 10008 && !foliage) {
        // 1.65.0: the haunted ground of the Spirit Dimension
        col += spiritGround(playerPos + cameraPosition, worldNormal);
    }
#endif
#endif
#endif
#ifndef HAND
    col = applyFog(col, playerPos);
#endif
    outColor = vec4(col, albedo.a);
    // how much puddle, and how far (the composite pass checks it is still what is seen there)
    outPuddle = vec4(puddle, -viewPos.z, 0.0, 1.0);
}
