"""1.102.0: the Archmage's attire after Marco's sheet: a peaked hood, a scarf, tilted shoulder guards, a strap with its buckle, a gold sash,
a flaring cape, a tabard hung from a diamond, thigh and knee guards and belted boots. Every piece was measured on the sheet (at three times
its size, 40.2 pixels to a unit), and takes its colours from the sheet's front, side and back views, each texel the nearest tone of what
the piece is made of; what no view shows is painted from the same tones.

    python tools/archmage_1102_model.py          the parts (build/archmage/spec.json) and the texture
    (Blockbench) tools/archmage_1102_model.js    builds it there, saves blockbench/archmage.bbmodel and exports its parts
    python tools/archmage_1102_model.py export   the exported parts and texture into the mod (client/armor/ArchmageParts.java)

Coordinates are the game's (y down, feet at 24, the front at -z, the right arm at -x).
"""
import base64
import json
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'build', 'archmage')
MAIN = os.path.join(ROOT, 'src', 'main')
SHEET = 'F:/Coisas Do Obsidian/Cofre1/Pasted image 20261229225831.png'
SIZE = 128
PIVOT = {'head': (0, 0, 0), 'body': (0, 0, 0), 'right_arm': (-5, 2, 0), 'left_arm': (5, 2, 0), 'right_leg': (-1.9, 12, 0), 'left_leg': (1.9, 12, 0)}

RAMPS = {'cloth': ['1c1024', '30102a', '4c1228', '661a30', '8a2036', 'a4282f', 'bc2e30', 'e24644'],
         'gold': ['8a4a1c', 'b46a20', 'd8942e', 'eab048', 'f6cc62', 'fde28a'],
         'brown': ['26121e', '3c1c28', '54282e', '6c3834', '88483a'], 'tan': ['5c2c22', '88481e', 'a8581e', 'c46e20', '8e4a3a']}
rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
parts = []
# 1.103.0: what stood up into the head at the neck lies lower (units down, units outward). Moved after it is painted: its colours stay its own.
LOWER = {'torso': (0.45, 0), 'scarf': (1.6, 0), 'capelet': (0.35, 0), 'sleeve': (0.45, 0), 'pad': (0.95, 0.35), 'pad_rim': (0.75, 0.3)}


def part(slot, bone, name, x, y, z, w, h, d, grow=0.0, mats=('cloth',), pivot=None, rot=(0, 0, 0), group=None, tone=3, twin=True):
    """A box from its corner in the model's space, turned (degrees) about a pivot; with its twin on the other side."""
    pivot = pivot or (x + w / 2, y + h / 2, z + d / 2)
    parts.append(dict(slot=slot, bone=bone, name=name, at=[x, y, z], size=[w, h, d], grow=grow, mats=mats, pivot=list(pivot), rot=list(rot), group=group, tone=tone))
    if twin:
        other = {'right_arm': 'left_arm', 'right_leg': 'left_leg'}.get(bone, bone)
        parts.append(dict(slot=slot, bone=other, name=name + '_left', at=[-x - w, y, z], size=[w, h, d], grow=grow, mats=mats, pivot=[-pivot[0], pivot[1], pivot[2]],
                          rot=[rot[0], -rot[1], -rot[2]], group=group, tone=tone))


def one(*a, **k):
    part(*a, twin=False, **k)


def slab(name, x0, y0, x1, y1, thick, z, d, mats, inward=1, grow=0.0, tone=3, **k):
    """A slab of the hood, its outer face along a line of the right side (from its upper end), as long as the line, rounded."""
    length = round(math.hypot(x1 - x0, y1 - y0))
    turned = math.degrees(math.atan2(-(x1 - x0), y1 - y0))              # the box's own y along the line
    part('HEAD', 'head', name, x0 if inward > 0 else x0 - thick, y0, z, thick, length, d, grow, mats, (x0, y0, 0), (0, 0, turned), tone=tone, **k)


