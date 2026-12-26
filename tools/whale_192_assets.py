"""1.92.0: what goes with the humpback whale: the texture of the water running off her, her sounds (synthesised), where she
spawns, what she drops, and the texts. Needs numpy, Pillow and ffmpeg. Run from the project root;
names after it (water sounds data texts) do only those."""
import json, math, os, subprocess, sys, tempfile, wave
import numpy as np
from PIL import Image

ASSETS = 'src/main/resources/assets/otherside'
DATA = 'src/main/resources/data/otherside'
RATE = 44100
rng = np.random.default_rng(192)


def save_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, ensure_ascii=False, indent=2)
        f.write('\n')


# --- the water: threads of it running down, 32 wide and 32 tall, going on from the bottom to the top ----------------------
def water():
    size = 32
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    deep, mid, pale, light = (86, 158, 208, 110), (128, 194, 230, 150), (182, 226, 246, 190), (240, 251, 255, 230)
    # each thread: where, how wide, from what height and how long; long ones and few, so that her skin shows between them
    threads = [(1, 3, 4, 23), (5, 2, 20, 17), (8, 1, 2, 11), (10, 3, 12, 25), (14, 2, 28, 15), (17, 3, 0, 20), (21, 1, 15, 13), (23, 2, 7, 24), (26, 3, 22, 19), (30, 1, 10, 14)]
    for x, wide, y, long in threads:
        for i in range(wide):
            # the edges of a thread begin later and end sooner than its middle; light falls on its left
            short = 0 if wide == 1 or (wide == 3 and i == 1) or (wide == 2 and i == 0) else 3
            for k in range(short, long - short):
                fall = long - short - 1 - k
                c = light if fall < 2 else pale if fall < 5 or (i == 0 and wide > 1 and k % 11 < 5) else mid if i < 2 else deep
                if k - short < 3:
                    c = deep
                img.putpixel(((x + i) % size, (y + k) % size), c)
    img.save(ASSETS + '/textures/entity/whale_water.png')


# --- sounds ------------------------------------------------------------------------------------------------------------
def band(n, lo, hi):
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spec[(f < lo) | (f > hi)] = 0
    out = np.fft.irfft(spec, n)
    return out / (np.abs(out).max() + 1e-9)


def sea(x, tail=1.6, wet=0.45):
    """The sound in open water: a long, dull echo."""
    n = int(tail * RATE)
    t = np.arange(n) / RATE
    ir = band(n, 60, 1400) * np.exp(-t * 3.2)
    size = len(x) + n
    echo = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)
    echo /= np.abs(echo).max() + 1e-9
    return np.concatenate([x, np.zeros(n)]) * (1 - wet) + echo * wet


def note(points, length, rough=0.0):
    """A moan: a pitch gliding through the points (seconds, hertz), with overtones."""
    n = int(length * RATE)
    t = np.arange(n) / RATE
    f = np.interp(t, [p[0] for p in points], [p[1] for p in points])
    f = np.convolve(np.pad(f, 2000, mode='edge'), np.hanning(4001) / np.hanning(4001).sum(), 'valid')[:n]
    f = f * (1 + 0.012 * np.sin(2 * np.pi * 5.1 * t))
    p = 2 * np.pi * np.cumsum(f) / RATE
    out = np.sin(p) + 0.42 * np.sin(2 * p + 0.5) + 0.2 * np.sin(3 * p) + 0.08 * np.sin(5 * p)
    if rough:
        out *= 1 + rough * np.sin(2 * np.pi * 27 * t)
    env = np.sin(np.pi * np.minimum(1, t / length)) ** 0.6
    return out * env


def song(kind):
    parts = {
        1: [(note([(0, 160), (0.9, 230), (2.0, 120)], 2.0), 0.0), (note([(0, 300), (0.5, 520), (1.1, 430)], 1.1), 2.2), (note([(0, 110), (1.4, 82)], 1.6, 0.35), 3.3)],
        2: [(note([(0, 420), (0.7, 640), (1.0, 380)], 1.1), 0.0), (note([(0, 390), (0.6, 700), (1.0, 420)], 1.0), 1.3), (note([(0, 210), (1.6, 95)], 2.0), 2.4)],
        3: [(note([(0, 95), (1.2, 140), (2.4, 88)], 2.5, 0.3), 0.0), (note([(0, 250), (1.0, 480), (1.5, 610)], 1.6), 2.5)]}[kind]
    n = int(max(at + len(x) / RATE for x, at in parts) * RATE) + 1
    out = np.zeros(n)
    for x, at in parts:
        s = int(at * RATE)
        out[s:s + len(x)] += x
    return sea(out)


