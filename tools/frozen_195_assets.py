#!/usr/bin/env python3
"""1.95.0: what goes with the Frozen Spires (the biome of ice in the Nether), the ice monster and the dragons: textures of the
blocks and of the ball of ice, models, the biome and its features, tags, loot, spawns, sounds and texts. Run from the project
root; names after it (textures data sounds texts) do only those. The creatures' own models and skins come from
tools/ice_monster_195_model.py and tools/dragon_195_model.py."""
import json
import math
import os
import sys

from PIL import Image

ASSETS = 'src/main/resources/assets/otherside'
DATA = 'src/main/resources/data/otherside'
MC = 'src/main/resources/data/minecraft'


def save_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, ensure_ascii=False, indent=2)
        f.write('\n')


def add_values(path, values):
    table = json.load(open(path, encoding='utf-8')) if os.path.exists(path) else {'values': []}
    table['values'] += [v for v in values if v not in table['values']]
    save_json(path, table)


def h(*k):
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


def smooth(x, y, sx, sy, seed):
    """Noise that comes round every 16 texels, its cells sx by sy (divisors of 16)."""
    nx, ny = 16 // sx, 16 // sy
    a, b = x / sx, y / sy
    i, j = math.floor(a), math.floor(b)
    u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    g = lambda p, q: h(p % nx, q % ny, seed)
    return (g(i, j) * (1 - u) + g(i + 1, j) * u) * (1 - v) + (g(i, j + 1) * (1 - u) + g(i + 1, j + 1) * u) * v


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


# netherrack gone cold: from violet blue in the cracks to frost on what stands out
FROZEN = ['#262a4d', '#343d68', '#465683', '#5d739d', '#7c97b8', '#a9c6d8']
# ice with light in it
GLOW = ['#4fa7dc', '#6cc3ea', '#8cd8f3', '#b3ebfa', '#dcf8fe']


def ramp_tile(palette, value):
    img = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), rgb(palette[max(0, min(len(palette) - 1, int(value(x, y) * len(palette))))]))
    return img


def frozen_netherrack():
    def value(x, y):
        rough = smooth(x + 0.5, y + 0.5, 4, 2, 11) * 0.62 + smooth(x + 0.5, y + 0.5, 2, 2, 12) * 0.38
        # lit from above: a clump's upper edge is lighter
        up = smooth(x + 0.5, y + 1.5, 4, 2, 11) * 0.62 + smooth(x + 0.5, y + 1.5, 2, 2, 12) * 0.38
        return (rough - 0.5) * 1.0 + 0.44 + (rough - up) * 0.5
    return ramp_tile(FROZEN, value)


def glowing_ice():
    def value(x, y):
        # long slanting flakes, and bright cracks between them
        a = smooth(x + 0.5, (y + x) % 16 + 0.5, 4, 8, 21) * 0.7 + smooth(x + 0.5, y + 0.5, 8, 4, 22) * 0.3
        crack = abs(smooth((x + y) % 16 + 0.5, y + 0.5, 8, 8, 23) - 0.5) < 0.045
        return 0.93 if crack else (a - 0.5) * 1.3 + 0.42
    return ramp_tile(GLOW, value)


BALL = ["................", "................", "......oooo......", "....oobbbboo....", "...obbwwbbbmo...", "...obwWwbbmmo...", "..obbwwbbbbmdo..",
        "..obbbbbmbbmdo..", "..obbmbbbbmmdo..", "..ombbbbmbmddo..", "...ombbmmmmdo...", "...omdmmmdddo...", "....oommddoo....", "......oooo......",
        "................", "................"]
INK = {'o': '#2d4f7c', 'd': '#4c7dae', 'm': '#6fa3cd', 'b': '#9ccbe6', 'w': '#cdebf7', 'W': '#ffffff'}


