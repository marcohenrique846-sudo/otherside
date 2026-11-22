"""Assets of 1.40.2: the Vampire Blood (a goblet of blood), the Data Server and the Holographic Projector (textures,
models, blockstates, loot, recipes), the Stone Mimic (its texture made from the vanilla stone and cobblestone, its glowing
eyes, loot and cave spawns), Saf's everyday look for the hologram (saf_holo.png, 128x64) and the Spirit Dimension's
music event.

    python tools/race_holo_assets.py <folder with assets/minecraft/textures/block/stone.png and cobblestone.png>

The vanilla textures come from the game's client resources (the client-extra jar in build/moddev/artifacts).
"""
import json
import math
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/otherside')
DATA = os.path.join(RES, 'data/otherside')


def save_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def save_png(img, rel):
    path = os.path.join(ASSETS, 'textures', rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def hexc(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def faces(u, v, w, h, d):
    """The faces of a model box's texture (Minecraft's box UV): name -> (x, y, width, height)."""
    return {
        'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
        'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
        'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h),
    }


def fill_face(img, rect, fn):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            c = fn(x, y, w, h)
            if c is not None:
                img.putpixel((x0 + x, y0 + y), c)


# ---------------------------------------------------------------------------
# The Vampire Blood: a goblet of blood
# ---------------------------------------------------------------------------

def vampire_blood():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    out = hexc('#3E2508')
    mid = hexc('#B8862A')
    light = hexc('#F2CF6A')
    dark = hexc('#7A5414')
    blood = hexc('#9A0C1E')
    blood_light = hexc('#D8203A')
    shine = hexc('#FF7A8A')
    c = 8
    bowl = {2: 6, 3: 6, 4: 6, 5: 5, 6: 5, 7: 4, 8: 3}
    for r, w in bowl.items():
        for x in range(c - w, c + w):
            edge = x == c - w or x == c + w - 1
            if r == 2:
                col = light if x < c else mid
            elif edge:
                col = out
            elif r == 8:
                col = dark
            else:
                col = blood_light if r == 3 else blood
                if r == 3 and x in (c - 3, c - 2):
                    col = shine
            img.putpixel((x, r), col)
        # the metal's side gleam
        if 3 <= r <= 7:
            img.putpixel((c - w + 1, r), light if r < 6 else mid)
            img.putpixel((c + w - 2, r), dark)
    # the rim's outline on top, a drop running down the outside
    for x in range(c - 6, c + 6):
        img.putpixel((x, 1), out if x in (c - 6, c + 5) else (0, 0, 0, 0))
    img.putpixel((c + 6, 3), blood_light)
    img.putpixel((c + 6, 4), blood)
    img.putpixel((c + 5, 5), blood)
    # the stem with a knot, the foot
    for r in (9, 11):
        img.putpixel((c - 1, r), mid)
        img.putpixel((c, r), dark)
    for x in range(c - 2, c + 2):
        img.putpixel((x, 10), light if x < c else mid)
    img.putpixel((c - 3, 10), out)
    img.putpixel((c + 2, 10), out)
    for x in range(c - 3, c + 3):
        img.putpixel((x, 12), light if x < c - 1 else mid)
    for x in range(c - 4, c + 4):
        img.putpixel((x, 13), mid if x < c else dark)
    for x in range(c - 4, c + 4):
        img.putpixel((x, 14), out)
    img.putpixel((c - 4, 12), out)
    img.putpixel((c + 3, 12), out)
    save_png(img, 'item/vampire_blood.png')
    save_json(os.path.join(ASSETS, 'models/item/vampire_blood.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/vampire_blood'}})


# ---------------------------------------------------------------------------
# The Data Server and the Holographic Projector
# ---------------------------------------------------------------------------

def panel(base, edge, size=16):
    img = Image.new('RGBA', (size, size), hexc(base))
    for i in range(size):
        img.putpixel((i, 0), hexc(edge))
        img.putpixel((0, i), hexc(edge))
        img.putpixel((i, size - 1), hexc('#101216'))
        img.putpixel((size - 1, i), hexc('#101216'))
    return img


def data_server():
    front = panel('#1C1F25', '#3C424C')
    for bay in range(4):
        y = 2 + bay * 3
        for x in range(2, 14):
            front.putpixel((x, y), hexc('#2A2E36'))
            front.putpixel((x, y + 1), hexc('#14161A'))
        front.putpixel((11, y), hexc('#5CFF7A'))
        front.putpixel((12, y), hexc('#3AA8FF') if bay % 2 else hexc('#5CFF7A'))
        for x in range(3, 8):
            front.putpixel((x, y), hexc('#4A505C'))
    for x in range(2, 14):
        front.putpixel((x, 14), hexc('#30343C'))
    save_png(front, 'block/data_server_front.png')
    side = panel('#22252C', '#3C424C')
    for y in range(3, 13, 2):
        for x in range(3, 13):
            side.putpixel((x, y), hexc('#121418'))
    save_png(side, 'block/data_server_side.png')
    top = panel('#262A31', '#3C424C')
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
        top.putpixel(p, hexc('#8A909C'))
    for x in range(4, 12):
        top.putpixel((x, 8), hexc('#1A1D22'))
    save_png(top, 'block/data_server_top.png')
    save_json(os.path.join(ASSETS, 'models/block/data_server.json'), {
        'parent': 'minecraft:block/orientable',
        'textures': {'front': 'otherside:block/data_server_front', 'side': 'otherside:block/data_server_side',
                     'top': 'otherside:block/data_server_top'}})
    save_json(os.path.join(ASSETS, 'models/item/data_server.json'), {'parent': 'otherside:block/data_server'})
    save_json(os.path.join(ASSETS, 'blockstates/data_server.json'), {'variants': {
        'facing=north': {'model': 'otherside:block/data_server'},
        'facing=east': {'model': 'otherside:block/data_server', 'y': 90},
        'facing=south': {'model': 'otherside:block/data_server', 'y': 180},
        'facing=west': {'model': 'otherside:block/data_server', 'y': 270}}})


def projector():
    metal = panel('#2A2E36', '#4A515C')
    for x in range(1, 15):
        metal.putpixel((x, 7), hexc('#3FC8E0'))
        metal.putpixel((x, 8), hexc('#1A5A66'))
    save_png(metal, 'block/holo_projector_metal.png')
    top = panel('#30343C', '#4A515C')
    save_png(top, 'block/holo_projector_top.png')
    for name, on in (('holo_projector_lens', True), ('holo_projector_lens_off', False)):
        lens = Image.new('RGBA', (16, 16), hexc('#1C2026'))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 7.5:
                    if on:
                        t = max(0.0, 1.0 - d / 7.5)
                        ring = 1.0 if abs(d - 5.0) < 0.8 else 0.0
                        r = int(40 + 120 * t + 60 * ring)
                        g = int(140 + 110 * t)
                        b = int(170 + 85 * t)
                        lens.putpixel((x, y), (min(255, r), min(255, g), min(255, b), 255))
                    else:
                        lens.putpixel((x, y), hexc('#1A3E48') if abs(d - 5.0) < 0.8 else hexc('#10262C'))
                elif d < 8.2:
                    lens.putpixel((x, y), hexc('#4A515C'))
        save_png(lens, 'block/%s.png' % name)
    # posts 2x4, not 2x2: a square post's inner corner sits on the block's diagonal and the plant-sway shader bends it
    pillar = lambda f, t: {'from': f, 'to': t, 'faces': {k: {'texture': '#metal'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}}
    for active in (False, True):
        lens = 'otherside:block/holo_projector_lens' + ('' if active else '_off')
        suffix = '_on' if active else ''
        lower = {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'metal': 'otherside:block/holo_projector_metal', 'top': 'otherside:block/holo_projector_top', 'lens': lens,
                         'particle': 'otherside:block/holo_projector_metal'},
            'elements': [
                {'from': [0, 0, 0], 'to': [16, 3, 16], 'faces': {
                    'north': {'texture': '#metal', 'uv': [0, 13, 16, 16]}, 'south': {'texture': '#metal', 'uv': [0, 13, 16, 16]},
                    'east': {'texture': '#metal', 'uv': [0, 13, 16, 16]}, 'west': {'texture': '#metal', 'uv': [0, 13, 16, 16]},
                    'up': {'texture': '#top'}, 'down': {'texture': '#top', 'cullface': 'down'}}},
                {'from': [2, 3, 2], 'to': [14, 5, 14], 'faces': {
                    'north': {'texture': '#metal', 'uv': [2, 6, 14, 8]}, 'south': {'texture': '#metal', 'uv': [2, 6, 14, 8]},
                    'east': {'texture': '#metal', 'uv': [2, 6, 14, 8]}, 'west': {'texture': '#metal', 'uv': [2, 6, 14, 8]},
                    'up': {'texture': '#lens', 'uv': [2, 2, 14, 14]}}},
                pillar([0, 3, 0], [2, 16, 4]), pillar([14, 3, 0], [16, 16, 4]),
                pillar([0, 3, 12], [2, 16, 16]), pillar([14, 3, 12], [16, 16, 16])]}
        upper = {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'metal': 'otherside:block/holo_projector_metal', 'top': 'otherside:block/holo_projector_top', 'lens': lens,
                         'particle': 'otherside:block/holo_projector_metal'},
            'elements': [
                {'from': [0, 13, 0], 'to': [16, 16, 16], 'faces': {
                    'north': {'texture': '#metal', 'uv': [0, 0, 16, 3]}, 'south': {'texture': '#metal', 'uv': [0, 0, 16, 3]},
                    'east': {'texture': '#metal', 'uv': [0, 0, 16, 3]}, 'west': {'texture': '#metal', 'uv': [0, 0, 16, 3]},
                    'up': {'texture': '#top', 'cullface': 'up'}, 'down': {'texture': '#lens'}}},
                pillar([0, 0, 0], [2, 13, 4]), pillar([14, 0, 0], [16, 13, 4]),
                pillar([0, 0, 12], [2, 13, 16]), pillar([14, 0, 12], [16, 13, 16])]}
        save_json(os.path.join(ASSETS, 'models/block/holo_projector_lower%s.json' % suffix), lower)
        save_json(os.path.join(ASSETS, 'models/block/holo_projector_upper%s.json' % suffix), upper)
    save_json(os.path.join(ASSETS, 'blockstates/holo_projector.json'), {'variants': {
        'half=lower,active=false': {'model': 'otherside:block/holo_projector_lower'},
        'half=lower,active=true': {'model': 'otherside:block/holo_projector_lower_on'},
        'half=upper,active=false': {'model': 'otherside:block/holo_projector_upper'},
        'half=upper,active=true': {'model': 'otherside:block/holo_projector_upper_on'}}})
    # the item's icon: the frame with a tiny cyan figure in its light
    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if y >= 13 or y <= 1:
                icon.putpixel((x, y), hexc('#4A515C') if y in (13, 1) else hexc('#2A2E36'))
            elif x in (1, 14):
                icon.putpixel((x, y), hexc('#3A404A'))
    for y in range(2, 13):
        w = 1 + (13 - y) // 3
        for x in range(8 - w, 8 + w):
            icon.putpixel((x, y), (90, 230, 255, 70))
    fig = {3: '.HH.', 4: 'HSSH', 5: 'HSSH', 6: '.WW.', 7: 'WWWW', 8: '.WW.', 9: '.BB.', 10: '.BB.', 11: '.BB.'}
    cols = {'H': (230, 250, 255, 255), 'S': (150, 240, 255, 255), 'W': (200, 250, 255, 230), 'B': (80, 180, 220, 230)}
    for y, row in fig.items():
        for i, ch in enumerate(row):
            if ch != '.':
                icon.putpixel((6 + i, y), cols[ch])
    for x in range(3, 13):
        icon.putpixel((x, 12), hexc('#7FF4FF'))
    save_png(icon, 'item/holo_projector.png')
    save_json(os.path.join(ASSETS, 'models/item/holo_projector.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/holo_projector'}})


