// 1.90.0: what each block is made of (PBR). Its kind comes from block.properties (10020..10036, written by
// tools/shaderpack_190.py); within the kind each texel of its own texture says the rest: how high it stands, how smooth it
// is, whether it is the gem in an ore. So it needs no texture pack, and follows whichever one is in use. A texture pack with
// LabPBR maps is read from those instead.

struct Material {
    float smoothness; // 0 dull .. 1 a mirror
    float f0;         // what it mirrors looked at straight (not a metal)
    float metal;      // 1: its mirror takes its own colour
    float glow;       // shines on its own
    float through;    // the sun shines through it
    float relief;     // how deep its relief is (0..1)
    float bumps;      // how much its light follows the relief
    float porous;     // how much it takes in the rain (darker wet)
};

Material plainMaterial() {
    return Material(0.12, 0.04, 0.0, 0.0, 0.0, 0.0, 0.0, 0.6);
}

/** What a kind of block is, before its texels are looked at. */
Material kindOf(int id, float upward) {
    Material m = plainMaterial();
    if (id == 10020) {        // raw stone
        m = Material(0.28, 0.04, 0.0, 0.0, 0.0, 0.80, 1.00, 0.5);
    } else if (id == 10021) { // worked stone: bricks, tiles, chiselled
        m = Material(0.42, 0.04, 0.0, 0.0, 0.0, 0.85, 0.90, 0.4);
    } else if (id == 10022) { // red bricks (their mortar is the light part)
        m = Material(0.30, 0.04, 0.0, 0.0, 0.0, 0.80, 0.90, 0.7);
    } else if (id == 10023) { // wood
        m = Material(0.34, 0.04, 0.0, 0.0, 0.0, 0.55, 0.80, 0.7);
    } else if (id == 10024) { // polished stone
        m = Material(0.80, 0.05, 0.0, 0.0, 0.0, 0.16, 0.25, 0.1);
    } else if (id == 10025) { // iron, netherite and the like
        m = Material(0.80, 0.56, 1.0, 0.0, 0.0, 0.20, 0.35, 0.0);
    } else if (id == 10026) { // gold and copper
        m = Material(0.76, 0.80, 1.0, 0.0, 0.0, 0.25, 0.40, 0.0);
    } else if (id == 10027) { // gems, crystal
        m = Material(0.90, 0.12, 0.0, 0.0, 0.4, 0.22, 0.60, 0.0);
    } else if (id == 10028) { // earth, sand, gravel
        m = Material(0.10, 0.03, 0.0, 0.0, 0.0, 0.70, 1.00, 1.0);
    } else if (id == 10029) { // earth with something grown on top (1.95.0: its sides have the relief of earth too, see texelHeight)
        m = Material(0.12, 0.04, 0.0, 0.0, 0.0, 0.70, upward > 0.5 ? 0.90 : 1.00, 1.0);
    } else if (id == 10030) { // ores
        m = Material(0.34, 0.05, 0.0, 0.0, 0.0, 0.80, 1.00, 0.4);
    } else if (id == 10031) { // obsidian and other black glass
        m = Material(0.92, 0.06, 0.0, 0.0, 0.0, 0.15, 0.30, 0.0);
    } else if (id == 10032) { // snow
        m = Material(0.50, 0.04, 0.0, 0.0, 0.6, 0.20, 0.50, 0.2);
    } else if (id == 10033) { // wool, hay, moss, mushrooms
        m = Material(0.04, 0.03, 0.0, 0.0, 0.2, 0.45, 0.80, 0.9);
    } else if (id == 10034) { // glazed, enamelled
        m = Material(0.86, 0.05, 0.0, 0.0, 0.0, 0.0, 0.10, 0.0);
    } else if (id == 10035) { // the mod's machines: painted metal, their lamps lit
        m = Material(0.68, 0.45, 0.55, 0.0, 0.0, 0.12, 0.25, 0.0);
    } else if (id == 10036) { // glowing crystal
        m = Material(0.90, 0.12, 0.0, 0.9, 0.5, 0.18, 0.50, 0.0);
    } else if (id == 10037) { // the clockwork's metal: brass and steel, rubbed, on wood
        m = Material(0.52, 0.22, 0.25, 0.0, 0.0, 0.15, 0.30, 0.1);
    } else if (id == 10001 || id == 10002 || id == 10004) { // plants
        m = Material(id == 10002 ? 0.38 : 0.20, 0.04, 0.0, 0.0, 1.0, 0.0, 0.0, 0.2);
    } else if (id == 10003 || id == 10005) { // the mod's glowing leaves and flowers
        m = Material(0.30, 0.04, 0.0, 1.0, 1.0, 0.0, 0.0, 0.2);
    } else if (id == 0 || id > 60000) { // some other block: careful with it
        m = Material(0.22, 0.04, 0.0, 0.0, 0.0, 0.0, 0.45, 0.5);
    }
    return m;
}

float colorfulness(vec3 c) {
    float hi = max(c.r, max(c.g, c.b));
    return hi < 0.01 ? 0.0 : (hi - min(c.r, min(c.g, c.b))) / hi;
}

/** What one texel (its colour as painted, and the mean of its tile) changes in its block's stuff. */
void lookAtTexel(inout Material m, int id, vec3 texel, vec3 mean) {
    float l = luma(texel);
    float lift = l - luma(mean);
    // the rubbed, high parts shine more than the creases
    m.smoothness = clamp(m.smoothness + lift * 0.45, 0.0, 0.97);
#ifdef EMISSIVE_ORES
    if (id == 10030) {
        // the gem or the metal in the stone: the colourful, bright texels
        float gem = smoothstep(0.22, 0.45, colorfulness(texel)) * smoothstep(0.22, 0.5, max(texel.r, max(texel.g, texel.b)));
        m.glow = gem * 0.35;
        m.smoothness = mix(m.smoothness, 0.85, gem);
        m.f0 = mix(m.f0, 0.14, gem);
    }
#endif
    if (id == 10035) {
        m.glow = smoothstep(0.35, 0.6, colorfulness(texel)) * smoothstep(0.55, 0.85, max(texel.r, max(texel.g, texel.b))) * 0.8;
    } else if (id == 10037) { // only what is fire in it
        m.glow = smoothstep(0.70, 0.85, texel.r) * smoothstep(0.32, 0.20, texel.b) * 1.2;
    } else if (id == 10003 || id == 10005 || id == 10036) {
        m.glow *= smoothstep(0.35, 0.8, l);
    }
}

/** How high a texel stands in its block (0..1), from its colour and the mean of its tile. */
float texelHeight(int id, vec3 texel, vec3 mean) {
    float h;
    if (id == 10022) {
        h = colorfulness(texel) * 1.5 - 0.1; // red bricks: the red stands, the grey mortar lies deep
    } else {
        float l = luma(texel);
        float ml = max(luma(mean), 0.04);
        h = 0.62 + (l - ml) / ml * 0.85;
        if (id == 10030) {
            h += colorfulness(texel) * 0.5; // the gems stand out of the stone
        }
    }
    if (id == 10029 && texel.g > texel.r * 1.01) {
        // what hangs over a grass block's side is drawn once more in the biome's green, flat on the face: it stands full height
        // here, so the two lie on each other and only the earth under it is sunk in
        h = max(h, h * 0.4 + 0.75);
    }
    // in steps, as if carved: no thousand tiny edges
    return floor(clamp(h, 0.0, 1.0) * 8.0 + 0.5) / 8.0;
}
