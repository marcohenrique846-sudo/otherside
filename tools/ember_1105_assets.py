"""1.105.0: the Ember Fen and the caves of the Crimson Eden: textures (tools/ember_1105_textures.py), models, loot, recipes, tags, the biome with
its boiling water and what grows in it, the ores, and the texts. Run at the project's root after tools/eden_1104_assets.py (which would
take the caves' ores out of the Eden's other biomes again):

    python tools/ember_1105_assets.py
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ember_1105_textures  # noqa: E402
import eden_1104_assets as eden  # noqa: E402
from eden_1104_assets import A, D, JAR, M, RES, WOODS, cross, drops, feature, item, like, model, one, recipe, state, turned, write  # noqa: E402
from violet_1102_assets import join  # noqa: E402

ORES = ['coal', 'iron', 'gold', 'diamond']


def blocks():
    for name in WOODS:
        like('cherry', 'emberwood', '_' + name)
    for name in ('_log', '_wood'):
        like('stripped_cherry', 'stripped_emberwood', name)
    leaves = 'emberwood_leaves'
    model(leaves, {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped', 'textures': {'all': M + 'block/' + leaves}})
    turns = lambda n: [{'model': f'{M}block/{n}', 'y': y} if y else {'model': f'{M}block/{n}'} for y in (0, 90, 180, 270)]
    one(leaves, turns(leaves))
    item(leaves)
    for name in ('emberstone', 'veined_emberstone', 'ember_mud', 'rose_crystal_block', *(f'dawnstone_{o}_ore' for o in ORES)):
        model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}block/{name}'}})
        item(name)
        one(name, turns(name) if name in ('ember_mud', 'emberstone') else None)
    model('ember_turf', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': M + 'block/ember_turf_top', 'side': M + 'block/ember_turf_side', 'bottom': M + 'block/emberstone'}})
    one('ember_turf', turns('ember_turf'))
    item('ember_turf')
    for name in ('ember_grass', 'ember_bloom', 'rose_crystal_cluster'):
        cross(name)
        item(name, f'block/{name}')
        if name != 'rose_crystal_cluster':
            one(name)
    state('rose_crystal_cluster', json.loads(JAR.read('assets/minecraft/blockstates/amethyst_cluster.json').decode().replace('minecraft:block/amethyst_cluster', M + 'block/rose_crystal_cluster')))
    write(os.path.join(A, 'particles', 'steam.json'), {'textures': [f'{M}steam_{i}' for i in range(4)]})


def loot():
    for name in ('emberstone', 'veined_emberstone', 'ember_mud', 'ember_bloom', 'rose_crystal_block', 'rose_crystal_cluster'):
        drops(name)
    for was, now, swap in (('crimson_nylium', 'ember_turf', {'minecraft:crimson_nylium': M + 'ember_turf', 'minecraft:netherrack': M + 'emberstone'}),
                           ('short_grass', 'ember_grass', {'minecraft:short_grass': M + 'ember_grass'}),
                           *((f'{o}_ore', f'dawnstone_{o}_ore', {f'minecraft:{o}_ore': f'{M}dawnstone_{o}_ore'}) for o in ORES)):
        text = JAR.read(f'data/minecraft/loot_table/blocks/{was}.json').decode()
        for a, b in swap.items():
            text = text.replace(f'"{a}"', f'"{b}"')
        write(os.path.join(D, 'loot_table', 'blocks', now + '.json'), json.loads(text.replace(f'minecraft:blocks/{was}', f'{M}blocks/{now}')))


def recipes():
    for p in eden.NAMES:
        r = re.fullmatch(r'data/minecraft/recipe/((?:stripped_)?cherry_(\w+))\.json', p)
        if r and r.group(2) in WOODS:
            recipe(r.group(1).replace('cherry', 'emberwood'), turned(JAR.read(p).decode(), 'cherry', 'emberwood'))
    for o in ORES:
        for how in ('smelting', 'blasting'):
            of = {'coal': 'coal', 'iron': 'iron_ingot', 'gold': 'gold_ingot', 'diamond': 'diamond'}[o]
            data = json.loads(JAR.read(f'data/minecraft/recipe/{of}_from_{how}_{o}_ore.json').decode().replace(f'minecraft:{o}_ore', f'{M}dawnstone_{o}_ore'))
            recipe(f'{of}_from_{how}_dawnstone_{o}_ore', data)
    recipe('rose_crystal_block', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': {'item': M + 'rose_crystal_cluster'}},
                                  'result': {'id': M + 'rose_crystal_block', 'count': 1}})
    recipe('orange_dye_from_ember_bloom', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'orange_dye', 'ingredients': [{'item': M + 'ember_bloom'}],
                                           'result': {'id': 'minecraft:orange_dye', 'count': 1}})


def tags():
    b, i = (os.path.join(RES, 'data', 'minecraft', 'tags', k) for k in ('block', 'item'))
    w = lambda *names: [M + 'emberwood_' + n for n in names]
    logs = [M + n for n in ('emberwood_log', 'emberwood_wood', 'stripped_emberwood_log', 'stripped_emberwood_wood')]
    for kind in ('block', 'item'):
        write(os.path.join(D, 'tags', kind, 'emberwood_logs.json'), {'values': logs})
    both = {'logs_that_burn': ['#' + M + 'emberwood_logs'], 'planks': w('planks'), 'wooden_stairs': w('stairs'), 'wooden_slabs': w('slab'), 'wooden_fences': w('fence'),
            'wooden_doors': w('door'), 'wooden_trapdoors': w('trapdoor'), 'wooden_buttons': w('button'), 'wooden_pressure_plates': w('pressure_plate'), 'fence_gates': w('fence_gate'),
            'leaves': w('leaves'), 'saplings': w('sapling'), 'small_flowers': [M + 'ember_bloom'], 'dirt': [M + 'ember_turf', M + 'ember_mud'],
            **{f'{o}_ores': [f'{M}dawnstone_{o}_ore'] for o in ORES}}
    for tag, values in both.items():
        join(os.path.join(b, tag + '.json'), *values)
        join(os.path.join(i, tag + '.json'), *values)
    small = [M + 'ember_grass', M + 'ember_bloom']
    ores = [f'{M}dawnstone_{o}_ore' for o in ORES]
    stones = [M + 'emberstone', M + 'veined_emberstone']
    only = {'mineable/hoe': w('leaves'), 'mineable/shovel': [M + 'ember_mud'], 'mineable/pickaxe': stones + ores + [M + n for n in ('ember_turf', 'rose_crystal_block', 'rose_crystal_cluster')],
            'needs_stone_tool': [ores[1]], 'needs_iron_tool': ores[2:], 'replaceable': small[:1], 'replaceable_by_trees': small, 'sword_efficient': small + w('sapling'),
            'animals_spawnable_on': [M + 'ember_turf'], 'bamboo_plantable_on': [M + 'ember_turf']}
    for tag, values in only.items():
        join(os.path.join(b, *(tag + '.json').split('/')), *values)
    for tag in ('stone_crafting_materials', 'stone_tool_materials'):
        join(os.path.join(i, tag + '.json'), M + 'emberstone')
    write(os.path.join(D, 'tags', 'block', 'eden_rock.json'), {'values': [M + 'dawnstone', 'minecraft:white_terracotta', M + 'emberstone']})
    join(os.path.join(D, 'tags', 'worldgen', 'biome', 'is_crimson_eden.json'), M + 'ember_fen')
    path = os.path.join(RES, 'data', 'neoforge', 'data_maps', 'item', 'compostables.json')
    table = json.load(open(path, encoding='utf-8'))
    for n, chance in ((w('leaves', 'sapling') + small[:1], 0.3), (small[1:], 0.65)):
        for k in n:
            table['values'][k] = {'chance': chance}
    write(path, table)


CAVES = [f'eden_{o}' for o in ('coal', 'iron', 'gold', 'diamond')]


def worldgen():
    square, biome = {'type': 'minecraft:in_square'}, {'type': 'minecraft:biome'}
    count = lambda n: {'type': 'minecraft:count', 'count': n}
    rare = lambda n: {'type': 'minecraft:rarity_filter', 'chance': n}
    high = lambda kind, lo, hi: {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:' + kind, 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}}
    feature('emberwood', {'emberwood': 1})
    feature('emberwood_young', {'scion': 1})
    feature('emberwood_pyre', {'pyre': 1})
    feature('eden_ember_trees', {'emberwood': 7, 'scion': 4}, place=[count(4), square, biome])
    feature('eden_ember_stilts', {'stilt': 1}, place=[count(3), square, biome])
    feature('eden_ember_pyres', {'pyre': 1}, place=[rare(5), square, biome])
    for o, size, place in (('coal', 17, [count(14), square, high('uniform', 8, 110)]), ('iron', 9, [count(12), square, high('trapezoid', -10, 76)]),
                           ('gold', 9, [count(5), square, high('trapezoid', -20, 50)]), ('diamond', 6, [count(4), square, high('trapezoid', -30, 34)])):
        feature('eden_' + o, kind='minecraft:ore', config={'size': size, 'discard_chance_on_air_exposure': 0.5 if o == 'diamond' else 0.0, 'targets': [
            {'target': {'predicate_type': 'minecraft:tag_match', 'tag': M + 'eden_rock'}, 'state': {'Name': f'{M}dawnstone_{o}_ore'}}]}, place=place + [biome])
    for name in list(eden.BIOMES):
        path = os.path.join(D, 'worldgen', 'biome', name + '.json')
        data = json.load(open(path, encoding='utf-8'))
        data['features'][6] = [M + f for f in CAVES]
        write(path, data)
    steps = [[] for _ in range(11)]
    steps[6] = [M + f for f in CAVES]
    steps[8] = [M + 'eden_falls']
    steps[9] = [M + f for f in ('eden_ember_pyres', 'eden_ember_trees', 'eden_ember_stilts', 'eden_growth')]
    spawners = {k: [] for k in ('ambient', 'axolotls', 'creature', 'misc', 'monster', 'underground_water_creature', 'water_ambient', 'water_creature')}
    spawners['creature'] = [{'type': M + 'crimson_crocodile', 'weight': 10, 'minCount': 1, 'maxCount': 3}]
    write(os.path.join(D, 'worldgen', 'biome', 'ember_fen.json'), {
        'has_precipitation': False, 'temperature': 2.0, 'downfall': 0.0, 'creature_spawn_probability': 0.2, 'carvers': {}, 'features': steps, 'spawners': spawners, 'spawn_costs': {},
        'effects': {'fog_color': 0xE58A6C, 'sky_color': 0xD9705E, 'water_color': 0xD2604A, 'water_fog_color': 0x9C3A2C, 'grass_color': 0xB32A2C, 'foliage_color': 0xC4302C,
                    'ambient_sound': 'minecraft:ambient.basalt_deltas.loop',
                    'particle': {'options': {'type': 'minecraft:crimson_spore'}, 'probability': 0.008},
                    'music': {'sound': 'minecraft:music.overworld.swamp', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': False}}})
    for name, message, exhaustion in (('boiling_water', 'otherside.boiling_water', 0.1), ('crocodile_fire', 'otherside.crocodile_fire', 0.1)):
        write(os.path.join(D, 'damage_type', name + '.json'), {'exhaustion': exhaustion, 'message_id': message, 'scaling': 'when_caused_by_living_non_player', 'effects': 'burning'})
        for tag in ('is_fire', 'bypasses_armor', 'no_knockback') if name == 'boiling_water' else ('is_fire',):
            join(os.path.join(RES, 'data', 'minecraft', 'tags', 'damage_type', tag + '.json'), M + name)


t = eden.t
TEXTS = {
    'biome.otherside.ember_fen': t('Brejo em Brasa', 'Ember Fen'),
    'death.attack.otherside.boiling_water': t('%1$s foi cozido em água fervente', '%1$s was boiled alive'),
    'death.attack.otherside.boiling_water.player': t('%1$s caiu na água fervente fugindo de %2$s', '%1$s fell into boiling water fleeing from %2$s'),
    'death.attack.otherside.crocodile_fire': t('%1$s virou carvão no sopro de %2$s', '%1$s was burnt to a crisp by the breath of %2$s'),
    'block.otherside.emberwood_log': t('Tronco de Pau-brasa', 'Emberwood Log'),
    'block.otherside.stripped_emberwood_log': t('Tronco de Pau-brasa Descascado', 'Stripped Emberwood Log'),
    'block.otherside.emberwood_wood': t('Madeira de Pau-brasa', 'Emberwood Wood'),
    'block.otherside.stripped_emberwood_wood': t('Madeira de Pau-brasa Descascada', 'Stripped Emberwood Wood'),
    'block.otherside.emberwood_planks': t('Tábuas de Pau-brasa', 'Emberwood Planks'),
    'block.otherside.emberwood_stairs': t('Escadas de Pau-brasa', 'Emberwood Stairs'),
    'block.otherside.emberwood_slab': t('Laje de Pau-brasa', 'Emberwood Slab'),
    'block.otherside.emberwood_fence': t('Cerca de Pau-brasa', 'Emberwood Fence'),
    'block.otherside.emberwood_fence_gate': t('Portão de Pau-brasa', 'Emberwood Fence Gate'),
    'block.otherside.emberwood_door': t('Porta de Pau-brasa', 'Emberwood Door'),
    'block.otherside.emberwood_trapdoor': t('Alçapão de Pau-brasa', 'Emberwood Trapdoor'),
    'block.otherside.emberwood_button': t('Botão de Pau-brasa', 'Emberwood Button'),
    'block.otherside.emberwood_pressure_plate': t('Placa de Pressão de Pau-brasa', 'Emberwood Pressure Plate'),
    'block.otherside.emberwood_leaves': t('Folhas de Pau-brasa', 'Emberwood Leaves'),
    'block.otherside.emberwood_sapling': t('Muda de Pau-brasa', 'Emberwood Sapling'),
    'block.otherside.emberstone': t('Pedra-brasa', 'Emberstone'),
    'block.otherside.veined_emberstone': t('Pedra-brasa Raiada', 'Veined Emberstone'),
    'block.otherside.ember_turf': t('Relva em Brasa', 'Ember Turf'),
    'block.otherside.ember_mud': t('Lama Vermelha', 'Ember Mud'),
    'block.otherside.ember_grass': t('Capim em Brasa', 'Ember Grass'),
    'block.otherside.ember_bloom': t('Flor-de-brasa', 'Ember Bloom'),
    'block.otherside.rose_crystal_block': t('Bloco de Cristal Rosado', 'Rose Crystal Block'),
    'block.otherside.rose_crystal_cluster': t('Cristal Rosado', 'Rose Crystal Cluster'),
    'block.otherside.dawnstone_coal_ore': t('Minério de Carvão da Aurora', 'Dawnstone Coal Ore'),
    'block.otherside.dawnstone_iron_ore': t('Minério de Ferro da Aurora', 'Dawnstone Iron Ore'),
    'block.otherside.dawnstone_gold_ore': t('Minério de Ouro da Aurora', 'Dawnstone Gold Ore'),
    'block.otherside.dawnstone_diamond_ore': t('Minério de Diamante da Aurora', 'Dawnstone Diamond Ore'),
}


def texts(table_of=None):
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in (table_of or TEXTS).items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    ember_1105_textures.save(JAR)
    blocks()
    loot()
    recipes()
    tags()
    worldgen()
    texts()
