"""1.106.0: the Mystic Cauldron: a round pot of violet iron on four claws, a collar and bands of gold, a gem on each side of its rim and runes
round its belly that wake when there is sap in it. Writes its texture and its models (empty, full, brewing).

    python tools/cauldron_1106_model.py            (from the root of the repository)
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, write  # noqa: E402

TAN = math.tan(math.radians(22.5))
SHEET = 64


def c(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


IRON = [c(h) for h in ('140c20', '22143a', '332052', '47306e', '61488c', '8a72b4')]
GOLD = [c(h) for h in ('4a2410', '7c4314', 'b87020', 'e2a032', 'f8ce5c', 'fff2b0')]
GEM = [c(h) for h in ('3a1466', '6a2cc0', '9a54f0', 'c894ff', 'f4e0ff')]
DARK = [c(h) for h in ('0c0714', '140c20', '1c1230', '26183e')]

img = Image.new('RGBA', (SHEET, SHEET), (0, 0, 0, 0))
AT = {}


def put(name, x, y, rows, ramp):
    """A patch of the sheet: each figure a step of {@code ramp}."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != ' ':
                img.putpixel((x + i, y + j), ramp[int(ch)])
    AT[name] = (x, y, len(rows[0]), len(rows))


# the belly: hammered iron, light from above, a dent here and there; four of them, so that no two neighbours are alike
put('belly0', 0, 0, ['344443', '334433', '332333', '223332', '122321', '111221'], IRON)
put('belly1', 6, 0, ['344433', '444333', '343322', '332232', '223211', '112111'], IRON)
put('belly2', 12, 0, ['334443', '233444', '323343', '222332', '232221', '112211'], IRON)
put('belly3', 18, 0, ['344443', '334343', '333322', '322233', '222322', '111211'], IRON)
put('low', 24, 0, ['12221', '01210', '00110'], IRON)
put('neck', 30, 0, ['111111', '223322'], IRON)
put('under', 36, 0, ['0110', '1111', '1121', '0110'], IRON)
put('ledge', 40, 0, ['455554', '344443'], IRON)
# the gold
put('rim', 0, 8, ['344543', '232232'], GOLD)
put('rimtop', 8, 8, ['454554', '343443', '121121'], GOLD)
put('band', 16, 8, ['345443'], GOLD)
put('claw', 24, 8, ['345', '234', '123', '234', '122'], GOLD)
put('toe', 28, 8, ['454', '233', '120'], GOLD)
put('ring', 32, 8, ['4532', '3421', '2310', '3421'], GOLD)
# inside, darker as it goes down
put('inside', 0, 16, ['333333', '323332', '222322', '222212', '121121', '111111', '011011', '001100', '000000', '000000'], DARK)
put('floor', 8, 16, ['00100100', '01000010', '00011000', '10111100', '00111101', '00011000', '01000010', '00100100'], DARK)
put('gem', 20, 16, ['343', '232', '121'], GEM)
put('coal', 24, 16, ['2431', '3421', '1242', '0121'], GEM)
# the runes: what is lit of them (asleep they are only cut in)
RUNES = [['010010', '010100', '011000', '010100', '010010'], ['001100', '010010', '001100', '001100', '011110'], ['011110', '000100', '001000', '010000', '011110'], ['010010', '011110', '001100', '011110', '001100']]
for n, rune in enumerate(RUNES):
    for state, (on, soft) in enumerate((((24, 14, 40, 255), None), ((170, 104, 255, 255), (110, 54, 190, 120)), ((196, 240, 255, 255), (150, 90, 255, 150)))):
        x, y = 8 * n, 28 + 8 * state
        for j, row in enumerate(rune):
            for i, ch in enumerate(row):
                if ch == '1':
                    img.putpixel((x + i, y + j), on)
                elif soft and any(0 <= j + b < 5 and 0 <= i + a < 6 and rune[j + b][i + a] == '1' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    img.putpixel((x + i, y + j), soft)
        AT[f'rune{n}_{state}'] = (x, y, 6, 5)


def face(name, w=None, h=None, flip=False, **more):
    x, y, fw, fh = AT[name]
    w, h = min(fw, w or fw), min(fh, h or fh)
    u0, u1 = x + (fw - w) / 2, x + (fw + w) / 2
    if flip:
        u0, u1 = u1, u0
    k = 16 / SHEET
    return {'uv': [round(u0 * k, 4), round(y * k, 4), round(u1 * k, 4), round((y + h) * k, 4)], 'texture': '#pot', **more}


def box(x0, y0, z0, x1, y1, z1, faces, turn=0, axis='y', origin=(8, 8, 8)):
    e = {'from': [round(v, 3) for v in (x0, y0, z0)], 'to': [round(v, 3) for v in (x1, y1, z1)], 'faces': faces}
    if turn:
        e['rotation'] = {'angle': turn, 'axis': axis, 'origin': list(origin)}
    return e


SIDES = (('north', 0), ('east', 0), ('south', 0), ('west', 0), ('north', 45), ('east', 45), ('south', 45), ('west', 45))
BACK = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def wall(side, turn, y0, y1, r, t, outer, inner=None, top=None, under=None, more=None):
    """One side of eight of a ring: {@code r} from the middle to its face, {@code t} thick."""
    half = r * TAN
    d = 0.012 if turn else 0.0  # (so that two of them never lie in one plane)
    y0, y1 = y0 + d, y1 - d
    x0, x1, z0, z1 = {'north': (8 - half, 8 + half, 8 - r, 8 - r + t), 'south': (8 - half, 8 + half, 8 + r - t, 8 + r),
                      'west': (8 - r, 8 - r + t, 8 - half, 8 + half), 'east': (8 + r - t, 8 + r, 8 - half, 8 + half)}[side]
    f = {side: face(outer, half * 2, y1 - y0, **(more or {}))}
    if inner:
        f[BACK[side]] = face(inner, half * 2, y1 - y0)
    for name, where in ((top, 'up'), (under, 'down')):
        if name:
            one = face(name, half * 2, t)
            quarter = {'north': 0, 'east': 90, 'south': 180, 'west': 270}[side]
            if quarter:
                one['rotation'] = quarter
            f[where] = one
    return box(x0, y0, z0, x1, y1, z1, f, turn)


def pot(state):
    out = []
    for i, (side, turn) in enumerate(SIDES):
        out.append(wall(side, turn, 2.4, 5, 6.1, 1.5, 'low', under='under'))
        out.append(wall(side, turn, 5, 11, 7.0, 2.0, f'belly{(i * 3 + i // 4) % 4}', 'inside', 'ledge', 'under'))
        out.append(wall(side, turn, 11, 13, 6.2, 1.2, 'neck', 'inside'))
        out.append(wall(side, turn, 13, 15, 7.2, 2.2, 'rim', 'rim', 'rimtop', 'rimtop'))
        out.append(wall(side, turn, 4.6, 5.6, 7.25, 0.4, 'band', top='band', under='band'))
        rune = wall(side, turn, 5.8, 10.8, 7.04, 0.02, f'rune{i % 4}_{state}')
        if state:
            n = 15 if state == 2 else 11
            rune['faces'][side]['neoforge_data'] = {'block_light': n, 'sky_light': n, 'ambient_occlusion': False}
            rune['shade'] = False
        out.append(rune)
    # its floor
    out.append(box(3.2, 3.4, 3.2, 12.8, 4, 12.8, {'up': face('floor'), 'down': face('under')}))
    # four claws, under the slanting sides
    for turn in (45, -45):
        for z0, z1, toe0, toe1, out_side in ((1.4, 3.6, 0.7, 3.2, 'north'), (12.4, 14.6, 12.8, 15.3, 'south')):
            f = {s: face('claw', 2, 5) for s in ('north', 'south', 'east', 'west')}
            out.append(box(7, 0.6, z0, 9, 5.2, z1, {**f, 'up': face('claw', 2, 2)}, turn))
            f = {s: face('toe', 2.6, 1.3) for s in ('north', 'south', 'east', 'west')}
            out.append(box(6.7, 0, toe0, 9.3, 1.3, toe1, {**f, 'up': face('toe'), 'down': face('toe')}, turn))
    # a gem in the middle of each straight side of the rim
    glow = {'neoforge_data': {'block_light': 12 if state else 5, 'sky_light': 12 if state else 5, 'ambient_occlusion': False}}
    for side in ('north', 'east', 'south', 'west'):
        x, z = {'north': (8, 0.75), 'south': (8, 15.25), 'west': (0.75, 8), 'east': (15.25, 8)}[side]
        wide, deep = (0.95, 0.45) if side in ('north', 'south') else (0.45, 0.95)
        out.append(box(x - wide, 13.05, z - deep, x + wide, 14.95, z + deep, {s: face('gem', **glow) for s in ('north', 'south', 'east', 'west', 'up', 'down')}, 45, 'z' if side in ('north', 'south') else 'x', (x, 14, z)))
    # a ring to carry it by, on two sides
    for side in (-1, 1):
        x0, x1 = (0.15, 0.95) if side < 0 else (15.05, 15.85)
        for y0, y1, z0, z1 in ((9.4, 10.2, 6.2, 9.8), (6.6, 7.4, 6.2, 9.8), (7.4, 9.4, 6.2, 7.0), (7.4, 9.4, 9.0, 9.8)):
            out.append(box(x0, y0, z0, x1, y1, z1, {s: face('ring', *((z1 - z0, y1 - y0) if s in ('east', 'west') else (0.8, y1 - y0))) for s in ('north', 'south', 'east', 'west', 'up', 'down')}))
    # crystals that warm it from below
    warm = {'neoforge_data': {'block_light': 15 if state else 6, 'sky_light': 15 if state else 6, 'ambient_occlusion': False}}
    for x, z, h, w, turn in ((8, 8, 1.9, 1.1, 45), (6.2, 8.9, 1.2, 0.8, 22.5), (9.7, 7.2, 1.3, 0.8, -22.5), (8.8, 9.9, 0.9, 0.7, 0)):
        out.append(box(x - w, 0, z - w, x + w, h, z + w, {s: face('coal', w * 2, h, **warm) for s in ('north', 'south', 'east', 'west', 'up')}, turn, 'y', (x, 0, z)))
    if state:
        sap = {'uv': [0, 0, 16, 16], 'texture': '#sap'}
        if state == 2:
            sap['neoforge_data'] = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
        out.append(box(3.3, 11.9, 3.3, 12.7, 12.2, 12.7, {'up': sap}))
    return out


def main():
    folder = os.path.join(A, 'textures', 'block')
    img.save(os.path.join(folder, 'mystic_cauldron.png'))
    for old in ('side', 'top', 'bottom', 'inner'):
        path = os.path.join(folder, f'mystic_cauldron_{old}.png')
        if os.path.exists(path):
            os.remove(path)
    display = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.64, 0.64, 0.64]}, 'ground': {'translation': [0, 3, 0], 'scale': [0.28, 0.28, 0.28]},
               'fixed': {'scale': [0.52, 0.52, 0.52]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
               'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.4, 0.4, 0.4]}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [0.4, 0.4, 0.4]}}
    for state, name in enumerate(('', '_full', '_brewing')):
        textures = {'pot': 'otherside:block/mystic_cauldron', 'particle': 'otherside:block/mystic_cauldron'}
        if state:
            textures['sap'] = 'otherside:block/mystic_sap_still'
        write(os.path.join(A, 'models', 'block', f'mystic_cauldron{name}.json'), {'ambientocclusion': False, 'render_type': 'minecraft:cutout', 'textures': textures, 'elements': pot(state), 'display': display})
    write(os.path.join(A, 'blockstates', 'mystic_cauldron.json'), {'variants': {f'stage={i}': {'model': f'otherside:block/mystic_cauldron{n}'} for i, n in enumerate(('', '_full', '_brewing'))}})
    print(len(pot(2)), 'boxes')


if __name__ == '__main__':
    main()
