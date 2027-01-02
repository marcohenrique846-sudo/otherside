// Unlit geometry: defines BASIC / SKY / SKY_TEXTURED / CLOUDS / WEATHER / EMISSIVE / GLINT / LIGHTNING.
// 1.90.0: the mod's own effects shine as light does: its glows, beams, slashes and bolts (eyes, beacon beams, lightning) are
// brighter than any lit thing, so they bloom and the mirrors catch them (EFFECT_GLOW); and the Spirit Dimension's roots, which
// Iris would not draw (it hides every shader it does not know), live here.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 playerPos;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

#if (defined BASIC || defined CLOUDS) && CLOUD_STYLE != 0
/**
 * The Void Castle's wheeling clouds (flat boxes the mod draws in plain colour in the clouds' stage), in the pack's style: lit by
 * the sun on the faces turned to it, silver toward it, their surface broken into soft billows (volumetric) or left smooth and
 * pale (soft).
 */
float softHash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float softNoise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(softHash(i), softHash(i + vec3(1, 0, 0)), f.x), mix(softHash(i + vec3(0, 1, 0)), softHash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(softHash(i + vec3(0, 0, 1)), softHash(i + vec3(1, 0, 1)), f.x), mix(softHash(i + vec3(0, 1, 1)), softHash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

vec4 castleCloud(vec4 c) {
    vec3 world = playerPos + cameraPosition;
    vec3 nrm = normalize(cross(dFdx(playerPos), dFdy(playerPos)));
    if (dot(nrm, playerPos) > 0.0) {
        nrm = -nrm;
    }
    float strength;
    vec3 lc = celestialLight(strength);
    vec3 toLight = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    vec3 dir = normalize(playerPos);
    vec3 base = toLinear(c.rgb);
    float ndl = max(dot(nrm, toLight), 0.0);
    float silver = pow(max(dot(dir, toLight), 0.0), 6.0);
    float up = nrm.y * 0.5 + 0.5;
#if CLOUD_STYLE == 1
    // soft billows drifting over the faces (smooth noise, not blocks)
    vec3 q = world * 0.09 + vec3(frameTimeCounter * 0.05, 0.0, frameTimeCounter * 0.03);
    float billow = softNoise(q) * 0.65 + softNoise(q * 2.3) * 0.35;
    float soft = mix(0.84, 1.08, billow) * mix(0.66, 1.0, up);
    vec3 col = base * soft * (0.55 + lc * strength * (ndl * 0.9 + silver * 1.4)) + toLinear(skyColor) * 0.12 * up;
    return vec4(col, c.a);
#else
    vec3 col = base * mix(0.8, 1.05, up) * (0.75 + lc * strength * (ndl * 0.35 + silver * 0.6)) + toLinear(skyColor) * 0.2;
    return vec4(col, c.a * 0.8);
#endif
}
#endif

#ifdef SKY
#ifdef NIGHT_SKY
float skyHash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float skyNoise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(skyHash(i), skyHash(i + vec3(1, 0, 0)), f.x), mix(skyHash(i + vec3(0, 1, 0)), skyHash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(skyHash(i + vec3(0, 0, 1)), skyHash(i + vec3(1, 0, 1)), f.x), mix(skyHash(i + vec3(0, 1, 1)), skyHash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

/** The milky way and the faint stars of a clear night, turning with the sky (a direction in the world). */
vec3 nightSky(vec3 dir) {
    float night = smoothstep(0.02, 0.22, -sunElevation()) * (1.0 - rainStrength) * smoothstep(-0.02, 0.25, dir.y);
    if (night <= 0.0) {
        return vec3(0.0);
    }
    float turn = sunAngle * 2.0 * PI;
    vec3 d = vec3(cos(turn) * dir.x - sin(turn) * dir.y, sin(turn) * dir.x + cos(turn) * dir.y, dir.z);
    vec3 pole = normalize(vec3(0.10, 0.30, 0.95));
    float off = dot(d, pole);
    float wisps = skyNoise(d * 5.0) * 0.55 + skyNoise(d * 12.0) * 0.30 + skyNoise(d * 27.0) * 0.15;
    float band = exp(-off * off * 16.0) * smoothstep(0.25, 0.85, wisps + 0.12);
    float dust = smoothstep(0.42, 0.68, skyNoise(d * 7.0 + 9.0)) * exp(-off * off * 70.0);
    vec3 way = mix(vec3(0.30, 0.42, 0.85), vec3(0.88, 0.66, 0.78), exp(-off * off * 60.0) * 0.7) * band * (1.0 - dust * 0.75) * 0.13;
    // small stars, thicker in the band
    vec3 q = d * 190.0;
    vec3 cell = floor(q);
    float h = skyHash(cell);
    float star = step(0.9965 - 0.006 * band, h) * (1.0 - smoothstep(0.10, 0.42, length(fract(q) - 0.5)));
    float twinkle = 0.75 + 0.25 * sin(frameTimeCounter * (2.0 + h * 5.0) + h * 900.0);
    vec3 tone = mix(vec3(0.65, 0.78, 1.0), vec3(1.0, 0.82, 0.62), fract(h * 531.7));
    return (way + tone * star * twinkle * 0.45 * fract(h * 177.3)) * night;
}
#endif
#endif

#ifdef EMISSIVE
/**
 * The Spirit Dimension's roots (client/SpiritRoots marks them by a vertex alpha of 252): the life of the mod's own shader for
 * them: they sway and writhe, pulses of light run along them, their knots and spores throb.
 */
vec4 spiritRoots(vec2 p) {
    const float TAU = 6.2831853;
    float t = frameTimeCounter;
    vec2 swaying = vec2(sin(TAU * t / 8.0 + p.y * 25.0), cos(TAU * t / 10.0 + p.x * 25.0)) * 1.4
            + vec2(sin(TAU * t / 3.0 + p.y * 61.0 + p.x * 17.0), cos(TAU * t * 0.8 / 3.0 + p.x * 53.0 - p.y * 13.0)) * 0.6;
    vec4 c = textureLod(gtexture, fract(p + swaying / 128.0), 0.0);
    float wave = 0.5 + 0.5 * sin(TAU * t / 6.0 - (p.x + p.y) * 18.0);
    float pulse = pow(0.5 + 0.5 * sin(TAU * t / 4.0 - (p.x * 1.3 - p.y * 0.7) * 30.0), 10.0);
    float bright = smoothstep(0.8, 0.95, c.r / max(c.g, 0.001));
    float throb = 0.5 + 0.5 * sin(TAU * t / 2.5 + dot(floor(p * 128.0), vec2(1.7, 2.3)));
    c.rgb = toLinear(c.rgb) * (0.7 + 0.5 * wave + 1.6 * pulse + bright * 1.8 * throb) * EFFECT_GLOW;
    c.a *= clamp(0.7 + 0.25 * wave + 0.35 * pulse + bright * 0.4 * throb, 0.0, 1.0);
    // as light as the place is (their vertices carry its light in their colour)
    c.rgb *= glcolor.rgb;
    return c;
}
#endif

void main() {
#if defined SKY
    if (renderStage == MC_RENDER_STAGE_STARS) {
        outColor = vec4(toLinear(glcolor.rgb) * 2.6, glcolor.a);
        return;
    }
    vec3 dir = normalize(screenToView(gl_FragCoord.xy / vec2(viewWidth, viewHeight), 1.0));
    vec3 sky = skyAt(dir);
#if defined NIGHT_SKY && !defined EDEN_WORLD
    if (hasSkylight) {
        sky += nightSky(normalize(mat3(gbufferModelViewInverse) * dir));
    }
#endif
    outColor = vec4(sky, 1.0);
#elif defined SKY_TEXTURED
    vec4 c = texture(gtexture, texcoord) * glcolor;
#ifdef ROUND_SUN
    if (renderStage == MC_RENDER_STAGE_SUN) {
        // a round, burning disc in the middle of the game's picture of it, orange as it sets
        float r = length(texcoord - 0.5);
        float strength;
        vec3 lc = celestialLight(strength);
        float disc = 1.0 - smoothstep(0.070, 0.082, r);
        float halo = exp(-r * 22.0) * 0.10 * (1.0 - smoothstep(0.3, 0.5, r));
        outColor = vec4(lc * (disc * 26.0 * (1.0 - 0.45 * r * r * 160.0) + halo * 6.0) * (1.0 - rainStrength), 1.0);
        return;
    }
#endif
    float boost = renderStage == MC_RENDER_STAGE_SUN ? 4.0 : renderStage == MC_RENDER_STAGE_MOON ? 1.6 : 1.0;
    vec3 lit = toLinear(c.rgb) * boost;
#ifdef EDEN_WORLD
    lit = mix(vec3(luma(lit)), lit, 1.35) * 1.45; // the vault of rock, in the same bright air as the land
#endif
    outColor = vec4(lit, c.a);
#elif defined CLOUDS
#if CLOUD_STYLE != 0
    if (heightLimit == 320 && bedrockLevel == 0) {
        // the Void Castle's (if Iris draws them as clouds rather than plain colour)
        outColor = castleCloud(glcolor);
        return;
    }
    discard; // the sky's clouds are the pack's own (lib/clouds.glsl)
#endif
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.01) {
        discard;
    }
    float strength;
    vec3 lc = celestialLight(strength);
    vec3 col = toLinear(c.rgb) * (0.9 + lc * strength * 0.35);
    outColor = vec4(col, c.a);
#elif defined WEATHER
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.01) {
        discard;
    }
    vec3 rain = toLinear(c.rgb);
    rain = mix(vec3(luma(rain)), rain, 0.35) * 1.3;
    outColor = vec4(rain * toLinear(texture(lightmap, lmcoord).rgb), c.a * 0.6);
#elif defined EMISSIVE
    if (glcolor.a > 0.985 && glcolor.a < 0.991) {
        outColor = spiritRoots(texcoord);
        if (outColor.a < 0.01) {
            discard;
        }
        outColor.rgb = applyFog(outColor.rgb, playerPos);
        return;
    }
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.01) {
        discard;
    }
    // 1.72.0: a whole model glowing softly (Mit: drawn by the mod as a beam, its vertex alpha 254) keeps its colours, only a
    // little brighter; beams and eyes burn
    bool model = glcolor.a > 0.99 && glcolor.a < 0.999;
    if (model && c.a < 0.1) {
        discard;
    }
    outColor = model ? vec4(toLinear(c.rgb / glcolor.a) * 1.2, 1.0) : vec4(toLinear(c.rgb) * mix(2.6, 1.35, smoothstep(0.35, 0.9, luma(toLinear(c.rgb)))) * EFFECT_GLOW, c.a);
#elif defined LIGHTNING
    // bolts, and the mod's slashes, rings, beams and trails (plain colour, laid over as light)
    vec4 c = glcolor;
    if (c.a < 0.004) {
        discard;
    }
    outColor = vec4(toLinear(c.rgb) * 2.6 * EFFECT_GLOW, c.a);
#elif defined GLINT
    vec4 c = texture(gtexture, texcoord) * glcolor;
    outColor = vec4(toLinear(c.rgb), c.a);
#else
    vec4 c = glcolor;
#if defined BASIC && CLOUD_STYLE != 0
    if (renderStage == MC_RENDER_STAGE_CLOUDS) {
        outColor = castleCloud(c);
        return;
    }
#endif
#ifdef TEXTURED
    c *= texture(gtexture, texcoord);
#endif
    if (c.a < 0.01) {
        discard;
    }
    outColor = vec4(toLinear(c.rgb), c.a);
#endif
}
