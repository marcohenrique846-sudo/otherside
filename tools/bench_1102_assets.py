"""1.102.0: the Soul Bench (bench/SoulBench.java): its recipes and loot, and every text of the version that is not the bestiary's.
(Its textures and models are since 1.103.0 of bench_1103_model.py; Vesperite's own things of vesper_1103_assets.py, to be run after this.)

    python tools/bench_1102_assets.py            (from the root of the repository; after violet_1102_assets.py)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, D, RES, join, write  # noqa: E402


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
    data()
    texts()
