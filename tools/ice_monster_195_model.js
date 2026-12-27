// 1.95.0: the ice monster in Blockbench, see ice_monster_195_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('ice_monster', ({animation, loopOf, wave, still}) => {
        // standing: a slow heavy breath, the arms hanging forward, the jaw working, the claws opening and closing
        animation('parado', 4, true, [
            ['corpo', 'p', loopOf(4, t => [0, 0.35 * wave(t, 0.1), 0])],
            ['tronco', 'r', loopOf(4, t => [-7 + 1.4 * wave(t, 0), 0, 0.8 * wave(t, 0.3)])],
            ['pescoco', 'r', loopOf(4, t => [2 - 1.2 * wave(t, 0.1), 0, 0])],
            ['cabeca', 'r', loopOf(4, t => [5 - 1.2 * wave(t, 0.16), 2 * wave(t, 0.4), 1.6 * wave(t, 0.55)])],
            ['mandibula', 'r', [[0, 0, 0, 0], [1.2, -5, 0, 0], [1.5, 0, 0, 0], [1.7, -3, 0, 0], [2.4, 0, 0, 0], [4, 0, 0, 0]]],
            ['braco_E', 'r', loopOf(4, t => [6 + 1.8 * wave(t, 0.12), 0, 0.8 * wave(t, 0.1)])],
            ['braco_D', 'r', loopOf(4, t => [6 + 1.8 * wave(t, 0.2), 0, -0.8 * wave(t, 0.18)])],
            ['antebraco_E', 'r', loopOf(4, t => [13 + 2.2 * wave(t, 0.2), 0, 0])],
            ['antebraco_D', 'r', loopOf(4, t => [13 + 2.2 * wave(t, 0.28), 0, 0])],
            ['mao_E', 'r', loopOf(4, t => [6 * wave(t, 0.3), 0, 4 * wave(t, 0.35)])],
            ['mao_D', 'r', loopOf(4, t => [6 * wave(t, 0.38), 0, -4 * wave(t, 0.43)])]]);
        // a shambling walk: the weight falls from one leg to the other, the head behind it, the long arms drag along
        const leg = t => { const u = ((t % 1) + 1) % 1; return u < 0.6 ? [24 - 48 * u / 0.6, 0] : [-24 + 48 * (u - 0.6) / 0.4, -34 * Math.sin(Math.PI * (u - 0.6) / 0.4)]; };
        animation('andar', 1.4, true, [
            ['corpo', 'p', loopOf(1.4, t => [0.9 * wave(t, 0.05), -0.9 + 0.8 * wave(2 * t, 0.1), 0], 12)],
            ['corpo', 'r', loopOf(1.4, t => [0, 5 * wave(t, 0.25), 2.6 * wave(t, 0.05)], 12)],
            ['tronco', 'r', loopOf(1.4, t => [-10 + 1.8 * wave(2 * t, 0.2), -9 * wave(t, 0.27), -2.4 * wave(t, 0.1)], 12)],
            ['cabeca', 'r', loopOf(1.4, t => [8 - 2.2 * wave(2 * t, 0.3), 4 * wave(t, 0.3), 3 * wave(t, 0.2)], 12)],
            ['mandibula', 'r', loopOf(1.4, t => [-3 - 3 * wave(2 * t, 0.35), 0, 0], 12)],
            ['perna_E', 'r', loopOf(1.4, t => [leg(t)[0], 0, 0], 12)], ['canela_E', 'r', loopOf(1.4, t => [leg(t)[1], 0, 0], 12)],
            ['perna_D', 'r', loopOf(1.4, t => [leg(t + 0.5)[0], 0, 0], 12)], ['canela_D', 'r', loopOf(1.4, t => [leg(t + 0.5)[1], 0, 0], 12)],
            ['braco_E', 'r', loopOf(1.4, t => [8 - 18 * wave(t, 0.29), 0, 1], 12)], ['braco_D', 'r', loopOf(1.4, t => [8 + 18 * wave(t, 0.29), 0, -1], 12)],
            ['antebraco_E', 'r', loopOf(1.4, t => [18 - 9 * wave(t, 0.37), 0, 0], 12)], ['antebraco_D', 'r', loopOf(1.4, t => [18 + 9 * wave(t, 0.37), 0, 0], 12)],
            ['mao_E', 'r', loopOf(1.4, t => [-8 * wave(t, 0.45), 0, 0], 12)], ['mao_D', 'r', loopOf(1.4, t => [8 * wave(t, 0.45), 0, 0], 12)]]);
        // the throw: it turns away and lifts its right arm back behind its head, then the whole body whips round; the ball leaves at 0.65 s
        animation('arremessar', 1.2, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.4, 0, -0.8, 1.8], [0.65, 0, -0.4, -2.6], [0.85, 0, -0.8, -2], [1.2, 0, 0, 0]]],
            ['tronco', 'r', [[0, 0, 0, 0], [0.4, 12, 24, 5], [0.62, -12, -22, -5], [0.78, -18, -27, -5], [1.2, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.4, -6, -20, 0], [0.62, 6, 18, 0], [0.8, 10, 20, 0], [1.2, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.4, -10, 0, 0], [0.62, -30, 0, 0], [0.8, -24, 0, 0], [1.2, 0, 0, 0]]],
            ['braco_D', 'r', [[0, 0, 0, 0], [0.18, -16, 0, -6], [0.42, 196, 0, -18], [0.55, 170, 0, -10], [0.68, 62, 0, 6], [0.85, 26, 0, 10], [1.2, 0, 0, 0]]],
            ['antebraco_D', 'r', [[0, 0, 0, 0], [0.42, 62, 0, 0], [0.56, 70, 0, 0], [0.66, 6, 0, 0], [0.85, 14, 0, 0], [1.2, 0, 0, 0]]],
            ['mao_D', 'r', [[0, 0, 0, 0], [0.45, 26, 0, 0], [0.6, 34, 0, 0], [0.7, -26, 0, 0], [0.9, -12, 0, 0], [1.2, 0, 0, 0]]],
            ['braco_E', 'r', [[0, 0, 0, 0], [0.4, 48, 0, 16], [0.62, -18, 0, 20], [0.85, -24, 0, 14], [1.2, 0, 0, 0]]],
            ['perna_D', 'r', [[0, 0, 0, 0], [0.4, -12, 0, 0], [0.7, -16, 0, 0], [1.2, 0, 0, 0]]],
            ['perna_E', 'r', [[0, 0, 0, 0], [0.4, 16, 0, 0], [0.7, 14, 0, 0], [1.2, 0, 0, 0]]],
            ['canela_D', 'r', [[0, 0, 0, 0], [0.4, -8, 0, 0], [0.7, -14, 0, 0], [1.2, 0, 0, 0]]]]);
        // the claws: both arms up and out, then down across, one just behind the other; they land at 0.35 s
        animation('golpear', 0.9, false, [
            ['corpo', 'p', [[0, 0, 0, 0], [0.2, 0, 0.6, 1.6], [0.35, 0, -1, -3.4], [0.55, 0, -1, -2.6], [0.9, 0, 0, 0]]],
            ['tronco', 'r', [[0, 0, 0, 0], [0.2, 14, -7, 0], [0.35, -20, 9, 0], [0.5, -23, 6, 0], [0.9, 0, 0, 0]]],
            ['cabeca', 'r', [[0, 0, 0, 0], [0.2, -10, 0, 0], [0.35, 14, 0, 5], [0.55, 14, 0, 3], [0.9, 0, 0, 0]]],
            ['mandibula', 'r', [[0, 0, 0, 0], [0.18, -34, 0, 0], [0.38, -30, 0, 0], [0.5, -4, 0, 0], [0.9, 0, 0, 0]]],
            ['braco_D', 'r', [[0, 0, 0, 0], [0.2, 150, 0, -34], [0.35, 52, 0, 14], [0.5, 24, 0, 18], [0.9, 0, 0, 0]]],
            ['braco_E', 'r', [[0, 0, 0, 0], [0.24, 138, 0, 32], [0.41, 50, 0, -12], [0.55, 22, 0, -16], [0.9, 0, 0, 0]]],
            ['antebraco_D', 'r', [[0, 0, 0, 0], [0.2, 44, 0, 0], [0.35, 4, 0, 0], [0.5, 12, 0, 0], [0.9, 0, 0, 0]]],
            ['antebraco_E', 'r', [[0, 0, 0, 0], [0.24, 44, 0, 0], [0.41, 4, 0, 0], [0.55, 12, 0, 0], [0.9, 0, 0, 0]]],
            ['mao_D', 'r', [[0, 0, 0, 0], [0.2, 30, 0, 0], [0.38, -28, 0, 0], [0.9, 0, 0, 0]]],
            ['mao_E', 'r', [[0, 0, 0, 0], [0.24, 30, 0, 0], [0.44, -28, 0, 0], [0.9, 0, 0, 0]]]]);
    });
})()