def blow(kind):
    n = int(1.7 * RATE)
    t = np.arange(n) / RATE
    burst = band(n, 260, 5200) * np.minimum(1, t / 0.03) * np.exp(-t * 3.6)
    chest = band(n, 60, 320 + 60 * kind) * np.minimum(1, t / 0.05) * np.exp(-t * 4.5)
    # and the breath drawn in after it
    into = band(n, 500, 2300) * np.exp(-((t - 1.12) / 0.16) ** 2) * 0.22
    return burst + 0.9 * chest + into


def surface():
    n = int(3.4 * RATE)
    t = np.arange(n) / RATE
    swell = band(n, 40, 420) * np.minimum(1, t / 0.18) * np.exp(-t * 1.9)
    wash = band(n, 350, 6500) * np.minimum(1, t / 0.12) * np.exp(-t * 1.5) * (1 + 0.5 * band(n, 2, 9))
    out = 0.9 * swell + 0.6 * wash
    for _ in range(60):  # water falling back in drops
        at = 0.5 + 2.4 * rng.random() ** 1.3
        s, m = int(at * RATE), int((0.03 + 0.05 * rng.random()) * RATE)
        m = min(m, n - s)
        tt = np.arange(m) / RATE
        f = 500 + 900 * rng.random()
        out[s:s + m] += 0.16 * np.sin(2 * np.pi * (f * tt + 5000 * tt * tt)) * np.exp(-tt * 60)
    return out * np.minimum(1, (t[-1] - t) / 0.4)


def save_sound(name, data):
    data = (data / np.abs(data).max() * 0.85 * 32767).astype('<i2')
    path = os.path.join(tempfile.gettempdir(), 'whale_' + name + '.wav')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    os.makedirs(ASSETS + '/sounds/whale', exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '4', ASSETS + '/sounds/whale/' + name + '.ogg'], check=True)
    os.remove(path)


def sounds():
    for i in (1, 2, 3):
        save_sound('song%d' % i, song(i))
    for i in (1, 2):
        save_sound('blow%d' % i, blow(i))
    save_sound('surface', surface())
    save_sound('hurt', sea(note([(0, 330), (0.25, 470), (0.8, 170)], 0.9, 0.5), 0.9, 0.35))
    path = ASSETS + '/sounds.json'
    table = json.load(open(path, encoding='utf-8'))
    table['whale.song'] = {'subtitle': 'subtitles.otherside.whale.song', 'sounds': [{'name': 'otherside:whale/song%d' % i, 'stream': True} for i in (1, 2, 3)]}
    table['whale.blow'] = {'subtitle': 'subtitles.otherside.whale.blow', 'sounds': ['otherside:whale/blow1', 'otherside:whale/blow2']}
    table['whale.surface'] = {'subtitle': 'subtitles.otherside.whale.surface', 'sounds': ['otherside:whale/surface']}
    table['whale.hurt'] = {'subtitle': 'subtitles.otherside.whale.hurt', 'sounds': ['otherside:whale/hurt']}
    save_json(path, table)


# --- data ---------------------------------------------------------------------------------------------------------------
def data():
    count = lambda a, b: {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}
    looting = {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}
    save_json(DATA + '/loot_table/entities/humpback_whale.json', {'type': 'minecraft:entity', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:cod', 'functions': [count(3, 7), looting]}]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:bone', 'functions': [count(2, 5), looting]}]},
        {'rolls': 1, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.25}],
         'entries': [{'type': 'minecraft:item', 'name': 'minecraft:nautilus_shell'}]}]})
    # every ocean of the Overworld's kind: the Spirit Dimension and the Hearthlands have the same ones
    save_json(DATA + '/neoforge/biome_modifier/humpback_whale_spawns.json', {
        'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_ocean',
        'spawners': {'type': 'otherside:humpback_whale', 'weight': 3, 'minCount': 1, 'maxCount': 1}})
    save_json(ASSETS + '/models/item/humpback_whale_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
    save_json(ASSETS + '/particles/whale_mist.json', {'textures': ['minecraft:generic_%d' % i for i in range(7, -1, -1)]})


TEXTS = {
    'entity.otherside.humpback_whale': ('Baleia-jubarte', 'Humpback Whale'),
    'item.otherside.humpback_whale_spawn_egg': ('Ovo Gerador de Baleia-jubarte', 'Humpback Whale Spawn Egg'),
    'subtitles.otherside.whale.song': ('Baleia canta', 'Whale sings'),
    'subtitles.otherside.whale.blow': ('Baleia respira', 'Whale blows'),
    'subtitles.otherside.whale.surface': ('Baleia emerge', 'Whale surfaces'),
    'subtitles.otherside.whale.hurt': ('Baleia se machuca', 'Whale hurts'),
}


def texts():
    for i, name in enumerate(('pt_br', 'en_us')):
        path = ASSETS + '/lang/' + name + '.json'
        table = json.load(open(path, encoding='utf-8'))
        for key, value in TEXTS.items():
            table[key] = value[i]
        save_json(path, table)


for part in sys.argv[1:] or ('water', 'sounds', 'data', 'texts'):
    globals()[part]()
