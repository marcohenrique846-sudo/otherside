"""1.105.0: the textures of the Ember Fen and of the Eden's caves, 16 x 16, with the brushes of tools/eden_1104_textures.py and palettes of
their own. Called by tools/ember_1105_assets.py; by itself it draws a sheet of them all:

    python tools/ember_1105_textures.py sheet.png
"""
import io
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import eden_1104_textures as eden  # noqa: E402
from eden_1104_textures import Tile, art, noise, spread  # noqa: E402

BARK = ['1f1018', '33191f', '4a2426', '633130', '7f4239']
GLOW = ['a62a14', 'e0521c', 'ff8f2e', 'ffd06a']
HEART = ['5a1a1c', '84282a', 'a53a32', 'c0523d', 'd8704c']
PLANK = ['4c171c', '732428', '8f3230', 'aa443a', 'c55f48']
LEAF = ['5e0f1e', '861524', 'ab1f28', 'cf302b', 'ec5233', 'ff8a4c']
STONE = ['2a161d', '3b1f26', '4d2a2f', '61373a', '784848']
TURF = ['5a1020', '7f1826', 'a3242b', 'c23a30', 'e25c3c']
MUD = ['3b1a1b', '522523', '69322b', '834438']
ROSE = ['8f2f5c', 'c24a72', 'ec7691', 'ffa9b0', 'ffe0d6']


class Palette:
    """The brushes of the Eden with other colours in them."""

    def __init__(self, **colours):
        self.colours = colours

    def __enter__(self):
        self.was = {k: getattr(eden, k) for k in self.colours}
        for k, v in self.colours.items():
            setattr(eden, k, v)

    def __exit__(self, *_):
        for k, v in self.was.items():
            setattr(eden, k, v)


def log_side():
    """Plates of black bark, and between them the fire the tree has in it."""
    t = Tile(BARK[2])
    shade = noise(61, 4, 3)
    for y in range(16):
        for x in range(16):
            v = shade(x, y)
            t.put(x, y, BARK[1] if v < 0.34 else BARK[2] if v < 0.68 else BARK[3])
    r = random.Random(9)
    for x0, sway, lit in ((1, 1.1, ((2, 7), (12, 15))), (6, 0.9, ((0, 2), (8, 13))), (11, 1.2, ((3, 9),))):
        ph = r.random() * 6.28
        for y in range(16):
            x = x0 + round(math.sin(y / 16 * 6.283 + ph) * sway)
            t.put(x - 1, y, BARK[3] if y % 7 else BARK[4])
            t.put(x + 1, y, BARK[0])
            hot = any(a <= y < b for a, b in lit)
            edge = any(y in (a, b - 1) for a, b in lit)
            t.put(x, y, GLOW[0] if hot and edge else GLOW[1 if y % 3 else 2] if hot else BARK[0])
    for x, y, n in ((3, 4, 2), (8, 11, 2), (13, 1, 2), (3, 12, 2), (9, 4, 2), (14, 9, 2)):
        for i in range(n):
            t.put(x + i, y, BARK[4])
            t.put(x + i, y + 1, BARK[1])
    return t


def log_top():
    with Palette(BARK=BARK, HEART=HEART):
        t = eden.log_top()
    for x, y, c in ((7, 7, 2), (8, 7, 3), (7, 8, 2), (8, 8, 2), (6, 6, 1), (9, 6, 1), (9, 9, 1), (6, 9, 1), (5, 5, 0), (10, 10, 0), (10, 5, 0), (11, 4, 0), (4, 11, 0), (5, 10, 0)):
        t.put(x, y, GLOW[c])
    return t


def leaves():
    with Palette(LEAF=LEAF):
        return eden.leaves()


def stone():
    """Angular and dark: plates with a lit upper edge."""
    t = Tile(STONE[2])
    a = noise(71, 4, 5)
    for y in range(16):
        for x in range(16):
            v = a(x, y)
            t.put(x, y, STONE[1] if v < 0.32 else STONE[2] if v < 0.66 else STONE[3])
    for x, y, n in ((1, 1, 4), (9, 3, 5), (4, 6, 4), (12, 8, 4), (1, 10, 5), (8, 12, 4), (14, 14, 4), (6, 15, 3)):
        for i in range(n):
            t.put(x + i, y, STONE[4] if i < n - 1 else STONE[3])
            t.put(x + i + 1, y + 1, STONE[1] if i < n - 1 else STONE[0])
        t.put(x + n, y, STONE[0])
    return t


