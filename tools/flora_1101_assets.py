"""1.101.0: the plants of flora/Flora.java: the low grass, the banana plant and the pineapple. Textures, models (the crown of the banana
plant is a mesh, .obj), block states, loot, tags, composting, where they grow, and their texts. The items' icons: items_199_sprites.py.

    python tools/flora_1101_assets.py            (from the root of the repository)
"""
import json
import math
import os
import re

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'otherside')
D = os.path.join(RES, 'data', 'otherside')


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(data if isinstance(data, str) else json.dumps(data, indent=2, ensure_ascii=False) + '\n')


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def save(img, name):
    path = os.path.join(A, 'textures', 'block', name + '.png')
    img.save(path)


# ----------------------------------------------------------------------------------------------------------------- textures

GREY = ['5c5c5c', '767676', '919191', 'adadad', 'c6c6c6']      # tinted by the biome


def blades(name, plan, ramp, w=16, h=16):
    """Each blade: its foot (x), how high, how far its tip leans and where the light starts on it."""
    img = Image.new('RGBA', (w, h))
    for x, high, lean, tone in plan:
        for i in range(high):
            t = i / max(1, high - 1)
            px = round(x + lean * t * t)
            if 0 <= px < w:
                img.putpixel((px, h - 1 - i), rgb(ramp[min(len(ramp) - 1, tone + round(t * 2.4))]))
                if i < high * 0.35 and high > 6 and px + 1 < w:       # a broad foot, in its own shadow
                    img.putpixel((px + 1, h - 1 - i), rgb(ramp[max(0, tone - 1)]))
    save(img, name)


def grass():
    blades('low_grass', [(1, 3, -1, 1), (3, 5, 1, 1), (5, 3, -1, 0), (6, 4, 0, 2), (8, 5, -1, 1), (9, 3, 1, 0), (11, 5, 1, 2), (12, 3, 0, 0), (14, 4, 1, 1)], GREY)
    blades('low_grass_1', [(0, 4, 0, 1), (2, 3, 1, 0), (4, 4, -1, 2), (6, 5, 1, 1), (7, 2, 0, 0), (9, 4, 1, 1), (10, 3, -1, 0), (13, 5, -1, 2), (15, 3, 0, 1)], GREY)
    blades('low_grass_2', [(1, 4, 1, 2), (4, 3, 0, 0), (5, 5, 1, 1), (8, 3, -1, 1), (10, 4, 1, 1), (11, 2, 0, 0), (14, 4, -1, 2)], GREY)


LEAF = ['14402c', '1f5c30', '2f7c34', '48a03a', '74c24a', 'a8dc6a', 'd6ee9a']


def leaf():
    """Two leaves, one above the other, their foot at the left: a pale rib, veins that run from it to the edge, torn along them."""
    img = Image.new('RGBA', (32, 32))
    torn = {0: {7: 2, 8: 1, 14: 4, 15: 2, 21: 3, 22: 5, 27: 2}, 1: {5: 2, 11: 3, 12: 1, 18: 5, 19: 2, 25: 3}}
    torn2 = {0: {10: 3, 11: 1, 17: 4, 24: 3, 25: 1}, 1: {8: 2, 9: 1, 15: 4, 16: 2, 22: 4, 28: 1}}
    for k in range(2):
        for x in range(32):
            t = x / 31
            half = 0 if x < 2 else min(7.0, 2.6 + 6.4 * math.sin(math.pi * min(1.0, 0.12 + t * 0.92)) ** 0.75) if t < 0.97 else 1.5
            for side in (-1, 1):
                cut = (torn if side < 0 else torn2)[k].get(x, 0)
                for i in range(8):
                    if i > half - cut or i > 7:
                        continue
                    y = k * 16 + (7 - i if side < 0 else 8 + i)
                    vein = (x - i) % 4
                    tone = (4 if side < 0 else 3) - (1 if vein == 0 else 0) + (1 if vein == 2 and side < 0 and i > 1 else 0) - (1 if i >= half - 1.2 else 0)
                    if i == 0:
                        tone = 6 if side < 0 else 5
                    img.putpixel((x, y), rgb(LEAF[max(1, min(6, tone))]))
        for x in range(4):                                             # the stalk
            img.putpixel((x, k * 16 + 7), rgb(LEAF[5]))
            img.putpixel((x, k * 16 + 8), rgb(LEAF[3]))
    save(img, 'banana_leaf')


