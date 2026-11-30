/*
 * The armoured angel: a hooded, faceless knight with great arched wings, resting both hands on a greatsword
 * (from the user's two reference pictures). Builds a whole new Blockbench project (free format, meshes, one painted
 * 1024x1024 texture). Saving is a separate step, after the texture has loaded:
 *   F:/Mod/assets/AnjoDeArmadura.bbmodel and blockbench/armored_angel.bbmodel.
 *
 * Run inside Blockbench (the MCP's risky_eval):
 *   eval(require('fs').readFileSync('F:/Mod/otherside-template-1.21.1/tools/armored_angel_model.js', 'utf8'))
 * Running it again rebuilds the project of the same name; other open projects are left alone.
 *
 * The rig: every joint is a group with its pivot on the joint. Limbs are authored straight (arms and legs hanging,
 * fingers stretched) and posed by the groups' own rotations, so each hinge bends about one clean axis: the elbow on X,
 * the forearm twisting on Y, three bones per finger curling on Z, two in each thumb; five joints along each wing with
 * the long feathers of its outer half loose; every hanging cloth in three lengths. The sword rides in the right hand.
 * Animations: flutuar, bater_asas and testar_articulacoes.
 *
 * Units are pixels, y up, the front looking to -Z, the angel's right hand at +X. About 62 px to the hood's tip,
 * the wings up to about 84.
 */
