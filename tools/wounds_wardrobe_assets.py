"""The assets of 1.41.0: the sub-armors (item icons and worn layers, made from the vanilla leather and chainmail ones),
their item models, recipes and tags. (The wounds and the Bandage, once here too, left the mod in 1.101.0.)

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


def save(img, rel):
    path = os.path.join(ASSETS, 'textures', rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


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



def main(vanilla):
    tex = os.path.join(vanilla, 'assets/minecraft/textures')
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