# ---------------------------------------------------------------------------
# The Stone Mimic
# ---------------------------------------------------------------------------

def stone_mimic(stone, cobble):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def stone_rows(r0):
        return lambda x, y, w, h: stone.getpixel((x % 16, (r0 + y) % 16))

    def full_stone(x, y, w, h):
        return stone.getpixel((x % 16, y % 16))

    def mouth(x, y, w, h):
        if x < 2 or y < 2 or x >= w - 2 or y >= h - 2:
            return stone.getpixel((x % 16, y % 16))
        shade = 0x2A + ((x * 7 + y * 3) % 5) * 3
        inner = min(x - 2, y - 2, w - 3 - x, h - 3 - y)
        if inner >= 2 and 6 <= x <= 9 and y >= 6:
            return (0x8A, 0x22, 0x2C, 255)  # the tongue
        return (shade + 0x10, 0x0A, 0x0E, 255)

    base = faces(0, 0, 16, 8, 16)
    fill_face(img, base['up'], mouth)
    fill_face(img, base['down'], full_stone)
    for f in ('right', 'front', 'left', 'back'):
        fill_face(img, base[f], stone_rows(8))
    lid = faces(0, 24, 16, 8, 16)
    fill_face(img, lid['up'], full_stone)
    fill_face(img, lid['down'], mouth)
    for f in ('right', 'front', 'left', 'back'):
        fill_face(img, lid[f], stone_rows(0))
    leg = faces(0, 48, 4, 4, 4)
    for f, rect in leg.items():
        fill_face(img, rect, lambda x, y, w, h, r=rect: cobble.getpixel(((r[0] + x) % 16, (r[1] + y) % 16)))
    tooth = faces(48, 48, 2, 2, 1)
    for f, rect in tooth.items():
        fill_face(img, rect, lambda x, y, w, h: (0xE8, 0xE2, 0xD2, 255) if y == 0 else (0xC8, 0xC0, 0xAE, 255))
    save_png(img, 'entity/stone_mimic.png')
    # the eyes: on the lid's front, only drawn (glowing) once awake
    eyes = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    fx, fy, _, _ = lid['front']
    for ex in (3, 10):
        for dx in range(3):
            for dy in range(2):
                core = dx == 1
                eyes.putpixel((fx + ex + dx, fy + 3 + dy), (255, 220, 90, 255) if core and dy == 0 else (255, 70, 30, 255))
    save_png(eyes, 'entity/stone_mimic_eyes.png')
    save_json(os.path.join(ASSETS, 'models/item/stone_mimic_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    save_json(os.path.join(DATA, 'loot_table/entities/stone_mimic.json'), {
        'type': 'minecraft:entity',
        'pools': [
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:cobblestone', 'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 5}},
                {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]},
            {'rolls': 1, 'conditions': [{'condition': 'minecraft:killed_by_player'},
                                        {'condition': 'minecraft:random_chance', 'chance': 0.35}],
             'entries': [{'type': 'minecraft:item', 'name': 'minecraft:raw_iron', 'weight': 3},
                         {'type': 'minecraft:item', 'name': 'minecraft:coal', 'weight': 4,
                          'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]},
                         {'type': 'minecraft:item', 'name': 'minecraft:raw_gold', 'weight': 1}]}]})
    save_json(os.path.join(DATA, 'neoforge/biome_modifier/stone_mimic_spawns.json'), {
        'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_overworld',
        'spawners': {'type': 'otherside:stone_mimic', 'weight': 12, 'minCount': 1, 'maxCount': 1}})