def model():
    # ----- the hood: a pentagon drawn out from the front to the back; a gold border two deep at the front
    peak, eave, cheek, chin = (0.35, -11.55), (-4.95, -9.7), (-7.4, -2.6), (-3.9, -0.3)
    for name, a, b, tone in (('roof', peak, eave, 4), ('side', eave, cheek, 3), ('jaw', cheek, chin, 2)):
        slab(f'hood_{name}', *a, *b, 1, -3.6, 8, ('cloth',), tone=tone)
        slab(f'hood_{name}_trim', *a, *b, 1, -5.6, 2, ('gold',), grow=0.14 if name != 'side' else 0.12, tone=3)
        slab(f'hood_{name}_back', *a, *b, {'roof': 3, 'side': 4, 'jaw': 3}[name], 4.4, 1, ('cloth',), grow={'roof': 0.0, 'side': 0.03, 'jaw': -0.03}[name], tone=tone)
    one('HEAD', 'head', 'hood_back', -4, -9.6, 4.4, 8, 9, 1, 0.06, tone=4)
    part('HEAD', 'head', 'clasp', -4.9, -3.0, -6.1, 2, 3, 1, 0.05, ('gold',), tone=3)
    # ----- the chest
    one('CHEST', 'body', 'torso', -4, 0, -2, 8, 12, 4, 0.5, ('cloth', 'gold'), tone=3)
    one('CHEST', 'body', 'scarf', -4, -1.3, -4, 8, 2, 8, 0.45, ('cloth',), tone=5)
    one('CHEST', 'body', 'strap', -5, 3.55, -3.4, 10, 2, 1, 0.12, ('brown',), (0, 4.5, -3), (0, 0, -13), tone=2)
    one('CHEST', 'body', 'buckle', -2.75, 2.75, -4.0, 4, 3, 1, 0.1, ('gold', 'brown'), (-0.72, 4.25, -3.5), (0, 0, -14), tone=4)
    one('CHEST', 'body', 'sash_rim', -4, 6.0, -3.1, 8, 1, 1, 0.1, ('gold',), tone=4)
    one('CHEST', 'body', 'capelet', -5, 0.2, 2.6, 10, 2, 1, 0.1, ('cloth',), tone=3)
    one('CHEST', 'body', 'back_rim', -5, 2.1, 2.7, 10, 1, 1, 0.12, ('gold',), tone=3)
    one('CHEST', 'body', 'back_rim_low', -2, 3.1, 2.85, 4, 1, 1, 0.12, ('gold',), tone=4)
    # the cape: a middle breadth and a side one each way, opening towards the foot
    one('CHEST', 'body', 'cape_middle', -3, 3.0, 3.25, 6, 17, 1, 0.0, ('cloth', 'gold'), group='cape', tone=4)
    part('CHEST', 'body', 'cape_side', -5.3, 3.0, 3.2, 5, 16, 1, -0.06, ('cloth', 'gold'), (-5.3, 3.0, 3.7), (0, 0, 8.5), group='cape', tone=4)
    # ----- the arms
    part('CHEST', 'right_arm', 'sleeve', -8, -1, -2, 4, 7, 4, 0.36, ('brown', 'gold', 'cloth'), tone=1)
    part('CHEST', 'right_arm', 'pad', -8.9, -2.3, -3, 5, 3, 6, 0.12, ('cloth',), (-6.4, -0.8, 0), (0, 0, 17), tone=4)
    part('CHEST', 'right_arm', 'pad_rim', -9.25, 0.75, -3, 4, 1, 6, 0.16, ('gold',), (-7.2, 1.25, 0), (0, 0, 13), tone=4)
    part('CHEST', 'right_arm', 'band', -8.7, 4.7, -2.5, 4, 1, 5, 0.2, ('gold',), tone=3)
    part('CHEST', 'right_arm', 'cuff', -8, 5.8, -2, 4, 3, 4, 0.52, ('cloth',), tone=5)
    part('CHEST', 'right_arm', 'cuff_end', -8.4, 8.6, -2.5, 4, 1, 5, 0.24, ('cloth',), tone=4)
    # ----- the belt, the diamond and the tabard; the thighs and the knees
    one('LEGS', 'body', 'waist', -4, 9, -2, 8, 3, 4, 0.36, ('cloth', 'brown'), tone=2)
    one('LEGS', 'body', 'belt', -4, 9.9, -2, 8, 1, 4, 0.86, ('brown', 'gold'), tone=2)
    one('LEGS', 'body', 'diamond', -1.5, 9.4, -4.2, 3, 3, 1, 0.12, ('gold',), (0, 10.9, -3.7), (0, 0, 45), tone=3)
    one('LEGS', 'body', 'diamond_plate', -2, 9.4, -3.6, 4, 2, 1, 0.3, ('gold',), tone=2)
    one('LEGS', 'body', 'tabard', -2, 11.4, -3.5, 4, 5, 1, -0.2, ('cloth', 'gold'), group='tabard', tone=4)
    one('LEGS', 'body', 'tabard_point', -1.5, 14.75, -3.5, 3, 3, 1, -0.24, ('cloth',), (0, 16.25, -3), (0, 0, 45), group='tabard', tone=5)
    part('LEGS', 'body', 'tabard_edge', 0.0, 14.5, -3.5, 1, 4, 1, -0.12, ('gold',), (0, 18.5, -3), (0, 0, -45), group='tabard', tone=4)
    part('LEGS', 'right_leg', 'trouser', -3.9, 12, -2, 4, 9, 4, 0.3, ('cloth', 'gold'), tone=3)
    part('LEGS', 'right_leg', 'thigh', -3.9, 11.9, -2, 4, 3, 4, 0.72, ('gold', 'brown', 'tan'), tone=3)
    part('LEGS', 'right_leg', 'knee_strap', -3.9, 15.4, -2, 4, 1, 4, 0.56, ('brown',), tone=2)
    part('LEGS', 'right_leg', 'knee', -4.95, 16, -1.5, 1, 4, 3, 0.1, ('gold',), tone=4)
    # ----- the boots
    part('FEET', 'right_leg', 'boot', -3.9, 20, -2, 4, 4, 4, 0.44, ('brown', 'tan'), tone=3)
    part('FEET', 'right_leg', 'boot_cuff', -3.9, 19.5, -2, 4, 1, 4, 0.74, ('brown',), tone=3)
    part('FEET', 'right_leg', 'toe', -3.9, 22, -3.4, 4, 2, 1, 0.42, ('brown', 'tan'), tone=3)
    part('FEET', 'right_leg', 'boot_buckle', -2.5, 19.4, -3.2, 1, 2, 1, 0.06, ('tan',), tone=3)


