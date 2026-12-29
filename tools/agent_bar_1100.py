#!/usr/bin/env python3
"""1.100.0: the pieces of the Agent B-75's health bar, from Marco's picture (assets/Imagens/BarraAgente.png): the steel frame with
its face, the ten cells of life and the plate below, each cut free of the black behind; the numbers taken off the plate (the game
writes them), and the boss's own name in the picture's letters. The places are used by client/cutscene/AgentBossBar.
Run at the root: python tools/agent_bar_1100.py [picture]"""
import os
import sys
from collections import deque

import numpy as np
from PIL import Image, ImageFilter

OUT = 'src/main/resources/assets/otherside/textures/gui/agent_bar/'
X0, Y0, X1, Y1 = 88, 292, 1256, 518          # the frame, in the picture
CELL_X, CELL_Y, PITCH, CELL_W, CELL_H = 306, 368, 90.55, 87, 68
FONT = {
    'A': ['#####', '#####', '##.##', '#####', '#####', '##.##', '##.##'], 'G': ['#####', '#####', '##...', '##.##', '##.##', '#####', '#####'],
    'E': ['#####', '#####', '##...', '####.', '##...', '#####', '#####'], 'N': ['##..##', '###.##', '######', '######', '##.###', '##..##', '##..##'],
    'T': ['#####', '#####', '.##..', '.##..', '.##..', '.##..', '.##..'], 'B': ['#####', '#####', '##.##', '####.', '##.##', '#####', '#####'],
    '-': ['....', '....', '....', '####', '####', '....', '....'], '7': ['#####', '#####', '...##', '..###', '..##.', '.##..', '.##..'],
    '5': ['#####', '#####', '##...', '#####', '...##', '#####', '#####'], ' ': ['..'] * 7,
}


def outside(a):
    """What the black behind reaches from the border: near black, or the dim red of the title's glow."""
    r, g, b = (a[..., i].astype(int) for i in range(3))
    open_ = (g < 15) & (b < 17) & (r < 70)
    h, w = open_.shape
    seen = np.zeros((h, w), bool)
    q = deque([(y, x) for y in range(h) for x in (0, w - 1)] + [(y, x) for x in range(w) for y in (0, h - 1)])
    while q:
        y, x = q.popleft()
        if 0 <= y < h and 0 <= x < w and open_[y, x] and not seen[y, x]:
            seen[y, x] = True
            q.extend(((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)))
    return seen


