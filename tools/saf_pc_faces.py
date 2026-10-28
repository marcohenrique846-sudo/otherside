"""Cuts the user's sheet of Saf's human form (tools/art/saf_expressions.png, 5x4 portraits on a transparent
background) into one texture per expression, for the Saf system on the Computer. Run from the project root."""
from PIL import Image

SRC = 'tools/art/saf_expressions.png'
OUT = 'src/main/resources/assets/otherside/textures/gui/computer/saf/'
# row by row, as on the sheet (keep in step with com.marco.otherside.computer.SafPcFace)
NAMES = ['idle', 'laugh', 'excited', 'bored', 'annoyed',
         'surprised', 'suspicious', 'content', 'furious', 'sleepy',
         'neutral', 'nervous', 'love', 'upset', 'shocked',
         'kiss', 'wink', 'cry', 'shy', 'serious']
W, H = 160, 128  # each texture (the whole cell scaled to this height, centred)

import os
os.makedirs(OUT, exist_ok=True)
sheet = Image.open(SRC).convert('RGBA')
cw, ch = sheet.width / 5, sheet.height / 4
for i, name in enumerate(NAMES):
    col, row = i % 5, i // 5
    cell = sheet.crop((round(col * cw), round(row * ch), round((col + 1) * cw), round((row + 1) * ch)))
    # drop the faint fringe left round the portrait
    a = cell.getchannel('A').point(lambda v: 0 if v < 40 else v)
    cell.putalpha(a)
    # the bottom of the row above sometimes peeks in at the top: drop thin pieces touching the top edge
    px = cell.load()
    seen = set()
    for sx in range(cell.width):
        if px[sx, 0][3] == 0 or (sx, 0) in seen:
            continue
        piece, stack = [], [(sx, 0)]
        seen.add((sx, 0))
        while stack:
            x, y = stack.pop()
            piece.append((x, y))
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if 0 <= nx < cell.width and 0 <= ny < cell.height and (nx, ny) not in seen and px[nx, ny][3] > 0:
                    seen.add((nx, ny))
                    stack.append((nx, ny))
        if max(y for _, y in piece) < 14:
            for x, y in piece:
                px[x, y] = (0, 0, 0, 0)
    # the same scale for all, so she does not change size between faces
    cell = cell.resize((round(cell.width * H / cell.height), H), Image.LANCZOS)
    out = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    out.paste(cell, ((W - cell.width) // 2, H - cell.height), cell)
    out.save(OUT + name + '.png')
print('ok', len(NAMES))
