"""1.104.0: the sounds of the Dune Guardian, out of the recordings that come with the game: sounds.json points at the game's own files (nothing is
copied into the mod), each at a pitch and a volume of its own. What one file cannot say two events do, played together by DuneGuardianEntity.
They take the place of the synthesised ones of 1.98.0 (sounds/dune/*.ogg, deleted).

How loud: every file is measured (the loudest tenth of a second, in dB) and turned down to the level written here for its event, so that files of
different recordings sit together. A file is never turned up: where it is quieter than that it plays as it is, and is marked with a * below.
Needs ffmpeg, and the game's assets in Gradle's cache.

    python tools/dune_1104_sounds.py            (from the root of the repository)
"""
import glob
import json
import os
import re
import subprocess

import numpy as np

A = 'src/main/resources/assets/otherside'
CACHE = os.path.expanduser('~/.gradle/caches/neoformruntime/assets')
INDEX = json.load(open(CACHE + '/indexes/17.json'))['objects']        # 1.21.1

# event: (volume it is played at in the code, level in dB, how far it is heard in blocks, [(files, pitch)], text in pt_br, in en_us)
# no text: it is the detail of another event, which has one
EVENTS = {
    # her voice: a great cat under a falcon
    'ambient': (1.6, -20, 24, [('mob/polarbear/idle?', .85), ('mob/husk/idle1', .8), ('mob/husk/idle3', .8)], 'Guardiã das Areias respira', 'Dune Guardian breathes'),
    'roar': (3.0, -8, 48, [('mob/ravager/roar?', 1.25)], 'Guardiã das Areias brada', 'Dune Guardian cries out'),
    'cry': (3.0, -16, 48, [('mob/phantom/death1', .8), ('mob/phantom/death3', .85), ('mob/phantom/bite1', .7)], None, None),
    'effort': (1.6, -15, 32, [('mob/polarbear/warning?', 1.35)], None, None),
    'hurt': (1.6, -12, 32, [('mob/polarbear/hurt?', 1.25)], 'Guardiã das Areias se fere', 'Dune Guardian hurts'),
    'plate': (1.2, -20, 24, [('mob/irongolem/hit?', 1.35)], None, None),
    'death': (1.6, -9, 48, [('mob/polarbear/death?', .8)], 'Guardiã das Areias cai', 'Dune Guardian falls'),
    'fade': (2.0, -16, 48, [('block/beacon/deactivate', .8)], None, None),
    'stunned': (1.6, -13, 32, [('mob/ravager/stun?', 1.35)], 'Guardiã das Areias vacila', 'Dune Guardian falters'),
    'ring': (1.6, -18, 32, [('item/trident/ground_impact?', .7)], None, None),
    'enrage': (3.0, -10, 48, [('mob/hoglin/angry1', .85), ('mob/hoglin/angry2', .9), ('mob/hoglin/angry5', .85)], 'Guardiã das Areias arde', 'Dune Guardian burns'),
    # the throne
    'sleep': (1.0, -27, 16, [('block/beacon/ambient', .55), ('block/respawn_anchor/ambient1', .55)], 'Guardiã das Areias dorme', 'Dune Guardian sleeps'),
    'stir': (2.0, -18, 32, [('block/respawn_anchor/set_spawn?', .65)], None, None),
    'awaken': (3.0, -14, 48, [('block/respawn_anchor/charge?', .55)], 'Guardiã das Areias desperta', 'Dune Guardian awakens'),
    # the blade
    'swing': (1.6, -14, 32, [('item/trident/throw?', .85)], 'Khopesh corta o ar', 'Khopesh swings'),
    'edge': (1.6, -16, 32, [('entity/player/attack/sweep?', .7)], None, None),
    'cut': (1.4, -17, 32, [('item/trident/pierce?', .8)], 'Khopesh acerta', 'Khopesh strikes'),
    'blow': (1.4, -14, 32, [('entity/player/attack/crit?', .75), ('entity/player/attack/knockback?', .8)], None, None),
    'crescent': (1.6, -15, 32, [('item/trident/riptide?', 1.25)], 'Lua de luz voa', 'Crescent flies'),
    # wings, and what she throws from them
    'flap': (1.6, -14, 32, [('mob/enderdragon/wings?', .95)], 'Asas batem', 'Wings beat'),
    'gust': (2.4, -12, 40, [('entity/wind_charge/wind_burst?', .75), ('mob/breeze/wind_burst?', .8)], None, None),
    'dive': (2.4, -15, 40, [('mob/phantom/death1', 1.15), ('mob/phantom/hurt1', .7), ('mob/phantom/hurt2', .65)], 'Falcão grita', 'Falcon cries'),
    'fall': (2.4, -13, 40, [('item/trident/riptide3', .8), ('item/trident/riptide2', .85), ('mob/breeze/shoot', .7)], None, None),
    'feathers': (1.8, -14, 32, [('item/trident/throw?', 1.5)], 'Penas de ouro voam', 'Golden feathers fly'),
    'gold': (1.4, -23, 24, [('item/armor/equip_gold?', 1.2)], None, None),
    'feather_hit': (.8, -18, 24, [('item/trident/ground_impact?', 1.5)], 'Pena acerta', 'Feather strikes'),
    # the ground and the sand
    'slam': (1.4, -11, 32, [('item/mace/smash_ground1', .85), ('item/mace/smash_ground2', .85), ('item/mace/smash_ground3', .85)], 'Chão treme', 'Ground shakes'),
    'quake': (2.4, -11, 48, [('item/mace/smash_ground_heavy', .8), ('item/mace/smash_ground4', .7)], None, None),
    'sand': (1.6, -20, 32, [('block/suspicious_sand/break?', .65)], None, None),
    'burst': (.7, -15, 24, [('entity/wind_charge/wind_burst2', .8), ('entity/wind_charge/wind_burst3', .8), ('mob/breeze/land?', 1.1)], 'Areia estoura', 'Sand bursts'),
    'obelisk': (1.4, -13, 32, [('item/mace/smash_ground2', .6), ('item/mace/smash_ground3', .6), ('mob/ravager/step2', .6), ('mob/ravager/step5', .6)], 'Obelisco se ergue', 'Obelisk rises'),
    'vortex': (2.4, -14, 40, [('item/trident/riptide?', .58)], 'Tempestade de areia ruge', 'Sandstorm roars'),
    'step': (1.0, -22, 20, [('mob/camel/step_sand?', .85)], 'Guardiã das Areias anda', 'Dune Guardian walks'),
    'clink': (1.0, -27, 16, [('block/copper/step?', 1.2), ('item/armor/equip_gold?', .9)], None, None),
    # her servants
    'call': (1.8, -15, 40, [('item/goat_horn/call1', .72), ('item/goat_horn/call1', .8)], 'Trompa de guerra soa', 'War horn sounds'),
    'sistrum': (1.6, -22, 32, [('item/armor/equip_chain?', 1.35)], None, None),
    'risen': (1.6, -16, 32, [('block/trial_spawner/spawn?', .7)], 'Servos de areia se erguem', 'Sand servants rise'),
    # the sun
    'glow': (2.4, -17, 40, [('block/respawn_anchor/charge?', 1.4)], None, None),
    'charge': (2.4, -15, 40, [('mob/warden/sonic_charge?', 1.05)], 'Sol se junta na fronte dela', 'Sun gathers on her brow'),
    'ray': (2.4, -11, 48, [('mob/ghast/fireball4', .75), ('mob/ghast/fireball4', .9)], 'Raio do sol queima', 'Sun ray burns'),
    'burn': (2.0, -16, 40, [('mob/blaze/breathe?', 1.15)], None, None),
    'sun': (3.0, -14, 48, [('block/respawn_anchor/charge?', 1.0)], 'O sol é chamado', 'Sun is called'),
    'judgement': (4.0, -10, 64, [('item/trident/thunder?', .9)], 'O sol julga', 'Sun judges'),
    'gong': (3.0, -18, 48, [('random/anvil_land', .5)], None, None),
}
measured = {}


