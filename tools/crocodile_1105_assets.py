"""1.105.0: the sounds, loot, spawns, item models, tags and texts of the crocodiles. Their model: crocodile_1105_model.*.

    python tools/crocodile_1105_assets.py            (from the root of the repository)
"""
import json
import os

import flora_1101_assets as flora
from beasts_1101_assets import drop, event
from flora_1101_assets import A, D, write

SOUNDS = {
    'crocodile.growl': [event('entity.polar_bear.warning', 1.0, 0.55), event('entity.ravager.ambient', 0.7, 0.6), event('entity.hoglin.ambient', 0.8, 0.5)],
    'crocodile.hiss': [event('entity.cat.hiss', 1.0, 0.5), event('entity.cat.hiss', 1.0, 0.6)],
    'crocodile.bite': [event('entity.evoker_fangs.attack', 1.0, 0.8), event('entity.evoker_fangs.attack', 1.0, 0.9)],
    'crocodile.death': [event('entity.polar_bear.death', 1.0, 0.6)],
    'crocodile.fire_breath': [event('entity.blaze.shoot', 1.0, 0.5), event('item.firecharge.use', 1.0, 0.6)],
}

flora.TEXTS = {
    'entity.otherside.crocodile': ('Crocodilo', 'Crocodile'),
    'entity.otherside.crimson_crocodile': ('Crocodilo Rubro', 'Crimson Crocodile'),
    'item.otherside.crocodile_spawn_egg': ('Ovo Gerador de Crocodilo', 'Crocodile Spawn Egg'),
    'item.otherside.crimson_crocodile_spawn_egg': ('Ovo Gerador de Crocodilo Rubro', 'Crimson Crocodile Spawn Egg'),
    'subtitles.otherside.crocodile.growl': ('Crocodilo rosna', 'Crocodile growls'),
    'subtitles.otherside.crocodile.hiss': ('Crocodilo sibila', 'Crocodile hisses'),
    'subtitles.otherside.crocodile.bite': ('Mandíbulas se fecham', 'Jaws snap'),
    'subtitles.otherside.crocodile.death': ('Crocodilo morre', 'Crocodile dies'),
    'subtitles.otherside.crocodile.fire_breath': ('Crocodilo Rubro cospe fogo', 'Crimson Crocodile breathes fire'),
}


def main():
    path = os.path.join(A, 'sounds.json')
    s = open(path, encoding='utf-8', newline='').read()
    nl = '\r\n' if '\r\n' in s else '\n'
    data = json.loads(s)
    for name, sounds in SOUNDS.items():
        data[name] = {'subtitle': 'subtitles.otherside.' + name, 'sounds': sounds}
    with open(path, 'w', encoding='utf-8', newline='') as f:
        f.write((json.dumps(data, indent=2, ensure_ascii=False) + ('\n' if s.endswith('\n') else '')).replace('\n', nl))
    for name, pools in {
        'crocodile': [drop('minecraft:leather', 1, 3), drop('minecraft:bone', 0, 2)],
        'crimson_crocodile': [drop('minecraft:leather', 1, 3), drop('minecraft:blaze_powder', 0, 2), drop('minecraft:magma_cream', 0, 1)]}.items():
        write(os.path.join(D, 'loot_table', 'entities', name + '.json'), {'type': 'minecraft:entity', 'pools': pools})
        write(os.path.join(A, 'models', 'item', name + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    # (the red one's home is in the biome itself: worldgen/biome/ember_fen.json)
    for name, biomes, weight in (('swamps', ['minecraft:swamp', 'minecraft:mangrove_swamp'], 14), ('rivers', ['minecraft:river'], 8),
                                 ('lakes', ['#otherside:crocodile_lakes'], 5)):
        write(os.path.join(D, 'neoforge', 'biome_modifier', f'crocodile_{name}.json'), {
            'type': 'neoforge:add_spawns', 'biomes': biomes if len(biomes) > 1 else biomes[0],
            'spawners': {'type': 'otherside:crocodile', 'weight': weight, 'minCount': 1, 'maxCount': 2}})
    # (a list of biomes may not name tags: one tag of them all)
    write(os.path.join(D, 'tags', 'worldgen', 'biome', 'crocodile_lakes.json'), {'values': ['#minecraft:is_jungle', '#minecraft:is_savanna']})
    tag = os.path.join(D, '..', 'minecraft', 'tags', 'entity_type', 'can_breathe_under_water.json')
    table = json.load(open(tag, encoding='utf-8')) if os.path.exists(tag) else {'values': []}
    table['values'] += [v for v in ('otherside:crocodile', 'otherside:crimson_crocodile') if v not in table['values']]
    write(tag, table)
    flora.texts()
    print('done')


if __name__ == '__main__':
    main()
