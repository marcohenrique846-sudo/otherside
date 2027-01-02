"""1.94.0: the clockwork ("sistema de corda"): textures, block models (what stands still, and apart from it the parts the
game turns: assets/otherside/models/block/clockwork/part_*), item models, recipes, loot, tags and texts. Run from the
project root. Textures follow the pixel-art-minecraft skill: small palettes with hue shifting, light from above (blocks)
or the top left (items), clusters, no anti-aliasing."""
import colorsys
import json
import math
import os

from PIL import Image

R = 'src/main/resources'
A = R + '/assets/otherside'
D = R + '/data/otherside'
TB = A + '/textures/block/clockwork'
TI = A + '/textures/item'


def ramp(base, steps=5, hue_step=8.0, value_step=0.12, sat_step=0.05):
    """Dark -> light round base; shadows lean to blue-violet, lights to warm yellow."""
    r, g, b = (int(base[i:i + 2], 16) / 255.0 for i in (1, 3, 5))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(steps):
        k = i - (steps - 1) / 2.0
        hh = h * 360.0
        d = (((250.0 if k < 0 else 48.0) - hh + 180) % 360) - 180
        hh = (hh + max(-hue_step, min(hue_step, d)) * abs(k)) % 360
        c = colorsys.hsv_to_rgb(hh / 360.0, min(1, max(0, s - sat_step * k)), min(1, max(0, v + value_step * k)))
        out.append(tuple(round(x * 255) for x in c) + (255,))
    return out


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def new(w=16, h=16):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def matrix(rows, pal):
    img = new(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        assert len(row) == len(rows[0]), (y, row)
        for x, ch in enumerate(row):
            if ch in pal:
                img.putpixel((x, y), pal[ch])
    return img


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x % img.width, y % img.height), c)


WOOD = ramp('#a87a4c', hue_step=5.0, value_step=0.10)
DARK = ramp('#6f4a2f')
BRASS = ramp('#b58a48', value_step=0.12)
STEEL = ramp('#8f9cab')
IRON = ramp('#5b6472')
COPPER = ramp('#c9744f')
ALLOY = ramp('#8877d6')
STONE = ramp('#8f8d8b', value_step=0.09)
LEATHER = ramp('#7d5233', value_step=0.09)
CANVAS = ramp('#dccfae', value_step=0.08)
ROPE = ramp('#b7955f')
GOLD = ramp('#f0c040')
TIERS = {'wood': WOOD, 'copper': COPPER, 'steel': STEEL, 'alloy': ALLOY}

# ---------------------------------------------------------------- block textures


def boards(pal, vertical=False):
    """Four boards: a lit edge, long streaks of grain, a dark joint under each; joints of the boards' ends set apart."""
    img = new()
    streaks = {0: [(1, 5, 1), (9, 14, 2)], 1: [(3, 8, 2), (12, 15, 1)], 2: [(0, 4, 2), (7, 12, 1)], 3: [(5, 9, 1), (11, 16, 2)]}
    ends = {0: 11, 1: 4, 2: 14, 3: 7}
    for b in range(4):
        y = b * 4
        rect(img, 0, y, 16, y + 1, pal[3])
        rect(img, 0, y + 1, 16, y + 3, pal[2])
        rect(img, 0, y + 3, 16, y + 4, pal[0])
        for x0, x1, dy in streaks[b]:
            rect(img, x0, y + dy, x1, y + dy + 1, pal[1])
        rect(img, ends[b], y, ends[b] + 1, y + 3, pal[0])
        rect(img, ends[b] + 1, y, ends[b] + 2, y + 1, pal[4])
    return img.transpose(Image.ROTATE_90) if vertical else img


def grain(pal):
    """A beam: grain along it (up and down), in wide streaks."""
    img = new()
    cols = '2321122312213221'
    for x, ch in enumerate(cols):
        rect(img, x, 0, x + 1, 16, pal[int(ch)])
    for x, y0, y1, c in ((1, 2, 7, 4), (6, 9, 13, 3), (11, 1, 5, 0), (3, 10, 15, 0), (14, 6, 11, 0), (8, 3, 6, 1)):
        rect(img, x, y0, x + 1, y1, pal[c])
    return img


def casing(plank, frame, nail):
    """A panel of boards in a dark frame, nailed at the corners (each face whole)."""
    img = boards(plank)
    rect(img, 0, 0, 16, 2, frame[2])
    rect(img, 0, 14, 16, 16, frame[1])
    rect(img, 0, 0, 2, 16, frame[2])
    rect(img, 14, 0, 16, 16, frame[1])
    rect(img, 0, 0, 16, 1, frame[3])
    rect(img, 0, 15, 16, 16, frame[0])
    rect(img, 2, 2, 14, 3, plank[0])   # the frame's shade on the boards
    rect(img, 2, 3, 3, 14, plank[1])
    for x in (0, 14):
        for y in (0, 14):
            rect(img, x, y, x + 2, y + 2, nail[2])
            img.putpixel((x, y), nail[4])
            img.putpixel((x + 1, y + 1), nail[1])
    return img


def plate(pal):
    """Sheet metal: broad soft clusters, a slanting gleam, wrapping at the edges."""
    img = new()
    rect(img, 0, 0, 16, 16, pal[2])
    for x, y, w, h, c in ((0, 0, 7, 1, 3), (10, 5, 5, 1, 3), (3, 11, 6, 1, 3), (8, 2, 5, 1, 1), (1, 7, 5, 1, 1), (9, 14, 7, 1, 1), (12, 9, 3, 1, 1)):
        rect(img, x, y, x + w, y + h, pal[c])
    for i in range(6):   # the gleam
        rect(img, 5 - i + 5, 3 + i, 5 - i + 7, 4 + i, pal[3])
    for i in range(3):
        img.putpixel((9 - i, 4 + i), pal[4])
    return img


def riveted(pal):
    """A plate with a lit upper edge, a shaded lower one and a rivet at each corner."""
    img = plate(pal)
    rect(img, 0, 0, 16, 1, pal[4])
    rect(img, 0, 1, 1, 16, pal[3])
    rect(img, 0, 15, 16, 16, pal[0])
    rect(img, 15, 1, 16, 16, pal[1])
    for x in (2, 12):
        for y in (2, 12):
            rect(img, x, y, x + 2, y + 2, pal[3])
            img.putpixel((x, y), pal[4])
            img.putpixel((x + 1, y + 1), pal[0])
            img.putpixel((x, y + 1), pal[1])
    return img


def millstone(top):
    img = new()
    rect(img, 0, 0, 16, 16, STONE[2])
    for x, y, w, h, c in ((1, 1, 4, 2, 3), (8, 3, 5, 2, 3), (3, 9, 4, 2, 3), (11, 11, 4, 2, 3), (0, 5, 3, 1, 1), (5, 6, 5, 1, 1), (12, 7, 4, 1, 1), (8, 13, 4, 1, 1), (1, 14, 4, 1, 1)):
        rect(img, x, y, x + w, y + h, STONE[c])
    if top:   # furrows, slanting out from the eye
        for a in range(8):
            t = a * math.pi / 4
            for k in range(3, 9):
                x = 7.5 + math.cos(t + k * 0.05) * k
                y = 7.5 + math.sin(t + k * 0.05) * k
                img.putpixel((int(round(x)) % 16, int(round(y)) % 16), STONE[0])
        rect(img, 6, 6, 10, 10, IRON[1])
        rect(img, 6, 6, 10, 7, IRON[3])
    return img


def strap():
    """The belt: leather, a lighter seam at both edges, a rib every four pixels; it runs (16 frames)."""
    base = new()
    rect(base, 0, 0, 16, 16, LEATHER[2])
    for y in range(0, 16, 4):
        rect(base, 0, y, 16, y + 1, LEATHER[3])
        rect(base, 0, y + 3, 16, y + 4, LEATHER[1])
    for x, y, w in ((4, 1, 3), (9, 5, 4), (3, 9, 5), (10, 13, 3), (5, 6, 2), (8, 10, 2)):
        rect(base, x, y, x + w, y + 1, LEATHER[1])
    for y in range(16):
        base.putpixel((2, y), LEATHER[4] if y % 4 in (1, 2) else LEATHER[1])
        base.putpixel((13, y), LEATHER[4] if y % 4 in (1, 2) else LEATHER[1])
    sheet = new(16, 256)
    for f in range(16):
        for y in range(16):
            for x in range(16):
                sheet.putpixel((x, f * 16 + y), base.getpixel((x, (y + f) % 16)))
    return sheet


def canvas():
    img = new()
    rect(img, 0, 0, 16, 16, CANVAS[3])
    for x, c in ((3, 2), (4, 2), (8, 4), (11, 2), (12, 1), (15, 2), (0, 2)):
        rect(img, x, 0, x + 1, 16, CANVAS[c])
    for x, y0, y1, c in ((5, 2, 8, 4), (13, 5, 12, 2), (6, 10, 14, 2), (9, 1, 6, 4)):
        rect(img, x, y0, x + 1, y1, CANVAS[c])
    for y in (0, 8):   # the stitches across
        rect(img, 0, y, 16, y + 1, CANVAS[1])
        for x in range(1, 16, 4):
            rect(img, x, y, x + 2, y + 1, ROPE[1])
    return img


def rope():
    img = new()
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), ROPE[(1, 2, 3, 2)[(x + y) % 4]])
    return img