def textures():
    os.makedirs(ASSETS + '/textures/block', exist_ok=True)
    frozen_netherrack().save(ASSETS + '/textures/block/frozen_netherrack.png')
    glowing_ice().save(ASSETS + '/textures/block/glowing_ice.png')
    ball = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(BALL):
        for x, c in enumerate(row):
            if c != '.':
                ball.putpixel((x, y), rgb(INK[c]))
    ball.save(ASSETS + '/textures/item/ice_ball.png')
    for name in ('frozen_netherrack', 'glowing_ice'):
        texture = 'otherside:block/' + name
        save_json(ASSETS + '/models/block/' + name + '.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': texture}})
        save_json(ASSETS + '/models/item/' + name + '.json', {'parent': texture})
        model = {'model': texture}
        turned = [model] + [{**model, 'y': a} for a in (90, 180, 270)] + [{**model, 'x': 90, 'y': a} for a in (0, 90)] if name == 'frozen_netherrack' else model
        save_json(ASSETS + '/blockstates/' + name + '.json', {'variants': {'': turned}})
    save_json(ASSETS + '/models/item/ice_ball.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/ice_ball'}})
    for egg in ('ice_monster', 'red_dragon', 'snow_dragon'):
        save_json(ASSETS + '/models/item/' + egg + '_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})


def data():
    spawner = lambda kind, weight, low, high: {'type': kind, 'weight': weight, 'minCount': low, 'maxCount': high}
    save_json(DATA + '/worldgen/biome/frozen_spires.json', {
        'carvers': {'air': 'minecraft:nether_cave'}, 'downfall': 0.0, 'temperature': 0.0, 'has_precipitation': False,
        'effects': {
            'fog_color': 0x86AECB, 'sky_color': 0x9CC4DE, 'water_color': 0x3D6FC4, 'water_fog_color': 0x0C1A40,
            'ambient_sound': 'minecraft:ambient.soul_sand_valley.loop',
            'additions_sound': {'sound': 'minecraft:ambient.soul_sand_valley.additions', 'tick_chance': 0.006},
            'mood_sound': {'block_search_extent': 8, 'offset': 2.0, 'sound': 'minecraft:ambient.soul_sand_valley.mood', 'tick_delay': 6000},
            'music': {'max_delay': 24000, 'min_delay': 12000, 'replace_current_music': False, 'sound': 'minecraft:music.nether.soul_sand_valley'},
            'particle': {'options': {'type': 'minecraft:snowflake'}, 'probability': 0.008}},
        'features': [['otherside:frozen_ground'], [], [], [], ['otherside:ice_spires'], [], [],
                     ['minecraft:ore_ancient_debris_large', 'minecraft:ore_debris_small'], [], []],
        'spawn_costs': {},
        'spawners': {'ambient': [], 'axolotls': [], 'misc': [], 'underground_water_creature': [], 'water_ambient': [], 'water_creature': [],
                     'monster': [spawner('otherside:ice_monster', 60, 1, 3), spawner('minecraft:stray', 12, 1, 2), spawner('minecraft:enderman', 2, 1, 2)],
                     'creature': [spawner('otherside:snow_dragon', 30, 1, 2)]}})
    for name, count in (('frozen_ground', None), ('ice_spires', None)):
        save_json(DATA + '/worldgen/configured_feature/' + name + '.json', {'type': 'otherside:' + name, 'config': {}})
        save_json(DATA + '/worldgen/placed_feature/' + name + '.json', {'feature': 'otherside:' + name, 'placement': []})
    add_values(MC + '/tags/worldgen/biome/is_nether.json', ['otherside:frozen_spires'])
    # the red one all over the Nether but in the ice, seldom
    save_json(DATA + '/neoforge/biome_modifier/red_dragon_spawns.json', {
        'type': 'neoforge:add_spawns',
        'biomes': ['minecraft:nether_wastes', 'minecraft:soul_sand_valley', 'minecraft:crimson_forest', 'minecraft:warped_forest', 'minecraft:basalt_deltas'],
        'spawners': [spawner('otherside:red_dragon', 14, 1, 1)]})
    add_values(MC + '/tags/block/mineable/pickaxe.json', ['otherside:frozen_netherrack', 'otherside:glowing_ice'])
    add_values(MC + '/tags/block/base_stone_nether.json', ['otherside:frozen_netherrack'])
    add_values(MC + '/tags/block/ice.json', ['otherside:glowing_ice'])
    add_values(MC + '/tags/entity_type/freeze_immune_entity_types.json', ['otherside:ice_monster', 'otherside:snow_dragon'])
    add_values(MC + '/tags/entity_type/powder_snow_walkable_mobs.json', ['otherside:ice_monster', 'otherside:snow_dragon'])
    save_json(DATA + '/loot_table/blocks/frozen_netherrack.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'otherside:frozen_netherrack'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json(DATA + '/loot_table/blocks/glowing_ice.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'otherside:glowing_ice'}], 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {
            'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}]})
    count = lambda a, b: {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}
    looting = {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}
    drop = lambda item, a, b: {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': [count(a, b), looting]}]}
    save_json(DATA + '/loot_table/entities/ice_monster.json', {'type': 'minecraft:entity', 'pools': [
        drop('otherside:ice_ball', 0, 3), drop('minecraft:bone', 0, 2), drop('minecraft:packed_ice', 0, 1)]})
    save_json(DATA + '/loot_table/entities/red_dragon.json', {'type': 'minecraft:entity', 'pools': [drop('minecraft:leather', 0, 2), drop('minecraft:blaze_powder', 0, 2)]})
    save_json(DATA + '/loot_table/entities/snow_dragon.json', {'type': 'minecraft:entity', 'pools': [drop('minecraft:leather', 0, 2), drop('otherside:ice_ball', 0, 3)]})
    # a cold way to the balls for one who has no monster at hand
    save_json(DATA + '/recipe/ice_ball.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [
        {'item': 'minecraft:packed_ice'}, {'item': 'minecraft:snowball'}], 'result': {'id': 'otherside:ice_ball', 'count': 4}})


