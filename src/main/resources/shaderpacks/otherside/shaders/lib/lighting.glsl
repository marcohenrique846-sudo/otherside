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

/** Where a point (player space) is in the shadow map; {@code squeeze}: how much the map is squeezed there. */
vec3 shadowPlace(vec3 playerPos, out float squeeze) {
    vec4 sp = shadowProjection * (shadowModelView * vec4(playerPos, 1.0));
    squeeze = shadowSqueeze(sp.xy);
    return distortShadow(sp.xyz) * 0.5 + 0.5;
}

/**
 * The sun's (or the moon's) light that reaches a point, white 1, black 0. 1.90.0: how soft a shadow's edge is follows how far
 * it falls (what stands in the way is looked for first), and stained glass and ice in the way colour the light.
 */
vec3 sunLightAt(vec3 playerPos, vec3 worldNormal) {
#ifdef SHADOWS
    float dist = length(playerPos);
    if (dist > shadowDistance) {
        return vec3(1.0);
    }
    // pushed off the surface along its normal, more far off, so a face does not shadow itself
    vec3 offset = worldNormal * (0.03 + dist * 0.0025) * (2048.0 / float(shadowMapResolution));
    float squeeze;
    vec3 d = shadowPlace(playerPos + offset, squeeze);
    float a = grain(gl_FragCoord.xy) * 2.0 * PI;
    float radius = SHADOW_SOFTNESS * 1.3 / float(shadowMapResolution);
#ifdef SOFT_SHADOWS
    // what stands in the way, and how far off (a depth of 1 in the map: 512 blocks)
    float wide = SHADOW_SOFTNESS * 0.5 * 0.9 / shadowDistance / squeeze;
    float sum = 0.0;
    float found = 0.0;
    for (int i = 0; i < 6; i++) {
        float r = sqrt((float(i) + 0.5) / 6.0) * wide;
        float t = float(i) * 2.39996 + a;
        float z = textureLod(shadowtex1, d.xy + vec2(cos(t), sin(t)) * r, 0.0).r;
        if (z < d.z - 0.0001) {
            sum += z;
            found += 1.0;
        }
    }
    if (found > 0.0) {
        float gap = max(d.z - sum / found, 0.0) * 512.0;
        radius = clamp(gap * 0.040 * SHADOW_SOFTNESS * 0.5 / shadowDistance / squeeze, radius * 0.7, wide);
    }
#endif
    float lit = 0.0;
    for (int i = 0; i < SHADOW_SAMPLES; i++) {
        // a Vogel spiral: evenly spread over the disc whatever the count
        float r = sqrt((float(i) + 0.5) / float(SHADOW_SAMPLES));
        float t = float(i) * 2.39996 + a;
        lit += step(d.z - 0.0001, textureLod(shadowtex1, d.xy + vec2(cos(t), sin(t)) * r * radius, 0.0).r);
    }
    lit /= float(SHADOW_SAMPLES);
    vec3 light = vec3(lit);
#ifdef COLORED_SHADOWS
    if (lit > 0.0 && textureLod(shadowtex0, d.xy, 0.0).r < d.z - 0.0002) {
        vec4 glass = textureLod(shadowcolor0, d.xy, 0.0);
        light *= mix(vec3(1.0), toLinear(glass.rgb) * 1.4, clamp(glass.a * 1.6, 0.0, 1.0)) * (1.0 - 0.25 * glass.a);
    }
#endif
    return mix(light, vec3(1.0), smoothstep(shadowDistance * 0.8, shadowDistance, dist));
#else
    return vec3(1.0);
#endif
}

