"""1.102.0: the Violet Lush Caves (flora/VioletCaves.java): the biome, its features, the plants' block states, models, loot and tags, the
Vesperite's ore, and the palettes that turn the game's own lush textures violet (no copy of them is kept here: an atlas source recolours
them as the game loads). What is the game's is read from its jar in build/moddev/artifacts.

    python tools/violet_1102_assets.py            (from the root of the repository)

The items' icons: items_199_sprites.py. The bench, the sword and the texts of the version: bench_1102_assets.py.
"""
import colorsys
import glob
import io
import json
import os
import re
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'otherside')
D = os.path.join(RES, 'data', 'otherside')
JAR = zipfile.ZipFile(glob.glob(os.path.join(ROOT, 'build', 'moddev', 'artifacts', '*client-extra*.jar'))[0])

# the game's block: ours
OURS = {'moss_block': 'violet_moss_block', 'moss_carpet': 'violet_moss_carpet', 'azalea': 'violet_azalea', 'flowering_azalea': 'flowering_violet_azalea',
        'azalea_leaves': 'violet_azalea_leaves', 'flowering_azalea_leaves': 'flowering_violet_azalea_leaves', 'cave_vines': 'violet_cave_vines',
        'cave_vines_plant': 'violet_cave_vines_plant', 'spore_blossom': 'violet_spore_blossom', 'big_dripleaf': 'violet_big_dripleaf',
        'big_dripleaf_stem': 'violet_big_dripleaf_stem', 'small_dripleaf': 'violet_small_dripleaf'}
THINGS = OURS | {'glow_berries': 'violet_glow_berries'}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(data if isinstance(data, str) else json.dumps(data, indent=2, ensure_ascii=False) + '\n')


def game(path):
    return json.loads(JAR.read(path))


def join(path, *values):
    """Adds values to a tag file of ours (made if it is not there)."""
    tag = json.load(open(path, encoding='utf-8')) if os.path.exists(path) else {'values': []}
    tag['values'] += [v for v in values if v not in tag['values']]
    write(path, tag)


# ------------------------------------------------------------------------------------------------------------------ the palettes

LEAFY = ['moss_block', 'azalea_top', 'azalea_side', 'azalea_plant', 'flowering_azalea_top', 'flowering_azalea_side', 'azalea_leaves', 'flowering_azalea_leaves',
         'cave_vines', 'cave_vines_lit', 'cave_vines_plant', 'cave_vines_plant_lit', 'big_dripleaf_top', 'big_dripleaf_side', 'big_dripleaf_stem',
         'big_dripleaf_tip', 'small_dripleaf_top', 'small_dripleaf_side', 'small_dripleaf_stem_top', 'small_dripleaf_stem_bottom']
SPORE = ['spore_blossom', 'spore_blossom_base']


def shade(h, s, v):
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360, max(0, min(1, s)), max(0, min(1, v)))
    return round(r * 255), round(g * 255), round(b * 255)


def leafy(c):
    """Greens to violets, the shadows bluer and the lights pinker; the blossoms and the berries to the cyan that sets them off."""
    r, g, b = c
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    h *= 360
    if 52 <= h <= 185 and s > 0.12:
        light = (0.30 * r + 0.59 * g + 0.11 * b) / 255
        return shade(262 + 34 * light ** 0.9, 0.34 + 0.42 * min(1, s) * (1 - light * 0.45), min(1, light * 1.42 + 0.05))
    if 18 <= h < 52 and s > 0.45 and v > 0.55:                         # the berries: a poison that shines
        return shade(168 - (52 - h) * 0.3, s * 0.72, min(1, v * 1.02))
    if (h > 270 or h < 5) and s > 0.12 and v > 0.45:                    # the azalea's blossoms
        return shade(186 + (v - 0.6) * 10, s * 0.85, min(1, v * 1.04))
    if 52 > h >= 18 and s <= 0.6:                                       # wood and stalks, only cooler
        return shade(h - 30, s * 0.55, v * 0.92)
    return c


def spore(c):
    r, g, b = c
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    h *= 360
    if 52 <= h <= 185:
        return shade(188, 0.55, v * 0.95)
    if h > 250 or h < 30:
        return shade(276 + (v - 0.5) * 24, min(1, s * 1.25 + 0.08), v)
    return c


