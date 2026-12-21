"""1.87.0: the Hearthlands village folk with free arms (the illager's geometry, 64x64): the guard in armour and the
builder in an apron, the builder's hammer, the Violet Birch Forest's mote of magic, and the texts. Run from the project
root, after tools/hearth_186_assets.py. Textures follow the pixel-art-minecraft skill: small palettes with hue shifting,
light from above (top rows lighter, bottom rows darker, never all four edges), clusters, no anti-aliasing."""
import colorsys
import json
import os

from PIL import Image

A = 'src/main/resources/assets/otherside'


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(base, steps=4, hue_step=8.0, value_step=0.12, sat_step=0.05):
    """Dark -> light round base; shadows lean to blue-violet, lights to warm yellow."""
    r, g, b = (v / 255.0 for v in hexrgb(base))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(steps):
        k = i - (steps - 1) / 2.0
        hh = h * 360.0
        target = 250.0 if k < 0 else 60.0
        d = ((target - hh + 180) % 360) - 180
        hh = (hh + max(-hue_step, min(hue_step, d)) * abs(k)) % 360
        cr, cg, cb = colorsys.hsv_to_rgb(hh / 360.0, min(1, max(0, s - sat_step * k)), min(1, max(0, v + value_step * k)))
        out.append((round(cr * 255), round(cg * 255), round(cb * 255)))
    return out


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')


class Skin:
    """A 64x64 skin in the illager layout, painted face by face."""

    def __init__(self):
        self.img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
        self.px = self.img.load()

    def dot(self, x, y, c):
        self.px[x, y] = tuple(c) + (255,)

    def rect(self, x, y, w, h, c):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.dot(i, j, c)

    def clear(self, x, y, w, h):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.px[i, j] = (0, 0, 0, 0)

    def face(self, x, y, w, h, shades, rows=None):
        """A face lit from above: the base, the top row one step lighter, the bottom row one darker."""
        self.rect(x, y, w, h, shades[1])
        self.rect(x, y, w, 1, shades[2])
        self.rect(x, y + h - 1, w, 1, shades[0])

    def box(self, u, v, w, h, d, shades, top=None, front=None):
        """All six faces of a cube at texture offset (u, v): w wide, h tall, d deep."""
        self.face(u + d, v, w, d, top or shades)                  # top
        self.rect(u + d + w, v, w, d, (top or shades)[0])         # bottom
        self.face(u, v + d, d, h, shades)                         # right
        self.face(u + d, v + d, w, h, front or shades)            # front
        self.face(u + d + w, v + d, d, h, shades)                 # left
        self.face(u + 2 * d + w, v + d, w, h, shades)             # back

    # where each face of the parts lies (u, v of the face's top-left corner, w, h)
    HEAD_FRONT = (8, 8, 8, 10)
    HAT = (32, 0)
    BODY = (16, 20)
    ROBE = (0, 38)
    LEG = (0, 22)
    ARM = (40, 46)

    def villager_head(self, skin):
        """The villager's bald head: brow, eyes, the big nose (its own little box)."""
        self.box(0, 0, 8, 10, 8, skin)
        fx, fy = 8, 8
        self.rect(fx + 1, fy + 3, 6, 1, (58, 40, 34))           # the one long brow
        for ex in (fx + 1, fx + 5):                             # eyes: white, then a green iris inward
            self.dot(ex, fy + 4, (234, 232, 224))
            self.dot(ex + 1, fy + 4, (50, 128, 66))
        self.rect(fx + 2, fy + 8, 4, 1, skin[0])                # the shade under the chin
        self.box(24, 0, 2, 4, 2, [skin[0], skin[1], skin[1], skin[2]])
        self.dot(27, 5, skin[0])
        self.dot(26, 5, skin[0])