/** The same, only how much. */
float sunShadow(vec3 playerPos, vec3 worldNormal) {
    return luma(sunLightAt(playerPos, worldNormal));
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

/** The light on a surface, in its two parts: from all round (the sky, lamps) and straight from the sun or the moon. */
struct Light {
    vec3 around;
    vec3 direct; // already by the angle it falls at, and in the shadows
    vec3 beam;   // the direct light before the angle (for the gleam)
    float open;  // how open to the sky (0..1)
};

/**
 * The light falling on a surface (linear, above 1 in full sun). {@code foliage} 1: lit through (leaves, grass), whatever
 * way it faces. 1.90.0: a warmer, stronger sun against a cooler shade in the sky's own colour, brighter on what faces up.
 */
Light lightOn(vec2 lm, vec3 viewNormal, vec3 playerPos, vec3 worldNormal, float foliage, bool shadows) {
    Light light;
    float strength;
    vec3 lc = celestialLight(strength);
    float presence = strength * (1.0 - rainStrength * 0.88);
    vec3 toLight = normalize(shadowLightPosition);
    float ndl = max(dot(viewNormal, toLight), 0.0);
#ifdef SUBSURFACE_LIGHT
    float falling = mix(ndl, 0.62 + 0.25 * ndl, foliage);
#else
    float falling = mix(ndl, 0.45 + 0.4 * ndl, foliage);
#endif
    float skyL = clamp((lm.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    float k = skyL * skyL * skyL;
    vec3 sh = vec3(1.0);
    if (shadows && presence > 0.001 && falling > 0.001 && k > 0.001) {
        // thin plants: pushed toward the light, not off their own blades (which face every way)
        vec3 biasDir = foliage > 0.5 ? mat3(gbufferModelViewInverse) * toLight : worldNormal;
        sh = sunLightAt(playerPos, biasDir);
    }
    if (presence > 0.001 && falling > 0.001 && k > 0.001) {
        sh *= cloudShadow(playerPos);
    }
#ifdef SUBSURFACE_LIGHT
    // looking toward the sun, a leaf before it glows
    if (foliage > 0.0 && dot(playerPos, playerPos) > 0.01) {
        vec3 toward = mat3(gbufferModelViewInverse) * toLight;
        falling += foliage * scatterPhase(max(dot(normalize(playerPos), toward), 0.0), 0.62) * 0.16;
    }
#endif
    vec3 warm = mix(vec3(1.0), vec3(1.16, 0.94, 0.72), BLOCK_LIGHT_WARMTH);
    // 1.95.0: where the game's own light map is cold (the Frozen Spires), so are the lamps
    vec3 own = texture(lightmap, vec2(6.5 / 16.0, 1.0 / 32.0)).rgb;
    float cold = smoothstep(0.0, 0.10, own.b - own.r);
    warm = mix(warm, vec3(0.92, 1.0, 1.12), cold);
    // the colour of the lights round it, read just off the surface (inside a block the grid is dark)
    vec3 tint = lm.x > 0.07 ? blockLightColor(playerPos + worldNormal * 0.55, warm) : warm;
    tint = mix(tint, warm, cold * 0.75); // (the lava there does not turn the snow yellow)
    // 1.64.0: a light in the hand: where it is brighter than the block light there, it is the one seen, in its colour
    vec3 heldColor;
    float held = heldLight(playerPos, foliage > 0.5 ? vec3(0.0) : worldNormal, warm, heldColor);
    float heldLm = (held + 0.5) / 16.0;
    if (held > 0.0 && heldLm > lm.x) {
        tint = mix(tint, heldColor, smoothstep(0.0, 0.12, heldLm - lm.x));
        lm.x = heldLm;
    }
    float lampL = clamp((lm.x - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    vec3 lamps = toLinear(texture(lightmap, vec2(clamp(lm.x, 1.0 / 32.0, 31.0 / 32.0), 1.0 / 32.0)).rgb);
    // close to a lamp the light swells
    // (where no lamp reaches there is still what light a place has of its own, the Nether's: not warmed)
    tint = mix(vec3(1.0), tint, smoothstep(0.0, 0.35, lampL));
    lamps *= tint * BLOCK_LIGHT * (0.85 + 1.5 * lampL * lampL * lampL * lampL);
    vec3 skyOnly = toLinear(texture(lightmap, vec2(1.0 / 32.0, lm.y)).rgb);
    // the shade: the sky's own colour, stronger from above; with no sun (rain, dusk) all of the light
    vec3 zenith = toLinear(skyColor);
    vec3 hue = luma(zenith) > 1.0e-3 ? clamp(zenith / luma(zenith), vec3(0.3), vec3(2.2)) : vec3(0.85, 0.95, 1.3);
    hue = mix(vec3(1.0), hue, 0.34);
    float up = foliage > 0.5 ? 0.8 : worldNormal.y * 0.5 + 0.5;
    float ambient = mix(0.36 * AMBIENT_LIGHT, 1.0, 1.0 - presence) * mix(0.62, 1.10, up);
    vec3 skyLit = skyOnly * mix(vec3(1.0), hue * ambient, k);
    // a moonlit night is dim, not black; and no place is so dark that nothing at all is seen
    skyLit *= 1.0 + 0.7 * k * smoothstep(0.0, 0.2, -sunElevation());
    light.around = max(max(lamps, skyLit) + min(lamps, skyLit) * 0.5, vec3(0.0060, 0.0068, 0.0095));
    light.beam = skyOnly * k * lc * sh * (presence * 2.65 * SUN_BRIGHTNESS);
    light.direct = light.beam * falling;
    light.open = skyL;
    return light;
}

/** All of it at once. */
vec3 sceneLight(vec2 lm, vec3 viewNormal, vec3 playerPos, vec3 worldNormal, float foliage, bool shadows) {
    Light light = lightOn(lm, viewNormal, playerPos, worldNormal, foliage, shadows);
    return light.around + light.direct;
}
