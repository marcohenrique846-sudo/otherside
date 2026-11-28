# The combat mode's weapons: 16x16 pixel-art textures (Minecraft style), item models, recipes and the swords tag.
# Run from the repo root: python tools/combat_weapons.py
import json, math, os
from PIL import Image

ROOT = 'src/main/resources'
TEX = ROOT + '/assets/otherside/textures/item'
MODELS = ROOT + '/assets/otherside/models/item'
RECIPES = ROOT + '/data/otherside/recipe'

OUTLINE = (30, 28, 34, 255)
STEEL = [(242, 244, 250, 255), (205, 210, 220, 255), (150, 156, 170, 255), (96, 101, 116, 255)]
WOOD = [(150, 104, 62, 255), (112, 76, 44, 255), (74, 50, 30, 255)]
GRIP = [(96, 58, 40, 255), (66, 38, 26, 255)]
GOLD = [(250, 214, 110, 255), (214, 160, 56, 255), (150, 104, 34, 255)]
IRON_DARK = [(120, 124, 136, 255), (80, 82, 92, 255)]


def seg(px, py, ax, ay, bx, by):
    """Distance from (px, py) to the segment a-b, the position t along it and which side of it (+1 / -1)."""
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / l2))
    cx, cy = ax + t * dx, ay + t * dy
    side = 1 if (dx * (py - ay) - dy * (px - ax)) > 0 else -1
    return math.hypot(px - cx, py - cy), t, side


