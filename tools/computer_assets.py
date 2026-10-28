"""The Computer's blocks and items (1.38.0): paints their textures (pixel art) and writes their models, blockstates,
loot tables, recipes and the pickaxe tag entries. Run from the project root: python tools/computer_assets.py
(the Low-Voltage Wire after the user's reference picture: orange lines on stacked terracotta insulators)."""
import json
import os
import random

from PIL import Image, ImageDraw

RES = 'src/main/resources/'
TEX = RES + 'assets/otherside/textures/'
MOD = RES + 'assets/otherside/models/'
STATES = RES + 'assets/otherside/blockstates/'
DATA = RES + 'data/otherside/'
rnd = random.Random(38)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def noise(img, box, base, spread=8):
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = box
    for x in range(x0, x1):
        for y in range(y0, y1):
            k = rnd.randint(-spread, spread)
            d.point((x, y), tuple(max(0, min(255, c + k)) for c in base[:3]) + (255,))


def rect(img, box, color):
    ImageDraw.Draw(img).rectangle((box[0], box[1], box[2] - 1, box[3] - 1), fill=color)


# ---------------------------------------------------------------------------
# Low-Voltage Wire: orange insulated line, terracotta insulators (16x16, like the cable)
# ---------------------------------------------------------------------------

def wire(powered):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    hi = (255, 190, 90) if powered else (236, 140, 62)
    mid = (232, 120, 40) if powered else (205, 104, 42)
    lo = (180, 80, 20) if powered else (150, 70, 28)
    for x in range(16):
        for y in range(16):
            band = y % 4
            c = hi if band == 0 else mid if band in (1, 2) else lo
            # a twist running along the wire
            if (x + y) % 6 == 0:
                c = tuple(min(255, v + 18) for v in c)
            img.putpixel((x, y), c + (255,))
    if powered:
        for x in range(0, 16, 5):
            for y in range(16):
                if (y + x) % 7 == 0:
                    img.putpixel((x, y), (255, 240, 170, 255))
    return img


def insulator():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        ridge = y % 3
        c = (214, 112, 70) if ridge == 0 else (180, 88, 56) if ridge == 1 else (140, 66, 44)
        for x in range(16):
            k = rnd.randint(-6, 6)
            img.putpixel((x, y), tuple(max(0, min(255, v + k)) for v in c) + (255,))
    return img


def cable():
    # the hanging cord: dark rubber; u runs along it (a block a turn), v round it (a quarter a face)
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            face = y // 4
            c = (52, 50, 54) if face == 0 else (40, 38, 42) if face in (1, 3) else (30, 29, 32)
            if (x + y * 2) % 8 == 0:
                c = tuple(v + 10 for v in c)
            img.putpixel((x, y), c + (255,))
    return img


def porcelain():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            k = rnd.randint(-5, 5)
            c = (236, 232, 222) if y % 3 else (214, 208, 196)
            img.putpixel((x, y), tuple(max(0, min(255, v + k)) for v in c) + (255,))
    return img


def spool():
    # a wooden spool of the dark cord, its loose end curling out, an orange tag
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    wood_hi, wood, wood_lo = (196, 150, 96), (160, 116, 70), (112, 78, 44)
    for y in range(2, 14):
        for x in (2, 3, 12, 13):
            c = wood_hi if x in (2, 12) else wood
            if y in (2, 13):
                c = wood_lo
            img.putpixel((x, y), c + (255,))
    for y in range(4, 12):
        for x in range(4, 12):
            band = (y - 4) % 2
            c = (60, 58, 62) if band == 0 else (36, 35, 38)
            if (x + y) % 5 == 0:
                c = (82, 80, 86)
            img.putpixel((x, y), c + (255,))
    for x, y in ((12, 11), (13, 12), (14, 13), (14, 14), (13, 15)):
        img.putpixel((x, y), (44, 42, 46, 255))
    for x, y in ((6, 4), (7, 4), (6, 5), (7, 5)):
        img.putpixel((x, y), (232, 120, 40, 255))
    return img


# ---------------------------------------------------------------------------
# The Computer (32x32: the faces' auto UVs at twice the pixels)
# ---------------------------------------------------------------------------

BEIGE = (214, 204, 178)


