// 1.92.0: builds the humpback whale in Blockbench ("modded entity") from what tools/whale_192_model.py worked out, with its
// animations, and saves it. Evaluate it whole inside Blockbench with a "modded_entity" project open. The swimming animation is the
// one the mod works out by itself (entity/WhaleSpine: whoever stands on her must move with it); here it is to be looked at.
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const fs = require('fs');
    const spec = JSON.parse(fs.readFileSync(ROOT + '/build/whale/humpback_whale.json', 'utf8'));
    Animation.all.slice().forEach(a => a.remove(false));
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.name = 'humpback_whale';
    Project.texture_width = spec.texture[0];
    Project.texture_height = spec.texture[1];
    const png = fs.readFileSync(ROOT + '/build/whale/humpback_whale.png').toString('base64');
    const texture = new Texture({name: 'humpback_whale.png'}).fromDataURL('data:image/png;base64,' + png).add(false);
    const groups = {};
    for (const [name, parent, origin, rotation] of spec.groups) {
        groups[name] = new Group({name, origin, rotation}).addTo(parent ? groups[parent] : undefined).init();
    }
    for (const b of spec.boxes) {
        new Cube({name: b.name, from: b.from, to: b.to, inflate: b.inflate, rotation: b.rotation, origin: b.origin, box_uv: true, uv_offset: b.uv})
            .addTo(groups[b.group]).init().applyTexture(texture, true);
    }
    // [bone, degrees, lag] as in WhaleSpine
    const wave = [['cabeca', 1.6, -0.7], ['traseiro', 4.0, 0.9], ['cauda', 8.0, 1.6], ['cauda_ponta', 9.0, 2.1], ['leque', 17.0, 2.8]];
    const animation = (name, length, tracks) => {
        const a = new Animation({name, length, loop: 'loop', snapping: 20}).add(false);
        for (const [bone, channel, keys] of tracks) {
            const animator = a.getBoneAnimator(groups[bone]);
            for (const [time, x, y, z] of keys) {
                animator.addKeyframe({channel, time, interpolation: 'catmullrom', data_points: [{x, y, z}]});
            }
        }
        return a;
    };
    const sine = (length, f) => Array.from({length: 9}, (_, i) => [length * i / 8, ...f(Math.PI * 2 * i / 8)]);
    const swim = (length, much) => wave.map(([bone, amp, lag]) => [bone, 'rotation', sine(length, t => [Math.sin(t - lag) * amp * much, 0, 0])]).concat([
        ['baleia', 'position', sine(length, t => [0, Math.sin(t) * 0.8 * much, 0])],
        ['nadadeira_E', 'rotation', sine(length, t => [0, Math.sin(t - 0.6) * 5 * much, Math.sin(t) * 9 * much])],
        ['nadadeira_D', 'rotation', sine(length, t => [0, -Math.sin(t - 0.6) * 5 * much, -Math.sin(t) * 9 * much])]]);
    animation('nadar', 4, swim(4, 1));
    animation('boiar', 6, swim(6, 0.35));
    animation('cantar', 4, [['mandibula', 'rotation', [[0, 0, 0, 0], [0.8, -5, 0, 0], [2, -7, 0, 0], [3, -4, 0, 0], [4, 0, 0, 0]]],
        ['cabeca', 'rotation', [[0, 0, 0, 0], [1.2, 4, 0, 0], [2.8, 3, 0, 0], [4, 0, 0, 0]]]]);
    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync(ROOT + '/blockbench/humpback_whale.bbmodel', content);
    fs.writeFileSync('F:/Mod/assets/BaleiaJubarte.bbmodel', content);
    return {cubes: Cube.all.length, animations: Animation.all.length};
})()
