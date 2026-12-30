// 1.102.0: builds the Vesperite Sword in Blockbench (a java_block project named vesperite_sword) from tools/vesperite_sword_1102_model.py's
// parts, saves blockbench/vesperite_sword.bbmodel and F:/Mod/assets/EspadaDeVesperita.bbmodel, and exports it for that script's "export".
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const fs = require('fs');
    const spec = JSON.parse(fs.readFileSync(`${ROOT}/build/vesperite_sword/spec.json`, 'utf8'));
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.name = 'vesperite_sword';
    Project.texture_width = 32;
    Project.texture_height = 32;
    const textures = {};
    for (const name of ['hilt', 'blade']) {
        textures[name] = new Texture({name: `vesperite_sword_${name}.png`, folder: 'item', namespace: 'otherside'})
            .fromDataURL('data:image/png;base64,' + fs.readFileSync(`${ROOT}/build/vesperite_sword/${name}.png`).toString('base64')).add(false);
    }
    const groups = {};
    const groupOf = name => /^(blade|tip|mote)/.test(name) ? 'blade' : /^(frame|socket|gem|long|short)/.test(name) ? 'guard' : 'grip';
    for (const p of spec.parts) {
        const g = groupOf(p.name);
        groups[g] = groups[g] || new Group({name: g, origin: [8, 1, 8]}).addTo().init();
        const cube = new Cube({name: p.name, from: p.from, to: p.to, origin: p.origin, rotation: p.rotation, box_uv: false, autouv: 0}).addTo(groups[g]).init();
        for (const side in p.faces) {
            cube.faces[side].extend({uv: p.faces[side].uv.map(v => v * 2), texture: textures[p.faces[side].texture].uuid});
        }
    }
    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync(`${ROOT}/blockbench/vesperite_sword.bbmodel`, content);
    fs.writeFileSync('F:/Mod/assets/EspadaDeVesperita.bbmodel', content);
    fs.writeFileSync(`${ROOT}/build/vesperite_sword/exported.json`, Codecs.java_block.compile());
    return {cubes: Cube.all.length};
})()