def stem():
    """Leaf stalks one round another: broad bands that run up, their edges in shadow, dry and brown here and there."""
    ramp = ['3c3a24', '5c6a2c', '7f9438', 'a3b848', 'c4d066', 'e2e294']
    dry = ['4a2c1c', '6e4428', '94623a', 'b88a56']
    img = Image.new('RGBA', (16, 16))
    edge = [0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 15, 15, 15, 15, 0, 0]          # how a seam wanders
    for y in range(16):
        for x in range(16):
            u = (x + (edge[y] if edge[y] < 8 else -1)) % 8
            tone = [0, 2, 4, 5, 4, 3, 3, 1][u]
            c = ramp[tone]
            if (u in (1, 2, 3) and 4 <= y <= 8 and x < 8) or (u in (4, 5, 6) and (y >= 13 or y <= 1) and x >= 8):
                c = dry[min(3, [0, 1, 2, 3, 2, 1, 1, 0][u])]
            img.putpixel((x, y), rgb(c))
    save(img, 'banana_stem')
    top = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            top.putpixel((x, y), rgb(ramp[[5, 3, 4, 1, 3, 1, 0, 0][int(r)]]))
    save(top, 'banana_stem_top')


def bunch():
    """Swatches: 0..2 the bananas small, green and ripe (3 texels by 6 each: the side in the light, its neighbour in the shade, the ends), the
    stalk, the flower."""
    img = Image.new('RGBA', (16, 16))
    sets = [['274a24', '3c7430', '5c9c38', '88c04c'], ['2c5a24', '4a8a2c', '78b434', 'aed654'], ['8a4a14', 'd08a18', 'f4c024', 'ffe860']]
    rows = ["3 2 1", "3 3 2", "3 3 2", "3 2 2", "2 2 1", "1 1 0"]
    for k, ramp in enumerate(sets):
        for y, row in enumerate(rows):
            for x, tone in enumerate(row.split()):
                img.putpixel((k * 4 + x, y), rgb(ramp[int(tone)]))
        for y in range(3):
            for x in range(3):
                img.putpixel((k * 4 + x, 7 + y), rgb(ramp[2 if (x, y) != (1, 1) else 0]))
    for y in range(16):                                                 # the stalk
        for x in range(2):
            img.putpixel((12 + x, y), rgb(['7f9438', '5c6a2c'][x] if y % 5 else '3c3a24'))
    fl = ['2c0c30', '541a4c', '862c5e', 'b84a72', 'e08a8c']
    for y in range(5):                                                  # the flower: petals shut one over another
        for x in range(8):
            u = (x + (y // 2)) % 4
            img.putpixel((x, 11 + y), rgb(fl[[3, 4, 2, 1][u] if y < 4 else 1]))
    save(img, 'banana_bunch')


def sapling():
    img = Image.new('RGBA', (16, 16))
    art = """
        ................
        .......4........
        ......455.......
        ......4553......
        .4....4543..5...
        .554..354..5543.
        ..4543.54.4543..
        ...3443543432...
        ....23454321....
        ......3442......
        .......43.......
        .......cb.......
        .......cb.......
        ......acb.......
        ......acba......
        ......accb......"""
    pal = {str(i): LEAF[i] for i in range(7)} | {'a': '5c6a2c', 'b': '7f9438', 'c': 'c4d066'}
    for y, row in enumerate(art.split()):
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), rgb(pal[ch]))
    save(img, 'banana_sapling')