def palettes():
    sources = []
    for name, textures, turn in (('leafy', LEAFY, leafy), ('spore', SPORE, spore)):
        colours = {}
        files = [f'block/{t}' for t in textures] + (['item/glow_berries'] if name == 'leafy' else [])
        for t in files:
            img = Image.open(io.BytesIO(JAR.read(f'assets/minecraft/textures/{t}.png'))).convert('RGBA')
            for p in img.getdata():
                if p[3]:
                    colours[p[:3]] = turn(p[:3])
        keys = sorted(colours)
        for kind, row in (('key', keys), ('violet', [colours[k] for k in keys])):
            img = Image.new('RGBA', (len(row), 1))
            img.putdata([c + (255,) for c in row])
            path = os.path.join(A, 'textures', 'palette', f'{name}_{kind}.png')
            os.makedirs(os.path.dirname(path), exist_ok=True)
            img.save(path)
        sources.append({'type': 'minecraft:paletted_permutations', 'textures': [f'minecraft:{t}' for t in files],
                        'palette_key': f'otherside:palette/{name}_key', 'permutations': {'otherside_violet': f'otherside:palette/{name}_violet'}})
    write(os.path.join(RES, 'assets', 'minecraft', 'atlases', 'blocks.json'), {'sources': sources})


def look(out):
    """A sheet of the textures as the palettes make them (for the eye, not for the game)."""
    img = Image.new('RGBA', (8 * 68, 4 * 68), (60, 60, 70, 255))
    for n, t in enumerate([f'block/{t}' for t in LEAFY + SPORE] + ['item/glow_berries']):
        one = Image.open(io.BytesIO(JAR.read(f'assets/minecraft/textures/{t}.png'))).convert('RGBA')
        turn = spore if 'spore' in t else leafy
        one.putdata([turn(p[:3]) + (p[3],) for p in one.getdata()])
        one = one.resize((64, 64), Image.NEAREST)
        img.alpha_composite(one, (n % 8 * 68 + 2, n // 8 * 68 + 2))
    img.resize((img.width * 2, img.height * 2), Image.NEAREST).save(out)


# ------------------------------------------------------------------------------------------------------------------ states and models

def texture(ref):
    name = ref.split(':')[-1]
    return f'minecraft:{name}_otherside_violet' if name.split('/')[-1] in LEAFY + SPORE else (ref if ':' in ref else 'minecraft:' + ref)


def ours(model):
    """The game's block model in our colours, a child of its own (or of its parent, when it is only textures)."""
    name = model.split('/')[-1]
    m = game(f'assets/minecraft/models/block/{name}.json')
    new = f'violet_{name}'
    render = 'minecraft:cutout_mipped' if name.endswith('_leaves') else None if name in ('moss_block', 'moss_carpet') else 'minecraft:cutout'
    textures = {k: texture(v) for k, v in m.get('textures', {}).items()}
    if 'azalea' in name and 'leaves' not in name:                       # its stalk is named by the template
        textures |= {'plant': texture('block/azalea_plant'), 'particle': texture('block/azalea_plant')}
    parent = m['parent'] if 'elements' not in m else f'minecraft:block/{name}'
    write(os.path.join(A, 'models', 'block', new + '.json'), {'parent': parent} | ({'render_type': render} if render else {}) | {'textures': textures})
    return f'otherside:block/{new}'


def models():
    for theirs, mine in OURS.items():
        state = game(f'assets/minecraft/blockstates/{theirs}.json')

        def walk(o):
            if isinstance(o, dict):
                return {k: ours(v) if k == 'model' else walk(v) for k, v in o.items()}
            return [walk(v) for v in o] if isinstance(o, list) else o
        write(os.path.join(A, 'blockstates', mine + '.json'), walk(state))
        if theirs in ('cave_vines', 'cave_vines_plant', 'big_dripleaf_stem'):
            continue
        item = game(f'assets/minecraft/models/item/{theirs}.json')
        item['parent'] = 'otherside:block/violet_' + item['parent'].split('/')[-1]
        write(os.path.join(A, 'models', 'item', mine + '.json'), item)
    # the ore: the game's stone, and over it the gems in a layer of their own that shines a little by itself
    face = lambda tex, **more: {s: {'texture': tex, 'cullface': s} | more for s in ('north', 'south', 'east', 'west', 'up', 'down')}
    for name, stone, end in (('vesperite_ore', 'minecraft:block/stone', 'minecraft:block/stone'),
                             ('deepslate_vesperite_ore', 'minecraft:block/deepslate', 'minecraft:block/deepslate_top')):
        rock = face('#side')
        rock['up'] = {'texture': '#end', 'cullface': 'up'}
        rock['down'] = {'texture': '#end', 'cullface': 'down'}
        write(os.path.join(A, 'models', 'block', name + '.json'), {
            'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout_mipped',
            'textures': {'side': stone, 'end': end, 'gems': f'otherside:block/{name}', 'particle': stone},
            'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': rock},
                         {'from': [0, 0, 0], 'to': [16, 16, 16], 'neoforge_data': {'block_light': 7}, 'faces': face('#gems')}]})
        write(os.path.join(A, 'blockstates', name + '.json'), {'variants': {'': {'model': f'otherside:block/{name}'}}})
        write(os.path.join(A, 'models', 'item', name + '.json'), {'parent': f'otherside:block/{name}'})
    for name in ('vesperite', 'violet_glow_berries'):
        write(os.path.join(A, 'models', 'item', name + '.json'), {'parent': 'minecraft:item/generated', 'textures': {
            'layer0': 'otherside:item/vesperite' if name == 'vesperite' else 'minecraft:item/glow_berries_otherside_violet'}})


