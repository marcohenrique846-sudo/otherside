"""1.76.0: the Anti-Divine Seal is no longer crafted, only found: this adds it to the mod's chests.

    python tools/divine_seal_loot_176.py      (from the project root; safe to run again)

(If tools/void_castle_assets.py is run again, run this after it.)
"""
import json
import os

LOOT = os.path.join('src', 'main', 'resources', 'data', 'otherside', 'loot_table', 'chests')
SEAL = 'otherside:divine_seal'
# table: (chance of a find, fewest, most)
TABLES = {
    'void_castle/ancient_city': (0.7, 1, 3),
    'void_castle/stronghold_library': (0.45, 1, 2),
    'void_castle/stronghold_crossing': (0.3, 1, 2),
    'void_castle/stronghold_corridor': (0.25, 1, 1),
    'void_castle/simple_dungeon': (0.25, 1, 1),
    'void_castle/village_butcher': (0.15, 1, 1),
    'sanctuary_vault': (0.5, 1, 2),
    'stone_temple': (0.12, 1, 1),
    'flesh_lab': (0.12, 1, 1),
    'agent_camp': (0.1, 1, 1),
    'abandoned_house': (0.08, 1, 1),
}


def main():
    for name, (chance, low, high) in TABLES.items():
        path = os.path.join(LOOT, *name.split('/')) + '.json'
        with open(path, encoding='utf-8') as f:
            table = json.load(f)
        table['pools'] = [p for p in table['pools'] if not any(e.get('name') == SEAL for e in p['entries'])]
        entry = {'type': 'minecraft:item', 'name': SEAL}
        if high > low:
            entry['functions'] = [{'function': 'minecraft:set_count',
                                   'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]
        table['pools'].append({'rolls': 1, 'entries': [entry],
                               'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}]})
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(table, f, indent=2, ensure_ascii=False)
            f.write('\n')
        print(name, chance)


if __name__ == '__main__':
    main()