def measure(name):
    """(loudest tenth of a second in dB, seconds, channels)"""
    if name not in measured:
        h = INDEX[f'minecraft/sounds/{name}.ogg']['hash']
        path = f'{CACHE}/objects/{h[:2]}/{h}'
        raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-ac', '1', '-ar', '22050', '-f', 's16le', '-'], capture_output=True, check=True).stdout
        x = np.frombuffer(raw, '<i2') / 32768
        power = np.convolve(x ** 2, np.ones(2205) / 2205)[:len(x)]
        ch = subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'stream=channels', '-of', 'csv=p=0', path], capture_output=True, text=True, check=True).stdout
        measured[name] = (10 * np.log10(power.max() + 1e-12), len(x) / 22050, int(ch))
    return measured[name]


def files(pattern):
    rule = re.compile('minecraft/sounds/' + re.escape(pattern).replace(r'\?', r'\d') + r'\.ogg$')
    return sorted(k[len('minecraft/sounds/'):-4] for k in INDEX if rule.match(k))


def main():
    with open(A + '/sounds.json', encoding='utf-8') as f:
        sounds = json.load(f)
    fresh = {}
    for event, (played, level, far, groups, _, _) in EVENTS.items():
        entries = []
        says = []
        for pattern, pitch in groups:
            found = files(pattern)
            assert found, pattern
            for name in found:
                loud, seconds, channels = measure(name)
                assert channels == 1, name + ' is stereo: it would sound from everywhere'
                turned = min(1.0, 10 ** ((level - loud) / 20))
                entry = {'name': 'minecraft:' + name, 'volume': round(max(0.01, turned / played), 3), 'pitch': pitch}
                if far != 16:
                    entry['attenuation_distance'] = far
                entries.append(entry)
                says.append('%s %.1fs %.0f%s' % (name.rsplit('/', 1)[1], seconds / pitch, min(level, loud), '*' if loud < level - .5 else ''))
        fresh['dune.' + event] = ({'subtitle': 'subtitles.otherside.dune.' + event} if EVENTS[event][4] else {}) | {'sounds': entries}
        print('%-12s %4d dB  %s' % (event, level, ', '.join(says)))
    # in the place of the old ones
    out = {}
    for key, value in sounds.items():
        if key.startswith('dune.'):
            if fresh:
                out |= fresh
                fresh = {}
            continue
        out[key] = value
    out |= fresh
    with open(A + '/sounds.json', 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
    for old in glob.glob(A + '/sounds/dune/*.ogg'):
        os.remove(old)
    if os.path.isdir(A + '/sounds/dune') and not os.listdir(A + '/sounds/dune'):
        os.rmdir(A + '/sounds/dune')

    for i, lang in enumerate(('pt_br', 'en_us')):
        path = f'{A}/lang/{lang}.json'
        s = open(path, encoding='utf-8', newline='').read()
        nl = '\r\n' if '\r\n' in s else '\n'
        for event, row in EVENTS.items():
            if not row[4]:
                continue
            key = 'subtitles.otherside.dune.' + event
            line = f'  {json.dumps(key)}: {json.dumps(row[4 + i], ensure_ascii=False)}'
            if f'"{key}"' in s:
                s = re.sub(r'  "' + re.escape(key) + r'": ".*?"(?=,?\r?\n)', lambda m: line, s)
            else:
                s = re.sub(r'(  "subtitles\.otherside\.dune\.death": ".*?"),(?=\r?\n)', lambda m: m.group(1) + ',' + nl + line + ',', s)
            assert f'"{key}"' in s, key
        json.loads(s)
        open(path, 'w', encoding='utf-8', newline='').write(s)


if __name__ == '__main__':
    main()
