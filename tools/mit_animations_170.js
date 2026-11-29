/*
 * 1.70.0: Mit's animations, made in Blockbench (F:/Mod/assets/Mit.bbmodel, open in Blockbench) and baked for the game.
 * Run inside Blockbench through the MCP's risky_eval, which refuses comments in the code it is given, so evaluate this file:
 *   (function(){ return eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/mit_animations_170.js','utf8')); })()
 * Set MAKE false to only bake the animations already in the project (after editing them by hand in Blockbench).
 *
 * The animations (in Blockbench's free format a keyframe's rotation is the bone's Euler angles in degrees, order ZYX, the
 * same as BlockbenchMesh; a position keyframe moves the bone in its parent's space, in pixels):
 *   flutuar  8 s, loop: the flying idle. She bobs (4 s), breathes (the shoulders a beat late), sways her weight (8 s), the
 *            cape trails the bob, the left knee is drawn up and the right leg hangs with pointed toes, both lagging the bob
 *            (overlap), the arms spread out and down swinging out of step (no twins), forearms and hands each a beat behind.
 *   acenar   3.5 s, once, ADDED on top of flutuar (Blockbench adds the animations that play together, and so does the game):
 *            a small dip of the right arm (anticipation), an eased raise, the forearm standing up and swinging side to side
 *            every 0.6 s with the hand a beat behind (follow through), the head tipping and the body leaning in; then the arm
 *            comes down again, eased.
 * The bake samples each animation alone at 20 frames a second (one per game tick), reading every bone's turn and move as
 * Blockbench shows them, and writes src/main/resources/assets/otherside/mesh/mit_anim.json:
 *   {fps: 20, animations: {name: {frames, loop, bones: {bone: {rot: [x,y,z radians per frame...], pos: [x,y,z pixels ...]}}}}}
 */
