// Lit geometry (terrain, block entities, entities, the hand, particles): defines TERRAIN / BLOCK / ENTITY / HAND / PARTICLE.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/sway.glsl"

in vec4 mc_Entity;
in vec2 mc_midTexCoord;

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 viewPos;
out vec3 playerPos;
out vec3 viewNormal;
out vec3 worldNormal;
out vec4 tileBounds;
flat out int blockId;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    blockId = int(mc_Entity.x + 0.5);
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    playerPos = (gbufferModelViewInverse * vp).xyz;
#ifdef TERRAIN
#ifdef WAVING_PLANTS
    float amount = swayAmount(blockId, gl_MultiTexCoord0.t < mc_midTexCoord.t);
    if (amount > 0.0) {
        playerPos.xz += sway(playerPos + cameraPosition) * amount;
        vp = gbufferModelView * vec4(playerPos, 1.0);
    }
#endif
#endif
    viewPos = vp.xyz;
    gl_Position = gl_ProjectionMatrix * vp;
    gl_Position.xy += frameJitter() * gl_Position.w;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    worldNormal = mat3(gbufferModelViewInverse) * viewNormal;
    vec2 halfSize = abs(texcoord - mc_midTexCoord);
    tileBounds = vec4(mc_midTexCoord - halfSize, halfSize * 2.0);
}