def pineapple():
    ramp = ['12342c', '1f5238', '34784a', '56a058', '86c470', 'c0e498']
    blades('pineapple_leaves_0', [(4, 5, -2, 1), (6, 7, -1, 1), (7, 8, 0, 2), (9, 7, 1, 1), (11, 5, 2, 1)], ramp)
    blades('pineapple_leaves_1', [(3, 7, -3, 1), (5, 9, -3, 2), (6, 11, -1, 1), (8, 12, 0, 2), (9, 10, 2, 1), (11, 9, 3, 2), (12, 7, 3, 1)], ramp)
    fruit = {'green': ['24502c', '3a7834', '68a040', '9cc45a'], 'ripe': ['8a3c18', 'c8701c', 'eca428', 'ffdc58']}
    img = Image.new('RGBA', (16, 16))
    for k, r in enumerate(fruit.values()):
        # eyes in rows, each other row half an eye over: light at their upper left, a dark cross between them
        for y in range(8):
            for x in range(6):
                u, v = (x + (y // 2 % 2) * 1) % 3, y % 2
                tone = [[3, 2, 0], [2, 1, 0]][v][u]
                img.putpixel((k * 8 + x, y), rgb(r[tone]))
        for y in range(6):
            for x in range(6):
                img.putpixel((k * 8 + x, 9 + y), rgb(r[2 if (x + y) % 3 else 1]))
    save(img, 'pineapple_fruit')
    crown = Image.new('RGBA', (16, 16))
    for x, high, lean, tone in [(3, 3, -2, 1), (5, 5, -2, 2), (7, 7, 0, 2), (8, 6, 0, 1), (10, 5, 2, 2), (12, 3, 2, 1), (6, 4, -1, 0), (9, 4, 1, 0)]:
        for i in range(high):
            t = i / (high - 1)
            crown.putpixel((round(x + lean * t * t), 15 - i), rgb(ramp[min(5, tone + round(t * 2.4))]))
    save(crown, 'pineapple_crown')


# ------------------------------------------------------------------------------------------------------------------- models

def crown_mesh():
    """Leaves that rise from the stem, bend over and hang, each folded a little along its rib: quads of the leaf's texture, both sides."""
    out = ['mtllib banana_crown.mtl', 'o crown', 'usemtl leaf']
    count = 0
    vt = 0

    def quad(p, uv):
        nonlocal count, vt
        for a in p:
            out.append('v %.4f %.4f %.4f' % tuple(a))
        for a in uv:
            out.append('vt %.5f %.5f' % tuple(a))
        i = count
        out.append('f %d/%d %d/%d %d/%d %d/%d' % (i + 1, vt + 1, i + 2, vt + 2, i + 3, vt + 3, i + 4, vt + 4))
        out.append('f %d/%d %d/%d %d/%d %d/%d' % (i + 4, vt + 4, i + 3, vt + 3, i + 2, vt + 2, i + 1, vt + 1))
        count += 4
        vt += 4
    #        turned, length, how steep it starts (degrees), how much it bends over its length, how high it starts
    leaves = [(8, 1.95, 52, 118, 0.30), (52, 1.75, 40, 100, 0.22), (95, 2.0, 55, 120, 0.32), (141, 1.8, 38, 95, 0.20), (186, 1.95, 50, 115, 0.30),
              (230, 1.7, 42, 105, 0.22), (274, 2.0, 54, 122, 0.32), (320, 1.8, 40, 98, 0.20), (30, 1.35, 78, 62, 0.42), (165, 1.3, 80, 58, 0.42), (285, 1.25, 84, 40, 0.44)]
    parts = 6
    for n, (turn, length, steep, bend, high) in enumerate(leaves):
        length *= 1.22                                                  # as great as they are in life
        a = math.radians(turn)
        out_way = (math.cos(a), math.sin(a))
        side = (-math.sin(a), math.cos(a))
        r, y = 0.04, high
        rib = [(r, y, math.radians(steep))]
        for i in range(parts):
            ang = math.radians(steep - bend * ((i + 0.5) / parts) ** 1.15)
            r += math.cos(ang) * length / parts
            y += math.sin(ang) * length / parts
            rib.append((r, y, ang))
        half = 0.52 if n < 8 else 0.4
        row = n % 2
        for i in range(parts):
            for s in (-1, 1):
                pts = []
                for j, k in ((i, 0), (i + 1, 0), (i + 1, 1), (i, 1)):
                    rr, yy, ang = rib[j]
                    # the halves hang from the rib (a fold), more towards the tip
                    drop = 0.10 + 0.10 * j / parts
                    pts.append((0.5 + out_way[0] * rr + side[0] * half * k * s, yy - drop * k, 0.5 + out_way[1] * rr + side[1] * half * k * s))
                u0, u1 = i / parts, (i + 1) / parts
                mid = (row * 16 + 8) / 32
                edge = (row * 16 + (0 if s < 0 else 16)) / 32
                quad(pts, [(u0, mid), (u1, mid), (u1, edge), (u0, edge)])
    write(os.path.join(A, 'models', 'block', 'banana_crown.obj'), '\n'.join(out) + '\n')
    write(os.path.join(A, 'models', 'block', 'banana_crown.mtl'), 'newmtl leaf\nmap_Kd #leaf\n')
    write(os.path.join(A, 'models', 'block', 'banana_crown.json'), {
        'loader': 'neoforge:obj', 'model': 'otherside:models/block/banana_crown.obj', 'automatic_culling': False, 'shade_quads': True, 'flip_v': False,
        'render_type': 'minecraft:cutout', 'ambientocclusion': False,
        'textures': {'leaf': 'otherside:block/banana_leaf', 'particle': 'otherside:block/banana_leaf'}})


def faces(uv, ends, tex='#t'):
    f = {s: {'uv': uv, 'texture': tex} for s in ('north', 'south', 'west', 'east')}
    f |= {s: {'uv': ends, 'texture': tex} for s in ('up', 'down')}
    return f


def el(lo, hi, f, rot=None):
    e = {'from': lo, 'to': hi, 'faces': f}
    if rot:
        e['rotation'] = {'origin': rot[0], 'axis': rot[1], 'angle': rot[2]}
    return e


def bunches():
    stalk = faces([12, 0, 14, 12], [12, 0, 14, 2])
    for age in range(4):
        parts = [el([7, 13, -4], [9, 15, 9], faces([12, 0, 14, 12], [12, 0, 14, 12])), el([7.2, 2 if age else 6, 7.2], [8.8, 13, 8.8], stalk)]
        if age:
            k = age - 1
            uv, ends = [k * 4, 0, k * 4 + 3, 6], [k * 4, 7, k * 4 + 3, 10]
            w, t, r = (1.4, 3.0, 1.5) if age == 1 else (2.0, 4.6, 2.2)
            for n, y in enumerate((9.6, 6.0, 2.6)):
                rr = r - n * 0.25
                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
                    d = rr if dx == 0 or dz == 0 else rr * 0.9
                    x, z = 8 + dx * d, 8 + dz * d
                    yy = y + (0.5 if dx and dz else 0)
                    # those at the sides lean out at their tips (they point up)
                    rot = ([x, yy, z], 'x' if dz else 'z', 22.5 * (dz if dz else -dx)) if not (dx and dz) else None
                    parts.append(el([x - w / 2, yy, z - w / 2], [x + w / 2, yy + t, z + w / 2], faces(uv, ends), rot))
        low = 2 if age else 6
        big = 1.0 if age else 1.5
        parts.append(el([8 - big, low - 4, 8 - big], [8 + big, low + 0.2, 8 + big], faces([0, 11, 4, 16], [0, 11, 3, 14])))
        for p in parts:
            for key in ('from', 'to'):
                p[key] = [round(v, 3) for v in p[key]]
            if 'rotation' in p:
                p['rotation']['origin'] = [round(v, 3) for v in p['rotation']['origin']]
        write(os.path.join(A, 'models', 'block', f'banana_bunch_{age}.json'), {
            'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': {'t': 'otherside:block/banana_bunch', 'particle': 'otherside:block/banana_bunch'}, 'elements': parts})
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    write(os.path.join(A, 'blockstates', 'banana_bunch.json'), {'variants': {
        f'age={age},facing={side}': {'model': f'otherside:block/banana_bunch_{age}'} | ({'y': y} if y else {}) for age in range(4) for side, y in turn.items()}})


def pineapples():
    def plane(axis, lean, tex, low, high, out):
        """An upright sheet of leaves across the plant, leaning out at its top."""
        full = {'uv': [0, 0, 16, 16], 'texture': tex}
        if axis == 'x':
            z = 8 + out
            return el([0, low, z], [16, high, z], {'north': full, 'south': full}, ([8, low, z], 'x', lean))
        x = 8 + out
        return el([x, low, 0], [x, high, 16], {'west': full, 'east': full}, ([x, low, 8], 'z', -lean))
    for age in range(4):
        tex = '#small' if age == 0 else '#leaves'
        parts = []
        for ang in (45, -45):
            full = {'uv': [0, 0, 16, 16], 'texture': tex}
            parts.append(el([0.8, 0, 8], [15.2, 16, 8], {'north': full, 'south': full}, ([8, 8, 8], 'y', ang)))
        if age:
            for axis in 'xz':
                for s in (-1, 1):
                    parts.append(plane(axis, 45.0 * s, tex, 0, 16, s * 0.5))
        if age >= 2:
            k = age - 2
            w, low, t = (2.5, 5, 6) if age == 2 else (3, 4, 8)
            u = k * 8
            parts.append(el([8 - w, low, 8 - w], [8 + w, low + t, 8 + w], faces([u, 0, u + 6, 8], [u, 9, u + 6, 15], '#fruit')))
            size = 5 if age == 2 else 7
            for ang in (45, -45):
                full = {'uv': [0, 2, 16, 16], 'texture': '#crown'}
                parts.append(el([8 - size, low + t, 8], [8 + size, low + t + size * 1.6, 8], {'north': full, 'south': full}, ([8, 8, 8], 'y', ang)))
        write(os.path.join(A, 'models', 'block', f'pineapple_plant_{age}.json'), {
            'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': {'small': 'otherside:block/pineapple_leaves_0', 'leaves': 'otherside:block/pineapple_leaves_1', 'fruit': 'otherside:block/pineapple_fruit',
                         'crown': 'otherside:block/pineapple_crown', 'particle': 'otherside:block/pineapple_leaves_1'}, 'elements': parts})
    write(os.path.join(A, 'blockstates', 'pineapple_plant.json'), {'variants': {
        f'age={age}': [{'model': f'otherside:block/pineapple_plant_{age}'}, {'model': f'otherside:block/pineapple_plant_{age}', 'y': 90}] for age in range(4)}})


def models():
    crown_mesh()
    bunches()
    pineapples()
    m = lambda name, data: write(os.path.join(A, 'models', *name.split('/')) + '.json', data)
    for n in ('', '_1', '_2'):
        m('block/low_grass' + n, {'parent': 'minecraft:block/tinted_cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': 'otherside:block/low_grass' + n}})
    write(os.path.join(A, 'blockstates', 'low_grass.json'), {'variants': {'': [{'model': 'otherside:block/low_grass' + n} for n in ('', '_1', '_2')]}})
    m('item/low_grass', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:block/low_grass'}})
    m('block/banana_stem', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'t': 'otherside:block/banana_stem', 'top': 'otherside:block/banana_stem_top', 'particle': 'otherside:block/banana_stem'},
      'elements': [{'from': [4, 0, 4], 'to': [12, 16, 12], 'faces': {
          **{s: {'uv': [0, 0, 8, 16] if s in ('north', 'south') else [8, 0, 16, 16], 'texture': '#t'} for s in ('north', 'south', 'west', 'east')},
          'up': {'uv': [4, 4, 12, 12], 'texture': '#top', 'cullface': 'up'}, 'down': {'uv': [4, 4, 12, 12], 'texture': '#top', 'cullface': 'down'}}}]})
    write(os.path.join(A, 'blockstates', 'banana_stem.json'), {'variants': {'': [{'model': 'otherside:block/banana_stem', 'y': y} for y in (0, 90, 180, 270)]}})
    m('item/banana_stem', {'parent': 'otherside:block/banana_stem'})
    write(os.path.join(A, 'blockstates', 'banana_crown.json'), {'variants': {'': [{'model': 'otherside:block/banana_crown', 'y': y} for y in (0, 90, 180, 270)]}})
    m('block/banana_sapling', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': 'otherside:block/banana_sapling'}})
    write(os.path.join(A, 'blockstates', 'banana_sapling.json'), {'variants': {'': {'model': 'otherside:block/banana_sapling'}}})
    m('item/banana_sapling', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:block/banana_sapling'}})
    for n in ('banana', 'pineapple'):
        m('item/' + n, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/' + n}})


# --------------------------------------------------------------------------------------------------------------------- data

SURVIVES = [{'condition': 'minecraft:survives_explosion'}]


def pool(item, lo=1, hi=1, conditions=None, functions=None):
    e = {'type': 'minecraft:item', 'name': item}
    fs = ([{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}] if hi > 1 else []) + (functions or [])
    if fs:
        e['functions'] = fs
    return {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [e]} | ({'conditions': conditions} if conditions else {})


def table(block, *pools):
    write(os.path.join(D, 'loot_table', 'blocks', block + '.json'), {'type': 'minecraft:block', 'pools': list(pools), 'random_sequence': 'otherside:blocks/' + block})


def age_is(block, age):
    return {'condition': 'minecraft:block_state_property', 'block': 'otherside:' + block, 'properties': {'age': str(age)}}


def data():
    shears = {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}
    table('low_grass', {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': 'otherside:low_grass', 'conditions': [shears]},
        {'type': 'minecraft:item', 'name': 'minecraft:wheat_seeds', 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.06}], 'functions': [{'function': 'minecraft:explosion_decay'}]}]}]})
    table('banana_stem', pool('otherside:banana_stem', conditions=SURVIVES))
    table('banana_crown', pool('otherside:banana_sapling', conditions=SURVIVES), pool('otherside:banana_sapling', conditions=[{'condition': 'minecraft:random_chance', 'chance': 0.35}]))
    table('banana_bunch', pool('otherside:banana', 3, 5, [age_is('banana_bunch', 3)]))
    table('banana_sapling', pool('otherside:banana_sapling', conditions=SURVIVES))
    # what was planted comes back; ripe, one or two more
    table('pineapple_plant', pool('otherside:pineapple', conditions=SURVIVES), pool('otherside:pineapple', 1, 2, [age_is('pineapple_plant', 3)]))

    # where they grow
    W = os.path.join(D, 'worldgen')
    write(os.path.join(W, 'configured_feature', 'banana_grove.json'), {'type': 'otherside:banana_grove', 'config': {}})
    patch = lambda to, tries, spread: {'type': 'minecraft:random_patch', 'config': {'tries': tries, 'xz_spread': spread, 'y_spread': 2, 'feature': {
        'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': to}},
        'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
            {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}, {'type': 'minecraft:would_survive', 'state': to.get('state') or to['entries'][0]['data']}]}}]}}}
    write(os.path.join(W, 'configured_feature', 'low_grass.json'), patch({'type': 'minecraft:simple_state_provider', 'state': {'Name': 'otherside:low_grass'}}, 64, 7))
    write(os.path.join(W, 'configured_feature', 'pineapple_patch.json'), patch({'type': 'minecraft:weighted_state_provider', 'entries': [
        {'data': {'Name': 'otherside:pineapple_plant', 'Properties': {'age': str(a)}}, 'weight': w} for a, w in ((3, 5), (2, 3), (1, 3))]}, 10, 3))
    here = [{'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'}]
    land = [{'type': 'minecraft:in_square'}, {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}]
    placed = lambda name, feature, first, rest: write(os.path.join(W, 'placed_feature', name + '.json'), {'feature': 'otherside:' + feature, 'placement': first + rest})
    rare = lambda n: [{'type': 'minecraft:rarity_filter', 'chance': n}]
    placed('low_grass', 'low_grass', [{'type': 'minecraft:count', 'count': 5}], here)
    placed('banana_grove_jungle', 'banana_grove', rare(3), land)
    placed('banana_grove_rare', 'banana_grove', rare(18), land)
    placed('pineapple_jungle', 'pineapple_patch', rare(5), here)
    placed('pineapple_rare', 'pineapple_patch', rare(24), here)
    grow = lambda name, tag, *features: write(os.path.join(D, 'neoforge', 'biome_modifier', name + '.json'), {
        'type': 'neoforge:add_features', 'biomes': '#otherside:' + tag, 'features': ['otherside:' + f for f in features], 'step': 'vegetal_decoration'})
    grow('low_grass', 'has_low_grass', 'low_grass')
    grow('fruit_jungle', 'has_much_fruit', 'banana_grove_jungle', 'pineapple_jungle')
    grow('fruit_warm', 'has_some_fruit', 'banana_grove_rare', 'pineapple_rare')
    tag = lambda path, *values: write(os.path.join(D, 'tags', *path.split('/')) + '.json', {'replace': False, 'values': list(values)})
    tag('worldgen/biome/has_low_grass', '#minecraft:is_forest', '#minecraft:is_jungle', '#minecraft:is_taiga', '#minecraft:is_savanna', '#minecraft:is_hill', 'minecraft:plains',
        'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:cherry_grove', 'minecraft:swamp', 'minecraft:river', 'otherside:violet_birch_forest')
    tag('worldgen/biome/has_much_fruit', '#minecraft:is_jungle')
    tag('worldgen/biome/has_some_fruit', '#minecraft:is_savanna', 'minecraft:beach', 'minecraft:swamp', 'minecraft:mangrove_swamp')

    # the game's own tags
    M = os.path.join(RES, 'data', 'minecraft', 'tags')

    def join(path, *values):
        file = os.path.join(M, *path.split('/')) + '.json'
        now = json.load(open(file, encoding='utf-8')) if os.path.exists(file) else {'replace': False, 'values': []}
        now['values'] += [v for v in values if v not in now['values']]
        write(file, now)
    join('block/replaceable_by_trees', 'otherside:low_grass')
    join('block/replaceable', 'otherside:low_grass')
    join('block/enchantment_power_transmitter', 'otherside:low_grass')
    join('block/sword_efficient', 'otherside:low_grass', 'otherside:banana_crown', 'otherside:banana_bunch', 'otherside:pineapple_plant')
    join('block/mineable/axe', 'otherside:banana_stem')
    join('block/mineable/hoe', 'otherside:banana_crown')
    join('block/bee_growables', 'otherside:banana_bunch', 'otherside:pineapple_plant')
    join('item/chicken_food', 'otherside:banana')
    join('item/parrot_food', 'otherside:banana')
    write(os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json'), {'values': {
        'otherside:low_grass': {'chance': 0.3}, 'otherside:banana': {'chance': 0.65}, 'otherside:pineapple': {'chance': 0.65},
        'otherside:banana_sapling': {'chance': 0.3}, 'otherside:banana_stem': {'chance': 0.5}}})


