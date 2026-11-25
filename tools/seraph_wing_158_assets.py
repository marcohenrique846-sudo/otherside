"""Assets of the 1.58.0 update (the worn Seraph Wing, Building's modes).

Run from the project root: python tools/seraph_wing_158_assets.py

Writes:
- textures/item/seraph_wing.png and models/item/seraph_wing.json: a pair of violet wings of light round a gold core;
- the Seraph Wing in the accessories/back item tag;
- the lang entries (the bestiary's texts come from tools/bestiary_texts.py).
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from void_castle_149_assets import ASSETS, DATA, save_json, save_png  # noqa: E402


def wing_icon():
    o = (40, 16, 72)      # outline
    d = (96, 52, 190)     # violet, dark
    v = (150, 104, 240)   # violet
    l = (206, 180, 255)   # violet, light
    w = (244, 240, 255)   # white
    g = (236, 186, 52)    # gold
    G = (255, 236, 140)   # gold, light
    rows = [
        '................',
        'oo............oo',
        'owoo........oowo',
        'olwwoo....oowwlo',
        'odlwwvo..ovwwldo',
        '.odllwvooovwlldo',
        '.odvlwvoGovwlvdo',
        '..odvlvgGgvlvdo.',
        '..odvvloglovvdo.',
        '...odvlo.olvdo..',
        '...odvvo.ovvdo..',
        '....odvo.ovdo...',
        '....odlo.oldo...',
        '.....odo.odo....',
        '.....oo...oo....',
        '................',
    ]
    pal = {'o': o, 'd': d, 'v': v, 'l': l, 'w': w, 'g': g, 'G': G}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                px[x, y] = pal[ch] + (255,)
    save_png(img, 'item/seraph_wing.png')
    save_json(os.path.join(ASSETS, 'models', 'item', 'seraph_wing.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/seraph_wing'}})


def tag():
    path = os.path.join(DATA, 'tags', 'item', 'accessories', 'back.json')
    with open(path, encoding='utf-8') as f:
        data = json.load(f)
    if 'otherside:seraph_wing' not in data['values']:
        data['values'].append('otherside:seraph_wing')
    save_json(path, data)


LANG = {
    'pt_br': {
        'item.otherside.seraph_wing': 'Asa Serafim',
        'item.otherside.seraph_wing.desc': 'A asa de luz violeta do Little Angel, deixada quando ele é derrotado. Vai no espaço das costas e dá voo (toque duas vezes no pulo)',
        'item.otherside.seraph_wing.desc2': 'No ar, aperte %s para planar, mais rápido que as Asas de Morcego, com rastros de luz',
        'item.otherside.seraph_wing.dash': 'Planando, %s: Investida Serafim. Um círculo mágico se abre atrás e você dispara à frente, ferindo os monstros no caminho',
        'item.otherside.seraph_wing.crown': 'Fora do planar, %s: Coroa de Cristal. As asas se erguem e uma coroa de cristais violeta explode pelo chão, ferindo e empurrando os monstros em volta',
        'key.otherside.tentacle_lift': 'Acessório das costas (tentáculos / Forma de Energia / Asa Serafim)',
        'build.otherside.shape.cube': 'Cubo',
        'build.otherside.shape.tunnel': 'Túnel',
        'build.otherside.shape.swap': 'Troca',
        'build.otherside.shape.flatten': 'Aplainar',
        'build.otherside.shape.wall.desc': 'Uma parede de frente para você, onde você olha',
        'build.otherside.shape.floor.desc': 'Um piso onde você olha',
        'build.otherside.shape.bridge.desc': 'Uma ponte à frente dos seus pés, 3 vezes mais longa',
        'build.otherside.shape.stairs.desc': 'Uma escada subindo à frente',
        'build.otherside.shape.cube.desc': 'Cava um cubo no bloco olhado; o que sai vai para o inventário',
        'build.otherside.shape.tunnel.desc': 'Cava um túnel 3 por 3 bem comprido à frente',
        'build.otherside.shape.swap.desc': 'Troca a superfície olhada pelo bloco na sua mão',
        'build.otherside.shape.flatten.desc': 'Nivela o chão em volta de você na altura dos pés',
        'screen.otherside.build.title': 'Modos da Construção',
        'screen.otherside.build.mana': '%s de mana',
        'screen.otherside.build.hint': 'Solte a tecla sobre um modo, clique, ou aperte 1 a 8',
        'message.otherside.build.shape': 'Construção: %s (segure a tecla de lançar para a roda de modos)',
        'spell.otherside.build.desc': 'Uma só magia com oito modos. Segure a tecla de lançar para abrir a roda e escolher (ou agache e lance para ir ao próximo). Os quatro primeiros constroem com o bloco na sua mão, que sai voando de você bloco por bloco: parede, piso, ponte ou escada. Os outros cavam um cubo ou um túnel (o que sai vai para o inventário), trocam uma superfície pelo bloco na mão ou aplainam o chão em volta. Cada modo gasta a sua mana.',
        'spell.otherside.build.effect': 'Tamanho %s (ponte e túnel 3 vezes mais longos)',
    },
    'en_us': {
        'item.otherside.seraph_wing': 'Seraph Wing',
        'item.otherside.seraph_wing.desc': "The Little Angel's wing of violet light, left behind when it is defeated. Worn in the back slot, it gives flight (double-tap jump)",
        'item.otherside.seraph_wing.desc2': 'In the air, press %s to glide, faster than the Bat Wings, trailing light',
        'item.otherside.seraph_wing.dash': 'Gliding, %s: Seraph Dash. A magic circle opens behind you and you shoot ahead, hurting the monsters in your way',
        'item.otherside.seraph_wing.crown': 'Otherwise, %s: Crystal Crown. The wings rise and a crown of violet crystals bursts along the ground, hurting and throwing back the monsters around',
        'key.otherside.tentacle_lift': 'Back accessory (tentacles / Energy Form / Seraph Wing)',
        'build.otherside.shape.cube': 'Cube',
        'build.otherside.shape.tunnel': 'Tunnel',
        'build.otherside.shape.swap': 'Swap',
        'build.otherside.shape.flatten': 'Flatten',
        'build.otherside.shape.wall.desc': 'A wall facing you, where you look',
        'build.otherside.shape.floor.desc': 'A floor where you look',
        'build.otherside.shape.bridge.desc': 'A bridge ahead of your feet, 3 times as long',
        'build.otherside.shape.stairs.desc': 'A staircase climbing ahead',
        'build.otherside.shape.cube.desc': 'Digs a cube into the block looked at; it goes into your inventory',
        'build.otherside.shape.tunnel.desc': 'Digs a long 3 by 3 tunnel ahead',
        'build.otherside.shape.swap.desc': 'Swaps the surface looked at for the block in your hand',
        'build.otherside.shape.flatten.desc': 'Levels the ground around you at your feet',
        'screen.otherside.build.title': "Building's Modes",
        'screen.otherside.build.mana': '%s mana',
        'screen.otherside.build.hint': 'Let go of the key over a mode, click, or press 1 to 8',
        'message.otherside.build.shape': 'Building: %s (hold the cast key for the wheel of modes)',
        'spell.otherside.build.desc': 'One spell with eight modes. Hold the cast key to open the wheel and pick one (or sneak and cast for the next). The first four build with the block in your hand, which flies out of you block by block: a wall, a floor, a bridge or a staircase. The others dig a cube or a tunnel (what comes out goes into your inventory), swap a surface for the block in hand, or level the ground around you. Each mode spends its own mana.',
        'spell.otherside.build.effect': 'Size %s (the bridge and the tunnel 3 times as long)',
    },
}

OLD = ['message.otherside.excavate.shape', 'excavate.otherside.shape.cube', 'excavate.otherside.shape.tunnel']


def lang():
    for code, entries in LANG.items():
        path = os.path.join(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(entries)
        for key in OLD:
            data.pop(key, None)
        save_json(path, data)


if __name__ == '__main__':
    wing_icon()
    tag()
    lang()
