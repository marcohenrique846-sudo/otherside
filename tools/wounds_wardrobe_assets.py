"""The assets of 1.41.0: the wounds drawn on the body (blood per part and level, bandages; 64x64 in the player skin's
layout), the Bandage, the sub-armors (item icons and worn layers, made from the vanilla leather and chainmail ones),
their item models, recipes and tags.

    python tools/wounds_wardrobe_assets.py <folder with the vanilla assets/minecraft/textures>

(the vanilla textures come from the client-extra jar in build/moddev/artifacts). Run from the repo root.
"""
import colorsys
import json
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/otherside')
DATA = os.path.join(ROOT, 'src/main/resources/data')

# The player skin's boxes (u, v, width, height, depth) for each part, base and overlay layers (both drawn on)
HEAD = [(0, 0, 8, 8, 8), (32, 0, 8, 8, 8)]
BODY = [(16, 16, 8, 12, 4), (16, 32, 8, 12, 4)]
ARMS = [(40, 16, 4, 12, 4), (40, 32, 4, 12, 4), (32, 48, 4, 12, 4), (48, 48, 4, 12, 4)]
LEGS = [(0, 16, 4, 12, 4), (0, 32, 4, 12, 4), (16, 48, 4, 12, 4), (0, 48, 4, 12, 4)]
# The rows (from the top of a box's sides, 0..height) each part covers
PARTS = {
    'head': (HEAD, 0, 8, True, False),
    'torso': (BODY, 0, 12, False, False),
    'arms': (ARMS, 5, 12, False, True),
    'legs': (LEGS, 0, 9, False, False),
    'feet': (LEGS, 9, 12, False, True),
}
COVER = {1: 0.24, 2: 0.42, 3: 0.66}


def save(img, rel):
    path = os.path.join(ASSETS, 'textures', rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def side_pixels(box, row0, row1, top, bottom):
    """The texture pixels of a box's four sides between rows row0..row1 (and its top/bottom face if asked)."""
    u, v, w, h, d = box
    out = []
    for y in range(v + d + row0, v + d + row1):
        for x in range(u, u + 2 * (w + d)):
            out.append((x, y, (y - v - d) / max(1, h)))
    if top:
        for y in range(v, v + d):
            for x in range(u + d, u + d + w):
                out.append((x, y, 0.0))
    if bottom:
        for y in range(v, v + d):
            for x in range(u + d + w, u + d + 2 * w):
                out.append((x, y, 1.0))
    return out


def blood(part, level, seed):
    boxes, row0, row1, top, bottom = PARTS[part]
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(seed)
    for box in boxes:
        pixels = side_pixels(box, row0, row1, top, bottom)
        allowed = {(x, y) for x, y, _ in pixels}
        # splotches: a few seeds that spread, then drips running down the sides
        target = int(len(pixels) * COVER[level])
        painted = set()
        seeds = [rnd.choice(pixels)[:2] for _ in range(1 + level * 2)]
        frontier = list(seeds)
        while frontier and len(painted) < target:
            x, y = frontier.pop(rnd.randrange(len(frontier)))
            if (x, y) in painted or (x, y) not in allowed:
                continue
            painted.add((x, y))
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 1)):
                if rnd.random() < 0.62:
                    frontier.append((x + dx, y + dy))
        for x, y in list(painted):
            if rnd.random() < 0.12 * level:
                for k in range(1, 2 + rnd.randrange(2 + level)):
                    if (x, y + k) in allowed:
                        painted.add((x, y + k))
        for x, y in painted:
            dark = rnd.random()
            r = int(120 + 60 * dark)
            g = int(4 + 14 * dark)
            b = int(10 + 12 * dark)
            a = 235 if rnd.random() < 0.8 else 180
            px[x, y] = (r, g, b, a)
    return img


def bandage(part):
    boxes, row0, row1, top, bottom = PARTS[part]
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(part)
    base_only = boxes[0::2] if part != 'head' and part != 'torso' else boxes[:1]
    for box in base_only:
        u, v, w, h, d = box
        rows = list(range(row0, row1))
        # two or three wraps across the part
        bands = rows[1:-1:3] if len(rows) > 4 else rows[:2]
        for band in bands:
            for y in (band, band + 1):
                if y >= row1:
                    continue
                for x in range(u, u + 2 * (w + d)):
                    shade = 236 - (12 if (x + y) % 3 == 0 else 0) - rnd.randrange(8)
                    px[x, v + d + y] = (shade, shade - 6, shade - 18, 255)
        # a little stain soaking through
        x = u + rnd.randrange(2 * (w + d))
        y = v + d + bands[0] if bands else v + d
        px[x, y] = (170, 30, 30, 255)
    return img


def tint(img, color, keep=0.55):
    """Recolours a texture toward `color` (r, g, b), keeping `keep` of its light and dark."""
    out = img.convert('RGBA').copy()
    px = out.load()
    w, h = out.size
    tr, tg, tb = color
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0
            k = (lum - 0.5) * keep * 2.0 + 1.0
            px[x, y] = (max(0, min(255, int(tr * k))), max(0, min(255, int(tg * k))), max(0, min(255, int(tb * k))), a)
    return out


def quilt(img, color, every=3):
    """Stitch lines of a padded garment over the painted pixels."""
    out = img.copy()
    px = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a and ((x + y) % every == 0 or (x - y) % every == 0) and (x + 2 * y) % 2 == 0:
                px[x, y] = (*color, a)
    return out


def glow_threads(img, color, seed):
    out = img.copy()
    px = out.load()
    w, h = out.size
    rnd = random.Random(seed)
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a and rnd.random() < 0.08:
                px[x, y] = (*color, a)
    return out


