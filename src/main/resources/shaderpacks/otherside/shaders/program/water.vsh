// Translucent terrain: water (id 10008) and the rest (stained glass, ice, slime...).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/water.glsl"

in vec4 mc_Entity;

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 viewPos;
out vec3 playerPos;
out vec3 viewNormal;
out vec3 worldNormal;
flat out int blockId;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    blockId = int(mc_Entity.x + 0.5);
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    playerPos = (gbufferModelViewInverse * vp).xyz;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    worldNormal = mat3(gbufferModelViewInverse) * viewNormal;
#ifdef WATER_MOVING_SURFACE
    if (blockId == 10008 && worldNormal.y > 0.5) {
        // 1.65.0: the surface itself rolls with the swell (long waves, sharp crests, wide troughs), calmer far off
        float dist = length(playerPos);
        vec2 at = (playerPos + cameraPosition).xz;
        playerPos.y += swellOffset(at, dist) + waveHeight(at) * 0.02 * min(WATER_WAVES, 1.5) / (1.0 + dist * 0.02) - 0.02;
        vp = gbufferModelView * vec4(playerPos, 1.0);
    }
#endif
    viewPos = vp.xyz;
    gl_Position = gl_ProjectionMatrix * vp;
}
