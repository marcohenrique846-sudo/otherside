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
out float waterFill;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    blockId = int(mc_Entity.x + 0.5);
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    playerPos = (gbufferModelViewInverse * vp).xyz;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    worldNormal = mat3(gbufferModelViewInverse) * viewNormal;
    // 1.67.0: how full the water's block is at this corner of its surface (0.89 for still water, less where it flows thin)
    float worldY = playerPos.y + cameraPosition.y;
    waterFill = worldY - floor(worldY - 0.001);
#ifdef WATER_MOVING_SURFACE
    if (blockId == 10008 && worldNormal.y > 0.5 && waterFill > WATER_FILM_FILL) {
        // 1.65.0: the surface itself rolls with the swell (long waves, sharp crests, wide troughs), calmer far off.
        // 1.67.0: never below its own block (a thin layer sank into the ice under it, its sides showing as black lines);
        // thin flowing water does not roll at all
        float dist = length(playerPos);
        vec2 at = (playerPos + cameraPosition).xz;
        float lower = swellOffset(at, dist) + (waveHeight(at) - 0.5) * 0.03 * min(WATER_WAVES, 1.5) / (1.0 + dist * 0.02) - 0.02;
        playerPos.y += max(lower, 0.04 - waterFill);
        vp = gbufferModelView * vec4(playerPos, 1.0);
    }
#endif
    viewPos = vp.xyz;
    gl_Position = gl_ProjectionMatrix * vp;
    gl_Position.xy += frameJitter() * gl_Position.w;
}
