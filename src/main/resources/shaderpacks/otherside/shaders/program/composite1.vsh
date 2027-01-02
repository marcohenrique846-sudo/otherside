// How bright the picture is, for the eye that gets used to it (worked out once for the whole picture, here).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

out vec2 texcoord;
flat out float exposure;

void main() {
    gl_Position = ftransform();
    texcoord = gl_MultiTexCoord0.xy;
    exposure = 1.0;
#ifdef AUTO_EXPOSURE
    float sum = 0.0;
    float all = 0.0;
    for (int x = 0; x < 6; x++) {
        for (int y = 0; y < 5; y++) {
            vec2 uv = (vec2(x, y) + 0.5) / vec2(6.0, 5.0);
            float w = 1.0 - length(uv - 0.5); // what is looked at counts more
            sum += log(clamp(luma(textureLod(colortex0, uv, 6.0).rgb), 0.0008, 12.0)) * w;
            all += w;
        }
    }
    // halfway to an even picture only: the night stays night
    float want = clamp(pow(0.42 / exp(sum / all), 0.34), 0.62, 2.1);
    float was = abs(texelFetch(colortex1, ivec2(1, 1), 0).a);
    if (!(was > 0.3 && was < 3.0)) {
        was = want;
    }
    // quicker to the light than to the dark
    float speed = want < was ? 2.2 : 0.9;
    exposure = mix(was, want, 1.0 - exp(-frameTime * speed));
#endif
}
