"""Assets of the 1.75.0 update: the Little Angel's particles, the Soul Altar and the Anti-Divine Seal.

Run from the project root: python tools/angel_175_assets.py

Writes:
- textures/particle/angel_feather.png, holy_spark.png, light_rune_<n>.png and their particles/*.json;
- the Soul Altar's textures, block and item models and blockstate (dark wood, a circle carved on top, candles);
- textures/item/divine_seal.png and its model;
- the loot table, the two recipes, the axe tag, the Divine Ward enchantment and the "divine" entity tag;
- the lang entries (the bestiary's texts come from tools/bestiary_texts.py).
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import ASSETS, DATA, ROOT, save_json, save_png  # noqa: E402


def j(*parts):
    return os.path.join(*parts)


# ---------------------------------------------------------------------------------------------------------------------
# Particles
# ---------------------------------------------------------------------------------------------------------------------

def supersampled(size, scale, paint):
    img = Image.new('RGBA', (size * scale, size * scale), (0, 0, 0, 0))
    paint(ImageDraw.Draw(img), scale)
    return img.resize((size, size), Image.LANCZOS)


def particles():
    def feather(d, s):
        # a quill from the bottom left to the top right, the vane notched
        left, right = [], []
        for i in range(21):
            t = i / 20.0
            cx = (2.0 + 12.0 * t + math.sin(t * 3.0) * 0.8) * s
            cy = (14.0 - 12.5 * t) * s
            w = max(0.0, math.sin(min(1.0, t * 1.08) * math.pi)) ** 0.7 * 2.9 * s
            if i in (7, 13):
                w *= 0.55
            left.append((cx - w * 0.72, cy - w * 0.72))
            right.append((cx + w * 0.6, cy + w * 0.6))
        d.polygon(left + right[::-1], fill=(255, 205, 92, 235))
        d.line([(2 * s, 14 * s), (7.5 * s, 8.4 * s), (14 * s, 1.5 * s)], fill=(255, 250, 220, 255), width=int(0.9 * s))

    save_png(supersampled(16, 8, feather), 'particle/angel_feather.png')

    n = 16
    img = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    px = img.load()
    c = (n - 1) / 2.0
    for y in range(n):
        for x in range(n):
            dx, dy = abs(x - c) / c, abs(y - c) / c
            arm = max(0.0, 1.0 - dx) ** 1.5 * max(0.0, 1.0 - dy * 5.0) + max(0.0, 1.0 - dy) ** 1.5 * max(0.0, 1.0 - dx * 5.0)
            core = max(0.0, 1.0 - math.hypot(dx, dy) * 2.4)
            a = min(1.0, arm + core * 1.2)
            white = min(1.0, core * 1.6 + arm * 0.35)
            if a > 0.04:
                px[x, y] = (255, int(214 + 41 * white), int(110 + 145 * white), int(255 * a))
    save_png(img, 'particle/holy_spark.png')

    glyphs = [
        [((4, 2), (4, 13)), ((4, 2), (11, 5)), ((4, 8), (11, 5)), ((8, 10), (12, 13))],
        [((8, 1), (8, 14)), ((3, 5), (13, 5)), ((5, 11), (8, 8)), ((8, 8), (11, 11))],
        [((3, 3), (12, 12)), ((12, 3), (3, 12)), ((8, 1), (8, 4)), ((8, 11), (8, 14))],
        [((8, 2), (3, 8)), ((3, 8), (8, 14)), ((8, 14), (13, 8)), ((13, 8), (8, 2)), ((8, 6), (8, 10))],
    ]
    for i, strokes in enumerate(glyphs):
        def rune(d, s, strokes=strokes):
            for a, b in strokes:
                d.line([(a[0] * s, a[1] * s), (b[0] * s, b[1] * s)], fill=(255, 236, 168, 255), width=int(1.25 * s))

        core = supersampled(16, 8, rune)
        glow = core.filter(ImageFilter.GaussianBlur(1.1))
        save_png(Image.alpha_composite(glow, core), 'particle/light_rune_%d.png' % i)
    for name, textures in (('angel_feather', ['angel_feather']), ('holy_spark', ['holy_spark']),
                           ('light_rune', ['light_rune_%d' % i for i in range(4)])):
        save_json(j(ASSETS, 'particles', name + '.json'), {'textures': ['otherside:' + t for t in textures]})


# ---------------------------------------------------------------------------------------------------------------------
# The Soul Altar
# ---------------------------------------------------------------------------------------------------------------------

WOOD = [(34, 20, 11), (45, 28, 15), (56, 36, 19), (68, 45, 24)]


def wood(n, vertical=False, seed=1):
    r = random.Random(seed)
    img = Image.new('RGBA', (n, n))
    px = img.load()
    plank = n // 4
    shift = [r.randrange(n) for _ in range(4)]
    for y in range(n):
        for x in range(n):
            u, v = (y, x) if vertical else (x, y)
            row = min(3, v // plank)
            grain = math.sin((u + shift[row]) * 0.55 + math.sin(v * 2.1) * 1.7) * 0.5 + r.random() * 0.8
            k = 2 if grain > 0.55 else 1 if grain > -0.05 else 0
            if v % plank == 0:
                k = 0
            elif v % plank == 1 and k < 3:
                k += 1
            px[x, y] = WOOD[k] + (255,)
    return img


def altar_textures():
    save_png(wood(16, seed=3), 'block/soul_altar_wood.png')

    post = wood(16, vertical=True, seed=5)
    d = ImageDraw.Draw(post)
    for y in (1, 13):
        d.rectangle([0, y, 15, y + 1], fill=(96, 74, 40, 255))
        d.line([(0, y), (15, y)], fill=(168, 134, 66, 255))
        for x in (2, 7, 12):
            d.point((x, y + 1), fill=(222, 190, 108, 255))
    save_png(post, 'block/soul_altar_post.png')

    panel = wood(16, vertical=True, seed=7)
    d = ImageDraw.Draw(panel)
    d.rectangle([4, 3, 11, 12], fill=(22, 13, 9, 255), outline=(96, 74, 40, 255))
    # a little soul carved in the panel
    soul = [(7, 5), (8, 5), (6, 6), (7, 6), (8, 6), (9, 6), (6, 7), (9, 7), (6, 8), (7, 8), (8, 8), (9, 8), (7, 9), (8, 9), (8, 10),
            (9, 11)]
    for x, y in soul:
        d.point((x, y), fill=(112, 226, 240, 255))
    d.point((7, 7), fill=(14, 40, 52, 255))
    d.point((8, 7), fill=(222, 255, 255, 255))
    save_png(panel, 'block/soul_altar_panel.png')

    n = 32
    top = wood(n, seed=11)
    d = ImageDraw.Draw(top)
    d.rectangle([2, 2, 29, 29], outline=(22, 13, 9, 255))
    d.rectangle([3, 3, 28, 28], outline=(86, 62, 34, 255))
    over = Image.new('RGBA', (n * 4, n * 4), (0, 0, 0, 0))
    o = ImageDraw.Draw(over)
    c = n * 2

    def circle(r, fill=None, outline=None, width=1):
        o.ellipse([c - r * 4, c - r * 4, c + r * 4, c + r * 4], fill=fill, outline=outline, width=width)

    circle(13.6, fill=(18, 11, 14, 255))
    circle(13.6, outline=(112, 86, 48, 255), width=5)
    circle(11.6, outline=(96, 208, 226, 255), width=4)
    circle(8.8, outline=(60, 140, 168, 255), width=3)
    star = [(c + math.cos(math.pi / 3 * i) * 35, c + math.sin(math.pi / 3 * i) * 35) for i in range(6)]
    for i in range(6):
        o.line([star[i], star[(i + 2) % 6]], fill=(74, 170, 196, 255), width=3)
    for i in range(18):
        a = math.tau * i / 18
        o.line([(c + math.cos(a) * 49, c + math.sin(a) * 49), (c + math.cos(a) * 53, c + math.sin(a) * 53)],
               fill=(170, 240, 248, 255), width=3)
    circle(3.2, fill=(16, 48, 62, 255), outline=(150, 236, 248, 255), width=3)
    top = Image.alpha_composite(top, over.resize((n, n), Image.LANCZOS))
    save_png(top, 'block/soul_altar_top.png')

    candle = Image.new('RGBA', (16, 16), (214, 226, 224, 255))
    d = ImageDraw.Draw(candle)
    for x in range(16):
        d.line([(x, 0), (x, 15)], fill=(226, 238, 236, 255) if x % 4 < 2 else (196, 212, 212, 255))
    d.rectangle([0, 0, 15, 2], fill=(238, 248, 246, 255))
    save_png(candle, 'block/soul_altar_candle.png')


def element(a, b, textures, uvs=None):
    """A box from a to b; textures: one name for every face, or {face or 'side': name}."""
    faces = {}
    x0, y0, z0 = a
    x1, y1, z1 = b
    auto = {
        'down': [x0, 16 - z1, x1, 16 - z0], 'up': [x0, z0, x1, z1], 'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0],
        'south': [x0, 16 - y1, x1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0]}
    for face, uv in auto.items():
        name = textures if isinstance(textures, str) else textures.get(face, textures.get('side'))
        if uvs and face in uvs:
            uv = uvs[face]
        faces[face] = {'uv': [max(0, min(16, v)) for v in uv], 'texture': '#' + name}
    return {'from': list(a), 'to': list(b), 'faces': faces}


def altar_models():
    sides = ('north', 'south', 'east', 'west')
    elements = [
        # (the whole footprint: inset, its corners read as a plant's top to the sway shader)
        element((0, 0, 0), (16, 2, 16), 'wood'),
        element((2.5, 2, 2.5), (13.5, 3, 13.5), 'wood'),
        element((3.5, 3, 3.5), (12.5, 4, 12.5), 'wood'),
        element((4, 4, 4), (12, 8, 12), 'panel', {f: [0, 2, 16, 14] for f in sides}),
        element((3, 8, 3), (13, 9, 13), 'wood'),
        element((1, 9, 1), (15, 12, 15), {'up': 'top', 'side': 'wood', 'down': 'wood'}, {'up': [0.5, 0.5, 15.5, 15.5]}),
    ]
    for x, z in ((0.5, 0.5), (13, 0.5), (0.5, 13), (13, 13)):
        elements.append(element((x, 2, z), (x + 2.5, 12, z + 2.5), 'post', {f: [6, 0, 9, 16] for f in sides}))
        elements.append(element((x - 0.25, 12, z - 0.25), (x + 2.75, 13, z + 2.75), 'post', {f: [0, 1, 16, 3] for f in sides}))
        elements.append(element((x + 0.7, 13, z + 0.7), (x + 1.8, 15, z + 1.8), 'candle', {f: [7, 0, 9, 4] for f in sides}))
    textures = {n: 'otherside:block/soul_altar_' + n for n in ('wood', 'post', 'panel', 'top', 'candle')}
    textures['particle'] = 'otherside:block/soul_altar_wood'
    save_json(j(ASSETS, 'models', 'block', 'soul_altar.json'),
              {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements})
    save_json(j(ASSETS, 'models', 'item', 'soul_altar.json'), {'parent': 'otherside:block/soul_altar'})
    save_json(j(ASSETS, 'blockstates', 'soul_altar.json'), {'variants': {'': {'model': 'otherside:block/soul_altar'}}})


# ---------------------------------------------------------------------------------------------------------------------
# The Anti-Divine Seal
# ---------------------------------------------------------------------------------------------------------------------

def seal():
    rows = [
        '.....oooooo.....',
        '....orrrrrro....',
        '....owwwwwqo....',
        '....owpiippo....',
        '....owiiiipo....',
        '....opivcipo....',
        '....owivciqo....',
        '....opiiiipo....',
        '....owpiippo....',
        '....owiipiqo....',
        '....opiiiipo....',
        '....owpiippo....',
        '....owpippqo....',
        '....opqpqpqo....',
        '....oqo.oqqo....',
        '.....o...oo.....',
    ]
    pal = {'o': (46, 30, 18), 'p': (222, 206, 164), 'q': (192, 170, 126), 'w': (244, 232, 196), 'i': (58, 22, 74),
           'v': (130, 62, 160), 'c': (112, 226, 240), 'r': (150, 36, 44)}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch] + (255,)
    save_png(img, 'item/divine_seal.png')
    save_json(j(ASSETS, 'models', 'item', 'divine_seal.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/divine_seal'}})


# ---------------------------------------------------------------------------------------------------------------------
# The Seraph Wing's icon (after the model: black feathers tipped in gold under pale ones, a gold arm, a cold stone)
# ---------------------------------------------------------------------------------------------------------------------

def wing_icon():
    half = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(half)
    # the right wing: the arm rises from the middle to the wrist and falls to the tip
    arm = [(17, 15), (19, 11), (22, 8), (25, 7), (28, 8), (30, 11)]
    # long feathers, hanging down and out, alternately lighter, their ends gilt
    quills = [((18, 15), (17, 25)), ((21, 13), (21, 27)), ((23, 11), (25, 27)), ((26, 10), (29, 24)), ((28, 10), (31, 18))]
    for i, (a, b) in enumerate(quills):
        # each rimmed in black, so that they read one by one
        d.line([a, b], fill=(18, 18, 24, 255), width=4)
        d.line([a, b], fill=(62, 64, 78, 255) if i % 2 == 0 else (90, 93, 110, 255), width=2)
        mid = (a[0] + (b[0] - a[0]) * 0.82, a[1] + (b[1] - a[1]) * 0.82)
        d.line([mid, b], fill=(222, 178, 76, 255), width=2)
        d.point(b, fill=(255, 236, 160, 255))
    # pale coverts over their roots
    for a, b in (((18, 14), (18, 18)), ((20, 11), (21, 18)), ((22, 9), (24, 17)), ((24, 8), (27, 16)), ((27, 9), (29, 14))):
        d.line([a, b], fill=(222, 212, 186, 255), width=2)
        d.point(b, fill=(156, 142, 112, 255))
    d.line(arm, fill=(226, 184, 82, 255), width=2)
    d.line([(21, 8), (25, 6), (28, 7)], fill=(255, 236, 160, 255), width=1)
    d.line([(24, 7), (22, 3)], fill=(226, 184, 82, 255), width=1)
    img = Image.alpha_composite(half, half.transpose(Image.FLIP_LEFT_RIGHT))
    d = ImageDraw.Draw(img)
    d.polygon([(15, 11), (16, 11), (18, 14), (18, 17), (16, 20), (15, 20), (13, 17), (13, 14)], fill=(214, 168, 70, 255))
    d.rectangle([15, 14, 16, 17], fill=(64, 206, 232, 255))
    d.point((15, 14), fill=(225, 255, 255, 255))
    d.line([(15, 8), (15, 10)], fill=(255, 226, 138, 255))
    d.line([(16, 8), (16, 10)], fill=(255, 226, 138, 255))
    px = img.load()
    solid = [[px[x, y][3] > 96 for y in range(32)] for x in range(32)]
    for x in range(32):
        for y in range(32):
            if not solid[x][y] and any(0 <= x + dx < 32 and 0 <= y + dy < 32 and solid[x + dx][y + dy]
                                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = (24, 17, 9, 255)
    save_png(img, 'item/seraph_wing.png')


# ---------------------------------------------------------------------------------------------------------------------
# Data
# ---------------------------------------------------------------------------------------------------------------------

def data():
    save_json(j(DATA, 'loot_table', 'blocks', 'soul_altar.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:soul_altar'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json(j(DATA, 'recipe', 'soul_altar.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GSG', 'PPP', 'L L'],
        'key': {'G': {'item': 'minecraft:gold_ingot'}, 'S': {'item': 'otherside:solid_soul'},
                'P': {'item': 'minecraft:dark_oak_planks'}, 'L': {'item': 'minecraft:dark_oak_log'}},
        'result': {'id': 'otherside:soul_altar', 'count': 1}})
    save_json(j(DATA, 'recipe', 'divine_seal.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'minecraft:paper'}, {'item': 'otherside:soul'}, {'item': 'otherside:soul'},
                        {'item': 'minecraft:gold_ingot'}, {'item': 'minecraft:ink_sac'}],
        'result': {'id': 'otherside:divine_seal', 'count': 1}})
    save_json(j(DATA, 'enchantment', 'divine_ward.json'), {
        'description': {'translate': 'enchantment.otherside.divine_ward'},
        'supported_items': '#minecraft:enchantable/armor', 'weight': 1, 'max_level': 3,
        'min_cost': {'base': 10, 'per_level_above_first': 10}, 'max_cost': {'base': 40, 'per_level_above_first': 10},
        'anvil_cost': 4, 'slots': ['armor']})
    save_json(j(DATA, 'tags', 'entity_type', 'divine.json'), {'values': ['otherside:little_angel']})
    axe = j(ROOT, 'data', 'minecraft', 'tags', 'block', 'mineable', 'axe.json')
    with open(axe, encoding='utf-8') as f:
        tag = json.load(f)
    if 'otherside:soul_altar' not in tag['values']:
        tag['values'].append('otherside:soul_altar')
    save_json(axe, tag)


LANG = {
    'pt_br': {
        'block.otherside.soul_altar': 'Altar das Almas',
        'item.otherside.divine_seal': 'Selo Anti-Divino',
        'item.otherside.divine_seal.desc': 'Um papel escrito com tinta de almas. Ponha uma armadura no Altar das Almas e use o selo nele',
        'item.otherside.divine_seal.desc2': 'Cada nível tira 5% do dano de seres divinos (até III por peça, 60% com as quatro)',
        'enchantment.otherside.divine_ward': 'Proteção Anti-Divina',
        'enchantment.otherside.divine_ward.desc': 'Diminui o dano de seres divinos, como o Little Angel',
        'message.otherside.soul_altar.empty': 'Coloque uma peça de armadura no altar.',
        'message.otherside.soul_altar.full': 'Esta peça já tem a Proteção Anti-Divina no máximo.',
        'message.otherside.soul_altar.only_armor': 'O altar só aceita armaduras.',
        'message.otherside.little_angel_wrath': 'A auréola do Little Angel pega fogo: a ira celestial desperta!',
        'item.otherside.seraph_wing.desc': 'A asa de armadura do Little Angel, deixada quando ele é derrotado. Vai no espaço das costas e dá voo (toque duas vezes no pulo)',
        'item.otherside.seraph_wing.dash': 'Planando, %s: Investida Serafim. Um círculo de luz se abre atrás e você dispara à frente, ferindo os monstros no caminho',
        'item.otherside.seraph_wing.crown': 'Fora do planar, %s: Coroa de Cristal. As asas se erguem e uma coroa de cristais de luz explode pelo chão, ferindo e empurrando os monstros em volta',
    },
    'en_us': {
        'block.otherside.soul_altar': 'Soul Altar',
        'item.otherside.divine_seal': 'Anti-Divine Seal',
        'item.otherside.divine_seal.desc': 'A paper written in soul ink. Lay armor on a Soul Altar and use the seal on it',
        'item.otherside.divine_seal.desc2': 'Each level takes 5% off the damage of divine beings (up to III a piece, 60% with all four)',
        'enchantment.otherside.divine_ward': 'Divine Ward',
        'enchantment.otherside.divine_ward.desc': 'Lessens the damage of divine beings, such as the Little Angel',
        'message.otherside.soul_altar.empty': 'Lay a piece of armor on the altar.',
        'message.otherside.soul_altar.full': 'This piece already has Divine Ward at its highest.',
        'message.otherside.soul_altar.only_armor': 'The altar takes only armor.',
        'message.otherside.little_angel_wrath': "The Little Angel's halo catches fire: its heavenly wrath wakes!",
        'item.otherside.seraph_wing.desc': "The Little Angel's armoured wing, left when it is beaten. Worn on the back, it gives flight (press jump twice)",
        'item.otherside.seraph_wing.dash': 'Gliding, %s: Seraph Dash. A circle of light opens behind you and you shoot ahead, hurting the monsters on the way',
        'item.otherside.seraph_wing.crown': 'Out of a glide, %s: Crystal Crown. The wings rise and a crown of crystals of light bursts over the ground, hurting and throwing back the monsters around',
    },
}


def lang():
    for code, entries in LANG.items():
        path = j(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            table = json.load(f)
        table.update(entries)
        save_json(path, table)


if __name__ == '__main__':
    particles()
    altar_textures()
    altar_models()
    seal()
    wing_icon()
    data()
    lang()
