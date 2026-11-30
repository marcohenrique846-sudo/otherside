/*
 * 1.75.0: exports the Seraph Wing (the Blockbench project "AsaSerafim", tools/seraph_wing_175_model.js or edits of it made by
 * hand) to the mod, and saves it as blockbench/seraph_wing.bbmodel. Run inside Blockbench (the MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/seraph_wing_175_export.js', 'utf8'))
 * Writes mesh/seraph_wing.json (as mesh/angel.json: bones with pivots, their quads and the quads that shine; positions in
 * pixels, y up, the player looking to -Z; UVs 0..1), textures/entity/seraph_wing.png and seraph_wing_glow.png (only what
 * shines, on black: it is added light). Meshes named "luz..." only shine (hidden or not); stones ("gema") do both.
 */
(function () {
    'use strict';
    const fs = require('fs');
    const ROOT = 'F:/Mod/otherside-template-1.21.1/';
    const OUT = ROOT + 'src/main/resources/assets/otherside/';
    const RAD = Math.PI / 180;
    if (!Project || Project.name !== 'AsaSerafim') {
        throw new Error('open AsaSerafim first');
    }
    const r4 = x => Math.round(x * 10000) / 10000;
    const W = Project.texture_width, H = Project.texture_height;

    const bones = [];
    const index = {};
    function addBone(g) {
        if (index[g.uuid] !== undefined) {
            return index[g.uuid];
        }
        const parent = g.parent instanceof Group ? addBone(g.parent) : -1;
        bones.push({name: g.name, parent: parent, pivot: g.origin.map(r4), rot: g.rotation.map(v => r4(v * RAD)), quads: [], glow: []});
        index[g.uuid] = bones.length - 1;
        return bones.length - 1;
    }
    Group.all.forEach(addBone);
    const shines = [];
    let faces = 0;
    Mesh.all.forEach(el => {
        const only = el.name.indexOf('luz') === 0;
        if (!(el.parent instanceof Group) || el.visibility === false && !only) {
            return;
        }
        const b = bones[addBone(el.parent)];
        const turn = new THREE.Euler(el.rotation[0] * RAD, el.rotation[1] * RAD, el.rotation[2] * RAD, 'ZYX');
        const glows = only || el.name.indexOf('gema') >= 0;
        for (const fk in el.faces) {
            const f = el.faces[fk];
            if (f.texture === null || f.texture === false) {
                continue;
            }
            const vs = f.getSortedVertices();
            if (vs.length < 3) {
                continue;
            }
            const q = [];
            const uvs = [];
            for (let i = 0; i < 4; i++) {
                const k = vs[Math.min(i, vs.length - 1)];
                const p = new THREE.Vector3(...el.vertices[k]).applyEuler(turn).add(new THREE.Vector3(...el.origin));
                const uv = f.uv[k] || [0, 0];
                uvs.push(uv);
                q.push(r4(p.x), r4(p.y), r4(p.z), r4(uv[0] / W), r4(uv[1] / H));
            }
            if (!only) {
                b.quads.push(q);
            }
            if (glows) {
                b.glow.push(q);
                shines.push(uvs);
            }
            faces++;
        }
    });
    fs.writeFileSync(OUT + 'mesh/seraph_wing.json', JSON.stringify({name: 'seraph_wing', texture: [W, H], bones: bones}));

    const source = Texture.all[0].canvas;
    fs.writeFileSync(OUT + 'textures/entity/seraph_wing.png', source.toDataURL('image/png').split(',')[1], 'base64');
    const pixels = source.getContext('2d').getImageData(0, 0, W, H).data;
    const canvas = document.createElement('canvas');
    canvas.width = W;
    canvas.height = H;
    const g = canvas.getContext('2d');
    const glow = g.createImageData(W, H);
    shines.forEach(uvs => {
        const xs = uvs.map(u => u[0]), ys = uvs.map(u => u[1]);
        for (let y = Math.max(0, Math.floor(Math.min(...ys))); y < Math.min(H, Math.ceil(Math.max(...ys))); y++) {
            for (let x = Math.max(0, Math.floor(Math.min(...xs))); x < Math.min(W, Math.ceil(Math.max(...xs))); x++) {
                const o = (y * W + x) * 4;
                for (let c = 0; c < 4; c++) {
                    glow.data[o + c] = pixels[o + c];
                }
            }
        }
    });
    g.putImageData(glow, 0, 0);
    fs.writeFileSync(OUT + 'textures/entity/seraph_wing_glow.png', canvas.toDataURL('image/png').split(',')[1], 'base64');

    const data = Codecs.project.compile();
    fs.writeFileSync(ROOT + 'blockbench/seraph_wing.bbmodel', data);
    fs.writeFileSync('F:/Mod/assets/AsaSerafim.bbmodel', data);
    Project.save_path = 'F:/Mod/assets/AsaSerafim.bbmodel';
    Project.saved = true;
    return JSON.stringify({faces: faces, bones: bones.length, glowQuads: shines.length,
        mesh: fs.statSync(OUT + 'mesh/seraph_wing.json').size});
})()
