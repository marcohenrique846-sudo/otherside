// The wind in the plants, the same where they are drawn and in the shadow map (so their shadows sway with them).

/** One sway at time {@code t} (seconds). */
vec2 swayAt(float t, vec3 world) {
    return vec2(sin(t * 1.7 + world.x * 0.6 + world.z * 0.3) + sin(t * 2.9 + world.z * 0.9) * 0.4,
                cos(t * 1.3 + world.z * 0.7 + world.x * 0.2) * 0.7);
}

/**
 * The sway of a plant at a place in the world (blocks), harder and quicker in the rain. The rain blends a faster sway in
 * rather than speeding the clock up: a phase of time x (a rate that follows the rain) races while the rain comes and goes,
 * as its change is multiplied by the whole time since the game started.
 */
vec2 sway(vec3 world) {
    float t = frameTimeCounter;
    vec2 calm = swayAt(t, world);
    vec2 storm = swayAt(t * 1.8 + 11.0, world);
    float gust = (1.0 + rainStrength * 1.6) * PLANT_SWAY;
    // 1.90.0: gusts roll over the fields
    gust *= 0.65 + 0.7 * smoothstep(-0.4, 1.0, sin(dot(world.xz, vec2(0.085, 0.05)) - t * 0.9) * sin(dot(world.xz, vec2(-0.03, 0.061)) + t * 0.37));
    return mix(calm, storm, rainStrength) * gust;
}

/** How far a corner of a plant sways (blocks); {@code top}: it is in the upper half of its texture. */
float swayAmount(int id, bool top) {
    if (id == 10001 || id == 10005) {
        return top ? 0.07 : 0.0; // grass and flowers: the tops
    }
    if (id == 10004) {
        return top ? 0.14 : 0.07; // the upper half of tall plants
    }
    return id == 10002 || id == 10003 ? 0.03 : 0.0; // leaves
}
