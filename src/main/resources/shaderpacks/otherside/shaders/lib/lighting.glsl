// The light on a surface: the game's own light map (so the night, caves, torches, the Nether, the End and the mod's
// dimensions keep their own light) with the sun's or the moon's direct light and its shadows laid over the sky's part.
// The block light takes the colour of the lights round it (lib/voxel.glsl). 1.64.0: the clouds' shadows dim the sun's
// light, and a light held in a hand lights round the player.

#include "/lib/voxel.glsl"
#include "/lib/clouds.glsl"

/**
 * 1.64.0: the light of what the player holds (the brighter hand) at a point (player space), as a level of block light
 * 0..15 the way the game counts it (one less a block away), a little less on faces turned from it; a flame flickers.
 * {@code color}: its colour (that of the item's light in item.properties, else the warm light of a torch).
 */
float heldLight(vec3 playerPos, vec3 worldNormal, vec3 warm, out vec3 color) {
    color = warm;
#ifdef HANDHELD_LIGHT
    int level = max(heldBlockLightValue, heldBlockLightValue2);
    if (level <= 0) {
        return 0.0;
    }
    int id = heldBlockLightValue >= heldBlockLightValue2 ? heldItemId : heldItemId2;
    // the hand: a little below the eyes (the camera is at the origin of player space)
    vec3 to = vec3(0.0, -0.3, 0.0) - playerPos;
    float d = length(to);
    // (no normal given: lit whatever way it faces, like a leaf)
    float facing = d < 0.8 || dot(worldNormal, worldNormal) < 0.25 ? 1.0 : mix(0.55, 1.0, max(dot(worldNormal, to / d), 0.0));
    float flicker = id == 10010 || id == 10013 ? sin(frameTimeCounter * 9.3) * 0.12 + sin(frameTimeCounter * 23.1) * 0.08 : 0.0;
    vec3 hue = emitterColor(id);
    if (id != 10010 && luma(hue) > 0.0) {
        color = hue * (luma(warm) / max(luma(hue), 0.05));
        color = max(mix(warm, color, COLORED_LIGHT_STRENGTH), 0.0);
    }
    return clamp((float(level) + flicker - d) * facing, 0.0, 15.0);
#else
    return 0.0;
#endif
}

/** 0 in shadow .. 1 in the light, soft-edged (SHADOW_SAMPLES depth comparisons on a spiral, turned on each pixel). */
float sunShadow(vec3 playerPos, vec3 worldNormal) {
#ifdef SHADOWS
    float dist = length(playerPos);
    if (dist > shadowDistance) {
        return 1.0;
    }
    // pushed off the surface along its normal, more far off, so a face does not shadow itself
    vec3 offset = worldNormal * (0.03 + dist * 0.0025) * (2048.0 / float(shadowMapResolution));
    vec4 sp = shadowProjection * (shadowModelView * vec4(playerPos + offset, 1.0));
    vec3 d = distortShadow(sp.xyz) * 0.5 + 0.5;
    float radius = SHADOW_SOFTNESS * 1.6 / float(shadowMapResolution);
    float a = ign(gl_FragCoord.xy) * 2.0 * PI;
    float lit = 0.0;
    for (int i = 0; i < SHADOW_SAMPLES; i++) {
        // a Vogel spiral: evenly spread over the disc whatever the count
        float r = sqrt((float(i) + 0.5) / float(SHADOW_SAMPLES));
        float t = float(i) * 2.39996 + a;
        lit += step(d.z - 0.0001, textureLod(shadowtex1, d.xy + vec2(cos(t), sin(t)) * r * radius, 0.0).r);
    }
    lit /= float(SHADOW_SAMPLES);
    return mix(lit, 1.0, smoothstep(shadowDistance * 0.8, shadowDistance, dist));
#else
    return 1.0;
#endif
}

/** 1.64.0: one look at the shadow map at a point (player space): 1 lit, 0 in shadow (for the light in the air and the water). */
float shadowTap(vec3 playerPos) {
#ifdef SHADOWS
    vec4 sp = shadowProjection * (shadowModelView * vec4(playerPos, 1.0));
    vec3 d = distortShadow(sp.xyz) * 0.5 + 0.5;
    if (any(lessThan(d.xy, vec2(0.0))) || any(greaterThan(d.xy, vec2(1.0)))) {
        return 1.0;
    }
    return step(d.z - 0.0002, textureLod(shadowtex1, d.xy, 0.0).r);
#else
    return 1.0;
#endif
}

/**
 * The light falling on a surface (linear, above 1 in full sun). {@code foliage} 1: lit through (leaves, grass), whatever
 * way it faces.
 */
vec3 sceneLight(vec2 lm, vec3 viewNormal, vec3 playerPos, vec3 worldNormal, float foliage, bool shadows) {
    float strength;
    vec3 lc = celestialLight(strength);
    float presence = strength * (1.0 - rainStrength * 0.85);
    float ndl = dot(viewNormal, normalize(shadowLightPosition));
    ndl = mix(max(ndl, 0.0), 0.6 + 0.2 * max(ndl, 0.0), foliage);
    float skyL = clamp((lm.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    float k = skyL * skyL * skyL;
    float sh = 1.0;
    if (shadows && presence > 0.001 && ndl > 0.001 && k > 0.001) {
        // thin plants: pushed toward the light, not off their own blades (which face every way)
        vec3 biasDir = foliage > 0.5 ? mat3(gbufferModelViewInverse) * normalize(shadowLightPosition) : worldNormal;
        sh = sunShadow(playerPos, biasDir);
    }
    if (presence > 0.001 && ndl > 0.001 && k > 0.001) {
        sh *= cloudShadow(playerPos);
    }
    vec3 warm = mix(vec3(1.0), vec3(1.1, 0.96, 0.82), BLOCK_LIGHT_WARMTH);
    // the colour of the lights round it, read just off the surface (inside a block the grid is dark)
    vec3 tint = lm.x > 0.07 ? blockLightColor(playerPos + worldNormal * 0.55, warm) : warm;
    // 1.64.0: a light in the hand: where it is brighter than the block light there, it is the one seen, in its colour
    vec3 heldColor;
    float held = heldLight(playerPos, foliage > 0.5 ? vec3(0.0) : worldNormal, warm, heldColor);
    float heldLm = (held + 0.5) / 16.0;
    if (held > 0.0 && heldLm > lm.x) {
        tint = mix(tint, heldColor, smoothstep(0.0, 0.12, heldLm - lm.x));
        lm.x = heldLm;
    }
    vec3 blockOnly = toLinear(texture(lightmap, vec2(clamp(lm.x, 1.0 / 32.0, 31.0 / 32.0), 1.0 / 32.0)).rgb);
    vec3 skyOnly = toLinear(texture(lightmap, vec2(1.0 / 32.0, lm.y)).rgb);
    // in the shade a bluish sky light; in the sun its warm direct light (dimmed as the sun sets and in the rain)
    float ambient = mix(0.3 * AMBIENT_LIGHT, 1.0, 1.0 - presence);
    vec3 sky = vec3(0.82, 0.94, 1.2) * ambient + lc * (ndl * sh * presence * 1.5 * SUN_BRIGHTNESS);
    vec3 skyLit = skyOnly * mix(vec3(1.0), sky, k);
    return max(blockOnly * tint * BLOCK_LIGHT, skyLit);
}
