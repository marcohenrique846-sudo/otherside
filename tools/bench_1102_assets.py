"""1.102.0: the Soul Bench (bench/SoulBench.java): its textures, models (a small table alone; formed, a quarter of the round one, turned four
ways), recipes and loot; and every text of the version that is not the bestiary's.

    python tools/bench_1102_assets.py            (from the root of the repository; after violet_1102_assets.py)
"""
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, D, RES, join, write  # noqa: E402

rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
WOOD = [rgb(c) for c in ('1c1016', '2a1a1e', '3a2626', '4a3230', '5c4038')]           # dark wood
CLOTH = [rgb(c) for c in ('041a22', '06242e', '08303a', '0c3e48', '124e58')]          # very dark cyan
PALE = [rgb(c) for c in ('2f6f78', '5fa9ae', '8fd0d0', 'b8e8e4', 'e4fbf6')]           # pastel cyan


def save(img, name):
    img.save(os.path.join(A, 'textures', 'block', name + '.png'))


def wood():
    """Four boards with long grain, a knot in one."""
    img = Image.new('RGBA', (16, 16))
    grain = ['3333233333333323', '3222233333322223', '2222222332222222', '0000000000000000',
             '3323333333333333', '2222333322223332', '2222222222222112', '0000000000000000',
             '3333333323333333', '2332222333322222', '2222212222222222', '0000000000000000',
             '3333333333333233', '3222223333222222', '2211222222222222', '0000000000000000']
    joint = {0: 5, 4: 12, 8: 2, 12: 9}
    for y, row in enumerate(grain):
        for x, k in enumerate(row):
            k = int(k)
            if k and x == joint[y // 4 * 4]:
                k = 0 if y % 4 else 1
            if k and x == (joint[y // 4 * 4] + 1) % 16 and y % 4 == 0:
                k = 4
            img.putpixel((x, y), WOOD[k])
    save(img, 'soul_bench_wood')


def weave(x, y):
    """The cloth's own folds: broad soft diagonals, no speckle."""
    return 2 if (x + y * 2) % 16 < 11 else 1


def cloth():
    plain = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            plain.putpixel((x, y), CLOTH[weave(x, y)])
    save(plain, 'soul_bench_cloth')
    # the side: it hangs in points, with a pale thread along them
    side = Image.new('RGBA', (16, 16))
    for x in range(16):
        low = [6, 7, 8, 9, 9, 8, 7, 6][x % 8]
        for y in range(low + 1):
            fold = x % 8 in (0, 7)
            c = CLOTH[3 if y == 0 else 1 if fold else 2]
            if y == low:
                c = PALE[1]
            elif y == low - 1:
                c = CLOTH[1]
            side.putpixel((x, y), c)
        if x % 8 in (3, 4):
            side.putpixel((x, low + 1), PALE[2 if x % 8 == 3 else 1])
    save(side, 'soul_bench_cloth_side')
    # alone: a small whole of the round one on its cloth
    img = plain.copy()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), CLOTH[3])
            elif 4.6 <= r < 6.6 and min(abs(dx), abs(dy)) > 1:
                img.putpixel((x, y), PALE[2 if dy < 0 else 1])
            elif r < 2:
                img.putpixel((x, y), PALE[2 if r > 1 else 3])
    save(img, 'soul_bench_alone')
    # formed, the north-west quarter: the middle is its south-east corner
    img = plain.copy()
    for y in range(16):
        for x in range(16):
            r = math.hypot(16 - x - 0.5, 16 - y - 0.5)
            if x == 0 or y == 0:
                img.putpixel((x, y), CLOTH[3])
            elif 4.6 <= r < 5.6:                                        # a thread round the circle
                img.putpixel((x, y), CLOTH[4])
            elif 7.4 <= r < 8.4 and (x + y) % 3 == 0:                   # stitches between circle and slots
                img.putpixel((x, y), PALE[0])
    save(img, 'soul_bench_top')
    img = Image.new('RGBA', (16, 16))                                   # the slots and the circle: pastel cyan, light at the rims
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), PALE[2])
            kind = inlay(x, y)
            if kind:
                rim = any(inlay(x + a, y + b) != kind for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if not (kind == 'circle' and (x + a > 15 or y + b > 15)))
                deep = kind == 'slot' and not rim
                img.putpixel((x, y), PALE[1] if deep else PALE[3] if kind == 'circle' and not rim else PALE[2])
            if kind == 'circle' and x == 15 and y == 15:
                img.putpixel((x, y), PALE[4])
    save(img, 'soul_bench_inlay')