def saw():
    """A round blade with raked teeth, light on its upper left."""
    img = new()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            t = (math.atan2(dy, dx) / (2 * math.pi) * 12) % 1.0
            edge = 6.0 + 2.0 * (1.0 - t)
            if r > edge:
                continue
            lit = -(dx + dy) / max(r, 0.1)
            c = 3 if lit > 0.6 else 1 if lit < -0.8 else 2
            if r > edge - 1.2:
                c = min(4, c + 1)
            if r < 2.4:
                img.putpixel((x, y), BRASS[3 if lit > 0 else 1])
                continue
            img.putpixel((x, y), STEEL[c])
    return img


def gauge():
    rows = ['..dddddddddddd..', '.dcccccccccccbb.', 'dccaaaaaaaaaaccb', 'dcaeeeeeeeeeeacb', 'dcaewwwwwwwweacb', 'dcaewkwwwwkweacb', 'dcaewwwwwwrweacb', 'dcaewwwwwrwweacb',
            'dcaewwwwrwwweacb', 'dcaekwwkkwwkeacb', 'dcaewwwkkwwweacb', 'dcaewwwwwwwweacb', 'dcaeeeeeeeeeeacb', 'dccaaaaaaaaaaccb', '.bccccccccccccb.', '..bbbbbbbbbbbb..']
    return matrix(rows, {'d': BRASS[4], 'c': BRASS[2], 'b': BRASS[1], 'a': BRASS[0], 'e': CANVAS[2], 'w': CANVAS[4], 'k': IRON[0], 'r': (196, 52, 44, 255)})


def furnace_front(lit):
    img = riveted(COPPER)
    rect(img, 3, 5, 13, 13, COPPER[0])
    rect(img, 4, 6, 12, 12, (34, 26, 34, 255))
    if lit:
        fire = [(120, 34, 28, 255), (205, 72, 30, 255), (245, 150, 44, 255), (255, 224, 120, 255)]
        for x, tops in zip(range(4, 12), ((10, 11), (8, 10), (9, 11), (7, 9), (8, 10), (9, 11), (8, 10), (10, 11))):
            rect(img, x, tops[0], x + 1, 12, fire[1])
            rect(img, x, tops[1], x + 1, 12, fire[2])
        rect(img, 6, 11, 10, 12, fire[3])
        rect(img, 4, 6, 12, 7, fire[0])
    else:
        rect(img, 5, 10, 11, 12, (58, 46, 50, 255))
        rect(img, 6, 11, 8, 12, (84, 66, 62, 255))
    for x in (6, 9):   # the grate
        rect(img, x, 6, x + 1, 12, IRON[2])
    rect(img, 3, 4, 13, 5, COPPER[4])
    return img


def spiral(img, pal, turns=2.6, r1=5.6, cx=7.5, cy=7.5):
    """A wound spring: a coil, lit where it looks to the upper left."""
    done = set()
    n = 400
    for i in range(n):
        k = i / n
        t = k * turns * 2 * math.pi + 0.6
        r = 0.6 + (r1 - 0.6) * k
        x, y = int(round(cx + math.cos(t) * r)), int(round(cy + math.sin(t) * r))
        if (x, y) in done:
            continue
        done.add((x, y))
        lit = -(math.cos(t) + math.sin(t)) * 0.7
        img.putpixel((x, y), pal[4 if lit > 0.75 else 3 if lit > 0.1 else 2 if lit > -0.6 else 1])
    return img


def drum_end(tier):
    """The drum's end: a rim of the spring's metal and the spring inside, wound."""
    pal = TIERS[tier]
    rim = DARK if tier == 'wood' else pal
    img = new()
    rect(img, 0, 0, 16, 16, rim[2])
    rect(img, 0, 0, 16, 1, rim[4])
    rect(img, 0, 1, 1, 16, rim[3])
    rect(img, 0, 15, 16, 16, rim[0])
    rect(img, 15, 1, 16, 15, rim[1])
    for y in range(16):
        for x in range(16):
            if math.hypot(x - 7.5, y - 7.5) < 6.7:
                img.putpixel((x, y), (44, 34, 44, 255))
    spiral(img, STEEL if tier == 'wood' else pal, 2.7, 5.9)
    rect(img, 7, 7, 9, 9, BRASS[3])
    img.putpixel((8, 8), BRASS[1])
    return img


def drum_side(tier):
    pal = TIERS[tier]
    img = boards(WOOD if tier in ('wood', 'copper') else DARK, True)
    band = IRON if tier == 'wood' else pal
    for y in (1, 12):
        rect(img, 0, y, 16, y + 1, band[4])
        rect(img, 0, y + 1, 16, y + 2, band[2])
        rect(img, 0, y + 2, 16, y + 3, band[0])
        for x in (3, 11):
            img.putpixel((x, y + 1), band[4])
    return img


def lamp(on):
    img = new()
    c = [(96, 24, 28, 255), (150, 34, 34, 255), (232, 66, 48, 255), (255, 150, 110, 255)] if on else [(44, 22, 30, 255), (74, 30, 36, 255), (98, 40, 42, 255), (130, 62, 58, 255)]
    rect(img, 0, 0, 16, 16, c[1])
    rect(img, 2, 2, 13, 13, c[2])
    rect(img, 3, 3, 8, 6, c[3])
    rect(img, 0, 14, 16, 16, c[0])
    return img


def cloth():
    """What is on the loom: straps side by side, half woven."""
    img = new()
    for x in range(16):
        c = (1, 3, 2, 0)[x % 4]
        rect(img, x, 0, x + 1, 16, LEATHER[c])
        rect(img, x, 0, x + 1, 6, CANVAS[(2, 4, 3, 1)[x % 4]])
    rect(img, 0, 6, 16, 7, LEATHER[4])
    return img


def textures():
    all_ = {'wood': boards(WOOD), 'dark': grain(DARK), 'casing': casing(WOOD, DARK, BRASS), 'brass': plate(BRASS), 'steel': plate(STEEL), 'iron': plate(IRON),
            'copper': riveted(COPPER), 'alloy': plate(ALLOY), 'stone': millstone(False), 'stone_top': millstone(True), 'strap': strap(), 'canvas': canvas(), 'rope': rope(), 'saw': saw(), 'gauge': gauge(),
            'furnace_front': furnace_front(False), 'furnace_front_on': furnace_front(True), 'lamp_off': lamp(False), 'lamp_on': lamp(True), 'cloth': cloth()}
    for t in TIERS:
        all_['drum_end_' + t] = drum_end(t)
        all_['drum_side_' + t] = drum_side(t)
    for name, img in all_.items():
        save(img, '%s/%s.png' % (TB, name))
    write(TB + '/strap.png.mcmeta', {'animation': {'frametime': 1}})
    return all_


# ---------------------------------------------------------------- item textures


def bevel(mask, pal, hole=None):
    """A flat thing lit from the upper left: light on those edges, deep shade on the lower right ones, a slanting gleam."""
    img = new()
    inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and mask(x, y)
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            c = 2
            if not inside(x - 1, y) or not inside(x, y - 1):
                c = 3
            if not inside(x - 1, y) and not inside(x, y - 1):
                c = 4
            if not inside(x + 1, y) or not inside(x, y + 1):
                c = 0 if c == 2 else 1
            img.putpixel((x, y), pal[c])
    return img


def gear(pal, hub, teeth=8):
    def mask(x, y):
        dx, dy = x - 7.5, y - 7.5
        r = math.hypot(dx, dy)
        t = (math.atan2(dy, dx) / (2 * math.pi) * teeth + 0.25) % 1.0
        return 1.9 < r < (7.6 if t < 0.62 else 5.7)
    img = bevel(mask, pal)
    for x, y in ((5, 5), (6, 4), (4, 6)):   # the gleam
        img.putpixel((x, y), pal[4])
    for x in range(16):
        for y in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 1.0 < r <= 2.6:
                img.putpixel((x, y), hub[4 if x + y < 14 else 2 if x + y < 17 else 1])
    return img


def plate_item(pal):
    rows = ['................', '................', '................', '.....eeeeeeeee..', '....eddddddddb..', '....edddeeddcb..', '...edddeeddccb..', '...eddeedddcb...', '..edddedddccb...', '..eddddddcccb...',
            '.eddddddcccb....', '.edddddccccb....', '.cbbbbbbbbba....', '.aaaaaaaaaa.....', '................', '................']
    return matrix(rows, {'e': pal[4], 'd': pal[3], 'c': pal[2], 'b': pal[1], 'a': pal[0]})


def dust_item(pal):
    rows = ['................', '................', '................', '................', '................', '.......ee.......', '......eddc......', '.....eddddc.....', '....eddcdddb....', '...eddddddccb...',
            '..eddcdddcdccb..', '.edddddddddccba.', '.cddcddddccbcba.', '..acbbcbbbcbaa..', '....aaaaaaaa....', '................']
    return matrix(rows, {'e': pal[4], 'd': pal[3], 'c': pal[2], 'b': pal[1], 'a': pal[0]})


def ingot_item(pal):
    rows = ['................', '................', '................', '.........aaa....', '.......aaedda...', '.....aaeedddba..', '...aaeeddddcba..', '..aeeddddccbba..', '..aeddddccbbca..', '..adedccbbccba..',
            '..adddcbccba....', '..acddcccba.....', '...accba........', '....aa..........', '................', '................']
    return matrix(rows, {'e': pal[4], 'd': pal[3], 'c': pal[2], 'b': pal[1], 'a': pal[0]})