def case():
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), BEIGE, 5)
    d = ImageDraw.Draw(img)
    # vents and seams
    for y in range(4, 28, 3):
        d.line((22, y, 29, y), fill=(150, 140, 118, 255))
    d.rectangle((0, 0, 31, 31), outline=(168, 156, 128, 255))
    d.rectangle((3, 22, 12, 24), fill=(60, 58, 52, 255))  # floppy slot
    d.point((26, 27), fill=(90, 220, 90, 255))  # power light
    d.point((27, 27), fill=(90, 220, 90, 255))
    return img


def keyboard():
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), (196, 188, 164), 4)
    d = ImageDraw.Draw(img)
    for row in range(4):
        for col in range(10):
            x = 6 + col * 2 + (row % 2)
            y = 2 + row * 2
            if x < 26:
                d.point((x, y), fill=(236, 232, 220, 255))
    d.line((9, 9, 20, 9), fill=(236, 232, 220, 255))  # space bar
    return img


def screen(kind):
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), BEIGE, 4)
    d = ImageDraw.Draw(img)
    # the bezel round the glass (the monitor's front is x 2..14, y 2..13 in model units)
    d.rectangle((4, 4, 27, 25), fill=(92, 85, 68, 255))
    glass = (6, 6, 26, 24)
    if kind == 'off':
        rect(img, glass, (18, 22, 20, 255))
        d.line((8, 8, 12, 8), fill=(60, 70, 66, 255))
        d.point((8, 9), fill=(60, 70, 66, 255))
    elif kind == 'basic':
        for y in range(glass[1], glass[3]):
            t = (y - glass[1]) / (glass[3] - glass[1])
            c = (int(47 - 25 * t), int(108 - 48 * t), int(158 - 60 * t), 255)
            d.line((glass[0], y, glass[2] - 1, y), fill=c)
        for i in range(3):
            rect(img, (8, 8 + i * 4, 10, 10 + i * 4), (240, 240, 240, 255))
        rect(img, (6, 22, 26, 24), (192, 192, 192, 255))
        rect(img, (6, 22, 9, 24), (80, 160, 80, 255))
    else:
        # Saf's system: the green desktop and her in the corner (white hair, green screen-face)
        for y in range(glass[1], glass[3]):
            t = (y - glass[1]) / (glass[3] - glass[1])
            d.line((glass[0], y, glass[2] - 1, y), fill=(int(22 - 10 * t), int(56 - 30 * t), int(30 - 16 * t), 255))
        for i in range(3):
            rect(img, (8, 8 + i * 4, 10, 10 + i * 4), (123, 227, 74, 255))
        rect(img, (6, 22, 26, 24), (11, 26, 14, 255))
        rect(img, (6, 22, 9, 24), (62, 138, 36, 255))
        # Saf
        rect(img, (18, 13, 25, 22), (237, 227, 240, 255))  # hair
        rect(img, (19, 15, 24, 19), (123, 227, 74, 255))  # face
        d.point((20, 16), fill=(28, 58, 14, 255))
        d.point((23, 16), fill=(28, 58, 14, 255))
        d.line((21, 18, 22, 18), fill=(28, 58, 14, 255))
        rect(img, (20, 19, 23, 22), (240, 240, 240, 255))  # shirt
        d.point((21, 12), fill=(237, 227, 240, 255))  # the tuft
    # a glint on the glass
    d.point((24, 7), fill=(255, 255, 255, 120))
    d.point((25, 8), fill=(255, 255, 255, 90))
    return img


# ---------------------------------------------------------------------------
# Wi-Fi Router and Map Tracker
# ---------------------------------------------------------------------------

def router():
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), (34, 36, 40), 4)
    d = ImageDraw.Draw(img)
    for x in range(6, 26, 2):
        d.point((x, 27), fill=(60, 64, 72, 255))
    # the LEDs along the front (north face: y 13.5..16 of the model: 27..31 here)
    for i, c in enumerate([(90, 255, 120), (90, 255, 120), (70, 200, 255), (255, 190, 70)]):
        d.point((10 + i * 3, 29), fill=c + (255,))
    d.rectangle((0, 0, 31, 31), outline=(20, 21, 24, 255))
    return img


