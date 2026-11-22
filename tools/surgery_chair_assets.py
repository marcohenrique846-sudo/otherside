# 1.44.0: the Surgery Table remade as a ripperdoc's chair (after the user's reference): a reclined chair padded in pale
# blue quilted segments on a gunmetal pedestal with a vent grille, side rails, a leg rest, and two posts at its sides for
# the robotic arms (drawn by SurgeryTableRenderer, with the monitor). Also the Neural Accelerator's mark on the back
# (SpineMarkLayer): the metal of the spine and the seams on the skin. And the texts. Run from the repo root.
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image  # noqa: E402
from race_holo_assets import ASSETS, RES, save_json, save_png, hexc  # noqa: E402


def noise(x, y, seed=0):
    n = math.sin(x * 12.9898 + y * 78.233 + seed * 37.719) * 43758.5453
    return n - math.floor(n)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def textures():
    # the padding: pale blue quilted segments, puffed (lit at the top of each, shadowed into the seam)
    pad = Image.new('RGBA', (16, 16))
    base = hexc('#C6DFE8')
    for y in range(16):
        for x in range(16):
            row = y % 4
            k = [1.08, 1.02, 0.95, 0.72][row]
            if x in (0, 15):
                k *= 0.85
            k *= 0.97 + noise(x, y, 11) * 0.05
            pad.putpixel((x, y), shade(base, k))
    # a stitch down the middle of each segment
    for y in range(16):
        if y % 4 in (1, 2) and y % 2 == 0:
            pad.putpixel((7, y), shade(base, 0.8))
            pad.putpixel((8, y), shade(base, 0.8))
    save_png(pad, 'block/surgery_chair_pad.png')

    # the frame: dark gunmetal, a lit edge on top, a seam and two bolts
    frame = Image.new('RGBA', (16, 16))
    b, l, d = hexc('#3B4049'), hexc('#5C6572'), hexc('#262A31')
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 21)
            c = l if n > 0.88 else d if n < 0.1 else b
            if y == 0:
                c = hexc('#7A8592')
            elif y == 15:
                c = hexc('#1C1F24')
            elif y == 8:
                c = hexc('#2A2E35')
            frame.putpixel((x, y), c)
    for x, y in ((2, 4), (13, 4), (2, 12), (13, 12)):
        frame.putpixel((x, y), hexc('#9AA6B4'))
        frame.putpixel((x + 1, y + 1), hexc('#1C1F24'))
    # a thin cyan light along the seam, like the reference's trim
    for x in range(4, 12):
        frame.putpixel((x, 8), hexc('#2FB8D8'))
    save_png(frame, 'block/surgery_chair_frame.png')

    # the grille: slots across, lit edges
    grille = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = hexc('#4A515C')
            elif y % 3 == 1:
                c = hexc('#0E1013')
            elif y % 3 == 2:
                c = hexc('#2A2F36')
            else:
                c = hexc('#5A6370')
            grille.putpixel((x, y), c)
    save_png(grille, 'block/surgery_chair_grille.png')

    # the screen of the monitor (drawn glowing by the renderer): a dark glass with a pulse line and bars
    screen = Image.new('RGBA', (16, 16), hexc('#061418'))
    for x in range(1, 15):
        y = 6 + int(round(math.sin(x * 0.9) * (3 if 5 <= x <= 9 else 0.6)))
        screen.putpixel((x, y), hexc('#40FF90'))
    for i, h in enumerate((3, 5, 2, 4)):
        for y in range(15 - h, 15):
            screen.putpixel((2 + i * 3, y), hexc('#3AD8FF'))
            screen.putpixel((3 + i * 3, y), hexc('#3AD8FF'))
    for x in range(16):
        screen.putpixel((x, 0), hexc('#3AD8FF'))
    save_png(screen, 'block/surgery_chair_screen.png')

    # the spine of the accelerator: dark metal plates, a lit edge
    spine = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 31)
            c = hexc('#2E3238') if n > 0.15 else hexc('#1E2126')
            if y < 2:
                c = hexc('#5A626C')
            elif y > 13:
                c = hexc('#16181C')
            if x in (0, 15):
                c = shade(c, 0.75)
            spine.putpixel((x, y), c)
    save_png(spine, 'entity/cyber_spine.png')

    # the seams on the skin round the spine (the back of the body in a 64x64 skin: u 32..39, v 20..31), and the
    # shoulder plates' edges on the sides; soft, half transparent
    seams = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    ink = (40, 28, 30, 120)

    def put(u, v, a=120):
        seams.putpixel((u, v), (ink[0], ink[1], ink[2], a))
    for v in range(21, 31):
        put(33, v)
        put(38, v)
    for u, v in ((32, 23), (39, 23), (32, 27), (39, 27)):
        put(u, v, 100)
    for i in range(3):
        put(34 + i, 20 + i, 90) if i < 2 else None
        put(37 - i, 20 + i, 90) if i < 2 else None
    for v in (24, 28):
        put(34, v, 80)
        put(37, v, 80)
    save_png(seams, 'entity/cyber_spine_seams.png')


