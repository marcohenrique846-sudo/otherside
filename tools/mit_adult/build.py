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

# name: (parent, pivot, rest). At rest she stands in a T: her arms, built hanging, are turned straight out, the palms down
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
    'braco_D': ('tronco', (5.0, 46.7, 1.3), (0, 0, 90)),
    'antebraco_D': ('braco_D', (5.0, 39.0, 1.3), (0, 0, 0)),
    'mao_D': ('antebraco_D', (5.0, 31.9, 1.3), (0, 0, 0)),
    'braco_E': ('tronco', (-5.0, 46.7, 1.3), (0, 0, -90)),
    'antebraco_E': ('braco_E', (-5.0, 39.0, 1.3), (0, 0, 0)),
    'mao_E': ('antebraco_E', (-5.0, 31.9, 1.3), (0, 0, 0)),
    'chave': ('tronco', (0, 41, 6.8), (0, 0, 0)),
    'coxa_D': ('quadril', (2.4, 31, .1), (0, 0, 0)),
    'canela_D': ('coxa_D', (2.6, 17.4, 0), (0, 0, 0)),
    'pe_D': ('canela_D', (2.35, 4.4, .2), (0, 0, 0)),
    'coxa_E': ('quadril', (-2.4, 31, .1), (0, 0, 0)),
    'canela_E': ('coxa_E', (-2.6, 17.4, 0), (0, 0, 0)),
    'pe_E': ('canela_E', (-2.35, 4.4, .2), (0, 0, 0)),
    'estrelas': ('raiz', (0, 36, 0), (0, 0, 0)),
}

# how Marco's sheet shows her: what differs from the rest
STANCE = {
    'braco_D': (6, 0, 8), 'antebraco_D': (7, 0, 6), 'mao_D': angles_of((turn(6, 0, 8) @ turn(7, 0, 6)).T @ HAND_D),
    'braco_E': angles_of(UPPER), 'antebraco_E': angles_of(UPPER.T @ FORE), 'mao_E': angles_of(FORE.T @ HAND),
}

# a finger, from the wrist: (down, toward the thumb's side), first and second bone, thickness; and how far each hand of the sheet closes it.
# Unturned they hang straight: an open hand. A finger closes by turning about Z alone (toward the palm: - on her right hand, + on her left one)
FINGERS = {
    'indicador': ((2.22, .70), 1.05, .95, .270, (9, 14), (38, 46)),
    'medio': ((2.32, .23), 1.15, 1.05, .280, (13, 17), (42, 50)),
    'anelar': ((2.26, -.24), 1.06, .98, .265, (17, 20), (46, 54)),
    'minimo': ((2.10, -.68), .86, .82, .235, (21, 24), (50, 58)),
}
THUMB = ((.98, .74), .95, .86, .300)


def stance_of(group):
    """What the sheet's stance does to a place of this group: (turn, shift)."""
    r, t = np.eye(3), np.zeros(3)
    while group:
        name = group
        group, o, a = GROUPS[name]
        o, m = np.array(o, float), turn(*STANCE.get(name, a))
        r, t = m @ r, m @ (t - o) + o
    return r, t


def joints():
    """Two bones a finger."""
    for n, s in (('D', 1), ('E', -1)):
        _, (x, y, z), _ = GROUPS['mao_' + n]
        for name, (at, a, b, _, right, left) in FINGERS.items():
            g = '%s_%s' % (name, n)
            GROUPS[g] = ('mao_' + n, (x, round(y - at[0], 4), round(z - at[1], 4)), (0, 0, 0))
            GROUPS[g.replace('_', '_ponta_')] = (g, (x, round(y - at[0] - a, 4), round(z - at[1], 4)), (0, 0, 0))
            one, two = right if s > 0 else left
            STANCE[g], STANCE[g.replace('_', '_ponta_')] = (0, 0, -s * one), (0, 0, -s * two)
        at, a, b, _ = THUMB
        g = 'polegar_' + n
        GROUPS[g] = ('mao_' + n, (x - s * .12, round(y - at[0], 4), round(z - at[1], 4)), (40, 0, 0))
        GROUPS['polegar_ponta_' + n] = (g, (x - s * .12, round(y - at[0] - a, 4), round(z - at[1], 4)), (-14, 0, 0))
        STANCE[g], STANCE['polegar_ponta_' + n] = ((30, 0, -s * 12), (-14, 0, -s * 10)) if s > 0 else ((38, 0, -s * 6), (-10, 0, -s * 8))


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