# ---------------------------------------------------------------------------
# Saf off duty (the hologram): long wavy silver-white hair, green eyes, a big white T-shirt, baggy black trousers,
# white trainers
# ---------------------------------------------------------------------------

HAIR = hexc('#E8E8F0')
HAIR_SHADE = hexc('#C6C6D4')
HAIR_DEEP = hexc('#A8A8BC')
HAIR_LIGHT = hexc('#FFFFFF')
SKIN = hexc('#F6E2D8')
SKIN_SHADE = hexc('#E6C8BC')
SHIRT = hexc('#F4F4F6')
SHIRT_SHADE = hexc('#D8D8E0')
SHIRT_DEEP = hexc('#C0C0CC')
PANTS = hexc('#1C1C22')
PANTS_FOLD = hexc('#2C2C36')
PANTS_DEEP = hexc('#111116')
SHOE = hexc('#F2F2F2')
SOLE = hexc('#BCBCC6')
CLEAR = (0, 0, 0, 0)


def hair(x, y, w=8, h=8, tips=False):
    """Silver-white hair in soft wavy strands (shaded stripes that sway down it, a few bright glints)."""
    if tips and y == h - 1 and x % 2 == 0:
        return CLEAR  # the wavy ends: every other strand ends a pixel higher
    sway = int(round(1.2 * math.sin(y * 0.55 + x * 0.2)))
    strand = (x + sway) % 3
    if (x * 7 + y * 5) % 29 == 0:
        return HAIR_LIGHT
    if strand == 0:
        return HAIR_SHADE if (y // 4 + x) % 5 else HAIR_DEEP
    return HAIR


def grid(rows, palette):
    return lambda x, y, w, h: palette[rows[y][x]] if rows[y][x] != '.' else CLEAR


def saf_holo():
    img = Image.new('RGBA', (128, 64), CLEAR)
    pal = {'H': HAIR, 'h': HAIR_SHADE, 'W': HAIR_LIGHT, 'S': SKIN, 's': SKIN_SHADE, 'L': hexc('#4A4048'),
           'E': hexc('#5FBF6A'), 'G': hexc('#2A6A38'), 'M': hexc('#E07A84'), 'B': hexc('#F4C4C0'), 'w': hexc('#FFFFFF')}
    # head
    head = faces(0, 0, 8, 8, 8)
    fill_face(img, head['front'], grid([
        'HHWHHHHH',
        'HHHHHHWH',
        'HhSHHShH',
        'HSSSSSSH',
        'HLLSSLLH',
        'HEGSSGEH',
        'HBSSSSBH',
        'hSSMMSSh'], pal))
    fill_face(img, head['up'], lambda x, y, w, h: hair(x, y))
    fill_face(img, head['back'], lambda x, y, w, h: hair(x, y))
    fill_face(img, head['down'], lambda x, y, w, h: SKIN_SHADE)
    # the sides: hair, the cheek showing at the front bottom (the right side's front is its right edge)
    fill_face(img, head['right'], lambda x, y, w, h: SKIN if (x >= 5 and y >= 4) else hair(x, y))
    fill_face(img, head['left'], lambda x, y, w, h: SKIN if (x <= 2 and y >= 4) else hair(x, y))
    # the hair's outer layer: the fringe, the hair framing her face, the volume around
    hat = faces(32, 0, 8, 8, 8)
    fill_face(img, hat['front'], grid([
        'HHHHHHHH',
        'HWHHHHhH',
        'H.H..h.H',
        'h......H',
        'H......h',
        'H......H',
        'h......H',
        'H......h'], pal))
    fill_face(img, hat['up'], lambda x, y, w, h: hair(x + 3, y))
    fill_face(img, hat['back'], lambda x, y, w, h: hair(x + 1, y + 2))
    fill_face(img, hat['right'], lambda x, y, w, h: CLEAR if (x >= 6 and y >= 4) else hair(x + 2, y))
    fill_face(img, hat['left'], lambda x, y, w, h: CLEAR if (x <= 1 and y >= 4) else hair(x + 5, y))
    # the long hair down her back, and the locks by her cheeks
    back = faces(64, 0, 9, 17, 2)
    for f, rect in back.items():
        fill_face(img, rect, lambda x, y, w, h: hair(x, y, w, h, tips=True))
    for u in (64, 76):
        lock = faces(u, 20, 1, 11, 5)
        for f, rect in lock.items():
            fill_face(img, rect, lambda x, y, w, h: hair(x + 2, y, w, h, tips=True))

    # the big T-shirt
    body = faces(16, 16, 9, 11, 5)

    def shirt_front(x, y, w, h):
        if y == 0:
            return SKIN if 3 <= x <= 5 else SHIRT_SHADE
        if y == 1 and 3 <= x <= 5:
            return SHIRT_DEEP if x != 4 else SKIN_SHADE
        if y == h - 1:
            return SHIRT_SHADE
        if (x == 2 and y > 4) or (x == 6 and 3 < y < 9) or (x == 4 and y > 7):
            return SHIRT_SHADE
        return SHIRT

    fill_face(img, body['front'], shirt_front)
    fill_face(img, body['back'], lambda x, y, w, h: SHIRT_SHADE if (x in (3, 6) and y > 2) or y == h - 1 else SHIRT)
    fill_face(img, body['right'], lambda x, y, w, h: SHIRT_SHADE if x == 2 or y == h - 1 else SHIRT)
    fill_face(img, body['left'], lambda x, y, w, h: SHIRT_SHADE if x == 2 or y == h - 1 else SHIRT)
    fill_face(img, body['up'], lambda x, y, w, h: SKIN if (3 <= x <= 5 and 1 <= y <= 3) else SHIRT)
    fill_face(img, body['down'], lambda x, y, w, h: SHIRT_SHADE)
    # slim arms
    for v in (16, 32):
        arm = faces(44, v, 3, 12, 4)
        for f, rect in arm.items():
            fill_face(img, rect, lambda x, y, w, h, f=f: SKIN_SHADE if (f == 'down' or y >= h - 2 or (f in ('back', 'left') and x == 0)) else SKIN)
    # the short wide sleeves
    for u in (0, 18):
        sleeve = faces(u, 48, 4, 5, 5)
        for f, rect in sleeve.items():
            if f == 'down':
                fill_face(img, rect, lambda x, y, w, h: SHIRT_DEEP if (x == 0 or y == 0 or x == w - 1 or y == h - 1) else hexc('#6A6A76'))
            else:
                fill_face(img, rect, lambda x, y, w, h: SHIRT_SHADE if y == h - 1 or (f != 'up' and x == 0) else SHIRT)
    # baggy black trousers and white trainers
    for v in (16, 32):
        leg = faces(0, v, 4, 12, 4)

        def trousers(x, y, w, h, f=None):
            if y >= h - 2:
                if y == h - 1:
                    return SOLE
                return SHOE if not (f == 'front' and x == 0) else hexc('#E0E0E6')
            if y == h - 3:
                return PANTS_DEEP  # the hem bunching on the shoes
            if (x + y // 2) % 4 == 0 or (y > 6 and x == 2):
                return PANTS_FOLD
            return PANTS

        for f, rect in leg.items():
            if f == 'up':
                fill_face(img, rect, lambda x, y, w, h: PANTS)
            elif f == 'down':
                fill_face(img, rect, lambda x, y, w, h: SOLE)
            else:
                fill_face(img, rect, lambda x, y, w, h, f=f: trousers(x, y, w, h, f))
    save_png(img, 'entity/saf_holo.png')


# ---------------------------------------------------------------------------
# Data: loot, recipes, tags, the music
# ---------------------------------------------------------------------------

def data():
    save_json(os.path.join(DATA, 'loot_table/blocks/data_server.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:data_server'}],
                                              'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json(os.path.join(DATA, 'loot_table/blocks/holo_projector.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:holo_projector',
                                                                                         'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'otherside:holo_projector',
                                                                                                         'properties': {'half': 'lower'}}]}],
                                              'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json(os.path.join(DATA, 'recipe/vampire_blood.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['WRW', 'GFG', ' G '],
        'key': {'W': {'item': 'otherside:red_bat_wing'}, 'R': {'item': 'minecraft:redstone'}, 'G': {'item': 'minecraft:gold_ingot'},
                'F': {'item': 'minecraft:fermented_spider_eye'}},
        'result': {'count': 1, 'id': 'otherside:vampire_blood'}})
    save_json(os.path.join(DATA, 'recipe/data_server.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone',
        'pattern': ['IPI', 'RCR', 'IPI'],
        'key': {'I': {'item': 'minecraft:iron_ingot'}, 'P': {'item': 'otherside:basic_processor'}, 'R': {'item': 'minecraft:redstone'},
                'C': {'item': 'minecraft:chest'}},
        'result': {'count': 1, 'id': 'otherside:data_server'}})
    save_json(os.path.join(DATA, 'recipe/holo_projector.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone',
        'pattern': ['IAI', 'G G', 'IDI'],
        'key': {'I': {'item': 'minecraft:iron_ingot'}, 'A': {'item': 'minecraft:amethyst_shard'}, 'G': {'item': 'minecraft:glass_pane'},
                'D': {'item': 'minecraft:diamond'}},
        'result': {'count': 1, 'id': 'otherside:holo_projector'}})
    tag = os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json')
    t = json.load(open(tag, encoding='utf-8'))
    for b in ('otherside:data_server', 'otherside:holo_projector'):
        if b not in t['values']:
            t['values'].append(b)
    save_json(tag, t)
    sounds = os.path.join(ASSETS, 'sounds.json')
    s = json.load(open(sounds, encoding='utf-8'))
    s['music.spirit_dimension'] = {'sounds': [{'name': 'otherside:music/spirit_dimension', 'stream': True}]}
    save_json(sounds, s)


if __name__ == '__main__':
    vanilla = sys.argv[1] if len(sys.argv) > 1 else None
    vampire_blood()
    data_server()
    # projector(): since 1.42.0 tools/holo_projector_base.py (only the base)
    if vanilla:
        stone = Image.open(os.path.join(vanilla, 'assets/minecraft/textures/block/stone.png')).convert('RGBA')
        cobble = Image.open(os.path.join(vanilla, 'assets/minecraft/textures/block/cobblestone.png')).convert('RGBA')
        stone_mimic(stone, cobble)
    saf_holo()
    data()
    print('ok')
