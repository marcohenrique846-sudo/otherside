# 1.42.0: the Holographic Projector is only its base (the posts and the top cap are gone; Saf stands 2.5 blocks tall on
# the lens). Rewrites its block models (the old "upper" half is an empty model, removed by the base in old worlds) and its
# item icon. Run from the repo root.
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image  # noqa: E402
from race_holo_assets import ASSETS, save_json, save_png, hexc  # noqa: E402


def main():
    for active in (False, True):
        lens = 'otherside:block/holo_projector_lens' + ('' if active else '_off')
        suffix = '_on' if active else ''
        lower = {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'metal': 'otherside:block/holo_projector_metal', 'top': 'otherside:block/holo_projector_top', 'lens': lens,
                         'particle': 'otherside:block/holo_projector_metal'},
            'elements': [
                {'from': [0, 0, 0], 'to': [16, 3, 16], 'faces': {
                    'north': {'texture': '#metal', 'uv': [0, 13, 16, 16], 'cullface': 'north'},
                    'south': {'texture': '#metal', 'uv': [0, 13, 16, 16], 'cullface': 'south'},
                    'east': {'texture': '#metal', 'uv': [0, 13, 16, 16], 'cullface': 'east'},
                    'west': {'texture': '#metal', 'uv': [0, 13, 16, 16], 'cullface': 'west'},
                    'up': {'texture': '#top'}, 'down': {'texture': '#top', 'cullface': 'down'}}},
                {'from': [2, 3, 2], 'to': [14, 5, 14], 'faces': {
                    'north': {'texture': '#metal', 'uv': [2, 6, 14, 8]}, 'south': {'texture': '#metal', 'uv': [2, 6, 14, 8]},
                    'east': {'texture': '#metal', 'uv': [2, 6, 14, 8]}, 'west': {'texture': '#metal', 'uv': [2, 6, 14, 8]},
                    'up': {'texture': '#lens', 'uv': [2, 2, 14, 14]}}}]}
        upper = {'textures': {'particle': 'otherside:block/holo_projector_metal'}, 'elements': []}
        save_json(os.path.join(ASSETS, 'models/block/holo_projector_lower%s.json' % suffix), lower)
        save_json(os.path.join(ASSETS, 'models/block/holo_projector_upper%s.json' % suffix), upper)
    # the icon: the base with its lit lens and a tall cyan figure above it
    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in range(1, 15):
        icon.putpixel((x, 13), hexc('#4A515C'))
        icon.putpixel((x, 14), hexc('#2A2E36'))
        icon.putpixel((x, 15), hexc('#2A2E36'))
    for x in range(4, 12):
        icon.putpixel((x, 12), hexc('#7FF4FF'))
    fig = {0: '.HH.', 1: 'HSSH', 2: 'HSSH', 3: 'HSSH', 4: '.WW.', 5: 'WWWW', 6: 'WWWW', 7: '.WW.', 8: '.BB.', 9: '.BB.',
           10: '.BB.', 11: '.BB.'}
    cols = {'H': (230, 250, 255, 255), 'S': (150, 240, 255, 255), 'W': (200, 250, 255, 230), 'B': (80, 180, 220, 230)}
    for y, row in fig.items():
        for i, ch in enumerate(row):
            if ch != '.':
                icon.putpixel((6 + i, y), cols[ch])
    save_png(icon, 'item/holo_projector.png')
    print('ok')


if __name__ == '__main__':
    main()
