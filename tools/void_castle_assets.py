# 1.44.0: the Void Castle's data (dimension, dimension type, biome), the Void Key (sprite, model, recipe) and the texts.
# Run from the repo root.
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image  # noqa: E402
from race_holo_assets import ASSETS, RES, save_json, save_png, hexc  # noqa: E402

DATA = os.path.join(RES, 'data/otherside')


def key_sprite():
    # a dark iron key, its bow a ring round an ender eye, its bit notched, a teal soul glow on its shaft
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    o, m, l, g, e, p = hexc('#14161C'), hexc('#3D4350'), hexc('#7C8696'), hexc('#3FE0D0'), hexc('#2A8F6A'), hexc('#0B3B2C')
    ring = [(2, 3), (3, 2), (4, 2), (5, 2), (6, 3), (7, 4), (7, 5), (7, 6), (6, 7), (5, 8), (4, 8), (3, 8), (2, 7), (1, 6), (1, 5), (1, 4)]
    for x, y in ring:
        img.putpixel((x, y), m)
    for x, y in ((3, 2), (2, 3), (1, 4)):
        img.putpixel((x, y), l)
    for x, y in ((6, 7), (7, 6), (5, 8)):
        img.putpixel((x, y), o)
    # the eye in the bow
    for x in range(2, 7):
        for y in range(3, 8):
            if (x, y) not in ring:
                img.putpixel((x, y), e)
    img.putpixel((4, 5), p)
    img.putpixel((3, 4), g)
    # the shaft, down to the lower right
    for i in range(6):
        x, y = 7 + i, 7 + i
        img.putpixel((x, y), m)
        img.putpixel((x + 1, y), o if i % 2 else l)
        if i in (1, 3):
            img.putpixel((x, y - 1), g)
    # the bit, notched
    for x, y in ((11, 14), (12, 14), (10, 13), (13, 12), (14, 12), (14, 11)):
        img.putpixel((x, y), m)
    img.putpixel((12, 15), o)
    img.putpixel((15, 11), o)
    save_png(img, 'item/void_key.png')
    save_json(os.path.join(ASSETS, 'models/item/void_key.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/void_key'}})


def data():
    save_json(os.path.join(DATA, 'recipe/void_key.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': [' S ', ' E ', ' I '],
        'key': {'S': {'item': 'otherside:solid_soul'}, 'E': {'item': 'minecraft:ender_eye'}, 'I': {'item': 'minecraft:iron_ingot'}},
        'result': {'id': 'otherside:void_key', 'count': 1}})
    save_json(os.path.join(DATA, 'dimension/void_castle.json'), {
        'type': 'otherside:void_castle',
        'generator': {'type': 'otherside:void_castle',
                      'biome_source': {'type': 'minecraft:fixed', 'biome': 'otherside:void_castle'}}})
    save_json(os.path.join(DATA, 'dimension_type/void_castle.json'), {
        'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.0,
        'fixed_time': 12900, 'logical_height': 320, 'effects': 'otherside:void_castle',
        'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 320,
        'monster_spawn_light_level': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 7},
        'monster_spawn_block_light_limit': 0})
    save_json(os.path.join(DATA, 'worldgen/biome/void_castle.json'), {
        'has_precipitation': False, 'temperature': 0.6, 'downfall': 0.0,
        'effects': {'sky_color': 0x2B2D3A, 'fog_color': 0x3A3C4A, 'water_color': 0x3F76A4, 'water_fog_color': 0x050533,
                    'grass_color': 0x5E7A5A, 'foliage_color': 0x55704F,
                    'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
                    'particle': {'options': {'type': 'minecraft:white_ash'}, 'probability': 0.004}},
        'spawners': {'monster': [
            {'type': 'minecraft:skeleton', 'weight': 60, 'minCount': 1, 'maxCount': 3},
            {'type': 'minecraft:stray', 'weight': 30, 'minCount': 1, 'maxCount': 2},
            {'type': 'minecraft:enderman', 'weight': 10, 'minCount': 1, 'maxCount': 1}]},
        'spawn_costs': {}, 'carvers': {}, 'features': []})


TEXTS = {
    'item.otherside.void_key': ('Chave do Vazio', 'Void Key'),
    'item.otherside.void_key.desc': ('Use para ir ao Castelo no Vazio; use lá para voltar', 'Use it to go to the Void Castle; use it there to come back'),
    'message.otherside.void_key.arrive': ('O Castelo no Vazio', 'The Void Castle'),
    'message.otherside.void_key.back': ('De volta', 'Back again'),
    'dimension.otherside.void_castle': ('Castelo no Vazio', 'Void Castle'),
}


def lang():
    for path, idx in (('assets/otherside/lang/pt_br.json', 0), ('assets/otherside/lang/en_us.json', 1)):
        full = os.path.join(RES, path)
        d = json.load(open(full, encoding='utf-8'))
        for k, v in TEXTS.items():
            d[k] = v[idx]
        with open(full, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write('\n')


def main():
    key_sprite()
    data()
    lang()
    print('ok')


if __name__ == '__main__':
    main()
