// 1.102.0: builds the Archmage's attire in Blockbench (a free project named archmage, over a grey wearer that is not exported) from
// tools/archmage_1102_model.py's parts, saves blockbench/archmage.bbmodel and F:/Mod/assets/ArmaduraDeMago.bbmodel, and exports its boxes for
// that script's "export". Blockbench's space is the game's turned half round: x and y are flipped, y from the feet.
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const fs = require('fs');
    const spec = JSON.parse(fs.readFileSync(`${ROOT}/build/archmage/spec.json`, 'utf8'));
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.name = 'archmage';
    Project.texture_width = spec.size;
    Project.texture_height = spec.size;
    const url = 'data:image/png;base64,' + fs.readFileSync(`${ROOT}/build/archmage/archmage.png`).toString('base64');
    const texture = new Texture({name: 'archmage.png'}).fromDataURL(url).add(false);
    const bones = {head: [0, 0, 0], body: [0, 0, 0], right_arm: [-5, 2, 0], left_arm: [5, 2, 0], right_leg: [-1.9, 12, 0], left_leg: [1.9, 12, 0]};
    const at = p => [-p[0], 24 - p[1], p[2]];
    const groups = {};
    for (const b in bones) {
        groups[b] = new Group({name: b, origin: at(bones[b])}).addTo().init();
    }
    const moving = {cape: ['body', [0, 2.6, 3.4]], tabard: ['body', [0, 11, -3]]};
    for (const g in moving) {
        groups[g] = new Group({name: g, origin: at(moving[g][1])}).addTo(groups[moving[g][0]]).init();
    }
    for (const p of spec.parts) {
        const [x, y, z] = p.at, [w, h, d] = p.size;
        new Cube({name: p.name, from: [-x - w, 24 - y - h, z], to: [-x, 24 - y, z + d], inflate: p.grow, origin: at(p.pivot), rotation: [-p.rot[0], -p.rot[1], p.rot[2]],
            box_uv: true, uv_offset: p.uv}).addTo(groups[p.group || p.bone]).init().applyTexture(texture, true);
    }
    const wearer = new Group({name: 'wearer', origin: [0, 0, 0], export: false}).addTo().init();
    for (const [name, x, y, z, w, h, d] of [['head', -4, -8, -4, 8, 8, 8], ['body', -4, 0, -2, 8, 12, 4], ['arm_r', -8, 0, -2, 4, 12, 4], ['arm_l', 4, 0, -2, 4, 12, 4], ['leg_r', -3.9, 12, -2, 4, 12, 4],
        ['leg_l', -0.1, 12, -2, 4, 12, 4]]) {
        new Cube({name: 'wearer_' + name, from: [-x - w, 24 - y - h, z], to: [-x, 24 - y, z + d], box_uv: true, uv_offset: [0, 0], color: 7, export: false}).addTo(wearer).init();
    }
    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync(`${ROOT}/blockbench/archmage.bbmodel`, content);
    fs.writeFileSync('F:/Mod/assets/ArmaduraDeMago.bbmodel', content);
    const known = Object.fromEntries(spec.parts.map(p => [p.name, p]));
    const parts = Cube.all.filter(c => !c.name.startsWith('wearer_')).map(c => {
        const [w, h, d] = [0, 1, 2].map(i => c.to[i] - c.from[i]);
        return {name: c.name, slot: known[c.name].slot, bone: known[c.name].bone, group: known[c.name].group, at: [-c.to[0], 24 - c.to[1], c.from[2]], size: [w, h, d], grow: c.inflate,
            pivot: at(c.origin), rot: [-c.rotation[0], -c.rotation[1], c.rotation[2]], uv: c.uv_offset};
    });
    fs.writeFileSync(`${ROOT}/build/archmage/exported.json`, JSON.stringify({texture: url, parts}));
    return {cubes: parts.length};
})()
