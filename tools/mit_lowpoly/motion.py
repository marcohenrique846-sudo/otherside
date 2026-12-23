"""Her three movements. Poses are written whole; what the groups' own stance already turns is taken off."""
import numpy as np

from build import GROUPS

T = 2 * np.pi


def legs_down(p):
    """How far to lower the root for the lowest point of the two soles to touch the ground."""
    low = 1e9
    for n in 'DE':
        hip = 31.5
        a = np.radians(p['coxa_' + n][0])
        b = a + np.radians(p['canela_' + n][0])
        c = b + np.radians(p['pe_' + n][0])
        ankle = hip - 9.9 * np.cos(a) - 17.2 * np.cos(b)
        for y, z in ((-4.4, 1.2), (-4.2, -2.6), (-3.9, -5.2)):
            low = min(low, ankle + y * np.cos(c) - z * -np.sin(c) * -1)
    return -low


def tracks(pose, length, n, plant=False):
    """pose(phase) -> {group: (x, y, z)} with 'raiz+' and the like for places."""
    out = {}
    for i in range(n + 1):
        t = i / n
        p = pose(t % 1)
        if plant:
            p['raiz+'] = np.array(p.get('raiz+', (0, 0, 0)), float) + [0, legs_down(p), 0]
        for g, v in p.items():
            if g.endswith('+'):
                out.setdefault(g[:-1], {}).setdefault('position', []).append((t * length, v))
            else:
                out.setdefault(g, {}).setdefault('rotation', []).append((t * length, np.array(v, float) - GROUPS[g][2]))
    return out


def stance():
    return {g: np.array(r, float) for g, (_, _, r) in GROUPS.items()}


def wave(t, late=0.0, times=1):
    return np.sin(T * (t * times - late))


def still(t):
    """Standing as in the drawing: breath, a sway, hair and cloth after it."""
    p = stance()
    p['tronco'] += (.9 * wave(t, 0, 2), 0, .5 * wave(t))
    p['cabeca'] += (-1.1 * wave(t, .08, 2), 3.0 * wave(t, .1), -.7 * wave(t, .1))
    for s, n in ((1, 'D'), (-1, 'E')):
        p['braco_' + n] += (1.2 * wave(t, .10 + .05 * s), 0, s * (1.0 + 1.0 * wave(t, .06, 2)))
        p['antebraco_' + n] += (1.6 + 1.6 * wave(t, .18 + .05 * s), 0, 0)
        p['mao_' + n] += (0, 0, s * 1.5 * wave(t, .25))
        p['mecha_' + n] += (1.2 * wave(t, .2), 0, 1.3 * wave(t, .15 + .04 * s))
    p['cabelo_tras'] += (1.0 * wave(t, .2, 2), 0, 1.4 * wave(t, .22))
    p['saia'] += (.8 * wave(t, .15, 2), 0, .9 * wave(t, .2))
    p['halo+'] = (0, .25 * wave(t, .1, 2), 0)
    p['estrelas+'] = (0, .7 * wave(t, .3), 0)
    return p


def walk(t):
    p = {g: np.zeros(3) for g in GROUPS}
    for s, n, o in ((1, 'D', 0), (-1, 'E', .5)):
        u = (t + o) % 1
        thigh = 5 + 21 * np.cos(T * u)
        swing = np.exp(-((u - .72) / .13) ** 2)
        knee = -(7 + 44 * swing + 6 * np.exp(-((u - .15) / .08) ** 2))
        # flat while it bears her, off the toes at the end, heel first at the start
        flat = -(thigh + knee)
        foot = flat * np.interp(u, [0, .08, .40, .62, .85, 1], [.45, 1, 1, .1, .5, .45]) - 8 * np.exp(-((u - .58) / .07) ** 2)
        p['coxa_' + n][:] = (thigh, 0, -s * 5)
        p['canela_' + n][:] = (knee, 0, s * 1)
        p['pe_' + n][:] = (foot, 0, s * 2)
        a = -np.cos(T * (u - .03))
        p['braco_' + n][:] = (17 * a, 0, s * 13)
        p['antebraco_' + n][:] = (14 - 9 * np.cos(T * (u - .08)), 0, s * 2)
        p['mao_' + n][:] = (4 * np.sin(T * (u - .2)), 0, -s * 3)
        p['mecha_' + n][:] = (2.5 * wave(t, .15, 2), 0, 1.5 * wave(t, .1))
    c = np.cos(T * t)
    p['quadril'][:] = (0, 6 * c, 3.2 * np.sin(T * t))
    p['tronco'][:] = (-2 + .8 * wave(t, .1, 2), -10 * c, -4.6 * np.sin(T * t))
    p['cabeca'][:] = (1.5 - .8 * wave(t, .15, 2), 4 * c, 1.4 * np.sin(T * t))
    p['cabelo_tras'][:] = (-5 + 2.2 * wave(t, .22, 2), 0, 2.5 * wave(t, .15))
    p['saia'][:] = (-3 + 1.8 * wave(t, .2, 2), 0, -1.8 * wave(t, .12))
    p['estrelas+'] = (0, .7 * wave(t), 0)
    return p