def spring_item(pal):
    img = new()
    spiral(img, pal, 2.2, 6.6)
    out = new()
    for y in range(16):   # a dark line under the coil gives it thickness
        for x in range(16):
            if img.getpixel((x, y))[3]:
                out.putpixel((x, y), img.getpixel((x, y)))
            elif (y and img.getpixel((x, y - 1))[3]) and (x and not img.getpixel((x - 1, y))[3] or True):
                out.putpixel((x, y), pal[0])
    rect(out, 13, 7, 15, 9, pal[3])   # the hook at its end
    out.putpixel((14, 9), pal[1])
    return out


def drum_item(tier):
    """The drum from its end, a little of its side below and to the right."""
    pal = TIERS[tier]
    side = WOOD if tier in ('wood', 'copper') else DARK
    band = ramp('#9a6a3e') if tier == 'wood' else pal
    img = new()
    for k in (3, 2, 1):
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 6.5 - k, y - 6.5 - k) < 6.4:
                    img.putpixel((x, y), (band[1] if k != 2 else side[1]) if x + y > 14 else side[2])
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 6.5, y - 6.5)
            if r < 6.6:
                lit = -(x + y - 13)
                img.putpixel((x, y), band[4 if lit > 5 else 3 if lit > 0 else 2 if lit > -6 else 1] if r > 5.3 else (44, 34, 44, 255))
    spiral(img, STEEL if tier == 'wood' else pal, 1.7, 4.4, 6.5, 6.5)
    rect(img, 6, 6, 8, 8, BRASS[3])
    img.putpixel((7, 7), BRASS[1])
    return img


def strap_item():
    """A strap rolled up, its end hanging loose."""
    img = new()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 6.5, y - 7.0)
            if r < 6.3:
                lit = -(x + y - 13.5)
                ring = int(r * 1.0) % 2
                img.putpixel((x, y), LEATHER[(3 if lit > 0 else 2) if ring else (1 if lit > -4 else 0)])
    rect(img, 6, 6, 8, 8, LEATHER[0])
    rect(img, 7, 11, 15, 14, LEATHER[2])
    rect(img, 7, 11, 15, 12, LEATHER[3])
    rect(img, 7, 13, 15, 14, LEATHER[0])
    for x in (9, 11, 13):
        img.putpixel((x, 12), CANVAS[3])
    return img


def blend_item():
    img = dust_item(ALLOY)
    for x, y, p in ((6, 8, COPPER), (7, 8, COPPER), (4, 11, GOLD), (5, 11, GOLD), (9, 10, STEEL), (10, 10, STEEL), (8, 12, COPPER), (9, 7, GOLD), (11, 12, GOLD), (12, 12, GOLD)):
        img.putpixel((x, y), p[3])
    return img