def tracker():
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), (120, 126, 134), 6)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 31, 31), outline=(84, 88, 96, 255))
    # the little map screen on the front (north face: y 10..16 → 20..32)
    rect(img, (7, 21, 25, 30), (30, 34, 30, 255))
    for x in range(8, 24):
        for y in range(22, 29):
            v = (x * 7 + y * 13) % 11
            c = (70, 150, 60) if v < 6 else (60, 110, 190) if v < 8 else (190, 170, 110)
            d.point((x, y), fill=c + (255,))
    d.point((16, 25), fill=(255, 50, 50, 255))
    d.point((15, 25), fill=(255, 50, 50, 255))
    for x in range(4, 28, 4):
        d.point((x, 4), fill=(80, 255, 120, 255) if x == 4 else (60, 64, 70, 255))
    return img


def dish():
    img = Image.new('RGBA', (32, 32))
    noise(img, (0, 0, 32, 32), (226, 228, 232), 4)
    d = ImageDraw.Draw(img)
    for r, c in [(14, (196, 198, 204)), (10, (210, 212, 218)), (6, (196, 198, 204)), (2, (150, 152, 160))]:
        d.ellipse((16 - r, 16 - r, 15 + r, 15 + r), outline=c + (255,))
    return img


def basic_processor():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for i in range(4):
        for x, y in [(4 + i * 2, 1), (4 + i * 2, 14), (1, 4 + i * 2), (14, 4 + i * 2)]:
            d.point((x, y), fill=(214, 168, 60, 255))
    rect(img, (2, 2, 14, 14), (40, 44, 52, 255))
    rect(img, (3, 3, 13, 13), (64, 70, 84, 255))
    rect(img, (5, 5, 11, 11), (70, 130, 200, 255))
    rect(img, (6, 6, 10, 10), (110, 170, 230, 255))
    d.point((7, 7), fill=(220, 240, 255, 255))
    d.line((3, 13, 12, 13), fill=(30, 33, 40, 255))
    return img


# ---------------------------------------------------------------------------
# Models
# ---------------------------------------------------------------------------

def box(frm, to, tex, faces=('north', 'south', 'east', 'west', 'up', 'down'), special=None, rotation=None):
    el = {'from': frm, 'to': to, 'faces': {}}
    for f in faces:
        el['faces'][f] = {'texture': (special or {}).get(f, tex)}
    if rotation:
        el['rotation'] = rotation
    return el


