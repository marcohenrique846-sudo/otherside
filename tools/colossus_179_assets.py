"""1.79.0: the pictures and words of the greater colossus.

    python tools/colossus_179_assets.py     (from the project root; needs numpy and Pillow)

Writes textures/block/colossus_rune.png (the glowing rune cut in its stone), textures/effect/colossus_glow.png (a soft
light, for what is added to the picture) and textures/effect/colossus_mist.png (a soft puff, for what is laid over it),
and brings the lang files (pt_br, en_us) up to date: new words are added, changed ones rewritten, dead ones removed.
"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = 'src/main/resources/assets/otherside/'


def save(array, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(array.astype(np.uint8), 'RGBA').save(path)
    print(path)


def rune():
    """A glyph of straight strokes on a 16 by 16 tile, white at its core with a pale cyan edge; the rest black and clear."""
    strokes = ['................',
               '.......##.......',
               '......#..#......',
               '.....#....#.....',
               '.......##.......',
               '..#....##....#..',
               '..#...####...#..',
               '..####.##.####..',
               '.......##.......',
               '.....#.##.#.....',
               '....#..##..#....',
               '...#...##...#...',
               '.......##.......',
               '.....######.....',
               '................',
               '................']
    out = np.zeros((16, 16, 4))
    core = np.array([[c == '#' for c in row] for row in strokes])
    for y in range(16):
        for x in range(16):
            if core[y, x]:
                out[y, x] = (214, 250, 255, 255)
            elif core[max(0, y - 1):y + 2, max(0, x - 1):x + 2].any():
                out[y, x] = (36, 84, 96, 255)
    save(out, ASSETS + 'textures/block/colossus_rune.png')


def glow():
    n = 64
    y, x = np.mgrid[0:n, 0:n]
    d = np.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
    light = np.clip(1 - d, 0, 1) ** 2.2 + 0.55 * np.clip(1 - d * 3.2, 0, 1)
    light = np.clip(light, 0, 1) * 255
    out = np.dstack([light, light, light, np.full((n, n), 255)])
    save(out, ASSETS + 'textures/effect/colossus_glow.png')


def mist():
    n = 64
    rng = np.random.default_rng(179)
    y, x = np.mgrid[0:n, 0:n]
    d = np.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
    noise = np.zeros((n, n))
    for size, weight in ((6, 0.6), (12, 0.3), (24, 0.1)):
        small = Image.fromarray((rng.random((size, size)) * 255).astype(np.uint8))
        noise += weight * np.asarray(small.resize((n, n), Image.BICUBIC), dtype=float) / 255
    alpha = np.clip(np.clip(1 - d, 0, 1) ** 1.3 * (0.35 + 1.3 * noise), 0, 1) * 255
    white = np.full((n, n), 255)
    save(np.dstack([white, white, white, alpha]), ASSETS + 'textures/effect/colossus_mist.png')


WORDS = {
    'loading.otherside.tip.colossus_isle.1': (
        'O colosso é sólido da cabeça aos pés. Chegue às costas dele voando: lá em cima dá para construir.',
        'The colossus is solid from head to foot. Reach its back by flying: one can build up there.'),
    'loading.otherside.tip.colossus_isle.2': ('Cuidado com os pés: eles empurram quem estiver embaixo.',
                                              'Mind its feet: they shove aside whoever is under them.'),
    'screen.otherside.magic.size.island_colossus': ('Cerca de 400 blocos de comprimento', 'Some 400 blocks long'),
    'message.otherside.colossus.cannot': ('Isso não fica firme nas costas do colosso', 'That will not stay on the colossus'),
    'message.otherside.colossus.full': ('O colosso não aguenta mais blocos', 'The colossus can bear no more blocks'),
    'subtitles.otherside.colossus.breath': ('Respiração do colosso', 'Colossus breathes'),
}
GONE = ('message.otherside.colossus.climb',)


def words():
    for lang, column in (('pt_br', 0), ('en_us', 1)):
        path = ASSETS + 'lang/%s.json' % lang
        with open(path, encoding='utf-8', newline='') as f:
            text = f.read()
        nl = '\r\n' if '\r\n' in text else '\n'
        lines = text.replace('\r\n', '\n').split('\n')

        def line_of(key):
            start = '"%s":' % key
            return next((i for i, line in enumerate(lines) if line.strip().startswith(start)), None)

        added = []
        for key, value in WORDS.items():
            written = '  %s: %s' % (json.dumps(key), json.dumps(value[column], ensure_ascii=False))
            at = line_of(key)
            if at is None:
                added.append(written)
            else:
                lines[at] = written + (',' if lines[at].rstrip().endswith(',') else '')
        for key in GONE:
            at = line_of(key)
            if at is not None:
                del lines[at]
        body = '\n'.join(lines).rstrip()
        assert body.endswith('}')
        body = body[:-1].rstrip().rstrip(',')
        if added:
            body += ',\n' + ',\n'.join(added)
        body += '\n}\n'
        json.loads(body)
        with open(path, 'w', encoding='utf-8', newline='') as f:
            f.write(body.replace('\n', nl))
        print(lang, len(added), 'new words')


if __name__ == '__main__':
    rune()
    glow()
    mist()
    words()
