// 1.101.0: the Hollow Stalker in Blockbench, see hollow_stalker_1101_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('hollow_stalker', ({animation, loopOf, wave, still}) => {
        const orbs = (length, n) => [1, 2, 3].map(i => ['orbe_' + i, 'r', [[0, 0, 0, 0], [length / 2, 0, (i === 2 ? -180 : 180), 0], [length, 0, (i === 2 ? -360 : 360), 0]]])
            .concat([1, 2, 3].map(i => ['orbe_' + i, 'p', loopOf(length, t => [0, 2.4 * wave(2 * t, i * 0.3), 0], n)]));
        // standing: it hardly breathes, the skull turns too far and too slowly, the jaw knocks, the lights go round it
        animation('parado', 6, true, [
            ...orbs(6, 12),
            ['tronco', 'r', loopOf(6, t => [1.2 * wave(t, 0), 0, 0.8 * wave(t, 0.3)])],
            ['peito', 'r', loopOf(6, t => [1.6 * wave(2 * t, 0.06), 0, 0], 12)],
            ['pescoco', 'r', loopOf(6, t => [-1.5 * wave(t, 0.12), 0, 0])],
            ['cabeca', 'r', [[0, 0, 0, 0], [1.4, 0, 0, 0], [2.2, 3, 24, 16], [3.4, 3, 25, 17], [3.6, -2, -10, -8], [4.8, -2, -11, -9], [5.4, 0, 0, 0], [6, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [1.2, 6, 0, 0], [2.2, 3, 0, 0], [2.3, 24, 0, 0], [2.4, 4, 0, 0], [2.5, 26, 0, 0], [2.62, 4, 0, 0], [3.6, 0, 0, 0], [6, 0, 0, 0]]],
            ['braco_E', 'r', loopOf(6, t => [2 * wave(t, 0.12), 0, 1 * wave(t, 0.1)])], ['braco_D', 'r', loopOf(6, t => [2 * wave(t, 0.24), 0, -1 * wave(t, 0.2)])],
            ['antebraco_E', 'r', loopOf(6, t => [3 * wave(t, 0.2), 0, 0])], ['antebraco_D', 'r', loopOf(6, t => [3 * wave(t, 0.33), 0, 0])],
            ['dedos_E', 'r', loopOf(6, t => [9 * wave(2 * t, 0.1), 0, 3 * wave(2 * t, 0.2)], 12)], ['dedos_D', 'r', loopOf(6, t => [9 * wave(2 * t, 0.4), 0, -3 * wave(2 * t, 0.5)], 12)]]);
        // it stalks: long slow steps, each foot set down with care, the body gliding low and the skull always level
        const leg = t => { const u = ((t % 1) + 1) % 1; const s = u < 0.6 ? 0 : Math.sin(Math.PI * (u - 0.6) / 0.4); return [(u < 0.6 ? 24 - 46 * u / 0.6 : -22 + 46 * (u - 0.6) / 0.4) + 8 * s, -34 * s, 30 * s, -14 * s]; };
        animation('andar', 1.6, true, [
            ...orbs(1.6, 8),
            ['corpo', 'p', loopOf(1.6, t => [0.9 * wave(t, 0.05), -1.6 + 0.9 * wave(2 * t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(1.6, t => [0, 5 * wave(t, 0.25), 2 * wave(t, 0.05)], 12)],
            ['tronco', 'r', loopOf(1.6, t => [-3 + 1.6 * wave(2 * t, 0.2), -6 * wave(t, 0.27), 0], 12)],
            ['peito', 'r', loopOf(1.6, t => [1.6 * wave(2 * t, 0.26), -6 * wave(t, 0.3), -2.4 * wave(t, 0.1)], 12)],
            ['cabeca', 'r', loopOf(1.6, t => [3 - 3 * wave(2 * t, 0.33), 7 * wave(t, 0.29), 2.4 * wave(t, 0.1)], 12)],
            ['mandibula', 'r', loopOf(1.6, t => [4 * wave(2 * t, 0.4), 0, 0], 12)],
            ...['E', 'D'].flatMap((k, i) => [['perna_' + k, 'r', loopOf(1.6, t => [leg(t + i / 2)[0], 0, 0], 12)], ['canela_' + k, 'r', loopOf(1.6, t => [leg(t + i / 2)[1], 0, 0], 12)], ['jarrete_' + k, 'r', loopOf(1.6, t => [leg(t + i / 2)[2], 0, 0], 12)],
                ['pe_' + k, 'r', loopOf(1.6, t => [leg(t + i / 2)[3], 0, 0], 12)],
                ['braco_' + k, 'r', loopOf(1.6, t => [-20 * wave(t + i / 2, 0.02), 0, 0], 12)], ['cotovelo_' + k, 'r', loopOf(1.6, t => [4 - 9 * wave(t + i / 2, 0.1), 0, 0], 12)], ['antebraco_' + k, 'r', loopOf(1.6, t => [4 - 9 * wave(t + i / 2, 0.16), 0, 0], 12)],
                ['mao_' + k, 'r', loopOf(1.6, t => [-12 * wave(t + i / 2, 0.26), 0, 0], 12)]])]);
        // the claws: it rears up, both arms spread, and tears down and inwards; they land at 0.4 s
        animation('golpear', 1.1, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.26, 0, 1, 3], [0.42, 0, -2, -4], [0.65, 0, -2, -3], [1.1, 0, 0, 0]]],
            ['tronco', 'r', [[0, 0, 0, 0], [0.26, 24, 0, 0], [0.42, -16, 0, 0], [0.6, -14, 0, 0], [1.1, 0, 0, 0]]],
            ['peito', 'r', [[0, 0, 0, 0], [0.26, 18, 0, 0], [0.42, -12, 0, 0], [1.1, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.26, -14, 0, 0], [0.44, 18, 0, 0], [0.6, 14, 0, 0], [1.1, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.24, -18, 0, 0], [0.44, -14, 0, 0], [0.55, 30, 0, 0], [0.7, 24, 0, 0], [1.1, 0, 0, 0]]],
            ...['E', 'D'].flatMap((k, i) => [['braco_' + k, 'r', [[0, 0, 0, 0], [0.26 + i * 0.04, 78, 0, i ? -54 : 54], [0.42 + i * 0.05, 34, 0, i ? 20 : -20], [0.62, 10, 0, i ? 18 : -18], [1.1, 0, 0, 0]]],
                ['cotovelo_' + k, 'r', [[0, 0, 0, 0], [0.26, 44, 0, 0], [0.44, 16, 0, 0], [1.1, 0, 0, 0]]], ['antebraco_' + k, 'r', [[0, 0, 0, 0], [0.26, 30, 0, 0], [0.44, 10, 0, 0], [1.1, 0, 0, 0]]],
                ['mao_' + k, 'r', [[0, 0, 0, 0], [0.26, 30, 0, 0], [0.46, -34, 0, 0], [1.1, 0, 0, 0]]]])]);
        // the scream: it draws itself in, then up to its whole height, the skull thrown forward and shaking, the jaw hanging; from 0.6 s
        animation('gritar', 2.2, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.45, 0, -4, 2], [0.7, 0, 1, 0], [1.7, 0, 1, 0], [2.2, 0, 0, 0]]],
            ['tronco', 'r', [[0, 0, 0, 0], [0.45, -14, 0, 0], [0.72, 26, 0, 0], [1.7, 24, 0, 0], [2.2, 0, 0, 0]]],
            ['peito', 'r', [[0, 0, 0, 0], [0.45, -10, 0, 0], [0.72, 14, 0, 0], [1.7, 13, 0, 0], [2.2, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.45, -26, 0, 0], [0.7, -20, 0, 0], [0.85, -22, 9, 7], [1.0, -20, -9, -7], [1.15, -22, 9, 7], [1.3, -20, -8, -6], [1.45, -22, 7, 5], [1.65, -20, 0, 0], [2.2, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.45, 34, 0, 0], [0.7, -26, 0, 0], [1.6, -24, 0, 0], [1.8, 20, 0, 0], [2.2, 0, 0, 0]]],
            ...['E', 'D'].flatMap((k, i) => [['braco_' + k, 'r', [[0, 0, 0, 0], [0.45, 30, 0, i ? 12 : -12], [0.74, -24, 0, i ? -40 : 40], [1.7, -20, 0, i ? -36 : 36], [2.2, 0, 0, 0]]],
                ['antebraco_' + k, 'r', [[0, 0, 0, 0], [0.74, 22, 0, 0], [1.7, 20, 0, 0], [2.2, 0, 0, 0]]], ['dedos_' + k, 'r', [[0, 0, 0, 0], [0.45, 40, 0, 0], [0.76, -36, 0, 0], [1.7, -30, 0, 0], [2.2, 0, 0, 0]]],
                ['perna_' + k, 'r', [[0, 0, 0, 0], [0.45, 14, 0, 0], [0.72, -6, 0, 0], [2.2, 0, 0, 0]]], ['canela_' + k, 'r', [[0, 0, 0, 0], [0.45, -26, 0, 0], [0.72, 4, 0, 0], [2.2, 0, 0, 0]]], ['jarrete_' + k, 'r', [[0, 0, 0, 0], [0.45, 14, 0, 0], [0.72, 0, 0, 0], [2.2, 0, 0, 0]]]])]);
    });
})()
