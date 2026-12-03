"""1.84.0: the square robot and the flesh of its rebirth, the four Arcane Doors and their texts.
Run from the repository root: python tools/neon_184_assets.py"""
import json
import os
import random

from PIL import Image, ImageDraw

ASSETS = 'src/main/resources/assets/otherside'
DATA = 'src/main/resources/data/otherside'


def save_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write('\n')


def rgb(c, a=255):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, a)


def noisy(im, box, base, spread, seed):
    r = random.Random(seed)
    for x in range(box[0], box[2]):
        for y in range(box[1], box[3]):
            n = r.randint(-spread, spread)
            c = rgb(base)
            im.putpixel((x, y), (max(0, min(255, c[0] + n)), max(0, min(255, c[1] + n)), max(0, min(255, c[2] + n)), 255))


# --- the robot: tiles of 16 (front, plate, leg, lamp) -----------------------------------------------------------------
robot = Image.new('RGBA', (64, 16))
d = ImageDraw.Draw(robot)
noisy(robot, (0, 0, 32, 16), 0x9AA8BE, 7, 1)
noisy(robot, (32, 0, 48, 16), 0x4A5366, 5, 2)
noisy(robot, (48, 0, 64, 16), 0xFF4060, 10, 3)
d.rectangle([0, 0, 15, 15], outline=rgb(0x39435A))
d.rectangle([2, 3, 13, 10], fill=rgb(0x10141C))
for x in (4, 9):
    d.rectangle([x, 5, x + 2, 8], fill=rgb(0x40E8FF))
    d.point((x, 5), fill=rgb(0xFFFFFF))
d.line([(4, 12), (11, 12)], fill=rgb(0x40E8FF))
d.rectangle([16, 0, 31, 15], outline=rgb(0x39435A))
d.line([(18, 11), (29, 11)], fill=rgb(0x283040))
d.line([(18, 12), (29, 12)], fill=rgb(0x40E8FF))
for p in ((18, 2), (29, 2), (18, 13), (29, 13)):
    d.point(p, fill=rgb(0xE8F0FF))
robot.save(ASSETS + '/textures/entity/rebirth_robot.png')

# --- the flesh: tiles of 16 (muscle, muscle with fat, bone, blood) ----------------------------------------------------
flesh = Image.new('RGBA', (64, 16))
d = ImageDraw.Draw(flesh)
noisy(flesh, (0, 0, 16, 16), 0x8E1C1C, 22, 4)
noisy(flesh, (16, 0, 32, 16), 0xA83030, 20, 5)
noisy(flesh, (32, 0, 48, 16), 0xD8CCB0, 14, 6)
noisy(flesh, (48, 0, 64, 16), 0x5A0408, 10, 7)
for y in (3, 8, 12):
    d.line([(0, y), (15, y + 2)], fill=rgb(0xC85050))
    d.line([(16, y), (31, y - 1)], fill=rgb(0xE8C0A8))
flesh.save(ASSETS + '/textures/entity/rebirth_flesh.png')


# --- the four Arcane Doors: painted whole (32 x 64) and cut in two; sealed ones pulse -----------------------------------
DOORS = {
    # id: (frame, frame light, panel, panel dark, trim, rune, rune glow, glass)
    'arcane_door': (0x3A2650, 0x5A3C7A, 0x4A3260, 0x2A1A3A, 0xD8AE52, 0x8A66B0, 0xF0B8FF, 0x9A6CE0),
    'celestial_arcane_door': (0xC9CFDD, 0xF4F6FC, 0xDDE2EE, 0xA8B0C4, 0xE8BC48, 0x8AA8D8, 0x9CF4FF, 0x80C8F0),
    'infernal_arcane_door': (0x1C1A1E, 0x3A343C, 0x2A2429, 0x100E12, 0x7A7480, 0x8A2420, 0xFF6A30, 0xC03018),
    'druid_arcane_door': (0x3A2A18, 0x5C4428, 0x4C5A2C, 0x2C3818, 0x7FA848, 0x4C8A50, 0xA8FFB0, 0x48B070),
}