# ------------------------------------------------------------------------------------------------------------------ the sheet

class Sheet:
    def __init__(self):
        img = Image.open(SHEET).convert('RGB')
        self.views = {n: np.asarray(img.crop((x0, 130, x1, 625)).resize(((x1 - x0) * 3, 495 * 3), Image.LANCZOS), float)
                      for n, (x0, x1) in {'front': (30, 295), 'side': (590, 765), 'back': (1052, 1315)}.items()}

    def at(self, view, across, y):
        """The colour round a point of a view (units from its middle line, and from the feet up): the median of half a texel."""
        middle = {'front': 397, 'side': 262, 'back': 394}[view]
        px, py = middle + across * 40.2, 1452 - (24 - y) * 40.2
        img = self.views[view]
        x0, y0 = int(px), int(py)
        if not (8 <= x0 < img.shape[1] - 8 and 8 <= y0 < img.shape[0] - 8):
            return None
        return np.median(img[y0 - 8:y0 + 9, x0 - 8:x0 + 9].reshape(-1, 3), axis=0)


def turned(p, q):
    """A point of the model after its part's turn about z (the others are too small to matter to a texel)."""
    a = math.radians(p['rot'][2])
    dx, dy = q[0] - p['pivot'][0], q[1] - p['pivot'][1]
    return p['pivot'][0] + dx * math.cos(a) - dy * math.sin(a), p['pivot'][1] + dx * math.sin(a) + dy * math.cos(a), q[2]


