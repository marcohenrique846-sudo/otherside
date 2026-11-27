// The water's surface: its waves (shared by the water pass, which bends its normal, and the composite pass, whose light
// ripples on the bottom follow them).

/** The height of the waves at a point of the world (x, z): long swells crossing, shorter chop, rain ripples. */
float waveHeight(vec2 p) {
    float t = frameTimeCounter * WATER_WAVE_SPEED;
    p /= WATER_WAVE_SIZE;
    float h = 0.0;
    // long swells from two ways, each a little bent by the other
    h += sin(dot(p, vec2(0.42, 0.18)) + t * 1.05 + sin(p.y * 0.21 + t * 0.3)) * 0.34;
    h += sin(dot(p, vec2(-0.16, 0.51)) - t * 0.92 + sin(p.x * 0.17)) * 0.27;
    // shorter chop
    h += sin(dot(p, vec2(1.31, 0.77)) + t * 1.9) * 0.11;
    h += sin(dot(p, vec2(-0.93, 1.47)) + t * 2.3) * 0.09;
    h += sin(dot(p, vec2(2.61, -1.83)) + t * 3.1) * 0.045;
    h += sin(dot(p, vec2(-2.2, -2.9)) + t * 3.7) * 0.035;
    // the rain: fine, quick rings
    h += rainStrength * sin(p.x * 6.1 + t * 7.0) * sin(p.y * 5.7 - t * 6.3) * 0.06;
    return h;
}

/**
 * 1.65.0: the swell that lifts the surface itself, as real water moves: long waves rolling in from two ways and a shorter
 * third, their crests sharp and their troughs wide and flat. 0 at the crests' top, down to about -1.25 in the troughs (the
 * surface only ever sinks below its block's level, so it never pokes into a block over it).
 */
float waveSwell(vec2 p) {
    float t = frameTimeCounter * WATER_WAVE_SPEED;
    p /= WATER_WAVE_SIZE;
    float a = sin(dot(p, vec2(0.36, 0.15)) + t * 0.95 + sin(p.y * 0.19 + t * 0.27));
    float b = sin(dot(p, vec2(-0.14, 0.44)) - t * 0.83 + sin(p.x * 0.15));
    float c = sin(dot(p, vec2(0.71, -0.47)) + t * 1.45);
    return pow(a * 0.5 + 0.5, 2.2) * 0.62 + pow(b * 0.5 + 0.5, 2.2) * 0.43 + pow(c * 0.5 + 0.5, 2.0) * 0.2 - 1.25;
}

/** How far the swell lowers the surface (in blocks, 0 or less) at a point, the waves calmer far off. */
float swellOffset(vec2 p, float dist) {
    return waveSwell(p) * 0.2 * WATER_WAVE_HEIGHT / (1.0 + dist * 0.015);
}

/** The surface's normal in the world at (x, z), its waves flattened far off (where they would only shimmer). */
vec3 waveNormal(vec2 p, float dist) {
    float e = 0.06;
    float strength = 0.26 * WATER_WAVES / (1.0 + dist * 0.012);
    float dx = (waveHeight(p + vec2(e, 0.0)) - waveHeight(p - vec2(e, 0.0))) / (2.0 * e) * strength;
    float dz = (waveHeight(p + vec2(0.0, e)) - waveHeight(p - vec2(0.0, e))) / (2.0 * e) * strength;
#ifdef WATER_MOVING_SURFACE
    // the slopes of the swell itself (the surface is bent by it), smooth across the blocks
    float s = 0.25;
    dx += (swellOffset(p + vec2(s, 0.0), dist) - swellOffset(p - vec2(s, 0.0), dist)) / (2.0 * s);
    dz += (swellOffset(p + vec2(0.0, s), dist) - swellOffset(p - vec2(0.0, s), dist)) / (2.0 * s);
#endif
    return normalize(vec3(-dx, 1.0, -dz));
}

/** Ripples of light on the bottom (0..1): a web of bright lines drifting with the waves above. */
float caustics(vec2 p) {
    float t = frameTimeCounter * 0.55 * WATER_WAVE_SPEED;
    vec2 q = p * 0.9 / WATER_WAVE_SIZE;
    q += 0.45 * vec2(sin(q.y * 1.3 + t), sin(q.x * 1.1 - t * 1.2));
    q += 0.22 * vec2(sin(q.y * 2.7 - t * 1.4), sin(q.x * 2.3 + t * 0.9));
    float a = abs(sin(q.x * 2.1) + sin(q.y * 2.3) + sin((q.x + q.y) * 1.7 + t * 0.5));
    float b = abs(sin(q.x * 3.3 - q.y * 1.1 + t) + sin(q.y * 3.1 + q.x * 0.7 - t * 0.7));
    float web = (1.0 - clamp(a / 1.4, 0.0, 1.0)) * 0.6 + (1.0 - clamp(b / 1.2, 0.0, 1.0)) * 0.4;
    return pow(web, 3.0);
}
