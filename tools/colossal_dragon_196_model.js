// 1.96.0: the colossal dragon in Blockbench, see colossal_dragon_196_model.py and mob_model.js. Evaluate it whole inside Blockbench
// with a "modded_entity" project open. Every posture holds the wings by itself; the game fades one into the other.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('colossal_dragon', ({animation, loopOf, wave, still}) => {
        const deg = Math.PI / 180;
        // a wing: raise (up from flat), twist (its hind edge outwards), sweep (back), elbow, fold (the hand back along the arm)
        const wings = (length, p, move = () => ({})) => [['E', 1], ['D', -1]].flatMap(([k, s]) => {
            const at = t => ({...p, ...Object.fromEntries(Object.entries(move(k === 'E' ? t : t - 0.04)).map(([n, v]) => [n, (p[n] || 0) + v]))});
            const g = (n, t) => at(t)[n] || 0;
            return [
                ['asa_' + k, 'r', loopOf(length, t => [g('twist', t), -s * g('sweep', t), s * g('raise', t)])],
                ['antebraco_' + k, 'r', loopOf(length, t => [g('twist2', t), -s * g('bend', t), s * g('elbow', t)])],
                ['mao_' + k, 'r', loopOf(length, t => [0, -s * g('fold', t), s * g('drop', t)])],
                ...[1, 2, 3, 4].map(i => ['dedo' + i + '_' + k, 'r', loopOf(length, t => [0, s * g('close', t) * (i - 1), s * g('flex', t) * (1 + i * 0.2)])])];
        });
        const neck = (length, f) => [1, 2, 3, 4, 5, 6].map(i => ['pescoco' + i, 'r', loopOf(length, t => f(i, t))]);
        const tail = (length, much, late, down = () => 0) => [1, 2, 3, 4, 5, 6, 7, 8].map(i => ['cauda' + i, 'r', loopOf(length, t => [down(i, t), much * (0.35 + i * 0.13) * wave(t, late * i), 0])]);

        // the wings half open over the back, as on the sheet
        const STAND = {raise: 56, twist: 34, sweep: 8, elbow: 14, bend: -8, fold: 74, close: 2};
        animation('parado', 6, true, [
            ['corpo', 'p', loopOf(6, t => [0, 0.45 * wave(t, 0.1), 0])],
            ...neck(6, (i, t) => [0.9 * wave(t, 0.03 * i), 1.5 * wave(t, 0.4 + 0.05 * i), 0]),
            ['cabeca', 'r', loopOf(6, t => [-2.5 * wave(t, 0.12), 3 * wave(t, 0.75), 1.5 * wave(t, 0.6)])],
            ['mandibula', 'r', loopOf(6, t => [-19 - 3 * wave(t, 0.2), 0, 0])],
            ...wings(6, STAND, t => ({raise: 2 * wave(t, 0.12), fold: 2.5 * wave(t, 0.2), flex: 1.5 * wave(t, 0.26)})), ...tail(6, 5, 0.06)]);

        // walking: heavy, the legs in crossed pairs, each on the ground six tenths of the time; the soles stay level
        const leg = t => { const u = ((t % 1) + 1) % 1; return u < 0.6 ? [22 - 44 * u / 0.6, 0] : [-22 + 44 * (u - 0.6) / 0.4, Math.sin(Math.PI * (u - 0.6) / 0.4)]; };
        const step = (a, b, c, at, way) => [[a, 'r', loopOf(2.2, t => { const [s, up] = leg(t + at); return [s + way * 20 * up, 0, 0]; }, 12)],
            [b, 'r', loopOf(2.2, t => [-way * 44 * leg(t + at)[1], 0, 0], 12)],
            [c, 'r', loopOf(2.2, t => { const [s, up] = leg(t + at); return [-s + way * 12 * up, 0, 0]; }, 12)]];
        animation('andar', 2.2, true, [
            ['corpo', 'p', loopOf(2.2, t => [0, 0.9 * wave(2 * t, 0.1) - 0.8, 0])], ['corpo', 'r', loopOf(2.2, t => [0.6 * wave(2 * t, 0.2), 2.2 * wave(t, 0.1), 2.2 * wave(t, 0.2)])],
            ...neck(2.2, (i, t) => [(i < 3 ? -4 : i > 4 ? 4 : 0) + 1.4 * wave(2 * t, 0.12 + 0.05 * i), -1.2 * wave(t, 0.1 + 0.05 * i), 0]),
            ['cabeca', 'r', loopOf(2.2, t => [-2 * wave(2 * t, 0.42), 2 * wave(t, 0.4), 0])], ['mandibula', 'r', loopOf(2.2, t => [-17 - 2 * wave(2 * t, 0.4), 0, 0])],
            ...step('frente_E', 'canela_frente_E', 'pata_frente_E', 0, 1), ...step('tras_D', 'canela_tras_D', 'pata_tras_D', 0.08, 1),
            ...step('frente_D', 'canela_frente_D', 'pata_frente_D', 0.5, 1), ...step('tras_E', 'canela_tras_E', 'pata_tras_E', 0.58, 1),
            ...wings(2.2, {...STAND, raise: 52, fold: 84}, t => ({raise: 2.5 * wave(2 * t, 0.2), fold: 3 * wave(2 * t, 0.3), flex: 2 * wave(2 * t, 0.36)})), ...tail(2.2, 8, 0.08)]);

        // on the wing the neck reaches out in an S, the legs are drawn up and the tail streams behind
        const reach = [-24, -16, -12, -4, 6, 14];
        const air = (length, sway) => [
            ...neck(length, (i, t) => [reach[i - 1] + sway * wave(t, 0.1 + 0.05 * i), 0, 0]),
            ['cabeca', 'r', loopOf(length, t => [27 - 2 * sway * wave(t, 0.36), 0, 0])], ['mandibula', 'r', loopOf(length, t => [-14 - 2 * wave(t, 0.3), 0, 0])],
            ...['E', 'D'].flatMap((k, i) => [['frente_' + k, 'r', loopOf(length, t => [-50 + 3 * wave(t, 0.2 + 0.1 * i), 0, 0])], ['canela_frente_' + k, 'r', still(length, -22 - 6 * i, 0, 0)],
                ['pata_frente_' + k, 'r', still(length, -26, 0, 0)], ['tras_' + k, 'r', loopOf(length, t => [-62 + 3 * wave(t, 0.3 + 0.1 * i), 0, 0])],
                ['canela_tras_' + k, 'r', still(length, -16 + 5 * i, 0, 0)], ['pata_tras_' + k, 'r', still(length, -34, 0, 0)]]),
            ...tail(length, 1.5, 0.1, (i, t) => [-22, -10, -4, 6, 10, 10, 8, 6][i - 1] + (1 + i * 0.6) * sway * wave(t, 0.14 + 0.07 * i))];
        // the beat: the upper arm leads, the elbow comes after it, the hand last, closing a little on the way up; the body sinks as they rise
        animation('voar', 2, true, [
            ['corpo', 'p', loopOf(2, t => [0, -4 * wave(t, 0.06), 0], 12)], ['corpo', 'r', loopOf(2, t => [2.5 * wave(t, 0.22), 0, 0], 12)],
            ...wings(2, {raise: 8, sweep: -6, elbow: 2, fold: -4, twist: 4}, t => ({raise: 34 * wave(t, 0.02), twist: -9 * wave(t, 0.27), elbow: 20 * wave(t, 0.14),
                fold: 15 * Math.max(0, wave(t, 0.84)), bend: 6 * Math.max(0, wave(t, 0.8)), drop: 22 * wave(t, 0.24), flex: 7 * wave(t, 0.34)})), ...air(2, 1.6)]);
        animation('planar', 4, true, [
            ['corpo', 'p', loopOf(4, t => [0, -0.8 * wave(t, 0.1), 0])],
            ...wings(4, {raise: 11, sweep: -4, elbow: -5, fold: -2, drop: -4}, t => ({raise: 2 * wave(t, 0.1), elbow: 1.5 * wave(t, 0.2), drop: 3 * wave(t, 0.3), flex: 2.5 * wave(t, 0.4)})), ...air(4, 0.7)]);

        // lying like a sphinx: the hind legs folded under it, the forearms before it, the wings closed along its sides
        animation('deitar', 6, true, [
            ['corpo', 'p', loopOf(6, t => [0, -27.5 + 0.35 * wave(t, 0.1), 0])],
            ...neck(6, (i, t) => [[-6, -8, -8, -6, 2, 6][i - 1] + 0.8 * wave(t, 0.04 * i), 2 * wave(t, 0.4 + 0.05 * i), 0]),
            ['cabeca', 'r', loopOf(6, t => [14 - 2 * wave(t, 0.2), 4 * wave(t, 0.75), 0])], ['mandibula', 'r', loopOf(6, t => [-3 - 2 * wave(t, 0.2), 0, 0])],
            ...['E', 'D'].flatMap((k, i) => { const s = i ? -1 : 1; return [
                ['frente_' + k, 'r', still(6, -58, 0, s * 4)], ['canela_frente_' + k, 'r', still(6, 146 - 4 * i, 0, 0)], ['pata_frente_' + k, 'r', still(6, -88 + 4 * i, 0, 0)],
                ['tras_' + k, 'r', still(6, 76, 0, s * 10)], ['canela_tras_' + k, 'r', still(6, -152, 0, 0)], ['pata_tras_' + k, 'r', still(6, 76, 0, -s * 10)]]; }),
            ...wings(6, {raise: 34, twist: 66, sweep: 40, elbow: -6, bend: -26, fold: 104, close: 17}, t => ({raise: 1.5 * wave(t, 0.12), fold: 1.5 * wave(t, 0.2)})),
            ...tail(6, 3, 0.06, i => [-22, -13, -4, 7, 13, 13, 11, 8][i - 1] * 0.95)]);

        // the roar: drawn back and down, wings half closing; then up and out with everything, held, shaking; then it settles
        const roar = (bone, keys) => [bone, 'r', keys.map(([time, ...v]) => [time, ...v])];
        animation('rugir', 3, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.55, 0, -2.5, 3], [0.95, 0, 1.5, -3], [2.2, 0, 1, -2.5], [3, 0, 0, 0]]],
            roar('corpo', [[0, 0, 0, 0], [0.55, -4, 0, 0], [0.95, 6, 0, 0], [2.2, 5, 0, 0], [3, 0, 0, 0]]),
            ...[1, 2, 3, 4, 5, 6].map(i => roar('pescoco' + i, [[0, 0, 0, 0], [0.5 + i * 0.02, [8, 6, 4, -4, -10, -14][i - 1], 0, 0], [0.92 + i * 0.03, [-10, -8, -6, -2, 4, 8][i - 1], 0, 0],
                [1.4, [-9, -8, -6, -2, 4, 8][i - 1], 2, 0], [1.9, [-9, -7, -5, -2, 4, 8][i - 1], -2, 0], [2.3, [-8, -6, -5, -2, 3, 6][i - 1], 0, 0], [3, 0, 0, 0]])),
            roar('cabeca', [[0, 0, 0, 0], [0.55, -18, 0, 0], [1, 12, 0, 0], ...Array.from({length: 10}, (_, i) => [1.1 + i * 0.12, 12 + (i % 2 ? 1.5 : -1.5), 0, i % 2 ? 2 : -2]), [2.4, 8, 0, 0], [3, 0, 0, 0]]),
            roar('mandibula', [[0, 0, 0, 0], [0.5, 9, 0, 0], [0.95, -30, 0, 0], ...Array.from({length: 10}, (_, i) => [1.05 + i * 0.12, i % 2 ? -34 : -30, 0, 0]), [2.4, -20, 0, 0], [3, 0, 0, 0]]),
            ...[['E', 1], ['D', -1]].flatMap(([k, s]) => [
                roar('asa_' + k, [[0, 0, 0, 0], [0.55, 6, -s * 8, s * -12], [1.05, -12, s * 6, s * 10], [2.2, -11, s * 6, s * 8], [3, 0, 0, 0]]),
                roar('mao_' + k, [[0, 0, 0, 0], [0.6, 0, -s * 16, 0], [1.15, 0, s * 44, 0], [1.6, 0, s * 38, s * 3], [2.25, 0, s * 38, -s * 3], [3, 0, 0, 0]])])]);
        // the breath: the head drawn back, thrown forward; the balls leave from 0.45 s on
        animation('cuspir', 1.3, false, [
            ...[1, 2, 3, 4, 5, 6].map(i => roar('pescoco' + i, [[0, 0, 0, 0], [0.33, [6, 6, 4, 0, -4, -6][i - 1], 0, 0], [0.5, [-8, -7, -5, -2, 3, 5][i - 1], 0, 0], [0.9, [-7, -6, -5, -2, 3, 5][i - 1], 0, 0], [1.3, 0, 0, 0]])),
            roar('cabeca', [[0, 0, 0, 0], [0.33, -10, 0, 0], [0.5, 11, 0, 0], [0.9, 10, 0, 0], [1.3, 0, 0, 0]]),
            roar('mandibula', [[0, 0, 0, 0], [0.3, 7, 0, 0], [0.46, -30, 0, 0], [0.9, -28, 0, 0], [1.3, 0, 0, 0]])]);
    });
})()
