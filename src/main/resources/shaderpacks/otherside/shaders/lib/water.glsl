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

/** The surface's normal in the world at (x, z), its waves flattened far off (where they would only shimmer). */
vec3 waveNormal(vec2 p, float dist) {
    float e = 0.06;
    float strength = 0.26 * WATER_WAVES / (1.0 + dist * 0.012);
    float dx = (waveHeight(p + vec2(e, 0.0)) - waveHeight(p - vec2(e, 0.0))) / (2.0 * e);
    float dz = (waveHeight(p + vec2(0.0, e)) - waveHeight(p - vec2(0.0, e))) / (2.0 * e);
    return normalize(vec3(-dx * strength, 1.0, -dz * strength));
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
