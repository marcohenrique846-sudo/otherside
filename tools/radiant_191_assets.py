#!/usr/bin/env python3
"""1.91.0: the Radiant Atlas's data and words.

- the two isles only it knows, the Crystal Garden and the Star Observatory: dimension, dimension type, biome, chest loot;
- the words of the older Mit (her lines: run tools/mit_voice.py afterwards), of the atlas's leaves, of the new worlds.

    python tools/radiant_191_assets.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from void_castle_149_assets import ASSETS, save_json  # noqa: E402

DATA = os.path.normpath(os.path.join(ASSETS, '..', '..', 'data', 'otherside'))

ISLES = {
    'crystal_garden': dict(time=12900, temperature=0.8, sky=0xB98BE8, fog=0xE8B8E0, water=0x7FD8F2, deep=0x2A3F78, grass=0x8FCF9A, leaves=0x86C48E,
                           particle='minecraft:cherry_leaves', chance=0.0012),
    'star_observatory': dict(time=18000, temperature=0.5, sky=0x5C74B8, fog=0x7C90C8, water=0x3F76E4, deep=0x101C44, grass=0x5C8C72, leaves=0x4E7C66,
                             particle='minecraft:end_rod', chance=0.0006),
}


def item(name, low=1, high=1, weight=1):
    entry = {'type': 'minecraft:item', 'name': name, 'weight': weight}
    if high > 1:
        entry['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]
    return entry


LOOT = {
    'crystal_garden': [
        (1, [item('otherside:solid_soul', 3, 6)]),
        (3, [item('minecraft:amethyst_shard', 8, 20, 4), item('minecraft:diamond', 2, 4, 2), item('minecraft:emerald', 4, 9, 3), item('minecraft:glow_berries', 6, 14, 3)]),
        (2, [item('minecraft:experience_bottle', 4, 10, 3), item('minecraft:golden_apple', 1, 2, 2), item('minecraft:pearlescent_froglight', 4, 8, 2),
             item('minecraft:enchanted_golden_apple', 1, 1, 1)]),
    ],
    'star_observatory': [
        (1, [item('minecraft:spyglass')]),
        (3, [item('minecraft:book', 3, 7, 3), item('minecraft:lapis_lazuli', 10, 24, 3), item('minecraft:diamond', 2, 4, 2), item('minecraft:gold_ingot', 6, 14, 3)]),
        (2, [item('minecraft:experience_bottle', 5, 12, 3), item('minecraft:ender_pearl', 3, 7, 2), item('minecraft:firework_rocket', 8, 20, 2),
             item('otherside:solid_soul', 2, 5, 2)]),
    ],
}


def jsons():
    for name, k in ISLES.items():
        save_json(os.path.join(DATA, 'dimension', name + '.json'), {
            'type': 'otherside:' + name,
            'generator': {'type': 'otherside:radiant_isle', 'isle': name,
                          'biome_source': {'type': 'minecraft:fixed', 'biome': 'otherside:' + name}},
        })
        save_json(os.path.join(DATA, 'dimension_type', name + '.json'), {
            'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False,
            'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.05, 'fixed_time': k['time'], 'logical_height': 256,
            'effects': 'minecraft:overworld', 'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 256,
            'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
        })
        save_json(os.path.join(DATA, 'worldgen', 'biome', name + '.json'), {
            'has_precipitation': False, 'temperature': k['temperature'], 'downfall': 0.4,
            'effects': {
                'sky_color': k['sky'], 'fog_color': k['fog'], 'water_color': k['water'], 'water_fog_color': k['deep'], 'grass_color': k['grass'],
                'foliage_color': k['leaves'],
                'particle': {'options': {'type': k['particle']}, 'probability': k['chance']},
                'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
            },
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': [],
        })
        save_json(os.path.join(DATA, 'loot_table', 'chests', name + '.json'), {
            'type': 'minecraft:chest', 'pools': [{'rolls': rolls, 'entries': entries} for rolls, entries in LOOT[name]]})


# What she says: stage -> lines, in Portuguese and English
LINES = {
    'no_atlas': [
        ('Ah... então alguém finalmente olhou atrás das pedras. Entre, não tenha medo.', 'Ah... so someone finally looked behind the rocks. Come in, do not be afraid.'),
        ('Eu sou a Mit. Sim, a mesma da fonte... só que com muitas viagens a mais.', 'I am Mit. Yes, the same one from the fountain... only many journeys later.'),
        ('Volte com o seu Atlas Estelar. Há folhas nele que você ainda não consegue ver.', 'Come back with your Star Atlas. There are leaves in it you cannot see yet.')],
    'offer': [
        ('Você me encontrou. Eu sabia que viria: eu me lembro deste dia.', 'You found me. I knew you would come: I remember this day.'),
        ('Eu sou a Mit. Não a menina da fonte: a mulher que ela vai ser um dia.', 'I am Mit. Not the girl by the fountain: the woman she will be one day.'),
        ('Esse livro que você carrega... fui eu que escrevi. E escondi metade das folhas.', 'That book you carry... I wrote it. And I hid half of its leaves.'),
        ('Me empreste o seu Atlas por um instante. Quero te mostrar uma coisa.', 'Lend me your Atlas for a moment. I want to show you something.')],
    'again': [('Outro Atlas? Tudo bem. A chave ainda lembra do caminho.', 'Another Atlas? All right. The key still remembers the way.')],
    'done': [
        ('Pronto. Este é o Atlas Radiante. Agora ele mostra o que eu tinha escondido.', 'There. This is the Radiant Atlas. Now it shows what I had hidden.'),
        ('Novos mundos se abriram: o Jardim de Cristal e o Observatório das Estrelas.', 'New worlds have opened: the Crystal Garden and the Star Observatory.'),
        ('Leia as folhas com calma. E não conte à menina da fonte que me viu, está bem?', 'Read the leaves slowly. And do not tell the girl by the fountain you saw me, all right?')],
    'chat': [
        ('Ainda ouço as estrelas. Elas só aprenderam a falar mais baixo.', 'I still hear the stars. They have only learned to speak more softly.'),
        ('Esta chave já foi pequena, sabia? Ela cresceu comigo.', 'This key was small once, did you know? It grew up with me.'),
        ('No Observatório há uma luneta enorme. Fui eu que errei a conta do tamanho.', 'There is an enormous telescope at the Observatory. I got the size wrong.'),
        ('Os cristais do Jardim cantam quando ninguém está olhando.', 'The crystals of the Garden sing when no one is looking.'),
        ('Se a menina da fonte perguntar, diga que este canto não existe.', 'If the girl by the fountain asks, say this corner does not exist.')],
}

# The leaves of the atlas: id -> title, body, Mit's note in the margin
LEAVES = {
    'guide': (
        ('Como ler este Atlas', 'How to read this Atlas'),
        ('Cada mundo que brilha na galáxia é um lugar para onde o Atlas leva você. Clique num deles para viajar. Os que têm cadeado pedem uma chave: ela quebra o selo para sempre. Nas ilhas o livro nunca sai do seu inventário, e quem cai volta de pé na mesma ilha.',
         'Each world shining in the galaxy is a place the Atlas can take you. Click one to travel. Those with a padlock ask for a key: it breaks the seal for good. On the islands the book never leaves your inventory, and whoever falls gets up again on the same island.'),
        ('Se você se perder, abra na primeira folha e respire. Sempre funciona.', 'If you get lost, open the first leaf and breathe. It always works.')),
    'overworld': (
        ('Overworld', 'Overworld'),
        ('O mundo de onde todos vêm. O Atlas guarda o ponto exato de onde você partiu e devolve você a ele, olhando para o mesmo lado. Se alguém construiu ali enquanto isso, você volta logo em cima.',
         'The world everyone comes from. The Atlas keeps the exact spot you left from and brings you back to it, looking the same way. If someone has built there meanwhile, you come back just above.'),
        ('Casa é o único mundo que não precisa de mapa.', 'Home is the only world that needs no map.')),
    'fountain_plaza': (
        ('Praça da Fonte', 'Fountain Plaza'),
        ('Uma ilha inteira dentro de um castelo: a praça e a fonte no meio, o grande lago a nordeste, a cidade de néon ao sul. Os vendedores trocam por moedas e esmeraldas, e é ali que a Mit entrega as chaves. Dizem que o velho poço guarda alguma coisa.',
         'A whole island inside a castle: the square and the fountain in the middle, the great lake to the north-east, the neon city to the south. The keepers trade there, and it is there that Mit hands over the keys. They say the old well holds something.'),
        ('Eu passava horas contando as moedas no fundo da fonte.', 'I used to spend hours counting the coins at the bottom of the fountain.')),
    'void_castle': (
        ('Castelo no Vazio', 'Void Castle'),
        ('Um castelo no alto de uma montanha, na beira de nada. Cavaleiros do Vazio andam pelas salas, e no meio há uma arena fechada: só a Chave do Vazio, guardada nos baús, abre a porta para The Silhouette.',
         'A castle on top of a mountain, at the edge of nothing. Void Knights walk its halls, and in the middle is a closed arena: only the Void Key, kept in the chests, opens the door to The Silhouette.'),
        ('Leve luz. E leve alguém, se tiver.', 'Take a light. And take someone, if you have someone.')),
    'sky_sanctuary': (
        ('Santuário Celeste', 'Sky Sanctuary'),
        ('Um palácio branco sobre as nuvens, com uma arena redonda no centro. O Little Angel desce quando alguém chega perto. A armadura dele aguenta quase tudo; as asas anunciam cada golpe.',
         'A white palace above the clouds, with a round arena in its middle. The Little Angel comes down when someone draws near. His armour takes almost anything; his wings give every blow away.'),
        ('Ele não é mau. Só esqueceu de quem estava cuidando.', 'He is not evil. He only forgot whom he was looking after.')),
    'colossus_isle': (
        ('Ilha do Colosso', 'Colossus Isle'),
        ('Uma ilha cinzenta onde caminha um colosso com outra ilha nas costas. Ele não ataca ninguém, mas não olha onde pisa. Por dentro tem um hotel de quatro andares, e uma das pernas tem apoios para subir.',
         'A grey island where a colossus walks with another island on its back. It attacks no one, but does not look where it steps. Inside is a four-floor hotel, and one of its legs has holds to climb.'),
        ('Peça o quarto com sacada. O balanço ajuda a dormir.', 'Ask for the room with a balcony. The swaying helps you sleep.')),
    'glued': (
        ('Folhas coladas', 'Leaves stuck together'),
        ('Metade do livro está presa: as folhas não se soltam, por mais que se puxe. Na margem, com uma letra parecida com a da Mit, só que mais firme, alguém escreveu: "onde a pedra dorme coberta de musgo, a oeste da fonte, há frutos que brilham. Passe por eles."',
         'Half of the book is stuck: the leaves will not come apart, however one pulls. In the margin, in a hand like Mit\'s but steadier, someone wrote: "where the stone sleeps under its moss, west of the fountain, there are berries that glow. Go through them."'),
        ('...eu não escrevi isto. Escrevi?', '...I did not write this. Did I?')),
    'hearthlands': (
        ('Terras do Lar', 'Hearthlands'),
        ('Um mundo inteiro, verde e calmo, com bosques de bétulas violeta e vilas que crescem sozinhas: os construtores erguem casa por casa, e os guardas cuidam da noite. O Atlas deixa você em campo aberto; as vilas ficam mais longe.',
         'A whole world, green and calm, with violet birch woods and villages that grow by themselves: the builders raise them house by house, and the guards watch the night. The Atlas leaves you on open land; the villages are farther out.'),
        ('Foi aqui que eu aprendi a parar.', 'This is where I learned to stop.')),
    'crystal_garden': (
        ('Jardim de Cristal', 'Crystal Garden'),
        ('Numa ilha onde é sempre fim de tarde, cristais do tamanho de torres saem do musgo, com luz por dentro. Cerejeiras crescem entre eles, e há pequenas ilhas soltas no ar em volta. Atrás do feixe do meio alguém deixou um baú.',
         'On an isle where it is always late afternoon, crystals the size of towers rise from the moss with light inside them. Cherry trees grow between them, and little isles float about. Behind the sheaf in the middle someone left a chest.'),
        ('Plantei o primeiro com sete anos. Exagerei na água.', 'I planted the first one when I was seven. I overdid the water.')),
    'star_observatory': (
        ('Observatório das Estrelas', 'Star Observatory'),
        ('Uma sala redonda de estantes, com a carta do céu no chão e uma cúpula de cobre aberta para uma luneta grande demais. É sempre noite, e nunca há nuvens. Lá fora, um planetário parado marca uma data que ainda não chegou.',
         'A round hall of shelves, with the chart of the sky on its floor and a copper dome open for a telescope far too big. It is always night, and never cloudy. Outside, a stopped orrery marks a day that has not come yet.'),
        ('Foi por esta luneta que eu vi você chegando.', 'It was through this telescope that I saw you coming.')),
    'guardians': (
        ('Os que guardam', 'Those who guard'),
        ('O Guardião das Dunas dorme sob a areia até ouvir o altar. O Agente B-75 nunca sai do laboratório. A Lâmina Ancestral ataca onde você vai estar, não onde está. O Bone Nightmare odeia ser cercado. O Guardião do Portal só acorda para quem carrega uma chave.',
         'The Dune Guardian sleeps under the sand until it hears the altar. Agent B-75 never leaves the laboratory. The Ancient Blade strikes where you will be, not where you are. The Bone Nightmare hates being surrounded. The Portal Guardian only wakes for one who carries a key.'),
        ('Todos eles tinham um motivo. Vale a pena perguntar qual.', 'They all had a reason. It is worth asking which.')),
    'secrets': (
        ('O que quase ninguém vê', 'What hardly anyone sees'),
        ('O chão do coreto, no lago, tem uma fechadura; a chave dela está dentro do velho poço, a sudoeste da fonte. Uma perna do colosso pode ser escalada. E as almas que você junta continuam com você, mesmo em outro mundo.',
         'The floor of the lake pavilion has a lock in it; its key is inside the old well, south-west of the fountain. One of the colossus\'s legs can be climbed. And the souls you gather stay with you, even in another world.'),
        ('Eu contei só três. Há mais.', 'I only told you three. There are more.')),
    'letter': (
        ('Para quem chegou até aqui', 'To whoever came this far'),
        ('Escrevi este livro para não esquecer os lugares. Depois entendi que os lugares é que não se esquecem da gente. Se um dia você cansar de viajar, deixe o Atlas com alguém que ainda tenha medo do escuro. Foi assim que ele chegou até mim.',
         'I wrote this book so as not to forget the places. Later I understood that it is the places that do not forget us. If one day you tire of travelling, leave the Atlas with someone who is still afraid of the dark. That is how it came to me.'),
        ('Com carinho, Mit. A de agora e a de antes.', 'With love, Mit. The one of now and the one of before.')),
}

WORDS = {
    'entity.otherside.mit_older': ('Mit', 'Mit'),
    'item.otherside.radiant_atlas': ('Atlas Radiante', 'Radiant Atlas'),
    'item.otherside.radiant_atlas.desc': ('O Atlas Estelar melhorado pela Mit mais velha: abre também as Terras do Lar, o Jardim de Cristal e o Observatório das Estrelas, e mostra as folhas escondidas',
                                          'The Star Atlas improved by the older Mit: it also opens the Hearthlands, the Crystal Garden and the Star Observatory, and shows the hidden leaves'),
    'item.otherside.radiant_atlas.desc2': ('Nas ilhas ele não sai do seu inventário', 'On the islands it does not leave your inventory'),
    'item.otherside.star_atlas.desc': ('Use para abrir a galáxia, viajar entre os mundos e ler as folhas do livro', 'Use to open the galaxy, travel between the worlds and read the leaves of the book'),
    'atlas.otherside.leaves': ('Ler as folhas', 'Read the leaves'),
    'atlas.otherside.leaves.back': ('Voltar à galáxia', 'Back to the galaxy'),
    'atlas.otherside.leaves.hint': ('Clique nos cantos ou use ← e → para virar a folha', 'Click the corners or use ← and → to turn the leaf'),
    'atlas.otherside.leaves.map': ('Folha %s de %s', 'Leaf %s of %s'),
    'atlas.otherside.unknown': ('???', '???'),
    'atlas.otherside.unknown.desc': ('Uma folha colada: o Atlas Estelar não mostra este mundo', 'A leaf stuck shut: the Star Atlas does not show this world'),
    'atlas.otherside.unknown.hint': ('Alguém na ilha da fonte sabe abrir', 'Someone on the fountain\'s island knows how to open it'),
    'cutscene.otherside.atlas_rite.skip': ('Espaço para pular', 'Space to skip'),
    'cutscene.otherside.atlas_rite.name': ('Atlas Radiante', 'Radiant Atlas'),
    'cutscene.otherside.atlas_rite.under': ('As folhas escondidas se abriram', 'The hidden leaves have opened'),
    'atlas.otherside.place.hearthlands': ('Terras do Lar', 'Hearthlands'),
    'atlas.otherside.place.hearthlands.desc': ('Um mundo verde de vilas que crescem e bosques de bétulas violeta', 'A green world of growing villages and violet birch woods'),
    'atlas.otherside.place.crystal_garden': ('Jardim de Cristal', 'Crystal Garden'),
    'atlas.otherside.place.crystal_garden.desc': ('Uma ilha de fim de tarde com cristais do tamanho de torres', 'An isle of late afternoon with crystals the size of towers'),
    'atlas.otherside.place.star_observatory': ('Observatório das Estrelas', 'Star Observatory'),
    'atlas.otherside.place.star_observatory.desc': ('Uma ilha sempre à noite com uma luneta gigante sob uma cúpula de cobre', 'An isle of endless night with a giant telescope under a copper dome'),
    'intro.otherside.crystal_garden': ('Onde a luz cria raízes', 'Where light takes root'),
    'intro.otherside.star_observatory': ('Onde a noite é lida como um livro', 'Where the night is read like a book'),
    'loading.otherside.tip.crystal_garden.0': ('Aqui é sempre fim de tarde. Nenhum monstro nasce na ilha.', 'It is always late afternoon here. No monster spawns on the isle.'),
    'loading.otherside.tip.crystal_garden.1': ('Dê a volta no feixe de cristais do meio: há um baú atrás dele.', 'Walk round the sheaf of crystals in the middle: there is a chest behind it.'),
    'loading.otherside.tip.crystal_garden.2': ('As ilhas soltas no ar também têm cristais. Leve blocos ou asas.', 'The little isles in the air have crystals too. Bring blocks or wings.'),
    'loading.otherside.tip.star_observatory.0': ('A noite daqui não acaba. Leve uma luneta e olhe para cima.', 'The night here does not end. Bring a spyglass and look up.'),
    'loading.otherside.tip.star_observatory.1': ('O baú do Observatório fica no fundo da sala, atrás da luneta.', 'The Observatory\'s chest is at the back of the hall, behind the telescope.'),
    'loading.otherside.tip.star_observatory.2': ('O planetário a oeste parou há muito tempo. Ninguém sabe em que dia.', 'The orrery to the west stopped long ago. No one knows on which day.'),
}


def lang():
    for i, code in enumerate(('pt_br', 'en_us')):
        path = os.path.join(ASSETS, 'lang', code + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update({k: v[i] for k, v in WORDS.items()})
        for stage, lines in LINES.items():
            data.update({'dialogue.otherside.mit_older.%s.%d' % (stage, n): line[i] for n, line in enumerate(lines)})
        for leaf, parts in LEAVES.items():
            data.update({'atlas.otherside.leaf.%s.%s' % (leaf, part): text[i] for part, text in zip(('title', 'body', 'note'), parts)})
        save_json(path, data)


if __name__ == '__main__':
    jsons()
    lang()
