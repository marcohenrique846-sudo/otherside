#version 330 compatibility

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"

in vec2 texcoord;
in vec4 glcolor;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec4 c = texture(gtexture, texcoord) * glcolor;
    if (c.a < 0.1) {
        discard;
    }
    outColor = c;
}