def inlay(x, y):
    """What of the bench's round pattern lies at a texel of the north-west quarter (marco's drawing: four arcs apart, a circle in the middle)."""
    dx, dy = 16 - x - 0.5, 16 - y - 0.5
    r = math.hypot(dx, dy)
    return 'slot' if 9.4 <= r < 15.0 and min(dx, dy) > 2 else 'circle' if r < 3.7 else None


def el(lo, hi, faces):
    return {'from': lo, 'to': hi, 'faces': faces}


def sides(tex, uv=None, ends=None):
    f = {s: {'texture': tex} | ({'uv': uv} if uv else {}) for s in ('north', 'south', 'east', 'west')}
    return f | {s: {'texture': tex} | ({'uv': ends} if ends else {}) for s in ('up', 'down')}


def legs(places):
    out = []
    for x, z in places:
        out.append(el([x, 0, z], [x + 4, 2, z + 4], sides('#wood', [0, 4, 4, 6], [0, 0, 4, 4])))
        out.append(el([x + 0.5, 2, z + 0.5], [x + 3.5, 9, z + 3.5], sides('#wood', [4, 4, 7, 11], [0, 0, 3, 3])))
        out.append(el([x, 9, z], [x + 4, 12, z + 4], sides('#wood', [0, 8, 4, 11], [0, 0, 4, 4])))
    return out


def hang(side, y0=6.0):
    """The cloth hanging a hair out from a side of the block."""
    full = {'uv': [0, 0, 16, 11], 'texture': '#side'}
    top = 15.8
    at = {'north': ([0, top - 11, -0.35], [16, top, -0.35]), 'south': ([0, top - 11, 16.35], [16, top, 16.35]),
          'west': ([-0.35, top - 11, 0], [-0.35, top, 16]), 'east': ([16.35, top - 11, 0], [16.35, top, 16])}[side]
    faces = ('north', 'south') if side in ('north', 'south') else ('west', 'east')
    return el(*at, {f: full for f in faces})


def models():
    base = {'render_type': 'minecraft:cutout', 'parent': 'minecraft:block/block'}
    tex = {'wood': 'otherside:block/soul_bench_wood', 'cloth': 'otherside:block/soul_bench_cloth', 'side': 'otherside:block/soul_bench_cloth_side',
           'particle': 'otherside:block/soul_bench_wood', 'inlay': 'otherside:block/soul_bench_inlay'}
    slab = lambda lo, hi: el(lo, hi, {s: {'uv': [0, 0, 16, 3], 'texture': '#wood'} for s in ('north', 'south', 'east', 'west')} | {'down': {'texture': '#wood'}, 'up': {'texture': '#wood'}})
    spread = lambda lo, hi: el(lo, hi, {s: {'uv': [0, 0, 16, 0.8], 'texture': '#cloth'} for s in ('north', 'south', 'east', 'west')}
                               | {'up': {'uv': [0, 0, 16, 16], 'texture': '#top'}, 'down': {'texture': '#cloth'}})
    alone = [slab([0.4, 12, 0.4], [15.6, 15, 15.6]), spread([-0.35, 15, -0.35], [16.35, 15.8, 16.35])] + legs([(0.3, 1), (11.7, 1), (0.3, 11), (11.7, 11)])
    alone += [el([2, 4, 7], [14, 5.5, 9], sides('#wood', [0, 0, 12, 1.5], [0, 0, 12, 2])), el([7, 3.9, 2], [9, 5.4, 14], sides('#wood', [0, 0, 12, 1.5], [0, 0, 2, 12]))]
    alone += [hang(s) for s in ('north', 'south', 'west', 'east')]
    write(os.path.join(A, 'models', 'block', 'soul_bench.json'), base | {'textures': tex | {'top': 'otherside:block/soul_bench_alone'}, 'elements': alone})
    # the north-west quarter: one great leg at its outer corner, rails to the next, the slot and the circle in relief
    one = [slab([0.4, 12, 0.4], [16, 15, 16]), spread([-0.35, 15, -0.35], [16, 15.8, 16])] + legs([(0.3, 1)])
    one += [el([4, 9.5, 2], [16, 12, 3.6], sides('#wood', [0, 0, 12, 2.5], [0, 0, 12, 1.6])), el([2, 9.5, 4], [3.6, 12, 16], sides('#wood', [0, 0, 12, 2.5], [0, 0, 1.6, 12])),
            el([4, 3.5, 2.4], [16, 5, 3.6], sides('#wood', [0, 0, 12, 1.5], [0, 0, 12, 1.2])), el([2.4, 3.5, 4], [3.6, 5, 16], sides('#wood', [0, 0, 12, 1.5], [0, 0, 1.2, 12]))]
    one += [hang('north'), hang('west')]
    for y in range(16):                                                 # a bar for each run of the pattern in a row
        x = 0
        while x < 16:
            kind = inlay(x, y)
            if not kind:
                x += 1
                continue
            end = x
            while end < 16 and inlay(end, y) == kind:
                end += 1
            top = 16.35 if kind == 'slot' else 16.5
            uv = [x, y, end, y + 1]
            one.append(el([x, 15.6, y], [end, top, y + 1], {s: {'uv': uv, 'texture': '#inlay'} for s in ('north', 'south', 'east', 'west', 'up')}))
            x = end
    write(os.path.join(A, 'models', 'block', 'soul_bench_quarter.json'), base | {'textures': tex | {'top': 'otherside:block/soul_bench_top'}, 'elements': one})
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    write(os.path.join(A, 'blockstates', 'soul_bench.json'), {'variants': {
        f'facing={side},formed={formed}': {'model': 'otherside:block/soul_bench' + ('_quarter' if formed == 'true' else '')} | ({'y': y} if y and formed == 'true' else {})
        for side, y in turns.items() for formed in ('false', 'true')}})
    write(os.path.join(A, 'models', 'item', 'soul_bench.json'), {'parent': 'otherside:block/soul_bench'})


