// Other Side Shaders: the options (Iris shows them under "Shader Pack Settings"; the profiles in shaders.properties).

// --- light and shadows
#define SHADOWS // Shadows of the sun and the moon.
const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096]
const float shadowDistance = 120.0; // [64.0 96.0 120.0 160.0 200.0 256.0]
const float shadowDistanceRenderMul = 1.0;
const float sunPathRotation = -25.0; // [-40.0 -30.0 -25.0 -15.0 0.0 15.0 25.0 30.0 40.0]
#define SHADOW_SOFTNESS 1.0 // [0.5 1.0 1.5 2.0 3.0]
#define SHADOW_SAMPLES 12 // [4 8 12 16 24 32]
#define SUN_BRIGHTNESS 1.0 // [0.6 0.8 1.0 1.2 1.4 1.7 2.0]
#define AMBIENT_LIGHT 1.0 // [0.5 0.7 0.85 1.0 1.2 1.4 1.7]
#define BLOCK_LIGHT 1.0 // [0.6 0.8 1.0 1.2 1.4 1.7]
#define BLOCK_LIGHT_WARMTH 1.0 // [0.0 0.5 1.0 1.5 2.0]
#define SOFT_SHADOWS // A shadow is sharp where it meets what casts it and softer the farther it falls.
#define COLORED_SHADOWS // The sun through stained glass throws its colour on the ground.
#define SUBSURFACE_LIGHT // The sun shines through leaves, grass and snow.
#define AMBIENT_OCCLUSION // Corners and creases are darker (screen space, over the game's own).
#define AO_STRENGTH 1.0 // [0.5 0.75 1.0 1.25 1.5 2.0]
#define BOUNCE_LIGHT // Lit things throw a little of their colour on what is beside them.
#define BOUNCE_LIGHT_STRENGTH 1.0 // [0.5 0.75 1.0 1.5 2.0]
#define EFFECT_GLOW 1.0 // [0.5 0.75 1.0 1.25 1.5 2.0]
#define COLORED_LIGHTS // Coloured light: soul fire blue, redstone red, amethyst purple... (needs shadows on).
#define COLORED_LIGHT_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.25 1.5 2.0]
#define PARTICLE_SHADOWS // Particles (the mod's too) are darker in the shade.
#define HANDHELD_LIGHT // A torch, a lantern or any light held in a hand lights up round the player.
#define VOLUMETRIC_LIGHT // Volumetric light: beams of the sun (and the moon) in the air, cut by what stands in their way (needs shadows on).
#define VOLUMETRIC_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define VOLUMETRIC_SAMPLES 12 // [6 8 12 16 24 32]

// --- water
#define WATER_REFLECTIONS // The water mirrors the world round it.
#define WATER_REFLECTION_STRENGTH 1.0 // [0.4 0.6 0.8 1.0]
#define WATER_REFLECTION_QUALITY 40 // [20 30 40 64 96]
#define WATER_SKY_REFLECTION // Where the reflection meets nothing, the real sky (its clouds, the sun) is mirrored.
#define WATER_REFRACTION // What lies under the water bends with the waves.
#define WATER_REFRACTION_STRENGTH 1.0 // [0.5 1.0 1.5 2.0 3.0]
#define WATER_CAUSTICS // Ripples of light on the bottom.
#define WATER_CAUSTICS_STRENGTH 1.0 // [0.5 1.0 1.5 2.0 3.0]
#define WATER_CLARITY 1.0 // [0.3 0.5 0.75 1.0 1.5 2.0 3.0 5.0]
#define WATER_WAVES 1.0 // [0.0 0.25 0.5 0.75 1.0 1.25 1.5 2.0 3.0]
#define WATER_WAVE_SPEED 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define WATER_WAVE_SIZE 1.0 // [0.5 0.75 1.0 1.5 2.0 3.0]
#define WATER_SUN_GLINT 1.0 // [0.0 0.5 1.0 1.5 2.0]
#define WATER_MOVING_SURFACE // The surface itself rolls with the swell, as real water does.
#define WATER_WAVE_HEIGHT 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define WATER_FOAM // White foam on the crests and along the shore.
// 1.67.0: below this fill of its block the water's surface is thin flowing water, drawn as a see-through film (not an option)
#define WATER_FILM_FILL 0.8
#define UNDERWATER_EFFECTS // Under the water: the picture wavers, beams of light come down, the far off fades to blue.
#define UNDERWATER_FOG 1.0 // [0.5 0.75 1.0 1.5 2.0]
#define UNDERWATER_BLUR // Under the water what is far off is blurred.
#define RAIN_PUDDLES // In the rain, puddles gather on the ground and mirror the world (and the ground darkens, wet).
#define PUDDLE_AMOUNT 1.0 // [0.5 0.75 1.0 1.5 2.0]
#define PUDDLE_OPACITY 1.0 // [0.0 0.25 0.5 0.75 1.0 1.25 1.5 1.75 2.0]

