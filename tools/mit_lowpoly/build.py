"""The older Mit, low poly, for Blockbench:  python tools/mit_lowpoly/build.py [out.bbmodel]  (needs numpy and Pillow)."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from body import ARM_X, head  # noqa: E402
from hair import hair  # noqa: E402
from low import write  # noqa: E402
from outfit import outfit  # noqa: E402

OUT = sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/MitMaisVelha.bbmodel'

# name: (parent, pivot, the walking stance of the drawing)
GROUPS = {
    'raiz': (None, (0, 0, 0), (0, 0, 0)),
    'quadril': ('raiz', (0, 34.5, 0), (0, 0, 2.5)),
    'saia': ('quadril', (0, 36.8, 0), (0, 0, 0)),
    'tronco': ('quadril', (0, 37.5, 0), (0, 0, -4)),
    'pescoco': ('tronco', (0, 48.8, .3), (0, 0, 1)),
    'cabeca': ('pescoco', (0, 50.8, .2), (0, 0, 1.5)),
    'palpebras': ('cabeca', (0, 53.75, -3), (0, 0, 0)),
    'boca': ('cabeca', (0, 51.7, -3), (0, 0, 0)),
    'mecha_D': ('cabeca', (2.6, 57, -1.2), (0, 0, 0)),
    'mecha_E': ('cabeca', (-2.6, 57, -1.2), (0, 0, 0)),
    'cabelo_tras': ('cabeca', (0, 56, 2), (0, 0, 0)),
    'halo': ('cabeca', (0, 57.4, 2.6), (0, 0, 0)),
    'braco_D': ('tronco', (ARM_X - .3, 46.8, 0), (4, 0, 13)),
    'antebraco_D': ('braco_D', (ARM_X, 39, 0), (8, 0, 3)),
    'mao_D': ('antebraco_D', (ARM_X, 30.8, 0), (0, 0, -4)),
    'braco_E': ('tronco', (-ARM_X + .3, 46.8, 0), (-3, 0, -12)),
    'antebraco_E': ('braco_E', (-ARM_X, 39, 0), (10, 0, -3)),
    'mao_E': ('antebraco_E', (-ARM_X, 30.8, 0), (0, 0, 5)),
    'chave': ('tronco', (0, 40, 7), (0, 0, 0)),
    'coxa_D': ('quadril', (3.1, 31.5, .2), (13, 0, -7)),
    'canela_D': ('coxa_D', (2.35, 21.6, 0), (-12, 0, 1)),
    'pe_D': ('canela_D', (1.9, 4.4, .3), (-1, 0, 3.5)),
    'coxa_E': ('quadril', (-3.1, 31.5, .2), (-5, 0, 0)),
    'canela_E': ('coxa_E', (-2.35, 21.6, 0), (-11, 0, 0)),
    'pe_E': ('canela_E', (-1.9, 4.4, .3), (10, 8, -2.5)),
    'estrelas': ('raiz', (0, 36, 0), (0, 0, 0)),
}

if __name__ == '__main__':
    from motion import animations
    head()
    hair()
    outfit()
    write(OUT, 'MitMaisVelha', GROUPS, animations(), os.environ.get('PNG'))
