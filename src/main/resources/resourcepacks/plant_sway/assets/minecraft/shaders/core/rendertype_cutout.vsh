#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

// Other Side: the vanilla cutout terrain shader, plus the wind. The tops of plants (cross-shaped models: grass,
// flowers, saplings...) bend along the wind while it blows. A plant's top corner: the first or last corner of a
// side face, at a whole block height, off the block's edges in both x and z (so cubes, doors, panes, crops and
// torches stay put).

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;
// x: strength (0..1), yz: the way it blows, w: time (seconds)
uniform vec4 OthersideWind;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

void main() {
    vec3 pos = Position + ChunkOffset;
    if (OthersideWind.x > 0.0) {
        int corner = gl_VertexID % 4;
        vec3 f = fract(Position);
        bool top = (corner == 0 || corner == 3) && (f.y < 0.02 || f.y > 0.98);
        bool inside = f.x > 0.02 && f.x < 0.98 && f.z > 0.02 && f.z < 0.98;
        if (top && inside) {
            float t = OthersideWind.w;
            float wave = 0.5 + 0.5 * sin(t * 2.3 + Position.x * 0.55 + Position.z * 0.4);
            float gust = 0.6 + 0.4 * sin(t * 0.8 + Position.x * 0.13 - Position.z * 0.09);
            float bend = OthersideWind.x * (0.04 + 0.11 * wave * gust);
            pos.xz += OthersideWind.yz * bend;
            pos.y -= bend * 0.25;
        }
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
}
