// The clouds of the sky, drawn by the deferred pass over what lies behind them (so the water mirrors them): CLOUD_STYLE 1,
// volumetric (a layer of cloud marched through, lit and shaded inside, a silver edge toward the sun: the Photon look), or 2,
// soft (one thin layer, fluffy and light: the Nostalgia look). 0 leaves the game's own. The Void Castle draws its own
// wheeling clouds (shaded in its style by gbuffers_basic), so the sky's are left out there; and none where there is no sky.

// (included by the deferred pass and, for the clouds' shadows and the puddles' noise, by lib/lighting.glsl)
#ifndef CLOUDS_GLSL
#define CLOUDS_GLSL

#ifdef EDEN_WORLD
// 1.107.0: under the rock of the Crimson Eden: a thin low sea of them, which its floating garden stands over
const float CLOUD_BASE = 132.0;
const float CLOUD_THICK = 34.0;
const float CLOUD_SPREAD = 0.0042;
const float CLOUD_FAR = 620.0;
#else
const float CLOUD_BASE = CLOUD_HEIGHT;
const float CLOUD_THICK = 110.0;
const float CLOUD_SPREAD = 0.0024;
const float CLOUD_FAR = 1400.0;
#endif

float cloudHash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float cloudHash2(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float cloudNoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(cloudHash2(i), cloudHash2(i + vec2(1.0, 0.0)), f.x),
               mix(cloudHash2(i + vec2(0.0, 1.0)), cloudHash2(i + vec2(1.0, 1.0)), f.x), f.y);
}

