// 1.65.0: the Spirit Dimension's ground is haunted. A pale cyan mist drifts over it in slow, torn sheets, and souls glide across
// it: a soft glowing head with a long tail that wavers behind it, each fading in, crossing some twenty blocks and fading out.
// Only the spirit/ programs (dimension.properties) define SPIRIT_WORLD, so this is drawn nowhere else.

#ifndef SPIRIT_GLSL
#define SPIRIT_GLSL

vec2 spiritHash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.xx + q.yz) * q.zy);
}

float spiritNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = spiritHash(i).x;
    float b = spiritHash(i + vec2(1.0, 0.0)).x;
    float c = spiritHash(i + vec2(0.0, 1.0)).x;
    float d = spiritHash(i + vec2(1.0, 1.0)).x;
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

/** The torn sheets of mist (0..1) at a point of the ground. */
float spiritMist(vec2 p, float t) {
    vec2 q = p * 0.16 + vec2(t * 0.10, t * 0.04);
    q += vec2(spiritNoise(p * 0.07 - t * 0.02), spiritNoise(p * 0.07 + 5.2)) * 1.6; // the wind bends them
    float m = spiritNoise(q) * 0.6 + spiritNoise(q * 2.3 - vec2(t * 0.17, -t * 0.09)) * 0.3 + spiritNoise(q * 5.1) * 0.1;
    return smoothstep(0.52, 0.86, m);
}

/** The souls gliding over the ground (0..about 1) at a point: one per cell of SOUL_CELL blocks, those of the next cells too. */
float spiritSouls(vec2 p, float t) {
    const float SOUL_CELL = 14.0;
    vec2 cell = floor(p / SOUL_CELL);
    float glow = 0.0;
    for (int i = -1; i <= 1; i++) {
        for (int j = -1; j <= 1; j++) {
            vec2 c = cell + vec2(i, j);
            vec2 h = spiritHash(c * 1.37 + 0.5);
            float angle = h.x * 6.2832;
            vec2 dir = vec2(cos(angle), sin(angle));
            float period = 16.0 + h.y * 14.0;
            float phase = fract(t / period + h.y * 3.7);
            vec2 head = (c + 0.5) * SOUL_CELL + dir * (phase - 0.5) * 22.0;
            vec2 d = p - head;
            float along = dot(d, dir);
            float side = dot(d, vec2(-dir.y, dir.x));
            // the tail sways like a ribbon, more toward its end
            float back = max(-along, 0.0);
            side += sin(along * 1.1 + t * 3.0 + h.x * 9.0) * 0.22 * min(back / 3.0, 1.0);
            float width = 0.18 + back * 0.05;
            float tail = exp(-side * side / width) * exp(-back * 0.32) * step(along, 0.4);
            float headGlow = exp(-(along * along + side * side) / 0.22) * 1.6;
            float fade = sin(phase * 3.1416);
            fade *= fade;
            glow += (tail + headGlow) * fade;
        }
    }
    return glow;
}

/**
 * The haunting's light, added to a surface of the Spirit Dimension (linear, HDR): only on what faces up (the ground, the
 * tops of things), the mist faint, the souls brighter, flickering a little.
 */
vec3 spiritGround(vec3 worldPos, vec3 normal) {
    float up = smoothstep(0.35, 0.9, normal.y);
    if (up <= 0.0) {
        return vec3(0.0);
    }
    float t = frameTimeCounter;
    vec2 p = worldPos.xz;
    float mist = spiritMist(p, t);
    float souls = spiritSouls(p, t);
    float flicker = 0.85 + 0.15 * sin(t * 6.3 + p.x * 0.31 + p.y * 0.17);
    vec3 cyan = vec3(0.28, 0.86, 1.0);
    return cyan * (mist * 0.09 + souls * 0.55 * flicker) * up * SPIRIT_GHOST_STRENGTH;
}

#endif
