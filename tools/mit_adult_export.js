/*
 * 1.90.7: exports the older Mit (F:/Mod/assets/MitMaisVelha.bbmodel, open in Blockbench) to the mod, in the format the Little
 * Angel uses (tools/angel_export_174.js; read by client/model/BlockbenchMesh and MeshAnimation). Run inside Blockbench (the
 * MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mit_adult_export.js', 'utf8'))
 * Writes, under src/main/resources/assets/otherside: mesh/mit_older.json (bones with their rest, a T pose, quads, and "glow" quads: the
 * halo and the stars), mesh/mit_older_anim.json (every animation but the test of the joints, 20 frames a second) and
 * textures/entity/mit_older.png (half the size of the one in Blockbench).
 * Her sheets have one side each (the inside is a sheet of its own): draw her with a render type that culls and cuts out
 * (RenderType.entityCutout). A finger closes by its Z turn alone: <finger>_D and <finger>_ponta_D toward -Z, those of _E
 * toward +Z; 0 is the open hand. "palpebras" and "boca" come forward by 0.52 pixel to show closed eyes and an open mouth.
 * Edits made by hand in Blockbench go into the game by running this alone. Answers with how far a posed corner is from where
 * Blockbench shows it (it should be about 0).
 */
(function () {
    'use strict';
    const fs = require('fs');
    const OUT = 'F:/Mod/otherside-template-1.21.1/src/main/resources/assets/otherside/';
    const SKIP = ['testar_articulacoes'];
    const SIDE = 2048;
    const RAD = Math.PI / 180;
    if (!Project || !Group.all.some(g => g.name === 'indicador_ponta_D')) {
        throw new Error('open MitMaisVelha first');
    }
    const r4 = x => Math.round(x * 10000) / 10000 || 0;
    const r5 = x => Math.round(x * 100000) / 100000 || 0;
    const W = Project.texture_width, H = Project.texture_height;

    // ------------------------------------------------------------------ the mesh

    const bones = [], index = {}, groups = [];

    function addBone(g) {
        if (index[g.uuid] !== undefined) {
            return index[g.uuid];
        }
        const parent = g.parent instanceof Group ? addBone(g.parent) : -1;
        bones.push({name: g.name, parent: parent, pivot: g.origin.map(r4), rot: g.rotation.map(v => r5(v * RAD)), quads: [], glow: []});
        groups.push(g);
        index[g.uuid] = bones.length - 1;
        return bones.length - 1;
    }

    Group.all.forEach(addBone);
    const watched = [];
    let faces = 0;
    Mesh.all.forEach(el => {
        if (el.visibility === false || !(el.parent instanceof Group)) {
            return;
        }
        const at = addBone(el.parent), b = bones[at];
        const turn = new THREE.Euler(el.rotation[0] * RAD, el.rotation[1] * RAD, el.rotation[2] * RAD, 'ZYX');
        const glows = el.parent.name === 'halo' || el.parent.name === 'estrelas';
        let first = true;
        for (const fk in el.faces) {
            const f = el.faces[fk];
            const vs = f.getSortedVertices();
            if (f.texture === null || f.texture === false || vs.length < 3) {
                continue;
            }
            const q = [];
            for (let i = 0; i < 4; i++) {
                const k = vs[Math.min(i, vs.length - 1)];
                const p = new THREE.Vector3(...el.vertices[k]).applyEuler(turn).add(new THREE.Vector3(...el.origin));
                const uv = f.uv[k] || [0, 0];
                q.push(r4(p.x), r4(p.y), r4(p.z), r5(uv[0] / W), r5(uv[1] / H));
                if (first) {
                    watched.push({el: el, v: el.vertices[k].slice(), bone: at, p: p});
                    first = false;
                }
            }
            b.quads.push(q);
            if (glows) {
                b.glow.push(q);
            }
            faces++;
        }
    });
    fs.writeFileSync(OUT + 'mesh/mit_older.json', JSON.stringify({name: 'mit_older', texture: [SIDE, SIDE], bones: bones}));

    // ------------------------------------------------------------------ the texture, half the size

    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = SIDE;
    const g = canvas.getContext('2d');
    g.imageSmoothingEnabled = true;
    g.imageSmoothingQuality = 'high';
    g.drawImage(Texture.all[0].canvas, 0, 0, SIDE, SIDE);
    const data = g.getImageData(0, 0, SIDE, SIDE);
    for (let i = 3; i < data.data.length; i += 4) {
        data.data[i] = data.data[i] >= 128 ? 255 : 0;
    }
    g.putImageData(data, 0, 0);
    fs.writeFileSync(OUT + 'textures/entity/mit_older.png', canvas.toDataURL('image/png').split(',')[1], 'base64');

    // ------------------------------------------------------------------ the animations, baked

    /** The bones' matrices as BlockbenchMesh.matrices makes them. */
    function matrices(turns, moves) {
        const out = [];
        bones.forEach((b, i) => {
            const m = b.parent >= 0 ? out[b.parent].clone() : new THREE.Matrix4();
            const t = turns[b.name] || [0, 0, 0], v = moves[b.name] || [0, 0, 0], p = b.pivot;
            m.multiply(new THREE.Matrix4().makeTranslation(v[0] + p[0], v[1] + p[1], v[2] + p[2]));
            m.multiply(new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(b.rot[0] + t[0], b.rot[1] + t[1], b.rot[2] + t[2], 'ZYX')));
            m.multiply(new THREE.Matrix4().makeTranslation(-p[0], -p[1], -p[2]));
            out.push(m);
        });
        return out;
    }

    Modes.options.animate.select();
    const out = {fps: 20, animations: {}};
    let worst = 0;
    for (const anim of Animation.all.filter(a => !SKIP.includes(a.name))) {
        const frames = Math.round(anim.length * 20) + 1;
        const moved = Object.keys(anim.animators).map(k => anim.animators[k]).filter(a => a instanceof BoneAnimator && a.keyframes.length > 0)
            .map(a => a.getGroup()).filter(x => x);
        const baked = {};
        moved.forEach(x => baked[x.name] = {rot: [], pos: []});
        Animation.all.forEach(a => a.playing = false);
        anim.select();
        anim.playing = true;
        for (let f = 0; f < frames; f++) {
            Timeline.setTime(f / 20);
            Animator.preview();
            const turns = {}, moves = {};
            for (const x of moved) {
                const p = x.parent instanceof Group ? x.parent.origin : [0, 0, 0];
                const r = x.mesh.rotation, m = x.mesh.position;
                turns[x.name] = [r5(r.x - x.rotation[0] * RAD), r5(r.y - x.rotation[1] * RAD), r5(r.z - x.rotation[2] * RAD)];
                moves[x.name] = [r4(m.x - (x.origin[0] - p[0])), r4(m.y - (x.origin[1] - p[1])), r4(m.z - (x.origin[2] - p[2]))];
                baked[x.name].rot.push(...turns[x.name]);
                baked[x.name].pos.push(...moves[x.name]);
            }
            if (f % 7 === 0) {
                Canvas.scene.updateMatrixWorld(true);
                const mats = matrices(turns, moves);
                for (const w of watched) {
                    const seen = new THREE.Vector3(...w.v).applyMatrix4(w.el.mesh.matrixWorld);
                    worst = Math.max(worst, seen.distanceTo(w.p.clone().applyMatrix4(mats[w.bone])));
                }
            }
        }
        anim.playing = false;
        const still = list => list.every(v => Math.abs(v) < 0.0005);
        for (const n in baked) {
            if (still(baked[n].pos)) {
                delete baked[n].pos;
                if (still(baked[n].rot)) {
                    delete baked[n];
                }
            }
        }
        out.animations[anim.name] = {frames: frames, loop: anim.loop === 'loop', bones: baked};
    }
    Timeline.setTime(0);
    Animator.preview();
    Modes.options.edit.select();
    Canvas.updateAll();
    fs.writeFileSync(OUT + 'mesh/mit_older_anim.json', JSON.stringify(out));
    const size = f => Math.round(fs.statSync(OUT + f).size / 1024) + ' kB';
    return JSON.stringify({faces: faces, bones: bones.length, off: worst, mesh: size('mesh/mit_older.json'), anim: size('mesh/mit_older_anim.json'), texture: size('textures/entity/mit_older.png'),
        animations: Object.keys(out.animations).map(k => k + ':' + out.animations[k].frames + ':' + Object.keys(out.animations[k].bones).length)});
})()
