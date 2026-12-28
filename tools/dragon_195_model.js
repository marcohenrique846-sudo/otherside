// 1.95.0: the dragon of the Nether in Blockbench, see dragon_195_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open. Every posture holds the wings folded or spread by itself; the game fades one into the other.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('nether_dragon', ({animation, loopOf, wave, still}) => {
        // the wings: how far the arm is raised, how far the hand is folded back, plus what moves
        const wings = (length, raise, fold, back, move = () => [0, 0]) => [
            ['asa_E', 'r', loopOf(length, t => [0, -back, raise + move(t)[0]])], ['asa_D', 'r', loopOf(length, t => [0, back, -raise - move(t)[0]])],
            ['mao_E', 'r', loopOf(length, t => [0, -fold - move(t)[1], 3])], ['mao_D', 'r', loopOf(length, t => [0, fold + move(t)[1], -3])]];
        const tail = (length, much, late, down = 0) => [1, 2, 3, 4, 5].map(i => ['cauda' + i, 'r', loopOf(length, t => [i === 1 ? down : 0, much * (0.5 + i * 0.22) * wave(t, late * i), 0])]);
        animation('parado', 4, true, [
            ['corpo', 'p', loopOf(4, t => [0, 0.12 * wave(t, 0.1), 0])],
            ['pescoco', 'r', loopOf(4, t => [1.6 * wave(t, 0), 0, 0])], ['pescoco2', 'r', loopOf(4, t => [1.2 * wave(t, 0.08), 0, 0])],
            ['cabeca', 'r', loopOf(4, t => [-2.2 * wave(t, 0.06), 2.5 * wave(t, 0.4), 1.5 * wave(t, 0.6)])],
            ['mandibula', 'r', loopOf(4, t => [-1.5 - 1.5 * wave(t, 0.2), 0, 0])],
            ...wings(4, 50, 68, 10, t => [2 * wave(t, 0.1), 2 * wave(t, 0.2)]), ...tail(4, 7, 0.07)]);
        // walking: the legs go in crossed pairs, each on the ground a little more than half the time
        const leg = t => { const u = ((t % 1) + 1) % 1; return u < 0.56 ? [26 - 52 * u / 0.56, 0] : [-26 + 52 * (u - 0.56) / 0.44, -36 * Math.sin(Math.PI * (u - 0.56) / 0.44)]; };
        const step = (bone, foot, at) => [[bone, 'r', loopOf(0.8, t => [leg(t + at)[0], 0, 0], 10)], [foot, 'r', loopOf(0.8, t => [leg(t + at)[1], 0, 0], 10)]];
        animation('andar', 0.8, true, [
            ['corpo', 'p', loopOf(0.8, t => [0, 0.35 * wave(2 * t, 0.1) - 0.2, 0])], ['corpo', 'r', loopOf(0.8, t => [0, 2.5 * wave(t, 0.1), 2 * wave(t, 0.2)])],
            ['pescoco', 'r', loopOf(0.8, t => [-3 + 2.5 * wave(2 * t, 0.2), -2 * wave(t, 0.1), 0])], ['cabeca', 'r', loopOf(0.8, t => [3 - 2.5 * wave(2 * t, 0.26), -1.5 * wave(t, 0.2), 0])],
            ...step('frente_E', 'pata_frente_E', 0), ...step('tras_D', 'pata_tras_D', 0.06), ...step('frente_D', 'pata_frente_D', 0.5), ...step('tras_E', 'pata_tras_E', 0.56),
            ...wings(0.8, 48, 70, 12, t => [2.5 * wave(2 * t, 0.2), 2.5 * wave(2 * t, 0.3)]), ...tail(0.8, 9, 0.09)]);
        // flying: the arm leads the beat, the hand comes behind it and folds a little on the way up; the body sinks as the wings rise
        const beat = (s, k) => [
            ['asa_' + k, 'r', loopOf(1, t => [-10 * wave(t, 0.3), s * (-8 - 7 * wave(t, 0.05)), s * (8 + 36 * wave(t, 0.05))], 12)],
            ['mao_' + k, 'r', loopOf(1, t => [0, s * (-8 - 16 * Math.max(0, wave(t, 0.86))), s * (-2 + 30 * wave(t, 0.23))], 12)]];
        animation('voar', 1, true, [
            ['corpo', 'p', loopOf(1, t => [0, -1.5 * wave(t, 0.08), 0], 12)], ['corpo', 'r', loopOf(1, t => [2 * wave(t, 0.2), 0, 0], 12)],
            ['pescoco', 'r', loopOf(1, t => [-26 - 3 * wave(t, 0.15), 0, 0])], ['pescoco2', 'r', still(1, 4, 0, 0)], ['cabeca', 'r', loopOf(1, t => [22 + 3 * wave(t, 0.2), 0, 0])],
            ['frente_E', 'r', loopOf(1, t => [-46 + 4 * wave(t, 0.2), 0, 0])], ['frente_D', 'r', loopOf(1, t => [-42 + 4 * wave(t, 0.3), 0, 0])],
            ['pata_frente_E', 'r', still(1, -26, 0, 0)], ['pata_frente_D', 'r', still(1, -30, 0, 0)],
            ['tras_E', 'r', loopOf(1, t => [-54 + 4 * wave(t, 0.3), 0, 0])], ['tras_D', 'r', loopOf(1, t => [-58 + 4 * wave(t, 0.2), 0, 0])],
            ['pata_tras_E', 'r', still(1, -22, 0, 0)], ['pata_tras_D', 'r', still(1, -16, 0, 0)],
            ...beat(1, 'E'), ...beat(-1, 'D'),
            ...[1, 2, 3, 4, 5].map(i => ['cauda' + i, 'r', loopOf(1, t => [(i === 1 ? -12 : i === 2 ? -6 : 1) + (2 + i) * wave(t, 0.12 + 0.1 * i), 0, 0])])]);
        // sitting like a cat: haunches folded under it, the front legs straight, the tail round its side
        animation('sentar', 4, true, [
            ['corpo', 'p', loopOf(4, t => [0, -2.2 + 0.1 * wave(t, 0.1), 1])], ['corpo', 'r', still(4, 34, 0, 0)],
            ['pescoco', 'r', loopOf(4, t => [-14 + 1.4 * wave(t, 0), 0, 0])], ['pescoco2', 'r', still(4, -8, 0, 0)],
            ['cabeca', 'r', loopOf(4, t => [-12 - 1.8 * wave(t, 0.06), 3 * wave(t, 0.4), 3 * wave(t, 0.6)])],
            ['frente_E', 'r', still(4, -30, 0, 0)], ['frente_D', 'r', still(4, -30, 0, 0)], ['pata_frente_E', 'r', still(4, -4, 0, 0)], ['pata_frente_D', 'r', still(4, -4, 0, 0)],
            ['tras_E', 'r', still(4, 52, -10, 0)], ['tras_D', 'r', still(4, 52, 10, 0)], ['pata_tras_E', 'r', still(4, -86, 0, 0)], ['pata_tras_D', 'r', still(4, -86, 0, 0)],
            ['tras_E', 'p', still(4, 0, 2.6, 0.8)], ['tras_D', 'p', still(4, 0, 2.6, 0.8)], ['pata_tras_E', 'p', still(4, 0, 1.7, -0.7)], ['pata_tras_D', 'p', still(4, 0, 1.7, -0.7)],
            ...wings(4, 42, 78, 22, t => [1.5 * wave(t, 0.1), 1.5 * wave(t, 0.2)]),
            ['cauda1', 'r', still(4, -38, 18, 0)], ['cauda2', 'r', still(4, -6, 26, 0)], ['cauda3', 'r', loopOf(4, t => [0, 28 + 3 * wave(t, 0.1), 0])],
            ['cauda4', 'r', loopOf(4, t => [6, 28 + 6 * wave(t, 0.2), 0])], ['cauda5', 'r', loopOf(4, t => [6, 22 + 10 * wave(t, 0.3), 0])]]);
        // the warning: low in front, the head stretched out, the jaw open and shaking, the wings lifted to look bigger
        animation('rosnar', 1.2, true, [
            ['corpo', 'p', loopOf(1.2, t => [0, -1, 0.6])], ['corpo', 'r', loopOf(1.2, t => [-6, 0, 0.7 * wave(3 * t, 0)])],
            ['pescoco', 'r', loopOf(1.2, t => [-30 + 2 * wave(t, 0), 0, 0])], ['pescoco2', 'r', still(1.2, 6, 0, 0)],
            ['cabeca', 'r', loopOf(1.2, t => [24 + 1.5 * wave(t, 0.1), 0, 1.6 * wave(4 * t, 0)], 16)], ['mandibula', 'r', loopOf(1.2, t => [-19 - 3 * wave(4 * t, 0.1), 0, 0], 16)],
            ['frente_E', 'r', still(1.2, 16, 0, 0)], ['frente_D', 'r', still(1.2, 10, 0, 0)], ['pata_frente_E', 'r', still(1.2, -12, 0, 0)], ['pata_frente_D', 'r', still(1.2, -6, 0, 0)],
            ['tras_E', 'r', still(1.2, 4, 0, 0)], ['tras_D', 'r', still(1.2, 10, 0, 0)], ['pata_tras_D', 'r', still(1.2, -5, 0, 0)],
            ['frente_E', 'p', still(1.2, 0, 1.6, 0)], ['frente_D', 'p', still(1.2, 0, 1.6, 0)], ['tras_E', 'p', still(1.2, 0, 0.5, 0)], ['tras_D', 'p', still(1.2, 0, 0.5, 0)],
            ...wings(1.2, 58, 34, 4, t => [3 * wave(t, 0.1), 3 * wave(t, 0.2)]), ...tail(1.2, 12, 0.08, -10)]);
        // 1.98.0: dancing to a note block or a jukebox. Two beats a bar: it bounces low on each, sways from one side to the other, stamps
        // the feet in crossed pairs, half opens its wings on the beat; head, tail and hands of the wings come behind the body
        const bar = 1.2, bounce = (t, at) => Math.abs(Math.sin(Math.PI * 2 * (t - at)));
        const stamp = (t, at) => { const u = ((t - at) % 1 + 1) % 1; return u < 0.32 ? Math.sin(Math.PI * u / 0.32) : 0; };
        const foot = (up, down, at, k) => [[up, 'r', loopOf(bar, t => [k * 30 * stamp(t, at), 0, 0], 16)], [down, 'r', loopOf(bar, t => [-46 * stamp(t, at), 0, 0], 16)]];
        animation('dancar', bar, true, [
            ['corpo', 'p', loopOf(bar, t => [1.5 * wave(t, 0), -0.2 + 2 * bounce(t, 0.02), 0], 16)],
            ['corpo', 'r', loopOf(bar, t => [2.5 * wave(2 * t, 0.1), 9 * wave(t, 0.06), -7 * wave(t, 0)], 16)],
            ['pescoco', 'r', loopOf(bar, t => [6 + 7 * wave(2 * t, 0.16), -10 * wave(t, 0.1), 5 * wave(t, 0.08)], 16)],
            ['pescoco2', 'r', loopOf(bar, t => [4 * wave(2 * t, 0.22), 0, 5 * wave(t, 0.14)], 16)],
            ['cabeca', 'r', loopOf(bar, t => [-6 - 9 * wave(2 * t, 0.28), 6 * wave(t, 0.18), 15 * wave(t, 0.16)], 16)],
            ['mandibula', 'r', loopOf(bar, t => [-7 - 7 * wave(2 * t, 0.3), 0, 0], 16)],
            ...foot('frente_E', 'pata_frente_E', 0.0, 1), ...foot('tras_D', 'pata_tras_D', 0.05, 0.8), ...foot('frente_D', 'pata_frente_D', 0.5, 1), ...foot('tras_E', 'pata_tras_E', 0.55, 0.8),
            ...wings(bar, 38, 46, 8, t => [16 * wave(2 * t, 0.12), -18 * wave(2 * t, 0.2)]),
            ...[1, 2, 3, 4, 5].map(i => ['cauda' + i, 'r', loopOf(bar, t => [i === 1 ? -8 : 2 * wave(2 * t, 0.1 * i), (9 + 4 * i) * wave(t, 0.1 + 0.07 * i), 0], 16)])]);
        // the breath: head drawn back, chest full, then thrown forward; the ball leaves at 0.45 s
        animation('cuspir', 0.9, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.3, 0, 0.3, 1.2], [0.45, 0, -0.3, -1.4], [0.9, 0, 0, 0]]],
            ['pescoco', 'r', [[0, 0, 0, 0], [0.3, 22, 0, 0], [0.45, -20, 0, 0], [0.58, -24, 0, 0], [0.9, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.3, -14, 0, 0], [0.45, 18, 0, 0], [0.58, 22, 0, 0], [0.9, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.28, -6, 0, 0], [0.42, -36, 0, 0], [0.6, -34, 0, 0], [0.9, 0, 0, 0]]]]);
    });
})()
