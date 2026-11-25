"""Paints the Arcane Tentacles spell's skin (1.63.0): textures/entity/arcane_tentacle.png and its glow.

The tube is drawn with six faces round it: u = face / 6 across the width, v from the root (0) to the tip (1).
Faces 0..2 are the back (dark violet, scaled), faces 3..5 the belly (paler, with suckers). The glow lights the
suckers, a thin seam down the back and rune bands that thin out toward the tip.
Run from the repository root: python tools/spell_tentacle_163_assets.py
"""
import math
import os

from PIL import Image

W, H = 48, 192
FACE = W // 6
OUT = 'src/main/resources/assets/otherside/textures/entity'


def h(x, y, k=0):
    """A stable little hash in 0..1."""
    v = (x * 73856093) ^ (y * 19349663) ^ (k * 83492791)
    v = (v ^ (v >> 13)) * 1274126177
    return ((v ^ (v >> 16)) & 0xFFFF) / 65535.0


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


BACK_DARK = (34, 12, 58)
BACK = (70, 28, 112)
BELLY = (150, 96, 196)
SUCKER_RIM = (196, 150, 232)
SUCKER = (92, 40, 140)


def main():
    skin = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    glow = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    sp, gp = skin.load(), glow.load()
    for y in range(H):
        v = y / (H - 1)
        for x in range(W):
            face = x // FACE
            fx = (x % FACE + 0.5) / FACE
            belly = face >= 3
            # rounded shading across each face, and darker toward the root
            shade = 0.78 + 0.22 * math.sin(fx * math.pi)
            base = mix(BACK_DARK, BACK, 0.55 + 0.45 * v) if not belly else mix(BACK, BELLY, 0.7)
            # scales on the back: little overlapping arcs
            if not belly:
                row = y // 6
                sx = (x + (row % 2) * 4) % 8
                arc = abs((sx - 3.5) / 3.5) ** 2 + ((y % 6) / 6.0)
                if arc > 0.95:
                    shade *= 0.8
            n = 0.92 + 0.12 * h(x, y)
            c = tuple(min(255, int(ch * shade * n)) for ch in base)
            g = None
            if belly:
                # suckers in pairs down the belly, smaller toward the tip
                period = 14 - int(6 * v)
                cy = (y // period) * period + period / 2.0
                cx = (face - 3) * FACE + FACE / 2.0 + (1.5 if face == 4 else 0.0)
                r = 3.2 * (1.0 - 0.55 * v)
                d = math.hypot((x % (3 * FACE)) - cx + 0.5, y - cy)
                if face != 4 and d < r:
                    c = mix(SUCKER_RIM, SUCKER, max(0.0, 1.0 - d / r) ** 0.7)
                    if d < r * 0.55:
                        g = (200, 120, 255, 255)
            else:
                # a seam of light down the middle of the back
                if face == 1 and abs(fx - 0.5) < 0.13:
                    g = (170, 90, 255, 255)
                    c = mix(c, (120, 60, 190), 0.6)
            # rune bands round the tentacle, closer near the root
            band = (y + 6) % 24
            if band < 2 and v < 0.85 and (h(x // 2, y // 24, 3) > 0.35):
                g = (230, 160, 255, 255)
                c = mix(c, (190, 120, 240), 0.5)
            sp[x, y] = c + (255,)
            if g is not None:
                gp[x, y] = g
    os.makedirs(OUT, exist_ok=True)
    skin.save(os.path.join(OUT, 'arcane_tentacle.png'))
    glow.save(os.path.join(OUT, 'arcane_tentacle_glow.png'))
    print('ok')


if __name__ == '__main__':
    main()
