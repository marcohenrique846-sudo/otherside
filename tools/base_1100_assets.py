#!/usr/bin/env python3
"""1.100.0: the blocks of the Agent B-75's base (steel plating, its floor tiles, hazard plating, the red circuit, the hydraulic
pillar), their models, states, loot, recipes, tags and names; and the names and messages that came with his rework.
Run at the root: python tools/base_1100_assets.py [preview.png]"""
import json
import os
import sys

from PIL import Image

ROOT = 'src/main/resources/'
ASSETS, DATA = ROOT + 'assets/otherside/', ROOT + 'data/otherside/'
# shadow to light: the shadows lean to blue, the lights to a warm grey
S = ['#121219', '#1f1f28', '#2d2d36', '#3b3b43', '#4a4a50', '#5d5c60', '#76746f', '#97948c']
Y = ['#5a3312', '#a0651a', '#d99a24', '#f3c24a']
K = ['#141318', '#1f1d22', '#2b282c']
R = ['#2a0610', '#5c0b14', '#a3161a', '#e23326', '#ff7650', '#ffd0a8']


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


class Art:
    def __init__(self, fill):
        self.im = Image.new('RGBA', (16, 16), rgb(fill))

    def set(self, x, y, c):
        self.im.putpixel((x % 16, y % 16), rgb(c))

    def rect(self, x0, y0, x1, y1, c):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                self.set(x, y, c)

    def sheet(self, x0, y0, x1, y1, base=3):
        """A plate: light on its upper edge, its foot in shade."""
        self.rect(x0, y0, x1, y1, S[base])
        self.rect(x0, y0, x1, y0, S[base + 2])
        self.rect(x0, y0 + 1, x0, y1, S[base + 1])
        self.rect(x0, y1, x1, y1, S[base - 1])
        self.rect(x1, y0 + 1, x1, y1, S[base - 1])

    def rivet(self, x, y):
        self.set(x, y, S[7]); self.set(x + 1, y, S[6]); self.set(x, y + 1, S[4]); self.set(x + 1, y + 1, S[1])


def plating():
    a = Art(S[1])
    a.sheet(0, 0, 9, 6); a.sheet(11, 0, 15, 6, 2); a.sheet(0, 8, 4, 14, 2); a.sheet(6, 8, 15, 14)
    for x, y in ((1, 2), (7, 2), (13, 3), (7, 10), (13, 10), (2, 11)):
        a.rivet(x, y)
    # worn places, a scratch
    a.rect(3, 3, 5, 4, S[4]); a.rect(4, 5, 6, 5, S[2]); a.rect(9, 11, 11, 12, S[2]); a.rect(9, 10, 10, 10, S[4])
    return a.im


def tiles():
    a = Art(S[1])
    a.sheet(0, 0, 14, 14, 3)
    a.rect(2, 2, 12, 12, S[2]); a.rect(2, 12, 12, 12, S[4]); a.rect(2, 2, 12, 2, S[1])
    for i, (x, y) in enumerate(((4, 4), (8, 4), (6, 6), (10, 6), (4, 8), (8, 8), (6, 10), (10, 10))):
        a.set(x, y, S[5]); a.set(x + 1, y, S[4]); a.set(x + 1, y + 1, S[1])
    a.set(0, 0, S[6]); a.set(14, 14, S[1])
    return a.im


def hazard():
    a = Art(S[1])
    for y in range(16):
        for x in range(16):
            lit = (x + y) % 16 < 8
            edge = (x + y) % 8 == 0
            pal = Y if lit else K
            a.set(x, y, pal[(3 if lit else 2) if edge else 2 if lit and y < 11 else 1])
    for x in range(16):
        a.set(x, 0, S[6]); a.set(x, 1, S[4]); a.set(x, 2, S[1]); a.set(x, 13, S[5]); a.set(x, 14, S[3]); a.set(x, 15, S[1])
    # chipped paint
    for x, y, w in ((3, 6, 2), (4, 7, 2), (11, 9, 3), (8, 4, 2)):
        a.rect(x, y, x + w - 1, y, S[4])
    return a.im


def circuit(frame=0):
    a = Art(S[1])
    a.sheet(0, 0, 15, 15, 2)
    a.rect(2, 2, 13, 13, R[0])
    a.rect(2, 2, 13, 2, S[0]); a.rect(2, 13, 13, 13, S[4])
    lit = lambda x, y: a.set(x, y, R[3])
    paths = [[(3, 5), (5, 5), (5, 3)], [(12, 4), (10, 4), (10, 6)], [(3, 11), (5, 11), (5, 9)], [(12, 12), (12, 9), (10, 9)], [(8, 3), (8, 5)], [(7, 12), (7, 10)]]
    for path in paths:
        for (x0, y0), (x1, y1) in zip(path, path[1:]):
            a.rect(min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1), R[2])
        a.set(*path[0], R[4])
    # the core: a small octagon that breathes
    glow = [3, 3, 4, 4, 5, 4, 4, 3][frame % 8]
    a.rect(6, 6, 9, 9, R[3]); a.rect(7, 6, 8, 9, R[4]); a.rect(6, 7, 9, 8, R[4]); a.rect(7, 7, 8, 8, R[min(5, glow + 1)])
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        a.set(x, y, R[2] if glow < 4 else R[3])
    return a.im


