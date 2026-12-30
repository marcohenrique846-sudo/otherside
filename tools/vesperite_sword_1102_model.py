"""1.102.0: the Vesperite Sword, measured texel by texel on Marco's picture (its gold turned to silver), and the light that runs up its blade.

    python tools/vesperite_sword_1102_model.py          the parts (build/vesperite_sword/spec.json) and the textures
    (Blockbench) tools/vesperite_sword_1102_model.js    builds it there, saves blockbench/vesperite_sword.bbmodel and exports it
    python tools/vesperite_sword_1102_model.py export   the exported model, with the blade and the gems shining, into the mod
"""
import json
import math
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'build', 'vesperite_sword')
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside')
CX, CY, CZ = 8, 1, 8            # the middle of the guard's gem

# the hilt's colours, a texel each on its texture: what was gold is silver
COLOURS = {'bright': 'f6f9fd', 'light': 'c9d1de', 'mid': '98a3b8', 'dark': '666f8a', 'deep': '3e4560', 'line': '262b42',
           'grip': '3a3444', 'grip_l': '4c4558', 'band': '241c2a', 'band_l': '463a4c'}
NAMES = list(COLOURS)
SIDE = {'bright': 'light', 'light': 'mid', 'mid': 'dark', 'dark': 'deep', 'deep': 'line', 'line': 'line', 'grip': 'band', 'grip_l': 'grip', 'band': 'band', 'band_l': 'band'}
parts = []


