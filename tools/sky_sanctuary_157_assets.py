"""Assets of the 1.57.0 update (the Sky Sanctuary, the Celestial Key, the Seraph Wing).

Run from the project root: python tools/sky_sanctuary_157_assets.py

Writes:
- textures/item/celestial_key.png and models/item/celestial_key.json: a gold key, its bow a pair of little wings round a blue gem;
- textures/gui/star_atlas/planet_sky_sanctuary.png: the sanctuary's world, a pale gold planet wrapped in white clouds;
- the Sky Sanctuary's dimension, dimension type and biome;
- the lang entries (the bestiary's texts come from tools/bestiary_texts.py).
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import ASSETS, DATA, planet, mix, save_json, save_png  # noqa: E402


def key():
    o = (58, 34, 6)       # outline
    d = (176, 118, 22)    # gold, dark
    g = (236, 186, 52)    # gold
    l = (255, 236, 140)   # gold, light
    w = (236, 240, 255)   # wing white
    v = (170, 190, 255)   # wing shade
    b = (70, 170, 255)    # gem
    B = (190, 240, 255)   # gem light
    rows = [
        '................',
        '..wv.......vw...',
        '.wwvo.ooo.ovww..',
        '.wvvoglllgoovw..',
        '..vvoglBbgdovv..',
        '...ooglbbgdo....',
        '....ogggddo.....',
        '.....oggdo......',
        '......ogdo......',
        '......ogdo......',
        '......ogdooo....',
        '......ogggdo....',
        '......ogdooo....',
        '......oglgdo....',
        '......ogdooo....',
        '.......oo.......',
    ]
    pal = {'o': o, 'd': d, 'g': g, 'l': l, 'w': w, 'v': v, 'b': b, 'B': B}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch] + (255,)
    save_png(img, 'item/celestial_key.png')
    save_json(os.path.join(ASSETS, 'models', 'item', 'celestial_key.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/celestial_key'}})


def sanctuary(v, w, x, y, z):
    # pale gold land, with white cloud bands drifting over it
    c = mix((210, 175, 90), (250, 225, 150), max(0.0, min(1.0, (v + 0.7) / 1.4)))
    if w > 0.15:
        c = mix(c, (250, 252, 255), min(1.0, (w - 0.15) * 2.2))
    return c


def jsons():
    save_json(os.path.join(DATA, 'dimension', 'sky_sanctuary.json'), {
        'type': 'otherside:sky_sanctuary',
        'generator': {
            'type': 'otherside:sky_sanctuary',
            'biome_source': {'type': 'minecraft:fixed', 'biome': 'otherside:sky_sanctuary'},
        },
    })
    save_json(os.path.join(DATA, 'dimension_type', 'sky_sanctuary.json'), {
        'ultrawarm': False,
        'natural': False,
        'piglin_safe': False,
        'respawn_anchor_works': False,
        'bed_works': True,
        'has_raids': False,
        'has_skylight': True,
        'has_ceiling': False,
        'coordinate_scale': 1.0,
        'ambient_light': 0.0,
        'fixed_time': 5000,
        'logical_height': 384,
        'effects': 'minecraft:overworld',
        'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': 0,
        'height': 384,
        'monster_spawn_light_level': 0,
        'monster_spawn_block_light_limit': 0,
    })
    save_json(os.path.join(DATA, 'worldgen', 'biome', 'sky_sanctuary.json'), {
        'has_precipitation': False,
        'temperature': 0.8,
        'downfall': 0.0,
        'effects': {
            'sky_color': 8900351,
            'fog_color': 14544639,
            'water_color': 4566514,
            'water_fog_color': 267827,
            'grass_color': 8253025,
            'foliage_color': 11063687,
            'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
            'particle': {'options': {'type': 'minecraft:end_rod'}, 'probability': 0.0015},
        },
        'spawners': {},
        'spawn_costs': {},
        'carvers': {},
        'features': [],
    })


LANG = {
    'pt_br': {
        'item.otherside.celestial_key': 'Chave Celestial',
        'item.otherside.celestial_key.desc': 'Dropada por The Silhouette. No Atlas Estelar, abre o caminho para o Santuário Celeste',
        'entity.otherside.seraph_wing': 'Asa Serafim',
        'atlas.otherside.place.sky_sanctuary': 'Santuário Celeste',
        'atlas.otherside.place.sky_sanctuary.desc': 'Uma ilha no céu com o templo do Little Angel',
        'atlas.otherside.sealed': 'Selado: precisa de uma Chave Celestial',
        'atlas.otherside.seal.title': '%s está selado',
        'atlas.otherside.seal.text': 'Uma Chave Celestial quebra o selo e abre o caminho para sempre. A chave é gasta.',
        'atlas.otherside.seal.keys': 'Chaves Celestiais: %s',
        'atlas.otherside.seal.unlock': 'Desbloquear',
        'atlas.otherside.seal.cancel': 'Cancelar',
        'atlas.otherside.unsealed': 'O caminho para %s foi aberto',
        'message.otherside.sanctuary.angel': 'Algo desce do céu sobre o templo...',
        'item.otherside.star_atlas.desc': 'Use para abrir a galáxia e viajar entre o Overworld, o Castelo no Vazio e o Santuário Celeste',
    },
    'en_us': {
        'item.otherside.celestial_key': 'Celestial Key',
        'item.otherside.celestial_key.desc': 'Dropped by The Silhouette. In the Star Atlas, it opens the way to the Sky Sanctuary',
        'entity.otherside.seraph_wing': 'Seraph Wing',
        'atlas.otherside.place.sky_sanctuary': 'Sky Sanctuary',
        'atlas.otherside.place.sky_sanctuary.desc': "An island in the sky with the Little Angel's temple",
        'atlas.otherside.sealed': 'Sealed: needs a Celestial Key',
        'atlas.otherside.seal.title': '%s is sealed',
        'atlas.otherside.seal.text': 'A Celestial Key breaks the seal and opens the way for good. The key is spent.',
        'atlas.otherside.seal.keys': 'Celestial Keys: %s',
        'atlas.otherside.seal.unlock': 'Unlock',
        'atlas.otherside.seal.cancel': 'Cancel',
        'atlas.otherside.unsealed': 'The way to %s is open',
        'message.otherside.sanctuary.angel': 'Something comes down from the sky over the temple...',
        'item.otherside.star_atlas.desc': 'Use to open the galaxy and travel between the Overworld, the Void Castle and the Sky Sanctuary',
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
    key()
    planet('sky_sanctuary', sanctuary, 157, (255, 230, 160))
    jsons()
    lang()
