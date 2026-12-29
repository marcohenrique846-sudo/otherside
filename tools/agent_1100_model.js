// 1.100.0: the Agent B-75 in Blockbench, see agent_1100_model.py and mob_model.js. Evaluate it whole inside Blockbench with a
// "modded_entity" project open. The times of its blows are in AgentB75Entity too: change both.
(() => {
    const build = eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mob_model.js', 'utf8'));
    return build('agent_b75', ({animation, loopOf, wave}) => {
        // poses: bone -> [x, y, z] degrees, or 'bone.p' -> units; what a pose leaves out is at rest
        const poses = (title, length, loop, keys) => {
            const channels = new Set(keys.flatMap(([, pose]) => Object.keys(pose)));
            animation(title, length, loop, [...channels].map(c => {
                const [bone, p] = c.split('.');
                return [bone, p || 'r', keys.map(([t, pose]) => [t, ...(pose[c] || [0, 0, 0])])];
            }));
        };
        const mix = (...all) => Object.assign({}, ...all);
        // powered down: on one knee, a fist to the ground, the head hanging
        const kneel = {
            'body.p': [0, -11.6, 0], body: [-6, 0, 0], up: [-24, 0, 0], head: [-26, 0, 0],
            leg_E: [92, 0, 0], shin_E: [-88, 0, 0], leg_D: [-2, 0, 0], shin_D: [-84, 0, 0], foot_D: [-30, 0, 0],
            arm_D: [31, 0, 4], fore_D: [6, 0, 0], arm_E: [44, 0, -6], fore_E: [58, 0, 0], hand_E: [-20, 0, 0]
        };
        const crouch = {
            'body.p': [0, -5, 1], up: [-18, 0, 0], head: [14, 0, 0], leg_E: [36, 0, 0], shin_E: [-62, 0, 0], foot_E: [26, 0, 0],
            leg_D: [36, 0, 0], shin_D: [-62, 0, 0], foot_D: [26, 0, 0]
        };
        animation('sentado', 5, true, Object.entries(kneel).map(([c, v]) => {
            const [bone, p] = c.split('.');
            return [bone, p || 'r', loopOf(5, t => bone === 'up' ? [v[0] + 0.6 * wave(t, 0), v[1], v[2]] : bone === 'head' ? [v[0] - 0.8 * wave(t, 0.1), v[1], v[2]] : v, 4)];
        }));
        // it wakes: a jolt, the head comes up first, a push off the ground, it overshoots and settles with its shoulders squared
        poses('levantar', 2, false, [
            [0, kneel], [0.25, mix(kneel, {head: [-14, 0, 3], up: [-21, 0, 1]})], [0.35, mix(kneel, {head: [-22, 0, -2]})],
            [0.7, mix(kneel, {head: [16, 0, 0], up: [-28, 0, 0], 'body.p': [0, -12.4, 0]})],
            [1.2, {'body.p': [0, -5, -1], up: [-22, 0, 0], head: [22, 0, 0], leg_E: [44, 0, 0], shin_E: [-52, 0, 0], leg_D: [8, 0, 0], shin_D: [-46, 0, 0], foot_D: [8, 0, 0], arm_D: [16, 0, -8], arm_E: [22, 0, 8], fore_D: [16, 0, 0], fore_E: [26, 0, 0]}],
            [1.55, {'body.p': [0, 0.6, 0], up: [9, 0, 0], head: [-9, 0, 0], arm_D: [-20, 0, -14], arm_E: [-20, 0, 14], fore_D: [34, 0, 0], fore_E: [34, 0, 0], vent_E: [0, 34, 0], vent_D: [0, -34, 0]}],
            [1.8, {up: [-3, 0, 0], head: [3, 0, 0], arm_D: [4, 0, -3], arm_E: [4, 0, 3], vent_E: [0, 10, 0], vent_D: [0, -10, 0]}], [2, {}]]);
        poses('sentar', 2, false, [
            [0, {}], [0.4, {up: [-6, 0, 0], head: [-8, 0, 0]}],
            [1.0, mix(crouch, {arm_D: [18, 0, -4], arm_E: [22, 0, 4]})],
            [1.35, mix(kneel, {'body.p': [0, -12.6, 0], up: [-30, 0, 0]})], [1.55, mix(kneel, {'body.p': [0, -11.2, 0], up: [-22, 0, 0], head: [-14, 0, 0]})],
            [1.8, mix(kneel, {head: [-30, 0, 0]})], [2, kneel]]);
        // worn out: bent over, its arms hanging, the plates of the back open to let the heat go; it heaves
        animation('cansado', 5, true, [
            ['body', 'p', loopOf(5, t => [0, -2.6 + 0.9 * wave(3 * t, 0), 0], 18)],
            ['up', 'r', loopOf(5, t => [-34 + 5 * wave(3 * t, 0.05), 2 * wave(t, 0), 1.5 * wave(t, 0.2)], 18)],
            ['head', 'r', loopOf(5, t => [-6 + 5 * wave(3 * t, 0.16), 6 * wave(t, 0.1), 0], 18)],
            ['mask', 'r', loopOf(5, t => [-5 - 5 * wave(3 * t, 0.2), 0, 0], 18)],
            ['arm_E', 'r', loopOf(5, t => [34 - 5 * wave(3 * t, 0.12), 0, 2], 18)], ['arm_D', 'r', loopOf(5, t => [30 - 5 * wave(3 * t, 0.18), 0, -2], 18)],
            ['fore_E', 'r', loopOf(5, t => [8 + 4 * wave(3 * t, 0.2), 0, 0], 18)], ['fore_D', 'r', loopOf(5, t => [12 + 4 * wave(3 * t, 0.26), 0, 0], 18)],
            ['vent_E', 'r', loopOf(5, t => [0, 40 + 7 * wave(3 * t, 0), 0], 18)], ['vent_D', 'r', loopOf(5, t => [0, -40 - 7 * wave(3 * t, 0), 0], 18)],
            ['leg_E', 'r', loopOf(5, () => [22, 0, 2], 2)], ['shin_E', 'r', loopOf(5, () => [-34, 0, 0], 2)], ['foot_E', 'r', loopOf(5, () => [12, 0, 0], 2)],
            ['leg_D', 'r', loopOf(5, () => [14, 0, -4], 2)], ['shin_D', 'r', loopOf(5, () => [-28, 0, 0], 2)], ['foot_D', 'r', loopOf(5, () => [14, 0, 0], 2)]]);
        // standing: the weight of it, breathing through the grille; the fists never quite still
        animation('parado', 4, true, [
            ['body', 'p', loopOf(4, t => [0, 0.25 * wave(t, 0.1), 0])],
            ['up', 'r', loopOf(4, t => [-2 + 1.2 * wave(t, 0), 0, 0.5 * wave(t, 0.3)])],
            ['head', 'r', loopOf(4, t => [1 - 1 * wave(t, 0.12), 0, 0])],
            ['mask', 'r', loopOf(4, t => [-1.5 - 1.5 * wave(t, 0.1), 0, 0])],
            ['arm_E', 'r', loopOf(4, t => [2 + 1.4 * wave(t, 0.12), 0, 1 + 0.8 * wave(t, 0.1)])], ['arm_D', 'r', loopOf(4, t => [1 + 1.4 * wave(t, 0.2), 0, -1 - 0.8 * wave(t, 0.18)])],
            ['fore_E', 'r', loopOf(4, t => [8 + 1.6 * wave(t, 0.2), 0, 0])], ['fore_D', 'r', loopOf(4, t => [10 + 1.6 * wave(t, 0.28), 0, 0])],
            ['hand_E', 'r', loopOf(4, t => [3 * wave(t, 0.3), 0, 0])], ['hand_D', 'r', loopOf(4, t => [3 * wave(t, 0.4), 0, 0])]]);
        // a heavy march: the heel strikes, the body drops into the step, the shoulders turn against the hips
        const leg = t => { const u = ((t % 1) + 1) % 1; return u < 0.6 ? [26 - 50 * u / 0.6, -4] : [-24 + 50 * (u - 0.6) / 0.4, -4 - 44 * Math.sin(Math.PI * (u - 0.6) / 0.4)]; };
        animation('andar', 1.2, true, [
            ['body', 'p', loopOf(1.2, t => [0.7 * wave(t, 0.05), -0.9 + 0.9 * wave(2 * t, 0.12), 0], 12)],
            ['body', 'r', loopOf(1.2, t => [0, 6 * wave(t, 0.25), 1.8 * wave(t, 0.05)], 12)],
            ['up', 'r', loopOf(1.2, t => [-6 + 1.6 * wave(2 * t, 0.2), -11 * wave(t, 0.27), -1.8 * wave(t, 0.1)], 12)],
            ['head', 'r', loopOf(1.2, t => [5 - 1.6 * wave(2 * t, 0.3), 5 * wave(t, 0.3), 0], 12)],
            ['leg_E', 'r', loopOf(1.2, t => [leg(t)[0], 0, 0], 12)], ['shin_E', 'r', loopOf(1.2, t => [leg(t)[1], 0, 0], 12)], ['foot_E', 'r', loopOf(1.2, t => [-0.4 * leg(t)[0], 0, 0], 12)],
            ['leg_D', 'r', loopOf(1.2, t => [leg(t + 0.5)[0], 0, 0], 12)], ['shin_D', 'r', loopOf(1.2, t => [leg(t + 0.5)[1], 0, 0], 12)], ['foot_D', 'r', loopOf(1.2, t => [-0.4 * leg(t + 0.5)[0], 0, 0], 12)],
            ['arm_E', 'r', loopOf(1.2, t => [2 - 22 * wave(t, 0.29), 0, 2], 12)], ['arm_D', 'r', loopOf(1.2, t => [2 + 22 * wave(t, 0.29), 0, -2], 12)],
            ['fore_E', 'r', loopOf(1.2, t => [16 - 10 * wave(t, 0.37), 0, 0], 12)], ['fore_D', 'r', loopOf(1.2, t => [16 + 10 * wave(t, 0.37), 0, 0], 12)]]);
        // the right fist: drawn far back, then straight through, the whole trunk behind it; it lands at 0.6 s
        poses('soco', 1, false, [
            [0, {}], [0.4, {'body.p': [0, -1.2, 2.2], body: [0, 10, 0], up: [4, 34, -3], head: [0, -34, 0], arm_D: [-34, 0, -16], fore_D: [104, 0, 0], arm_E: [46, 0, 10], fore_E: [44, 0, 0], leg_D: [-14, 0, 0], shin_D: [-10, 0, 0], leg_E: [16, 0, 0], shin_E: [-10, 0, 0]}],
            [0.48, {'body.p': [0, -1.4, 2.4], body: [0, 11, 0], up: [5, 37, -3], head: [0, -36, 0], arm_D: [-38, 0, -16], fore_D: [108, 0, 0], arm_E: [48, 0, 10], fore_E: [46, 0, 0], leg_D: [-14, 0, 0], shin_D: [-10, 0, 0], leg_E: [16, 0, 0], shin_E: [-10, 0, 0]}],
            [0.6, {'body.p': [0, -2.4, -5], body: [0, -12, 0], up: [-16, -38, 3], head: [12, 44, 0], arm_D: [104, 0, 14], fore_D: [4, 0, 0], arm_E: [-26, 0, 12], fore_E: [56, 0, 0], leg_D: [22, 0, 0], shin_D: [-22, 0, 0], leg_E: [-20, 0, 0], shin_E: [-12, 0, 0]}],
            [0.72, {'body.p': [0, -2.6, -5.4], body: [0, -14, 0], up: [-19, -43, 3], head: [14, 50, 0], arm_D: [98, 0, 18], fore_D: [10, 0, 0], arm_E: [-30, 0, 12], fore_E: [58, 0, 0], leg_D: [22, 0, 0], shin_D: [-22, 0, 0], leg_E: [-20, 0, 0], shin_E: [-12, 0, 0]}], [1, {}]]);
        // and the left after it, a backhand from low to high; it lands at 0.5 s
        poses('soco_2', 1, false, [
            [0, {}], [0.32, {'body.p': [0, -2.6, 1], body: [0, 12, 0], up: [-14, 36, 0], head: [8, -36, 0], arm_E: [28, 0, -34], fore_E: [76, 0, 0], arm_D: [-20, 0, -14], fore_D: [40, 0, 0], leg_E: [-16, 0, 0], shin_E: [-14, 0, 0], leg_D: [20, 0, 0], shin_D: [-20, 0, 0]}],
            [0.5, {'body.p': [0, -0.6, -3.4], body: [0, -14, 0], up: [4, -42, 0], head: [-4, 44, 0], arm_E: [112, 0, 40], fore_E: [6, 0, 0], arm_D: [-34, 0, -20], fore_D: [58, 0, 0], leg_E: [18, 0, 0], shin_E: [-12, 0, 0], leg_D: [-16, 0, 0], shin_D: [-8, 0, 0]}],
            [0.64, {'body.p': [0, -0.4, -3.4], body: [0, -16, 0], up: [6, -48, 0], head: [-6, 50, 0], arm_E: [124, 0, 54], fore_E: [14, 0, 0], arm_D: [-34, 0, -20], fore_D: [58, 0, 0], leg_E: [18, 0, 0], shin_E: [-12, 0, 0], leg_D: [-16, 0, 0], shin_D: [-8, 0, 0]}], [1, {}]]);
        // the beam from the left fist: charged at 0.6 s, held to 2.6 s, braced against its push
        const aim = {'body.p': [0, -2, 1.4], body: [0, -8, 0], up: [-3, -14, 0], head: [2, 22, 0], arm_E: [88, 22, 2], fore_E: [-6, 0, 0], arm_D: [58, 0, 18], fore_D: [54, 0, 0], leg_E: [22, 0, 0], shin_E: [-18, 0, 0], leg_D: [-20, 0, 0], shin_D: [-14, 0, 0]};
        poses('laser', 3, false, [
            [0, {}], [0.25, {up: [2, 20, 0], head: [0, -18, 0], arm_E: [-16, 0, 14], fore_E: [70, 0, 0]}], [0.5, mix(aim, {arm_E: [96, 22, 2]})], [0.6, aim],
            [0.66, mix(aim, {'body.p': [0, -2.4, 3], arm_E: [95, 22, 2], up: [2, -14, 0]})], [0.8, aim], ...Array.from({length: 12}, (_, i) => [0.95 + i * 0.14, mix(aim, {arm_E: [88 + (i % 2 ? 1.6 : -1.2), 22, 2], up: [-3 + (i % 2 ? 0.8 : -0.5), -14, 0]})]),
            [2.62, mix(aim, {arm_E: [76, 22, 2]})], [3, {}]]);
        // the drones: the plates of the back swing open, it bows and they leave at 0.6 s
        poses('drones', 1.6, false, [
            [0, {}], [0.35, {up: [6, 0, 0], head: [-4, 0, 0], arm_E: [-10, 0, 12], arm_D: [-10, 0, -12]}],
            [0.6, {'body.p': [0, -2, 0], up: [-30, 0, 0], head: [22, 0, 0], arm_E: [16, 0, 34], arm_D: [16, 0, -34], fore_E: [40, 0, 0], fore_D: [40, 0, 0], vent_E: [0, 78, 0], vent_D: [0, -78, 0], leg_E: [14, 0, 0], shin_E: [-22, 0, 0], leg_D: [14, 0, 0], shin_D: [-22, 0, 0]}],
            [1.1, {'body.p': [0, -1.6, 0], up: [-26, 0, 0], head: [20, 0, 0], arm_E: [14, 0, 30], arm_D: [14, 0, -30], fore_E: [40, 0, 0], fore_D: [40, 0, 0], vent_E: [0, 70, 0], vent_D: [0, -70, 0], leg_E: [12, 0, 0], shin_E: [-20, 0, 0], leg_D: [12, 0, 0], shin_D: [-20, 0, 0]}],
            [1.45, {vent_E: [0, -4, 0], vent_D: [0, 4, 0], up: [3, 0, 0]}], [1.6, {}]]);
        // the leap: down, then off at 0.55 s, a knee up, both fists over its head
        poses('salto', 1.6, false, [
            [0, {}], [0.45, mix(crouch, {'body.p': [0, -7, 1], arm_E: [-38, 0, 14], arm_D: [-38, 0, -14], fore_E: [20, 0, 0], fore_D: [20, 0, 0], vent_E: [0, 30, 0], vent_D: [0, -30, 0]})],
            [0.62, {'body.p': [0, 1, 0], up: [6, 0, 0], head: [6, 0, 0], arm_E: [60, 0, 10], arm_D: [60, 0, -10], leg_E: [-18, 0, 0], leg_D: [-18, 0, 0], foot_E: [-30, 0, 0], foot_D: [-30, 0, 0]}],
            [1, {up: [10, 0, 0], head: [-14, 0, 0], arm_E: [172, 0, -8], arm_D: [172, 0, 8], fore_E: [34, 0, 0], fore_D: [34, 0, 0], leg_E: [56, 0, 0], shin_E: [-74, 0, 0], leg_D: [-8, 0, 0], shin_D: [-40, 0, 0]}],
            [1.6, {up: [14, 0, 0], head: [-18, 0, 0], arm_E: [180, 0, -8], arm_D: [180, 0, 8], fore_E: [40, 0, 0], fore_D: [40, 0, 0], leg_E: [44, 0, 0], shin_E: [-60, 0, 0], leg_D: [6, 0, 0], shin_D: [-46, 0, 0]}]]);
        poses('pouso', 0.8, false, [
            [0, mix(crouch, {'body.p': [0, -9, 0], up: [-44, 0, 0], head: [28, 0, 0], arm_E: [66, 0, 4], arm_D: [66, 0, -4], leg_E: [58, 0, 6], shin_E: [-88, 0, 0], leg_D: [58, 0, -6], shin_D: [-88, 0, 0], foot_E: [30, 0, 0], foot_D: [30, 0, 0]})],
            [0.12, mix(crouch, {'body.p': [0, -10.4, 0], up: [-50, 0, 0], head: [32, 0, 0], arm_E: [60, 0, 6], arm_D: [60, 0, -6], leg_E: [64, 0, 6], shin_E: [-98, 0, 0], leg_D: [64, 0, -6], shin_D: [-98, 0, 0], foot_E: [34, 0, 0], foot_D: [34, 0, 0]})],
            [0.4, mix(crouch, {arm_E: [40, 0, 4], arm_D: [40, 0, -4]})], [0.66, {up: [4, 0, 0]}], [0.8, {}]]);
        // the pulse: it gathers itself in, arms crossed over the core, then throws them open at 0.75 s
        poses('emp', 1.4, false, [
            [0, {}], [0.4, {'body.p': [0, -3.4, 0], up: [-22, 0, 0], head: [-16, 0, 0], arm_E: [70, 0, -42], arm_D: [70, 0, 42], fore_E: [56, 0, 0], fore_D: [56, 0, 0], leg_E: [22, 0, 0], shin_E: [-38, 0, 0], foot_E: [16, 0, 0], leg_D: [22, 0, 0], shin_D: [-38, 0, 0], foot_D: [16, 0, 0]}],
            [0.68, {'body.p': [0, -4.2, 0], up: [-27, 0, 0], head: [-20, 0, 0], arm_E: [74, 0, -46], arm_D: [74, 0, 46], fore_E: [62, 0, 0], fore_D: [62, 0, 0], leg_E: [26, 0, 0], shin_E: [-44, 0, 0], foot_E: [18, 0, 0], leg_D: [26, 0, 0], shin_D: [-44, 0, 0], foot_D: [18, 0, 0]}],
            [0.78, {'body.p': [0, 0.8, 0], up: [18, 0, 0], head: [20, 0, 0], mask: [-16, 0, 0], arm_E: [-14, 0, 74], arm_D: [-14, 0, -74], fore_E: [16, 0, 0], fore_D: [16, 0, 0], vent_E: [0, 60, 0], vent_D: [0, -60, 0]}],
            [1.1, {'body.p': [0, 0.4, 0], up: [14, 0, 0], head: [15, 0, 0], mask: [-12, 0, 0], arm_E: [-12, 0, 64], arm_D: [-12, 0, -64], fore_E: [20, 0, 0], fore_D: [20, 0, 0], vent_E: [0, 50, 0], vent_D: [0, -50, 0]}], [1.4, {}]]);
        // it calls down the sky: the right fist rises, opens at 0.4 s, and comes down with the beams at 1.8 s
        const call = {up: [8, 10, 0], head: [20, -6, 0], arm_D: [186, 0, 8], fore_D: [4, 0, 0], arm_E: [-12, 0, 18], fore_E: [30, 0, 0]};
        poses('orbital', 2, false, [
            [0, {}], [0.2, {up: [-8, 0, 0], arm_D: [-14, 0, -8], fore_D: [40, 0, 0]}], [0.42, mix(call, {arm_D: [196, 0, 8]})], [0.6, call], [1.1, mix(call, {arm_D: [182, 0, 8], up: [9, 10, 0]})], [1.66, mix(call, {arm_D: [198, 0, 8], up: [12, 10, 0]})],
            [1.8, {'body.p': [0, -3.4, -1], up: [-26, 12, 0], head: [16, -10, 0], arm_D: [58, 0, 6], fore_D: [10, 0, 0], arm_E: [-26, 0, 18], fore_E: [40, 0, 0], leg_E: [20, 0, 0], shin_E: [-30, 0, 0], leg_D: [8, 0, 0], shin_D: [-24, 0, 0]}], [2, {}]]);
        // both fists on the ground, at 0.9 s: the shock runs on in front of it
        const down = mix(crouch, {'body.p': [0, -8.4, -3], up: [-56, 0, 0], head: [40, 0, 0], arm_E: [64, 0, -10], arm_D: [64, 0, 10], fore_E: [0, 0, 0], fore_D: [0, 0, 0], leg_E: [66, 0, 4], shin_E: [-84, 0, 0], foot_E: [18, 0, 0], leg_D: [10, 0, -4], shin_D: [-62, 0, 0], foot_D: [30, 0, 0]});
        poses('esmagar', 2.2, false, [
            [0, {}], [0.3, {up: [-10, 0, 0], arm_E: [-12, 0, 10], arm_D: [-12, 0, -10], fore_E: [30, 0, 0], fore_D: [30, 0, 0]}],
            [0.65, {'body.p': [0, 0.8, 2], up: [20, 0, 0], head: [-14, 0, 0], arm_E: [190, 0, -14], arm_D: [190, 0, 14], fore_E: [34, 0, 0], fore_D: [34, 0, 0], leg_E: [6, 0, 0], leg_D: [-10, 0, 0]}],
            [0.78, {'body.p': [0, 1, 2.4], up: [24, 0, 0], head: [-17, 0, 0], arm_E: [198, 0, -14], arm_D: [198, 0, 14], fore_E: [40, 0, 0], fore_D: [40, 0, 0], leg_E: [6, 0, 0], leg_D: [-10, 0, 0]}],
            [0.9, down], [1.0, mix(down, {'body.p': [0, -9.4, -3], up: [-61, 0, 0]})], [1.15, down], [1.7, mix(down, {head: [34, 0, 0]})], [2.05, {up: [4, 0, 0], arm_E: [-6, 0, 4], arm_D: [-6, 0, -4]}], [2.2, {}]]);
        // the stare: leaning in, it turns from its left to its right with the light of its eyes on the ground; 0.8 s to 2.3 s
        const stare = {'body.p': [0, -2.4, 0], up: [-16, 0, 0], head: [2, 0, 0], arm_E: [-18, 0, 22], arm_D: [-18, 0, -22], fore_E: [46, 0, 0], fore_D: [46, 0, 0], leg_E: [16, 0, 4], shin_E: [-26, 0, 0], foot_E: [10, 0, 0], leg_D: [16, 0, -4], shin_D: [-26, 0, 0], foot_D: [10, 0, 0]};
        poses('varredura', 2.8, false, [
            [0, {}], [0.45, {up: [10, 0, 0], head: [24, 0, 0], arm_E: [-20, 0, 26], arm_D: [-20, 0, -26], fore_E: [60, 0, 0], fore_D: [60, 0, 0]}], [0.7, mix(stare, {up: [-20, 0, 0]})], [0.8, stare], [2.3, stare], [2.45, mix(stare, {head: [-10, 0, 0]})], [2.8, {}]]);
        // the arms of the back: it bends for them to come over its shoulders
        poses('tentaculos', 2.3, false, [
            [0, {}], [0.3, {'body.p': [0, -2, 1], up: [-24, 0, 0], head: [20, 0, 0], arm_E: [-22, 0, 24], arm_D: [-22, 0, -24], fore_E: [50, 0, 0], fore_D: [50, 0, 0], vent_E: [0, 70, 0], vent_D: [0, -70, 0], leg_E: [16, 0, 0], shin_E: [-24, 0, 0], leg_D: [4, 0, 0], shin_D: [-18, 0, 0]}],
            [0.62, {'body.p': [0, -1, 1], up: [2, 0, 0], head: [2, 0, 0], arm_E: [-10, 0, 30], arm_D: [-10, 0, -30], fore_E: [60, 0, 0], fore_D: [60, 0, 0], vent_E: [0, 76, 0], vent_D: [0, -76, 0]}],
            [0.9, {'body.p': [0, -2.4, -2], up: [-18, 0, 0], head: [16, 0, 0], arm_E: [66, 0, 16], arm_D: [20, 0, -24], fore_E: [16, 0, 0], fore_D: [70, 0, 0], vent_E: [0, 76, 0], vent_D: [0, -76, 0], leg_E: [22, 0, 0], shin_E: [-22, 0, 0], leg_D: [-14, 0, 0], shin_D: [-12, 0, 0]}],
            [2.3, {'body.p': [0, -2, 2], up: [8, 22, 0], head: [-4, -20, 0], arm_E: [40, 0, 16], arm_D: [-34, 0, -20], fore_E: [40, 0, 0], fore_D: [92, 0, 0], vent_E: [0, 70, 0], vent_D: [0, -70, 0], leg_E: [22, 0, 0], shin_E: [-22, 0, 0], leg_D: [-14, 0, 0], shin_D: [-12, 0, 0]}]]);
        // half its life gone: it shakes, roars at the sky with the plates of its back wide open, and squares up again
        const roar = {'body.p': [0, 0.4, 0], up: [22, 0, 0], head: [34, 0, 0], mask: [-24, 0, 0], arm_E: [-26, 0, 52], arm_D: [-26, 0, -52], fore_E: [58, 0, 0], fore_D: [58, 0, 0], vent_E: [0, 84, 0], vent_D: [0, -84, 0], leg_E: [6, 0, 6], leg_D: [6, 0, -6], shin_E: [-10, 0, 0], shin_D: [-10, 0, 0]};
        poses('sobrecarga', 2, false, [
            [0, {}], ...[0.12, 0.24, 0.36, 0.48].map((t, i) => [t, mix(crouch, {up: [-34, i % 2 ? 7 : -7, 0], head: [-18, 0, i % 2 ? 8 : -8], arm_E: [58, 0, -20], arm_D: [58, 0, 20], fore_E: [70, 0, 0], fore_D: [70, 0, 0]})]),
            [0.66, mix(crouch, {up: [-40, 0, 0], head: [-22, 0, 0], arm_E: [64, 0, -26], arm_D: [64, 0, 26], fore_E: [80, 0, 0], fore_D: [80, 0, 0]})],
            [0.78, roar], ...Array.from({length: 7}, (_, i) => [0.9 + i * 0.1, mix(roar, {up: [22 + (i % 2 ? 1.6 : -1.2), 0, 0], head: [34, 0, i % 2 ? 2 : -2]})]), [1.7, {up: [-6, 0, 0], head: [6, 0, 0], arm_E: [10, 0, 8], arm_D: [10, 0, -8]}], [2, {}]]);
        // the fall: a stagger, the knees at 1 s, it tries to rise, the core gives in (from 2.1 s it shakes harder and harder)
        const knees = {'body.p': [0, -12, 2], up: [-10, 0, 0], head: [-14, 0, 0], leg_E: [-4, 0, 6], shin_E: [-86, 0, 0], foot_E: [-30, 0, 0], leg_D: [-4, 0, -6], shin_D: [-86, 0, 0], foot_D: [-30, 0, 0], arm_E: [8, 0, 6], arm_D: [8, 0, -6], fore_E: [8, 0, 0], fore_D: [8, 0, 0], vent_E: [0, 40, 0], vent_D: [0, -40, 0]};
        poses('morte', 3.5, false, [
            [0, {}], [0.15, {'body.p': [0, -1, 3], up: [18, 8, 5], head: [20, 0, 8], arm_E: [-20, 0, 40], arm_D: [30, 0, -30], leg_D: [-18, 0, 0], shin_D: [-20, 0, 0]}],
            [0.5, {'body.p': [2, -3, 1], up: [-24, -10, -5], head: [-10, 0, -8], arm_E: [36, 0, 10], arm_D: [14, 0, -6], leg_E: [28, 0, 0], shin_E: [-44, 0, 0], leg_D: [8, 0, 0], shin_D: [-36, 0, 0]}],
            [0.8, {'body.p': [0, -5, 1], up: [-10, 6, 3], head: [6, 0, 4], arm_E: [10, 0, 14], arm_D: [20, 0, -14], leg_E: [22, 0, 0], shin_E: [-60, 0, 0], leg_D: [16, 0, 0], shin_D: [-56, 0, 0]}],
            [1, mix(knees, {'body.p': [0, -12.8, 2], up: [-26, 0, 0], head: [-26, 0, 0]})], [1.16, mix(knees, {up: [-14, 0, 2]})], [1.6, mix(knees, {'body.p': [0, -10.8, 2], up: [-18, 10, 0], head: [16, 0, 0], arm_D: [40, 0, 0], fore_D: [30, 0, 0]})],
            [2.0, mix(knees, {up: [-34, 0, 0], head: [-26, 0, 0], arm_E: [30, 0, 0], arm_D: [30, 0, 0]})],
            ...Array.from({length: 14}, (_, i) => [2.1 + i * 0.1, mix(knees, {up: [-34 + i * 4.2, (i % 2 ? 1 : -1) * (1 + i * 0.4), 0], head: [-26 + i * 4.4, 0, (i % 2 ? -1 : 1) * (1 + i * 0.5)], arm_E: [30 - i * 3.6, 0, 4 + i * 3.4], arm_D: [30 - i * 3.6, 0, -4 - i * 3.4], mask: [-i * 1.8, 0, 0], vent_E: [0, 40 + i * 3.4, 0], vent_D: [0, -40 - i * 3.4, 0]})]),
            [3.5, mix(knees, {up: [26, 0, 0], head: [36, 0, 0], arm_E: [-22, 0, 52], arm_D: [-22, 0, -52], mask: [-26, 0, 0], vent_E: [0, 88, 0], vent_D: [0, -88, 0]})]]);
    });
})()
