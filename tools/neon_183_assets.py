"""1.83.0: assets of the Arcane Door, the retro-future city's items, the Rebirth robot and the new texts.
Run from the repository root: python tools/neon_183_assets.py"""
import json
import os
import random

from PIL import Image, ImageDraw

ASSETS = 'src/main/resources/assets/otherside'
DATA = 'src/main/resources/data/otherside'


def save_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write('\n')


def save(image, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def rgb(c, a=255):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, a)


def icon(rows, palette):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), rgb(palette[ch]))
    return im


# --- the door --------------------------------------------------------------------------------------------------------
def door(top, sealed):
    r = random.Random(7 + top)
    im = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(im)
    for x in range(16):
        base = (52, 34, 66) if (x // 4) % 2 == 0 else (62, 42, 78)
        for y in range(16):
            n = r.randint(-6, 6)
            im.putpixel((x, y), (base[0] + n, base[1] + n, base[2] + n, 255))
    d.line([(0, 0), (0, 15)], fill=rgb(0x201228))
    d.line([(15, 0), (15, 15)], fill=rgb(0x201228))
    d.line([(0, 0 if top else 15), (15, 0 if top else 15)], fill=rgb(0x201228))
    gold = rgb(0xC9A04A)
    for y in ([3, 12] if top else [4, 11]):
        d.line([(1, y), (14, y)], fill=gold)
    rune = rgb(0xE9B8FF) if sealed else rgb(0x7A5A96)
    if top:
        d.ellipse([4, 4, 11, 11], outline=rune)
        d.line([(7, 5), (7, 10)], fill=rune)
        d.line([(5, 8), (10, 8)], fill=rune)
    else:
        d.rectangle([5, 6, 10, 9], outline=rune)
        d.point([(7, 7), (8, 8)], fill=rune)
        d.rectangle([12, 1, 13, 2], fill=gold)
    return im


for sealed in (False, True):
    for top in (False, True):
        name = 'arcane_door_%s%s' % ('top' if top else 'bottom', '_sealed' if sealed else '')
        save(door(top, sealed), '%s/textures/block/%s.png' % (ASSETS, name))
for sealed in ('', '_sealed'):
    for half in ('bottom', 'top'):
        for hinge in ('left', 'right'):
            for opened in ('', '_open'):
                save_json('%s/models/block/arcane_door_%s_%s%s%s.json' % (ASSETS, half, hinge, opened, sealed), {
                    'parent': 'minecraft:block/door_%s_%s%s' % (half, hinge, opened),
                    'render_type': 'minecraft:cutout',
                    'textures': {'bottom': 'otherside:block/arcane_door_bottom%s' % sealed,
                                 'top': 'otherside:block/arcane_door_top%s' % sealed}})
variants = {}
ROT = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
for facing, base in ROT.items():
    for half in ('lower', 'upper'):
        for hinge in ('left', 'right'):
            for opened in ('false', 'true'):
                for lock in range(4):
                    turn = base
                    if opened == 'true':
                        turn = (base + (90 if hinge == 'left' else 270)) % 360
                    model = 'otherside:block/arcane_door_%s_%s%s%s' % (
                        'bottom' if half == 'lower' else 'top', hinge, '_open' if opened == 'true' else '', '_sealed' if lock else '')
                    v = {'model': model}
                    if turn:
                        v['y'] = turn
                    variants['facing=%s,half=%s,hinge=%s,lock=%d,open=%s' % (facing, half, hinge, lock, opened)] = v
save_json(ASSETS + '/blockstates/arcane_door.json', {'variants': variants})
save_json(DATA + '/loot_table/blocks/arcane_door.json', {
    'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:arcane_door', 'conditions': [
        {'condition': 'minecraft:block_state_property', 'block': 'otherside:arcane_door', 'properties': {'half': 'lower'}}]}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
save_json(DATA + '/recipe/arcane_door.json', {
    'type': 'minecraft:crafting_shaped', 'pattern': ['PP', 'PA', 'PP'],
    'key': {'P': {'item': 'minecraft:dark_oak_planks'}, 'A': {'item': 'minecraft:amethyst_shard'}},
    'result': {'id': 'otherside:arcane_door', 'count': 1}})

# --- the items -------------------------------------------------------------------------------------------------------
M = {'o': 0x1A1C24, 'm': 0x8C96A8, 'l': 0xD8E0EC, 'd': 0x545C6C, 'c': 0x40E8FF, 'p': 0xFF48C8, 'y': 0xFFB040, 'w': 0xFFFFFF,
     'r': 0xA05A30, 'b': 0x6A3A20}
ICONS = {
    'scrap': ['................', '................', '.....oo.........', '....omlo...oo...', '....ommdo.orro..', '..oo.oddoorrbo..',
              '.omlo.oo.orbbo..', '.ommdooo..obo...', '..oddomllo.o....', '...oo.ommmo.oo..', '..orro.oddoomlo.', '.orrbbo.oo.ommdo',
              '.obbbo.....oddo.', '..ooo.......oo..', '................', '................'],
    'energy_cell': ['................', '................', '......oooo......', '.....ollllo.....', '....oooooooo....', '....odccccdo....',
                    '....odcwccdo....', '....odcwccdo....', '....odccccdo....', '....odcwccdo....', '....odccccdo....', '....odccccdo....',
                    '....oooooooo....', '.....oddddo.....', '......oooo......', '................'],
    'pulse_pistol': ['................', '................', '................', '................', '...oooooooooo...', '..ollllllllllco.',
                     '..ommccmmmmmmco.', '..odddddddddoo..', '...oommooooo....', '....omdodo......', '....omdoo.......', '...omdo.........',
                     '...omdo.........', '...oooo.........', '................', '................'],
    'scatter_blaster': ['................', '................', '................', '..ooooooooooooo.', '.ollllllllllllyo', '.ommyyyymmmmmmoo',
                        '.odddddddddddyyo', '.oooommooooooooo', '..ormdodddo.....', '.orrdo.ooo......', '.orbo...........', 'orbbo...........',
                        'obbo............', '.oo.............', '................', '................'],
    'plasma_rifle': ['................', '................', '............oo..', '.....oooooooppo.', '....oppppppplpo.', '..ooooooooooooo.',
                     '.ollllllllllllpo', 'oommppppmmmmmmoo', 'omdddddddddooo..', 'omdooomdooo.....', 'omo..omdo.......', 'oo...omdo.......',
                     '.....oooo.......', '................', '................', '................'],
    'scanner_eye': ['................', '................', '.....oooooo.....', '...oollllllloo..', '..ollmmmmmmmmlo.', '..omooccccoomdo.',
                    '.olooccwwccoodoo', '.omocccwwcccoddo', '.omocccccccccodo', '.odoocccccccoodo', '..odooccccoooo..', '..oddooooooddo..',
                    '...ooddddddoo...', '.....oooooo.....', '................', '................'],
    'rebirth_core': ['................', '....oooooooo....', '..oolllllllloo..', '.olmmmmmmmmmmlo.', '.omddooooooddmo.', 'olmdoppppppodmlo',
                     'omdoppwwppppodmo', 'omdoppwwppppodmo', 'omdoppppppppodmo', 'omddoppppppoddmo', '.omddooppooddmo.', '.odmdddooddmmdo.',
                     '..oodmmmmmmdoo..', '....oddddddo....', '.....oooooo.....', '................'],
}
for name, rows in ICONS.items():
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
    save(icon(rows, M), '%s/textures/item/%s.png' % (ASSETS, name))
    gun = name in ('pulse_pistol', 'scatter_blaster', 'plasma_rifle')
    save_json('%s/models/item/%s.json' % (ASSETS, name), {
        'parent': 'minecraft:item/handheld' if gun else 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/' + name}})
door_icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
whole = Image.new('RGBA', (16, 32))
whole.paste(door(True, False), (0, 0))
whole.paste(door(False, False), (0, 16))
door_icon.paste(whole.resize((8, 16), Image.NEAREST), (4, 0))
save(door_icon, ASSETS + '/textures/item/arcane_door.png')
save_json(ASSETS + '/models/item/arcane_door.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/arcane_door'}})

# --- the robot's skin (wrapped round a ball: the eye in the middle of the sheet faces forward) ------------------------
r = random.Random(3)
skin = Image.new('RGBA', (64, 32))
d = ImageDraw.Draw(skin)
for x in range(64):
    for y in range(32):
        # brushed steel, bright on top
        n = r.randint(-5, 5) - y * 2 + (14 if x % 16 in (3, 4) else 0)
        skin.putpixel((x, y), (max(0, 150 + n), max(0, 172 + n), max(0, 205 + n), 255))
# panel seams and rivets
for x in range(8, 64, 16):
    d.line([(x, 6), (x, 25)], fill=rgb(0x485468))
for y in (6, 25):
    d.line([(0, y), (63, y)], fill=rgb(0x384254))
for x in range(2, 64, 8):
    for y in (8, 23):
        skin.putpixel((x, y), rgb(0xE8F0FF))
d.rectangle([0, 18, 63, 20], fill=rgb(0x283040))
d.line([(0, 19), (63, 19)], fill=rgb(0x40E8FF))
# the back's lamp
d.rectangle([2, 11, 4, 13], fill=rgb(0xFF4060))
# the face: the sphere's u = 0.5 is the side facing -z
d.rectangle([24, 9, 40, 16], fill=rgb(0x10141C))
d.ellipse([29, 9, 35, 15], fill=rgb(0x40E8FF))
d.rectangle([31, 11, 32, 12], fill=rgb(0xFFFFFF))
save(skin, ASSETS + '/textures/entity/rebirth_robot.png')

# --- the texts -------------------------------------------------------------------------------------------------------
TEXT = {
    'key.otherside.scan': ('Escanear (Olho Escâner)', 'Scan (Scanner Eye)'),
    'spell.otherside.barrier': ('Escudo Arcano', 'Arcane Barrier'),
    'spell.otherside.barrier.desc': ('Ergue uma redoma que recebe todo golpe no seu lugar até se quebrar. Gasta muita mana enquanto está erguida (12 por segundo) e a mana não volta. Lance de novo para baixar (de graça).',
                                     'Raises a dome that takes every blow for you until it breaks. It drinks mana while up (12 a second) and mana does not refill. Cast again to lower it (free).'),
    'spell.otherside.barrier.effect': ('Aguenta %s de dano', 'Takes %s damage'),
    'spell.otherside.lock': ('Tranca Arcana', 'Arcane Lock'),
    'spell.otherside.lock.desc': ('Tranca ou destranca a Porta Arcana que você mira. Trancada, ela não abre com a mão nem com redstone, quase não quebra e resiste a explosões. Só destranca quem tem a magia num nível igual ou maior que o da tranca.',
                                  'Seals or unseals the Arcane Door you look at. Sealed, neither hands nor redstone open it, it barely breaks and resists explosions. Only a Lock of equal or higher level unseals it.'),
    'spell.otherside.lock.effect': ('Tranca de nível %s', 'Seal of level %s'),
    'block.otherside.arcane_door': ('Porta Arcana', 'Arcane Door'),
    'item.otherside.scrap': ('Sucata', 'Scrap'),
    'item.otherside.energy_cell': ('Célula de Energia', 'Energy Cell'),
    'item.otherside.pulse_pistol': ('Pistola de Pulso', 'Pulse Pistol'),
    'item.otherside.scatter_blaster': ('Espalhadora', 'Scatter Blaster'),
    'item.otherside.plasma_rifle': ('Rifle de Plasma', 'Plasma Rifle'),
    'item.otherside.tech_gun.desc': ('Dano %s, alcance %s. Gasta 1 Célula de Energia por disparo.', 'Damage %s, range %s. Uses 1 Energy Cell a shot.'),
    'item.otherside.scanner_eye': ('Olho Escâner', 'Scanner Eye'),
    'item.otherside.rebirth_core': ('Núcleo de Renascimento', 'Rebirth Core'),
    'cyber.otherside.implant.scanner_eye.desc': ('Segure R: marca as criaturas à vista, lê a que você mira e enxerga no escuro. Ocupa o lugar da Óptica Cibernética.',
                                                 'Hold R: marks the creatures in sight, reads the one you aim at and sees in the dark. Takes the optics\' place.'),
    'cyber.otherside.implant.rebirth_core.desc': ('Ao morrer, você vira um robozinho de metal. Sobreviva 30 segundos e seu corpo se refaz. Só para Cyber-human.',
                                                  'On death you become a little metal robot. Last 30 seconds and your body grows back. Cyber-humans only.'),
    'cyber.otherside.part.chest': ('Peito', 'Chest'),
    'cyber.otherside.needs_cyber': ('É preciso já ser Cyber-human para este implante.', 'You must already be a cyber-human for this implant.'),
    'message.otherside.barrier': ('Escudo Arcano: %s / %s', 'Arcane Barrier: %s / %s'),
    'message.otherside.barrier_broke': ('O Escudo Arcano se quebrou!', 'The Arcane Barrier broke!'),
    'message.otherside.door_locked': ('Esta porta está trancada com magia.', 'This door is sealed by magic.'),
    'message.otherside.door_sealed': ('Porta trancada.', 'Door sealed.'),
    'message.otherside.door_unsealed': ('Porta destrancada.', 'Door unsealed.'),
    'message.otherside.no_arcane_door': ('Mire numa Porta Arcana.', 'Look at an Arcane Door.'),
    'message.otherside.seal_too_strong': ('A tranca é forte demais para o seu nível.', 'The seal is too strong for your level.'),
    'message.otherside.no_bytecoins': ('Bytecoins insuficientes.', 'Not enough Bytecoins.'),
    'message.otherside.no_scrap': ('Você não tem sucata.', 'You have no scrap.'),
    'message.otherside.no_cells': ('Sem Células de Energia.', 'No Energy Cells.'),
    'message.otherside.rebirth_start': ('Seu corpo se foi: sobreviva 30 segundos como robô!', 'Your body is gone: survive 30 seconds as the robot!'),
    'message.otherside.rebirth_time': ('Reconstrução em %s s', 'Rebuilding in %s s'),
    'message.otherside.rebirth_done': ('Corpo reconstruído.', 'Body rebuilt.'),
    'commands.otherside.bc': ('%s agora tem %s BC', '%s now has %s BC'),
    'screen.otherside.bytecoins': ('Bytecoins: %s BC', 'Bytecoins: %s BC'),
    'screen.otherside.city.sell': ('Vender %s (+%s BC)', 'Sell %s (+%s BC)'),
    'screen.otherside.city.sell_all': ('Vender tudo', 'Sell all'),
    'screen.otherside.city.scrap': ('Sua sucata: %s (1 = %s BC)', 'Your scrap: %s (1 = %s BC)'),
    'entity.otherside.plaza_merchant.scrapper': ('Sucateiro', 'Scrapper'),
    'entity.otherside.plaza_merchant.armory': ('Armeiro Neon', 'Neon Gunsmith'),
    'entity.otherside.plaza_merchant.clinic': ('Clínica Cyber', 'Cyber Clinic'),
    'scan.otherside.mode': ('MODO DE ESCANEAMENTO // %s ALVOS', 'SCAN MODE // %s TARGETS'),
    'scan.otherside.health': ('Vida: %s', 'Health: %s'),
    'scan.otherside.hostile': ('HOSTIL', 'HOSTILE'),
    'scan.otherside.passive': ('Não hostil', 'Not hostile'),
    'scan.otherside.armor': ('Armadura: %s', 'Armor: %s'),
    'scan.otherside.attack': ('Ataque: %s', 'Attack: %s'),
    'scan.otherside.egg': ('Próximo ovo: %s', 'Next egg: %s'),
    'scan.otherside.explodes': ('EXPLODE EM %s', 'EXPLODES IN %s'),
    'scan.otherside.calm': ('Calmo', 'Calm'),
    'scan.otherside.bow': ('Arco puxado: %s', 'Bow drawn: %s'),
    'scan.otherside.grows': ('Cresce em: %s', 'Grows in: %s'),
    'scan.otherside.breed': ('Pode procriar em: %s', 'Can breed in: %s'),
    'scan.otherside.wool': ('Com lã', 'Has wool'),
    'scan.otherside.sheared': ('Tosada', 'Sheared'),
}
for code, i in (('pt_br', 0), ('en_us', 1)):
    path = '%s/lang/%s.json' % (ASSETS, code)
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for k, v in TEXT.items():
        lang[k] = v[i]
    save_json(path, lang)