def data():
    write(os.path.join(D, 'recipe', 'soul_bench.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [
        {'item': 'minecraft:crafting_table'}, {'tag': 'c:ingots/iron'}, {'tag': 'c:ingots/iron'}, {'item': 'otherside:soul'}], 'result': {'id': 'otherside:soul_bench', 'count': 1}})
    write(os.path.join(D, 'recipe', 'bench', 'vesperite_sword.json'), {'type': 'otherside:soul_bench', 'ingredients': [
        {'item': 'otherside:vesperite', 'count': 4}, {'item': 'otherside:soul', 'count': 8}, {'tag': 'c:ingots/iron', 'count': 4}, {'tag': 'c:rods/wooden', 'count': 2}],
        'result': {'id': 'otherside:vesperite_sword', 'count': 1}})
    write(os.path.join(D, 'loot_table', 'blocks', 'soul_bench.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:soul_bench'}],
                                                                                                             'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    join(os.path.join(RES, 'data', 'minecraft', 'tags', 'block', 'mineable', 'axe.json'), 'otherside:soul_bench')
    join(os.path.join(RES, 'data', 'minecraft', 'tags', 'item', 'swords.json'), 'otherside:vesperite_sword')
    # the new gem in the Fairy and in the Bat Wings
    write(os.path.join(D, 'recipe', 'fairy.json'), {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [
        {'item': 'otherside:fairy_crystal'}, {'item': 'otherside:butterfly_body'}, {'item': 'otherside:vesperite'}], 'result': {'id': 'otherside:fairy', 'count': 1}})
    write(os.path.join(D, 'recipe', 'bat_wings.json'), {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['WVW', 'WCW'], 'key': {
        'W': {'item': 'otherside:red_bat_wing'}, 'C': {'item': 'otherside:fairy_crystal'}, 'V': {'item': 'otherside:vesperite'}}, 'result': {'id': 'otherside:bat_wings', 'count': 1}})


