"""1.98.0: the Dune Guardian's fight: the obelisk's texture (and its shining signs) and the texts. Run from the project root;
the sounds are tools/dune_198_sounds.py, her own model tools/dune_guardian."""
import json, math, os
from PIL import Image

ASSETS = 'src/main/resources/assets/otherside'

# sandstone, from the shade (toward violet) to the light (toward yellow)
STONE = ['#6b4a3a', '#8f6a48', '#b38c5c', '#cfac74', '#e4c890', '#f3e0b0']
GOLD = ['#7a4418', '#a86a20', '#d09a30', '#eec458', '#fbe690']
TEAL = ['#0f4d4e', '#1f7d78', '#3bb3a0', '#8be6cc']


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


# the signs of the shaft, one under another: X is carved, O shines
SIGNS = [
    # the sun and its wings
    ["......OOOO......", ".....OOOOOO.....", "XX...OOOOOO...XX", "XXXX.OOOOOO.XXXX", ".XXXXXOOOOXXXXX.", "..XXXXXXXXXXXX..", "....XX....XX...."],
    # the eye
    ["...XXXXXXXXX....", "................", "..OOOOOOOOOO....", ".OO...XXXX..OO..", "OO...XXXXXX..OOO", ".OO...XXXX..OO..", "..OOOOOOOOOO....", ".....O...OO.....", "....OO....OO....", "....O......OOO.."],
    # the falcon
    [".....XXX........", "....XXOXX.......", "....XXXXXX......", ".....XXXX.X.....", "....XXXXX.......", "...XXXXXXX......", "...XXXXXXXX.....", "....XXXXXXXX....", ".....XXXXXXXX...", "......X..X.XXX..", ".....XX.XX...XX."],
    # the ankh
    ["......OOOO......", ".....OO..OO.....", ".....OO..OO.....", "......OOOO......", ".......OO.......", "...OOOOOOOOOO...", "...OOOOOOOOOO...", ".......OO.......", ".......OO.......", ".......OO......."],
    # water
    ["XX...XX...XX...X", "..XXX..XXX..XXX.", "................", "XX...XX...XX...X", "..XXX..XXX..XXX."],
    # the scarab
    ["...O..XXXX..O...", "....OXXXXXXO....", "...XXXXXXXXXX...", "..OXXXXOOXXXXO..", "...XXXXOOXXXX...", "..OXXXXOOXXXXO..", "...XXXXOOXXXX...", "..O.XXXXXXXX.O..", "......XXXX......"],
]


def cracks(x, y):
    """Where the stone is a tone lighter or darker: broad, slanted patches, not grains."""
    a = math.sin(x * 0.55 + y * 0.21) + math.sin(y * 0.33 - x * 0.17 + 2)
    return 1 if a > 1.15 else -1 if a < -1.25 else 0


def obelisk():
    img = Image.new('RGBA', (32, 96), rgb(STONE[3]))
    glow = Image.new('RGBA', (32, 96), (0, 0, 0, 0))
    for y in range(80):
        course = y % 20
        for x in range(32):
            tone = 3 + cracks(x, y)
            if course == 0:
                tone = 5
            elif course == 19:
                tone = 1
            if x < 2:
                tone = 5 if x == 0 else 4
            elif x > 29:
                tone = 1 if x == 31 else 2
            elif x in (3, 28):
                tone = 2 if x == 3 else 4
            img.putpixel((x, y), rgb(STONE[max(0, min(5, tone))]))
    # golden bands at the head and at the foot, with turquoise set in them
    for top in (0, 72):
        for y in range(8):
            for x in range(32):
                tone = (4, 3, 2, 2, 2, 2, 1, 0)[y]
                c = GOLD[tone]
                if 2 <= y <= 5 and (x % 8) in (3, 4, 5):
                    c = TEAL[(3, 2, 2, 1)[y - 2]]
                    glow.putpixel((x, top + y), rgb(c))
                img.putpixel((x, top + y), rgb(c))
    y = 10
    for sign in SIGNS:
        for j, row in enumerate(sign):
            for i, k in enumerate(row):
                if k == '.' or y + j >= 72:
                    continue
                x = 8 + i
                if k == 'X':
                    img.putpixel((x, y + j), rgb(STONE[1]))
                    if y + j + 1 < 72 and (j + 1 >= len(sign) or sign[j + 1][i] == '.'):
                        img.putpixel((x, y + j + 1), rgb(STONE[5]))
                else:
                    img.putpixel((x, y + j), rgb(TEAL[2 if j % 3 else 3]))
                    glow.putpixel((x, y + j), rgb(TEAL[2]))
        y += len(sign) + 2
        if y > 66:
            break
    # the point: gold, a facet's light down its middle
    for y in range(80, 96):
        for x in range(32):
            d = abs(x - 15.5) / max(1.0, (y - 79))
            img.putpixel((x, y), rgb(GOLD[4 if x < 15 and d < 0.35 else 3 if x < 16 else 2 if d < 0.6 else 1]))
            if y < 88:
                glow.putpixel((x, y), tuple(int(v * 0.4) for v in rgb(GOLD[3])[:3]) + (255,))
    img.save(ASSETS + '/textures/entity/dune_obelisk.png')
    glow.save(ASSETS + '/textures/entity/dune_obelisk_glow.png')


