// Other Side Shaders: the options (Iris shows them under "Shader Pack Settings"; the profiles in shaders.properties).

#define SHADOWS // Shadows of the sun and the moon.
const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096]
const float shadowDistance = 120.0; // [64.0 96.0 120.0 160.0 200.0]
const float shadowDistanceRenderMul = 1.0;
const float sunPathRotation = -25.0; // [-40.0 -30.0 -25.0 -15.0 0.0 15.0 25.0 30.0 40.0]
#define SHADOW_SOFTNESS 1.0 // [0.5 1.0 1.5 2.0 3.0]

#define WATER_REFLECTIONS // The water mirrors the world round it.
#define WATER_WAVES 1.0 // [0.0 0.5 1.0 1.5 2.0]

#define PARALLAX // Relief on the blocks (made from their own textures).
#define PARALLAX_DEPTH 0.25 // [0.10 0.15 0.20 0.25 0.30 0.40]

#define GODRAYS // Rays of the sun.
#define GODRAYS_STRENGTH 1.0 // [0.5 1.0 1.5 2.0]
#define BLOOM // The glow round bright lights.
#define BLOOM_STRENGTH 1.0 // [0.5 1.0 1.5 2.0]
#define WAVING_PLANTS // Grass, flowers and leaves sway (harder in the rain).

#define EXPOSURE 1.0 // [0.6 0.8 0.9 1.0 1.1 1.2 1.4]
#define SATURATION 1.00 // [0.80 0.90 1.00 1.05 1.10 1.20 1.30]
