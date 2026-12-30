"""Assets of the 1.77.0 update: the mage's secret on the Fountain Island.

Run from the project root: python tools/wizard_177_assets.py

Writes:
(1.102.0: the attire's texture is now of tools/archmage_1102_model.py and its icons of tools/items_199_sprites.py: this one no longer writes them)
- textures/models/armor/archmage.png (the attire's texture; the boxes are those of client/armor/ArchmageModel);
- the textures and item models of the Archmage's Key and the four pieces;
- the keyhole's textures, block model and blockstate;
- the loot of the old well's and the mage's chests, and the pieces in the vanilla armor tags;
- the lang entries (the bestiary's texts come from tools/bestiary_texts.py).
"""
import json
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import ASSETS, DATA, ROOT, save_json, save_png  # noqa: E402

OUTLINE = (24, 12, 40, 255)
VIOLET = [(38, 20, 70), (52, 30, 94), (68, 42, 118), (88, 58, 142)]
INDIGO = [(22, 20, 50), (32, 30, 70), (44, 42, 90), (58, 56, 110)]
LEATHER = [(34, 22, 20), (50, 33, 28), (68, 46, 38), (88, 62, 50)]
GOLD = [(134, 92, 30), (196, 146, 46), (236, 192, 78), (255, 232, 150)]
CYAN = (130, 232, 255, 255)

rng = random.Random(177)


def j(*parts):
    return os.path.join(*parts)


# ---------------------------------------------------------------------------------------------------------------------
# The attire's texture
# ---------------------------------------------------------------------------------------------------------------------

