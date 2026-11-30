/*
 * 1.74.0: exports the armoured angel (F:/Mod/assets/AnjoDeArmadura.bbmodel, open in Blockbench) to the mod: it is the
 * Little Angel in the game. Run inside Blockbench (the MCP's risky_eval), after tools/angel_animations_174.js if the
 * animations are to be remade:
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/angel_export_174.js', 'utf8'))
 * Writes, under src/main/resources/assets/otherside:
 *   mesh/angel.json        {name, texture, bones: [{name, parent, pivot, rot (rest turn, radians, Z then Y then X),
 *                          quads: [[x,y,z,u,v] x 4], glow: [...]}]}: positions in the bind space (every turn undone; the
 *                          bones' rest turns pose it), y up, the face looking to -Z; UVs 0..1; a triangle repeats its last
 *                          corner. "glow" are the quads that also shine: the stones, the halo and the blade (its runes).
 *   mesh/angel_anim.json   {fps, animations: {name: {frames, loop, bones: {bone: {rot (radians), pos}}}}}: each animation
 *                          alone, 20 frames a second, as turns and moves from rest (read from what Blockbench shows).
 *   textures/entity/angel.png and angel_glow.png (only what shines, the rest empty).
 * Edits made by hand in Blockbench go into the game by running this alone.
 */
(function () {
    'use strict';
    const fs = require('fs');
    const OUT = 'F:/Mod/otherside-template-1.21.1/src/main/resources/assets/otherside/';
    const SKIP = ['testar_articulacoes'];
    const RAD = Math.PI / 180;
    if (!Project || Project.name !== 'AnjoDeArmadura') {
        throw new Error('open AnjoDeArmadura first');
    }
    const r4 = x => Math.round(x * 10000) / 10000;
    const W = Project.texture_width, H = Project.texture_height;

    // ------------------------------------------------------------------ the mesh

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
        if (el.visibility === false || !(el.parent instanceof Group)) {
            return;
        }
        const b = bones[addBone(el.parent)];
        const turn = new THREE.Euler(el.rotation[0] * RAD, el.rotation[1] * RAD, el.rotation[2] * RAD, 'ZYX');
        const glows = el.name.indexOf('gema') >= 0 || el.parent.name.startsWith('aureola') || el.name === 'lamina';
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
            b.quads.push(q);
            if (glows) {
                b.glow.push(q);
                shines.push({uvs: uvs, runes: el.name === 'lamina'});
            }
            faces++;
        }
    });
    fs.writeFileSync(OUT + 'mesh/angel.json', JSON.stringify({name: 'angel', texture: [W, H], bones: bones}));

    // ------------------------------------------------------------------ the textures

    const source = Texture.all[0].canvas;
    fs.writeFileSync(OUT + 'textures/entity/angel.png', source.toDataURL('image/png').split(',')[1], 'base64');
    const pixels = source.getContext('2d').getImageData(0, 0, W, H).data;
    const canvas = document.createElement('canvas');
    canvas.width = W;
    canvas.height = H;
    const g = canvas.getContext('2d');
    const glow = g.createImageData(W, H);
    let lit = 0;
    shines.forEach(s => {
        const xs = s.uvs.map(u => u[0]), ys = s.uvs.map(u => u[1]);
        for (let y = Math.max(0, Math.floor(Math.min(...ys))); y < Math.min(H, Math.ceil(Math.max(...ys))); y++) {
            for (let x = Math.max(0, Math.floor(Math.min(...xs))); x < Math.min(W, Math.ceil(Math.max(...xs))); x++) {
                const o = (y * W + x) * 4;
                const r = pixels[o], gr = pixels[o + 1], b = pixels[o + 2];
                // on the blade only the cold runes burn; a stone or the halo glows whole
                if (pixels[o + 3] === 0 || glow.data[o + 3] !== 0 || s.runes && !(b > 170 && gr > 150 && r < 185)) {
                    continue;
                }
                glow.data[o] = r;
                glow.data[o + 1] = gr;
                glow.data[o + 2] = b;
                glow.data[o + 3] = 255;
                lit++;
            }
        }
    });
    g.putImageData(glow, 0, 0);
    fs.writeFileSync(OUT + 'textures/entity/angel_glow.png', canvas.toDataURL('image/png').split(',')[1], 'base64');

    // ------------------------------------------------------------------ the animations, baked

    Modes.options.animate.select();
    const out = {fps: 20, animations: {}};
    const all = Animation.all.filter(a => !SKIP.includes(a.name));
    for (const anim of all) {
        const frames = Math.round(anim.length * 20) + 1;
        const moved = Object.keys(anim.animators).map(k => anim.animators[k]).filter(a => a instanceof BoneAnimator && a.keyframes.length > 0)
            .map(a => a.getGroup()).filter(x => x);
        const data = {};
        moved.forEach(x => data[x.name] = {rot: [], pos: []});
        Animation.all.forEach(a => a.playing = false);
        anim.select();
        anim.playing = true;
        for (let f = 0; f < frames; f++) {
            Timeline.setTime(f / 20);
            Animator.preview();
            for (const x of moved) {
                const p = x.parent instanceof Group ? x.parent.origin : [0, 0, 0];
                const r = x.mesh.rotation;
                data[x.name].rot.push(r4(r.x - x.rotation[0] * RAD), r4(r.y - x.rotation[1] * RAD), r4(r.z - x.rotation[2] * RAD));
                const m = x.mesh.position;
                data[x.name].pos.push(r4(m.x - (x.origin[0] - p[0])), r4(m.y - (x.origin[1] - p[1])), r4(m.z - (x.origin[2] - p[2])));
            }
        }
        anim.playing = false;
        for (const n in data) {
            const still = list => list.every(v => Math.abs(v) < 0.0005);
            if (still(data[n].pos)) {
                delete data[n].pos;
                if (still(data[n].rot)) {
                    delete data[n];
                }
            }
        }
        out.animations[anim.name] = {frames: frames, loop: anim.loop === 'loop', bones: data};
    }
    Timeline.setTime(0);
    Animator.preview();
    Modes.options.edit.select();
    Canvas.updateAll();
    fs.writeFileSync(OUT + 'mesh/angel_anim.json', JSON.stringify(out));
    return JSON.stringify({faces: faces, bones: bones.length, glowQuads: shines.length, litPixels: lit,
        mesh: fs.statSync(OUT + 'mesh/angel.json').size, anim: fs.statSync(OUT + 'mesh/angel_anim.json').size,
        animations: Object.keys(out.animations).map(k => k + ':' + out.animations[k].frames + ':' + Object.keys(out.animations[k].bones).length)});
})()
