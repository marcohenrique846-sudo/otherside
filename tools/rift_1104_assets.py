"""1.104.0: the Crimson Rift, its light and its rock: the textures of the light (textures/entity/rift), the two rocks, their models, loot and
tags, the structure and where it stands, its sounds (the game's own, through events of ours) and its texts.

    python tools/rift_1104_assets.py            (from the root of the repository; it can be run again)
"""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from flora_1101_assets import A, D, RES, write  # noqa: E402

LIGHT = os.path.join(A, 'textures', 'entity', 'rift')


# ------------------------------------------------------------------------------------------------------------ noise that closes on itself

def noise(h, w, cells_y, cells_x, seed):
    """Smooth noise in [0, 1], the same at opposite edges."""
    grid = np.random.default_rng(seed).random((cells_y, cells_x))
    y = np.arange(h) * cells_y / h
    x = np.arange(w) * cells_x / w
    y0, x0 = y.astype(int), x.astype(int)
    ty, tx = y - y0, x - x0
    ty, tx = ty * ty * (3 - 2 * ty), tx * tx * (3 - 2 * tx)
    a = grid[y0 % cells_y][:, x0 % cells_x]
    b = grid[y0 % cells_y][:, (x0 + 1) % cells_x]
    c = grid[(y0 + 1) % cells_y][:, x0 % cells_x]
    d = grid[(y0 + 1) % cells_y][:, (x0 + 1) % cells_x]
    return (a * (1 - tx) + b * tx) * (1 - ty)[:, None] + (c * (1 - tx) + d * tx) * ty[:, None]


def many(h, w, cells_y, cells_x, seed, octaves=3):
    out, weight = 0.0, 0.0
    for i in range(octaves):
        out = out + noise(h, w, cells_y << i, cells_x << i, seed + i * 17) * 0.5 ** i
        weight += 0.5 ** i
    return out / weight


def smooth(a, lo, hi):
    t = np.clip((a - lo) / (hi - lo), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(v, stops):
    """Colours along a line of (where, (r, g, b))."""
    at = [s[0] for s in stops]
    return np.stack([np.interp(v, at, [s[1][i] for s in stops]) for i in range(3)], -1)


def save(rgb, alpha, path):
    rng = np.random.default_rng(5)
    rgb = rgb + (rng.random(rgb.shape[:2])[..., None] - 0.5)  # (so the soft ramps do not band)
    data = np.concatenate([np.clip(rgb, 0, 255), np.clip(alpha, 0, 1)[..., None] * 255], -1)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.round(data).astype(np.uint8), 'RGBA').save(path)


def polar(n):
    c = (np.arange(n) + 0.5) / n * 2 - 1
    x, y = np.meshgrid(c, c)
    return np.hypot(x, y), np.arctan2(y, x)


def spiral(n, arms, twist, seed, cells=(6, 10)):
    """Noise wound up into a spiral: looked up by how far out (by its logarithm) and the angle less the twist."""
    r, a = polar(n)
    field = many(256, 512, cells[0], cells[1] * arms, seed, 3)
    v = np.log(np.maximum(r, 0.012)) * 0.34
    u = a / (2 * np.pi) + np.log(np.maximum(r, 0.012)) * twist
    yy = np.mod(v * 256, 256)
    xx = np.mod(u * 512, 512)
    y0, x0 = yy.astype(int), xx.astype(int)
    ty, tx = yy - y0, xx - x0
    f = lambda i, j: field[(y0 + i) % 256, (x0 + j) % 512]
    return r, (f(0, 0) * (1 - tx) + f(0, 1) * tx) * (1 - ty) + (f(1, 0) * (1 - tx) + f(1, 1) * tx) * ty


