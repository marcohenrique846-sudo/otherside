// A ray followed across the picture: the water, the puddles and every smooth block mirror the world with it. Whoever includes
// it says which depth and which picture it reads (TRACE_DEPTH, TRACE_COLOR). It walks evenly over the screen (depth runs
// straight there), so near and far are met alike, then closes in on the spot.

/** The colour the ray meets (rgb) and how sure it is (a: 0, it met nothing). {@code noise} 0..1 shifts its steps. */
vec4 traceScreen(vec3 start, vec3 dir, int steps, float noise, float lod) {
    // not behind the eye
    float reach = 160.0 + length(start);
    if (start.z + dir.z * reach > -near * 1.5) {
        reach = (-near * 1.5 - start.z) / dir.z;
    }
    vec3 a = viewToScreen(start);
    vec3 b = viewToScreen(start + dir * reach);
    vec3 way = b - a;
    // up to the edge of the picture
    vec2 room = vec2(way.x > 0.0 ? 1.0 - a.x : -a.x, way.y > 0.0 ? 1.0 - a.y : -a.y);
    vec2 most = room / (abs(way.xy) + 1.0e-7) * sign(way.xy + 1.0e-9);
    way *= clamp(min(most.x, most.y), 0.0, 1.0);
    if (way.z > 0.0 && a.z + way.z > 1.0) {
        way *= max((0.99999 - a.z) / way.z, 0.0);
    }
    float n = float(steps);
    float last = 0.0;
    for (int i = 0; i < steps; i++) {
        // shorter steps at first, longer as it goes
        float t = (float(i) + 0.3 + 0.7 * noise) / n;
        t *= mix(t, 1.0, 0.35);
        vec3 s = a + way * t;
        float d = textureLod(TRACE_DEPTH, s.xy, 0.0).r;
        if (d < s.z && d > 0.56) {
            // it went behind something: is that thing as thick?
            float here = viewZ(s.z);
            float before = viewZ(a.z + way.z * last);
            float gap = viewZ(d) - here;
            if (gap < abs(here - before) * 1.6 + 0.25 + abs(here) * 0.012) {
                float lo = last;
                float hi = t;
                for (int j = 0; j < 5; j++) {
                    float m = (lo + hi) * 0.5;
                    vec3 sm = a + way * m;
                    if (textureLod(TRACE_DEPTH, sm.xy, 0.0).r < sm.z) {
                        hi = m;
                    } else {
                        lo = m;
                    }
                }
                vec2 hit = (a + way * hi).xy;
                vec2 edge = smoothstep(vec2(0.0), vec2(0.07), hit) * (1.0 - smoothstep(vec2(0.93), vec2(1.0), hit));
                return vec4(min(textureLod(TRACE_COLOR, hit, lod).rgb, vec3(40.0)), edge.x * edge.y);
            }
        }
        last = t;
    }
    return vec4(0.0);
}

/** The sky mirrored in a direction (view space): the real one (its clouds, its stars) where that part of it is in the picture. */
vec3 mirroredSky(vec3 dir) {
    vec3 sky = skyAt(dir);
#ifdef WATER_SKY_REFLECTION
    vec4 c = gbufferProjection * vec4(dir, 0.0);
    if (c.w > 0.0) {
        vec2 s = c.xy / c.w * 0.5 + 0.5;
        if (onScreen(s) && textureLod(TRACE_DEPTH, s, 0.0).r >= 1.0) {
            vec2 edge = smoothstep(vec2(0.0), vec2(0.1), s) * (1.0 - smoothstep(vec2(0.9), vec2(1.0), s));
            sky = mix(sky, min(textureLod(TRACE_COLOR, s, 0.0).rgb, vec3(12.0)), edge.x * edge.y);
        }
    }
#endif
    return sky;
}
