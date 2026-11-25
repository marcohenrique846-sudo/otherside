#version 430 compatibility
// Coloured light: spreads the lights' colours through the grid of blocks round the player (see lib/voxel.glsl). Two passes
// each frame, two steps: shadowcomp from A into B (moved along with the player), shadowcomp1 from B back into A, which the
// lit programs read. Each air block takes the mean of its six neighbours; solid blocks stop it; lights are their own colour.

#include "/lib/settings.glsl"

layout(local_size_x = 8, local_size_y = 8, local_size_z = 8) in;
const ivec3 workGroups = ivec3(16, 8, 16);

uniform vec3 cameraPosition;
uniform vec3 previousCameraPosition;

#define VOXEL_COMPUTE
#include "/lib/voxel.glsl"

#ifdef VOXEL_LIGHT
layout(r8ui) uniform readonly uimage3D voxelImg;
layout(rgba16f) uniform image3D lightImgA;
layout(rgba16f) uniform image3D lightImgB;

vec3 before(ivec3 p) {
    if (any(lessThan(p, ivec3(0))) || any(greaterThanEqual(p, VOXEL_SIZE))) {
        return vec3(0.0);
    }
    return imageLoad(lightImgA, p).rgb;
}
#endif

void main() {
#ifdef VOXEL_LIGHT
    ivec3 p = ivec3(gl_GlobalInvocationID);
    // where this block was in the grid a frame ago (the grid follows the player)
    ivec3 q = p + ivec3(floor(cameraPosition)) - ivec3(floor(previousCameraPosition));
    uint v = imageLoad(voxelImg, p).r;
    vec3 light;
    if (v >= 10u) {
        light = emitterColor(int(v) + 10000);
    } else if (v == 1u) {
        light = vec3(0.0);
    } else {
        light = (before(q + ivec3(1, 0, 0)) + before(q - ivec3(1, 0, 0)) + before(q + ivec3(0, 1, 0))
                + before(q - ivec3(0, 1, 0)) + before(q + ivec3(0, 0, 1)) + before(q - ivec3(0, 0, 1))) * (0.995 / 6.0);
    }
    imageStore(lightImgB, p, vec4(light, 1.0));
#endif
}
