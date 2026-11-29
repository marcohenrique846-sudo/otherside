"""The Fountain Island's aurora (1.71.0): the texture of its curtains.

Run from the project root: python tools/fountain_aurora_171.py

Writes textures/environment/fountain_aurora.png (128x64, white; the curtains are tinted by their vertex colours). Across
(u, along the curtain) it is streaked with rays of light of different strength that tile; down (v) it is the curtain's glow:
0 at the top, rising slowly to its brightest a little above the bottom edge, then a quick soft edge (an aurora's lower edge is
sharp, its top fades out).
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join('src', 'main', 'resources', 'assets', 'otherside', 'textures', 'environment', 'fountain_aurora.png')
W, H = 128, 64

if __name__ == '__main__':
    rng = random.Random(171)
    # rays: a sum of a few tiling waves plus sharp thin streaks
    waves = [(k, rng.random() * math.tau, rng.uniform(0.15, 0.35)) for k in (3, 5, 8, 13, 21)]
    streaks = [(rng.random() * W, rng.uniform(0.6, 2.2), rng.uniform(0.3, 0.8)) for _ in range(18)]
    img = Image.new('RGBA', (W, H))
    px = img.load()
    for x in range(W):
        ray = 0.45
        for k, ph, amp in waves:
            ray += amp * math.sin(math.tau * k * x / W + ph)
        for cx, width, amp in streaks:
            d = min(abs(x - cx), W - abs(x - cx))
            ray += amp * math.exp(-(d / width) ** 2)
        ray = max(0.1, min(1.0, ray))
        for y in range(H):
            v = y / (H - 1)
            body = v ** 1.8  # fades out upward
            edge = min(1.0, (1.0 - v) / 0.08)  # the soft lower edge
            a = body * edge * (0.35 + 0.65 * ray)
            px[x, y] = (255, 255, 255, int(255 * max(0.0, min(1.0, a))))
    img.save(OUT)
    print('wrote', OUT)