def light():
    n = 256
    # the pool: a deep rose by its rim, paler and paler to a heart that is nearly white
    r, s = spiral(n, 1, 0.55, 3)
    v = np.clip(1 - r + (s - 0.5) * 0.42 * smooth(r, 0.03, 0.3), 0, 1)
    rgb = ramp(v, [(0.0, (92, 20, 46)), (0.16, (150, 40, 66)), (0.34, (206, 74, 102)), (0.55, (236, 118, 142)), (0.76, (252, 172, 184)), (0.93, (255, 222, 222)), (1.0, (255, 242, 240))])
    save(rgb, 1 - smooth(r, 0.9, 1.0), os.path.join(LIGHT, 'core.png'))
    # threads of light wound round it, fine and bright
    r, s = spiral(n, 2, 0.75, 21, (5, 7))
    k = smooth(1 - np.abs(s - 0.5) * 2, 0.80, 0.995) * (1 - smooth(r, 0.72, 0.99)) * smooth(r, 0.02, 0.16)
    save(np.stack([k * 255] * 3, -1), np.ones_like(k), os.path.join(LIGHT, 'swirl.png'))
    # and a veil, broad and slow
    r, s = spiral(n, 1, 0.42, 40, (4, 5))
    k = smooth(s, 0.46, 0.78) * (1 - smooth(r, 0.66, 0.98)) * (0.35 + 0.65 * smooth(r, 0.0, 0.3))
    save(np.stack([k * 255] * 3, -1), np.ones_like(k), os.path.join(LIGHT, 'veil.png'))
    # a soft spot
    r, _ = polar(64)
    k = np.clip(1 - r, 0, 1) ** 2.2
    save(255 * k[..., None] * np.ones(3), k, os.path.join(LIGHT, 'glow.png'))
    # (the same as a bit of cloud: white all through, it only thins out)
    r, _ = polar(64)
    k = smooth(1 - r + (many(64, 64, 4, 4, 33) - 0.5) * 0.5, 0.05, 0.8) * (1 - smooth(r, 0.75, 1.0))
    save(255 * np.ones((64, 64, 3)), k, os.path.join(LIGHT, 'cloud.png'))
    # a sheet of the shaft: brightest at its foot, gone at its top and sides, with threads in it
    h, w = 128, 64
    x = np.abs((np.arange(w) + 0.5) / w * 2 - 1)
    y = (np.arange(h) + 0.5) / h
    threads = many(8, w, 1, 9, 60, 2)[:1]
    k = np.clip(1 - x, 0, 1)[None, :] ** 1.25 * (y[:, None] ** 1.15) * (0.72 + 0.56 * threads) * np.clip((1 - y[:, None]) / 0.03, 0, 1)
    save(255 * np.clip(k, 0, 1)[..., None] * np.ones(3), np.ones((h, w)), os.path.join(LIGHT, 'beam.png'))
    # the tunnel's wall: streams of light, long in the way one falls
    a = many(256, 256, 2, 22, 80, 2)
    b = many(256, 256, 3, 9, 90, 3)
    k = smooth(1 - np.abs(a - 0.5) * 2, 0.84, 1.0) * (0.25 + 0.75 * smooth(b, 0.35, 0.7)) + 0.30 * smooth(b, 0.5, 0.85)
    save(255 * np.ones((256, 256, 3)), np.clip(k, 0, 1), os.path.join(LIGHT, 'tunnel.png'))
    write(os.path.join(LIGHT, 'tunnel.png.mcmeta'), {'texture': {'blur': True, 'clamp': False}})


# ------------------------------------------------------------------------------------------------------------ petals and rock, by hand

PETALS = {'a': 'ffe3da', 'b': 'ffc6bd', 'c': 'f29c9c', 'd': 'd8747f', 'e': 'b85668'}
PETAL = """
........ ........
..aab... ...ab...
.aabbc.. ..aabb..
.abbbcd. .aabbc..
.bbbccd. .abbccd.
..bccde. ..bccd..
...cde.. ...cde..
........ ........
........ ........
...aa... ..ab.ab.
..aabb.. .aabbbb.
..abbc.. .abbbcc.
..bbcc.. ..bbccd.
..bccd.. ...ccd..
...cd... ....d...
........ ........
"""

# the rock: broken in slabs that lie level, a lit edge over each and a shadow under it
ROCKS = {'1': '85546e', '2': 'a3687a', '3': 'bd7d8a', '4': 'cf919a', '5': 'e2acae', '6': 'f2c8c6'}
ROCK = """
4444433344445544
3344333334444443
2333344433333322
3344455444332233
4444444443333444
4433322333344554
3322233344444444
3334444433344332
4455544332223333
4444443334443344
3343322344455444
2233334444444333
3344443333333223
4555444332233344
4444433334444444
3332233444333333
"""
VEINS = """
......w.........
......w.........
.....ww.........
.....W..........
....wW.....y....
....w....ywy....
...yw...ww......
..ww...wW.......
.wW....W........
.w....wW......yw
w.....w......yww
....yww......w..
....w.......ww..
...yw.......W...
............Ww..
............yw..
"""


