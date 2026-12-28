#!/usr/bin/env python3
"""1.96.0: what goes with the colossal dragons and the Frozen Bastion: textures of the frozen bricks and of the Colossal Heart, models,
recipes, loot, the structure's data, sounds and texts. Run from the project root; names after it (textures data sounds texts) do
only those. The dragon's own model and skins come from tools/colossal_dragon_196_model.py and .js."""
import json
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


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


# bricks of frozen netherrack: joints violet blue, faces cold blue, frost lying on the upper edge of some
BRICKS = [
    "ccbbcbb2cbbbbbab", "bbabbbb2baabbaaa", "aaabbaa299aa9999", "2222222222222222",
    "bbb2ccdccbb2ccbb", "aab2bbbbbab2bbaa", "9a92aa9aaa929aa9", "2222222222222222",
    "ddccdcc2bbbabbbb", "bbbbabb2aabbbaab", "aa9aaaa29aaa99a9", "2222222222222222",
    "cbb2bbbabbb2ddcd", "bab2aabbbaa2bbbb", "a992a99aa9a2aaab", "2222222222222222"]
BRICK_INK = {'2': '#232748', '9': '#343d68', 'a': '#3f4b78', 'b': '#50628f', 'c': '#6d86ab', 'd': '#a9c6d8'}
# the heart of a colossal one: ice round an ember
HEART = [
    "................", "...ooo....ooo...", "..oWWbo..obbdo..", ".oWwwbbooobbbdo.", ".oWwbbrbbbbbbdo.", ".owwbbrRbbrbddo.", ".owbbbbRRrRbddo.", ".obbbrRYYRrbddo.",
    "..obbbRYWYRddo..", "..obbbrRYRrddo..", "...obbbRRrddo...", "....obbrbddo....", ".....obbddo.....", "......obdo......", ".......oo.......", "................"]
HEART_INK = {'o': '#1d3358', 'W': '#ffffff', 'w': '#cdeffa', 'b': '#7fc2e6', 'd': '#467fb9', 'r': '#a3263a', 'R': '#e0533a', 'Y': '#ffc257'}


def draw(rows, ink, path):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (path, y, len(row))
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), rgb(ink[c]))
    img.save(path)


def textures():
    draw(BRICKS, BRICK_INK, ASSETS + '/textures/block/frozen_bricks.png')
    draw(HEART, HEART_INK, ASSETS + '/textures/item/colossal_heart.png')
    texture = 'otherside:block/frozen_bricks'
    save_json(ASSETS + '/models/block/frozen_bricks.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': texture}})
    save_json(ASSETS + '/models/item/frozen_bricks.json', {'parent': texture})
    save_json(ASSETS + '/blockstates/frozen_bricks.json', {'variants': {'': {'model': texture}}})
    save_json(ASSETS + '/models/item/colossal_heart.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/colossal_heart'}})
    for egg in ('colossal_ice_dragon', 'colossal_red_dragon'):
        save_json(ASSETS + '/models/item/' + egg + '_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})


def data():
    add_values(MC + '/tags/block/mineable/pickaxe.json', ['otherside:frozen_bricks'])
    add_values(MC + '/tags/entity_type/freeze_immune_entity_types.json', ['otherside:colossal_ice_dragon'])
    add_values(MC + '/tags/entity_type/powder_snow_walkable_mobs.json', ['otherside:colossal_ice_dragon', 'otherside:colossal_red_dragon'])
    save_json(DATA + '/loot_table/blocks/frozen_bricks.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
        {'type': 'minecraft:item', 'name': 'otherside:frozen_bricks'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    save_json(DATA + '/recipe/frozen_bricks.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'],
                                                    'key': {'#': {'item': 'otherside:frozen_netherrack'}}, 'result': {'id': 'otherside:frozen_bricks', 'count': 4}})
    save_json(DATA + '/recipe/colossal_heart.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['IMI', 'MSM', 'IMI'],
                                                     'key': {'I': {'item': 'minecraft:blue_ice'}, 'M': {'item': 'minecraft:magma_block'}, 'S': {'item': 'minecraft:nether_star'}},
                                                     'result': {'id': 'otherside:colossal_heart', 'count': 1}})
    count = lambda a, b: {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}
    item = lambda name, weight, a=1, b=1, *more: {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight,
                                                  'functions': ([count(a, b)] if b > 1 else []) + list(more)}
    enchant = lambda low, high: {'function': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': low, 'max': high}, 'options': '#minecraft:on_random_loot'}
    rolls = lambda a, b: {'type': 'minecraft:uniform', 'min': a, 'max': b}
    save_json(DATA + '/loot_table/chests/frozen_bastion.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': rolls(2, 4), 'entries': [item('iron_ingot', 12, 2, 6), item('gold_ingot', 10, 2, 7), item('otherside:ice_ball', 10, 3, 8), item('fire_charge', 9, 2, 5), item('diamond', 4, 1, 3),
                                           item('iron_sword', 4, 1, 1, enchant(10, 22)), item('iron_chestplate', 4, 1, 1, enchant(10, 22)), item('crossbow', 4, 1, 1, enchant(10, 20)),
                                           item('golden_apple', 4), item('book', 5, 1, 1, enchant(12, 25)), item('ancient_debris', 1), item('saddle', 3), item('name_tag', 5)]},
        {'rolls': rolls(2, 4), 'entries': [item('arrow', 10, 6, 18), item('bone', 10, 2, 6), item('blue_ice', 6, 2, 5), item('leather', 6, 1, 4), item('otherside:frozen_bricks', 6, 4, 12), item('soul_lantern', 4, 1, 3),
                                           item('cooked_beef', 7, 2, 5), item('string', 6, 2, 6)]}]})
    save_json(DATA + '/loot_table/chests/frozen_bastion_treasure.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': 1, 'entries': [item('otherside:colossal_heart', 1)]},
        {'rolls': rolls(3, 5), 'entries': [item('diamond', 10, 2, 6), item('gold_block', 8, 1, 3), item('emerald', 7, 3, 9), item('ancient_debris', 6, 1, 2), item('netherite_scrap', 5, 1, 2),
                                           item('diamond_sword', 6, 1, 1, enchant(20, 35)), item('diamond_chestplate', 5, 1, 1, enchant(20, 35)), item('diamond_boots', 5, 1, 1, enchant(20, 35)),
                                           item('enchanted_golden_apple', 2), item('golden_apple', 7, 1, 3)]},
        {'rolls': rolls(2, 3), 'entries': [item('blue_ice', 8, 4, 10), item('fire_charge', 8, 4, 9), item('otherside:ice_ball', 8, 6, 16), item('experience_bottle', 7, 4, 10), item('name_tag', 6)]}]})
    looting = {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}
    drop = lambda name, a, b: {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': name, 'functions': [count(a, b), looting]}]}
    # (its heart is left, so that another may take its place)
    heart = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:colossal_heart'}]}
    save_json(DATA + '/loot_table/entities/colossal_ice_dragon.json', {'type': 'minecraft:entity', 'pools': [heart, drop('minecraft:leather', 6, 14), drop('minecraft:blue_ice', 4, 12)]})
    save_json(DATA + '/loot_table/entities/colossal_red_dragon.json', {'type': 'minecraft:entity', 'pools': [heart, drop('minecraft:leather', 6, 14), drop('minecraft:blaze_powder', 4, 12)]})
    save_json(DATA + '/tags/worldgen/biome/has_structure/frozen_bastion.json', {'values': ['otherside:frozen_spires']})
    spawner = lambda kind, weight, low, high: {'type': kind, 'weight': weight, 'minCount': low, 'maxCount': high}
    save_json(DATA + '/worldgen/structure/frozen_bastion.json', {
        'type': 'otherside:frozen_bastion', 'biomes': '#otherside:has_structure/frozen_bastion', 'step': 'strongholds', 'terrain_adaptation': 'none',
        'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': [spawner('otherside:ice_monster', 10, 1, 2), spawner('minecraft:stray', 8, 1, 2)]}}})
    save_json(DATA + '/worldgen/structure_set/frozen_bastion.json', {
        'structures': [{'structure': 'otherside:frozen_bastion', 'weight': 1}],
        'placement': {'type': 'minecraft:random_spread', 'spacing': 12, 'separation': 6, 'salt': 196196021, 'exclusion_zone': {'other_set': 'minecraft:nether_complexes', 'chunk_count': 6}}})