def sounds():
    path = ASSETS + '/sounds.json'
    table = json.load(open(path, encoding='utf-8'))
    event = lambda name, volume, pitch: {'name': 'minecraft:' + name, 'type': 'event', 'volume': volume, 'pitch': pitch}
    for name, list_ in {
        'ice_monster.ambient': [event('entity.stray.ambient', 1.0, 0.55), event('entity.breeze.idle_ground', 0.6, 0.6)],
        'ice_monster.hurt': [event('entity.stray.hurt', 1.0, 0.6)],
        'ice_monster.death': [event('entity.stray.death', 1.0, 0.55)],
        'dragon.ambient': [event('entity.ender_dragon.ambient', 0.22, 1.9)],
        'dragon.growl': [event('entity.ender_dragon.growl', 0.3, 1.6)],
        'dragon.hurt': [event('entity.ender_dragon.hurt', 0.5, 1.7)],
        'dragon.death': [event('entity.ender_dragon.growl', 0.35, 1.25)],
        'dragon.flap': [event('entity.ender_dragon.flap', 0.5, 1.5)],
        'dragon.spit_fire': [event('entity.blaze.shoot', 0.9, 0.85)],
        'dragon.spit_ice': [event('entity.breeze.shoot', 0.9, 0.9)]}.items():
        table[name] = {'subtitle': 'subtitles.otherside.' + name, 'sounds': list_}
    save_json(path, table)


TEXTS = {
    'biome.otherside.frozen_spires': ('Espinhos Congelados', 'Frozen Spires'),
    'block.otherside.frozen_netherrack': ('Netherrack Congelada', 'Frozen Netherrack'),
    'block.otherside.glowing_ice': ('Gelo Luminoso', 'Glowing Ice'),
    'item.otherside.ice_ball': ('Bola de Gelo', 'Ice Ball'),
    'entity.otherside.ice_ball': ('Bola de Gelo', 'Ice Ball'),
    'entity.otherside.dragon_fireball': ('Bola de Fogo do Dragão', "Dragon's Fireball"),
    'entity.otherside.ice_monster': ('Monstro de Gelo', 'Ice Monster'),
    'entity.otherside.red_dragon': ('Dragão Vermelho', 'Red Dragon'),
    'entity.otherside.snow_dragon': ('Dragão de Neve', 'Snow Dragon'),
    'item.otherside.ice_monster_spawn_egg': ('Ovo de Monstro de Gelo', 'Ice Monster Spawn Egg'),
    'item.otherside.red_dragon_spawn_egg': ('Ovo de Dragão Vermelho', 'Red Dragon Spawn Egg'),
    'item.otherside.snow_dragon_spawn_egg': ('Ovo de Dragão de Neve', 'Snow Dragon Spawn Egg'),
    'subtitles.otherside.ice_monster.ambient': ('Monstro de Gelo range', 'Ice Monster creaks'),
    'subtitles.otherside.ice_monster.hurt': ('Monstro de Gelo se machuca', 'Ice Monster hurts'),
    'subtitles.otherside.ice_monster.death': ('Monstro de Gelo se parte', 'Ice Monster breaks'),
    'subtitles.otherside.dragon.ambient': ('Dragão resmunga', 'Dragon grumbles'),
    'subtitles.otherside.dragon.growl': ('Dragão rosna', 'Dragon growls'),
    'subtitles.otherside.dragon.hurt': ('Dragão se machuca', 'Dragon hurts'),
    'subtitles.otherside.dragon.death': ('Dragão morre', 'Dragon dies'),
    'subtitles.otherside.dragon.flap': ('Asas de dragão batem', 'Dragon wings flap'),
    'subtitles.otherside.dragon.spit_fire': ('Dragão cospe fogo', 'Dragon spits fire'),
    'subtitles.otherside.dragon.spit_ice': ('Dragão cospe gelo', 'Dragon spits ice'),
}


def texts():
    for i, name in enumerate(('pt_br', 'en_us')):
        path = ASSETS + '/lang/' + name + '.json'
        table = json.load(open(path, encoding='utf-8'))
        for key, value in TEXTS.items():
            table[key] = value[i]
        save_json(path, table)


for part in sys.argv[1:] or ('textures', 'data', 'sounds', 'texts'):
    globals()[part]()