SETS = {
    'padded': {'base': 'leather', 'color': (196, 168, 120), 'pieces': ['padded_cap', 'gambeson', 'padded_trousers', 'padded_boots']},
    'bone_mail': {'base': 'chainmail', 'color': (196, 184, 150), 'pieces': ['bone_mail_coif', 'bone_mail_shirt', 'bone_mail_leggings', 'bone_mail_boots']},
    'spirit_weave': {'base': 'leather', 'color': (52, 120, 136), 'pieces': ['spirit_weave_hood', 'spirit_weave_robe', 'spirit_weave_leggings', 'spirit_weave_shoes']},
}
VANILLA_PIECES = ['helmet', 'chestplate', 'leggings', 'boots']


def styled(name, img, seed):
    if name == 'padded':
        return quilt(tint(img, SETS[name]['color'], 0.7), (150, 122, 84))
    if name == 'bone_mail':
        return tint(img, SETS[name]['color'], 1.3)
    return glow_threads(tint(img, SETS[name]['color'], 0.8), (140, 250, 255), seed)


def bandage_icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    # a roll seen from the side, its loose end trailing
    for y in range(4, 13):
        for x in range(3, 11):
            dx = (x - 6.5) / 4.0
            dy = (y - 8.5) / 4.6
            if dx * dx + dy * dy <= 1.0:
                shade = 238 - int(30 * max(0.0, dx)) - (10 if (y % 2 == 0) else 0)
                px[x, y] = (shade, shade - 6, shade - 16, 255)
    for y in range(6, 11):
        for x in range(5, 8):
            if (x - 6) ** 2 + (y - 8.5) ** 2 <= 2.2:
                px[x, y] = (200, 190, 170, 255)
    px[6, 8] = (150, 140, 120, 255)
    for i, (x, y) in enumerate([(11, 10), (12, 11), (13, 11), (14, 12), (12, 12), (13, 12)]):
        px[x, y] = (226, 220, 206, 255)
    px[14, 13] = (180, 40, 40, 255)
    for x in range(3, 11):
        for y in range(4, 13):
            if px[x, y][3] and (px[x - 1, y][3] == 0 or px[x, y - 1][3] == 0):
                r, g, b, a = px[x, y]
                px[x, y] = (min(255, r + 12), min(255, g + 12), min(255, b + 12), a)
    return img


def main(vanilla):
    tex = os.path.join(vanilla, 'assets/minecraft/textures')
    # the wounds
    for part in PARTS:
        for level in (1, 2, 3):
            save(blood(part, level, hash((part, level)) & 0xFFFF), 'entity/injury/blood_%s_%d.png' % (part, level))
        save(bandage(part), 'entity/injury/bandage_%s.png' % part)
    # the Bandage
    save(bandage_icon(), 'item/bandage.png')
    write_json(os.path.join(ASSETS, 'models/item/bandage.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/bandage'}})
    # the sub-armors
    for name, spec in SETS.items():
        for layer in (1, 2):
            src = Image.open(os.path.join(tex, 'models/armor/%s_layer_%d.png' % (spec['base'], layer))).convert('RGBA')
            save(styled(name, src, layer), 'models/armor/%s_layer_%d.png' % (name, layer))
        for piece, vanilla_piece in zip(spec['pieces'], VANILLA_PIECES):
            src = Image.open(os.path.join(tex, 'item/%s_%s.png' % (spec['base'], vanilla_piece))).convert('RGBA')
            save(styled(name, src, piece), 'item/%s.png' % piece)
            write_json(os.path.join(ASSETS, 'models/item/%s.json' % piece), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/%s' % piece}})
    recipes()
    tags()
    print('ok')


SHAPES = {
    'helmet': ['XAX', 'X X'],
    'chestplate': ['X X', 'XAX', 'XXX'],
    'leggings': ['XAX', 'X X', 'X X'],
    'boots': ['X X', 'A A'],
}


def recipes():
    rec = os.path.join(DATA, 'otherside/recipe')
    write_json(os.path.join(rec, 'bandage.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'minecraft:white_wool'}, {'item': 'minecraft:string'}, {'item': 'minecraft:string'}],
        'result': {'id': 'otherside:bandage', 'count': 3}})
    materials = {
        'padded': ({'tag': 'minecraft:wool'}, {'item': 'minecraft:leather'}),
        'bone_mail': ({'item': 'minecraft:bone'}, {'item': 'minecraft:bone'}),
        'spirit_weave': ({'item': 'minecraft:string'}, {'item': 'otherside:soul'}),
    }
    for name, spec in SETS.items():
        x, a = materials[name]
        for piece, shape in zip(spec['pieces'], VANILLA_PIECES):
            write_json(os.path.join(rec, '%s.json' % piece), {
                'type': 'minecraft:crafting_shaped', 'category': 'equipment',
                'pattern': SHAPES[shape], 'key': {'X': x, 'A': a},
                'result': {'id': 'otherside:%s' % piece, 'count': 1}})


def tags():
    subs = ['minecraft:leather_%s' % p for p in VANILLA_PIECES] + ['minecraft:chainmail_%s' % p for p in VANILLA_PIECES]
    for spec in SETS.values():
        subs += ['otherside:%s' % p for p in spec['pieces']]
    write_json(os.path.join(DATA, 'otherside/tags/item/sub_armor.json'), {'values': subs})
    for i, tag in enumerate(['head_armor', 'chest_armor', 'leg_armor', 'foot_armor']):
        write_json(os.path.join(DATA, 'minecraft/tags/item/%s.json' % tag),
                   {'replace': False, 'values': ['otherside:%s' % spec['pieces'][i] for spec in SETS.values()]})


if __name__ == '__main__':
    main(sys.argv[1])