def veined():
    t = stone()
    # two cracks, each going on where the next block's begins
    for path in (((0, 3), (1, 3), (2, 4), (3, 4), (4, 5), (5, 5), (5, 6), (6, 7), (7, 7), (8, 6), (9, 6), (10, 5), (11, 5), (12, 4), (13, 4), (14, 3), (15, 3)),
                 ((7, 7), (7, 8), (6, 9), (6, 10), (7, 11), (8, 12), (8, 13), (7, 14), (7, 15), (7, 0), (8, 1), (9, 2), (9, 3), (10, 4), (10, 5)),
                 ((6, 10), (5, 11), (4, 11), (3, 12), (2, 12)), ((12, 4), (13, 5), (13, 6), (14, 7)), ((8, 12), (9, 12), (10, 13), (11, 13))):
        for i, (x, y) in enumerate(path):
            t.put(x, y + 1, GLOW[0])
            t.put(x, y, GLOW[1 if i % 4 in (0, 3) else 2])
    for x, y in ((7, 7), (6, 7), (10, 5), (8, 12)):
        t.put(x, y, GLOW[3])
    return t


def turf_top():
    with Palette(TURF=TURF):
        t = eden.turf_top()
    for x, y in ((3, 5), (11, 2), (13, 11), (6, 13)):
        t.put(x, y, GLOW[2])
    return t


def turf_side():
    t = stone()
    fall = (5, 4, 3, 5, 6, 4, 3, 4, 6, 7, 5, 4, 3, 3, 5, 6)
    for x, n in enumerate(fall):
        for y in range(n):
            t.put(x, y, TURF[4] if y == 0 and x % 4 in (0, 1) else TURF[3] if y < 1 + x % 2 else TURF[1] if y == n - 1 else TURF[2])
        t.put(x, n, STONE[0])
    return t


def mud():
    t = Tile(MUD[1])
    a = noise(83, 3, 4)
    for y in range(16):
        for x in range(16):
            v = a(x, y)
            t.put(x, y, MUD[0] if v < 0.27 else MUD[1] if v < 0.62 else MUD[2])
    for i, (x, y) in enumerate(spread(8, 7, 5.0)):
        t.put(x, y, MUD[3])
        t.put(x + 1, y, MUD[3])
        t.put(x + 2, y, MUD[2])
        t.put(x, y + 1, MUD[0])
        t.put(x + 1, y + 1, MUD[0])
    return t


def grass():
    with Palette(LEAF=['3c0a16', '5e0f1e', '861524', 'ab1f28', 'd8422e', 'ff9a4a']):
        return eden.blades(4, ((3, 2, 6), (6, 6, 4), (9, 10, 5), (12, 14, 7), (5, 3, 9), (8, 8, 2), (10, 12, 3), (13, 15, 10), (2, 0, 9), (7, 5, 7), (11, 11, 8)))


BLOOM = """
................
.......a........
......aba.......
....a.bcb.a.....
...aba.cdc.ba...
...bcbcddcbcb...
....bcdeedcb....
...abcdeedcba...
....abcddcba....
.....abccba.....
.......gk.......
..k....g....k...
..gk...gk..kg...
...gg..g..gg....
.....g.gkg......
......ggk.......
"""

CLUSTER = """
................
................
.......d........
......dec.......
......dcb...d...
...d..dcb..dc...
..dcb.ecb..cb...
..ecb.dcb.dcb...
..dcb.dcbadcb...
d.dcbadcbaecb.d.
ecbcbadcbadcbdcb
dcbdbaecbadcbecb
dcbcbadcbacbadcb
.cbcbaccbacbacb.
..abbaabbaabaab.
...aaaaaaaaaaa..
"""


def crystal():
    """Facets of light: each a plane with its own tone, lit along its upper edge and dark along its lower one."""
    t = Tile(ROSE[2])
    points = [(2, 2, 3), (8, 4, 1), (13, 1, 2), (4, 9, 2), (11, 9, 3), (15, 7, 1), (1, 14, 1), (7, 14, 3), (13, 14, 2)]

    def cell(x, y):
        # (longer than wide, and leaning, as crystals grow)
        def far(p):
            dx, dy = (x - p[0] + 8) % 16 - 8, (y - p[1] + 8) % 16 - 8
            return (dx + dy * 0.35) ** 2 * 1.5 + dy * dy * 0.75
        return min(range(len(points)), key=lambda i: far(points[i]))
    for y in range(16):
        for x in range(16):
            i = cell(x, y)
            c = points[i][2]
            if cell((x - 1) % 16, y) != i or cell(x, (y - 1) % 16) != i:
                c = min(4, c + 1)
            elif cell((x + 1) % 16, y) != i or cell(x, (y + 1) % 16) != i:
                c = max(0, c - 1)
            t.put(x, y, ROSE[c])
    return t


