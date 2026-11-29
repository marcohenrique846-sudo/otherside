// Unlit geometry: defines BASIC / SKY / SKY_TEXTURED / CLOUDS / WEATHER / EMISSIVE / GLINT.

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

void main() {
#if defined SKY
    if (renderStage == MC_RENDER_STAGE_STARS) {
        outColor = vec4(toLinear(glcolor.rgb) * 2.0, glcolor.a);
        return;
    }
    vec3 dir = normalize(screenToView(gl_FragCoord.xy / vec2(viewWidth, viewHeight), 1.0));
    outColor = vec4(skyAt(dir), 1.0);
#elif defined SKY_TEXTURED
    vec4 c = texture(gtexture, texcoord) * glcolor;
    float boost = renderStage == MC_RENDER_STAGE_SUN ? 4.0 : renderStage == MC_RENDER_STAGE_MOON ? 1.6 : 1.0;
    outColor = vec4(toLinear(c.rgb) * boost, c.a);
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
    outColor = model ? vec4(toLinear(c.rgb / glcolor.a) * 1.2, 1.0) : vec4(toLinear(c.rgb) * 2.4, c.a);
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
