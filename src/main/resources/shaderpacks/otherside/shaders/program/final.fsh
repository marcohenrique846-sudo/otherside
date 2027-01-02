// The picture: sharpened a little (the blended frames are soft), the glow round bright lights, the lens, then the film look:
// exposure, the tone curve, saturation, a soft vignette. 1.90.0: rewritten.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const bool colortex0MipmapEnabled = true;
*/

in vec2 texcoord;
flat in vec3 flare;

layout(location = 0) out vec4 outColor;

/** A smooth look at a mip level of the picture (cubic: no squares show). */
vec3 blurred(vec2 uv, float lod) {
    vec2 size = vec2(viewWidth, viewHeight) / exp2(lod);
    vec2 at = uv * size - 0.5;
    vec2 f = fract(at);
    at -= f;
    vec2 f2 = f * f;
    vec2 f3 = f2 * f;
    vec2 w0 = (1.0 - f) * (1.0 - f) * (1.0 - f) / 6.0;
    vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
    vec2 w3 = f3 / 6.0;
    vec2 w2 = 1.0 - w0 - w1 - w3;
    vec2 g0 = w0 + w1;
    vec2 g1 = w2 + w3;
    vec2 p0 = (at - 0.5 + w1 / g0) / size;
    vec2 p1 = (at + 1.5 + w3 / g1) / size;
    return (textureLod(colortex0, p0, lod).rgb * g0.x + textureLod(colortex0, vec2(p1.x, p0.y), lod).rgb * g1.x) * g0.y
            + (textureLod(colortex0, vec2(p0.x, p1.y), lod).rgb * g0.x + textureLod(colortex0, p1, lod).rgb * g1.x) * g1.y;
}

/** Tone curve 1: deep shadows, a long straight middle, soft lights, the colours kept (after Uchimura). */
vec3 filmCurve(vec3 x) {
    const float A = 1.05;
    const float M = 0.20;
    const float L = 0.36;
    const float C = 1.30;
    const float L0 = (1.0 - M) * L / A;
    const float S0 = M + L0;
    const float S1 = M + A * L0;
    const float C2 = A / (1.0 - S1);
    vec3 w0 = 1.0 - smoothstep(vec3(0.0), vec3(M), x);
    vec3 w2 = step(vec3(M + L0), x);
    vec3 toe = M * pow(x / M, vec3(C));
    vec3 shoulder = 1.0 - (1.0 - S1) * exp(-C2 * (x - S0));
    vec3 line = M + A * (x - M);
    return toe * w0 + line * (1.0 - w0 - w2) + shoulder * w2;
}

/** Tone curve 2: ACES (fitted): strong contrast. */
vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

/** Tone curve 3: gentle: bright things pale slowly (Reinhard on the brightness). */
vec3 gentle(vec3 x) {
    float l = luma(x);
    float to = l * (1.0 + l / 16.0) / (1.0 + l);
    vec3 each = x * (1.0 + x / 16.0) / (1.0 + x);
    return clamp(mix(x * to / max(l, 1.0e-4), each, each), 0.0, 1.0);
}

#ifdef LENS_FLARE
vec3 lensFlare() {
    if (flare.z < 0.01) {
        return vec3(0.0);
    }
    float strength;
    vec3 lc = celestialLight(strength);
    vec2 aspect = vec2(viewWidth / viewHeight, 1.0);
    vec2 toward = 0.5 - flare.xy;
    vec3 sum = vec3(0.0);
    const vec4 GHOSTS[5] = vec4[5](vec4(0.55, 0.055, 0.35, 0.10), vec4(0.85, 0.030, 0.70, 0.13), vec4(1.35, 0.085, 0.20, 0.06),
            vec4(1.70, 0.045, 0.55, 0.10), vec4(2.15, 0.130, 0.85, 0.05));
    for (int i = 0; i < 5; i++) {
        vec4 g = GHOSTS[i];
        float d = length((texcoord - (flare.xy + toward * g.x)) * aspect) / g.y;
        float disc = (1.0 - smoothstep(0.75, 1.0, d)) * (0.35 + 0.65 * d * d);
        sum += (0.5 + 0.5 * cos(6.2832 * (g.z + vec3(0.0, 0.33, 0.67)))) * disc * g.w;
    }
    // a thin ring round the middle, opposite the sun
    float ring = length((texcoord - (flare.xy + toward * 2.0)) * aspect);
    sum += vec3(0.9, 0.5, 0.3) * (1.0 - smoothstep(0.0, 0.03, abs(ring - 0.42))) * 0.035;
    float edge = 1.0 - smoothstep(0.25, 0.60, length(toward));
    return sum * lc * flare.z * edge * 0.55 * LENS_FLARE_STRENGTH;
}
#endif

