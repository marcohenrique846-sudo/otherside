// 1.95.0: builds in Blockbench a creature that tools/<name>_195_model.py worked out (build/<name>/<name>.json and its skins), with
// the animations of {animate}, and saves it. Used by ice_monster_195_model.js and dragon_195_model.js: they read this file first.
(name, animate) => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const fs = require('fs');
    const spec = JSON.parse(fs.readFileSync(`${ROOT}/build/${name}/${name}.json`, 'utf8'));
    Animation.all.slice().forEach(a => a.remove(false));
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.name = name;
    Project.texture_width = spec.texture[0];
    Project.texture_height = spec.texture[1];
    const textures = spec.skins.map(skin => new Texture({name: skin + '.png'})
        .fromDataURL('data:image/png;base64,' + fs.readFileSync(`${ROOT}/build/${name}/${skin}.png`).toString('base64')).add(false));
    const groups = {};
    for (const [bone, parent, origin, rotation] of spec.groups) {
        groups[bone] = new Group({name: bone, origin, rotation}).addTo(parent ? groups[parent] : undefined).init();
    }
    for (const b of spec.boxes) {
        new Cube({name: b.name, from: b.from, to: b.to, inflate: b.inflate, rotation: b.rotation, origin: b.origin, box_uv: true, uv_offset: b.uv})
            .addTo(groups[b.group]).init().applyTexture(textures[0], true);
    }
    // tracks: [bone, 'r' (degrees) or 'p' (units), [[time, x, y, z], ...]]; +x lifts what is before the pivot, swings a leg forwards
    const animation = (title, length, loop, tracks) => {
        const a = new Animation({name: title, length, loop: loop ? 'loop' : 'once', snapping: 20}).add(false);
        for (const [bone, channel, keys] of tracks) {
            if (!groups[bone]) {
                throw new Error('no bone ' + bone);
            }
            const animator = a.getBoneAnimator(groups[bone]);
            for (const [time, x, y, z] of keys) {
                animator.addKeyframe({channel: channel === 'r' ? 'rotation' : 'position', time, interpolation: 'catmullrom', data_points: [{x, y, z}]});
            }
        }
    };
    animate({
        animation,
        loopOf: (length, f, n = 8) => Array.from({length: n + 1}, (_, i) => [length * i / n, ...f((i % n) / n)]),
        wave: (t, at) => Math.sin(Math.PI * 2 * (t - at)),
        still: (length, x, y, z) => [[0, x, y, z], [length, x, y, z]]
    });
    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync(`${ROOT}/blockbench/${name}.bbmodel`, content);
    fs.writeFileSync(`F:/Mod/assets/${spec.title}.bbmodel`, content);
    return {cubes: Cube.all.length, animations: Animation.all.length};
}
