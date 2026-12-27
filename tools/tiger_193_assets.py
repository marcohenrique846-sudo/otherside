"""1.93.0: what goes with the tiger: its first sounds (synthesised; since 1.95.0 they are cut from recordings by tiger_195_sounds.py, so these are only made when asked for by name), where it spawns, what it drops, and the texts. Needs numpy and
ffmpeg. Run from the project root; names after it (sounds data texts) do only those."""
import json, os, subprocess, sys, tempfile, wave
import numpy as np

ASSETS = 'src/main/resources/assets/otherside'
DATA = 'src/main/resources/data/otherside'
RATE = 44100
rng = np.random.default_rng(193)


def save_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, ensure_ascii=False, indent=2)
        f.write('\n')


def slow(n, hertz, seed_scale=1.0):
    """Noise that wanders at about so many times a second, in -1..1."""
    k = max(4, int(n / RATE * hertz) + 4)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), rng.uniform(-1, 1, k)) * seed_scale


def formants(x, peaks):
    """The throat and the mouth: the sound through a row of resonances (hertz, width, strength)."""
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / RATE)
    gain = np.zeros_like(f)
    for at, wide, much in peaks:
        gain += much / (1 + ((f - at) / wide) ** 2)
    gain *= 1 / (1 + (f / 5200) ** 4)
    gain[f < 45] = 0
    return np.fft.irfft(spec * gain, len(x))


def voice(points, length, rough, breath, flutter=27.0):
    """A big cat's voice: a rough buzz of the throat, its pitch gliding through the points, breaking into its half, and breath."""
    n = int(length * RATE)
    t = np.arange(n) / RATE
    f = np.interp(t, [p[0] for p in points], [p[1] for p in points]) * (1 + 0.05 * slow(n, 13) + 0.035 * slow(n, 61))
    p = 2 * np.pi * np.cumsum(f) / RATE
    buzz = sum(np.sin(k * p + 0.3 * k * k) / k ** 0.75 for k in range(1, 26))
    half = sum(np.sin((k - 0.5) * p + k) / k ** 0.8 for k in range(1, 20))
    x = buzz + rough * half * (0.6 + 0.4 * slow(n, 5))
    # the flutter of a roar: the folds of the throat beating
    beat = 2 * np.pi * np.cumsum(flutter * (1 + 0.16 * slow(n, 7))) / RATE
    x *= 1 - 0.55 * rough * (0.5 + 0.5 * np.sin(beat)) ** 2
    air = rng.standard_normal(n) * (0.4 + 0.6 * np.abs(np.sin(p / 2)))
    return np.tanh((x / np.abs(x).max() * 1.7 + breath * air * 0.5))


def shape(n, rise, hold, fall):
    t = np.arange(n) / RATE
    return np.minimum(1, t / rise) ** 0.8 * np.where(t < hold, 1, np.exp(-(t - hold) / fall)) * np.minimum(1, (t[-1] - t) / 0.06)


def forest(x, tail=1.1, wet=0.24):
    """Its echo among the trees."""
    n = int(tail * RATE)
    t = np.arange(n) / RATE
    ir = rng.standard_normal(n) * np.exp(-t * 5.5)
    size = len(x) + n
    spec = np.fft.rfft(x, size) * np.fft.rfft(ir, size)
    spec *= 1 / (1 + (np.fft.rfftfreq(size, 1 / RATE) / 1500) ** 2)
    echo = np.fft.irfft(spec, size)
    echo /= np.abs(echo).max() + 1e-9
    x = x / (np.abs(x).max() + 1e-9)
    return np.concatenate([x, np.zeros(n)]) * (1 - wet) + echo * wet


MOUTH = [(330, 150, 1.0), (760, 220, 0.85), (1500, 420, 0.38), (2700, 700, 0.18), (120, 90, 0.7)]
SHUT = [(170, 90, 1.0), (420, 160, 0.55), (980, 300, 0.16), (95, 60, 0.9)]


