"""1.89.0: the light one is reborn in, in the Hearthlands (the circle on the ground and the pillar, drawn additive, so
black is nothing), and the texts of the world cards. Run from the project root after tools/hearth_188_assets.py."""
import json
import math
import os

from PIL import Image

R = 'src/main/resources'
A = R + '/assets/otherside'


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def glow():
    """64x64: a soft glow, a bright ring, an inner ring of rune marks; additive, so the colour is the light itself."""
    n = 64
    img = Image.new('RGBA', (n, n), (0, 0, 0, 255))
    c = (n - 1) / 2.0
    for y in range(n):
        for x in range(n):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy) / c
            ang = math.atan2(dy, dx)
            v = max(0.0, 1.0 - r) ** 1.6 * 0.55
            v += math.exp(-((r - 0.86) / 0.035) ** 2) * 0.95
            v += math.exp(-((r - 0.62) / 0.025) ** 2) * 0.6
            # rune marks between the rings: twelve short strokes
            k = (ang / (2 * math.pi) * 12) % 1.0
            if 0.66 < r < 0.82 and (0.42 < k < 0.58):
                v += 0.7 if (int((r - 0.66) / 0.04) % 2 == 0 or 0.47 < k < 0.53) else 0.0
            v = min(1.0, v)
            q = round(v * 8) / 8.0  # stepped, like the pixel art round it
            img.putpixel((x, y), (int(220 * q), int(245 * q), int(255 * q), 255))
    return img


def beam():
    """16x64: bright in the middle, soft to the sides, fading towards the top."""
    w, h = 16, 64
    img = Image.new('RGBA', (w, h), (0, 0, 0, 255))
    for y in range(h):
        up = 1.0 - y / (h - 1.0)  # 1 at the top row (v = 0)
        fade = (1.0 - up) ** 0.7
        for x in range(w):
            d = abs(x - (w - 1) / 2.0) / ((w - 1) / 2.0)
            v = (1.0 - d ** 1.5) * fade
            v += (1.0 - d) ** 6 * 0.5 * fade
            v = min(1.0, max(0.0, v))
            q = round(v * 10) / 10.0
            img.putpixel((x, y), (int(235 * q), int(250 * q), int(255 * q), 255))
    return img


save(glow(), A + '/textures/misc/rebirth_glow.png')
save(beam(), A + '/textures/misc/rebirth_beam.png')

TEXTS = {
    'screen.otherside.worlds.title': ('Escolha o seu mundo', 'Choose your world'),
    'screen.otherside.worlds.hint': ('Clique numa carta · Esc para ficar onde está', 'Click a card · Esc to stay where you are'),
    'screen.otherside.worlds.overworld': ('Overworld', 'Overworld'),
    'screen.otherside.worlds.hearthlands': ('Terras do Lar', 'The Hearthlands'),
    'screen.otherside.worlds.type': ('Mundo', 'World'),
    'screen.otherside.worlds.overworld.text': (
        'O mundo de sempre: as suas casas, os seus baús e a Dimensão Espiritual por trás de tudo.',
        'The world you know: your homes, your chests, and the Spirit Dimension behind it all.'),
    'screen.otherside.worlds.hearthlands.text': (
        'Um mundo novo de vilas que crescem, bosques violeta e cristais. Lá se renasce da luz.',
        'A new world of growing villages, violet woods and crystals. There one is reborn from light.'),
    'screen.otherside.worlds.here': ('Você está aqui', 'You are here'),
    'screen.otherside.worlds.enter': ('Entrar', 'Enter'),
}

for i, name in enumerate(('pt_br', 'en_us')):
    path = A + '/lang/%s.json' % name
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    for key, value in TEXTS.items():
        lang[key] = value[i]
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(lang, f, ensure_ascii=False, indent=2)
        f.write('\n')
print('ok')
