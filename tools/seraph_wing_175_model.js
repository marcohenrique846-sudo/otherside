/*
 * 1.75.0: the Seraph Wing made again in Blockbench, after the armoured angel who drops it: a gold clasp with a cold stone
 * between the shoulders and a broken ring of light behind it, and two wings of black and gold armour, five joints each, with
 * layered feathers, the long outer ones loose and edged with light. Run inside Blockbench (the MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/seraph_wing_175_model.js', 'utf8'))
 * It builds the project "AsaSerafim" (refusing if one with unsaved edits is open); then tools/seraph_wing_175_export.js
 * sends it to the mod. Pixels are sixteenths of a block on a player; y up, the player looks to -Z, the wings spread behind.
 * Bones: centro; asa_<side>, _braco, _antebraco, _mao, _ponta; remige_<side>_<n> (the long feathers); marca_<side>_<n>
 * (empty: where the trails of light leave from). Meshes whose names start with "luz" only shine.
 */
(function () {
    'use strict';
    const NAME = 'AsaSerafim';
    const SIZE = 512;
    const TAU = Math.PI * 2;

    let seed = 1975;
    const rnd = () => {
        seed = (seed * 16807) % 2147483647;
        return (seed - 1) / 2147483646;
    };
    const between = (a, b) => a + (b - a) * rnd();
    const lerp = (a, b, t) => a + (b - a) * t;
    const clamp = (x, a, b) => Math.max(a, Math.min(b, x));

    // ------------------------------------------------------------------ the atlas

    const canvas = document.createElement('canvas');
    canvas.width = SIZE;
    canvas.height = SIZE;
    const g = canvas.getContext('2d');
    const tiles = {};
    let shelfX = 0, shelfY = 0, shelfH = 0;

    function tile(name, w, h, paint) {
        if (shelfX + w > SIZE) {
            shelfX = 0;
            shelfY += shelfH + 4;
            shelfH = 0;
        }
        if (shelfY + h > SIZE) {
            throw new Error('atlas full at ' + name);
        }
        const t = {x: shelfX, y: shelfY, w: w, h: h};
        tiles[name] = t;
        shelfX += w + 4;
        shelfH = Math.max(shelfH, h);
        g.save();
        g.translate(t.x, t.y);
        g.beginPath();
        g.rect(0, 0, w, h);
        g.clip();
        paint(w, h);
        g.restore();
    }

    const grad = (x1, y1, stops) => {
        const gr = g.createLinearGradient(0, 0, x1, y1);
        stops.forEach(s => gr.addColorStop(s[0], s[1]));
        return gr;
    };
    const fill = (w, h, style) => {
        g.fillStyle = style;
        g.fillRect(0, 0, w, h);
    };

    function strokes(w, h, count, light, dark, len) {
        for (let i = 0; i < count; i++) {
            const x = rnd() * w, y = rnd() * h, l = between(len * 0.4, len);
            g.strokeStyle = rnd() < 0.5 ? light : dark;
            g.lineWidth = between(0.6, 1.8);
            g.beginPath();
            g.moveTo(x, y);
            g.quadraticCurveTo(x + l / 2, y + between(-2, 2), x + l, y + between(-3, 3));
            g.stroke();
        }
    }

    const GOLD_DARK = '#4a3416', GOLD = '#a9813a', GOLD_LIGHT = '#e8cb7a', GOLD_SHINE = '#fff1bd';

    /** A feather, root at the top of the tile: vane, barbs, shaft, ragged edge; "gilt": its end dipped in gold. */
    function feather(name, w, h, top, mid, bottom, shaft, ragged, gilt) {
        tile(name, w, h, () => {
            const cx = w / 2;
            const outline = () => {
                g.beginPath();
                g.moveTo(cx - w * 0.20, 0);
                g.bezierCurveTo(cx - w * 0.50, h * 0.14, cx - w * 0.50, h * 0.62, cx - w * 0.30, h * 0.84);
                g.quadraticCurveTo(cx - w * 0.16, h * 0.95, cx + w * 0.04, h - 1);
                g.quadraticCurveTo(cx + w * 0.30, h * 0.90, cx + w * 0.40, h * 0.74);
                g.bezierCurveTo(cx + w * 0.52, h * 0.50, cx + w * 0.46, h * 0.14, cx + w * 0.20, 0);
                g.closePath();
            };
            outline();
            g.save();
            g.clip();
            fill(w, h, grad(0, h, [[0, top], [0.5, mid], [1, bottom]]));
            if (gilt) {
                fill(w, h, grad(0, h, [[0, 'rgba(0,0,0,0)'], [0.66, 'rgba(169,129,58,0)'], [0.8, 'rgba(169,129,58,0.75)'], [0.92, '#e8cb7a'], [1, '#fff1bd']]));
            }
            fill(w, h, grad(w, 0, [[0, 'rgba(0,0,0,0.42)'], [0.38, 'rgba(0,0,0,0)'], [0.55, 'rgba(255,255,255,0.15)'], [1, 'rgba(0,0,0,0.28)']]));
            for (let y = -w; y < h; y += between(2.5, 4.5)) {
                [-1, 1].forEach(s => {
                    g.strokeStyle = rnd() < 0.5 ? 'rgba(235,238,250,0.18)' : 'rgba(0,0,0,0.28)';
                    g.lineWidth = between(0.5, 1.4);
                    g.beginPath();
                    g.moveTo(cx, y);
                    g.quadraticCurveTo(cx + s * w * 0.28, y + w * 0.20, cx + s * w * 0.56, y + w * 0.62);
                    g.stroke();
                });
            }
            g.strokeStyle = 'rgba(0,0,0,0.45)';
            g.lineWidth = 2.6;
            g.beginPath();
            g.moveTo(cx + 1.2, 0);
            g.quadraticCurveTo(cx + 3, h * 0.55, cx + 2, h * 0.94);
            g.stroke();
            g.strokeStyle = shaft;
            g.lineWidth = 1.5;
            g.beginPath();
            g.moveTo(cx, 0);
            g.quadraticCurveTo(cx + 2, h * 0.55, cx + 0.8, h * 0.94);
            g.stroke();
            g.restore();
            outline();
            g.strokeStyle = gilt ? 'rgba(232,203,122,0.75)' : 'rgba(0,0,0,0.55)';
            g.lineWidth = 1.3;
            g.stroke();
            g.globalCompositeOperation = 'destination-out';
            g.fillStyle = '#000';
            for (let i = 0; i < ragged; i++) {
                const s = rnd() < 0.5 ? -1 : 1;
                const y = h * between(0.35, 0.9);
                g.beginPath();
                g.moveTo(cx + s * w * 0.56, y - between(2, 5));
                g.lineTo(cx + s * w * between(0.12, 0.32), y + between(6, 16));
                g.lineTo(cx + s * w * 0.56, y + between(2, 8));
                g.fill();
            }
            g.globalCompositeOperation = 'source-over';
        });
    }

    feather('pena_longa0', 48, 256, '#696c7a', '#262732', '#07070b', '#d9b45a', 4, true);
    feather('pena_longa1', 48, 256, '#555763', '#1d1e27', '#040406', '#c79e4c', 5, true);
    feather('pena_media0', 48, 160, '#b3b4bd', '#565762', '#16161d', '#f0e2b4', 3, false);
    feather('pena_media1', 48, 160, '#94959f', '#41424d', '#101016', '#e2cd92', 4, false);
    feather('pena_clara0', 40, 112, '#fbf6e8', '#d6cdb8', '#7a6c52', '#fff7d8', 2, false);
    feather('pena_clara1', 40, 112, '#eee8d8', '#bdb29a', '#5e523c', '#f6e6b0', 3, false);
    feather('pena_ouro', 32, 72, '#fff4cc', '#dfbc66', '#7c5c22', '#fffbe8', 0, false);

    // the light along a long feather: nothing at its root, bright gold at its tip (added light: black is nothing)
    tile('luz', 24, 128, (w, h) => {
        fill(w, h, '#000000');
        for (let y = 0; y < h; y++) {
            const t = y / (h - 1);
            const k = Math.pow(t, 1.8);
            const half = w * 0.5 * (0.25 + 0.75 * Math.sin(Math.min(1, t * 0.96) * Math.PI * 0.62));
            for (let x = 0; x < w; x++) {
                const d = Math.abs(x + 0.5 - w / 2) / half;
                if (d >= 1) {
                    continue;
                }
                const a = k * Math.pow(1 - d, 1.6);
                g.fillStyle = 'rgb(' + Math.round(255 * a) + ',' + Math.round(198 * a) + ',' + Math.round(92 * a) + ')';
                g.fillRect(x, y, 1, 1);
            }
        }
    });
    tile('halo', 48, 24, (w, h) => fill(w, h, grad(0, h, [[0, '#fffbe6'], [0.5, '#ffe08a'], [1, '#c9902c']])));
    tile('ouro', 64, 64, (w, h) => {
        fill(w, h, grad(0, h, [[0, GOLD_SHINE], [0.2, GOLD_LIGHT], [0.55, GOLD], [0.85, '#6f5122'], [1, GOLD_DARK]]));
        strokes(w, h, 30, 'rgba(255,244,200,0.22)', 'rgba(50,30,5,0.2)', 16);
    });
    tile('gema', 32, 32, (w, h) => {
        const gr = g.createRadialGradient(w * 0.4, h * 0.38, 2, w / 2, h / 2, w * 0.7);
        gr.addColorStop(0, '#ffffff');
        gr.addColorStop(0.3, '#a8f6ff');
        gr.addColorStop(0.7, '#2bbfe0');
        gr.addColorStop(1, '#0b4a66');
        fill(w, h, gr);
    });
    // the wing bone: dark steel plates banded in gold
    tile('osso', 64, 64, (w, h) => {
        fill(w, h, grad(0, h, [[0, '#6a6d78'], [0.35, '#34353d'], [0.75, '#1d1d24'], [1, '#101014']]));
        fill(w, h, grad(w, 0, [[0, 'rgba(0,0,0,0.3)'], [0.25, 'rgba(200,210,235,0.18)'], [0.5, 'rgba(0,0,0,0.1)'],
            [0.75, 'rgba(210,220,240,0.2)'], [1, 'rgba(0,0,0,0.3)']]));
        strokes(w, h, 40, 'rgba(205,210,225,0.1)', 'rgba(0,0,0,0.2)', 10);
        for (let y = 8; y < h; y += 20) {
            g.fillStyle = 'rgba(0,0,0,0.7)';
            g.fillRect(0, y - 1, w, 6);
            g.fillStyle = grad(0, h, [[0, GOLD_LIGHT], [1, GOLD]]);
            g.fillRect(0, y, w, 3);
        }
    });

    // ------------------------------------------------------------------ the project

    ModelProject.all.slice().forEach(p => {
        if (p.name === NAME) {
            if (!p.saved) {
                throw new Error('the open ' + NAME + ' has unsaved edits: save or close it first, the rebuild would lose them');
            }
            p.select();
            p.close(true);
        }
    });
    newProject(Formats.free);
    Project.name = NAME;
    Project.texture_width = SIZE;
    Project.texture_height = SIZE;
    const tex = new Texture({name: 'asa_serafim.png'}).fromDataURL(canvas.toDataURL('image/png'));
    tex.add(false);
    tex.uv_width = SIZE;
    tex.uv_height = SIZE;
    tex.render_sides = 'double';

    const groups = {};
    function bone(name, parent, pivot) {
        const gr = new Group({name: name, origin: pivot.slice()});
        gr.addTo(parent ? groups[parent] : undefined);
        gr.init();
        gr.isOpen = false;
        groups[name] = gr;
        return gr;
    }

    const V = {
        add: (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]],
        sub: (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]],
        mul: (a, s) => [a[0] * s, a[1] * s, a[2] * s],
        dot: (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2],
        cross: (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]],
        len: a => Math.hypot(a[0], a[1], a[2]),
        norm: a => {
            const l = Math.hypot(a[0], a[1], a[2]) || 1;
            return [a[0] / l, a[1] / l, a[2] / l];
        },
        mix: (a, b, t) => [lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)]
    };

    /** A mesh from a grid of points rows[r][c] (row 0 at the top of the tile), mapped onto a tile. */
    function sheet(boneName, name, rows, tileName, opts) {
        opts = opts || {};
        const t = tiles[tileName];
        const mesh = new Mesh({name: name, vertices: {}, origin: [0, 0, 0]});
        for (const k in mesh.faces) {
            delete mesh.faces[k];
        }
        for (const k in mesh.vertices) {
            delete mesh.vertices[k];
        }
        const keys = rows.map(row => row.map(p => mesh.addVertices([p[0], p[1], p[2]])[0]));
        const nr = rows.length, nc = rows[0].length;
        const span = opts.closed ? nc : nc - 1;
        const px = c => t.x + 0.5 + c / span * (t.w - 1);
        const py = r => t.y + 0.5 + r / (nr - 1) * (t.h - 1);
        for (let r = 0; r < nr - 1; r++) {
            for (let c = 0; c < span; c++) {
                const c2 = (c + 1) % nc;
                let corners = [[r, c, c], [r + 1, c, c], [r + 1, c2, c + 1], [r, c2, c + 1]];
                const seen = [];
                corners = corners.filter(q => {
                    const p = rows[q[0]][q[1]];
                    if (seen.some(s => V.len(V.sub(s, p)) < 0.001)) {
                        return false;
                    }
                    seen.push(p);
                    return true;
                });
                if (corners.length < 3) {
                    continue;
                }
                if (opts.outward) {
                    const pts = corners.map(q => rows[q[0]][q[1]]);
                    const mid = V.mul(pts.reduce(V.add, [0, 0, 0]), 1 / pts.length);
                    const normal = V.cross(V.sub(pts[1], pts[0]), V.sub(pts[2], pts[0]));
                    const away = V.sub(mid, V.mix(opts.outward[r], opts.outward[r + 1], 0.5));
                    if (V.dot(normal, away) < 0) {
                        corners.reverse();
                    }
                }
                const uv = {};
                const vs = corners.map(q => {
                    const k = keys[q[0]][q[1]];
                    uv[k] = [px(q[2]), py(q[0])];
                    return k;
                });
                mesh.addFaces(new MeshFace(mesh, {vertices: vs, uv: uv, texture: tex.uuid}));
            }
        }
        mesh.addTo(groups[boneName]);
        mesh.init();
        return mesh;
    }

    function spline(points, n) {
        const out = [];
        const m = points.length - 1;
        for (let i = 0; i <= n; i++) {
            const s = i / n * m;
            const k = Math.min(m - 1, Math.floor(s));
            const t = s - k;
            const p0 = points[Math.max(0, k - 1)], p1 = points[k], p2 = points[k + 1], p3 = points[Math.min(m, k + 2)];
            out.push([0, 1, 2].map(d => 0.5 * (2 * p1[d] + (-p0[d] + p2[d]) * t
                + (2 * p0[d] - 5 * p1[d] + 4 * p2[d] - p3[d]) * t * t + (-p0[d] + 3 * p1[d] - 3 * p2[d] + p3[d]) * t * t * t)));
        }
        return out;
    }

    /** A tube along a path, its radius given by r(t). */
    function tube(boneName, name, path, r, tileName, n) {
        const rows = [], centres = [];
        let side = null;
        for (let i = 0; i < path.length; i++) {
            const dir = V.norm(V.sub(path[Math.min(path.length - 1, i + 1)], path[Math.max(0, i - 1)]));
            if (side === null) {
                side = Math.abs(dir[2]) < 0.9 ? [0, 0, -1] : [0, 1, 0];
            }
            const a = V.norm(V.sub(side, V.mul(dir, V.dot(side, dir))));
            const b = V.norm(V.cross(dir, a));
            side = a;
            const rad = r(i / (path.length - 1));
            const row = [];
            for (let c = 0; c < n; c++) {
                const ang = -Math.PI + TAU * c / n;
                row.push(V.add(path[i], V.add(V.mul(a, Math.cos(ang) * rad), V.mul(b, Math.sin(ang) * rad))));
            }
            rows.push(row);
            centres.push(path[i]);
        }
        return sheet(boneName, name, rows, tileName, {closed: true, outward: centres});
    }

    function spike(boneName, name, base, tip, radius, tileName, sides, bend) {
        const mid = V.add(V.mix(base, tip, 0.5), bend || [0, 0, 0]);
        return tube(boneName, name, spline([base, mid, tip], 5), t => radius * (1 - t) * (1 - t * 0.2), tileName || 'ouro', sides || 5);
    }

    /** A cut stone or a ball joint: rings from top to bottom. */
    function ball(boneName, name, c, rx, ry, rz, tileName, n) {
        const lat = [1, 0.62, 0, -0.62, -1];
        const rows = lat.map(p => {
            const k = Math.sqrt(Math.max(0, 1 - p * p));
            const row = [];
            for (let i = 0; i < (n || 8); i++) {
                const a = -Math.PI + TAU * i / (n || 8);
                row.push([c[0] + Math.sin(a) * rx * k, c[1] + p * ry, c[2] - Math.cos(a) * rz * k]);
            }
            return row;
        });
        sheet(boneName, name, rows, tileName, {closed: true, outward: lat.map(p => [c[0], c[1] + p * ry, c[2]])});
    }

    /** A feather from its root toward a point, bowed; the tile runs root to tip. */
    function plume(boneName, name, root, tip, width, tileName, bow) {
        const dir = V.sub(tip, root);
        const side = V.norm([-dir[1], dir[0], 0]);
        const rows = [];
        const n = 5;
        for (let i = 0; i <= n; i++) {
            const t = i / n;
            const p = V.add(V.mix(root, tip, t), V.add(V.mul(side, Math.sin(t * Math.PI) * bow[0]), [0, 0, Math.sin(t * Math.PI) * bow[1]]));
            const w = width / 2 * (0.75 + Math.sin(Math.min(1, t * 1.15) * Math.PI) * 0.25);
            rows.push([V.add(p, V.mul(side, -w)), V.add(p, [0, 0, 0.16]), V.add(p, V.mul(side, w))]);
        }
        return sheet(boneName, name, rows, tileName, {});
    }

    // ------------------------------------------------------------------ the clasp between the shoulders

    bone('centro', null, [0, 0, 1.2]);
    ball('centro', 'broche', [0, 0.2, 1.1], 2.3, 3.0, 0.8, 'osso', 10);
    ball('centro', 'moldura', [0, 0.5, 1.6], 1.5, 2.0, 0.55, 'ouro', 8);
    ball('centro', 'gema', [0, 0.6, 2.05], 0.8, 1.15, 0.5, 'gema', 6);
    [[-1, 1], [1, 1], [-1, -1], [1, -1]].forEach(d => {
        spike('centro', 'ponta_broche', [d[0] * 1.2, 0.3 + d[1] * 1.6, 1.4], [d[0] * 3.1, 0.3 + d[1] * (d[1] > 0 ? 4.6 : 3.6), 1.7], 0.55, 'ouro', 4,
            [d[0] * 0.7, 0, 0]);
    });
    spike('centro', 'ponta_baixo', [0, -2.2, 1.4], [0, -7.2, 1.3], 0.75, 'ouro', 4);
    // a broken ring of light behind the neck, with short rays
    [[18, 78], [102, 162], [198, 240], [300, 342]].forEach(a => {
        const pts = [];
        for (let i = 0; i <= 10; i++) {
            const t = lerp(a[0], a[1], i / 10) * Math.PI / 180;
            pts.push([Math.cos(t) * 5.6, 0.6 + Math.sin(t) * 5.6, 0.9]);
        }
        tube('centro', 'aro_dourado', pts, t => 0.22 * Math.sin(Math.PI * (0.12 + 0.76 * t)), 'halo', 4);
        tube('centro', 'luz_aro', pts, t => 0.34 * Math.sin(Math.PI * (0.1 + 0.8 * t)), 'halo', 4);
    });
    [48, 90, 132].forEach(deg => {
        const t = deg * Math.PI / 180;
        spike('centro', 'luz_raio', [Math.cos(t) * 6.2, 0.6 + Math.sin(t) * 6.2, 0.9],
            [Math.cos(t) * (deg === 90 ? 10.6 : 9.2), 0.6 + Math.sin(t) * (deg === 90 ? 10.6 : 9.2), 0.9], 0.34, 'halo', 4);
    });

    // ------------------------------------------------------------------ the wings

    const ARM = [[2.4, 0.5, 1.4], [5.8, 7, 2.4], [10.4, 12.8, 2.9], [16, 14.4, 2.6], [21.8, 11.6, 1.9], [26.2, 5.2, 1.0]];
    const arm = spline(ARM, 50);
    const SEG = [[0, ''], [10, '_braco'], [20, '_antebraco'], [30, '_mao'], [40, '_ponta']];
    const report = {};

    [['direita', 1], ['esquerda', -1]].forEach(pair => {
        const side = pair[0], s = pair[1];
        const flip = p => [p[0] * s, p[1], p[2]];
        const names = SEG.map(x => 'asa_' + side + x[1]);
        SEG.forEach((x, i) => bone(names[i], i === 0 ? 'centro' : names[i - 1], flip(arm[x[0]])));
        const segment = t => {
            const i = Math.round(clamp(t, 0, 1) * 50);
            let k = 0;
            SEG.forEach((x, n) => {
                if (i >= x[0]) {
                    k = n;
                }
            });
            return k;
        };
        const boneAt = t => names[segment(t)];
        const at = t => arm[Math.round(clamp(t, 0, 1) * 50)];
        const radius = t => lerp(1.05, 0.34, t);
        SEG.forEach((x, i) => {
            const from = x[0], to = i === SEG.length - 1 ? 50 : SEG[i + 1][0];
            tube(names[i], 'osso', arm.slice(from, to + 1).map(flip), t => radius((from + t * (to - from)) / 50), 'osso', 7);
            const r = radius(from / 50) + 0.18;
            ball(names[i], 'junta', flip(arm[from]), r, r, r, i % 2 === 0 ? 'ouro' : 'osso', 8);
        });
        // a gold crest along the top of the bone, and a thread of light over it
        for (let i = 0; i < 5; i++) {
            const from = SEG[i][0], to = i === 4 ? 50 : SEG[i + 1][0];
            const line = arm.slice(from, to + 1).map((p, k) => flip([p[0], p[1] + radius((from + k) / 50) + 0.12, p[2] + 0.1]));
            tube(names[i], 'filete', line, () => 0.2, 'ouro', 4);
            tube(names[i], 'luz_filete', line.map(p => [p[0], p[1] + 0.14, p[2] + 0.1]), () => 0.17, 'halo', 4);
        }

        // the long feathers (their own bones), edged with light toward their tips
        let n = 0;
        const primaries = 13;
        for (let i = 0; i < primaries; i++) {
            const f = i / (primaries - 1);
            const t = lerp(0.44, 1.0, f);
            const base = at(t);
            const len = (13.5 + Math.sin(f * Math.PI * 0.72) * 11 + f * 1.5) * between(0.95, 1.05);
            const ang = (lerp(6, 62, f * f * 0.75 + f * 0.25) + between(-2, 2)) * Math.PI / 180;
            const root = [base[0], base[1] - 0.6, base[2] + 0.35 + i * 0.05];
            const tip = [root[0] + Math.sin(ang) * len, root[1] - Math.cos(ang) * len, root[2] - f * f * 1.6 + 0.2];
            const name = 'remige_' + side + '_' + (++n);
            bone(name, boneAt(t), flip(root));
            const bow = [s * between(0.2, 0.9) * (f - 0.35), between(0.1, 0.5)];
            const width = 3.5 * between(0.94, 1.08) - f * 0.5;
            plume(name, 'pena', flip(root), flip(tip), width, i % 2 === 0 ? 'pena_longa0' : 'pena_longa1', bow);
            const lit = p => [p[0], p[1], p[2] + 0.22];
            plume(name, 'luz_pena', flip(lit(V.mix(root, tip, 0.42))), flip(lit(V.mix(root, tip, 1.06))), width * 0.62, 'luz',
                [bow[0] * 0.5, bow[1] * 0.5]);
            // where the trails leave from: the longest, one of the middle and the outermost
            const mark = i === 8 ? 0 : i === 4 ? 1 : i === primaries - 1 ? 2 : -1;
            if (mark >= 0) {
                bone('marca_' + side + '_' + mark, name, flip(tip));
            }
        }
        report[side] = n;

        function row(count, t0, t1, length, angle, width, dz, drop, tileNames, jitter, label) {
            for (let i = 0; i < count; i++) {
                const f = i / (count - 1);
                const t = lerp(t0, t1, f);
                const base = at(t);
                const len = length(f) * between(1 - jitter, 1 + jitter);
                const ang = (angle(f) + between(-3, 3)) * Math.PI / 180;
                const root = [base[0], base[1] - drop, base[2] + dz + i * 0.03];
                const tip = [root[0] + Math.sin(ang) * len, root[1] - Math.cos(ang) * len, root[2] + between(0.05, 0.3)];
                plume(boneAt(t), label, flip(root), flip(tip), width * between(0.9, 1.1), tileNames[i % tileNames.length],
                    [s * between(0.1, 0.7) * (f - 0.4), between(0.1, 0.5)]);
            }
        }

        // secondaries, then two courses of coverts, each lying over the one below (seen from behind)
        row(10, 0.02, 0.46, f => 12 + Math.sin(f * Math.PI * 0.8) * 3.5, f => lerp(-12, 8, f), 3.4, 0.9, 0.6, ['pena_longa1', 'pena_media1'], 0.08, 'secundaria');
        row(17, 0.04, 0.97, f => 7.4 + Math.sin(f * Math.PI * 0.85) * 5, f => lerp(-6, 42, f), 2.8, 1.35, 0.35, ['pena_media0', 'pena_media1'], 0.1, 'coberteira');
        row(19, 0.03, 0.96, f => 4.4 + Math.sin(f * Math.PI) * 2.6, f => lerp(0, 50, f), 2.3, 1.75, 0.0, ['pena_clara0', 'pena_clara1'], 0.12, 'coberteira_clara');
        // small gold feathers lying across the bone, in front of it and behind
        [[22, 2.05, 3.6, 1.7], [18, -0.85, 3.2, 1.8]].forEach((c, course) => {
            for (let i = 0; i < c[0]; i++) {
                const t = lerp(0.02, 0.96, i / (c[0] - 1));
                const base = at(t);
                const along = V.norm(V.sub(at(t + 0.04), at(t - 0.04)));
                const over = [-along[1], along[0], 0];
                const r = radius(t);
                const root = V.add(V.add(base, V.mul(over, 0.35 + r * 0.5)), [0, 0, (c[1] > 0 ? r + 0.5 : -r - 0.3) + i * 0.012]);
                const dir = V.norm(V.add(V.mul(over, -0.78), V.mul(along, 0.62)));
                const len = c[2] * between(0.82, 1.18) * (1 - t * 0.25);
                plume(boneAt(t), 'pena_borda', flip(root), flip(V.add(root, V.mul(dir, len))), c[3], course === 0 && i % 3 === 0 ? 'pena_clara0' : 'pena_ouro',
                    [s * between(-0.2, 0.2), c[1] > 0 ? 0.2 : -0.2]);
            }
        });
        // a gold talon and a cold stone at the wrist and the shoulder
        const wrist = at(0.62);
        spike(boneAt(0.62), 'garra', flip([wrist[0] - 0.2, wrist[1] + 0.6, wrist[2] + 0.2]), flip([wrist[0] - 1.8, wrist[1] + 5.4, wrist[2] + 0.4]), 0.65, 'ouro', 5, [s * 1.2, 0, 0]);
        ball(boneAt(0.62), 'gema', flip([wrist[0], wrist[1], wrist[2] + 1.1]), 0.55, 0.75, 0.4, 'gema', 6);
        const shoulder = at(0.2);
        ball(boneAt(0.2), 'gema', flip([shoulder[0], shoulder[1] + 0.1, shoulder[2] + 1.15]), 0.45, 0.6, 0.35, 'gema', 6);
        spike(boneAt(0.2), 'espinho', flip([shoulder[0] - 0.1, shoulder[1] + 0.8, shoulder[2]]), flip([shoulder[0] - 2.1, shoulder[1] + 4.2, shoulder[2] + 0.2]), 0.45, 'ouro', 4, [s * 0.7, 0, 0]);
    });

    Canvas.updateAll();
    return JSON.stringify({meshes: Mesh.all.length, faces: Mesh.all.reduce((n, m) => n + Object.keys(m.faces).length, 0),
        bones: Group.all.length, primaries: report, atlas: shelfY + shelfH});
})()