def model():
    tex = {'frame': 'otherside:block/surgery_chair_frame', 'pad': 'otherside:block/surgery_chair_pad',
           'grille': 'otherside:block/surgery_chair_grille', 'particle': 'otherside:block/surgery_chair_frame'}

    def faces(texture):
        return {k: {'texture': texture} for k in ('north', 'south', 'east', 'west', 'up', 'down')}

    def cube(f, t, texture, rot=None):
        e = {'from': f, 'to': t, 'faces': faces(texture)}
        if rot:
            e['rotation'] = rot
        return e

    # facing north: the head at the north (z 0), the feet at the south
    back = {'origin': [8, 11, 7], 'axis': 'x', 'angle': 45}
    legs = {'origin': [8, 12.5, 12.5], 'axis': 'x', 'angle': 22.5}
    elements = [
        # the pedestal, its foot and the vent grille toward the feet, the piston under the seat
        cube([3, 0, 4], [13, 1, 14], '#frame'),  # z 14, not 13: a corner on the diagonal sways like a plant
        cube([5.5, 1, 6], [10.5, 7, 10.5], '#frame'),
        cube([4, 1, 10.5], [12, 6, 12], '#grille'),
        cube([7, 7, 7.5], [9, 8.5, 9.5], '#frame'),
        # the seat
        cube([1.5, 8, 6], [14.5, 10, 13], '#frame'),
        cube([2, 10, 6.5], [14, 12.5, 12.5], '#pad'),
        # the backrest, reclined toward the north, and the headrest above it
        cube([1.5, 9.5, -2], [14.5, 11.5, 7], '#frame', back),
        cube([2, 11.5, -2], [14, 14, 7], '#pad', back),
        cube([4, 11.5, -6], [12, 15, -2.5], '#pad', back),
        cube([5, 10, -6], [11, 11.5, -2.5], '#frame', back),
        # the leg rest, sloping down toward the feet
        cube([1.5, 8, 12.5], [14.5, 10, 18.5], '#frame', legs),
        cube([2, 10, 12.5], [14, 12.5, 18.5], '#pad', legs),
        # the side rails with their pads, on struts
        cube([0, 12, 6], [2, 13.5, 13], '#frame'),
        cube([14, 12, 6], [16, 13.5, 13], '#frame'),
        cube([0.25, 13.5, 6.5], [1.75, 14.5, 12.5], '#pad'),
        cube([14.25, 13.5, 6.5], [15.75, 14.5, 12.5], '#pad'),
        cube([0.5, 9, 9], [1.5, 12, 10], '#frame'),
        cube([14.5, 9, 9], [15.5, 12, 10], '#frame'),
        # the posts of the robotic arms, one at each side
        cube([-3, 0, 6], [1, 1, 10], '#frame'),
        cube([15, 0, 6], [19, 1, 10], '#frame'),
        cube([-2, 1, 7], [0, 15, 9], '#frame'),
        cube([16, 1, 7], [18, 15, 9], '#frame'),
    ]
    save_json(os.path.join(ASSETS, 'models/block/surgery_table.json'),
              {'parent': 'minecraft:block/block', 'textures': tex, 'elements': elements,
               'display': {
                   'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
                   'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
                   'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.45, 0.45, 0.45]},
                   'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.3, 0.3, 0.3]},
                   'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]},
                   'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]}}})


TEXTS = {
    'cyber.otherside.spine_mark.desc': ('A marca do acelerador: uma coluna de metal nas costas, com luzes verdes (some sob um peitoral).',
                                        "The accelerator's mark: a spine of metal down the back, with green lights (hidden under a chestplate)."),
    'cyber.otherside.spine_mark.show': ('Mostrar a marca nas costas', 'Show the mark on the back'),
    'cyber.otherside.spine_mark.hide': ('Esconder a marca nas costas', 'Hide the mark on the back'),
}


def lang():
    for path, idx in (('assets/otherside/lang/pt_br.json', 0), ('assets/otherside/lang/en_us.json', 1)):
        full = os.path.join(RES, path)
        data = json.load(open(full, encoding='utf-8'))
        for key, value in TEXTS.items():
            data[key] = value[idx]
        with open(full, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


def main():
    textures()
    model()
    lang()
    print('ok')


if __name__ == '__main__':
    main()
