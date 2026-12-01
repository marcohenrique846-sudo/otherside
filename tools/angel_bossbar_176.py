"""1.76.0: the Little Angel's own boss bar, drawn after the user's reference (a winged frame of white gold with a medallion).

    python tools/angel_bossbar_176.py      (from the project root; needs Pillow, uses Windows' Palatino Linotype)

Writes, under textures/gui/angel_bar/ (each with its .mcmeta so it is smoothed when shrunk):
  frame.png   the bar's frame, its groove left empty, the medallion's rim and the right end's emblem
  wing.png    the left wing (the game mirrors it for the right one and moves both)
  icon.png    the angel of light inside the medallion
  runes.png   the arcs of runes round the right end
  glow.png    a soft round light
  title.png, subtitle_pt.png, subtitle_en.png   the lettering
The sizes and places here are repeated in client/cutscene/AngelBossBar.java.
"""
import math
import os

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

OUT = os.path.join('src', 'main', 'resources', 'assets', 'otherside', 'textures', 'gui', 'angel_bar')
S = 3  # supersampling
FONT = 'C:/Windows/Fonts/palab.ttf'

DARK = (70, 46, 20)
GOLD_DEEP = (150, 105, 38)
GOLD = (214, 170, 78)
GOLD_LIGHT = (250, 224, 150)
CREAM = (255, 246, 220)
SILVER_DEEP = (126, 122, 128)
SILVER = (198, 196, 204)
SILVER_LIGHT = (244, 242, 246)


def canvas(w, h):
    return Image.new('RGBA', (w * S, h * S), (0, 0, 0, 0))


def sc(points):
    return [(x * S, y * S) for x, y in points]


