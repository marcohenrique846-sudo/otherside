// 1.90.0: the shade of the corners smoothed and laid on the light that comes from all round (never on the sun's), the light
// thrown from beside added; then the sky's clouds (lib/clouds.glsl; 1.64.0: two layers) over what lies behind them.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/clouds.glsl"

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;
    float depth = texture(depthtex0, texcoord).r;
#ifdef AMBIENT_OCCLUSION
    vec4 surface = texture(colortex5, texcoord);
    if (depth < 1.0 && depth > 0.56) {
        float dist = -viewZ(depth);
        if (abs(dist - surface.g) < 0.06 + surface.g * 0.02) {
            vec4 material = texture(colortex6, texcoord);
            vec3 n = unpackNormal(material.xy);
            vec4 sum = vec4(0.0);
            float all = 0.0;
            vec2 px = 1.0 / vec2(viewWidth, viewHeight);
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    vec2 uv = texcoord + vec2(x, y) * px * 1.5;
                    float dd = abs(textureLod(colortex5, uv, 0.0).g - surface.g);
                    float w = exp(-dd * 6.0 / (1.0 + dist * 0.15)) * max(dot(n, unpackNormal(textureLod(colortex6, uv, 0.0).xy)), 0.02);
                    sum += textureLod(colortex2, uv, 0.0) * w;
                    all += w;
                }
            }
            sum /= max(all, 1.0e-3);
            color *= mix(1.0, sum.a, clamp(surface.r, 0.0, 1.0));
            color += sum.rgb * unpackColor(material.z) * (1.0 - smoothstep(60.0, 130.0, dist));
        }
    }
#endif
#if CLOUD_STYLE != 0
    // not in the Void Castle (its own clouds wheel round it), nor where there is no sky (the Nether, the End)
    if (skyHasClouds()) {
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
}
