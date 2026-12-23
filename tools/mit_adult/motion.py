"""Her movements: standing, walking, hovering, speech. Poses are written whole; what the groups' own stance already turns is taken off."""
import numpy as np

from build import GROUPS

T = 2 * np.pi
HIP, KNEE, ANKLE = 31.0, 17.4, 4.4


def legs_down(p):
    """How far to lower the root for the lowest point of the two soles to touch the ground."""
    low = 1e9
    for n in 'DE':
        a = np.radians(p['coxa_' + n][0])
        b = a + np.radians(p['canela_' + n][0])
        c = b + np.radians(p['pe_' + n][0])
        ankle = HIP - (HIP - KNEE) * np.cos(a) - (KNEE - ANKLE) * np.cos(b)
        for y, z in ((-4.4, 1.8), (-4.4, -4.8)):
            low = min(low, ankle + y * np.cos(c) - z * np.sin(c) * -1)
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
    """Standing as in the sheet, one hand on the hip: breath, a slow look aside, cloth and wheel after it."""
    p = stance()
    p['tronco'] += (.7 * wave(t, 0, 2), 0, .35 * wave(t))
    p['cabeca'] += (-.9 * wave(t, .08, 2), 3.0 * wave(t, .1), -.7 * wave(t, .1))
    p['braco_D'] += (1.2 * wave(t, .12), 0, .8 + .8 * wave(t, .06, 2))
    p['antebraco_D'] += (1.4 + 1.4 * wave(t, .2), 0, 0)
    p['mao_D'] += (0, 0, 1.5 * wave(t, .27))
    p['braco_E'] += (.4 * wave(t, .06, 2), 0, 0)
    p['saia'] += (.35 * wave(t, .15, 2), 0, .4 * wave(t, .2))
    p['roda'] += (1.0 * wave(t, .25, 2), 0, 2.0 * wave(t, .25))
    p['halo+'] = (0, .25 * wave(t, .1, 2), 0)
    p['estrelas+'] = (0, .7 * wave(t, .3), 0)
    return p


def walk(t):
    p = {g: np.zeros(3) for g in GROUPS}
    for s, n, o in ((1, 'D', 0), (-1, 'E', .5)):
        u = (t + o) % 1
        thigh = 3 + 16 * np.cos(T * u)
        knee = -(6 + 38 * np.exp(-((u - .72) / .13) ** 2) + 5 * np.exp(-((u - .15) / .08) ** 2))
        # flat while it bears her, off the toes at the end, heel first at the start
        flat = -(thigh + knee)
        foot = flat * np.interp(u, [0, .08, .40, .62, .85, 1], [.45, 1, 1, .1, .5, .45]) - 8 * np.exp(-((u - .58) / .07) ** 2)
        p['coxa_' + n][:] = (thigh, 0, -s * 2)
        p['canela_' + n][:] = (knee, 0, 0)
        p['pe_' + n][:] = (foot, 0, s * 1)
        a = -np.cos(T * (u - .03))
        p['braco_' + n][:] = (15 * a, 0, 14 if s > 0 else -21)  # her left hand clear of the wheel
        p['antebraco_' + n][:] = (14 - 8 * np.cos(T * (u - .08)), 0, s * 2)
        p['mao_' + n][:] = (4 * np.sin(T * (u - .2)), 0, -s * 3)
    c = np.cos(T * t)
    p['quadril'][:] = (0, 4 * c, 2.2 * np.sin(T * t))
    p['tronco'][:] = (-2 + .8 * wave(t, .1, 2), -7 * c, -3.2 * np.sin(T * t))
    p['cabeca'][:] = (1.5 - .8 * wave(t, .15, 2), 3 * c, 1.0 * np.sin(T * t))
    p['saia'][:] = (3.4 + 1.0 * wave(t, .2, 2), 0, -1.0 * wave(t, .12))
    p['roda'][:] = (6 * wave(t, .2, 2), 0, 5 * wave(t, .15))
    p['estrelas+'] = (0, .7 * wave(t), 0)
    return p


def hover(t):
    p = stance()
    p['raiz+'] = (0, 6 + 1.3 * wave(t), 0)
    p['tronco'][:] = (2 + .8 * wave(t, .1), 5, -2)
    p['cabeca'][:] = (-3 - wave(t, .15), -6, 3)
    p['coxa_D'][:] = (15 + 2 * wave(t, .1), 0, -2)
    p['canela_D'][:] = (-46 - 3 * wave(t, .16), 0, 0)
    p['pe_D'][:] = (-24, 0, 0)
    p['coxa_E'][:] = (2 + 1.5 * wave(t, .14), 0, 1)
    p['canela_E'][:] = (-12 - 2 * wave(t, .2), 0, 0)
    p['pe_E'][:] = (-27, 0, 0)
    p['braco_D'][:] = (-6 + 2 * wave(t, .1), 0, 34 + 2 * wave(t, .08))
    p['antebraco_D'][:] = (16 + 2 * wave(t, .18), 0, 6)
    p['mao_D'][:] = (0, 0, 12 + 4 * wave(t, .25))
    p['saia'][:] = (4.5 + 1.6 * wave(t, .27), 0, 1.0 * wave(t, .2))
    p['roda'][:] = (3 * wave(t, .3), 0, 4 * wave(t, .25))
    p['estrelas+'] = (0, 6 + .9 * wave(t, .4), 0)
    p['halo+'] = (0, .4 * wave(t, .2), 0)
    return p


OUT, IN = (0, 0, -.52), (0, 0, 0)


def blink(length, times):
    return {'position': [(0, IN)] + [k for t in times for k in ((t, OUT), (t + .13, IN))] + [(length, IN)]}


def animations():
    out = [('parada', 5.0, 'loop', tracks(still, 5.0, 16)), ('andar', 1.2, 'loop', tracks(walk, 1.2, 16, True)), ('flutuar', 4.0, 'loop', tracks(hover, 4.0, 12))]
    out[0][3]['palpebras'] = blink(5.0, (1.1, 3.7, 3.95))
    out[1][3]['palpebras'] = blink(1.2, (.55,))
    out[2][3]['palpebras'] = blink(4.0, (1.6,))
    # speech, to lay over any of the others
    talk = [(.1, .22), (.34, .5), (.58, .66), (.8, 1.0), (1.1, 1.2), (1.32, 1.5)]
    out.append(('falar', 2.0, 'loop', {'boca': {'position': [(0, IN)] + [k for a, b in talk for k in ((a, OUT), (b, IN))] + [(2.0, IN)]}, 'palpebras': blink(2.0, (1.6,)),
                                       'cabeca': {'rotation': [(0, (0, 0, 0)), (.5, (-2, 1.5, .8)), (1.1, (1, -1, -.5)), (2.0, (0, 0, 0))]}}))
    return out