def guard():
    s = Skin()
    skin = ramp('#bb8a62')
    iron = ramp('#a9adb6', 4, 6.0, 0.13)
    mail = ramp('#7d818b', 4, 6.0, 0.10)
    blue = ramp('#2f58b6', 4, 9.0, 0.12)
    gold = ramp('#d6a637', 3, 9.0, 0.14)
    leather = ramp('#6a4429', 3, 8.0, 0.10)
    s.villager_head(skin)

    # the helmet (the hat layer, 8x12x8 a little larger than the head): a kettle hat whose brim sits on the brow
    s.box(32, 0, 8, 12, 8, iron, top=[iron[1], iron[2], iron[3], iron[3]])
    for x0, w in ((32, 8), (40, 8), (48, 8), (56, 8)):          # below the brim, the face shows through
        s.clear(x0, 8 + 4, w, 8)
        s.rect(x0, 8 + 3, w, 1, iron[0])                          # the brim, in shadow underneath
        s.rect(x0, 8 + 2, w, 1, iron[3])                          # its lit edge
    # cheek guards down the sides
    s.rect(32, 12, 1, 4, iron[1])
    s.rect(39, 12, 1, 4, iron[1])
    s.rect(48, 12, 1, 4, iron[1])
    s.rect(55, 12, 1, 4, iron[1])
    s.rect(56, 12, 8, 6, iron[1])                                 # the back of the neck covered
    s.rect(56, 17, 8, 1, iron[0])
    s.dot(43, 9, gold[2])                                         # a gold boss on the brow
    s.dot(44, 9, gold[1])

    # the body: mail under the plates; the surcoat (the robe layer) over it, blue with gold, to mid-thigh
    s.box(16, 20, 8, 12, 6, mail)
    s.rect(22, 27, 8, 6, iron[2])                                 # the breastplate
    s.rect(22, 27, 8, 1, iron[3])
    s.rect(22, 32, 8, 1, iron[1])
    s.box(0, 38, 8, 20, 6, mail)
    fx, fy, fw = 6, 44, 8
    for x0, w in ((0, 6), (6, 8), (14, 6), (20, 8)):
        s.clear(x0, fy + 15, w, 5)                                # below mid-thigh the legs show
    for x0 in (6, 20):                                            # front and back: the blue surcoat
        s.rect(x0 + 1, fy, 6, 15, blue[1])
        s.rect(x0 + 1, fy, 6, 1, blue[2])
        s.rect(x0 + 1, fy + 12, 6, 3, blue[0])
        s.rect(x0, fy, 1, 15, gold[0])
        s.rect(x0 + 7, fy, 1, 15, gold[1])
        s.rect(x0 + 1, fy + 14, 6, 1, gold[0])
        s.rect(x0, fy + 9, 8, 1, leather[1])                      # the belt
        s.dot(x0 + 3, fy + 9, gold[2])
        s.dot(x0 + 4, fy + 9, gold[1])
    for (dx, dy, c) in ((3, 3, 2), (4, 3, 1), (2, 4, 1), (3, 4, 2), (4, 4, 1), (5, 4, 0), (3, 5, 1), (4, 5, 0)):
        s.dot(fx + dx, fy + dy, gold[c])                          # a gold sun on the chest
    s.rect(0, 38, 28, 6, mail[2])                                 # shoulders (the robe's top), lit

    # legs: iron greaves over mail, a lit knee, dark boots
    s.box(0, 22, 4, 12, 4, mail)
    for x0 in (0, 4, 8, 12):
        s.rect(x0, 26 + 4, 4, 4, iron[2])
        s.rect(x0, 26 + 4, 4, 1, iron[3])
        s.rect(x0, 26 + 8, 4, 4, leather[0])
        s.rect(x0, 26 + 8, 4, 1, leather[1])

    # arms: mail sleeves, iron pauldrons on top, leather gloves
    s.box(40, 46, 4, 12, 4, mail)
    for x0 in (40, 44, 48, 52):
        s.rect(x0, 50, 4, 3, iron[2])
        s.rect(x0, 50, 4, 1, iron[3])
        s.rect(x0, 50 + 9, 4, 3, leather[1])
        s.rect(x0, 50 + 11, 4, 1, leather[0])
    s.rect(44, 46, 4, 4, iron[3])
    s.rect(48, 46, 4, 4, leather[0])
    return s.img


def builder():
    s = Skin()
    skin = ramp('#bf8d64')
    linen = ramp('#c9b48a', 4, 8.0, 0.10)
    cloth = ramp('#4d5a74', 4, 8.0, 0.10)
    apron = ramp('#7a4e2c', 4, 8.0, 0.11)
    cap = ramp('#d78a2c', 4, 9.0, 0.12)
    iron = ramp('#9aa0aa', 3, 6.0, 0.13)
    s.villager_head(skin)

    # a work cap (the hat layer): crown and a peak over the brow; the rest open
    s.box(32, 0, 8, 12, 8, cap, top=[cap[1], cap[2], cap[3], cap[3]])
    for x0, w in ((32, 8), (40, 8), (48, 8), (56, 8)):
        s.clear(x0, 8 + 3, w, 9)
        s.rect(x0, 8 + 2, w, 1, cap[0])
    s.rect(40, 10, 8, 1, cap[3])                                  # the peak catches the light
    s.dot(43, 9, cap[0])                                          # stitching
    s.dot(44, 9, cap[0])

    # the shirt (body), sleeves rolled to the elbow; the apron (robe layer) in front, straps behind
    s.box(16, 20, 8, 12, 6, linen)
    s.box(0, 38, 8, 20, 6, apron)
    s.clear(0, 38, 28, 6)                                         # no top or bottom to the apron
    s.clear(0, 44, 6, 20)                                         # nor sides
    s.clear(14, 44, 6, 20)
    s.clear(20, 44, 8, 20)                                        # the back: only the crossed straps
    for i in range(8):
        s.dot(20 + i, 44 + i, apron[1])
        s.dot(27 - i, 44 + i, apron[1])
    s.rect(20, 52, 8, 1, apron[0])
    fx, fy = 6, 44
    s.clear(fx, fy + 16, 8, 4)                                    # the apron ends at the knee
    s.clear(fx, fy, 1, 3)                                         # its bib, narrower at the top
    s.clear(fx + 7, fy, 1, 3)
    s.rect(fx + 2, fy + 7, 4, 3, apron[0])                        # the pocket, a chisel and a pencil in it
    s.rect(fx + 2, fy + 7, 4, 1, apron[2])
    s.dot(fx + 3, fy + 6, iron[2])
    s.dot(fx + 3, fy + 5, iron[1])
    s.dot(fx + 5, fy + 6, (226, 196, 76))
    s.rect(fx, fy + 11, 8, 1, apron[3])                           # a stitched hem line, lit
    s.dot(fx + 7, fy + 12, iron[1])                               # a ring for the hammer

    # trousers and boots
    s.box(0, 22, 4, 12, 4, cloth)
    for x0 in (0, 4, 8, 12):
        s.rect(x0, 26 + 9, 4, 3, apron[0])
        s.rect(x0, 26 + 9, 4, 1, apron[1])

    # arms: the sleeve rolled up (a light band), bare forearms, the hands
    s.box(40, 46, 4, 12, 4, skin)
    for x0 in (40, 44, 48, 52):
        s.rect(x0, 50, 4, 4, linen[1])
        s.rect(x0, 50, 4, 1, linen[2])
        s.rect(x0, 54, 4, 1, linen[3])
    s.rect(44, 46, 4, 4, linen[2])
    return s.img


