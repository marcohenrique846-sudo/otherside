// Water, drawn whole here from the copy of the solid world the deferred passes made (colortex4) and its depth (depthtex1).
// 1.90.0: rewritten: the bottom is seen bent by the waves and lit by the light they gather (lib/water.glsl), the water drinks
// the light on its way (red first, then green) and gives back its own blue-green, brighter toward the sun; the world and the
// sky mirrored over it (lib/screentrace.glsl), more as the view grazes it; the sun glitters on each wave; foam on the crests
// and along the shore; the rain's rings. Seen from under the water its surface is a window overhead and a mirror beyond it.
// Other translucent blocks (stained glass, ice, slime...) are lit like the terrain and mirror a little.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/water.glsl"
#define TRACE_DEPTH depthtex1
#define TRACE_COLOR colortex4
#include "/lib/screentrace.glsl"

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 playerPos;
in vec3 viewNormal;
in vec3 worldNormal;
flat in int blockId;
in float waterFill;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

/** What a mirror here shows in a direction (view space): the world where the ray meets it, else the sky as open as it is here. */
vec3 mirrored(vec3 dir, float skyL) {
    vec3 refl = mirroredSky(dir) * skyL * skyL;
#ifdef WATER_REFLECTIONS
    vec4 hit = traceScreen(viewPos, dir, WATER_REFLECTION_QUALITY, grain(gl_FragCoord.xy), 0.0);
    refl = mix(refl, hit.rgb, hit.a);
#endif
    return refl;
}

/** Stained glass, ice, slime, honey: their colour over what is behind, a clear glossy skin over that. */
vec4 pane(vec4 tex) {
    vec3 n = normalize(viewNormal);
    vec3 toEye = normalize(-viewPos);
    if (dot(n, toEye) < 0.0) {
        n = -n;
    }
    Light light = lightOn(lmcoord, n, playerPos, worldNormal, 0.35, true);
    vec3 col = toLinear(tex.rgb) * (light.around + light.direct);
    float fresnel = 0.04 + 0.96 * pow(1.0 - max(dot(toEye, n), 0.0), 5.0);
    float a = tex.a;
    bool lamp = blockId >= 10010 && blockId <= 10019;
    if (lamp) {
        col += toLinear(tex.rgb) * mix(vec3(1.0), emitterColor(blockId), 0.5) * 2.4 * EMISSIVE_STRENGTH; // portals, seals: they shine
    }
#ifdef PBR_REFLECTIONS
    if (!lamp && fresnel > 0.045) {
        vec3 refl = mirrored(reflect(-toEye, n), light.open);
        // the mirror lies over the pane whatever its paint lets through
        float whole = a + (1.0 - a) * fresnel;
        col = (col * a * (1.0 - fresnel) + refl * fresnel) / max(whole, 1.0e-3);
        a = whole;
    }
#endif
    vec3 shine = light.beam * gleam(n, toEye, normalize(shadowLightPosition), 0.14, vec3(0.04));
    float s = clamp(luma(shine), 0.0, 1.0);
    col = mix(col, col + shine, step(0.001, s));
    a = max(a, s);
    return vec4(applyFog(col, playerPos), a);
}

