"""Mit's cyan star particle (1.71.0): the frames of a four-pointed star twinkling.

Run from the project root: python tools/mit_star_171.py

Writes textures/particle/mit_star_0..5.png (16x16, white with a pale cyan edge; the particle tints them cyan) and
particles/mit_star.json. Each frame is a four-pointed star (long vertical and horizontal points, short diagonal ones) with
a soft round glow; the points grow and shrink over the frames, so played in order it twinkles.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.join('src', 'main', 'resources', 'assets', 'otherside')
FRAMES = 6
SIZE = 16


def star(t):
    """One frame; t in 0..1 (0: points short, 1: points long)."""
    img = Image.new('RGBA', (SIZE, SIZE))
    px = img.load()
    c = (SIZE - 1) / 2.0
    long_pt = 3.8 + 3.6 * t
    short_pt = 1.6 + 1.4 * (1.0 - t)
    for y in range(SIZE):
        for x in range(SIZE):
            a = 0.0
            for sx in range(3):  # 3x3 supersampling
                for sy in range(3):
                    dx = x + (sx + 0.5) / 3.0 - 0.5 - c
                    dy = y + (sy + 0.5) / 3.0 - 0.5 - c
                    ax, ay = abs(dx), abs(dy)
                    r = math.hypot(dx, dy)
                    # a star point is a thin diamond: |across| / width + |along| / length <= 1
                    v = max(1.0 - (ax / 1.15 + ay / long_pt), 1.0 - (ay / 1.15 + ax / long_pt))
                    u, w = (dx + dy) / math.sqrt(2), (dx - dy) / math.sqrt(2)
                    v = max(v, 1.0 - (abs(u) / 0.8 + abs(w) / short_pt), 1.0 - (abs(w) / 0.8 + abs(u) / short_pt))
                    core = 1.0 if v > 0 else 0.0
                    glow = max(0.0, 1.0 - r / (2.4 + 1.2 * t)) ** 2 * 0.55
                    a += max(core, glow) / 9.0
            if a > 0.01:
                # the middle is white, the points' ends pale cyan (multiplied by the particle's own colour)
                edge = min(1.0, math.hypot(x - c, y - c) / 6.0)
                px[x, y] = (int(255 - 70 * edge), 255, 255, int(255 * min(1.0, a)))
    return img


if __name__ == '__main__':
    names = []
    for i in range(FRAMES):
        t = 0.5 - 0.5 * math.cos(math.pi * i / (FRAMES - 1))
        name = 'mit_star_%d' % i
        star(t).save(os.path.join(ROOT, 'textures', 'particle', name + '.png'))
        names.append('otherside:' + name)
    with open(os.path.join(ROOT, 'particles', 'mit_star.json'), 'w', encoding='utf-8') as f:
        json.dump({'textures': names}, f, indent=2)
        f.write('\n')
    print('wrote', len(names), 'frames')
