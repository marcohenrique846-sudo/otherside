// The light on a surface: the game's own light map (so the night, caves, torches, the Nether, the End and the mod's
// dimensions keep their own light) with the sun's or the moon's direct light and its shadows laid over the sky's part.

const vec2 POISSON[12] = vec2[](
    vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
    vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893),
    vec2(0.507, 0.064), vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598)
);

/** 0 in shadow .. 1 in the light, soft-edged (12 depth comparisons turned a little on each pixel). */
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
    mat2 turn = mat2(cos(a), -sin(a), sin(a), cos(a));
    float lit = 0.0;
    for (int i = 0; i < 12; i++) {
        lit += step(d.z - 0.0001, textureLod(shadowtex1, d.xy + turn * POISSON[i] * radius, 0.0).r);
    }
    lit /= 12.0;
    return mix(lit, 1.0, smoothstep(shadowDistance * 0.8, shadowDistance, dist));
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
    vec3 blockOnly = toLinear(texture(lightmap, vec2(lm.x, 1.0 / 32.0)).rgb);
    vec3 skyOnly = toLinear(texture(lightmap, vec2(1.0 / 32.0, lm.y)).rgb);
    // in the shade a bluish sky light; in the sun its warm direct light (dimmed as the sun sets and in the rain)
    float ambient = mix(0.3, 1.0, 1.0 - presence);
    vec3 sky = vec3(0.82, 0.94, 1.2) * ambient + lc * (ndl * sh * presence * 1.5);
    vec3 skyLit = skyOnly * mix(vec3(1.0), sky, k);
    return max(blockOnly * vec3(1.1, 0.96, 0.82), skyLit);
}
