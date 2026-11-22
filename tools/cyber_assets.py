# 1.42.0: the cyber-human (the Surgery Table and the five implants) and the reincarnation: textures, models, recipes,
# loot, tags and texts. Run from the repo root.
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image  # noqa: E402
from race_holo_assets import ASSETS, RES, save_json, save_png, hexc  # noqa: E402

DATA = os.path.join(RES, 'data/otherside')


def noise(x, y, seed=0):
    n = math.sin(x * 12.9898 + y * 78.233 + seed * 37.719) * 43758.5453
    return n - math.floor(n)


def steel(base='#5A636E', light='#7C8794', dark='#3A414A', seed=0):
    img = Image.new('RGBA', (16, 16))
    b, l, d = hexc(base), hexc(light), hexc(dark)
    for y in range(16):
        for x in range(16):
            n = noise(x, y, seed)
            c = l if n > 0.85 else d if n < 0.12 else b
            img.putpixel((x, y), c)
    return img


def table_textures():
    # the top: a steel rim around a dark teal pad, stitched, with a cyan light strip at the head
    top = steel(seed=1)
    for y in range(2, 14):
        for x in range(2, 14):
            n = noise(x, y, 5)
            c = hexc('#1E4A50') if n > 0.2 else hexc('#183C42')
            if x in (2, 13) or y in (2, 13):
                c = hexc('#2C6068')
            top.putpixel((x, y), c)
    for y in range(3, 13, 2):
        top.putpixel((7, y), hexc('#3A7A84'))
        top.putpixel((8, y), hexc('#3A7A84'))
    for x in range(3, 13):
        top.putpixel((x, 1), hexc('#3AD8FF'))
    save_png(top, 'block/surgery_table_top.png')
    side = steel(seed=2)
    for x in range(16):
        side.putpixel((x, 0), hexc('#8C97A4'))
        side.putpixel((x, 15), hexc('#2A3038'))
    for x in (1, 14):
        side.putpixel((x, 3), hexc('#A8B4C0'))
        side.putpixel((x, 12), hexc('#A8B4C0'))
    for x in range(3, 13):
        side.putpixel((x, 8), hexc('#3AD8FF'))
        side.putpixel((x, 9), hexc('#1A6070'))
    save_png(side, 'block/surgery_table_side.png')
    leg = steel('#4A525C', '#6A7480', '#30363E', seed=3)
    save_png(leg, 'block/surgery_table_leg.png')
    arm = steel('#4C545E', '#78828E', '#2E343C', seed=4)
    for y in range(16):
        for x in range(16):
            if (x + y) % 6 < 3 and y < 3:
                arm.putpixel((x, y), hexc('#E8C23A'))
            elif y < 3:
                arm.putpixel((x, y), hexc('#202428'))
    save_png(arm, 'block/surgery_arm.png')
    glow = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 7.5
            if d < 1.0:
                glow.putpixel((x, y), (255, 255, 255, int(255 * (1.0 - d * d))))
    save_png(glow, 'block/surgery_glow.png')