def rgba(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def hand():
    img = Image.new('RGBA', (16, 16))
    for y, row in enumerate(PETAL.strip('\n').split('\n')):
        for x, k in enumerate(row.replace(' ', '')):
            if k != '.':
                img.putpixel((x, y), rgba(PETALS[k]))
    img.save(os.path.join(LIGHT, 'petal.png'))
    rows = ROCK.strip('\n').split('\n')
    veins = VEINS.strip('\n').split('\n')
    assert len(rows) == 16 and all(len(r) == 16 for r in rows) and len(veins) == 16 and all(len(r) == 16 for r in veins), [len(r) for r in rows + veins]
    for name in ('rift_rock', 'veined_rift_rock'):
        img = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                c = ROCKS[rows[y][x]]
                if name.startswith('veined') and veins[y][x] != '.':
                    c = {'W': 'fff1e4', 'w': 'ffcfc0', 'y': 'f58e8c'}[veins[y][x]]
                img.putpixel((x, y), rgba(c))
        img.save(os.path.join(A, 'textures', 'block', name + '.png'))


# ------------------------------------------------------------------------------------------------------------ data

def join(path, *values):
    tag = json.load(open(path, encoding='utf-8')) if os.path.exists(path) else {'values': []}
    tag['values'] += [v for v in values if v not in tag['values']]
    write(path, tag)


def data():
    for name in ('rift_rock', 'veined_rift_rock'):
        full = 'otherside:block/' + name
        write(os.path.join(A, 'blockstates', name + '.json'), {'variants': {'': [{'model': full}, {'model': full, 'y': 180}]}})
        write(os.path.join(A, 'models', 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': full}})
        write(os.path.join(A, 'models', 'item', name + '.json'), {'parent': full})
        write(os.path.join(D, 'loot_table', 'blocks', name + '.json'), {'type': 'minecraft:block', 'pools': [{
            'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
        join(os.path.join(RES, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), 'otherside:' + name)
    for name in ('crimson_rift', 'crimson_rift_heart'):
        write(os.path.join(A, 'blockstates', name + '.json'), {'variants': {'': {'model': 'otherside:block/crimson_rift'}}})
    write(os.path.join(A, 'models', 'block', 'crimson_rift.json'), {'textures': {'particle': 'otherside:block/veined_rift_rock'}})
    write(os.path.join(D, 'tags', 'worldgen', 'biome', 'has_structure', 'crimson_rift.json'), {'values': ['otherside:violet_birch_forest']})
    write(os.path.join(D, 'worldgen', 'structure', 'crimson_rift.json'), {
        'type': 'otherside:crimson_rift', 'biomes': '#otherside:has_structure/crimson_rift', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
    write(os.path.join(D, 'worldgen', 'structure_set', 'crimson_rift.json'), {
        'structures': [{'structure': 'otherside:crimson_rift', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': SPACING[0], 'separation': SPACING[1], 'salt': 110411040}})


# measured by the demo "rift" (its log says how many woods have one, and how far one walks)
SPACING = (12, 5)


def event(name, volume, pitch):
    return {'name': 'minecraft:' + name, 'type': 'event', 'volume': volume, 'pitch': pitch}


SOUNDS = {
    'rift.hum': (True, [event('block.beacon.ambient', 0.7, 1.35)]),
    'rift.enter': (True, [event('block.portal.travel', 0.22, 1.25)]),
    'rift.wind': (False, [event('item.elytra.flying', 1.0, 1.0)]),
    'rift.open': (True, [event('block.beacon.activate', 1.0, 0.7)]),
    'rift.land': (True, [event('block.amethyst_block.resonate', 1.0, 1.15)]),
    'rift.close': (True, [event('block.beacon.deactivate', 0.9, 1.4)]),
}

TEXTS = {
    'block.otherside.crimson_rift': ('Fenda Rubra', 'Crimson Rift'),
    'block.otherside.crimson_rift_heart': ('Fenda Rubra', 'Crimson Rift'),
    'block.otherside.rift_rock': ('Rocha da Fenda', 'Rift Rock'),
    'block.otherside.veined_rift_rock': ('Rocha da Fenda com Veios', 'Veined Rift Rock'),
    'cutscene.otherside.rift.skip': ('Segure [%s] para pular', 'Hold [%s] to skip'),
    'subtitles.otherside.rift.hum': ('Fenda Rubra zumbe', 'Crimson Rift hums'),
    'subtitles.otherside.rift.enter': ('Alguém cai na Fenda Rubra', 'Someone falls into the Crimson Rift'),
    'subtitles.otherside.rift.open': ('O céu se abre', 'The sky opens'),
    'subtitles.otherside.rift.land': ('Pouso suave na luz', 'A soft landing on light'),
    'subtitles.otherside.rift.close': ('Fenda Rubra se fecha', 'Crimson Rift closes'),
}


def texts():
    path = os.path.join(A, 'sounds.json')
    table = json.load(open(path, encoding='utf-8'))
    for key, (said, sounds) in SOUNDS.items():
        table[key] = ({'subtitle': 'subtitles.otherside.' + key} if said else {}) | {'sounds': sounds}
    write(path, table)
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    light()
    hand()
    data()
    texts()