def hammer():
    """A builder's hammer, 16x16: the handle rising from the bottom left, the iron head across its top end at right
    angles (the claw at the top left, the striking face at the bottom right, in shadow), lit from the top left."""
    iron = ramp('#9ea4ad', 4, 6.0, 0.14)
    wood = ramp('#8a5a33', 3, 8.0, 0.12)
    rows = [
        '................',
        '.....bb.........',
        '....bddb........',
        '....bdddb.......',
        '.....bddcb......',
        '......bcccb.....',
        '.......Wbccab...',
        '......wW.bcaab..',
        '.....wW...baaa..',
        '....wW.....aa...',
        '...wW...........',
        '..wW............',
        '.wW.............',
        '.kW.............',
        '.k..............',
        '................',
    ]
    pal = {'a': iron[0], 'b': iron[1], 'c': iron[2], 'd': iron[3], 'w': wood[2], 'W': wood[1], 'k': wood[0]}
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, row
        for x, ch in enumerate(row):
            if ch in pal:
                img.putpixel((x, y), tuple(pal[ch]) + (255,))
    return img


def mote(frame):
    """The mote of magic, 8x8, three frames: a dot, a small cross, a four-pointed star (tinted in game)."""
    img = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    core = (255, 255, 255, 255)
    soft = (255, 255, 255, 150)
    faint = (255, 255, 255, 70)
    pts = {
        0: [((3, 3), core), ((4, 3), core), ((3, 4), core), ((4, 4), core)],
        1: [((3, 3), core), ((4, 3), core), ((3, 4), core), ((4, 4), core),
            ((3, 2), soft), ((4, 5), soft), ((2, 4), soft), ((5, 3), soft)],
        2: [((3, 3), core), ((4, 3), core), ((3, 4), core), ((4, 4), core),
            ((3, 2), core), ((4, 5), core), ((2, 4), core), ((5, 3), core),
            ((3, 1), soft), ((4, 6), soft), ((1, 4), soft), ((6, 3), soft),
            ((3, 0), faint), ((4, 7), faint), ((0, 4), faint), ((7, 3), faint)],
    }
    for (x, y), c in pts[frame]:
        img.putpixel((x, y), c)
    return img


os.makedirs(A + '/textures/entity', exist_ok=True)
guard().save(A + '/textures/entity/hearth_guard.png')
builder().save(A + '/textures/entity/hearth_builder.png')
hammer().save(A + '/textures/item/builder_hammer.png')
write(A + '/models/item/builder_hammer.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'otherside:item/builder_hammer'}})
os.makedirs(A + '/textures/particle', exist_ok=True)
frames = []
for i in (0, 1, 2, 1):
    name = 'violet_mote_%d' % len(frames)
    mote(i).save(A + '/textures/particle/%s.png' % name)
    frames.append('otherside:' + name)
write(A + '/particles/violet_mote.json', {'textures': frames})

TEXT = {
    'entity.otherside.hearth_builder': ('Construtor da Vila', 'Village Builder'),
    'item.otherside.builder_hammer': ('Martelo de Construtor', "Builder's Hammer"),
}
for i, name in enumerate(('pt_br', 'en_us')):
    path = A + '/lang/%s.json' % name
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for key, value in TEXT.items():
        lang[key] = value[i]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(lang, f, ensure_ascii=False, indent=2)
        f.write('\n')
print('ok')