(function () {
    'use strict';
    const NAME = 'AnjoDeArmadura';
    const SIZE = 1024;
    const TAU = Math.PI * 2;

    let seed = 7541;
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

    function vgrad(h, stops) {
        const gr = g.createLinearGradient(0, 0, 0, h);
        stops.forEach(s => gr.addColorStop(s[0], s[1]));
        return gr;
    }

    function hgrad(w, stops) {
        const gr = g.createLinearGradient(0, 0, w, 0);
        stops.forEach(s => gr.addColorStop(s[0], s[1]));
        return gr;
    }

    function fill(w, h, style) {
        g.fillStyle = style;
        g.fillRect(0, 0, w, h);
    }

    /** Short brush strokes, for painted metal and cloth. */
    function strokes(w, h, count, light, dark, len, vertical) {
        for (let i = 0; i < count; i++) {
            const x = rnd() * w, y = rnd() * h, l = between(len * 0.4, len);
            g.strokeStyle = rnd() < 0.5 ? light : dark;
            g.lineWidth = between(0.6, 2.2);
            g.beginPath();
            g.moveTo(x, y);
            if (vertical) {
                g.quadraticCurveTo(x + between(-2, 2), y + l / 2, x + between(-3, 3), y + l);
            } else {
                g.quadraticCurveTo(x + l / 2, y + between(-2, 2), x + l, y + between(-3, 3));
            }
            g.stroke();
        }
    }

    const GOLD_DARK = '#4a3416', GOLD = '#a9813a', GOLD_LIGHT = '#e8cb7a', GOLD_SHINE = '#fff1bd';

    function goldStroke(path, width) {
        g.lineCap = 'round';
        g.lineJoin = 'round';
        g.strokeStyle = 'rgba(8,6,4,0.75)';
        g.lineWidth = width + 2.2;
        g.save();
        g.translate(0.8, 1.2);
        path();
        g.stroke();
        g.restore();
        g.strokeStyle = GOLD;
        g.lineWidth = width;
        path();
        g.stroke();
        g.strokeStyle = GOLD_LIGHT;
        g.lineWidth = Math.max(0.7, width * 0.38);
        g.save();
        g.translate(-0.4, -0.6);
        path();
        g.stroke();
        g.restore();
    }

    /** A filigree curl: a stem that winds into a spiral, with a leaf off it. */
    function curl(x, y, r, dir, spin, width) {
        goldStroke(() => {
            g.beginPath();
            for (let i = 0; i <= 40; i++) {
                const t = i / 40;
                const a = dir + spin * t * TAU * 1.25;
                const rr = r * (1 - t * 0.86);
                const px = x + Math.cos(a) * rr, py = y + Math.sin(a) * rr;
                if (i === 0) {
                    g.moveTo(px, py);
                } else {
                    g.lineTo(px, py);
                }
            }
        }, width);
        goldStroke(() => {
            const a = dir - spin * 0.4;
            g.beginPath();
            g.moveTo(x + Math.cos(dir) * r, y + Math.sin(dir) * r);
            g.quadraticCurveTo(x + Math.cos(a) * r * 1.7, y + Math.sin(a) * r * 1.7,
                x + Math.cos(a - spin * 0.55) * r * 1.9, y + Math.sin(a - spin * 0.55) * r * 1.9);
        }, width * 0.65);
    }

    function band(w, y, h) {
        g.fillStyle = 'rgba(0,0,0,0.65)';
        g.fillRect(0, y - 2, w, h + 4);
        g.fillStyle = vgradAt(y, h);
        g.fillRect(0, y, w, h);
        for (let x = 3; x < w; x += 11) {
            g.fillStyle = GOLD_DARK;
            g.fillRect(x, y + h * 0.32, 4, h * 0.36);
            g.fillStyle = GOLD_SHINE;
            g.fillRect(x, y + h * 0.32, 2, 1);
        }
    }

    function vgradAt(y, h) {
        const gr = g.createLinearGradient(0, y, 0, y + h);
        gr.addColorStop(0, GOLD_SHINE);
        gr.addColorStop(0.3, GOLD_LIGHT);
        gr.addColorStop(0.65, GOLD);
        gr.addColorStop(1, GOLD_DARK);
        return gr;
    }

    function steelBase(w, h) {
        fill(w, h, vgrad(h, [[0, '#5b5d66'], [0.35, '#34353d'], [0.75, '#1d1d24'], [1, '#101014']]));
        // soft vertical sheen, twice across so every side of a loft catches some light
        fill(w, h, hgrad(w, [[0, 'rgba(0,0,0,0.35)'], [0.18, 'rgba(190,200,220,0.16)'], [0.34, 'rgba(0,0,0,0.15)'],
            [0.5, 'rgba(210,220,240,0.20)'], [0.66, 'rgba(0,0,0,0.15)'], [0.82, 'rgba(190,200,220,0.16)'], [1, 'rgba(0,0,0,0.35)']]));
        strokes(w, h, Math.floor(w * h / 90), 'rgba(205,210,225,0.10)', 'rgba(0,0,0,0.22)', 14, false);
    }

    tile('vazio', 32, 32, (w, h) => fill(w, h, '#000000'));

    tile('ouro', 96, 96, (w, h) => {
        fill(w, h, vgrad(h, [[0, GOLD_SHINE], [0.2, GOLD_LIGHT], [0.55, GOLD], [0.85, '#6f5122'], [1, GOLD_DARK]]));
        strokes(w, h, 45, 'rgba(255,244,200,0.22)', 'rgba(50,30,5,0.20)', 22, false);
    });

    tile('halo', 64, 32, (w, h) => {
        fill(w, h, vgrad(h, [[0, '#fffbe6'], [0.5, '#ffe9a0'], [1, '#e9b843']]));
    });

    tile('gema', 48, 48, (w, h) => {
        const gr = g.createRadialGradient(w * 0.4, h * 0.38, 2, w / 2, h / 2, w * 0.7);
        gr.addColorStop(0, '#ffffff');
        gr.addColorStop(0.3, '#a8f6ff');
        gr.addColorStop(0.7, '#2bbfe0');
        gr.addColorStop(1, '#0b4a66');
        fill(w, h, gr);
    });

    tile('couro', 64, 96, (w, h) => {
        fill(w, h, '#17120f');
        for (let y = -w; y < h + w; y += 9) {
            g.strokeStyle = '#3a2a1d';
            g.lineWidth = 5;
            g.beginPath();
            g.moveTo(0, y);
            g.lineTo(w, y + 16);
            g.stroke();
            g.strokeStyle = 'rgba(200,160,110,0.25)';
            g.lineWidth = 1;
            g.beginPath();
            g.moveTo(0, y - 2);
            g.lineTo(w, y + 14);
            g.stroke();
        }
    });

    tile('malha', 96, 96, (w, h) => {
        fill(w, h, '#0e0e12');
        for (let y = 0; y < h + 5; y += 5) {
            for (let x = (y / 5 % 2) * 3; x < w + 6; x += 6) {
                g.strokeStyle = 'rgba(120,124,140,0.55)';
                g.lineWidth = 1.1;
                g.beginPath();
                g.arc(x, y, 3, 0.1, Math.PI - 0.1);
                g.stroke();
            }
        }
    });

    // the breastplate: u = 0.5 is the middle of the chest
    tile('peito', 384, 224, (w, h) => {
        steelBase(w, h);
        const cx = w / 2;
        band(w, h - 16, 11);
        band(w, 2, 7);
        // the sunken lines that shape the pectorals
        [-1, 1].forEach(s => {
            goldStroke(() => {
                g.beginPath();
                g.moveTo(cx + s * 3, h * 0.80);
                g.bezierCurveTo(cx + s * 22, h * 0.62, cx + s * 70, h * 0.64, cx + s * 88, h * 0.12);
            }, 4.2);
            goldStroke(() => {
                g.beginPath();
                g.moveTo(cx + s * 8, h * 0.10);
                g.bezierCurveTo(cx + s * 20, h * 0.30, cx + s * 48, h * 0.30, cx + s * 66, h * 0.10);
            }, 3);
            curl(cx + s * 38, h * 0.43, 20, s > 0 ? Math.PI : 0, s, 3);
            curl(cx + s * 56, h * 0.62, 13, s > 0 ? -1.9 : -1.25, s, 2.2);
            curl(cx + s * 22, h * 0.72, 9, s > 0 ? 2.4 : 0.7, -s, 1.8);
            curl(cx + s * 130, h * 0.55, 22, s > 0 ? 0.4 : 2.7, -s, 2.6);
        });
        // the emblem: an eye-like diamond with a cold stone in it
        goldStroke(() => {
            g.beginPath();
            g.moveTo(cx, h * 0.18);
            g.quadraticCurveTo(cx + 20, h * 0.34, cx + 4, h * 0.60);
            g.lineTo(cx, h * 0.78);
            g.lineTo(cx - 4, h * 0.60);
            g.quadraticCurveTo(cx - 20, h * 0.34, cx, h * 0.18);
        }, 4);
        const gr = g.createRadialGradient(cx - 2, h * 0.37, 1, cx, h * 0.38, 13);
        gr.addColorStop(0, '#ffffff');
        gr.addColorStop(0.35, '#8ff0ff');
        gr.addColorStop(1, '#0a3e58');
        g.fillStyle = gr;
        g.beginPath();
        g.ellipse(cx, h * 0.38, 7, 13, 0, 0, TAU);
        g.fill();
    });

    // a plate with a gold rim along its lower edge and a thin line along the upper one
    tile('placa', 256, 128, (w, h) => {
        steelBase(w, h);
        band(w, h - 17, 13);
        band(w, 3, 5);
        for (let x = 32; x < w; x += 64) {
            curl(x - 11, h * 0.48, 12, 0, 1, 2);
            curl(x + 11, h * 0.48, 12, Math.PI, -1, 2);
            goldStroke(() => {
                g.beginPath();
                g.moveTo(x, h * 0.18);
                g.lineTo(x, h * 0.74);
            }, 2);
        }
    });

    tile('placa_lisa', 128, 128, (w, h) => {
        steelBase(w, h);
        band(w, h - 12, 8);
        goldStroke(() => {
            g.beginPath();
            g.moveTo(0, 10);
            g.quadraticCurveTo(w * 0.25, 26, w * 0.5, 10);
            g.quadraticCurveTo(w * 0.75, 26, w, 10);
        }, 2);
    });

    // the greave and vambrace: a ridge down the front with curls off it
    tile('braco', 192, 192, (w, h) => {
        steelBase(w, h);
        const cx = w / 2;
        band(w, 3, 9);
        band(w, h - 14, 10);
        goldStroke(() => {
            g.beginPath();
            g.moveTo(cx, 14);
            g.lineTo(cx, h - 18);
        }, 3.4);
        [-1, 1].forEach(s => {
            curl(cx + s * 19, h * 0.30, 17, s > 0 ? Math.PI : 0, s, 2.6);
            curl(cx + s * 14, h * 0.62, 12, s > 0 ? Math.PI : 0, -s, 2);
            goldStroke(() => {
                g.beginPath();
                g.moveTo(cx + s * 40, 14);
                g.quadraticCurveTo(cx + s * 24, h * 0.5, cx + s * 40, h - 18);
            }, 2);
        });
    });

    // pale hood cloth; its two u edges are the opening round the face
    tile('capuz', 320, 192, (w, h) => {
        fill(w, h, vgrad(h, [[0, '#eeeae0'], [0.45, '#c9c4b9'], [1, '#77736f']]));
        for (let x = 10; x < w; x += between(16, 34)) {
            const gr = g.createLinearGradient(x - 14, 0, x + 14, 0);
            gr.addColorStop(0, 'rgba(60,55,60,0)');
            gr.addColorStop(0.5, 'rgba(60,55,60,0.38)');
            gr.addColorStop(0.62, 'rgba(255,252,240,0.30)');
            gr.addColorStop(1, 'rgba(255,252,240,0)');
            g.fillStyle = gr;
            g.fillRect(x - 14, between(0, h * 0.35), 28, h);
        }
        strokes(w, h, 420, 'rgba(255,250,235,0.20)', 'rgba(45,40,48,0.18)', 26, true);
        [0, w].forEach(e => {
            const s = e === 0 ? 1 : -1;
            g.fillStyle = 'rgba(20,16,20,0.55)';
            g.fillRect(Math.min(e, e + s * 17), 0, 17, h);
            goldStroke(() => {
                g.beginPath();
                g.moveTo(e + s * 6, 0);
                g.lineTo(e + s * 6, h);
            }, 5);
            for (let y = 24; y < h; y += 40) {
                curl(e + s * 24, y, 9, s > 0 ? Math.PI : 0, s, 1.8);
            }
        });
        curl(w / 2 - 14, h * 0.22, 15, 0, 1, 2.4);
        curl(w / 2 + 14, h * 0.22, 15, Math.PI, -1, 2.4);
        band(w, h - 9, 6);
    });

    /** Cuts the lower end of a cloth tile into tatters, and bites a few holes in it. */
    function tatter(w, h, from) {
        g.globalCompositeOperation = 'destination-out';
        g.fillStyle = '#000';
        let x = -4;
        while (x < w + 4) {
            const step = between(5, 15);
            const top = h * between(from, 0.97);
            g.beginPath();
            g.moveTo(x, h + 2);
            g.quadraticCurveTo(x + step * between(0.1, 0.5), top + (h - top) * 0.4, x + step * between(0.35, 0.65), top);
            g.quadraticCurveTo(x + step * between(0.5, 0.9), top + (h - top) * 0.5, x + step, h + 2);
            g.fill();
            x += step * between(0.7, 1.1);
        }
        for (let i = 0; i < 7; i++) {
            const hx = rnd() * w, hy = h * between(from, 0.95);
            g.beginPath();
            g.ellipse(hx, hy, between(1.5, 4), between(6, 18), between(-0.2, 0.2), 0, TAU);
            g.fill();
        }
        // the side edges are a little frayed too
        for (let y = h * 0.4; y < h; y += between(10, 26)) {
            [0, w].forEach(e => {
                g.beginPath();
                g.moveTo(e, y);
                g.lineTo(e + (e === 0 ? 1 : -1) * between(3, 10), y + between(8, 20));
                g.lineTo(e, y + between(18, 30));
                g.fill();
            });
        }
        g.globalCompositeOperation = 'source-over';
    }

    tile('pano_claro', 128, 384, (w, h) => {
        fill(w, h, vgrad(h, [[0, '#d9d4c8'], [0.4, '#aaa59c'], [0.72, '#55525a'], [1, '#111015']]));
        [20, 44, 84, 108].forEach(x => {
            const gr = g.createLinearGradient(x - 12, 0, x + 12, 0);
            gr.addColorStop(0, 'rgba(30,26,34,0)');
            gr.addColorStop(0.5, 'rgba(30,26,34,0.35)');
            gr.addColorStop(1, 'rgba(30,26,34,0)');
            g.fillStyle = gr;
            g.fillRect(x - 12, 30, 24, h);
        });
        strokes(w, h, 380, 'rgba(255,250,235,0.18)', 'rgba(20,16,26,0.22)', 36, true);
        [9, w - 9].forEach(x => goldStroke(() => {
            g.beginPath();
            g.moveTo(x, 0);
            g.lineTo(x, h * 0.74);
        }, 4));
        const cx = w / 2;
        goldStroke(() => {
            g.beginPath();
            g.moveTo(cx, 10);
            g.lineTo(cx, h * 0.62);
        }, 3);
        [[52, 24], [116, 17], [172, 12]].forEach(p => {
            curl(cx - p[1], p[0], p[1], 0, 1, 2.4);
            curl(cx + p[1], p[0], p[1], Math.PI, -1, 2.4);
        });
        goldStroke(() => {
            g.beginPath();
            g.moveTo(cx, h * 0.62 - 14);
            g.lineTo(cx + 15, h * 0.62 + 6);
            g.lineTo(cx, h * 0.62 + 30);
            g.lineTo(cx - 15, h * 0.62 + 6);
            g.closePath();
        }, 3);
        tatter(w, h, 0.72);
    });

    for (let i = 0; i < 3; i++) {
        tile('pano_escuro' + i, 96, 320, (w, h) => {
            fill(w, h, vgrad(h, [[0, ['#3a3843', '#2d2b35', '#4a4751'][i]], [0.55, '#191820'], [1, '#050507']]));
            [18, 48, 76].forEach(x => {
                const gr = g.createLinearGradient(x - 12, 0, x + 12, 0);
                gr.addColorStop(0, 'rgba(0,0,0,0)');
                gr.addColorStop(0.45, 'rgba(0,0,0,0.5)');
                gr.addColorStop(0.65, 'rgba(160,160,185,0.14)');
                gr.addColorStop(1, 'rgba(160,160,185,0)');
                g.fillStyle = gr;
                g.fillRect(x - 12 + i * 5, 12, 24, h);
            });
            strokes(w, h, 240, 'rgba(180,180,205,0.13)', 'rgba(0,0,0,0.35)', 34, true);
            if (i === 2) {
                goldStroke(() => {
                    g.beginPath();
                    g.moveTo(7, 0);
                    g.lineTo(7, h * 0.55);
                }, 2.4);
            }
            tatter(w, h, 0.55 + i * 0.05);
        });
    }

    /**
     * A feather, root at the top of the tile and tip at the bottom: a vane with its barbs, a pale shaft, a few splits in
     * the edge and a ragged end.
     */
    function feather(name, w, h, top, mid, bottom, shaft, ragged) {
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
            fill(w, h, vgrad(h, [[0, top], [0.5, mid], [1, bottom]]));
            fill(w, h, hgrad(w, [[0, 'rgba(0,0,0,0.45)'], [0.38, 'rgba(0,0,0,0)'], [0.55, 'rgba(255,255,255,0.14)'], [1, 'rgba(0,0,0,0.30)']]));
            for (let y = -w; y < h; y += between(2.5, 5)) {
                [-1, 1].forEach(s => {
                    g.strokeStyle = rnd() < 0.5 ? 'rgba(235,238,250,0.17)' : 'rgba(0,0,0,0.30)';
                    g.lineWidth = between(0.5, 1.6);
                    g.beginPath();
                    g.moveTo(cx, y);
                    g.quadraticCurveTo(cx + s * w * 0.28, y + w * 0.20, cx + s * w * 0.56, y + w * 0.62);
                    g.stroke();
                });
            }
            g.strokeStyle = 'rgba(0,0,0,0.45)';
            g.lineWidth = 3;
            g.beginPath();
            g.moveTo(cx + 1.4, 0);
            g.quadraticCurveTo(cx + 4, h * 0.55, cx + 2.4, h * 0.94);
            g.stroke();
            g.strokeStyle = shaft;
            g.lineWidth = 1.8;
            g.beginPath();
            g.moveTo(cx, 0);
            g.quadraticCurveTo(cx + 2.6, h * 0.55, cx + 1, h * 0.94);
            g.stroke();
            g.restore();
            outline();
            g.strokeStyle = 'rgba(0,0,0,0.55)';
            g.lineWidth = 1.5;
            g.stroke();
            g.globalCompositeOperation = 'destination-out';
            g.fillStyle = '#000';
            for (let i = 0; i < ragged; i++) {
                const s = rnd() < 0.5 ? -1 : 1;
                const y = h * between(0.35, 0.93);
                g.beginPath();
                g.moveTo(cx + s * w * 0.56, y - between(2, 7));
                g.lineTo(cx + s * w * between(0.08, 0.30), y + between(9, 24));
                g.lineTo(cx + s * w * 0.56, y + between(3, 10));
                g.fill();
            }
            if (ragged > 5) {
                for (let i = 0; i < 3; i++) {
                    const x = cx + between(-w * 0.3, w * 0.3);
                    g.beginPath();
                    g.moveTo(x - between(2, 5), h);
                    g.lineTo(x + between(-3, 3), h * between(0.78, 0.9));
                    g.lineTo(x + between(2, 5), h);
                    g.fill();
                }
            }
            g.globalCompositeOperation = 'source-over';
        });
    }

    feather('pena_longa0', 64, 384, '#6d707d', '#2c2d37', '#050507', '#c3c7d4', 9);
    feather('pena_longa1', 64, 384, '#565864', '#202129', '#030305', '#9da1b0', 12);
    feather('pena_media0', 64, 256, '#a4a5ad', '#55565f', '#17171d', '#e4e4ea', 6);
    feather('pena_media1', 64, 256, '#8a8b95', '#3f4049', '#101015', '#cfd0da', 8);
    feather('pena_clara0', 64, 192, '#f6f2e8', '#c8c4ba', '#615e63', '#fffdf4', 3);
    feather('pena_clara1', 64, 192, '#e6e2d9', '#aaa7a1', '#4a484f', '#fbf7ea', 5);
    // the blade: u = 0.5 and u = 0 are the ridges of its two faces
    tile('lamina', 128, 384, (w, h) => {
        fill(w, h, hgrad(w, [[0, '#f4f7ff'], [0.07, '#b9c0cf'], [0.2, '#6a7080'], [0.25, '#f2f5ff'], [0.3, '#8b92a3'],
            [0.43, '#c3cad8'], [0.5, '#ffffff'], [0.57, '#aab2c2'], [0.7, '#868d9e'], [0.75, '#eef2fd'], [0.8, '#666c7b'],
            [0.93, '#bcc3d2'], [1, '#f4f7ff']]));
        strokes(w, h, 420, 'rgba(255,255,255,0.22)', 'rgba(20,24,40,0.20)', 40, true);
        fill(w, h, vgrad(h, [[0, 'rgba(60,45,20,0.45)'], [0.12, 'rgba(0,0,0,0)'], [0.8, 'rgba(0,0,0,0)'], [1, 'rgba(180,220,255,0.35)']]));
        // the fuller and its cold runes, on both faces
        [0.5, 0, 1].forEach(u => {
            const x = u * w;
            g.fillStyle = 'rgba(8,16,28,0.85)';
            g.fillRect(x - 5, 26, 10, h * 0.70);
            g.shadowColor = '#57e8ff';
            g.shadowBlur = 8;
            g.strokeStyle = '#8df4ff';
            g.lineWidth = 1.6;
            for (let y = 42; y < h * 0.70; y += 24) {
                g.beginPath();
                g.moveTo(x, y - 9);
                g.lineTo(x + (rnd() < 0.5 ? -3 : 3), y - 3);
                g.lineTo(x, y + 2);
                g.lineTo(x + (rnd() < 0.5 ? -3 : 3), y + 7);
                g.moveTo(x - 3, y + 11);
                g.lineTo(x + 3, y + 11);
                g.stroke();
            }
            g.shadowBlur = 0;
        });
        goldStroke(() => {
            g.beginPath();
            g.moveTo(w * 0.36, 4);
            g.quadraticCurveTo(w * 0.5, 54, w * 0.64, 4);
        }, 3);
    });

    tile('forro', 128, 128, (w, h) => {
        fill(w, h, vgrad(h, [[0, '#060508'], [0.6, '#0d0b10'], [1, '#1b171d']]));
        strokes(w, h, 120, 'rgba(90,80,100,0.15)', 'rgba(0,0,0,0.4)', 24, true);
    });

    feather('pena_pequena', 48, 96, '#fffaf0', '#d8d1c2', '#8c8478', '#c79e4c', 1);
    feather('pena_negra', 64, 200, '#33333d', '#15151b', '#000000', '#6c6f7e', 10);

    // the wing bone: dark plates banded in gold
    tile('osso_asa', 128, 128, (w, h) => {
        steelBase(w, h);
        for (let y = 20; y < h; y += 32) {
            band(w, y, 5);
        }
    });

    // bare steel with a bevelled light along the top of each piece and a gold line at its lower end
    tile('aco', 128, 128, (w, h) => {
        fill(w, h, vgrad(h, [[0, '#8a8e9c'], [0.07, '#565a66'], [0.45, '#33353e'], [0.9, '#1a1a21'], [1, '#101015']]));
        fill(w, h, hgrad(w, [[0, 'rgba(0,0,0,0.25)'], [0.25, 'rgba(200,210,235,0.14)'], [0.5, 'rgba(0,0,0,0.1)'], [0.75, 'rgba(200,210,235,0.18)'], [1, 'rgba(0,0,0,0.25)']]));
        strokes(w, h, 90, 'rgba(205,210,225,0.08)', 'rgba(0,0,0,0.18)', 14, false);
        g.fillStyle = 'rgba(0,0,0,0.75)';
        g.fillRect(0, h - 9, w, 9);
        g.fillStyle = GOLD;
        g.fillRect(0, h - 6, w, 3);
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
    const tex = new Texture({name: 'anjo_de_armadura.png'}).fromDataURL(canvas.toDataURL('image/png'));
    tex.add(false);
    tex.uv_width = SIZE;
    tex.uv_height = SIZE;
    tex.render_sides = 'double';

    const groups = {}, rig = {};

    /** A joint: its pivot in the bind space and the turn it rests at (degrees, applied Z, then Y, then X). */
    function bone(name, parent, pivot, rot) {
        const turn = rot || [0, 0, 0];
        const gr = new Group({name: name, origin: pivot.slice(), rotation: turn.slice()});
        gr.addTo(parent ? groups[parent] : undefined);
        gr.init();
        gr.isOpen = false;
        groups[name] = gr;
        rig[name] = {parent: parent, pivot: pivot.slice(), rot: turn.slice()};
        return gr;
    }

    // ------------------------------------------------------------------ geometry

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

    /**
     * A mesh from a grid of points rows[r][c] (row 0 at the top of the tile), mapped onto a tile. opts: u0, u1, v0, v1
     * (the part of the tile used), closed (the last column joins the first), outward (a point per row the faces look
     * away from).
     */
    function sheet(boneName, name, rows, tileName, opts) {
        opts = opts || {};
        const t = tiles[tileName];
        const u0 = opts.u0 === undefined ? 0 : opts.u0, u1 = opts.u1 === undefined ? 1 : opts.u1;
        const v0 = opts.v0 === undefined ? 0 : opts.v0, v1 = opts.v1 === undefined ? 1 : opts.v1;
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
        const px = c => t.x + 0.5 + (u0 + (u1 - u0) * c / span) * (t.w - 1);
        const py = r => t.y + 0.5 + (v0 + (v1 - v0) * r / (nr - 1)) * (t.h - 1);
        for (let r = 0; r < nr - 1; r++) {
            for (let c = 0; c < span; c++) {
                const c2 = (c + 1) % nc;
                let corners = [[r, c, c], [r + 1, c, c], [r + 1, c2, c + 1], [r, c2, c + 1]];
                // drop corners that fall on the same point (the tip of a cone)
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

    /** A superellipse ring round (x, y, z) in the plane of x and z; u = 0.5 is the front (-Z). */
    function ring(c, rx, rz, n, opts) {
        opts = opts || {};
        const e = opts.square || 2;
        const out = [];
        for (let i = 0; i < n; i++) {
            const a = -Math.PI + TAU * i / n;
            const s = Math.sin(a), k = -Math.cos(a);
            let x = Math.sign(s) * Math.pow(Math.abs(s), 2 / e) * rx;
            let z = Math.sign(k) * Math.pow(Math.abs(k), 2 / e) * rz;
            if (opts.keel && z < 0) {
                z -= opts.keel * Math.pow(Math.max(0, Math.cos(a)), 6);
            }
            out.push([c[0] + x, c[1], c[2] + z]);
        }
        return out;
    }

    /** A loft of level rings, top first: list of [y, rx, rz, cx, cz, opts]. */
    function loft(boneName, name, list, tileName, n, opts) {
        const rows = list.map(r => ring([r[3] || 0, r[0], r[4] || 0], r[1], r[2], n, Object.assign({}, opts, r[5])));
        const centres = list.map(r => [r[3] || 0, r[0], r[4] || 0]);
        return sheet(boneName, name, rows, tileName, Object.assign({closed: true, outward: centres}, opts));
    }

    /** Smooth points through the control points (Catmull-Rom). */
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

    /** A tube along a path, its radius given by r(t); flat squashes it across its second side. */
    function tube(boneName, name, path, r, tileName, n, opts) {
        opts = opts || {};
        const rows = [];
        const centres = [];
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
            const flat = opts.flat === undefined ? 1 : opts.flat;
            const row = [];
            for (let c = 0; c < n; c++) {
                const ang = -Math.PI + TAU * c / n;
                row.push(V.add(path[i], V.add(V.mul(a, Math.cos(ang) * rad * flat), V.mul(b, Math.sin(ang) * rad))));
            }
            rows.push(row);
            centres.push(path[i]);
        }
        return sheet(boneName, name, rows, tileName, Object.assign({closed: true, outward: centres}, opts));
    }

    function spike(boneName, name, base, tip, radius, tileName, sides, bend) {
        const mid = V.add(V.mix(base, tip, 0.5), bend || [0, 0, 0]);
        return tube(boneName, name, spline([base, mid, tip], 5), t => radius * (1 - t) * (1 - t * 0.2), tileName || 'ouro', sides || 5);
    }

    function gem(boneName, name, c, rx, ry, rz) {
        const rows = [[1, 0], [0.55, 0.8], [0, 1], [-0.55, 0.8], [-1, 0]].map(p => ring([c[0], c[1] + p[0] * ry, c[2]], rx * p[1], rz * p[1], 6));
        sheet(boneName, name, rows, 'gema', {closed: true, outward: [1, 0.55, 0, -0.55, -1].map(y => [c[0], c[1] + y * ry, c[2]])});
    }

    // ------------------------------------------------------------------ the rig's arithmetic

    const DEG = 180 / Math.PI, RAD = Math.PI / 180;

    /** A bone's own turn and everything above it, as one matrix over the bind space (where the geometry is authored). */
    function world(name) {
        const r = rig[name];
        if (!r) {
            return new THREE.Matrix4();
        }
        const o = new THREE.Vector3(...r.pivot);
        const local = new THREE.Matrix4().makeTranslation(o.x, o.y, o.z)
            .multiply(new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(r.rot[0] * RAD, r.rot[1] * RAD, r.rot[2] * RAD, 'ZYX')))
            .multiply(new THREE.Matrix4().makeTranslation(-o.x, -o.y, -o.z));
        return world(r.parent).multiply(local);
    }

    function degrees(q) {
        const e = new THREE.Euler().setFromQuaternion(q, 'ZYX');
        return [e.x, e.y, e.z].map(v => Math.round(v * DEG * 100) / 100);
    }

    function basis(x, y, z) {
        return new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().makeBasis(
            new THREE.Vector3(...x), new THREE.Vector3(...y), new THREE.Vector3(...z)));
    }

    /** A bone whose frame stays upright in the rest pose however its parents are turned (rags, the sword). */
    function upright(name, parent, at) {
        const m = world(parent);
        const pivot = new THREE.Vector3(...at).applyMatrix4(m.clone().invert());
        const q = new THREE.Quaternion().setFromRotationMatrix(m).invert();
        bone(name, parent, [pivot.x, pivot.y, pivot.z], degrees(q));
        // geometry authored round "at" in the rest pose only needs moving by this much
        return [pivot.x - at[0], pivot.y - at[1], pivot.z - at[2]];
    }

    // ------------------------------------------------------------------ more shapes

    /** A ball joint: it fills the gap when the two sides of a joint turn. */
    function ball(boneName, name, c, r, tileName, n) {
        const lat = [1, 0.72, 0, -0.72, -1];
        const rows = lat.map(p => ring([c[0], c[1] + p * r, c[2]], r * Math.sqrt(Math.max(0, 1 - p * p)), r * Math.sqrt(Math.max(0, 1 - p * p)), n || 8));
        sheet(boneName, name, rows, tileName || 'aco', {closed: true, outward: lat.map(p => [c[0], c[1] + p * r, c[2]])});
    }

    /**
     * A faceted block: levels from the top, each [y, x0, x1, z0, z1, bevel], an eight-sided section; closed at both ends.
     */
    function slab(boneName, name, levels, tileName, opts) {
        const section = l => {
            const y = l[0], x0 = Math.min(l[1], l[2]), x1 = Math.max(l[1], l[2]), z0 = l[3], z1 = l[4];
            const b = Math.min(l[5], (x1 - x0) / 2, (z1 - z0) / 2);
            return [[x0 + b, y, z1], [x0, y, z1 - b], [x0, y, z0 + b], [x0 + b, y, z0], [x1 - b, y, z0], [x1, y, z0 + b], [x1, y, z1 - b], [x1 - b, y, z1]];
        };
        const middle = l => [(l[1] + l[2]) / 2, l[0], (l[3] + l[4]) / 2];
        const cap = l => {
            const m = middle(l);
            return section(l).map(() => m);
        };
        const first = levels[0], last = levels[levels.length - 1];
        const rows = [cap(first)].concat(levels.map(section), [cap(last)]);
        const centres = [[middle(first)[0], first[0] - 0.4, middle(first)[2]]].concat(levels.map(middle),
            [[middle(last)[0], last[0] + 0.4, middle(last)[2]]]);
        sheet(boneName, name, rows, tileName, Object.assign({closed: true, outward: centres}, opts || {}));
    }

    /** A closed ring of tube round the upright axis. */
    function hoop(boneName, name, c, rx, rz, thick, tileName, n) {
        const pts = ring(c, rx, rz, n || 10);
        pts.push(pts[0]);
        tube(boneName, name, pts, () => thick, tileName || 'ouro', 4);
    }

    // ------------------------------------------------------------------ the trunk

    bone('anjo', null, [0, 0, 0]);
    bone('quadril', 'anjo', [0, 33.5, 0]);
    bone('abdomen', 'quadril', [0, 35.6, 0]);
    bone('tronco', 'abdomen', [0, 40.2, 0]);
    bone('pescoco', 'tronco', [0, 49.0, 0.3]);
    bone('cabeca', 'pescoco', [0, 51.4, 0.3], [-5, 0, 0]);
    bone('capuz', 'cabeca', [0, 56, 0.5]);
    bone('manto', 'tronco', [0, 49.0, 1.0]);

    loft('tronco', 'peitoral', [
        [49.6, 3.4, 2.6, 0, 0.1], [48.2, 6.4, 3.5, 0, 0, {keel: 0.5}], [45.6, 7.0, 4.1, 0, -0.1, {keel: 1.2}],
        [42.4, 5.9, 3.9, 0, -0.2, {keel: 1.1}], [39.6, 4.3, 3.0, 0, 0, {keel: 0.6}], [39.2, 0.2, 0.2, 0, 0]
    ], 'peito', 16, {square: 2.4});
    loft('abdomen', 'ventre', [[41.0, 3.5, 2.4], [37.5, 3.6, 2.5], [34.0, 4.1, 2.8]], 'malha', 12);
    [[40.2, 4.35, 3.15], [38.4, 4.15, 3.05], [36.6, 4.25, 3.1]].forEach(p => {
        loft('abdomen', 'lamina_ventre', [[p[0], p[1] - 0.2, p[2] - 0.2, 0, 0, {keel: 0.5}], [p[0] - 2.1, p[1] + 0.25, p[2] + 0.25, 0, 0, {keel: 0.9}]],
            'placa_lisa', 14, {square: 2.5, v0: 0.3, v1: 1});
    });
    loft('quadril', 'cinto', [[35.4, 4.7, 3.5], [33.4, 5.0, 3.8], [31.8, 3.4, 2.6], [31.2, 0.2, 0.2]], 'couro', 14, {square: 2.5});
    loft('quadril', 'cinto_aro', [[35.7, 4.8, 3.6], [35.2, 4.95, 3.75]], 'ouro', 14, {square: 2.5});
    const buckle = [];
    for (let i = 0; i <= 18; i++) {
        const a = TAU * i / 18;
        buckle.push([Math.sin(a) * 1.9, 33.0 + Math.cos(a) * 2.2, -4.7]);
    }
    tube('quadril', 'fivela', buckle, t => 0.48, 'ouro', 6);
    gem('quadril', 'fivela_gema', [0, 33.0, -4.7], 0.8, 1.1, 0.45);
    loft('tronco', 'gorjal', [[50.4, 2.7, 2.4], [48.6, 4.9, 3.7, 0, 0, {keel: 0.9}], [47.6, 5.6, 4.1, 0, 0, {keel: 1.6}]], 'placa_lisa', 14, {v0: 0.35, v1: 1});
    [-1, 1].forEach(s => {
        sheet('tronco', 'gola', [
            [[s * 7.4, 55.8, 2.6], [s * 5.0, 55.0, 4.6], [s * 1.6, 52.6, 4.9]],
            [[s * 5.2, 49.2, 2.2], [s * 3.2, 48.8, 3.9], [s * 0.4, 48.4, 4.2]]
        ], 'placa_lisa', {});
        tube('tronco', 'gola_borda', spline([[s * 5.2, 49.2, 2.2], [s * 7.4, 55.8, 2.6], [s * 5.0, 55.0, 4.6], [s * 1.6, 52.6, 4.9]], 12), t => 0.28, 'ouro', 4);
    });

    // ------------------------------------------------------------------ neck, head and hood

    loft('pescoco', 'pescoco', [[53.4, 0.2, 0.2, 0, 0.3], [52.6, 1.7, 1.6, 0, 0.3], [48.0, 2.1, 1.9, 0, 0.3]], 'malha', 10);
    loft('cabeca', 'vazio', [
        [58.6, 0.2, 0.2, 0, 0], [57.8, 2.4, 2.1, 0, -0.2], [55.5, 3.2, 2.9, 0, -0.3],
        [52.5, 3.0, 2.7, 0, -0.3], [50.8, 1.9, 1.8, 0, 0], [50.0, 0.2, 0.2, 0, 0]
    ], 'vazio', 10);

    /** The hood: arcs from one side of the face opening round the back to the other. [y, rx, rz, cz, half-gap in radians, front pull]. */
    function hoodRows(list, shrink) {
        const n = 18;
        return list.map(h => {
            const row = [];
            for (let i = 0; i <= n; i++) {
                const a = h[4] + (TAU - 2 * h[4]) * i / n;
                const front = Math.pow(Math.max(0, Math.cos(a)), 2);
                row.push([Math.sin(a) * (h[1] - shrink), h[0] - shrink * 0.4, h[3] - Math.cos(a) * (h[2] - shrink) - front * h[5]]);
            }
            return row;
        });
    }

    function hood(boneName, list, v0, v1) {
        const centres = list.map(h => [0, h[0], h[3]]);
        sheet(boneName, 'capuz', hoodRows(list, 0), 'capuz', {outward: centres, v0: v0, v1: v1});
        sheet(boneName, 'capuz_forro', hoodRows(list, 0.42), 'forro', {outward: centres});
        const edge = hoodRows(list, -0.05);
        [0, 18].forEach(col => {
            const line = edge.map(r => r[col]).filter(p => Math.abs(p[0]) > 0.2);
            tube(boneName, 'capuz_borda', spline(line, 16), t => 0.26, 'ouro', 5);
        });
    }

    // the upper hood turns with the head; the cowl below it stays on the shoulders, overlapping it
    hood('capuz', [
        [63.0, 0.15, 0.15, -1.6, 0.00, 0],
        [61.8, 2.8, 2.6, -0.9, 0.16, 1.8],
        [59.8, 5.0, 4.4, -0.3, 0.50, 1.6],
        [57.0, 5.9, 4.8, 0.0, 0.74, 1.0],
        [54.0, 5.7, 4.5, 0.1, 0.76, 0.6],
        [51.4, 5.1, 4.0, 0.3, 0.62, 0.5],
        [50.2, 4.6, 3.6, 0.4, 0.60, 0.4]
    ], 0, 0.76);
    hood('manto', [
        [52.0, 5.45, 4.3, 0.35, 0.68, 0.45],
        [49.4, 6.4, 4.5, 0.5, 0.40, 0.3],
        [47.0, 7.6, 5.0, 0.9, 0.50, 0.0]
    ], 0.72, 1);
    sheet('capuz', 'viseira', [
        [[-2.9, 60.4, -4.5], [-1.4, 61.6, -5.6], [0, 62.6, -5.7], [1.4, 61.6, -5.6], [2.9, 60.4, -4.5]],
        [[-2.4, 59.0, -5.0], [-1.1, 59.5, -5.9], [0, 59.9, -6.2], [1.1, 59.5, -5.9], [2.4, 59.0, -5.0]],
        [[-2.2, 58.7, -5.0], [-0.9, 58.2, -5.8], [0, 55.9, -6.0], [0.9, 58.2, -5.8], [2.2, 58.7, -5.0]]
    ], 'ouro', {});
    gem('capuz', 'viseira_gema', [0, 59.6, -6.35], 0.55, 0.95, 0.35);
    [['direita', 1], ['esquerda', -1]].forEach(p => {
        const s = p[1];
        spike('capuz', 'viseira_chifre', [s * 2.4, 60.2, -4.6], [s * 5.4, 65.6, -1.8], 0.65, 'ouro', 5, [s * 0.9, -0.5, -0.6]);
        bone('lapela_' + p[0], 'manto', [s * 3.6, 49.4, -3.4]);
        sheet('lapela_' + p[0], 'lapela', [
            [[s * 4.9, 49.6, -2.4], [s * 2.2, 49.2, -4.4]],
            [[s * 5.0, 46.0, -4.2], [s * 2.6, 45.4, -5.4]],
            [[s * 4.8, 42.6, -4.5], [s * 3.0, 41.6, -5.2]]
        ], 'pano_claro', s > 0 ? {u0: 0.0, u1: 0.26, v0: 0.25, v1: 1} : {u0: 0.74, u1: 1, v0: 0.25, v1: 1});
    });

    // ------------------------------------------------------------------ shoulders, arms, wrists and fingers

    /** One dome of the pauldron: from its crown down to a flared rim, tilted off the shoulder. */
    function dome(boneName, name, c, rx, ry, rz, tilt, s, tileName, rimWidth) {
        const n = 14;
        const prof = [[1.0, 0.05], [0.92, 0.45], [0.66, 0.78], [0.30, 0.95], [0.02, 1.0], [-0.14, 1.14]];
        const co = Math.cos(tilt), si = Math.sin(tilt);
        const turn = p => {
            const x = p[0] - c[0], y = p[1] - c[1];
            return [c[0] + s * (s * x * co + y * si), c[1] - s * x * si + y * co, p[2]];
        };
        const rows = prof.map(q => ring([c[0], c[1] + q[0] * ry, c[2]], rx * q[1], rz * q[1], n, {square: 2.3}).map(turn));
        const centres = prof.map(q => turn([c[0], c[1] + q[0] * ry - 0.5, c[2]]));
        sheet(boneName, name, rows, tileName, {closed: true, outward: centres});
        const edge = rows[rows.length - 1];
        if (rimWidth > 0.2) {
            tube(boneName, name + '_aro', edge.concat([edge[0]]), t => rimWidth, 'ouro', 4);
        } else {
            const inner = s > 0 ? Math.round(n / 4) : Math.round(n * 3 / 4);
            const arc = [];
            for (let i = 3; i <= n - 3; i++) {
                arc.push(edge[(inner + i) % n]);
            }
            tube(boneName, name + '_aro', arc, t => rimWidth * (0.3 + Math.sin(t * Math.PI) * 0.7), 'ouro', 4);
        }
    }

    const UPPER = 8.0, FORE = 7.6, HAND = 1.18;
    const GRIP = {1: [0, 40.6, -8.4], '-1': [0, 37.4, -8.4]};
    const report = {};

    [['direito', 'direita', 1], ['esquerdo', 'esquerda', -1]].forEach(p => {
        const side = p[0], fem = p[1], s = p[2];
        const S = [s * 8.2, 46.6, 0];
        const E = [S[0], S[1] - UPPER, 0];
        const W = [S[0], E[1] - FORE, 0];

        // where the hand must be to close round the grip, and the elbow that gets it there
        const knuckles = new THREE.Vector3(-s, 0, -0.15).normalize();
        const hy = knuckles.clone().negate().toArray();
        const hz = [0, -1, 0];
        const hx = V.norm(V.cross(hy, hz));
        const target = V.add(GRIP[s], V.add(V.mul(hx, s * 1.25 * HAND), V.mul(hy, 1.95 * HAND)));
        const to = V.sub(target, S);
        const reach = Math.min(V.len(to), UPPER + FORE - 0.05);
        const u = V.norm(to);
        const along = (UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach);
        const off = Math.sqrt(Math.max(0, UPPER * UPPER - along * along));
        const pole = [s * 2, -0.4, 1.0];
        const out = V.norm(V.sub(pole, V.mul(u, V.dot(pole, u))));
        const side2 = V.norm(V.cross(u, out));
        let elbow = null, best = 1e9;
        for (let deg = -80; deg <= 80; deg += 4) {
            const bend = V.add(V.mul(out, Math.cos(deg * RAD)), V.mul(side2, Math.sin(deg * RAD)));
            const e = V.add(S, V.add(V.mul(u, along), V.mul(bend, off)));
            const strain = Math.acos(clamp(V.dot(V.norm(V.sub(target, e)), knuckles.toArray()), -1, 1))
                + (Math.abs(e[0]) < 8.6 ? (8.6 - Math.abs(e[0])) * 0.5 : 0) + Math.abs(deg) * RAD * 0.08;
            if (strain < best) {
                best = strain;
                elbow = e;
            }
        }
        const a = V.norm(V.sub(elbow, S));
        const f = V.norm(V.sub(target, elbow));
        const theta = Math.acos(clamp(V.dot(a, f), -1, 1));
        const y1 = V.mul(a, -1);
        const z1 = V.norm(V.sub(V.mul(a, Math.cos(theta)), f));
        const x1 = V.norm(V.cross(y1, z1));
        const q1 = basis(x1, y1, z1);
        const yf = V.mul(f, -1);
        const hxFlat = V.norm(V.sub(hx, V.mul(yf, V.dot(hx, yf))));
        const twist = clamp(Math.atan2(V.dot(V.cross(x1, hxFlat), yf), V.dot(x1, hxFlat)), -1.75, 1.75);
        const q2 = q1.clone().multiply(new THREE.Quaternion().setFromAxisAngle(new THREE.Vector3(1, 0, 0), theta))
            .multiply(new THREE.Quaternion().setFromAxisAngle(new THREE.Vector3(0, 1, 0), twist));
        const wristTurn = q2.clone().invert().multiply(basis(hx, hy, hz));
        report['braco_' + side] = {cotovelo: Math.round(theta * DEG), giro: Math.round(twist * DEG),
            pulso: Math.round(2 * Math.acos(Math.min(1, Math.abs(wristTurn.w))) * DEG)};

        const o = 'ombro_' + side, um = 'braco_' + side, fo = 'antebraco_' + side, tw = 'giro_antebraco_' + side, hand = 'mao_' + fem;
        bone(o, 'tronco', [s * 5.5, 47.5, 0]);
        bone('ombreira_' + fem, o, S);
        bone(um, o, S, degrees(q1));
        bone(fo, um, E, [Math.round(theta * DEG * 100) / 100, 0, 0]);
        bone(tw, fo, E, [0, Math.round(twist * DEG * 100) / 100, 0]);
        bone(hand, tw, W, degrees(wristTurn));

        // pauldron
        const pa = 'ombreira_' + fem;
        dome(pa, 'ombreira_baixo', [s * 11.4, 44.0, 0], 4.1, 2.9, 4.3, 0.80, s, 'placa_lisa', 0.12);
        dome(pa, 'ombreira_meio', [s * 10.3, 46.4, 0], 4.9, 3.4, 5.0, 0.60, s, 'placa_lisa', 0.14);
        dome(pa, 'ombreira_topo', [s * 8.9, 48.8, -0.1], 5.5, 4.0, 5.3, 0.36, s, 'placa', 0.32);
        spike(pa, 'chifre_grande', [s * 10.4, 51.4, 0.2], [s * 19.6, 61.8, 1.4], 1.7, 'placa_lisa', 6, [s * 1.8, -2.2, 0]);
        gem(pa, 'ombreira_gema', [s * 10.2, 49.6, -5.1], 0.75, 1.05, 0.45);

        // upper arm
        const x = S[0];
        ball(um, 'junta_ombro', S, 2.2, 'malha', 10);
        loft(um, 'braco_malha', [[S[1], 1.9, 1.9, x, 0], [E[1], 1.45, 1.45, x, 0]], 'malha', 8);
        loft(um, 'braco_placa', [[S[1] - 1.8, 1.8, 1.8, x, 0], [S[1] - 2.3, 2.25, 2.25, x, 0], [E[1] + 1.8, 1.95, 1.95, x, 0], [E[1] + 1.3, 1.5, 1.5, x, 0]], 'placa_lisa', 8);

        // elbow: the cop rides on the forearm, its barb points back
        ball(fo, 'junta_cotovelo', E, 1.75, 'aco', 10);
        loft(fo, 'cotoveleira', [[E[1] + 1.0, 1.6, 1.6, x, 0.15], [E[1], 2.15, 2.25, x, 0.35], [E[1] - 0.9, 1.65, 1.65, x, 0.15]], 'placa_lisa', 8);
        spike(fo, 'cotovelo_espinho', [x, E[1], 1.6], [x + s * 1.6, E[1] + 2.6, 6.0], 0.95, 'ouro', 5, [s * 0.2, -0.3, 0.9]);

        // the vambrace: straight, faceted and rigid, ending in a flared cuff over the wrist
        loft(tw, 'bracal', [[E[1] - 0.7, 1.7, 1.7, x, 0], [E[1] - 2.3, 2.1, 2.1, x, 0], [E[1] - 5.0, 1.65, 1.65, x, 0], [E[1] - 6.0, 1.35, 1.35, x, 0]], 'braco', 8);
        loft(tw, 'punho', [[E[1] - 5.8, 1.35, 1.35, x, 0], [W[1] + 0.35, 1.75, 1.7, x, 0], [W[1] + 0.15, 1.15, 1.15, x, 0]], 'placa_lisa', 8, {v0: 0.55, v1: 1});
        hoop(tw, 'punho_aro', [x, W[1] + 0.35, 0], 1.75, 1.7, 0.2, 'ouro', 8);
        hoop(tw, 'bracal_aro', [x, E[1] - 2.3, 0], 2.12, 2.12, 0.15, 'ouro', 8);
        sheet(tw, 'bracal_aba', [
            [[x + s * 1.7, E[1] - 0.8, -1.0], [x + s * 1.9, E[1] - 3.2, -1.1], [x + s * 1.4, E[1] - 5.8, -0.6]],
            [[x + s * 4.0, E[1] + 1.6, 1.0], [x + s * 3.4, E[1] - 2.0, 1.2], [x + s * 1.7, E[1] - 5.2, 0.9]]
        ], 'placa', {v0: 0.15, v1: 1});
        const hang = m => new THREE.Vector3(...m).applyMatrix4(world(tw)).toArray();
        const rag = hang([x, E[1] - 3.2, 1.6]);
        const move = upright('manga_' + fem, tw, rag);
        const at = (dx, dy, dz) => V.add(V.add(rag, [dx, dy, dz]), move);
        sheet('manga_' + fem, 'manga', [
            [at(s * 2.6, 0, 1.6), at(s * 0.4, -0.4, 0.2), at(-s * 2.2, -0.2, -0.8)],
            [at(s * 3.4, -8.5, 2.8), at(s * 0.8, -10.0, 1.4), at(-s * 2.0, -6.0, 0.2)],
            [at(s * 3.8, -17.0, 4.0), at(s * 1.0, -18.0, 2.4), at(-s * 1.8, -11.0, 0.8)]
        ], s > 0 ? 'pano_escuro0' : 'pano_escuro1', {});

        // the hand, bound hanging: the palm looks at the body (-s on x), the index finger to the front
        const wx = W[0], wy = W[1];
        const px = d => wx + s * d;
        ball(hand, 'junta_pulso', W, 0.85, 'aco', 8);
        slab(hand, 'palma', [
            [wy + 0.3, px(-0.62), px(0.66), -0.92, 0.92, 0.3],
            [wy - 0.35, px(-0.5), px(0.56), -0.85, 0.85, 0.25],
            [wy - 1.1, px(-0.55), px(0.62), -1.2, 1.2, 0.25],
            [wy - 2.45, px(-0.45), px(0.52), -1.27, 1.27, 0.2]
        ], 'aco', {v0: 0.05, v1: 0.8});
        slab(hand, 'dorso', [
            [wy - 0.35, px(0.45), px(0.72), -0.65, 0.65, 0.12],
            [wy - 1.2, px(0.55), px(0.95), -1.05, 1.05, 0.18],
            [wy - 2.15, px(0.45), px(0.72), -1.1, 1.1, 0.12]
        ], 'placa_lisa', {v0: 0.55, v1: 1});
        gem(hand, 'mao_gema', [px(0.98), wy - 1.15, 0], 0.2, 0.42, 0.3);
        [['indicador', -0.93, 1.0, 0], ['medio', -0.31, 1.07, 3], ['anelar', 0.31, 1.0, 5], ['minimo', 0.93, 0.85, 8]].forEach(fg => {
            const z = fg[1], size = fg[2];
            const curls = [55 + (s > 0 ? fg[3] : -fg[3] * 0.4), 65, 58];
            const lengths = [1.5 * size, 1.15 * size, 0.95 * size];
            let y = wy - 2.45;
            let parent = hand;
            for (let k = 0; k < 3; k++) {
                const name = fg[0] + '_' + (k + 1) + '_' + fem;
                bone(name, parent, [wx, y, z], [0, 0, -s * curls[k]]);
                const len = lengths[k];
                const t = 0.31 - k * 0.04, w = 0.27 - k * 0.025;
                ball(name, 'no', [wx, y, z], t * 0.82, 'malha', 6);
                if (k < 2) {
                    slab(name, 'falange', [
                        [y - 0.08, px(-t * 0.8), px(t * 0.95), z - w, z + w, 0.1],
                        [y - len * 0.35, px(-t), px(t * 1.15), z - w * 1.05, z + w * 1.05, 0.11],
                        [y - len + 0.1, px(-t * 0.75), px(t * 0.75), z - w * 0.82, z + w * 0.82, 0.09]
                    ], 'aco', {v0: 0, v1: 1});
                    // the lame over the joint, on the back of the finger, with its stud
                    slab(name, 'lamina_dedo', [
                        [y + 0.12, px(t * 0.45), px(t * 1.15), z - w * 0.9, z + w * 0.9, 0.08],
                        [y - len * 0.42, px(t * 0.85), px(t * 1.42), z - w * 0.98, z + w * 0.98, 0.1],
                        [y - len * 0.62, px(t * 0.8), px(t * 1.12), z - w * 0.6, z + w * 0.6, 0.06]
                    ], 'placa_lisa', {v0: 0.7, v1: 1});
                } else {
                    slab(name, 'falange_ponta', [
                        [y - 0.08, px(-t * 0.85), px(t), z - w, z + w, 0.09],
                        [y - len * 0.55, px(-t * 0.6), px(t * 0.85), z - w * 0.75, z + w * 0.75, 0.08],
                        [y - len * 0.8, px(-t * 0.4), px(t * 0.4), z - w * 0.45, z + w * 0.45, 0.05]
                    ], 'aco', {v0: 0, v1: 0.8});
                    spike(name, 'garra_dedo', [wx, y - len * 0.7, z], [px(-0.2), y - len * 1.18, z], 0.17, 'ouro', 4);
                }
                if (k === 0) {
                    spike(hand, 'no_dos_dedos', [px(0.45), y + 0.15, z], [px(1.0), y - 0.25, z], 0.24, 'ouro', 4);
                }
                parent = name;
                y -= len;
            }
        });
        // the thumb, from the front edge of the palm near the wrist
        const th = [px(-0.35), wy - 0.75, -1.3];
        const t1 = 'polegar_1_' + fem, t2 = 'polegar_2_' + fem;
        bone(t1, hand, th, [0, 0, -s * 76]);
        bone(t2, t1, [th[0], th[1] - 1.35, th[2]], [0, 0, s * 46]);
        ball(t1, 'no', th, 0.42, 'malha', 6);
        slab(t1, 'falange', [[th[1] - 0.05, th[0] - 0.36, th[0] + 0.36, th[2] - 0.34, th[2] + 0.34, 0.12],
            [th[1] - 0.5, th[0] - 0.42, th[0] + 0.42, th[2] - 0.38, th[2] + 0.38, 0.14],
            [th[1] - 1.25, th[0] - 0.28, th[0] + 0.28, th[2] - 0.28, th[2] + 0.28, 0.1]], 'aco');
        ball(t2, 'no', [th[0], th[1] - 1.35, th[2]], 0.27, 'malha', 6);
        slab(t2, 'falange_ponta', [[th[1] - 1.42, th[0] - 0.28, th[0] + 0.28, th[2] - 0.28, th[2] + 0.28, 0.09],
            [th[1] - 2.05, th[0] - 0.2, th[0] + 0.2, th[2] - 0.2, th[2] + 0.2, 0.07]], 'aco', {v1: 0.8});
        spike(t2, 'garra_dedo', [th[0], th[1] - 1.95, th[2]], [th[0] - s * 0.2, th[1] - 2.55, th[2]], 0.15, 'ouro', 4);
        // the whole hand grows round the wrist: joints and plates alike
        const grow = q => V.add(W, V.mul(V.sub(q, W), HAND));
        Object.keys(rig).filter(n => n === hand || (n.endsWith('_' + fem) && /^(indicador|medio|anelar|minimo|polegar)_/.test(n))).forEach(n => {
            rig[n].pivot = grow(rig[n].pivot);
            groups[n].origin = rig[n].pivot.slice();
            groups[n].children.filter(c => c instanceof Mesh).forEach(m => {
                for (const k in m.vertices) {
                    m.vertices[k] = grow(m.vertices[k]);
                }
            });
        });
    });

    // ------------------------------------------------------------------ the greatsword, in the right hand

    (function () {
        const move = upright('espada', 'mao_direita', GRIP[1]);
        const m = p => V.add(p, move);
        const mt = list => list.map(m);
        const lathe = (name, list, tileName) => loft('espada', name,
            list.map(r => [r[0] + move[1], r[1], r[2], move[0], -8.4 + move[2]]), tileName, 8);
        tube('espada', 'cabo', mt([[0, 42.4, -8.4], [0, 39.6, -8.4], [0, 36.0, -8.4]]), t => 0.68, 'couro', 8);
        lathe('pomo', [[45.8, 0.1, 0.1], [44.8, 0.8, 0.8], [43.6, 1.35, 1.1], [42.7, 0.95, 0.9], [42.2, 0.8, 0.8]], 'ouro');
        gem('espada', 'pomo_gema', m([0, 43.7, -9.5]), 0.55, 0.8, 0.4);
        lathe('guarda_centro', [[36.4, 0.9, 0.9], [35.2, 1.9, 1.25], [33.4, 1.5, 1.05], [32.0, 0.7, 0.55]], 'ouro');
        gem('espada', 'guarda_gema', m([0, 34.6, -9.6]), 0.9, 1.3, 0.55);
        [-1, 1].forEach(s => {
            tube('espada', 'guarda', mt(spline([[s * 1.0, 34.8, -8.4], [s * 3.8, 33.6, -8.4], [s * 6.8, 34.2, -8.4], [s * 8.4, 36.4, -8.4], [s * 7.2, 37.8, -8.4], [s * 5.9, 36.9, -8.4], [s * 6.4, 35.8, -8.4]], 24)),
                t => lerp(0.75, 0.2, t), 'ouro', 6, {flat: 0.75});
            tube('espada', 'guarda_voluta', mt(spline([[s * 2.4, 33.8, -8.4], [s * 4.2, 31.6, -8.4], [s * 6.0, 31.4, -8.4], [s * 6.6, 32.8, -8.4], [s * 5.4, 33.4, -8.4]], 16)),
                t => lerp(0.5, 0.14, t), 'ouro', 5, {flat: 0.75});
            spike('espada', 'guarda_ponta', m([s * 6.8, 34.0, -8.4]), m([s * 10.6, 31.6, -8.4]), 0.5, 'ouro', 4, [0, -0.4, 0]);
        });
        const BLADE = [[32.6, 1.8, 0.6], [30.5, 2.5, 0.6], [22.0, 2.35, 0.55], [12.0, 2.1, 0.5], [6.0, 2.3, 0.45], [3.4, 1.75, 0.35], [-0.6, 0.02, 0.02]];
        sheet('espada', 'lamina', BLADE.map(b => mt([[0, b[0], -8.4 + b[2]], [-b[1], b[0], -8.4], [0, b[0], -8.4 - b[2]], [b[1], b[0], -8.4]])),
            'lamina', {closed: true, outward: BLADE.map(b => m([0, b[0], -8.4]))});
    })();

    // ------------------------------------------------------------------ legs and feet: it floats, the left knee drawn up

    [['direita', 1, [10, 0, 4], -20, -54, -8], ['esquerda', -1, [30, 0, -8], -58, -32, -14]].forEach(p => {
        const side = p[0], s = p[1];
        const H = [s * 2.8, 33.0, 0], K = [s * 2.8, 20.5, 0], A = [s * 2.8, 9.5, 0];
        const B = [A[0], A[1] - 1.1, -2.7], T = [A[0], A[1] - 1.5, -5.6];
        const thigh = 'perna_' + side, shin = 'canela_' + side, foot = 'pe_' + side, toe = 'ponta_pe_' + side;
        bone(thigh, 'quadril', H, p[2]);
        bone(shin, thigh, K, [p[3], 0, 0]);
        bone(foot, shin, A, [p[4], 0, 0]);
        bone(toe, foot, B, [p[5], 0, 0]);
        const x = H[0];
        ball(thigh, 'junta_quadril', H, 2.5, 'malha', 10);
        loft(thigh, 'coxa', [[H[1], 2.4, 2.4, x, 0], [K[1], 1.65, 1.65, x, 0]], 'malha', 8);
        loft(thigh, 'coxote', [[H[1] - 2.2, 2.3, 2.3, x, 0], [H[1] - 4.5, 2.75, 2.75, x, -0.1, {keel: 0.5}], [K[1] + 3.2, 2.35, 2.35, x, 0, {keel: 0.4}], [K[1] + 1.4, 1.75, 1.75, x, 0]], 'braco', 10);
        ball(shin, 'junta_joelho', K, 1.85, 'aco', 10);
        loft(shin, 'joelheira', [[K[1] + 1.9, 1.4, 1.4, x, -0.5], [K[1] + 0.3, 2.35, 2.45, x, -0.7, {keel: 0.9}], [K[1] - 1.5, 1.6, 1.6, x, -0.3]], 'placa_lisa', 10);
        spike(shin, 'joelho_espinho', [x, K[1] + 0.8, -2.8], [x + s * 0.8, K[1] + 5.0, -4.4], 0.75, 'ouro', 5, [0, -0.7, -0.5]);
        [-1, 1].forEach(w => spike(shin, 'joelho_asa', [x + w * 1.9, K[1], -0.8], [x + w * 3.8, K[1] + 2.6, 0.4], 0.55, 'ouro', 4));
        loft(shin, 'greva', [[K[1] - 1.0, 1.7, 1.7, x, 0], [K[1] - 3.6, 2.2, 2.3, x, 0.1, {keel: 0.6}], [A[1] + 3.4, 1.55, 1.55, x, 0, {keel: 0.4}], [A[1] + 0.9, 1.15, 1.15, x, 0]], 'braco', 10);
        loft(shin, 'tornozeleira', [[A[1] + 1.2, 1.3, 1.3, x, 0], [A[1] + 0.1, 1.75, 1.75, x, 0], [A[1] - 0.2, 1.2, 1.2, x, 0]], 'ouro', 8);
        ball(foot, 'junta_tornozelo', A, 1.15, 'aco', 8);
        tube(foot, 'sapato', [[x, A[1] + 0.1, 1.3], [x, A[1] - 0.55, 0.3], [x, A[1] - 0.95, -1.2], B], t => [0.75, 1.35, 1.2, 0.95][Math.round(t * 3)], 'placa_lisa', 8, {flat: 0.85});
        spike(foot, 'esporao', [x, A[1] - 0.2, 1.2], [x, A[1] + 1.4, 3.8], 0.5, 'ouro', 4);
        ball(toe, 'junta_ponta', B, 0.8, 'aco', 6);
        tube(toe, 'bico', spline([B, V.mix(B, T, 0.5), T], 6), t => lerp(0.95, 0.04, t), 'placa_lisa', 8, {flat: 0.8});
        hoop(toe, 'bico_aro', [B[0], B[1], B[2] - 0.5], 0.9, 0.35, 0.12, 'ouro', 8);
    });

    // ------------------------------------------------------------------ cloth: every hanging strip bends in three places

    /** Three bones, one below the other, each pivoting where its length of cloth starts. */
    function chain(prefix, parent, pivots) {
        const names = [];
        pivots.forEach((pv, i) => {
            const name = prefix + '_' + (i + 1);
            bone(name, i === 0 ? parent : names[i - 1], pv);
            names.push(name);
        });
        return names;
    }

    /** A hanging strip of cloth: points down its middle, widths, and the way it spreads; split over the chain. */
    function strip(bones, name, path, widths, across, tileName, opts) {
        const mid = spline(path, 9);
        const rows = mid.map((p, i) => {
            const t = i / (mid.length - 1) * (widths.length - 1);
            const k = Math.min(widths.length - 2, Math.floor(t));
            const w = lerp(widths[k], widths[k + 1], t - k) / 2;
            const a = V.norm(across);
            const bow = V.norm(V.cross(a, [0, -1, 0]));
            return [V.add(p, V.mul(a, -w)), V.add(p, V.mul(bow, w * 0.14)), V.add(p, V.mul(a, w))];
        });
        const o = opts || {};
        const v0 = o.v0 === undefined ? 0 : o.v0, v1 = o.v1 === undefined ? 1 : o.v1;
        for (let k = 0; k < 3; k++) {
            sheet(bones[k], name, rows.slice(k * 3, k * 3 + 4), tileName,
                Object.assign({}, o, {v0: lerp(v0, v1, k / 3), v1: lerp(v0, v1, (k + 1) / 3)}));
        }
    }

    bone('saia', 'quadril', [0, 33.5, 0]);
    const tabard = chain('tabardo', 'saia', [[0, 33.6, -4.2], [0.2, 25, -4.6], [0.5, 15, -3.2]]);
    strip(tabard, 'tabardo', [[0, 33.6, -4.2], [0.2, 25, -4.6], [0.5, 15, -3.2], [1.1, 5.5, -1.4]], [5.2, 5.8, 6.6, 7.4], [1, 0, 0], 'pano_claro');
    [['direita', 1], ['esquerda', -1]].forEach(p => {
        const side = p[0], s = p[1];
        const path = s > 0 ? [[4.2, 33.4, -3.0], [6.4, 25, -3.0], [8.0, 15.5, -1.0], [8.8, 7.5, 1.4]]
            : [[-5.6, 33.4, -1.8], [-8.4, 25, -0.8], [-10.0, 15.5, 0.2], [-10.6, 10.5, 1.8]];
        strip(chain('aba_' + side, 'saia', path.slice(0, 3)), 'aba_clara', path, [3.4, 4.2, 4.8, 5.2], [1, 0, s * 0.45], 'pano_claro',
            s > 0 ? {u0: 0.08, u1: 0.92} : {u0: 0.92, u1: 0.08});
        const tas = 'escarcela_' + side;
        bone(tas, 'quadril', [s * 4.4, 34.2, -0.5]);
        [[34.2, 4.6, 3.6, 0], [31.0, 5.6, 4.4, 0.5], [27.8, 6.4, 5.0, 1.0]].forEach((t, i) => {
            sheet(tas, 'escarcela', [
                [[s * (t[1] - 1.6), t[0], -3.9 - t[3] * 0.5], [s * (t[1] + 0.6), t[0] - 0.2, -2.2], [s * (t[1] + 0.8), t[0] - 0.4, 1.6]],
                [[s * (t[2] - 0.6), t[0] - 5.6, -4.9 - t[3] * 0.6], [s * (t[2] + 3.4), t[0] - 4.6, -2.8 - t[3] * 0.2], [s * (t[2] + 3.0), t[0] - 4.0, 2.4]]
            ], 'placa', {u0: 0.1 * i, u1: 0.1 * i + 0.6});
        });
        spike(tas, 'escarcela_espinho', [s * 7.0, 30.0, -0.4], [s * 11.6, 27.0, 0.4], 0.7, 'ouro', 4, [s * 0.5, 0.2, 0]);
    });
    // the dark rags round the sides and back, in seven sectors
    const SECTORS = [['saia_direita_frente', 76], ['saia_direita', 108], ['saia_tras_direita', 145], ['saia_tras', 180],
        ['saia_tras_esquerda', 215], ['saia_esquerda', 252], ['saia_esquerda_frente', 284]];
    const sectorBones = SECTORS.map(sec => {
        const a = sec[1] * Math.PI / 180, sx = Math.sin(a), sz = -Math.cos(a);
        return chain(sec[0], 'saia', [[sx * 4.8, 34, sz * 3.6], [sx * 8.4, 25, sz * 4.8], [sx * 12.0, 15, sz * 5.4 + 0.6]]);
    });
    const sectorOf = deg => {
        let best = 0;
        SECTORS.forEach((sec, i) => {
            if (Math.abs(sec[1] - deg) < Math.abs(SECTORS[best][1] - deg)) {
                best = i;
            }
        });
        return best;
    };
    for (let i = 0; i < 15; i++) {
        const deg = lerp(62, 298, i / 14);
        const a = deg * Math.PI / 180;
        const sx = Math.sin(a), sz = -Math.cos(a);
        [0, 1].forEach(layer => {
            if (layer === 1 && i % 2 === 0) {
                return;
            }
            const out = layer * 1.1;
            const end = between(0.2, 9) + layer * 8;
            const swing = between(-1.4, 1.4);
            strip(sectorBones[sectorOf(deg)], 'farrapo', [
                [sx * (4.5 + out), 34.0 - layer, sz * (3.4 + out)],
                [sx * (8.2 + out) + swing * 0.3, 25, sz * (4.6 + out)],
                [sx * (11.8 + out) + swing, 14 + layer * 4, sz * (4.9 + out) + 0.6],
                [sx * (11.4 + out * 2) - swing, end, sz * (4.4 + out) + 1.4]
            ], [3.4, 5.4, 6.8, 5.2], [Math.cos(a), 0, Math.sin(a)], 'pano_escuro' + ((i + layer) % 3));
        });
    }
    // black feathers falling out of the bottom of the robe
    for (let i = 0; i < 22; i++) {
        const x = between(-9.5, 9.5);
        const z = between(0.5, 4.6);
        const top = between(15, 27);
        const bottom = Math.max(-2.5, top - between(13, 24));
        const sector = sectorBones[x > 3 ? 2 : x < -3 ? 4 : 3];
        const owner = sector[top > 20 ? 1 : 2];
        const path = [[x * 0.7, top, z * 0.7], [x, (top + bottom) / 2, z], [x * 1.12 + between(-1, 1), bottom, z + between(0, 1.2)]];
        const mid = spline(path, 6);
        const across = V.norm([1, 0, between(-0.3, 0.3)]);
        sheet(owner, 'pena_solta', mid.map((p, k) => {
            const w = [0.8, 1.35, 1.6, 1.6, 1.4, 1.15, 0.9][k];
            return [V.add(p, V.mul(across, -w)), p, V.add(p, V.mul(across, w))];
        }), i % 3 === 0 ? 'pena_longa1' : 'pena_negra', {});
    }
    // the cape from the shoulders, in three falls
    const capes = {
        direita: chain('capa_direita', 'tronco', [[3.4, 47.3, 3.6], [4.8, 36, 4.8], [6.2, 22, 5.6]]),
        meio: chain('capa_meio', 'tronco', [[0, 47.5, 3.8], [0, 36, 4.8], [0, 22, 5.6]]),
        esquerda: chain('capa_esquerda', 'tronco', [[-3.4, 47.3, 3.6], [-4.8, 36, 4.8], [-6.2, 22, 5.6]])
    };
    for (let i = -2; i <= 2; i++) {
        strip(i > 0 ? capes.direita : i < 0 ? capes.esquerda : capes.meio, 'capa',
            [[i * 2.3, 47.5, 3.8 + Math.abs(i) * -0.15], [i * 3.2, 36, 4.8], [i * 4.1, 20, 5.6 + (i % 2) * 0.4], [i * 4.8 + between(-1, 1), between(4, 10), 6.4]],
            [2.8, 3.8, 5.2, 4.6], [1, 0, 0], 'pano_escuro' + ((i + 5) % 3));
    }

    // ------------------------------------------------------------------ the wings: five joints each, the long feathers loose

    const WING = [[3.4, 45.5, 3.8], [8.5, 62, 7.4], [15, 77, 9.4], [22, 82.5, 7.4], [28.5, 73, 1.6], [30.5, 58, -5.4]];
    const arm = spline(WING, 60);

    /** A feather from its root toward a point, bowed along z; the tile runs root to tip. */
    function plume(boneName, name, root, tip, width, tileName, bow) {
        const dir = V.sub(tip, root);
        const side = V.norm([-dir[1], dir[0], 0]);
        const rows = [];
        const n = 5;
        for (let i = 0; i <= n; i++) {
            const t = i / n;
            const p = V.add(V.mix(root, tip, t), V.add(V.mul(side, Math.sin(t * Math.PI) * bow[0]), [0, 0, Math.sin(t * Math.PI) * bow[1]]));
            const w = width / 2 * (0.75 + Math.sin(Math.min(1, t * 1.15) * Math.PI) * 0.25);
            rows.push([V.add(p, V.mul(side, -w)), V.add(p, [0, 0, -0.32]), V.add(p, V.mul(side, w))]);
        }
        sheet(boneName, name, rows, tileName, {});
    }

    const loose = {direita: [], esquerda: []};

    [['direita', 1], ['esquerda', -1]].forEach(pair => {
        const side = pair[0], s = pair[1];
        const flip = p => [p[0] * s, p[1], p[2]];
        const SEG = [[0, ''], [12, '_braco'], [26, '_antebraco'], [40, '_mao'], [50, '_ponta']];
        const names = SEG.map(g => 'asa_' + side + g[1]);
        SEG.forEach((g, i) => bone(names[i], i === 0 ? 'tronco' : names[i - 1], flip(arm[g[0]])));
        const feathers = names.map((n, i) => {
            const name = 'penas_' + side + SEG[i][1];
            bone(name, n, flip(arm[SEG[i][0]]));
            return name;
        });
        const segment = t => {
            const i = Math.round(clamp(t, 0, 1) * 60);
            let k = 0;
            SEG.forEach((g, n) => {
                if (i >= g[0]) {
                    k = n;
                }
            });
            return k;
        };
        const boneAt = t => names[segment(t)];
        const at = t => arm[Math.round(clamp(t, 0, 1) * 60)];
        SEG.forEach((g, i) => {
            const from = g[0], to = i === SEG.length - 1 ? 60 : SEG[i + 1][0];
            tube(names[i], 'osso', arm.slice(from, to + 1).map(flip), t => lerp(1.9, 0.55, (from + t * (to - from)) / 60), 'osso_asa', 7);
            const r = lerp(1.9, 0.55, from / 60) + 0.2;
            ball(names[i], 'junta_asa', flip(arm[from]), r, 'aco', 8);
        });

        function row(n, t0, t1, length, angle, width, dz, drop, tiles2, jitter, owner) {
            for (let i = 0; i < n; i++) {
                const f = i / (n - 1);
                const t = lerp(t0, t1, f);
                const base = at(t);
                const len = length(f) * between(1 - jitter, 1 + jitter);
                const ang = (angle(f) + between(-3, 3)) * Math.PI / 180;
                const root = [base[0], base[1] - drop, base[2] + dz + i * 0.045];
                const tip = [root[0] + Math.sin(ang) * len, Math.max(-1.5, root[1] - Math.cos(ang) * len), root[2] + between(0.2, 0.6) - f * f * len * 0.14];
                plume(owner(t, flip(root)), 'pena', flip(root), flip(tip), width * between(0.9, 1.12), tiles2[i % tiles2.length],
                    [s * between(0.3, 1.5) * (f - 0.4), between(0.2, 1.1)]);
            }
        }

        const grouped = t => feathers[segment(t)];
        const single = (t, root) => {
            if (t < 0.6) {
                return grouped(t);
            }
            const name = 'remige_' + side + '_' + (loose[side].length + 1);
            bone(name, boneAt(t), root);
            loose[side].push(name);
            return name;
        };

        row(19, 0.20, 1.0, f => 30 + Math.sin(f * Math.PI * 0.82) * 36 - f * 4, f => lerp(-4, 21, f * f), 5.6, 3.4, 1.6,
            ['pena_longa0', 'pena_longa1'], 0.09, single);
        row(8, 0.02, 0.30, f => 30 + f * 8, f => lerp(14, -3, f), 5.2, 4.4, 1.0, ['pena_longa1', 'pena_negra'], 0.12, grouped);
        row(20, 0.07, 0.98, f => 17 + Math.sin(f * Math.PI * 0.9) * 15, f => lerp(2, 26, f * f), 4.8, 1.9, 0.8,
            ['pena_media0', 'pena_media1'], 0.12, grouped);
        row(21, 0.03, 0.97, f => 9.5 + Math.sin(f * Math.PI) * 7, f => lerp(8, 36, f), 4.0, 0.5, 0.1,
            ['pena_clara0', 'pena_clara1'], 0.15, boneAt);
        // the leading edge: two overlapping courses of small feathers lying across the bone, in front of it
        [[34, 1.9, 6.2, 3.4, 0.55, ['pena_pequena', 'pena_clara0']], [30, 0.4, 7.6, 3.6, 0.0, ['pena_clara1', 'pena_pequena']]].forEach((c, course) => {
            for (let i = 0; i < c[0]; i++) {
                const t = lerp(0.0, 0.97, i / (c[0] - 1));
                const base = at(t);
                const alongBone = V.norm(V.sub(at(t + 0.03), at(t - 0.03)));
                const over = [-alongBone[1], alongBone[0], 0];
                const radius = lerp(1.9, 0.55, t);
                const root = V.add(V.add(base, V.mul(over, c[1] * (0.5 + radius * 0.4))), [0, 0, -radius - 0.35 - course * 0.25 - i * 0.012]);
                const dir = V.norm(V.add(V.mul(over, -0.75), V.mul(alongBone, 0.66)));
                const len = c[2] * between(0.82, 1.18) * (1 - t * 0.25);
                const tip = V.add(root, V.add(V.mul(dir, len), [0, 0, c[4]]));
                plume(boneAt(t), 'pena_borda', flip(root), flip(tip), c[3], c[5][i % 2], [s * between(-0.4, 0.4), -0.35]);
            }
        });
        for (let i = 0; i < 26; i++) {
            const t = lerp(0.0, 0.97, i / 25);
            const base = at(t);
            const alongBone = V.norm(V.sub(at(t + 0.03), at(t - 0.03)));
            const over = [-alongBone[1], alongBone[0], 0];
            const radius = lerp(1.9, 0.55, t);
            const root = V.add(V.add(base, V.mul(over, 0.7 + radius * 0.6)), [0, 0, radius + 0.4 + i * 0.014]);
            const dir = V.norm(V.add(V.mul(over, -0.8), V.mul(alongBone, 0.5)));
            const len = 11.5 * between(0.85, 1.15) * (1 - t * 0.3);
            const tip = V.add(root, V.add(V.mul(dir, len), [0, 0, 3.0 - t]));
            plume(boneAt(t), 'pena_dorso', flip(root), flip(tip), 4.6, i % 2 === 0 ? 'pena_media0' : 'pena_media1', [s * between(-0.4, 0.4), 0.5]);
        }
        for (let i = 0; i < 7; i++) {
            const t = lerp(0.26, 0.76, i / 6);
            const base = at(t);
            const len = 5 + Math.sin(i / 6 * Math.PI) * 6.5;
            const ang = lerp(2, 64, i / 6) * Math.PI / 180;
            const root = [base[0], base[1] - 0.4, base[2] + 0.9 + i * 0.05];
            const tip = [root[0] + Math.sin(ang) * len, root[1] + Math.cos(ang) * len, root[2] + 0.6];
            plume(boneAt(t), 'crista', flip(root), flip(tip), 2.9, i % 2 === 0 ? 'pena_media1' : 'pena_longa0', [-s * 1.1, 0.5]);
        }
        const wrist = at(0.6);
        spike(boneAt(0.6), 'garra', flip([wrist[0], wrist[1] + 0.3, wrist[2] - 0.6]), flip([wrist[0] - 1.4, wrist[1] + 7.5, wrist[2] - 2.4]), 1.1, 'ouro', 5, [s * 1.6, 0, 0]);
    });

    // ------------------------------------------------------------------ the halo: a broken ring with blades of light

    function arcPoints(r, from, to) {
        const out = [];
        for (let i = 0; i <= 20; i++) {
            const a = lerp(from, to, i / 20) * Math.PI / 180;
            out.push([Math.sin(a) * r, 56.5 + Math.cos(a) * r, 1.6]);
        }
        return out;
    }

    bone('aureola', 'tronco', [0, 56.5, 1.6]);
    ['aureola_topo', 'aureola_direita', 'aureola_esquerda', 'aureola_interna'].forEach(n => bone(n, 'aureola', [0, 56.5, 1.6]));
    [['aureola_esquerda', -128, -46], ['aureola_topo', -38, 38], ['aureola_direita', 46, 128]].forEach(p => {
        tube(p[0], 'aro', arcPoints(13.4, p[1], p[2]), t => 0.16 + Math.sin(t * Math.PI) * 0.42, 'halo', 5);
    });
    tube('aureola_interna', 'aro_interno', arcPoints(10.8, -112, 112), t => 0.09 + Math.sin(t * Math.PI) * 0.14, 'halo', 4);
    for (let i = -5; i <= 5; i++) {
        const a = i * 22.5 * Math.PI / 180;
        const long = i === 0 ? 11.5 : Math.abs(i) % 2 === 0 ? 7.2 : 3.6;
        spike(i < -1 ? 'aureola_esquerda' : i > 1 ? 'aureola_direita' : 'aureola_topo', 'raio', [Math.sin(a) * 13.5, 56.5 + Math.cos(a) * 13.5, 1.6],
            [Math.sin(a) * (13.5 + long), 56.5 + Math.cos(a) * (13.5 + long), 1.6], 0.55, 'halo', 4);
    }

    Canvas.updateAll();

    // ------------------------------------------------------------------ animations

    /** How a keyframe's numbers move the shown bone in this Blockbench (some formats mirror axes). */
    function keySigns() {
        const probe = new Animation({name: 'sonda', length: 1, loop: 'hold', snapping: 20}).add(false);
        const g = groups.anjo;
        Modes.options.animate.select();
        probe.select();
        const ba = probe.getBoneAnimator(g);
        ba.createKeyframe({x: 10, y: 10, z: 10}, 0, 'rotation', false, false);
        ba.createKeyframe({x: 1, y: 1, z: 1}, 0, 'position', false, false);
        probe.playing = true;
        Timeline.setTime(0);
        Animator.preview();
        const rot = [g.mesh.rotation.x, g.mesh.rotation.y, g.mesh.rotation.z].map(v => Math.sign(v) || 1);
        const pos = [g.mesh.position.x, g.mesh.position.y, g.mesh.position.z].map(v => Math.sign(v) || 1);
        probe.playing = false;
        probe.remove(false);
        return {rotation: rot, position: pos};
    }

    const signs = keySigns();

    function animation(name, length, loop, step, pose) {
        const anim = new Animation({name: name, length: length, loop: loop, snapping: 20}).add(false);
        anim.select();
        const tracks = {};
        const count = Math.round(length / step);
        for (let i = 0; i <= count; i++) {
            const t = i * step;
            pose(t, (boneName, channel, v) => {
                const key = boneName + '|' + channel;
                (tracks[key] = tracks[key] || []).push([t, v]);
            });
        }
        for (const key in tracks) {
            const [boneName, channel] = key.split('|');
            if (!groups[boneName]) {
                throw new Error('no bone ' + boneName);
            }
            if (tracks[key].every(k => k[1].every(v => Math.abs(v) < 0.001))) {
                continue;
            }
            const ba = anim.getBoneAnimator(groups[boneName]);
            tracks[key].forEach(k => {
                const v = k[1].map((n, a) => Math.round(n * signs[channel][a] * 1000) / 1000);
                const kf = ba.createKeyframe({x: v[0], y: v[1], z: v[2]}, k[0], channel, false, false);
                kf.interpolation = 'catmullrom';
            });
        }
        return anim;
    }

    const ease = t => {
        t = clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    };
    const SIDES = [['direita', 'direito', 1], ['esquerda', 'esquerdo', -1]];

    /** The cloth swinging, every length a beat behind the one above it. */
    function clothSway(put, phase, amount) {
        const falls = ['tabardo', 'aba_direita', 'aba_esquerda', 'capa_direita', 'capa_meio', 'capa_esquerda'].concat(SECTORS.map(s => s[0]));
        falls.forEach((name, i) => {
            for (let k = 0; k < 3; k++) {
                const w = phase - 1.1 - k * 0.65 - i * 0.23;
                put(name + '_' + (k + 1), 'rotation', [Math.sin(w) * amount * (k + 1) * 0.55, 0, Math.cos(w * 1.0 + i) * amount * 0.25 * k]);
            }
        });
        ['direita', 'esquerda'].forEach((side, i) => {
            put('manga_' + side, 'rotation', [Math.sin(phase - 1.8 - i) * amount * 1.6, 0, Math.sin(phase - 2.3 - i) * amount * 0.6]);
            put('lapela_' + side, 'rotation', [Math.sin(phase - 1.0 - i) * amount * 0.7, 0, 0]);
        });
    }

    animation('flutuar', 6, 'loop', 0.25, (t, put) => {
        const w = TAU * t / 3, slow = TAU * t / 6;
        put('quadril', 'position', [0, Math.sin(w) * 1.3, 0]);
        put('abdomen', 'rotation', [Math.sin(w - 0.4) * 1.2, Math.sin(slow) * 1.5, 0]);
        put('tronco', 'rotation', [Math.sin(w - 0.8) * -1.4, 0, Math.sin(slow - 0.5) * 0.8]);
        put('cabeca', 'rotation', [Math.sin(w - 1.4) * 1.8, Math.sin(slow - 1.0) * 5, 0]);
        put('aureola', 'rotation', [0, 0, Math.sin(slow) * 4]);
        put('aureola_interna', 'rotation', [0, 0, Math.sin(slow - 0.9) * -8]);
        SIDES.forEach((p, n) => {
            const side = p[0], s = p[2], late = n * 0.25;
            put('ombreira_' + side, 'rotation', [0, 0, s * Math.sin(w - 1.0 - late) * 1.6]);
            ['', '_braco', '_antebraco', '_mao', '_ponta'].forEach((seg, i) => {
                const a = Math.sin(w - i * 0.5 - late) * [5, 2.6, 2.2, 2.4, 2.8][i];
                put('asa_' + side + seg, 'rotation', [0, i === 0 ? s * Math.sin(w - 0.3 - late) * 4 : 0, s * a]);
                put('penas_' + side + seg, 'rotation', [Math.sin(w - 1.2 - i * 0.5) * 1.5, 0, s * Math.sin(w - 1.6 - i * 0.45) * 1.6]);
            });
            loose[side].forEach((name, i) => put(name, 'rotation', [0, 0, s * Math.sin(w - 2.0 - i * 0.22 - late) * 2.0]));
            put('perna_' + side, 'rotation', [Math.sin(w - 1.0 - n * 0.8) * 2.2, 0, 0]);
            put('canela_' + side, 'rotation', [Math.sin(w - 1.7 - n * 0.8) * -3.0, 0, 0]);
            put('pe_' + side, 'rotation', [Math.sin(w - 2.2 - n * 0.8) * -3.5, 0, 0]);
            put('escarcela_' + side, 'rotation', [0, 0, s * (1.2 + Math.sin(w - 1.3 - n) * 1.2)]);
        });
        clothSway(put, w, 2.2);
    });

    animation('bater_asas', 2.2, 'loop', 0.1, (t, put) => {
        // a slow lift, a fast stroke down, a short recovery
        const lift = p => {
            p = ((p % 1) + 1) % 1;
            if (p < 0.56) {
                return lerp(-16, 9, ease(p / 0.56));
            }
            if (p < 0.78) {
                const q = (p - 0.56) / 0.22;
                return lerp(9, -32, q * q * (2 - q));
            }
            return lerp(-32, -16, ease((p - 0.78) / 0.22));
        };
        const p = t / 2.2;
        const w = TAU * p;
        put('quadril', 'position', [0, -lift(p - 0.1) / 30 * 2.4, 0]);
        put('tronco', 'rotation', [lift(p - 0.08) * -0.1, 0, 0]);
        put('cabeca', 'rotation', [lift(p - 0.16) * 0.12, 0, 0]);
        put('aureola', 'rotation', [0, 0, Math.sin(w) * 3]);
        SIDES.forEach((q, n) => {
            const side = q[0], s = q[2];
            [['', 1.0, 0], ['_braco', 0.30, 0.05], ['_antebraco', 0.28, 0.1], ['_mao', 0.28, 0.15], ['_ponta', 0.3, 0.2]].forEach(seg => {
                const sweep = seg[0] === '' ? s * Math.sin(w - 0.9) * 14 : 0;
                put('asa_' + side + seg[0], 'rotation', [0, sweep, s * lift(p - seg[2]) * seg[1]]);
                put('penas_' + side + seg[0], 'rotation', [(lift(p - seg[2] - 0.12) - lift(p - seg[2])) * 0.12, 0, s * lift(p - seg[2] - 0.15) * 0.08]);
            });
            loose[side].forEach((name, i) => put(name, 'rotation', [0, 0, s * lift(p - 0.24 - i * 0.012) * (0.07 + i * 0.012)]));
            put('perna_' + side, 'rotation', [Math.sin(w - 1.4 - n * 0.5) * 6, 0, 0]);
            put('canela_' + side, 'rotation', [Math.sin(w - 2.0 - n * 0.5) * -8, 0, 0]);
            put('pe_' + side, 'rotation', [Math.sin(w - 2.5 - n * 0.5) * -7, 0, 0]);
            put('ombreira_' + side, 'rotation', [0, 0, s * lift(p - 0.05) * 0.1]);
        });
        clothSway(put, w, 4.5);
    });

    /**
     * The turns (from rest) that point an upper arm along "dir" with its elbow set to fold toward "toward"; of the two
     * ways of writing the turn, the shorter one.
     */
    function armAim(name, dir, toward) {
        const a = V.norm(dir);
        const z = V.norm(V.mul(V.sub(toward, V.mul(a, V.dot(toward, a))), -1));
        const y = V.mul(a, -1);
        const to = degrees(basis(V.norm(V.cross(y, z)), y, z));
        const from = v => v.map((n, i) => ((n - rig[name].rot[i]) % 360 + 540) % 360 - 180);
        const one = from(to), two = from([to[0] + 180, 180 - to[1], to[2] + 180]);
        const size = v => v.reduce((sum, n) => sum + Math.abs(n), 0);
        return size(one) <= size(two) ? one : two;
    }

    const reach = armAim('braco_esquerdo', [-0.84, -0.54, -0.08], [-0.2, 0.15, -1]);

    const turnOf = v => new THREE.Quaternion().setFromEuler(new THREE.Euler(v[0] * RAD, v[1] * RAD, v[2] * RAD, 'ZYX'));
    const reached = turnOf(rig.braco_esquerdo.rot.map((n, i) => n + reach[i]))
        .multiply(turnOf([24, 0, 0])).multiply(turnOf([0, 0, 0])).invert();
    const ragHang = degrees(reached).map((n, i) => ((n - rig.manga_esquerda.rot[i]) % 360 + 540) % 360 - 180);

    // every joint in turn, to try the rig: head, wings, left hand off the sword (fist, fan), legs
    animation('testar_articulacoes', 10, 'once', 0.25, (t, put) => {
        const window = (a, b) => ease((t - a) / 0.5) - ease((t - b + 0.5) / 0.5);
        const head = window(0, 2.5);
        put('cabeca', 'rotation', [Math.sin((t - 0.2) * 5) * 8 * head, Math.sin(t * 2.6) * 38 * head, 0]);
        put('capuz', 'rotation', [0, 0, 0]);
        const fold = window(2.0, 4.0), open = window(4.0, 5.5);
        SIDES.forEach((q, n) => {
            const side = q[0], s = q[2];
            put('asa_' + side, 'rotation', [0, s * (-38 * fold + 16 * open), s * (-6 * fold + 14 * open)]);
            put('asa_' + side + '_braco', 'rotation', [0, s * -8 * fold, s * (-5 * fold + 7 * open)]);
            put('asa_' + side + '_antebraco', 'rotation', [0, s * 6 * fold, s * (-9 * fold + 6 * open)]);
            put('asa_' + side + '_mao', 'rotation', [0, s * 8 * fold, s * (-11 * fold + 7 * open)]);
            put('asa_' + side + '_ponta', 'rotation', [0, s * 6 * fold, s * (-8 * fold + 8 * open)]);
            loose[side].forEach((name, i) => put(name, 'rotation', [0, 0, s * (open * (i - 2) * 3.2 + fold * i * 0.9)]));
        });
        // the left arm lets go of the grip, reaches out, turns the wrist, opens and closes the hand
        const off = window(4.8, 8.0);
        put('braco_esquerdo', 'rotation', reach.map(v => v * off));
        put('antebraco_esquerdo', 'rotation', [(24 - rig.antebraco_esquerdo.rot[0]) * off, 0, 0]);
        put('giro_antebraco_esquerdo', 'rotation', [0, (Math.sin((t - 5.2) * 3) * 55 - rig.giro_antebraco_esquerdo.rot[1]) * off, 0]);
        put('mao_esquerda', 'rotation', [0, 0, Math.sin((t - 5.6) * 4) * 18 * off]);
        const fist = ease((t - 6.6) / 0.4) - ease((t - 7.4) / 0.4);
        ['indicador', 'medio', 'anelar', 'minimo'].forEach((f, i) => {
            const spread = ease((t - 5.3 - i * 0.08) / 0.5) - ease((t - 7.6) / 0.4);
            [[55, 65, 58]].forEach(c => c.forEach((deg, k) => {
                // the rest curl is +deg on the left hand: taking it away opens the finger, adding closes it further
                put(f + '_' + (k + 1) + '_esquerda', 'rotation', [(k === 0 ? (i - 1.5) * 7 * spread * (1 - fist) : 0), 0, -deg * 0.85 * spread * (1 - fist) + 16 * fist]);
            }));
        });
        const thumb = ease((t - 5.3) / 0.5) - ease((t - 7.6) / 0.4);
        put('polegar_1_esquerda', 'rotation', [30 * thumb * (1 - fist), 0, -34 * thumb * (1 - fist)]);
        put('polegar_2_esquerda', 'rotation', [0, 0, 36 * thumb * (1 - fist)]);
        // the legs kick in turn, the toes pointing
        const right = window(7.6, 9.0), left = window(8.6, 10.0);
        put('perna_direita', 'rotation', [38 * right, 0, 10 * right]);
        put('canela_direita', 'rotation', [-45 * right, 0, 0]);
        put('pe_direita', 'rotation', [30 * right, 0, 0]);
        put('ponta_pe_direita', 'rotation', [-20 * right, 0, 0]);
        put('perna_esquerda', 'rotation', [-26 * left, 0, -10 * left]);
        put('canela_esquerda', 'rotation', [40 * left, 0, 0]);
        put('pe_esquerda', 'rotation', [-22 * left, 0, 0]);
        put('ponta_pe_esquerda', 'rotation', [18 * left, 0, 0]);
        put('quadril', 'position', [0, Math.sin(t * 2) * 0.6, 0]);
        clothSway((name, channel, v) => {
            if (name !== 'manga_esquerda') {
                put(name, channel, v);
            }
        }, t * 2.2, 1.6);
        put('manga_esquerda', 'rotation', ragHang.map(v => v * off));
    });

    Timeline.setTime(0);
    Animator.preview();
    Modes.options.edit.select();
    Canvas.updateAll();

    // ------------------------------------------------------------------ done

    Project.saved = true;

    let faces = 0;
    Mesh.all.forEach(m => {
        faces += Object.keys(m.faces).length;
    });
    return JSON.stringify({meshes: Mesh.all.length, bones: Group.all.length, faces: faces, animations: Animation.all.map(a => a.name),
        signs: signs, arms: report, atlasUsed: shelfY + shelfH});
})()
