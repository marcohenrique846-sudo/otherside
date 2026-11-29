"""1.69.0: the Overworld in the Star Atlas drawn like the Earth seen from space (it was mostly yellow-green land): deep blue
oceans over most of it, green continents with brown and tan dry lands, white polar caps, swirls of white cloud and a thin
blue haze at the rim. 128 x 128, written to textures/gui/star_atlas/planet_overworld.png.

    python tools/overworld_planet_169.py
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import clamp, mix, noise, save_png  # noqa: E402


def smooth(a, b, v):
    t = max(0.0, min(1.0, (v - a) / (b - a)))
    return t * t * (3 - 2 * t)


def earth(n=128):
    img = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    px = img.load()
    land = noise(23)
    detail = noise(57)
    dry = noise(91)
    cloud = noise(140)
    cloud2 = noise(177)
    for y in range(n):
        for x in range(n):
            sx = (x + 0.5 - n / 2) / (n / 2 - 1)
            sy = (y + 0.5 - n / 2) / (n / 2 - 1)
            d2 = sx * sx + sy * sy
            if d2 > 1.0:
                continue
            sz = math.sqrt(1.0 - d2)
            # the globe tilted a little, so its lands curve round it
            tx, ty, tz = sx, sy * 0.92 + sz * 0.38, sz * 0.92 - sy * 0.38
            h = land(tx, ty, tz) + detail(tx * 2.1, ty * 2.1, tz * 2.1) * 0.35
            lat = abs(ty)
            if h > 1.55:  # (about 30% of the globe)
                # land: green, browner and drier inland and toward the tropics' deserts, darker green in the wet
                wet = dry(tx * 1.5, ty * 1.5, tz * 1.5)
                green = mix((46, 104, 44), (82, 128, 58), smooth(-0.5, 0.6, wet))
                desert = mix((150, 122, 78), (196, 170, 116), smooth(0.0, 1.0, detail(tx * 3, ty * 3, tz * 3)))
                c = mix(green, desert, smooth(0.35, 1.1, -wet + (0.35 - abs(lat - 0.3)) * 1.2))
                c = mix(c, (112, 98, 80), smooth(2.3, 2.9, h) * 0.6)  # highlands
            else:
                # sea: deep far out, lighter and greener near the coast
                c = mix((8, 28, 82), (20, 62, 140), smooth(-1.0, 1.4, h))
                c = mix(c, (40, 120, 160), smooth(1.3, 1.55, h) * 0.55)
            # polar ice
            ice = smooth(0.80, 0.86, lat + detail(tx * 2, ty * 2, tz * 2) * 0.04)
            c = mix(c, (232, 240, 248), ice)
            # lit from the top left, before the clouds so they catch the light the same
            light = max(0.0, -0.5 * sx - 0.55 * sy + 0.67 * sz)
            shade = 0.14 + 0.98 * light
            # clouds: swirled bands, thin and broken
            sw = 0.45 * math.sin(ty * 7.0 + tx * 2.0)
            cl = cloud(tx * 1.3 + sw, ty * 3.2, tz * 1.3 - sw) + cloud2(tx * 4.5, ty * 6.0, tz * 4.5) * 0.45
            cov = smooth(1.05, 1.9, cl) * 0.88
            c = mix(c, (245, 248, 252), cov)
            c = tuple(v * shade for v in c)
            # a thin blue haze at the rim, brightest on the lit side
            rim = max(0.0, 1.0 - sz * 3.0)
            c = mix(c, (120, 180, 255), rim * (0.35 + 0.55 * light / max(0.05, shade)) * 0.75)
            edge = 1.0 if d2 < 0.94 else max(0.0, (1.0 - d2) / 0.06)
            px[x, y] = tuple(clamp(v) for v in c) + (clamp(255 * edge),)
    return img


if __name__ == '__main__':
    img = earth()
    if len(sys.argv) > 1:
        img.resize((384, 384), Image.NEAREST).save(sys.argv[1])
    else:
        save_png(img, 'gui/star_atlas/planet_overworld.png')
