"""1.106.0: the flesh bunker's place in the world, its chests, and what those who worked there wrote (worldgen/bunker/Reports).

    python tools/bunker_1106_texts.py            (from the root of the repository)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import flora_1101_assets as flora  # noqa: E402
from flora_1101_assets import D, write  # noqa: E402

REPORTS = {
    'security': [
        ('DIA 12\nO rato da cela do meio bateu no vidro a noite toda.\n\nDIA 13\nAlguém deixou o cartão encostado no leitor.',
         'DAY 12\nThe rat in the middle cell beat on the glass all night.\n\nDAY 13\nSomeone left the card against the reader.'),
        ('DIA 14\nA cela do meio está vazia. Há sangue até a escada.\n\nDIA 15\nO tanque da câmara fria rachou por dentro. Três peixes soltos.',
         'DAY 14\nThe middle cell is empty. There is blood as far as the stair.\n\nDAY 15\nThe tank in the cold store cracked from within. Three fish loose.'),
        ('DIA 16\nEvacuamos o primeiro andar. Deixei um cartão no baú daqui.\n\nLá de baixo ninguém subiu.',
         'DAY 16\nWe cleared the first floor. I left a card in the chest here.\n\nNobody came up from below.')],
    'fish': [
        ('PROJETO CARNE VIVA\nRelatório FF-01\n\nEspécime: Flesh Fish\nOrigem: carcaças de porco.\n\nAtaca tudo que vive, menos os seus.',
         'PROJECT LIVING FLESH\nReport FF-01\n\nSpecimen: Flesh Fish\nOrigin: pig carcasses.\n\nAttacks all that lives but its own.'),
        ('CRESCIMENTO\n\nA cada presa fica maior e mais forte, até a terceira.\n\nVida: 16 > 34\nDano: 4 > 8,5',
         'GROWTH\n\nWith each prey it grows larger and stronger, up to the third.\n\nHealth: 16 > 34\nDamage: 4 > 8.5'),
        ('Depois da terceira o crescimento para. O que come a mais fica guardado em algum lugar.\n\nVer FF-02, na biblioteca.',
         'After the third it stops growing. What it eats beyond that is kept somewhere.\n\nSee FF-02, in the library.')],
    'division': [
        ('RELATÓRIO FF-02\nDivisão\n\nNa quarta presa o espécime solta a carne guardada.\n\nTestes: 10\nDuplicações: 7\nAnomalias: 3 (ver FR-01)',
         'REPORT FF-02\nDivision\n\nAt the fourth prey the specimen lets go of the flesh it kept.\n\nTrials: 10\nDoublings: 7\nAnomalies: 3 (see FR-01)'),
        ('Um peixe novo se separa do corpo e já nasce caçando o mesmo alvo.\n\nA conta recomeça: mais quatro presas, outra divisão.',
         'A new fish parts from the body and is born hunting the same prey.\n\nThe count starts over: four more, another division.'),
        ('AVISO\n\nCom mais de doze por perto a divisão não acontece. Manter grupos pequenos nas celas.',
         'WARNING\n\nWith more than twelve about, it does not divide. Keep them in small groups.')],
    'rat': [
        ('RELATÓRIO FR-01\nMutação\n\nEm 3 de 10 testes a quarta presa não gerou divisão. O peixe parou, tremeu por dois segundos e se rompeu.',
         'REPORT FR-01\nMutation\n\nIn 3 of 10 trials the fourth prey brought no division. The fish stopped, shook for two seconds and tore open.'),
        ('De dentro saiu outro bicho. Chamamos de FLESH RAT.\n\nVida: 50\nDano: 9\nSalta sobre a presa.',
         'Another beast came out of it. We call it the FLESH RAT.\n\nHealth: 50\nDamage: 9\nLeaps on its prey.'),
        ('Ratos e peixes não se atacam.\n\nVidro reforçado, um rato por cela. Não alimentar.',
         'Rats and fish do not fight each other.\n\nStrong glass, one rat to a cell. Do not feed.')],
    'protocol': [
        ('CONTENÇÃO\n\n1. Encoste o CARTÃO DE ACESSO no leitor ao lado da porta da cela.\n2. Luz verde: aberta.\n3. De novo: trancada.',
         'CONTAINMENT\n\n1. Hold the KEYCARD to the reader by the cell door.\n2. Green light: open.\n3. Again: locked.'),
        ('4. Nunca abra uma cela sem armadura.\n5. Não alimente os espécimes.\n6. Ninguém entra sozinho na sala do Tanque 0.',
         '4. Never open a cell without armour.\n5. Do not feed the specimens.\n6. Nobody goes alone into the hall of Tank 0.')],
    'brute': [
        ('RELATÓRIO FB-01\n\nUm rato comeu dez presas em três dias.\n\nNo quarto ficou de pé.',
         'REPORT FB-01\n\nOne rat ate ten prey in three days.\n\nOn the fourth day it stood up.'),
        ('BRUTO DE CARNE\n\nTrês metros. Duas garras e um salto de quinze passos.\n\nAnda como gente. Olha como gente.',
         'FLESH BRUTE\n\nThree metres tall. Two claws and a leap of fifteen paces.\n\nIt walks as we do. It looks as we do.'),
        ('Temos três no último andar.\n\nA direção quer saber o que vem depois do Bruto. Separei um rato. Ver Tanque 0.',
         'We have three on the last floor.\n\nThe board wants to know what comes after the Brute. I set a rat aside. See Tank 0.')],
    'surgery': [
        ('AUTÓPSIA 9\n\nNão há coração. A carne toda bate.\n\nCortado ao meio, o espécime continuou a morder pelos dois lados.',
         'AUTOPSY 9\n\nThere is no heart. The flesh itself beats, all of it.\n\nCut in half, the specimen went on biting from both ends.'),
        ('Queimar tudo o que sobra. Tudo.\n\nO que foi para o lixo na semana passada voltou pela tubulação.',
         'Burn what is left. All of it.\n\nWhat went out with the refuse last week came back up the pipes.')],
    'tank': [
        ('TANQUE 0\n\nUm rato, água e três vacas.\n\nEle nada em volta delas e não toca em nenhuma. Nunca vi um deles esperar.',
         'TANK 0\n\nOne rat, water and three cows.\n\nIt swims around them and touches none. I have never seen one of them wait.'),
        ('DIA 20\nAinda espera.\n\nDIA 31\nAinda espera. Ele só olha para a porta.',
         'DAY 20\nStill waiting.\n\nDAY 31\nStill waiting. All it does is watch the door.'),
        ('Entendi hoje. As vacas não são a comida dele. São o que ele guarda para quando alguém entrar.',
         'I understood today. The cows are not its food. They are what it keeps for when someone comes in.'),
        ('Se você lê isto, não passe do portão.\n\nSe passar: sangue de longe, tentáculos de perto. Não fique na frente da boca.',
         'If you read this, do not go past the gate.\n\nIf you do: blood from afar, tentacles up close. Do not stand before its mouth.')],
}


def item(name, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': name, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


def sure(*items):
    return [{'rolls': 1, 'entries': [i]} for i in items]


def main():
    gen = os.path.join(D, 'worldgen')
    write(os.path.join(gen, 'structure', 'flesh_lab.json'), {'type': 'otherside:flesh_bunker', 'biomes': '#otherside:has_structure/flesh_lab', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': 'none'})
    chests = os.path.join(D, 'loot_table', 'chests')
    path = os.path.join(chests, 'flesh_lab.json')
    table = json.load(open(path, encoding='utf-8'))
    first = table['pools'][0]['entries']
    first[:] = [e for e in first if e['name'] not in ('otherside:lab_keycard', 'otherside:hollow_earth_sheet', 'otherside:scrap')]
    first += [item('otherside:lab_keycard', 6), item('otherside:hollow_earth_sheet', 4), item('otherside:scrap', 8, 1, 4)]
    write(path, table)
    common = [item('minecraft:iron_ingot', 12, 2, 7), item('minecraft:redstone', 10, 3, 9), item('minecraft:experience_bottle', 8, 1, 4), item('otherside:scrap', 10, 2, 6), item('minecraft:paper', 8, 2, 6)]

    def pool(lo, hi, entries):
        return {'rolls': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}, 'entries': entries}
    write(os.path.join(chests, 'flesh_lab_office.json'), {'type': 'minecraft:chest', 'pools': sure(item('otherside:lab_keycard', 1, 1, 2)) + [pool(3, 5, common + [item('minecraft:bread', 10, 1, 4), item('minecraft:arrow', 10, 6, 16)])]})
    write(os.path.join(chests, 'flesh_lab_library.json'), {'type': 'minecraft:chest', 'pools': sure(item('otherside:hollow_earth_sheet', 1)) + [
        pool(2, 4, [item('minecraft:book', 12, 1, 4), item('minecraft:paper', 10, 2, 8), item('minecraft:map', 5), item('minecraft:compass', 6), item('minecraft:experience_bottle', 10, 2, 6)])]})
    write(os.path.join(chests, 'flesh_lab_armoury.json'), {'type': 'minecraft:chest', 'pools': sure(item('minecraft:golden_apple', 1, 1, 3)) + [
        pool(4, 7, [item('minecraft:diamond', 6, 1, 3), item('minecraft:iron_ingot', 12, 4, 10), item('minecraft:cooked_beef', 12, 4, 10), item('minecraft:arrow', 12, 12, 32), item('minecraft:milk_bucket', 5), item('minecraft:shield', 4),
                    item('minecraft:diamond_chestplate', 1), item('minecraft:crossbow', 4), item('minecraft:experience_bottle', 8, 3, 8), item('otherside:lab_keycard', 6)])]})
    flora.TEXTS = {f'report.otherside.{k}.{i + 1}': page for k, pages in REPORTS.items() for i, page in enumerate(pages)}
    flora.TEXTS['creative.otherside.section.bunker'] = ('Bunker de Carne', 'Flesh Bunker')
    flora.TEXTS['mission.otherside.flesh_amalgam.place'] = ('Num bunker de carne, debaixo de uma guarita de concreto em terras planas (planícies, florestas, taigas, savanas).', 'In a flesh bunker, under a concrete guard house on level land (plains, forests, taigas, savannas).')
    flora.TEXTS['mission.otherside.flesh_amalgam.hint'] = ('Ele espera num tanque, no terceiro andar. Leve comida e um arco.', 'It waits in a tank, on the third floor. Bring food and a bow.')
    flora.texts()
    print('done')


if __name__ == '__main__':
    main()
