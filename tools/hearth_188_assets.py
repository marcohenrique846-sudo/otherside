"""1.88.0: the Violet Birch Forest made richer: better leaves (and the glowing ones, animated), the giant dark violet
crystals, three flowers of its own, the aura's soft globe of light; and the texts. Run from the project root after
tools/hearth_186_assets.py and tools/hearth_187_assets.py (it redraws the violet leaves). Textures follow the
pixel-art-minecraft skill: small palettes with hue shifting, light from the top left, clusters, no anti-aliasing."""
import colorsys
import json
import math
import os
import random

from PIL import Image

R = 'src/main/resources'
A = R + '/assets/otherside'
D = R + '/data/otherside'


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(base, steps=5, hue_step=9.0, value_step=0.13, sat_step=0.06):
    """Dark -> light round base; shadows lean to blue-violet, lights to warm pink-yellow."""
    r, g, b = (v / 255.0 for v in hexrgb(base))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(steps):
        k = i - (steps - 1) / 2.0
        hh = h * 360.0
        target = 250.0 if k < 0 else 40.0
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


def matrix(rows, pal):
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == len(rows[0]), (y, row)
        for x, ch in enumerate(row):
            c = pal.get(ch)
            if c is not None:
                img.putpixel((x, y), tuple(c[:3]) + ((c[3],) if len(c) > 3 else (255,)))
    return img


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ---------------------------------------------------------------- the leaves

LEAF = ramp('#ab8ce8')          # deep gap, shadow, base, light, glint
GLOW = ramp('#e2b8ff', value_step=0.08)


