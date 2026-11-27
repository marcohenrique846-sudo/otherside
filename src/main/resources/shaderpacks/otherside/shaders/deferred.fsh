#version 330 compatibility
// Between the solid world and the translucent one: the sky's clouds (lib/clouds.glsl; 1.64.0: two layers) over what lies behind them, then a copy
// of the picture so far (the sky, the clouds, the terrain, the creatures), which the water reads to show what lies under it
// and to mirror the world.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/clouds.glsl"

in vec2 texcoord;

/* RENDERTARGETS: 0,4 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outScene;

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;
#if CLOUD_STYLE != 0
    // not in the Void Castle (its own clouds wheel round it), nor where there is no sky (the Nether, the End)
    if (skyHasClouds()) {
        float depth = texture(depthtex0, texcoord).r;
        vec3 view = screenToView(texcoord, depth);
        vec3 dir = normalize(mat3(gbufferModelViewInverse) * view);
        float maxDist = depth < 1.0 ? length(view) : 1.0e6;
        // 1.64.0: the high layer first, behind the others
        vec4 high = highClouds(dir, maxDist);
        color = mix(color, high.rgb, high.a);
        vec4 clouds = skyClouds(dir, maxDist);
        color = mix(color, clouds.rgb, clouds.a);
    }
#endif
    outColor = vec4(color, 1.0);
    outScene = vec4(color, 1.0);
}
