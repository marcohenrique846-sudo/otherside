/*
 * 1.98.0: makes the older Mit in blocks in Blockbench, a Generic Model with her skeleton and her movements, from what
 * tools/mit_block/build.py wrote. Run inside Blockbench:
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mit_block/model.js', 'utf8'))
 * It makes everything anew (edits by hand are lost) and saves blockbench/mit_older.bbmodel and F:/Mod/assets/MitMaisVelha.bbmodel.
 * Then, in a call of its own, tools/mit_block/export.js takes her to the mod.
 */
(function () {
    'use strict';
    const fs = require('fs');
    const DIR = 'F:/Mod/otherside-template-1.21.1/build/mit_block/';
    const data = JSON.parse(fs.readFileSync(DIR + 'mit_older_model.json', 'utf8'));
    if (!Project || Format.id !== 'free' || Project.name !== 'MitMaisVelha') {
        const there = ModelProject.all.find(p => p.name === 'MitMaisVelha' && p.format.id === 'free');
        if (there) { there.select(); } else { newProject(Formats.free); Project.name = 'MitMaisVelha'; }
    }
    Modes.options.edit.select();
    Animation.all.slice().forEach(a => a.remove(false));
    Outliner.elements.slice().forEach(e => e.remove());
    Group.all.slice().forEach(g => g.remove(false));
    Texture.all.slice().forEach(t => t.remove(true));
    Project.texture_width = data.texture[0];
    Project.texture_height = data.texture[1];
    const tex = new Texture({name: 'mit_older.png'}).fromDataURL('data:image/png;base64,' + fs.readFileSync(DIR + 'mit_older.png', 'base64')).add(false);
    tex.render_sides = 'front';
    tex.updateMaterial && tex.updateMaterial();
    tex.uv_width = data.texture[0];
    tex.uv_height = data.texture[1];
    const groups = {};
    data.groups.forEach(g => {
        const it = new Group({name: g.name, origin: g.origin, rotation: g.rotation});
        it.addTo(g.parent ? groups[g.parent] : 'root').init();
        groups[g.name] = it;
    });
    data.parts.forEach(p => {
        const vertices = {};
        p.verts.forEach((v, i) => vertices['v' + i] = v.slice());
        const m = new Mesh({name: p.name, vertices: {}, origin: [0, 0, 0]});
        m.vertices = vertices;
        const faces = p.faces.map(f => {
            const uv = {};
            f.v.forEach((v, i) => uv['v' + v] = f.uv[i].slice());
            return new MeshFace(m, {vertices: f.v.map(v => 'v' + v), uv: uv, texture: tex.uuid});
        });
        m.addFaces(...faces);
        m.addTo(groups[p.group]).init();
    });
    Modes.options.animate.select();
    data.animations.forEach(a => {
        const it = new Animation({name: a.name, length: a.length, loop: a.loop, snapping: 20}).add(false);
        for (const g in a.tracks) {
            const animator = it.getBoneAnimator(groups[g]);
            for (const channel in a.tracks[g]) {
                a.tracks[g][channel].forEach(k => animator.addKeyframe({channel: channel, time: k[0], interpolation: g === 'palpebras' || g === 'boca' ? 'step' : 'catmullrom',
                    data_points: [{x: k[1][0], y: k[1][1], z: k[1][2]}]}));
            }
        }
    });
    Modes.options.edit.select();
    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync('F:/Mod/otherside-template-1.21.1/blockbench/mit_older.bbmodel', content);
    fs.writeFileSync('F:/Mod/assets/MitMaisVelha.bbmodel', content);
    return {meshes: Mesh.all.length, groups: Group.all.length, animations: Animation.all.length, size: content.length};
})()
