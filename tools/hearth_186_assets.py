"""1.86.0: the Hearthlands: dimension, the Violet Birch Forest (biome, trees, flowers), the violet birch blocks, the guard's
skin and the texts. Run from the project root. Textures follow the pixel-art-minecraft skill: small palettes with hue
shifting, light from above, clusters instead of noise, leaves that tile."""
import colorsys
import json
import os

from PIL import Image

R = 'src/main/resources'
A = R + '/assets/otherside'
D = R + '/data/otherside'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def ramp(base, steps=5, hue_step=10.0, value_step=0.13, sat_step=0.06):
    """Dark -> light around base; shadows turn to blue-violet, lights to warm yellow (or cyan for blues)."""
    r, g, b = (v / 255.0 for v in hexrgb(base))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(steps):
        k = i - steps // 2
        hh = h * 360.0
        target = 250.0 if k < 0 else (180.0 if 170.0 <= hh <= 235.0 else 60.0)
        d = ((target - hh + 180) % 360) - 180
        hh = (hh + max(-hue_step, min(hue_step, d)) * abs(k)) % 360
        cr, cg, cb = colorsys.hsv_to_rgb(hh / 360.0, min(1, max(0, s - sat_step * k)), min(1, max(0, v + value_step * k)))
        out.append((round(cr * 255), round(cg * 255), round(cb * 255)))
    return out


def matrix(rows, pal):
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        assert len(row) == len(rows[0]), (y, row)
        for x, ch in enumerate(row):
            c = pal.get(ch)
            if c is not None:
                px[x, y] = tuple(c) + (255,)
    return img


# ---------------------------------------------------------------- the world

# 1.100.0: the Hearthlands are the Overworld of new worlds: the default world type, with their generator (they were a dimension of
# their own, dimension/hearthlands.json; worlds made then have it written in their level.dat)
write(D + '/../minecraft/worldgen/world_preset/normal.json', {
    "dimensions": {
        "minecraft:overworld": {
            "type": "minecraft:overworld",
            "generator": {
                "type": "otherside:hearthlands",
                "settings": "minecraft:large_biomes",
                "biome_source": {
                    "type": "otherside:hearthlands",
                    "base": {
                        "type": "minecraft:multi_noise",
                        "preset": "minecraft:overworld"
                    },
                    "violet": "otherside:violet_birch_forest"
                }
            }
        },
        "minecraft:the_end": {
            "type": "minecraft:the_end",
            "generator": {
                "type": "minecraft:noise",
                "biome_source": {
                    "type": "minecraft:the_end"
                },
                "settings": "minecraft:end"
            }
        },
        "minecraft:the_nether": {
            "type": "minecraft:the_nether",
            "generator": {
                "type": "minecraft:noise",
                "biome_source": {
                    "type": "minecraft:multi_noise",
                    "preset": "minecraft:nether"
                },
                "settings": "minecraft:nether"
            }
        }
    }
})

LEAVES = {'Name': 'otherside:violet_birch_leaves', 'Properties': {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}}
LOG = {'Name': 'minecraft:birch_log', 'Properties': {'axis': 'y'}}
GLOWING = {'Name': 'otherside:glowing_violet_birch_leaves', 'Properties': {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}}
# 1.88.0: one leaf block in some twenty glows
FOLIAGE = {'type': 'minecraft:weighted_state_provider', 'entries': [{'data': LEAVES, 'weight': 20}, {'data': GLOWING, 'weight': 1}]}


def tree(base, a, b, radius, height, bees, fancy=True):
    return {
        'type': 'minecraft:tree',
        'config': {
            'decorators': [{'type': 'minecraft:beehive', 'probability': bees}] if bees else [],
            'dirt_provider': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:dirt'}},
            # a tall oval crown wrapped round the top of the trunk (the blob placer made flat, wide 'mushroom' tops)
            'foliage_placer': ({'type': 'minecraft:fancy_foliage_placer', 'height': height, 'offset': 2, 'radius': radius} if fancy
                               else {'type': 'minecraft:blob_foliage_placer', 'height': height, 'offset': 0, 'radius': radius}),
            'foliage_provider': FOLIAGE,
            'force_dirt': False,
            'ignore_vines': True,
            'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 2},
            'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': base, 'height_rand_a': a, 'height_rand_b': b},
            'trunk_provider': {'type': 'minecraft:simple_state_provider', 'state': LOG},
        },
    }


