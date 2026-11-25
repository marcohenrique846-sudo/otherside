// Water, drawn whole here from the copy of the solid world the deferred pass made (colortex4) and its depth (depthtex1):
// seen from above, the bottom bent by the waves with ripples of light on it, fading into the water's own colour with
// depth (red first, then green), the world mirrored over it (screen-space reflections; where they meet nothing, the real
// sky when that part of it is on the screen, else the sky's colours), more as the view grazes it, and the sun's glint.
// Seen from under the water its surface is drawn simply. Other translucent blocks (stained glass, ice, slime...) are lit
// like the terrain.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/water.glsl"

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 playerPos;
in vec3 viewNormal;
in vec3 worldNormal;
flat in int blockId;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 viewToScreen(vec3 p) {
    vec4 c = gbufferProjection * vec4(p, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

bool onScreen(vec2 s) {
    return s.x > 0.0 && s.x < 1.0 && s.y > 0.0 && s.y < 1.0;
}

#ifdef WATER_REFLECTIONS
/** Marches the reflected ray across the screen; the colour it meets (rgb) and how sure it is (a: 0 nothing met). */
vec4 reflection(vec3 start, vec3 dir) {
    float stepLen = (0.4 + length(start) * 0.02) * 40.0 / float(WATER_REFLECTION_QUALITY);
    vec3 pos = start + dir * stepLen * ign(gl_FragCoord.xy);
    for (int i = 0; i < WATER_REFLECTION_QUALITY; i++) {
        pos += dir * stepLen;
        stepLen *= 1.0 + 3.6 / float(WATER_REFLECTION_QUALITY);
        vec3 s = viewToScreen(pos);
        if (!onScreen(s.xy) || s.z > 1.0 || pos.z > -near) {
            break;
        }
        float sceneDepth = textureLod(depthtex1, s.xy, 0.0).r;
        if (sceneDepth >= 1.0) {
            continue;
        }
        vec3 scene = screenToView(s.xy, sceneDepth);
        float behind = scene.z - pos.z;
        if (behind > 0.0 && behind < stepLen * 2.5 + 0.5) {
            // refine between the last step and this one
            vec3 a = pos - dir * stepLen;
            vec3 b = pos;
            for (int j = 0; j < 5; j++) {
                vec3 m = (a + b) * 0.5;
                vec3 sm = viewToScreen(m);
                vec3 sc = screenToView(sm.xy, textureLod(depthtex1, sm.xy, 0.0).r);
                if (sc.z - m.z > 0.0) {
                    b = m;
                } else {
                    a = m;
                }
            }
            vec3 hit = viewToScreen(b);
            vec2 edge = smoothstep(0.0, 0.08, hit.xy) * (1.0 - smoothstep(0.92, 1.0, hit.xy));
            return vec4(textureLod(colortex4, hit.xy, 0.0).rgb, edge.x * edge.y);
        }
    }
    return vec4(0.0);
}
#endif

/** The sky mirrored in a direction: the real one (the sun, the stars, its colours) where that part of it is on the screen. */
vec3 mirroredSky(vec3 dir, float skyL) {
    vec3 sky = skyAt(dir) * skyL;
#ifdef WATER_SKY_REFLECTION
    vec4 c = gbufferProjection * vec4(dir, 0.0);
    if (c.w > 0.0) {
        vec2 s = c.xy / c.w * 0.5 + 0.5;
        if (onScreen(s) && textureLod(depthtex1, s, 0.0).r >= 1.0) {
            vec2 edge = smoothstep(0.0, 0.1, s) * (1.0 - smoothstep(0.9, 1.0, s));
            sky = mix(sky, textureLod(colortex4, s, 0.0).rgb * skyL, edge.x * edge.y);
        }
    }
#endif
    return sky;
}

void main() {
    vec4 tex = texture(gtexture, texcoord) * glcolor;
    if (blockId != 10008) {
        if (tex.a < 0.02) {
            discard;
        }
        vec3 col = toLinear(tex.rgb) * sceneLight(lmcoord, normalize(viewNormal), playerPos, worldNormal, 0.0, true);
        outColor = vec4(applyFog(col, playerPos), tex.a);
        return;
    }
    vec3 n = normalize(viewNormal);
    vec3 worldN = worldNormal;
    float skyL = clamp((lmcoord.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    if (abs(worldNormal.y) > 0.5) {
        worldN = waveNormal((playerPos + cameraPosition).xz, length(playerPos));
        worldN.y *= sign(worldNormal.y);
        n = normalize(mat3(gbufferModelView) * worldN);
    }
    vec3 viewDir = normalize(viewPos);
    // the water itself: its biome's tint in the light that reaches it (what it looks like where it is deep)
    vec3 tint = toLinear(glcolor.rgb);
    vec3 light = sceneLight(lmcoord, normalize(viewNormal), playerPos, worldNormal, 0.0, false);
    vec3 body = tint * vec3(0.07, 0.17, 0.20) * light * (0.85 + 0.3 * luma(tex.rgb));

    if (isEyeInWater != 0) {
        // from under the water: its surface overhead, tinted, the sky's light coming through it
        float facing = max(dot(-viewDir, n), 0.0);
        vec3 col = body + skyAt(refract(viewDir, -n, 1.33)) * skyL * 0.4 * facing;
        outColor = vec4(applyFog(col, playerPos), 0.55);
        return;
    }

    // under the surface: the bottom, bent by the waves (where what is there is still under the water)
    vec2 screen = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    vec2 uv = screen;
#ifdef WATER_REFRACTION
    vec2 bent = screen + (worldN.xz - worldNormal.xz) * vec2(1.0, viewWidth / viewHeight) * 0.05 * WATER_REFRACTION_STRENGTH
            / (1.0 + length(viewPos) * 0.04);
    if (onScreen(bent) && textureLod(depthtex1, bent, 0.0).r > gl_FragCoord.z) {
        uv = bent;
    }
#endif
    vec3 under = textureLod(colortex4, uv, 0.0).rgb;
    float bottomDepth = textureLod(depthtex1, uv, 0.0).r;
    float through = 64.0;
    if (bottomDepth < 1.0) {
        vec3 bottom = screenToView(uv, bottomDepth);
        through = max(length(bottom - viewPos), 0.0);
#ifdef WATER_CAUSTICS
        float strength;
        vec3 lc = celestialLight(strength);
        if (strength > 0.001 && skyL > 0.05) {
            vec3 bottomPlayer = (gbufferModelViewInverse * vec4(bottom, 1.0)).xyz;
            vec3 toLight = mat3(gbufferModelViewInverse) * normalize(shadowLightPosition);
            // the light comes down through the waves: the ripples a point gets are those of the surface on its way up
            vec2 at = (bottomPlayer + cameraPosition).xz + toLight.xz / max(toLight.y, 0.2) * min(through, 8.0) * 0.5;
            float c = caustics(at) * exp(-through * 0.22) * smoothstep(0.0, 0.5, through);
            float sh = sunShadow(bottomPlayer, vec3(0.0, 1.0, 0.0));
            under *= 1.0 + c * lc * strength * sh * skyL * skyL * (1.0 - rainStrength * 0.8) * 1.8 * WATER_CAUSTICS_STRENGTH;
        }
#endif
    }
    // the deeper, the more of the water's own colour (red fades first, then green)
    vec3 transmit = exp(-through * vec3(0.52, 0.17, 0.11) / WATER_CLARITY);
    vec3 col = under * transmit + body * (1.0 - transmit);

    // over the surface: the world and the sky mirrored, more as the view grazes it
    vec3 dir = normalize(reflect(viewDir, n));
    float fresnel = 0.02 + 0.98 * pow(1.0 - max(dot(-viewDir, n), 0.0), 5.0);
    vec3 refl = mirroredSky(dir, skyL);
#ifdef WATER_REFLECTIONS
    vec4 hit = reflection(viewPos, dir);
    refl = mix(refl, hit.rgb, hit.a);
#endif
    col = mix(col, refl, fresnel * WATER_REFLECTION_STRENGTH);

    // the glint of the sun (or the moon) on the waves, where it is not in shadow
    float strength;
    vec3 lc = celestialLight(strength);
    float spec = pow(max(dot(dir, normalize(shadowLightPosition)), 0.0), 280.0);
    if (spec > 0.001 && strength > 0.001) {
        float sh = sunShadow(playerPos, vec3(0.0, 1.0, 0.0));
        col += lc * spec * 14.0 * strength * sh * (1.0 - rainStrength * 0.9) * skyL * WATER_SUN_GLINT;
    }
    outColor = vec4(applyFog(col, playerPos), 1.0);
}
