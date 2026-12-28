/*
 * 1.98.0: makes the Dune Guardian in Blockbench as a Generic Model (free meshes) from what tools/dune_guardian/build.py wrote.
 * Run inside Blockbench: eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/dune_guardian/model.js', 'utf8'))
 * It makes everything anew (edits by hand are lost).
 */
(function () {
    'use strict';
    const fs = require('fs');
    const DIR = 'F:/Mod/otherside-template-1.21.1/build/dune_guardian/';
    const data = JSON.parse(fs.readFileSync(DIR + 'dune_guardian.json', 'utf8'));
    if (!Project || Format.id !== 'free' || Project.name !== 'DuneGuardian') {
        const there = ModelProject.all.find(p => p.name === 'DuneGuardian' && p.format.id === 'free');
        if (there) { there.select(); } else { newProject(Formats.free); Project.name = 'DuneGuardian'; }
    }
    Modes.options.edit.select();
    Animation.all.slice().forEach(a => a.remove(false));
    Outliner.elements.slice().forEach(e => e.remove());
    Group.all.slice().forEach(g => g.remove(false));
    Texture.all.slice().forEach(t => t.remove(true));
    Project.texture_width = data.texture[0];
    Project.texture_height = data.texture[1];
    const tex = new Texture({name: 'dune_guardian.png'}).fromDataURL('data:image/png;base64,' + fs.readFileSync(DIR + 'dune_guardian.png', 'base64')).add(false);
    tex.render_sides = 'front'; // as the game draws her
    tex.updateMaterial && tex.updateMaterial();
    tex.uv_width = data.texture[0];
    tex.uv_height = data.texture[1];
    const groups = {};
    data.groups.forEach(g => {
        const it = new Group({name: g.name, origin: g.origin});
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
    Canvas.updateAll();
    return {meshes: Mesh.all.length, groups: Group.all.length};
})()
