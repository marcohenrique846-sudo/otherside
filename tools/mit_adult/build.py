"""The grown Mit for Blockbench, after the sheet Marco sent:  python tools/mit_adult/build.py [out.bbmodel]  (needs numpy and Pillow)."""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
OUT = sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/MitMaisVelha.bbmodel'


def turn(x, y, z):
    x, y, z = np.radians([x, y, z])
    rx = np.array([[1, 0, 0], [0, np.cos(x), -np.sin(x)], [0, np.sin(x), np.cos(x)]])
    ry = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    rz = np.array([[np.cos(z), -np.sin(z), 0], [np.sin(z), np.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def angles_of(m):
    return tuple(round(float(v), 2) for v in np.degrees([np.arctan2(m[2, 1], m[2, 2]), -np.arcsin(np.clip(m[2, 0], -1, 1)), np.arctan2(m[1, 0], m[0, 0])]))


def aim(down, front):
    """The turn that lays an arm built hanging (-Y, its front -Z) along `down`, its front as near `front` as may be."""
    y = -np.array(down, float) / np.linalg.norm(down)
    z = -np.array(front, float)
    z = z - y * (z @ y)
    z /= np.linalg.norm(z)
    return np.stack([np.cross(y, z), y, z], 1)


# her left arm: the elbow out and back, the hand on the hip
UPPER = aim((-5.3, -5.6, 2.2), (-.5, .2, -1))
FORE = aim((4.0, -4.9, -3.9), (-.75, .1, -.75))
HAND = aim((2.7, -2.9, -2.1), (-.1, 1, -.35))

# name: (parent, pivot, stance)
GROUPS = {
    'raiz': (None, (0, 0, 0), (0, 0, 0)),
    'quadril': ('raiz', (0, 34, 0), (0, 0, 0)),
    'saia': ('quadril', (0, 36.9, 0), (0, 0, 0)),
    'roda': ('saia', (-4.95, 33.9, -4.6), (0, 0, 0)),
    'tronco': ('quadril', (0, 37.2, 0), (0, 0, 0)),
    'pescoco': ('tronco', (0, 48.2, .4), (0, 0, 0)),
    'cabeca': ('pescoco', (0, 49.9, .5), (0, 0, 0)),
    'palpebras': ('cabeca', (0, 52.9, -2.7), (0, 0, 0)),
    'boca': ('cabeca', (0, 50.7, -2.7), (0, 0, 0)),
    'halo': ('cabeca', (0, 60.9, 4.6), (0, 0, 0)),
    'braco_D': ('tronco', (4.75, 46.7, 0), (2, 0, 9)),
    'antebraco_D': ('braco_D', (5.05, 38.9, 0), (6, 0, 2)),
    'mao_D': ('antebraco_D', (5.05, 31, 0), (0, 0, -4)),
    'braco_E': ('tronco', (-4.75, 46.7, 0), angles_of(UPPER)),
    'antebraco_E': ('braco_E', (-5.05, 38.9, 0), angles_of(UPPER.T @ FORE)),
    'mao_E': ('antebraco_E', (-5.05, 31, 0), angles_of(FORE.T @ HAND)),
    'chave': ('tronco', (0, 41, 6.8), (0, 0, 0)),
    'coxa_D': ('quadril', (2.4, 31, .1), (0, 0, 0)),
    'canela_D': ('coxa_D', (2.6, 17.4, 0), (0, 0, 0)),
    'pe_D': ('canela_D', (2.35, 4.4, .2), (0, 0, 0)),
    'coxa_E': ('quadril', (-2.4, 31, .1), (0, 0, 0)),
    'canela_E': ('coxa_E', (-2.6, 17.4, 0), (0, 0, 0)),
    'pe_E': ('canela_E', (-2.35, 4.4, .2), (0, 0, 0)),
    'estrelas': ('raiz', (0, 36, 0), (0, 0, 0)),
}

if __name__ == '__main__':
    from clothes import clothes
    from figure import hair, head, skin
    from low import write
    from motion import animations
    head()
    skin()
    hair()
    clothes()
    write(OUT, 'MitMaisVelha', GROUPS, animations(), os.environ.get('PNG'))