def table_models():
    tex = {'top': 'otherside:block/surgery_table_top', 'side': 'otherside:block/surgery_table_side',
           'leg': 'otherside:block/surgery_table_leg', 'particle': 'otherside:block/surgery_table_side'}

    def cube(f, t, faces):
        return {'from': f, 'to': t, 'faces': faces}

    def all_faces(texture, uv=None):
        out = {}
        for k in ('north', 'south', 'east', 'west', 'up', 'down'):
            out[k] = {'texture': texture}
            if uv:
                out[k]['uv'] = uv
        return out
    elements = [
        cube([0, 10, 0], [16, 13, 16], {
            'north': {'texture': '#side', 'uv': [0, 6, 16, 9]}, 'south': {'texture': '#side', 'uv': [0, 6, 16, 9]},
            'east': {'texture': '#side', 'uv': [0, 6, 16, 9]}, 'west': {'texture': '#side', 'uv': [0, 6, 16, 9]},
            'up': {'texture': '#top'}, 'down': {'texture': '#leg'}}),
        # the headrest at the north end
        cube([4, 13, 1], [12, 14, 4], all_faces('#top', [4, 2, 12, 5])),
    ]
    # legs 2x4 on the edges: a square leg's inner corner sits on the block's diagonal and the plant-sway shader bends it
    for x0, z0 in ((0, 0), (14, 0), (0, 12), (14, 12)):
        elements.append(cube([x0, 0, z0], [x0 + 2, 10, z0 + 4], all_faces('#leg')))
    elements.append(cube([2, 3, 2], [14, 4, 14], {
        'north': {'texture': '#leg'}, 'south': {'texture': '#leg'}, 'east': {'texture': '#leg'}, 'west': {'texture': '#leg'},
        'up': {'texture': '#leg'}, 'down': {'texture': '#leg'}}))
    save_json(os.path.join(ASSETS, 'models/block/surgery_table.json'),
              {'parent': 'minecraft:block/block', 'textures': tex, 'elements': elements})
    save_json(os.path.join(ASSETS, 'blockstates/surgery_table.json'), {'variants': {
        'facing=north': {'model': 'otherside:block/surgery_table'},
        'facing=east': {'model': 'otherside:block/surgery_table', 'y': 90},
        'facing=south': {'model': 'otherside:block/surgery_table', 'y': 180},
        'facing=west': {'model': 'otherside:block/surgery_table', 'y': 270}}})
    save_json(os.path.join(ASSETS, 'models/item/surgery_table.json'), {'parent': 'otherside:block/surgery_table'})