GEMS = {'o': '2a1046', 'd': '4d1f86', 'm': '7a35c8', 'l': 'a862f2', 'h': 'd9a6ff', 'c': '7df0f4', 's': '56565a', 'S': '38383e'}
ORE = """
................
...oo...........
..omlo.....oo...
..dmhmo...olmo..
..odmmo..omhlmo.
...ooo...odmmdo.
..........odmo..
.....oo....oo...
....olmo........
...omhcmo...oo..
...odmmdo..olmo.
....odmo...omhmo
.oo..oo....odmdo
omlo........ooo.
odmmo...........
.ooo............
"""


def ore():
    for name, stone in (('vesperite_ore', None), ('deepslate_vesperite_ore', 'deep')):
        img = Image.new('RGBA', (16, 16))
        rows = ORE.strip('\n').split('\n')
        for y, row in enumerate(rows):
            for x, k in enumerate(row):
                if k != '.':
                    c = GEMS[k]
                    c = tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
                    if stone and k == 'o':
                        c = (0x1c, 0x0c, 0x30)
                    img.putpixel((x, y), c + (255,))
        img.save(os.path.join(A, 'textures', 'block', name + '.png'))
    drop = ['...oo...', '...ol...', '..olmo..', '..ommo..', '.olhmmo.', '.olmmdo.', '.ommddo.', '..oooo..']
    ramp = {'o': '0f5a52', 'l': 'c8fff0', 'h': 'f2fffb', 'm': '5cf5c8', 'd': '2cc4a0'}
    img = Image.new('RGBA', (8, 8))
    for y, row in enumerate(drop):
        for x, k in enumerate(row):
            if k != '.':
                img.putpixel((x, y), tuple(int(ramp[k][i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    img.save(os.path.join(A, 'textures', 'entity', 'poison_drop.png'))


# ------------------------------------------------------------------------------------------------------------------ data

NAMES = re.compile(r'"minecraft:(' + '|'.join(sorted(THINGS, key=len, reverse=True)) + r')"')


def turned(o):
    return json.loads(NAMES.sub(lambda m: f'"otherside:{THINGS[m.group(1)]}"', json.dumps(o)))


def features():
    done = {}

    def has(name):
        try:
            return f'data/minecraft/worldgen/configured_feature/{name}.json' in JAR.namelist()
        except KeyError:
            return False

    def configured(name):
        """Ours of the game's configured feature, or its own id when nothing violet is in it."""
        if name in done:
            return done[name]
        done[name] = f'otherside:violet_{name}'
        raw = game(f'data/minecraft/worldgen/configured_feature/{name}.json')
        new = nested(turned(raw))
        if new == raw:
            done[name] = f'minecraft:{name}'
        else:
            write(os.path.join(D, 'worldgen', 'configured_feature', f'violet_{name}.json'), new)
        return done[name]

    def nested(o):
        if isinstance(o, dict):
            return {k: configured(v.split(':')[1]) if k in ('feature', 'vegetation_feature') and isinstance(v, str) and v.startswith('minecraft:') and has(v.split(':')[1])
                    else nested(v) for k, v in o.items()}
        if isinstance(o, list):
            return [configured(v.split(':')[1]) if isinstance(v, str) and v.startswith('minecraft:') and has(v.split(':')[1]) else nested(v) for v in o]
        return o

    configured('moss_patch_bonemeal')
    configured('azalea_tree')
    biome = game('data/minecraft/worldgen/biome/lush_caves.json')
    for step in biome['features']:
        for i, f in enumerate(step):
            name = f.split(':')[1]
            placed = game(f'data/minecraft/worldgen/placed_feature/{name}.json')
            if placed['feature'].split(':')[1] in ('vines', 'patch_tall_grass'):
                continue                                                # the biome's own colours are enough for them
            new = turned(placed) | {'feature': configured(placed['feature'].split(':')[1])}
            if new != placed:
                write(os.path.join(D, 'worldgen', 'placed_feature', f'violet_{name}.json'), new)
                step[i] = f'otherside:violet_{name}'
    # the Vesperite, as rare as the diamond, at whatever depth the caves lie
    target = lambda tag, block: {'target': {'predicate_type': 'minecraft:tag_match', 'tag': tag}, 'state': {'Name': block}}
    write(os.path.join(D, 'worldgen', 'configured_feature', 'vesperite_ore.json'), {'type': 'minecraft:ore', 'config': {
        'discard_chance_on_air_exposure': 0.0, 'size': 4, 'targets': [target('minecraft:stone_ore_replaceables', 'otherside:vesperite_ore'),
                                                                     target('minecraft:deepslate_ore_replaceables', 'otherside:deepslate_vesperite_ore')]}})
    write(os.path.join(D, 'worldgen', 'placed_feature', 'vesperite_ore.json'), {'feature': 'otherside:vesperite_ore', 'placement': [
        {'type': 'minecraft:count', 'count': 7}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'above_bottom': 4}, 'max_inclusive': {'absolute': 64}}},
        {'type': 'minecraft:biome'}]})
    ores = biome['features'][6]
    ores.insert(ores.index('minecraft:underwater_magma'), 'otherside:vesperite_ore')
    biome['effects'] |= {'grass_color': 0x9A66E4, 'foliage_color': 0x7E46CC, 'water_color': 0x6A62E8, 'water_fog_color': 0x170B38, 'fog_color': 0xB9A6E0,
                         'particle': {'options': {'type': 'otherside:violet_mote'}, 'probability': 0.004}}
    write(os.path.join(D, 'worldgen', 'biome', 'violet_lush_caves.json'), biome)


def data():
    for theirs, mine in OURS.items():
        path = f'data/minecraft/loot_table/blocks/{theirs}.json'
        if path in JAR.namelist():
            table = turned(game(path))
            table['random_sequence'] = f'otherside:blocks/{mine}'
            write(os.path.join(D, 'loot_table', 'blocks', mine + '.json'), table)
    for name, theirs in (('vesperite_ore', 'diamond_ore'), ('deepslate_vesperite_ore', 'deepslate_diamond_ore')):
        table = json.loads(json.dumps(game(f'data/minecraft/loot_table/blocks/{theirs}.json')).replace(f'minecraft:{theirs}', f'otherside:{name}')
                           .replace('minecraft:diamond', 'otherside:vesperite'))
        table['random_sequence'] = f'otherside:blocks/{name}'
        write(os.path.join(D, 'loot_table', 'blocks', name + '.json'), table)
    # every tag of the game that names one of theirs names ours too
    for path in JAR.namelist():
        m = re.fullmatch(r'data/(minecraft|c)/tags/(block|item|worldgen/biome)/(.+)\.json', path)
        if not m or m.group(3) == 'flower_pots':
            continue
        values = [v if isinstance(v, str) else v['id'] for v in game(path)['values']]
        names = {'minecraft:lush_caves': 'otherside:violet_lush_caves'} if m.group(2) == 'worldgen/biome' else {f'minecraft:{a}': f'otherside:{b}' for a, b in THINGS.items()}
        mine = [names[v] for v in values if v in names]
        if mine:
            join(os.path.join(RES, 'data', m.group(1), 'tags', *m.group(2).split('/'), *m.group(3).split('/')) + '.json', *mine)
    tags = os.path.join(RES, 'data', 'minecraft', 'tags', 'block')
    ores = ('otherside:vesperite_ore', 'otherside:deepslate_vesperite_ore')
    join(os.path.join(tags, 'mineable', 'pickaxe.json'), *ores)
    join(os.path.join(tags, 'needs_iron_tool.json'), *ores)
    for kind in ('block', 'item'):
        join(os.path.join(RES, 'data', 'c', 'tags', kind, 'ores.json'), *ores)
    join(os.path.join(RES, 'data', 'c', 'tags', 'item', 'gems.json'), 'otherside:vesperite')
    path = os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json')
    compost = json.load(open(path, encoding='utf-8'))
    for name, chance in (('violet_moss_block', 0.65), ('violet_moss_carpet', 0.3), ('violet_azalea', 0.65), ('flowering_violet_azalea', 0.85), ('violet_azalea_leaves', 0.3),
                         ('flowering_violet_azalea_leaves', 0.5), ('violet_spore_blossom', 0.65), ('violet_big_dripleaf', 0.65), ('violet_small_dripleaf', 0.3), ('violet_glow_berries', 0.3)):
        compost['values'][f'otherside:{name}'] = {'chance': chance}
    write(path, compost)
    write(os.path.join(D, 'recipe', 'violet_moss_carpet.json'), {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['MM'],
                                                                 'key': {'M': {'item': 'otherside:violet_moss_block'}}, 'result': {'id': 'otherside:violet_moss_carpet', 'count': 3}})


if __name__ == '__main__':
    import sys
    palettes()
    models()
    ore()
    features()
    data()
    if len(sys.argv) > 1:
        look(sys.argv[1])
