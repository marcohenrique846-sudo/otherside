// The clouds of the sky, drawn by the deferred pass over what lies behind them (so the water mirrors them): CLOUD_STYLE 1,
// volumetric (a layer of cloud marched through, lit and shaded inside, a silver edge toward the sun: the Photon look), or 2,
// soft (one thin layer, fluffy and light: the Nostalgia look). 0 leaves the game's own. The Void Castle draws its own
// wheeling clouds (shaded in its style by gbuffers_basic), so the sky's are left out there; and none where there is no sky.

// (included by the deferred pass and, for the clouds' shadows and the puddles' noise, by lib/lighting.glsl)
#ifndef CLOUDS_GLSL
#define CLOUDS_GLSL

const float CLOUD_THICK = 110.0;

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
    vec2 p = (xz + cloudWind()) * 0.0016;
    float n = cloudNoise2(p) * 0.55 + cloudNoise2(p * 2.3 + 7.1) * 0.28 + cloudNoise2(p * 5.1 - 3.7) * 0.17;
    float amount = clamp(0.40 * CLOUD_AMOUNT + rainStrength * 0.35, 0.0, 0.95);
    return smoothstep(1.0 - amount, 1.0 - amount + 0.28, n);
}

/** How thick the cloud is at a point of the world (the volumetric style). {@code detail}: with its billows. */
float cloudDensity(vec3 p, bool detail) {
    float h = (p.y - CLOUD_HEIGHT) / CLOUD_THICK;
    if (h < 0.0 || h > 1.0) {
        return 0.0;
    }
    float cover = cloudCover(p.xz);
    if (cover <= 0.0) {
        return 0.0;
    }
    // flat bottoms, rounded tops (taller where the cover is thicker)
    float shape = smoothstep(0.0, 0.08, h) * (1.0 - smoothstep(0.25 + cover * 0.65, 0.3 + cover * 0.7, h));
    float d = cover * shape;
    if (detail && d > 0.0) {
        vec3 q = (p + vec3(cloudWind().x, 0.0, cloudWind().y)) * 0.045;
        float billow = cloudNoise3(q) * 0.62 + cloudNoise3(q * 2.7) * 0.38;
        d = clamp(d - (1.0 - billow) * 0.42 * (1.0 - h * 0.3), 0.0, 1.0);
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
    float lo = CLOUD_HEIGHT;
    float hi = CLOUD_HEIGHT + CLOUD_THICK;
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
    t1 = min(t1, min(maxDist, t0 + 1400.0));
    if (t1 <= t0 || t0 > 5000.0) {
        return vec4(0.0);
    }
    int steps = CLOUD_QUALITY;
    float stepLen = (t1 - t0) / float(steps);
    float t = t0 + stepLen * ign(gl_FragCoord.xy);
    float trans = 1.0;
    vec3 light = vec3(0.0);
    // light scattered forward round the sun, a little back
    float phase = mix(0.8, 3.2, pow(max(cosT, 0.0), 6.0)) * 0.12 + 0.06;
    for (int i = 0; i < steps; i++) {
        vec3 p = cameraPosition + dir * t;
        float d = cloudDensity(p, true);
        if (d > 0.01) {
            // how much cloud lies toward the light
            float od = 0.0;
            for (int j = 1; j <= 3; j++) {
                od += cloudDensity(p + toLight * float(j * j) * 6.0, false) * float(j) * 6.0;
            }
            float h = (p.y - CLOUD_HEIGHT) / CLOUD_THICK;
            float beer = exp(-od * 0.09);
            float powder = 1.0 - exp(-d * 6.0);
            vec3 s = sun * (beer * powder * phase * 2.4 + beer * 0.04) + ambient * mix(0.35, 1.0, h);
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
    float haze = exp(-t0 * 0.00045);
    return vec4(light / max(a, 1.0e-4), a * haze);
#elif CLOUD_STYLE == 2
    float plane = CLOUD_HEIGHT + 30.0;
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
    float haze = exp(-t * 0.00035);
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
#ifdef CLOUD_HIGH_LAYER
    if (dir.y < 0.01) {
        return vec4(0.0);
    }
    float plane = CLOUD_HEIGHT + 560.0;
    float t = (plane - cameraPosition.y) / dir.y;
    if (t <= 0.0 || t > maxDist) {
        return vec4(0.0);
    }
    vec2 xz = cameraPosition.xz + dir.xz * t + cloudWind() * 1.7;
    // stretched along the wind, a little bent, in patches over the sky
    vec2 warp = vec2(cloudNoise2(xz * 0.0006), cloudNoise2(xz * 0.0006 + 5.2)) * 1.6;
    vec2 q = vec2(xz.x * 0.0010 + xz.y * 0.0003, xz.y * 0.0046 - xz.x * 0.0011) + warp;
    float n = cloudNoise2(q) * 0.55 + cloudNoise2(q * 2.2 + 3.3) * 0.3 + cloudNoise2(q * 5.3 - 1.9) * 0.15;
    float patches = cloudNoise2(xz * 0.00032 + 9.0);
    float amount = clamp(0.38 * CLOUD_AMOUNT + rainStrength * 0.3, 0.0, 0.9);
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
    return vec4(col, c * 0.55 * haze * mix(0.35, 1.0, smoothstep(-0.1, 0.1, sunElevation())));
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
    float h = CLOUD_HEIGHT + 30.0;
#else
    float h = CLOUD_HEIGHT + CLOUD_THICK * 0.3;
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