def texel(i, size=32):
    return [i % size * 16 / size, i // size * 16 / size, (i % size + 1) * 16 / size, (i // size + 1) * 16 / size]


def box(name, x0, y0, x1, y1, thick, colour, angle=0, about=(0, 0)):
    """A bar of the hilt in the plane of the picture (texels from the gem's middle, up is up), so thick, turned about a point."""
    front, side = texel(NAMES.index(colour)), texel(NAMES.index(SIDE[colour]))
    faces = {'north': front, 'south': front, 'up': front, 'west': side, 'east': side, 'down': side}
    add(name, x0, y0, x1, y1, thick, {k: [v, 'hilt'] for k, v in faces.items()}, angle, about)


def add(name, x0, y0, x1, y1, thick, faces, angle=0, about=(0, 0)):
    r = lambda v: round(v, 3)
    parts.append({'name': name, 'from': [r(CX + x0), r(CY + y0), r(CZ - thick / 2)], 'to': [r(CX + x1), r(CY + y1), r(CZ + thick / 2)],
                  'origin': [CX + about[0], CY + about[1], CZ], 'rotation': [0, 0, angle], 'faces': {k: {'uv': [r(c) for c in uv], 'texture': t} for k, (uv, t) in faces.items()}})


def glow(name, x0, y0, x1, y1, thick, u, v, w, h, angle=0, about=(0, 0)):
    """A part drawn on the blade's texture: w by h texels at u, v."""
    k = 16 / 32
    front = [u * k, v * k, (u + w) * k, (v + h) * k]
    add(name, x0, y0, x1, y1, thick, {'south': (front, 'blade'), 'north': ([front[2], front[1], front[0], front[3]], 'blade'),
                                      'west': ([u * k, v * k, (u + 1) * k, (v + h) * k], 'blade'), 'east': ([(u + w - 1) * k, v * k, (u + w) * k, (v + h) * k], 'blade'),
                                      'up': ([u * k, v * k, (u + w) * k, (v + 1) * k], 'blade'), 'down': ([u * k, (v + h - 1) * k, (u + w) * k, (v + h) * k], 'blade')}, angle, about)


def model():
    # the blade: two edges and the hollow between them, and the slanting tip
    glow('blade_left', -1.5, 1.0, -0.5, 24.2, 1.0, 0, 1, 1, 24)
    glow('blade_middle', -0.5, 1.0, 0.5, 23.2, 0.56, 1, 1, 1, 24)
    glow('blade_right', 0.5, 1.0, 1.5, 22.3, 1.0, 2, 1, 1, 24)
    glow('tip', -0.23 - 2.02, 23.76 - 0.5, -0.23 + 2.02, 23.76 + 0.5, 1.06, 4, 0, 4, 1, -45, (-0.23, 23.76))
    glow('mote', 0.55, 4.05, 2.25, 5.75, 1.5, 4, 2, 3, 3)
    # the guard: a frame set on its corner round the gem
    for name, (x0, y0, x1, y1), c in (('frame_sw', (-2, -2, -1, 1), 'light'), ('frame_nw', (-2, 1, 1, 2), 'bright'), ('frame_ne', (1, -1, 2, 2), 'light'), ('frame_se', (-1, -2, 2, -1), 'mid')):
        box(name, x0, y0, x1, y1, 2.2, c, 45)
    box('frame_top', 1, 1, 2, 2, 2.26, 'bright', 45)
    box('socket', -1, -1, 1, 1, 1.3, 'line', 45)
    glow('gem', -0.92, -0.92, 0.92, 0.92, 2.5, 4, 6, 4, 4, 45)
    # its four wings, two long and two short, each with a light edge, a dark one and a hooked end; the lower and left ones are the others turned half round
    for turn in (1, -1):
        def wing(name, x0, y0, x1, y1, thick, colour, angle):
            if turn < 0:
                x0, y0, x1, y1 = -x1, -y1, -x0, -y0
            box(name + ('' if turn > 0 else '_2'), x0, y0, x1, y1, thick, colour, angle)
        wing('long_edge', 1.2, 0.6, 4.0, 1.6, 1.3, 'light', 22.5)
        wing('long_edge_end', 4.0, 0.6, 5.4, 1.6, 1.3, 'bright', 22.5)
        wing('long_dark', 1.2, -0.4, 3.0, 0.6, 1.0, 'dark', 22.5)
        wing('long_dark_end', 3.0, -0.4, 5.4, 0.6, 1.0, 'mid', 22.5)
        wing('long_hook', 5.4, -1.4, 6.4, 1.6, 1.4, 'bright', 22.5)
        wing('short_edge', 1.2, -0.6, 2.9, 0.4, 1.2, 'light', -22.5)
        wing('short_edge_end', 2.9, -0.6, 4.0, 0.4, 1.2, 'bright', -22.5)
        wing('short_dark', 1.2, 0.4, 4.0, 1.4, 0.9, 'mid', -22.5)
        wing('short_hook', 4.0, -0.6, 5.0, 1.4, 1.36, 'bright', -22.5)
    # the grip, and the three diamonds it ends in
    for i, (y0, y1, l, r) in enumerate(((-3.5, -1.6, 'grip', 'grip_l'), (-4.5, -3.5, 'grip', 'band_l'), (-5.5, -4.5, 'band', 'band'), (-7.2, -5.5, 'grip', 'grip_l'))):
        fat = 2.1 if i == 2 else 1.8
        box(f'grip_{i}', -1.0, y0, 0.0, y1, fat, l)
        box(f'grip_{i}_r', 0.0, y0, 1.0, y1, fat, r)
    p = (0, -8)
    box('pommel_core', -0.5, -8.5, 0.5, -7.5, 1.2, 'deep', 45, p)
    for name, (x0, y0, x1, y1), c in (('pommel_sw', (-1.5, -1.5, -0.5, 0.5), 'light'), ('pommel_nw', (-1.5, 0.5, 0.5, 1.5), 'mid'), ('pommel_ne', (0.5, -0.5, 1.5, 1.5), 'light'),
                                      ('pommel_se', (-0.5, -1.5, 1.5, -0.5), 'mid')):
        box(name, x0, y0 - 8, x1, y1 - 8, 2.0, c, 45, p)
    q = (0, -10.5)
    for name, (x0, y0, x1, y1), c in (('drop_top', (0, 0, 1, 1), 'mid'), ('drop_left', (-1, 0, 0, 1), 'light'), ('drop_right', (0, -1, 1, 0), 'light'), ('drop_low', (-1, -1, 0, 0), 'bright')):
        box(name, x0, y0 - 10.5, x1, y1 - 10.5, 1.5, c, 45, q)
    box('point', -0.5, -13.17, 0.5, -12.17, 1.0, 'bright', 45, (0, -12.67))


# ----- textures

CYAN = ['c4fff0', '58fbe0', '3fd0c8', '329fb0', '2c7696', '24587c']         # the picture's blade, from the tip down
VIOLET = ['f6e2ff', 'd9a0ff', 'b068f4', '8646d8', '6230b0', '46208a']
rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
FRAMES = 24


def tone(column, y):
    """How far down the ramp a texel of the blade is (its height over the gem)."""
    steps = {0: (19.7, 11.6, 5.7, -9), 1: (99, 20.7, 12.6, 6.6), 2: (16.7, 8.6, 3.2, -9)}[column]
    return sum(y < s for s in steps)


def blade(frame):
    img = Image.new('RGBA', (32, 32))

    def put(x, y, t, high, extra=0.0):
        # a wave of violet climbing the blade, in four even steps: two crests on it at a time
        w = 0.5 + 0.5 * math.sin(2 * math.pi * (high / 13.0 - frame / FRAMES) + extra)
        w = round(max(0.0, min(1.0, (w - 0.18) * 1.35)) * 4) / 4
        a, b = rgb(CYAN[min(5, t)]), rgb(VIOLET[min(5, t)])
        c = tuple(round(a[i] + (b[i] - a[i]) * w) for i in range(3))
        img.putpixel((x, y), c + (255,))
    for col in range(3):
        for y in range(24):
            high = 24.2 - y - 0.5 - (0, 1.0, 1.9)[col]
            put(col, y + 1, tone(col, high), high, (0, 0.5, 0.25)[col])
    for x in range(4):
        put(4 + x, 0, 0, 25.2 - x * 0.7)
    for y in range(3):
        for x in range(3):
            put(4 + x, 2 + y, 0 if x == y == 1 else 1 if x + y < 3 else 2, 5, 2.4)
    for y in range(4):
        for x in range(4):
            middle = 0 < x < 3 and 0 < y < 3
            put(4 + x, 6 + y, 0 if middle and x + y < 4 else 1 if middle else 2 if x + y < 4 else 3, 1, math.pi)
    return img


def textures():
    hilt = Image.new('RGBA', (32, 32))
    for i, n in enumerate(NAMES):
        hilt.putpixel((i % 32, i // 32), rgb(COLOURS[n]) + (255,))
    folder = os.path.join(A, 'textures', 'item')
    hilt.save(os.path.join(folder, 'vesperite_sword_hilt.png'))
    strip = Image.new('RGBA', (32, 32 * FRAMES))
    for f in range(FRAMES):
        strip.paste(blade(f), (0, 32 * f))
    strip.save(os.path.join(folder, 'vesperite_sword_blade.png'))
    with open(os.path.join(folder, 'vesperite_sword_blade.png.mcmeta'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n  "animation": {\n    "frametime": 2,\n    "interpolate": true\n  }\n}\n')
    hilt.save(os.path.join(OUT, 'hilt.png'))
    blade(6).save(os.path.join(OUT, 'blade.png'))


# where it lies in the hand: the game's own sword's places, worked out for a sword that stands upright and is held at its grip
DISPLAY = {
    'thirdperson_righthand': {'rotation': [0, -90, 10], 'translation': [0, 5.8, 0.2], 'scale': [0.68, 0.68, 0.68]},
    'thirdperson_lefthand': {'rotation': [0, 90, -10], 'translation': [0, 5.8, 0.2], 'scale': [0.68, 0.68, 0.68]},
    'firstperson_righthand': {'rotation': [0, -90, -20], 'translation': [1.13, 4.0, 1.4], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_lefthand': {'rotation': [0, 90, 20], 'translation': [1.13, 4.0, 1.4], 'scale': [0.5, 0.5, 0.5]},
    'ground': {'rotation': [0, 0, -45], 'translation': [0, 3, 0], 'scale': [0.42, 0.42, 0.42]},
    'gui': {'rotation': [0, 0, -45], 'translation': [0.4, 0.4, 0], 'scale': [0.54, 0.54, 0.54]},
    'fixed': {'rotation': [0, 180, -45], 'translation': [-0.4, 0.4, 0], 'scale': [0.62, 0.62, 0.62]},
}

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    if sys.argv[1:] == ['export']:
        made = json.load(open(os.path.join(OUT, 'exported.json'), encoding='utf-8'))
        names = {k: v.split('/')[-1] for k, v in made['textures'].items()}
        for e in made['elements']:
            shines = any(names.get(f['texture'][1:], '').endswith('blade') for f in e['faces'].values())
            if shines:
                e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
                e['shade'] = False
        made['textures'] = {k: 'otherside:item/vesperite_sword_' + ('blade' if v.endswith('blade') else 'hilt') for k, v in names.items()}
        made['textures']['particle'] = 'otherside:item/vesperite_sword_blade'
        made |= {'display': DISPLAY, 'gui_light': 'front'}
        made.pop('groups', None)
        made['credit'] = 'Made with Blockbench (blockbench/vesperite_sword.bbmodel)'
        with open(os.path.join(A, 'models', 'item', 'vesperite_sword.json'), 'w', encoding='utf-8', newline='\n') as f:
            f.write(json.dumps(made, indent=2) + '\n')
        print(len(made['elements']), 'elements')
    else:
        model()
        textures()
        json.dump({'parts': parts, 'display': DISPLAY}, open(os.path.join(OUT, 'spec.json'), 'w', encoding='utf-8'))
        print(len(parts), 'parts')