# the tall violet birch (what a sapling grows into), a taller crowned one and a younger one
write(D + '/worldgen/configured_feature/violet_birch.json', tree(10, 3, 3, 2, 4, 0.01))
write(D + '/worldgen/configured_feature/violet_birch_giant.json', tree(14, 4, 4, 2, 6, 0.0))
write(D + '/worldgen/configured_feature/violet_birch_young.json', tree(6, 2, 2, 2, 3, 0.0, fancy=False))
write(D + '/worldgen/placed_feature/violet_birch_checked.json',
      {'feature': 'otherside:violet_birch', 'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {
          'type': 'minecraft:would_survive', 'state': {'Name': 'minecraft:birch_sapling', 'Properties': {'stage': '0'}}}}]})
for name in ('violet_birch_giant', 'violet_birch_young'):
    write(D + '/worldgen/placed_feature/%s_checked.json' % name,
          {'feature': 'otherside:' + name, 'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {
              'type': 'minecraft:would_survive', 'state': {'Name': 'minecraft:birch_sapling', 'Properties': {'stage': '0'}}}}]})
write(D + '/worldgen/configured_feature/violet_birch_mix.json', {
    'type': 'minecraft:random_selector',
    'config': {
        'features': [
            {'chance': 0.35, 'feature': 'otherside:violet_birch_giant_checked'},
            {'chance': 0.2, 'feature': 'otherside:violet_birch_young_checked'},
        ],
        'default': 'otherside:violet_birch_checked',
    },
})
write(D + '/worldgen/placed_feature/violet_birch_trees.json', {
    'feature': 'otherside:violet_birch_mix',
    'placement': [
        {'type': 'minecraft:count', 'count': {'type': 'minecraft:weighted_list', 'distribution': [
            {'data': 9, 'weight': 8}, {'data': 12, 'weight': 2}]}},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0},
        {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'},
        {'type': 'minecraft:biome'},
    ],
})
write(D + '/worldgen/configured_feature/violet_flowers.json', {
    'type': 'minecraft:random_patch',
    'config': {
        'tries': 64, 'xz_spread': 7, 'y_spread': 3,
        'feature': {
            'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': {'type': 'minecraft:weighted_state_provider', 'entries': [
                {'data': {'Name': 'minecraft:allium'}, 'weight': 4},
                {'data': {'Name': 'minecraft:lilac', 'Properties': {'half': 'lower'}}, 'weight': 2},
                {'data': {'Name': 'minecraft:pink_tulip'}, 'weight': 1},
                {'data': {'Name': 'minecraft:short_grass'}, 'weight': 3},
            ]}}},
            'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}}],
        },
    },
})
write(D + '/worldgen/placed_feature/violet_flowers.json', {
    'feature': 'otherside:violet_flowers',
    'placement': [
        {'type': 'minecraft:rarity_filter', 'chance': 2},
        {'type': 'minecraft:in_square'},
        {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'},
        {'type': 'minecraft:biome'},
    ],
})

# 1.88.0: the undergrowth: deep grass and ferns, violet bushes, the forest's own flowers and the giant crystals
write(D + '/worldgen/configured_feature/violet_grass.json', {
    'type': 'minecraft:random_patch',
    'config': {'tries': 96, 'xz_spread': 7, 'y_spread': 3, 'feature': {
        'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': {'type': 'minecraft:weighted_state_provider', 'entries': [
            {'data': {'Name': 'minecraft:short_grass'}, 'weight': 12},
            {'data': {'Name': 'minecraft:fern'}, 'weight': 4},
            {'data': {'Name': 'minecraft:tall_grass', 'Properties': {'half': 'lower'}}, 'weight': 5},
            {'data': {'Name': 'minecraft:large_fern', 'Properties': {'half': 'lower'}}, 'weight': 2},
        ]}}},
        'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}}],
    }},
})
write(D + '/worldgen/placed_feature/violet_grass.json', {
    'feature': 'otherside:violet_grass',
    'placement': [{'type': 'minecraft:count', 'count': 7}, {'type': 'minecraft:in_square'},
                  {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING_NO_LEAVES'}, {'type': 'minecraft:biome'}],
})
write(D + '/worldgen/configured_feature/violet_bush.json', {
    'type': 'minecraft:tree',
    'config': {
        'decorators': [],
        'dirt_provider': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:dirt'}},
        'foliage_placer': {'type': 'minecraft:bush_foliage_placer', 'height': 2, 'offset': 1, 'radius': 2},
        'foliage_provider': {'type': 'minecraft:weighted_state_provider', 'entries': [{'data': LEAVES, 'weight': 14}, {'data': GLOWING, 'weight': 1}]},
        'force_dirt': False, 'ignore_vines': True,
        'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'limit': 0, 'lower_size': 0, 'upper_size': 0},
        'trunk_placer': {'type': 'minecraft:straight_trunk_placer', 'base_height': 1, 'height_rand_a': 0, 'height_rand_b': 0},
        'trunk_provider': {'type': 'minecraft:simple_state_provider', 'state': LOG},
    },
})
write(D + '/worldgen/placed_feature/violet_bushes.json', {
    'feature': 'otherside:violet_bush',
    'placement': [{'type': 'minecraft:count', 'count': {'type': 'minecraft:uniform', 'min_inclusive': 1, 'max_inclusive': 4}},
                  {'type': 'minecraft:in_square'}, {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0},
                  {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}, {'type': 'minecraft:biome'},
                  {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive',
                                                                             'state': {'Name': 'minecraft:birch_sapling', 'Properties': {'stage': '0'}}}}],
})
write(D + '/worldgen/configured_feature/violet_wildflowers.json', {
    'type': 'minecraft:random_patch',
    'config': {'tries': 40, 'xz_spread': 6, 'y_spread': 2, 'feature': {
        'feature': {'type': 'minecraft:simple_block', 'config': {'to_place': {'type': 'minecraft:weighted_state_provider', 'entries': [
            {'data': {'Name': 'otherside:lilac_bell'}, 'weight': 5},
            {'data': {'Name': 'otherside:aura_bloom'}, 'weight': 3},
            {'data': {'Name': 'otherside:star_lily'}, 'weight': 2},
        ]}}},
        'placement': [{'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
            {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'},
            {'type': 'minecraft:matching_block_tag', 'offset': [0, -1, 0], 'tag': 'minecraft:dirt'}]}}],
    }},
})
write(D + '/worldgen/placed_feature/violet_wildflowers.json', {
    'feature': 'otherside:violet_wildflowers',
    'placement': [{'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'},
                  {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING_NO_LEAVES'}, {'type': 'minecraft:biome'}],
})
write(D + '/worldgen/configured_feature/violet_crystals.json', {'type': 'otherside:violet_crystals', 'config': {}})
write(D + '/worldgen/placed_feature/violet_crystals.json', {
    'feature': 'otherside:violet_crystals',
    'placement': [{'type': 'minecraft:rarity_filter', 'chance': 5}, {'type': 'minecraft:in_square'},
                  {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0},
                  {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}, {'type': 'minecraft:biome'}],
})

ORES = ['minecraft:ore_dirt', 'minecraft:ore_gravel', 'minecraft:ore_granite_upper', 'minecraft:ore_granite_lower',
        'minecraft:ore_diorite_upper', 'minecraft:ore_diorite_lower', 'minecraft:ore_andesite_upper', 'minecraft:ore_andesite_lower',
        'minecraft:ore_tuff', 'minecraft:ore_coal_upper', 'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper',
        'minecraft:ore_iron_middle', 'minecraft:ore_iron_small', 'minecraft:ore_gold', 'minecraft:ore_gold_lower',
        'minecraft:ore_redstone', 'minecraft:ore_redstone_lower', 'minecraft:ore_diamond', 'minecraft:ore_diamond_medium',
        'minecraft:ore_diamond_large', 'minecraft:ore_diamond_buried', 'minecraft:ore_lapis', 'minecraft:ore_lapis_buried',
        'minecraft:ore_copper', 'minecraft:underwater_magma', 'minecraft:disk_sand', 'minecraft:disk_clay', 'minecraft:disk_gravel']


def spawn(t, w, lo, hi):
    return {'type': t, 'maxCount': hi, 'minCount': lo, 'weight': w}


write(D + '/worldgen/biome/violet_birch_forest.json', {
    'carvers': {'air': ['minecraft:cave', 'minecraft:cave_extra_underground', 'minecraft:canyon']},
    'downfall': 0.6,
    'effects': {
        # 1.87.0: a lighter, whiter lavender
        'fog_color': 0xE6DEFF,
        'foliage_color': 0xC4A6EE,
        'grass_color': 0xC9B0EC,
        'mood_sound': {'block_search_extent': 8, 'offset': 2.0, 'sound': 'minecraft:ambient.cave', 'tick_delay': 6000},
        'music': {'max_delay': 24000, 'min_delay': 12000, 'replace_current_music': False, 'sound': 'minecraft:music.overworld.forest'},
        'particle': {'options': {'type': 'otherside:violet_mote'}, 'probability': 0.0025},
        'sky_color': 0x8AA2FF,
        'water_color': 0x6A63D8,
        'water_fog_color': 0x1E1850,
    },
    'features': [
        [],
        ['minecraft:lake_lava_underground', 'minecraft:lake_lava_surface'],
        ['minecraft:amethyst_geode', 'otherside:violet_crystals'],
        ['minecraft:monster_room', 'minecraft:monster_room_deep'],
        [], [],
        ORES,
        [],
        ['minecraft:spring_water', 'minecraft:spring_lava'],
        ['minecraft:glow_lichen', 'minecraft:forest_flowers', 'otherside:violet_birch_trees', 'otherside:violet_bushes',
         'otherside:violet_flowers', 'otherside:violet_wildflowers', 'minecraft:flower_default', 'minecraft:patch_grass_forest',
         'otherside:violet_grass', 'minecraft:brown_mushroom_normal',
         'minecraft:red_mushroom_normal', 'minecraft:patch_sugar_cane', 'minecraft:patch_pumpkin'],
        ['minecraft:freeze_top_layer'],
    ],
    'has_precipitation': True,
    'spawn_costs': {},
    'spawners': {
        'ambient': [spawn('minecraft:bat', 10, 8, 8)],
        'axolotls': [],
        'creature': [spawn('minecraft:sheep', 12, 4, 4), spawn('minecraft:rabbit', 6, 2, 3), spawn('minecraft:chicken', 10, 4, 4),
                     spawn('minecraft:fox', 4, 2, 2)],
        'misc': [],
        'monster': [spawn('minecraft:spider', 100, 4, 4), spawn('minecraft:zombie', 95, 4, 4), spawn('minecraft:skeleton', 100, 4, 4),
                    spawn('minecraft:creeper', 100, 4, 4), spawn('minecraft:slime', 100, 4, 4), spawn('minecraft:enderman', 10, 1, 4),
                    spawn('minecraft:witch', 5, 1, 1)],
        'underground_water_creature': [spawn('minecraft:glow_squid', 10, 4, 6)],
        'water_ambient': [],
        'water_creature': [],
    },
    'temperature': 0.6,
})

# ---------------------------------------------------------------- the blocks

write(A + '/blockstates/violet_birch_leaves.json', {'variants': {'': {'model': 'otherside:block/violet_birch_leaves'}}})
write(A + '/models/block/violet_birch_leaves.json', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:cutout_mipped',
                                                     'textures': {'all': 'otherside:block/violet_birch_leaves'}})
write(A + '/models/item/violet_birch_leaves.json', {'parent': 'otherside:block/violet_birch_leaves'})
write(A + '/blockstates/violet_birch_sapling.json', {'variants': {'stage=0': {'model': 'otherside:block/violet_birch_sapling'},
                                                                  'stage=1': {'model': 'otherside:block/violet_birch_sapling'}}})
write(A + '/models/block/violet_birch_sapling.json', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout',
                                                      'textures': {'cross': 'otherside:block/violet_birch_sapling'}})