def paint(p, img, sheet):
    (u, v), (w, h, d) = p['uv'], p['size']
    (x, y, z), g = p['at'], p['grow']
    tones = [rgb(c) for m in p['mats'] for c in RAMPS[m]]
    main = [rgb(c) for c in RAMPS[p['mats'][0]]]
    span = lambda i, n, a: a - g + (i + 0.5) / n * (n + 2 * g)
    base = lambda t: main[max(0, min(len(main) - 1, t))]

    def texel(view, q, fallback, shift=0):
        if view:
            at = turned(p, q)
            c = sheet.at(view, {'front': at[0], 'back': -at[0], 'side': -at[2]}[view], at[1])
            if c is not None:
                near = min(tones, key=lambda t: sum((a - b) ** 2 for a, b in zip(t, c)))
                if sum((a - b) ** 2 for a, b in zip(near, c)) < 34 ** 2:
                    for m in p['mats']:
                        ramp = [rgb(t) for t in RAMPS[m]]
                        if near in ramp:
                            return ramp[max(0, min(len(ramp) - 1, ramp.index(near) + shift))]
        return fallback
    fold = lambda i, n: -1 if n > 3 and i % 3 == 2 else 0
    right = p['at'][0] + w / 2 < 0
    inner = p['bone'] in ('right_arm', 'left_arm', 'right_leg', 'left_leg')
    for j in range(h):
        yy = span(j, h, y)
        low = -1 if j >= h * 0.72 else 0
        for i in range(w):
            xx = span(i, w, x)
            t = p['tone'] + fold(i, w) + low
            img.putpixel((u + d + i, v + d + j), texel('front', (xx, yy, z), base(t)) + (255,))
            back = texel('back', (xx, yy, z + d), base(t - 1))
            img.putpixel((u + 2 * d + w + (w - 1 - i), v + d + j), back + (255,))
            if p['group'] == 'cape':                                    # its lining: the same breadths, a tone deeper
                img.putpixel((u + d + i, v + d + j), texel('back', (xx, yy, z), base(t - 1), -1) + (255,))
        if p['group'] == 'cape' and j == h - 1:                         # its golden hem
            for i in range(w):
                for column in (u + d + i, u + 2 * d + w + i):
                    img.putpixel((column, v + d + j), rgb(RAMPS['gold'][3 if i in (0, w - 1) else 4]) + (255,))
        for k in range(d):
            zz = span(k, d, z)
            t = p['tone'] - 1 + low
            outer = lambda left: 'side' if p['name'].startswith('hood') or (inner and right != left) else None
            img.putpixel((u + (d - 1 - k), v + d + j), texel(outer(False), (x, yy, zz), base(t)) + (255,))
            img.putpixel((u + d + w + k, v + d + j), texel(outer(True), (x + w, yy, zz), base(t)) + (255,))
    for k in range(d):
        for i in range(w):
            img.putpixel((u + d + i, v + (d - 1 - k)), base(p['tone'] + 1 + fold(k, d)) + (255,))
            img.putpixel((u + d + w + i, v + k), base(p['tone'] - 2) + (255,))