def faces(u, v, w, h, d):
    """The rectangles of a box's faces on its texture: name -> (x, y, width, height)."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def cloth(px, rect, ramp, shade):
    """Woven cloth: folds a column wide, darker toward the foot, a speck of another tone here and there."""
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            tone = 2 if x % 3 == 1 else 1
            if h > 3 and y > h * 0.7:
                tone -= 1
            if rng.random() < 0.12:
                tone += rng.choice((-1, 1))
            c = ramp[max(0, min(3, tone + shade))]
            px[x0 + x, y0 + y] = c + (255,)


def box(img, u, v, w, h, d, ramp, hem=None, top_trim=None, stars=0):
    px = img.load()
    for name, rect in faces(u, v, w, h, d).items():
        shade = 1 if name == 'top' else -1 if name == 'bottom' else 0
        cloth(px, rect, ramp, shade)
        x0, y0, rw, rh = rect
        side = name not in ('top', 'bottom')
        if side and hem:
            for x in range(rw):
                px[x0 + x, y0 + rh - 1] = hem[1] + (255,)
                if rh > 2:
                    px[x0 + x, y0 + rh - 2] = (hem[3] if x % 3 == 0 else hem[2]) + (255,)
        if side and top_trim:
            for x in range(rw):
                px[x0 + x, y0] = top_trim[2] + (255,)
        if side and stars and rw >= 4 and rh >= 6:
            for _ in range(stars):
                sx, sy = x0 + rng.randrange(1, rw - 1), y0 + rng.randrange(1, rh - 3)
                px[sx, sy] = (GOLD[3] + (255,)) if rng.random() < 0.6 else CYAN
                for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if rng.random() < 0.35:
                        px[sx + ox, sy + oy] = GOLD[1] + (255,)


def line(img, rect, column, ramp):
    """A gold seam down the middle of a face."""
    px = img.load()
    x0, y0, w, h = rect
    for y in range(h):
        px[x0 + column, y0 + y] = (ramp[3] if y % 4 == 0 else ramp[2]) + (255,)


def attire():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    # the hat: brim, band, the point in four lengths, the buckle's star
    box(img, 0, 0, 14, 1, 14, VIOLET, hem=None, top_trim=GOLD)
    px = img.load()
    x0, y0, w, h = faces(0, 0, 14, 1, 14)['top']
    for y in range(h):
        for x in range(w):
            if x in (0, w - 1) or y in (0, h - 1):
                px[x0 + x, y0 + y] = GOLD[1 + (x + y) % 2] + (255,)
    box(img, 56, 0, 9, 3, 9, GOLD)
    for name, rect in faces(56, 0, 9, 3, 9).items():
        if name not in ('top', 'bottom'):
            for x in range(rect[2]):
                px[rect[0] + x, rect[1] + 1] = (INDIGO[1] if x % 2 else INDIGO[2]) + (255,)
    box(img, 92, 0, 7, 4, 7, VIOLET, stars=1)
    box(img, 0, 16, 5, 4, 5, VIOLET, stars=0)
    box(img, 20, 16, 3, 4, 3, VIOLET)
    box(img, 32, 16, 2, 3, 2, VIOLET, hem=GOLD)
    box(img, 40, 16, 3, 3, 1, GOLD)
    px[41, 18] = CYAN
    px[42, 18] = CYAN
    # the robe
    box(img, 0, 32, 8, 12, 4, VIOLET, stars=3)
    line(img, faces(0, 32, 8, 12, 4)['front'], 3, GOLD)
    line(img, faces(0, 32, 8, 12, 4)['front'], 4, GOLD)
    box(img, 24, 32, 10, 4, 1, INDIGO, top_trim=GOLD)
    box(img, 46, 32, 1, 3, 3, INDIGO, top_trim=GOLD)
    box(img, 56, 32, 9, 2, 5, LEATHER, hem=GOLD)
    fx, fy, fw, _ = faces(56, 32, 9, 2, 5)['front']
    for x in (3, 4, 5):
        px[fx + x, fy] = GOLD[3] + (255,)
        px[fx + x, fy + 1] = (CYAN if x == 4 else GOLD[2] + (255,))
    box(img, 92, 32, 10, 2, 6, INDIGO, hem=GOLD)
    box(img, 0, 48, 4, 12, 4, VIOLET, stars=1)
    box(img, 16, 48, 5, 4, 5, INDIGO, hem=GOLD, top_trim=GOLD)
    box(img, 40, 48, 9, 11, 1, VIOLET, hem=GOLD, stars=3)
    line(img, faces(40, 48, 9, 11, 1)['front'], 4, GOLD)
    box(img, 60, 48, 9, 11, 1, VIOLET, hem=GOLD, stars=4)
    box(img, 80, 48, 1, 11, 5, VIOLET, hem=GOLD, stars=1)
    # trousers and their sash
    box(img, 0, 72, 4, 12, 4, INDIGO)
    box(img, 16, 72, 8, 3, 4, LEATHER, hem=GOLD)
    # boots
    box(img, 0, 96, 4, 6, 4, LEATHER, hem=GOLD)
    box(img, 16, 96, 4, 2, 2, LEATHER, top_trim=GOLD)
    box(img, 28, 96, 5, 2, 5, INDIGO, hem=GOLD)
    # save_png(img, 'models/armor/archmage.png')  (1.102.0: see tools/archmage_1102_model.py)


# ---------------------------------------------------------------------------------------------------------------------
# Item icons
# ---------------------------------------------------------------------------------------------------------------------

PALETTE = {'o': OUTLINE[:3], 'd': VIOLET[0], 'v': VIOLET[1], 'V': VIOLET[2], 'l': VIOLET[3], 'g': GOLD[1], 'G': GOLD[2],
           'Y': GOLD[3], 'c': (130, 232, 255), 'w': (255, 255, 255), 'i': INDIGO[1], 'I': INDIGO[2], 'b': LEATHER[1],
           'B': LEATHER[2], 'L': LEATHER[3]}

ICONS = {
    'archmage_hat': [
        '................',
        '..........oo....',
        '.........oVVo...',
        '........oVlo....',
        '.......oVlo.....',
        '......ovVlo.....',
        '......ovVVlo....',
        '.....ovvVYlo....',
        '.....ovVYYYo....',
        '....ovvVVYlVo...',
        '....ogGGYcYGgo..',
        '...odvvVVVVlvo..',
        '.oooovvVVVVvooo.',
        'ogGGgooooooogGgo',
        '.ooggGGGGGGggoo.',
        '...oooooooooo...',
    ],
    'archmage_robe': [
        '................',
        '...ooo....ooo...',
        '..oiGioooGioo...',
        '.oVviGGGGGivVo..',
        'oVVvvdiGGidvVVo.',
        'oVVovvVGGVvvoVVo',
        'ogGovVVGGVVvogGo',
        '.oo.ovVGGVvo.oo.',
        '....obBYcBBo....',
        '....ovVGGVvo....',
        '...ovvVGGVvvo...',
        '...ovVcGGVVvo...',
        '..ovvVVGGVcvvo..',
        '..ovVVVGGVVVvo..',
        '..ogGgGGGGgGgo..',
        '...oooooooooo...',
    ],
    'archmage_trousers': [
        '................',
        '....oooooooo....',
        '...ogGGYYGGgo...',
        '...obBBccBBbo...',
        '...oiIIIIIIio...',
        '...oiIIiiIIio...',
        '...oiIIooIIio...',
        '...oiIIooIIio...',
        '...oiIIooIIio...',
        '...oiIio.oiIio..',
        '...oiIio.oiIio..',
        '...oiIio.oiIio..',
        '...ogGgo.ogGgo..',
        '....ooo...ooo...',
        '................',
        '................',
    ],
    'archmage_boots': [
        '................',
        '................',
        '................',
        '..oooo....oooo..',
        '.ogGGgo..ogGGgo.',
        '.oiIIio..oiIIio.',
        '..obBo....obBo..',
        '..obBo....obBo..',
        '..obBo....obBo..',
        '.oobBo....obBoo.',
        'obBBLo....oLBBbo',
        'obLLco....ocLLbo',
        'ogGGgo....ogGGgo',
        '.oooo......oooo.',
        '................',
        '................',
    ],
    'archmage_key': [
        '................',
        '.........ooo....',
        '........oGYGo...',
        '.......oGocoGo..',
        '.......oYcwcYo..',
        '.......oGocoGo..',
        '........oGYGo...',
        '.......oYGoo....',
        '......oYGo......',
        '.....oYGo.......',
        '....oYGgo.......',
        '...oYGoGgo......',
        '..oYGo.ooo......',
        '.oYGgGo.........',
        '..ooooo.........',
        '................',
    ],
}


def icons():
    for name, rows in ICONS.items():
        if name != 'archmage_key':
            continue  # (tools/items_199_sprites.py)
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        for y, row in enumerate(rows):
            assert len(row) == 16, (name, y, len(row))
            for x, ch in enumerate(row):
                if ch != '.':
                    px[x, y] = PALETTE[ch] + (255,)
        save_png(img, 'item/%s.png' % name)
        parent = 'item/handheld' if name == 'archmage_key' else 'item/generated'
        save_json(j(ASSETS, 'models', 'item', name + '.json'),
                  {'parent': 'minecraft:' + parent, 'textures': {'layer0': 'otherside:item/' + name}})


# ---------------------------------------------------------------------------------------------------------------------
# The keyhole
# ---------------------------------------------------------------------------------------------------------------------

def keyhole():
    def stone():
        img = Image.new('RGBA', (16, 16))
        px = img.load()
        for y in range(16):
            for x in range(16):
                base = 54 + rng.randrange(-5, 6)
                px[x, y] = (base, base - 2, base + 8, 255)
        return img

    save_png(stone(), 'block/arcane_keyhole_side.png')
    for name, glow, core in (('arcane_keyhole_top', GOLD[2] + (255,), (150, 90, 230, 255)),
                             ('arcane_keyhole_open', GOLD[3] + (255,), CYAN)):
        img = stone()
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 15, 15], outline=(30, 24, 42, 255))
        d.rectangle([2, 2, 13, 13], outline=GOLD[1] + (255,))
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            d.point((x, y), fill=glow)
        d.ellipse([5, 4, 10, 9], fill=glow)
        d.polygon([(7, 8), (8, 8), (10, 12), (5, 12)], fill=glow)
        d.ellipse([6, 5, 9, 8], fill=core)
        d.line([(7, 9), (7, 11)], fill=core)
        d.line([(8, 9), (8, 11)], fill=core)
        save_png(img, 'block/%s.png' % name)
    for model, top in (('arcane_keyhole', 'arcane_keyhole_top'), ('arcane_keyhole_open', 'arcane_keyhole_open')):
        save_json(j(ASSETS, 'models', 'block', model + '.json'), {
            'parent': 'minecraft:block/cube_bottom_top',
            'textures': {'top': 'otherside:block/' + top, 'side': 'otherside:block/arcane_keyhole_side',
                         'bottom': 'otherside:block/arcane_keyhole_side'}})
    save_json(j(ASSETS, 'blockstates', 'arcane_keyhole.json'), {'variants': {
        'turn=%d' % t: {'model': 'otherside:block/' + ('arcane_keyhole' if t == 0 else 'arcane_keyhole_open')}
        for t in range(10)}})


# ---------------------------------------------------------------------------------------------------------------------
# Data
# ---------------------------------------------------------------------------------------------------------------------

def item(name, low=1, high=1):
    entry = {'type': 'minecraft:item', 'name': name}
    if high > 1:
        entry['functions'] = [{'function': 'minecraft:set_count',
                               'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]
    return entry


def pool(*entries, rolls=1):
    return {'rolls': rolls, 'entries': list(entries)}


def data():
    loot = j(DATA, 'loot_table', 'chests')
    save_json(j(loot, 'old_well.json'), {'type': 'minecraft:chest', 'pools': [
        pool(item('otherside:archmage_key')),
        pool(item('minecraft:emerald', 3, 8)),
        pool(item('otherside:soul', 2, 5), item('minecraft:lapis_lazuli', 4, 10), item('minecraft:amethyst_shard', 3, 7), rolls=2),
    ]})
    save_json(j(loot, 'mage_room.json'), {'type': 'minecraft:chest', 'pools': [
        pool(item('otherside:archmage_hat')),
        pool(item('otherside:archmage_robe')),
        pool(item('otherside:archmage_trousers')),
        pool(item('otherside:archmage_boots')),
        pool(item('otherside:solid_soul', 2, 4)),
        pool(item('minecraft:experience_bottle', 4, 9), item('minecraft:lapis_lazuli', 8, 16), item('minecraft:book', 2, 5), rolls=2),
    ]})
    for tag, name in (('head_armor', 'archmage_hat'), ('chest_armor', 'archmage_robe'), ('leg_armor', 'archmage_trousers'),
                      ('foot_armor', 'archmage_boots')):
        path = j(ROOT, 'data', 'minecraft', 'tags', 'item', tag + '.json')
        with open(path, encoding='utf-8') as f:
            tags = json.load(f)
        if 'otherside:' + name not in tags['values']:
            tags['values'].append('otherside:' + name)
        save_json(path, tags)


LANG = {
    'pt_br': {
        'block.otherside.arcane_keyhole': 'Fechadura Arcana',
        'item.otherside.archmage_key': 'Chave do Arquimago',
        'item.otherside.archmage_key.desc': 'Gire-a na fechadura do chão do coreto, no lago da Praça da Fonte.',
        'item.otherside.archmage_hat': 'Chapéu do Arquimago',
        'item.otherside.archmage_robe': 'Manto do Arquimago',
        'item.otherside.archmage_trousers': 'Calças do Arquimago',
        'item.otherside.archmage_boots': 'Botas do Arquimago',
        'item.otherside.archmage.magic': 'Dano mágico: -%s%% por peça',
        'item.otherside.archmage.divine': 'Magia Divina: -%s%% por peça',
        'item.otherside.archmage.whole': 'Conjunto completo:',
        'item.otherside.archmage.grimoire': ' Magias do Grimório sem o Grimório',
        'item.otherside.archmage.training': ' XP de magia x%s',
        'message.otherside.keyhole_locked': 'Trancada. Há uma chave guardada num velho poço, do outro lado da ilha.',
        'message.otherside.keyhole_opens': 'A chave gira, e o chão começa a se abrir...',
        'item.otherside.seraph_wing.flight': 'Planando: mouse inclina, A e D viram',
        'item.otherside.seraph_wing.flight2': 'W e S: velocidade. W duas vezes: avanço',
    },
    'en_us': {
        'block.otherside.arcane_keyhole': 'Arcane Keyhole',
        'item.otherside.archmage_key': "Archmage's Key",
        'item.otherside.archmage_key.desc': "Turn it in the lock in the floor of the lake pavilion, on the Fountain Island.",
        'item.otherside.archmage_hat': "Archmage's Hat",
        'item.otherside.archmage_robe': "Archmage's Robe",
        'item.otherside.archmage_trousers': "Archmage's Trousers",
        'item.otherside.archmage_boots': "Archmage's Boots",
        'item.otherside.archmage.magic': 'Magic damage: -%s%% a piece',
        'item.otherside.archmage.divine': 'Divine Magic: -%s%% a piece',
        'item.otherside.archmage.whole': 'The whole attire:',
        'item.otherside.archmage.grimoire': " The grimoire's spells without a grimoire",
        'item.otherside.archmage.training': ' Magic XP x%s',
        'message.otherside.keyhole_locked': 'Locked. A key is kept in an old well, across the island.',
        'message.otherside.keyhole_opens': 'The key turns, and the floor begins to open...',
        'item.otherside.seraph_wing.flight': 'Gliding: the mouse rolls, A and D turn',
        'item.otherside.seraph_wing.flight2': 'W and S: speed. W twice: dash',
    },
}


def lang():
    for code, entries in LANG.items():
        path = j(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            words = json.load(f)
        words.update(entries)
        save_json(path, words)


if __name__ == '__main__':
    attire()
    icons()
    keyhole()
    data()
    lang()
