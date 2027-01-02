// 1.105.0: the crocodile in Blockbench, see crocodile_1105_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('crocodile', ({animation, loopOf, wave}) => {
        const tail = (length, t0, most, turns = 1, n = 12) => [1, 2, 3, 4].map(i => ['cauda' + i, 'r', loopOf(length, t => [0, most * (0.55 + 0.2 * i) * wave(turns * t, t0 + 0.11 * i), 0], n)]);
        // standing: a slow breath, the head a little to one side, the tail's tip never still
        animation('parado', 4, true, [
            ['corpo', 'p', loopOf(4, t => [0, 0.18 * wave(t, 0), 0])],
            ['corpo', 'r', loopOf(4, t => [0, 0, 0.5 * wave(t, 0.1)])],
            ['cabeca', 'r', [[0, 0, 0, 0], [1.2, 0, 0, 0], [1.6, 2, 9, 0], [2.6, 1, 8, 0], [3.0, 0, -2, 0], [4, 0, 0, 0]]],
            ['mandibula', 'r', loopOf(4, t => [-1.2 + 1.2 * wave(t, 0.2), 0, 0])],
            ...tail(4, 0, 6)]);
        // walking low and heavy: legs by the diagonal, the body snaking from the neck to the tail
        const step = t => { const u = ((t % 1) + 1) % 1; return u < 0.6 ? [26 - 52 * u / 0.6, 0] : [-26 + 52 * (u - 0.6) / 0.4, Math.sin(Math.PI * (u - 0.6) / 0.4)]; };
        const leg = (bone, paw, at, s, mid) => [
            [bone, 'r', loopOf(1.2, t => { const [a, l] = step(t + at); return [a, 0, s * (4 + 14 * l)]; }, 12)],
            ...(mid ? [[mid, 'r', loopOf(1.2, t => [-22 * step(t + at)[1], 0, 0], 12)]] : []),
            [paw, 'r', loopOf(1.2, t => { const [a, l] = step(t + at); return [-a * 0.8 + (mid ? 22 : 0) * l - 24 * l * (mid ? 0.4 : 1), 0, -s * 4]; }, 12)]];
        animation('andar', 1.2, true, [
            ['corpo', 'p', loopOf(1.2, t => [0.5 * wave(t, 0.1), -0.25 + 0.3 * wave(2 * t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(1.2, t => [0, 5 * wave(t, 0), 2.4 * wave(t, 0.12)], 12)],
            ['cabeca', 'r', loopOf(1.2, t => [1.5 * wave(2 * t, 0.2), -7 * wave(t, 0.06), -2 * wave(t, 0.12)], 12)],
            ...tail(1.2, 0.34, 13),
            ...leg('braco_E', 'mao_E', 0.25, 1), ...leg('braco_D', 'mao_D', 0.75, -1),
            ...leg('coxa_E', 'pe_E', 0.7, 1, 'canela_E'), ...leg('coxa_D', 'pe_D', 0.2, -1, 'canela_D')]);
        // swimming: the legs laid along the body, all of it from the tail
        animation('nadar', 1.1, true, [
            ['corpo', 'r', loopOf(1.1, t => [0, 7 * wave(t, 0), 3 * wave(t, 0.15)], 12)],
            ['cabeca', 'r', loopOf(1.1, t => [0, -9 * wave(t, 0.04), 0], 12)],
            ...tail(1.1, 0.3, 24),
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1; return [
                ['braco_' + k, 'r', loopOf(1.1, t => [-74 + 5 * wave(t, 0.2 + i / 2), 0, s * 8], 12)], ['mao_' + k, 'r', loopOf(1.1, t => [-62, 0, 0], 12)],
                ['coxa_' + k, 'r', loopOf(1.1, t => [-66 + 7 * wave(t, 0.4 + i / 2), 0, s * 7], 12)], ['canela_' + k, 'r', loopOf(1.1, t => [-14 + 6 * wave(t, 0.5 + i / 2), 0, 0], 12)],
                ['pe_' + k, 'r', loopOf(1.1, t => [-52, 0, 0], 12)]]; })]);
        // 1.107.0: adrift or slow: it paddles, the legs by the diagonal, a quick stroke back and a slow reach forward; the tail only steers
        animation('remar', 2.4, true, [
            ['corpo', 'p', loopOf(2.4, t => [0, 0.3 * wave(2 * t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(2.4, t => [0.8 * wave(2 * t, 0.2), 2.5 * wave(t, 0), 2.2 * wave(t, 0.15)], 12)],
            ['cabeca', 'r', loopOf(2.4, t => [0, -2.5 * wave(t, 0.05), -1.5 * wave(t, 0.15)], 12)],
            ...tail(2.4, 0.3, 10),
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1, fore = i * 0.5, hind = 0.5 + i * 0.5; return [
                ['braco_' + k, 'r', loopOf(2.4, t => [-46 + 34 * wave(t, fore), 0, s * (20 + 10 * wave(t, fore + 0.25))], 12)], ['mao_' + k, 'r', loopOf(2.4, t => [-30 - 32 * wave(t, fore + 0.18), 0, 0], 12)],
                ['coxa_' + k, 'r', loopOf(2.4, t => [-44 + 28 * wave(t, hind), 0, s * (16 + 8 * wave(t, hind + 0.25))], 12)], ['canela_' + k, 'r', loopOf(2.4, t => [-14 - 16 * wave(t, hind + 0.12), 0, 0], 12)],
                ['pe_' + k, 'r', loopOf(2.4, t => [-26 - 28 * wave(t, hind + 0.22), 0, 0], 12)]]; })]);
        // under the water: one long wave from the neck to the tip of the tail, the legs pressed to its flanks
        animation('submerso', 1.7, true, [
            ['corpo', 'p', loopOf(1.7, t => [0.7 * wave(t, 0.25), 0.5 * wave(2 * t, 0), 0], 12)],
            ['corpo', 'r', loopOf(1.7, t => [1.6 * wave(2 * t, 0.15), 9 * wave(t, 0), 6 * wave(t, 0.18)], 12)],
            ['cabeca', 'r', loopOf(1.7, t => [-1.2 * wave(2 * t, 0.15), -12 * wave(t, 0.05), -4 * wave(t, 0.18)], 12)],
            ...[1, 2, 3, 4].map(i => ['cauda' + i, 'r', loopOf(1.7, t => [2 * wave(2 * t, 0.2 + 0.1 * i), (13 + 6.5 * i) * wave(t, 0.26 + 0.12 * i), 3 * wave(t, 0.3 + 0.12 * i)], 12)]),
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1; return [
                ['braco_' + k, 'r', loopOf(1.7, t => [-84 + 3 * wave(t, 0.2 + i / 2), 0, s * 4], 12)], ['mao_' + k, 'r', loopOf(1.7, t => [-74, 0, 0], 12)],
                ['coxa_' + k, 'r', loopOf(1.7, t => [-78 + 5 * wave(t, 0.4 + i / 2), 0, s * (5 + 3 * wave(t, i / 2))], 12)], ['canela_' + k, 'r', loopOf(1.7, t => [-8 + 5 * wave(t, 0.5 + i / 2), 0, 0], 12)],
                ['pe_' + k, 'r', loopOf(1.7, t => [-62 + 6 * wave(t, 0.6 + i / 2), 0, 0], 12)]]; })]);
        // it dives (laid over the swimming): a gulp of air with the head up, the nose goes under, the legs thrust, and the tail comes out of
        // the water after it and is drawn down last of all
        animation('mergulhar', 1.6, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.24, 0, 0.9, 0.6], [0.6, 0, -1.2, -2.2], [1.0, 0, -0.6, -1], [1.6, 0, 0, 0]]],
            ['corpo', 'r', [[0, 0, 0, 0], [0.24, 7, 0, 0], [0.62, -30, 0, 3], [0.95, -22, 0, -2], [1.6, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.22, 10, 0, 0], [0.5, -20, 0, 0], [0.9, -4, 0, 0], [1.2, 5, 0, 0], [1.6, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.18, -13, 0, 0], [0.36, 1.5, 0, 0], [0.5, 0, 0, 0], [1.6, 0, 0, 0]]],
            ['cranio', 'r', [[0, 0, 0, 0], [0.18, 7, 0, 0], [0.36, -1, 0, 0], [0.5, 0, 0, 0], [1.6, 0, 0, 0]]],
            ...[1, 2, 3, 4].map(i => ['cauda' + i, 'r', [[0, 0, 0, 0], [0.24 + 0.03 * i, -2, 0, 0], [0.56 + 0.04 * i, 7, 0, 0], [0.86 + 0.05 * i, -9 - i, 0, 0], [1.16 + 0.05 * i, 4, 0, 0], [1.6, 0, 0, 0]]]),
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1, late = i * 0.05; return [
                ['braco_' + k, 'r', [[0, 0, 0, 0], [0.3 + late, 62, 0, s * 26], [0.62 + late, -10, 0, 0], [1.6, 0, 0, 0]]], ['mao_' + k, 'r', [[0, 0, 0, 0], [0.3 + late, 40, 0, 0], [0.66 + late, -12, 0, 0], [1.6, 0, 0, 0]]],
                ['coxa_' + k, 'r', [[0, 0, 0, 0], [0.36 + late, 52, 0, s * 20], [0.7 + late, -12, 0, 0], [1.6, 0, 0, 0]]], ['pe_' + k, 'r', [[0, 0, 0, 0], [0.36 + late, 34, 0, 0], [0.76 + late, -14, 0, 0], [1.6, 0, 0, 0]]]]; })]);
        // and comes up again: nose first, a little too high, a breath let out, and it settles on the water
        animation('emergir', 1.4, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.5, 0, 1.3, -0.6], [0.8, 0, -0.8, 0], [1.05, 0, 0.4, 0], [1.4, 0, 0, 0]]],
            ['corpo', 'r', [[0, 0, 0, 0], [0.25, 12, 0, 0], [0.5, 17, 0, -2], [0.82, -5, 0, 1.5], [1.08, 2, 0, 0], [1.4, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.25, -7, 0, 0], [0.55, 8, 0, 0], [0.85, -3, 0, 0], [1.4, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.42, 0, 0, 0], [0.58, -10, 0, 0], [0.85, 0, 0, 0], [1.4, 0, 0, 0]]],
            ...[1, 2, 3, 4].map(i => ['cauda' + i, 'r', [[0, 0, 0, 0], [0.3 + 0.04 * i, -6, 0, 0], [0.62 + 0.04 * i, 6, 0, 0], [0.92 + 0.05 * i, -3, 0, 0], [1.4, 0, 0, 0]]]),
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1; return [
                ['braco_' + k, 'r', [[0, 0, 0, 0], [0.4, 40, 0, s * 30], [0.8, 12, 0, s * 12], [1.4, 0, 0, 0]]], ['coxa_' + k, 'r', [[0, 0, 0, 0], [0.46, 30, 0, s * 22], [0.86, 8, 0, s * 8], [1.4, 0, 0, 0]]]]; })]);
        // the bite: it gathers itself, the jaws fly open, and shut at 0.4 s with the whole body behind them
        animation('morder', 0.9, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.2, 0, -0.9, 2.6], [0.4, 0, 0.3, -4.5], [0.55, 0, 0, -3.5], [0.9, 0, 0, 0]]],
            ['corpo', 'r', [[0, 0, 0, 0], [0.2, 3, 0, 0], [0.4, -2, 0, 0], [0.9, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.22, 7, 6, 0], [0.4, -4, -2, 0], [0.5, 2, 9, 5], [0.62, 0, -9, -5], [0.74, 0, 4, 2], [0.9, 0, 0, 0]]],
            ['cranio', 'r', [[0, 0, 0, 0], [0.15, 10, 0, 0], [0.3, 27, 0, 0], [0.4, -1, 0, 0], [0.48, 2, 0, 0], [0.9, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.15, -14, 0, 0], [0.3, -30, 0, 0], [0.4, 2, 0, 0], [0.48, -2, 0, 0], [0.9, 0, 0, 0]]],
            ['cauda1', 'r', [[0, 0, 0, 0], [0.24, 4, 12, 0], [0.48, 0, -14, 0], [0.9, 0, 0, 0]]],
            ['cauda2', 'r', [[0, 0, 0, 0], [0.28, 4, 14, 0], [0.54, 0, -16, 0], [0.9, 0, 0, 0]]],
            ['cauda3', 'r', [[0, 0, 0, 0], [0.32, 4, 16, 0], [0.6, 0, -18, 0], [0.9, 0, 0, 0]]],
            ['cauda4', 'r', [[0, 0, 0, 0], [0.36, 4, 18, 0], [0.64, 0, -20, 0], [0.9, 0, 0, 0]]],
            ...['E', 'D'].flatMap(k => [['braco_' + k, 'r', [[0, 0, 0, 0], [0.2, 16, 0, 0], [0.4, -24, 0, 0], [0.9, 0, 0, 0]]], ['coxa_' + k, 'r', [[0, 0, 0, 0], [0.2, 14, 0, 0], [0.4, -26, 0, 0], [0.9, 0, 0, 0]]],
                ['mao_' + k, 'r', [[0, 0, 0, 0], [0.2, -16, 0, 0], [0.4, 20, 0, 0], [0.9, 0, 0, 0]]], ['pe_' + k, 'r', [[0, 0, 0, 0], [0.2, -14, 0, 0], [0.4, 22, 0, 0], [0.9, 0, 0, 0]]]])]);
        // the breath: it draws air in with the head low, throws the jaws open and holds them, trembling, from 0.6 s to 2.3 s
        animation('soprar', 2.8, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.45, 0, -0.8, 2], [0.65, 0, 0.3, -1.4], [2.3, 0, 0.2, -1], [2.8, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.42, -9, 0, 0], [0.62, 9, 0, 0], [0.8, 5, 0, 0], [1.1, 6, 7, 0], [1.5, 6, -7, 0], [1.9, 6, 7, 0], [2.3, 4, 0, 0], [2.8, 0, 0, 0]]],
            ['cranio', 'r', [[0, 0, 0, 0], [0.42, -1, 0, 0], [0.62, 29, 0, 0], [0.75, 24, 0, 0], ...Array.from({length: 11}, (_, i) => [0.9 + i * 0.13, 24 + (i % 2 ? 1.6 : -1), 0, 0]), [2.4, 22, 0, 0], [2.6, -1, 0, 0], [2.8, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.42, 1, 0, 0], [0.62, -32, 0, 0], [0.75, -27, 0, 0], ...Array.from({length: 11}, (_, i) => [0.9 + i * 0.13, -27 + (i % 2 ? -1.6 : 1), 0, 0]), [2.4, -25, 0, 0], [2.6, 1.5, 0, 0], [2.8, 0, 0, 0]]],
            ...[1, 2, 3, 4].map(i => ['cauda' + i, 'r', [[0, 0, 0, 0], [0.45 + 0.03 * i, -3, 5 * i, 0], [0.75 + 0.04 * i, 5, -4 * i, 0], [1.3 + 0.05 * i, 5, 4 * i, 0], [1.9 + 0.05 * i, 5, -4 * i, 0], [2.8, 0, 0, 0]]]),
            ...['E', 'D'].flatMap(k => [['braco_' + k, 'r', [[0, 0, 0, 0], [0.45, 14, 0, 0], [0.65, -9, 0, 0], [2.3, -7, 0, 0], [2.8, 0, 0, 0]]], ['mao_' + k, 'r', [[0, 0, 0, 0], [0.45, -14, 0, 0], [0.65, 9, 0, 0], [2.3, 7, 0, 0], [2.8, 0, 0, 0]]]])]);
        // the roll, with something between its teeth: twice round its own length
        animation('girar', 1.5, false, [
            ['corpo', 'r', [[0, 0, 0, 0], [0.12, 0, 0, -12], [0.4, 0, 6, 130], [0.7, 0, -6, 340], [1.0, 0, 6, 560], [1.25, 0, 0, 700], [1.4, 0, 0, 726], [1.5, 0, 0, 720]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.15, -12, 0, 0], [1.2, -10, 0, 0], [1.5, 0, 0, 0]]], ['cranio', 'r', [[0, 0, 0, 0], [0.15, 9, 0, 0], [1.2, 8, 0, 0], [1.5, 0, 0, 0]]],
            ...[1, 2, 3, 4].map(i => ['cauda' + i, 'r', [[0, 0, 0, 0], [0.3, 6, 7 * i, 0], [0.6, -6, -7 * i, 0], [0.9, 6, 7 * i, 0], [1.2, 0, -5 * i, 0], [1.5, 0, 0, 0]]]),
            ...['E', 'D'].flatMap((k, i) => [['braco_' + k, 'r', [[0, 0, 0, 0], [0.25, -60, 0, 0], [1.2, -60, 0, 0], [1.5, 0, 0, 0]]], ['coxa_' + k, 'r', [[0, 0, 0, 0], [0.25, -60, 0, 0], [1.2, -60, 0, 0], [1.5, 0, 0, 0]]]])]);
        // basking: flat on its belly, the legs out to the sides, the jaws a little open to the warmth
        animation('repouso', 6, true, [
            ['corpo', 'p', loopOf(6, t => [0, -3.9 + 0.12 * wave(t, 0), 0])],
            ['cabeca', 'r', loopOf(6, t => [1 + 0.8 * wave(t, 0.1), 6, 0])],
            ['cranio', 'r', [[0, 13, 0, 0], [3, 14, 0, 0], [4.4, 13, 0, 0], [4.7, 2, 0, 0], [5.0, 0, 0, 0], [5.4, 11, 0, 0], [6, 13, 0, 0]]],
            ['mandibula', 'r', [[0, -2, 0, 0], [3, -2, 0, 0], [4.4, -2, 0, 0], [4.8, 0, 0, 0], [5.4, -2, 0, 0], [6, -2, 0, 0]]],
            ['cauda1', 'r', loopOf(6, t => [-2, 9 + 1.5 * wave(t, 0.1), 0])], ['cauda2', 'r', loopOf(6, t => [-1, 12 + 2 * wave(t, 0.2), 0])],
            ['cauda3', 'r', loopOf(6, t => [1, 13 + 3 * wave(t, 0.3), 0])], ['cauda4', 'r', loopOf(6, t => [1, 14 + 4 * wave(t, 0.4), 0])],
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1, q = [[0, 0], [6, 0]].map(v => v[0]); return [
                ['braco_' + k, 'r', q.map(t => [t, 18, 0, s * 66])], ['mao_' + k, 'r', q.map(t => [t, -6, 0, -s * 62])],
                ['coxa_' + k, 'r', q.map(t => [t, -16, 0, s * 60])], ['canela_' + k, 'r', q.map(t => [t, 0, 0, s * 8])], ['pe_' + k, 'r', q.map(t => [t, 14, 0, -s * 66])]]; })]);
    });
})()
