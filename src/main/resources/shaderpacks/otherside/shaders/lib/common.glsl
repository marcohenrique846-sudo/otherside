// Shared helpers: colour space, noise, the frame's jitter, packing, the shadow map's distortion, the light of the sun and the
// moon, fog, the sky. 1.90.0: rewritten: the sky scatters the light (deep overhead, bright at the horizon, burning low round
// the sun), but always from the game's own sky and fog colours, so the mod's worlds and weathers keep theirs.

const float PI = 3.14159265;

vec3 toLinear(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(2.2));
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

float saturate(float x) {
    return clamp(x, 0.0, 1.0);
}

/** Interleaved gradient noise: a different small offset on each pixel. */
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

/** The same, another pattern each frame where the frames are blended together (TAA), so its grain melts away. */
float grain(vec2 p) {
#ifdef TAA
    return ign(p + 5.588238 * float(frameCounter % 64));
#else
    return ign(p);
#endif
}

/** Where this frame's picture is shifted (under a pixel, in clip space over w): the frames together see between the pixels. */
vec2 frameJitter() {
#ifdef TAA
    const vec2 HALTON[8] = vec2[8](vec2(0.0, -0.1667), vec2(-0.25, 0.1667), vec2(0.25, -0.3889), vec2(-0.375, -0.0556),
            vec2(0.125, 0.2778), vec2(-0.125, -0.2778), vec2(0.375, 0.0556), vec2(-0.4375, 0.3889));
    return HALTON[frameCounter % 8] * 2.0 / vec2(viewWidth, viewHeight);
#else
    return vec2(0.0);
#endif
}

/** A normal in two numbers (0..1), octahedral. */
vec2 packNormal(vec3 n) {
    n /= abs(n.x) + abs(n.y) + abs(n.z);
    vec2 o = n.z >= 0.0 ? n.xy : (1.0 - abs(n.yx)) * vec2(n.x >= 0.0 ? 1.0 : -1.0, n.y >= 0.0 ? 1.0 : -1.0);
    return o * 0.5 + 0.5;
}

vec3 unpackNormal(vec2 e) {
    e = e * 2.0 - 1.0;
    vec3 n = vec3(e, 1.0 - abs(e.x) - abs(e.y));
    if (n.z < 0.0) {
        n.xy = (1.0 - abs(n.yx)) * vec2(n.x >= 0.0 ? 1.0 : -1.0, n.y >= 0.0 ? 1.0 : -1.0);
    }
    return normalize(n);
}

/** Two numbers (0..1, 8 bits each) in one of 16 bits. */
float pack2(vec2 v) {
    vec2 q = floor(clamp(v, 0.0, 1.0) * 255.0 + 0.5);
    return (q.x * 256.0 + q.y) / 65535.0;
}

vec2 unpack2(float f) {
    float v = floor(f * 65535.0 + 0.5);
    return vec2(floor(v / 256.0), mod(v, 256.0)) / 255.0;
}

/** A colour (0..1) in 16 bits: five, six, five. */
float packColor(vec3 c) {
    vec3 q = floor(clamp(c, 0.0, 1.0) * vec3(31.0, 63.0, 31.0) + 0.5);
    return (q.r * 2048.0 + q.g * 32.0 + q.b) / 65535.0;
}

vec3 unpackColor(float f) {
    float v = floor(f * 65535.0 + 0.5);
    float r = floor(v / 2048.0);
    v -= r * 2048.0;
    float g = floor(v / 32.0);
    return vec3(r, g, v - g * 32.0) / vec3(31.0, 63.0, 31.0);
}

/** How strongly the shadow map is squeezed at a point of it (more of it near the player, less far off). */
float shadowSqueeze(vec2 p) {
    return length(p) * 0.9 + 0.1;
}

vec3 distortShadow(vec3 p) {
    return vec3(p.xy / shadowSqueeze(p.xy), p.z * 0.5);
}

/** How high the sun is (-1..1; below 0 it is night). */
float sunElevation() {
    return sin(sunAngle * 2.0 * PI);
}

/** The colour of the light of the sun (warm low in the sky) or the moon, and how strong it is now (0 at dawn and dusk). */
vec3 celestialLight(out float strength) {
    float e = sunElevation();
    if (e > 0.0) {
        strength = smoothstep(0.0, 0.1, e);
        // the longer its way through the air, the more of its blue, then of its green, is gone
        float air = 1.0 / (e + 0.07);
        return exp(-vec3(0.010, 0.062, 0.150) * min(air, 14.0)) * vec3(1.02, 1.03, 1.08);
    }
    strength = smoothstep(0.0, 0.1, -e) * 0.32;
#ifdef EDEN_WORLD
    return vec3(0.84, 0.60, 1.0); // (1.107.0: no moon under the rock: the light of its crystals)
#else
    return vec3(0.50, 0.66, 1.0);
#endif
}

/** The view direction's light scattered round the sun (Henyey-Greenstein; g above 0: forward). */
float scatterPhase(float cosT, float g) {
    return (1.0 - g * g) / pow(max(1.0 + g * g - 2.0 * g * cosT, 1.0e-3), 1.5);
}

