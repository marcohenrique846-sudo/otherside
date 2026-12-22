#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

out vec2 texcoord;
flat out vec3 flare; // where the sun is in the picture (xy) and how much of it is seen (z)

void main() {
    gl_Position = ftransform();
    texcoord = gl_MultiTexCoord0.xy;
    flare = vec3(0.0);
#ifdef LENS_FLARE
    vec4 sc = gbufferProjection * vec4(sunPosition, 1.0);
    if (hasSkylight && sunElevation() > 0.0 && sc.w > 0.0 && isEyeInWater == 0) {
        vec2 sun = sc.xy / sc.w * 0.5 + 0.5;
        float seen = 0.0;
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                vec2 uv = sun + vec2(x, y) * 0.006;
                // not behind something, nor behind a cloud (the disc itself is bright)
                seen += onScreen(uv) && textureLod(depthtex0, uv, 0.0).r >= 1.0 && luma(textureLod(colortex0, uv, 0.0).rgb) > 1.6 ? 1.0 : 0.0;
            }
        }
        flare = vec3(sun, seen / 25.0 * (1.0 - rainStrength));
    }
#endif
}
