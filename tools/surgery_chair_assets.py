# 1.44.0: the Surgery Table remade as a ripperdoc's chair (after the user's reference): a reclined chair padded in pale
# blue quilted segments on a gunmetal pedestal with a vent grille, side rails, a leg rest, and two posts at its sides for
# the robotic arms (drawn by SurgeryTableRenderer, with the monitor). Also the Neural Accelerator's mark on the back
# (SpineMarkLayer): the metal of the spine and the seams on the skin. And the texts. Run from the repo root.
# Since 1.52.0 the chair's model and its texture come from tools/surgery_table_model.py; this keeps the monitor's
# screen, the spine mark and the texts.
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
    lang()
    print('ok')


if __name__ == '__main__':
    main()
