// Coloured light: a grid of the blocks round the player (128 x 64 x 128, the player in the middle). The shadow pass marks
// each block in it (0 air, 1 solid, 10.. a light of a colour), the compute pass shadowcomp spreads the lights' colours
// through the air a step each frame, and the lit programs read the colour where they are. How bright the block light is
// stays the game's own (so it reaches as far and stops at walls as always); the grid only gives it its colour.

// (spelt #ifdef: Iris only takes an on/off option for one when it is tested that way)
#ifdef COLORED_LIGHTS
#ifdef SHADOWS
#if defined IRIS_FEATURE_CUSTOM_IMAGES && defined IRIS_FEATURE_COMPUTE_SHADERS
#define VOXEL_LIGHT
#endif
#endif
#endif

const ivec3 VOXEL_SIZE = ivec3(128, 64, 128);

/** The colour of the light of a block id of block.properties (10010..10019); black for the rest. */
vec3 emitterColor(int id) {
    if (id == 10003 || id == 10005 || id == 10036) id = 10014; // 1.90.0: the Violet Birch Forest's glowing leaves, flowers and crystals
    if (id == 10010) return vec3(1.0, 0.56, 0.24);
    if (id == 10011) return vec3(1.0, 0.82, 0.48);
    if (id == 10012) return vec3(1.0, 0.12, 0.06);
    if (id == 10013) return vec3(0.18, 0.62, 1.0);
    if (id == 10014) return vec3(0.68, 0.24, 1.0);
    if (id == 10015) return vec3(0.35, 1.0, 0.32);
    if (id == 10016) return vec3(0.62, 0.92, 1.0);
    if (id == 10017) return vec3(1.0, 0.42, 0.78);
    if (id == 10018) return vec3(1.0, 0.38, 0.08);
    if (id == 10019) return vec3(0.3, 0.95, 1.0);
    return vec3(0.0);
}

#ifndef VOXEL_COMPUTE
#ifdef VOXEL_LIGHT
uniform sampler3D lightSamplerA;

vec3 voxelFetch(ivec3 p) {
    if (any(lessThan(p, ivec3(0))) || any(greaterThanEqual(p, VOXEL_SIZE))) {
        return vec3(0.0);
    }
    // the grid as shadowcomp1 left it this frame
    return texelFetch(lightSamplerA, p, 0).rgb;
}
#endif

/**
 * The colour of the block light at a point (player space): the lights' colours round it, or the warm light of torches where
 * there is no grid (no shadows, too far, or an old Iris).
 */
vec3 blockLightColor(vec3 playerPos, vec3 warm) {
#ifdef VOXEL_LIGHT
    vec3 g = playerPos + fract(cameraPosition) + vec3(VOXEL_SIZE / 2) - 0.5;
    ivec3 i = ivec3(floor(g));
    vec3 f = g - vec3(i);
    vec3 c = mix(mix(mix(voxelFetch(i), voxelFetch(i + ivec3(1, 0, 0)), f.x),
                     mix(voxelFetch(i + ivec3(0, 1, 0)), voxelFetch(i + ivec3(1, 1, 0)), f.x), f.y),
                 mix(mix(voxelFetch(i + ivec3(0, 0, 1)), voxelFetch(i + ivec3(1, 0, 1)), f.x),
                     mix(voxelFetch(i + ivec3(0, 1, 1)), voxelFetch(i + ivec3(1, 1, 1)), f.x), f.y), f.z);
    float m = max(c.r, max(c.g, c.b));
    if (m < 1.0e-5) {
        return warm;
    }
    // the hue of the light here, as bright as the warm light is (so the game's light level still says how bright)
    vec3 hue = c / m;
    hue *= luma(warm) / max(luma(hue), 0.05);
    float sure = smoothstep(1.0e-5, 4.0e-4, m);
    // above 1 the strength pushes past the hue (more saturated)
    return max(mix(warm, hue, sure * COLORED_LIGHT_STRENGTH), 0.0);
#else
    return warm;
#endif
}
#endif
