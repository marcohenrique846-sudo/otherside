"""1.104.0: everything of the Crimson Eden that is not code: textures (tools/eden_1104_textures.py), models, loot, recipes, tags, its biomes and
what grows in them, and the texts. Run at the project's root, as often as one likes:

    python tools/eden_1104_assets.py
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import eden_1104_textures  # noqa: E402
from violet_1102_assets import A, D, JAR, RES, join, write  # noqa: E402

M = 'otherside:'
NAMES = set(JAR.namelist())
WOODS = ['planks', 'stairs', 'slab', 'fence', 'fence_gate', 'door', 'trapdoor', 'button', 'pressure_plate', 'sapling', 'leaves', 'log', 'wood']
CUTOUT = {'door': 'cutout', 'trapdoor': 'cutout', 'sapling': 'cutout', 'leaves': 'cutout_mipped'}


def turned(text, was, now):
    """The game's file for its block {@code was}, as ours for {@code now}."""
    text = re.sub(rf'"(#?)(?:minecraft:)?((?:blocks/|block/|item/)?(?:stripped_)?){was}', rf'"\1{M}\2{now}', text)
    return json.loads(text)


def like(was, now, name, kinds=('blockstates', 'models', 'item', 'loot')):
    """Our {@code now + name} in everything as the game's {@code was + name}."""
    for p in NAMES:
        file = os.path.basename(p)
        head = p[:-len(file)]
        if not file.endswith('.json') or 'hanging' in file or 'sign' in file or 'potted' in file:
            continue
        body = file[:-5]
        if head == 'assets/minecraft/blockstates/' and body == was + name and 'blockstates' in kinds:
            out = os.path.join(A, 'blockstates')
        elif head == 'assets/minecraft/models/item/' and body == was + name and 'item' in kinds:
            out = os.path.join(A, 'models', 'item')
        elif head == 'assets/minecraft/models/block/' and re.fullmatch(re.escape(was + name) + r'(_x|_y|_z|_top|_bottom|_horizontal|_left|_right|_open|_pressed|_down|_inventory|_inner|_outer|_side|_side_tall|_post|_wall)*', body) and 'models' in kinds:
            out = os.path.join(A, 'models', 'block')
        elif head == 'data/minecraft/loot_table/blocks/' and body == was + name and 'loot' in kinds:
            out = os.path.join(D, 'loot_table', 'blocks')
        else:
            continue
        data = turned(JAR.read(p).decode(), was, now)
        if out.endswith('block') and 'textures' in data:
            for end, kind in CUTOUT.items():
                if name.endswith(end):
                    data['render_type'] = 'minecraft:' + kind
        write(os.path.join(out, file.replace(was, now)), data)


# ------------------------------------------------------------------------------------------------------------------ blocks

def state(name, data):
    write(os.path.join(A, 'blockstates', name + '.json'), data)


def model(name, data, kind='block'):
    write(os.path.join(A, 'models', kind, name + '.json'), data)


def one(name, variants=None):
    state(name, {'variants': {'': variants or {'model': f'{M}block/{name}'}}})


def item(name, texture=None):
    model(name, {'parent': f'{M}block/{name}'} if texture is None else {'parent': 'minecraft:item/generated', 'textures': {'layer0': M + texture}}, 'item')