TEXTS = {
    'entity.otherside.sandwork': ('Sandwork', 'Obra de Areia'),
    'message.otherside.guardian_enraged': ('The Dune Guardian burns with the sun!', 'O Guardião das Areias arde com o sol!'),
    'message.otherside.guardian_sun': ('She is calling the sun down: hide behind an obelisk!', 'O sol está descendo: esconda-se atrás de um obelisco!'),
    'message.otherside.vault_unsealed': ('The seals of old crumble... the vault of the pyramid is open!', 'Os selos ancestrais desmoronam... o cofre da pirâmide está aberto!'),
    'mission.otherside.dune_guardian.place': ('In the Pyramid of the Sun, in deserts.', 'Na Pirâmide do Sol, nos desertos.'),
    'mission.otherside.dune_guardian.hint': ('Use the Dune Altar, in the great hall of the pyramid, to wake the Guardian.', 'Use o Altar das Dunas, no grande salão da pirâmide, para despertar o Guardião.'),
    'subtitles.otherside.dune.awaken': ('Dune Guardian awakens', 'Guardião das Areias desperta'),
    'subtitles.otherside.dune.roar': ('Dune Guardian cries out', 'Guardião das Areias brada'),
    'subtitles.otherside.dune.enrage': ('Dune Guardian burns', 'Guardião das Areias arde'),
    'subtitles.otherside.dune.swing': ('Khopesh swings', 'Khopesh corta o ar'),
    'subtitles.otherside.dune.cut': ('Khopesh strikes', 'Khopesh acerta'),
    'subtitles.otherside.dune.slam': ('Ground shakes', 'Chão treme'),
    'subtitles.otherside.dune.crescent': ('Crescent flies', 'Lua de luz voa'),
    'subtitles.otherside.dune.flap': ('Wings beat', 'Asas batem'),
    'subtitles.otherside.dune.dive': ('Falcon cries', 'Falcão grita'),
    'subtitles.otherside.dune.feathers': ('Golden feathers fly', 'Penas de ouro voam'),
    'subtitles.otherside.dune.feather_hit': ('Feather strikes', 'Pena acerta'),
    'subtitles.otherside.dune.call': ('Sistrum shakes', 'Sistro soa'),
    'subtitles.otherside.dune.obelisk': ('Obelisk rises', 'Obelisco se ergue'),
    'subtitles.otherside.dune.burst': ('Sand bursts', 'Areia estoura'),
    'subtitles.otherside.dune.vortex': ('Sandstorm roars', 'Tempestade de areia ruge'),
    'subtitles.otherside.dune.ray': ('Sun ray burns', 'Raio do sol queima'),
    'subtitles.otherside.dune.sun': ('Sun is called', 'O sol é chamado'),
    'subtitles.otherside.dune.judgement': ('Sun judges', 'O sol julga'),
    'subtitles.otherside.dune.stunned': ('Dune Guardian falters', 'Guardião das Areias vacila'),
    'subtitles.otherside.dune.ambient': ('Dune Guardian breathes', 'Guardião das Areias respira'),
    'subtitles.otherside.dune.hurt': ('Dune Guardian hurts', 'Guardião das Areias se fere'),
    'subtitles.otherside.dune.death': ('Dune Guardian falls', 'Guardião das Areias cai'),
}


def texts():
    for i, lang in enumerate(('en_us', 'pt_br')):
        path = '%s/lang/%s.json' % (ASSETS, lang)
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.pop('entity.otherside.sand_boulder', None)
        for k, v in TEXTS.items():
            data[k] = v[i]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


DATA = 'src/main/resources/data/otherside'


def write(path, data):
    path = DATA + '/' + path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write('\n')


def item(name, weight, low=1, high=1, *more):
    made = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
    functions = list(more)
    if high > 1:
        functions.insert(0, {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}})
    if functions:
        made['functions'] = functions
    return made


def pool(low, high, *entries):
    return {'rolls': {'type': 'minecraft:uniform', 'min': low, 'max': high}, 'entries': list(entries)}


def data():
    """The pyramid (it keeps the old sanctuary's id: missions and maps lead to it), and what lies in its rooms."""
    write('worldgen/structure/desert_sanctuary.json', {'type': 'otherside:sun_pyramid', 'biomes': '#otherside:has_structure/desert_sanctuary',
                                                      'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
    write('loot_table/chests/sun_pyramid.json', {'type': 'minecraft:chest', 'pools': [
        pool(3, 6, item('gold_ingot', 14, 1, 5), item('gold_nugget', 12, 4, 14), item('iron_ingot', 12, 1, 4), item('emerald', 9, 1, 3), item('lapis_lazuli', 9, 3, 9),
             item('bone', 12, 2, 6), item('rotten_flesh', 10, 2, 6), item('arrow', 9, 4, 14), item('bread', 8, 1, 3), item('golden_carrot', 6, 1, 4),
             item('book', 6, 1, 1, {'function': 'minecraft:enchant_randomly'}), item('diamond', 3, 1, 2), item('golden_apple', 3), item('brush', 3), item('name_tag', 3), item('saddle', 3)),
        pool(0, 1, item('dune_armor_trim_smithing_template', 1), item('golden_horse_armor', 2), item('music_disc_13', 1))]})
    write('loot_table/pots/sun_pyramid.json', {'type': 'minecraft:chest', 'pools': [
        pool(1, 1, item('gold_nugget', 8, 2, 8), item('emerald', 4), item('lapis_lazuli', 5, 1, 4), item('bone_meal', 5, 1, 4), item('string', 4, 1, 3), item('gold_ingot', 3),
             {'type': 'minecraft:empty', 'weight': 5})]})


if __name__ == '__main__':
    data()
    obelisk()
    texts()