def paint_door(name, sealed, pulse):
    frame, light, panel, dark, trim, rune, glow, glass = DOORS[name]
    im = Image.new('RGBA', (32, 64))
    d = ImageDraw.Draw(im)
    noisy(im, (0, 0, 32, 64), panel, 6, len(name))
    for x in (9, 16, 23):
        d.line([(x, 3), (x, 60)], fill=rgb(dark))
    # the frame, bevelled, with studs
    noisy(im, (0, 0, 4, 64), frame, 5, 11)
    noisy(im, (28, 0, 32, 64), frame, 5, 12)
    noisy(im, (0, 0, 32, 4), frame, 5, 13)
    noisy(im, (0, 60, 32, 64), frame, 5, 14)
    noisy(im, (4, 33, 28, 37), frame, 5, 15)
    d.rectangle([0, 0, 31, 63], outline=rgb(dark))
    d.line([(1, 1), (30, 1)], fill=rgb(light))
    d.line([(1, 1), (1, 62)], fill=rgb(light))
    d.rectangle([3, 3, 28, 60], outline=rgb(trim))
    d.line([(4, 33), (27, 33)], fill=rgb(trim))
    d.line([(4, 36), (27, 36)], fill=rgb(trim))
    for y in (1, 12, 24, 34, 46, 58):
        for x in (1, 29):
            d.rectangle([x, y, x + 1, y + 1], fill=rgb(trim))
    # the arched window above, cut through between its bars
    d.pieslice([7, 6, 24, 23], 180, 360, fill=rgb(trim))
    d.rectangle([7, 14, 24, 29], fill=rgb(trim))
    hole = (0, 0, 0, 0)
    d.pieslice([9, 8, 22, 21], 180, 360, fill=hole)
    d.rectangle([9, 14, 22, 27], fill=hole)
    if name == 'celestial_arcane_door':
        for a, b in (((15, 8), (15, 27)), ((16, 8), (16, 27)), ((9, 17), (22, 17))):
            d.line([a, b], fill=rgb(trim))
        d.polygon([(15, 13), (17, 16), (20, 17), (17, 19), (15, 22), (14, 19), (11, 17), (14, 16)], fill=rgb(trim))
    elif name == 'infernal_arcane_door':
        for x in (11, 15, 19):
            d.line([(x, 8), (x, 27)], fill=rgb(trim))
            d.point((x, 27), fill=rgb(glow))
        d.line([(9, 20), (22, 20)], fill=rgb(trim))
    elif name == 'druid_arcane_door':
        for a, b in (((15, 27), (15, 16)), ((15, 21), (10, 13)), ((15, 18), (20, 11)), ((15, 24), (22, 20))):
            d.line([a, b], fill=rgb(frame), width=1)
        for p in ((10, 12), (20, 10), (22, 19), (15, 15), (12, 17), (19, 14)):
            d.rectangle([p[0] - 1, p[1] - 1, p[0] + 1, p[1]], fill=rgb(trim))
    else:
        d.line([(9, 27), (15, 8)], fill=rgb(trim))
        d.line([(22, 27), (16, 8)], fill=rgb(trim))
        d.polygon([(15, 14), (19, 19), (15, 24), (12, 19)], outline=rgb(trim), fill=rgb(glass))
    for p in ((10, 25), (11, 24), (20, 11), (21, 12)):
        if im.getpixel(p)[3] == 0:
            im.putpixel(p, rgb(glass, 255))
    # the seal below: a ring of runes round a keyhole
    k = pulse if sealed else 0.0
    base, hot = rgb(rune), rgb(glow)
    mix = tuple(int(base[i] + (hot[i] - base[i]) * k) for i in range(3)) + (255,)
    d.ellipse([8, 40, 23, 55], fill=rgb(dark), outline=rgb(trim))
    d.ellipse([10, 42, 21, 53], outline=mix)
    for p in ((15, 38), (16, 57), (6, 47), (25, 48), (8, 41), (23, 41), (8, 54), (23, 54)):
        d.rectangle([p[0] - 1, p[1], p[0], p[1] + 1], fill=mix)
    d.ellipse([14, 45, 17, 48], fill=mix)
    d.polygon([(15, 47), (16, 47), (17, 51), (14, 51)], fill=mix)
    # the handle
    d.rectangle([24, 38, 26, 45], fill=rgb(trim))
    d.rectangle([24, 40, 25, 43], fill=rgb(dark))
    if sealed:
        # chains of light across the whole door
        for x0, y0, x1, y1 in ((4, 38, 27, 59), (27, 38, 4, 59)):
            for i in range(0, 24, 3):
                x = x0 + (x1 - x0) * i // 23
                y = y0 + (y1 - y0) * i // 23
                d.rectangle([x - 1, y, x, y + 1], outline=mix)
        d.line([(3, 31), (28, 31)], fill=mix)
        d.line([(2, 4), (2, 59)], fill=mix)
        d.line([(29, 4), (29, 59)], fill=mix)
    return im


