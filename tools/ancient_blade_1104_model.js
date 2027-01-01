/*
 * 1.104.0: takes the Ancient Blade as it is in Blockbench (the project "LaminaAncestral", blockbench/ancient_blade.bbmodel, made by
 * tools/ancient_blade_1104_model.py or edited by hand) to the game. Run inside Blockbench (the MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/ancient_blade_1104_model.js', 'utf8'))
 * Writes mesh/ancient_blade.json (bones "body" and "crystal"), textures/entity/ancient_blade.png and the .bbmodel, here and in
 * F:/Mod/assets. The textures that shine and the burning ones come from the Python script alone.
 */
(function () {
    'use strict';
    const fs = require('fs');
    const ROOT = 'F:/Mod/otherside-template-1.21.1/';
    const OUT = ROOT + 'src/main/resources/assets/otherside/';
    if (!Project || !['LaminaAncestral', 'ancient_blade'].includes(Project.name)) {
        throw new Error('open blockbench/ancient_blade.bbmodel first');
    }
    const r5 = x => Math.round(x * 100000) / 100000;
    const W = Project.texture_width, H = Project.texture_height;
    const bones = ['body', 'crystal'].map(name => ({name: name, parent: -1, pivot: [0, 0, 0], quads: []}));
    Mesh.all.forEach(el => {
        let top = el.parent;
        while (top instanceof Group && top.parent instanceof Group) {
            top = top.parent;
        }
        const bone = bones[top instanceof Group && top.name === 'crystal' ? 1 : 0];
        el.mesh.updateWorldMatrix(true, false);
        for (const key in el.faces) {
            const f = el.faces[key];
            const vs = f.getSortedVertices();
            if (vs.length < 3) {
                continue;
            }
            const quad = [];
            for (let i = 0; i < 4; i++) {
                const k = vs[Math.min(i, vs.length - 1)];
                const p = el.mesh.localToWorld(new THREE.Vector3(...el.vertices[k]));
                quad.push(r5(p.x), r5(p.y), r5(p.z), r5(f.uv[k][0] / W), r5(f.uv[k][1] / H));
            }
            bone.quads.push(quad);
        }
    });
    fs.writeFileSync(OUT + 'mesh/ancient_blade.json', JSON.stringify({bones: bones}));
    fs.writeFileSync(OUT + 'textures/entity/ancient_blade.png', Texture.all[0].getBase64(), 'base64');
    const content = Codecs.project.compile();
    fs.writeFileSync(ROOT + 'blockbench/ancient_blade.bbmodel', content);
    fs.writeFileSync('F:/Mod/assets/LaminaAncestral.bbmodel', content);
    return {quads: bones.map(b => b.quads.length)};
})()
