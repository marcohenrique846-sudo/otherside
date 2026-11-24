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
    outColor = vec4(toLinear(c.rgb) * 2.4, c.a);
#elif defined GLINT
    vec4 c = texture(gtexture, texcoord) * glcolor;
    outColor = vec4(toLinear(c.rgb), c.a);
#else
    vec4 c = glcolor;
#ifdef TEXTURED
    c *= texture(gtexture, texcoord);
#endif
    if (c.a < 0.01) {
        discard;
    }
    outColor = vec4(toLinear(c.rgb), c.a);
#endif
}
