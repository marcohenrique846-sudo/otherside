// 1.85.0: builds the Rebirth Core's robot in Blockbench (a mechanical heart on two bird-like legs) from nothing, in a
// "free" project. Evaluate it whole inside Blockbench, then evaluate tools/heart_185_export.js. ROOT is the project folder.
(() => {
    const ROOT = 'F:/Mod/otherside-template-1.21.1';
    Outliner.root.slice().forEach(n => n.remove());
    Texture.all.slice().forEach(t => t.remove(true));
    Project.texture_width = 64;
    Project.texture_height = 64;
    new Texture({name: 'rebirth_heart'}).fromPath(ROOT + '/src/main/resources/assets/otherside/textures/entity/rebirth_heart.png').add(false);
    const MUSCLE = 0, DARK = 1, RUST = 2, IRON = 3, BLUE = 4, ORANGE = 5, STEEL = 6, LENS = 7, BRASS = 8, CABLE = 9, FLESH = 11;
    const group = (name, origin, rotation, parent) => new Group({name, origin, rotation: rotation || [0, 0, 0]}).addTo(parent).init();
    const cube = (parent, tile, from, to, rotation, origin) => {
        const size = [to[0] - from[0], to[1] - from[1], to[2] - from[2]];
        const u = tile % 4 * 16, v = Math.floor(tile / 4) * 16;
        const faces = {};
        for (const [face, a, b] of [['north', 0, 1], ['south', 0, 1], ['east', 2, 1], ['west', 2, 1], ['up', 0, 2], ['down', 0, 2]]) {
            const w = tile === LENS ? 4 : Math.max(1, Math.min(16, Math.round(size[a])));
            const h = tile === LENS ? 4 : Math.max(1, Math.min(16, Math.round(size[b])));
            faces[face] = {uv: [u, v, u + w, v + h], texture: Texture.all[0].uuid};
        }
        const c = new Cube({name: parent.name, from, to, rotation: rotation || [0, 0, 0],
            origin: origin || [(from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2], box_uv: false, faces});
        c.addTo(parent).init();
        return c;
    };
    // the front is -z; the floor y = 0; the whole thing about 38 units tall
    const body = group('body', [0, 14, 0]);
    // the iron cradle the heart sits in, with its toothed collar and grille
    cube(body, IRON, [-5, 11, -4], [5, 14, 4]);
    cube(body, RUST, [-7, 13, -5], [7, 15, 5]);
    cube(body, STEEL, [-7.5, 14.5, -5.5], [7.5, 15.5, -4.5]);
    cube(body, STEEL, [-7.5, 14.5, 4.5], [7.5, 15.5, 5.5]);
    cube(body, STEEL, [-7.5, 14.5, -4.5], [-6.5, 15.5, 4.5]);
    cube(body, STEEL, [6.5, 14.5, -4.5], [7.5, 15.5, 4.5]);
    for (let x = -6; x <= 5; x += 2.75) cube(body, RUST, [x, 12.2, -5.8], [x + 1.2, 13.4, -5]);
    cube(body, IRON, [-3, 10, -4.6], [3, 12.6, -4]);
    for (let y = 10.4; y < 12.4; y += 0.7) cube(body, BRASS, [-2.4, y, -5], [2.4, y + 0.3, -4.6]);
    // the heart: leaning, narrow below, swelling above, two lobes at the top
    const heart = group('heart', [0, 15, 0], [0, 0, 0], body);
    cube(heart, DARK, [-3.5, 14.5, -3], [3.5, 17, 3]);
    cube(heart, MUSCLE, [-5.5, 16.5, -4.2], [5.5, 19, 4.2]);
    cube(heart, MUSCLE, [-7, 18.5, -5], [7, 23, 5]);
    cube(heart, MUSCLE, [-7.5, 22.5, -4.6], [7.5, 27, 4.6]);
    cube(heart, DARK, [-8, 20, -3.4], [8, 26, 3.4]);
    cube(heart, MUSCLE, [-6, 19.5, -5.8], [4, 26, -4.6]);
    cube(heart, MUSCLE, [-4.5, 17.5, -5.2], [3, 20, -4]);
    cube(heart, FLESH, [-7, 26.5, -3.6], [-0.5, 30, 3.8], [0, 0, 8]);
    cube(heart, FLESH, [0.5, 26.5, -4], [7, 29.5, 3.4], [0, 0, -10]);
    cube(heart, DARK, [-5.5, 29.5, -2.5], [-1.5, 31.5, 2.6], [0, 0, 8]);
    cube(heart, DARK, [2, 29, -3], [6, 30.8, 2], [0, 0, -10]);
    // the great vessels: the aorta arching over, two stubs capped in steel
    cube(heart, MUSCLE, [-2.5, 29, -1], [0.5, 35, 2]);
    cube(heart, MUSCLE, [-2.5, 34, -1], [4, 36.6, 2]);
    cube(heart, MUSCLE, [2.5, 31, -0.8], [4.6, 34.4, 1.8]);
    cube(heart, STEEL, [-2.9, 34.6, -1.4], [-1.9, 37.4, 2.4]);
    cube(heart, FLESH, [1, 36.4, -0.2], [2.6, 38.6, 1.4]);
    cube(heart, STEEL, [0.7, 38.2, -0.5], [2.9, 39, 1.7]);
    cube(heart, FLESH, [-5.4, 30.5, -1], [-3.4, 34.4, 1], [0, 0, 18], [-4.4, 31, 0]);
    cube(heart, RUST, [-5.8, 33.8, -1.4], [-3, 35, 1.4], [0, 0, 18], [-4.4, 31, 0]);
    cube(heart, MUSCLE, [-9.6, 26.5, -1], [-6.5, 28.6, 1]);
    cube(heart, STEEL, [-10.4, 26.1, -1.4], [-9.4, 29, 1.4]);
    cube(heart, MUSCLE, [6.5, 26, -1.5], [10, 28, 0.5], [0, 0, 14], [7, 27, 0]);
    cube(heart, RUST, [9.4, 25.6, -1.9], [10.6, 28.4, 0.9], [0, 0, 14], [7, 27, 0]);
    // the camera that is its one eye
    cube(heart, RUST, [2.2, 23, -7], [6.8, 27.6, -4.5]);
    cube(heart, IRON, [2.8, 23.6, -7.8], [6.2, 27, -7]);
    cube(heart, LENS, [3.5, 24.3, -8.2], [5.5, 26.3, -7.8]);
    // plates riveted over the wounds
    cube(heart, STEEL, [-5.2, 24.4, -6.2], [-2.4, 26.8, -5.8], [0, 0, 12]);
    cube(heart, STEEL, [-1, 27, -4.6], [2.2, 29, -4.1], [0, 0, -16]);
    cube(heart, STEEL, [6.8, 19.4, -4], [7.7, 23, -1]);
    cube(heart, STEEL, [-8.4, 21, -1], [-7.8, 24, 2.4]);
    cube(heart, RUST, [-3, 21, 4.8], [3, 25, 5.6]);
    // the lit veins, blue and orange, branching over the front
    const vein = (tile, x, y, len, angle, z) => cube(heart, tile, [x - 0.3, y, z], [x + 0.3, y + len, z + 0.35], [0, 0, angle], [x, y, z]);
    vein(BLUE, 0.2, 16.4, 4.5, 6, -5.45);
    vein(BLUE, -0.3, 20.6, 5, 24, -6.1);
    vein(BLUE, -0.2, 20.4, 3.4, -52, -6.12);
    vein(BLUE, -2.4, 23.2, 2.6, 62, -6.14);
    vein(ORANGE, -1.6, 17, 4, 38, -5.5);
    vein(ORANGE, -3.8, 19.8, 4.6, 6, -6.1);
    vein(ORANGE, -4, 22.4, 2.8, 48, -6.12);
    vein(ORANGE, 1.4, 18.6, 4.8, -26, -6.08);
    vein(BLUE, 3.4, 18.8, 3.6, -48, -5.4);
    vein(ORANGE, 5.6, 19.6, 4.4, -8, -5.35);
    vein(BLUE, -5.9, 20, 4, 14, -5.3);
    // wires torn loose, and the cables slung under the cradle
    const wire = (tile, x, y, z, len, angle) => cube(heart, tile, [x, y - 0.3, z - 0.3], [x + len, y + 0.3, z + 0.3], [0, 0, angle], [x, y, z]);
    wire(BLUE, -12.4, 30, 0, 5.4, -20);
    wire(ORANGE, -12, 25.2, 1.5, 4.8, 14);
    wire(ORANGE, -11, 32.4, -1, 5, -36);
    wire(BLUE, 6.6, 30, 0, 5.6, 28);
    wire(ORANGE, 7.4, 24, -1, 5, -12);
    wire(BLUE, 7, 32, 1, 3.8, 52);
    for (const [x, z] of [[-4.5, -2], [4, -1], [-1, 4.2], [2.2, 4]]) {
        cube(body, CABLE, [x, 7.5, z], [x + 0.7, 11.5, z + 0.7], [0, 0, x < 0 ? -10 : 10]);
        cube(body, CABLE, [x + (x < 0 ? -0.6 : 0.6), 6.6, z], [x + (x < 0 ? 1.1 : 2.3) - (x < 0 ? 0 : 1), 7.9, z + 0.7]);
    }
    // two bird legs: hip -> thigh down and back, knee -> shin down and forward, ankle -> a three-toed foot
    for (const [side, s] of [['l', -1], ['r', 1]]) {
        const x = s * 6.5;
        const leg = group('leg_' + side, [x, 14, 0], [-38, 0, 0]);
        cube(leg, BRASS, [x - 2, 12, -2], [x + 2, 16, 2]);
        cube(leg, IRON, [x + s * 2 - 0.5, 13, -1], [x + s * 2 + 0.5, 15, 1]);
        cube(leg, RUST, [x - 1.3, 6.5, -1.3], [x + 1.3, 13, 1.3]);
        cube(leg, STEEL, [x - 0.4, 7, -2.2], [x + 0.4, 12.4, -1.4]);
        const shin = group('shin_' + side, [x, 6, 0], [76, 0, 0], leg);
        cube(shin, IRON, [x - 1.7, 4.6, -1.7], [x + 1.7, 7.4, 1.7]);
        cube(shin, BRASS, [x + s * 1.7 - 0.4, 5.2, -0.8], [x + s * 1.7 + 0.4, 6.8, 0.8]);
        cube(shin, RUST, [x - 1, -2, -0.4], [x + 1, 5, 1.4]);
        cube(shin, STEEL, [x - 0.5, 0, -1.4], [x + 0.5, 5, -0.6]);
        cube(shin, CABLE, [x - s * 1.5 - 0.35, -1, -0.2], [x - s * 1.5 + 0.35, 5.4, 0.5]);
        const foot = group('foot_' + side, [x, -2, 0], [-38, 0, 0], shin);
        cube(foot, IRON, [x - 1.4, -3.2, -1.4], [x + 1.4, -1, 1.4]);
        for (const t of [-1, 0, 1]) {
            cube(foot, RUST, [x + t * 1.5 - 0.6, -3.6, -5], [x + t * 1.5 + 0.6, -2.4, -0.8], [0, -t * 22, 0], [x, -3, 0]);
            cube(foot, STEEL, [x + t * 1.5 - 0.4, -3.8, -6.4], [x + t * 1.5 + 0.4, -3, -5], [0, -t * 22, 0], [x, -3, 0]);
        }
        cube(foot, RUST, [x - 0.6, -3.6, 0.8], [x + 0.6, -2.4, 3.6]);
    }
    Canvas.updateAll();
    return {cubes: Cube.all.length, groups: Group.all.length};
})()
