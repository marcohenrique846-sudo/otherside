#version 430 compatibility
// The world seen from the sun (or the moon): the shadow map. Plants sway here too, so their shadows sway with them; water
// casts none. Every block drawn here is also marked in the grid of coloured light (lib/voxel.glsl).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/voxel.glsl"

in vec4 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_midBlock;
#ifdef VOXEL_LIGHT
layout(r8ui) uniform writeonly uimage3D voxelImg;
#endif

out vec2 texcoord;
out vec4 glcolor;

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
    glcolor = gl_Color;
    int id = int(mc_Entity.x + 0.5);
#ifdef VOXEL_LIGHT
    // a block (its corners know where its middle is): a light of a colour, a solid block, or nothing to mark
    if (dot(at_midBlock.xyz, at_midBlock.xyz) > 0.5) {
        vec3 middle = (shadowModelViewInverse * (gl_ModelViewMatrix * gl_Vertex)).xyz + at_midBlock.xyz / 64.0;
        ivec3 cell = ivec3(floor(middle + fract(cameraPosition))) + VOXEL_SIZE / 2;
        if (all(greaterThanEqual(cell, ivec3(0))) && all(lessThan(cell, VOXEL_SIZE))) {
            uint mark = 0u;
            if (id >= 10010 && id <= 10019) {
                mark = uint(id - 10000);
            } else if (at_midBlock.w > 0.5) {
                mark = 10u; // another light: warm
            } else if (renderStage == MC_RENDER_STAGE_TERRAIN_SOLID && id != 10008) {
                mark = 1u;
            }
            if (mark != 0u) {
                imageStore(voxelImg, cell, uvec4(mark));
            }
        }
    }
#endif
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