TEXTS = {
    'block.otherside.low_grass': ('Grama Rasteira', 'Low Grass'),
    'block.otherside.banana_stem': ('Tronco de Bananeira', 'Banana Stem'),
    'block.otherside.banana_crown': ('Folhas de Bananeira', 'Banana Leaves'),
    'block.otherside.banana_bunch': ('Cacho de Bananas', 'Bunch of Bananas'),
    'block.otherside.banana_sapling': ('Muda de Bananeira', 'Banana Sapling'),
    'block.otherside.pineapple_plant': ('Pé de Abacaxi', 'Pineapple Plant'),
    'item.otherside.banana': ('Banana', 'Banana'),
    'item.otherside.pineapple': ('Abacaxi', 'Pineapple'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        s = open(path, encoding='utf-8', newline='').read()
        nl = '\r\n' if '\r\n' in s else '\n'
        for key, both in TEXTS.items():
            line = f'  {json.dumps(key)}: {json.dumps(both[i], ensure_ascii=False)}'
            if f'"{key}"' in s:
                s = re.sub(r'  "' + re.escape(key) + r'": ".*?"(?=,?\r?\n)', lambda m: line, s)
            else:
                s = re.sub(r'"\r?\n\}\s*$', lambda m: '",' + nl + line + nl + '}' + nl, s)
        json.loads(s)
        open(path, 'w', encoding='utf-8', newline='').write(s)


if __name__ == '__main__':
    grass()
    leaf()
    stem()
    bunch()
    sapling()
    pineapple()
    models()
    data()
    texts()
    print('done')
    # 1.104.0: the banana plant is another, and it and the pineapple are of the jungles alone: what was written above for them goes again
    import runpy
    runpy.run_path(os.path.join(ROOT, 'tools', 'grove_1104_assets.py'), run_name='__main__')
