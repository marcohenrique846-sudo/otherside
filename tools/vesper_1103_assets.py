"""1.103.0: Vesperite becomes a metal. The ore gives it raw, a furnace or a blast furnace makes the bar of it (the bar keeps the id `vesperite`, so
the recipes and what people already hold stay as they were); the ore's new look; and every text of the version that is not the bestiary's.

    python tools/vesper_1103_assets.py            (from the root of the repository; after violet_1102_assets.py and bench_1102_assets.py)
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, D, RES, join, write  # noqa: E402

# the ore: nuggets of metal lying slantwise in the rock, their upper edge lit, a cyan thread in the larger ones
METAL = {'k': '1c0b34', 'd': '43207a', 'm': '6c34b4', 'l': '9a5fe0', 'h': 'cfa4ff', 'w': 'f2e2ff', 'c': '6fe8ee', 'C': '2f9fb4'}
ORE = """
................
..klhk......kk..
.klhcmk....khlk.
.kmcCmdk..klmmk.
..kmmdk...kmcdk.
...kkk.....kddk.
.........kk.kk..
....kk..klhk....
...khlk.kmwlk...
..klmmdkkmcmdk..
..kmdk...kCmdk..
...kk.....kkk...
.kk.........khk.
khlk...kk..klmdk
kmcdk.klhk..kdk.
.kkk..kmdk......
"""


def ore():
    for name, line in (('vesperite_ore', '2a1c3e'), ('deepslate_vesperite_ore', '160a28')):
        img = Image.new('RGBA', (16, 16))
        rows = ORE.strip('\n').split('\n')
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
        for y, row in enumerate(rows):
            for x, k in enumerate(row):
                # (the dark line only on the shadow's side, below and to the right of the metal)
                if k == 'k' and not (rows[y - 1][x] not in '.k' and y or rows[y][x - 1] not in '.k' and x):
                    continue
                if k != '.':
                    c = line if k == 'k' else METAL[k]
                    img.putpixel((x, y), tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
        img.save(os.path.join(A, 'textures', 'block', name + '.png'))


def data():
    write(os.path.join(A, 'models', 'item', 'raw_vesperite.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/raw_vesperite'}})
    for name in ('vesperite_ore', 'deepslate_vesperite_ore'):
        path = os.path.join(D, 'loot_table', 'blocks', name + '.json')
        text = open(path, encoding='utf-8').read().replace('"otherside:vesperite"', '"otherside:raw_vesperite"')
        write(path, json.loads(text))
    for what in ('raw_vesperite', 'vesperite_ore', 'deepslate_vesperite_ore'):
        for kind, ticks in (('smelting', 200), ('blasting', 100)):
            write(os.path.join(D, 'recipe', f'vesperite_from_{kind}_{what}.json'), {
                'type': f'minecraft:{kind}', 'category': 'misc', 'group': 'vesperite', 'ingredient': {'item': f'otherside:{what}'},
                'result': {'id': 'otherside:vesperite'}, 'experience': 1.0, 'cookingtime': ticks})
    # a metal, no longer a gem
    tags = os.path.join(RES, 'data', 'c', 'tags', 'item')
    gems = os.path.join(tags, 'gems.json')
    if os.path.exists(gems):
        table = json.load(open(gems, encoding='utf-8'))
        table['values'] = [v for v in table['values'] if v != 'otherside:vesperite']
        if table['values']:
            write(gems, table)
        else:
            os.remove(gems)
    join(os.path.join(tags, 'ingots.json'), 'otherside:vesperite')
    join(os.path.join(tags, 'ingots', 'vesperite.json'), 'otherside:vesperite')
    join(os.path.join(tags, 'raw_materials.json'), 'otherside:raw_vesperite')
    join(os.path.join(tags, 'raw_materials', 'vesperite.json'), 'otherside:raw_vesperite')


TEXTS = {
    'item.otherside.vesperite': ('Barra de Vesperita', 'Vesperite Ingot'),
    'item.otherside.raw_vesperite': ('Vesperita Bruta', 'Raw Vesperite'),
    'screen.otherside.book.tab.bench': ('Bancada', 'Soul Bench'),
    'screen.otherside.book.bench_title': ('Bancada das Almas', 'Soul Bench'),
    'screen.otherside.book.bench_how': (
        'Coloque quatro num quadrado de 2 por 2. Ponha com o botão direito até quatro ingredientes diferentes nos arcos, em qualquer ordem. Quando o que você quer aparecer no círculo do meio, clique nele para pegar.',
        'Set four in a square of 2 by 2. Right-click to lay up to four different ingredients on the arcs, in any order. When what you want appears in the circle, click it to take it.'),
    'screen.otherside.book.bench_make': ('Para fazer a bancada', 'To make the bench'),
    'screen.otherside.book.bench_needs': ('Leva', 'It takes'),
    'screen.otherside.book.bench_more': ('Você tem %s de %s', 'You have %s of %s'),
    'screen.otherside.book.bench_ready': ('Você tem tudo!', 'You have it all!'),
    'hud.otherside.bench': ('Bancada das Almas', 'Soul Bench'),
    'hud.otherside.bench.empty': ('Vazia: ponha os ingredientes nos arcos', 'Empty: lay ingredients on the arcs'),
    'hud.otherside.bench.take': ('Clique no círculo para pegar', 'Click the circle to take it'),
    'hud.otherside.bench.missing': ('Para %s falta:', 'Missing for %s:'),
    'hud.otherside.bench.nothing': ('Isso junto não vira nada', 'These make nothing together'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    ore()
    data()
    texts()
