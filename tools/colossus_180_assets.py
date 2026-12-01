"""1.80.0: the words of the hotel, the parkour and the feet that crush.

    python tools/colossus_180_assets.py     (from the project root)

Brings the lang files (pt_br, en_us) up to date: new words are added, changed ones rewritten.
"""
import json

ASSETS = 'src/main/resources/assets/otherside/'

WORDS = {
    'loading.otherside.tip.colossus_isle.0': (
        'O colosso não ataca. Ele dá voltas pela ilha: mantenha distância dos pés dele.',
        'The colossus does not attack. It walks round the isle: keep clear of its feet.'),
    'loading.otherside.tip.colossus_isle.1': (
        'O colosso é sólido da cabeça aos pés. Chegue às costas voando ou subindo o parkour da perna: por dentro tem um hotel.',
        'The colossus is solid from head to foot. Reach its back by flying or by climbing the parkour of its leg: inside it holds a hotel.'),
    'loading.otherside.tip.colossus_isle.2': (
        'Cuidado: quem ficar embaixo de um pé que desce é esmagado.',
        'Beware: whoever is under a foot coming down is crushed.'),
    'message.otherside.colossus.grip': (
        'Segure o botão direito no ar, perto de uma garra, para se agarrar; pule para se impulsionar',
        'Hold the use key in the air near a grip to hang on; jump to push off'),
    'entity.otherside.plaza_merchant.reception': ('Recepcionista', 'Receptionist'),
    'entity.otherside.plaza_merchant.bakery': ('Padeiro', 'Baker'),
    'entity.otherside.plaza_merchant.bar': ('Barman', 'Barkeeper'),
    'entity.otherside.plaza_merchant.sweets': ('Confeiteiro', 'Confectioner'),
}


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
    words()