def main(path):
    a = np.asarray(Image.open(path).convert('RGB'))[Y0:Y1, X0:X1].copy()
    away = outside(a)
    # the two holes under the bar, by the handles, are black too
    for y0, y1, x0, x1 in ((455, 476, 432, 478), (455, 476, 1035, 1086)):
        part = a[y0 - Y0:y1 - Y0, x0 - X0:x1 - X0].max(2) < 17
        away[y0 - Y0:y1 - Y0, x0 - X0:x1 - X0] |= part
    away[:326 - Y0, 308 - X0:1190 - X0] = True  # (the foot of the title)
    alpha = np.where(away, 0, 255).astype(np.uint8)
    # the cells
    cells = np.zeros(a.shape[:2], bool)
    for i in range(10):
        x0, y0 = round(CELL_X + PITCH * i) - X0, CELL_Y - Y0
        box = a[y0 - 1:y0 + CELL_H + 2, x0:x0 + CELL_W + 1].astype(int)
        lit = (box[..., 0] - box[..., 1] > 38) & (box[..., 0] > 78)
        for j, row in enumerate(lit):
            at = np.nonzero(row)[0]
            if len(at) > 20:
                cells[y0 - 1 + j, x0 + at[0]:x0 + at[-1] + 1] = True
    os.makedirs(OUT, exist_ok=True)
    y0, y1, x0, x1 = CELL_Y - Y0 - 4, CELL_Y - Y0 + CELL_H + 4, CELL_X - X0 - 4, round(CELL_X + PITCH * 9 + CELL_W) - X0 + 4
    life = np.dstack([a, np.where(cells, 255, 0).astype(np.uint8)])[y0:y1, x0:x1]
    Image.fromarray(life, 'RGBA').save(OUT + 'cells.png')
    # the plate, its numbers taken off: each row goes on as it is beside them
    for y in range(458 - Y0, 494 - Y0):
        tone = np.median(a[y, 616 - X0:626 - X0], axis=0)
        a[y, 624 - X0:892 - X0] = tone
    band = a[364 - Y0:440 - Y0, 303 - X0:1212 - X0]  # what is left of their red edges
    band[(band[..., 0].astype(int) - band[..., 1] > 22)] = (20, 14, 20)
    frame = np.dstack([a, np.where(cells, 0, alpha).astype(np.uint8)])
    Image.fromarray(frame, 'RGBA').save(OUT + 'frame.png')
    # a soft light
    yy, xx = np.mgrid[0:64, 0:64]
    d = np.clip(1 - np.hypot(xx - 31.5, yy - 31.5) / 31.5, 0, 1)
    glow = np.dstack([np.full((64, 64, 3), 255), (d ** 2 * 255)]).astype(np.uint8)
    Image.fromarray(glow, 'RGBA').save(OUT + 'glow.png')
    for lang, words in (('en', 'AGENT B-75'), ('pt', 'AGENTE B-75')):
        title(words).save(OUT + 'title_%s.png' % lang)
    print('frame', frame.shape, 'cells', life.shape, 'at', (x0, y0))


def title(words, u=6):
    """The picture's letters: red, lit from above, a pale line round each, a dark foot under it, black round all, on a red glow."""
    pad = 24
    cols = []
    for ch in words:
        glyph = FONT[ch]
        cols.append(glyph)
    width = sum(len(g[0]) + 1 for g in cols) - 1
    w, h = width * u + 2 * pad, 7 * u + 8 + 2 * pad
    ink = np.zeros((h, w), bool)
    x = 0
    for g in cols:
        for j, row in enumerate(g):
            for i, c in enumerate(row):
                if c == '#':
                    ink[pad + j * u:pad + (j + 1) * u, pad + (x + i) * u:pad + (x + i + 1) * u] = True
        x += len(g[0]) + 1
    foot = np.zeros_like(ink)
    for k in range(1, 9):
        foot[k:] |= ink[:-k]
    foot &= ~ink

    def grow(m, n):
        return np.asarray(Image.fromarray((m * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(2 * n + 1))) > 0
    body = grow(ink | foot, 3)
    out = np.zeros((h, w, 4), np.uint8)
    halo = np.asarray(Image.fromarray((body * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(9))).astype(float) / 255
    out[..., :3] = (150, 8, 14)
    out[..., 3] = np.clip(halo * 190, 0, 255)
    out[body] = (14, 6, 10, 255)
    out[foot] = (70, 18, 40, 255)
    rng = np.random.default_rng(75)
    grain = np.kron(rng.random((h // 5 + 1, w // 7 + 1)), np.ones((5, 7)))[:h, :w]
    top, bottom = np.array([244, 86, 88]), np.array([176, 30, 48])
    for y in range(h):
        k = min(1, max(0, (y - pad) / (7 * u)))
        tone = top * (1 - k) + bottom * k
        for x in np.nonzero(ink[y])[0]:
            edge = not (ink[y, x - 1] and ink[y, x + 1] and ink[y - 1, x] and ink[y + 1, x])
            c = tone * (0.93 + 0.12 * grain[y, x])
            if edge:
                c = c * 0.35 + np.array([255, 168, 168]) * 0.65 * (1 - 0.35 * k)
            out[y, x] = (*np.clip(c, 0, 255).astype(np.uint8), 255)
    return Image.fromarray(out, 'RGBA')


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/Imagens/BarraAgente.png')
