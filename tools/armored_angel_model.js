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

    // ------------------------------------------------------------------ the project

    ModelProject.all.slice().forEach(p => {
        if (p.name === NAME) {
            p.select();
            p.saved = true;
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

    const groups = {};

    function bone(name, parent, pivot) {
        const gr = new Group({name: name, origin: pivot});
        gr.addTo(parent ? groups[parent] : undefined);
        gr.init();
        groups[name] = gr;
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

    // ------------------------------------------------------------------ the bones

    bone('anjo', null, [0, 0, 0]);
    bone('corpo', 'anjo', [0, 34, 0]);
    bone('tronco', 'corpo', [0, 35, 0]);
    bone('cabeca', 'tronco', [0, 50, 0]);
    bone('capuz', 'cabeca', [0, 50, 0]);
    bone('aureola', 'tronco', [0, 56.5, 1.6]);
    [['direito', 1], ['esquerdo', -1]].forEach(p => {
        const s = p[1];
        bone('ombro_' + p[0], 'tronco', [s * 6.5, 47.5, 0]);
        bone('braco_' + p[0], 'ombro_' + p[0], [s * 7.6, 46.5, 0]);
        bone('antebraco_' + p[0], 'braco_' + p[0], [s * 10.2, 39.5, -0.5]);
        bone('mao_' + p[0], 'antebraco_' + p[0], [s * 3, 40.2, -7.6]);
    });
    bone('espada', 'tronco', [0, 40, -8.4]);
    bone('saia', 'corpo', [0, 34, 0]);
    bone('pano_frente', 'saia', [0, 33, -3.6]);
    bone('pano_direito', 'saia', [4, 33, 0]);
    bone('pano_esquerdo', 'saia', [-4, 33, 0]);
    bone('pano_tras', 'saia', [0, 33, 3]);
    [['direita', 1], ['esquerda', -1]].forEach(p => {
        const s = p[1];
        bone('perna_' + p[0], 'corpo', [s * 2.6, 32, 0]);
        bone('canela_' + p[0], 'perna_' + p[0], s > 0 ? [3, 20.5, -1.4] : [-4.7, 23.6, -6.0]);
    });
    const WING = [[3.4, 45.5, 3.8], [8.5, 62, 7.4], [15, 77, 9.4], [22, 82.5, 7.4], [28.5, 73, 1.6], [30.5, 58, -5.4]];
    [['direita', 1], ['esquerda', -1]].forEach(p => {
        const s = p[1];
        bone('asa_' + p[0], 'tronco', [s * WING[0][0], WING[0][1], WING[0][2]]);
        bone('asa_' + p[0] + '_meio', 'asa_' + p[0], [s * WING[1][0], WING[1][1], WING[1][2]]);
        bone('asa_' + p[0] + '_ponta', 'asa_' + p[0] + '_meio', [s * WING[3][0], WING[3][1], WING[3][2]]);
    });

    // ------------------------------------------------------------------ head and hood

    // the face: nothing but dark
    loft('cabeca', 'vazio', [
        [58.6, 0.2, 0.2, 0, 0], [57.8, 2.4, 2.1, 0, -0.2], [55.5, 3.2, 2.9, 0, -0.3],
        [52.5, 3.0, 2.7, 0, -0.3], [50.3, 1.9, 1.8, 0, 0], [49.4, 0.2, 0.2, 0, 0]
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

    const HOOD = [
        [63.0, 0.15, 0.15, -1.6, 0.00, 0],
        [61.8, 2.8, 2.6, -0.9, 0.16, 1.8],
        [59.8, 5.0, 4.4, -0.3, 0.50, 1.6],
        [57.0, 5.9, 4.8, 0.0, 0.74, 1.0],
        [54.0, 5.7, 4.5, 0.1, 0.76, 0.6],
        [51.4, 5.2, 4.1, 0.3, 0.62, 0.5],
        [49.4, 6.4, 4.5, 0.5, 0.40, 0.3],
        [47.0, 7.6, 5.0, 0.9, 0.50, 0.0]
    ];
    const hoodCentres = HOOD.map(h => [0, h[0], h[3]]);
    sheet('capuz', 'capuz', hoodRows(HOOD, 0), 'capuz', {outward: hoodCentres});
    sheet('capuz', 'capuz_forro', hoodRows(HOOD, 0.42), 'forro', {outward: hoodCentres});
    // the gold edge round the opening
    const edgeRows = hoodRows(HOOD, -0.05);
    [0, 18].forEach(col => {
        tube('capuz', 'capuz_borda', spline(edgeRows.map(r => r[col]).slice(1), 20), t => 0.26, 'ouro', 5);
    });
    // the crest over the brow: a pointed visor with a stone and two horns
    sheet('capuz', 'viseira', [
        [[-2.9, 60.4, -4.5], [-1.4, 61.6, -5.6], [0, 62.6, -5.7], [1.4, 61.6, -5.6], [2.9, 60.4, -4.5]],
        [[-2.4, 59.0, -5.0], [-1.1, 59.5, -5.9], [0, 59.9, -6.2], [1.1, 59.5, -5.9], [2.4, 59.0, -5.0]],
        [[-2.2, 58.7, -5.0], [-0.9, 58.2, -5.8], [0, 55.9, -6.0], [0.9, 58.2, -5.8], [2.2, 58.7, -5.0]]
    ], 'ouro', {});
    gem('capuz', 'viseira_gema', [0, 59.6, -6.35], 0.55, 0.95, 0.35);
    [-1, 1].forEach(s => {
        spike('capuz', 'viseira_chifre', [s * 2.4, 60.2, -4.6], [s * 5.4, 65.6, -1.8], 0.65, 'ouro', 5, [s * 0.9, -0.5, -0.6]);
        // the cowl falling over the shoulders in two tatters
        sheet('capuz', 'capuz_ponta', [
            [[s * 4.9, 49.6, -2.4], [s * 2.2, 49.2, -4.4]],
            [[s * 5.0, 45.5, -4.0], [s * 2.5, 45.0, -5.4]],
            [[s * 4.8, 40.0, -4.4], [s * 2.8, 39.2, -5.2]]
        ], 'pano_claro', s > 0 ? {u0: 0.0, u1: 0.26, v0: 0.25, v1: 1} : {u0: 0.74, u1: 1, v0: 0.25, v1: 1});
    });

    // ------------------------------------------------------------------ the torso

    loft('tronco', 'peitoral', [
        [49.6, 3.4, 2.6, 0, 0.1], [48.2, 6.4, 3.5, 0, 0, {keel: 0.5}], [45.6, 7.0, 4.1, 0, -0.1, {keel: 1.2}],
        [42.4, 5.9, 3.9, 0, -0.2, {keel: 1.1}], [39.6, 4.3, 3.0, 0, 0, {keel: 0.6}]
    ], 'peito', 16, {square: 2.4});
    loft('tronco', 'ventre', [[40.4, 3.8, 2.6], [37.5, 3.6, 2.5], [34.0, 4.1, 2.8]], 'malha', 12);
    [[40.2, 4.35, 3.15], [38.4, 4.15, 3.05], [36.6, 4.25, 3.1]].forEach((p, i) => {
        loft('tronco', 'lamina_ventre', [[p[0], p[1] - 0.2, p[2] - 0.2, 0, 0, {keel: 0.5}], [p[0] - 2.1, p[1] + 0.25, p[2] + 0.25, 0, 0, {keel: 0.9}]],
            'placa_lisa', 14, {square: 2.5, v0: 0.3, v1: 1});
    });
    loft('tronco', 'cinto', [[35.4, 4.7, 3.5], [33.4, 5.0, 3.8]], 'couro', 14, {square: 2.5});
    loft('tronco', 'cinto_aro_cima', [[35.7, 4.8, 3.6], [35.2, 4.95, 3.75]], 'ouro', 14, {square: 2.5});
    // the ring at the belt
    const buckle = [];
    for (let i = 0; i <= 18; i++) {
        const a = TAU * i / 18;
        buckle.push([Math.sin(a) * 1.9, 33.0 + Math.cos(a) * 2.2, -4.7]);
    }
    tube('tronco', 'fivela', buckle, t => 0.48, 'ouro', 6);
    gem('tronco', 'fivela_gema', [0, 33.0, -4.7], 0.8, 1.1, 0.45);
    // the gorget and its high collar behind the hood
    loft('tronco', 'gorjal', [[50.6, 2.7, 2.4], [48.6, 4.9, 3.7, 0, 0, {keel: 0.9}], [47.6, 5.6, 4.1, 0, 0, {keel: 1.6}]], 'placa_lisa', 14, {v0: 0.35, v1: 1});
    [-1, 1].forEach(s => {
        sheet('tronco', 'gola', [
            [[s * 7.4, 55.8, 2.6], [s * 5.0, 55.0, 4.6], [s * 1.6, 52.6, 4.9]],
            [[s * 5.2, 49.2, 2.2], [s * 3.2, 48.8, 3.9], [s * 0.4, 48.4, 4.2]]
        ], 'placa_lisa', {});
        tube('tronco', 'gola_borda', spline([[s * 5.2, 49.2, 2.2], [s * 7.4, 55.8, 2.6], [s * 5.0, 55.0, 4.6], [s * 1.6, 52.6, 4.9]], 12), t => 0.28, 'ouro', 4);
        // a strap crossing the chest, like the sheath belt of a second blade
        tube('tronco', 'correia', spline([[s * 5.8, 48.2, -3.2], [s * 3.2, 43.8, -5.15], [0, 40.4, -4.75], [-s * 3.2, 36.4, -3.9]], 12),
            t => 0.34, s > 0 ? 'ouro' : 'couro', 4, {flat: 0.5});
    });

    // ------------------------------------------------------------------ shoulders and arms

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

    [['direito', 1], ['esquerdo', -1]].forEach(p => {
        const side = p[0], s = p[1];
        const o = 'ombro_' + side;
        dome(o, 'ombreira_baixo', [s * 11.4, 44.0, 0], 4.1, 2.9, 4.3, 0.80, s, 'placa_lisa', 0.12);
        dome(o, 'ombreira_meio', [s * 10.3, 46.4, 0], 4.9, 3.4, 5.0, 0.60, s, 'placa_lisa', 0.14);
        dome(o, 'ombreira_topo', [s * 8.9, 48.8, -0.1], 5.5, 4.0, 5.3, 0.36, s, 'placa', 0.32);
        // the horns rising off the shoulder
        spike(o, 'chifre_grande', [s * 10.4, 51.4, 0.2], [s * 19.6, 61.8, 1.4], 1.7, 'placa_lisa', 6, [s * 1.8, -2.2, 0]);
        gem(o, 'ombreira_gema', [s * 10.2, 49.6, -5.1], 0.75, 1.05, 0.45);

        tube('braco_' + side, 'braco', spline([[s * 7.4, 47.0, 0], [s * 9.4, 43.2, 0], [s * 10.4, 39.2, -0.6]], 8),
            t => lerp(2.2, 1.65, t), 'malha', 8);
        tube('braco_' + side, 'braco_placa', spline([[s * 9.0, 44.0, 0], [s * 10.2, 40.2, -0.4]], 4),
            t => lerp(2.35, 2.05, t), 'placa_lisa', 8);
        // the elbow cop and its barb
        gem('antebraco_' + side, 'cotovelo', [s * 10.4, 39.4, -0.4], 2.2, 2.0, 2.2);
        loft('antebraco_' + side, 'cotoveleira', [[40.7, 1.9, 1.9, s * 10.4, -0.4], [39.5, 2.5, 2.5, s * 10.4, -0.4], [38.3, 1.8, 1.8, s * 10.4, -0.5]], 'placa_lisa', 10);
        spike('antebraco_' + side, 'cotovelo_espinho', [s * 11.4, 39.4, 0.6], [s * 16.2, 36.0, 3.4], 1.05, 'ouro', 5, [s * 0.8, -0.8, 0]);
        // the vambrace, flaring toward the wrist
        const fore = spline([[s * 10.2, 38.9, -1.0], [s * 7.6, 38.6, -4.4], [s * 3.7, 39.8, -7.3]], 10);
        tube('antebraco_' + side, 'braçal', fore, t => t < 0.75 ? lerp(1.75, 2.35, t / 0.75) : lerp(2.35, 1.5, (t - 0.75) * 4), 'braco', 10);
        sheet('antebraco_' + side, 'braçal_aba', [
            [[s * 9.0, 40.4, -1.8], [s * 6.2, 40.9, -5.2], [s * 4.2, 41.4, -6.8]],
            [[s * 12.4, 42.2, -2.0], [s * 8.8, 43.6, -5.6], [s * 4.8, 42.6, -7.0]]
        ], 'placa', {v0: 0.15, v1: 1});
        // the sleeve rag under the forearm
        sheet('antebraco_' + side, 'manga', [
            [[s * 10.2, 38.0, -0.8], [s * 7.6, 37.2, -4.0], [s * 4.8, 38.0, -6.4]],
            [[s * 11.0, 31.0, 0.4], [s * 8.2, 29.0, -2.8], [s * 5.4, 33.0, -5.8]],
            [[s * 11.4, 22.0, 1.6], [s * 8.4, 20.5, -1.6], [s * 5.8, 28.5, -5.4]]
        ], s > 0 ? 'pano_escuro0' : 'pano_escuro1', {});
        // the gauntlet: the back of the hand and four fingers wrapped round the grip, the right hand over the left
        const y = s > 0 ? 40.7 : 38.0;
        tube('mao_' + side, 'nos_dos_dedos', spline([[s * 1.35, y + 1.45, -9.5], [s * 1.5, y, -10.15], [s * 1.35, y - 1.45, -9.5]], 8),
            t => 0.12 + Math.sin(t * Math.PI) * 0.2, 'ouro', 4);
        tube('mao_' + side, 'manopla', spline([[s * 4.1, lerp(39.8, y, 0.3), -7.1], [s * 2.5, y, -8.5], [s * 1.2, y, -9.5]], 6),
            t => lerp(1.45, 1.2, t), 'placa_lisa', 8, {flat: 0.85});
        for (let f = 0; f < 4; f++) {
            const fy = y + 1.05 - f * 0.7;
            tube('mao_' + side, 'dedo', spline([[s * 1.5, fy, -9.3], [0, fy - 0.05, -9.65], [-s * 1.0, fy - 0.1, -9.2], [-s * 1.2, fy - 0.15, -8.3]], 8),
                t => lerp(0.5, 0.24, t), 'placa_lisa', 5, {v0: 0.3, v1: 0.55});
        }
    });

    // ------------------------------------------------------------------ the greatsword

    // the grip and pommel
    tube('espada', 'cabo', [[0, 42.4, -8.4], [0, 39.6, -8.4], [0, 36.0, -8.4]], t => 0.7, 'couro', 8);
    loft('espada', 'pomo', [[45.8, 0.1, 0.1, 0, -8.4], [44.8, 0.8, 0.8, 0, -8.4], [43.6, 1.35, 1.1, 0, -8.4], [42.7, 0.95, 0.9, 0, -8.4], [42.2, 0.8, 0.8, 0, -8.4]], 'ouro', 8);
    gem('espada', 'pomo_gema', [0, 43.7, -9.5], 0.55, 0.8, 0.4);
    // the guard: a heart of gold, long quillons and curls
    loft('espada', 'guarda_centro', [[36.4, 0.9, 0.9, 0, -8.4], [35.2, 1.9, 1.25, 0, -8.4], [33.4, 1.5, 1.05, 0, -8.4], [32.0, 0.7, 0.55, 0, -8.4]], 'ouro', 8);
    gem('espada', 'guarda_gema', [0, 34.6, -9.6], 0.9, 1.3, 0.55);
    [-1, 1].forEach(s => {
        tube('espada', 'guarda', spline([[s * 1.0, 34.8, -8.4], [s * 3.8, 33.6, -8.4], [s * 6.8, 34.2, -8.4], [s * 8.4, 36.4, -8.4], [s * 7.2, 37.8, -8.4], [s * 5.9, 36.9, -8.4], [s * 6.4, 35.8, -8.4]], 24),
            t => lerp(0.75, 0.2, t), 'ouro', 6, {flat: 0.75});
        tube('espada', 'guarda_voluta', spline([[s * 2.4, 33.8, -8.4], [s * 4.2, 31.6, -8.4], [s * 6.0, 31.4, -8.4], [s * 6.6, 32.8, -8.4], [s * 5.4, 33.4, -8.4]], 16),
            t => lerp(0.5, 0.14, t), 'ouro', 5, {flat: 0.75});
        spike('espada', 'guarda_ponta', [s * 6.8, 34.0, -8.4], [s * 10.6, 31.6, -8.4], 0.5, 'ouro', 4, [0, -0.4, 0]);
    });
    // the blade, a flattened diamond down to its point
    const BLADE = [[32.6, 1.8, 0.6], [30.5, 2.5, 0.6], [22.0, 2.35, 0.55], [12.0, 2.1, 0.5], [6.0, 2.3, 0.45], [3.4, 1.75, 0.35], [-0.6, 0.02, 0.02]];
    sheet('espada', 'lamina', BLADE.map(b => {
        const c = [0, b[0], -8.4];
        return [[c[0], c[1], c[2] + b[2]], [c[0] - b[1], c[1], c[2]], [c[0], c[1], c[2] - b[2]], [c[0] + b[1], c[1], c[2]]];
    }), 'lamina', {closed: true, outward: BLADE.map(b => [0, b[0], -8.4])});

    // ------------------------------------------------------------------ the legs: it floats, the left knee drawn up

    function leg(side, s, hip, knee, ankle, toe) {
        const thigh = 'perna_' + side, shin = 'canela_' + side;
        tube(thigh, 'coxa', spline([hip, V.mix(hip, knee, 0.5), knee], 6), t => lerp(2.5, 1.75, t), 'malha', 8);
        tube(thigh, 'coxote', spline([V.mix(hip, knee, 0.2), V.mix(hip, knee, 0.55), V.mix(hip, knee, 0.9)], 6),
            t => 2.55 - t * 0.35 + Math.sin(t * Math.PI) * 0.35, 'braco', 10);
        loft(shin, 'joelheira', [[knee[1] + 1.9, 1.4, 1.4, knee[0], knee[2] - 0.3], [knee[1] + 0.3, 2.45, 2.55, knee[0], knee[2] - 0.5, {keel: 0.9}],
            [knee[1] - 1.5, 1.6, 1.6, knee[0], knee[2] - 0.2]], 'placa_lisa', 10);
        spike(shin, 'joelho_espinho', [knee[0], knee[1] + 0.8, knee[2] - 2.6], [knee[0] + s * 0.8, knee[1] + 5.0, knee[2] - 4.2], 0.75, 'ouro', 5, [0, -0.7, -0.5]);
        [-1, 1].forEach(w => spike(shin, 'joelho_asa', [knee[0] + w * 2.0, knee[1], knee[2] - 0.8], [knee[0] + w * 3.8, knee[1] + 2.6, knee[2] + 0.4], 0.55, 'ouro', 4));
        tube(shin, 'greva', spline([knee, V.mix(knee, ankle, 0.35), V.mix(knee, ankle, 0.7), ankle], 10),
            t => t < 0.3 ? lerp(1.8, 2.25, t / 0.3) : lerp(2.25, 1.15, (t - 0.3) / 0.7), 'braco', 10);
        loft(shin, 'tornozeleira', [[ankle[1] + 1.0, 1.35, 1.35, ankle[0], ankle[2]], [ankle[1] - 0.4, 1.75, 1.75, ankle[0], ankle[2] - 0.2]], 'ouro', 8);
        tube(shin, 'sabaton', spline([ankle, V.mix(ankle, toe, 0.45), toe], 8), t => lerp(1.35, 0.05, t * t), 'placa_lisa', 8);
    }

    leg('direita', 1, [2.5, 33.5, 0.2], [3.0, 20.5, -1.4], [3.4, 9.5, 0.6], [3.5, 4.2, -2.0]);
    leg('esquerda', -1, [-2.9, 33.5, -0.4], [-4.7, 23.6, -6.0], [-4.6, 13.6, -3.4], [-4.7, 8.6, -5.4]);

    // ------------------------------------------------------------------ skirt, tassets and rags

    /** A hanging strip of cloth: points down its middle, widths, and the way it spreads. */
    function strip(boneName, name, path, widths, across, tileName, opts) {
        const mid = spline(path, 8);
        const rows = mid.map((p, i) => {
            const t = i / (mid.length - 1) * (widths.length - 1);
            const k = Math.min(widths.length - 2, Math.floor(t));
            const w = lerp(widths[k], widths[k + 1], t - k) / 2;
            const a = V.norm(across);
            const bow = V.norm(V.cross(a, [0, -1, 0]));
            return [V.add(p, V.mul(a, -w)), V.add(p, V.mul(bow, w * 0.14)), V.add(p, V.mul(a, w))];
        });
        sheet(boneName, name, rows, tileName, opts || {});
    }

    // the pale tabard down the front, behind the blade
    strip('pano_frente', 'tabardo', [[0, 33.6, -4.2], [0.2, 25, -4.6], [0.5, 15, -3.2], [1.1, 5.5, -1.4]], [5.2, 5.8, 6.6, 7.4], [1, 0, 0], 'pano_claro');
    [-1, 1].forEach(s => {
        // the pale panels either side of it, parting round the legs
        strip(s > 0 ? 'pano_direito' : 'pano_esquerdo', 'aba_clara',
            s > 0 ? [[4.2, 33.4, -3.0], [6.4, 25, -3.0], [8.0, 15.5, -1.0], [8.8, 7.5, 1.4]] : [[-5.6, 33.4, -1.8], [-8.4, 25, -0.8], [-10.0, 15.5, 0.2], [-10.6, 10.5, 1.8]],
            [3.4, 4.2, 4.8, 5.2], [1, 0, s * 0.45], 'pano_claro',
            s > 0 ? {u0: 0.08, u1: 0.92} : {u0: 0.92, u1: 0.08});
        // layered tassets over the hips
        const b = s > 0 ? 'pano_direito' : 'pano_esquerdo';
        [[34.2, 4.6, 3.6, 0], [31.0, 5.6, 4.4, 0.5], [27.8, 6.4, 5.0, 1.0]].forEach((t, i) => {
            sheet(b, 'escarcela', [
                [[s * (t[1] - 1.6), t[0], -3.9 - t[3] * 0.5], [s * (t[1] + 0.6), t[0] - 0.2, -2.2], [s * (t[1] + 0.8), t[0] - 0.4, 1.6]],
                [[s * (t[2] - 0.6), t[0] - 5.6, -4.9 - t[3] * 0.6], [s * (t[2] + 3.4), t[0] - 4.6, -2.8 - t[3] * 0.2], [s * (t[2] + 3.0), t[0] - 4.0, 2.4]]
            ], 'placa', {u0: 0.1 * i, u1: 0.1 * i + 0.6});
        });
        spike(b, 'escarcela_espinho', [s * 7.0, 30.0, -0.4], [s * 11.6, 27.0, 0.4], 0.7, 'ouro', 4, [s * 0.5, 0.2, 0]);
    });
    // the dark rags round the sides and back, longer and wider as they go back
    const rags = [];
    for (let i = 0; i < 15; i++) {
        rags.push(lerp(62, 298, i / 14));
    }
    rags.forEach((deg, i) => {
        const a = deg * Math.PI / 180;
        const sx = Math.sin(a), sz = -Math.cos(a);
        const b = deg < 135 ? 'pano_direito' : deg > 225 ? 'pano_esquerdo' : 'pano_tras';
        [0, 1].forEach(layer => {
            if (layer === 1 && i % 2 === 0) {
                return;
            }
            const out = layer * 1.1;
            const end = between(0.2, 9) + layer * 8;
            const swing = between(-1.4, 1.4);
            strip(b, 'farrapo', [
                [sx * (4.5 + out), 34.0 - layer, sz * (3.4 + out)],
                [sx * (8.2 + out) + swing * 0.3, 25, sz * (4.6 + out)],
                [sx * (11.8 + out) + swing, 14 + layer * 4, sz * (4.9 + out) + 0.6],
                [sx * (11.4 + out * 2) - swing, end, sz * (4.4 + out) + 1.4]
            ], [3.4, 5.4, 6.8, 5.2], [Math.cos(a), 0, Math.sin(a)], 'pano_escuro' + ((i + layer) % 3));
        });
    });
    // black feathers falling out of the bottom of the robe
    for (let i = 0; i < 22; i++) {
        const x = between(-9.5, 9.5);
        const z = between(0.5, 4.6);
        const top = between(15, 27);
        const bottom = Math.max(-2.5, top - between(13, 24));
        strip('pano_tras', 'pena_solta', [[x * 0.7, top, z * 0.7], [x, (top + bottom) / 2, z], [x * 1.12 + between(-1, 1), bottom, z + between(0, 1.2)]],
            [1.6, 3.2, 1.8], [1, 0, between(-0.3, 0.3)], i % 3 === 0 ? 'pena_longa1' : 'pena_negra');
    }
    // the cape from the shoulders
    for (let i = -2; i <= 2; i++) {
        strip('pano_tras', 'capa', [[i * 2.3, 47.5, 3.8 + Math.abs(i) * -0.15], [i * 3.2, 36, 4.8], [i * 4.1, 20, 5.6 + (i % 2) * 0.4], [i * 4.8 + between(-1, 1), between(4, 10), 6.4]],
            [2.8, 3.8, 5.2, 4.6], [1, 0, 0], 'pano_escuro' + ((i + 5) % 3));
    }

    // ------------------------------------------------------------------ the wings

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

    [['direita', 1], ['esquerda', -1]].forEach(pair => {
        const side = pair[0], s = pair[1];
        const flip = p => [p[0] * s, p[1], p[2]];
        const bones = ['asa_' + side, 'asa_' + side + '_meio', 'asa_' + side + '_ponta'];
        const boneAt = t => t < 0.2 ? bones[0] : t < 0.6 ? bones[1] : bones[2];
        const at = t => arm[Math.round(clamp(t, 0, 1) * 60)];
        // the bone of the wing, in three lengths
        [[0, 12, 0], [12, 36, 1], [36, 60, 2]].forEach(seg => {
            tube(bones[seg[2]], 'osso', arm.slice(seg[0], seg[1] + 1).map(flip),
                t => lerp(1.9, 0.55, (seg[0] + t * (seg[1] - seg[0])) / 60), 'osso_asa', 7);
        });

        /**
         * A row of feathers along the arm: n of them from t0 to t1; length(t), the angle they hang at (degrees from
         * straight down, outward positive), how far behind the arm and how far down they start.
         */
        function row(n, t0, t1, length, angle, width, dz, drop, tiles2, jitter) {
            for (let i = 0; i < n; i++) {
                const f = i / (n - 1);
                const t = lerp(t0, t1, f);
                const base = at(t);
                const len = length(f) * between(1 - jitter, 1 + jitter);
                const ang = (angle(f) + between(-3, 3)) * Math.PI / 180;
                const root = [base[0], base[1] - drop, base[2] + dz + i * 0.045];
                const tip = [root[0] + Math.sin(ang) * len, Math.max(-1.5, root[1] - Math.cos(ang) * len), root[2] + between(0.2, 0.6) - f * f * len * 0.14];
                plume(boneAt(t), 'pena', flip(root), flip(tip), width * between(0.9, 1.12), tiles2[i % tiles2.length],
                    [s * between(0.3, 1.5) * (f - 0.4), between(0.2, 1.1)]);
            }
        }

        // primaries: the long dark curtain, longest under the peak and sweeping out at the end
        row(19, 0.20, 1.0, f => 30 + Math.sin(f * Math.PI * 0.82) * 36 - f * 4, f => lerp(-4, 21, f * f), 5.6, 3.4, 1.6,
            ['pena_longa0', 'pena_longa1'], 0.09);
        // inner feathers filling the space behind the body
        row(8, 0.02, 0.30, f => 30 + f * 8, f => lerp(14, -3, f), 5.2, 4.4, 1.0, ['pena_longa1', 'pena_negra'], 0.12);
        // secondaries
        row(20, 0.07, 0.98, f => 17 + Math.sin(f * Math.PI * 0.9) * 15, f => lerp(2, 26, f * f), 4.8, 1.9, 0.8,
            ['pena_media0', 'pena_media1'], 0.12);
        // pale coverts
        row(21, 0.03, 0.97, f => 9.5 + Math.sin(f * Math.PI) * 7, f => lerp(8, 36, f), 4.0, 0.5, 0.1,
            ['pena_clara0', 'pena_clara1'], 0.15);
        // the leading edge: two overlapping courses of small feathers lying across the bone, in front of it
        [[34, 1.9, 6.2, 3.4, 0.55, ['pena_pequena', 'pena_clara0']], [30, 0.4, 7.6, 3.6, 0.0, ['pena_clara1', 'pena_pequena']]].forEach((c, course) => {
            for (let i = 0; i < c[0]; i++) {
                const t = lerp(0.0, 0.97, i / (c[0] - 1));
                const base = at(t);
                const along = V.norm(V.sub(at(t + 0.03), at(t - 0.03)));
                const over = [-along[1], along[0], 0];
                const radius = lerp(1.9, 0.55, t);
                const root = V.add(V.add(base, V.mul(over, c[1] * (0.5 + radius * 0.4))), [0, 0, -radius - 0.35 - course * 0.25 - i * 0.012]);
                const dir = V.norm(V.add(V.mul(over, -0.75), V.mul(along, 0.66)));
                const len = c[2] * between(0.82, 1.18) * (1 - t * 0.25);
                const tip = V.add(root, V.add(V.mul(dir, len), [0, 0, c[4]]));
                plume(boneAt(t), 'pena_borda', flip(root), flip(tip), c[3], c[5][i % 2], [s * between(-0.4, 0.4), -0.35]);
            }
        });
        for (let i = 0; i < 26; i++) {
            const t = lerp(0.0, 0.97, i / 25);
            const base = at(t);
            const along = V.norm(V.sub(at(t + 0.03), at(t - 0.03)));
            const over = [-along[1], along[0], 0];
            const radius = lerp(1.9, 0.55, t);
            const root = V.add(V.add(base, V.mul(over, 0.7 + radius * 0.6)), [0, 0, radius + 0.4 + i * 0.014]);
            const dir = V.norm(V.add(V.mul(over, -0.8), V.mul(along, 0.5)));
            const len = 11.5 * between(0.85, 1.15) * (1 - t * 0.3);
            const tip = V.add(root, V.add(V.mul(dir, len), [0, 0, 3.0 - t]));
            plume(boneAt(t), 'pena_dorso', flip(root), flip(tip), 4.6, i % 2 === 0 ? 'pena_media0' : 'pena_media1', [s * between(-0.4, 0.4), 0.5]);
        }

        // the crest: blades of feather standing up from the peak
        for (let i = 0; i < 7; i++) {
            const t = lerp(0.26, 0.76, i / 6);
            const base = at(t);
            const len = 5 + Math.sin(i / 6 * Math.PI) * 6.5;
            const ang = lerp(2, 64, i / 6) * Math.PI / 180;
            const root = [base[0], base[1] - 0.4, base[2] + 0.9 + i * 0.05];
            const tip = [root[0] + Math.sin(ang) * len, root[1] + Math.cos(ang) * len, root[2] + 0.6];
            plume(boneAt(t), 'crista', flip(root), flip(tip), 2.9, i % 2 === 0 ? 'pena_media1' : 'pena_longa0', [-s * 1.1, 0.5]);
        }
        // a claw of gold at the wrist
        const wrist = at(0.6);
        spike(bones[2], 'garra', flip([wrist[0], wrist[1] + 0.3, wrist[2] - 0.6]), flip([wrist[0] - 1.4, wrist[1] + 7.5, wrist[2] - 2.4]), 1.1, 'ouro', 5, [s * 1.6, 0, 0]);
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

    [[-128, -46], [-38, 38], [46, 128]].forEach(p => {
        tube('aureola', 'aro', arcPoints(13.4, p[0], p[1]), t => 0.16 + Math.sin(t * Math.PI) * 0.42, 'halo', 5);
    });
    tube('aureola', 'aro_interno', arcPoints(10.8, -112, 112), t => 0.09 + Math.sin(t * Math.PI) * 0.14, 'halo', 4);
    for (let i = -5; i <= 5; i++) {
        const a = i * 22.5 * Math.PI / 180;
        const long = i === 0 ? 11.5 : Math.abs(i) % 2 === 0 ? 7.2 : 3.6;
        spike('aureola', 'raio', [Math.sin(a) * 13.5, 56.5 + Math.cos(a) * 13.5, 1.6],
            [Math.sin(a) * (13.5 + long), 56.5 + Math.cos(a) * (13.5 + long), 1.6], 0.55, 'halo', 4);
    }

    // ------------------------------------------------------------------ done

    Canvas.updateAll();
    Project.saved = false;

    const lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
    let faces = 0;
    Mesh.all.forEach(m => {
        faces += Object.keys(m.faces).length;
        Object.values(m.vertices).forEach(v => v.forEach((c, i) => {
            lo[i] = Math.min(lo[i], c);
            hi[i] = Math.max(hi[i], c);
        }));
    });
    return JSON.stringify({meshes: Mesh.all.length, bones: Group.all.length, faces: faces, min: lo.map(Math.round), max: hi.map(Math.round), atlasUsed: shelfY + shelfH});
})()