void main() {
    vec4 tex = texture(gtexture, texcoord) * glcolor;
    if (blockId != 10008) {
        if (tex.a < 0.02) {
            discard;
        }
        outColor = pane(tex);
        return;
    }
    vec3 n = normalize(viewNormal);
    vec3 worldN = worldNormal;
    vec2 wp = (playerPos + cameraPosition).xz;
    float dist = length(playerPos);
    float skyL = clamp((lmcoord.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    bool level = abs(worldNormal.y) > 0.5;
    if (level) {
        worldN = waveNormal(wp, dist);
        if (rainStrength > 0.01 && dist < 40.0) {
            vec2 drops = rainRings(wp) * skyL * (1.0 - dist / 40.0);
            worldN = normalize(worldN - vec3(drops.x, 0.0, drops.y));
        }
        worldN.y *= sign(worldNormal.y);
        n = normalize(mat3(gbufferModelView) * worldN);
    }
    vec3 viewDir = normalize(viewPos);
    vec3 sunDir = normalize(shadowLightPosition);
    // the water itself: what light it gives back, in its biome's tint
    vec3 tint = toLinear(glcolor.rgb);
    tint /= max(max(tint.r, max(tint.g, tint.b)), 0.05);
    Light light = lightOn(lmcoord, normalize(viewNormal), playerPos, worldNormal, 0.0, true);
    float crest = level ? waveHeight(wp) : 0.0;
    vec3 body = mix(vec3(0.008, 0.070, 0.082), tint * vec3(0.05, 0.085, 0.080), 0.45) * (light.around * 1.3 + light.direct * 0.85);
    // the light comes through the thin crests toward one who looks at the sun
    float through01 = pow(max(dot(viewDir, sunDir), 0.0), 4.0);
    body += vec3(0.02, 0.13, 0.12) * light.beam * through01 * smoothstep(-0.1, 0.45, crest) * 0.5;

    if (isEyeInWater != 0) {
        // from under the water: within a cone overhead the world above shows through, bent (Snell's window); beyond it the
        // surface mirrors the water below (total internal reflection)
        vec3 nf = dot(n, viewDir) < 0.0 ? n : -n; // the surface's normal turned toward the eye
        vec3 outward = refract(viewDir, nf, 1.33);
        vec2 screenUv = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
        vec3 col = body * 1.4;
#ifdef WATER_REFLECTIONS
        vec4 hit = traceScreen(viewPos, reflect(viewDir, nf), WATER_REFLECTION_QUALITY / 2, grain(gl_FragCoord.xy), 0.0);
        col = mix(col, hit.rgb * vec3(0.6, 0.9, 0.95), hit.a * 0.8);
#endif
        if (dot(outward, outward) > 0.001) {
            vec2 bentUv = clamp(screenUv + (worldN.xz - worldNormal.xz) * 0.07, vec2(0.001), vec2(0.999));
            vec3 above = textureLod(colortex4, bentUv, 0.0).rgb;
            float edge = smoothstep(0.0, 0.22, dot(-viewDir, nf) - 0.66);
            col = mix(col, above * vec3(0.62, 0.92, 0.98), edge);
        }
        outColor = vec4(applyFog(col, playerPos), 1.0);
        return;
    }

    // 1.67.0: the sides of the water and thin flowing water (spreading over ice, running down a slope) are see-through films
    // over what was drawn before them, as in the game: drawn whole like deep water (from the copy of the solid world, which
    // has no ice in it) a thin layer of water lying on ice looked like a hole of deep dark water, its sides black lines
    if (abs(worldNormal.y) < 0.5 || waterFill < WATER_FILM_FILL) {
        vec3 filmDir = normalize(reflect(viewDir, n));
        float filmFresnel = 0.02 + 0.98 * pow(1.0 - abs(dot(viewDir, n)), 5.0);
        vec3 film = mix(vec3(0.10, 0.24, 0.28), tint * vec3(0.16, 0.26, 0.30), 0.6) * (light.around + light.direct);
        // 1.90.0: falling water breaks white in streaks running down it
        if (worldNormal.y < 0.5) {
            vec3 p = playerPos + cameraPosition;
            float run = p.y * 0.9 + frameTimeCounter * 3.2;
            float streak = cloudNoise2(vec2((p.x + p.z) * 4.0, run)) * 0.6 + cloudNoise2(vec2((p.x - p.z) * 9.0, run * 1.9)) * 0.4;
            film = mix(film, vec3(0.75, 0.84, 0.88) * (light.around + light.direct), smoothstep(0.52, 0.85, streak) * 0.6);
        } else {
            vec3 filmDirWorld = mat3(gbufferModelViewInverse) * filmDir;
            filmDirWorld.y = max(abs(filmDirWorld.y), 0.02);
            film = mix(film, mirroredSky(normalize(mat3(gbufferModelView) * normalize(filmDirWorld))) * skyL * skyL, filmFresnel * WATER_REFLECTION_STRENGTH);
        }
        outColor = vec4(applyFog(film, playerPos), clamp(0.42 + filmFresnel * 0.4, 0.0, 0.85));
        return;
    }

    // under the surface: the bottom, bent by the waves (where what is there is still under the water)
    vec2 screen = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    vec2 uv = screen;
#ifdef WATER_REFRACTION
    float straight = textureLod(depthtex1, screen, 0.0).r;
    float under01 = straight < 1.0 ? clamp((viewPos.z - viewZ(straight)) * 0.5, 0.0, 1.0) : 1.0; // no bend at the very shore
    vec2 lean = (mat3(gbufferModelView) * (worldN - worldNormal)).xy;
    vec2 bent = screen + lean * vec2(viewHeight / viewWidth, 1.0) * 0.22 * under01 * WATER_REFRACTION_STRENGTH / (1.0 + dist * 0.10);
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
        if (strength > 0.001 && skyL > 0.05 && through < 24.0 && dist < 90.0) {
            vec3 bottomPlayer = (gbufferModelViewInverse * vec4(bottom, 1.0)).xyz;
            vec3 toLight = mat3(gbufferModelViewInverse) * sunDir;
            float down = max(playerPos.y - bottomPlayer.y, 0.0);
            // the light comes down through the waves: a point gets that of the surface on its way up to the sun
            vec2 at = (bottomPlayer + cameraPosition).xz + toLight.xz / max(toLight.y, 0.25) * min(down, 12.0);
            float lit = luma(sunLightAt(bottomPlayer, vec3(0.0, 1.0, 0.0))) * strength * skyL * skyL * (1.0 - rainStrength * 0.8);
            float gathered = caustics(at, down) - 1.0;
            float amount = lit * smoothstep(0.0, 0.7, down) * exp(-down * 0.10) * (1.0 - smoothstep(50.0, 90.0, dist));
            under *= max(1.0 + gathered * amount * 0.75 * WATER_CAUSTICS_STRENGTH, 0.35);
        }
#endif
    }
    // the deeper, the more of the water's own colour (red fades first, then green); a biome's odd water keeps its tint
    vec3 drink = mix(vec3(0.42, 0.105, 0.075), 0.06 + 0.40 * (1.0 - tint), 0.35);
    vec3 transmit = exp(-through * drink / WATER_CLARITY);
    vec3 col = under * transmit + body * (1.0 - transmit);

    // over the surface: the world and the sky mirrored, more as the view grazes it. 1.56.0: never down into the water (far
    // off, where the view grazes the waves, their slopes turned it down onto the dark bottom: black spots on the water)
    vec3 dir = normalize(reflect(viewDir, n));
    vec3 dirWorld = mat3(gbufferModelViewInverse) * dir;
    dirWorld.y = max(abs(dirWorld.y), 0.02);
    dir = normalize(mat3(gbufferModelView) * normalize(dirWorld));
    float fresnel = 0.02 + 0.98 * pow(1.0 - max(dot(-viewDir, n), 0.0), 5.0);
    // far off the waves too small to see spread the mirror: it never is a perfect one
    fresnel = mix(fresnel, min(fresnel, 0.62), smoothstep(16.0, 96.0, dist));
    col = mix(col, mirrored(dir, skyL), fresnel * WATER_REFLECTION_STRENGTH);
#ifdef WATER_FOAM
    // 1.65.0: white foam where a crest breaks, and lapping the shore (where the water is shallow over what it meets),
    // coming and going with the swell. 1.90.0: torn into lace
    float swell = waveSwell(wp);
    vec2 drift = vec2(frameTimeCounter * 0.22, -frameTimeCounter * 0.12);
    float cells = abs(cloudNoise2(wp * 2.6 + drift) - 0.5) * 2.0;
    float fine = abs(cloudNoise2(wp * 6.1 - drift * 1.7) - 0.5) * 2.0;
    float lace = 1.0 - smoothstep(0.05, 0.42, min(cells, fine * 1.25));
    float patches = cloudNoise2(wp * 0.35 + drift * 0.5);
    float crestFoam = smoothstep(-0.16, -0.01, swell) * smoothstep(0.42, 0.75, patches) * lace * WATER_WAVE_HEIGHT;
    float reach = 0.16 + 0.26 * (swell + 1.25);
    float shoreFoam = (1.0 - smoothstep(0.0, reach, through)) * max(lace, 1.0 - smoothstep(0.0, 0.08, through));
    float foam = clamp(crestFoam * 0.55 + shoreFoam * 0.55, 0.0, 0.7) / (1.0 + dist * 0.02);
    col = mix(col, vec3(0.80, 0.87, 0.90) * (light.around + light.direct) * 0.75, foam);
#endif
    // the sun (or the moon) glittering on the waves, where it is not in shadow; the farther, the wider it spreads
    col += light.beam * gleam(n, -viewDir, sunDir, 0.13 + min(dist * 0.0012, 0.12), vec3(0.02)) * 1.6 * WATER_SUN_GLINT;
    outColor = vec4(applyFog(col, playerPos), 1.0);
}
