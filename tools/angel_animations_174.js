/*
 * 1.74.0: the armoured angel's animations for the game, made in Blockbench with smooth (catmullrom) keyframes set only on
 * the key poses (F:/Mod/assets/AnjoDeArmadura.bbmodel open in Blockbench). Run inside Blockbench (the MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/angel_animations_174.js', 'utf8'))
 * It replaces the animations it names (testar_articulacoes is left alone); then run tools/angel_export_174.js.
 *
 * Times are in game ticks (20 a second) and match LittleAngelEntity's attacks: the cuts land on 12 and 22, the teleport's
 * strike on 18, the spears leave on 14, the sword on 12, the burst lands on 22, and in the arrival (110 ticks) the wings
 * burst open on 72. 1.75.0 adds the beam (burning from 30 to 74), the halos (firing from 26 every 7), the cross (planted on
 * 20, again on 34), the three phantom cuts (15, 27, 39), the pull (bursting on 48) and the wrath (bursting on 36).
 *
 * The arms are posed by where the sword is and where its blade points (inverse kinematics from the rig's rest pose, so the
 * hands stay closed on the grip); rotations are written as turns from rest, each key taken the shortest way from the one
 * before. Keys follow the twelve principles: anticipation before each strike, an overshoot after it, the outer wing
 * joints, loose feathers and cloth a beat behind, the two sides out of step.
 */
