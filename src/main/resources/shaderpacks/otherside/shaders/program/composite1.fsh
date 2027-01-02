// 1.90.0: the frames blended together (TAA): each pixel is looked for where it was a frame ago, kept only as far as it still
// fits what is round it now (so nothing that moves leaves a trail), and mixed with this frame, whose picture is shifted under a
// pixel each time: smooth edges, and the grain of the shadows, the mirrors and the light in the air melts away. The picture's
// exposure rides along in the history's alpha (1.106.0: below zero where the hand was, so that it leaves no ghost of itself).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

/*
const bool colortex0MipmapEnabled = true;
*/

in vec2 texcoord;
flat in float exposure;

/* RENDERTARGETS: 0,1 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outHistory;

// very bright specks weigh less, or they would flicker
vec3 squash(vec3 c) {
    return c / (1.0 + luma(c));
}

vec3 unsquash(vec3 c) {
    return c / max(1.0 - luma(c), 1.0e-3);
}

vec3 toYcocg(vec3 c) {
    return vec3(dot(c, vec3(0.25, 0.5, 0.25)), dot(c, vec3(0.5, 0.0, -0.5)), dot(c, vec3(-0.25, 0.5, -0.25)));
}

vec3 fromYcocg(vec3 c) {
    return vec3(c.x + c.y - c.z, c.x + c.z, c.x - c.y - c.z);
}

/** The history at a point, sharp (Catmull-Rom, five looks). */
vec3 history(vec2 uv) {
    vec2 size = vec2(viewWidth, viewHeight);
    vec2 at = uv * size;
    vec2 mid = floor(at - 0.5) + 0.5;
    vec2 f = at - mid;
    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
    vec2 w3 = f * f * (-0.5 + 0.5 * f);
    vec2 w12 = w1 + w2;
    vec2 t0 = (mid - 1.0) / size;
    vec2 t3 = (mid + 2.0) / size;
    vec2 t12 = (mid + w2 / w12) / size;
    vec4 c = vec4(textureLod(colortex1, vec2(t12.x, t0.y), 0.0).rgb, 1.0) * (w12.x * w0.y)
            + vec4(textureLod(colortex1, vec2(t0.x, t12.y), 0.0).rgb, 1.0) * (w0.x * w12.y)
            + vec4(textureLod(colortex1, t12, 0.0).rgb, 1.0) * (w12.x * w12.y)
            + vec4(textureLod(colortex1, vec2(t3.x, t12.y), 0.0).rgb, 1.0) * (w3.x * w12.y)
            + vec4(textureLod(colortex1, vec2(t12.x, t3.y), 0.0).rgb, 1.0) * (w12.x * w3.y);
    return max(c.rgb / c.a, 0.0);
}

void main() {
    vec3 now = min(max(texture(colortex0, texcoord).rgb, 0.0), vec3(200.0));
#ifdef TAA
    ivec2 at = ivec2(gl_FragCoord.xy);
    ivec2 last = ivec2(viewWidth, viewHeight) - 1;
    // the nearest thing round the pixel says how it moved (so an edge moves with what is before it)
    float depth = 1.0;
    vec3 mean = vec3(0.0);
    vec3 square = vec3(0.0);
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            ivec2 q = clamp(at + ivec2(x, y), ivec2(0), last);
            depth = min(depth, texelFetch(depthtex0, q, 0).r);
            vec3 c = toYcocg(squash(min(max(texelFetch(colortex0, q, 0).rgb, 0.0), vec3(200.0))));
            mean += c;
            square += c * c;
        }
    }
    mean /= 9.0;
    vec3 spread = sqrt(max(square / 9.0 - mean * mean, 0.0));
    vec2 before = texcoord;
    bool hand = depth <= 0.56;
    if (!hand) { // (the hand moves with the eye)
        vec3 player = (gbufferModelViewInverse * vec4(screenToView(texcoord, depth), 1.0)).xyz;
        if (depth < 1.0) {
            player += cameraPosition - previousCameraPosition;
        }
        vec4 clip = gbufferPreviousProjection * (gbufferPreviousModelView * vec4(player, 1.0));
        before = clip.w > 0.0 ? clip.xy / clip.w * 0.5 + 0.5 : vec2(-1.0);
    }
    if (onScreen(before)) {
        vec3 old = toYcocg(squash(history(before)));
        // drawn in to the box of the colours round the pixel
        vec3 room = spread * 1.25 + min(0.0015, mean.x * 0.06 + 1.0e-5); // (in the dark too a narrow one)
        vec3 off = old - mean;
        vec3 over = abs(off / room);
        float most = max(over.x, max(over.y, over.z));
        if (most > 1.0) {
            old = mean + off / most;
        }
        float moved = length((before - texcoord) * vec2(viewWidth, viewHeight));
        float keep = mix(0.93, 0.82, clamp(moved * 0.06, 0.0, 1.0));
        bool wasHand = textureLod(colortex1, before, 0.0).a < 0.0;
        if (wasHand != hand) {
            keep = 0.0; // the hand has just come over it, or has left it
        } else if (hand) {
            keep = 0.6;
        }
        now = max(unsquash(fromYcocg(mix(toYcocg(squash(now)), old, keep))), 0.0);
    }
#endif
    outColor = vec4(now, 1.0);
#ifdef TAA
    outHistory = vec4(now, hand ? -exposure : exposure);
#else
    outHistory = vec4(now, exposure);
#endif
}