def item_textures():
    t = {'wooden_gear': gear(WOOD, IRON), 'steel_gear': gear(STEEL, BRASS), 'drive_strap': strap_item(), 'iron_dust': dust_item(ramp('#c9bdb4')), 'copper_dust': dust_item(COPPER),
         'gold_dust': dust_item(GOLD), 'alloy_blend': blend_item(), 'steel_ingot': ingot_item(STEEL), 'alloy_ingot': ingot_item(ALLOY), 'iron_plate': plate_item(ramp('#b4babf')),
         'copper_plate': plate_item(COPPER), 'steel_plate': plate_item(STEEL), 'alloy_plate': plate_item(ALLOY)}
    for tier, name in (('wood', 'wooden'), ('copper', 'copper'), ('steel', 'steel'), ('alloy', 'alloy')):
        t[name + '_spring'] = spring_item(TIERS[tier])
        t[name + '_drum'] = drum_item(tier)
    for name, img in t.items():
        save(img, '%s/%s.png' % (TI, name))
        write('%s/models/item/%s.json' % (A, name), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/' + name}})
    return t


def banner(t):
    """The clockwork's banner in the creative tab: boards, a brass rail above and below, gears in a row."""
    img = new(162, 18)
    b = boards(DARK)
    for y in range(18):
        for x in range(162):
            img.putpixel((x, y), b.getpixel((x % 16, y % 16)))
    rect(img, 0, 0, 162, 1, BRASS[4])
    rect(img, 0, 1, 162, 2, BRASS[1])
    rect(img, 0, 16, 162, 17, BRASS[3])
    rect(img, 0, 17, 162, 18, BRASS[0])
    x = 68
    for name in ('wooden_gear', 'copper_drum', 'steel_gear', 'wooden_drum', 'wooden_gear', 'steel_drum'):
        g = t[name]
        img.alpha_composite(g, (x, 1))
        x += 15
    save(img, A + '/textures/gui/creative/banner_clockwork.png')


# ---------------------------------------------------------------- models

FACES = ('north', 'south', 'west', 'east', 'up', 'down')


def uv(face, a, b):
    x0, y0, z0 = a
    x1, y1, z1 = b
    u = {'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': (x0, 16 - y1, x1, 16 - y0), 'west': (z0, 16 - y1, z1, 16 - y0),
         'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0), 'up': (x0, z0, x1, z1), 'down': (x0, 16 - z1, x1, 16 - z0)}[face]
    out = []
    for lo, hi in ((u[0], u[2]), (u[1], u[3])):
        size = min(16.0, hi - lo)
        lo = lo % 16
        if lo + size > 16:
            lo = 16 - size
        out.append((lo, lo + size))
    return [round(v, 3) for v in (out[0][0], out[1][0], out[0][1], out[1][1])]


def box(a, b, tex, faces=None, fit=(), rot=None, skip=(), turn=None):
    """A box from a to b. tex: its texture; faces: other textures for some faces; fit: faces the texture covers whole;
    rot: (axis, angle) about the block's middle, or (axis, angle, origin); turn: quarter turns of the texture on faces."""
    e = {'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'faces': {}}
    if rot:
        e['rotation'] = {'origin': list(rot[2]) if len(rot) > 2 else [8, 8, 8], 'axis': rot[0], 'angle': rot[1]}
    for f in FACES:
        if f in skip:
            continue
        t = (faces or {}).get(f, tex)
        e['faces'][f] = {'uv': [0, 0, 16, 16] if f in fit else uv(f, a, b), 'texture': '#' + t}
        if turn and f in turn:
            e['faces'][f]['rotation'] = turn[f]
    return e


def shifted(elements, dx=0.0, dy=0.0, dz=0.0):
    out = json.loads(json.dumps(elements))
    for e in out:
        for k in ('from', 'to'):
            e[k] = [round(v + d, 3) for v, d in zip(e[k], (dx, dy, dz))]
        if 'rotation' in e:
            e['rotation']['origin'] = [v + d for v, d in zip(e['rotation']['origin'], (dx, dy, dz))]
    return out


def octagon(r, z0, z1, tex, end=None, axis='z'):
    """An eight-sided wheel round the middle, about an axis: a cross of two boxes, and the same turned an eighth, a hair thinner."""
    h = r * math.tan(math.pi / 8)
    ends = {'z': ('north', 'south'), 'x': ('west', 'east'), 'y': ('up', 'down')}[axis]
    out = []
    for i, ang in enumerate((0, 45)):
        d = 0.02 * i
        for w, t in ((r, h), (h, r)):
            a, b = {'z': ((8 - w, 8 - t, z0 + d), (8 + w, 8 + t, z1 - d)), 'x': ((z0 + d, 8 - w, 8 - t), (z1 - d, 8 + w, 8 + t)), 'y': ((8 - w, z0 + d, 8 - t), (8 + w, z1 - d, 8 + t))}[axis]
            out.append(box(a, b, tex, {e: end for e in ends} if end else None, rot=(axis, ang) if ang else None))
    return out


def disc(r, z0, z1, side, end, axis='z', rim=None):
    """An eight-sided drum; if its ends have a picture of their own, that is a square plate let into each."""
    out = octagon(r, z0, z1, side, rim or side, axis)
    if end != side:
        k = r * 0.70
        for lo, hi, face in ((z0 - 0.12, z0 + 0.3, {'z': 'north', 'x': 'west', 'y': 'down'}[axis]), (z1 - 0.3, z1 + 0.12, {'z': 'south', 'x': 'east', 'y': 'up'}[axis])):
            a, b = {'z': ((8 - k, 8 - k, lo), (8 + k, 8 + k, hi)), 'x': ((lo, 8 - k, 8 - k), (hi, 8 + k, 8 + k)), 'y': ((8 - k, lo, 8 - k), (8 + k, hi, 8 + k))}[axis]
            out.append(box(a, b, rim or side, {face: end}, fit=(face,)))
    return out


def toothed(r, z0, z1, tex, hub='iron', teeth=8, tooth=1.4, axis='z'):
    """A gear: an octagon with teeth, and a hub that stands out a little."""
    out = disc(r, z0, z1, tex, tex, axis)
    m = 0.4
    for ang in ((0, 45) if teeth == 8 else (0, 45, 22.5, -22.5)):
        for a, b in (((8 - 0.9, 8 - r - tooth), (8 + 0.9, 8 + r + tooth)), ((8 - r - tooth, 8 - 0.9), (8 + r + tooth, 8 + 0.9))):
            p, q = {'z': ((a[0], a[1], z0 + m), (b[0], b[1], z1 - m)), 'x': ((z0 + m, a[1], a[0]), (z1 - m, b[1], b[0])), 'y': ((a[0], z0 + m, a[1]), (b[0], z1 - m, b[1]))}[axis]
            out.append(box(p, q, tex, rot=(axis, ang) if ang else None))
    h = min(2.4, r * 0.45)
    a, b = {'z': ((8 - h, 8 - h, z0 - 0.5), (8 + h, 8 + h, z1 + 0.5)), 'x': ((z0 - 0.5, 8 - h, 8 - h), (z1 + 0.5, 8 + h, 8 + h)), 'y': ((8 - h, z0 - 0.5, 8 - h), (8 + h, z1 + 0.5, 8 + h))}[axis]
    out.append(box(a, b, hub))
    return out


def rod(z0, z1, tex='dark', axis='z', r=1.5):
    """A shaft: square, and the same turned an eighth."""
    out = []
    for i, ang in enumerate((0, 45)):
        a, b = {'z': ((8 - r, 8 - r, z0), (8 + r, 8 + r, z1)), 'x': ((z0, 8 - r, 8 - r), (z1, 8 + r, 8 + r)), 'y': ((8 - r, z0, 8 - r), (8 + r, z1, 8 + r))}[axis]
        ends = {'z': ('north', 'south'), 'x': ('west', 'east'), 'y': ('up', 'down')}[axis]
        e = box(a, b, tex, {f: 'brass' for f in ends}, rot=(axis, ang) if ang else None)
        if axis != 'y':
            for f in e['faces']:
                if f not in ends:
                    # the grain runs along it
                    lo = min(z0 % 16, 16 - min(16, z1 - z0))
                    if axis == 'x' or f in ('west', 'east'):
                        e['faces'][f]['uv'] = [6, lo, 6 + 2 * r, lo + min(16, z1 - z0)]
                        e['faces'][f]['rotation'] = 90
        out.append(e)
    return out


def collar(side, y=8, out=0.0, r=3.0):
    """The bearing where a shaft goes in, in the middle of that side."""
    lo, hi = 8 - r, 8 + r
    d = 1.0
    a, b = {'north': ((lo, y - r, -out), (hi, y + r, d)), 'south': ((lo, y - r, 16 - d), (hi, y + r, 16 + out)), 'west': ((-out, y - r, lo), (d, y + r, hi)), 'east': ((16 - d, y - r, lo), (16 + out, y + r, hi)),
            'up': ((lo, 16 - d, lo), (hi, 16 + out, hi)), 'down': ((lo, -out, lo), (hi, d, hi))}[side]
    return box(a, b, 'brass')


def dial(x, y, z=-0.4, s=5):
    return box((x, y, z), (x + s, y + s, z + 1), 'brass', {'north': 'gauge'}, fit=('north',))


TEX = {}


def model(name, elements, particle='wood', extra=None, path='block/clockwork/'):
    used = set()
    for e in elements:
        for f in e['faces'].values():
            used.add(f['texture'][1:])
    obj = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': tex(particle)}, 'elements': elements}
    for t in sorted(used):
        obj['textures'][t] = tex(t)
    obj.update(extra or {})
    write('%s/models/%s%s.json' % (A, path, name), obj)


def tex(t):
    return 'otherside:block/clockwork/' + t


def ring(r0, r1, z0, z1, tex_):
    """An eight-sided ring (a wheel's rim)."""
    out = []
    h = r1 * math.tan(math.pi / 8)
    for i, ang in enumerate((0, 45)):
        d = 0.02 * i
        for a, b in (((8 - h, 8 + r0), (8 + h, 8 + r1)), ((8 - h, 8 - r1), (8 + h, 8 - r0)), ((8 + r0, 8 - h), (8 + r1, 8 + h)), ((8 - r1, 8 - h), (8 - r0, 8 + h))):
            out.append(box((a[0], a[1], z0 + d), (b[0], b[1], z1 - d), tex_, rot=('z', ang) if ang else None))
    return out


def spokes(r, z0, z1, tex_, w=1.0):
    out = []
    for ang in (0, 45):
        for a, b in (((8 - w, 8 - r), (8 + w, 8 + r)), ((8 - r, 8 - w), (8 + r, 8 + w))):
            out.append(box((a[0], a[1], z0), (b[0], b[1], z1), tex_, rot=('z', ang) if ang else None))
    return out


def models():
    """Each block: what stands still, looking north (its shaft comes in at the south), and its parts, about their axis."""
    still, parts = {}, {}
    # shafts
    still['shaft'] = [collar('north', r=2.5), collar('south', r=2.5)]
    parts['rod'] = rod(0, 16) + [box((6, 6, 7), (10, 10, 9), 'iron')]
    frame = []
    for x in (1, 13):
        for z in (1, 13):
            frame.append(box((x, 1, z), (x + 2, 15, z + 2), 'dark'))
        frame += [box((3, 1, x), (13, 3, x + 2), 'dark'), box((3, 13, x), (13, 15, x + 2), 'dark'), box((x, 1, 3), (x + 2, 3, 13), 'dark'), box((x, 13, 3), (x + 2, 15, 13), 'dark')]
    still['gearbox'] = frame + [collar(s, r=2.5) for s in FACES]
    parts['small_gear'] = toothed(3.2, 3.5, 5.5, 'wood', tooth=1.2)
    still['reduction_gear'] = [box((1, 1, 1), (15, 3, 15), 'wood'), box((1, 13, 1), (15, 15, 15), 'wood')] + [box((x, 3, z), (x + 2, 13, z + 2), 'dark') for x in (1, 13) for z in (1, 13)] \
        + [collar('south', r=2.5), collar('north', r=3.5), box((2.99, 12.5, 6), (13.01, 13.5, 10), 'brass')]
    parts['large_gear'] = toothed(4.4, 2.5, 5.5, 'brass', teeth=16, tooth=1.2)
    parts['pinion'] = toothed(2.4, 10.5, 13.5, 'steel', 'brass', tooth=1.0)
    for on in (False, True):
        still['clutch' + ('_on' if on else '')] = [box((2, 0, 4), (14, 2, 12), 'iron'), box((2, 2, 6), (4, 11, 10), 'iron'), box((12, 2, 6), (14, 11, 10), 'iron'), collar('north', r=2.5), collar('south', r=2.5),
                                                   box((5, 1.5, 3), (11, 3.5, 5), 'lamp_on' if on else 'lamp_off', fit=('north', 'up'))]
    parts['clutch_disc'] = disc(4.6, 5.0, 7.6, 'steel', 'iron') + rod(0, 5)
    # generators
    still['hand_crank'] = [box((3, 3, 0), (13, 13, 2), 'casing', fit=('south',)), box((5, 5, 2), (11, 11, 4), 'brass')]
    parts['crank'] = rod(4, 9, 'iron', r=1.0) + [box((7, 6.5, 8), (9, 15, 10), 'dark'), box((6.6, 6.6, 7.6), (9.4, 9.4, 10.4), 'brass'), box((7, 13, 10), (9, 15, 15), 'wood')]
    still['water_wheel'] = [collar('north', r=2.5), collar('south', r=2.5)]
    paddles = []
    for ang in (0, 45):
        for a, b in (((7.2, 24), (8.8, 30.5)), ((7.2, -14.5), (8.8, -8)), ((24, 7.2), (30.5, 8.8)), ((-14.5, 7.2), (-8, 8.8))):
            paddles.append(box((a[0], a[1], 2), (b[0], b[1], 14), 'wood', rot=('z', ang) if ang else None))
    parts['wheel'] = ring(16.5, 19, 2.6, 5.2, 'dark') + ring(16.5, 19, 10.8, 13.4, 'dark') + spokes(17, 3.2, 4.6, 'wood') + spokes(17, 11.4, 12.8, 'wood') + paddles + disc(4, 2, 14, 'dark', 'iron') + rod(0, 16)
    still['windmill'] = [box((2, 0, 3), (14, 12, 16), 'casing', fit=('south', 'west', 'east')), box((3, 12, 4), (13, 14, 16), 'dark'), box((5, 14, 5), (11, 15.5, 16), 'dark'), box((5, 5, 1), (11, 11, 3), 'brass'), collar('south')]
    parts['sail'] = [box((7.3, 8, -5), (8.7, 31, -3.8), 'dark'), box((8.7, 12, -4.7), (14.5, 21, -4.3), 'canvas'), box((8.7, 21, -4.7), (14.5, 30, -4.3), 'canvas')] \
        + [box((7, y, -4.9), (15, y + 0.8, -4.1), 'dark') for y in (11.6, 20.6, 29.6)]
    parts['sail_hub'] = disc(3, -6, -3, 'brass', 'brass') + rod(-3, 2, 'iron', r=1.2)
    for lit in (False, True):
        still['expansion_furnace' + ('_on' if lit else '')] = [box((0, 0, 0), (16, 12, 16), 'copper', {'north': 'furnace_front_on' if lit else 'furnace_front'}, fit=('north', 'south', 'west', 'east')),
                                                               box((3, 12, 3), (13, 13, 13), 'brass'), box((4.5, 13, 4.5), (11.5, 18, 11.5), 'copper'), box((4, 17, 4), (12, 18.5, 12), 'brass'),
                                                               box((12.5, 12, 12), (15, 21, 14.5), 'iron'), collar('south', 8, 0.3), collar('west', 8, 0.3), collar('east', 8, 0.3)]
    parts['piston'] = [box((7, 14, 7), (9, 22, 9), 'steel'), box((5.5, 22, 5.5), (10.5, 23.5, 10.5), 'iron')]
    # stores
    still['drum_stand'] = [box((1, 0, 1), (15, 2.5, 15), 'casing', fit=('up',)), box((5.5, 2.5, 0.4), (10.5, 9.5, 2), 'dark'), box((5.5, 2.5, 14), (10.5, 9.5, 15.6), 'dark'), collar('north', r=2.2), collar('south', r=2.2)]
    for t in TIERS:
        parts['drum_' + t] = disc(5.6, 2.6, 13.4, 'drum_side_' + t, 'drum_end_' + t, rim='dark' if t == 'wood' else {'copper': 'copper'}.get(t, t)) + rod(1, 15, 'iron', r=0.9)
        for e in parts['drum_' + t][:4]:   # the staves lie along it, the bands go round
            for f, face in e['faces'].items():
                if f in ('west', 'east', 'up', 'down'):
                    face['uv'] = [5, 0, 10, 16]
                    if f in ('west', 'east'):
                        face['rotation'] = 90
    still['counterweight'] = [box((0, 4, 1), (2, 16, 15), 'casing', fit=('west', 'east')), box((14, 4, 1), (16, 16, 15), 'casing', fit=('west', 'east')), box((2, 14, 1), (14, 16, 3), 'dark'), box((2, 14, 13), (14, 16, 15), 'dark'),
                              box((2, 4, 1), (14, 6, 3), 'dark'), box((2, 4, 13), (14, 6, 15), 'dark'), box((2, 6, 1), (5, 10, 3), 'dark'), box((11, 6, 1), (14, 10, 3), 'dark'), box((2, 6, 13), (5, 10, 15), 'dark'),
                              box((11, 6, 13), (14, 10, 15), 'dark'), collar('north'), collar('south')]
    parts['spool'] = disc(3.6, 4.5, 11.5, 'rope', 'rope') + disc(5, 3.4, 4.5, 'iron', 'iron') + disc(5, 11.5, 12.6, 'iron', 'iron') + rod(0, 16)
    parts['rope'] = [box((7.4, 0, 7.4), (8.6, 16, 8.6), 'rope')]
    parts['hook'] = [box((6, 0, 6), (10, 1.5, 10), 'iron'), box((7, 1.5, 7), (9, 3, 9), 'iron')]
    # control
    still['escapement'] = [box((1, 0, 2), (15, 2, 14), 'dark'), box((1, 14, 2), (15, 16, 14), 'dark'), box((1, 2, 11), (15, 14, 13), 'casing', fit=('north', 'south')), box((1, 2, 3), (3, 14, 5), 'dark'), box((13, 2, 3), (15, 14, 5), 'dark'),
                           collar('north', r=2.2), collar('south', r=2.2), box((6, 6, 13), (10, 10, 15), 'brass')]
    parts['escape_wheel'] = toothed(3.4, 7.5, 9, 'brass', 'steel', teeth=16, tooth=1.3) + rod(0.5, 11, 'iron', r=0.9)
    parts['pendulum_rod'] = [box((7.6, 0, 4.4), (8.4, 16, 5.2), 'steel')]
    parts['bob'] = [box((6, 6, 4), (10, 10, 5.6), 'brass'), box((6, 6, 4.02), (10, 10, 5.58), 'brass', rot=('z', 45))]
    still['cam_cylinder'] = [box((0, 0, 1), (16, 2, 15), 'casing', fit=('up',)), box((0, 2, 5), (1.8, 13, 11), 'dark'), box((14.2, 2, 5), (16, 13, 11), 'dark'), collar('west'), collar('east'),
                             box((5, 2, 12.5), (11, 11, 14.5), 'dark'), collar('south'), box((2, 11.6, 11.8), (14, 13, 13), 'brass'), box((2, 2, 12), (14, 11.6, 12.6), 'wood')]
    parts['cylinder'] = octagon(3.9, 2, 14, 'dark', 'brass', 'x') + [box((x, 8 - 1.4, 8 - 4.05), (x + 0.6, 8 + 1.4, 8 + 4.05), 'brass') for x in (2.4, 13)] + rod(1, 15, 'iron', 'x', 1.0)
    parts['pin'] = [box((7.2, 11.6, 7.2), (8.8, 13.4, 8.8), 'brass')]
    for on in (False, True):
        still['end_bell' + ('_on' if on else '')] = [box((3, 3, 0), (13, 13, 1.5), 'dark'), box((4, 4, 2.5), (12, 12, 6), 'brass'), box((5, 5, 6), (11, 11, 8), 'brass'), box((7, 7, 1.5), (9, 9, 2.5), 'iron'),
                                                     box((6.8, 6.8, 8), (9.2, 9.2, 9.4), 'lamp_on' if on else 'lamp_off', fit=('south',))]
    # carriers
    still['conveyor'] = [box((1.5, 0.5, 0), (14.5, 3, 16), 'strap', {'north': 'dark', 'south': 'dark'}), box((0, 0, 0), (1.5, 4, 16), 'dark'), box((14.5, 0, 0), (16, 4, 16), 'dark')] \
        + [box((-0.02, 1, z), (0.6, 3, z + 2), 'brass') for z in (3, 11)] + [box((15.4, 1, z), (16.02, 3, z + 2), 'brass') for z in (3, 11)]
    still['mechanical_arm'] = [box((2, 0, 2), (14, 3, 14), 'iron'), box((3, 3, 3), (13, 4.5, 13), 'brass'), box((4.5, 4.5, 4.5), (11.5, 6, 11.5), 'iron')]
    parts['arm_post'] = [box((5.5, 6, 5.5), (10.5, 8, 10.5), 'brass'), box((6.5, 8, 6.5), (9.5, 14, 9.5), 'steel'), box((5, 12.5, 6), (11, 16, 10), 'iron')]
    parts['arm_boom'] = [box((7, 13.2, -6), (9, 15.2, 13), 'steel'), box((6.4, 12.8, 11), (9.6, 15.6, 15), 'iron'), box((6.3, 12.7, -8.5), (9.7, 15.7, -6), 'brass')]
    parts['arm_claw'] = [box((7.3, 6, -7.9), (8.7, 16, -6.6), 'iron'), box((5.5, 5, -9), (10.5, 6.2, -5.5), 'steel'), box((5.2, 2, -8), (6.2, 5, -6.5), 'steel'), box((9.8, 2, -8), (10.8, 5, -6.5), 'steel')]
    # machines
    ports = lambda: [collar('south', 8, 0.2), collar('west', 8, 0.2), collar('east', 8, 0.2)]
    still['sawmill'] = [box((0, 0, 0), (16, 9, 16), 'casing', {'up': 'wood', 'down': 'wood'}, fit=('north', 'south', 'west', 'east')), box((0, 9, 0), (7, 10.5, 16), 'steel'), box((9, 9, 0), (16, 10.5, 16), 'steel'),
                        box((7, 9, 0), (9, 10.5, 1.5), 'steel'), box((7, 9, 14.5), (9, 10.5, 16), 'steel'), box((2.5, 10.5, 1), (3.5, 12, 15), 'dark'), box((12.5, 10.5, 1), (13.5, 12, 15), 'dark'), dial(9.5, 2)] + ports()
    parts['blade'] = [box((7.9, 1.5, 1.5), (8.1, 14.5, 14.5), 'saw', fit=('west', 'east'), skip=('north', 'south', 'up', 'down'))]
    still['grinder'] = [box((0, 0, 0), (16, 5, 16), 'casing', {'up': 'wood', 'down': 'wood'}, fit=('north', 'south', 'west', 'east')), box((1, 5, 1), (15, 6, 15), 'iron'), box((4, 5.9, -0.4), (12, 7, 3), 'iron'), dial(2, 0.2, s=4.6),
                        box((1, 6, 13), (3, 15.6, 15), 'dark'), box((13, 6, 13), (15, 15.6, 15), 'dark'), box((1, 14, 6), (3, 15.6, 13), 'dark'), box((13, 14, 6), (15, 15.6, 13), 'dark'),
                        box((3, 14.4, 6.5), (13, 15.6, 9.5), 'dark')] + shifted(disc(6.6, 6, 9, 'stone', 'stone_top', 'y')) + ports()
    parts['runner'] = disc(6.2, 9.2, 12.2, 'stone', 'stone_top', 'y') + [box((7, 12, 7), (9, 14.6, 9), 'iron'), box((3.2, 12.2, 7.2), (4.8, 14.4, 8.8), 'wood')]
    still['strap_loom'] = [box((0, 0, 0), (16, 5, 16), 'casing', {'up': 'wood', 'down': 'wood'}, fit=('north', 'south', 'west', 'east')), box((0, 5, 6), (2, 16, 10), 'dark'), box((14, 5, 6), (16, 16, 10), 'dark'), box((2, 14, 6.5), (14, 16, 9.5), 'dark'),
                           box((2, 5, 1), (4, 9, 3), 'dark'), box((12, 5, 1), (14, 9, 3), 'dark'), box((2, 8.6, 1), (14, 9.6, 2.6), 'brass'), box((3, 8.8, 2.6), (13, 9.2, 14), 'cloth', fit=('up', 'down')), box((2, 5, 13), (4, 9, 15), 'dark'),
                           box((12, 5, 13), (14, 9, 15), 'dark'), dial(5.5, 0, s=5)] + ports()
    parts['heddle'] = [box((2.2, 12.4, 7.5), (13.8, 13.4, 8.5), 'brass'), box((2.2, 6.4, 7.5), (13.8, 7.2, 8.5), 'brass')] + [box((x, 7.2, 7.8), (x + 0.4, 12.4, 8.2), 'steel') for x in (3, 4.6, 6.2, 7.8, 9.4, 11, 12.6)]
    parts['warp_beam'] = disc(2, 2, 14, 'canvas', 'dark', 'x')
    still['forge_hammer'] = [box((0, 0, 0), (16, 4, 16), 'casing', {'up': 'wood', 'down': 'wood'}, fit=('north', 'south', 'west', 'east')), box((4, 4, 2), (12, 5.5, 11), 'iron'), box((5.5, 5.5, 3), (10.5, 7, 10), 'iron'), box((3.5, 7, 2), (12.5, 9, 11), 'steel'),
                             box((0.5, 4, 11.5), (3, 20, 14.5), 'dark'), box((13, 4, 11.5), (15.5, 20, 14.5), 'dark'), box((0.5, 20, 5), (15.5, 22, 14.5), 'dark'), box((5, 4, 12), (11, 20, 14), 'wood'), dial(10, -0.3, s=4.3),
                             box((3, 19, 5.5), (5, 20, 7.5), 'brass'), box((11, 19, 5.5), (13, 20, 7.5), 'brass')] + ports()
    parts['hammer'] = [box((5, 9, 3.5), (11, 14, 9.5), 'steel'), box((4.6, 12, 3.1), (11.4, 13, 9.9), 'iron'), box((7, 14, 5.5), (9, 23, 7.5), 'dark')]
    still['spring_press'] = [box((0, 0, 0), (16, 5, 16), 'copper', {'up': 'iron', 'down': 'iron'}, fit=('north', 'south', 'west', 'east')), box((2, 5, 2), (14, 7, 14), 'steel')] + [box((x, 7, z), (x + 2, 19, z + 2), 'steel') for x in (1.5, 12.5) for z in (1.5, 12.5)] \
        + [box((0.5, 19, 0.5), (15.5, 22, 15.5), 'copper'), box((5, 22, 5), (11, 23, 11), 'brass'), dial(5.5, 0, s=5)] + ports()
    parts['press_plate'] = [box((2.5, 9, 2.5), (13.5, 11, 13.5), 'iron'), box((5, 11, 5), (11, 12.5, 11), 'brass')]
    parts['screw'] = rod(12, 28, 'steel', 'y', 1.6) + [box((3, 26, 7), (13, 27.5, 9), 'iron')]
    for name, elements in still.items():
        model(name, elements, {'expansion_furnace': 'copper', 'spring_press': 'copper', 'clutch': 'iron', 'end_bell': 'brass', 'mechanical_arm': 'iron'}.get(name.replace('_on', ''), 'wood'))
    for name, elements in parts.items():
        model('part_' + name, elements)
    # in the hand and the pack: the still part and the moving ones together
    whole = {'shaft': ['rod'], 'gearbox': ['rod', 'small_gear'], 'reduction_gear': ['large_gear', 'pinion', 'rod'], 'hand_crank': ['crank'], 'water_wheel': ['wheel'], 'windmill': ['sail_hub'], 'expansion_furnace': ['piston'], 'drum_stand': [],
             'counterweight': ['spool'], 'escapement': ['escape_wheel'], 'cam_cylinder': ['cylinder'], 'end_bell': [], 'conveyor': [], 'mechanical_arm': ['arm_post'], 'sawmill': [], 'grinder': ['runner'], 'strap_loom': ['heddle'],
             'forge_hammer': ['hammer'], 'spring_press': ['press_plate', 'screw'], 'clutch': []}
    for name, more in whole.items():
        e = list(still[name])
        for m in more:
            e += parts[m]
        if name == 'clutch':
            e += parts['clutch_disc'] + shifted(parts['clutch_disc'], dz=0)[:2] + rod(7.6, 16)
        if name == 'sawmill':
            e += shifted(parts['blade'], dy=2.5)
        if name == 'escapement':
            e += [box((7.6, 3, 4.4), (8.4, 13, 5.2), 'steel')] + shifted(parts['bob'], dy=-3.5)
        if name == 'cam_cylinder':
            e += [box((x, 11.6, 7.2), (x + 1.4, 13.2, 8.8), 'brass') for x in (4, 9)] + [box((x, 7.2, 2.8), (x + 1.4, 8.8, 4.4), 'brass') for x in (6.5, 11)]
        extra = {}
        big = None
        if name == 'water_wheel':
            big = 0.34
        elif name == 'windmill':
            e += parts['sail'] + [turned(x, a) for a in (1, 2, 3) for x in parts['sail']]
            big = 0.31
        elif name in ('forge_hammer', 'spring_press', 'expansion_furnace'):
            big = 0.5
        elif name == 'mechanical_arm':
            e += parts['arm_boom'] + parts['arm_claw']
            big = 0.46
        if big:
            down = {'forge_hammer': -1.6, 'spring_press': -2.0, 'expansion_furnace': -1.4}.get(name, 0)
            angle = [12, 200, 0] if name == 'windmill' else [30, 225, 0]
            if name == 'mechanical_arm':
                angle = [30, 135, 0]
            if name == 'water_wheel':
                angle = [20, 200, 0]
            extra['display'] = {'gui': {'rotation': angle, 'translation': [0, down, 0], 'scale': [big] * 3}, 'fixed': {'scale': [big] * 3}, 'ground': {'translation': [0, 2, 0], 'scale': [big * 0.5] * 3}}
        model(name, e, 'wood', extra, 'item/')
    states(still)


def turned(e, quarters):
    """An element turned by quarters about the block's z axis."""
    e = json.loads(json.dumps(e))
    order = ['up', 'east', 'down', 'west']
    for _ in range(quarters):
        x0, y0, z0 = e['from']
        x1, y1, z1 = e['to']
        # (x, y) -> (y, 16 - x)
        e['from'] = [y0, 16 - x1, z0]
        e['to'] = [y1, 16 - x0, z1]
        f = e['faces']
        e['faces'] = {k: v for k, v in f.items() if k not in order}
        for i, k in enumerate(order):
            if k in f:
                e['faces'][order[(i + 1) % 4]] = f[k]
        for k, r in (('north', 270), ('south', 90)):
            if k in e['faces']:
                e['faces'][k]['rotation'] = (e['faces'][k].get('rotation', 0) + r) % 360
    return e


TURN = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}


def state(name, variants):
    write('%s/blockstates/%s.json' % (A, name), {'variants': variants})


def variant(m, turn):
    return dict({'model': 'otherside:block/clockwork/' + m}, **turn)


def states(still):
    flat = ('north', 'east', 'south', 'west')
    for name in ('water_wheel', 'windmill', 'counterweight', 'drum_stand', 'conveyor', 'mechanical_arm', 'cam_cylinder', 'sawmill', 'grinder', 'strap_loom', 'forge_hammer', 'spring_press', 'escapement'):
        state(name, {'facing=' + f: variant(name, TURN[f]) for f in flat})
    axis = {'z': {}, 'x': {'y': 90}, 'y': {'x': 90}}
    state('shaft', {'axis=' + a: variant('shaft', t) for a, t in axis.items()})
    state('clutch', {'axis=%s,powered=%s' % (a, str(p).lower()): variant('clutch_on' if p else 'clutch', t) for a, t in axis.items() for p in (False, True)})
    state('gearbox', {'': variant('gearbox', {})})
    state('reduction_gear', {'facing=' + f: variant('reduction_gear', TURN[f]) for f in TURN})
    state('hand_crank', {'facing=' + f: variant('hand_crank', TURN[f]) for f in TURN})
    state('end_bell', {'facing=%s,powered=%s' % (f, str(p).lower()): variant('end_bell_on' if p else 'end_bell', TURN[f]) for f in TURN for p in (False, True)})
    state('expansion_furnace', {'facing=%s,lit=%s' % (f, str(p).lower()): variant('expansion_furnace_on' if p else 'expansion_furnace', TURN[f]) for f in flat for p in (False, True)})


# ---------------------------------------------------------------- data

BLOCKS = ['hand_crank', 'water_wheel', 'windmill', 'expansion_furnace', 'counterweight', 'shaft', 'gearbox', 'reduction_gear', 'clutch', 'drum_stand', 'escapement', 'cam_cylinder', 'end_bell', 'conveyor', 'mechanical_arm',
          'sawmill', 'grinder', 'strap_loom', 'forge_hammer', 'spring_press']
METAL = ['expansion_furnace', 'clutch', 'end_bell', 'mechanical_arm', 'grinder', 'forge_hammer', 'spring_press']


def ing(x):
    if x.startswith('#'):
        return {'tag': x[1:] if ':' in x else 'minecraft:' + x[1:]}
    return {'item': x if ':' in x else ('otherside:' if x in OWN else 'minecraft:') + x}


OWN = set(BLOCKS)
RECIPES = []


def shaped(result, pattern, count=1, **key):
    write('%s/recipe/%s.json' % (D, result), {'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': pattern, 'key': {k: ing(v) for k, v in key.items()},
                                             'result': {'count': count, 'id': 'otherside:' + result}})


def shapeless(name, result, items, count=1):
    write('%s/recipe/%s.json' % (D, name), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ing(i) for i in items], 'result': {'count': count, 'id': 'otherside:' + result}})


