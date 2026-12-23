"""Assets of the 1.68.0 update (the Fountain Plaza, Mit, the Astral Key).

Run from the project root: python tools/fountain_plaza_168_assets.py

Writes:
- textures/item/astral_key.png and models/item/astral_key.json: a silver key, its bow a violet star;
- textures/gui/star_atlas/planet_fountain_plaza.png: the plaza's world, a green planet with blue lakes and white cloud;
- the Fountain Plaza's dimension, dimension type (a day and a night, unlike the Sky Sanctuary) and biome;
- the lang entries: Mit's lines, the shopkeepers, the keys, the atlas (the bestiary's texts come from tools/bestiary_texts.py).
Mit's model and texture come from tools/mit_mesh_export.js and tools/mit_mesh_168.py.
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import ASSETS, DATA, planet, mix, save_json, save_png  # noqa: E402


def key():
    o = (34, 20, 58)      # outline
    d = (120, 128, 150)   # silver, dark
    s = (190, 198, 214)   # silver
    l = (240, 244, 255)   # silver, light
    v = (130, 70, 230)    # star violet
    V = (200, 160, 255)   # star light
    W = (255, 255, 255)
    rows = [
        '.......o........',
        '......oVo.......',
        '..oo.oVWVo.oo...',
        '..oVooVWVooVo...',
        '...oVVVWVVVo....',
        '....oVvVvVo.....',
        '...oVvvovvVo....',
        '...oVoo.ooVo....',
        '....o.osdo.o....',
        '......oldo......',
        '......osdooo....',
        '......osssdo....',
        '......osdooo....',
        '......olsddo....',
        '......osdooo....',
        '.......oo.......',
    ]
    pal = {'o': o, 'd': d, 's': s, 'l': l, 'v': v, 'V': V, 'W': W}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch] + (255,)
    save_png(img, 'item/astral_key.png')
    save_json(os.path.join(ASSETS, 'models', 'item', 'astral_key.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/astral_key'}})


def plaza(v, w, x, y, z):
    # green land, blue lakes, white cloud
    if v < -0.15:
        c = mix((40, 110, 190), (80, 170, 230), max(0.0, min(1.0, (v + 0.7) / 0.55)))
    else:
        c = mix((70, 150, 70), (150, 200, 100), max(0.0, min(1.0, (v + 0.15) / 0.8)))
    if w > 0.25:
        c = mix(c, (250, 252, 255), min(1.0, (w - 0.25) * 2.0))
    return c


def jsons():
    # (1.69.0: the dimension is otherside:fountain_island, 1.72.0 otherside:fountain_castle, 1.73.0 otherside:fountain_keep, 1.76.0 otherside:fountain_lake, 1.77.0 otherside:fountain_arcana, 1.91.0 otherside:fountain_grotto; its type, generator and biome keep the fountain_plaza name)
    save_json(os.path.join(DATA, 'dimension', 'fountain_grotto.json'), {
        'type': 'otherside:fountain_plaza',
        'generator': {
            'type': 'otherside:fountain_plaza',
            'biome_source': {'type': 'minecraft:fixed', 'biome': 'otherside:fountain_plaza'},
        },
    })
    save_json(os.path.join(DATA, 'dimension_type', 'fountain_plaza.json'), {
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
        'logical_height': 384,
        'effects': 'minecraft:overworld',
        'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': 0,
        'height': 384,
        'monster_spawn_light_level': 0,
        'monster_spawn_block_light_limit': 0,
    })
    save_json(os.path.join(DATA, 'worldgen', 'biome', 'fountain_plaza.json'), {
        'has_precipitation': False,
        'temperature': 0.8,
        'downfall': 0.4,
        'effects': {
            'sky_color': 7907327,
            'fog_color': 12638463,
            'water_color': 4159204,
            'water_fog_color': 329011,
            'grass_color': 7979098,
            'foliage_color': 6533167,
            'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
        },
        'spawners': {},
        'spawn_costs': {},
        'carvers': {},
        'features': [],
    })


SHOPS_PT = {'weapons': 'Armeiro', 'magic': 'Mago', 'explorer': 'Cartógrafo', 'apothecary': 'Boticário', 'food': 'Cozinheiro',
            'tech': 'Técnico'}
SHOPS_EN = {'weapons': 'Armourer', 'magic': 'Mage', 'explorer': 'Cartographer', 'apothecary': 'Apothecary', 'food': 'Cook',
            'tech': 'Technician'}

LINES_PT = {
    'hello': ['Olá, amigo! Eu sou a Mit.',
              'Vim de outro mundo para te ajudar.',
              'Lá no vazio há um castelo no alto de uma montanha. No meio dele, numa arena fechada, mora uma sombra chamada The Silhouette.',
              'Tome esta Chave Astral. Use-a no seu Atlas Estelar e o caminho para o Castelo no Vazio se abre!'],
    'again_castle': ['Ué, cadê a chave? Tudo bem, eu tenho outra.',
                     'Use-a no Atlas Estelar para abrir o caminho do Castelo no Vazio.'],
    'waiting': ['O Castelo no Vazio te espera!',
                'A arena de The Silhouette só abre com a Chave do Vazio. Procure nos baús do castelo.',
                'Quando você o vencer, volte aqui. Tenho mais uma coisa para você.'],
    'victory': ['Você venceu The Silhouette! Eu sabia que você conseguiria.',
                'Agora eu posso te dar isto: a Chave Celestial.',
                'Ela abre o caminho para a ilha do anjo, lá no alto do céu. Use-a no Atlas Estelar.',
                'Mas tome cuidado: quem guarda aquele templo é o Little Angel.'],
    'again_angel': ['Perdeu a Chave Celestial? Aqui está outra.',
                    'A ilha do anjo te espera no Atlas Estelar.'],
    'chat': ['As lojas da praça têm de tudo. Dê uma olhada!',
             'Esta fonte é a mais bonita de todos os mundos que eu já vi.',
             'No meu mundo as estrelas cantam à noite. Aqui elas são bem quietinhas.',
             'Você já falou com todos os vendedores? Cada um vende coisas diferentes.',
             'Se precisar de mim, estou aqui perto da fonte.'],
}
LINES_EN = {
    'hello': ["Hello, friend! I'm Mit.",
              'I came from another world to help you.',
              'Out in the void there is a castle on top of a mountain. In the middle of it, in a closed arena, lives a shadow called The Silhouette.',
              'Take this Astral Key. Use it in your Star Atlas and the way to the Void Castle will open!'],
    'again_castle': ["Huh, where's the key? That's alright, I have another.",
                     'Use it in the Star Atlas to open the way to the Void Castle.'],
    'waiting': ['The Void Castle awaits you!',
                "The Silhouette's arena only opens with the Void Key. Look in the castle's chests.",
                'When you beat him, come back here. I have one more thing for you.'],
    'victory': ['You beat The Silhouette! I knew you could do it.',
                'Now I can give you this: the Celestial Key.',
                "It opens the way to the angel's island, high up in the sky. Use it in the Star Atlas.",
                'But be careful: that temple is guarded by the Little Angel.'],
    'again_angel': ['Lost the Celestial Key? Here is another.',
                    "The angel's island awaits you in the Star Atlas."],
    'chat': ['The shops on the plaza have everything. Take a look!',
             'This fountain is the most beautiful in all the worlds I have seen.',
             'In my world the stars sing at night. Here they are very quiet.',
             'Have you talked to all the sellers? Each one sells different things.',
             "If you need me, I'm right here by the fountain."],
}


def lang_entries(code):
    pt = code == 'pt_br'
    out = {
        'entity.otherside.mit': 'Mit',
        'entity.otherside.plaza_merchant': 'Vendedor da Praça' if pt else 'Plaza Merchant',
        'item.otherside.astral_key': 'Chave Astral' if pt else 'Astral Key',
        'item.otherside.astral_key.desc': ('Dada pela Mit. No Atlas Estelar, abre o caminho para o Castelo no Vazio' if pt
                                           else 'Given by Mit. In the Star Atlas, it opens the way to the Void Castle'),
        'item.otherside.celestial_key.desc': ('Dada pela Mit depois de vencer The Silhouette. No Atlas Estelar, abre o caminho para o Santuário Celeste'
                                              if pt else 'Given by Mit once The Silhouette is beaten. In the Star Atlas, it opens the way to the Sky Sanctuary'),
        'atlas.otherside.place.fountain_plaza': 'Praça da Fonte' if pt else 'Fountain Plaza',
        'atlas.otherside.place.fountain_plaza.desc': ('Uma ilha com uma praça, uma fonte gigante, lojas e a Mit' if pt
                                                      else 'An island with a square, a giant fountain, shops and Mit'),
        'atlas.otherside.sealed': 'Selado: precisa de: %s' if pt else 'Sealed: needs: %s',
        'atlas.otherside.seal.text': ('%s quebra o selo e abre o caminho para sempre. A chave é gasta.' if pt
                                      else '%s breaks the seal and opens the way for good. The key is spent.'),
        'atlas.otherside.seal.keys': '%s: %s',
        'item.otherside.star_atlas.desc': ('Use para abrir a galáxia e viajar entre o Overworld, a Praça da Fonte, o Castelo no Vazio e o Santuário Celeste'
                                           if pt else 'Use to open the galaxy and travel between the Overworld, the Fountain Plaza, the Void Castle and the Sky Sanctuary'),
        'dialogue.otherside.next': 'Clique para continuar ▶' if pt else 'Click to go on ▶',
        'dialogue.otherside.close': 'Clique para fechar ✕' if pt else 'Click to close ✕',
    }
    for k, v in (SHOPS_PT if pt else SHOPS_EN).items():
        out['entity.otherside.plaza_merchant.' + k] = v
    for stage, lines in (LINES_PT if pt else LINES_EN).items():
        for i, line in enumerate(lines):
            out['dialogue.otherside.mit.%s.%d' % (stage, i)] = line
    return out


def lang():
    for code in ('pt_br', 'en_us'):
        path = os.path.join(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(lang_entries(code))
        save_json(path, data)


if __name__ == '__main__':
    key()
    planet('fountain_plaza', plaza, 168, (170, 255, 230))
    jsons()
    lang()
