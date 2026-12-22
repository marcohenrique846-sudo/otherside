// 1.90.0: the lens (both off unless one likes them): what is not looked at out of focus (depth of field, discs of light), and
// the picture smeared as the camera turns (motion blur).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

#ifdef DEPTH_OF_FIELD
/** How far out of focus a depth is (part of the screen's height). */
float blurOf(float depth) {
    if (depth < 0.56) {
        return 0.0;
    }
    float focus = max(-viewZ(centerDepthSmooth), 1.0);
    float z = depth >= 1.0 ? 1000.0 : -viewZ(depth);
    return clamp(abs(z - focus) / z / (1.0 + focus * 0.12) * 0.022, 0.0, 0.014) * DEPTH_OF_FIELD_STRENGTH;
}
#endif

void main() {
    vec3 color = texture(colortex0, texcoord).rgb;
    float depth = texture(depthtex0, texcoord).r;
#ifdef DEPTH_OF_FIELD
    {
        float mine = blurOf(depth);
        vec3 sum = color;
        float all = 1.0;
        float turn = grain(gl_FragCoord.xy) * 2.0 * PI;
        float widest = 0.014 * DEPTH_OF_FIELD_STRENGTH;
        for (int i = 0; i < 40; i++) {
            float r = sqrt((float(i) + 0.5) / 40.0) * widest;
            float t = float(i) * 2.39996 + turn;
            vec2 uv = texcoord + vec2(cos(t) * viewHeight / viewWidth, sin(t)) * r;
            float d = textureLod(depthtex0, uv, 0.0).r;
            float theirs = blurOf(d);
            // what lies behind never spills over what is sharp before it
            float reach = d > depth ? min(theirs, mine) : theirs;
            float w = smoothstep(r - 0.0008, r + 0.0008, reach);
            sum += min(textureLod(colortex0, uv, 0.0).rgb, vec3(30.0)) * w;
            all += w;
        }
        color = sum / all;
    }
#endif
#ifdef MOTION_BLUR
    if (depth > 0.56) {
        vec3 player = (gbufferModelViewInverse * vec4(screenToView(texcoord, depth), 1.0)).xyz + (depth < 1.0 ? cameraPosition - previousCameraPosition : vec3(0.0));
        vec4 clip = gbufferPreviousProjection * (gbufferPreviousModelView * vec4(player, 1.0));
        vec2 way = clip.w > 0.0 ? texcoord - (clip.xy / clip.w * 0.5 + 0.5) : vec2(0.0);
        // the same smear whatever the frame rate
        way *= 0.5 * MOTION_BLUR_STRENGTH * clamp(0.0167 / max(frameTime, 0.001), 0.2, 4.0);
        way *= min(1.0, 0.05 / max(length(way), 1.0e-5));
        if (length(way * vec2(viewWidth, viewHeight)) > 0.5) {
            vec3 sum = color;
            float all = 1.0;
            for (int i = 0; i < 8; i++) {
                vec2 uv = texcoord + way * ((float(i) + grain(gl_FragCoord.xy)) / 8.0 - 0.5);
                if (onScreen(uv) && textureLod(depthtex0, uv, 0.0).r > 0.56) {
                    sum += textureLod(colortex0, uv, 0.0).rgb;
                    all += 1.0;
                }
            }
            color = sum / all;
        }
    }
#endif
    outColor = vec4(color, 1.0);
}
