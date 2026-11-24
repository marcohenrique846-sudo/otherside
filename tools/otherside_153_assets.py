"""Texts of the 1.53.0 update (the cinematic look). Run from the repo root:
python tools/otherside_153_assets.py

The shaders themselves live in src/main/resources/assets/otherside/shaders/{post,program}/cinematic_*.
"""
import json
import os

RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'otherside', 'lang')

TEXTS = {
    'options.otherside.cinematic': ('Visual cinematográfico', 'Cinematic Look'),
    'options.otherside.cinematic.off': ('Desligado', 'Off'),
    'options.otherside.cinematic.simple': ('Simples', 'Simple'),
    'options.otherside.cinematic.high': ('Alto', 'High'),
    'options.otherside.cinematic.off.tooltip': ('O jogo com as cores de sempre.', 'The game with its usual colours.'),
    'options.otherside.cinematic.simple.tooltip': (
        'Cores de filme (sombras um pouco frias, luzes quentes, mais contraste) e uma vinheta suave nas bordas. Leve. '
        'Desligado sozinho enquanto um pacote de shaders do Iris estiver em uso.',
        'Film colours (slightly cool shadows, warm lights, more contrast) and a soft vignette. Light. '
        'Turned off by itself while an Iris shader pack is in use.'),
    'options.otherside.cinematic.high.tooltip': (
        'Tudo do Simples e mais: brilho em volta das luzes (bloom), raios de sol, sombras de contato nos cantos e uma névoa '
        'azulada ao longe. Mais pesado. Desligado sozinho enquanto um pacote de shaders do Iris estiver em uso.',
        'All of Simple and more: a glow round the lights (bloom), sun rays, contact shadows in the corners and a bluish haze '
        'far off. Heavier. Turned off by itself while an Iris shader pack is in use.'),
}


def main():
    for name, idx in (('pt_br.json', 0), ('en_us.json', 1)):
        path = os.path.join(RES, name)
        data = json.load(open(path, encoding='utf-8'))
        for key, value in TEXTS.items():
            data[key] = value[idx]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')
    print(len(TEXTS), 'texts')


if __name__ == '__main__':
    main()
