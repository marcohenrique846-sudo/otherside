#version 330 compatibility
// Between the solid world and the translucent one: a copy of the picture so far (the sky, the terrain, the creatures), which
// the water reads to show what lies under it and to mirror the world.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"

in vec2 texcoord;

/* RENDERTARGETS: 4 */
layout(location = 0) out vec4 outScene;

void main() {
    outScene = vec4(texture(colortex0, texcoord).rgb, 1.0);
}