def cook(name, kind, item, result, time, xp=0.1):
    write('%s/recipe/%s.json' % (D, name), {'type': 'minecraft:' + kind, 'category': 'misc', 'ingredient': ing(item), 'result': {'id': result}, 'experience': xp, 'cookingtime': time})


def machine(kind, name, item, result, count=1, need=1):
    r = result if ':' in result else ('otherside:' if result in OWN else 'minecraft:') + result
    write('%s/recipe/clockwork/%s_%s.json' % (D, kind, name), {'type': 'otherside:clockwork', 'machine': kind, 'ingredient': ing(item), 'count': need, 'result': {'id': r, 'count': count}})


def data():
    OWN.update(['wooden_gear', 'steel_gear', 'drive_strap', 'iron_dust', 'copper_dust', 'gold_dust', 'alloy_blend', 'steel_ingot', 'alloy_ingot', 'iron_plate', 'copper_plate', 'steel_plate', 'alloy_plate']
               + [m + k for m in ('wooden', 'copper', 'steel', 'alloy') for k in ('_spring', '_drum')])
    # by hand
    shaped('wooden_gear', [' S ', 'SPS', ' S '], S='stick', P='#planks')
    shaped('steel_gear', [' P ', 'PGP', ' P '], P='steel_plate', G='wooden_gear')
    shaped('wooden_spring', ['SS ', 'STS', ' SS'], S='stick', T='string')
    shaped('copper_spring', ['CC ', ' C ', ' CC'], C='copper_ingot')
    shaped('wooden_drum', ['PPP', 'PSP', 'PPP'], P='#planks', S='wooden_spring')
    shaped('copper_drum', ['PCP', 'CSC', 'PCP'], P='#planks', C='copper_ingot', S='copper_spring')
    shaped('steel_drum', ['PCP', 'CSC', 'PCP'], P='#planks', C='steel_plate', S='steel_spring')
    shaped('alloy_drum', ['PCP', 'CSC', 'PCP'], P='steel_plate', C='alloy_plate', S='alloy_spring')
    shaped('hand_crank', ['S  ', 'SGS', ' P '], S='stick', G='wooden_gear', P='#planks')
    shaped('shaft', ['S', 'P', 'S'], 4, S='stick', P='#planks')
    shaped('gearbox', ['PGP', 'GXG', 'PGP'], P='#planks', G='wooden_gear', X='shaft')
    shaped('reduction_gear', ['PGP', 'XCX', 'PGP'], P='#planks', G='wooden_gear', X='shaft', C='copper_ingot')
    shaped('clutch', ['IRI', 'X X', 'IPI'], I='iron_nugget', R='redstone', X='shaft', P='#planks')
    shaped('drum_stand', ['P P', 'PXP', 'PPP'], P='#planks', X='shaft')
    shaped('water_wheel', ['LPL', 'PXP', 'LPL'], L='#wooden_slabs', P='#planks', X='shaft')
    shaped('windmill', ['WSW', 'SXS', 'WSW'], W='#wool', S='stick', X='shaft')
    shaped('expansion_furnace', ['CPC', 'CFC', 'SGS'], C='copper_plate', P='piston', F='furnace', S='steel_plate', G='steel_gear')
    shaped('counterweight', ['PGP', 'LXL', 'P P'], P='#planks', G='wooden_gear', L='chain', X='shaft')
    shaped('escapement', ['PGP', 'XSX', 'PNP'], P='#planks', G='steel_gear', X='shaft', S='string', N='copper_ingot')
    shaped('cam_cylinder', ['NNN', 'XLX', 'PGP'], N='iron_nugget', X='shaft', L='#logs', P='#planks', G='steel_gear')
    shaped('end_bell', [' C ', 'CCC', ' N '], C='copper_ingot', N='iron_nugget')
    shaped('conveyor', ['TTT', 'PXP'], 6, T='drive_strap', P='#planks', X='shaft')
    shaped('mechanical_arm', ['SSP', ' G ', 'SGS'], S='steel_plate', G='steel_gear', P='piston')
    shaped('sawmill', ['PIP', 'GXG', 'PPP'], P='#planks', I='iron_ingot', G='wooden_gear', X='shaft')
    shaped('grinder', [' C ', 'GXG', 'CPC'], C='smooth_stone', G='wooden_gear', X='shaft', P='#planks')
    shaped('strap_loom', ['CTC', 'GXG', 'PPP'], C='copper_ingot', T='loom', G='wooden_gear', X='shaft', P='#planks')
    shaped('forge_hammer', ['IBI', 'GXG', 'CCC'], I='iron_ingot', B='iron_block', G='wooden_gear', X='shaft', C='smooth_stone')
    shaped('spring_press', ['SPS', 'GXG', 'SCS'], S='steel_plate', P='piston', G='steel_gear', X='shaft', C='copper_block')
    shapeless('alloy_blend', 'alloy_blend', ['iron_dust', 'iron_dust', 'copper_dust', 'gold_dust', 'redstone'], 2)
    # by fire
    cook('steel_ingot', 'blasting', 'iron_ingot', 'otherside:steel_ingot', 200, 0.3)
    cook('alloy_ingot', 'blasting', 'alloy_blend', 'otherside:alloy_ingot', 300, 0.6)
    for m in ('iron', 'copper', 'gold'):
        cook('%s_ingot_from_dust' % m, 'smelting', m + '_dust', 'minecraft:%s_ingot' % m, 200)
        cook('%s_ingot_from_dust_blasting' % m, 'blasting', m + '_dust', 'minecraft:%s_ingot' % m, 100)
    # by machine
    for w in ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry'):
        machine('sawmill', w, '#%s_logs' % w, w + '_planks', 6)
    for w in ('crimson', 'warped'):
        machine('sawmill', w, '#%s_stems' % w, w + '_planks', 6)
    machine('sawmill', 'bamboo', '#bamboo_blocks', 'bamboo_planks', 3)
    machine('sawmill', 'gear', '#planks', 'wooden_gear', 1)
    for m in ('iron', 'copper', 'gold'):
        machine('grinder', 'raw_' + m, 'raw_' + m, m + '_dust', 2)
        machine('grinder', m + '_ore', '#c:ores/' + m, m + '_dust', 3)
        machine('grinder', m + '_ingot', m + '_ingot', m + '_dust', 1)
    machine('grinder', 'gravel', '#c:cobblestones', 'gravel')
    machine('grinder', 'sand', 'gravel', 'sand')
    machine('grinder', 'bone_meal', 'bone', 'bone_meal', 5)
    machine('strap_loom', 'strap', 'string', 'drive_strap', 2, 4)
    machine('strap_loom', 'leather', 'leather', 'drive_strap', 4)
    for m in ('iron', 'copper', 'steel', 'alloy'):
        machine('forge_hammer', m, m + '_ingot', m + '_plate')
    machine('spring_press', 'copper', 'copper_plate', 'copper_spring', 1, 2)
    machine('spring_press', 'steel', 'steel_plate', 'steel_spring', 1, 2)
    machine('spring_press', 'alloy', 'alloy_plate', 'alloy_spring', 1, 2)
    # loot, tags
    for b in BLOCKS:
        write('%s/loot_table/blocks/%s.json' % (D, b), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + b}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    for tool, mine in (('axe', [b for b in BLOCKS if b not in METAL]), ('pickaxe', METAL)):
        path = R + '/data/minecraft/tags/block/mineable/%s.json' % tool
        with open(path, encoding='utf-8') as f:
            tag = json.load(f)
        tag['values'] += [v for v in ('otherside:' + b for b in mine) if v not in tag['values']]
        write(path, tag)
    C = R + '/data/c/tags/item/'
    for m in ('iron', 'copper', 'gold'):
        write(C + 'dusts/%s.json' % m, {'values': ['otherside:%s_dust' % m]})
    for m in ('iron', 'copper', 'steel'):
        write(C + 'plates/%s.json' % m, {'values': ['otherside:%s_plate' % m]})
    write(C + 'dusts.json', {'values': ['#c:dusts/iron', '#c:dusts/copper', '#c:dusts/gold']})
    write(C + 'plates.json', {'values': ['#c:plates/iron', '#c:plates/copper', '#c:plates/steel', 'otherside:alloy_plate']})
    write(C + 'ingots/steel.json', {'values': ['otherside:steel_ingot']})
    write(C + 'ingots.json', {'values': ['#c:ingots/steel', 'otherside:alloy_ingot']})
    write(C + 'gears.json', {'values': ['otherside:wooden_gear', 'otherside:steel_gear']})


