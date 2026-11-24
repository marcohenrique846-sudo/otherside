"""Texts of the 1.54.0 update (the Other Side shader pack button). Run from the repo root:
python tools/otherside_154_lang.py

The pack itself lives in src/main/resources/shaderpacks/otherside (its own lang in shaders/lang).
"""
import json
import os

RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'otherside', 'lang')

TEXTS = {
    'options.otherside.shaderpack': ('Shaders do Other Side', 'Other Side Shaders'),
    'options.otherside.shaderpack.tooltip': (
        'O pacote de shaders do mod para o Iris: sombras de verdade, água com reflexos e ondas, relevo nos blocos, raios de '
        'sol e brilho, feito para combinar com os efeitos do mod. Tem os perfis Simples e Alto nas configurações do pacote '
        '(Opções > Vídeo > Pacotes de Shaders). Ligar escolhe este pacote no Iris.',
        "The mod's shader pack for Iris: real shadows, water with reflections and waves, relief on the blocks, sun rays and "
        "glow, made to suit the mod's effects. It has Simple and High profiles in the pack's settings (Options > Video > "
        'Shader Packs). Turning it on picks this pack in Iris.'),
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