// --- the Spirit Dimension (other_side)
#define SPIRIT_GHOSTS // A ghostly mist and souls drift over the ground of the Spirit Dimension.
#define SPIRIT_GHOST_STRENGTH 1.0 // [0.5 0.75 1.0 1.5 2.0 3.0]

// --- sky
#define CLOUD_STYLE 1 // [0 1 2]
#define CLOUD_AMOUNT 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define CLOUD_HEIGHT 192.0 // [128.0 160.0 192.0 224.0 256.0 320.0]
#define CLOUD_QUALITY 24 // [12 16 24 32 48]
#define CLOUD_SPEED 1.0 // [0.0 0.5 1.0 2.0 4.0]
#define CLOUD_HIGH_LAYER // A second layer of thin, high clouds above the others.
#define CLOUD_SHADOWS // The clouds cast their shadows on the ground.
#define CLOUD_SHADOW_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.25 1.5]

#define NIGHT_SKY // The milky way and more stars over a clear night.
#define ROUND_SUN // A round sun (the game's is a square).
#define MORNING_MIST // Mist lies low over the land in the early morning.

// --- detail
#define PBR // Every block of its own stuff: polished stone, metal and gems shine, wood and earth do not (a LabPBR texture pack's own maps are used where it has them).
#define PBR_REFLECTIONS // Smooth blocks (and wet ones) mirror the world.
#define NORMAL_STRENGTH 1.0 // [0.0 0.25 0.5 0.75 1.0 1.25 1.5 2.0]
#define EMISSIVE_ORES // The gems and metals in the ores glow faintly.
#define EMISSIVE_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define PARALLAX // Relief on the blocks, texel by texel (made from their own textures, or from a texture pack's height maps).
#define PARALLAX_RELIEF 0.25 // [0.05 0.10 0.15 0.20 0.25 0.30 0.40 0.50]
#define PARALLAX_SHADOWS // The relief casts its own small shadows.
#define PARALLAX_DISTANCE 18.0 // [8.0 12.0 18.0 24.0 32.0 48.0]
#define PARALLAX_SAMPLES 24 // [8 12 16 24 32 48]
#define WAVING_PLANTS // Grass, flowers and leaves sway (harder in the rain).
#define PLANT_SWAY 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]

// --- camera
#define GODRAYS // Rays of the sun.
#define GODRAYS_STRENGTH 1.0 // [0.25 0.5 1.0 1.5 2.0 3.0]
#define BLOOM // The glow round bright lights.
#define BLOOM_STRENGTH 1.0 // [0.25 0.5 1.0 1.5 2.0 3.0]
#define TAA // Smooths the edges and the grain of the light over the last frames.
#define SHARPENING 0.5 // [0.0 0.25 0.5 0.75 1.0]
#define AUTO_EXPOSURE // The eye gets used to the dark and to the light.
#define TONEMAP 1 // [1 2 3]
#define LENS_FLARE // Soft ghosts of the sun across the lens.
#define LENS_FLARE_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]
//#define DEPTH_OF_FIELD // What is not looked at is out of focus.
#define DEPTH_OF_FIELD_STRENGTH 1.0 // [0.5 0.75 1.0 1.5 2.0 3.0]
//#define MOTION_BLUR // The picture smears as the camera turns.
#define MOTION_BLUR_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]
#define VIGNETTE // The corners of the picture a little darker.
#define VIGNETTE_STRENGTH 1.0 // [0.5 1.0 1.5 2.0 3.0]
#define FILM_GRAIN 0.0 // [0.0 0.5 1.0 2.0 3.0]
#define EXPOSURE 1.0 // [0.6 0.8 0.9 1.0 1.1 1.2 1.4]
#define CONTRAST 1.00 // [0.80 0.90 1.00 1.05 1.10 1.20]
#define SATURATION 1.00 // [0.80 0.90 1.00 1.05 1.10 1.20 1.30]
#define COLOR_TEMPERATURE 0.0 // [-2.0 -1.0 -0.5 0.0 0.5 1.0 2.0]
