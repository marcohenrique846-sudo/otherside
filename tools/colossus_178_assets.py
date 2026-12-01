"""1.78.0: the colossus's isle: its dimension, its grey biome, its sounds (synthesized) and its words.

    python tools/colossus_178_assets.py     (from the project root; needs numpy and imageio-ffmpeg)

Writes data/otherside/{dimension,dimension_type,worldgen/biome}/colossus_isle.json, sounds/colossus/*.ogg, their entries
in sounds.json and the lang keys (pt_br, en_us).
"""
import json
import os
import subprocess

import imageio_ffmpeg
import numpy as np

SR = 44100
ASSETS = 'src/main/resources/assets/otherside/'
DATA = 'src/main/resources/data/otherside/'
rng = np.random.default_rng(178)


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, ensure_ascii=False, indent=2)
        f.write('\n')


# ---------------------------------------------------------------------------------------------------------------------
# The dimension and its biome
# ---------------------------------------------------------------------------------------------------------------------

def world():
    write_json(DATA + 'dimension/colossus_isle.json', {
        'type': 'otherside:colossus_isle',
        'generator': {'type': 'otherside:colossus_isle',
                      'biome_source': {'type': 'minecraft:fixed', 'biome': 'otherside:colossus_isle'}}})
    write_json(DATA + 'dimension_type/colossus_isle.json', {
        'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.0,
        'fixed_time': 4000, 'logical_height': 256, 'effects': 'otherside:colossus_isle',
        'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': 0, 'height': 256, 'monster_spawn_light_level': 0,
        'monster_spawn_block_light_limit': 0})
    write_json(DATA + 'worldgen/biome/colossus_isle.json', {
        'has_precipitation': False, 'temperature': 0.5, 'downfall': 0.4,
        'effects': {
            'sky_color': 0x8B969B, 'fog_color': 0xA5AEAF, 'water_color': 0x58707A, 'water_fog_color': 0x2A363C,
            'grass_color': 0x71865F, 'foliage_color': 0x5F744E,
            'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
            'particle': {'options': {'type': 'minecraft:white_ash'}, 'probability': 0.004}},
        'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': []})


# ---------------------------------------------------------------------------------------------------------------------
# Sounds
# ---------------------------------------------------------------------------------------------------------------------

def t(seconds):
    return np.arange(int(seconds * SR)) / SR


def lowpass(x, cutoff, passes=2):
    """A soft low-pass done through the spectrum."""
    spectrum = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1.0 / SR)
    spectrum *= (1.0 / (1.0 + (f / cutoff) ** 2)) ** passes
    return np.fft.irfft(spectrum, len(x))


def highpass(x, cutoff):
    return x - lowpass(x, cutoff, 1)


def fade(x, attack=0.004, release=0.25):
    a, r = int(attack * SR), int(release * SR)
    x = x.copy()
    x[:a] *= np.linspace(0, 1, a)
    x[-r:] *= np.linspace(1, 0, r) ** 2
    return x


def unit(x):
    return x / (np.max(np.abs(x)) + 1e-9)


def sweep(seconds, f0, f1, k):
    tt = t(seconds)
    freq = f1 + (f0 - f1) * np.exp(-tt * k)
    return np.sin(2 * np.pi * np.cumsum(freq) / SR)


def step(variant):
    """A foot the size of a house coming down: a deep boom, the earth's thud, stones settling and a long low rumble."""
    seconds = 2.8
    tt = t(seconds)
    n = len(tt)
    boom = sweep(seconds, 92 - variant * 6, 31 + variant * 2, 7.0) * np.exp(-tt * 2.6)
    knock = sweep(seconds, 190 + variant * 15, 62, 16.0) * np.exp(-tt * 7.5)
    thud = unit(lowpass(rng.standard_normal(n), 190 + variant * 30)) * np.exp(-tt * 9.0)
    crunch = unit(highpass(lowpass(rng.standard_normal(n), 1700), 260)) * np.exp(-tt * 14.0)
    rumble = unit(lowpass(rng.standard_normal(n), 75)) * np.exp(-tt * 1.5) * np.clip(tt * 9, 0, 1)
    stones = np.zeros(n)
    for _ in range(38):
        at = int((0.12 + rng.random() ** 1.6 * 1.5) * SR)
        size = int((0.008 + rng.random() * 0.03) * SR)
        bit = rng.standard_normal(size) * np.exp(-np.arange(size) / (size * 0.22))
        end = min(n, at + size)
        stones[at:end] += bit[:end - at] * (1.0 - at / n) * (0.3 + rng.random() * 0.7)
    stones = unit(lowpass(stones, 2600, 1))
    mix = boom * 1.0 + knock * 0.55 + thud * 0.85 + crunch * 0.22 + rumble * 0.5 + stones * 0.16
    # pressed hard, so that it is heavy even on small speakers
    mix = np.tanh(unit(mix) * 2.1)
    return fade(unit(mix) * 0.97, 0.003, 0.7)


