"""Assets of the 1.49.0 update (the Star Atlas; the Void Key found only in the Void Castle's chests).

Run from the project root: python tools/void_castle_149_assets.py

Writes:
- textures/gui/star_atlas/glow.png and star.png: a soft round glow and a small star with a cross of light (drawn added up);
- textures/gui/star_atlas/planet_<place>.png: each world as a lit planet (Overworld and Void Castle; the Spirit Dimension, Nether and End were taken out in 1.52.0);
- the atlas's recipe (its 3D model and texture come from tools/otherside_152_assets.py since 1.52.0);
- loot_table/chests/void_castle/*.json: the castle's chest tables (the game's table each is named after, and now and then the
  Void Key);
- the lang entries.
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'otherside')
DATA = os.path.join(ROOT, 'data', 'otherside')


def save_png(img, rel):
    path = os.path.join(ASSETS, 'textures', rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print('wrote', rel, img.size)


def save_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


# ---------------------------------------------------------------------------------------------------------------------
# The item
# ---------------------------------------------------------------------------------------------------------------------

# ---------------------------------------------------------------------------------------------------------------------
# The galaxy's sprites
# ---------------------------------------------------------------------------------------------------------------------

def glow():
    n = 64
    img = Image.new('RGBA', (n, n))
    px = img.load()
    for y in range(n):
        for x in range(n):
            d = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
            a = max(0.0, 1.0 - d) ** 2.2
            px[x, y] = (255, 255, 255, clamp(a * 255))
    save_png(img, 'gui/star_atlas/glow.png')


def star():
    n = 16
    img = Image.new('RGBA', (n, n))
    px = img.load()
    for y in range(n):
        for x in range(n):
            dx = x + 0.5 - n / 2
            dy = y + 0.5 - n / 2
            d = math.hypot(dx, dy) / (n / 2)
            core = max(0.0, 1.0 - d * 2.2) ** 1.5
            halo = max(0.0, 1.0 - d) ** 3 * 0.5
            cross = max(0.0, 1.0 - abs(dx) / 0.9) * max(0.0, 1.0 - abs(dy) / 8.0) + max(0.0, 1.0 - abs(dy) / 0.9) * max(0.0, 1.0 - abs(dx) / 8.0)
            a = min(1.0, core + halo + cross * 0.45)
            px[x, y] = (255, 255, 255, clamp(a * 255))
    save_png(img, 'gui/star_atlas/star.png')


def noise(seed):
    """Smooth value noise on a sphere's surface, from a few random waves."""
    rnd = random.Random(seed)
    waves = [(rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(2.5, 8.0), rnd.uniform(0, 6.3)) for _ in range(18)]

    def f(x, y, z):
        v = 0.0
        for a, b, c, k, ph in waves:
            v += math.sin((a * x + b * y + c * z) * k + ph) * 2.2 / k
        return v
    return f


def planet(name, palette, seed, extra=None):
    n = 64
    img = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    px = img.load()
    f = noise(seed)
    g = noise(seed + 7)
    for y in range(n):
        for x in range(n):
            sx = (x + 0.5 - n / 2) / (n / 2 - 1)
            sy = (y + 0.5 - n / 2) / (n / 2 - 1)
            d2 = sx * sx + sy * sy
            if d2 > 1.0:
                continue
            sz = math.sqrt(1.0 - d2)
            # tilt the globe a little so its features curve round it
            tx, ty, tz = sx, sy * 0.95 + sz * 0.3, sz * 0.95 - sy * 0.3
            c = palette(f(tx, ty, tz), g(tx, ty, tz), tx, ty, tz)
            # lit from the top left, a rim of the atmosphere at the edge
            light = max(0.0, -0.55 * sx - 0.6 * sy + 0.6 * sz)
            shade = 0.18 + 0.95 * light
            c = tuple(v * shade for v in c)
            rim = max(0.0, 1.0 - sz * 3.2)
            if extra:
                c = mix(c, extra, rim * 0.8)
            edge = 1.0 if d2 < 0.92 else max(0.0, (1.0 - d2) / 0.08)
            px[x, y] = tuple(clamp(v) for v in c) + (clamp(255 * edge),)
    save_png(img, 'gui/star_atlas/planet_%s.png' % name)


def overworld(v, w, x, y, z):
    if abs(y) > 0.86:
        return (235, 245, 255)
    if v > 0.25:
        return mix((70, 150, 60), (150, 130, 80), max(0.0, min(1.0, (w + 0.6) / 1.4)))
    if v > 0.15:
        return (215, 200, 140)
    c = mix((20, 60, 150), (40, 110, 200), max(0.0, min(1.0, v + 0.8)))
    if w > 0.6:
        c = mix(c, (240, 245, 255), 0.6)
    return c





