"""1.95.0: what the scripts that work out a creature's boxes and paint its skin share (ice_monster_195_model.py,
dragon_195_model.py). A box is painted texel by texel: its painter gets the place of the texel in the model and the side it is
on, and gives a colour (#rrggbb, or #rrggbbaa; None: clear). mob_model.js builds the result in Blockbench.

Blockbench space: the front is -z, up is +y, the soles at y = 0. The creature's left (+x) is "E", its right "D"."""
import json
import math
import os

from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))


def h(*k):
    """A steady number in [0, 1) for a cell."""
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


def smooth(a, b, seed):
    i, j = math.floor(a), math.floor(b)
    u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    top = h(i, j, seed) * (1 - u) + h(i + 1, j, seed) * u
    low = h(i, j + 1, seed) * (1 - u) + h(i + 1, j + 1, seed) * u
    return top * (1 - v) + low * v


def pick(ramp, at):
    return ramp[max(0, min(len(ramp) - 1, math.floor(at + 0.5)))]


def flat(x, y, z, n):
    """The two ways across a side, for a pattern on it."""
    return (x, y) if n in ('north', 'south') else (z, y) if n in ('east', 'west') else (x, z)


def box(name, group, lo, hi, paint, inflate=0.0, rotation=None, pivot=None):
    return {'name': name, 'group': group, 'from': list(lo), 'to': list(hi), 'paint': paint, 'inflate': inflate,
            'rotation': rotation or [0, 0, 0], 'origin': pivot or [(lo[i] + hi[i]) / 2 for i in range(3)]}


def rod(name, group, a, b, w, d, paint, inflate=0.0, over=0.0):
    """1.101.0: a box from the point {a} to {b}, {w} across (x) and {d} deep (z) before it is turned; its length is rounded to whole texels.
    {over}: how much longer than the way, shared by both ends."""
    way = [b[i] - a[i] for i in range(3)]
    far = math.sqrt(sum(v * v for v in way))
    long = max(1, round(far + over))
    mid = [(a[i] + b[i]) / 2 for i in range(3)]
    turn = [math.degrees(math.asin(way[2] / far)), 0, math.degrees(math.atan2(-way[0], way[1]))]
    return box(name, group, [mid[0] - w / 2, mid[1] - long / 2, mid[2] - d / 2], [mid[0] + w / 2, mid[1] + long / 2, mid[2] + d / 2], paint, inflate,
               [round(v, 3) for v in turn], mid)


def pack(items, width):
    x = y = shelf = 0
    for b in sorted(items, key=lambda b: (-(b['size'][1] + b['size'][2]), -b['size'][0])):
        w, t, d = b['size']
        bw, bh = 2 * (w + d), t + d
        if x + bw > width:
            x, y, shelf = 0, y + shelf, 0
        b['uv'] = [x, y]
        x, shelf = x + bw, max(shelf, bh)
    return y + shelf


def draw(img, b, paint):
    w, t, d = b['size']
    u, v = b['uv']
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']

    def put(px, py, c):
        if c is not None:
            img.putpixel((px, py), tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (int(c[7:9] or 'ff', 16),))
    p = lambda x, y, z, n: paint(b, x, y, z, n)
    for i in range(w):
        for k in range(d):
            put(u + d + i, v + k, p(x1 - i - 0.5, y1, z1 - k - 0.5, 'up'))
            put(u + d + w + i, v + k, p(x1 - i - 0.5, y0, z1 - k - 0.5, 'down'))
        for j in range(t):
            put(u + d + i, v + d + j, p(x1 - i - 0.5, y1 - j - 0.5, z0, 'north'))
            put(u + 2 * d + w + i, v + d + j, p(x0 + i + 0.5, y1 - j - 0.5, z1, 'south'))
    for k in range(d):
        for j in range(t):
            put(u + k, v + d + j, p(x1, y1 - j - 0.5, z1 - k - 0.5, 'east'))
            put(u + d + w + k, v + d + j, p(x0, y1 - j - 0.5, z0 + k + 0.5, 'west'))


def write(name, title, groups, items, width, skins):
    """{skins}: name of the file -> what paints a texel: f(box, x, y, z, side)."""
    out = os.path.join(ROOT, 'build', name)
    os.makedirs(out, exist_ok=True)
    for b in items:
        b['size'] = [round(b['to'][i] - b['from'][i]) for i in range(3)]
    height = pack(items, width)
    height = next(s for s in (32, 64, 128, 256, 512) if s >= height)
    for skin, paint in skins.items():
        img = Image.new('RGBA', (width, height), (0, 0, 0, 0))
        for b in items:
            draw(img, b, paint)
        img.save(os.path.join(out, skin + '.png'))
    boxes = [{k: v for k, v in b.items() if k not in ('paint', 'part')} for b in items]
    with open(os.path.join(out, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'name': name, 'title': title, 'skins': list(skins), 'texture': [width, height], 'groups': groups, 'boxes': boxes}, f, indent=1)
    print(name, len(items), 'boxes, texture', width, 'x', height)
