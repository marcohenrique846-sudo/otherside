#version 330 compatibility
// The picture: the glow round bright lights (bloom), then the film look: exposure, tone mapping, saturation, a soft vignette.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const bool colortex0MipmapEnabled = true;
*/

in vec2 texcoord;

layout(location = 0) out vec4 outColor;

/** A blurred look at a mip level of the picture (four taps round the point). */
vec3 blurred(float lod) {
    vec2 px = exp2(lod) / vec2(viewWidth, viewHeight);
    return (textureLod(colortex0, texcoord + px * vec2(0.5, 0.5), lod).rgb
          + textureLod(colortex0, texcoord + px * vec2(-0.5, 0.5), lod).rgb
          + textureLod(colortex0, texcoord + px * vec2(0.5, -0.5), lod).rgb
          + textureLod(colortex0, texcoord + px * vec2(-0.5, -0.5), lod).rgb) * 0.25;
}

/** Filmic tone mapping (ACES, fitted). */
vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 c = texture(colortex0, texcoord).rgb;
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
        c = mix(c, blurred(1.0) * 0.45 + blurred(2.0) * 0.35 + blurred(3.0) * 0.2, soft);
#endif
    }
#endif
#ifdef BLOOM
    vec3 glow = blurred(2.0) * 0.30 + blurred(3.0) * 0.26 + blurred(4.0) * 0.20 + blurred(5.0) * 0.14 + blurred(6.0) * 0.10;
    // only what shines brighter than sunlit ground glows (the sun, its glint, fire, glowing things)
    c += max(glow - 2.2, 0.0) * 0.35 * BLOOM_STRENGTH + glow * 0.012 * BLOOM_STRENGTH;
#endif
    c = aces(c * EXPOSURE);
    float l = luma(c);
    c = max(mix(vec3(l), c, SATURATION), 0.0);
    // warm lights, cool shadows (gently)
    c *= mix(vec3(0.97, 0.99, 1.04), vec3(1.03, 1.0, 0.96), smoothstep(0.2, 0.8, l));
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
    c += (fract(sin(dot(gl_FragCoord.xy + frameTimeCounter * 61.7, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.04 * FILM_GRAIN;
    c += (ign(gl_FragCoord.xy) - 0.5) / 255.0;
    outColor = vec4(c, 1.0);
}