def models():
    write(MOD + 'block/computer_base.json', {
        'parent': 'minecraft:block/block',
        'textures': {'particle': '#case'},
        'elements': [
            box([1, 0, 4], [15, 3, 15.75], '#case'),
            box([2, 3, 5], [14, 14, 14], '#case', special={'north': '#screen'}),
            box([4, 5, 14], [12, 12, 15.5], '#case'),
            box([3, 0, 0.5], [13, 1, 4], '#keys'),
        ],
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}},
    })
    for kind in ('off', 'basic', 'saf'):
        write(MOD + 'block/computer_' + kind + '.json', {
            'parent': 'otherside:block/computer_base',
            'textures': {'case': 'otherside:block/computer_case', 'keys': 'otherside:block/computer_keyboard',
                         'screen': 'otherside:block/computer_screen_' + kind},
        })
    write(MOD + 'item/computer.json', {'parent': 'otherside:block/computer_saf'})
    states = {}
    for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for kind in ('off', 'basic', 'saf'):
            v = {'model': 'otherside:block/computer_' + kind}
            if y:
                v['y'] = y
            states['facing=%s,screen=%s' % (facing, kind)] = v
    write(STATES + 'computer.json', {'variants': states})

    write(MOD + 'block/wifi_router.json', {
        'parent': 'minecraft:block/block',
        'textures': {'r': 'otherside:block/wifi_router', 'particle': 'otherside:block/wifi_router'},
        'elements': [
            box([3, 0, 4], [13, 2.5, 12], '#r'),
            box([4, 2.5, 10], [5, 10, 11], '#r'),
            box([11, 2.5, 10], [12, 10, 11], '#r'),
            box([3.75, 9.5, 9.75], [5.25, 10.5, 11.25], '#r'),
            box([10.75, 9.5, 9.75], [12.25, 10.5, 11.25], '#r'),
        ],
    })
    write(MOD + 'item/wifi_router.json', {'parent': 'otherside:block/wifi_router'})
    write(STATES + 'wifi_router.json', {'variants': {
        'facing=%s' % f: ({'model': 'otherside:block/wifi_router', 'y': y} if y else {'model': 'otherside:block/wifi_router'})
        for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})

    tracker_elements = [
            box([3.5, 0, 3.5], [12.5, 6, 12.5], '#t'),
            box([7, 6, 7], [9, 9, 9], '#t'),
            box([3, 9, 3], [13, 10, 13], '#d', rotation={'angle': 22.5, 'axis': 'x', 'origin': [8, 9.5, 8]}),
            box([7.5, 10, 7.5], [8.5, 13, 8.5], '#t', rotation={'angle': 22.5, 'axis': 'x', 'origin': [8, 9.5, 8]}),
            box([7, 13, 7], [9, 14, 9], '#t', rotation={'angle': 22.5, 'axis': 'x', 'origin': [8, 9.5, 8]}),
    ]
    tracker_textures = {'t': 'otherside:block/map_tracker', 'd': 'otherside:block/map_tracker_dish', 'particle': 'otherside:block/map_tracker'}
    write(MOD + 'block/map_tracker.json', {'parent': 'minecraft:block/block', 'textures': tracker_textures, 'elements': tracker_elements})
    # with a chip: the Efficiency Chip slotted into its east side, sticking out a little
    write(MOD + 'block/map_tracker_chip.json', {
        'parent': 'minecraft:block/block',
        'textures': dict(tracker_textures, c='otherside:item/efficiency_chip'),
        'elements': tracker_elements + [box([12.5, 1, 5], [13.25, 5, 11], '#c')],
    })
    write(MOD + 'item/map_tracker.json', {'parent': 'otherside:block/map_tracker'})
    tracker_states = {}
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for chip in ('false', 'true'):
            v = {'model': 'otherside:block/map_tracker' + ('_chip' if chip == 'true' else '')}
            if y:
                v['y'] = y
            tracker_states['chip=%s,facing=%s' % (chip, f)] = v
    write(STATES + 'map_tracker.json', {'variants': tracker_states})

    # the wire: insulator in the middle, a thin line out to each side it joins
    write(MOD + 'block/low_voltage_wire_core.json', {
        'textures': {'i': 'otherside:block/low_voltage_insulator', 'particle': 'otherside:block/low_voltage_wire'},
        'elements': [box([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], '#i')],
    })
    for powered in (False, True):
        name = 'low_voltage_wire_side' + ('_powered' if powered else '')
        tex = 'otherside:block/low_voltage_wire' + ('_powered' if powered else '')
        write(MOD + 'block/' + name + '.json', {
            'textures': {'w': tex, 'particle': tex},
            'elements': [box([7.25, 7.25, 0], [8.75, 8.75, 6.5], '#w', faces=('north', 'east', 'west', 'up', 'down'))],
        })
    write(MOD + 'item/low_voltage_wire.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/low_voltage_wire'}})
    # the connector, standing up (turned for the other faces): a metal foot, an orange insulator with a white ring
    write(MOD + 'block/wire_connector.json', {
        'parent': 'minecraft:block/block',
        'textures': {'m': 'minecraft:block/iron_block', 'i': 'otherside:block/low_voltage_insulator',
                     'w': 'otherside:block/wire_connector_porcelain', 'particle': 'otherside:block/low_voltage_insulator'},
        'elements': [
            box([5, 0, 5], [11, 1.5, 11], '#m'),
            box([7, 1.5, 7], [9, 3, 9], '#m'),
            box([5.5, 3, 5.5], [10.5, 4.5, 10.5], '#i'),
            box([6, 4.5, 6], [10, 5.5, 10], '#w'),
            box([5.5, 5.5, 5.5], [10.5, 7, 10.5], '#i'),
            box([6.5, 7, 6.5], [9.5, 9, 9.5], '#w'),
        ],
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 2, 0], 'scale': [1.0, 1.0, 1.0]},
                    'ground': {'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]}},
    })
    write(MOD + 'item/wire_connector.json', {'parent': 'otherside:block/wire_connector'})
    turns = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'west': {'x': 90, 'y': 270},
             'east': {'x': 90, 'y': 90}}
    connector_states = {}
    for facing, turn in turns.items():
        for powered in ('false', 'true'):
            connector_states['facing=%s,powered=%s' % (facing, powered)] = dict({'model': 'otherside:block/wire_connector'}, **turn)
    write(STATES + 'wire_connector.json', {'variants': connector_states})
    parts = [{'apply': {'model': 'otherside:block/low_voltage_wire_core'}}]
    rot = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
    for side, r in rot.items():
        for powered in ('false', 'true'):
            model = {'model': 'otherside:block/low_voltage_wire_side' + ('_powered' if powered == 'true' else '')}
            model.update(r)
            parts.append({'when': {side: 'true', 'powered': powered}, 'apply': model})
    write(STATES + 'low_voltage_wire.json', {'multipart': parts})

    write(MOD + 'item/basic_processor.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/basic_processor'}})


