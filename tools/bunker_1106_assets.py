"""1.106.0: what the flesh bunker is built of and furnished with (flesh/Bunker): textures, models, loot, tags, names.

    python tools/bunker_1106_assets.py            (from the root of the repository)
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import flora_1101_assets as flora  # noqa: E402
from flesh_1106_assets import BLOOD, noise, ramp, rgb  # noqa: E402
from flora_1101_assets import A, D, write  # noqa: E402

BLOCK = os.path.join(A, 'textures', 'block')
STONE = ['33353f', '474a55', '5d616b', '737880', '8b9095', 'a3a7a8', 'babcb8']
PALE = ['6c7684', '98a2ab', 'bcc4c8', 'd6dbda', 'e9ebe6', 'f6f6ef']
METAL = ['23252e', '383c48', '525966', '6e7784', '929ba3', 'b9c0c2', 'dfe3df']
DARK = ['111218', '1b1d26', '282b37', '373c4a', '4a5162']
YELLOW = ['5e3a0c', '94600f', 'cf9316', 'f0bb26', 'fddc55', 'fff1a0']
GREEN = ['16302a', '20493c', '2f6a50', '4a8f68', '74b583', 'a7d6a4']


def put(name, a, folder=BLOCK):
    Image.fromarray(np.clip(a, 0, 255).astype('uint8'), 'RGBA').save(os.path.join(folder, name + '.png'))


def solid(c):
    return np.dstack([c, np.full(c.shape[:2], 255)])


def wrap(cell, seed):
    """Noise of 16 x 16 that meets itself at its edges."""
    n = 16 // cell
    g = np.random.default_rng(seed).random((n, n))
    ys, xs = np.mgrid[0:16, 0:16] / cell
    x0, y0 = xs.astype(int), ys.astype(int)
    fx, fy = xs - x0, ys - y0
    at = lambda y, x: g[y % n, x % n]  # noqa: E731
    return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


def bricks():
    for kind in range(4):
        n = wrap(4, 3 + kind) * 0.6 + wrap(2, 13 + kind) * 0.4
        v = np.zeros((16, 16))
        for y in range(16):
            row = y // 8
            for x in range(16):
                u = (x + 8 * row) % 16
                yy = y % 8
                tone = 0.44 + 0.07 * ((row * 7 + kind) % 3 - 1)
                v[y, x] = tone + (n[y, x] - 0.5) * 0.20
                if yy == 0:
                    v[y, x] += 0.16
                if yy == 6 or u == 14:
                    v[y, x] -= 0.12
                if yy == 7 or u == 15:
                    v[y, x] = 0.10 + 0.05 * (n[y, x] > 0.5)
        c = ramp(np.clip(v, 0, 0.99), STONE)
        if kind == 2:
            for x, y in [(4, 1), (5, 2), (5, 3), (6, 4), (6, 5), (7, 6), (9, 9), (10, 10), (10, 11), (11, 12), (3, 3), (4, 3)]:
                c[y, x] = rgb(STONE[0])
                c[y + 1, x] = c[y + 1, x] * 1.12
        if kind == 3:
            # damp that ran down from a joint
            for x, top, end in [(3, 1, 7), (4, 1, 10), (5, 1, 6), (11, 0, 5), (12, 0, 8)]:
                for y in range(top, end):
                    c[y, x] = c[y, x] * np.array([0.72, 0.74, 0.70])
        put('bunker_bricks' + ('' if kind == 0 else '_%d' % kind), solid(c))


def tiles():
    for kind in range(3):
        v = np.zeros((16, 16))
        n = wrap(4, 70 + kind)
        for y in range(16):
            for x in range(16):
                tx, ty = x % 8, y % 8
                one = ((x // 8) + (y // 8) * 2 + kind) % 4
                v[y, x] = 0.70 + 0.05 * (one - 1.5) * 0.7 + (n[y, x] - 0.5) * 0.10
                if ty == 0 or tx == 0:
                    v[y, x] += 0.12
                if ty == 7 or tx == 7:
                    v[y, x] = 0.20 if ty == 7 else 0.27
                elif ty == 6 or tx == 6:
                    v[y, x] -= 0.10
        c = ramp(np.clip(v, 0, 0.99), PALE)
        if kind == 1:
            for x, y in [(2, 9), (3, 10), (4, 10), (5, 11), (5, 12), (6, 13)]:
                c[y, x] = rgb(PALE[0])
        put('lab_tiles' + ('' if kind == 0 else '_%d' % kind), solid(c))


def hazard():
    n = wrap(4, 90) * 0.5 + wrap(2, 91) * 0.5
    c = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            k = (x + y) % 16
            if k < 8:
                i = 3 + (n[y, x] > 0.62) - (n[y, x] < 0.30) - (k == 7)
                c[y, x] = rgb(YELLOW[i])
            else:
                c[y, x] = rgb(DARK[1 + (n[y, x] > 0.55) + (k == 8)])
            if n[y, x] > 0.80:
                c[y, x] = rgb(STONE[3])                                                                  # worn through
    put('lab_hazard', solid(c))


def glass():
    """Blue as deep water, a pale thin frame, a few bubbles that rise."""
    a = np.zeros((16, 16, 4))
    a[:] = (*rgb('6ab8d8'), 28)
    for i in range(16):
        for x, y, c in ((i, 0, 'c4dde2'), (0, i, 'b4d2da'), (i, 15, '8fb4c0'), (15, i, '86acba')):
            a[y, x] = (*rgb(c), 215)
    for x, y, alpha in [(4, 11, 90), (11, 5, 80)]:
        a[y, x] = (*rgb('d8f2f8'), alpha)
    for x, y in [(3, 4), (4, 3), (5, 2)]:
        a[y, x] = (*rgb('d8f2f8'), 130)
    put('tank_glass', a)


def stains():
    for kind in range(3):
        a = np.zeros((16, 16, 4))
        r = np.random.default_rng(120 + kind)
        ys, xs = np.mgrid[0:16, 0:16] + 0.5
        m = np.zeros((16, 16))
        for _ in range(5):
            x, y, s = r.uniform(5, 11), r.uniform(5, 11), r.uniform(1.6, 3.6)
            m = np.maximum(m, s - np.hypot(xs - x, ys - y))
        for _ in range(8):
            x, y, s = r.uniform(1, 15), r.uniform(1, 15), r.uniform(0.5, 1.1)
            m = np.maximum(m, s - np.hypot(xs - x, ys - y))
        v = np.clip(0.18 + m * 0.13 + (wrap(4, 130 + kind) - 0.5) * 0.25, 0, 0.62)
        put('blood_stain_%d' % kind, np.dstack([ramp(v, BLOOD), np.where(m > 0.05, 255, 0)]))


def swatches():
    """Plain sheets the furniture is cut from: metal, dark metal, yellow and green paint; a screen, a board of switches, a fuse box's door."""
    for name, colours, base, seed in (('lab_metal', METAL, 0.62, 200), ('lab_dark', DARK, 0.52, 201), ('lab_yellow', YELLOW, 0.60, 202), ('lab_green', GREEN, 0.55, 203), ('lab_red', BLOOD, 0.62, 204)):
        n = wrap(8, seed) * 0.5 + wrap(4, seed + 20) * 0.5
        v = base + (n - 0.5) * 0.22 - (np.arange(16)[:, None] - 7) * 0.012
        v[0] += 0.14
        v[15] -= 0.14
        put(name, solid(ramp(np.clip(v, 0, 0.99), colours)))
    # a screen: green traces on near black
    c = np.zeros((16, 16, 3))
    c[:] = rgb('0b1a1c')
    c[::2] = rgb('0e2224')
    wave = [9, 9, 8, 9, 10, 4, 12, 9, 9, 8, 9, 9, 5, 11, 9, 9]
    for x in range(16):
        c[wave[x], x] = rgb('7dffb0')
        lo, hi = sorted((wave[x], wave[(x + 1) % 16]))
        for y in range(lo + 1, hi):
            c[y, x] = rgb('2f9c6a')
    for x in range(1, 9):
        c[2, x] = rgb('2f9c6a')
    for x in range(1, 6):
        c[13, x] = rgb('e0504a')
    put('lab_screen', solid(c))
    # switches
    c = ramp(np.full((16, 16), 0.42) + (wrap(4, 240) - 0.5) * 0.1, METAL)
    for y in (2, 6, 10):
        for x in range(1, 15, 3):
            on = ['e0504a', 'f0bb26', '5fe08a', 'dfe3df', '4fb7e8'][(x // 3 * 2 + y) % 5]
            c[y:y + 2, x:x + 2] = rgb(on)
            c[y + 2, x:x + 2] = rgb(METAL[0])
            c[y, x] = np.minimum(np.array(rgb(on)) * 1.25 + 20, 255)
    c[14, 2:14] = rgb(METAL[1])
    put('lab_switches', solid(c))
    # the fuse box's door, a bolt of lightning in a yellow triangle on it
    c = ramp(np.full((16, 16), 0.58) + (wrap(4, 250) - 0.5) * 0.10, METAL)
    c[1, 1:15] = c[1:15, 1] = rgb(METAL[5])
    c[14, 1:15] = c[1:15, 14] = rgb(METAL[2])
    for i in range(6):
        for x in range(8 - i // 2 - 1, 8 + (i + 1) // 2 + 1):
            c[4 + i, x] = rgb(YELLOW[3])
    for x, y in [(8, 5), (7, 6), (7, 7), (8, 7), (8, 8)]:
        c[y, x] = rgb(DARK[0])
    c[11:13, 3:5] = rgb('5fe08a')
    c[11:13, 11:13] = rgb('e0504a')
    c[7:10, 13] = rgb(DARK[1])
    put('lab_panel', solid(c))
    # the barrel's side: hoops, and the sign of what is in it
    c = ramp(np.full((16, 16), 0.60) + (wrap(4, 260) - 0.5) * 0.14, YELLOW)
    for y in (0, 5, 10, 15):
        c[y] = rgb(YELLOW[4])
        c[(y + 1) % 16] = rgb(YELLOW[1])
    sign = ['..#..#..', '.#....#.', '.#.##.#.', '..####..', '.##..##.', '#.#..#.#', '#..##..#', '.##..##.']
    for y, row in enumerate(sign):
        for x, q in enumerate(row):
            if q == '#':
                c[4 + y, 4 + x] = rgb(DARK[0])
    put('biohazard_barrel', solid(c))
    c = ramp(np.full((16, 16), 0.45) + (wrap(4, 261) - 0.5) * 0.12, YELLOW)
    ys, xs = np.mgrid[0:16, 0:16] - 7.5
    c[np.abs(np.hypot(xs, ys) - 5.2) < 0.6] = rgb(YELLOW[1])
    c[3:5, 9:11] = rgb(DARK[1])
    put('biohazard_barrel_top', solid(c))
    # the tube: white, whiter along its middle
    c = np.zeros((16, 16, 3))
    c[:] = rgb('fdfff8')
    c[:, 0] = c[:, 15] = rgb(METAL[2])
    c[:, 1] = c[:, 14] = rgb('c8dce0')
    put('lab_tube', solid(c))
    put('lab_cloth', solid(ramp(0.5 + (wrap(4, 270) - 0.5) * 0.3, ['15202e', '1f3044', '2c445e', '3d5c7a'])))


# ------------------------------------------------------------------------------------------------------------------ models

def box(lo, hi, tex, over=None, rot=None, bright=0, skip=()):
    """A box whose faces are cut from a sheet at its own scale. {@code over}: other sheets, or the whole of one, for some faces."""
    dx, dy, dz = (hi[i] - lo[i] for i in range(3))
    sizes = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}
    faces = {}
    for f, (w, h) in sizes.items():
        if f in skip:
            continue
        t = (over or {}).get(f)
        w, h = min(w, 16), min(h, 16)
        u, v = (16 - w) / 2, 0 if f != 'down' else 16 - h
        faces[f] = {'uv': [0, 0, 16, 16], 'texture': '#' + t} if t else {'uv': [u, v, u + w, v + h], 'texture': '#' + tex}
    e = {'from': list(lo), 'to': list(hi), 'faces': faces}
    if rot:
        e['rotation'] = {'origin': rot[0], 'axis': rot[1], 'angle': rot[2]}
    if bright:
        e['neoforge_data'] = {'block_light': bright, 'sky_light': bright}
        e['shade'] = False
    return e


SHEETS = {'m': 'lab_metal', 'd': 'lab_dark', 'y': 'lab_yellow', 'g': 'lab_green', 's': 'lab_screen', 'k': 'lab_switches', 'p': 'lab_panel', 'b': 'biohazard_barrel', 't': 'biohazard_barrel_top',
          'l': 'lab_tube', 'c': 'lab_cloth', 'r': 'lab_red'}


def calm(elements):
    """The shader's wind knows a plant by the corners of its crossed sheets (at the very top or foot of a block, on its diagonals):
    what has a corner there is drawn in by a hair (ModUnitTest.testNoBlockModelSwaysLikeAPlant)."""
    def taken(e):
        for y in (e['from'][1], e['to'][1]):
            if 0.02 <= y / 16 % 1 <= 0.98:
                continue
            for x in (e['from'][0], e['to'][0]):
                for z in (e['from'][2], e['to'][2]):
                    dx, dz = abs(x / 16 - 0.5), abs(z / 16 - 0.5)
                    if 0.3 < dx < 0.48 and dz < 0.48 and abs(dx - dz) < 0.06:
                        return True
        return False
    for e in elements:
        if 'rotation' in e or not taken(e):
            continue
        if e['to'][1] % 16 == 0:
            e['to'] = [e['to'][0], e['to'][1] - 0.4, e['to'][2]]
        for _ in range(12):
            if not taken(e):
                break
            f, t = list(e['from']), list(e['to'])
            f[2] += 0.1 if f[2] < 8 else 0
            t[2] -= 0.1 if t[2] > 8 else 0
            f[2], t[2] = round(f[2], 2), round(t[2], 2)
            e['from'], e['to'] = f, t
        assert not taken(e), e


def model(name, particle, elements, **more):
    calm(elements)
    used = {face['texture'][1:] for e in elements for face in e['faces'].values()}
    write(os.path.join(A, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', **more,
                                                               'textures': {'particle': 'otherside:block/' + particle, **{k: 'otherside:block/' + v for k, v in SHEETS.items() if k in used}}, 'elements': elements})
    write(os.path.join(A, 'models', 'item', name + '.json'), {'parent': 'otherside:block/' + name})


def round_(lo, hi, r, tex, over=None):
    """Something round that stands: {@code r} its half width; eight sides of two boxes and two turned ones."""
    k = r * math.tan(math.pi / 8)
    out = []
    for a in (0, 45):
        rot = ([8, 8, 8], 'y', a) if a else None
        q = 0.01 if a else 0
        out.append(box([8 - r, lo, 8 - k], [8 + r, hi + q, 8 + k], tex, over, rot))
        out.append(box([8 - k, lo, 8 - r], [8 + k, hi + 2 * q, 8 + r], tex, over, rot))
    return out


def models():
    write(os.path.join(A, 'blockstates', 'bunker_bricks.json'), {'variants': {'': [{'model': 'otherside:block/bunker_bricks', 'weight': 10}, {'model': 'otherside:block/bunker_bricks_1', 'weight': 6},
                                                                                     {'model': 'otherside:block/bunker_bricks_2', 'weight': 1}, {'model': 'otherside:block/bunker_bricks_3', 'weight': 2}]}})
    write(os.path.join(A, 'blockstates', 'lab_tiles.json'), {'variants': {'': [{'model': 'otherside:block/lab_tiles', 'weight': 6}, {'model': 'otherside:block/lab_tiles_1', 'weight': 1}, {'model': 'otherside:block/lab_tiles_2', 'weight': 5}]}})
    for n in ('bunker_bricks', 'bunker_bricks_1', 'bunker_bricks_2', 'bunker_bricks_3', 'lab_tiles', 'lab_tiles_1', 'lab_tiles_2', 'lab_hazard'):
        write(os.path.join(A, 'models', 'block', n + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'otherside:block/' + n}})
    for n in ('lab_hazard', 'tank_glass'):
        write(os.path.join(A, 'blockstates', n + '.json'), {'variants': {'': {'model': 'otherside:block/' + n}}})
    write(os.path.join(A, 'models', 'block', 'tank_glass.json'), {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': 'otherside:block/tank_glass'}})
    for n in ('bunker_bricks', 'lab_tiles', 'lab_hazard', 'tank_glass'):
        write(os.path.join(A, 'models', 'item', n + '.json'), {'parent': 'otherside:block/' + n})
    # stairs and slabs
    three = {'bottom': 'otherside:block/bunker_bricks', 'top': 'otherside:block/bunker_bricks', 'side': 'otherside:block/bunker_bricks'}
    for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        write(os.path.join(A, 'models', 'block', 'bunker_brick_stairs' + suffix + '.json'), {'parent': 'minecraft:block/' + parent, 'textures': three})
    for suffix, parent in (('', 'slab'), ('_top', 'slab_top')):
        write(os.path.join(A, 'models', 'block', 'bunker_brick_slab' + suffix + '.json'), {'parent': 'minecraft:block/' + parent, 'textures': three})
    for n, like in (('bunker_brick_stairs', 'dawnstone_brick_stairs'), ('bunker_brick_slab', 'dawnstone_brick_slab')):
        s = open(os.path.join(A, 'blockstates', like + '.json'), encoding='utf-8').read()
        write(os.path.join(A, 'blockstates', n + '.json'), json.loads(s.replace(like, n).replace('dawnstone_bricks', 'bunker_bricks')))
        write(os.path.join(A, 'models', 'item', n + '.json'), {'parent': 'otherside:block/' + n})
    # the lamp, as it hangs from a ceiling (its tube along x); a row of them makes one long tube
    model('lab_lamp', 'lab_metal', [box([0, 14.5, 4], [16, 16, 12], 'm'), box([0, 13.5, 5], [16, 14.5, 11], 'd'),
                                    {**box([0, 11.5, 6], [16, 13.5, 10], 'l', bright=15)}], ambientocclusion=False)
    variants = {}
    for turned in ('false', 'true'):
        y = 90 if turned == 'true' else 0
        for facing, turn in {'down': {'y': y}, 'up': {'x': 180, 'y': y}, 'north': {'x': 90, 'y': 180}, 'south': {'x': 90}, 'west': {'x': 90, 'y': 90}, 'east': {'x': 90, 'y': 270}}.items():
            variants[f'facing={facing},turned={turned}'] = {'model': 'otherside:block/lab_lamp', **{k: v for k, v in turn.items() if v}}
    write(os.path.join(A, 'blockstates', 'lab_lamp.json'), {'variants': variants})
    facing = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

    def four(name):
        write(os.path.join(A, 'blockstates', name + '.json'), {'variants': {'facing=' + f: {'model': 'otherside:block/' + name, **({'y': y} if y else {})} for f, y in facing.items()}})
    # (all of them look to the north)
    model('lab_console', 'lab_metal', [
        box([0, 0, 3], [16, 8, 16], 'm'), box([1, 1, 2.6], [15, 7, 3], 'd'), box([0, 8, 11], [16, 15, 16], 'm'), box([1, 9, 10.8], [9, 14.4, 11], 'd', {'north': 's'}, bright=8),
        box([10, 9.4, 10.7], [15, 14, 11], 'd', {'north': 'k'}), box([0, 7.4, 2.6], [16, 8.6, 11.4], 'd', {'up': 'k'}, ([8, 8, 11], 'x', -22.5)),
        box([2, 15, 12.5], [3, 16, 13.5], 'y'), box([12, 15, 13], [14, 15.6, 15], 'd')])
    four('lab_console')
    model('lab_panel', 'lab_metal', [box([2, 1, 12.5], [14, 15, 16], 'm', {'north': 'p'}), box([1.5, 14.6, 12], [14.5, 15.4, 16], 'd'), box([4, -6, 14], [5.4, 1, 15.6], 'd'), box([10, -6, 14], [11, 1, 15.4], 'y'),
                                     box([6.5, 15, 14], [8.5, 22, 16], 'm')])
    four('lab_panel')
    model('biohazard_barrel', 'biohazard_barrel', [e for e in round_(0, 15.4, 5.8, 'b', {'north': 'b', 'south': 'b', 'east': 'b', 'west': 'b', 'up': 't', 'down': 't'})] + [box([9, 15.4, 4], [11, 16, 6], 'd')])
    four('biohazard_barrel')
    model('gas_cylinder', 'lab_green', round_(0, 18, 3.4, 'g') + round_(18, 20, 2.4, 'g') + [box([7.2, 20, 7.2], [8.8, 23, 8.8], 'm'), box([6, 22, 7.4], [10, 23.4, 8.6], 'y'), box([4, 12, 4.4], [12, 13.2, 11.6], 'd'),
                                                                                      box([8.6, 20.6, 7.5], [11, 21.6, 8.5], 'd')])
    four('gas_cylinder')
    model('lab_chair', 'lab_cloth', [box([4, 7.6, 4], [12, 9.6, 12], 'c'), box([4.4, 11, 11.4], [11.6, 19, 12.8], 'c', rot=([8, 11, 12], 'x', -22.5 / 2 * 0)), box([7.2, 8, 12], [8.8, 12, 13], 'd'), box([7.2, 2, 7.2], [8.8, 7.6, 8.8], 'm'),
                                     box([2.5, 1, 7.3], [13.5, 2, 8.7], 'd'), box([7.3, 1, 2.5], [8.7, 2, 13.5], 'd')]
          + [box([a, 0, b], [a + 1.4, 1.2, b + 1.4], 'd') for a, b in ((2.5, 7.3), (12.1, 7.3), (7.3, 2.5), (7.3, 12.1))]
          + [box([2.8, 11, 5], [4, 12, 11], 'd'), box([12, 11, 5], [13.2, 12, 11], 'd'), box([3, 9, 8], [3.8, 11, 9], 'm'), box([12.2, 9, 8], [13, 11, 9], 'm')])
    four('lab_chair')
    # a robot's arm that hangs: its foot on the ceiling, a shoulder, an arm bent at the elbow, three fingers
    model('lab_arm', 'lab_metal', round_(14, 16, 5, 'd') + [
        box([5.5, 10, 5.5], [10.5, 14, 10.5], 'm'), box([4.6, 10.6, 6.6], [11.4, 13, 9.4], 'd'),
        box([6, -3, 6.2], [10, 11, 9.8], 'm', rot=([8, 11, 8], 'x', 22.5)), box([5.2, -5.6, 2.2], [10.8, -1.6, 6.6], 'd'), box([5, -4.6, 3], [11, -3, 5.8], 'y'),
        box([6.4, -14, 2.9], [9.6, -4, 5.9], 'm', rot=([8, -4, 4.4], 'x', -22.5)), box([5.8, -15.4, 5.6], [10.2, -12.6, 10], 'd'),
        box([5.2, -16, 6.4], [6.4, -14.6, 9.2], 'm'), box([9.6, -16, 6.4], [10.8, -14.6, 9.2], 'm'), box([7.2, -16, 9.4], [8.8, -14.4, 10.8], 'm'),
        box([10.6, 2, 7], [11.4, 11, 8], 'd', rot=([8, 11, 8], 'x', 22.5))])
    four('lab_arm')
    # cables over the floor, along z: two thick black ones, a red one, a grey one, and a clip that holds them
    model('lab_cables', 'lab_dark', [box([2, 0, 0], [4.4, 2, 16], 'd'), box([5.6, 0, 0], [8, 2.2, 16], 'd'), box([9.2, 0, 0], [10.4, 1.2, 16], 'r'), box([11.6, 0, 0], [13.4, 1.6, 16], 'm'), box([1.4, 0, 7], [14, 2.6, 9], 'm')])
    four('lab_cables')
    # a pump: a blue motor with its ribs on a foot, a pipe that goes up from it and away
    model('lab_pump', 'lab_cloth', [box([1, 0, 4], [15, 2, 15], 'd'), box([2, 3, 5], [10, 11, 13], 'c'), box([2.6, 2, 6], [9.4, 12, 12], 'c'), box([2.6, 4, 4], [9.4, 10, 14], 'c')]
          + [box([x, 2.6, 4.4], [x + 0.8, 11.4, 13.6], 'd') for x in (3.4, 5.6, 7.8)]
          + [box([10, 5, 7], [12, 9, 11], 'd'), box([11.6, 2, 6.6], [15, 16, 11.4], 'm'), box([11.2, 10, 6.2], [15.4, 12, 11.8], 'd'), box([0.6, 5.4, 7.4], [2, 8.6, 10.6], 'm'), box([4, 12, 7.5], [8, 13.6, 10.5], 'd', {'up': 'k'})])
    four('lab_pump')
    # a cart: two boards on four posts, drawers, what one needs on top
    model('lab_cart', 'lab_metal', [box([1, 12, 3], [15, 13, 13], 'm'), box([1, 2, 3], [15, 3, 13], 'm')] + [box([x, 1, z], [x + 1, 13, z + 1], 'd') for x in (1, 14) for z in (3, 12)]
          + [box([3, 3, 4], [9, 8, 12], 'd', {'north': 'k'}), box([10, 3, 5], [13, 6, 9], 'y'), box([2.5, 13, 5], [9, 17, 11], 'm', {'north': 's'}, bright=0), box([10.5, 13, 5], [13.5, 14, 11], 'r')]
          + [box([x, 0, z], [x + 1.4, 1.4, z + 1.4], 'd') for x in (1, 13.6) for z in (3, 11.6)])
    four('lab_cart')
    for k in range(3):
        write(os.path.join(A, 'models', 'block', 'blood_stain_%d.json' % k), {'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': {'all': 'otherside:block/blood_stain_%d' % k, 'particle': 'otherside:block/blood_stain_%d' % k},
                                                                              'elements': [{'from': [0, 0.15, 0], 'to': [16, 0.15, 16], 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#all'} for f in ('up', 'down')}}]})
    write(os.path.join(A, 'blockstates', 'blood_stain.json'), {'variants': {'': [{'model': 'otherside:block/blood_stain_%d' % k, **({'y': y} if y else {})} for k in range(3) for y in (0, 90, 180, 270)]}})
    write(os.path.join(A, 'models', 'item', 'blood_stain.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:block/blood_stain_0'}})


NAMES = {
    'bunker_bricks': ('Tijolos de Bunker', 'Bunker Bricks'), 'bunker_brick_stairs': ('Escadas de Tijolos de Bunker', 'Bunker Brick Stairs'), 'bunker_brick_slab': ('Laje de Tijolos de Bunker', 'Bunker Brick Slab'),
    'lab_tiles': ('Azulejos de Laboratório', 'Lab Tiles'), 'lab_hazard': ('Faixas de Perigo', 'Hazard Stripes'), 'tank_glass': ('Vidro de Tanque', 'Tank Glass'), 'lab_lamp': ('Lâmpada de Tubo', 'Tube Lamp'),
    'lab_console': ('Console de Laboratório', 'Lab Console'), 'lab_panel': ('Caixa de Força', 'Fuse Box'), 'biohazard_barrel': ('Barril de Risco Biológico', 'Biohazard Barrel'), 'gas_cylinder': ('Cilindro de Gás', 'Gas Cylinder'),
    'lab_chair': ('Cadeira de Laboratório', 'Lab Chair'), 'lab_arm': ('Braço Robótico', 'Robotic Arm'), 'blood_stain': ('Mancha de Sangue', 'Blood Stain'),
    'lab_cables': ('Cabos de Chão', 'Floor Cables'), 'lab_pump': ('Bomba de Laboratório', 'Lab Pump'), 'lab_cart': ('Carrinho de Laboratório', 'Lab Cart')}


def data():
    for n in NAMES:
        if n == 'tank_glass':
            continue
        entry = {'type': 'minecraft:item', 'name': 'otherside:' + n}
        if n.endswith('_slab'):
            entry['functions'] = [{'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'otherside:' + n, 'properties': {'type': 'double'}}]}]
        write(os.path.join(D, 'loot_table', 'blocks', n + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [entry], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    tags = os.path.join(os.path.dirname(D), 'minecraft', 'tags')
    for path, names in {'block/mineable/pickaxe': [n for n in NAMES if n not in ('tank_glass', 'blood_stain', 'lab_chair')], 'block/stairs': ['bunker_brick_stairs'], 'block/slabs': ['bunker_brick_slab'],
                        'item/stairs': ['bunker_brick_stairs'], 'item/slabs': ['bunker_brick_slab']}.items():
        p = os.path.join(tags, path + '.json')
        t = json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {'values': []}
        t['values'] += ['otherside:' + n for n in names if 'otherside:' + n not in t['values']]
        write(p, t)
    write(os.path.join(D, 'recipe', 'bunker_bricks.json'), {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['ab', 'ba'], 'key': {'a': {'item': 'minecraft:stone_bricks'}, 'b': {'item': 'minecraft:light_gray_concrete'}},
                                                           'result': {'id': 'otherside:bunker_bricks', 'count': 4}})
    for n, pattern, count in (('bunker_brick_stairs', ['a  ', 'aa ', 'aaa'], 4), ('bunker_brick_slab', ['aaa'], 6)):
        write(os.path.join(D, 'recipe', n + '.json'), {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': {'a': {'item': 'otherside:bunker_bricks'}}, 'result': {'id': 'otherside:' + n, 'count': count}})
        write(os.path.join(D, 'recipe', n + '_cut.json'), {'type': 'minecraft:stonecutting', 'ingredient': {'item': 'otherside:bunker_bricks'}, 'result': {'id': 'otherside:' + n, 'count': 2 if n.endswith('slab') else 1}})
    flora.TEXTS = {'block.otherside.' + n: both for n, both in NAMES.items()}
    flora.texts()


def banners():
    """The creative tab's banners: the bunker's wall and, left out till now, the Eden's vault with its crystals over red woods."""
    folder = os.path.join(A, 'textures', 'gui', 'creative')
    w, h = 162, 18
    wall = np.tile(np.asarray(Image.open(os.path.join(BLOCK, 'bunker_bricks.png')), float)[..., :3], (2, 11, 1))[:h, :w] * 0.72
    stripe = np.tile(np.asarray(Image.open(os.path.join(BLOCK, 'lab_hazard.png')), float)[..., :3], (1, 11, 1))
    wall[14:18] = stripe[:4, :w]
    ys, xs = np.mgrid[0:h, 0:w]
    for x0 in (70, 118):
        wall[2:4, x0:x0 + 26] = rgb('fdfff8')
        d = np.hypot((xs - x0 - 13) / 2.4, ys - 3)
        wall[4:14] += (np.clip(1 - d / 13, 0, 1)[..., None] * np.array([70, 74, 70]))[4:14]
    for x, y in [(100, 12), (101, 12), (102, 13), (103, 12), (104, 13), (105, 13), (106, 12), (99, 13), (100, 13), (101, 13), (103, 13), (112, 13), (113, 13), (114, 12), (114, 13)]:
        wall[y, x] = rgb(BLOOD[2 + (x + y) % 3])
    put('banner_bunker', solid(wall), folder)
    sky = np.array([rgb('6e1e34')]) * (1 - ys[..., None] / 17) + np.array([rgb('f0a08c')]) * (ys[..., None] / 17)
    roof = 2.5 + 3.5 * noise(w, 1, 9, 301)[0] + 1.5 * noise(w, 1, 3, 302)[0]
    sky[ys < roof] = rgb('3a1224')
    r = np.random.default_rng(303)
    for _ in range(16):
        x = int(r.uniform(66, w - 3))
        y = int(roof[x])
        for dy, c in ((0, 'ff8fa8'), (1, 'ffd0d8'), (2, 'ff6f90')):
            if y + dy < h:
                sky[y + dy, x] = rgb(c)
    far, near = 12 - 2.5 * noise(w, 1, 8, 304)[0], 14.6 - 3.4 * noise(w, 1, 5, 305)[0] * (noise(w, 1, 2, 306)[0] > 0.25)
    sky[ys > far] = rgb('b8485a')
    sky[ys > near] = rgb('7c2238')
    sky[ys > near + 2] = rgb('571428')
    put('banner_eden', solid(sky), folder)


TENTACLE = ['................',
            '.........ooo....',
            '........ohhlo...',
            '.......ohl.omo..',
            '.......olo.olmo.',
            '........o..obmo.',
            '..........ohbmo.',
            '.........ohlsmo.',
            '........ohlbmo..',
            '.......ohlsmdo..',
            '......ohlbmdo...',
            '.ooo.ohlsmdo....',
            'ohlloohbbmdo....',
            'olbbhlbsmdo.....',
            '.ombbbmmdo......',
            '..oooooooo......']


def tentacle():
    import curios_1106_assets as curios
    rows = [r[:9] + r[9:].replace('.', '.') for r in TENTACLE]
    img = curios.pixels(rows, {'o': '2b0812', 'h': 'f4c2b6', 'l': 'e2918f', 'b': 'c9626c', 'm': 'a63d4c', 'd': '7c2233', 's': 'eedfb8'})
    img.save(os.path.join(A, 'textures', 'item', 'flesh_tentacle.png'))


if __name__ == '__main__':
    banners()
    tentacle()
    bricks()
    tiles()
    hazard()
    glass()
    stains()
    swatches()
    models()
    data()
    print('done')