def roar(kind):
    long = 1.75 + 0.25 * kind
    x = voice([(0, 78), (0.16, 142 + 10 * kind), (0.55, 128), (1.0, 96), (long, 58)], long, 0.95, 0.5)
    x = formants(x, MOUTH) * shape(len(x), 0.07, 0.75, 0.36)
    return forest(x)


def growl(kind):
    long = 1.1 + 0.3 * kind
    x = voice([(0, 46 + 5 * kind), (long * 0.4, 61), (long, 41)], long, 0.8, 0.28, 21 + 3 * kind)
    return formants(x, SHUT) * shape(len(x), 0.16, long * 0.45, 0.24)


def hurt(kind):
    x = voice([(0, 170 + 25 * kind), (0.08, 245), (0.5, 120)], 0.6, 0.6, 0.6, 38)
    return formants(x, MOUTH) * shape(len(x), 0.02, 0.16, 0.14)


def death():
    x = voice([(0, 190), (0.12, 215), (0.7, 104), (1.7, 44)], 1.7, 0.8, 0.7, 24)
    return forest(formants(x, MOUTH) * shape(len(x), 0.04, 0.4, 0.38), 0.7, 0.15)


def save_sound(name, data):
    data = (data / np.abs(data).max() * 0.88 * 32767).astype('<i2')
    path = os.path.join(tempfile.gettempdir(), 'tiger_' + name + '.wav')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    os.makedirs(ASSETS + '/sounds/tiger', exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '4', ASSETS + '/sounds/tiger/' + name + '.ogg'], check=True)
    os.remove(path)


def sounds():
    for i in (1, 2):
        save_sound('roar%d' % i, roar(i))
        save_sound('hurt%d' % i, hurt(i))
    for i in (1, 2, 3):
        save_sound('growl%d' % i, growl(i))
    save_sound('death', death())
    path = ASSETS + '/sounds.json'
    table = json.load(open(path, encoding='utf-8'))
    for name, count in (('roar', 2), ('growl', 3), ('hurt', 2), ('death', 0)):
        table['tiger.' + name] = {'subtitle': 'subtitles.otherside.tiger.' + name,
                                  'sounds': ['otherside:tiger/%s%s' % (name, i or '') for i in (range(1, count + 1) if count else [0])]}
    save_json(path, table)


def data():
    count = lambda a, b: {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}
    looting = {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}
    save_json(DATA + '/loot_table/entities/tiger.json', {'type': 'minecraft:entity', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:leather', 'functions': [count(1, 3), looting]}]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:bone', 'functions': [count(0, 2), looting]}]}]})
    # the jungles are the same in every world that has them, the Hearthlands among them: TigerEntity.checkTigerSpawnRules lets it only into the latter
    save_json(DATA + '/neoforge/biome_modifier/tiger_spawns.json', {
        'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_jungle',
        'spawners': {'type': 'otherside:tiger', 'weight': 24, 'minCount': 1, 'maxCount': 2}})
    save_json(ASSETS + '/models/item/tiger_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})


TEXTS = {
    'entity.otherside.tiger': ('Tigre', 'Tiger'),
    'item.otherside.tiger_spawn_egg': ('Ovo Gerador de Tigre', 'Tiger Spawn Egg'),
    'subtitles.otherside.tiger.roar': ('Tigre ruge', 'Tiger roars'),
    'subtitles.otherside.tiger.growl': ('Tigre rosna', 'Tiger growls'),
    'subtitles.otherside.tiger.hurt': ('Tigre se machuca', 'Tiger hurts'),
    'subtitles.otherside.tiger.death': ('Tigre morre', 'Tiger dies'),
}


def texts():
    for i, name in enumerate(('pt_br', 'en_us')):
        path = ASSETS + '/lang/' + name + '.json'
        table = json.load(open(path, encoding='utf-8'))
        for key, value in TEXTS.items():
            table[key] = value[i]
        save_json(path, table)


for part in sys.argv[1:] or ('data', 'texts'):
    globals()[part]()
