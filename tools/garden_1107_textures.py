"""1.107.0: the textures of the Secret Garden's yellow plants and of what grows in the Crimson Eden's ocean, 16 x 16 (the plants of the sea
in eight frames, swaying), with the brushes of tools/eden_1104_textures.py. Called by tools/garden_1107_assets.py; by itself it draws a sheet:

    python tools/garden_1107_textures.py sheet.png
"""
import io
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import eden_1104_textures as eden  # noqa: E402
from eden_1104_textures import Tile, art, noise, spread  # noqa: E402
from ember_1105_textures import Palette  # noqa: E402

BARK = ['473728', '5f4c38', '7a6549', '97805d', 'b59d76']
HEART = ['b28443', 'cb9c54', 'dfb86b', 'eecf8b', 'f8e3ae']
PLANK = ['9f7030', 'c08f45', 'd5a858', 'e5be74', 'f4d898']
LEAF = ['8f5c12', 'b57d19', 'd6a028', 'edc03c', 'fadb62', 'fff2a8']
TURF = ['a5741a', 'c6932a', 'dbae38', 'ecc954', 'fbe58e']
GOLD = {'LEAF': LEAF, 'TURF': TURF, 'BARK': BARK, 'HEART': HEART, 'PLANK': PLANK}
KELP = ['6b1f45', '97355a', 'c4526f', 'e67f86', 'ffb7a8']
WEED = ['8c2f55', 'b84a68', 'dd7079', 'f59c8f', 'ffcdb4']
FAN = ['4d2160', '793286', 'a94ea6', 'd47fbe', 'f5b9d6']
ROSE = ['a83a60', 'd05a76', 'ec7f8c', 'fda9a4', 'ffd3c4']
AMBER = ['a8521f', 'd0762a', 'ee9c3c', 'ffc160', 'ffe29c']
LUME = ['c9713f', 'eda050', 'ffcd78', 'ffe9ac', 'fffbe2']
FRAMES = 8


# ------------------------------------------------------------------------------------------------------------------ the garden

def hedge():
    """The same leaves with no gap between them: where one would see through, the dark inside."""
    t = eden.leaves()
    deep = noise(5, 4, 4)
    for y in range(16):
        for x in range(16):
            if t.get(x, y) is None:
                t.put(x, y, LEAF[0] if deep(x, y) > 0.45 else '6d4410')
    return t


