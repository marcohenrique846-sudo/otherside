// Lit geometry. 1.90.0: rewritten round what each thing is made of (lib/material.glsl): the relief of its texels (parallax: the
// eye's way into the block is followed from texel to texel, so each stands out as a little step with sides of its own, and
// throws its shadow), the light with the gleam of the sun on it, what glows in it, the rain on it. What the deferred passes need
// (corners, light thrown from beside, mirrored world) goes to colortex5 and 6.

#include "/lib/settings.glsl"
#include "/lib/uniforms.glsl"
#include "/lib/common.glsl"
#include "/lib/lighting.glsl"
#include "/lib/spirit.glsl"
#include "/lib/water.glsl"
#include "/lib/material.glsl"

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 playerPos;
in vec3 viewNormal;
in vec3 worldNormal;
in vec4 tileBounds;
flat in int blockId;

uniform sampler2D normals;
uniform sampler2D specular;

/* RENDERTARGETS: 0,5,6 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outSurface;
layout(location = 2) out vec4 outMaterial;

#ifdef TERRAIN
#ifdef PBR
// the tile this face shows, in texels of the atlas
ivec2 tileFrom;
ivec2 tileSize;
vec3 tileMean;
bool mapped; // a LabPBR texture pack's maps are there

ivec2 wrapTexel(ivec2 c) {
    return tileFrom + ivec2(mod(vec2(c), vec2(tileSize)));
}

float heightOf(ivec2 c) {
    ivec2 at = wrapTexel(c);
    if (mapped) {
        return texelFetch(normals, at, 0).a;
    }
    return texelHeight(blockId, texelFetch(gtexture, at, 0).rgb * glcolor.rgb, tileMean);
}

// 1.90.1: a way that runs along the world's axes but for the rounding (near, the steps of the texture's place from pixel to pixel
// are hardly more than that) runs along them: else the relief would shiver up close
vec3 squared(vec3 way) {
    vec3 world = mat3(gbufferModelViewInverse) * way;
    vec3 size = abs(world);
    float most = max(size.x, max(size.y, size.z));
    return most > 0.985 ? mat3(gbufferModelView) * (sign(world) * vec3(equal(size, vec3(most)))) : way;
}
#endif
#endif

void main() {
    vec2 uv = texcoord;
    vec2 dx = dFdx(texcoord);
    vec2 dy = dFdy(texcoord);
    vec3 face = normalize(viewNormal);
    vec3 n = face;
    vec3 toEye = normalize(-viewPos);
    float dist = length(viewPos);
    vec3 toSun = normalize(shadowLightPosition);
    float relit = 1.0; // the relief's own shade
    float crease = 1.0;
    bool foliage = blockId == 10001 || blockId == 10002 || blockId == 10003 || blockId == 10004 || blockId == 10005;
    Material mat = plainMaterial();
#ifdef TERRAIN
#ifdef PBR
    mat = kindOf(blockId, worldNormal.y);
    vec2 sheet = vec2(textureSize(gtexture, 0));
    tileFrom = ivec2(floor(tileBounds.xy * sheet + 0.5));
    tileSize = max(ivec2(floor(tileBounds.zw * sheet + 0.5)), ivec2(1));
    vec2 middle = tileBounds.xy + tileBounds.zw * 0.5;
    vec4 mean = textureLod(gtexture, middle, 4.0);
    tileMean = mean.rgb * glcolor.rgb;
    vec4 normalMean = textureLod(normals, middle, 4.0);
    vec4 specMean = textureLod(specular, middle, 4.0);
    mapped = textureSize(normals, 0).x > 1 && (specMean.r + specMean.g + specMean.b > 0.004 || abs(normalMean.x - 0.5) + abs(normalMean.y - 0.5) > 0.03 || normalMean.a < 0.985);
    if (mapped) {
        mat.relief = foliage ? 0.0 : 1.0;
    }
    ivec2 cell = ivec2(floor((texcoord - tileBounds.xy) * sheet));
    float near01 = 1.0 - smoothstep(PARALLAX_DISTANCE * 0.6, PARALLAX_DISTANCE, dist);
    // how many texels one pixel covers: where they are too small to tell apart the bumps lie flat (they would only sparkle)
    float cover = max(length(dx * sheet), length(dy * sheet));
    float clearly = 1.0 - smoothstep(0.35, 1.3, cover);
    bool whole = !foliage && min(tileSize.x, tileSize.y) >= 8 && mean.a > 0.97;
    // the ways the texture runs across the face
    // (1.90.1: measured in pixels' own sizes: up close a pixel is so small a piece of the block that the raw products fell under
    // any fixed limit, and the relief went out)
    vec3 px = dFdx(viewPos);
    vec3 py = dFdy(viewPos);
    float pixel = max(max(length(px), length(py)), 1.0e-12);
    float step01 = max(max(length(dx), length(dy)), 1.0e-12);
    vec3 across = cross(py / pixel, face);
    vec3 along = cross(face, px / pixel);
    vec3 tangent = across * (dx.x / step01) + along * (dy.x / step01);
    vec3 bitangent = across * (dx.y / step01) + along * (dy.y / step01);
    bool framed = dot(tangent, tangent) > 1.0e-9 && dot(bitangent, bitangent) > 1.0e-9;
    tangent = framed ? squared(normalize(tangent)) : vec3(1.0, 0.0, 0.0);
    bitangent = framed ? squared(normalize(bitangent)) : vec3(0.0, 1.0, 0.0);
    vec3 bump = vec3(0.0, 0.0, 1.0);
#ifdef PARALLAX
    float deep = PARALLAX_RELIEF * 0.55 * mat.relief * near01;
    if (whole && framed && deep > 0.002) {
        float texels = float(max(tileSize.x, tileSize.y)); // to a block
        vec3 eye = vec3(dot(toEye, tangent), dot(toEye, bitangent), dot(toEye, face));
        vec2 way = -eye.xy / max(eye.z, 0.12) * deep * texels; // texels crossed on the way from the top to the bottom
        way += vec2(lessThan(abs(way), vec2(1.0e-5))) * 1.0e-5;
        vec2 at = (texcoord - tileBounds.xy) * sheet;
        ivec2 turn = ivec2(sign(way));
        vec2 stride = abs(1.0 / way);
        vec2 next = mix(at - vec2(cell), vec2(cell) + 1.0 - at, step(0.0, way)) * stride;
        float depth = 0.0;
        vec3 side = vec3(0.0, 0.0, 1.0);
        float ground = 1.0 - heightOf(cell);
        for (int i = 0; i < PARALLAX_SAMPLES; i++) {
            if (depth >= ground) {
                break; // it ran into this texel's side (or is on its top)
            }
            float leave = min(next.x, next.y);
            if (leave >= ground) {
                depth = ground;
                side = vec3(0.0, 0.0, 1.0);
                break; // it came down on this texel's top
            }
            depth = leave;
            if (next.x < next.y) {
                cell.x += turn.x;
                next.x += stride.x;
                side = vec3(-float(turn.x), 0.0, 0.0);
            } else {
                cell.y += turn.y;
                next.y += stride.y;
                side = vec3(0.0, -float(turn.y), 0.0);
            }
            ground = 1.0 - heightOf(cell);
        }
        if (blockId == 10029 && side.z < 0.5) {
            // 1.106.0: the cut side of the turf that hangs over the earth would show the plain green under its tint: the earth runs up to it
            vec3 cut = texelFetch(gtexture, wrapTexel(cell), 0).rgb;
            if (cut.g > cut.r * 1.01) {
                cell += ivec2(side.xy);
            }
        }
        uv = (vec2(wrapTexel(cell)) + 0.5) / sheet;
        bump = side;
        crease = 1.0 - depth * 0.35 * near01 * mat.relief;
#ifdef PARALLAX_SHADOWS
        // up from there toward the sun: does a higher texel stand in the way?
        float lift = dot(toSun, face);
        if (lift > 0.02 && depth > 0.01 && dist < PARALLAX_DISTANCE * 0.6) {
            vec2 sunWay = vec2(dot(toSun, tangent), dot(toSun, bitangent)) / max(lift, 0.15) * deep * texels;
            vec2 from = side.z > 0.5 ? at + way * depth : vec2(cell) + 0.5 + side.xy * 0.6;
            for (int i = 1; i <= 6; i++) {
                float t = float(i) / 6.0;
                float rise = depth * (1.0 - t);
                if (1.0 - heightOf(ivec2(floor(from + sunWay * depth * t))) < rise - 0.03) {
                    relit = 0.0;
                    break;
                }
            }
            relit = mix(1.0, relit, near01);
        }
#endif
    }
#endif
    if (framed && clearly > 0.0 && !foliage) {
        if (mapped) {
            vec3 nm = texelFetch(normals, wrapTexel(cell), 0).xyz;
            crease *= mix(1.0, nm.z, clearly);
            nm.xy = nm.xy * 2.0 - 1.0;
            nm = vec3(nm.xy, sqrt(max(1.0 - dot(nm.xy, nm.xy), 0.0)));
            bump = bump.z > 0.5 ? normalize(mix(vec3(0.0, 0.0, 1.0), nm, clearly)) : bump;
        } else if (whole && bump.z > 0.5 && mat.bumps > 0.0) {
            vec2 slope = vec2(heightOf(cell - ivec2(1, 0)) - heightOf(cell + ivec2(1, 0)), heightOf(cell - ivec2(0, 1)) - heightOf(cell + ivec2(0, 1)));
            bump = normalize(vec3(slope * mat.bumps * 0.75 * NORMAL_STRENGTH * clearly, 1.0));
        }
        n = normalize(tangent * bump.x + bitangent * bump.y + face * bump.z);
    }
#endif
#endif
    vec4 texel = textureGrad(gtexture, uv, dx, dy);
    vec4 albedo = texel * glcolor;
#ifdef PARTICLE
    // 1.105.0: a particle is cut where its picture is empty, not where it is faint: steam and smoke thin out without an edge
    if (texel.a < 0.02 || albedo.a < 0.004) {
#else
    if (albedo.a < 0.1) {
#endif
        discard;
    }
#if defined ENTITY || defined HAND
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#ifdef PBR
    if (currentRenderedItemId == 10040) {
        // 1.90.0: a blade, a tool, armour of metal in a hand or on a body: its grey and golden texels shine
        float shine = smoothstep(0.25, 0.7, luma(texel.rgb));
        mat = Material(0.55 + 0.25 * shine, 0.5, 0.75 * shine, 0.0, 0.0, 0.0, 0.0, 0.0);
    }
#endif
#endif
#if defined ENTITY || defined HAND || defined BLOCK
    // 1.102.0: a blade of light (the Vesperite Sword's): lit as if by a torch of the game's own yellow it turned pink and green; it gives its
    // own colours instead
    vec2 lit = lmcoord;
    float ownLight = 0.0;
    if (currentRenderedItemId == 10041 && lmcoord.x > 0.93) {
        lit.x = 1.0 / 32.0;
        ownLight = 0.75;
    }
#else
#define lit lmcoord
#endif
#ifdef TERRAIN
#ifdef PBR
    if (mapped) {
        vec4 s = textureGrad(specular, uv, dx, dy);
        mat.smoothness = s.r;
        mat.metal = s.g > 0.898 ? 1.0 : 0.0;
        mat.f0 = mat.metal > 0.5 ? 0.7 : max(s.g, 0.02);
        mat.glow = s.a < 0.999 ? s.a * 1.2 : 0.0;
        mat.through = max(mat.through, s.b > 0.2549 ? (s.b - 0.2549) / 0.7451 : 0.0);
        mat.porous = s.b <= 0.2549 ? s.b / 0.2549 : 0.2;
    } else {
        lookAtTexel(mat, blockId, texel.rgb * glcolor.rgb, tileMean);
    }
#endif
#endif
    vec3 base = toLinear(albedo.rgb);
    vec3 col = base;
    float mirror = 1.0; // how much of the mirrored world shows
#ifdef TERRAIN
    if (wetness > 0.01 && !foliage && blockId != 10008) {
        float skyL = clamp((lmcoord.y - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
        float open = smoothstep(0.86, 0.97, skyL) * wetness; // only where the rain falls
        float flatTop = smoothstep(0.7, 0.95, worldNormal.y);
        // 1.90.0: wet: darker where it drinks, a film of water over all of it
        float wet = open * mix(0.45, 1.0, flatTop);
        col *= 1.0 - 0.28 * wet * mat.porous;
        mat.smoothness = mix(mat.smoothness, max(mat.smoothness, 0.70), wet * 0.75);
#ifdef RAIN_PUDDLES
        if (open > 0.0 && flatTop > 0.9) {
            vec2 w = (playerPos + cameraPosition).xz;
            float spread = cloudNoise2(w * 0.16) * 0.6 + cloudNoise2(w * 0.43 + 3.1) * 0.28 + cloudNoise2(w * 1.3 - 7.7) * 0.12;
            // the longer it rains the more they spread
            float fill = clamp(wetness * 0.5 * PUDDLE_AMOUNT, 0.0, 0.9);
            float puddle = smoothstep(1.0 - fill, 1.0 - fill + 0.07, spread) * open;
            if (puddle > 0.01) {
                // under a puddle the ground is darker still, and the water over it lies flat but for the drops' rings
                col *= 1.0 - puddle * 0.15 * min(PUDDLE_OPACITY, 2.0);
                vec2 tilt = rainRings(w);
                vec3 still = normalize(mat3(gbufferModelView) * normalize(vec3(-tilt.x, 1.0, -tilt.y)));
                n = normalize(mix(n, still, puddle));
                mat.smoothness = mix(mat.smoothness, 0.97, puddle);
                mat.f0 = mix(mat.f0, 0.04, puddle);
                mat.metal *= 1.0 - puddle;
                relit = mix(relit, 1.0, puddle);
                // 1.72.0, 1.74.0: a thin film, as strong as one likes it (PUDDLE_OPACITY)
                mirror = mix(1.0, 0.6 * PUDDLE_OPACITY, puddle);
            }
        }
#endif
    }
#endif
    float ambientShare = 1.0;
    float skyOpen = 0.0;
#ifdef PARTICLE
    // particles (the mod's too) keep their own colours in the game's light; bright ones glow
#ifdef PARTICLE_SHADOWS
    // lit like a leaf (whatever way it faces), in the shade of what stands between it and the sun
    vec3 light = sceneLight(lmcoord, n, playerPos, vec3(0.0, 1.0, 0.0), 1.0, true);
#else
    vec3 light = toLinear(texture(lightmap, lmcoord).rgb) * 1.4;
#endif
    light *= 1.0 + 1.6 * EFFECT_GLOW * smoothstep(0.9, 0.97, lmcoord.x);
#ifdef UNDERWATER_EFFECTS
    if (isEyeInWater == 1) {
        // 1.64.0: under the water the specks floating in it are dim and soft, not bright squares
        light *= 0.45;
        albedo.a *= 0.7;
    }
#endif
    col *= light;
    ambientShare = 0.0;
#else
#ifdef HAND
    Light light = lightOn(lit, n, vec3(0.0), mat3(gbufferModelViewInverse) * n, 0.0, false);
#else
    Light light = lightOn(lit, n, playerPos, foliage ? worldNormal : mat3(gbufferModelViewInverse) * mix(face, n, 0.5), foliage ? 1.0 : mat.through, true);
#endif
    skyOpen = light.open;
    // a metal has no colour of its own but its mirror's
    float own = 1.0 - mat.metal * 0.72;
    vec3 around = col * light.around * crease * own;
    vec3 direct = col * light.direct * relit * own;
    col = around + direct;
#if defined ENTITY || defined HAND || defined BLOCK
    col += base * ownLight * EMISSIVE_STRENGTH;
#endif
    ambientShare = foliage ? 0.35 : clamp(luma(around) / max(luma(col), 1.0e-4), 0.0, 1.0);
#ifdef PBR
    vec3 bright = base * 1.5; // (its hue kept, as in deferred2)
    bright /= max(1.0, max(bright.r, max(bright.g, bright.b)));
    vec3 f0 = mix(vec3(mat.f0), bright, mat.metal);
    float rough = 1.0 - mat.smoothness;
    col += light.beam * relit * mirror * gleam(n, toEye, toSun, max(rough, 0.09), f0);
    // what glows in it
    col += base * (mat.glow * 2.6 * EMISSIVE_STRENGTH);
#endif
#endif
#ifdef TERRAIN
    if (blockId >= 10010 && blockId <= 10019) {
        // the bright parts of a light (a flame, a lamp's glass) shine in their own colour
        col += col * mix(vec3(1.0), emitterColor(blockId), 0.75) * 3.2 * EMISSIVE_STRENGTH * smoothstep(0.42, 0.85, luma(albedo.rgb));
        mat.smoothness = min(mat.smoothness, 0.3);
    }
#endif
#ifdef SPIRIT_WORLD
#ifdef SPIRIT_GHOSTS
#ifdef TERRAIN
    if (blockId != 10008 && !foliage) {
        // 1.65.0: the haunted ground of the Spirit Dimension
        col += spiritGround(playerPos + cameraPosition, worldNormal);
    }
#endif
#endif
#endif
#ifndef HAND
    col = applyFog(col, playerPos);
#endif
    outColor = vec4(col, albedo.a);
    // how much of its light comes from all round; how far it is (the deferred passes check it is still what is seen there);
    // how open to the sky; how much of the mirrored world shows
    outSurface = vec4(ambientShare, -viewPos.z, skyOpen, mirror);
#ifdef PARTICLE
    outMaterial = vec4(packNormal(face), 0.0, 0.0);
#else
    outMaterial = vec4(packNormal(n), packColor(base), pack2(vec2(mat.smoothness, mat.metal > 0.3 ? 0.5 + 0.5 * mat.metal : mat.f0)));
#endif
}
