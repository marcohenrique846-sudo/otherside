// Every uniform the pack uses, declared once (included by every program; the unused ones cost nothing).

uniform sampler2D gtexture;
uniform sampler2D lightmap;
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex4;
uniform sampler2D colortex5;
uniform sampler2D colortex6;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
#ifdef SHADOWS
uniform sampler2D shadowtex0;
uniform sampler2D shadowtex1;
uniform sampler2D shadowcolor0;
#endif

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferPreviousModelView;
uniform mat4 gbufferPreviousProjection;
uniform mat4 shadowModelView;
uniform mat4 shadowModelViewInverse;
uniform mat4 shadowProjection;

uniform vec3 cameraPosition;
uniform vec3 previousCameraPosition;
uniform vec3 shadowLightPosition;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform vec4 entityColor;
uniform ivec2 atlasSize;

uniform float frameTimeCounter;
uniform float frameTime;
uniform int frameCounter;
uniform int worldDay;
uniform float centerDepthSmooth;
uniform int currentRenderedItemId;
uniform float rainStrength;
uniform float wetness;
uniform float sunAngle;
uniform float viewWidth;
uniform float viewHeight;
uniform float far;
uniform float near;
uniform float fogStart;
uniform float fogEnd;
uniform int fogShape;
uniform int isEyeInWater;
uniform int renderStage;
uniform int heightLimit;
uniform int bedrockLevel;
uniform bool hasSkylight;
uniform ivec2 eyeBrightnessSmooth;
uniform int heldBlockLightValue;
uniform int heldBlockLightValue2;
uniform int heldItemId;
uniform int heldItemId2;