# ---------------------------------------------------------------------------
# Data
# ---------------------------------------------------------------------------

def data():
    for block in ('computer', 'wifi_router', 'map_tracker', 'low_voltage_wire', 'wire_connector'):
        write(DATA + 'loot_table/blocks/%s.json' % block, {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + block}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        })
    recipes = {
        'low_voltage_wire': (['TCT'], {'T': 'minecraft:terracotta', 'C': 'minecraft:copper_ingot'}, 6),
        'wire_connector': (['W', 'O', 'I'], {'W': 'minecraft:white_terracotta', 'O': 'minecraft:orange_terracotta',
                                            'I': 'minecraft:iron_ingot'}, 4),
        'computer': (['IGI', 'RPR', 'QCQ'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass_pane', 'R': 'minecraft:redstone',
                                             'P': 'minecraft:quartz', 'Q': 'minecraft:smooth_sandstone', 'C': 'minecraft:copper_ingot'}, 1),
        'basic_processor': (['GRG', 'RQR', 'GRG'], {'G': 'minecraft:gold_nugget', 'R': 'minecraft:redstone', 'Q': 'minecraft:quartz'}, 1),
        'wifi_router': ([' R ', 'I I', 'BCB'], {'R': 'minecraft:redstone_torch', 'I': 'minecraft:iron_bars',
                                               'B': 'minecraft:black_concrete', 'C': 'minecraft:copper_ingot'}, 1),
        'map_tracker': ([' D ', 'IMI', 'ICI'], {'D': 'minecraft:daylight_detector', 'I': 'minecraft:iron_ingot', 'M': 'minecraft:map',
                                               'C': 'minecraft:compass'}, 1),
    }
    for name, (pattern, keys, count) in recipes.items():
        write(DATA + 'recipe/%s.json' % name, {
            'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': pattern,
            'key': {k: {'item': v} for k, v in keys.items()},
            'result': {'count': count, 'id': 'otherside:' + name},
        })
    tag = RES + 'data/minecraft/tags/block/mineable/pickaxe.json'
    with open(tag, encoding='utf-8') as f:
        t = json.load(f)
    for block in ('computer', 'wifi_router', 'map_tracker'):
        if 'otherside:' + block not in t['values']:
            t['values'].append('otherside:' + block)
    write(tag, t)


save(wire(False), TEX + 'block/low_voltage_wire.png')
save(wire(True), TEX + 'block/low_voltage_wire_powered.png')
save(insulator(), TEX + 'block/low_voltage_insulator.png')
save(case(), TEX + 'block/computer_case.png')
save(keyboard(), TEX + 'block/computer_keyboard.png')
for k in ('off', 'basic', 'saf'):
    save(screen(k), TEX + 'block/computer_screen_%s.png' % k)
save(router(), TEX + 'block/wifi_router.png')
save(tracker(), TEX + 'block/map_tracker.png')
save(dish(), TEX + 'block/map_tracker_dish.png')
save(basic_processor(), TEX + 'item/basic_processor.png')
models()
data()
# new in 1.39.0 (last, so the textures before keep their random noise)
save(cable(), TEX + 'block/low_voltage_cable.png')
save(porcelain(), TEX + 'block/wire_connector_porcelain.png')
save(spool(), TEX + 'item/low_voltage_wire.png')
print('ok')