def hover(t):
    p = stance()
    p['raiz+'] = (0, 6 + 1.3 * wave(t), 0)
    p['quadril'][:] = (0, 0, 0)
    p['tronco'][:] = (2 + .8 * wave(t, .1), 6, -2)
    p['cabeca'][:] = (-3 - wave(t, .15), -7, 3)
    p['coxa_D'][:] = (27 + 2 * wave(t, .1), 0, -4)
    p['canela_D'][:] = (-48 - 3 * wave(t, .16), 0, 0)
    p['pe_D'][:] = (-24, 0, 0)
    p['coxa_E'][:] = (2 + 1.5 * wave(t, .14), 0, 1)
    p['canela_E'][:] = (-12 - 2 * wave(t, .2), 0, 0)
    p['pe_E'][:] = (-27, 0, 0)
    p['braco_D'][:] = (-8 + 2 * wave(t, .1), 0, 34 + 2 * wave(t, .08))
    p['antebraco_D'][:] = (16 + 2 * wave(t, .18), 0, 6)
    p['mao_D'][:] = (0, 0, 12 + 4 * wave(t, .25))
    p['braco_E'][:] = (34 + 2 * wave(t, .13), 0, -30 - 2 * wave(t, .1))
    p['antebraco_E'][:] = (40 + 3 * wave(t, .2), 0, -8)
    p['mao_E'][:] = (12 + 4 * wave(t, .28), 0, -6)
    p['cabelo_tras'][:] = (-7 + 3 * wave(t, .3), 0, 2 * wave(t, .2))
    p['saia'][:] = (-6 + 2.5 * wave(t, .27), 0, 1.5 * wave(t, .2))
    p['mecha_D'][:] = p['mecha_E'][:] = (3 * wave(t, .25), 0, 1.5 * wave(t, .2))
    p['estrelas+'] = (0, 6 + .9 * wave(t, .4), 0)
    p['halo'][:] = (0, 0, 360 * t if t else 0)
    return p


OUT, IN = (0, 0, -.52), (0, 0, 0)


def blink(length, times):
    return {'position': [(0, IN)] + [k for t in times for k in ((t, OUT), (t + .13, IN))] + [(length, IN)]}


def animations():
    out = [('parada', 5.0, 'loop', tracks(still, 5.0, 16)), ('andar', 1.2, 'loop', tracks(walk, 1.2, 16, True)), ('flutuar', 4.0, 'loop', tracks(hover, 4.0, 12))]
    # the halo's turn ends where it began, a twelfth further on: the same figure
    halo = out[2][3]['halo']['rotation']
    halo[:] = [(0, (0, 0, 0)), (4.0, (0, 0, 90))]
    out[0][3]['palpebras'] = blink(5.0, (1.1, 3.7, 3.95))
    out[1][3]['palpebras'] = blink(1.2, (.55,))
    out[2][3]['palpebras'] = blink(4.0, (1.6,))
    # speech, to lay over any of the others
    talk = [(.1, .22), (.34, .5), (.58, .66), (.8, 1.0), (1.1, 1.2), (1.32, 1.5)]
    out.append(('falar', 2.0, 'loop', {'boca': {'position': [(0, IN)] + [k for a, b in talk for k in ((a, OUT), (b, IN))] + [(2.0, IN)]}, 'palpebras': blink(2.0, (1.6,)),
                                       'cabeca': {'rotation': [(0, (0, 0, 0)), (.5, (-2, 1.5, .8)), (1.1, (1, -1, -.5)), (2.0, (0, 0, 0))]}}))
    return out