def cross(name, texture=None):
    model(name, {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': f'{M}block/{texture or name}'}})


def blocks():
    for name in WOODS:
        like('cherry', 'blushwood', '_' + name)
    for name in ('_log', '_wood'):
        like('stripped_cherry', 'stripped_blushwood', name)
    for name in ('deepslate_brick_stairs', 'deepslate_brick_slab', 'deepslate_brick_wall'):
        like('deepslate_brick', 'dawnstone_brick', name[len('deepslate_brick'):])
    # leaves: as they are, each turned its own way, so that a crown shows no grid
    for name in ('blushwood_leaves', 'flowering_blushwood_leaves'):
        model(name, {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped', 'textures': {'all': f'{M}block/{name}'}})
        one(name, [{'model': f'{M}block/{name}'}, {'model': f'{M}block/{name}', 'y': 90}, {'model': f'{M}block/{name}', 'y': 180}, {'model': f'{M}block/{name}', 'y': 270}])
        item(name)
    loot = json.loads(open(os.path.join(D, 'loot_table', 'blocks', 'blushwood_leaves.json'), encoding='utf-8').read())
    text = json.dumps(loot).replace('blushwood_leaves', 'flowering_blushwood_leaves')
    write(os.path.join(D, 'loot_table', 'blocks', 'flowering_blushwood_leaves.json'), json.loads(text))

    for name in ('veilcap_block', 'dawnstone', 'dawnstone_bricks', 'blush_sand'):
        model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}block/{name}'}})
        item(name)
        turns = name in ('blush_sand', 'veilcap_block')
        one(name, [{'model': f'{M}block/{name}', 'y': y} if y else {'model': f'{M}block/{name}'} for y in (0, 90, 180, 270)] if turns else None)
    model('veilcap_stem', {'parent': 'minecraft:block/cube_column', 'textures': {'side': M + 'block/veilcap_stem', 'end': M + 'block/veilcap_stem_top'}})
    state('veilcap_stem', {'variants': {'axis=x': {'model': M + 'block/veilcap_stem', 'x': 90, 'y': 90}, 'axis=y': {'model': M + 'block/veilcap_stem'}, 'axis=z': {'model': M + 'block/veilcap_stem', 'x': 90}}})
    item('veilcap_stem')
    model('blush_turf', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': M + 'block/blush_turf_top', 'side': M + 'block/blush_turf_side', 'bottom': M + 'block/dawnstone'}})
    one('blush_turf', [{'model': M + 'block/blush_turf', 'y': y} if y else {'model': M + 'block/blush_turf'} for y in (0, 90, 180, 270)])
    item('blush_turf')

    for name in ('blush_grass', 'coral_star', 'dawn_bell', 'veilcap', 'blush_veil', 'blush_veil_plant'):
        cross(name)
        if name != 'veilcap':
            one(name)
        if name != 'blush_veil_plant':
            item(name, f'block/{name}')
    state('veilcap', {'variants': {'stage=0': {'model': M + 'block/veilcap'}, 'stage=1': {'model': M + 'block/veilcap'}}})
    for name in ('tall_blush_grass', 'blush_reed'):
        cross(name + '_bottom')
        cross(name + '_top')
        state(name, {'variants': {'half=lower': {'model': f'{M}block/{name}_bottom'}, 'half=upper': {'model': f'{M}block/{name}_top'}}})
        item(name, f'block/{name}_top')
    state('blush_lily', {'variants': {'': [{'model': M + 'block/blush_lily', 'y': y} if y else {'model': M + 'block/blush_lily'} for y in (0, 90, 180, 270)]}})
    model('blush_lily', {'parent': 'minecraft:block/lily_pad', 'render_type': 'minecraft:cutout', 'textures': {'texture': M + 'block/blush_lily', 'particle': M + 'block/blush_lily'}})
    item('blush_lily', 'block/blush_lily')

    petals = JAR.read('assets/minecraft/blockstates/pink_petals.json').decode().replace('minecraft:block/pink_petals', M + 'block/blushwood_petals')
    state('blushwood_petals', json.loads(petals))
    for i in range(1, 5):
        model(f'blushwood_petals_{i}', {'parent': f'minecraft:block/flowerbed_{i}', 'render_type': 'minecraft:cutout',
                                        'textures': {'flowerbed': M + 'block/blushwood_petals', 'stem': M + 'block/blushwood_petals_stem'}})
    item('blushwood_petals', 'item/blushwood_petals')
    lume()


def lume():
    def box(a, b, faces, **more):
        return {'from': a, 'to': b, 'faces': {k: {'uv': uv, 'texture': '#all'} for k, uv in faces.items()}, **more}

    def fruit(y, stalk):
        side = [0, 0, 6, 7]
        out = [box([5, y, 5], [11, y + 7, 11], {'north': side, 'south': side, 'east': side, 'west': side, 'up': [6, 0, 12, 6], 'down': [6, 6, 8, 8]}),
               box([4, y + 7.02, 4], [12, y + 7.02, 12], {'up': [8, 8, 16, 16], 'down': [8, 8, 16, 16]})]
        if stalk:
            out.append(box([7.5, y + 7, 7.5], [8.5, 16, 8.5], {s: [0, 8, 1, 8 + 9 - y] for s in ('north', 'south', 'east', 'west')}))
            out.append(box([4.5, y + 9, 8], [11.5, y + 13, 8], {'north': [12, 0, 16, 4], 'south': [12, 0, 16, 4]}, rotation={'angle': 45, 'axis': 'y', 'origin': [8, 8, 8]}))
        else:
            out.append(box([7.5, y + 7, 7.5], [8.5, y + 9, 8.5], {s: [0, 8, 1, 10] for s in ('north', 'south', 'east', 'west')}))
        return out

    for name, y, stalk in (('lume', 0, False), ('lume_hanging', 2, True)):
        model(name, {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
                     'textures': {'all': M + 'block/lume', 'particle': M + 'block/veilcap_block'}, 'elements': fruit(y, stalk)})
    state('lume', {'variants': {'hanging=false': {'model': M + 'block/lume'}, 'hanging=true': {'model': M + 'block/lume_hanging'}}})
    item('lume', 'item/lume')


# ------------------------------------------------------------------------------------------------------------------ loot, recipes, tags

def drops(name, entry=None, conditions=None, count=1):
    e = {'type': 'minecraft:item', 'name': M + (entry or name)}
    if count > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': float(count)}]
    pool = {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [e], 'conditions': conditions or [{'condition': 'minecraft:survives_explosion'}]}
    write(os.path.join(D, 'loot_table', 'blocks', name + '.json'), {'type': 'minecraft:block', 'pools': [pool]})


def loot():
    for name in ('veilcap_stem', 'veilcap_block', 'veilcap', 'lume', 'dawnstone', 'dawnstone_bricks', 'blush_sand', 'coral_star', 'dawn_bell', 'blush_lily'):
        drops(name)
    drops('blush_reed', conditions=[{'condition': 'minecraft:block_state_property', 'block': M + 'blush_reed', 'properties': {'half': 'lower'}}, {'condition': 'minecraft:survives_explosion'}])
    for was, now, swap in (('crimson_nylium', 'blush_turf', {'minecraft:crimson_nylium': M + 'blush_turf', 'minecraft:netherrack': M + 'dawnstone'}),
                           ('pink_petals', 'blushwood_petals', {'minecraft:pink_petals': M + 'blushwood_petals'}),
                           ('short_grass', 'blush_grass', {'minecraft:short_grass': M + 'blush_grass'}),
                           ('tall_grass', 'tall_blush_grass', {'minecraft:tall_grass': M + 'tall_blush_grass', 'minecraft:short_grass': M + 'blush_grass'}),
                           ('weeping_vines', 'blush_veil', {'minecraft:weeping_vines': M + 'blush_veil'}),
                           ('weeping_vines_plant', 'blush_veil_plant', {'minecraft:weeping_vines': M + 'blush_veil'})):
        text = JAR.read(f'data/minecraft/loot_table/blocks/{was}.json').decode()
        for a, b in swap.items():
            text = text.replace(f'"{a}"', f'"{b}"')
        write(os.path.join(D, 'loot_table', 'blocks', now + '.json'), json.loads(text.replace(f'minecraft:blocks/{was}', f'{M}blocks/{now}')))


def recipe(name, data):
    write(os.path.join(D, 'recipe', name + '.json'), data)


def recipes():
    for p in NAMES:
        r = re.fullmatch(r'data/minecraft/recipe/((?:stripped_)?cherry_(\w+))\.json', p)
        if r and r.group(2) in WOODS:
            recipe(r.group(1).replace('cherry', 'blushwood'), turned(JAR.read(p).decode(), 'cherry', 'blushwood'))
    for shape in ('stairs', 'slab', 'wall'):
        recipe(f'dawnstone_brick_{shape}', turned(JAR.read(f'data/minecraft/recipe/deepslate_brick_{shape}.json').decode(), 'deepslate_brick', 'dawnstone_brick'))
        for of in ('dawnstone', 'dawnstone_bricks'):
            recipe(f'dawnstone_brick_{shape}_from_{of}_stonecutting', {'type': 'minecraft:stonecutting', 'ingredient': {'item': M + of},
                                                                     'result': {'id': f'{M}dawnstone_brick_{shape}', 'count': 2 if shape == 'slab' else 1}})
    recipe('dawnstone_bricks', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': {'item': M + 'dawnstone'}},
                                'result': {'id': M + 'dawnstone_bricks', 'count': 4}})
    recipe('dawnstone_bricks_from_dawnstone_stonecutting', {'type': 'minecraft:stonecutting', 'ingredient': {'item': M + 'dawnstone'}, 'result': {'id': M + 'dawnstone_bricks', 'count': 1}})
    recipe('blushwood_planks_from_veilcap_stem', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'planks', 'ingredients': [{'item': M + 'veilcap_stem'}],
                                                  'result': {'id': M + 'blushwood_planks', 'count': 2}})
    for of, dye in (('coral_star', 'pink_dye'), ('dawn_bell', 'white_dye'), ('blushwood_petals', 'pink_dye')):
        recipe(f'{dye}_from_{of}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': dye, 'ingredients': [{'item': M + of}], 'result': {'id': 'minecraft:' + dye, 'count': 1}})


def tags():
    b, i = (os.path.join(RES, 'data', 'minecraft', 'tags', k) for k in ('block', 'item'))
    w = lambda *names: [M + 'blushwood_' + n for n in names]
    logs = [M + n for n in ('blushwood_log', 'blushwood_wood', 'stripped_blushwood_log', 'stripped_blushwood_wood')]
    for kind in ('block', 'item'):
        write(os.path.join(D, 'tags', kind, 'blushwood_logs.json'), {'values': logs})
    leaves = [M + 'blushwood_leaves', M + 'flowering_blushwood_leaves']
    small = [M + 'coral_star', M + 'dawn_bell']
    both = {'logs_that_burn': ['#' + M + 'blushwood_logs'], 'planks': w('planks'), 'wooden_stairs': w('stairs'), 'wooden_slabs': w('slab'), 'wooden_fences': w('fence'),
            'wooden_doors': w('door'), 'wooden_trapdoors': w('trapdoor'), 'wooden_buttons': w('button'), 'wooden_pressure_plates': w('pressure_plate'), 'fence_gates': w('fence_gate'),
            'leaves': leaves, 'saplings': w('sapling'), 'small_flowers': small, 'flowers': w('petals'), 'dirt': [M + 'blush_turf'], 'sand': [M + 'blush_sand'],
            'stairs': [M + 'dawnstone_brick_stairs'], 'slabs': [M + 'dawnstone_brick_slab'], 'walls': [M + 'dawnstone_brick_wall']}
    for tag, values in both.items():
        join(os.path.join(b, tag + '.json'), *values)
        join(os.path.join(i, tag + '.json'), *values)
    grasses = [M + 'blush_grass', M + 'tall_blush_grass']
    only = {'mineable/axe': [M + 'veilcap_stem'], 'mineable/hoe': leaves + [M + 'veilcap_block'], 'mineable/shovel': [M + 'blush_sand'],
            'mineable/pickaxe': [M + n for n in ('blush_turf', 'dawnstone', 'dawnstone_bricks', 'dawnstone_brick_stairs', 'dawnstone_brick_slab', 'dawnstone_brick_wall')],
            'climbable': [M + 'blush_veil', M + 'blush_veil_plant'], 'replaceable': grasses, 'replaceable_by_trees': grasses + [M + 'blush_reed', M + 'blushwood_petals'] + small + [M + 'veilcap'],
            'sword_efficient': grasses + small + w('petals', 'sapling') + [M + 'veilcap', M + 'blush_reed', M + 'blush_lily'], 'inside_step_sound_blocks': w('petals'),
            'enderman_holdable': [M + 'blush_turf'] + small, 'animals_spawnable_on': [M + 'blush_turf'], 'rabbits_spawnable_on': [M + 'blush_turf'], 'foxes_spawnable_on': [M + 'blush_turf'],
            'parrots_spawnable_on': [M + 'blush_turf'], 'mooshrooms_spawnable_on': [M + 'blush_turf'], 'frog_prefer_jump_to': [M + 'blush_lily'], 'bamboo_plantable_on': [M + 'blush_turf']}
    for tag, values in only.items():
        join(os.path.join(b, *(tag + '.json').split('/')), *values)
    for tag in ('stone_crafting_materials', 'stone_tool_materials'):
        join(os.path.join(i, tag + '.json'), M + 'dawnstone')
    write(os.path.join(D, 'tags', 'worldgen', 'biome', 'is_crimson_eden.json'), {'values': [M + n for n in BIOMES]})
    path = os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json')
    table = json.load(open(path, encoding='utf-8'))
    for names, chance in ((leaves + grasses[:1] + w('sapling', 'petals'), 0.3), ([M + 'blush_veil', M + 'tall_blush_grass', M + 'blush_reed'], 0.5),
                          (small + [M + 'veilcap', M + 'blush_lily', M + 'lume'], 0.65), ([M + 'veilcap_block'], 0.85)):
        for n in names:
            table['values'][n] = {'chance': chance}
    write(path, table)


# ------------------------------------------------------------------------------------------------------------------ what grows

# zenith, horizon; the water is the same clear turquoise everywhere
BIOMES = {
    'blushwood_forest': {'sky': 0xFAC6BA, 'fog': 0xFFE4D2, 'music': 'cherry_grove', 'features': ['eden_great_trees', 'eden_forest_trees', 'eden_bushes'],
                         'creature': [('rabbit', 8, 2, 4), ('sheep', 7, 2, 4), ('fox', 4, 1, 3), ('parrot', 6, 1, 3), ('bee', 4, 1, 3)]},
    'veil_grove': {'sky': 0xF7C0C2, 'fog': 0xFFDDD6, 'music': 'lush_caves', 'features': ['eden_grove_trees'],
                   'creature': [('mooshroom', 10, 2, 4), ('rabbit', 4, 2, 3)]},
    'dawn_meadows': {'sky': 0xFBCDB8, 'fog': 0xFFE8D0, 'music': 'meadow', 'features': ['eden_meadow_trees', 'eden_bushes'],
                     'creature': [('sheep', 10, 2, 5), ('cow', 8, 2, 4), ('horse', 5, 2, 5), ('rabbit', 6, 2, 4), ('bee', 8, 2, 4)]},
    'rosewater_shallows': {'sky': 0xFAC9BE, 'fog': 0xFFE5D6, 'music': 'flower_forest', 'features': ['eden_shore_trees'],
                           'creature': [('turtle', 6, 2, 5)], 'water_ambient': [('tropical_fish', 20, 6, 8), ('pufferfish', 2, 1, 2)], 'water_creature': [('dolphin', 2, 1, 2), ('squid', 3, 1, 3)]},
}


def feature(name, trees=None, kind='eden_tree', config=None, place=None):
    """A configured feature and, with {@code place}, the placed one of the same name."""
    if trees:
        config = {'trees': [{'kind': k, 'weight': n} for k, n in trees.items()]} | ({'seek': True} if place is not None else {})
    write(os.path.join(D, 'worldgen', 'configured_feature', name + '.json'), {'type': kind if ':' in kind else M + kind, 'config': config or {}})
    if place is not None:
        write(os.path.join(D, 'worldgen', 'placed_feature', name + '.json'), {'feature': M + name, 'placement': place})


def worldgen():
    # (bright by itself, always the same soft morning, and nothing hostile in any shade of it)
    write(os.path.join(D, 'dimension_type', 'crimson_eden.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False,
        'coordinate_scale': 1.0, 'ambient_light': 0.55, 'fixed_time': 2600, 'min_y': 0, 'height': 256, 'logical_height': 256, 'effects': M + 'crimson_eden',
        'infiniburn': '#minecraft:infiniburn_overworld', 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    square, biome = {'type': 'minecraft:in_square'}, {'type': 'minecraft:biome'}
    count = lambda n: {'type': 'minecraft:count', 'count': n}
    rare = lambda n: {'type': 'minecraft:rarity_filter', 'chance': n}
    feature('blushwood', {'blushwood': 1})
    feature('blushwood_young', {'young': 1})
    feature('blushwood_great', {'great': 1})
    feature('veilcap_bell', {'bell': 3, 'sprout': 1})
    feature('veilcap_broad', {'broad': 1})
    feature('eden_great_trees', {'great': 1}, place=[rare(3), count(2), square, biome])
    feature('eden_forest_trees', {'blushwood': 9, 'young': 4}, place=[count(6), square, biome])
    feature('eden_bushes', {'bush': 1}, place=[count(1), square, biome])
    feature('eden_grove_trees', {'bell': 6, 'broad': 4, 'sprout': 5}, place=[count(13), square, biome])
    feature('eden_meadow_trees', {'windswept': 3, 'young': 1}, place=[rare(2), count(1), square, biome])
    feature('eden_shore_trees', {'shore': 1}, place=[count(3), square, biome])
    feature('eden_growth', kind='eden_growth', place=[])
    feature('eden_falls', kind='eden_falls', place=[rare(2)])
    feature('eden_pool', kind='eden_pool', place=[rare(3), square, {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, biome])
    for name, b in BIOMES.items():
        steps = [[] for _ in range(11)]
        if name != 'rosewater_shallows':
            steps[1] = [M + 'eden_pool']
        steps[8] = [M + 'eden_falls']
        steps[9] = [M + f for f in b['features']] + [M + 'eden_growth']
        spawners = {k: [{'type': 'minecraft:' + t, 'weight': w, 'minCount': lo, 'maxCount': hi} for t, w, lo, hi in b.get(k, [])]
                    for k in ('ambient', 'axolotls', 'creature', 'misc', 'monster', 'underground_water_creature', 'water_ambient', 'water_creature')}
        write(os.path.join(D, 'worldgen', 'biome', name + '.json'), {
            'has_precipitation': False, 'temperature': 0.8, 'downfall': 0.6, 'creature_spawn_probability': 0.14, 'carvers': {}, 'features': steps, 'spawners': spawners, 'spawn_costs': {},
            'effects': {'fog_color': b['fog'], 'sky_color': b['sky'], 'water_color': 0x52D9D6, 'water_fog_color': 0x59C4C6, 'grass_color': 0xF2A08C, 'foliage_color': 0xEE7B6C,
                        'music': {'sound': 'minecraft:music.overworld.' + b['music'], 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': False}}})


# ------------------------------------------------------------------------------------------------------------------ texts

def t(pt, en):
    return pt, en


TEXTS = {
    'creative.otherside.section.eden': t('Éden Rubro', 'Crimson Eden'),
    'commands.otherside.eden.failed': t('Não deu para levar ninguém ao Éden Rubro', 'Nobody could be taken to the Crimson Eden'),
    'dimension.otherside.crimson_eden': t('Éden Rubro', 'Crimson Eden'),
    'biome.otherside.blushwood_forest': t('Bosque de Pau-rubro', 'Blushwood Forest'),
    'biome.otherside.veil_grove': t('Bosque dos Véus', 'Veil Grove'),
    'biome.otherside.dawn_meadows': t('Campos da Aurora', 'Dawn Meadows'),
    'biome.otherside.rosewater_shallows': t('Rasos Rosados', 'Rosewater Shallows'),
    'block.otherside.blushwood_log': t('Tronco de Pau-rubro', 'Blushwood Log'),
    'block.otherside.stripped_blushwood_log': t('Tronco de Pau-rubro Descascado', 'Stripped Blushwood Log'),
    'block.otherside.blushwood_wood': t('Madeira de Pau-rubro', 'Blushwood Wood'),
    'block.otherside.stripped_blushwood_wood': t('Madeira de Pau-rubro Descascada', 'Stripped Blushwood Wood'),
    'block.otherside.blushwood_planks': t('Tábuas de Pau-rubro', 'Blushwood Planks'),
    'block.otherside.blushwood_stairs': t('Escadas de Pau-rubro', 'Blushwood Stairs'),
    'block.otherside.blushwood_slab': t('Laje de Pau-rubro', 'Blushwood Slab'),
    'block.otherside.blushwood_fence': t('Cerca de Pau-rubro', 'Blushwood Fence'),
    'block.otherside.blushwood_fence_gate': t('Portão de Pau-rubro', 'Blushwood Fence Gate'),
    'block.otherside.blushwood_door': t('Porta de Pau-rubro', 'Blushwood Door'),
    'block.otherside.blushwood_trapdoor': t('Alçapão de Pau-rubro', 'Blushwood Trapdoor'),
    'block.otherside.blushwood_button': t('Botão de Pau-rubro', 'Blushwood Button'),
    'block.otherside.blushwood_pressure_plate': t('Placa de Pressão de Pau-rubro', 'Blushwood Pressure Plate'),
    'block.otherside.blushwood_leaves': t('Folhas de Pau-rubro', 'Blushwood Leaves'),
    'block.otherside.flowering_blushwood_leaves': t('Folhas de Pau-rubro Floridas', 'Flowering Blushwood Leaves'),
    'block.otherside.blushwood_sapling': t('Muda de Pau-rubro', 'Blushwood Sapling'),
    'block.otherside.blushwood_petals': t('Pétalas de Pau-rubro', 'Blushwood Petals'),
    'block.otherside.veilcap_stem': t('Talo de Cogumelo-véu', 'Veilcap Stem'),
    'block.otherside.veilcap_block': t('Bloco de Cogumelo-véu', 'Veilcap Block'),
    'block.otherside.veilcap': t('Cogumelo-véu', 'Veilcap'),
    'block.otherside.blush_veil': t('Véu Pendente', 'Hanging Veil'),
    'block.otherside.blush_veil_plant': t('Véu Pendente', 'Hanging Veil'),
    'block.otherside.lume': t('Fruto-lume', 'Lume Fruit'),
    'block.otherside.dawnstone': t('Pedra Aurora', 'Dawnstone'),
    'block.otherside.dawnstone_bricks': t('Tijolos de Pedra Aurora', 'Dawnstone Bricks'),
    'block.otherside.dawnstone_brick_stairs': t('Escadas de Tijolos de Pedra Aurora', 'Dawnstone Brick Stairs'),
    'block.otherside.dawnstone_brick_slab': t('Laje de Tijolos de Pedra Aurora', 'Dawnstone Brick Slab'),
    'block.otherside.dawnstone_brick_wall': t('Muro de Tijolos de Pedra Aurora', 'Dawnstone Brick Wall'),
    'block.otherside.blush_turf': t('Relva Rubra', 'Blush Turf'),
    'block.otherside.blush_sand': t('Areia Pálida', 'Pale Sand'),
    'block.otherside.blush_grass': t('Capim Rubro', 'Blush Grass'),
    'block.otherside.tall_blush_grass': t('Capim Rubro Alto', 'Tall Blush Grass'),
    'block.otherside.coral_star': t('Estrela-coral', 'Coral Star'),
    'block.otherside.dawn_bell': t('Campânula da Aurora', 'Dawn Bell'),
    'block.otherside.blush_reed': t('Junco Rosado', 'Blush Reed'),
    'block.otherside.blush_lily': t('Nenúfar Rubro', 'Blush Lily'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    eden_1104_textures.save()
    blocks()
    loot()
    recipes()
    tags()
    worldgen()
    texts()
