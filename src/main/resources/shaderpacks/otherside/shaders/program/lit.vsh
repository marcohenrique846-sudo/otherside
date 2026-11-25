// Lit geometry (terrain, block entities, entities, the hand, particles): defines TERRAIN / BLOCK / ENTITY / HAND / PARTICLE.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

in vec4 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_tangent;

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 viewPos;
out vec3 playerPos;
out vec3 viewNormal;
out vec3 worldNormal;
out vec3 viewTangent;
out vec3 viewBitangent;
out vec4 tileBounds;
flat out int blockId;

/** One sway at time {@code t} (seconds). */
vec2 swayAt(float t, vec3 world) {
    return vec2(sin(t * 1.7 + world.x * 0.6 + world.z * 0.3) + sin(t * 2.9 + world.z * 0.9) * 0.4,
                cos(t * 1.3 + world.z * 0.7 + world.x * 0.2) * 0.7);
}

/**
 * The sway of a plant at a place in the world (blocks), harder and quicker in the rain. The rain blends a faster sway in
 * rather than speeding the clock up: a phase of time x (a rate that follows the rain) races while the rain comes and goes,
 * as its change is multiplied by the whole time since the game started.
 */
vec2 sway(vec3 world) {
    float t = frameTimeCounter;
    vec2 calm = swayAt(t, world);
    vec2 storm = swayAt(t * 1.8 + 11.0, world);
    float gust = (1.0 + rainStrength * 1.6) * PLANT_SWAY;
    return mix(calm, storm, rainStrength) * gust;
}

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    blockId = int(mc_Entity.x + 0.5);
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    playerPos = (gbufferModelViewInverse * vp).xyz;
#ifdef TERRAIN
#ifdef WAVING_PLANTS
    bool top = gl_MultiTexCoord0.t < mc_midTexCoord.t;
    float amount = 0.0;
    if (blockId == 10001 && top) {
        amount = 0.07; // grass and flowers: the tops
    } else if (blockId == 10004) {
        amount = top ? 0.14 : 0.07; // the upper half of tall plants
    } else if (blockId == 10002) {
        amount = 0.03; // leaves
    }
    if (amount > 0.0) {
        vec2 s = sway(playerPos + cameraPosition) * amount;
        playerPos.xz += s;
        vp = gbufferModelView * vec4(playerPos, 1.0);
    }
#endif
#endif
    viewPos = vp.xyz;
    gl_Position = gl_ProjectionMatrix * vp;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    worldNormal = mat3(gbufferModelViewInverse) * viewNormal;
    viewTangent = normalize(gl_NormalMatrix * at_tangent.xyz);
    viewBitangent = normalize(cross(viewTangent, viewNormal) * (at_tangent.w < 0.0 ? -1.0 : 1.0));
    vec2 halfSize = abs(texcoord - mc_midTexCoord);
    tileBounds = vec4(mc_midTexCoord - halfSize, halfSize * 2.0);
}