def weapon(parts):
    """parts: a list of (a, b, radius(t), palette, kind) drawn in order; then a dark outline around everything."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for a, b, radius, pal, kind in parts:
        for y in range(16):
            for x in range(16):
                d, t, side = seg(x + 0.5, y + 0.5, a[0], a[1], b[0], b[1])
                r = radius(t)
                if r <= 0 or d > r:
                    continue
                if kind == 'blade':
                    # light on one edge, a bright fuller down the middle, dark on the other edge
                    if d < r * 0.35:
                        c = pal[0]
                    elif side > 0:
                        c = pal[1]
                    else:
                        c = pal[2] if d < r * 0.8 else pal[3]
                elif kind == 'grip':
                    c = pal[(x + y) % 2]
                else:
                    c = pal[0] if side > 0 and d < r * 0.6 else pal[1] if d < r * 0.8 else pal[min(2, len(pal) - 1)]
                px[x, y] = c
    out = img.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] > 0
                                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = OUTLINE
    return out


def cross(c, half, angle):
    """A crossguard: a short bar across the weapon at c."""
    nx, ny = math.cos(angle), math.sin(angle)
    return (c[0] - nx * half, c[1] - ny * half), (c[0] + nx * half, c[1] + ny * half)


def const(r):
    return lambda t: r


def taper(r0, r1, tip=0.82):
    """Wide at the guard, narrowing, then to a point over the last part."""
    return lambda t: (r0 + (r1 - r0) * t) * (1.0 if t < tip else max(0.0, 1.0 - (t - tip) / (1.0 - tip)) * 0.9 + 0.1)


PERP = math.radians(45)  # across a blade that runs from the bottom-left to the top-right

textures = {}

# Longsword: a long, slender two-handed blade, an iron guard, a long leather grip, a gold pommel
g = (4.6, 11.4)
textures['longsword'] = weapon([
    ((1.6, 14.4), g, const(0.75), GRIP, 'grip'),
    ((1.3, 14.7), (1.9, 14.1), const(1.0), GOLD, 'metal'),
    (g, (15.0, 1.0), taper(1.25, 0.95, 0.86), STEEL, 'blade'),
    (*cross(g, 2.6, PERP), const(0.8), GOLD, 'metal'),
])

# Greatsword: a huge, wide blade, a heavy gold guard, a short grip
g = (5.0, 11.0)
textures['greatsword'] = weapon([
    ((2.0, 14.0), g, const(0.8), GRIP, 'grip'),
    ((1.4, 14.6), (2.2, 13.8), const(1.1), GOLD, 'metal'),
    (g, (14.6, 1.4), taper(2.3, 1.7, 0.8), STEEL, 'blade'),
    (*cross(g, 3.6, PERP), const(1.0), GOLD, 'metal'),
])

# Spear: a long wooden shaft, a band of iron, a leaf-shaped steel head
textures['spear'] = weapon([
    ((0.8, 15.2), (10.6, 5.4), const(0.8), WOOD, 'metal'),
    ((9.6, 6.4), (10.8, 5.2), const(1.0), IRON_DARK + [IRON_DARK[1]], 'metal'),
    ((10.6, 5.4), (15.3, 0.7), lambda t: 1.5 * math.sin(math.pi * min(1.0, t * 1.15)) + 0.25, STEEL, 'blade'),
])

# Daggers: a pair, side by side
def dagger(h, g, tip):
    return [(h, g, const(0.7), GRIP, 'grip'),
            (g, tip, taper(1.0, 0.8, 0.65), STEEL, 'blade'),
            (*cross(g, 1.7, PERP), const(0.7), GOLD, 'metal')]


textures['daggers'] = weapon(dagger((1.4, 10.6), (3.8, 8.2), (9.0, 3.0)) + dagger((7.0, 15.0), (9.4, 12.6), (14.6, 7.4)))

os.makedirs(TEX, exist_ok=True)
for name, img in textures.items():
    img.save('%s/%s.png' % (TEX, name))
    # a look at it, four times bigger, for checking
    img.resize((64, 64), Image.NEAREST).save(os.environ.get('PREVIEW_DIR', '.') + '/%s_preview.png' % name) if os.environ.get('PREVIEW_DIR') else None

# Item models: since 1.66.0 the weapons are 3D, made by tools/combat_weapons_166_model.py (Blockbench projects in
# blockbench/); these flat models are only written with --flat-models (the 16x16 sprites above are kept for reference)
import sys
scale = {'longsword': 1.0, 'greatsword': 1.25, 'spear': 1.3, 'daggers': 0.8}
for name, s in (scale.items() if '--flat-models' in sys.argv else ()):
    model = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'otherside:item/' + name}}
    if s != 1.0:
        third = [round(0.85 * s, 3)] * 3
        first = [round(0.68 * min(s, 1.1), 3)] * 3
        model['display'] = {
            'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4.0 * s, 0.5], 'scale': third},
            'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4.0 * s, 0.5], 'scale': third},
            'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': first},
            'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': first},
        }
    json.dump(model, open('%s/%s.json' % (MODELS, name), 'w', encoding='utf-8', newline='\n'), indent=2)

# Recipes (iron, sticks, leather)
recipes = {
    'longsword': (['  I', ' I ', 'L  '], {'I': 'minecraft:iron_ingot', 'L': 'minecraft:leather'}),
    'greatsword': ([' II', ' BI', 'S  '], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:iron_block', 'S': 'minecraft:stick'}),
    'spear': (['  I', ' S ', 'S  '], {'I': 'minecraft:iron_ingot', 'S': 'minecraft:stick'}),
    'daggers': (['I I', 'L L'], {'I': 'minecraft:iron_ingot', 'L': 'minecraft:leather'}),
}
os.makedirs(RECIPES, exist_ok=True)
for name, (pattern, key) in recipes.items():
    r = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
         'key': {k: {'item': v} for k, v in key.items()}, 'result': {'count': 1, 'id': 'otherside:' + name}}
    json.dump(r, open('%s/%s.json' % (RECIPES, name), 'w', encoding='utf-8', newline='\n'), indent=2)

# In the swords tag: they take the sword enchantments (Sharpness, Sweeping Edge, ...)
tags = ROOT + '/data/minecraft/tags/item'
os.makedirs(tags, exist_ok=True)
json.dump({'replace': False, 'values': ['otherside:' + n for n in scale]}, open(tags + '/swords.json', 'w', encoding='utf-8', newline='\n'), indent=2)
print('ok')
