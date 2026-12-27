// 1.93.0: builds the tiger in Blockbench ("modded entity") from what tools/tiger_193_model.py worked out, with its animations,
// and saves it. Evaluate it whole inside Blockbench with a "modded_entity" project open.
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    const fs = require('fs');
    const spec = JSON.parse(fs.readFileSync(ROOT + '/build/tiger/tiger.json', 'utf8'));
    Animation.all.slice().forEach(a => a.remove(false));
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.name = 'tiger';
    Project.texture_width = spec.texture[0];
    Project.texture_height = spec.texture[1];
    const png = fs.readFileSync(ROOT + '/build/tiger/tiger.png').toString('base64');
    const texture = new Texture({name: 'tiger.png'}).fromDataURL('data:image/png;base64,' + png).add(false);
    const groups = {};
    for (const [name, parent, origin, rotation] of spec.groups) {
        groups[name] = new Group({name, origin, rotation}).addTo(parent ? groups[parent] : undefined).init();
    }
    for (const b of spec.boxes) {
        new Cube({name: b.name, from: b.from, to: b.to, inflate: b.inflate, rotation: b.rotation, origin: b.origin, box_uv: true, uv_offset: b.uv})
            .addTo(groups[b.group]).init().applyTexture(texture, true);
    }

    // tracks: [bone, 'r' (degrees) or 'p' (units), [[time, x, y, z], ...]]; +x lowers what is behind the pivot and lifts what is before it
    const animation = (name, length, loop, tracks) => {
        const a = new Animation({name, length, loop: loop ? 'loop' : 'once', snapping: 20}).add(false);
        for (const [bone, channel, keys] of tracks) {
            const animator = a.getBoneAnimator(groups[bone]);
            for (const [time, x, y, z] of keys) {
                animator.addKeyframe({channel: channel === 'r' ? 'rotation' : 'position', time, interpolation: 'catmullrom', data_points: [{x, y, z}]});
            }
        }
    };
    const loopOf = (length, f, n = 8) => Array.from({length: n + 1}, (_, i) => [length * i / n, ...f((i % n) / n)]);
    const wave = (t, at) => Math.sin(Math.PI * 2 * (t - at));

    // a leg over one stride: on the ground it goes evenly back, then it is lifted, folded and set down ahead. Positive x swings a leg
    // forwards (its foot is below the pivot)
    const stride = (t, reach, fold, stance) => {
        t = ((t % 1) + 1) % 1;
        if (t < stance) {
            return [reach * (1 - 2 * t / stance), 0];
        }
        const u = (t - stance) / (1 - stance);
        const s = u * u * (3 - 2 * u);
        return [reach * (2 * s - 1), fold * Math.sin(Math.PI * Math.pow(u, 0.8))];
    };
    const gait = (length, phases, reach, fold, stance, n) => {
        const out = [];
        for (const [leg, phase] of Object.entries(phases)) {
            const fore = leg.startsWith('frente');
            out.push([leg, 'r', loopOf(length, t => [stride(t + phase, reach, fold, stance)[0] + (fore ? 0 : 0), 0, 0], n)]);
            // (the front knee folds the foot back, the hock lifts it behind)
            out.push([leg + '_baixo', 'r', loopOf(length, t => [-stride(t + phase, reach, fold, stance)[1] * (fore ? 1 : 0.8), 0, 0], n)]);
            out.push([leg + '_pata', 'r', loopOf(length, t => {
                const [swing, bend] = stride(t + phase, reach, fold, stance);
                return [bend ? -bend * 0.35 : -swing * 0.8, 0, 0];
            }, n)]);
        }
        return out;
    };
    const tail = (length, amp, lift = 0) => [1, 2, 3, 4, 5].map(i => ['cauda_' + i, 'r',
        loopOf(length, t => [i === 1 ? lift : lift * 0.3, amp * (0.5 + i * 0.22) * wave(t, i * 0.13), 0])]);

    // a prowl: the shoulders roll, the head stays low and level, each hind foot lands as the front one of its side leaves
    animation('andar', 1.2, true, [
        ...gait(1.2, {frente_E: 0, tras_E: 0.25, frente_D: 0.5, tras_D: 0.75}, 24, 42, 0.62, 12),
        ['corpo', 'p', loopOf(1.2, t => [0, 0.35 * wave(2 * t, 0.1), 0])],
        ['peito', 'r', loopOf(1.2, t => [0, 2.5 * wave(t, 0.2), 2.2 * wave(t, 0)])],
        ['quadril', 'r', loopOf(1.2, t => [0, -3 * wave(t, 0.2), -2.4 * wave(t, 0.25)])],
        ['pescoco', 'r', loopOf(1.2, t => [-7 + 1.6 * wave(2 * t, 0.2), -1.5 * wave(t, 0.2), 0])],
        ['cabeca', 'r', loopOf(1.2, t => [5 - 1.4 * wave(2 * t, 0.3), -1 * wave(t, 0.2), -1.5 * wave(t, 0)])],
        ...tail(1.2, 7)]);
    // a gallop: the back bends and stretches, both hind legs drive and both front ones reach
    animation('correr', 0.6, true, [
        ...gait(0.6, {frente_E: 0.08, frente_D: 0, tras_E: 0.5, tras_D: 0.58}, 46, 62, 0.42, 12),
        ['corpo', 'p', loopOf(0.6, t => [0, 1.8 * wave(t, 0.55), 0])],
        ['corpo', 'r', loopOf(0.6, t => [5 * wave(t, 0.35), 0, 0])],
        ['peito', 'r', loopOf(0.6, t => [7 * wave(t, 0.6), 0, 0])],
        ['quadril', 'r', loopOf(0.6, t => [-11 * wave(t, 0.62), 0, 0])],
        ['pescoco', 'r', loopOf(0.6, t => [-6 - 7 * wave(t, 0.45), 0, 0])],
        ['cabeca', 'r', loopOf(0.6, t => [6 - 4 * wave(t, 0.45), 0, 0])],
        ['orelha_E', 'r', [[0, -28, 0, 0], [0.6, -28, 0, 0]]], ['orelha_D', 'r', [[0, -28, 0, 0], [0.6, -28, 0, 0]]],
        ...[1, 2, 3, 4, 5].map(i => ['cauda_' + i, 'r', loopOf(0.6, t => [(i === 1 ? -44 : i > 3 ? 14 : -2) + (4 + 2 * i) * wave(t, 0.3 + i * 0.1), 0, 0])])]);
    // standing: it breathes, the tip of the tail flicks, an ear twitches, now and then it looks aside
    animation('parado', 6, true, [
        ['corpo', 'p', loopOf(6, t => [0, 0.22 * wave(3 * t, 0), 0], 24)],
        ['peito', 'r', loopOf(6, t => [0.7 * wave(3 * t, 0.1), 0, 0], 24)],
        ['pescoco', 'r', [[0, 0, 0, 0], [1.2, 1, 0, 0], [2.0, 0, 9, 0], [3.2, 0, 10, 0], [3.9, -1, 0, 0], [4.6, 0, -5, 0], [5.4, 1, -4, 0], [6, 0, 0, 0]]],
        ['cabeca', 'r', [[0, 0, 0, 0], [1.1, -2, 0, 0], [1.8, -3, 12, 2], [3.2, 0, 13, 2], [3.8, -2, -2, 0], [4.6, 0, -7, -2], [5.4, 0, -6, -1], [6, 0, 0, 0]]],
        ['orelha_E', 'r', [[0, 0, 0, 0], [2.4, 0, 0, 0], [2.5, -10, 24, 0], [2.65, 2, -6, 0], [2.8, 0, 0, 0], [6, 0, 0, 0]]],
        ['orelha_D', 'r', [[0, 0, 0, 0], [4.7, 0, 0, 0], [4.8, -10, -24, 0], [4.95, 2, 6, 0], [5.1, 0, 0, 0], [6, 0, 0, 0]]],
        ...[1, 2, 3, 4, 5].map(i => ['cauda_' + i, 'r', loopOf(6, t => [i === 5 ? 9 * wave(4 * t, 0.2) : 0, (2 + 2.6 * i) * wave(2 * t, i * 0.09), 0], 24)])]);
    // creeping up: low between its shoulders, the head level, the tail stretched out
    animation('espreitar', 1.6, true, [
        ...gait(1.6, {frente_E: 0, tras_E: 0.25, frente_D: 0.5, tras_D: 0.75}, 20, 40, 0.68, 12).map(([b, c, k]) =>
            [b, c, k.map(([t, x, y, z]) => [t, x + (b.endsWith('_baixo') ? (b.startsWith('frente') ? -46 : -34) : b.endsWith('_pata') ? (b.startsWith('frente') ? 20 : 16) : b.startsWith('frente') ? 26 : 18), y, z])]),
        ['corpo', 'p', loopOf(1.6, t => [0, -4.4 + 0.25 * wave(2 * t, 0), 0])],
        ['peito', 'r', loopOf(1.6, t => [0, 2 * wave(t, 0.2), 3 * wave(t, 0)])],
        ['pescoco', 'r', loopOf(1.6, t => [-20 + wave(2 * t, 0.2), 0, 0])],
        ['cabeca', 'r', loopOf(1.6, t => [19 - wave(2 * t, 0.2), 0, 0])],
        ['orelha_E', 'r', [[0, -14, 10, 0], [1.6, -14, 10, 0]]], ['orelha_D', 'r', [[0, -14, -10, 0], [1.6, -14, -10, 0]]],
        ...[1, 2, 3, 4, 5].map(i => ['cauda_' + i, 'r', loopOf(1.6, t => [i === 1 ? -34 : i === 4 ? 12 : i === 5 ? 10 : 0, (i === 5 ? 22 : 1.5 * i) * wave(2 * t, i * 0.1), 0])])]);
    // the roar: the head goes down and back as it draws breath, then out and up, the jaw wide, shaking; it sinks slowly
    const shake = Array.from({length: 7}, (_, i) => [0.75 + i * 0.12, 15 + (i % 2 ? 2 : -2), (i % 2 ? 2.5 : -2.5), 0]);
    animation('rugir', 2.0, false, [
        ['peito', 'r', [[0, 0, 0, 0], [0.4, -5, 0, 0], [0.7, 6, 0, 0], [1.5, 5, 0, 0], [2, 0, 0, 0]]],
        ['pescoco', 'r', [[0, 0, 0, 0], [0.4, -17, 0, 0], [0.68, 11, 0, 0], [1.5, 8, 0, 0], [2, 0, 0, 0]]],
        ['cabeca', 'r', [[0, 0, 0, 0], [0.4, -8, 0, 0], [0.63, 17, 0, 0], ...shake, [1.72, 4, 0, 0], [2, 0, 0, 0]]],
        ['mandibula', 'r', [[0, 0, 0, 0], [0.35, -5, 0, 0], [0.5, -10, 0, 0], [0.66, -48, 0, 0], [1.0, -42, 0, 0], [1.4, -44, 0, 0], [1.65, -18, 0, 0], [1.85, 1, 0, 0], [2, 0, 0, 0]]],
        ['orelha_E', 'r', [[0, 0, 0, 0], [0.45, -20, 0, 0], [0.7, -46, 14, 0], [1.5, -42, 14, 0], [2, 0, 0, 0]]],
        ['orelha_D', 'r', [[0, 0, 0, 0], [0.5, -20, 0, 0], [0.74, -46, -14, 0], [1.5, -42, -14, 0], [2, 0, 0, 0]]],
        ['cauda_1', 'r', [[0, 0, 0, 0], [0.7, -24, 8, 0], [1.4, -20, -8, 0], [2, 0, 0, 0]]],
        ['cauda_3', 'r', [[0, 0, 0, 0], [0.8, 0, 16, 0], [1.3, 0, -16, 0], [2, 0, 0, 0]]],
        ['cauda_5', 'r', [[0, 0, 0, 0], [0.6, 0, 26, 0], [1.0, 0, -26, 0], [1.4, 0, 24, 0], [2, 0, 0, 0]]]]);
    // the swipe of a paw: weight back, the paw high and out, then down and across; the head strikes with it, jaws open
    animation('atacar', 0.7, false, [
        ['corpo', 'p', [[0, 0, 0, 0], [0.15, 0, -0.8, 1.6], [0.3, 0, 0.8, -3], [0.7, 0, 0, 0]]],
        ['peito', 'r', [[0, 0, 0, 0], [0.15, 9, -10, -5], [0.3, -3, 12, 6], [0.45, -2, 7, 3], [0.7, 0, 0, 0]]],
        ['pescoco', 'r', [[0, 0, 0, 0], [0.15, 8, 0, 0], [0.3, -14, 0, 0], [0.45, -8, 0, 0], [0.7, 0, 0, 0]]],
        ['cabeca', 'r', [[0, 0, 0, 0], [0.15, 10, 0, 0], [0.3, 6, 0, 8], [0.45, 4, 0, 4], [0.7, 0, 0, 0]]],
        ['mandibula', 'r', [[0, 0, 0, 0], [0.18, -44, 0, 0], [0.32, -36, 0, 0], [0.42, -4, 0, 0], [0.7, 0, 0, 0]]],
        ['orelha_E', 'r', [[0, 0, 0, 0], [0.12, -44, 0, 0], [0.45, -40, 0, 0], [0.7, 0, 0, 0]]],
        ['orelha_D', 'r', [[0, 0, 0, 0], [0.12, -44, 0, 0], [0.45, -40, 0, 0], [0.7, 0, 0, 0]]],
        ['frente_D', 'r', [[0, 0, 0, 0], [0.16, 74, 0, 24], [0.3, 40, 0, -20], [0.45, 14, 0, -8], [0.7, 0, 0, 0]]],
        ['frente_D_baixo', 'r', [[0, 0, 0, 0], [0.16, -46, 0, 0], [0.3, -6, 0, 0], [0.45, -14, 0, 0], [0.7, 0, 0, 0]]],
        ['frente_D_pata', 'r', [[0, 0, 0, 0], [0.16, 34, 0, 0], [0.3, -24, 0, 0], [0.7, 0, 0, 0]]],
        ['cauda_1', 'r', [[0, 0, 0, 0], [0.2, -22, -14, 0], [0.4, -14, 14, 0], [0.7, 0, 0, 0]]],
        ['cauda_4', 'r', [[0, 0, 0, 0], [0.28, 0, -22, 0], [0.48, 0, 22, 0], [0.7, 0, 0, 0]]]]);
    // in the air of a pounce (held as long as it is up): stretched out, claws first
    animation('saltar', 0.4, true, [
        ['corpo', 'r', [[0, 10, 0, 0], [0.4, 10, 0, 0]]],
        ['pescoco', 'r', [[0, -8, 0, 0], [0.4, -8, 0, 0]]],
        ['cabeca', 'r', [[0, 2, 0, 0], [0.4, 2, 0, 0]]],
        ['mandibula', 'r', [[0, -40, 0, 0], [0.2, -36, 0, 0], [0.4, -40, 0, 0]]],
        ['orelha_E', 'r', [[0, -44, 0, 0], [0.4, -44, 0, 0]]], ['orelha_D', 'r', [[0, -44, 0, 0], [0.4, -44, 0, 0]]],
        ['frente_E', 'r', [[0, 66, 0, -5], [0.4, 66, 0, -5]]], ['frente_D', 'r', [[0, 58, 0, 5], [0.4, 58, 0, 5]]],
        ['frente_E_baixo', 'r', [[0, -14, 0, 0], [0.4, -14, 0, 0]]], ['frente_D_baixo', 'r', [[0, -22, 0, 0], [0.4, -22, 0, 0]]],
        ['frente_E_pata', 'r', [[0, 26, 0, 0], [0.4, 26, 0, 0]]], ['frente_D_pata', 'r', [[0, 26, 0, 0], [0.4, 26, 0, 0]]],
        ['tras_E', 'r', [[0, -54, 0, 0], [0.4, -54, 0, 0]]], ['tras_D', 'r', [[0, -46, 0, 0], [0.4, -46, 0, 0]]],
        ['tras_E_pata', 'r', [[0, -30, 0, 0], [0.4, -30, 0, 0]]], ['tras_D_pata', 'r', [[0, -30, 0, 0], [0.4, -30, 0, 0]]],
        ['cauda_1', 'r', [[0, -50, 0, 0], [0.2, -46, 0, 0], [0.4, -50, 0, 0]]]]);
    // 1.95.0: lying down like a cat at rest (before, the front legs stuck out at the height of the shoulders and the hind ones
    // stood up over the back): the belly on the ground, the forearms flat ahead of the chest, one paw a little further, the
    // haunches folded with the hind feet flat beside the belly, the weight a little to one side, the tail laid round on the ground
    const still = (x, y, z) => [[0, x, y, z], [6, x, y, z]];
    animation('deitar', 6, true, [
        ['corpo', 'p', loopOf(6, t => [0, -14 + 0.12 * wave(2 * t, 0), 0], 24)],
        ['peito', 'r', loopOf(6, t => [0.8 * wave(2 * t, 0.06), 0, 0], 24)],
        ['quadril', 'r', still(0, 3, 3)],
        ['frente_E', 'p', still(0, -6, 3)], ['frente_D', 'p', still(0, -6, 5)],
        ['frente_E', 'r', still(90, -6, 0)], ['frente_D', 'r', still(90, 4, 0)],
        ['frente_E_baixo', 'r', still(0, 0, 0)], ['frente_D_baixo', 'r', still(0, 0, 0)],
        ['frente_E_pata', 'r', still(-90, 0, 0)], ['frente_D_pata', 'r', still(-90, 0, 0)],
        ['frente_E_pata', 'p', still(0, 0, 1.5)], ['frente_D_pata', 'p', still(0, 0, 1.5)],
        ['tras_E', 'p', still(1.5, -0.3, 0)], ['tras_D', 'p', still(-1.5, 0.4, -1)],
        ['tras_E', 'r', still(75, -8, 0)], ['tras_D', 'r', still(75, 8, 0)],
        ['tras_E_baixo', 'r', still(-165, 0, 0)], ['tras_D_baixo', 'r', still(-165, 0, 0)],
        ['tras_E_pata', 'r', still(90, 0, 0)], ['tras_D_pata', 'r', still(90, 0, 0)],
        ['tras_E_pata', 'p', still(1.2, 9.5, -1.7)], ['tras_D_pata', 'p', still(-1.2, 9.5, -1.7)],
        ['pescoco', 'r', loopOf(6, t => [12 + 1.2 * wave(2 * t, 0.1), 5 * wave(t, 0), 0], 24)],
        ['cabeca', 'r', loopOf(6, t => [-11 - 1.2 * wave(2 * t, 0.16), 8 * wave(t, 0.06), 1.5 * wave(t, 0.1)], 24)],
        ['orelha_E', 'r', [[0, 0, 0, 0], [3.4, 0, 0, 0], [3.5, -10, 24, 0], [3.65, 2, -6, 0], [3.8, 0, 0, 0], [6, 0, 0, 0]]],
        ['cauda_1', 'r', still(-3, 6, 0)], ['cauda_2', 'r', still(0, 0, 0)],
        ['cauda_3', 'r', still(-70, 0, -62)], ['cauda_4', 'r', still(34, 48, 0)],
        ['cauda_5', 'r', loopOf(6, t => [32 - 9 * Math.max(0, wave(2 * t, 0.1)), 44 + 12 * wave(2 * t, 0), 0], 24)]]);

    Canvas.updateAll();
    const content = Codecs.project.compile();
    fs.writeFileSync(ROOT + '/blockbench/tiger.bbmodel', content);
    fs.writeFileSync('F:/Mod/assets/Tigre.bbmodel', content);
    return {cubes: Cube.all.length, animations: Animation.all.length};
})()