def sounds():
    path = ASSETS + '/sounds.json'
    table = json.load(open(path, encoding='utf-8'))
    event = lambda name, volume, pitch: {'name': 'minecraft:' + name, 'type': 'event', 'volume': volume, 'pitch': pitch}
    table['dragon.roar'] = {'subtitle': 'subtitles.otherside.dragon.roar', 'sounds': [event('entity.ender_dragon.growl', 1.0, 0.8)]}
    save_json(path, table)


TEXTS = {
    'block.otherside.frozen_bricks': ('Tijolos Congelados', 'Frozen Bricks'),
    'item.otherside.colossal_heart': ('Coração Colossal', 'Colossal Heart'),
    'item.otherside.colossal_heart.desc': ('Use num dragão domado e adulto, ao ar livre: ele vira colossal.', 'Use it on a tame, grown dragon out in the open: it becomes colossal.'),
    'entity.otherside.colossal_ice_dragon': ('Dragão Colossal de Gelo', 'Colossal Ice Dragon'),
    'entity.otherside.colossal_red_dragon': ('Dragão Colossal Vermelho', 'Colossal Red Dragon'),
    'entity.otherside.dragon_orb': ('Sopro do Dragão Colossal', "Colossal Dragon's Breath"),
    'item.otherside.colossal_ice_dragon_spawn_egg': ('Ovo de Dragão Colossal de Gelo', 'Colossal Ice Dragon Spawn Egg'),
    'item.otherside.colossal_red_dragon_spawn_egg': ('Ovo de Dragão Colossal Vermelho', 'Colossal Red Dragon Spawn Egg'),
    'subtitles.otherside.dragon.roar': ('Dragão colossal ruge', 'Colossal dragon roars'),
    'message.otherside.dragon_ride': ('Pular: alçar voo e subir · W: voar para onde olha · Atacar: soprar · Agachar: descer', 'Jump: take wing and rise · W: fly where you look · Attack: breathe · Sneak: get off'),
    'message.otherside.dragon_evolve.young': ('Ele ainda é filhote.', 'It is still young.'),
    'message.otherside.dragon_evolve.room': ('Não há espaço aqui: leve o dragão para um lugar aberto (6 blocos de largura e 10 de altura).', 'There is no room here: take the dragon somewhere open (6 blocks wide and 10 high).'),
    'screen.otherside.dragon.title': ('Seu dragão', 'Your dragon'),
    'screen.otherside.dragon.naming': ('Domado! Dê um nome a ele', 'Tamed! Give it a name'),
    'screen.otherside.dragon.name': ('Nome', 'Name'),
    'screen.otherside.dragon.hint': ('Sem nome', 'No name'),
    'screen.otherside.dragon.stay': ('Ordem: ficar aqui', 'Order: stay here'),
    'screen.otherside.dragon.come': ('Ordem: vir comigo', 'Order: come along'),
    'screen.otherside.dragon.done': ('Pronto', 'Done'),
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
