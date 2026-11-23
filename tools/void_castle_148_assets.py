"""Assets of the Void Castle's 1.48.0 update.

Run from the project root: python tools/void_castle_148_assets.py

Writes:
- textures/entity/void_knight.png: a knight in black plate (humanoid 64x64 layout: helm with a T-slit visor, a violet crest, a
  breastplate with a ridge, a violet tabard, pauldrons, gauntlets, greaves);
- textures/entity/void_knight_visor.png: only the slit of the visor (drawn at full brightness, cyan);
- textures/particle/void_wind_0..3.png and particles/void_wind.json: a curl of The Silhouette's wind unfurling;
- textures/block/void_return_portal.png (+ .mcmeta): the portal home, a slow blue-violet swirl with stars, 16 frames;
- the portal's blockstate and model, the knight's spawn egg model and loot table, and the lang entries.
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'otherside')
DATA = os.path.join(ROOT, 'data', 'otherside')


def save_png(img, rel):
    path = os.path.join(ASSETS, 'textures', rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print('wrote', rel, img.size)


def save_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, k, rnd=None, jitter=0):
    j = rnd.uniform(-jitter, jitter) if rnd else 0
    return tuple(clamp(v * k + j) for v in c[:3]) + (255,)


# ---------------------------------------------------------------------------
# The knight
# ---------------------------------------------------------------------------

STEEL = (44, 46, 56)
LIGHT = (84, 88, 104)
SEAM = (16, 17, 22)
VIOLET = (84, 40, 118)
VIOLET_DARK = (52, 24, 76)
SLIT = (8, 8, 12)
CYAN = (70, 236, 244)


def box_faces(u, v, w, h, d):
    """The faces of a model box at texture offset (u, v), size w x h x d: name -> (x0, y0, x1, y1)."""
    return {
        'top': (u + d, v, u + d + w, v + d),
        'bottom': (u + d + w, v, u + d + w + w, v + d),
        'right': (u, v + d, u + d, v + d + h),
        'front': (u + d, v + d, u + d + w, v + d + h),
        'left': (u + d + w, v + d, u + d + w + d, v + d + h),
        'back': (u + d + w + d, v + d, u + d + w + d + w, v + d + h),
    }


def fill(px, rect, color, rnd, jitter=6):
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = shade(color, 1.0, rnd, jitter)


def knight():
    rnd = random.Random(48)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    eyes = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    ex = eyes.load()
    parts = {
        'head': box_faces(0, 0, 8, 8, 8),
        'body': box_faces(16, 16, 8, 12, 4),
        'arm': box_faces(40, 16, 4, 12, 4),
        'leg': box_faces(0, 16, 4, 12, 4),
    }
    for name, faces in parts.items():
        for face, rect in faces.items():
            fill(px, rect, STEEL, rnd)
            x0, y0, x1, y1 = rect
            # plates: a lighter rim at the top of each face, a dark seam at the bottom
            if face not in ('top', 'bottom'):
                for x in range(x0, x1):
                    px[x, y0] = shade(LIGHT, 1.0, rnd, 4)
                    px[x, y1 - 1] = shade(SEAM, 1.0, rnd, 3)
    # the helm: a T-slit visor on its front, rivets, a darker back
    hx0, hy0, hx1, hy1 = parts['head']['front']
    for x in range(hx0 + 1, hx1 - 1):
        px[x, hy0 + 3] = SLIT + (255,)
        ex[x, hy0 + 3] = CYAN + (255,)
    for y in range(hy0 + 4, hy0 + 6):
        for x in (hx0 + 3, hx0 + 4):
            px[x, y] = SLIT + (255,)
            ex[x, y] = CYAN + (200,)
    for x in range(hx0, hx1):
        px[x, hy0 + 2] = shade(LIGHT, 1.1, rnd, 3)  # the brow over the slit
    for (dx, dy) in ((1, 6), (6, 6), (1, 1), (6, 1)):
        px[hx0 + dx, hy0 + dy] = shade(LIGHT, 1.35, rnd, 2)
    # the crest on the hat layer: a ridge of violet over the top, falling down the back
    tx0, ty0, tx1, ty1 = box_faces(32, 0, 8, 8, 8)['top']
    for y in range(ty0, ty1):
        for x in (tx0 + 3, tx0 + 4):
            px[x, y] = shade(VIOLET, 1.0 + 0.08 * ((y - ty0) % 2), rnd, 4)
    bx0, by0, bx1, by1 = box_faces(32, 0, 8, 8, 8)['back']
    for y in range(by0, by0 + 5):
        for x in (bx0 + 3, bx0 + 4):
            px[x, y] = shade(VIOLET_DARK, 1.0, rnd, 4)
    # the breastplate: a ridge down the middle, a violet tabard below the belt with a dark sigil
    fx0, fy0, fx1, fy1 = parts['body']['front']
    for y in range(fy0, fy0 + 6):
        px[fx0 + 3, y] = shade(LIGHT, 1.2, rnd, 3)
        px[fx0 + 4, y] = shade(LIGHT, 0.95, rnd, 3)
    for x in range(fx0, fx1):
        px[x, fy0 + 6] = shade((70, 52, 30), 1.0, rnd, 4)  # the belt
    px[fx0 + 3, fy0 + 6] = (170, 150, 90, 255)
    px[fx0 + 4, fy0 + 6] = (170, 150, 90, 255)
    for y in range(fy0 + 7, fy1):
        for x in range(fx0 + 1, fx1 - 1):
            px[x, y] = shade(VIOLET, 1.0, rnd, 5)
    for (dx, dy) in ((3, 8), (4, 8), (2, 9), (5, 9), (3, 10), (4, 10)):
        px[fx0 + dx, fy0 + dy] = shade(SLIT, 1.0, rnd, 2)
    bx0, by0, bx1, by1 = parts['body']['back']
    for y in range(by0 + 7, by1):
        for x in range(bx0 + 1, bx1 - 1):
            px[x, y] = shade(VIOLET_DARK, 1.0, rnd, 5)
    # pauldrons and gauntlets on the arms
    for face in ('right', 'front', 'left', 'back', 'top'):
        x0, y0, x1, y1 = parts['arm'][face]
        if face == 'top':
            fill(px, (x0, y0, x1, y1), LIGHT, rnd, 4)
            continue
        for y in range(y0, y0 + 3):
            for x in range(x0, x1):
                px[x, y] = shade(LIGHT, 0.95 - 0.08 * (y - y0), rnd, 4)
        for x in range(x0, x1):
            px[x, y0 + 3] = shade(SEAM, 1.0, rnd, 2)
        for y in range(y1 - 3, y1):
            for x in range(x0, x1):
                px[x, y] = shade(SEAM, 1.6, rnd, 4)
    # greaves with a knee plate
    for face in ('right', 'front', 'left', 'back'):
        x0, y0, x1, y1 = parts['leg'][face]
        for x in range(x0, x1):
            px[x, y0 + 4] = shade(LIGHT, 1.15 if face == 'front' else 1.0, rnd, 3)
            px[x, y0 + 5] = shade(SEAM, 1.0, rnd, 2)
        for y in range(y1 - 2, y1):
            for x in range(x0, x1):
                px[x, y] = shade(SEAM, 1.4, rnd, 3)
    save_png(img, 'entity/void_knight.png')
    save_png(eyes, 'entity/void_knight_visor.png')


# ---------------------------------------------------------------------------
# The wind's curls
# ---------------------------------------------------------------------------

def wind():
    for f in range(4):
        img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        px = img.load()
        span = 0.9 + f * 0.55  # radians of arc: it unfurls
        rad = 5.2 + f * 0.5
        cx, cy = 8.0, 9.0 + f * 0.4
        steps = 80
        for i in range(steps + 1):
            k = i / steps
            a = math.pi * 1.5 - span / 2 + span * k
            r = rad - 1.2 * k * k  # curling in at its tail
            x = cx + math.cos(a) * r
            y = cy + math.sin(a) * r
            thick = (1.0 - abs(k - 0.35) * 1.2) * (2.4 - f * 0.35)
            alpha = (1.0 - abs(k - 0.4) * 1.4) * (1.0 - f * 0.18)
            for yy in range(16):
                for xx in range(16):
                    d = math.hypot(xx + 0.5 - x, yy + 0.5 - y)
                    if d < thick:
                        a8 = clamp(255 * alpha * (1.0 - d / max(thick, 0.01)) ** 0.6)
                        if a8 > px[xx, yy][3]:
                            px[xx, yy] = (255, 255, 255, a8)
        save_png(img, 'particle/void_wind_%d.png' % f)
    save_json(os.path.join(ASSETS, 'particles', 'void_wind.json'), {'textures': ['otherside:void_wind_%d' % f for f in range(4)]})


# ---------------------------------------------------------------------------
# The portal home
# ---------------------------------------------------------------------------

def portal():
    frames = 16
    img = Image.new('RGBA', (16, 16 * frames), (0, 0, 0, 255))
    px = img.load()
    rnd = random.Random(148)
    stars = [(rnd.randrange(16), rnd.randrange(16), rnd.random()) for _ in range(10)]
    for f in range(frames):
        ph = f / frames * math.pi * 2
        for y in range(16):
            for x in range(16):
                dx = x + 0.5 - 8
                dy = y + 0.5 - 8
                r = math.hypot(dx, dy)
                a = math.atan2(dy, dx)
                swirl = 0.5 + 0.5 * math.sin(a * 3 + r * 0.9 - ph)
                glow = max(0.0, 1.0 - r / 11.0)
                cr = 18 + 50 * swirl * glow + 30 * glow
                cg = 30 + 120 * swirl * glow + 40 * glow
                cb = 70 + 150 * swirl * glow + 35 * glow
                px[x, y + f * 16] = (clamp(cr), clamp(cg), clamp(cb), 255)
        for sx, sy, sp in stars:
            tw = 0.5 + 0.5 * math.sin(ph * 2 + sp * 6.28)
            if tw > 0.4:
                c = clamp(160 + 95 * tw)
                px[sx, sy + f * 16] = (c, c, 255, 255)
    save_png(img, 'block/void_return_portal.png')
    meta = os.path.join(ASSETS, 'textures', 'block', 'void_return_portal.png.mcmeta')
    save_json(meta, {'animation': {'frametime': 3, 'interpolate': True}})


def jsons():
    save_json(os.path.join(ASSETS, 'blockstates', 'void_return_portal.json'),
              {'variants': {'': {'model': 'otherside:block/void_return_portal'}}})
    side = lambda face: {'texture': '#portal', 'uv': [0, 4, 16, 16], 'cullface': face}
    save_json(os.path.join(ASSETS, 'models', 'block', 'void_return_portal.json'), {
        'parent': 'minecraft:block/block',
        'ambientocclusion': False,
        'textures': {'particle': 'otherside:block/void_return_portal', 'portal': 'otherside:block/void_return_portal'},
        'elements': [{
            'from': [0, 0, 0], 'to': [16, 12, 16],
            'faces': {
                'up': {'texture': '#portal'},
                'down': {'texture': '#portal', 'cullface': 'down'},
                'north': side('north'), 'south': side('south'), 'east': side('east'), 'west': side('west'),
            },
        }],
    })
    save_json(os.path.join(ASSETS, 'models', 'item', 'void_knight_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})

    def item(name, lo, hi, chance=None, looting=True):
        entry = {'type': 'minecraft:item', 'name': name, 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}
        if looting:
            entry['functions'].append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                                       'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
        pool = {'rolls': 1, 'entries': [entry], 'conditions': [{'condition': 'minecraft:killed_by_player'}]}
        if chance is not None:
            pool['conditions'].append({'condition': 'minecraft:random_chance', 'chance': chance})
        return pool

    save_json(os.path.join(DATA, 'loot_table', 'entities', 'void_knight.json'), {
        'type': 'minecraft:entity',
        'pools': [
            item('minecraft:iron_nugget', 2, 6),
            item('minecraft:iron_ingot', 1, 2, 0.35),
            item('minecraft:amethyst_shard', 1, 3, 0.4),
            item('minecraft:ender_pearl', 1, 1, 0.2),
            item('minecraft:experience_bottle', 1, 2, 0.12, looting=False),
        ],
        'random_sequence': 'otherside:entities/void_knight',
    })


LANG = {
    'pt_br': {
        'entity.otherside.void_knight': 'Cavaleiro do Vazio',
        'item.otherside.void_knight_spawn_egg': 'Ovo Gerador de Cavaleiro do Vazio',
        'block.otherside.void_return_portal': 'Portal de Volta',
    },
    'en_us': {
        'entity.otherside.void_knight': 'Void Knight',
        'item.otherside.void_knight_spawn_egg': 'Void Knight Spawn Egg',
        'block.otherside.void_return_portal': 'Portal Home',
    },
}


def lang():
    for code, entries in LANG.items():
        path = os.path.join(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(entries)
        save_json(path, data)


if __name__ == '__main__':
    knight()
    wind()
    portal()
    jsons()
    lang()