void main() {
    vec3 c = texture(colortex0, texcoord).rgb;
    vec2 px = 1.0 / vec2(viewWidth, viewHeight);
#ifdef TAA
    if (SHARPENING > 0.0) {
        // sharper where the picture has little contrast of its own (after AMD's CAS)
        vec3 a = textureLod(colortex0, texcoord + vec2(px.x, 0.0), 0.0).rgb;
        vec3 b = textureLod(colortex0, texcoord - vec2(px.x, 0.0), 0.0).rgb;
        vec3 d = textureLod(colortex0, texcoord + vec2(0.0, px.y), 0.0).rgb;
        vec3 e = textureLod(colortex0, texcoord - vec2(0.0, px.y), 0.0).rgb;
        float lo = luma(min(c, min(min(a, b), min(d, e))));
        float hi = luma(max(c, max(max(a, b), max(d, e))));
        float w = sqrt(clamp(lo / max(hi, 1.0e-4), 0.0, 1.0)) * 0.20 * SHARPENING;
        c = max((c - (a + b + d + e) * w) / (1.0 - 4.0 * w), 0.0);
    }
#endif
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        // 1.64.0: under the water the colours part a little toward the edges (red outward, blue inward)
        vec2 off = (texcoord - 0.5) * 0.006;
        c = vec3(texture(colortex0, texcoord + off).r, c.g, texture(colortex0, texcoord - off).b);
#ifdef UNDERWATER_BLUR
        // and what is far off is blurred
        float depth = texture(depthtex0, texcoord).r;
        float dist = depth >= 1.0 ? 64.0 : length(screenToView(texcoord, depth));
        float soft = smoothstep(8.0, 40.0, dist) * 0.6;
        c = mix(c, blurred(texcoord, 1.0) * 0.45 + blurred(texcoord, 2.0) * 0.35 + blurred(texcoord, 3.0) * 0.2, soft);
#endif
    }
#endif
#ifdef BLOOM
    vec3 glow = blurred(texcoord, 2.0) * 0.28 + blurred(texcoord, 3.0) * 0.24 + blurred(texcoord, 4.0) * 0.20 + blurred(texcoord, 5.0) * 0.16 + blurred(texcoord, 6.0) * 0.12;
    // a little of all light spreads in the lens; what burns brighter than sunlit ground (the sun, its glint, fire, the mod's
    // glowing things) much more, in the rain more still
    c = mix(c, glow, clamp(0.035 * BLOOM_STRENGTH * (1.0 + rainStrength), 0.0, 0.3));
    c += max(glow - 1.3, 0.0) * 0.22 * BLOOM_STRENGTH;
#endif
#ifdef LENS_FLARE
    c += lensFlare();
#endif
    c *= EXPOSURE;
#ifdef AUTO_EXPOSURE
    c *= clamp(abs(texelFetch(colortex1, ivec2(1, 1), 0).a), 0.4, 2.5);
#endif
#if TONEMAP == 1
    c = filmCurve(c * 0.72);
#elif TONEMAP == 2
    c = aces(c * 0.72);
#else
    c = gentle(c * 1.25);
#endif
    c = clamp(c, 0.0, 1.0);
    float l = luma(c);
    c = max(mix(vec3(l), c, SATURATION * 0.97), 0.0);
    // warm lights, cool shadows (gently)
    c *= mix(vec3(0.97, 0.99, 1.04), vec3(1.02, 1.0, 0.98), smoothstep(0.1, 0.7, l));
    // colour temperature: warmer (above 0) or cooler (below)
    c *= vec3(1.0 + COLOR_TEMPERATURE * 0.06, 1.0 + COLOR_TEMPERATURE * 0.01, 1.0 - COLOR_TEMPERATURE * 0.07);
    c = pow(max(c, 0.0), vec3(1.0 / 2.2));
    // contrast round the middle grey
    c = clamp((c - 0.5) * CONTRAST + 0.5, 0.0, 1.0);
#ifdef VIGNETTE
    vec2 v = texcoord - 0.5;
    c *= 1.0 - dot(v, v) * 0.35 * VIGNETTE_STRENGTH;
#endif
    // film grain (a new pattern each frame), then a little dither against banding
    c += (fract(sin(dot(gl_FragCoord.xy + fract(frameTimeCounter) * 61.7, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.04 * FILM_GRAIN;
    c += (ign(gl_FragCoord.xy) - 0.5) / 255.0;
    outColor = vec4(c, 1.0);
}
