// The world seen from the sun (or the moon): the shadow map. Plants sway here too, so their shadows sway with them; water
// casts none. Every block drawn here is also marked in the grid of coloured light (lib/voxel.glsl).

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/voxel.glsl"
#include "/lib/sway.glsl"

in vec4 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_midBlock;
#ifdef VOXEL_LIGHT
layout(r8ui) uniform writeonly uimage3D voxelImg;
#endif

out vec2 texcoord;
out vec4 glcolor;
out vec3 straight; // where it is before the map is squeezed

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
            } else if (id == 10003 || id == 10005 || id == 10036) {
                mark = 14u; // 1.90.0: the Violet Birch Forest's glowing things: purple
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
    float amount = swayAmount(id, gl_MultiTexCoord0.t < mc_midTexCoord.t);
    if (amount > 0.0) {
        vec3 pp = (shadowModelViewInverse * vp).xyz;
        pp.xz += sway(pp + cameraPosition) * amount;
        vp = shadowModelView * vec4(pp, 1.0);
    }
#endif
    vec4 clip = gl_ProjectionMatrix * vp;
    straight = clip.xyz;
    clip.xyz = distortShadow(clip.xyz);
    gl_Position = clip;
}