def leaf_grid(seed):
    """Leaves as small lit ovals scattered (wrapping) over a deep shadow: each leaf light on its top left, shaded on
    its bottom right; where no leaf covers the gap, a hole right through (the block is cutout)."""
    rnd = random.Random(seed)
    w = 16
    grid = [['.'] * w for _ in range(w)]
    leaf = ['.dc', 'dcb', 'cb.']
    side = ['dc.', 'dcb', '.bb']
    big = ['.dd.', 'dccb', 'dcbb', '.bb.']
    spots = []
    while len(spots) < 24:
        p = (rnd.randrange(w), rnd.randrange(w))
        # spread out: no two leaves' corners within two pixels (wrapping)
        if all(min(abs(p[0] - q[0]), w - abs(p[0] - q[0])) + min(abs(p[1] - q[1]), w - abs(p[1] - q[1])) > 2 for q in spots):
            spots.append(p)
    rnd.shuffle(spots)
    for n, (cx, cy) in enumerate(spots):
        shape = big if n % 4 == 0 else leaf if n % 2 else side
        for dy, row in enumerate(shape):
            for dx, ch in enumerate(row):
                if ch != '.':
                    x, y = (cx + dx) % w, (cy + dy) % w
                    # a leaf laid over another keeps the other's light edge only where it is in front
                    grid[y][x] = ch
        if n % 4 == 1:
            grid[cy % w][(cx + 1) % w] = 'e'
    # the gaps: deep shade next to leaves, holes where the gap is wide
    for y in range(w):
        for x in range(w):
            if grid[y][x] == '.':
                near = sum(grid[(y + dy) % w][(x + dx) % w] not in '.a' for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                grid[y][x] = 'a' if near >= 2 else '.'
    return grid


def leaves():
    pal = {'a': LEAF[0], 'b': LEAF[1], 'c': LEAF[2], 'd': LEAF[3], 'e': LEAF[4]}
    return matrix([''.join(r) for r in leaf_grid(7)], pal)


def glowing_leaves():
    """The glowing leaves: the same leaves, every third one lit from within (pink-white core, lavender rim), the glow
    breathing over four frames."""
    grid = leaf_grid(11)
    frames = []
    for f, k in enumerate((0.0, 0.45, 1.0, 0.45)):
        lit = [GLOW[min(4, i + (1 if k > 0.7 else 0))] for i in range(5)]
        pal = {'a': LEAF[0], 'b': LEAF[2] if k > 0.3 else LEAF[1], 'c': lit[2], 'd': lit[3], 'e': (255, 250, 255)}
        frames.append(matrix([''.join(r) for r in grid], pal))
    sheet = Image.new('RGBA', (16, 64))
    for i, fr in enumerate(frames):
        sheet.paste(fr, (0, i * 16))
    return sheet


save(leaves(), A + '/textures/block/violet_birch_leaves.png')
save(glowing_leaves(), A + '/textures/block/glowing_violet_birch_leaves.png')
write(A + '/textures/block/glowing_violet_birch_leaves.png.mcmeta', {'animation': {'frametime': 9, 'interpolate': True}})

# ---------------------------------------------------------------- the crystals


def crystal(base, seed, core=False):
    """Cut facets: cells round scattered points (wrapping), each a flat
    shade; the seam between two shards a shade darker, the left rim of each shard lit, a glint at its top."""
    pal = ramp(base, steps=6, value_step=0.11)
    rnd = random.Random(seed)
    pts = [(rnd.uniform(0, 16), rnd.uniform(0, 16)) for _ in range(6)]
    shade = [rnd.choice((2, 2, 3, 3)) for _ in pts]
    img = Image.new('RGBA', (16, 16))

    def cell(x, y):
        best, second, bi = 99.0, 99.0, 0
        for i, (px, py) in enumerate(pts):
            dx = min(abs(x - px), 16 - abs(x - px))
            dy = min(abs(y - py), 16 - abs(y - py))
            d = math.hypot(dx, dy)
            if d < best:
                second, best, bi = best, d, i
            elif d < second:
                second = d
        return bi, second - best

    for y in range(16):
        for x in range(16):
            i, edge = cell(x + 0.5, y + 0.5)
            s = shade[i]
            px, py = pts[i]
            dx = (x + 0.5 - px + 8) % 16 - 8
            dy = (y + 0.5 - py + 8) % 16 - 8
            # a cut gem: the facet's top-left half catches the light, its bottom-right half is in shade
            s = s + (1 if dx + dy < 0 else -1)
            if edge < 0.6:
                s = 1 if dx + dy >= 0 else 4
            img.putpixel((x, y), pal[s] + (255,))
    for (px, py) in pts[:4]:
        img.putpixel((int(px - 1) % 16, int(py - 1) % 16), pal[5] + (255,))
    if core:
        for (px, py) in pts[:3]:
            img.putpixel((int(px) % 16, int(py + 1) % 16), (240, 255, 255, 255))
    return img


save(crystal('#4a2490', 3), A + '/textures/block/violet_crystal.png')
save(crystal('#9a5cf0', 5, core=True), A + '/textures/block/glowing_violet_crystal.png')

# ---------------------------------------------------------------- the flowers

STEM = ramp('#4f9a6a', steps=3)
BELL = ramp('#9c6ad8')
STAR = ramp('#e6e2f5')
CYAN = ramp('#58d6e6')

LILAC_BELL = [
    '................',
    '................',
    '.......ss.......',
    '......s..ss.....',
    '.....s.....s....',
    '....dc.....cd...',
    '...dccb...dccb..',
    '...cccb...cccb..',
    '...bbab...bbab..',
    '....aa..s..aa...',
    '........s.......',
    '.......dcd......',
    '......dcccb.....',
    '......bccbb..l..',
    '.......aa.s.l...',
    '..........ss....',
]
STAR_LILY = [
    '................',
    '......e.........',
    '.....ede........',
    '..edd.d.dde.....',
    '...dddkddd......',
    '....ckkkc.......',
    '...dddkddd......',
    '..cb..d..bc.....',
    '.....cbc........',
    '......s.........',
    '......s...l.....',
    '..l...s..ll.....',
    '..ll..s.ll......',
    '...llss.l.......',
    '.....ss.........',
    '......s.........',
]
AURA_BLOOM = [
    '................',
    '....w.....w.....',
    '...wkw...wkw....',
    '....k..w..k.....',
    '.....k.k.k......',
    '..w..kkkkk..w...',
    '.wkkkkcccckkkw..',
    '..w..bcccb..w...',
    '......bbb.......',
    '.......s........',
    '...l...s........',
    '...ll..s...l....',
    '....ll.s..ll....',
    '.....lss.l......',
    '.......sl.......',
    '.......s........',
]
fpal = {'s': STEM[1], 'l': STEM[2]}
save(matrix(LILAC_BELL, dict(fpal, a=BELL[0], b=BELL[1], c=BELL[2], d=BELL[3])), A + '/textures/block/lilac_bell.png')
save(matrix(STAR_LILY, dict(fpal, b=STAR[1], c=STAR[2], d=STAR[3], e=STAR[4], k=CYAN[3])), A + '/textures/block/star_lily.png')
save(matrix(AURA_BLOOM, dict(fpal, b=CYAN[1], c=CYAN[2], k=CYAN[3], w=(236, 255, 255))), A + '/textures/block/aura_bloom.png')

# ---------------------------------------------------------------- the aura's globe (white: the particle tints it)

glob = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        r = math.hypot(x + 0.5 - 8, y + 0.5 - 8) / 8.0
        if r < 1.0:
            a = (1.0 - r) ** 1.6
            a = round(a * 4) / 4.0          # four steps of light, as a pixel glow
            glob.putpixel((x, y), (255, 255, 255, int(a * 255)))
save(glob, A + '/textures/particle/violet_aura.png')
write(A + '/particles/violet_aura.json', {'textures': ['otherside:violet_aura']})

# ---------------------------------------------------------------- the guard's and the builder's clothes
# Overlays in the vanilla villager's layout (64x64), drawn over the villager's own skin and robe (the model is the
# villager's, with free arms: the sleeve is the crossed arms' 4x8x4 box at 44,22, the hand a 4x4x4 box at 44,38).


class VSkin:
    def __init__(self):
        self.img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def rect(self, x, y, w, h, c):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.img.putpixel((i, j), tuple(c[:3]) + (255,))

    def dot(self, x, y, c):
        self.img.putpixel((x, y), tuple(c[:3]) + (255,))

    def ring(self, u, v, w, h, d, y0, y1, c, faces=(0, 1, 2, 3)):
        """Rows y0..y1 (exclusive, from the top of the side faces) of a box's four sides."""
        xs = [(u, d), (u + d, w), (u + d + w, d), (u + 2 * d + w, w)]
        for f in faces:
            x, ww = xs[f]
            self.rect(x, v + d + y0, ww, y1 - y0, c)


STEEL = ramp('#9aa3b0', value_step=0.12)
BLUE = ramp('#3d5fc4')
GOLD = ramp('#e0b84a')
LEATHER = ramp('#7a5034')
LINEN = ramp('#d8c8a4', value_step=0.08)
ORANGE = ramp('#e8902c')


def guard_overlay():
    s = VSkin()
    # the helmet (the hat box, 8x10x8 at 32,0): a steel cap over the top half of the head, a brim band, a nose guard
    s.rect(40, 0, 8, 8, STEEL[3])
    for x in range(40, 48):
        s.dot(x, 0, STEEL[4])
    s.dot(43, 3, STEEL[4]); s.dot(44, 3, STEEL[4]); s.dot(43, 4, GOLD[3]); s.dot(44, 4, GOLD[3])
    s.ring(32, 0, 8, 10, 8, 0, 3, STEEL[2])
    s.ring(32, 0, 8, 10, 8, 0, 1, STEEL[3])
    s.ring(32, 0, 8, 10, 8, 3, 4, STEEL[1])
    s.rect(43, 12, 2, 3, STEEL[2])                 # nose guard down the front
    s.dot(43, 12, STEEL[3])
    s.rect(32, 12, 2, 3, STEEL[1]); s.rect(38, 12, 2, 3, STEEL[1])   # cheek plates at the sides
    s.rect(48, 12, 2, 3, STEEL[1]); s.rect(54, 12, 2, 3, STEEL[1])
    # the surcoat over the robe (the jacket box, 8x20x6 at 0,38): mail at the sides, a blue tabard with gold trim before
    # and behind, the village's sun on the chest, a belt
    s.ring(0, 38, 8, 20, 6, 0, 10, STEEL[2])
    for y in range(44, 54):
        for x in list(range(0, 6)) + list(range(14, 20)):
            if (x + y) % 2 == 0:
                s.dot(x, y, STEEL[1])
    s.rect(6, 38, 8, 6, STEEL[3])                  # the shoulders (the top of the jacket)
    for x0 in (6, 20):
        s.rect(x0, 44, 8, 15, BLUE[2])
        s.rect(x0, 44, 1, 15, GOLD[2]); s.rect(x0 + 7, 44, 1, 15, GOLD[1])
        s.rect(x0, 58, 8, 1, GOLD[2])
        s.rect(x0 + 1, 44, 6, 1, BLUE[3])
        s.rect(x0 + 1, 57, 6, 1, BLUE[1])
    s.rect(9, 46, 2, 4, GOLD[3]); s.rect(8, 47, 4, 2, GOLD[3]); s.dot(9, 47, GOLD[4])   # the sun
    s.ring(0, 38, 8, 20, 6, 8, 9, LEATHER[1]); s.dot(10, 52, GOLD[3])                    # belt and buckle
    s.rect(6, 59, 8, 5, STEEL[1]); s.rect(20, 59, 8, 5, STEEL[1])                        # mail skirt below
    for x in range(6, 14, 2):
        s.dot(x, 63, STEEL[0])
    # mail sleeves with a pauldron on top (the sleeve box, 4x8x4 at 44,22)
    s.rect(48, 22, 4, 4, STEEL[3])
    s.ring(44, 22, 4, 8, 4, 0, 3, STEEL[3])
    s.ring(44, 22, 4, 8, 4, 0, 1, STEEL[4])
    s.ring(44, 22, 4, 8, 4, 3, 8, STEEL[2])
    for y in range(29, 34):
        for x in range(44, 60):
            if (x + y) % 2 == 0:
                s.dot(x, y, STEEL[1])
    # gauntlets (the hand box, 4x4x4 at 44,38)
    s.ring(44, 38, 4, 4, 4, 0, 4, LEATHER[1])
    s.ring(44, 38, 4, 4, 4, 0, 1, STEEL[2])
    s.rect(52, 38, 4, 4, LEATHER[0])
    # greaves and boots on the shins (the legs, 4x12x4 at 0,22)
    s.ring(0, 22, 4, 12, 4, 7, 10, STEEL[2])
    s.ring(0, 22, 4, 12, 4, 7, 8, STEEL[3])
    s.ring(0, 22, 4, 12, 4, 10, 12, LEATHER[0])
    s.rect(8, 22, 4, 4, LEATHER[0])
    return s.img


def builder_overlay():
    s = VSkin()
    # a work cap (the hat box): orange crown, darker band, a peak at the front
    s.rect(40, 0, 8, 8, ORANGE[3])
    for x in range(40, 48):
        s.dot(x, 0, ORANGE[4])
    s.ring(32, 0, 8, 10, 8, 0, 2, ORANGE[2])
    s.ring(32, 0, 8, 10, 8, 0, 1, ORANGE[3])
    s.ring(32, 0, 8, 10, 8, 2, 3, ORANGE[0])
    s.rect(41, 11, 6, 1, ORANGE[1])
    # a leather apron before the robe, a pocket with a chisel and a pencil, straps over the shoulders; a tool belt
    s.rect(6, 38, 8, 6, LINEN[2])                  # a linen shirt at the shoulders
    s.rect(7, 38, 1, 6, LEATHER[1]); s.rect(12, 38, 1, 6, LEATHER[1])
    s.rect(7, 44, 6, 15, LEATHER[2])
    s.rect(7, 44, 1, 15, LEATHER[3]); s.rect(12, 44, 1, 15, LEATHER[1])
    s.rect(7, 58, 6, 1, LEATHER[0])
    s.rect(8, 51, 4, 3, LEATHER[1]); s.rect(8, 51, 4, 1, LEATHER[3])
    s.dot(9, 50, STEEL[3]); s.dot(10, 50, (230, 200, 80))
    s.ring(0, 38, 8, 20, 6, 6, 7, LEATHER[0])
    s.dot(2, 45, STEEL[2]); s.dot(2, 46, LEATHER[3]); s.dot(2, 47, LEATHER[3])   # a hammer loop at the side
    s.rect(21, 38, 1, 6, LEATHER[1]); s.rect(26, 38, 1, 6, LEATHER[1])         # the straps cross at the back
    s.dot(23, 46, LEATHER[1]); s.dot(24, 46, LEATHER[1]); s.dot(22, 45, LEATHER[1]); s.dot(25, 45, LEATHER[1])
    # sleeves rolled up to the elbow (a linen cuff), work gloves
    s.ring(44, 22, 4, 8, 4, 5, 7, LINEN[2])
    s.ring(44, 22, 4, 8, 4, 5, 6, LINEN[3])
    s.ring(44, 38, 4, 4, 4, 0, 4, LEATHER[2])
    s.ring(44, 38, 4, 4, 4, 0, 1, LEATHER[3])
    s.rect(52, 38, 4, 4, LEATHER[1])
    # boots
    s.ring(0, 22, 4, 12, 4, 8, 12, LEATHER[1])
    s.ring(0, 22, 4, 12, 4, 8, 9, LEATHER[2])
    s.rect(8, 22, 4, 4, LEATHER[0])
    return s.img


save(guard_overlay(), A + '/textures/entity/hearth_guard.png')
save(builder_overlay(), A + '/textures/entity/hearth_builder.png')

# ---------------------------------------------------------------- blocks, items, loot and tags

for name in ('glowing_violet_birch_leaves',):
    write(A + '/blockstates/%s.json' % name, {'variants': {'': {'model': 'otherside:block/' + name}}})
    write(A + '/models/block/%s.json' % name, {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped',
                                               'textures': {'all': 'otherside:block/' + name}})
    write(A + '/models/item/%s.json' % name, {'parent': 'otherside:block/' + name})
for name in ('violet_crystal', 'glowing_violet_crystal'):
    write(A + '/blockstates/%s.json' % name, {'variants': {'': {'model': 'otherside:block/' + name}}})
    write(A + '/models/block/%s.json' % name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'otherside:block/' + name}})
    write(A + '/models/item/%s.json' % name, {'parent': 'otherside:block/' + name})
    write(D + '/loot_table/blocks/%s.json' % name, {'type': 'minecraft:block', 'pools': [{
        'bonus_rolls': 0.0, 'rolls': 1.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
        'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + name}]}]})
FLOWERS = ('lilac_bell', 'star_lily', 'aura_bloom')
for name in FLOWERS:
    write(A + '/blockstates/%s.json' % name, {'variants': {'': {'model': 'otherside:block/' + name}}})
    write(A + '/models/block/%s.json' % name, {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout',
                                               'textures': {'cross': 'otherside:block/' + name}})
    write(A + '/models/item/%s.json' % name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:block/' + name}})
    write(D + '/loot_table/blocks/%s.json' % name, {'type': 'minecraft:block', 'pools': [{
        'bonus_rolls': 0.0, 'rolls': 1.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
        'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + name}]}]})

with open(D + '/loot_table/blocks/violet_birch_leaves.json', encoding='utf-8') as f:
    loot = f.read()
write(D + '/loot_table/blocks/glowing_violet_birch_leaves.json',
      json.loads(loot.replace('"otherside:violet_birch_leaves"', '"otherside:glowing_violet_birch_leaves"')))


def add_tag(path, values):
    full = R + '/data/minecraft/tags/' + path + '.json'
    tag = {'replace': False, 'values': []}
    if os.path.exists(full):
        with open(full, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(full, tag)


add_tag('block/leaves', ['otherside:glowing_violet_birch_leaves'])
add_tag('item/leaves', ['otherside:glowing_violet_birch_leaves'])
add_tag('block/mineable/hoe', ['otherside:glowing_violet_birch_leaves'])
add_tag('block/mineable/pickaxe', ['otherside:violet_crystal', 'otherside:glowing_violet_crystal'])
add_tag('block/small_flowers', ['otherside:' + n for n in FLOWERS])
add_tag('item/small_flowers', ['otherside:' + n for n in FLOWERS])

# ---------------------------------------------------------------- texts

TEXTS = {
    'block.otherside.glowing_violet_birch_leaves': ('Folhas de Bétula Violeta Brilhantes', 'Glowing Violet Birch Leaves'),
    'block.otherside.violet_crystal': ('Cristal Violeta', 'Violet Crystal'),
    'block.otherside.glowing_violet_crystal': ('Cristal Violeta Brilhante', 'Glowing Violet Crystal'),
    'block.otherside.lilac_bell': ('Sino-Lilás', 'Lilac Bell'),
    'block.otherside.star_lily': ('Lírio-Estrela', 'Star Lily'),
    'block.otherside.aura_bloom': ('Flor-da-Aura', 'Aura Bloom'),
}
# the merchants' panel: their moods, and what they say (by nature, or by the moment)
MOODS = {
    'happy': ('Contente', 'Happy'), 'content': ('Satisfeito', 'Content'), 'calm': ('Sereno', 'Calm'),
    'annoyed': ('Aborrecido', 'Annoyed'), 'worried': ('Preocupado', 'Worried'), 'scared': ('Com medo', 'Scared'),
    'sleepy': ('Com sono', 'Sleepy'), 'thrilled': ('Animado', 'Thrilled'),
}
for k, v in MOODS.items():
    TEXTS['villager.otherside.mood.' + k] = v
LINES = {
    'line.cheerful': [('Que dia lindo! Pra você eu faço desconto.', 'What a lovely day! For you, a discount.'),
                      ('Olha só quem chegou! Hoje tem promoção.', 'Look who it is! There is a sale on today.'),
                      ('Leve o que quiser, o preço é de amigo!', 'Take what you like, friends\' prices!')],
    'line.friendly': [('Bem-vindo! Dá uma olhada.', 'Welcome! Have a look.'),
                      ('Bom te ver por aqui.', 'Good to see you here.'),
                      ('Precisa de alguma coisa?', 'Need anything?')],
    'line.calm': [('Hm. Pode escolher.', 'Hm. Take your pick.'), ('O de sempre?', 'The usual?'), ('Sem pressa.', 'No hurry.')],
    'line.grumpy': [('Que foi? Vai comprar ou só olhar?', 'What? Buying or just looking?'),
                    ('O preço é esse e pronto.', 'That is the price, and that is that.'),
                    ('Hunf. Tá tudo caro, eu sei.', 'Hmph. Everything is dear, I know.')],
    'line.stressed': [('Rápido, rápido, tenho mil coisas pra fazer!', 'Quick, quick, I have a thousand things to do!'),
                      ('Ai, não me apressa... e não pechincha!', 'Oh, do not rush me... and do not haggle!'),
                      ('Com essa obra toda, tudo subiu de preço.', 'With all this building, prices went up.')],
    'say.happy': [('Hoje tudo dá certo!', 'Everything is going right today!'), ('Que alegria te ver!', 'So glad to see you!'),
                  ('A vila tá crescendo tão bonita...', 'The village is growing so fine...')],
    'say.content': [('Tá tudo em paz por aqui.', 'All is well round here.'), ('Gosto desta vila.', 'I like this village.'),
                    ('Mais um dia bom.', 'Another good day.')],
    'say.calm': [('Tudo no seu tempo.', 'All in good time.'), ('Hm.', 'Hm.'), ('O vento tá bom hoje.', 'Nice wind today.')],
    'say.annoyed': [('Esse barulho de martelo o dia inteiro...', 'That hammering all day long...'),
                    ('Hunf.', 'Hmph.'), ('Não tenho o dia todo.', 'I have not got all day.')],
    'say.worried': [('Será que vai dar tudo certo?', 'Will it all turn out well?'),
                    ('Tanta coisa pra fazer...', 'So much to do...'), ('Ai, ai, ai.', 'Oh dear, oh dear.')],
    'say.scared': [('Tem um monstro ali! Chama os guardas!', 'There is a monster there! Call the guards!'),
                   ('Não me deixa sozinho!', 'Do not leave me alone!'), ('Socorro!', 'Help!')],
    'say.sleepy': [('*bocejo* Já é tarde...', '*yawn* It is late...'), ('Volta amanhã, tá?', 'Come back tomorrow, yes?'),
                   ('Só mais uma troca e eu vou dormir.', 'One more trade and then bed.')],
    'say.thrilled': [('Negócio fechado! Volte sempre!', 'Deal! Come back any time!'),
                     ('Com isso a vila vai crescer!', 'With this the village will grow!'),
                     ('Você é meu cliente favorito!', 'You are my favourite customer!')],
}
for k, lines in LINES.items():
    for n, v in enumerate(lines):
        TEXTS['villager.otherside.%s.%d' % (k, n)] = v
for i, name in enumerate(('pt_br', 'en_us')):
    path = A + '/lang/%s.json' % name
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for key, value in TEXTS.items():
        lang[key] = value[i]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(lang, f, ensure_ascii=False, indent=2)
        f.write('\n')
print('ok')
