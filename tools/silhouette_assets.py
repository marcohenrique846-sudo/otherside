"""Assets of The Silhouette and the Void Castle's arena (1.47.0).

Run from the project root: python tools/silhouette_assets.py

Writes:
- textures/entity/silhouette.png: a player skin all of shadow (near-black, faint violet folds), white eyes;
- textures/entity/silhouette_eyes.png: only the eyes (drawn at full brightness);
- textures/block/void_seal.png, void_seal_lock.png: the seal (black stone with violet cracks) and its lock;
- textures/environment/void_cloud.png: one soft puff the castle's clouds are made of;
- textures/gui/cutscene/silhouette_title.png: "THE SILHOUETTE" in blocky letters like the other bosses' titles;
- the seal's blockstate and models, the spawn egg's model, his loot table, and the lang entries.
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


# ---------------------------------------------------------------------------
# The skin
# ---------------------------------------------------------------------------

def skin():
    rnd = random.Random(47)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    # every part of a player skin (base layer); the outer layer stays empty
    boxes = [
        (0, 0, 32, 16),  # head
        (16, 16, 40, 32),  # body
        (40, 16, 56, 32),  # right arm
        (0, 16, 16, 32),  # right leg
        (32, 48, 48, 64),  # left arm
        (16, 48, 32, 64),  # left leg
    ]
    for x0, y0, x1, y1 in boxes:
        for y in range(y0, y1):
            for x in range(x0, x1):
                # near-black, with faint violet folds drifting down like smoke
                fold = 0.5 + 0.5 * math.sin(x * 0.9 + y * 0.35 + math.sin(y * 0.5) * 1.5)
                v = 9 + fold * 7 + rnd.random() * 4
                px[x, y] = (clamp(v), clamp(v * 0.9), clamp(v * 1.35), 255)
    eyes = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    ep = eyes.load()
    # face: u 8..15, v 8..15; two eyes on row 12, each 2 wide, with a dim glow row under
    for x in (9, 10, 13, 14):
        px[x, 12] = (244, 244, 255, 255)
        ep[x, 12] = (255, 255, 255, 255)
        ep[x, 11] = (190, 190, 230, 70)
        ep[x, 13] = (190, 190, 230, 70)
    for x in (8, 11, 12, 15):
        ep[x, 12] = (200, 200, 240, 60)
    save_png(img, 'entity/silhouette.png')
    save_png(eyes, 'entity/silhouette_eyes.png')


# ---------------------------------------------------------------------------
# The seal and its lock
# ---------------------------------------------------------------------------

def seal(lock):
    rnd = random.Random(7 if lock else 3)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 18 + rnd.random() * 10
            px[x, y] = (clamp(v), clamp(v * 0.92), clamp(v * 1.25), 255)
    # violet cracks
    for _ in range(3):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for _ in range(9):
            px[x % 16, y % 16] = (150, 80, 230, 255)
            x += rnd.choice((-1, 0, 1))
            y += rnd.choice((0, 1))
    # a carved rim
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            px[x, y] = (34, 30, 44, 255)
    if lock:
        # a round lock plate of pale metal with a dark keyhole and violet runes round it
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 6.2:
                    shade = 200 - (y - 2) * 7 + (20 if d < 5.0 and x < 7 else 0)
                    px[x, y] = (clamp(shade * 0.92), clamp(shade * 0.92), clamp(shade), 255)
                elif d < 7.2:
                    px[x, y] = (120, 70, 210, 255) if (int(math.atan2(y - 7.5, x - 7.5) * 4) % 2 == 0) else (60, 40, 90, 255)
        for (x, y) in ((7, 5), (8, 5), (7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8), (7, 9), (8, 9), (7, 10), (8, 10)):
            px[x, y] = (10, 6, 16, 255)
        for (x, y) in ((6, 5), (9, 5), (6, 6), (9, 6)):
            px[x, y] = (10, 6, 16, 255)
    save_png(img, 'block/void_seal_lock.png' if lock else 'block/void_seal.png')


# ---------------------------------------------------------------------------
# A cloud puff
# ---------------------------------------------------------------------------

def puff():
    rnd = random.Random(11)
    size = 64
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    blobs = [(32, 34, 20)] + [(32 + rnd.uniform(-14, 14), 32 + rnd.uniform(-10, 8), rnd.uniform(9, 15)) for _ in range(7)]
    for y in range(size):
        for x in range(size):
            a = 0.0
            for bx, by, br in blobs:
                d = math.hypot(x - bx, y - by) / br
                a = max(a, 1.0 - d * d)
            if a <= 0:
                continue
            a = min(1.0, a * 1.6)
            # lighter on top, greyer underneath
            light = 0.78 + 0.22 * (1.0 - y / size) + rnd.uniform(-0.02, 0.02)
            v = 255 * light
            px[x, y] = (clamp(v), clamp(v), clamp(v * 1.03), clamp(a * 255))
    save_png(img, 'environment/void_cloud.png')


# ---------------------------------------------------------------------------
# The title
# ---------------------------------------------------------------------------

FONT = {
    'T': ['11111', '..1..', '..1..', '..1..', '..1..', '..1..', '..1..'],
    'H': ['1...1', '1...1', '1...1', '11111', '1...1', '1...1', '1...1'],
    'E': ['11111', '1....', '1....', '1111.', '1....', '1....', '11111'],
    'S': ['.1111', '1....', '1....', '.111.', '....1', '....1', '1111.'],
    'I': ['111', '.1.', '.1.', '.1.', '.1.', '.1.', '111'],
    'L': ['1....', '1....', '1....', '1....', '1....', '1....', '11111'],
    'O': ['.111.', '1...1', '1...1', '1...1', '1...1', '1...1', '.111.'],
    'U': ['1...1', '1...1', '1...1', '1...1', '1...1', '1...1', '.111.'],
    ' ': ['..', '..', '..', '..', '..', '..', '..'],
}


def title():
    text = 'THE SILHOUETTE'
    px, depth = 12, 3
    cells, eyes = [], []
    cx = 0
    for ch in text:
        g = FONT[ch]
        for y in range(7):
            for x, c in enumerate(g[y]):
                if c == '1':
                    cells.append((cx + x, y))
        if ch == 'O':
            eyes.append(cx)  # two white eyes look out of the O
        cx += len(g[0]) + 1
    width = (cx - 1) * px + depth * px // 2 + 8
    height = 7 * px + depth * px // 2 + 8
    raw = Image.new('RGBA', (width, height), (0, 0, 0, 0))
    rp = raw.load()

    def fill(x0, y0, w, h, rgba):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if 0 <= x < width and 0 <= y < height:
                    rp[x, y] = rgba

    ext = depth * px // 2
    for k in range(ext, 0, -1):
        f = 0.55 + 0.45 * k / ext
        for (x, y) in cells:
            fill(4 + x * px + k, 4 + y * px + k, px, px, (clamp(70 * f), clamp(36 * f), clamp(120 * f), 255))
    for (x, y) in cells:
        fill(2 + x * px, 2 + y * px, px + 4, px + 4, (232, 232, 255, 255))  # the white rim
    rnd = random.Random(5)
    for (x, y) in cells:
        for yy in range(px):
            for xx in range(px):
                t = (y * px + yy) / (7.0 * px)
                v = 46 - 38 * t + rnd.random() * 5
                col = (clamp(v), clamp(v * 0.9), clamp(v * 1.4), 255)
                if (xx + yy) % 11 < 1 and (xx - yy + 99) % 7 == 0:
                    col = (clamp(v + 25), clamp(v + 20), clamp(v + 45), 255)
                rp[4 + x * px + xx, 4 + y * px + yy] = col
    for ox in eyes:
        # the hollow of the O is dark, a face, and two eyes look out of it
        fill(4 + (ox + 1) * px, 4 + px, 3 * px, 5 * px, (8, 6, 14, 255))
        for ex in (1, 3):
            fill(4 + (ox + ex) * px + 3, 4 + 3 * px + 1, px - 6, px // 2 - 1, (255, 255, 255, 255))
    out_h = round(1024 * height / width)
    img = raw.resize((1024, out_h), Image.NEAREST)
    save_png(img, 'gui/cutscene/silhouette_title.png')
    return out_h


# ---------------------------------------------------------------------------
# JSON
# ---------------------------------------------------------------------------

def jsons():
    save_json(os.path.join(ASSETS, 'blockstates', 'void_seal.json'), {'variants': {
        'lock=false': {'model': 'otherside:block/void_seal'},
        'lock=true': {'model': 'otherside:block/void_seal_lock'},
    }})
    save_json(os.path.join(ASSETS, 'models', 'block', 'void_seal.json'),
              {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'otherside:block/void_seal'}})
    save_json(os.path.join(ASSETS, 'models', 'block', 'void_seal_lock.json'), {
        'parent': 'minecraft:block/cube',
        'textures': {'particle': 'otherside:block/void_seal', 'north': 'otherside:block/void_seal_lock',
                     'south': 'otherside:block/void_seal_lock', 'east': 'otherside:block/void_seal',
                     'west': 'otherside:block/void_seal', 'up': 'otherside:block/void_seal', 'down': 'otherside:block/void_seal'}})
    save_json(os.path.join(ASSETS, 'models', 'item', 'silhouette_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})

    def item(name, lo, hi, chance=None, looting=True):
        entry = {'type': 'minecraft:item', 'name': name, 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
        if looting:
            entry['functions'].append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                                       'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
        pool = {'rolls': 1, 'entries': [entry]}
        if chance is not None:
            pool['conditions'] = [{'condition': 'minecraft:random_chance', 'chance': chance}]
        return pool

    save_json(os.path.join(DATA, 'loot_table', 'entities', 'silhouette.json'), {
        'type': 'minecraft:entity',
        'pools': [
            item('minecraft:diamond', 3, 6),
            item('minecraft:echo_shard', 2, 4),
            item('minecraft:ender_pearl', 3, 8),
            item('minecraft:experience_bottle', 4, 8),
            item('minecraft:amethyst_shard', 4, 10),
            item('minecraft:netherite_scrap', 1, 2, 0.5, looting=False),
            item('minecraft:totem_of_undying', 1, 1, 0.35, looting=False),
            item('minecraft:nether_star', 1, 1, 0.15, looting=False),
        ],
        'random_sequence': 'otherside:entities/silhouette',
    })


LANG = {
    'pt_br': {
        'entity.otherside.silhouette': 'The Silhouette',
        'entity.otherside.silhouette_tornado': 'Tornado',
        'item.otherside.silhouette_spawn_egg': 'Ovo Gerador de The Silhouette',
        'block.otherside.void_seal': 'Selo do Vazio',
        'cutscene.otherside.silhouette.subtitle': 'O Senhor da Tempestade',
        'message.otherside.void_seal.locked': 'Uma tranca. A chave que te trouxe até aqui talvez a abra.',
        'message.otherside.silhouette.arrives': 'The Silhouette chegou com a tempestade.',
        'message.otherside.silhouette.vanish': 'The Silhouette se desfaz nas sombras... ele vai voltar.',
    },
    'en_us': {
        'entity.otherside.silhouette': 'The Silhouette',
        'entity.otherside.silhouette_tornado': 'Tornado',
        'item.otherside.silhouette_spawn_egg': 'The Silhouette Spawn Egg',
        'block.otherside.void_seal': 'Void Seal',
        'cutscene.otherside.silhouette.subtitle': 'The Lord of the Storm',
        'message.otherside.void_seal.locked': 'A lock. The key that brought you here might open it.',
        'message.otherside.silhouette.arrives': 'The Silhouette has come with the storm.',
        'message.otherside.silhouette.vanish': 'The Silhouette comes apart into shadow... he will be back.',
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
    skin()
    seal(False)
    seal(True)
    puff()
    print('title height', title())
    jsons()
    lang()