def plaid(img):
    """The hood's cloth, as the sheet's side view has it: broad checks, light along the crown, dark under the ears. (The slabs of the two sides
    show it on their outer faces; the inside is dark.)"""
    table = {'roof': ['65654', '54543', '54543', '65654', '65654'], 'side': ['65655', '54433', '43344', '43344', '32244', '21133', '21133', '21122'], 'jaw': ['32122', '32122', '21122', '21122']}
    cloth = [rgb(c) for c in RAMPS['cloth']]
    for p in parts:
        name = p['name'].replace('_left', '')
        if name not in ('hood_roof', 'hood_side', 'hood_jaw'):
            continue
        (u, v), (w, h, d) = p['uv'], p['size']
        left = p['name'].endswith('_left')
        rows = table[name.split('_')[1]]
        for j in range(h):
            for k in range(d):
                c = cloth[int(rows[min(j, len(rows) - 1)][min(4, k * 5 // d)])]
                inside = cloth[1 if (j + k) % 5 else 0]
                # k runs from the front (0) to the back
                img.putpixel((u + d - 1 - k, v + d + j), (inside if left else c) + (255,))
                img.putpixel((u + d + w + k, v + d + j), (c if left else inside) + (255,))


def pack():
    """Box UVs on the atlas, the tallest first, in shelves."""
    x = y = shelf = 0
    for p in sorted(parts, key=lambda p: (-(p['size'][1] + p['size'][2]), p['name'])):
        w, h, d = p['size']
        wide, high = 2 * (w + d), h + d
        if x + wide > SIZE:
            x, y, shelf = 0, y + shelf, 0
        p['uv'] = [x, y]
        x += wide
        shelf = max(shelf, high)
    assert y + shelf <= SIZE, y + shelf


def java():
    made = json.load(open(os.path.join(OUT, 'exported.json'), encoding='utf-8'))
    tex = os.path.join(MAIN, 'resources', 'assets', 'otherside', 'textures', 'models', 'armor', 'archmage.png')
    with open(tex, 'wb') as f:
        f.write(base64.b64decode(made['texture'].split(',', 1)[1]))
    num = lambda v: f'{round(v, 4):g}F' if '.' in f'{round(v, 4):g}' or 'e' in f'{round(v, 4):g}' else f'{round(v, 4):g}.0F'
    rows = []
    for p in made['parts']:
        bone = PIVOT[p['bone']]
        x, y, z = p['at']
        px, py, pz = p['pivot']
        rows.append(f'            new Part(EquipmentSlot.{p["slot"]}, "{p["bone"]}", {json.dumps(p["group"])}, "{p["name"]}", {p["uv"][0]}, {p["uv"][1]}, '
                    + ', '.join(num(v) for v in (x - px, y - py, z - pz, *p['size'], p['grow'], px - bone[0], py - bone[1], pz - bone[2], *(math.radians(r) for r in p['rot']))) + ')')
    text = '''package com.marco.otherside.client.armor;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;

/** 1.102.0: the boxes of the Archmage's attire. Written by tools/archmage_1102_model.py from blockbench/archmage.bbmodel: do not edit by hand. */
final class ArchmageParts {

    /** A box of a slot's mesh, on a bone of the wearer (or on a moving group of it), from its own pivot, which is from the bone's. */
    record Part(EquipmentSlot slot, String bone, String group, String name, int u, int v, float x, float y, float z, float w, float h, float d, float grow,
                float px, float py, float pz, float rx, float ry, float rz) {
    }

    static final List<Part> ALL = List.of(
''' + ',\n'.join(rows) + ''');

    private ArchmageParts() {
    }
}
'''
    with open(os.path.join(MAIN, 'java', 'com', 'marco', 'otherside', 'client', 'armor', 'ArchmageParts.java'), 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)
    print(len(rows), 'boxes')


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    if sys.argv[1:] == ['export']:
        java()
    else:
        model()
        pack()
        img = Image.new('RGBA', (SIZE, SIZE))
        sheet = Sheet()
        for p in parts:
            paint(p, img, sheet)
        plaid(img)
        img.save(os.path.join(OUT, 'archmage.png'))
        for p in parts:
            down, out = LOWER.get(p['name'].removesuffix('_left'), (0, 0))
            out = out if p['name'].endswith('_left') else -out
            for at in (p['at'], p['pivot']):
                at[0] += out
                at[1] += down
        json.dump({'size': SIZE, 'parts': parts}, open(os.path.join(OUT, 'spec.json'), 'w', encoding='utf-8'))
        print(len(parts), 'boxes')
