// Unlit geometry: plain colour (basic), the sky, the sun and moon, clouds, rain and snow, glowing things.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 playerPos;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    playerPos = (gbufferModelViewInverse * vp).xyz;
    gl_Position = gl_ProjectionMatrix * vp;
    gl_Position.xy += frameJitter() * gl_Position.w;
}
