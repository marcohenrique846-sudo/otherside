/*
 * 1.98.0: takes the Dune Guardian open in Blockbench (F:/Mod/assets/GuardiaoDasDunas.bbmodel or blockbench/dune_guardian.bbmodel) to
 * the mod, edits by hand and all:
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/dune_guardian/export.js', 'utf8'))
 * Writes mesh/dune_guardian.json and mesh/dune_guardian_anim.json (see client/model/BlockbenchMesh and MeshAnimation). The textures
 * are written by build.py; if the texture was painted by hand in Blockbench, pass it on with window.__guardianTexture = true.
 */
(function () {
    'use strict';
    const fs = require('fs');
    const OUT = 'F:/Mod/otherside-template-1.21.1/src/main/resources/assets/otherside/';
    if (!Project || Project.name !== 'DuneGuardian') {
        throw new Error('open the Dune Guardian first');
    }
    const RAD = Math.PI / 180, r3 = x => Math.round(x * 1000) / 1000, r5 = x => Math.round(x * 100000) / 100000, r4 = x => Math.round(x * 10000) / 10000;
    const W = Project.texture_width, H = Project.texture_height;
    Modes.options.edit.select();
    const bones = [], index = {};
    function add(g) {
        if (index[g.uuid] === undefined) {
            const parent = g.parent instanceof Group ? add(g.parent) : -1;
            index[g.uuid] = bones.push({name: g.name, parent: parent, pivot: g.origin.map(r3), rot: g.rotation.map(v => r4(v * RAD)), quads: [], glow: []}) - 1;
        }
        return index[g.uuid];
    }
    Group.all.forEach(add);
    const SHINES = /^(iris|joia|faixa_.1|dedo_|unha_|teia|escaravelho|coroa|pingente|joelho|grevas|tira|lamina|cinto2|bracadeira|colar[13])/;
    let faces = 0, lit = 0;
    Mesh.all.forEach(el => {
        if (el.visibility === false || !(el.parent instanceof Group)) {
            return;
        }
        const b = bones[add(el.parent)];
        const turn = new THREE.Euler(el.rotation[0] * RAD, el.rotation[1] * RAD, el.rotation[2] * RAD, 'ZYX');
        for (const fk in el.faces) {
            const f = el.faces[fk], vs = f.getSortedVertices();
            if (!f.texture || vs.length < 3) {
                continue;
            }
            const q = [];
            for (let i = 0; i < 4; i++) {
                const k = vs[Math.min(i, vs.length - 1)];
                const p = new THREE.Vector3(...el.vertices[k]).applyEuler(turn).add(new THREE.Vector3(...el.origin));
                q.push(r3(p.x), r3(p.y), r3(p.z), r5(f.uv[k][0] / W), r5(f.uv[k][1] / H));
            }
            b.quads.push(q);
            faces++;
            if (SHINES.test(el.name) && !el.name.endsWith('_avesso')) {
                b.glow.push(q);
                lit++;
            }
        }
    });
    fs.writeFileSync(OUT + 'mesh/dune_guardian.json', JSON.stringify({name: 'dune_guardian', texture: [W, H], bones: bones}));
    if (window.__guardianTexture) {
        fs.writeFileSync(OUT + 'textures/entity/dune_guardian.png', Texture.all[0].canvas.toDataURL('image/png').split(',')[1], 'base64');
    }

    Modes.options.animate.select();
    const out = {fps: 20, animations: {}};
    for (const anim of Animation.all) {
        const frames = Math.round(anim.length * 20) + 1;
        const moved = Object.values(anim.animators).filter(a => a instanceof BoneAnimator && a.keyframes.length > 0).map(a => a.getGroup()).filter(x => x);
        const data = {};
        moved.forEach(x => data[x.name] = {rot: [], pos: []});
        Animation.all.forEach(a => a.playing = false);
        anim.select();
        anim.playing = true;
        for (let f = 0; f < frames; f++) {
            Timeline.setTime(f / 20);
            Animator.preview();
            for (const x of moved) {
                const p = x.parent instanceof Group ? x.parent.origin : [0, 0, 0], r = x.mesh.rotation, m = x.mesh.position;
                data[x.name].rot.push(r4(r.x - x.rotation[0] * RAD), r4(r.y - x.rotation[1] * RAD), r4(r.z - x.rotation[2] * RAD));
                data[x.name].pos.push(r3(m.x - (x.origin[0] - p[0])), r3(m.y - (x.origin[1] - p[1])), r3(m.z - (x.origin[2] - p[2])));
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
    fs.writeFileSync(OUT + 'mesh/dune_guardian_anim.json', JSON.stringify(out));
    return {faces: faces, glow: lit, bones: bones.length, mesh: fs.statSync(OUT + 'mesh/dune_guardian.json').size, anim: fs.statSync(OUT + 'mesh/dune_guardian_anim.json').size,
        animations: Object.keys(out.animations).map(k => k + ':' + (out.animations[k].frames - 1)).join(' ')};
})()