(function () {
    const MAKE = true;
    const OUT = 'F:/Mod/otherside-template-1.21.1/src/main/resources/assets/otherside/mesh/mit_anim.json';
    const D = 180 / Math.PI;
    const TAU = Math.PI * 2;
    const bone = name => Group.all.find(g => g.name === name);
    const ease = t => { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); };

    function key(anim, name, channel, tick, v) {
        const ba = anim.getBoneAnimator(bone(name));
        const kf = ba.createKeyframe({x: v[0], y: v[1], z: v[2]}, tick / 20, channel, false, false);
        kf.interpolation = 'catmullrom';
    }

    function make() {
        Animation.all.filter(a => a.name === 'flutuar' || a.name === 'acenar').forEach(a => a.remove(false));

        const idle = new Animation({name: 'flutuar', length: 8, loop: 'loop', snapping: 20}).add(true);
        for (let t = 0; t <= 160; t += 10) {
            const w = TAU * t / 80;
            const breath = Math.sin(w);
            const late = Math.sin(w - 0.6);
            const bob = Math.sin(w - 0.9);
            const bobLate = Math.sin(w - 1.6);
            const sway = Math.sin(TAU * t / 160);
            const deg = (x, y, z) => [x * D, y * D, z * D];
            key(idle, 'tronco', 'position', t, [0, Math.sin(w) * 1.8, 0]);
            key(idle, 'tronco', 'rotation', t, deg(-0.06 + breath * 0.015, sway * 0.03, sway * 0.012));
            key(idle, 'capa', 'rotation', t, deg(0.10 + Math.sin(w - 1.2) * 0.05, 0, 0));
            key(idle, 'perna1', 'rotation', t, deg(0.85 + bob * 0.06, 0.05, -0.06));
            key(idle, 'baixo1', 'rotation', t, deg(-1.35 - bobLate * 0.08, 0, 0));
            key(idle, 'pe1', 'rotation', t, deg(-0.45 - bobLate * 0.06, 0, 0));
            key(idle, 'perna2', 'rotation', t, deg(-0.08 + bob * 0.04, -0.04, 0.05));
            key(idle, 'baixo2', 'rotation', t, deg(-0.22 - bobLate * 0.05, 0, 0));
            key(idle, 'pe2', 'rotation', t, deg(-0.75 - bobLate * 0.05, 0, 0));
            key(idle, 'cabeca', 'rotation', t, deg(0.05, 0, sway * 0.05));
            const swingL = Math.sin(w + 0.5) * 0.03;
            const swingR = Math.sin(w + 2.4) * 0.03;
            key(idle, 'braco1', 'rotation', t, deg(0, -0.22 + swingL, 0.80 - late * 0.04));
            key(idle, 'antebraco1', 'rotation', t, deg(0, -0.30, 0.10 + Math.sin(w + 0.5 - 1.0) * 0.03));
            key(idle, 'mao', 'rotation', t, deg(0, -0.10, 0.15 + Math.sin(w + 0.5 - 1.6) * 0.04));
            key(idle, 'braco2', 'rotation', t, deg(0, 0.22 + swingR, -0.80 + late * 0.04));
            key(idle, 'antebraco2', 'rotation', t, deg(0, 0.30, -0.10 - Math.sin(w + 2.4 - 1.0) * 0.03));
            key(idle, 'mao2', 'rotation', t, deg(0, 0.10, -0.15 - Math.sin(w + 2.4 - 1.6) * 0.04));
        }

        const wave = new Animation({name: 'acenar', length: 3.5, loop: 'once', snapping: 20}).add(true);
        const ticks = [0, 2];
        for (let t = 3; t <= 69; t += 3) ticks.push(t);
        ticks.push(70);
        for (const t of ticks) {
            const up = t >= 70 ? 0 : ease((t - 3) / 9) - ease((t - 56) / 12);
            const dip = t < 4 ? Math.sin(t / 4 * Math.PI) * 0.08 : 0;
            const wv = Math.sin(TAU * t / 12);
            const wvLate = Math.sin(TAU * (t - 1.5) / 12);
            const deg = (x, y, z) => [x * D, y * D, z * D];
            key(wave, 'braco2', 'rotation', t, deg(0, 0.13 * up, 1.05 * up - dip));
            key(wave, 'antebraco2', 'rotation', t, deg(0, -0.15 * up, up * (1.55 + 0.35 * wv)));
            key(wave, 'mao2', 'rotation', t, deg(0, -0.10 * up, up * (0.15 + 0.3 * wvLate)));
            key(wave, 'cabeca', 'rotation', t, deg(0, 0, -0.08 * up));
            key(wave, 'tronco', 'rotation', t, deg(0.04 * up, 0, 0));
        }
    }

    function bake() {
        const out = {fps: 20, animations: {}};
        const all = Animation.all.slice();
        for (const anim of all) {
            const frames = Math.round(anim.length * 20) + 1;
            const names = Object.keys(anim.animators).map(k => anim.animators[k]).filter(a => a instanceof BoneAnimator
                && a.keyframes.length > 0).map(a => a.getGroup()).filter(g => g).map(g => g.name);
            const bones = {};
            names.forEach(n => bones[n] = {rot: [], pos: []});
            all.forEach(a => a.playing = a === anim);
            anim.select();
            for (let f = 0; f < frames; f++) {
                Timeline.setTime(f / 20);
                Animator.preview();
                for (const n of names) {
                    const g = bone(n);
                    const p = g.parent instanceof Group ? g.parent.origin : [0, 0, 0];
                    const r = g.mesh.rotation;
                    const r4 = x => Math.round(x * 100000) / 100000;
                    bones[n].rot.push(r4(r.x - Math.degToRad(g.rotation[0])), r4(r.y - Math.degToRad(g.rotation[1])),
                        r4(r.z - Math.degToRad(g.rotation[2])));
                    const m = g.mesh.position;
                    bones[n].pos.push(r4(m.x - (g.origin[0] - p[0])), r4(m.y - (g.origin[1] - p[1])), r4(m.z - (g.origin[2] - p[2])));
                }
            }
            for (const n of names) {
                if (bones[n].pos.every(v => v === 0)) {
                    delete bones[n].pos;
                }
            }
            out.animations[anim.name] = {frames: frames, loop: anim.loop === 'loop', bones: bones};
        }
        all.forEach(a => a.playing = false);
        Timeline.setTime(0);
        Animator.preview();
        require('fs').writeFileSync(OUT, JSON.stringify(out));
        return Object.keys(out.animations).map(k => k + ':' + out.animations[k].frames + ':' + Object.keys(out.animations[k].bones).length);
    }

    if (MAKE) {
        make();
    }
    return bake();
})()
