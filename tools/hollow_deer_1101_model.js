// 1.101.0: the Hollow Deer in Blockbench, see hollow_deer_1101_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('hollow_deer', ({animation, loopOf, wave, still}) => {
        // standing: a deep breath under the mane, the head held high and turning, now and then a hoof that scrapes
        animation('parado', 5, true, [
            ['corpo', 'p', loopOf(5, t => [0, 0.25 * wave(2 * t, 0.1), 0], 12)],
            ['pescoco', 'r', loopOf(5, t => [1.8 * wave(t, 0), 0, 0])],
            ['cabeca', 'r', [[0, 0, 0, 0], [1.2, 1, 0, 0], [1.7, 3, 18, 3], [2.8, 2, 19, 3], [3.2, 0, -8, -2], [4.2, 0, -8, -2], [5, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [2.0, 0, 0, 0], [2.15, -14, 0, 0], [2.3, 0, 0, 0], [2.42, -10, 0, 0], [2.6, 0, 0, 0], [5, 0, 0, 0]]],
            ['cauda', 'r', [[0, 0, 0, 0], [0.6, 0, 22, 0], [0.8, 0, -20, 0], [1, 0, 14, 0], [1.3, 0, 0, 0], [5, 0, 0, 0]]],
            ['frente_D', 'r', [[0, 0, 0, 0], [3.3, 0, 0, 0], [3.55, 26, 0, 0], [3.8, -8, 0, 0], [4.1, 0, 0, 0], [5, 0, 0, 0]]],
            ['frente_canela_D', 'r', [[0, 0, 0, 0], [3.3, 0, 0, 0], [3.5, -54, 0, 0], [3.75, -10, 0, 0], [4.1, 0, 0, 0], [5, 0, 0, 0]]]]);
        // the walk and trot: legs crosswise two by two, the head nodding against them
        const leg = (t, reach, fold) => { const u = ((t % 1) + 1) % 1; const s = u < 0.55 ? 0 : Math.sin(Math.PI * (u - 0.55) / 0.45); return [u < 0.55 ? reach - 2 * reach * u / 0.55 : -reach + 2 * reach * (u - 0.55) / 0.45, -fold * s, -fold * 0.5 * s]; };
        const legs = (length, reach, fold, at) => Object.entries(at).flatMap(([k, off]) => [k, k.replace('_', '_canela_'), k.replace('_', '_casco_')].map((bone, i) => [bone, 'r', loopOf(length, t => [leg(t + off, reach, fold)[i], 0, 0], 12)]));
        animation('andar', 1.0, true, [
            ...legs(1, 22, 46, {frente_E: 0, tras_D: 0.06, frente_D: 0.5, tras_E: 0.56}),
            ['corpo', 'p', loopOf(1, t => [0, -0.5 + 0.7 * wave(2 * t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(1, t => [0, 0, 1.4 * wave(t, 0.05)], 12)],
            ['pescoco', 'r', loopOf(1, t => [-3 + 4 * wave(2 * t, 0.2), 0, 0], 12)],
            ['cabeca', 'r', loopOf(1, t => [3 - 4 * wave(2 * t, 0.26), 0, 1.6 * wave(t, 0.2)], 12)],
            ['cauda', 'r', loopOf(1, t => [6 * wave(2 * t, 0.3), 10 * wave(t, 0.3), 0], 12)]]);
        // the gallop: gathered under itself, then stretched out, the head low and the antlers before it
        animation('galopar', 0.6, true, [
            ...legs(0.6, 44, 66, {frente_E: 0, frente_D: 0.1, tras_E: 0.5, tras_D: 0.6}),
            ['corpo', 'p', loopOf(0.6, t => [0, 1 + 2.4 * wave(t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(0.6, t => [7 * wave(t, 0.3), 0, 0], 12)],
            ['pescoco', 'r', loopOf(0.6, t => [-26 - 8 * wave(t, 0.34), 0, 0], 12)],
            ['cabeca', 'r', loopOf(0.6, t => [-14 + 5 * wave(t, 0.4), 0, 0], 12)],
            ['cauda', 'r', loopOf(0.6, t => [40 + 12 * wave(t, 0.4), 0, 0], 12)]]);
        // the antlers: the head goes down and to the side, then sweeps up through what stands before it at 0.35 s
        animation('chifrar', 0.9, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.2, 0, -1.6, 3], [0.36, 0, 0, -5], [0.55, 0, 0, -3], [0.9, 0, 0, 0]]],
            ['pescoco', 'r', [[0, 0, 0, 0], [0.2, -46, 10, 0], [0.36, -12, -8, 0], [0.5, 16, -8, 0], [0.9, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.2, -34, 14, 12], [0.36, -20, -10, -12], [0.52, 14, -10, -8], [0.9, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.36, -20, 0, 0], [0.6, -6, 0, 0], [0.9, 0, 0, 0]]],
            ['frente_E', 'r', [[0, 0, 0, 0], [0.2, 18, 0, 0], [0.4, -14, 0, 0], [0.9, 0, 0, 0]]], ['frente_D', 'r', [[0, 0, 0, 0], [0.2, 14, 0, 0], [0.4, -18, 0, 0], [0.9, 0, 0, 0]]],
            ['tras_E', 'r', [[0, 0, 0, 0], [0.2, 12, 0, 0], [0.4, -16, 0, 0], [0.9, 0, 0, 0]]], ['tras_D', 'r', [[0, 0, 0, 0], [0.2, 16, 0, 0], [0.4, -12, 0, 0], [0.9, 0, 0, 0]]]]);
        // it rears and comes down with both hooves at 0.7 s
        animation('empinar', 1.3, false, [
            ['veado', 'p', [[0, 0, 0, 0], [0.15, 0, -1.5, 0], [0.45, 0, 1, 0], [0.7, 0, -1.5, -3], [0.85, 0, -0.5, -2], [1.3, 0, 0, 0]]],
            ['corpo', 'r', [[0, 0, 0, 0], [0.15, -5, 0, 0], [0.45, 46, 0, 0], [0.55, 44, 0, 0], [0.7, -8, 0, 0], [0.9, -3, 0, 0], [1.3, 0, 0, 0]]],
            ['corpo', 'p', [[0, 0, 0, 0], [0.45, 0, 6, 9], [0.55, 0, 6, 8], [0.7, 0, 0, 0], [1.3, 0, 0, 0]]],
            ['pescoco', 'r', [[0, 0, 0, 0], [0.45, -20, 0, 0], [0.7, -14, 0, 0], [1.3, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.45, -14, 0, 0], [0.7, 6, 0, 0], [1.3, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.3, -26, 0, 0], [0.6, -26, 0, 0], [0.75, 0, 0, 0], [1.3, 0, 0, 0]]],
            ...['E', 'D'].flatMap((k, i) => [['frente_' + k, 'r', [[0, 0, 0, 0], [0.4 + i * 0.05, 40, 0, 0], [0.58, 52, 0, 0], [0.7, 10, 0, 0], [1.3, 0, 0, 0]]], ['frente_canela_' + k, 'r', [[0, 0, 0, 0], [0.4 + i * 0.05, -92, 0, 0], [0.58, -30, 0, 0], [0.7, -4, 0, 0], [1.3, 0, 0, 0]]],
                ['tras_' + k, 'r', [[0, 0, 0, 0], [0.15, 6, 0, 0], [0.45, -42, 0, 0], [0.55, -40, 0, 0], [0.7, 8, 0, 0], [1.3, 0, 0, 0]]]])]);
    });
})()