def implant_icons():
    def blank():
        return Image.new('RGBA', (16, 16), (0, 0, 0, 0))

    # Cyber Optics: two yellow lenses on a chrome bridge
    img = blank()
    for cx in (4, 11):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - 8)
                if d < 3.2:
                    img.putpixel((x, y), hexc('#FFE83A') if d < 1.8 else hexc('#C8A020'))
                elif d < 4.0:
                    img.putpixel((x, y), hexc('#8C97A4'))
    for x in range(7, 9):
        img.putpixel((x, 7), hexc('#B8C4D0'))
        img.putpixel((x, 8), hexc('#5A636E'))
    for x in (0, 15):
        img.putpixel((x, 8), hexc('#5A636E'))
    img.putpixel((3, 7), hexc('#FFFFFF'))
    img.putpixel((10, 7), hexc('#FFFFFF'))
    save_png(img, 'item/cyber_optics.png')

    # Neural Accelerator: a segmented spine plate with green nodes
    img = blank()
    for i, y in enumerate(range(1, 15, 3)):
        for x in range(5, 11):
            for dy in range(2):
                img.putpixel((x, y + dy), hexc('#3A414A') if x in (5, 10) else hexc('#5A636E'))
        img.putpixel((7, y), hexc('#40FF90'))
        img.putpixel((8, y), hexc('#40FF90'))
        img.putpixel((7, y + 1), hexc('#20A060'))
        img.putpixel((8, y + 1), hexc('#20A060'))
        for x in (3, 4, 11, 12):
            img.putpixel((x, y + 1), hexc('#8C97A4'))
    for y in range(1, 15):
        if img.getpixel((7, y))[3] == 0:
            img.putpixel((7, y), hexc('#2A3038'))
            img.putpixel((8, y), hexc('#2A3038'))
    save_png(img, 'item/neural_accelerator.png')

    # Hydraulic Arms: a mechanical forearm with a piston and a cyan line
    img = blank()
    for y in range(2, 14):
        for x in range(4, 12):
            if 5 <= x <= 10:
                img.putpixel((x, y), hexc('#6A7480') if x < 8 else hexc('#4A525C'))
    for y in range(3, 12):
        img.putpixel((9, y), hexc('#B8C4D0'))
    for y in range(2, 14):
        img.putpixel((6, y), hexc('#3AD8FF'))
    for x in range(3, 13):
        img.putpixel((x, 13), hexc('#8C97A4'))
        img.putpixel((x, 14), hexc('#5A636E'))
    for x in (4, 6, 8, 10):
        img.putpixel((x, 1), hexc('#8C97A4'))
        img.putpixel((x + 1, 0), hexc('#6A7480'))
    save_png(img, 'item/hydraulic_arms.png')

    # Subdermal Plating: a small grid of blue-grey plates
    img = blank()
    for py in range(3):
        for px in range(3):
            x0, y0 = 1 + px * 5, 1 + py * 5
            for y in range(y0, y0 + 4):
                for x in range(x0, x0 + 4):
                    edge = x in (x0, x0 + 3) or y in (y0, y0 + 3)
                    img.putpixel((x, y), hexc('#3AD8FF') if edge and (px + py) % 2 == 0 else hexc('#7A8A9C') if edge else hexc('#5A6878'))
    save_png(img, 'item/subdermal_plating.png')

    # Reinforced Tendons: twisted cables with gold ends
    img = blank()
    for t in range(0, 26):
        y = 1 + t * 0.5
        for k, color in ((0, '#C83A4A'), (math.pi, '#E8E0D0')):
            x = 7.5 + math.sin(t * 0.7 + k) * 2.5
            img.putpixel((int(round(x)), int(y)), hexc(color))
    for x in range(4, 12):
        img.putpixel((x, 0), hexc('#FFD23A'))
        img.putpixel((x, 15), hexc('#FFD23A'))
        img.putpixel((x, 1), hexc('#C8A020'))
        img.putpixel((x, 14), hexc('#C8A020'))
    save_png(img, 'item/reinforced_tendons.png')

    for name in ('cyber_optics', 'neural_accelerator', 'hydraulic_arms', 'subdermal_plating', 'reinforced_tendons'):
        save_json(os.path.join(ASSETS, 'models/item/%s.json' % name),
                  {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/' + name}})


def shaped(name, pattern, key, category='misc'):
    save_json(os.path.join(DATA, 'recipe/%s.json' % name), {
        'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
        'key': {k: {'item': v} for k, v in key.items()}, 'result': {'count': 1, 'id': 'otherside:' + name}})


def data():
    shaped('surgery_table', ['PRP', 'III', 'I I'],
           {'P': 'minecraft:piston', 'R': 'minecraft:redstone_block', 'I': 'minecraft:iron_ingot'}, 'redstone')
    shaped('cyber_optics', ['IRI', 'GEG'],
           {'I': 'minecraft:iron_ingot', 'R': 'minecraft:redstone', 'G': 'minecraft:glass_pane', 'E': 'minecraft:ender_eye'})
    shaped('neural_accelerator', ['SCS', 'RDR', 'SCS'],
           {'S': 'otherside:soul', 'C': 'minecraft:comparator', 'R': 'minecraft:redstone_block', 'D': 'minecraft:diamond'})
    shaped('hydraulic_arms', ['P P', 'IRI', 'I I'],
           {'P': 'minecraft:piston', 'I': 'minecraft:iron_ingot', 'R': 'minecraft:redstone'})
    shaped('subdermal_plating', ['ICI', 'CLC', 'ICI'],
           {'I': 'minecraft:iron_ingot', 'C': 'minecraft:copper_ingot', 'L': 'minecraft:leather'})
    shaped('reinforced_tendons', ['SCS', 'SRS', 'SCS'],
           {'S': 'minecraft:string', 'C': 'minecraft:chain', 'R': 'minecraft:slime_ball'})
    save_json(os.path.join(DATA, 'loot_table/blocks/surgery_table.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
                                              'entries': [{'type': 'minecraft:item', 'name': 'otherside:surgery_table'}],
                                              'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    tag = os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json')
    t = json.load(open(tag, encoding='utf-8'))
    if 'otherside:surgery_table' not in t['values']:
        t['values'].append('otherside:surgery_table')
    save_json(tag, t)


TEXTS = {
    'block.otherside.surgery_table': ('Mesa de Cirurgia Mecânica', 'Mechanical Surgery Table'),
    'item.otherside.cyber_optics': ('Ótica Cibernética', 'Cyber Optics'),
    'item.otherside.neural_accelerator': ('Acelerador Neural', 'Neural Accelerator'),
    'item.otherside.hydraulic_arms': ('Braços Hidráulicos', 'Hydraulic Arms'),
    'item.otherside.subdermal_plating': ('Placas Subdérmicas', 'Subdermal Plating'),
    'item.otherside.reinforced_tendons': ('Tendões Reforçados', 'Reinforced Tendons'),
    'race.otherside.human_text': ('Beba o Sangue de Vampiro (uma taça de sangue) para se tornar um vampiro: mais força e mais resistência na hora e, com Sangue, os dons abaixo, como virar morcego. Ou instale um implante numa Mesa de Cirurgia Mecânica para se tornar um Ciber-humano.',
                                  'Drink the Vampire Blood (a goblet of blood) to become a vampire: more strength and toughness at once and, with Blood, the gifts below, such as turning into a bat. Or install an implant at a Mechanical Surgery Table to become a Cyber-human.'),
    'race.otherside.race.cyber': ('Ciber-humano', 'Cyber-human'),
    'race.otherside.cyber_rejects_blood': ('O metal dos seus implantes rejeita o sangue de vampiro.', "Your implants' metal rejects the vampire blood."),
    'key.otherside.bat_form': ('Poder da raça (morcego / acelerador)', 'Race power (bat / accelerator)'),
    'cyber.otherside.surgery': ('MESA DE CIRURGIA // SCAN NEURAL', 'SURGERY TABLE // NEURAL SCAN'),
    'cyber.otherside.phase.zoom': ('APROXIMANDO', 'ZOOMING IN'),
    'cyber.otherside.phase.scan': ('ESCANEANDO', 'SCANNING'),
    'cyber.otherside.phase.ready': ('PRONTO', 'READY'),
    'cyber.otherside.part.eyes': ('Olhos', 'Eyes'),
    'cyber.otherside.part.nerves': ('Sistema nervoso', 'Nervous system'),
    'cyber.otherside.part.arms': ('Braços', 'Arms'),
    'cyber.otherside.part.torso': ('Tronco', 'Torso'),
    'cyber.otherside.part.legs': ('Pernas', 'Legs'),
    'cyber.otherside.empty': ('Vazio', 'Empty'),
    'cyber.otherside.implant.cyber_optics.desc': ('Enxerga no escuro e mostra o nome, a vida e a distância da criatura que você olha (até 32 blocos).',
                                                  'Sees in the dark and shows the name, health and distance of the creature you look at (up to 32 blocks).'),
    'cyber.otherside.implant.neural_accelerator.desc': ('Tecla B: por 6 s o mundo em volta fica em câmera lenta (criaturas e flechas quase param) e você fica mais rápido, deixando rastros coloridos. Espera de 30 s.',
                                                        'B key: for 6 s the world around slows down (creatures and arrows nearly stop) and you get faster, leaving coloured trails. 30 s wait.'),
    'cyber.otherside.implant.hydraulic_arms.desc': ('+3 de dano nos golpes e minera 30% mais rápido.', '+3 damage on blows and mines 30% faster.'),
    'cyber.otherside.implant.subdermal_plating.desc': ('+5 de armadura e +2 de resistência, sempre, por baixo da pele.', '+5 armor and +2 toughness, always, under the skin.'),
    'cyber.otherside.implant.reinforced_tendons.desc': ('Pula mais alto e aguenta quedas de 5 blocos a mais sem dano.', 'Jumps higher and takes falls 5 blocks longer without damage.'),
    'cyber.otherside.needs_table': ('Instale numa Mesa de Cirurgia Mecânica', 'Install at a Mechanical Surgery Table'),
    'cyber.otherside.vampire_rejects': ('Seu sangue de vampiro rejeita os implantes.', 'Your vampire blood rejects the implants.'),
    'cyber.otherside.already': ('Esse implante já está instalado.', 'That implant is already installed.'),
    'cyber.otherside.became': ('%s instalado. Você agora é um Ciber-humano!', '%s installed. You are now a Cyber-human!'),
    'cyber.otherside.installed': ('%s instalado.', '%s installed.'),
    'cyber.otherside.human_again': ('Sem implantes, você voltou a ser humano.', 'Without implants, you are human again.'),
    'cyber.otherside.accel_wait': ('O Acelerador Neural recarrega: %s s', 'The Neural Accelerator recharges: %s s'),
    'cyber.otherside.hud_wait': ('Acelerador: %s s', 'Accelerator: %s s'),
    'cyber.otherside.pick_part': ('Escolha uma parte do corpo: clique numa etiqueta ou no próprio corpo.', 'Pick a part of the body: click a label or the body itself.'),
    'cyber.otherside.surgery_hint': ('Cada parte recebe um implante. O primeiro implante faz de você um Ciber-humano; tirar o último faz você voltar a ser humano. Os implantes tirados voltam para o inventário.',
                                     'Each part takes one implant. The first implant makes you a Cyber-human; taking the last out makes you human again. Implants taken out go back to the inventory.'),
    'cyber.otherside.installed_here': ('Instalado', 'Installed'),
    'cyber.otherside.not_installed': ('Não instalado (Mesa de Cirurgia)', 'Not installed (Surgery Table)'),
    'cyber.otherside.remove': ('Remover implante', 'Remove implant'),
    'cyber.otherside.install': ('Instalar', 'Install'),
    'cyber.otherside.in_inventory': ('No inventário:', 'In the inventory:'),
    'cyber.otherside.none_in_inventory': ('Nenhum implante para esta parte no inventário. Faça um na bancada de trabalho.',
                                          'No implant for this part in the inventory. Make one at the crafting table.'),
    'cyber.otherside.operating': ('INSTALANDO... %s%%', 'INSTALLING... %s%%'),
    'cyber.otherside.count': ('Implantes: %s/%s', 'Implants: %s/%s'),
    'cyber.otherside.keys': ('%s: Acelerador Neural', '%s: Neural Accelerator'),
    'cyber.otherside.implants': ('Implantes', 'Implants'),
    'cyber.otherside.accel_running': ('Acelerando!', 'Accelerating!'),
    'cyber.otherside.accel_ready': ('Pronto (%s)', 'Ready (%s)'),
    # reincarnation
    'screen.otherside.magic.tab.reincarnation': ('Reencarnação', 'Reincarnation'),
    'commands.otherside.reincarnation.points': ('Pontos de reencarnação de %s: %s', "%s's reincarnation points: %s"),
    'reincarnation.otherside.title': ('Reencarnação', 'Reincarnation'),
    'reincarnation.otherside.points': ('Pontos de reencarnação: %s', 'Reincarnation points: %s'),
    'reincarnation.otherside.next_point': ('Monstros derrotados para o próximo ponto: %s/%s', 'Monsters defeated towards the next point: %s/%s'),
    'reincarnation.otherside.earn': ('Cada chefe derrotado pela primeira vez neste mundo dá %s pontos; cada %s monstros, 1 ponto.',
                                     'Each boss defeated the first time in this world gives %s points; every %s monsters, 1 point.'),
    'reincarnation.otherside.boss_points': ('+%s pontos de reencarnação', '+%s reincarnation points'),
    'reincarnation.otherside.kill_point': ('+1 ponto de reencarnação', '+1 reincarnation point'),
    'reincarnation.otherside.seal_title': ('Selar na alma (leva para o próximo mundo)', 'Seal in the soul (carried to the next world)'),
    'reincarnation.otherside.items_title': ('Itens especiais selados: %s/%s', 'Special items sealed: %s/%s'),
    'reincarnation.otherside.no_items': ('Nenhum item especial no inventário (Grimório, Espada Ancestral, Colar de Gema de Druída, Mochila de Tentáculos, Escudo do Guardião, Mochila com Bateria, Fada, Asas de Morcego, Pena Celestial, Gancho, Óculos Etéreos ou Processador da Saf).',
                                         'No special item in the inventory (Grimoire, Ancient Sword, Druid Gem Necklace, Tentacle Pack, Guardian Shield, Battery Pack, Fairy, Bat Wings, Celestial Feather, Grappling Hook, Ethereal Goggles or Saf\'s Processor).'),
    'reincarnation.otherside.seal': ('Selar (%s pts)', 'Seal (%s pts)'),
    'reincarnation.otherside.seal_again': ('Selado - selar de novo (%s pts)', 'Sealed - seal again (%s pts)'),
    'reincarnation.otherside.sealed': ('Selado na sua alma.', 'Sealed in your soul.'),
    'reincarnation.otherside.items_full': ('A alma já guarda %s itens.', 'The soul already holds %s items.'),
    'reincarnation.otherside.awaken_first': ('Desperte primeiro as memórias da outra vida.', 'Awaken the memories of the other life first.'),
    'reincarnation.otherside.awaken_title': ('Memórias de outra vida', 'Memories of another life'),
    'reincarnation.otherside.awaken_text': ('Sua alma guarda o que você selou em outro mundo. Desperte para trazer tudo para cá (só uma vez por mundo).',
                                            'Your soul holds what you sealed in another world. Awaken it to bring it all here (only once per world).'),
    'reincarnation.otherside.awaken': ('Despertar', 'Awaken'),
    'reincarnation.otherside.awakened': ('As memórias da outra vida despertaram!', 'The memories of the other life awoke!'),
    'reincarnation.otherside.awakened_here': ('Você já despertou memórias neste mundo.', 'You already awoke memories in this world.'),
    'reincarnation.otherside.memory.race': ('Raça', 'Race'),
    'reincarnation.otherside.memory.race.desc': ('Vampiro com o Sangue e os dons, ou Ciber-humano com os implantes.', 'Vampire with its Blood and gifts, or Cyber-human with the implants.'),
    'reincarnation.otherside.memory.spells': ('Magias', 'Spells'),
    'reincarnation.otherside.memory.spells.desc': ('As magias compradas e os níveis delas.', 'The spells bought and their levels.'),
    'reincarnation.otherside.memory.magic': ('Níveis de magia', 'Magic levels'),
    'reincarnation.otherside.memory.magic.desc': ('Mana máxima, XP de magia e Prática de Magia.', 'Maximum mana, magic XP and Magic Practice.'),
    'reincarnation.otherside.memory.combat_points': ('Níveis de combate', 'Combat levels'),
    'reincarnation.otherside.memory.combat_points.desc': ('Os pontos de combate (somados aos do novo mundo).', 'The combat points (added to the new world\'s).'),
    'reincarnation.otherside.memory.combat_skills': ('Habilidades de combate', 'Combat skills'),
    'reincarnation.otherside.memory.combat_skills.desc': ('As habilidades aprendidas e as equipadas.', 'The skills learned and those equipped.'),
    'reincarnation.otherside.memory.item': ('Item especial', 'Special item'),
    'reincarnation.otherside.nothing.race': ('Você é humano: não há raça para selar.', 'You are human: there is no race to seal.'),
    'reincarnation.otherside.nothing.spells': ('Você não tem magias para selar.', 'You have no spells to seal.'),
    'reincarnation.otherside.nothing.magic': ('Você ainda não desbloqueou a magia.', 'You have not unlocked magic yet.'),
    'reincarnation.otherside.nothing.combat_points': ('Você não tem pontos de combate.', 'You have no combat points.'),
    'reincarnation.otherside.nothing.combat_skills': ('Você não aprendeu habilidades de combate.', 'You have learned no combat skills.'),
}


def lang():
    for path, idx in (('assets/otherside/lang/pt_br.json', 0), ('assets/otherside/lang/en_us.json', 1)):
        full = os.path.join(RES, path)
        data = json.load(open(full, encoding='utf-8'))
        for key, value in TEXTS.items():
            data[key] = value[idx]
        with open(full, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


if __name__ == '__main__':
    table_textures()
    table_models()
    # 1.44.0: the table is a ripperdoc's chair now (its model and textures there)
    import surgery_chair_assets
    surgery_chair_assets.main()
    implant_icons()
    data()
    lang()
    print(len(TEXTS), 'texts; ok')