/** The sky in a direction (view space). */
vec3 skyAt(vec3 dir) {
    vec3 upDir = normalize(upPosition);
    float up = dot(dir, upDir);
    vec3 horizon = toLinear(fogColor);
    vec3 zenith = toLinear(skyColor);
    float e = sunElevation();
    float day = smoothstep(-0.05, 0.25, e);
    float clear = 1.0 - rainStrength * 0.85;
    // deeper overhead by day, in whatever colour this world's sky has
    zenith = mix(zenith, zenith * zenith / max(luma(zenith), 1.0e-3) * 0.82, 0.55 * day * clear);
    // a clear night is deep blue, not black
    if (hasSkylight) {
        float night = smoothstep(0.0, 0.25, -e) * clear;
#ifdef EDEN_WORLD
        zenith += vec3(0.0110, 0.0050, 0.0200) * night;
        horizon += vec3(0.0260, 0.0100, 0.0250) * night;
#else
        zenith += vec3(0.0055, 0.0105, 0.0260) * night;
        horizon += vec3(0.0090, 0.0170, 0.0340) * night;
#endif
    }
    float h = exp(-max(up, 0.0) * 5.5);
    vec3 col = mix(zenith, horizon, h);
    // 1.104.0: the air of the Crimson Eden is light above and below (1.107.0: by day)
#ifdef EDEN_WORLD
    float pale = smoothstep(-0.10, 0.22, e);
#else
    float pale = 0.0;
#endif
    col *= mix(mix(0.55, 1.35, pale), 1.0 + 0.45 * pale, smoothstep(-0.35, 0.0, up));
    col = mix(col, max(mix(vec3(luma(col)), col, 1.5), 0.0), pale);
    if (hasSkylight && e > -0.22) {
        float strength;
        vec3 lc = celestialLight(strength);
        vec3 sunDir = normalize(sunPosition);
        float s = dot(dir, sunDir);
        float low = exp(-e * e * 26.0) * clear;
        // the burning band low round the sun, rose opposite it
        vec3 flatSun = normalize(sunDir - upDir * dot(sunDir, upDir) + 1.0e-4);
        vec3 flatDir = normalize(dir - upDir * up + 1.0e-4);
        float side = dot(flatSun, flatDir) * 0.5 + 0.5;
        float band = exp(-abs(up) * 7.0);
        col += vec3(1.0, 0.36, 0.10) * low * band * pow(side, 3.0) * 0.75;
        col += vec3(0.62, 0.22, 0.34) * low * exp(-abs(up - 0.16) * 9.0) * (0.20 + 0.25 * (1.0 - side));
        vec3 glow = e > 0.0 ? lc : vec3(1.0, 0.45, 0.16);
        float vis = smoothstep(-0.12, 0.04, e) * clear;
        col += glow * vis * (scatterPhase(s, 0.55) * 0.045 + scatterPhase(s, 0.88) * 0.030);
    }
    return col;
}

/** The game's fog (its own start and end, so the mod's thick fog of a downpour and the water's fog show). */
vec3 applyFog(vec3 color, vec3 playerPos) {
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        return color; // under the water the composite pass sinks the far off into blue (the game's fog painted it all blue)
    }
#endif
    float dist = fogShape == 1 ? max(length(playerPos.xz), abs(playerPos.y)) : length(playerPos);
    float start = fogStart;
    float end = fogEnd;
    if (end <= start + 0.01) {
        start = far * 0.8;
        end = far;
    }
    float f = clamp((dist - start) / (end - start), 0.0, 1.0);
    vec3 fog = toLinear(fogColor);
    if (hasSkylight && isEyeInWater == 0 && end > far * 0.7) {
        // the edge of what is drawn melts into the very sky behind it; a fog of its own (a downpour's, a biome's) stays its colour
        fog = skyAt(normalize(mat3(gbufferModelView) * playerPos));
    }
    return mix(color, fog, f * f * (3.0 - 2.0 * f));
}

/** A point on the screen (0..1) and its depth, in view space. */
vec3 screenToView(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

/** How deep (view space z, below 0) a depth of the depth buffer is. */
float viewZ(float depth) {
    float n = depth * 2.0 - 1.0;
    return (gbufferProjectionInverse[2].z * n + gbufferProjectionInverse[3].z) / (gbufferProjectionInverse[2].w * n + gbufferProjectionInverse[3].w);
}

vec3 viewToScreen(vec3 view) {
    vec4 c = gbufferProjection * vec4(view, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

bool onScreen(vec2 s) {
    return s.x > 0.0 && s.x < 1.0 && s.y > 0.0 && s.y < 1.0;
}

/** The gleam of a light on a surface (GGX): {@code f0} what it mirrors looked at straight, {@code rough} 0 mirror .. 1 dull. */
vec3 gleam(vec3 n, vec3 toEye, vec3 toLight, float rough, vec3 f0) {
    vec3 h = normalize(toEye + toLight);
    float a = max(rough * rough, 0.0025);
    float ndh = max(dot(n, h), 0.0);
    float ndl = max(dot(n, toLight), 0.0);
    float ndv = max(dot(n, toEye), 1.0e-3);
    float d = ndh * ndh * (a * a - 1.0) + 1.0;
    float spread = a * a / (PI * d * d);
    float k = a * 0.5;
    float mask = 0.25 / ((ndl * (1.0 - k) + k) * (ndv * (1.0 - k) + k));
    vec3 f = f0 + (1.0 - f0) * pow(1.0 - max(dot(h, toEye), 0.0), 5.0);
    return min(f * (spread * mask * ndl), vec3(24.0));
}