TEXTS = {
    'block.otherside.violet_moss_block': ('Bloco de Musgo Violeta', 'Violet Moss Block'),
    'block.otherside.violet_moss_carpet': ('Tapete de Musgo Violeta', 'Violet Moss Carpet'),
    'block.otherside.violet_azalea': ('Azaleia Violeta', 'Violet Azalea'),
    'block.otherside.flowering_violet_azalea': ('Azaleia Violeta Florida', 'Flowering Violet Azalea'),
    'block.otherside.violet_azalea_leaves': ('Folhas de Azaleia Violeta', 'Violet Azalea Leaves'),
    'block.otherside.flowering_violet_azalea_leaves': ('Folhas de Azaleia Violeta Florida', 'Flowering Violet Azalea Leaves'),
    'block.otherside.violet_cave_vines': ('Trepadeiras Violeta das Cavernas', 'Violet Cave Vines'),
    'block.otherside.violet_cave_vines_plant': ('Trepadeiras Violeta das Cavernas', 'Violet Cave Vines'),
    'block.otherside.violet_spore_blossom': ('Flor de Esporos Violeta', 'Violet Spore Blossom'),
    'block.otherside.violet_big_dripleaf': ('Plantaforma Violeta Grande', 'Big Violet Dripleaf'),
    'block.otherside.violet_big_dripleaf_stem': ('Caule de Plantaforma Violeta Grande', 'Big Violet Dripleaf Stem'),
    'block.otherside.violet_small_dripleaf': ('Plantaforma Violeta Pequena', 'Small Violet Dripleaf'),
    'item.otherside.violet_glow_berries': ('Bagas Brilhantes Venenosas', 'Poisonous Glow Berries'),
    'entity.otherside.poison_drop': ('Gota de Veneno', 'Drop of Poison'),
    'block.otherside.vesperite_ore': ('Minério de Vesperita', 'Vesperite Ore'),
    'block.otherside.deepslate_vesperite_ore': ('Minério de Vesperita em Ardósia Profunda', 'Deepslate Vesperite Ore'),
    'item.otherside.vesperite': ('Vesperita', 'Vesperite'),
    'biome.otherside.violet_lush_caves': ('Cavernas Exuberantes Violeta', 'Violet Lush Caves'),
    'block.otherside.soul_bench': ('Bancada das Almas', 'Soul Bench'),
    'message.otherside.soul_bench.alone': ('Coloque quatro Bancadas das Almas num quadrado de 2 por 2.', 'Set four Soul Benches in a square of 2 by 2.'),
    'item.otherside.vesperite_sword': ('Espada de Vesperita', 'Vesperite Sword'),
    'item.otherside.vesperite_sword.desc': ('Botão direito na hora do golpe: apara e anula o dano', 'Right click as a blow falls: parries it, undoing its harm'),
    'item.otherside.vesperite_sword.desc2': ('Caindo, segure o botão direito numa parede para frear', 'Falling, hold right click against a wall to slow down'),
    'spell.otherside.recruit': ('Recrutar', 'Recruit'),
    'spell.otherside.recruit.desc': ('Mire num monstro: ele passa a lutar por você por um tempo. Chefes e criaturas fortes demais resistem.',
                                     'Aim at a monster: for a while it fights for you. Bosses and creatures too strong resist.'),
    'spell.otherside.recruit.effect': ('Aliado por %s s', 'An ally for %s s'),
    'message.otherside.recruit.none': ('Nenhum monstro na mira, a até %s blocos.', 'No monster in sight within %s blocks.'),
    'message.otherside.recruit.already': ('Esse já está do seu lado.', 'That one is already on your side.'),
    'message.otherside.recruit.too_strong': ('A vontade dessa criatura é forte demais.', 'That creature\'s will is too strong.'),
    'message.otherside.recruit.enough': ('Você já comanda %s: não consegue mais ninguém agora.', 'You already command %s: no one else just now.'),
    'message.otherside.recruit.done': ('%s luta por você por %s s!', '%s fights for you for %s s!'),
    'item.otherside.archmage_hat': ('Capuz do Arquimago', "Archmage's Hood"),
    'cyber.otherside.implant.rebirth_core.desc': (
        'Ao morrer, você vira um coração mecânico de duas pernas. Sobreviva 30 segundos e seu corpo se refaz em volta dele. Depois recarrega por 5 minutos. Só para Cyber-human.',
        'On death you become a mechanical heart on two legs. Last 30 seconds and your body grows back round it. Then it recharges for 5 minutes. Cyber-humans only.'),
    'message.otherside.rebirth_recharging': ('Núcleo de Renascimento recarregando: %s', 'Rebirth Core recharging: %s'),
    'message.otherside.rebirth_ready': ('Núcleo de Renascimento pronto.', 'Rebirth Core ready.'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    wood()
    cloth()
    models()
    data()
    texts()
