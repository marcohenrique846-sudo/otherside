#version 330 compatibility
// The world seen from the sun (or the moon): the shadow map. Plants sway here too, so their shadows sway with them; water
// casts none.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

in vec4 mc_Entity;
in vec2 mc_midTexCoord;

out vec2 texcoord;
out vec4 glcolor;

vec2 sway(vec3 world) {
    float t = frameTimeCounter * (1.0 + rainStrength * 0.8);
    float gust = (1.0 + rainStrength * 1.6) * PLANT_SWAY;
    return vec2(sin(t * 1.7 + world.x * 0.6 + world.z * 0.3) + sin(t * 2.9 + world.z * 0.9) * 0.4,
                cos(t * 1.3 + world.z * 0.7 + world.x * 0.2) * 0.7) * gust;
}

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    int id = int(mc_Entity.x + 0.5);
    if (id == 10008) {
        gl_Position = vec4(10.0, 10.0, 10.0, 1.0);
        return;
    }
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
#ifdef WAVING_PLANTS
    bool top = gl_MultiTexCoord0.t < mc_midTexCoord.t;
    float amount = id == 10001 && top ? 0.07 : id == 10004 ? (top ? 0.14 : 0.07) : id == 10002 ? 0.03 : 0.0;
    if (amount > 0.0) {
        vec3 pp = (shadowModelViewInverse * vp).xyz;
        pp.xz += sway(pp + cameraPosition) * amount;
        vp = shadowModelView * vec4(pp, 1.0);
    }
#endif
    vec4 clip = gl_ProjectionMatrix * vp;
    clip.xyz = distortShadow(clip.xyz);
    gl_Position = clip;
}