def ivy():
    """Strings of leaves over a wall, most of it left free."""
    t = Tile(None)
    r = random.Random(12)
    for x0 in (2, 6, 10, 14):
        ph = r.random() * 6.28
        xs = [x0 + round(math.sin(y / 16 * 6.283 + ph) * 1.2) for y in range(16)]
        for y, x in enumerate(xs):
            t.put(x, y, BARK[1 if y % 3 else 2])
        for y in range(r.randrange(3), 16, 3):
            side = 1 if (y // 3 + x0) % 2 else -1
            for dx, dy, c in ((0, 0, 3), (side, 0, 3), (side, -1, 4), (2 * side, 0, 2), (side, 1, 1), (0, 1, 2)):
                t.put(xs[y] + dx, y + dy, LEAF[c + (1 if c < 4 and r.random() < 0.3 else 0)])
    return t


def vine(tip):
    """Three long switches of a willow, leaves in pairs hanging down from them."""
    t = Tile(None)
    for k, (x0, ph, end) in enumerate(((3, 0.4, 13), (8, 2.9, 15), (12, 1.6, 10))):
        for y in range(16):
            if tip and y > end:
                break
            x = x0 + round(math.sin(y / 16 * 6.283 + ph) * 1.0)
            t.put(x, y, LEAF[1] if y % 4 else BARK[2])
            if y % 4 == (2, 0, 3)[k] and not (tip and y > end - 2):
                for side in (-1, 1):
                    for d, (dx, dy) in enumerate(((1, 0), (2, 1), (2, 2))):
                        if tip and y + dy > end:
                            continue
                        t.put(x + side * dx, y + dy, LEAF[(4, 3, 2)[d] if side < 0 else (3, 2, 1)[d]])
        if tip:
            t.put(x0 + round(math.sin(end / 16 * 6.283 + ph)), end, LEAF[5])
    return t


def turf_side(dirt):
    """Common earth with the turf hanging over its edge."""
    t = Tile(None)
    for y in range(16):
        for x in range(16):
            t.put(x, y, '%02x%02x%02x' % dirt.getpixel((x, y))[:3])
    for x, n in enumerate((4, 3, 4, 5, 3, 3, 4, 6, 4, 3, 5, 4, 3, 4, 5, 3)):
        for y in range(n):
            t.put(x, y, TURF[4] if y == 0 and x % 5 in (0, 1) else TURF[3] if y < 1 + (x * 3 % 2) else TURF[1] if y == n - 1 else TURF[2])
        t.put(x, n, '5b3a22')
    return t


# ------------------------------------------------------------------------------------------------------------------ the sea

def frames(draw):
    """{@code draw(phase)} for each of the frames, one under the other."""
    img = Image.new('RGBA', (16, 16 * FRAMES))
    for k in range(FRAMES):
        img.paste(draw(k / FRAMES * 2 * math.pi).image(), (0, 16 * k))
    return img


def kelp(tip):
    def draw(phase):
        t = Tile(None)
        rows = range(3, 16) if tip else range(16)
        at = lambda y: 7.5 + 1.5 * math.sin(y / 16 * 2 * math.pi + phase)
        for y in rows:
            x = math.floor(at(y) + 0.5)
            t.put(x, y, KELP[1])
            t.put(x + 1, y, KELP[0])
        # broad ribbons, lying up and outwards, one to each side in turn
        for i, y in enumerate((15, 13, 11, 9, 7, 5, 3, 1)[:5 if tip else 8]):
            side = 1 if i % 2 else -1
            x = math.floor(at(y) + 0.5) + (1 if side > 0 else 0)
            lift = math.sin(phase + y * 0.5) * 0.5
            for d in range(1, 6):
                up = round(d * 0.55 + lift * d / 5)
                px = x + side * d
                if 0 <= px < 16:
                    t.put(px, y - up, KELP[3 if d < 4 else 4])
                    if d < 5 and y - up + 1 < 16:
                        t.put(px, y - up + 1, KELP[2 if d < 4 else 1])
        if tip:
            x = math.floor(at(3) + 0.5)
            for dx, y, c in ((0, 2, 3), (1, 2, 2), (0, 1, 4), (1, 1, 3), (1, 0, 4)):
                t.put(x + dx, y, KELP[c])
        return t
    return frames(draw)


def weed(part):
    """Blades that bend the more the higher they are. {@code part}: 0 the short kind, 1 and 2 the lower and upper half of the tall one."""
    def draw(phase):
        t = Tile(None)
        high = 16 if part == 0 else 32
        r = random.Random(3 + (part > 0))
        for i in range(9):
            foot = 1 + i * 1.7
            tall = high * r.uniform(0.55, 0.95)
            lean = r.uniform(-1.5, 1.5)
            late = r.uniform(-0.6, 0.6)
            dark = i % 3 == 0
            for h in range(round(tall)):
                u = h / tall
                y = 15 - h + (16 if part == 2 else 0)
                x = round(foot + lean * u + 1.9 * u * u * math.sin(phase + late + u * 2.2))
                if 0 <= y < 16 and 0 <= x < 16:
                    c = 0 if u < 0.15 else 1 if u < 0.4 else 2 if u < 0.7 else 3
                    t.put(x, y, WEED[max(0, c - dark)] if h < round(tall) - 1 else WEED[4 - dark])
        return t
    return frames(draw)


def fan():
    """A sea fan: a lace of fine branches in one plane."""
    def draw(phase):
        t = Tile(None)
        for a in range(-66, 67, 12):
            long = 13.5 - abs(a) / 66 * 3.5 - (1.5 if (a // 12) % 2 else 0)
            for k in range(2, math.ceil(long * 1.6)):
                d = k / 1.6
                turn = math.radians(a * (0.55 + 0.45 * d / long) + 3.5 * math.sin(phase + d * 0.2) * d / long)
                x, y = 7.5 + math.sin(turn) * d, 15 - math.cos(turn) * d
                if 0 <= round(x) < 16 and 0 <= y < 16:
                    t.put(round(x), round(y), FAN[4 if d > long - 1.2 else 3 if d > 8.5 else 2 if d > 4.5 else 1])
        # the mesh between them
        for d in (6, 9, 11.5):
            for a in range(-60, 61, 5):
                turn = math.radians(a * 0.9 + 3.5 * math.sin(phase + d * 0.2) * d / 13)
                x, y = round(7.5 + math.sin(turn) * d), round(15 - math.cos(turn) * d)
                if 0 <= x < 16 and 0 <= y < 16 and t.get(x, y) is None and (x + y) % 2:
                    t.put(x, y, FAN[1])
        for x, y, c in ((7, 15, 0), (8, 15, 0), (7, 14, 1), (8, 14, 0), (6, 15, 0), (9, 15, 0)):
            t.put(x, y, FAN[c])
        return t
    return frames(draw)


def anemone():
    """A foot, and a crown of arms groping about, with violet tips."""
    def draw(phase):
        t = Tile(None)
        r = random.Random(8)
        arms = [(x0, r.uniform(7.5, 11), (x0 - 7.5) * 0.75, r.uniform(0, 6.28)) for x0 in (4, 11, 5.5, 9.5, 7, 8.5, 3.4, 11.8)]
        for i, (x0, tall, lean, late) in enumerate(arms):
            tall -= 3.5 if i > 5 else 0
            for k in range(round(tall * 1.5)):
                u = k / (tall * 1.5)
                x = x0 + lean * u * 0.9 + 1.5 * u * math.sin(phase + late + u * 2)
                y = 11.5 - u * tall
                if 0 <= round(x) < 16 and 0 <= round(y) < 16:
                    t.put(round(x), round(y), 'f1a7ff' if u > 0.86 else AMBER[3 if u > 0.45 else 2] if i % 2 else AMBER[2 if u > 0.45 else 1])
        for y in range(11, 16):
            wide = 4 if y in (11, 15) else 3
            for x in range(8 - wide, 8 + wide):
                t.put(x, y, AMBER[2] if x < 7 else AMBER[1] if x < 9 + wide - 4 else AMBER[0])
        for x in range(4, 12):
            t.put(x, 11, AMBER[3 if x < 9 else 2])
        return t
    return frames(draw)


def lume():
    """A bulb of light on a bent stalk, two blades at its foot."""
    def draw(phase):
        t = Tile(None)
        sway = math.sin(phase)
        xs = [7.5 + 1.1 * (1 - y / 15) ** 2 * sway for y in range(16)]
        for y in range(8, 16):
            t.put(round(xs[y]), y, KELP[2 if y % 3 else 3])
            t.put(round(xs[y]) + 1, y, KELP[0])
        for side in (-1, 1):
            for d in range(1, 6):
                t.put(round(7.5 + side * d * 0.9 + sway * d * 0.12), 15 - round(d * (1.25 if side > 0 else 0.9)), KELP[(1, 2, 2, 3, 4)[d - 1]])
        cx = round(xs[3])
        rows = ('..1221..', '.123321.', '12344321', '12444321', '12443321', '.122221.', '..1111..')
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c != '.':
                    t.put(cx - 3 + i, 1 + j, LUME[int(c)])
        for i in range(-2, 4):
            t.put(cx + i, 7 if i in (-2, 3) else 8, KELP[3 if i < 1 else 1])
        return t
    return frames(draw)


def brain():
    """Winding ridges with grooves between them."""
    t = Tile(ROSE[1])
    a, b = noise(23, 4, 4), noise(91, 3, 3)
    for y in range(16):
        for x in range(16):
            v = math.sin((a(x, y) * 2.2 + b(x, y) * 1.3) * 7.5)
            t.put(x, y, ROSE[0] if v < -0.55 else ROSE[1] if v < -0.1 else ROSE[2] if v < 0.55 else ROSE[3])
    for y in range(16):
        for x in range(16):
            if t.get(x, y) == ROSE[3] and t.get(x, y - 1) in (ROSE[1], ROSE[2]) and x % 3:
                t.put(x, y, ROSE[4])
    return t


def knobs():
    """Round knobs, each lit from above."""
    t = Tile(AMBER[1])
    n = noise(33, 4, 4)
    for y in range(16):
        for x in range(16):
            t.put(x, y, AMBER[0] if n(x, y) < 0.42 else AMBER[1])
    for i, (x, y) in enumerate(spread(14, 14, 3.9)):
        for dx, dy, c in ((0, 0, 3), (1, 0, 3), (0, -1, 4), (1, -1, 3), (-1, 0, 2), (2, 0, 2), (0, 1, 2), (1, 1, 2), (-1, 1, 1), (2, 1, 0), (0, 2, 0), (1, 2, 0)):
            t.put(x + dx, y + dy, AMBER[c])
        if i % 3 == 0:
            t.put(x, y, 'fff6cf')
    return t


def branches(seed, pal, stout):
    """A little bush of coral, forking as it goes up, each fork ending in a pale tip."""
    t = Tile(None)
    r = random.Random(seed)

    def grow(x, y, a, left):
        for _ in range(3 if left else 2):
            if not (0 <= round(x) < 15 and 0 <= round(y) < 16):
                return
            t.put(round(x), round(y), pal[min(3, 3 - left + 1) if left < 3 else 1])
            if stout and left:
                t.put(round(x) + 1, round(y), pal[max(0, 2 - left)])
            x += math.sin(a)
            y -= math.cos(a)
        if left == 0:
            t.put(round(x), round(max(0, y)), pal[4])
            return
        for way in (-1, 1):
            grow(x, y, a * 0.6 + way * r.uniform(0.35, 0.75), left - 1)
    for x0, a in ((7, -0.1), (6, -0.95), (9, 0.95)):
        grow(x0, 15, a, 3 if x0 == 7 else 2)
    for x in range(5, 11):
        t.put(x, 15, pal[0 if x % 2 else 1])
    return t


def all_textures(jar):
    dirt = Image.open(io.BytesIO(jar.read('assets/minecraft/textures/block/dirt.png'))).convert('RGB')
    plant = {'h': LEAF[5], 'l': LEAF[4], 'm': LEAF[3], 'd': LEAF[1], 'f': 'ffe9a0', 'F': 'fff7d6'}
    stalk = {'g': 'b98a2c', 'k': '8a601c'}
    sun = {'p': 'f2b21f', 'q': 'ffd84a', 'o': 'c97a12', 'y': '9a5418', 'Y': 'c9812f', **stalk}
    bell = {'w': 'ffe9ad', 'W': 'fffbe4', 'u': 'e5b75a', 'y': 'f2a52a', **stalk}
    petals = {'p': 'f0b62e', 'P': 'ffd75a', 'q': 'f9dd86', 'Q': 'fff3bf', 'y': 'd98a1e', 'o': 'c98a1a', 'r': 'e0ae48', **stalk}
    with Palette(**GOLD):
        stalks = Tile(None)
        for x in range(16):
            for y in range(16):
                stalks.put(x, y, stalk['g' if x % 2 else 'k'])
        out = {
            'block/goldwillow_log': eden.log_side(), 'block/goldwillow_log_top': eden.log_top(), 'block/stripped_goldwillow_log': eden.stripped_side(),
            'block/stripped_goldwillow_log_top': eden.log_top(False), 'block/goldwillow_planks': eden.planks(), 'block/goldwillow_door_top': eden.door(True),
            'block/goldwillow_door_bottom': eden.door(False), 'block/goldwillow_trapdoor': eden.trapdoor(), 'item/goldwillow_door': eden.door_icon(),
            'block/goldwillow_leaves': eden.leaves(), 'block/goldwillow_sapling': art(eden.SAPLING, {**plant, 't': BARK[3], 'b': BARK[1]}), 'block/golden_hedge': hedge(),
            'block/golden_turf_top': eden.turf_top(), 'block/golden_turf_side': turf_side(dirt), 'block/golden_ivy': ivy(), 'block/golden_vine': vine(True), 'block/golden_vine_plant': vine(False),
            'block/golden_grass': eden.blades(6, ((4, 2, 8), (7, 8, 6), (11, 13, 8), (9, 6, 9), (13, 15, 10), (2, 0, 11), (3, 4, 9), (5, 1, 10), (6, 6, 5), (8, 11, 7), (10, 9, 9), (12, 15, 12), (12, 12, 7))),
            'block/tall_golden_grass_bottom': eden.blades(2, ((3, 1, 0), (6, 7, 0), (10, 13, 0), (12, 11, 0), (8, 5, 0), (2, 0, 6), (4, 3, 0), (7, 8, 0), (9, 12, 0), (11, 15, 5), (5, 2, 4),
                                                              (13, 14, 8), (9, 8, 3), (6, 4, 7), (12, 13, 3)), True),
            'block/tall_golden_grass_top': art(eden.TALL_TOP, plant), 'block/sunpetal': art(eden.CORAL_STAR, sun), 'block/honeybell': art(eden.DAWN_BELL, bell),
            'block/golden_petals': art(eden.PETALS, petals), 'block/golden_petals_stem': stalks, 'item/golden_petals': art(eden.PETAL_ICON, petals),
            'block/golden_lily': art(eden.LILY, {**plant, 'w': 'f9e2b6', 'W': 'fffaee', 'y': 'ff9f5a'}),
        }
    out = {k: v.image() for k, v in out.items()}
    out |= {'block/rose_kelp': kelp(True), 'block/rose_kelp_plant': kelp(False), 'block/blush_seagrass': weed(0), 'block/tall_blush_seagrass_bottom': weed(1),
            'block/tall_blush_seagrass_top': weed(2), 'block/sea_fan': fan(), 'block/sea_anemone': anemone(), 'block/sea_lume': lume(),
            'block/rose_coral_block': brain().image(), 'block/amber_coral_block': knobs().image(), 'block/rose_coral': branches(4, ROSE, True).image(),
            'block/amber_coral': branches(11, AMBER, False).image()}
    for name in ('rose_kelp', 'blush_seagrass', 'sea_fan', 'sea_anemone', 'sea_lume'):
        out['item/' + name] = out['block/' + name].crop((0, 0, 16, 16))
    return out


def save(jar):
    for name, img in all_textures(jar).items():
        path = os.path.join(eden.T, *name.split('/')) + '.png'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)
        if img.height > 16:
            with open(path + '.mcmeta', 'w', encoding='utf-8', newline='\n') as f:
                json.dump({'animation': {'frametime': 5, 'interpolate': True}}, f)


if __name__ == '__main__':
    from violet_1102_assets import JAR
    tiles = all_textures(JAR)
    flat = ('log', 'planks', 'turf_top', 'hedge', 'leaves', 'coral_block', 'ivy')
    sheet = Image.new('RGBA', (9 * 200, (len(tiles) + 8) // 9 * 200), (96, 140, 150, 255))
    for i, (name, one) in enumerate(tiles.items()):
        one = one.crop((0, 0, 16, 16))
        if any(s in name for s in flat):
            big = Image.new('RGBA', (48, 48))
            for k in range(9):
                big.paste(one, (k % 3 * 16, k // 3 * 16))
            one = big
        one = one.resize((192, 192), Image.NEAREST)
        sheet.alpha_composite(one, (i % 9 * 200 + 4, i // 9 * 200 + 4))
    sheet.save(sys.argv[1])
