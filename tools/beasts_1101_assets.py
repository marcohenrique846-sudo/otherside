"""1.101.0: the sounds, loot, item models and texts of the Flesh Brute, the Hollow Stalker and the Hollow Deer, and the text of the soul's
points. Their models: flesh_brute_1101_model.*, hollow_stalker_1101_model.*, hollow_deer_1101_model.*.

    python tools/beasts_1101_assets.py            (from the root of the repository)
"""
import json
import os

from flora_1101_assets import A, D, write
import flora_1101_assets as flora


def event(name, volume, pitch):
    return {'name': 'minecraft:' + name, 'type': 'event', 'volume': volume, 'pitch': pitch}


SOUNDS = {
    'flesh_brute.ambient': [event('entity.hoglin.ambient', 1.0, 0.55), event('entity.hoglin.angry', 0.9, 0.55)],
    'flesh_brute.hurt': [event('entity.hoglin.hurt', 1.0, 0.6)],
    'flesh_brute.death': [event('entity.ravager.death', 1.0, 0.7)],
    'flesh_brute.roar': [event('entity.ravager.roar', 1.0, 0.7)],
    'hollow_stalker.ambient': [event('entity.skeleton_horse.ambient', 1.0, 0.45), event('entity.warden.nearby_close', 0.8, 1.3)],
    'hollow_stalker.hurt': [event('entity.warden.hurt', 0.9, 1.3)],
    'hollow_stalker.death': [event('entity.skeleton_horse.death', 1.0, 0.5)],
    'hollow_stalker.scream': [event('entity.fox.screech', 1.0, 0.45)],
    'hollow_deer.ambient': [event('entity.skeleton_horse.ambient', 1.0, 0.75)],
    'hollow_deer.hurt': [event('entity.skeleton_horse.hurt', 1.0, 0.75)],
    'hollow_deer.death': [event('entity.skeleton_horse.death', 1.0, 0.75)],
    'hollow_deer.bellow': [event('entity.goat.screaming.prepare_ram', 1.0, 0.55)],
}

flora.TEXTS = {
    'entity.otherside.flesh_brute': ('Bruto de Carne', 'Flesh Brute'),
    'entity.otherside.hollow_stalker': ('Espreitador Oco', 'Hollow Stalker'),
    'entity.otherside.hollow_deer': ('Veado Oco', 'Hollow Deer'),
    'item.otherside.flesh_brute_spawn_egg': ('Ovo Gerador de Bruto de Carne', 'Flesh Brute Spawn Egg'),
    'item.otherside.hollow_stalker_spawn_egg': ('Ovo Gerador de Espreitador Oco', 'Hollow Stalker Spawn Egg'),
    'item.otherside.hollow_deer_spawn_egg': ('Ovo Gerador de Veado Oco', 'Hollow Deer Spawn Egg'),
    'subtitles.otherside.flesh_brute.ambient': ('Bruto de Carne rosna', 'Flesh Brute growls'),
    'subtitles.otherside.flesh_brute.hurt': ('Bruto de Carne se fere', 'Flesh Brute hurts'),
    'subtitles.otherside.flesh_brute.death': ('Bruto de Carne morre', 'Flesh Brute dies'),
    'subtitles.otherside.flesh_brute.roar': ('Bruto de Carne ruge', 'Flesh Brute roars'),
    'subtitles.otherside.hollow_stalker.ambient': ('Espreitador Oco range', 'Hollow Stalker creaks'),
    'subtitles.otherside.hollow_stalker.hurt': ('Espreitador Oco se fere', 'Hollow Stalker hurts'),
    'subtitles.otherside.hollow_stalker.death': ('Espreitador Oco morre', 'Hollow Stalker dies'),
    'subtitles.otherside.hollow_stalker.scream': ('Espreitador Oco grita', 'Hollow Stalker screams'),
    'subtitles.otherside.hollow_deer.ambient': ('Veado Oco geme', 'Hollow Deer moans'),
    'subtitles.otherside.hollow_deer.hurt': ('Veado Oco se fere', 'Hollow Deer hurts'),
    'subtitles.otherside.hollow_deer.death': ('Veado Oco morre', 'Hollow Deer dies'),
    'subtitles.otherside.hollow_deer.bellow': ('Veado Oco brame', 'Hollow Deer bellows'),
}


def drop(item, lo, hi, more=1):
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': more}}]}]}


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
        'flesh_brute': [drop('minecraft:porkchop', 3, 6, 2), drop('minecraft:rotten_flesh', 4, 8, 2), drop('minecraft:bone', 4, 8, 2)],
        'hollow_stalker': [drop('minecraft:bone', 2, 4), drop('otherside:soul', 0, 2), drop('minecraft:bone_block', 0, 1)],
        'hollow_deer': [drop('minecraft:bone', 1, 3), drop('minecraft:leather', 1, 3), drop('otherside:soul', 0, 1)]}.items():
        write(os.path.join(D, 'loot_table', 'entities', name + '.json'), {'type': 'minecraft:entity', 'pools': pools})
        write(os.path.join(A, 'models', 'item', name + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    flora.texts()
    print('done')


if __name__ == '__main__':
    main()