def ore(jar, what):
    """The dawnstone with the game's own gems in it: what in the game's ore is not its stone."""
    t = eden.stone()
    of = Image.open(io.BytesIO(jar.read(f'assets/minecraft/textures/block/{what}_ore.png'))).convert('RGB')
    plain = Image.open(io.BytesIO(jar.read('assets/minecraft/textures/block/stone.png'))).convert('RGB')
    greys = {plain.getpixel((x, y)) for x in range(16) for y in range(16)}
    mark = [[False] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            r, g, b = of.getpixel((x, y))
            if (r, g, b) not in greys and (max(r, g, b) - min(r, g, b) > 14 or max(r, g, b) < 72 or min(r, g, b) > 150):
                mark[y][x] = True
                # (the pale grains of iron would be lost on so pale a stone)
                rust = '8a4e38' if max(r, g, b) < 150 else 'b87452' if max(r, g, b) < 200 else 'dc9a70'
                t.put(x, y, rust if what == 'iron' else '%02x%02x%02x' % (r, g, b))
    for y in range(16):
        for x in range(16):
            if not mark[y][x] and (mark[(y - 1) % 16][x] or mark[y][(x - 1) % 16]):
                t.put(x, y, eden.STONE[0])
    return t


def puffs():
    """Four wisps of steam: no edge anywhere, thin and uneven, as mist is, drawn out upwards."""
    out = {}
    n = 32
    for k in range(4):
        im = Image.new('RGBA', (n, n))
        r = random.Random(40 + k)
        waves = [(r.uniform(0.18, 0.62), r.uniform(0.12, 0.45), r.uniform(0, 6.3)) for _ in range(7)]
        balls = [(n / 2 + r.uniform(-5, 5), n / 2 + r.uniform(-6, 6), r.uniform(4.2, 6.4)) for _ in range(5)]
        for y in range(n):
            for x in range(n):
                a = sum(math.exp(-((x - bx) ** 2 / (br * br) + (y - by) ** 2 / (1.5 * br * br))) for bx, by, br in balls) / 2.6
                torn = sum(math.sin(x * wx + y * wy + at) for wx, wy, at in waves) / 7
                a *= max(0.0, 0.72 + 0.75 * torn)
                # (nothing of it reaches the sides of the picture)
                edge = max(0.0, 1 - (math.hypot(x - 15.5, y - 15.5) / 15.5) ** 2)
                a = min(0.86, a * edge)
                im.putpixel((x, y), (246, 242, 240, round(255 * a)))
        out[f'particle/steam_{k}'] = im
    return out


def all_textures(jar):
    flower = {'a': GLOW[0], 'b': GLOW[1], 'c': GLOW[2], 'd': GLOW[3], 'e': 'fff3c4', 'g': '5e2a22', 'k': '3a1820'}
    wood = {'h': LEAF[5], 'l': LEAF[4], 'm': LEAF[3], 'd': LEAF[1], 't': GLOW[1], 'b': BARK[1]}
    out = {'block/emberwood_log': log_side(), 'block/emberwood_log_top': log_top(), 'block/emberwood_leaves': leaves(), 'block/emberwood_sapling': art(eden.SAPLING, wood),
           'block/emberstone': stone(), 'block/veined_emberstone': veined(), 'block/ember_turf_top': turf_top(), 'block/ember_turf_side': turf_side(), 'block/ember_mud': mud(),
           'block/ember_grass': grass(), 'block/ember_bloom': art(BLOOM, flower), 'block/rose_crystal_block': crystal(),
           'block/rose_crystal_cluster': art(CLUSTER, dict(zip('abcde', ROSE)))}
    with Palette(BARK=BARK, HEART=HEART, PLANK=PLANK):
        out |= {'block/stripped_emberwood_log': eden.stripped_side(), 'block/stripped_emberwood_log_top': eden.log_top(False), 'block/emberwood_planks': eden.planks(),
                'block/emberwood_door_top': eden.door(True), 'block/emberwood_door_bottom': eden.door(False), 'block/emberwood_trapdoor': eden.trapdoor(), 'item/emberwood_door': eden.door_icon()}
    for what in ('coal', 'iron', 'gold', 'diamond'):
        out[f'block/dawnstone_{what}_ore'] = ore(jar, what)
    return out


def save(jar):
    images = {k: v.image() for k, v in all_textures(jar).items()} | puffs()
    for name, img in images.items():
        path = os.path.join(eden.T, *name.split('/')) + '.png'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)


if __name__ == '__main__':
    from violet_1102_assets import JAR
    tiles = all_textures(JAR)
    plants = ('sapling', 'grass', 'bloom', 'cluster', 'door', 'trapdoor')
    sheet = Image.new('RGBA', (8 * 200, (len(tiles) + 4 + 7) // 8 * 200), (120, 150, 150, 255))
    for i, (name, one) in enumerate([(k, v.image()) for k, v in tiles.items()] + list(puffs().items())):
        if 'puff' in name or 'steam' in name or any(s in name for s in plants):
            one = one.resize((192, 192), Image.NEAREST)
        else:
            big = Image.new('RGBA', (48, 48))
            for k in range(9):
                big.paste(one, (k % 3 * 16, k // 3 * 16))
            one = big.resize((192, 192), Image.NEAREST)
        sheet.alpha_composite(one, (i % 8 * 200 + 4, i // 8 * 200 + 4))
    sheet.save(sys.argv[1])