def pillar():
    a = Art(S[3])
    for x, t in enumerate((1, 3, 5, 6, 4, 2, 1, 4, 6, 7, 5, 3, 1, 3, 4, 2)):
        a.rect(x, 0, x, 15, S[t])
    for y in (3, 11):
        for x in range(16):
            a.set(x, y - 1, S[6 if x < 11 else 5]); a.set(x, y, S[4]); a.set(x, y + 1, S[3]); a.set(x, y + 2, S[0])
        a.set(4, y, R[3]); a.set(11, y, R[3])
    e = Art(S[1])
    e.sheet(0, 0, 15, 15, 3)
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if r < 6.2:
                e.set(x, y, S[0] if r > 5.3 else S[6 if x + y < 14 else 3] if r > 3.9 else S[1] if r > 2.7 else R[2] if r > 1.4 else R[4])
    return a.im, e.im


NAMES = {
    'b75_plating': ('Chapa de Aço B-75', 'B-75 Steel Plating'), 'b75_tiles': ('Piso de Aço B-75', 'B-75 Steel Tiles'),
    'b75_hazard': ('Chapa de Alerta', 'Hazard Plating'), 'b75_circuit': ('Circuito Vermelho', 'Red Circuit'),
    'b75_pillar': ('Coluna Hidráulica', 'Hydraulic Pillar'),
}


TEXTS = {
    'bossbar.otherside.agent_life': ('%s / %s PV', '%s / %s HP'),
    'mission.otherside.agent_b75.place': ('Na base militar, nos desertos.', 'In the military base, in deserts.'),
    'mission.otherside.agent_b75.hint': ('Ele espera de joelhos no hangar da base: chegue perto e ele se levanta.', 'He waits on his knees in the hangar of the base: come close and he stands up.'),
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path)
        return
    with open(path, 'w', encoding='utf8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')


def main():
    side, end = pillar()
    strip = Image.new('RGBA', (16, 128))
    for f in range(8):
        strip.paste(circuit(f), (0, 16 * f))
    tex = {'b75_plating': plating(), 'b75_tiles': tiles(), 'b75_hazard': hazard(), 'b75_circuit': strip, 'b75_pillar': side, 'b75_pillar_top': end}
    for name, im in tex.items():
        write(ASSETS + 'textures/block/%s.png' % name, im)
    write(ASSETS + 'textures/block/b75_circuit.png.mcmeta', {'animation': {'frametime': 5, 'interpolate': True}})
    t = lambda n: 'otherside:block/' + n
    for name in ('b75_plating', 'b75_tiles', 'b75_circuit'):
        write(ASSETS + 'models/block/%s.json' % name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': t(name)}})
    write(ASSETS + 'models/block/b75_hazard.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': t('b75_plating'), 'bottom': t('b75_plating'), 'side': t('b75_hazard')}})
    for kind, name in (('cube_column', 'b75_pillar'), ('cube_column_horizontal', 'b75_pillar_horizontal')):
        write(ASSETS + 'models/block/%s.json' % name, {'parent': 'minecraft:block/' + kind, 'textures': {'end': t('b75_pillar_top'), 'side': t('b75_pillar')}})
    for name in NAMES:
        state = {'variants': {'': {'model': t(name)}}}
        if name == 'b75_pillar':
            state = {'variants': {'axis=y': {'model': t(name)}, 'axis=x': {'model': t(name + '_horizontal'), 'x': 90, 'y': 90}, 'axis=z': {'model': t(name + '_horizontal'), 'x': 90}}}
        write(ASSETS + 'blockstates/%s.json' % name, state)
        write(ASSETS + 'models/item/%s.json' % name, {'parent': t(name)})
        write(DATA + 'loot_table/blocks/%s.json' % name, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + name}],
                                                          'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    def recipe(name, count, pattern, key):
        write(DATA + 'recipe/%s.json' % name, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': {k: {'item': v} for k, v in key.items()},
                                               'result': {'id': 'otherside:' + name, 'count': count}})
    recipe('b75_plating', 8, ['DDD', 'DID', 'DDD'], {'D': 'minecraft:polished_deepslate', 'I': 'minecraft:iron_ingot'})
    recipe('b75_tiles', 4, ['PP', 'PP'], {'P': 'otherside:b75_plating'})
    recipe('b75_hazard', 4, ['PYP', 'BPB', 'PYP'], {'P': 'otherside:b75_plating', 'Y': 'minecraft:yellow_dye', 'B': 'minecraft:black_dye'})
    recipe('b75_circuit', 4, ['PRP', 'RGR', 'PRP'], {'P': 'otherside:b75_plating', 'R': 'minecraft:redstone', 'G': 'minecraft:glowstone'})
    recipe('b75_pillar', 2, ['P', 'P'], {'P': 'otherside:b75_plating'})

    for path in ('data/minecraft/tags/block/mineable/pickaxe.json',):
        with open(ROOT + path, encoding='utf8') as f:
            tag = json.load(f)
        tag['values'] += ['otherside:' + n for n in NAMES if 'otherside:' + n not in tag['values']]
        write(ROOT + path, tag)
    for code, i in (('pt_br', 0), ('en_us', 1)):
        path = ASSETS + 'lang/%s.json' % code
        with open(path, encoding='utf8') as f:
            lang = json.load(f)
        lang.update({'block.otherside.' + n: v[i] for n, v in NAMES.items()})
        lang.update({k: v[i] for k, v in TEXTS.items()})
        write(path, lang)
    if len(sys.argv) > 1:
        out = Image.new('RGB', (6 * 200, 200), (60, 60, 66))
        for i, im in enumerate(tex.values()):
            grid = Image.new('RGBA', (32, 32))
            for a in range(4):
                grid.paste(im.crop((0, 0, 16, 16)), (a % 2 * 16, a // 2 * 16))
            out.paste(grid.resize((192, 192), 0), (i * 200 + 4, 4))
        out.save(sys.argv[1])


if __name__ == '__main__':
    main()
