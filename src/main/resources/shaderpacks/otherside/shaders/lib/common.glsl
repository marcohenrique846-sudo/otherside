// Shared helpers: colour space, noise, the shadow map's distortion, the light of the sun and the moon, fog, the sky.

const float PI = 3.14159265;

vec3 toLinear(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(2.2));
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

/** Interleaved gradient noise: a different small offset on each pixel. */
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

/** More of the shadow map near the player, less far off (the same in the shadow pass and when it is read). */
vec3 distortShadow(vec3 p) {
    float f = length(p.xy) * 0.9 + 0.1;
    return vec3(p.xy / f, p.z * 0.5);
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
        return mix(vec3(1.0, 0.50, 0.20), vec3(1.0, 0.94, 0.84), smoothstep(0.0, 0.4, e));
    }
    strength = smoothstep(0.0, 0.1, -e) * 0.28;
    return vec3(0.55, 0.66, 1.0);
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
    return mix(color, toLinear(fogColor), f);
}

/** The sky in a direction (view space): the fog's colour at the horizon to the sky's overhead, the glow round the sun. */
vec3 skyAt(vec3 dir) {
    float up = dot(dir, normalize(upPosition));
    vec3 horizon = toLinear(fogColor);
    vec3 zenith = toLinear(skyColor);
    vec3 col = mix(horizon, zenith, smoothstep(-0.02, 0.38, up));
    col *= mix(0.55, 1.0, smoothstep(-0.35, 0.0, up));
    float strength;
    vec3 lc = celestialLight(strength);
    float s = max(dot(dir, normalize(sunPosition)), 0.0);
    float sun = sunElevation() > -0.1 ? 1.0 : 0.0;
    col += lc * (pow(s, 6.0) * 0.35 + pow(s, 48.0) * 1.2) * sun * (1.0 - rainStrength * 0.8) * smoothstep(-0.1, 0.05, sunElevation());
    return col;
}

/** A point on the screen (0..1) and its depth, in view space. */
vec3 screenToView(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}