write(A + '/models/item/violet_birch_sapling.json', {'parent': 'minecraft:item/generated',
                                                     'textures': {'layer0': 'otherside:block/violet_birch_sapling'}})

SHEARS_OR_SILK = {'condition': 'minecraft:any_of', 'terms': [
    {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
    {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}
write(D + '/loot_table/blocks/violet_birch_leaves.json', {
    'type': 'minecraft:block',
    'pools': [
        {'bonus_rolls': 0.0, 'rolls': 1.0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'otherside:violet_birch_leaves', 'conditions': [SHEARS_OR_SILK]},
            {'type': 'minecraft:item', 'name': 'otherside:violet_birch_sapling', 'conditions': [
                {'condition': 'minecraft:survives_explosion'},
                {'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': [0.05, 0.0625, 0.083333336, 0.1]}]}]}]},
        {'bonus_rolls': 0.0, 'rolls': 1.0, 'conditions': [{'condition': 'minecraft:inverted', 'term': SHEARS_OR_SILK}],
         'entries': [{'type': 'minecraft:item', 'name': 'minecraft:stick', 'functions': [
             {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}, 'add': False},
             {'function': 'minecraft:explosion_decay'}],
             'conditions': [{'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune',
                             'chances': [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}]}]},
    ],
})
write(D + '/loot_table/blocks/violet_birch_sapling.json', {
    'type': 'minecraft:block',
    'pools': [{'bonus_rolls': 0.0, 'rolls': 1.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
               'entries': [{'type': 'minecraft:item', 'name': 'otherside:violet_birch_sapling'}]}],
})