(function () {
    'use strict';
    const DEG = 180 / Math.PI, RAD = Math.PI / 180, TAU = Math.PI * 2;
    const clamp = (x, a, b) => Math.max(a, Math.min(b, x));
    const NAMES = ['flutuar', 'bater_asas', 'chegada', 'corte', 'investida', 'lancas', 'penas', 'arremesso', 'arremesso_esquerdo',
        'roubo', 'ascensao', 'chuva', 'julgamento', 'explosao', 'partida', 'morte', 'roubada',
        'raio', 'aureolas', 'cruz', 'fantasma', 'gravidade', 'ira'];

    const group = name => {
        const g = Group.all.find(x => x.name === name);
        if (!g) {
            throw new Error('no bone ' + name);
        }
        return g;
    };
    const V3 = a => new THREE.Vector3(a[0], a[1], a[2]);
    const quat = deg => new THREE.Quaternion().setFromEuler(new THREE.Euler(deg[0] * RAD, deg[1] * RAD, deg[2] * RAD, 'ZYX'));
    const euler = q => {
        const e = new THREE.Euler().setFromQuaternion(q, 'ZYX');
        return [e.x * DEG, e.y * DEG, e.z * DEG];
    };
    const near = (value, to) => value - Math.round((value - to) / 360) * 360;
    /** The turn from rest that shows q, written the way closest to prev (both ways of writing a turn tried). */
    function turn(q, rest, prev) {
        const a = euler(q);
        const ways = [a, [a[0] + 180, 180 - a[1], a[2] + 180]];
        let best = null, size = 1e9;
        ways.forEach(w => {
            const d = w.map((v, i) => near(v - rest[i], prev[i]));
            const s = d.reduce((sum, v, i) => sum + Math.abs(v - prev[i]), 0);
            if (s < size) {
                size = s;
                best = d;
            }
        });
        return best;
    }

    // ------------------------------------------------------------------ the arms: inverse kinematics from the rest pose

    const HANDS = {
        direita: {s: 1, arm: 'direito', grip: [0, 40.6, -8.4]},
        esquerda: {s: -1, arm: 'esquerdo', grip: [0, 37.4, -8.4]}
    };
    for (const fem in HANDS) {
        const h = HANDS[fem];
        const um = group('braco_' + h.arm), fo = group('antebraco_' + h.arm), tw = group('giro_antebraco_' + h.arm), hand = group('mao_' + fem);
        h.S = V3(um.origin);
        h.upper = V3(um.origin).distanceTo(V3(fo.origin));
        h.fore = V3(fo.origin).distanceTo(V3(hand.origin));
        h.rest = {um: um.rotation.slice(), fo: fo.rotation.slice(), tw: tw.rotation.slice(), hand: hand.rotation.slice(),
            rag: group('manga_' + fem).rotation.slice()};
        const q1 = quat(h.rest.um), q2 = q1.clone().multiply(quat(h.rest.fo)).multiply(quat(h.rest.tw));
        h.handWorld = q2.clone().multiply(quat(h.rest.hand));
        h.elbow = h.S.clone().add(new THREE.Vector3(0, -h.upper, 0).applyQuaternion(q1));
        const forearm = q1.clone().multiply(quat(h.rest.fo));
        h.wrist = h.elbow.clone().add(new THREE.Vector3(0, -h.fore, 0).applyQuaternion(forearm));
    }

    /** Solves an arm: the wrist at "wrist", the hand turned as "handQ" (model space, torso at rest), the elbow toward "pole". */
    function reachArm(h, wrist, handQ, pole) {
        const to = wrist.clone().sub(h.S);
        const reach = clamp(to.length(), Math.abs(h.upper - h.fore) + 0.3, h.upper + h.fore - 0.05);
        const u = to.clone().normalize();
        const along = (h.upper * h.upper - h.fore * h.fore + reach * reach) / (2 * reach);
        const off = Math.sqrt(Math.max(0, h.upper * h.upper - along * along));
        const bend = pole.clone().sub(u.clone().multiplyScalar(pole.dot(u))).normalize();
        const elbow = h.S.clone().add(u.clone().multiplyScalar(along)).add(bend.multiplyScalar(off));
        const end = h.S.clone().add(u.clone().multiplyScalar(reach));
        const a = elbow.clone().sub(h.S).normalize();
        const f = end.clone().sub(elbow).normalize();
        const theta = Math.acos(clamp(a.dot(f), -1, 1));
        const y1 = a.clone().negate();
        const z1 = a.clone().multiplyScalar(Math.cos(theta)).sub(f).normalize();
        const x1 = new THREE.Vector3().crossVectors(y1, z1).normalize();
        const q1 = new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().makeBasis(x1, y1, z1));
        const yf = f.clone().negate();
        const hx = new THREE.Vector3(1, 0, 0).applyQuaternion(handQ);
        const flat = hx.sub(yf.clone().multiplyScalar(hx.dot(yf))).normalize();
        const twist = clamp(Math.atan2(new THREE.Vector3().crossVectors(x1, flat).dot(yf), x1.dot(flat)), -1.9, 1.9);
        const q2 = q1.clone().multiply(quat([theta * DEG, 0, 0])).multiply(quat([0, twist * DEG, 0]));
        const wristQ = q2.clone().invert().multiply(handQ);
        return {q1: q1, theta: theta * DEG, twist: twist * DEG, wristQ: wristQ, q2: q2};
    }

    /**
     * A sword pose: the right hand's grip at "grip" with the blade pointing along "blade" ("roll": degrees round the blade),
     * the elbows toward "pole" (default: as at rest).
     */
    function swordHand(fem, sword) {
        const h = HANDS[fem];
        const blade = V3(sword.blade || [0, -1, 0]).normalize();
        const qs = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, -1, 0), blade);
        qs.multiply(new THREE.Quaternion().setFromAxisAngle(new THREE.Vector3(0, 1, 0), (sword.roll || 0) * RAD));
        const right = HANDS.direita;
        // the grip point this hand holds, carried along the turned sword
        const grip = V3(sword.grip || right.grip).add(V3(h.grip).sub(V3(right.grip)).applyQuaternion(qs));
        const wrist = grip.clone().add(h.wrist.clone().sub(V3(h.grip)).applyQuaternion(qs));
        const handQ = qs.clone().multiply(h.handWorld);
        const pole = sword.pole && sword.pole[fem] ? V3(sword.pole[fem]) : h.elbow.clone().sub(h.S);
        return reachArm(h, wrist, handQ, pole);
    }

    /** A free arm: the upper arm along "dir", the forearm folded "fold" degrees toward "toward", twisted, the wrist bent. */
    function freeArm(fem, free) {
        const a = V3(free.dir).normalize();
        const toward = V3(free.toward || [0, 0, -1]);
        const z = toward.sub(a.clone().multiplyScalar(toward.dot(a))).normalize().negate();
        const y = a.clone().negate();
        const x = new THREE.Vector3().crossVectors(y, z).normalize();
        const q1 = new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().makeBasis(x, y, z));
        const theta = free.fold === undefined ? 25 : free.fold;
        const twist = free.twist || 0;
        const q2 = q1.clone().multiply(quat([theta, 0, 0])).multiply(quat([0, twist, 0]));
        return {q1: q1, theta: theta, twist: twist, wristQ: quat(free.wrist || [0, 0, 0]), q2: q2};
    }

    /** Writes an arm's solution as turns from rest into "put", close to what it was at the key before. */
    function writeArm(fem, solved, put, memory) {
        const h = HANDS[fem], side = h.arm;
        const mem = memory[fem] || (memory[fem] = {um: [0, 0, 0], fo: 0, tw: 0, hand: [0, 0, 0], rag: [0, 0, 0]});
        if (solved === null) {
            mem.um = mem.um.map(v => near(0, v));
            mem.fo = 0;
            mem.tw = near(0, mem.tw);
            mem.hand = mem.hand.map(v => near(0, v));
            mem.rag = mem.rag.map(v => near(0, v));
        } else {
            mem.um = turn(solved.q1, h.rest.um, mem.um);
            mem.fo = solved.theta - h.rest.fo[0];
            mem.tw = near(solved.twist - h.rest.tw[1], mem.tw);
            mem.hand = turn(solved.wristQ, h.rest.hand, mem.hand);
            // the rag under the forearm keeps hanging down
            mem.rag = turn(solved.q2.clone().invert(), h.rest.rag, mem.rag);
        }
        put('braco_' + side, mem.um);
        put('antebraco_' + side, [mem.fo, 0, 0]);
        put('giro_antebraco_' + side, [0, mem.tw, 0]);
        put('mao_' + fem, mem.hand);
        put('manga_' + fem, mem.rag);
    }

    // ------------------------------------------------------------------ hands, wings, legs, cloth

    /** Fingers: curl -1 (spread flat) .. 0 (as holding) .. 1 (a tight fist or claw). */
    function fingers(fem, curl, spread, put) {
        const s = HANDS[fem].s;
        ['indicador', 'medio', 'anelar', 'minimo'].forEach((f, i) => {
            [55, 65, 58].forEach((deg, k) => {
                const z = curl < 0 ? s * deg * 0.85 * -curl : -s * 16 * curl;
                put(f + '_' + (k + 1) + '_' + fem, [k === 0 ? (i - 1.5) * 8 * (spread || 0) : 0, 0, z]);
            });
        });
        put('polegar_1_' + fem, [curl < 0 ? -30 * curl * -s : 0, 0, curl < 0 ? s * 34 * -curl : 0]);
        put('polegar_2_' + fem, [0, 0, curl < 0 ? -s * 36 * -curl : 0]);
    }

    const SEGMENTS = ['', '_braco', '_antebraco', '_mao', '_ponta'];
    /**
     * Wing shapes for the right wing (the left mirrors y and z): per joint [x, y, z], and how far the loose feathers fan.
     * y > 0 brings the wing forward (round the body), z > 0 lifts it.
     */
    const WINGS = {
        rest: {j: [[0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0]], fan: 0},
        // wrapped round itself, as it comes down
        closed: {j: [[0, 52, -8], [0, 34, -6], [0, 36, -8], [0, 30, -10], [0, 20, -8]], fan: -2.2},
        tight: {j: [[0, 62, -12], [0, 38, -8], [0, 40, -10], [0, 34, -12], [0, 24, -10]], fan: -3},
        // the arch straightened and the wing flung out: burst past it, open and flat spread less
        burst: {j: [[0, -14, -26], [0, -4, -4], [0, -6, 30], [0, -6, 46], [0, -4, 12]], fan: 4},
        open: {j: [[0, -8, -16], [0, -2, -2], [0, -3, 19], [0, -3, 29], [0, -2, 8]], fan: 2.6},
        flat: {j: [[0, -4, -34], [0, 0, -4], [0, 0, 32], [0, 0, 52], [0, 0, 14]], fan: 3},
        raised: {j: [[0, -8, 2], [0, 0, 5], [0, 0, 16], [0, 0, 26], [0, 0, 8]], fan: 1.5},
        back: {j: [[0, -38, -14], [0, -12, -3], [0, -6, 12], [0, -4, 18], [0, -4, 4]], fan: -1},
        sweep: {j: [[0, 28, -18], [0, 16, -3], [0, 14, 18], [0, 12, 28], [0, 10, 8]], fan: 1},
        low: {j: [[0, 10, -40], [0, 4, -10], [0, 2, 14], [0, 0, 24], [0, 0, 6]], fan: 1.5},
        droop: {j: [[0, 14, -30], [0, 6, -14], [0, 4, -6], [0, 0, -8], [0, 0, -4]], fan: -1.5}
    };

    function wing(side, shape, put, weight) {
        const s = side === 'direita' ? 1 : -1;
        const w = weight === undefined ? 1 : weight;
        shape.j.forEach((j, i) => put('asa_' + side + SEGMENTS[i], [j[0] * w, s * j[1] * w, s * j[2] * w]));
        for (let n = 1; ; n++) {
            const name = 'remige_' + side + '_' + n;
            if (!Group.all.some(g => g.name === name)) {
                break;
            }
            put(name, [0, 0, s * shape.fan * (n - 4) * 0.9 * w]);
        }
    }

    const LEGS = {
        rest: {},
        straight: {perna_direita: [-6, 0, -2], canela_direita: [16, 0, 0], pe_direita: [-4, 0, 0], perna_esquerda: [-24, 0, 6], canela_esquerda: [48, 0, 0], pe_esquerda: [-18, 0, 0]},
        tuck: {perna_direita: [20, 0, 0], canela_direita: [-34, 0, 0], perna_esquerda: [14, 0, 0], canela_esquerda: [-18, 0, 0]},
        proud: {perna_direita: [-8, 0, 6], canela_direita: [8, 0, 0], perna_esquerda: [22, 0, -8], canela_esquerda: [-20, 0, 0], pe_esquerda: [-10, 0, 0]},
        stride: {perna_direita: [-30, 0, 8], canela_direita: [-18, 0, 0], perna_esquerda: [28, 0, -6], canela_esquerda: [-26, 0, 0]},
        kneel: {perna_direita: [62, 0, 6], canela_direita: [-86, 0, 0], pe_direita: [30, 0, 0], perna_esquerda: [-34, 0, -6], canela_esquerda: [-30, 0, 0], pe_esquerda: [-10, 0, 0]},
        limp: {perna_direita: [-12, 0, 3], canela_direita: [14, 0, 0], pe_direita: [-20, 0, 0], perna_esquerda: [-30, 0, 3], canela_esquerda: [46, 0, 0], pe_esquerda: [-24, 0, 0]}
    };
    const LEG_BONES = ['perna_direita', 'canela_direita', 'pe_direita', 'ponta_pe_direita', 'perna_esquerda', 'canela_esquerda', 'pe_esquerda', 'ponta_pe_esquerda'];
    const FALLS = ['tabardo', 'aba_direita', 'aba_esquerda', 'capa_direita', 'capa_meio', 'capa_esquerda', 'saia_direita_frente', 'saia_direita',
        'saia_tras_direita', 'saia_tras', 'saia_tras_esquerda', 'saia_esquerda', 'saia_esquerda_frente'];

    /** Cloth: "back" lifts every length behind (degrees at the first, more further down), "out" flares it to the sides. */
    function cloth(back, out, phase, put) {
        FALLS.forEach((name, i) => {
            const side = name.indexOf('direita') >= 0 ? 1 : name.indexOf('esquerda') >= 0 ? -1 : 0;
            const front = name === 'tabardo' || name.startsWith('aba');
            for (let k = 0; k < 3; k++) {
                const ripple = Math.sin(phase - k * 0.9 - i * 0.7) * 0.22;
                put(name + '_' + (k + 1), [-back * (front ? 0.45 : 1) * (0.55 + k * 0.3) * (1 + ripple), 0, side * out * (0.5 + k * 0.3) * (1 + ripple)]);
            }
        });
        ['direita', 'esquerda'].forEach(side => put('lapela_' + side, [-back * 0.2, 0, 0]));
    }

    // ------------------------------------------------------------------ writing an animation from its key poses

    /**
     * keys: [{t (ticks), ...pose}] in order. A pose: body (bone -> turn), move (bone -> offset), right / left (an arm:
     * null = rest, {grip, blade, roll, pole} = on the sword, {dir, toward, fold, twist, wrist} = free), hands ({direita:
     * [curl, spread]}), wings (a shape, or {direita, esquerda}), legs (a LEGS name), cloth ([back, out]). Wings, cloth and
     * the outer parts trail the key by "lag" ticks.
     */
    function write(name, length, loop, keys, lag) {
        const anim = new Animation({name: name, length: length / 20, loop: loop, snapping: 20}).add(false);
        anim.select();
        const tracks = {};
        const memory = {};
        const add = (bone, channel, tick, v) => {
            const key = bone + '|' + channel;
            (tracks[key] = tracks[key] || new Map()).set(Math.round(clamp(tick, 0, length) * 100) / 100, v.slice());
        };
        keys.forEach((k, n) => {
            const t = k.t;
            const first = n === 0, last = n === keys.length - 1;
            /** A part that follows a few ticks behind (never at the ends, which must meet the rest pose or the loop). */
            const late = d => first || last ? t : t + d * (lag === undefined ? 1 : lag);
            const body = k.body || {};
            ['quadril', 'abdomen', 'tronco', 'pescoco', 'cabeca', 'aureola', 'aureola_interna', 'ombro_direito', 'ombro_esquerdo',
                'ombreira_direita', 'ombreira_esquerda', 'escarcela_direita', 'escarcela_esquerda'].forEach(b => {
                add(b, 'rotation', b === 'cabeca' ? late(1) : b.startsWith('aureola') ? late(2) : t, body[b] || [0, 0, 0]);
            });
            const move = k.move || {};
            add('quadril', 'position', t, move.quadril || [0, 0, 0]);
            add('aureola', 'position', t, move.aureola || [0, 0, 0]);
            writeArm('direita', k.right ? (k.right.dir ? freeArm('direita', k.right) : swordHand('direita', k.right)) : null,
                (b, v) => add(b, 'rotation', t, v), memory);
            writeArm('esquerda', k.left ? (k.left.dir ? freeArm('esquerda', k.left) : swordHand('esquerda', k.left)) : null,
                (b, v) => add(b, 'rotation', t, v), memory);
            ['direita', 'esquerda'].forEach(fem => {
                const h = (k.hands || {})[fem] || [0, 0];
                fingers(fem, h[0], h[1], (b, v) => add(b, 'rotation', late(1), v));
            });
            ['direita', 'esquerda'].forEach((side, i) => {
                const w = k.wings || WINGS.rest;
                const shape = w.j ? w : (w[side] || WINGS.rest);
                // the root leads, each joint further out a beat later, the left a touch behind the right
                wing(side, shape, (b, v) => {
                    const seg = b.startsWith('remige') ? 5 : SEGMENTS.findIndex(g => b === 'asa_' + side + g);
                    add(b, 'rotation', late(seg * 0.9 + i * 0.5), v);
                }, (k.weight || [1, 1])[i]);
            });
            const legs = LEGS[k.legs || 'rest'];
            LEG_BONES.forEach(b => add(b, 'rotation', late(b.startsWith('perna') ? 0 : b.startsWith('canela') ? 1 : 2), legs[b] || [0, 0, 0]));
            const c = k.cloth || [0, 0];
            cloth(c[0], c[1], t * 0.22, (b, v) => add(b, 'rotation', late(3 + Number(b.slice(-1)) || 3), v));
        });
        let count = 0;
        for (const key in tracks) {
            const [bone, channel] = key.split('|');
            const list = [...tracks[key]].sort((a, b) => a[0] - b[0]);
            if (list.every(e => e[1].every(v => Math.abs(v) < 0.01))) {
                continue;
            }
            const animator = anim.getBoneAnimator(group(bone));
            list.forEach(e => {
                const v = e[1].map(x => Math.round(x * 1000) / 1000);
                const kf = animator.createKeyframe({x: v[0], y: v[1], z: v[2]}, e[0] / 20, channel, false, false);
                kf.interpolation = 'catmullrom';
                count++;
            });
        }
        return name + ':' + count;
    }

    // ------------------------------------------------------------------ the animations

    Animation.all.filter(a => NAMES.includes(a.name)).forEach(a => a.remove(false));
    Modes.options.animate.select();
    const made = [];
    const both = (grip, blade, extra) => {
        const sword = Object.assign({grip: grip, blade: blade}, extra || {});
        return {right: sword, left: sword};
    };

    // hovering: slow and heavy; the wings breathe, everything a beat behind
    (function () {
        const keys = [];
        [0, 20, 40, 60, 80, 100, 120].forEach(t => {
            const w = TAU * t / 60, slow = TAU * t / 120;
            keys.push({
                t: t, move: {quadril: [0, Math.sin(w) * 1.5, 0]},
                body: {
                    abdomen: [Math.sin(w - 0.5) * 1.2, Math.sin(slow) * 1.5, 0], tronco: [-Math.sin(w - 0.9) * 1.6, 0, Math.sin(slow - 0.6)],
                    cabeca: [Math.sin(w - 1.5) * 2, Math.sin(slow - 1.1) * 6, 0], aureola: [0, 0, Math.sin(slow) * 5],
                    aureola_interna: [0, 0, -Math.sin(slow - 1) * 9], ombreira_direita: [0, 0, Math.sin(w - 1) * 1.6],
                    ombreira_esquerda: [0, 0, -Math.sin(w - 1.3) * 1.6]
                },
                wings: {
                    direita: {j: [0, 1, 2, 3, 4].map(i => [0, i === 0 ? Math.sin(w - 0.4) * 4 : 0, Math.sin(w - i * 0.55) * [5, 2.5, 2.2, 2.4, 2.8][i]]), fan: Math.sin(w - 2.4) * 0.5},
                    esquerda: {j: [0, 1, 2, 3, 4].map(i => [0, i === 0 ? Math.sin(w - 0.7) * 4 : 0, Math.sin(w - 0.3 - i * 0.55) * [5, 2.5, 2.2, 2.4, 2.8][i]]), fan: Math.sin(w - 2.8) * 0.5}
                },
                cloth: [Math.sin(w - 1.4) * 3, Math.sin(w - 2) * 1.4]
            });
        });
        made.push(write('flutuar', 120, 'loop', keys, 0));
    })();

    // flying: a slow lift, a short hang, a fast stroke down, the tips trailing
    (function () {
        const lift = p => {
            p = ((p % 1) + 1) % 1;
            const ease = x => x * x * (3 - 2 * x);
            if (p < 0.56) {
                return -16 + 26 * ease(p / 0.56);
            }
            if (p < 0.78) {
                const q = (p - 0.56) / 0.22;
                return 10 - 44 * q * q * (2 - q);
            }
            return -34 + 18 * ease((p - 0.78) / 0.22);
        };
        const keys = [];
        [0, 6, 12, 18, 24, 28, 31, 34, 38, 44].forEach(t => {
            const p = t / 44;
            const shape = (offset) => ({
                j: [[0, 0.9 - offset, 0], [0, 0.35, 1], [0, 0.3, 2], [0, 0.28, 3], [0, 0.3, 4]].map((c, i) => {
                    const lagged = lift(p - i * 0.045 - offset * 0.02);
                    return [0, i === 0 ? Math.sin(TAU * p - 0.9 - offset) * 13 : 0, lagged * [1, 0.34, 0.3, 0.28, 0.3][i]];
                }),
                fan: lift(p - 0.28 - offset * 0.02) * 0.09
            });
            keys.push({
                t: t, move: {quadril: [0, -lift(p - 0.1) / 30 * 2.6, 0]},
                body: {tronco: [-lift(p - 0.08) * 0.12, 0, 0], cabeca: [lift(p - 0.16) * 0.13, 0, 0]},
                wings: {direita: shape(0), esquerda: shape(0.4)},
                legs: 'rest', cloth: [8 + lift(p - 0.3) * 0.2, 4]
            });
        });
        made.push(write('bater_asas', 44, 'loop', keys, 0));
    })();

    // the arrival: down from the sky wrapped in its wings; near the ground it draws in, then flings them open
    made.push(write('chegada', 110, 'hold', [
        Object.assign({t: 0, wings: WINGS.tight, legs: 'straight', cloth: [46, -3], body: {cabeca: [-22, 0, 0], tronco: [-6, 0, 0], aureola: [0, 0, -40]}},
            both([0, 42, -8.4], [0, -1, 0])),
        Object.assign({t: 26, wings: WINGS.closed, legs: 'straight', cloth: [52, -2], body: {cabeca: [-24, 6, 0], tronco: [-5, 0, 2], aureola: [0, 0, -26]}},
            both([0, 42, -8.4], [0, -1, 0])),
        Object.assign({t: 52, wings: WINGS.closed, legs: 'straight', cloth: [38, -2], body: {cabeca: [-20, -5, 0], tronco: [-7, 0, -2], aureola: [0, 0, -14]}},
            both([0, 42, -8.4], [0, -1, 0])),
        // anticipation: it curls up tighter and hangs a moment
        Object.assign({t: 66, wings: WINGS.tight, legs: 'tuck', cloth: [14, -6], move: {quadril: [0, -2.5, 0]},
            body: {abdomen: [-10, 0, 0], tronco: [-12, 0, 0], cabeca: [-30, 0, 0], aureola: [0, 0, 0]}}, both([0, 40, -8], [0, -1, 0])),
        // the burst: wings flung open past where they will rest, the chest out, the sword swept wide
        {t: 74, wings: WINGS.burst, legs: 'proud', cloth: [-6, 30], move: {quadril: [0, 3.5, 0]},
            body: {abdomen: [8, 0, 0], tronco: [12, -6, 0], cabeca: [16, 4, 0], aureola: [0, 0, 70], aureola_interna: [0, 0, -90],
                ombreira_direita: [0, 0, 12], ombreira_esquerda: [0, 0, -12]},
            right: {grip: [15, 41, -4], blade: [0.62, -0.76, -0.16], pole: {direita: [1, 0.2, 1]}},
            left: {dir: [-0.9, -0.28, -0.15], toward: [0, 0.35, -1], fold: 22, twist: 30}, hands: {esquerda: [-1, 1]}},
        {t: 80, wings: WINGS.open, legs: 'proud', cloth: [4, 14], move: {quadril: [0, 1.4, 0]},
            body: {tronco: [7, -4, 0], cabeca: [9, 3, 0], aureola: [0, 0, 52], aureola_interna: [0, 0, -66], ombreira_direita: [0, 0, 5], ombreira_esquerda: [0, 0, -5]},
            right: {grip: [14, 40, -5], blade: [0.55, -0.82, -0.15], pole: {direita: [1, 0.2, 1]}},
            left: {dir: [-0.86, -0.46, -0.2], toward: [0, 0.2, -1], fold: 28, twist: 24}, hands: {esquerda: [-0.7, 0.8]}},
        {t: 94, wings: WINGS.burst, weight: [0.9, 0.86], legs: 'proud', cloth: [6, 10], move: {quadril: [0, 0.6, 0]},
            body: {tronco: [5, -3, 0], cabeca: [-4, 0, 0], aureola: [0, 0, 24], aureola_interna: [0, 0, -30]},
            right: {grip: [13, 40, -6], blade: [0.5, -0.85, -0.15], pole: {direita: [1, 0.2, 1]}},
            left: {dir: [-0.8, -0.56, -0.22], toward: [0, 0.2, -1], fold: 30, twist: 20}, hands: {esquerda: [-0.4, 0.5]}},
        {t: 110}
    ], 1));

    // two cuts: raised over the right shoulder, swept down across (12), back again higher (22)
    made.push(write('corte', 32, 'once', [
        {t: 0},
        {t: 8, wings: WINGS.raised, legs: 'tuck', body: {tronco: [6, -26, 0], abdomen: [0, -12, 0], cabeca: [0, 22, 0]},
            right: {grip: [14, 52, -5], blade: [0.82, 0.52, 0.22], pole: {direita: [1, -0.2, 0.6]}},
            left: {dir: [-0.55, -0.5, -0.65], fold: 45}, hands: {esquerda: [-0.6, 0.6]}, cloth: [6, 4]},
        {t: 10.5, wings: WINGS.raised, legs: 'tuck', body: {tronco: [8, -30, 0], abdomen: [0, -14, 0], cabeca: [2, 24, 0]},
            right: {grip: [14.5, 53, -4], blade: [0.8, 0.5, 0.34], pole: {direita: [1, -0.2, 0.6]}},
            left: {dir: [-0.5, -0.5, -0.7], fold: 48}, hands: {esquerda: [-0.7, 0.7]}, cloth: [6, 4]},
        {t: 13, wings: WINGS.sweep, legs: 'stride', body: {tronco: [-14, 28, 0], abdomen: [-6, 14, 0], cabeca: [-6, -18, 0]}, move: {quadril: [0, -1.5, -2]},
            right: {grip: [-3, 37, -12], blade: [-0.88, -0.4, -0.25], pole: {direita: [1, -0.6, 0.4]}},
            left: {dir: [-0.95, -0.1, 0.3], fold: 30}, hands: {esquerda: [0.6, 0]}, cloth: [18, 10]},
        {t: 16, wings: WINGS.sweep, weight: [0.8, 0.8], legs: 'stride', body: {tronco: [-12, 34, 0], abdomen: [-5, 16, 0], cabeca: [-4, -22, 0]}, move: {quadril: [0, -1.2, -1.8]},
            right: {grip: [-5, 39, -10], blade: [-0.9, -0.15, 0.3], pole: {direita: [1, -0.6, 0.4]}},
            left: {dir: [-0.9, -0.2, 0.4], fold: 30}, hands: {esquerda: [0.4, 0]}, cloth: [14, 12]},
        {t: 19.5, wings: WINGS.raised, legs: 'tuck', body: {tronco: [6, 30, 0], abdomen: [0, 12, 0], cabeca: [0, -20, 0]},
            right: {grip: [-3, 49, -9], blade: [-0.72, 0.62, -0.1], pole: {direita: [1, -0.4, 0.2]}},
            left: {dir: [-0.8, -0.5, 0.2], fold: 55}, cloth: [8, 6]},
        {t: 23, wings: WINGS.burst, weight: [0.55, 0.5], legs: 'stride', body: {tronco: [-12, -30, 0], abdomen: [-4, -14, 0], cabeca: [-4, 20, 0]}, move: {quadril: [0, -1.5, -2.4]},
            right: {grip: [12, 38, -11], blade: [0.9, -0.28, -0.32], pole: {direita: [0.6, -0.6, 1]}},
            left: {dir: [-0.7, -0.45, -0.55], fold: 35}, hands: {esquerda: [-0.4, 0.4]}, cloth: [20, 14]},
        {t: 26.5, wings: WINGS.open, weight: [0.4, 0.4], legs: 'proud', body: {tronco: [-6, -20, 0], cabeca: [-2, 12, 0]},
            right: {grip: [13, 40, -7], blade: [0.8, -0.55, 0.2], pole: {direita: [0.6, -0.6, 1]}},
            left: {dir: [-0.6, -0.65, -0.45], fold: 30}, cloth: [8, 6]},
        {t: 32}
    ], 0.7));

    // vanishes, appears with the sword high in both hands, brings it down (18)
    made.push(write('investida', 28, 'once', [
        {t: 0},
        {t: 6, wings: WINGS.closed, weight: [0.6, 0.6], legs: 'tuck', body: {abdomen: [-12, 0, 0], tronco: [-10, 0, 0], cabeca: [-14, 0, 0]}, move: {quadril: [0, -2, 0]}, cloth: [-8, -4]},
        Object.assign({t: 10, wings: WINGS.raised, legs: 'stride', body: {tronco: [14, 0, 0], cabeca: [-12, 0, 0]}, move: {quadril: [0, 2, 0]}, cloth: [20, 8]},
            both([0.5, 55, -8], [0, 0.82, 0.57], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 15, wings: WINGS.burst, weight: [0.7, 0.66], legs: 'stride', body: {tronco: [18, 0, 0], abdomen: [8, 0, 0], cabeca: [-16, 0, 0]}, move: {quadril: [0, 2.6, 0]}, cloth: [10, 8]},
            both([0.5, 56, -6], [0, 0.6, 0.8], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 19, wings: WINGS.sweep, legs: 'kneel', body: {tronco: [-24, 0, 0], abdomen: [-12, 0, 0], cabeca: [14, 0, 0]}, move: {quadril: [0, -3.5, -2]}, cloth: [30, 14]},
            both([0, 36, -13], [0, -0.72, -0.7])),
        Object.assign({t: 22, wings: WINGS.low, weight: [0.8, 0.8], legs: 'kneel', body: {tronco: [-20, 0, 0], abdomen: [-9, 0, 0], cabeca: [8, 0, 0]}, move: {quadril: [0, -3, -1.8]}, cloth: [12, 8]},
            both([0, 35, -12.4], [0, -0.82, -0.58])),
        {t: 28}
    ], 0.5));

    // spears of light: the left hand gathers them above, then casts them forward (14)
    made.push(write('lancas', 26, 'once', [
        {t: 0},
        {t: 9, wings: WINGS.raised, legs: 'tuck', body: {tronco: [10, 22, 0], cabeca: [6, -14, 0]},
            right: {grip: [12, 36, -7], blade: [0.35, -0.9, -0.25]},
            left: {dir: [-0.55, 0.8, 0.15], toward: [0, 0.2, 1], fold: 55, twist: -30}, hands: {esquerda: [-1, 1]}, cloth: [4, 6]},
        {t: 12.5, wings: WINGS.burst, weight: [0.5, 0.5], legs: 'tuck', body: {tronco: [14, 30, 0], cabeca: [8, -18, 0]},
            right: {grip: [12.5, 36, -6], blade: [0.4, -0.88, -0.2]},
            left: {dir: [-0.5, 0.72, 0.48], toward: [0, 0.2, 1], fold: 70, twist: -34}, hands: {esquerda: [0.5, 0]}, cloth: [0, 8]},
        {t: 15, wings: WINGS.sweep, legs: 'stride', body: {tronco: [-16, -24, 0], cabeca: [-4, 16, 0]}, move: {quadril: [0, -1, -2]},
            right: {grip: [13, 38, -3], blade: [0.5, -0.8, 0.3]},
            left: {dir: [-0.16, 0.02, -1], toward: [0, 1, 0], fold: 6}, hands: {esquerda: [-1, 1]}, cloth: [18, 8]},
        {t: 19, wings: WINGS.sweep, weight: [0.6, 0.6], legs: 'stride', body: {tronco: [-12, -18, 0], cabeca: [-3, 12, 0]},
            right: {grip: [12.5, 37, -5], blade: [0.45, -0.85, 0.15]},
            left: {dir: [-0.2, -0.14, -1], toward: [0, 1, 0], fold: 12}, hands: {esquerda: [-0.6, 0.6]}, cloth: [10, 5]},
        {t: 26}
    ], 0.6));

    // three volleys: the wings drawn back and flung forward on 10, 20 and 30
    (function () {
        const keys = [{t: 0}];
        [10, 20, 30].forEach((beat, n) => {
            keys.push({t: beat - 3.5, wings: WINGS.back, legs: 'tuck', body: {tronco: [12, 0, 0], cabeca: [-8, 0, 0]},
                right: {grip: [11, 38, -7], blade: [0.35, -0.9, -0.2]}, left: {dir: [-0.8, -0.5, -0.25], fold: 40}, hands: {esquerda: [-0.5, 0.5]}, cloth: [-4, 6]});
            keys.push({t: beat + 0.5, wings: WINGS.sweep, weight: [1.25, n === 1 ? 1.1 : 1.2], legs: 'stride', body: {tronco: [-12, 0, 0], cabeca: [8, 0, 0]}, move: {quadril: [0, -1, 1.5]},
                right: {grip: [12, 37, -5], blade: [0.45, -0.88, 0]}, left: {dir: [-0.85, -0.45, -0.3], fold: 25}, hands: {esquerda: [-0.8, 0.8]}, cloth: [20, 10]});
        });
        keys.push({t: 40});
        made.push(write('penas', 40, 'once', keys, 0.7));
    })();

    // the sword thrown with the right hand (let go on 12), the arm held out to catch it
    made.push(write('arremesso', 44, 'once', [
        {t: 0},
        {t: 8, wings: WINGS.raised, legs: 'tuck', body: {tronco: [8, -32, 0], abdomen: [0, -14, 0], cabeca: [0, 26, 0]},
            right: {grip: [13, 49, 3], blade: [0.5, 0.35, 0.8], pole: {direita: [1, -0.6, 0.2]}}, left: {dir: [-0.45, -0.3, -0.85], fold: 30}, hands: {esquerda: [-0.6, 0.6]}, cloth: [0, 4]},
        {t: 13, wings: WINGS.sweep, legs: 'stride', body: {tronco: [-14, 26, 0], abdomen: [-4, 12, 0], cabeca: [-4, -18, 0]}, move: {quadril: [0, -1, -2.5]},
            right: {dir: [0.18, -0.1, -1], toward: [0, 1, 0], fold: 8}, hands: {direita: [-0.9, 0.7]}, left: {dir: [-0.9, -0.35, 0.3], fold: 30}, cloth: [20, 10]},
        {t: 22, wings: WINGS.open, weight: [0.6, 0.6], legs: 'proud', body: {tronco: [-4, 14, 0], cabeca: [-2, -8, 0]},
            right: {dir: [0.35, -0.2, -0.9], toward: [0, 1, 0], fold: 20}, hands: {direita: [-0.8, 0.6]}, left: {dir: [-0.8, -0.55, -0.2], fold: 28}, cloth: [6, 4]},
        {t: 34, wings: WINGS.rest, legs: 'rest', right: {dir: [0.4, -0.45, -0.8], toward: [0, 1, -0.3], fold: 45}, hands: {direita: [-0.5, 0.4]}, left: {dir: [-0.7, -0.65, -0.25], fold: 30}},
        {t: 44}
    ], 0.6));

    // the stolen sword thrown with the left hand
    made.push(write('arremesso_esquerdo', 44, 'once', [
        {t: 0},
        {t: 8, wings: WINGS.raised, legs: 'tuck', body: {tronco: [8, 32, 0], abdomen: [0, 14, 0], cabeca: [0, -26, 0]},
            right: {grip: [10, 38, -8], blade: [0.3, -0.93, -0.2]}, left: {dir: [-0.7, 0.5, 0.5], toward: [0, 0.3, 1], fold: 70}, hands: {esquerda: [0.2, 0]}, cloth: [0, 4]},
        {t: 13, wings: WINGS.sweep, legs: 'stride', body: {tronco: [-14, -26, 0], abdomen: [-4, -12, 0], cabeca: [-4, 18, 0]}, move: {quadril: [0, -1, -2.5]},
            right: {grip: [12, 38, -5], blade: [0.45, -0.85, 0.25]}, left: {dir: [-0.18, -0.1, -1], toward: [0, 1, 0], fold: 8}, hands: {esquerda: [-0.9, 0.7]}, cloth: [20, 10]},
        {t: 30, wings: WINGS.open, weight: [0.5, 0.5], right: {grip: [11, 39, -7], blade: [0.35, -0.9, 0.05]},
            left: {dir: [-0.35, -0.3, -0.89], toward: [0, 1, 0], fold: 28}, hands: {esquerda: [-0.6, 0.5]}, cloth: [6, 4]},
        {t: 44}
    ], 0.6));

    // swoops on the sword it wants: the left hand clawing forward
    made.push(write('roubo', 45, 'once', [
        {t: 0},
        {t: 8, wings: WINGS.raised, legs: 'tuck', body: {tronco: [10, 24, 0], cabeca: [4, -16, 0]},
            right: {grip: [12, 37, -5], blade: [0.4, -0.85, 0.3]}, left: {dir: [-0.8, 0.2, 0.55], toward: [0, 0, -1], fold: 60}, hands: {esquerda: [-1, 1]}},
        {t: 16, wings: WINGS.back, legs: 'stride', body: {tronco: [-28, -14, 0], abdomen: [-8, 0, 0], cabeca: [22, 8, 0]},
            right: {grip: [13, 38, -1], blade: [0.4, -0.6, 0.7]}, left: {dir: [-0.2, -0.2, -0.96], toward: [0, 1, 0], fold: 14}, hands: {esquerda: [-1, 1]}, cloth: [38, 8]},
        {t: 34, wings: WINGS.back, weight: [0.8, 0.8], legs: 'stride', body: {tronco: [-24, -12, 0], abdomen: [-6, 0, 0], cabeca: [18, 6, 0]},
            right: {grip: [13, 38, -1], blade: [0.4, -0.6, 0.7]}, left: {dir: [-0.25, -0.3, -0.92], toward: [0, 1, 0], fold: 30}, hands: {esquerda: [0.8, 0]}, cloth: [30, 6]},
        {t: 45}
    ], 0.8));

    // seizes its foe and carries it up: wings raised high, both arms forward (the flapping is added by the renderer)
    made.push(write('ascensao', 100, 'once', [
        {t: 0},
        {t: 16, wings: WINGS.raised, legs: 'tuck', body: {tronco: [16, 0, 0], cabeca: [12, 0, 0]},
            right: {grip: [14, 50, -4], blade: [0.25, 0.9, 0.35], pole: {direita: [1, -0.5, 0.4]}}, left: {dir: [-0.75, 0.55, -0.35], fold: 35}, hands: {esquerda: [-1, 1]}, cloth: [0, 8]},
        {t: 27, legs: 'stride', body: {tronco: [-18, 0, 0], cabeca: [10, 0, 0]},
            right: {grip: [13, 41, -6], blade: [0.5, -0.8, 0.3]}, left: {dir: [-0.12, -0.15, -1], toward: [0, 1, 0], fold: 28}, hands: {esquerda: [0.7, 0]}, cloth: [24, 6]},
        {t: 80, legs: 'straight', body: {tronco: [-6, 0, 0], cabeca: [20, 0, 0]},
            right: {grip: [13, 40, -6], blade: [0.5, -0.82, 0.25]}, left: {dir: [-0.14, -0.2, -1], toward: [0, 1, 0], fold: 30}, hands: {esquerda: [0.7, 0]}, cloth: [-14, 6]},
        {t: 100}
    ], 0.8));

    // the rain of spears: sword and hand lifted to the sky
    made.push(write('chuva', 60, 'once', [
        {t: 0},
        {t: 9, wings: WINGS.closed, weight: [0.35, 0.35], legs: 'tuck', body: {tronco: [-10, 0, 0], cabeca: [-12, 0, 0]},
            right: {grip: [9, 40, -9], blade: [0.2, -0.7, -0.7]}, left: {dir: [-0.4, -0.7, -0.6], fold: 60}, cloth: [-6, -3]},
        {t: 16, wings: WINGS.burst, legs: 'straight', body: {tronco: [16, 0, 0], abdomen: [6, 0, 0], cabeca: [26, 0, 0], aureola: [0, 0, 55], aureola_interna: [0, 0, -80]}, move: {quadril: [0, 2.5, 0]},
            right: {grip: [11, 60, -3], blade: [0.12, 1, -0.06], pole: {direita: [1, -0.1, 0.3]}},
            left: {dir: [-0.62, 0.78, -0.08], toward: [0.4, 0.5, -0.7], fold: 18, twist: -20}, hands: {esquerda: [-1, 1]}, cloth: [-4, 22]},
        {t: 34, wings: WINGS.open, legs: 'straight', body: {tronco: [12, 0, 0], cabeca: [22, 4, 0], aureola: [0, 0, 120], aureola_interna: [0, 0, -170]}, move: {quadril: [0, 1.6, 0]},
            right: {grip: [11, 59.5, -3], blade: [0.14, 1, -0.1], pole: {direita: [1, -0.1, 0.3]}},
            left: {dir: [-0.66, 0.74, -0.1], toward: [0.4, 0.5, -0.7], fold: 22, twist: -20}, hands: {esquerda: [-0.9, 1]}, cloth: [6, 14]},
        {t: 50, wings: WINGS.burst, weight: [0.8, 0.8], legs: 'straight', body: {tronco: [12, 0, 0], cabeca: [20, -4, 0], aureola: [0, 0, 190], aureola_interna: [0, 0, -260]}, move: {quadril: [0, 2, 0]},
            right: {grip: [11, 60, -3], blade: [0.1, 1, -0.06], pole: {direita: [1, -0.1, 0.3]}},
            left: {dir: [-0.62, 0.78, -0.08], toward: [0.4, 0.5, -0.7], fold: 18, twist: -20}, hands: {esquerda: [-1, 1]}, cloth: [0, 18]},
        {t: 60, body: {aureola: [0, 0, 0], aureola_interna: [0, 0, 0]}}
    ], 0.8));

    // judgment: spread like a cross, the halo turning, while the beams sweep
    made.push(write('julgamento', 90, 'once', [
        {t: 0},
        {t: 12, wings: WINGS.closed, weight: [0.5, 0.5], legs: 'tuck', body: {tronco: [-14, 0, 0], cabeca: [-20, 0, 0]}, move: {quadril: [0, -2, 0]},
            right: {grip: [6, 42, -10], blade: [-0.3, -0.9, -0.2]}, left: {dir: [-0.35, -0.75, -0.55], fold: 70}, cloth: [-8, -4]},
        {t: 21, wings: WINGS.burst, legs: 'limp', body: {tronco: [14, 0, 0], cabeca: [18, 0, 0], aureola: [0, 0, 90], aureola_interna: [0, 0, -120]}, move: {quadril: [0, 3, 0]},
            right: {dir: [0.98, 0.14, -0.1], toward: [0, 0.2, -1], fold: 10, twist: -20},
            left: {dir: [-0.98, 0.14, -0.1], toward: [0, 0.2, -1], fold: 10, twist: 20}, hands: {esquerda: [-1, 1]}, cloth: [-6, 28]},
        {t: 50, wings: WINGS.flat, legs: 'limp', body: {tronco: [10, 0, 0], cabeca: [10, 6, 0], aureola: [0, 0, 240], aureola_interna: [0, 0, -320]}, move: {quadril: [0, 1.5, 0]},
            right: {dir: [0.99, 0.08, -0.1], toward: [0, 0.2, -1], fold: 14, twist: -20},
            left: {dir: [-0.99, 0.08, -0.1], toward: [0, 0.2, -1], fold: 14, twist: 20}, hands: {esquerda: [-0.9, 1]}, cloth: [4, 18]},
        {t: 76, wings: WINGS.open, legs: 'limp', body: {tronco: [12, 0, 0], cabeca: [14, -6, 0], aureola: [0, 0, 400], aureola_interna: [0, 0, -520]}, move: {quadril: [0, 2.4, 0]},
            right: {dir: [0.98, 0.14, -0.1], toward: [0, 0.2, -1], fold: 10, twist: -20},
            left: {dir: [-0.98, 0.14, -0.1], toward: [0, 0.2, -1], fold: 10, twist: 20}, hands: {esquerda: [-1, 1]}, cloth: [0, 22]},
        {t: 90, body: {aureola: [0, 0, 360], aureola_interna: [0, 0, -720]}}
    ], 0.6));

    // the dive: the sword raised in both hands, driven into the ground on 22, on one knee, wings spread over it
    made.push(write('explosao', 56, 'once', [
        {t: 0},
        Object.assign({t: 9, wings: WINGS.raised, legs: 'tuck', body: {tronco: [14, 0, 0], cabeca: [10, 0, 0]}, move: {quadril: [0, 2, 0]}, cloth: [-6, 8]},
            both([0.5, 55, -8], [0, 0.85, 0.52], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 16, wings: WINGS.back, legs: 'stride', body: {quadril: [-16, 0, 0], tronco: [4, 0, 0], cabeca: [14, 0, 0]}, cloth: [-30, 12]},
            both([0.5, 53, -10], [0, 0.4, -0.9], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 22, wings: WINGS.burst, weight: [0.85, 0.85], legs: 'kneel', body: {tronco: [-22, 0, 0], abdomen: [-10, 0, 0], cabeca: [-8, 0, 0], aureola: [0, 0, 60]}, move: {quadril: [0, -6, 0]}, cloth: [34, 28]},
            both([0, 37, -12], [0, -1, -0.04])),
        Object.assign({t: 26, wings: WINGS.low, legs: 'kneel', body: {tronco: [-26, 0, 0], abdomen: [-12, 0, 0], cabeca: [-14, 0, 0], aureola: [0, 0, 44]}, move: {quadril: [0, -7, 0]}, cloth: [8, 16]},
            both([0, 35.5, -12], [0, -1, -0.04])),
        Object.assign({t: 40, wings: WINGS.low, weight: [0.9, 0.9], legs: 'kneel', body: {tronco: [-18, 0, 0], abdomen: [-8, 0, 0], cabeca: [14, 0, 0], aureola: [0, 0, 16]}, move: {quadril: [0, -5.5, 0]}, cloth: [2, 6]},
            both([0, 36.5, -12], [0, -1, -0.04])),
        {t: 56}
    ], 0.5));

    // leaving: head to the sky, arms open (the flapping is added by the renderer)
    made.push(write('partida', 40, 'hold', [
        {t: 0},
        {t: 14, legs: 'straight', body: {tronco: [10, 0, 0], cabeca: [24, 0, 0]},
            right: {grip: [13, 41, -6], blade: [0.35, -0.93, -0.1]}, left: {dir: [-0.85, -0.5, -0.15], fold: 25}, hands: {esquerda: [-0.8, 0.8]}, cloth: [-10, 8]},
        {t: 40, legs: 'straight', body: {tronco: [14, 0, 0], cabeca: [30, 0, 0]},
            right: {grip: [13, 42, -6], blade: [0.25, -0.96, -0.1]}, left: {dir: [-0.7, -0.7, -0.1], fold: 18}, hands: {esquerda: [-0.8, 0.8]}, cloth: [-22, 6]}
    ], 0.8));

    // defeated (1.76.0, watched in a cutscene of ten seconds): struck, torn by the light twice (arching and curling), it
    // goes slack and falls, wings trailing up; lands on its knees at 80 propped on its sword, the halo breaking loose; lifts
    // its head to the sky; is raised again (124) with everything opening until the light bursts it at 162
    (function () {
        const out = (x, y, z, fold) => ({
            right: {dir: [x, y, z], toward: [0, 0, -1], fold: fold}, left: {dir: [-x, y, z], toward: [0, 0, -1], fold: fold}
        });
        const arched = (t, k, shake, w) => Object.assign({t: t, wings: WINGS.burst, weight: [w, w * 0.92], legs: 'limp', move: {quadril: [shake * 0.8, 1.5 * k, 0]},
            body: {abdomen: [12 * k, shake * 3, shake * 4], tronco: [22 * k, shake * 6, shake * 5], cabeca: [32 * k, -shake * 8, shake * 6],
                aureola: [-14 * k, 0, 9 * t], aureola_interna: [20 * k, 0, -13 * t]}, hands: {esquerda: [-1, 1], direita: [-0.3, 0.2]}, cloth: [-22, 24]},
            out(0.85, -0.38, 0.35, 16));
        const curled = (t, shake) => Object.assign({t: t, wings: WINGS.tight, weight: [0.8, 0.74], legs: 'tuck', move: {quadril: [shake, -2.5, 0]},
            body: {abdomen: [-14, shake * 3, shake * 4], tronco: [-20, -shake * 5, -shake * 6], cabeca: [-30, shake * 8, shake * 5],
                aureola: [8, 0, 9 * t], aureola_interna: [-10, 0, -13 * t]}, hands: {esquerda: [0.8, 0], direita: [0.2, 0]}, cloth: [18, 6]},
            both([0, 40, -9], [0.1, -0.96, -0.28]));
        const knelt = (t, hips, bow, head, wings, halo, turn, arms, extra) => Object.assign({t: t, wings: wings, legs: 'kneel',
            move: {quadril: [0, hips, -1.5], aureola: halo},
            body: {abdomen: [-bow * 0.6, 0, 0], tronco: [-bow, 0, 0], cabeca: [head, 0, 0], aureola: turn,
                ombreira_direita: [0, 0, -4], ombreira_esquerda: [0, 0, 4]}}, arms, extra);
        const propped = {right: {grip: [9, 31, -13], blade: [0.05, -1, -0.12]}, left: {dir: [-0.42, -0.88, -0.24], fold: 26},
            hands: {esquerda: [-0.2, 0.4]}};
        made.push(write('morte', 200, 'hold', [
            {t: 0},
            arched(5, 1, 0.6, 0.9),
            curled(14, -0.9),
            arched(22, 1.15, -0.7, 1.05),
            curled(31, 1),
            // slack: the wings and cloth left behind as it drops
            Object.assign({t: 42, wings: WINGS.raised, legs: 'limp', move: {quadril: [0, 0, 0]}, body: {tronco: [8, 4, 3], cabeca: [20, -6, 8], aureola: [0, 0, 380]},
                hands: {esquerda: [-0.2, 0.2]}, cloth: [-18, 12]}, out(0.62, -0.7, 0.2, 30)),
            Object.assign({t: 62, wings: WINGS.flat, weight: [1.15, 1.05], legs: 'tuck', body: {tronco: [-6, -4, -3], cabeca: [-12, 6, -6], aureola: [6, 0, 430]},
                hands: {esquerda: [-0.4, 0.3]}, cloth: [-24, 12]}, out(0.72, 0.18, 0.3, 22)),
            // the knees strike the ground, give, and settle
            knelt(80, -11, 24, -26, WINGS.low, [0, 0, 0], [8, 0, 470], propped, {weight: [1.25, 1.18], cloth: [34, 26]}),
            knelt(86, -7.5, 12, -12, WINGS.low, [0, 1.2, 0], [4, 0, 480], propped, {cloth: [8, 14]}),
            knelt(96, -9, 20, -28, WINGS.droop, [0, 0, 0], [6, 0, 494], propped, {cloth: [3, 4]}),
            // the halo shudders, breaks loose and falls behind it
            knelt(104, -9.2, 21, -30, WINGS.droop, [1.5, 1, 0], [14, 8, 500], propped, {cloth: [2, 4]}),
            knelt(108, -9.2, 20, -24, WINGS.droop, [-1.8, -1, 1], [24, -10, 504], propped, {cloth: [2, 4]}),
            knelt(118, -9, 8, 14, WINGS.droop, [-3, -17, 9], [78, 22, 540], propped, {weight: [0.92, 0.98], cloth: [0, 5]}),
            // it lifts its face to the sky, a hand reaching up
            knelt(128, -7.5, -6, 30, WINGS.low, [-3.5, -20, 10], [86, 28, 548],
                {right: {grip: [10, 31, -12], blade: [0.12, -1, -0.1]}, left: {dir: [-0.28, 0.9, -0.34], toward: [0, 0.2, -1], fold: 20}, hands: {esquerda: [-0.8, 0.8]}},
                {cloth: [-4, 8]}),
            // and is raised by it, everything opening
            Object.assign({t: 142, wings: WINGS.open, weight: [0.82, 0.78], legs: 'limp', move: {quadril: [0, 3, 0], aureola: [-3, -12, 8]},
                body: {abdomen: [8, 0, 0], tronco: [14, 4, 2], cabeca: [26, -4, 3], aureola: [60, 20, 640]},
                hands: {esquerda: [-0.9, 0.9], direita: [-0.3, 0.3]}, cloth: [-16, 16]}, out(0.8, -0.45, 0.28, 18)),
            Object.assign({t: 154, wings: WINGS.burst, weight: [1.05, 1], legs: 'limp', move: {quadril: [0.6, 6.5, 0], aureola: [0, -2, 2]},
                body: {abdomen: [12, 0, -2], tronco: [22, -4, -3], cabeca: [34, 5, -4], aureola: [10, 0, 900]},
                hands: {esquerda: [-1, 1], direita: [-0.4, 0.4]}, cloth: [-16, 18]}, out(0.9, -0.12, 0.38, 10)),
            Object.assign({t: 162, wings: WINGS.burst, weight: [1.3, 1.24], legs: 'proud', move: {quadril: [0, 10, 0], aureola: [0, 3, 0]},
                body: {abdomen: [16, 0, 0], tronco: [30, 0, 0], cabeca: [42, 0, 0], aureola: [-24, 0, 1240], aureola_interna: [36, 0, -1800],
                    ombreira_direita: [0, 0, 18], ombreira_esquerda: [0, 0, -18]},
                hands: {esquerda: [-1, 1], direita: [-0.5, 0.5]}, cloth: [-22, 26]}, out(0.92, 0.14, 0.36, 4)),
            Object.assign({t: 200, wings: WINGS.burst, weight: [1.3, 1.24], legs: 'proud', move: {quadril: [0, 12, 0]},
                body: {abdomen: [16, 0, 0], tronco: [30, 0, 0], cabeca: [42, 0, 0], aureola: [-24, 0, 1500], aureola_interna: [36, 0, -2200]},
                hands: {esquerda: [-1, 1], direita: [-0.5, 0.5]}, cloth: [-20, 24]}, out(0.92, 0.14, 0.36, 4))
        ], 0.6));
    })();

    // holding the stolen sword in the left hand, away from its own (a pose: only the left arm is taken from it)
    made.push(write('roubada', 20, 'loop', [0, 20].map(t => ({t: t,
        left: {dir: [-0.72, -0.66, -0.2], toward: [0, 0.15, -1], fold: 52, twist: 36}, hands: {esquerda: [0.15, 0]}})), 0));

    // 1.75.0 ---------------------------------------------------------------

    // the beam: gathers light before its chest, braces, and pours it forward with the left hand, pushed back by it
    made.push(write('raio', 86, 'once', [
        {t: 0},
        {t: 12, wings: WINGS.back, legs: 'tuck', body: {tronco: [8, -16, 0], cabeca: [-6, 10, 0], aureola: [0, 0, 40]},
            right: {grip: [13, 37, -2], blade: [0.5, -0.72, 0.48]},
            left: {dir: [-0.5, -0.55, -0.66], toward: [0.5, 0.5, -0.6], fold: 70}, hands: {esquerda: [-0.4, 0.6]}, cloth: [-6, 6]},
        {t: 25, wings: WINGS.closed, weight: [0.55, 0.52], legs: 'tuck', move: {quadril: [0, -1.5, -1]},
            body: {abdomen: [-8, 0, 0], tronco: [-12, 14, 0], cabeca: [-10, -10, 0], aureola: [0, 0, 130], aureola_interna: [0, 0, -180]},
            right: {grip: [13, 37, -3], blade: [0.5, -0.76, 0.4]},
            left: {dir: [-0.55, -0.5, -0.66], toward: [0.6, 0.5, -0.5], fold: 92}, hands: {esquerda: [0.5, 0.2]}, cloth: [-12, -2]},
        {t: 31, wings: WINGS.burst, legs: 'stride', move: {quadril: [0, 1.5, 4]},
            body: {abdomen: [6, 0, 0], tronco: [14, -26, 0], cabeca: [-8, 22, 0], aureola: [0, 0, 220], aureola_interna: [0, 0, -300]},
            right: {grip: [14, 40, 2], blade: [0.62, -0.5, 0.6], pole: {direita: [1, -0.5, 0.4]}},
            left: {dir: [-0.1, -0.04, -1], toward: [0, 1, 0], fold: 3}, hands: {esquerda: [-1, 1]}, cloth: [30, 18]},
        {t: 38, wings: WINGS.open, legs: 'stride', move: {quadril: [0, 0.8, 2.4]},
            body: {tronco: [8, -22, 0], cabeca: [-6, 18, 0], aureola: [0, 0, 280], aureola_interna: [0, 0, -390]},
            right: {grip: [14, 40, 1], blade: [0.6, -0.55, 0.58], pole: {direita: [1, -0.5, 0.4]}},
            left: {dir: [-0.1, -0.08, -1], toward: [0, 1, 0], fold: 8}, hands: {esquerda: [-0.9, 1]}, cloth: [24, 14]},
        {t: 50, wings: WINGS.burst, weight: [0.8, 0.76], legs: 'stride', move: {quadril: [0, 1.4, 3]},
            body: {tronco: [10, -23, 0], cabeca: [-7, 19, 0], aureola: [0, 0, 380], aureola_interna: [0, 0, -520]},
            right: {grip: [14, 40, 2], blade: [0.62, -0.52, 0.58], pole: {direita: [1, -0.5, 0.4]}},
            left: {dir: [-0.1, -0.05, -1], toward: [0, 1, 0], fold: 5}, hands: {esquerda: [-1, 1]}, cloth: [30, 16]},
        {t: 62, wings: WINGS.open, legs: 'stride', move: {quadril: [0, 0.8, 2.4]},
            body: {tronco: [8, -22, 0], cabeca: [-6, 18, 0], aureola: [0, 0, 460], aureola_interna: [0, 0, -640]},
            right: {grip: [14, 40, 1], blade: [0.6, -0.55, 0.58], pole: {direita: [1, -0.5, 0.4]}},
            left: {dir: [-0.1, -0.08, -1], toward: [0, 1, 0], fold: 8}, hands: {esquerda: [-0.9, 1]}, cloth: [22, 12]},
        {t: 74, wings: WINGS.burst, weight: [0.55, 0.5], legs: 'tuck', move: {quadril: [0, 0.4, 1.4]},
            body: {tronco: [4, -14, 0], cabeca: [-3, 10, 0], aureola: [0, 0, 500], aureola_interna: [0, 0, -700]},
            right: {grip: [13, 39, -4], blade: [0.5, -0.8, 0.3]},
            left: {dir: [-0.35, -0.4, -0.85], toward: [0, 1, 0], fold: 30}, hands: {esquerda: [0.4, 0]}, cloth: [8, 6]},
        {t: 86, body: {aureola: [0, 0, 540], aureola_interna: [0, 0, -720]}}
    ], 0.6));

    // the halos: it opens its arms low as the rings of runes appear, and beats once for every ray they fire
    (function () {
        const open = (s, lift) => ({dir: [s * 0.82, -0.52 + lift, -0.24], toward: [0, 0.1, -1], fold: 16, twist: -s * 24});
        const keys = [{t: 0},
            {t: 10, wings: WINGS.raised, legs: 'tuck', move: {quadril: [0, -1, 0]},
                body: {tronco: [-10, 0, 0], cabeca: [-14, 0, 0], aureola: [0, 0, 30]},
                right: open(1, -0.2), left: open(-1, -0.2), hands: {esquerda: [0.3, 0], direita: [-0.1, 0]}, cloth: [-6, -2]},
            {t: 19, wings: WINGS.flat, legs: 'straight', move: {quadril: [0, 2.6, 0]},
                body: {tronco: [10, 0, 0], cabeca: [16, 0, 0], aureola: [0, 0, 110], aureola_interna: [0, 0, -160]},
                right: open(1, 0.32), left: open(-1, 0.32), hands: {esquerda: [-1, 1]}, cloth: [-4, 22]}];
        for (let i = 0; i < 6; i++) {
            const at = 26 + i * 7, side = i % 2 === 0 ? 1 : -1;
            keys.push({t: at + 1, wings: WINGS.sweep, weight: [side > 0 ? 0.75 : 0.5, side > 0 ? 0.5 : 0.75], legs: 'straight',
                move: {quadril: [0, 1.2, 0.8]},
                body: {tronco: [4, side * 7, 0], cabeca: [8, -side * 5, 0], aureola: [0, 0, 150 + i * 40], aureola_interna: [0, 0, -210 - i * 56]},
                right: open(1, side > 0 ? 0.12 : 0.28), left: open(-1, side < 0 ? 0.12 : 0.28), hands: {esquerda: [-0.4, 0.6]}, cloth: [10, 14]});
            keys.push({t: at + 4.5, wings: WINGS.open, legs: 'straight', move: {quadril: [0, 2.4, 0]},
                body: {tronco: [9, side * 2, 0], cabeca: [13, 0, 0], aureola: [0, 0, 172 + i * 40], aureola_interna: [0, 0, -240 - i * 56]},
                right: open(1, 0.3), left: open(-1, 0.3), hands: {esquerda: [-1, 1]}, cloth: [0, 18]});
        }
        keys.push({t: 80, body: {aureola: [0, 0, 360], aureola_interna: [0, 0, -720]}});
        made.push(write('aureolas', 80, 'once', keys, 0.5));
    })();

    // the cross: the sword raised in both hands, driven in (20), and driven deeper (34) as the second star cracks out
    made.push(write('cruz', 70, 'once', [
        {t: 0},
        Object.assign({t: 10, wings: WINGS.raised, legs: 'tuck', body: {tronco: [14, 0, 0], cabeca: [10, 0, 0]}, move: {quadril: [0, 2.5, 0]}, cloth: [-6, 8]},
            both([0.5, 56, -8], [0, 0.85, 0.52], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 15, wings: WINGS.back, legs: 'stride', body: {quadril: [-10, 0, 0], tronco: [12, 0, 0], cabeca: [4, 0, 0], aureola: [0, 0, 30]}, move: {quadril: [0, 3.5, 0]}, cloth: [-24, 14]},
            both([0.5, 57, -7], [0, 0.68, 0.73], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 20.5, wings: WINGS.burst, weight: [0.9, 0.86], legs: 'kneel', body: {tronco: [-24, 0, 0], abdomen: [-11, 0, 0], cabeca: [-8, 0, 0], aureola: [0, 0, 100]}, move: {quadril: [0, -7, 0]}, cloth: [38, 30]},
            both([0, 36, -12], [0, -1, -0.04])),
        Object.assign({t: 27, wings: WINGS.low, legs: 'kneel', body: {tronco: [-16, 0, 0], abdomen: [-7, 0, 0], cabeca: [4, 0, 0], aureola: [0, 0, 130]}, move: {quadril: [0, -5.5, 0]}, cloth: [6, 12]},
            both([0, 37, -12], [0, -1, -0.04])),
        Object.assign({t: 31, wings: WINGS.raised, weight: [0.7, 0.66], legs: 'kneel', body: {tronco: [-6, 0, 0], cabeca: [14, 0, 0], aureola: [0, 0, 150]}, move: {quadril: [0, -4, 0]}, cloth: [-4, 8]},
            both([0, 39, -12], [0, -1, -0.06])),
        Object.assign({t: 35, wings: WINGS.burst, weight: [0.75, 0.72], legs: 'kneel', body: {tronco: [-28, 0, 0], abdomen: [-13, 0, 0], cabeca: [-14, 0, 0], aureola: [0, 0, 220]}, move: {quadril: [0, -8, 0]}, cloth: [30, 24]},
            both([0, 35, -12], [0, -1, -0.04])),
        Object.assign({t: 50, wings: WINGS.low, weight: [0.9, 0.9], legs: 'kneel', body: {tronco: [-18, 0, 0], abdomen: [-8, 0, 0], cabeca: [16, 0, 0], aureola: [0, 0, 300]}, move: {quadril: [0, -5.5, 0]}, cloth: [2, 6]},
            both([0, 36.5, -12], [0, -1, -0.04])),
        {t: 70, body: {aureola: [0, 0, 360]}}
    ], 0.5));

    // three cuts from nowhere: across (15), back (27), and down from overhead with both hands (39)
    made.push(write('fantasma', 50, 'once', [
        {t: 0},
        {t: 6, wings: WINGS.closed, weight: [0.6, 0.6], legs: 'tuck', body: {tronco: [-6, -14, 0], cabeca: [-6, 10, 0]},
            right: {grip: [13, 44, -6], blade: [0.7, 0, 0.5], pole: {direita: [1, -0.3, 0.6]}}, left: {dir: [-0.6, -0.55, -0.55], fold: 45}, cloth: [-6, -2]},
        {t: 12.5, wings: WINGS.raised, legs: 'tuck', body: {tronco: [8, -32, 0], abdomen: [0, -14, 0], cabeca: [2, 26, 0]},
            right: {grip: [14.5, 52, -4], blade: [0.8, 0.5, 0.34], pole: {direita: [1, -0.2, 0.6]}},
            left: {dir: [-0.5, -0.5, -0.7], fold: 48}, hands: {esquerda: [-0.7, 0.7]}, cloth: [6, 4]},
        {t: 15.5, wings: WINGS.sweep, weight: [0.5, 0.45], legs: 'stride', body: {tronco: [-14, 30, 0], abdomen: [-6, 15, 0], cabeca: [-6, -20, 0]}, move: {quadril: [0, -1.5, -2.4]},
            right: {grip: [-4, 37, -12], blade: [-0.88, -0.4, -0.25], pole: {direita: [1, -0.6, 0.4]}},
            left: {dir: [-0.95, -0.1, 0.3], fold: 30}, hands: {esquerda: [0.6, 0]}, cloth: [24, 12]},
        {t: 19, wings: WINGS.back, weight: [0.7, 0.7], legs: 'tuck', body: {tronco: [-4, 38, 0], abdomen: [-2, 17, 0], cabeca: [0, -26, 0]},
            right: {grip: [-5, 41, -9], blade: [-0.88, 0.1, 0.4], pole: {direita: [1, -0.6, 0.4]}},
            left: {dir: [-0.85, -0.35, 0.4], fold: 40}, cloth: [8, 8]},
        {t: 24.5, wings: WINGS.raised, legs: 'tuck', body: {tronco: [8, 34, 0], abdomen: [0, 14, 0], cabeca: [2, -24, 0]},
            right: {grip: [-3, 50, -9], blade: [-0.72, 0.62, -0.1], pole: {direita: [1, -0.4, 0.2]}},
            left: {dir: [-0.8, -0.5, 0.2], fold: 55}, cloth: [8, 6]},
        {t: 27.5, wings: WINGS.burst, weight: [0.6, 0.55], legs: 'stride', body: {tronco: [-12, -34, 0], abdomen: [-4, -16, 0], cabeca: [-4, 22, 0]}, move: {quadril: [0, -1.5, -2.6]},
            right: {grip: [12.5, 38, -11], blade: [0.9, -0.28, -0.32], pole: {direita: [0.6, -0.6, 1]}},
            left: {dir: [-0.7, -0.45, -0.55], fold: 35}, hands: {esquerda: [-0.4, 0.4]}, cloth: [24, 16]},
        Object.assign({t: 33.5, wings: WINGS.raised, legs: 'tuck', body: {tronco: [14, -6, 0], cabeca: [-10, 4, 0]}, move: {quadril: [0, 2, 0]}, cloth: [10, 8]},
            both([0.5, 55, -8], [0, 0.82, 0.57], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 37, wings: WINGS.burst, weight: [0.75, 0.7], legs: 'stride', body: {tronco: [18, 0, 0], abdomen: [8, 0, 0], cabeca: [-16, 0, 0]}, move: {quadril: [0, 2.8, 0]}, cloth: [4, 8]},
            both([0.5, 56, -6], [0, 0.6, 0.8], {pole: {direita: [1, 0, 0.3], esquerda: [-1, 0, 0.3]}})),
        Object.assign({t: 39.5, wings: WINGS.sweep, legs: 'kneel', body: {tronco: [-26, 0, 0], abdomen: [-13, 0, 0], cabeca: [16, 0, 0]}, move: {quadril: [0, -4, -2.4]}, cloth: [34, 16]},
            both([0, 36, -13], [0, -0.72, -0.7])),
        Object.assign({t: 43, wings: WINGS.low, weight: [0.8, 0.8], legs: 'kneel', body: {tronco: [-20, 0, 0], abdomen: [-9, 0, 0], cabeca: [8, 0, 0]}, move: {quadril: [0, -3, -1.8]}, cloth: [12, 8]},
            both([0, 35, -12.4], [0, -0.82, -0.58])),
        {t: 50}
    ], 0.4));

    // the pull: arms and wings wide, drawing everything in round its heart, curled on it, and flung open (48)
    made.push(write('gravidade', 70, 'once', [
        {t: 0},
        {t: 10, wings: WINGS.flat, legs: 'limp', move: {quadril: [0, 2, 0]}, body: {tronco: [8, 0, 0], cabeca: [10, 0, 0], aureola: [0, 0, 60], aureola_interna: [0, 0, -90]},
            right: {dir: [0.9, 0.1, -0.42], toward: [-0.4, 0, -1], fold: 14, twist: -30},
            left: {dir: [-0.9, 0.1, -0.42], toward: [0.4, 0, -1], fold: 14, twist: 30}, hands: {esquerda: [-1, 1], direita: [-0.4, 0.4]}, cloth: [-6, 24]},
        {t: 28, wings: WINGS.sweep, weight: [1.3, 1.25], legs: 'tuck', move: {quadril: [0, 0.5, 0]}, body: {tronco: [-4, 0, 0], cabeca: [-6, 0, 0], aureola: [0, 0, 220], aureola_interna: [0, 0, -320]},
            right: {dir: [0.55, -0.25, -0.8], toward: [-0.8, 0.2, -0.5], fold: 48, twist: -20},
            left: {dir: [-0.55, -0.25, -0.8], toward: [0.8, 0.2, -0.5], fold: 48, twist: 20}, hands: {esquerda: [0.3, 0.8]}, cloth: [-24, 6]},
        {t: 42, wings: WINGS.closed, legs: 'tuck', move: {quadril: [0, -2.5, 0]}, body: {abdomen: [-10, 0, 0], tronco: [-14, 0, 0], cabeca: [-24, 0, 0], aureola: [0, 0, 460], aureola_interna: [0, 0, -660]},
            right: {grip: [5, 41, -9], blade: [-0.45, -0.86, -0.22]},
            left: {dir: [-0.3, -0.62, -0.72], toward: [0.9, 0.45, -0.1], fold: 105, twist: 10}, hands: {esquerda: [0.9, 0]}, cloth: [-30, -6]},
        {t: 45.5, wings: WINGS.tight, legs: 'tuck', move: {quadril: [0, -3, 0]}, body: {abdomen: [-12, 0, 0], tronco: [-17, 0, 0], cabeca: [-28, 0, 0], aureola: [0, 0, 500], aureola_interna: [0, 0, -720]},
            right: {grip: [5, 40.5, -9], blade: [-0.45, -0.86, -0.22]},
            left: {dir: [-0.3, -0.66, -0.68], toward: [0.9, 0.45, -0.1], fold: 110, twist: 10}, hands: {esquerda: [1, 0]}, cloth: [-34, -8]},
        {t: 49, wings: WINGS.burst, weight: [1.12, 1.08], legs: 'proud', move: {quadril: [0, 4, 0]}, body: {abdomen: [10, 0, 0], tronco: [18, 0, 0], cabeca: [24, 0, 0], aureola: [0, 0, 600], aureola_interna: [0, 0, -860]},
            right: {dir: [0.94, 0.22, 0.24], toward: [0, 0, -1], fold: 8, twist: -20},
            left: {dir: [-0.94, 0.22, 0.24], toward: [0, 0, -1], fold: 8, twist: 20}, hands: {esquerda: [-1, 1], direita: [-0.5, 0.5]}, cloth: [-14, 34]},
        {t: 57, wings: WINGS.open, legs: 'proud', move: {quadril: [0, 2, 0]}, body: {tronco: [9, 0, 0], cabeca: [10, 0, 0], aureola: [0, 0, 680], aureola_interna: [0, 0, -1000]},
            right: {dir: [0.82, -0.45, -0.1], toward: [0, 0, -1], fold: 18},
            left: {dir: [-0.82, -0.45, -0.1], toward: [0, 0, -1], fold: 18}, hands: {esquerda: [-0.7, 0.8]}, cloth: [6, 16]},
        {t: 70, body: {aureola: [0, 0, 720], aureola_interna: [0, 0, -1080]}}
    ], 0.6));

    // its wrath: curled round the light, shaking with it, then thrown open with the head back (36)
    (function () {
        const curled = (t, shake) => Object.assign({t: t, wings: WINGS.tight, legs: 'tuck', move: {quadril: [shake * 0.7, -3, 0]},
            body: {abdomen: [-16, shake * 3, shake * 4], tronco: [-20, -shake * 4, -shake * 5], cabeca: [-32, shake * 7, shake * 5],
                aureola: [0, 0, 20 * t], ombreira_direita: [0, 0, shake * 6], ombreira_esquerda: [0, 0, shake * 6]}, cloth: [-14 + shake * 8, -6]},
            both([0, 40, -9], [0, -0.96, -0.28]));
        made.push(write('ira', 60, 'once', [
            {t: 0},
            curled(11, 0),
            curled(23, 0.4),
            curled(27, -0.7),
            curled(30, 0.9),
            curled(33.5, -1),
            {t: 37, wings: WINGS.burst, weight: [1.18, 1.14], legs: 'proud', move: {quadril: [0, 5, 0]},
                body: {abdomen: [14, 0, 0], tronco: [24, 0, 0], cabeca: [36, 0, 0], aureola: [-16, 0, 820], aureola_interna: [24, 0, -900],
                    ombreira_direita: [0, 0, 16], ombreira_esquerda: [0, 0, -16]},
                right: {dir: [0.92, -0.18, 0.34], toward: [0, 0, -1], fold: 12, twist: -20},
                left: {dir: [-0.92, -0.18, 0.34], toward: [0, 0, -1], fold: 12, twist: 20}, hands: {esquerda: [-1, 1], direita: [-0.5, 0.5]}, cloth: [-30, 38]},
            {t: 43, wings: WINGS.open, legs: 'proud', move: {quadril: [0, 3, 0]},
                body: {tronco: [16, 0, 0], cabeca: [22, 3, 0], aureola: [-8, 0, 960], aureola_interna: [12, 0, -1080]},
                right: {dir: [0.86, -0.42, 0.2], toward: [0, 0, -1], fold: 18},
                left: {dir: [-0.86, -0.42, 0.2], toward: [0, 0, -1], fold: 18}, hands: {esquerda: [0.7, 0.3]}, cloth: [6, 22]},
            {t: 50, wings: WINGS.burst, weight: [0.86, 0.82], legs: 'proud', move: {quadril: [0, 2, 0]},
                body: {tronco: [12, 0, 0], cabeca: [12, -3, 0], aureola: [0, 0, 1040], aureola_interna: [0, 0, -1240]},
                right: {dir: [0.82, -0.52, 0.06], toward: [0, 0, -1], fold: 22},
                left: {dir: [-0.82, -0.52, 0.06], toward: [0, 0, -1], fold: 22}, hands: {esquerda: [0.5, 0.2]}, cloth: [10, 18]},
            {t: 60, body: {aureola: [0, 0, 1080], aureola_interna: [0, 0, -1440]}}
        ], 0.5));
    })();

    Timeline.setTime(0);
    Animator.preview();
    Modes.options.edit.select();
    Canvas.updateAll();
    return JSON.stringify({made: made, all: Animation.all.map(a => a.name)});
})()
