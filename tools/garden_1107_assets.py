"""1.107.0: the ocean of the Crimson Eden with its plants, and the yellow plants of the Secret Garden that floats over it: textures
(tools/garden_1107_textures.py), models, loot, recipes, tags, the biome, the structure with its chests, and the texts. Run at the project's
root after tools/eden_1104_assets.py and tools/ember_1105_assets.py:

    python tools/garden_1107_assets.py
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import garden_1107_textures  # noqa: E402
import eden_1104_assets as eden  # noqa: E402
import ember_1105_assets as ember  # noqa: E402
from eden_1104_assets import D, JAR, M, RES, WOODS, cross, drops, feature, item, like, model, one, recipe, state, turned, write  # noqa: E402
from violet_1102_assets import join  # noqa: E402

SEA = ('sea_fan', 'sea_anemone', 'sea_lume', 'rose_coral', 'amber_coral')
REEF = ('rose_coral_block', 'amber_coral_block')


def turns(name):
    return [{'model': f'{M}block/{name}', 'y': y} if y else {'model': f'{M}block/{name}'} for y in (0, 90, 180, 270)]


def blocks():
    for name in WOODS:
        like('cherry', 'goldwillow', '_' + name)
    for name in ('_log', '_wood'):
        like('stripped_cherry', 'stripped_goldwillow', name)
    model('goldwillow_leaves', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped', 'textures': {'all': M + 'block/goldwillow_leaves'}})
    for name in ('golden_hedge', *REEF):
        model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}block/{name}'}})
    for name in ('goldwillow_leaves', 'golden_hedge', *REEF):
        one(name, turns(name))
        item(name)
    model('golden_turf', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': M + 'block/golden_turf_top', 'side': M + 'block/golden_turf_side', 'bottom': 'minecraft:block/dirt'}})
    one('golden_turf', turns('golden_turf'))
    item('golden_turf')
    for name in ('golden_grass', 'sunpetal', 'honeybell', 'golden_vine', 'golden_vine_plant', 'rose_kelp', 'rose_kelp_plant', *SEA):
        cross(name)
        one(name)
        if not name.endswith('_plant'):
            item(name, f'block/{name}')
    # (an icon does not move: the first frame of it by itself)
    for name in ('rose_kelp', 'blush_seagrass', 'sea_fan', 'sea_anemone', 'sea_lume'):
        item(name, f'item/{name}')
    cross('tall_golden_grass_bottom')
    cross('tall_golden_grass_top')
    state('tall_golden_grass', {'variants': {'half=lower': {'model': M + 'block/tall_golden_grass_bottom'}, 'half=upper': {'model': M + 'block/tall_golden_grass_top'}}})
    item('tall_golden_grass', 'block/tall_golden_grass_top')
    for name in ('blush_seagrass', 'tall_blush_seagrass_bottom', 'tall_blush_seagrass_top'):
        model(name, {'parent': 'minecraft:block/template_seagrass', 'render_type': 'minecraft:cutout', 'textures': {'texture': f'{M}block/{name}', 'particle': f'{M}block/{name}'}})
    one('blush_seagrass')
    state('tall_blush_seagrass', {'variants': {'half=lower': {'model': M + 'block/tall_blush_seagrass_bottom'}, 'half=upper': {'model': M + 'block/tall_blush_seagrass_top'}}})
    state('golden_lily', {'variants': {'': turns('golden_lily')}})
    model('golden_lily', {'parent': 'minecraft:block/lily_pad', 'render_type': 'minecraft:cutout', 'textures': {'texture': M + 'block/golden_lily', 'particle': M + 'block/golden_lily'}})
    item('golden_lily', 'block/golden_lily')
    state('golden_ivy', json.loads(JAR.read('assets/minecraft/blockstates/vine.json').decode().replace('minecraft:block/vine', M + 'block/golden_ivy')))
    face = {'uv': [0, 0, 16, 16], 'texture': '#vine'}
    model('golden_ivy', {'ambientocclusion': False, 'render_type': 'minecraft:cutout', 'textures': {'vine': M + 'block/golden_ivy', 'particle': M + 'block/golden_ivy'},
                         'elements': [{'from': [0, 0, 0.8], 'to': [16, 16, 0.8], 'shade': False, 'faces': {'north': face, 'south': face}}]})
    item('golden_ivy', 'block/golden_ivy')
    petals = JAR.read('assets/minecraft/blockstates/pink_petals.json').decode().replace('minecraft:block/pink_petals', M + 'block/golden_petals')
    state('golden_petals', json.loads(petals))
    for i in range(1, 5):
        model(f'golden_petals_{i}', {'parent': f'minecraft:block/flowerbed_{i}', 'render_type': 'minecraft:cutout', 'textures': {'flowerbed': M + 'block/golden_petals', 'stem': M + 'block/golden_petals_stem'}})
    item('golden_petals', 'item/golden_petals')


def loot():
    for name in ('golden_hedge', 'sunpetal', 'honeybell', 'golden_lily', 'rose_kelp', *SEA, *REEF):
        drops(name)
    drops('rose_kelp_plant', 'rose_kelp')
    for was, now, swap in (('grass_block', 'golden_turf', {'minecraft:grass_block': M + 'golden_turf'}),
                           ('pink_petals', 'golden_petals', {'minecraft:pink_petals': M + 'golden_petals'}),
                           ('short_grass', 'golden_grass', {'minecraft:short_grass': M + 'golden_grass'}),
                           ('tall_grass', 'tall_golden_grass', {'minecraft:tall_grass': M + 'tall_golden_grass', 'minecraft:short_grass': M + 'golden_grass'}),
                           ('seagrass', 'blush_seagrass', {'minecraft:seagrass': M + 'blush_seagrass'}),
                           ('tall_seagrass', 'tall_blush_seagrass', {'minecraft:tall_seagrass': M + 'tall_blush_seagrass', 'minecraft:seagrass': M + 'blush_seagrass'}),
                           ('vine', 'golden_ivy', {'minecraft:vine': M + 'golden_ivy'}),
                           ('weeping_vines', 'golden_vine', {'minecraft:weeping_vines': M + 'golden_vine'}),
                           ('weeping_vines_plant', 'golden_vine_plant', {'minecraft:weeping_vines': M + 'golden_vine'})):
        text = JAR.read(f'data/minecraft/loot_table/blocks/{was}.json').decode()
        for a, b in swap.items():
            text = text.replace(f'"{a}"', f'"{b}"')
        write(os.path.join(D, 'loot_table', 'blocks', now + '.json'), json.loads(text.replace(f'minecraft:blocks/{was}', f'{M}blocks/{now}')))

    def pool(rolls, *entries):
        out = []
        for name, weight, lo, hi, *more in entries:
            e = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
            functions = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}] if hi > 1 else []
            e['functions'] = functions + list(more)
            out.append(e)
        return {'rolls': rolls if isinstance(rolls, int) else {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': out}
    book = {'function': 'minecraft:enchant_randomly'}
    write(os.path.join(D, 'loot_table', 'chests', 'secret_garden.json'), {'type': 'minecraft:chest', 'pools': [
        pool((4, 7), (M + 'goldwillow_sapling', 9, 1, 3), (M + 'sunpetal', 8, 2, 6), (M + 'honeybell', 8, 2, 6), (M + 'golden_vine', 6, 2, 5), ('honey_bottle', 7, 1, 3), ('honeycomb', 6, 2, 6),
             ('glowstone_dust', 5, 3, 9), ('gold_ingot', 7, 2, 6), ('bone_meal', 6, 4, 12), ('bread', 5, 2, 5)),
        pool((1, 3), ('golden_carrot', 8, 2, 5), ('golden_apple', 6, 1, 2), ('emerald', 7, 2, 6), ('diamond', 4, 1, 3), ('name_tag', 4, 1, 1), ('book', 6, 1, 1, book), ('saddle', 3, 1, 1),
             (M + 'vesperite', 2, 1, 2))]})
    write(os.path.join(D, 'loot_table', 'chests', 'secret_garden_keep.json'), {'type': 'minecraft:chest', 'pools': [
        pool(1, ('enchanted_golden_apple', 2, 1, 1), ('golden_apple', 6, 2, 3), ('elytra', 1, 1, 1), ('totem_of_undying', 2, 1, 1), (M + 'vesperite', 5, 2, 4)),
        pool((3, 5), ('diamond', 6, 2, 5), ('emerald', 7, 4, 10), ('gold_block', 4, 1, 3), ('book', 7, 1, 1, book), ('golden_sword', 3, 1, 1, book), ('diamond_boots', 3, 1, 1, book), ('spyglass', 4, 1, 1),
             ('golden_carrot', 6, 3, 8)),
        pool((3, 5), (M + 'goldwillow_sapling', 6, 1, 3), (M + 'golden_hedge', 5, 8, 20), (M + 'honeybell', 5, 2, 6), ('candle', 4, 2, 6), ('glow_ink_sac', 4, 1, 4))]})


def recipes():
    for p in eden.NAMES:
        r = re.fullmatch(r'data/minecraft/recipe/((?:stripped_)?cherry_(\w+))\.json', p)
        if r and r.group(2) in WOODS:
            recipe(r.group(1).replace('cherry', 'goldwillow'), turned(JAR.read(p).decode(), 'cherry', 'goldwillow'))
    recipe('golden_hedge', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': {'item': M + 'goldwillow_leaves'}}, 'result': {'id': M + 'golden_hedge', 'count': 2}})
    for name, of in (('rose', 'rose_coral'), ('amber', 'amber_coral')):
        recipe(f'{name}_coral_block', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': {'item': M + of}}, 'result': {'id': f'{M}{name}_coral_block', 'count': 1}})
    for of, dye in (('sunpetal', 'yellow_dye'), ('golden_petals', 'yellow_dye'), ('honeybell', 'white_dye'), ('sea_fan', 'purple_dye'), ('rose_coral', 'pink_dye'), ('amber_coral', 'orange_dye')):
        recipe(f'{dye}_from_{of}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': dye, 'ingredients': [{'item': M + of}], 'result': {'id': 'minecraft:' + dye, 'count': 1}})
    for how, time in (('smelting', 200), ('smoking', 100), ('campfire_cooking', 600)):
        recipe(f'dried_kelp_from_{how}_rose_kelp', {'type': 'minecraft:' + how, 'category': 'food', 'ingredient': {'item': M + 'rose_kelp'}, 'result': {'id': 'minecraft:dried_kelp'}, 'experience': 0.1, 'cookingtime': time})


def tags():
    b, i = (os.path.join(RES, 'data', 'minecraft', 'tags', k) for k in ('block', 'item'))
    w = lambda *names: [M + 'goldwillow_' + n for n in names]
    of = lambda *names: [M + n for n in names]
    logs = of('goldwillow_log', 'goldwillow_wood', 'stripped_goldwillow_log', 'stripped_goldwillow_wood')
    for kind in ('block', 'item'):
        write(os.path.join(D, 'tags', kind, 'goldwillow_logs.json'), {'values': logs})
    both = {'logs_that_burn': ['#' + M + 'goldwillow_logs'], 'planks': w('planks'), 'wooden_stairs': w('stairs'), 'wooden_slabs': w('slab'), 'wooden_fences': w('fence'),
            'wooden_doors': w('door'), 'wooden_trapdoors': w('trapdoor'), 'wooden_buttons': w('button'), 'wooden_pressure_plates': w('pressure_plate'), 'fence_gates': w('fence_gate'),
            'leaves': w('leaves'), 'saplings': w('sapling'), 'small_flowers': of('sunpetal', 'honeybell'), 'flowers': of('golden_petals'), 'dirt': of('golden_turf')}
    for tag, values in both.items():
        join(os.path.join(b, tag + '.json'), *values)
        join(os.path.join(i, tag + '.json'), *values)
    low = of('golden_grass', 'tall_golden_grass')
    flowers = of('sunpetal', 'honeybell', 'golden_petals')
    vines = of('golden_vine', 'golden_vine_plant', 'golden_ivy')
    only = {'mineable/hoe': w('leaves') + of('golden_hedge'), 'mineable/shovel': of('golden_turf'), 'mineable/pickaxe': of(*REEF), 'climbable': vines, 'replaceable': low + of('golden_ivy', 'blush_seagrass', 'tall_blush_seagrass'),
            'replaceable_by_trees': low + flowers + vines, 'sword_efficient': low + flowers + vines + w('sapling') + of('golden_hedge', 'golden_lily'), 'inside_step_sound_blocks': of('golden_petals'),
            'enderman_holdable': of('golden_turf', 'sunpetal', 'honeybell'), 'frog_prefer_jump_to': of('golden_lily'), 'bamboo_plantable_on': of('golden_turf'), 'valid_spawn': of('golden_turf'),
            **{k: of('golden_turf') for k in ('animals_spawnable_on', 'rabbits_spawnable_on', 'foxes_spawnable_on', 'parrots_spawnable_on')}}
    for tag, values in only.items():
        join(os.path.join(b, *(tag + '.json').split('/')), *values)
    join(os.path.join(D, 'tags', 'worldgen', 'biome', 'is_crimson_eden.json'), M + 'rose_ocean')
    # (not in the game's tags of seas: wrecks, ruins and monuments do not belong in the Eden)
    path = os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json')
    table = json.load(open(path, encoding='utf-8'))
    for names, chance in ((w('leaves', 'sapling') + low[:1] + of('golden_petals', 'rose_kelp', 'blush_seagrass'), 0.3), (of('tall_golden_grass', 'golden_vine', 'golden_ivy'), 0.5),
                          (of('sunpetal', 'honeybell', 'golden_lily', 'golden_hedge', 'sea_lume'), 0.65)):
        for k in names:
            table['values'][k] = {'chance': chance}
    write(path, table)


def worldgen():
    feature('goldwillow', {'goldwillow': 1})
    feature('goldwillow_young', {'gold_scion': 1})
    steps = [[] for _ in range(11)]
    steps[6] = [M + f for f in ember.CAVES]
    steps[8] = [M + 'eden_falls']
    steps[9] = [M + 'eden_growth']
    spawners = {k: [] for k in ('ambient', 'axolotls', 'creature', 'misc', 'monster', 'underground_water_creature', 'water_ambient', 'water_creature')}
    one_of = lambda *all: [{'type': 'minecraft:' + k, 'weight': w, 'minCount': lo, 'maxCount': hi} for k, w, lo, hi in all]
    spawners['water_ambient'] = one_of(('tropical_fish', 25, 8, 8), ('salmon', 8, 3, 5), ('pufferfish', 4, 1, 3))
    spawners['water_creature'] = one_of(('dolphin', 3, 2, 4), ('squid', 4, 1, 4))
    spawners['underground_water_creature'] = one_of(('glow_squid', 12, 3, 6))
    write(os.path.join(D, 'worldgen', 'biome', 'rose_ocean.json'), {
        'has_precipitation': False, 'temperature': 0.8, 'downfall': 0.6, 'carvers': {}, 'features': steps, 'spawners': spawners, 'spawn_costs': {},
        'effects': {'fog_color': 0xFFE0D4, 'sky_color': 0xF8C2BC, 'water_color': 0x3FC4CE, 'water_fog_color': 0x3FA6B8, 'grass_color': 0xF2A08C, 'foliage_color': 0xEE7B6C,
                    'music': {'sound': 'minecraft:music.under_water', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': False}}})
    write(os.path.join(D, 'tags', 'worldgen', 'biome', 'has_structure', 'secret_garden.json'), {'values': [M + 'rose_ocean']})
    write(os.path.join(D, 'worldgen', 'structure', 'secret_garden.json'), {'type': M + 'secret_garden', 'biomes': '#' + M + 'has_structure/secret_garden', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
    write(os.path.join(D, 'worldgen', 'structure_set', 'secret_garden.json'), {
        'structures': [{'structure': M + 'secret_garden', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'salt': 110714391, 'spacing': 36, 'separation': 14}})


t = eden.t
TEXTS = {
    'biome.otherside.rose_ocean': t('Oceano Rosado', 'Rose Ocean'),
    'otherside.garden.title': t('Jardim Secreto', 'The Secret Garden'),
    'otherside.garden.subtitle': t('a ilha que o Éden esqueceu no céu', 'the island the Eden left in the sky'),
    'block.otherside.rose_kelp': t('Alga Rosada', 'Rose Kelp'),
    'block.otherside.rose_kelp_plant': t('Alga Rosada', 'Rose Kelp'),
    'block.otherside.blush_seagrass': t('Capim-marinho Rubro', 'Blush Seagrass'),
    'block.otherside.tall_blush_seagrass': t('Capim-marinho Rubro Alto', 'Tall Blush Seagrass'),
    'block.otherside.sea_fan': t('Leque-do-mar', 'Sea Fan'),
    'block.otherside.sea_anemone': t('Anêmona', 'Sea Anemone'),
    'block.otherside.sea_lume': t('Lume-do-mar', 'Sea Lume'),
    'block.otherside.rose_coral_block': t('Bloco de Coral Rosado', 'Rose Coral Block'),
    'block.otherside.amber_coral_block': t('Bloco de Coral Âmbar', 'Amber Coral Block'),
    'block.otherside.rose_coral': t('Coral Rosado', 'Rose Coral'),
    'block.otherside.amber_coral': t('Coral Âmbar', 'Amber Coral'),
    'block.otherside.goldwillow_leaves': t('Folhas de Salgueiro-dourado', 'Goldwillow Leaves'),
    'block.otherside.goldwillow_sapling': t('Muda de Salgueiro-dourado', 'Goldwillow Sapling'),
    'block.otherside.golden_turf': t('Relva Dourada', 'Golden Turf'),
    'block.otherside.golden_hedge': t('Sebe Dourada', 'Golden Hedge'),
    'block.otherside.golden_grass': t('Capim Dourado', 'Golden Grass'),
    'block.otherside.tall_golden_grass': t('Capim Dourado Alto', 'Tall Golden Grass'),
    'block.otherside.sunpetal': t('Pétala-de-sol', 'Sunpetal'),
    'block.otherside.honeybell': t('Campânula-de-mel', 'Honeybell'),
    'block.otherside.golden_petals': t('Pétalas Douradas', 'Golden Petals'),
    'block.otherside.golden_vine': t('Cipó Dourado', 'Golden Vine'),
    'block.otherside.golden_vine_plant': t('Cipó Dourado', 'Golden Vine'),
    'block.otherside.golden_ivy': t('Hera Dourada', 'Golden Ivy'),
    'block.otherside.golden_lily': t('Nenúfar Dourado', 'Golden Lily'),
}
for key, (pt, en) in list(ember.TEXTS.items()):
    if 'emberwood' in key and key.replace('emberwood', 'goldwillow') not in TEXTS:
        TEXTS[key.replace('emberwood', 'goldwillow')] = (pt.replace('Pau-brasa', 'Salgueiro-dourado'), en.replace('Emberwood', 'Goldwillow'))


if __name__ == '__main__':
    garden_1107_textures.save(JAR)
    blocks()
    loot()
    recipes()
    tags()
    worldgen()
    ember.texts(TEXTS)
