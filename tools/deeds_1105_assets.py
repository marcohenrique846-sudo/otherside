"""1.105.0: the mod's achievements (advancements of the game's own kind, com.marco.otherside.deeds.Deeds) and the texts of their chapter in the
Adventure Book. A new one: a line in DEEDS here, its name in Deeds.ORDER, and run

    python tools/deeds_1105_assets.py            (from the root of the repository)
"""
import json
import os

from violet_1102_assets import A, D, write

M = 'otherside:'


def item(*ids):
    return {f'has_{i}': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{M}{i}']}]}} for i in ids}


def killed(*ids):
    return {i: {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [
        {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': M + i}}]}} for i in ids}


def place(more=None, **location):
    return {'there': {'trigger': 'minecraft:location', 'conditions': {'player': [
        {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'location': location, **(more or {})}}]}}}


def eaten(*ids):
    return {i: {'trigger': 'minecraft:consume_item', 'conditions': {'item': {'items': [M + i]}}} for i in ids}


def told():
    """Given by the mod itself (Deeds.look)."""
    return {'done': {'trigger': 'minecraft:impossible'}}


LORDS = ('dune_guardian', 'agent_b75', 'ancient_blade', 'stone_sentinel', 'bone_nightmare')

# name: parent, icon, frame, criteria (all of them unless 'any'), title and text in both languages
DEEDS = {
    'root': (None, 'adventure_book', 'task', item('adventure_book'), ('Other Side', 'Other Side'),
             ('Abra o Livro de Aventuras: há outros lados além deste', 'Open the Adventure Book: there are other sides than this one')),
    'first_spell': ('root', 'magic_book', 'task', told(), ('Primeira Lição', 'First Lesson'), ('Leia o Livro de Magia e desperte a sua mana', 'Read the Magic Book and wake your mana')),
    'grimoire': ('first_spell', 'grimoire', 'goal', item('grimoire'), ('A Verdade do Potencial', 'The Truth of Potential'), ('Consiga o Grimório', 'Obtain the Grimoire')),
    'more_than_human': ('root', 'cyber_optics', 'goal', told(), ('Mais que Humano', 'More than Human'), ('Instale o seu primeiro implante na mesa de cirurgia', 'Have your first implant put in at the surgery table')),
    'clockwork': ('root', 'copper_spring', 'task', item('copper_spring'), ('Dê Corda', 'Wind It Up'), ('Faça uma Mola de Cobre para o Sistema de Corda', 'Make a Copper Spring for the clockwork')),
    'dune_guardian': ('root', 'dune_core', 'goal', killed('dune_guardian'), ('O Sol Se Põe', 'Sunset'), ('Vença a Guardiã das Areias na Pirâmide do Sol', 'Defeat the Dune Guardian in the Pyramid of the Sun')),
    'agent_b75': ('dune_guardian', 'lab_keycard', 'goal', killed('agent_b75'), ('Agente Abatido', 'Agent Down'), ('Vença o Agente B-75 na base dele', 'Defeat Agent B-75 in his own base')),
    'ancient_blade': ('agent_b75', 'ancient_sword', 'goal', killed('ancient_blade'), ('Aço contra Aço', 'Steel on Steel'), ('Vença a Lâmina Ancestral', 'Defeat the Ancient Blade')),
    'stone_sentinel': ('ancient_blade', 'sentinel_shield', 'goal', killed('stone_sentinel'), ('O Portal Sem Guarda', 'The Gate Unguarded'), ('Vença o Guardião do Portal', 'Defeat the Portal Guardian')),
    'bone_nightmare': ('stone_sentinel', 'bone_mail_coif', 'goal', killed('bone_nightmare'), ('Acordou Suando', 'Cold Sweat'), ('Vença o Pesadelo Ósseo no poço dele', 'Defeat the Bone Nightmare in its pit')),
    'five_lords': ('bone_nightmare', 'solid_soul', 'challenge', killed(*LORDS), ('Os Cinco', 'The Five'), ('Vença os cinco chefes das missões', 'Defeat all five bosses of the missions')),
    'silhouette': ('five_lords', 'otherside', 'challenge', killed('silhouette'), ('Sem Sombra de Dúvida', 'Beyond the Shadow of a Doubt'), ('Vença The Silhouette', 'Defeat The Silhouette')),
    'saf': ('five_lords', 'saf_processor', 'challenge', told(), ('Fim de Programa', 'End of Program'), ('Vença a Saf', 'Defeat Saf')),
    'spirit_world': ('root', 'portal_key', 'goal', place(dimension='otherside:spirit'), ('Do Outro Lado', 'On the Other Side'), ('Entre na Dimensão Espiritual', 'Enter the Spirit Dimension')),
    'hollow_hunter': ('spirit_world', 'soul', 'goal', ('any', killed('hollow_stalker', 'hollow_deer')), ('Coisas da Noite', 'Things of the Night'),
                      ('Vença um Espreitador Oco ou um Veado Oco', 'Defeat a Hollow Stalker or a Hollow Deer')),
    'soul_bench': ('spirit_world', 'soul_bench', 'task', item('soul_bench'), ('Quatro Blocos, Muitas Almas', 'Four Blocks, Many Souls'), ('Consiga a Bancada das Almas', 'Obtain the Soul Bench')),
    'vesperite': ('soul_bench', 'vesperite', 'task', item('vesperite'), ('A Cor do Entardecer', 'The Colour of Dusk'), ('Funda uma Barra de Vesperita', 'Smelt a Vesperite bar')),
    'vesperite_sword': ('vesperite', 'vesperite_sword', 'goal', item('vesperite_sword'), ('Em Guarda', 'On Guard'), ('Forje a Espada de Vesperita', 'Forge the Vesperite Sword')),
    'roused_wings': ('vesperite', 'bat_wings', 'goal', {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': 'otherside:bat_wings', 'components': {'otherside:roused': True}}]}}},
                     ('Agora Sim, Voar', 'Now That Is Flying'), ('Desperte as Asas de Morcego com 12 Vesperitas na Bancada das Almas', 'Rouse the Bat Wings with 12 Vesperite at the Soul Bench')),
    'void_castle': ('spirit_world', 'void_key', 'goal', place(dimension='otherside:void_castle'), ('Nada por Baixo', 'Nothing Below'), ('Chegue ao Castelo no Vazio', 'Reach the Void Castle')),
    'star_atlas': ('void_castle', 'star_atlas', 'task', item('star_atlas'), ('Um Mapa do Céu', 'A Map of the Sky'), ('Consiga o Atlas Estelar', 'Obtain the Star Atlas')),
    'fountain_island': ('star_atlas', 'astral_key', 'task', place(dimension='otherside:fountain_grotto'), ('A Praça da Fonte', 'The Fountain Plaza'), ('Visite a ilha da fonte', 'Visit the island of the fountain')),
    'colossus': ('star_atlas', 'minecraft:iron_boots', 'goal', place(dimension='otherside:colossus_isle'), ('Passos de Gigante', 'Giant Steps'), ('Visite a Ilha do Colosso', 'Visit the Isle of the Colossus')),
    'sky_palace': ('star_atlas', 'celestial_key', 'goal', place(dimension='otherside:sky_palace'), ('Mais Perto do Céu', 'Nearer to Heaven'), ('Chegue ao palácio celestial', 'Reach the palace in the sky')),
    'little_angel': ('sky_palace', 'seraph_wing', 'challenge', killed('little_angel'), ('Anjo Caído', 'Fallen Angel'), ('Vença o Little Angel', 'Defeat the Little Angel')),
    'radiant_atlas': ('fountain_island', 'radiant_atlas', 'goal', item('radiant_atlas'), ('Todas as Estrelas', 'All the Stars'), ('Consiga o Atlas Radiante', 'Obtain the Radiant Atlas')),
    'frozen_spires': ('root', 'ice_ball', 'task', place(biomes='otherside:frozen_spires'), ('Frio dos Infernos', 'Cold as Hell'), ('Encontre os Espinhos Congelados, no Nether', 'Find the Frozen Spires in the Nether')),
    'dragon_tamed': ('frozen_spires', 'colossal_heart', 'goal', {'tamed': {'trigger': 'minecraft:tame_animal', 'conditions': {'entity': [
        {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': '#otherside:dragons'}}]}}}, ('Como Treinar', 'How to Train Yours'), ('Dome um dragão', 'Tame a dragon')),
    'dragon_rider': ('dragon_tamed', 'colossal_heart', 'challenge', {'riding': {'trigger': 'minecraft:started_riding', 'conditions': {'player': [
        {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'vehicle': {'type': '#otherside:dragons'}}}]}}}, ('Asas Emprestadas', 'Borrowed Wings'), ('Voe montado num dragão adulto', 'Fly on the back of a grown dragon')),
    'flesh_brute': ('root', 'minecraft:porkchop', 'goal', killed('flesh_brute'), ('Dez Ratos Depois', 'Ten Rats Later'), ('Vença um Bruto de Carne', 'Defeat a Flesh Brute')),
    'flesh_bunker': ('root', 'lab_console', 'task', place(structures='otherside:flesh_lab'), ('Não Alimente os Espécimes', 'Do Not Feed the Specimens'), ('Entre num bunker de carne', 'Enter a flesh bunker')),
    'flesh_amalgam': ('flesh_bunker', 'flesh_tentacle', 'challenge', killed('flesh_amalgam'), ('Tanque 0', 'Tank 0'), ('Vença o Amálgama de Carne no fundo do bunker', 'Defeat the Flesh Amalgam at the bottom of the bunker')),
    'whale_rider': ('root', 'minecraft:heart_of_the_sea', 'goal', told(), ('Ilha que Respira', 'The Island Breathes'), ('Fique de pé nas costas de uma baleia-jubarte', 'Stand on the back of a humpback whale')),
    'poison_berries': ('root', 'violet_glow_berries', 'task', eaten('violet_glow_berries'), ('Não Era Uva', 'Those Were Not Grapes'), ('Coma as bagas que brilham nas Cavernas Violeta', 'Eat the berries that glow in the Violet Caves')),
    'tropical_breakfast': ('root', 'pineapple', 'task', eaten('banana', 'pineapple'), ('Café da Manhã Tropical', 'Tropical Breakfast'), ('Coma uma banana e um abacaxi', 'Eat a banana and a pineapple')),
    'crimson_eden': ('root', 'blushwood_sapling', 'goal', place(dimension='otherside:crimson_eden'), ('Viagem ao Centro da Terra', 'Journey to the Centre of the Earth'),
                     ('Caia pela Fenda Rubra até o Éden, o mundo que fica dentro da terra', 'Fall through the Crimson Rift to the Eden, the world inside the earth')),
    'rift_compass': ('crimson_eden', 'rift_compass', 'task', item('rift_compass'), ('Norte Rubro', 'Crimson North'), ('Faça uma Bússola da Fenda na Bancada das Almas', 'Make a Rift Compass at the Soul Bench')),
    'hollow_earth': ('crimson_eden', 'hollow_earth_sheet', 'task', item('hollow_earth_sheet'), ('Terra Oca', 'Hollow Earth'), ('Encontre uma folha sobre o mundo dentro da terra', 'Find a sheet about the world inside the earth')),
    'rose_crystal': ('crimson_eden', 'rose_crystal_cluster', 'task', item('rose_crystal_cluster'), ('Mais Fundo Ainda', 'Deeper Still'), ('Colha um Cristal Rosado nas cavernas do Éden', 'Gather a Rose Crystal in the caves of the Eden')),
    'ember_fen': ('crimson_eden', 'ember_bloom', 'task', place(biomes='otherside:ember_fen'), ('Pés Quentes', 'Hot Feet'), ('Encontre o Brejo em Brasa', 'Find the Ember Fen')),
    'rose_ocean': ('crimson_eden', 'rose_coral', 'task', place(biomes='otherside:rose_ocean'), ('Mar de Rosas', 'Sea of Roses'), ('Encontre o oceano do Éden Rubro', 'Find the ocean of the Crimson Eden')),
    'secret_garden': ('rose_ocean', 'goldwillow_sapling', 'challenge', place(structures='otherside:secret_garden', position={'y': {'min': 162}}), ('O Jardim Secreto', 'The Secret Garden'),
                      ('Chegue à ilha que flutua sobre o oceano do Éden', 'Reach the island that floats over the ocean of the Eden')),
    'hot_bath': ('ember_fen', 'minecraft:water_bucket', 'goal', place({'effects': {'minecraft:fire_resistance': {}}}, biomes='otherside:ember_fen', fluid={'fluids': 'minecraft:water'}),
                 ('Banho Termal', 'Hot Spring'), ('Com Resistência ao Fogo, tome banho na água fervente do brejo', 'With Fire Resistance, bathe in the boiling water of the fen')),
    'crocodile': ('root', 'minecraft:leather', 'task', killed('crocodile'), ('Lágrimas de Crocodilo', 'Crocodile Tears'), ('Vença um crocodilo', 'Defeat a crocodile')),
    'crimson_crocodile': ('ember_fen', 'minecraft:blaze_powder', 'goal', killed('crimson_crocodile'), ('Bafo de Brasa', 'Ember Breath'), ('Vença um Crocodilo Rubro', 'Defeat a Crimson Crocodile')),
}

TEXTS = {
    'screen.otherside.book.tab.deeds': ('Conquistas', 'Deeds'),
    'screen.otherside.book.deeds_title': ('Conquistas', 'Deeds'),
    'screen.otherside.book.deeds_how': ('O que já foi feito fica escrito aqui em tinta; o resto espera por você. Cada conquista diz o que fazer.',
                                        'What is done stands here in ink; the rest waits for you. Each deed tells what it asks.'),
    'screen.otherside.book.deeds_count': ('%s de %s', '%s of %s'),
    'screen.otherside.book.deeds_last': ('Ao alcance', 'Within reach'),
    'screen.otherside.book.deeds_all': ('Tudo feito. Este livro é seu de verdade.', 'All of it done. This book is truly yours.'),
    'screen.otherside.book.deeds_none': ('As páginas ainda estão em branco...', 'The pages are still blank...'),
}


def main():
    folder = os.path.join(D, 'advancement')
    for name, (parent, icon, frame, criteria, title, text) in DEEDS.items():
        any_of = isinstance(criteria, tuple)
        criteria = criteria[1] if any_of else criteria
        key = f'advancements.otherside.{name}'
        TEXTS[key + '.title'], TEXTS[key + '.description'] = title, text
        write(os.path.join(folder, name + '.json'), {
            **({'parent': M + parent} if parent else {}),
            'display': {'icon': {'id': icon if ':' in icon else M + icon}, 'title': {'translate': key + '.title'}, 'description': {'translate': key + '.description'}, 'frame': frame,
                        **({} if parent else {'background': 'otherside:textures/block/emberwood_planks.png', 'show_toast': False, 'announce_to_chat': False})},
            'criteria': criteria, 'requirements': [list(criteria)] if any_of else [[c] for c in criteria], 'sends_telemetry_event': False})
    write(os.path.join(D, 'tags', 'entity_type', 'dragons.json'), {'values': [M + n for n in ('red_dragon', 'snow_dragon', 'colossal_ice_dragon', 'colossal_red_dragon')]})
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)
    print(len(DEEDS), 'deeds')


if __name__ == '__main__':
    main()