def save(img, name, size):
    os.makedirs(OUT, exist_ok=True)
    img.resize(size, Image.LANCZOS).save(os.path.join(OUT, name + '.png'))
    with open(os.path.join(OUT, name + '.png.mcmeta'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n')
    print(name, size)


def vertical(size, stops):
    """An image of vertical bands running through the colour stops [(position 0..1, rgb)]."""
    w, h = size
    column = Image.new('RGBA', (1, h))
    for y in range(h):
        k = y / max(1, h - 1)
        for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
            if p0 <= k <= p1:
                t = (k - p0) / max(1e-6, p1 - p0)
                column.putpixel((0, y), tuple(int(c0[i] + (c1[i] - c0[i]) * t) for i in range(3)) + (255,))
                break
        else:
            column.putpixel((0, y), stops[-1][1] + (255,))
    return column.resize((w, h))


def paint(img, mask, stops):
    """Fills the mask's shape with a vertical run of colours spanning the shape."""
    box = mask.getbbox()
    if not box:
        return
    fill = vertical((box[2] - box[0], box[3] - box[1]), stops)
    layer = Image.new('RGBA', img.size, (0, 0, 0, 0))
    layer.paste(fill, box)
    layer.putalpha(ImageChops.multiply(layer.getchannel('A'), mask))
    img.alpha_composite(layer)


def shape(img, points, stops, outline=DARK, width=2.0):
    mask = Image.new('L', img.size, 0)
    ImageDraw.Draw(mask).polygon(sc(points), fill=255)
    if outline:
        grown = mask.filter(ImageFilter.MaxFilter(int(width * S) // 2 * 2 + 1))
        edge = Image.new('RGBA', img.size, outline + (255,))
        edge.putalpha(grown)
        img.alpha_composite(edge)
    paint(img, mask, stops)


def disc(img, cx, cy, r, stops, outline=DARK, width=2.0):
    shape(img, [(cx + math.cos(a) * r, cy + math.sin(a) * r) for a in [i * math.tau / 96 for i in range(96)]], stops, outline, width)


GOLD_METAL = [(0.0, CREAM), (0.35, GOLD_LIGHT), (0.55, GOLD_DEEP), (0.75, GOLD), (1.0, GOLD_DEEP)]
SILVER_METAL = [(0.0, SILVER_LIGHT), (0.45, SILVER), (0.6, SILVER_DEEP), (0.85, SILVER), (1.0, SILVER_DEEP)]


# ---------------------------------------------------------------------------------------------------------------------
# The wing
# ---------------------------------------------------------------------------------------------------------------------

def feather(img, root, angle, length, width, bend, stops, edge):
    """A curved feather from root toward angle (degrees, 90 up), pointed at its tip, its quill down the middle."""
    a = math.radians(angle)
    tip = (root[0] + math.cos(a) * length, root[1] - math.sin(a) * length)
    mid = ((root[0] + tip[0]) / 2 + math.sin(a) * bend, (root[1] + tip[1]) / 2 + math.cos(a) * bend)
    spine = []
    for i in range(25):
        t = i / 24
        spine.append(tuple((1 - t) ** 2 * root[k] + 2 * (1 - t) * t * mid[k] + t ** 2 * tip[k] for k in range(2)))
    left, right = [], []
    for i, (x, y) in enumerate(spine):
        t = i / 24
        nx, ny = spine[min(24, i + 1)][0] - spine[max(0, i - 1)][0], spine[min(24, i + 1)][1] - spine[max(0, i - 1)][1]
        n = math.hypot(nx, ny) or 1.0
        half = width * math.sin(math.pi * min(1.0, 0.12 + t * 0.88) ** 1.0) ** 0.7 * (1 - 0.25 * t)
        left.append((x - ny / n * half, y + nx / n * half))
        right.append((x + ny / n * half, y - nx / n * half))
    shape(img, left + right[::-1], stops, edge, 1.6)
    d = ImageDraw.Draw(img)
    d.line(sc(spine[1:-4]), fill=(196, 160, 96, 190), width=int(1.4 * S))


def wing():
    w, h = 420, 310
    img = canvas(w, h)
    root = (378, 262)
    # the long flight feathers, from the highest back to the lowest
    for i in range(10):
        k = i / 9
        feather(img, (root[0] - 14 * k, root[1] - 8 + 10 * k), 146 + 42 * k, 372 - 190 * k ** 1.2, 15 - 3 * k, -46 + 18 * k,
                [(0.0, (255, 252, 240)), (0.55, (242, 226, 184)), (1.0, (186, 150, 92))], (104, 76, 38))
    for i in range(8):
        k = i / 7
        feather(img, (root[0] - 6 - 10 * k, root[1] - 14 + 8 * k), 140 + 52 * k, 240 - 130 * k, 15, -34 + 14 * k,
                [(0.0, (255, 255, 250)), (0.6, (250, 238, 206)), (1.0, (214, 182, 120))], (140, 108, 60))
    for i in range(7):
        k = i / 6
        feather(img, (root[0] - 4, root[1] - 14 + 6 * k), 134 + 58 * k, 128 - 52 * k, 12, -18,
                [(0.0, (255, 255, 255)), (1.0, (246, 228, 176))], (170, 134, 72))
    # a gold leading edge along the top
    lead = [(378, 256), (338, 210), (276, 162), (204, 122), (134, 94), (80, 72)]
    d = ImageDraw.Draw(img)
    d.line(sc(lead), fill=DARK + (255,), width=9 * S, joint='curve')
    d.line(sc(lead), fill=GOLD + (255,), width=6 * S, joint='curve')
    d.line(sc([(x - 1, y - 1.5) for x, y in lead]), fill=CREAM + (255,), width=2 * S, joint='curve')
    glow = img.filter(ImageFilter.GaussianBlur(9 * S))
    halo = Image.new('RGBA', img.size, (255, 214, 130, 0))
    halo.putalpha(glow.getchannel('A').point(lambda v: int(v * 0.42)))
    halo.alpha_composite(img)
    save(halo, 'wing', (w, h))


# ---------------------------------------------------------------------------------------------------------------------
# The frame: 1100 x 220; the groove x 214..916, y 96..140; the medallion's middle (128, 118); the emblem's (984, 118)
# ---------------------------------------------------------------------------------------------------------------------

GROOVE = (214, 96, 916, 140)


def frame():
    w, h = 1100, 220
    img = canvas(w, h)
    x0, y0, x1, y1 = GROOVE
    # halo arcs behind the ends, where the wings grow from
    d = ImageDraw.Draw(img)
    for cx in (232, 898):
        d.ellipse(sc([(cx - 46, 36), (cx + 46, 128)]), outline=(255, 226, 150, 150), width=3 * S)
        d.ellipse(sc([(cx - 40, 42), (cx + 40, 122)]), outline=(255, 244, 210, 90), width=1 * S)
    # the left point and the right finials
    shape(img, [(14, 118), (52, 96), (44, 112), (74, 118), (44, 124), (52, 140)], SILVER_METAL)
    shape(img, [(1086, 118), (1048, 98), (1056, 112), (1026, 118), (1056, 124), (1048, 138)], SILVER_METAL)
    # the rails: silver, a gold line inside them
    for top, bottom in ((y0 - 15, y0), (y1, y1 + 15)):
        shape(img, [(x0 - 24, top), (x1 + 24, top), (x1 + 36, (top + bottom) / 2), (x1 + 24, bottom), (x0 - 24, bottom),
                    (x0 - 36, (top + bottom) / 2)], SILVER_METAL)
    shape(img, [(x0 - 20, y0 - 5), (x1 + 20, y0 - 5), (x1 + 20, y0), (x0 - 20, y0)], GOLD_METAL, None)
    shape(img, [(x0 - 20, y1), (x1 + 20, y1), (x1 + 20, y1 + 5), (x0 - 20, y1 + 5)], GOLD_METAL, None)
    # the ticks
    for i in range(1, 12):
        x = x0 + (x1 - x0) * i / 12
        shape(img, [(x - 2.2, y0 - 6), (x + 2.2, y0 - 6), (x, y0 + 9)], GOLD_METAL, DARK, 1.0)
        shape(img, [(x - 2.2, y1 + 6), (x + 2.2, y1 + 6), (x, y1 - 9)], GOLD_METAL, DARK, 1.0)
    # the ornaments at the middle, above and below
    mx = (x0 + x1) / 2
    for up in (-1, 1):
        edge = y0 - 8 if up < 0 else y1 + 8
        for side in (-1, 1):
            shape(img, [(mx, edge - up * 4), (mx + side * 62, edge + up * 2), (mx + side * 40, edge + up * 5),
                        (mx + side * 22, edge + up * 13), (mx + side * 12, edge + up * 6)], GOLD_METAL)
        shape(img, [(mx, edge - up * 12), (mx + 15, edge + up * 6), (mx, edge + up * 26), (mx - 15, edge + up * 6)], GOLD_METAL)
        shape(img, [(mx, edge - up * 4), (mx + 6, edge + up * 6), (mx, edge + up * 16), (mx - 6, edge + up * 6)],
              [(0.0, (255, 255, 245)), (1.0, (255, 196, 90))], DARK, 1.0)
    # the caps joining the rails to the ends
    for side, x in ((-1, x0), (1, x1)):
        shape(img, [(x + side * 2, y0 - 22), (x + side * 40, y0 - 8), (x + side * 52, 118), (x + side * 40, y1 + 8),
                    (x + side * 2, y1 + 22), (x + side * 14, 118)], GOLD_METAL)
    # the medallion
    for side in (-1, 1):
        shape(img, [(128 + side * 20, 40), (128 + side * 70, 58), (128 + side * 40, 62)], SILVER_METAL)
        shape(img, [(128 + side * 20, 196), (128 + side * 70, 178), (128 + side * 40, 174)], SILVER_METAL)
    disc(img, 128, 118, 84, SILVER_METAL, DARK, 2.5)
    disc(img, 128, 118, 74, GOLD_METAL)
    disc(img, 128, 118, 64, [(0.0, (46, 28, 12)), (0.55, (104, 66, 20)), (1.0, (190, 130, 46))])
    for i in range(16):
        a = i * math.tau / 16
        disc(img, 128 + math.cos(a) * 79, 118 + math.sin(a) * 79, 2.6, GOLD_METAL, DARK, 1.0)
    # the right end: a silver disc with a golden emblem
    disc(img, 976, 118, 54, SILVER_METAL, DARK, 2.5)
    disc(img, 976, 118, 44, GOLD_METAL)
    disc(img, 976, 118, 36, SILVER_METAL)
    shape(img, [(976, 88), (984, 106), (980, 134), (976, 150), (972, 134), (968, 106)], GOLD_METAL)
    for side in (-1, 1):
        shape(img, [(976 + side * 7, 128), (976 + side * 28, 96), (976 + side * 22, 114), (976 + side * 30, 116),
                    (976 + side * 20, 126), (976 + side * 25, 133), (976 + side * 8, 142)], GOLD_METAL, DARK, 1.2)
    disc(img, 976, 98, 5, [(0.0, (255, 255, 245)), (1.0, (255, 196, 90))], DARK, 1.0)
    # the groove itself is left empty
    hole = Image.new('L', img.size, 0)
    ImageDraw.Draw(hole).rectangle(sc([(x0, y0), (x1, y1)]), fill=255)
    alpha = ImageChops.subtract(img.getchannel('A'), hole)
    # (the end caps reach into it a little, over the fill)
    keep = Image.new('L', img.size, 0)
    k = ImageDraw.Draw(keep)
    for side, x in ((-1, x0), (1, x1)):
        k.polygon(sc([(x + side * 2, y0 - 22), (x + side * 14, 118), (x + side * 2, y1 + 22), (x + side * 52, 118)]), fill=255)
    img.putalpha(ImageChops.lighter(alpha, ImageChops.multiply(img.getchannel('A'), keep)))
    save(img, 'frame', (w, h))


def icon():
    """The angel of light: a robed figure, wings raised round it, a halo over its head."""
    w = h = 128
    img = canvas(w, h)
    light = [(0.0, (255, 255, 248)), (0.6, (255, 238, 180)), (1.0, (255, 196, 96))]
    for side in (-1, 1):
        for i in range(6):
            k = i / 5
            feather(img, (64 + side * (7 + k * 2), 56 + 8 * k), 90 - side * (14 + 20 * k), 40 + 12 * math.sin(math.pi * k) - 8 * k,
                    6.5, side * (14 - 4 * k), light, (214, 150, 60))
        for i in range(4):
            k = i / 3
            feather(img, (64 + side * 9, 66 + 8 * k), 270 + side * (62 - 26 * k), 40 - 4 * k, 6.0, -side * 8, light, (214, 150, 60))
    shape(img, [(64, 50), (73, 62), (70, 80), (82, 112), (64, 104), (46, 112), (58, 80), (55, 62)], light, (214, 150, 60), 1.5)
    disc(img, 64, 40, 9.5, light, (214, 150, 60), 1.5)
    ImageDraw.Draw(img).ellipse(sc([(47, 16), (81, 27)]), outline=(255, 246, 200, 255), width=3 * S)
    soft = img.filter(ImageFilter.GaussianBlur(6 * S))
    out = Image.new('RGBA', img.size, (255, 208, 110, 0))
    out.putalpha(soft.getchannel('A').point(lambda v: int(v * 0.75)))
    out.alpha_composite(img)
    save(out, 'icon', (w, h))


def runes():
    """Two arcs of small glyphs round the right end."""
    w, h = 100, 190
    img = canvas(w, h)
    d = ImageDraw.Draw(img)
    centre = (-4, 95)
    for start, end in ((-62, -8), (10, 64)):
        d.arc(sc([(centre[0] - 66, centre[1] - 66), (centre[0] + 66, centre[1] + 66)]), start, end, fill=(255, 224, 150, 230),
              width=2 * S)
        steps = 5
        for i in range(steps):
            a = math.radians(start + (end - start) * (i + 0.5) / steps)
            x, y = centre[0] + math.cos(a) * 80, centre[1] + math.sin(a) * 80
            seed = int(start + 100) * 7 + i * 13
            # a glyph: three or four short strokes on a small grid
            pts = [((seed * (j + 3) % 3) - 1, ((seed // (j + 1)) % 3) - 1) for j in range(5)]
            for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                d.line(sc([(x + ax * 4.5, y + ay * 5.5), (x + bx * 4.5, y + by * 5.5)]), fill=(255, 236, 180, 255), width=int(1.8 * S))
    rim = img.getchannel('A').filter(ImageFilter.MaxFilter(3 * S // 2 * 2 + 1))
    soft = img.filter(ImageFilter.GaussianBlur(4 * S))
    out = Image.new('RGBA', img.size, (255, 200, 100, 0))
    out.putalpha(soft.getchannel('A'))
    dark = Image.new('RGBA', img.size, (70, 40, 10, 0))
    dark.putalpha(rim.point(lambda v: int(v * 0.8)))
    out.alpha_composite(dark)
    out.alpha_composite(img)
    save(out, 'runes', (w, h))


def glow():
    n = 64
    img = Image.new('RGBA', (n, n), (255, 255, 255, 0))
    for y in range(n):
        for x in range(n):
            r = math.hypot(x - (n - 1) / 2, y - (n - 1) / 2) / (n / 2)
            img.putpixel((x, y), (255, 255, 255, int(255 * max(0.0, 1 - r) ** 2)))
    save(img, 'glow', (n, n))


def lettering(name, text, w, h, size, small, stops, spacing):
    """Roman capitals: the first letter of each word taller than the rest, a dark rim and a soft glow."""
    img = canvas(w, h)
    big = ImageFont.truetype(FONT, int(size * S))
    little = ImageFont.truetype(FONT, int(small * S))
    parts = []
    for word in text.upper().split(' '):
        parts.append((word[0], big))
        parts.extend((c, little) for c in word[1:])
        parts.append((' ', little))
    parts.pop()
    total = sum(f.getlength(c) + spacing * S for c, f in parts) - spacing * S
    x = (w * S - total) / 2
    base = h * S * 0.76
    mask = Image.new('L', img.size, 0)
    d = ImageDraw.Draw(mask)
    for c, f in parts:
        d.text((x, base), c, font=f, fill=255, anchor='ls')
        x += f.getlength(c) + spacing * S
    soft = mask.filter(ImageFilter.GaussianBlur(5 * S))
    shine = Image.new('RGBA', img.size, (255, 196, 90, 0))
    shine.putalpha(soft.point(lambda v: int(v * 0.6)))
    img.alpha_composite(shine)
    rim = Image.new('RGBA', img.size, (40, 24, 8, 0))
    rim.putalpha(mask.filter(ImageFilter.MaxFilter(int(2 * S) * 2 + 1)))
    img.alpha_composite(rim)
    paint(img, mask, stops)
    save(img, name, (w, h))


def main():
    wing()
    frame()
    icon()
    runes()
    glow()
    lettering('title', 'Little Angel', 640, 84, 66, 52, [(0.0, (255, 250, 225)), (0.5, (250, 214, 130)), (1.0, (190, 134, 52))], 1.5)
    silver = [(0.0, (255, 255, 255)), (1.0, (178, 180, 196))]
    lettering('subtitle_pt', 'O Julgamento Divino', 640, 46, 32, 26, silver, 2.0)
    lettering('subtitle_en', 'The Divine Judgement', 640, 46, 32, 26, silver, 2.0)


if __name__ == '__main__':
    main()