def void(v, w, x, y, z):
    base = mix((14, 10, 24), (52, 36, 80), max(0.0, min(1.0, (v + 0.6) / 1.2)))
    # a pale castle on a dark mountain at the top
    if y < -0.55 and abs(x) < 0.22 and abs(w) > 0.1:
        base = (120, 100, 170)
    if abs(w) < 0.04:
        base = mix(base, (170, 130, 255), 0.7)
    return base


# ---------------------------------------------------------------------------------------------------------------------
# Data
# ---------------------------------------------------------------------------------------------------------------------

# the game's tables the castle's chests were drawn from, and how often the Void Key lies in one
CHESTS = {
    'simple_dungeon': ('minecraft:chests/simple_dungeon', 0.06),
    'village_butcher': ('minecraft:chests/village/village_butcher', 0.04),
    'stronghold_crossing': ('minecraft:chests/stronghold_crossing', 0.08),
    'stronghold_corridor': ('minecraft:chests/stronghold_corridor', 0.08),
    'stronghold_library': ('minecraft:chests/stronghold_library', 0.2),
    'ancient_city': ('minecraft:chests/ancient_city', 0.5),
}


def jsons():
    save_json(os.path.join(DATA, 'recipe', 'star_atlas.json'), {
        'type': 'minecraft:crafting_shaped',
        'category': 'misc',
        'pattern': [' E ', 'ACA', ' S '],
        'key': {
            'E': {'item': 'minecraft:ender_eye'},
            'A': {'item': 'minecraft:amethyst_shard'},
            'C': {'item': 'minecraft:compass'},
            'S': {'item': 'otherside:solid_soul'},
        },
        'result': {'id': 'otherside:star_atlas', 'count': 1},
    })
    for name, (table, chance) in CHESTS.items():
        save_json(os.path.join(DATA, 'loot_table', 'chests', 'void_castle', name + '.json'), {
            'type': 'minecraft:chest',
            'pools': [
                {'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': table}]},
                {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:void_key'}],
                 'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}]},
            ],
            'random_sequence': 'otherside:chests/void_castle/' + name,
        })


LANG = {
    'pt_br': {
        'item.otherside.star_atlas': 'Atlas Estelar',
        'item.otherside.star_atlas.desc': 'Use para abrir a galáxia e viajar entre o Overworld e o Castelo no Vazio',
        'item.otherside.void_key.desc': 'Abre a tranca do Selo do Vazio. Só é encontrada nos baús do Castelo no Vazio',
        'atlas.otherside.hint': 'Arraste para girar · Role para aproximar · Clique num planeta para viajar',
        'atlas.otherside.here': 'Você está aqui',
        'atlas.otherside.go': 'Clique para viajar',
        'atlas.otherside.place.overworld': 'Overworld',
        'atlas.otherside.place.overworld.desc': 'O mundo de onde todos vêm. Leva você à sua cama ou ao spawn',
        'atlas.otherside.place.void_castle': 'Castelo no Vazio',
        'atlas.otherside.place.void_castle.desc': 'Um castelo no alto de uma montanha, numa ilha no vazio',
    },
    'en_us': {
        'item.otherside.star_atlas': 'Star Atlas',
        'item.otherside.star_atlas.desc': 'Use to open the galaxy and travel between the Overworld and the Void Castle',
        'item.otherside.void_key.desc': 'Opens the lock of the Void Seal. Found only in the chests of the Void Castle',
        'atlas.otherside.hint': 'Drag to turn · Scroll to come closer · Click a planet to travel',
        'atlas.otherside.here': 'You are here',
        'atlas.otherside.go': 'Click to travel',
        'atlas.otherside.place.overworld': 'Overworld',
        'atlas.otherside.place.overworld.desc': 'The world everyone comes from. Takes you to your bed or to the spawn',
        'atlas.otherside.place.void_castle': 'Void Castle',
        'atlas.otherside.place.void_castle.desc': 'A castle on top of a mountain on an island in the void',
    },
}


def lang():
    for code, entries in LANG.items():
        path = os.path.join(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(entries)
        save_json(path, data)


if __name__ == '__main__':
    glow()
    star()
    planet('overworld', overworld, 11, (140, 190, 255))
    planet('void_castle', void, 53, (150, 110, 255))
    jsons()
    lang()