float cloudNoise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(cloudHash(i), cloudHash(i + vec3(1, 0, 0)), f.x), mix(cloudHash(i + vec3(0, 1, 0)), cloudHash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(cloudHash(i + vec3(0, 0, 1)), cloudHash(i + vec3(1, 0, 1)), f.x), mix(cloudHash(i + vec3(0, 1, 1)), cloudHash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

/** Where clouds are seen from above (0..1): their spread over the sky, drifting with the wind. */
vec2 cloudWind() {
    return vec2(frameTimeCounter * 2.4, frameTimeCounter * 0.7) * CLOUD_SPEED;
}

float cloudCover(vec2 xz) {
    vec2 p = (xz + cloudWind()) * CLOUD_SPREAD;
    float n = cloudNoise2(p) * 0.52 + cloudNoise2(p * mat2(1.84, -1.38, 1.38, 1.84) + 7.1) * 0.30 + cloudNoise2(p * 5.3 - 3.7) * 0.18;
    float amount = clamp(0.43 * sqrt(CLOUD_AMOUNT) + rainStrength * 0.35, 0.0, 0.95);
    return smoothstep(1.0 - amount, 1.0 - amount + 0.28, n);
}

/** How thick a cloud of that cover is at a height of the layer (0..1): flat bottoms, tops taller where the cover is thicker. */
float cloudBody(float cover, float h) {
    if (cover <= 0.0 || h < 0.0 || h > 1.0) {
        return 0.0;
    }
    return cover * smoothstep(0.0, 0.08, h) * (1.0 - smoothstep(0.25 + cover * 0.65, 0.3 + cover * 0.7, h));
}

/** The same at a point of the world, with its billows (the volumetric style). */
float cloudDensity(vec3 p, float cover) {
    float d = cloudBody(cover, (p.y - CLOUD_BASE) / CLOUD_THICK);
    if (d > 0.0) {
        vec3 q = (p + vec3(cloudWind().x, 0.0, cloudWind().y)) * 0.045;
        q.y -= frameTimeCounter * 0.02 * CLOUD_SPEED; // they boil slowly
        float billow = cloudNoise3(q) * 0.58;
        if (d <= (0.58 - billow) * 0.62) {
            return 0.0; // torn away here whatever the finer billows say
        }
        billow += cloudNoise3(q * 2.7) * 0.28;
        if (d <= (0.86 - billow) * 0.62) {
            return 0.0;
        }
        billow += cloudNoise3(q * 6.9) * 0.14;
        // whole inside, torn at the rim
        d = clamp((d - (1.0 - billow) * 0.62) * 1.9, 0.0, 1.0);
    }
    return d;
}

/** The sky's clouds in a direction (world space) up to {@code maxDist}: their colour (rgb) and how much they hide (a). */
vec4 skyClouds(vec3 dir, float maxDist) {
    float camY = cameraPosition.y;
    float strength;
    vec3 lc = celestialLight(strength);
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    float cosT = dot(dir, toLight);
    vec3 ambient = mix(toLinear(fogColor), toLinear(skyColor), 0.5) * 1.1 + 0.02;
    vec3 sun = lc * strength * 3.2 * (1.0 - rainStrength * 0.7);

#if CLOUD_STYLE == 1
    // where the ray is within the layer
    float lo = CLOUD_BASE;
    float hi = CLOUD_BASE + CLOUD_THICK;
    float t0;
    float t1;
    if (abs(dir.y) < 1.0e-4) {
        if (camY < lo || camY > hi) {
            return vec4(0.0);
        }
        t0 = 0.0;
        t1 = 2400.0;
    } else {
        float ta = (lo - camY) / dir.y;
        float tb = (hi - camY) / dir.y;
        t0 = max(min(ta, tb), 0.0);
        t1 = max(ta, tb);
    }
    t1 = min(t1, min(maxDist, t0 + CLOUD_FAR));
    if (t1 <= t0 || t0 > 5000.0) {
        return vec4(0.0);
    }
    int steps = CLOUD_QUALITY;
    float stepLen = (t1 - t0) / float(steps);
    float t = t0 + stepLen * grain(gl_FragCoord.xy);
    float trans = 1.0;
    vec3 light = vec3(0.0);
    // light scattered forward round the sun, a little back
    float phase = mix(0.8, 3.2, pow(max(cosT, 0.0), 6.0)) * 0.12 + 0.06;
    for (int i = 0; i < steps; i++) {
        vec3 p = cameraPosition + dir * t;
        float cover = cloudCover(p.xz);
        float d = cloudDensity(p, cover);
        if (d > 0.01) {
            // how much cloud lies toward the light (near by, the cover is the same: it changes over hundreds of blocks)
            float h = (p.y - CLOUD_BASE) / CLOUD_THICK;
            float rise = toLight.y / CLOUD_THICK;
            float od = cloudBody(cover, h + rise * 6.0) * 6.0 + cloudBody(cover, h + rise * 24.0) * 12.0
                    + cloudBody(cloudCover(p.xz + toLight.xz * 54.0), h + rise * 54.0) * 18.0;
            // the light that came straight, and that scattered on its way (it goes deeper, from every side)
            float beer = exp(-od * 0.085);
            float deep = exp(-od * 0.022) * 0.42;
            float powder = 1.0 - exp(-d * 7.0) * 0.75;
            vec3 s = sun * ((beer * phase * 2.1 + deep * 0.20) * powder) + ambient * mix(0.38, 0.95, h);
            float absorb = 1.0 - exp(-d * stepLen * 0.07);
            light += trans * absorb * s;
            trans *= 1.0 - absorb;
            if (trans < 0.03) {
                break;
            }
        }
        t += stepLen;
    }
    float a = 1.0 - trans;
    // far off, the clouds fade into the haze of the sky
    float haze = exp(-t0 * 0.00045) * smoothstep(0.0, 0.09, abs(dir.y));
    return vec4(light / max(a, 1.0e-4), a * haze);
#elif CLOUD_STYLE == 2
    float plane = CLOUD_BASE + 30.0;
    if (abs(dir.y) < 1.0e-3) {
        return vec4(0.0);
    }
    float t = (plane - camY) / dir.y;
    if (t <= 0.0 || t > maxDist || t > 6000.0) {
        return vec4(0.0);
    }
    vec2 xz = cameraPosition.xz + dir.xz * t;
    float c = cloudCover(xz);
    // soft, fluffy edges: a finer noise eats into them
    float puff = cloudNoise2((xz + cloudWind()) * 0.02) * 0.5 + cloudNoise2((xz + cloudWind()) * 0.051) * 0.5;
    c = smoothstep(0.08, 0.75, c * (0.7 + 0.6 * puff));
    if (c <= 0.0) {
        return vec4(0.0);
    }
    // lit from the side the light comes from: thinner toward it, brighter there
    float toward = cloudCover(xz + toLight.xz * 22.0);
    float lit = clamp(1.0 - (toward - c * 0.6) * 0.9, 0.25, 1.0);
    vec3 col = ambient * 0.85 + sun * 0.38 * lit * (0.75 + 0.5 * pow(max(cosT, 0.0), 8.0));
    float haze = exp(-t * 0.00035) * smoothstep(0.0, 0.09, abs(dir.y));
    return vec4(col, c * 0.92 * haze);
#else
    return vec4(0.0);
#endif
}

/** Whether this world's sky has the pack's clouds (not in the Void Castle, which draws its own, nor where there is no sky). */
bool skyHasClouds() {
    return hasSkylight && !(heightLimit == 320 && bedrockLevel == 0);
}

/**
 * 1.64.0: the high layer, far above the others: thin streaks of cloud drawn out along the wind (cirrus), lit by the sun
 * and the sky, fading toward the horizon. Its colour (rgb) and how much it hides (a), in a direction (world space).
 */
vec4 highClouds(vec3 dir, float maxDist) {
#if defined CLOUD_HIGH_LAYER && !defined EDEN_WORLD
    if (dir.y < 0.01) {
        return vec4(0.0);
    }
    float plane = CLOUD_BASE + 560.0;
    float t = (plane - cameraPosition.y) / dir.y;
    if (t <= 0.0 || t > maxDist) {
        return vec4(0.0);
    }
    vec2 xz = cameraPosition.xz + dir.xz * t + cloudWind() * 1.7;
    // stretched along the wind, a little bent, in patches over the sky
    vec2 warp = vec2(cloudNoise2(xz * 0.0011), cloudNoise2(xz * 0.0011 + 5.2)) * 2.4;
    vec2 q = vec2(xz.x * 0.0016 + xz.y * 0.0005, xz.y * 0.0031 - xz.x * 0.0009) + warp;
    vec2 q2 = q * mat2(0.8, -0.6, 0.6, 0.8);
    float n = cloudNoise2(q) * 0.46 + cloudNoise2(q2 * 2.3 + 3.3) * 0.28 + cloudNoise2(q * 5.3 - 1.9 + warp) * 0.17 + cloudNoise2(q2 * 11.7) * 0.09;
    float patches = cloudNoise2(xz * 0.00032 + 9.0);
    float amount = clamp(0.30 * sqrt(CLOUD_AMOUNT) + rainStrength * 0.3, 0.0, 0.9);
    float c = smoothstep(1.0 - amount, 1.0 - amount + 0.32, n * (0.55 + 0.9 * patches));
    if (c <= 0.0) {
        return vec4(0.0);
    }
    float strength;
    vec3 lc = celestialLight(strength);
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    float cosT = max(dot(dir, toLight), 0.0);
    vec3 ambient = mix(toLinear(fogColor), toLinear(skyColor), 0.6) * 1.15 + 0.003;
    vec3 col = ambient + lc * strength * (1.0 - rainStrength * 0.7) * (0.9 + 2.2 * pow(cosT, 10.0));
    float haze = exp(-t * 0.0002) * smoothstep(0.01, 0.14, dir.y);
    // at night only faint
    return vec4(col, c * 0.42 * haze * mix(0.35, 1.0, smoothstep(-0.1, 0.1, sunElevation())));
#else
    return vec4(0.0);
#endif
}

/**
 * 1.64.0: how much of the sun's (or the moon's) light the clouds let through to a point (player space): 1 under clear sky,
 * less under a cloud. The cover is read where the light's way up from the point crosses the clouds, so the shadows drift
 * with them.
 */
float cloudShadow(vec3 playerPos) {
#ifdef CLOUD_SHADOWS
#if CLOUD_STYLE != 0
    if (!skyHasClouds()) {
        return 1.0;
    }
    vec3 w = playerPos + cameraPosition;
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    if (toLight.y < 0.05) {
        return 1.0;
    }
#if CLOUD_STYLE == 2
    float h = CLOUD_BASE + 30.0;
#else
    float h = CLOUD_BASE + CLOUD_THICK * 0.3;
#endif
    float t = (h - w.y) / toLight.y;
    if (t < 0.0) {
        return 1.0; // above the clouds
    }
    float c = cloudCover(w.xz + toLight.xz * t);
    return 1.0 - smoothstep(0.1, 0.65, c) * clamp(0.75 * CLOUD_SHADOW_STRENGTH, 0.0, 0.95);
#endif
#endif
    return 1.0;
}

#endif
