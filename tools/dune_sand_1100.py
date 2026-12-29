#!/usr/bin/env python3
"""1.100.0: the texture of the sand that flies round the Dune Guardian (client/renderer/GuardianSand): above, streaks of blown
sand, soft at both edges, that go on from the right side to the left; below, four tones of grain."""
import os
from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
TONES = [(247, 226, 168), (230, 196, 128), (205, 160, 92), (166, 116, 66)]


def h(*k):
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
# streaks: each a run of texels along a row, its ends thinner
for k in range(46):
    row = 1 + int(h(k, 1) * 22)
    start, long = int(h(k, 2) * 64), 8 + int(h(k, 3) * 26)
    middle = 1 - abs(row - 11.5) / 12
    tone = TONES[int(h(k, 4) * 3.2)]
    for i in range(long):
        t = i / (long - 1)
        a = int(235 * min(1, 4 * t * (1 - t) + 0.15) * (0.25 + 0.75 * middle))
        x = (start + i) % 64
        y = row + (1 if i > long * 0.6 and h(k, 5) > 0.5 else 0)
        if a > img.getpixel((x, y))[3]:
            img.putpixel((x, y), tone + (a,))
for t, tone in enumerate(TONES):
    for x in range(8):
        for y in range(8):
            img.putpixel((t * 8 + x, 24 + y), tone + (255,))
img.save(os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity/dune_sand.png'))
