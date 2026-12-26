"""1.93.0: draws the trees written by `./gradlew treeReport` (build/trees/*.txt) from the side and from above, to look at their
shapes without opening the game: build/trees/sheet_<n>.png."""
import glob, os
from PIL import Image, ImageDraw

COLOURS = {'oak': ((104, 82, 50), (72, 118, 44)), 'great_oak': ((104, 82, 50), (72, 118, 44)), 'swamp_oak': ((104, 82, 50), (92, 104, 54)),
           'azalea': ((104, 82, 50), (112, 140, 52)), 'birch': ((214, 212, 204), (118, 150, 78)), 'tall_birch': ((214, 212, 204), (118, 150, 78)),
           'spruce': ((62, 42, 24), (62, 96, 62)), 'pine': ((62, 42, 24), (62, 96, 62)), 'great_spruce': ((62, 42, 24), (62, 96, 62)),
           'great_pine': ((62, 42, 24), (62, 96, 62)), 'jungle': ((88, 70, 28), (48, 128, 22)), 'great_jungle': ((88, 70, 28), (48, 128, 22)),
           'bush': ((88, 70, 28), (60, 124, 30)), 'acacia': ((104, 98, 88), (120, 134, 40)), 'dark_oak': ((62, 48, 28), (48, 94, 26)),
           'violet': ((214, 212, 204), (150, 104, 206)), 'great_violet': ((214, 212, 204), (150, 104, 206)),
           'young_violet': ((214, 212, 204), (150, 104, 206)), 'cherry': ((58, 34, 42), (238, 172, 200)), 'mangrove': ((86, 44, 40), (92, 140, 48))}


def tree(path, cell):
    kind = os.path.basename(path)[:-6]
    wood, leaf = COLOURS[kind]
    cells = {}
    for line in open(path):
        x, y, z, p = map(int, line.split())
        cells[x, y, z] = p
    top = max(y for _, y, _ in cells) + 1
    low = min(min(y for _, y, _ in cells), 0)
    w = (33 + 33) * cell
    img = Image.new('RGB', (w // 2 + 20 * cell, (top - low + 18) * cell), (206, 214, 226))
    d = ImageDraw.Draw(img)
    ox, oy = 17 * cell + 9 * cell, (top + 8) * cell
    ground = [(ox + (a - b) * cell, oy + (a + b) * cell / 2) for a, b in ((-9, -9), (10, -9), (10, 10), (-9, 10))]
    d.polygon(ground, fill=(126, 148, 104))
    order = sorted(cells, key=lambda c: (c[0] + c[2], c[1]))
    order = sorted(cells, key=lambda c: c[0] + c[1] + c[2])
    for x, y, z in order:
        if all((x + a, y + b, z + c) in cells for a, b, c in ((1, 0, 0), (0, 1, 0), (0, 0, 1))):
            continue
        base = leaf if cells[x, y, z] == 6 else (118, 74, 60) if cells[x, y, z] == 5 else wood
        n = ((x * 73428767 ^ y * 912931 ^ z * 42317861) >> 3) % 17 - 8
        # darker under other leaves
        shade = 1.0
        for k in range(1, 7):
            if (x, y + k, z) in cells:
                shade -= 0.05
        px, py = ox + (x - z) * cell, oy + (x + z) * cell / 2 - y * cell
        tone = lambda f: tuple(max(0, min(255, int((v + n) * f * shade))) for v in base)
        d.polygon([(px, py - cell), (px + cell, py - cell / 2), (px, py), (px - cell, py - cell / 2)], fill=tone(1.12))
        d.polygon([(px - cell, py - cell / 2), (px, py), (px, py + cell), (px - cell, py + cell / 2)], fill=tone(0.86))
        d.polygon([(px + cell, py - cell / 2), (px, py), (px, py + cell), (px + cell, py + cell / 2)], fill=tone(0.68))
    d.text((4, 4), os.path.basename(path)[:-4], fill=(20, 20, 40))
    return img


files = sorted(glob.glob('build/trees/*.txt'))
kinds = sorted({os.path.basename(f)[:-6] for f in files})
for page in range(0, len(kinds), 6):
    images = [tree('build/trees/%s_%d.txt' % (k, i), 7) for k in kinds[page:page + 6] for i in range(3)]
    images = [im.resize((330, int(im.height * 330 / im.width)), Image.LANCZOS) for im in images]
    rows = [images[i:i + 6] for i in range(0, len(images), 6)]
    sheet = Image.new('RGB', (1980, sum(max(i.height for i in r) for r in rows)), (206, 214, 226))
    y = 0
    for r in rows:
        h = max(i.height for i in r)
        for k, im in enumerate(r):
            sheet.paste(im, (k * 330, y + h - im.height))
        y += h
    sheet.save('build/trees/sheet_%d.png' % (page // 6))
    print(sheet.size)
