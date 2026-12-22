// The water's surface: its waves (shared by the water pass, which bends its normal, and by everything the light coming down
// through them falls on). 1.90.0: rewritten: waves from every side, each pushing the next aside, sharp at the crest and wide
// in the trough; the light on the bottom is that of these same waves, gathered and spread by their curve as a lens does.

/** The height of the waves at a point of the world (x, z), about -0.5..0.5. */
float waves(vec2 p, int count) {
    float t = frameTimeCounter * WATER_WAVE_SPEED;
    p = p * 0.62 / WATER_WAVE_SIZE;
    float angle = 0.6;
    float freq = 1.0;
    float speed = 1.15;
    float weight = 1.0;
    float sum = 0.0;
    float all = 0.0;
    for (int i = 0; i < count; i++) {
        vec2 dir = vec2(sin(angle), cos(angle));
        float x = dot(dir, p) * freq + t * speed + angle * 7.3;
        float wave = exp(sin(x) - 1.0);
        p -= dir * (wave * cos(x)) * weight * 0.28;
        sum += wave * weight;
        all += weight;
        weight *= 0.78;
        freq *= 1.24;
        speed *= 1.09;
        angle += 2.3999632;
    }
    return sum / all - 0.45;
}

float waveHeight(vec2 p) {
    return waves(p, 9);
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
    float e = 0.05 + dist * 0.0015;
    int count = dist < 48.0 ? 13 : 9;
    float strength = 0.30 * WATER_WAVES / (1.0 + dist * 0.010);
    float h = waves(p, count);
    float dx = (waves(p + vec2(e, 0.0), count) - h) / e * strength;
    float dz = (waves(p + vec2(0.0, e), count) - h) / e * strength;
#ifdef WATER_MOVING_SURFACE
    // the slopes of the swell itself (the surface is bent by it), smooth across the blocks
    float s = 0.25;
    dx += (swellOffset(p + vec2(s, 0.0), dist) - swellOffset(p - vec2(s, 0.0), dist)) / (2.0 * s);
    dz += (swellOffset(p + vec2(0.0, s), dist) - swellOffset(p - vec2(0.0, s), dist)) / (2.0 * s);
#endif
    return normalize(vec3(-dx, 1.0, -dz));
}

/**
 * The light the waves throw on what lies {@code depth} blocks under them at a point (x, z): 1 where they leave it as it was,
 * above 1 where their curve gathers it into bright lines, below where it is spread thin.
 */
float caustics(vec2 p, float depth) {
    const float E = 0.20;
    float h = waveHeight(p);
    float hx = waveHeight(p + vec2(E, 0.0));
    float hz = waveHeight(p + vec2(0.0, E));
    float xx = (hx + waveHeight(p - vec2(E, 0.0)) - 2.0 * h) / (E * E);
    float zz = (hz + waveHeight(p - vec2(0.0, E)) - 2.0 * h) / (E * E);
    float xz = (waveHeight(p + vec2(E, E)) - hx - hz + h) / (E * E);
    float k = clamp(depth, 0.5, 5.0) * 0.20 * max(WATER_WAVES, 0.3);
    float area = (1.0 + k * xx) * (1.0 + k * zz) - k * k * xz * xz;
    return min(1.0 / max(abs(area), 0.14), 5.0);
}

/** The rain's rings on standing water: how they tilt its surface at a point of the world (x, z). */
vec2 rainRings(vec2 p) {
    vec2 g = vec2(0.0);
    for (int k = 0; k < 3; k++) {
        vec2 q = p * 2.0 + float(k) * vec2(0.37, 0.71);
        vec2 cell = floor(q);
        vec3 r3 = fract(vec3(cell.xyx + float(k) * 17.0) * 0.1031);
        r3 += dot(r3, r3.yzx + 33.33);
        float h = fract((r3.x + r3.y) * r3.z);
        vec2 center = cell + 0.25 + 0.5 * vec2(h, fract(h * 13.7));
        float phase = fract(frameTimeCounter * 1.3 + h * 7.0);
        vec2 d = q - center;
        float r = length(d);
        float ringR = phase * 0.5;
        float ring = sin((r - ringR) * 30.0) * (1.0 - smoothstep(0.0, 0.1, abs(r - ringR))) * (1.0 - phase);
        g += d / max(r, 1.0e-3) * ring;
    }
    return g * 0.1 * rainStrength;
}
