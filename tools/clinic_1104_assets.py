"""
1.104.0: the surgery's menu: its texture (textures/gui/clinic.png: the frames, which the game tints, and the drawings of the
parts of the body) and its texts. The chair itself: clinic_1104_chair.py.

Run from the repo root: python tools/clinic_1104_assets.py
"""
import json
import os

from PIL import Image

A = 'src/main/resources/assets/otherside'
W = 128


def hexagon(size):
    """The rows of a flat-topped hexagon ``size`` across and high, its sides two rows to a column: (first, last) column of each."""
    slope = size // 4
    rows = []
    for y in range(size):
        d = min(y, size - 1 - y) // 2
        rows.append((slope - 1 - min(slope - 1, d), size - slope + min(slope - 1, d)))
    return rows


def put(img, x0, y0, size, line, fill):
    """A frame (white, to be tinted) with its dark border outside, and apart from it the dark plate that goes under it."""
    rows = hexagon(size)
    inside = lambda x, y: 0 <= y < size and rows[y][0] <= x <= rows[y][1]
    depth = {}
    for y in range(size):
        for x in range(size):
            if inside(x, y):
                d = 0
                while all(inside(x + dx * (d + 1), y + dy * (d + 1)) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    d += 1
                depth[x, y] = d
    for (x, y), d in depth.items():
        if line and d < line:
            # lighter above and to the left, where the light comes from
            v = 255 if x + y < size * 0.85 else 214 if x + y < size * 1.25 else 168
            img.putpixel((x0 + x, y0 + y), (v, v, v, 255))
        if fill:
            k = y / size
            v = (int(16 + 10 * k), int(17 + 9 * k), int(21 + 9 * k))
            if d == (line or 1) and y < size / 2:
                v = (38, 40, 46)
            if size > 30 and (x * 2 + y) % 8 == 0 and d > 4:
                v = tuple(c + 5 for c in v)
            img.putpixel((x0 + x, y0 + y), v + (232,))


PAL = {'.': (0, 0, 0, 0), 'k': (20, 24, 32, 255), 'd': (36, 74, 84, 255), 't': (56, 128, 138, 255), 'c': (104, 206, 210, 255), 'w': (206, 248, 246, 255),
       'o': (200, 128, 70, 255), 'b': (132, 74, 52, 255), 'y': (240, 190, 120, 255), 'r': (196, 48, 44, 255)}

GLYPHS = {
    'eyes': ["................", "................", "................", ".....dddddd.....", "...ddttcctttd...", "..dtcwwkkwwctd..", ".dtcwwkoobkwctd.", "dtcwwkoyyobkwctd",
             "dtcwwkobyobkwctd", ".dtcwwkbbbkwctd.", "..dtcwwkkwwctd..", "...dtttccttdd...", ".....dddddd.....", "................", "................", "................"],
    'nerves': ["......dddd......", "....ddtcctdd....", "...dtctkktctd...", "...dckcttckcd...", "...dtcckkcctd...", "....dtckkctd....", ".....ddccdd.....", "..o....cc....o..",
               ".oyo..dwwd..oyo.", "..bttttccttttb..", "......dwwd......", "...o...cc...o...", "..oyottccttoyo..", "...b..dwwd..b...", ".......cc.......", ".......dd......."],
    'arms': ["................", "...ddd..........", "..dtccd.........", "..dcwctd........", "..dtcctd........", "...dtctdd.......", "....dtctoo......", "....ddtoyyo.....",
             ".....dtoyybd....", "......dobbctd...", ".......ddtcctd..", ".........dtcctd.", "..........dtcwcd", ".........dckcctd", "..........d.dkd.", "................"],
    'chest': ["................", "..ddd......ddd..", ".dtccdd..ddcctd.", "dtcwcctddtccwctd", "dcwctkkkkkktccwd", "dcctkrrrrrrktccd", "dtckrryyrrrbkctd", ".dtkryyrrrbbktd.",
              ".dtkrrrrrbbbktd.", "..dtkrrrbbbktd..", "...dtkrbbbktd...", "....dtkbbktd....", ".....dtkktd.....", "......dttd......", ".......dd.......", "................"],
    'torso': ["................", ".ddd........ddd.", "dtccdddddddddctd", "dtcwctttttttcctd", ".dtcokkkkkkotcd.", "..dtcccddccctd..", "..dokkkttkkkod..", "..dtcccddccctd..",
              "..dokkkttkkkod..", "...dcccddcccd...", "...dokkttkkod...", "...dtccddcctd...", "....dtctttcd....", "....dctttctd....", ".....dddddd.....", "................"],
    'legs': ["................", "...ddddddddd....", "..dtcctdtcctd...", "..dtcwtdtcwtd...", "..dtcwtdtcwtd...", "..dtcctdtcctd...", "...dtcd.dtcd....", "...oyyo.oyyo....",
             "...boob.boob....", "...dtcd.dtcd....", "...dtcd.dtcd....", "...dtcd.dtcd....", "...dtcd.dtcd....", "..dtccd.dtccdd..", "..dcwccddcwcctd.", "..ddddddddddddd."],
    'mark': ["......kkkk......", ".....ktcctk.....", "......kwwk......", "....kkkttkkk....", "...kdtkcckdtk...", "....kkkwwkkk....", "......kttk......", "....kkkcckkk....",
             "...kdtkwwkdtk...", "....kkkttkkk....", "......kcck......", "....kkkwwkkk....", "...kdtkttkdtk...", "....kkkcckkk....", "......kwwk......", ".......kk......."],
    'ray': ["................", "....dddddddd....", "...dtccccccтd...", "..dtcwwwwwwctd..", "..dcwwwwwwwwcd..", "..dcwkkwwkkwcd..", "..dcwkkwwkkwcd..", "..dtcwwkkwwctd..",
            "...dtcwwwwctd...", "....dcwkwkcd....", "....dckwkwcd....", ".....dddddd.....", "..o..........o..", ".oyottccccttoyo.", "..o..........o..", "................"],
}


def menu():
    img = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    put(img, 0, 0, 40, 2, False)
    put(img, 40, 0, 40, 0, True)
    put(img, 80, 0, 24, 1, False)
    put(img, 104, 0, 24, 0, True)
    put(img, 80, 24, 12, 1, False)
    put(img, 92, 24, 12, 0, True)
    for n, (name, rows) in enumerate(GLYPHS.items()):
        for y, row in enumerate(rows):
            for x, c in enumerate(row.replace('т', 't')[:16].ljust(16, '.')):
                img.putpixel((n % 8 * 16 + x, 48 + n // 8 * 16 + y), PAL[c])
    img.save(os.path.join(A, 'textures/gui/clinic.png'))


def floor():
    """The floor behind the body, 64 by 64 and repeating: dark plates with their seams and rivets, one of them a grate."""
    import random
    r = random.Random(1104)
    img = Image.new('RGB', (64, 64))
    tones = [(40, 37, 39), (46, 42, 44), (53, 48, 49)]
    patch = [[r.choice([0, 0, 1, 1, 1, 2]) for _ in range(16)] for _ in range(16)]
    for y in range(64):
        for x in range(64):
            shift = 16 if y >= 32 else 0
            px, py = (x + shift) % 64 % 32, y % 32
            c = tones[patch[y // 4][x // 4]]
            if px == 0 or py == 0:
                c = (18, 16, 18)
            elif px == 1 or py == 1:
                c = (72, 65, 64)
            elif px == 31 or py == 31:
                c = (29, 27, 29)
            for cx in (4, 27):
                for cy in (4, 27):
                    if (px, py) == (cx, cy):
                        c = (92, 78, 68)
                    elif (px, py) == (cx + 1, cy + 1):
                        c = (20, 18, 20)
            if y >= 32 and (x + shift) % 64 < 32 and 7 <= px <= 24 and 7 <= py <= 24:
                c = (19, 18, 20) if (py - 7) % 4 < 2 else (62, 56, 57) if (py - 7) % 4 == 2 else (40, 37, 39)
            img.putpixel((x, y), c)
    img.save(os.path.join(A, 'textures/gui/clinic_floor.png'))


#       pt_br, en_us
TEXTS = {
    'cyber.otherside.clinic.title': ('Mesa de Cirurgia', 'Surgery Table'),
    'cyber.otherside.clinic.xray': ('Raio X', 'X-ray'),
    'cyber.otherside.clinic.carry': ('Clique num implante ou arraste até o corpo', 'Click an implant or drag it onto the body'),
    'cyber.otherside.clinic.carry_none': ('Você não carrega nenhum implante', 'You carry no implants'),
    'cyber.otherside.clinic.first': ('O primeiro implante faz de você um Ciber-humano', 'The first implant makes you a Cyber-human'),
    'cyber.otherside.clinic.energy.always': ('Sempre em uso, não gasta energia', 'Always on, uses no energy'),
    'cyber.otherside.clinic.energy.hold': ('Só em uso com R apertado, não gasta energia', 'Only on while R is held, uses no energy'),
    'cyber.otherside.clinic.energy.accel': ('Carga própria: dura %s s, recarrega em %s s', 'Its own charge: lasts %s s, recharges in %s s'),
    'cyber.otherside.clinic.energy.core': ('Carga própria: recarrega em %s min depois de usado', 'Its own charge: recharges in %s min once used'),
    'cyber.otherside.clinic.running': ('Em uso: %s s', 'Running: %s s'),
    'cyber.otherside.clinic.drained': ('Sem carga: pronto em %s', 'No charge: ready in %s'),
    'cyber.otherside.clinic.charged': ('Carregado', 'Charged'),
    'cyber.otherside.clinic.need.item': ('Requer: um no inventário', 'Requires: one in the inventory'),
    'cyber.otherside.clinic.need.cyber': ('Requer: já ser Ciber-humano', 'Requires: already being a Cyber-human'),
    'cyber.otherside.clinic.need.accel': ('Requer: Acelerador Neural instalado', 'Requires: Neural Accelerator installed'),
    'cyber.otherside.clinic.swap': ('Ocupa o lugar de: %s', 'Takes the place of: %s'),
    'cyber.otherside.clinic.full': ('Inventário cheio: o implante cai no chão', 'Inventory full: the implant drops on the floor'),
    'cyber.otherside.clinic.last': ('É o último: sem ele você volta a ser humano', 'The last one: without it you are human again'),
    'cyber.otherside.clinic.do.install': ('Clique para instalar', 'Click to install'),
    'cyber.otherside.clinic.do.remove': ('Segure o clique para remover', 'Hold the click to remove'),
    'cyber.otherside.clinic.do.show': ('Clique para mostrar', 'Click to show it'),
    'cyber.otherside.clinic.do.hide': ('Clique para esconder', 'Click to hide it'),
    'cyber.otherside.clinic.mark': ('Marca nas costas', 'Mark on the back'),
    'cyber.otherside.clinic.pick': ('Nada instalado aqui. Cabe: %s', 'Nothing installed here. It takes: %s'),
    'cyber.otherside.clinic.operating': ('Operando...', 'Operating...'),
    'cyber.otherside.clinic.failed': ('Não deu para instalar', 'It could not be installed'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            f.write(json.dumps(table, indent=2, ensure_ascii=False) + '\n')


if __name__ == '__main__':
    menu()
    floor()
    texts()
