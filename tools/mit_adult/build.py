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


# her left arm: the elbow out and back, the hand on the hip (shoulder, elbow and wrist found in the front and the side view)
UPPER = aim((-4.42, -5.55, 2.6), (-.5, .2, -1))
FORE = aim((2.8, -5.2, -3.4), (-.75, .1, -.75))
HAND = aim((1.6, -1.0, -2.7), (.15, 1, -.25))
# her right one hangs, the back of the hand to the front
HAND_D = aim((.70, -4.0, -.15), (-1, -.15, 0))

# name: (parent, pivot, stance)
GROUPS = {
    'raiz': (None, (0, 0, 0), (0, 0, 0)),
    'quadril': ('raiz', (0, 34, 0), (0, 0, 0)),
    'saia': ('quadril', (0, 36.9, 0), (0, 0, 0)),
    'roda': ('saia', (-4.6, 34.0, -4.4), (0, 0, 0)),
    'painel_D': ('saia', (3.4, 36.9, .8), (0, 0, 0)),
    'painel_E': ('saia', (-3.4, 36.9, .8), (0, 0, 0)),
    'tronco': ('quadril', (0, 37.2, 0), (0, 0, 0)),
    'pescoco': ('tronco', (0, 48.2, .4), (0, 0, 0)),
    'cabeca': ('pescoco', (0, 49.9, .5), (0, 0, 0)),
    'palpebras': ('cabeca', (0, 52.9, -2.7), (0, 0, 0)),
    'boca': ('cabeca', (0, 50.7, -2.7), (0, 0, 0)),
    'halo': ('cabeca', (0, 60.6, 4.0), (0, 0, 0)),
    'braco_D': ('tronco', (5.0, 46.7, 1.3), (6, 0, 8)),
    'antebraco_D': ('braco_D', (5.0, 39.0, 1.3), (7, 0, 6)),
    'mao_D': ('antebraco_D', (5.0, 31.9, 1.3), angles_of((turn(6, 0, 8) @ turn(7, 0, 6)).T @ HAND_D)),
    'braco_E': ('tronco', (-5.0, 46.7, 1.3), angles_of(UPPER)),
    'antebraco_E': ('braco_E', (-5.0, 39.0, 1.3), angles_of(UPPER.T @ FORE)),
    'mao_E': ('antebraco_E', (-5.0, 31.9, 1.3), angles_of(FORE.T @ HAND)),
    'chave': ('tronco', (0, 41, 6.8), (0, 0, 0)),
    'coxa_D': ('quadril', (2.4, 31, .1), (0, 0, 0)),
    'canela_D': ('coxa_D', (2.6, 17.4, 0), (0, 0, 0)),
    'pe_D': ('canela_D', (2.35, 4.4, .2), (0, 0, 0)),
    'coxa_E': ('quadril', (-2.4, 31, .1), (0, 0, 0)),
    'canela_E': ('coxa_E', (-2.6, 17.4, 0), (0, 0, 0)),
    'pe_E': ('canela_E', (-2.35, 4.4, .2), (0, 0, 0)),
    'estrelas': ('raiz', (0, 36, 0), (0, 0, 0)),
}



# the joints of the fingers where the sheet shows them: (hand, name): (root, middle, tip, thickness). Unturned they hang straight: an open hand; a
# finger closes by turning about Z alone (toward the palm: - on her right hand, + on her left one)
FINGERS = {
    ('D', 'polegar'): ((7.62, 29.9, -1.65), (7.69, 29.05, -1.94), (7.80, 27.9, -1.92), .36),
    ('D', 'indicador'): ((7.86, 28.1, -1.20), (7.78, 27.15, -1.24), (7.62, 26.3, -0.96), .29),
    ('D', 'medio'): ((8.27, 28.0, -1.22), (8.20, 26.85, -1.32), (8.02, 25.8, -1.08), .30),
    ('D', 'anelar'): ((8.68, 28.0, -1.24), (8.66, 26.8, -1.40), (8.46, 25.7, -1.24), .29),
    ('D', 'minimo'): ((9.08, 28.1, -1.28), (9.12, 27.05, -1.48), (8.94, 26.05, -1.40), .27),
    ('E', 'polegar'): ((-5.45, 36.05, -.55), (-4.92, 36.46, -.62), (-4.12, 36.68, -.74), .35),
    ('E', 'indicador'): ((-4.79, 36.08, -2.46), (-4.30, 35.75, -2.90), (-3.46, 35.16, -3.55), .345),
    ('E', 'medio'): ((-5.11, 35.46, -2.24), (-4.60, 35.12, -2.70), (-3.73, 34.50, -3.37), .345),
    ('E', 'anelar'): ((-5.45, 34.81, -2.05), (-4.96, 34.48, -2.48), (-4.15, 33.91, -3.12), .335),
    ('E', 'minimo'): ((-5.79, 34.21, -1.88), (-5.36, 33.92, -2.26), (-4.65, 33.43, -2.82), .32),
}


def stance_of(group):
    """What the stance does to a place of this group: (turn, shift)."""
    r, t = np.eye(3), np.zeros(3)
    while group:
        group, o, a = GROUPS[group]
        o, m = np.array(o, float), turn(*a)
        r, t = m @ r, m @ (t - o) + o
    return r, t


def joints():
    """Two bones a finger, turned from the open hand into the sheet's pose."""
    for (n, name), (a, b, c, _) in FINGERS.items():
        a, b, c = np.array(a), np.array(b), np.array(c)
        r, t = stance_of('mao_' + n)
        side = r @ (0, 0, -1)  # where the thumb is
        one, two = aim(b - a, side), aim(c - b, side)
        o = (a - t) @ r
        g = '%s_%s' % (name, n)
        GROUPS[g] = ('mao_' + n, tuple(np.round(o, 4)), angles_of(r.T @ one))
        GROUPS[g.replace('_', '_ponta_')] = (g, tuple(np.round(o - (0, np.linalg.norm(b - a), 0), 4)), angles_of(one.T @ two))


joints()

if __name__ == '__main__':
    from figure import hair, head
    from low import write
    from motion import animations
    if 'head' in os.environ.get('PART', 'head'):
        head()
        hair()
    part = os.environ.get('PART', '')  # for a quick look at some pieces: PART=head,sleeves,key
    if part != 'head':
        from clothes import clothes
        clothes(part)
    write(OUT, 'MitMaisVelha', GROUPS, animations(), os.environ.get('PNG'))
