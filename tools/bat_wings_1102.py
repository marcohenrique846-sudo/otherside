"""1.102.0: the skin of the Bat Wings (client/model/BatWingsModel.java): three webs of 16 by 32, wrist at the top and free edge at the foot, a finger
down each side; the inner skin beside them; the bones' strip (dark horn) under them. And the light of its veins, crimson turning to the
Vesperite's violet towards the wrist.

    python tools/bat_wings_1102.py
"""
import math
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets', 'otherside', 'textures', 'entity')
rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
SKIN = [rgb(c) for c in ('1a0612', '320a1c', '541024', '7a162a', '9e1f30', 'c03a42')]
BONE = [rgb(c) for c in ('120a12', '261620', '3c2630', '5a3c40')]
CLAW = [rgb(c) for c in ('6e5a4c', 'a8947a', 'd8c8a4', 'f2e8cc')]


def veins(tile):
    """Lines of a web's veins: from its fingers, near the wrist, bending down to the free edge; each one forks."""
    out = {}
    starts = [[(0, 6, 5.0), (15, 4, 10.0), (0, 14, 3.0), (15, 15, 12.5)], [(0, 4, 6.0), (15, 8, 11.0), (15, 17, 12.0), (0, 18, 3.5)],
              [(0, 9, 4.5), (15, 5, 9.5), (0, 19, 4.0), (15, 18, 12.0)], [(4, 0, 3.0), (9, 0, 8.0), (13, 0, 12.5), (15, 12, 11.0)]][tile]
    for x0, y0, x1 in starts:
        for y in range(y0, 30):
            t = (y - y0) / (30 - y0)
            x = x0 + (x1 - x0) * math.sin(min(1.0, t * 1.5) * math.pi / 2) + math.sin(y * 0.55 + x0 + tile) * 0.5
            out[(int(round(x)), y)] = 1.0 - 0.55 * t
            if t > 0.55:                                                # the fork
                f = x + (1 if x1 < 8 else -1) * (t - 0.55) * 7
                out.setdefault((int(round(f)), y), 0.5 - 0.3 * t)
    return {k: v for k, v in out.items() if 0 <= k[0] < 16}


def main():
    skin, light = Image.new('RGBA', (64, 64)), Image.new('RGBA', (64, 64))
    for tile in range(4):
        lines = veins(tile)
        for y in range(32):
            for x in range(16):
                side = min(x, 15 - x)
                # lit in the hollow of each web, dark along the fingers and at the wrist, and in soft folds down it
                fold = math.sin((x + 0.5) * math.pi / 16) ** 0.7
                t = 1.1 + 2.3 * fold * min(1.0, 0.45 + y / 26) - (0.7 if side == 0 else 0) + (0.45 if (x + y // 5 + tile) % 5 == 0 else 0)
                if y >= 30:
                    t = 0.4 if y == 31 else 4.6                         # the free edge: a light thread and a dark rim
                elif y >= 27:
                    t -= 0.7
                v = lines.get((x, y), 0)
                if v and y < 30:
                    t = 4.2 if v > 0.6 else 3.6
                skin.putpixel((tile * 16 + x, y), SKIN[max(0, min(5, int(t + 0.5)))])
                glow = v if y < 30 else 0.55 if y == 30 else 0
                if glow:
                    k = min(1.0, y / 22)
                    c = [a + (b - a) * k for a, b in zip((190, 70, 255), (255, 34, 58))]
                    light.putpixel((tile * 16 + x, y), tuple(int(a * glow) for a in c) + (255,))
    for y in range(4):
        for x in range(64):
            claw = 36 <= x < 64
            ramp = CLAW if claw else BONE
            t = (3, 2, 1, 2)[y] - (1 if x % 9 == 8 and not claw else 0)
            if claw and x < 38:
                t = 0
            skin.putpixel((x, 32 + y), ramp[max(0, t)])
    skin.save(os.path.join(OUT, 'bat_wings.png'))
    light.save(os.path.join(OUT, 'bat_wings_glow.png'))


if __name__ == '__main__':
    main()