def display(name):
    return {'arcane_door': ('Porta Arcana', 'Arcane Door'), 'celestial_arcane_door': ('Porta Arcana Celestial', 'Celestial Arcane Door'),
            'infernal_arcane_door': ('Porta Arcana Infernal', 'Infernal Arcane Door'),
            'druid_arcane_door': ('Porta Arcana Druídica', 'Druidic Arcane Door')}[name]


RECIPE = {'arcane_door': 'minecraft:dark_oak_planks', 'celestial_arcane_door': 'minecraft:quartz_block',
          'infernal_arcane_door': 'minecraft:polished_blackstone', 'druid_arcane_door': 'minecraft:moss_block'}
FRAMES = [0.35, 0.5, 0.7, 0.9, 1.0, 0.9, 0.7, 0.5]
ROT = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
for name in DOORS:
    block = ASSETS + '/textures/block/' + name
    plain = paint_door(name, False, 0)
    for half, box in (('top', (0, 0, 32, 32)), ('bottom', (0, 32, 32, 64))):
        plain.crop(box).save('%s_%s.png' % (block, half))
        strip = Image.new('RGBA', (32, 32 * len(FRAMES)))
        for i, k in enumerate(FRAMES):
            strip.paste(paint_door(name, True, k).crop(box), (0, 32 * i))
        strip.save('%s_%s_sealed.png' % (block, half))
        save_json('%s_%s_sealed.png.mcmeta' % (block, half), {'animation': {'frametime': 4, 'interpolate': True}})
    for sealed in ('', '_sealed'):
        for half in ('bottom', 'top'):
            for hinge in ('left', 'right'):
                for opened in ('', '_open'):
                    save_json('%s/models/block/%s_%s_%s%s%s.json' % (ASSETS, name, half, hinge, opened, sealed), {
                        'parent': 'minecraft:block/door_%s_%s%s' % (half, hinge, opened), 'render_type': 'minecraft:cutout',
                        'textures': {'bottom': 'otherside:block/%s_bottom%s' % (name, sealed),
                                     'top': 'otherside:block/%s_top%s' % (name, sealed)}})
    variants = {}
    for facing, base in ROT.items():
        for half in ('lower', 'upper'):
            for hinge in ('left', 'right'):
                for opened in ('false', 'true'):
                    for lock in range(4):
                        turn = (base + (90 if hinge == 'left' else 270)) % 360 if opened == 'true' else base
                        v = {'model': 'otherside:block/%s_%s_%s%s%s' % (name, 'bottom' if half == 'lower' else 'top', hinge,
                                                                         '_open' if opened == 'true' else '', '_sealed' if lock else '')}
                        if turn:
                            v['y'] = turn
                        variants['facing=%s,half=%s,hinge=%s,lock=%d,open=%s' % (facing, half, hinge, lock, opened)] = v
    save_json('%s/blockstates/%s.json' % (ASSETS, name), {'variants': variants})
    save_json('%s/loot_table/blocks/%s.json' % (DATA, name), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'otherside:' + name, 'conditions': [
            {'condition': 'minecraft:block_state_property', 'block': 'otherside:' + name, 'properties': {'half': 'lower'}}]}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json('%s/recipe/%s.json' % (DATA, name), {'type': 'minecraft:crafting_shaped', 'pattern': ['PP', 'PA', 'PP'],
              'key': {'P': {'item': RECIPE[name]}, 'A': {'item': 'minecraft:amethyst_shard'}},
              'result': {'id': 'otherside:' + name, 'count': 1}})
    icon = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    icon.paste(plain.resize((16, 32), Image.NEAREST), (8, 0))
    icon.save('%s/textures/item/%s.png' % (ASSETS, name))
    save_json('%s/models/item/%s.json' % (ASSETS, name), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/' + name}})

TEXT = {'block.otherside.' + n: display(n) for n in DOORS}
TEXT['screen.otherside.magic.hint3d'] = ('Arraste para girar, botão direito para mover, rolagem para aproximar',
                                         'Drag to turn, right drag to move, scroll to zoom')
for code, i in (('pt_br', 0), ('en_us', 1)):
    path = '%s/lang/%s.json' % (ASSETS, code)
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for k, v in TEXT.items():
        lang[k] = v[i]
    save_json(path, lang)