def groan(variant):
    """A long moan out of a throat of stone."""
    seconds = 4.6
    tt = t(seconds)
    n = len(tt)
    base = 46 + variant * 7
    pitch = base * (1.0 + 0.32 * np.sin(np.pi * tt / seconds) ** 2 + 0.018 * np.sin(2 * np.pi * 4.3 * tt)
                    - 0.12 * np.clip(tt / seconds - 0.7, 0, 1))
    phase = np.cumsum(pitch) / SR
    voice = np.zeros(n)
    for h in range(1, 15):
        voice += np.sin(2 * np.pi * phase * h + h) / h ** 1.05
    mouth = lowpass(voice, 210) + 0.5 * highpass(lowpass(voice, 620), 330) * np.sin(np.pi * tt / seconds) ** 3
    grain = unit(lowpass(rng.standard_normal(n), 300)) * (0.6 + 0.4 * np.sin(2 * np.pi * pitch * 0.5 * tt))
    shape = np.sin(np.pi * np.clip(tt / seconds, 0, 1)) ** 0.8
    mix = (unit(mouth) + grain * 0.28) * shape
    echo = np.zeros(n)
    for delay, gain in ((0.19, 0.35), (0.41, 0.22), (0.73, 0.12)):
        d = int(delay * SR)
        echo[d:] += mix[:-d] * gain
    return fade(unit(np.tanh((mix + echo) * 1.5)) * 0.9, 0.05, 0.9)


def ogg(samples, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    pcm = (np.clip(samples, -1, 1) * 32767).astype(np.int16).tobytes()
    subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(), '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', '1',
                    '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '5', path], input=pcm, check=True)
    print(path, len(samples) / SR, 's')


def sounds():
    for i in range(3):
        ogg(step(i), ASSETS + 'sounds/colossus/step%d.ogg' % (i + 1))
    for i in range(2):
        ogg(groan(i), ASSETS + 'sounds/colossus/groan%d.ogg' % (i + 1))
    path = ASSETS + 'sounds.json'
    with open(path, encoding='utf-8') as f:
        table = json.load(f)
    # (a sound is heard as far as its volume times this: the steps from some 250 blocks)
    table['colossus.step'] = {'subtitle': 'subtitles.otherside.colossus.step', 'sounds': [
        {'name': 'otherside:colossus/step%d' % i, 'attenuation_distance': 42} for i in (1, 2, 3)]}
    table['colossus.groan'] = {'subtitle': 'subtitles.otherside.colossus.groan', 'sounds': [
        {'name': 'otherside:colossus/groan%d' % i, 'attenuation_distance': 40} for i in (1, 2)]}
    write_json(path, table)


# ---------------------------------------------------------------------------------------------------------------------
# Words
# ---------------------------------------------------------------------------------------------------------------------

WORDS = {
    'entity.otherside.island_colossus': ('Colosso Andarilho', 'Wandering Colossus'),
    'atlas.otherside.place.colossus_isle': ('Ilha do Colosso', 'Colossus Isle'),
    'atlas.otherside.place.colossus_isle.desc': ('Uma ilha imensa e cinzenta onde caminha um colosso com uma ilha nas costas',
                                                 'A vast grey isle walked by a colossus with an island on its back'),
    'intro.otherside.colossus_isle': ('Onde a terra anda', 'Where the land walks'),
    'loading.otherside.tip.colossus_isle.0': ('O colosso não ataca. Ele dá voltas pela ilha: espere na trilha das pegadas.',
                                              'The colossus does not attack. It walks round the isle: wait on the trail of prints.'),
    'loading.otherside.tip.colossus_isle.1': ('Suba pelas raízes grossas penduradas dos lados dele para chegar à ilha das costas.',
                                              'Climb the thick roots hanging from its sides to reach the island on its back.'),
    'loading.otherside.tip.colossus_isle.2': ('Cuidado com os pés: eles empurram quem estiver embaixo.',
                                              'Mind its feet: they shove aside whoever is under them.'),
    'screen.otherside.magic.unbeatable': ('Não pode ser enfrentado', 'Cannot be fought'),
    'screen.otherside.magic.size.island_colossus': ('Cerca de 115 blocos de comprimento', 'Some 115 blocks long'),
    'message.otherside.colossus.climb': ('Segure %s ou %s para subir pela raiz', 'Hold %s or %s to climb the root'),
    'subtitles.otherside.colossus.step': ('Passo colossal', 'Colossal footstep'),
    'subtitles.otherside.colossus.groan': ('Gemido do colosso', 'Colossus groans'),
}


def words():
    for lang, column in (('pt_br', 0), ('en_us', 1)):
        path = ASSETS + 'lang/%s.json' % lang
        with open(path, encoding='utf-8', newline='') as f:
            text = f.read()
        nl = '\r\n' if '\r\n' in text else '\n'
        table = json.loads(text)
        new = {k: v[column] for k, v in WORDS.items() if table.get(k) != v[column]}
        if not new:
            continue
        assert not any(k in table for k in new), 'changed words: edit them in place'
        body = text.rstrip()
        assert body.endswith('}')
        lines = ['  %s: %s' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in new.items()]
        body = body[:-1].rstrip() + ',' + nl + (',' + nl).join(lines) + nl + '}' + nl
        json.loads(body)
        with open(path, 'w', encoding='utf-8', newline='') as f:
            f.write(body)
        print(lang, len(new), 'words')


if __name__ == '__main__':
    world()
    sounds()
    words()