# ---------------------------------------------------------------- texts

NAMES = {
    'hand_crank': ('Manivela', 'Hand Crank', 'Segure o botão de usar para girar: torque 1, 4 de energia por segundo', 'Hold the use key to turn it: torque 1, 4 energy a second'),
    'water_wheel': ('Roda d\'Água', 'Water Wheel', 'Gira com água corrente ao lado: torque 2, 16 por segundo. Deixe livre um bloco em volta', 'Turns with running water beside it: torque 2, 16 a second. Keep a block free all round'),
    'windmill': ('Moinho de Vento', 'Windmill', 'Quanto mais alto e pior o tempo, mais força. Precisa de 5×5 livres à frente e do céu aberto', 'The higher up and the worse the weather, the stronger. Needs 5×5 free in front and open sky'),
    'expansion_furnace': ('Fornalha de Dilatação', 'Expansion Furnace', 'Torque 8, 64 por segundo. Gasta combustível e água, só enquanto usam a força dela', 'Torque 8, 64 a second. Burns fuel and water, only while its strength is used'),
    'counterweight': ('Contrapeso', 'Counterweight', 'Ponha até 8 pedras ou blocos de ferro. A corda sobe por trás e a força sai pela frente: energia = peso × altura', 'Load it with up to 8 stones or iron blocks. Wound at the back, it drives at the front: energy = weight × height'),
    'shaft': ('Eixo', 'Shaft', 'Leva o giro. Até 16 blocos não perde nada; depois, 5% a cada trecho', 'Carries turning. Nothing is lost up to 16 blocks; after that, 5% each stretch'),
    'gearbox': ('Caixa de Engrenagens', 'Gearbox', 'Leva o giro para qualquer lado, sem mudar a força', 'Takes turning round any corner, its strength unchanged'),
    'reduction_gear': ('Redutor 2:1', 'Reduction Gear 2:1', 'Entra por trás e sai pela frente com o dobro do torque e metade das voltas', 'In at the back, out at the front with twice the torque and half the turns'),
    'clutch': ('Embreagem', 'Clutch', 'Com sinal de redstone, solta o eixo', 'With a redstone signal, it lets the shaft go'),
    'drum_stand': ('Suporte de Tambor', 'Drum Stand', 'O tambor recebe corda por trás e move o que está à frente', 'The drum is wound at the back and drives what is in front'),
    'escapement': ('Escapamento', 'Escapement', 'Solta a força em pulsos. Clique para trocar o pêndulo: curto, médio, longo', 'Lets the strength go in beats. Click to change the pendulum: short, medium, long'),
    'cam_cylinder': ('Cilindro de Cames', 'Cam Cylinder', 'Cada pulso avança um passo; cada pino aciona o que está encostado nele', 'Each beat moves it a step; each pin moves what stands beside it'),
    'end_bell': ('Sino de Fim de Corda', 'End Bell', 'Encoste num suporte ou máquina: dá sinal de redstone quando restam 10% das voltas', 'Hang it on a stand or a machine: a redstone signal when 10% of the turns are left'),
    'conveyor': ('Esteira', 'Conveyor', 'Tira do recipiente de trás e entrega ao da frente', 'Takes from the container behind and gives to the one ahead'),
    'mechanical_arm': ('Braço Mecânico', 'Mechanical Arm', 'Movido por um cilindro encostado. Trilhas: 1 pega, 2 gira à direita, 3 solta, 4 volta', 'Moved by a cylinder beside it. Tracks: 1 takes, 2 turns right, 3 lets go, 4 comes back'),
    'sawmill': ('Serraria', 'Sawmill', 'Troncos viram tábuas, tábuas viram engrenagens. Torque 1', 'Logs into planks, planks into gears. Torque 1'),
    'grinder': ('Moedor', 'Grinder', 'Minério vira pó: o dobro de lingotes. Torque 1', 'Ore into dust: twice the ingots. Torque 1'),
    'strap_loom': ('Tear de Correias', 'Strap Loom', 'Linha ou couro viram correias. Torque 2', 'String or leather into straps. Torque 2'),
    'forge_hammer': ('Martelo de Forja', 'Forge Hammer', 'Lingotes viram chapas. Torque 4', 'Ingots into plates. Torque 4'),
    'spring_press': ('Prensa de Molas', 'Spring Press', 'Chapas viram molas de aço e de liga. Torque 8', 'Plates into steel and alloy springs. Torque 8'),
}
ITEMS = {
    'wooden_spring': ('Mola de Madeira', 'Wooden Spring'), 'copper_spring': ('Mola de Cobre', 'Copper Spring'), 'steel_spring': ('Mola de Aço', 'Steel Spring'), 'alloy_spring': ('Mola de Liga Especial', 'Special Alloy Spring'),
    'wooden_drum': ('Tambor de Madeira', 'Wooden Drum'), 'copper_drum': ('Tambor de Cobre', 'Copper Drum'), 'steel_drum': ('Tambor de Aço', 'Steel Drum'), 'alloy_drum': ('Tambor de Liga Especial', 'Special Alloy Drum'),
    'wooden_gear': ('Engrenagem de Madeira', 'Wooden Gear'), 'steel_gear': ('Engrenagem de Aço', 'Steel Gear'), 'drive_strap': ('Correia', 'Drive Strap'),
    'iron_dust': ('Pó de Ferro', 'Iron Dust'), 'copper_dust': ('Pó de Cobre', 'Copper Dust'), 'gold_dust': ('Pó de Ouro', 'Gold Dust'), 'alloy_blend': ('Mistura de Liga', 'Alloy Blend'),
    'steel_ingot': ('Lingote de Aço', 'Steel Ingot'), 'alloy_ingot': ('Lingote de Liga Especial', 'Special Alloy Ingot'),
    'iron_plate': ('Chapa de Ferro', 'Iron Plate'), 'copper_plate': ('Chapa de Cobre', 'Copper Plate'), 'steel_plate': ('Chapa de Aço', 'Steel Plate'), 'alloy_plate': ('Chapa de Liga Especial', 'Special Alloy Plate'),
}
M = 'message.otherside.clockwork.'
G = 'gui.otherside.clockwork.'
TEXTS = {
    'creative.otherside.section.clockwork': ('Sistema de Corda', 'Clockwork'),
    'tooltip.otherside.drum.torque': ('Torque %s', 'Torque %s'),
    'tooltip.otherside.drum.turns': ('Voltas: %s de %s', 'Turns: %s of %s'),
    'tooltip.otherside.drum.energy': ('Energia: %s de %s', 'Energy: %s of %s'),
    M + 'generator': ('Torque %s · %s de energia por segundo', 'Torque %s · %s energy a second'),
    M + 'wheel.dry': ('A roda precisa de água corrente ao lado', 'The wheel needs running water beside it'),
    M + 'wheel.blocked': ('Algo está travando a roda: deixe livre um bloco em volta', 'Something stops the wheel: keep a block free all round'),
    M + 'mill.blocked': ('As pás precisam de 5×5 livres à frente e do céu aberto', 'The sails need 5×5 free in front and open sky'),
    M + 'furnace': ('Água %s/%s · Combustível %s · Torque %s, %s por segundo', 'Water %s/%s · Fuel %s · Torque %s, %s a second'),
    M + 'stand': ('Voltas: %s de %s · Torque %s', 'Turns: %s of %s · Torque %s'),
    M + 'stand.weak': ('Voltas: %s de %s · A mola tem torque %s e só chega %s: use um redutor', 'Turns: %s of %s · The spring has torque %s and only %s arrives: use a reduction gear'),
    M + 'stand.empty': ('Sem tambor', 'No drum'),
    M + 'weight': ('Energia: %s de %s · Torque %s · Altura %s', 'Energy: %s of %s · Torque %s · Height %s'),
    M + 'weight.empty': ('Ponha até %s pedras ou blocos de ferro', 'Load it with up to %s stones or iron blocks'),
    M + 'weight.no_room': ('O peso precisa de espaço livre embaixo', 'The weight needs free room below'),
    M + 'escapement.0': ('Pêndulo curto: um pulso a cada %s ticks', 'Short pendulum: a beat every %s ticks'),
    M + 'escapement.1': ('Pêndulo médio: um pulso a cada %s ticks', 'Medium pendulum: a beat every %s ticks'),
    M + 'escapement.2': ('Pêndulo longo: um pulso a cada %s ticks', 'Long pendulum: a beat every %s ticks'),
    M + 'arm.only': ('O braço só pega: %s', 'The arm only takes: %s'),
    M + 'arm.any': ('O braço pega qualquer coisa. Clique com um item para escolher (tambor cheio: só cheios; vazio: só vazios)', 'The arm takes anything. Click with an item to choose (a wound drum: only wound ones; a spent one: only spent ones)'),
    G + 'working': ('Trabalhando', 'Working'), G + 'idle': ('Esperando material', 'Waiting for material'), G + 'no_power': ('Sem corda', 'Not wound'),
    G + 'weak': ('Torque fraco: %s de %s', 'Too weak: %s of %s'), G + 'full': ('Saída cheia', 'Output full'), G + 'beat': ('No ritmo do pêndulo', 'On the beat'), G + 'cams': ('Movida pelos cames', 'Moved by the cams'),
    G + 'needs': ('Torque %s · %s por vez', 'Torque %s · %s each'),
    G + 'drum': ('Tambor: a máquina usa a corda dele', 'Drum: the machine runs on it'),
    G + 'cam.clear': ('Tirar pinos', 'Clear pins'),
    G + 'cam.track': ('Trilha %s', 'Track %s'), G + 'cam.step': ('Passo %s', 'Step %s'),
    G + 'cam.arm.0': ('Braço: pegar', 'Arm: take'), G + 'cam.arm.1': ('Braço: girar à direita', 'Arm: turn right'), G + 'cam.arm.2': ('Braço: soltar', 'Arm: let go'), G + 'cam.arm.3': ('Braço: voltar', 'Arm: come back'),
    G + 'cam.machine.0': ('Máquina: alimentar', 'Machine: feed'), G + 'cam.machine.1': ('Máquina: trabalhar', 'Machine: work'), G + 'cam.machine.2': ('', ''), G + 'cam.machine.3': ('', ''),
}


def texts():
    for i, name in enumerate(('pt_br', 'en_us')):
        path = A + '/lang/%s.json' % name
        with open(path, encoding='utf-8') as f:
            lang = json.load(f)
        for k, v in NAMES.items():
            lang['block.otherside.' + k] = v[i]
            lang['block.otherside.%s.hint' % k] = v[2 + i]
        for k, v in ITEMS.items():
            lang['item.otherside.' + k] = v[i]
        for k, v in TEXTS.items():
            lang[k] = v[i]
        write(path, lang)


if __name__ == '__main__':
    textures()
    banner(item_textures())
    models()
    data()
    texts()
    print('ok')