def add_tag(path, values):
    full = R + '/data/minecraft/tags/' + path + '.json'
    tag = {'replace': False, 'values': []}
    if os.path.exists(full):
        with open(full, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(full, tag)


add_tag('block/leaves', ['otherside:violet_birch_leaves'])
add_tag('item/leaves', ['otherside:violet_birch_leaves'])
add_tag('block/saplings', ['otherside:violet_birch_sapling'])
add_tag('item/saplings', ['otherside:violet_birch_sapling'])
add_tag('block/mineable/hoe', ['otherside:violet_birch_leaves'])

# ---------------------------------------------------------------- textures

LEAF = ramp('#b394e8')          # deep shadow, shadow, base, light, glint
pal = {'.': None, 'a': LEAF[0], 'b': LEAF[1], 'c': LEAF[2], 'd': LEAF[3], 'e': LEAF[4]}


def leaves():
    """Clusters of leaves on a staggered lattice (wrapping, so the block tiles): each lit on top-left, shaded below
    right; holes of one or two pixels in the deepest gaps."""
    w = 16
    grid = [['b'] * w for _ in range(w)]
    blob = ['.dd.', 'dcce', 'bccb', '.ab.']   # 'e' a glint on the lit rim
    centers = []
    for j in range(4):
        for i in range(4):
            centers.append(((i * 4 + (2 if j % 2 else 0) + (j * 3) % 2) % w, (j * 4 + (i % 2)) % w))
    for cx, cy in centers:
        for dy, row in enumerate(blob):
            for dx, ch in enumerate(row):
                if ch != '.':
                    grid[(cy + dy) % w][(cx + dx) % w] = ch
    # the deep gaps: darkest shade, and a few holes right through
    for y in range(w):
        for x in range(w):
            if grid[y][x] == 'b':
                n = sum(grid[(y + dy) % w][(x + dx) % w] in 'cde' for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if n == 0:
                    grid[y][x] = 'a'
    for x, y in ((1, 3), (2, 3), (9, 7), (9, 8), (13, 12), (5, 14), (6, 14), (12, 1)):
        if grid[y][x] in 'ab':
            grid[y][x] = '.'
    return matrix([''.join(r) for r in grid], pal)


leaves().save(A + '/textures/block/violet_birch_leaves.png')

# the sapling: a white birch stem with its dark marks, purple leaves gathered at the top (light from the upper left)
STEM = [(0xF0, 0xEC, 0xE0), (0xC9, 0xC2, 0xB0), (0x3B, 0x33, 0x40)]
spal = dict(pal)
spal.update({'w': STEM[0], 'g': STEM[1], 'k': STEM[2]})
SAPLING = [
    '................',
    '.....de.........',
    '....dccd..de....',
    '...dccbcadcce...',
    '....bcbbacccb...',
    '..de.abkgabb....',
    '.dccd..wg.......',
    '.bccba.kg.dd....',
    '..bba..wgdccd...',
    '.......wkbcbb...',
    '.......wg.bba...',
    '.......kg.......',
    '.......wg.......',
    '.......wk.......',
    '.......wg.......',
    '................',
]
matrix(SAPLING, spal).save(A + '/textures/block/violet_birch_sapling.png')

# the guard's skin: since 1.87.0 in tools/hearth_187_assets.py (a villager in armour)


# ---------------------------------------------------------------- texts

TEXT = {
    'block.otherside.violet_birch_leaves': ('Folhas de Bétula Violeta', 'Violet Birch Leaves'),
    'block.otherside.violet_birch_sapling': ('Muda de Bétula Violeta', 'Violet Birch Sapling'),
    'biome.otherside.violet_birch_forest': ('Bosque de Bétulas Violeta', 'Violet Birch Forest'),
    'entity.otherside.hearth_villager': ('Aldeão das Terras do Lar', 'Hearthlands Villager'),
    'entity.otherside.hearth_guard': ('Guarda da Vila', 'Village Guard'),
    'dimension.otherside.hearthlands': ('Terras do Lar', 'Hearthlands'),
    'message.otherside.village.enter': ('Vila de %s · nível %s', 'Village of %s · level %s'),
    'commands.otherside.hearthlands.failed': ('As Terras do Lar não estão disponíveis neste mundo.', 'The Hearthlands are not available in this world.'),
    'commands.otherside.village.not_here': ('Isso só funciona nas Terras do Lar.', 'That only works in the Hearthlands.'),
    'commands.otherside.village.none': ('Nenhuma vila por perto.', 'No village nearby.'),
    'commands.otherside.village.too_close': ('Perto demais da vila de %s.', 'Too close to the village of %s.'),
    'commands.otherside.village.founded': ('Vila de %s fundada aqui.', 'The village of %s was founded here.'),
    'commands.otherside.village.grown': ('A vila de %s cresceu %s dias: agora está no nível %s.', 'The village of %s grew %s days: it is now level %s.'),
    'commands.otherside.village.walled': ('com muralha', 'walled'),
    'commands.otherside.village.open': ('sem muralha', 'open'),
    'commands.otherside.village.info': (
        'Vila de %s · nível %s · %s dias de crescimento (faltam %s para o próximo nível) · %s construções · %s aldeões · %s guardas · riqueza %s esmeraldas · %s · centro %s %s %s',
        'Village of %s · level %s · %s days of growth (%s to the next level) · %s buildings · %s villagers · %s guards · wealth %s emeralds · %s · centre %s %s %s'),
    'villager.otherside.personality.cheerful': ('Alegre', 'Cheerful'),
    'villager.otherside.personality.friendly': ('Simpático', 'Friendly'),
    'villager.otherside.personality.calm': ('Tranquilo', 'Calm'),
    'villager.otherside.personality.grumpy': ('Irritado', 'Grumpy'),
    'villager.otherside.personality.stressed': ('Estressado', 'Stressed'),
    'villager.otherside.greet.cheerful.0': ('%s: Que dia lindo! Pra você eu faço desconto.', '%s: What a lovely day! For you, a discount.'),
    'villager.otherside.greet.cheerful.1': ('%s: Olha só quem chegou! Hoje tem promoção.', '%s: Look who it is! There is a sale today.'),
    'villager.otherside.greet.cheerful.2': ('%s: Leve o que quiser, o preço é de amigo!', '%s: Take what you like, friend prices!'),
    'villager.otherside.greet.friendly.0': ('%s: Bem-vindo! Dá uma olhada.', '%s: Welcome! Have a look.'),
    'villager.otherside.greet.friendly.1': ('%s: Bom te ver por aqui.', '%s: Good to see you here.'),
    'villager.otherside.greet.friendly.2': ('%s: Precisa de alguma coisa?', '%s: Need anything?'),
    'villager.otherside.greet.calm.0': ('%s: Hm. Pode escolher.', '%s: Hm. Go ahead and pick.'),
    'villager.otherside.greet.calm.1': ('%s: O de sempre?', '%s: The usual?'),
    'villager.otherside.greet.calm.2': ('%s: Sem pressa.', '%s: No hurry.'),
    'villager.otherside.greet.grumpy.0': ('%s: Que foi? Vai comprar ou só olhar?', '%s: What? Buying or just looking?'),
    'villager.otherside.greet.grumpy.1': ('%s: O preço é esse e pronto.', '%s: That is the price, take it or leave it.'),
    'villager.otherside.greet.grumpy.2': ('%s: Hunf. Tá tudo caro, eu sei.', '%s: Hmph. Everything is dear, I know.'),
    'villager.otherside.greet.stressed.0': ('%s: Rápido, rápido, tenho mil coisas pra fazer!', '%s: Quick, quick, I have a thousand things to do!'),
    'villager.otherside.greet.stressed.1': ('%s: Ai, não me apressa... e não pechincha!', '%s: Oh, do not rush me... and do not haggle!'),
    'villager.otherside.greet.stressed.2': ('%s: Com essa obra toda, tudo subiu de preço.', '%s: With all this building, everything costs more.'),
}
for i, name in enumerate(('pt_br', 'en_us')):
    path = A + '/lang/%s.json' % name
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for key, value in TEXT.items():
        lang[key] = value[i]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(lang, f, ensure_ascii=False, indent=2)
        f.write('\n')
print('ok')
