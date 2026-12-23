"""Her movements: standing, walking, hovering, speech. Poses are written whole; what the groups' own rest (the T pose) already turns is taken off."""
import numpy as np

from build import GROUPS, STANCE, aim, angles_of, turn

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
    return {g: np.array(STANCE.get(g, r), float) for g, (_, _, r) in GROUPS.items()}


def close(p, n, much, spread=0.0, only=None, thumb=None):
    """Closes the fingers of a hand: 0 open, 1 a fist. much: a number, or one for each of index, middle, ring and little finger."""
    s = 1 if n == 'D' else -1
    much = np.broadcast_to(np.asarray(much, float), (4,))
    for i, (g, m) in enumerate(zip(('indicador', 'medio', 'anelar', 'minimo'), much)):
        if only is None or g in only:
            p['%s_%s' % (g, n)] = np.array((s * spread * (i - 1.4) * -1, 0, -s * 82 * m))
            p['%s_ponta_%s' % (g, n)] = np.array((0, 0, -s * 88 * m))
    if only is None or 'polegar' in only:
        m = much.mean() if thumb is None else thumb
        p['polegar_%s' % n] = np.array((38 - 16 * m, 0, -s * (4 + 34 * m)))
        p['polegar_ponta_%s' % n] = np.array((-14, 0, -s * (6 + 40 * m)))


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
    for i, g in enumerate(('indicador', 'medio', 'anelar', 'minimo')):  # the hanging hand is never quite still
        p[g + '_D'] += (0, 0, -3.0 - 3.0 * wave(t, .18 + .05 * i))
        p[g + '_ponta_D'] += (0, 0, -4.0 - 4.0 * wave(t, .24 + .05 * i))
    p['saia'] += (.35 * wave(t, .15, 2), 0, .4 * wave(t, .2))
    for s, n in ((1, 'D'), (-1, 'E')):
        p['painel_' + n] += (.5 * wave(t, .24, 2), 0, s * (.5 + .5 * wave(t, .3)))
    p['roda'] += (1.0 * wave(t, .25, 2), 0, 2.0 * wave(t, .25))
    p['halo+'] = (0, .25 * wave(t, .1, 2), 0)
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
        close(p, n, np.array((.22, .27, .31, .35)) + .05 * np.sin(T * (u - .25)), thumb=.15)
        p['painel_' + n][:] = (2.2 * wave(t, .3 + .25 * (s < 0)), 0, s * (1.2 + 1.2 * wave(t, .28, 2)))
    c = np.cos(T * t)
    p['quadril'][:] = (0, 4 * c, 2.2 * np.sin(T * t))
    p['tronco'][:] = (-2 + .8 * wave(t, .1, 2), -7 * c, -3.2 * np.sin(T * t))
    p['cabeca'][:] = (1.5 - .8 * wave(t, .15, 2), 3 * c, 1.0 * np.sin(T * t))
    p['saia'][:] = (3.4 + 1.0 * wave(t, .2, 2), 0, -1.0 * wave(t, .12))
    p['roda'][:] = (6 * wave(t, .2, 2), 0, 5 * wave(t, .15))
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
    close(p, 'D', np.array((.06, .12, .18, .24)) + .05 * wave(t, .32), 5, thumb=.05)
    for s, n in ((1, 'D'), (-1, 'E')):
        p['painel_' + n] += (1.6 * wave(t, .33), 0, s * (2 + 1.6 * wave(t, .37)))
    p['saia'][:] = (4.5 + 1.6 * wave(t, .27), 0, 1.0 * wave(t, .2))
    p['roda'][:] = (3 * wave(t, .3), 0, 4 * wave(t, .25))
    p['halo+'] = (0, .4 * wave(t, .2), 0)
    return p


def joints_test(t):
    """Every joint in turn, to see it bend: not for the game."""
    p = {g: np.zeros(3) for g in GROUPS}

    def up(a, b):
        return float(np.sin(np.pi * np.clip((t - a) / (b - a), 0, 1)) ** 2)
    for s, n in ((1, 'D'), (-1, 'E')):
        raised = float(np.interp(t, [0, .06, .62, .70, 1], [0, 1, 1, 0, 0]))
        p['braco_' + n] = np.array((38 * raised, 0, s * (10 + 14 * raised)))
        p['antebraco_' + n] = np.array((78 * raised, 0, 0))
        p['mao_' + n] = np.array((0, 0, s * 30 * (up(.50, .56) - up(.56, .62))))
        close(p, n, [max(up(.08 + .05 * i, .16 + .05 * i), up(.36, .50)) for i in range(4)], 4, thumb=max(up(.28, .36), up(.38, .50)))
        a = up(.70, .85) if s > 0 else up(.82, .97)
        p['coxa_' + n] = np.array((55.0 * a, 0, 0))
        p['canela_' + n] = np.array((-85.0 * a, 0, 0))
        p['pe_' + n] = np.array((25.0 * a, 0, 0))
        p['painel_' + n] = np.array((14.0 * a, 0, s * 8 * a))
    p['cabeca'] = np.array((0, 22 * (up(.62, .78) - up(.80, .96)), 0))
    return p


# ---- the rite: she takes the traveller's atlas and opens it further with her great key (world/AtlasRite holds the same times)
RITE = 13.0


def ease(t, a, b):
    k = float(np.clip((t - a) / (b - a), 0, 1))
    return k * k * (3 - 2 * k)


def past(t, a, b, over=1.4):
    """Eased out, a little too far and back."""
    k = float(np.clip((t - a) / (b - a), 0, 1)) - 1
    return 1 + (over + 1) * k ** 3 + over * k ** 2


#   upper arm, forearm, fingers, thumb side (her right arm, hanging frame: +X outward, -Z forward) and how closed the hand is
ARMS = {
    'offer': ((.30, -1, -.42), (-.12, -.16, -1), (-.10, .10, -1), (1, .05, 0), .10),
    'cradle': ((.34, -1, -.22), (-.52, .10, -1), (-.62, .22, -1), (.9, .2, -.5), .16),
    'raise': ((.55, -.75, -.62), (.10, .72, -1), (-.10, .95, -.5), (.7, .1, .35), .06),
    'spread': ((1, -.42, -.30), (.80, .62, -.62), (.62, .95, -.42), (.5, .0, .8), .05),
    'steady': ((.62, -.62, -.70), (.0, .95, -.80), (-.05, 1, -.40), (.6, .1, .5), .14),
}


def rite(q):
    """Takes the book in both hands, lets it rise, brings the key from her back over it, turns it, and gives the book back."""
    t = q * RITE
    base, p = still(q), still(q)
    for n, s, late in (('D', 1, 0.0), ('E', -1, .10)):
        # (time, pose, how much of it): each arm a beat after the other
        steps = [(0.1, 1.0, 'offer'), (1.7, 2.5, 'cradle'), (3.5, 4.5, 'raise'), (5.0, 6.0, 'spread'), (6.7, 7.2, 'steady'), (7.75, 8.15, 'spread'), (9.3, 10.4, 'cradle'), (10.9, 11.5, 'offer')]
        d = [np.array(v, float) for v in ARMS['offer'][:4]]
        shut, on = .1, 0.0
        for a, b, name in steps:
            k = past(t, a + late, b + late, .9) if name in ('spread', 'offer') else ease(t, a + late, b + late)
            d = [x + (np.array(v, float) - x) * k for x, v in zip(d, ARMS[name][:4])]
            shut += (ARMS[name][4] - shut) * min(k, 1)
        only = ease(t, 0.1 + late, 1.0 + late) * (1 - ease(t, 12.0 + late, 12.9 + late))
        # her left arm leaves her hip only as the book arrives
        if s < 0:
            only = ease(t, .9, 1.8) * (1 - ease(t, 12.0, 12.9))
        d = [np.array((s * x[0], x[1], x[2])) for x in d]
        d[2] = d[2] + (0, .06 * np.sin(T * t / 1.9 + s), 0)
        u = aim(d[0], (-s * .4, 0, -1))
        f = aim(d[1], (-s * .2, .6, -.6))
        h = aim(d[2], d[3])
        want = {'braco_' + n: u, 'antebraco_' + n: u.T @ f, 'mao_' + n: f.T @ h}
        for g, m in want.items():
            p[g] = between(turn(*base[g]), m, only)
        was = {g: p[g].copy() for g in p if g.endswith('_' + n) and g.split('_')[0] in ('indicador', 'medio', 'anelar', 'minimo', 'polegar')}
        close(p, n, np.array((.8, .95, 1.1, 1.25)) * shut + .02 * np.sin(T * t / 2.3), 3, thumb=shut * .8)
        for g in was:
            p[g] = was[g] + (p[g] - was[g]) * only
    look = ease(t, 1.6, 2.6) * (1 - ease(t, 3.6, 4.6))
    high = ease(t, 3.7, 5.0) * (1 - ease(t, 9.4, 10.6))
    jolt = np.exp(-max(t - 7.8, 0) / .35) * (t >= 7.8)
    follow = ease(t, 4.7, 5.6) * (1 - ease(t, 6.2, 6.9))  # her eyes go up with the key, and down with it to the book
    p['cabeca'] = base['cabeca'] * .4 + (-13 * look + 17 * follow - 9 * high * (1 - follow) - 5 * jolt - 4 * ease(t, 10.9, 11.6) * (1 - ease(t, 12.0, 12.9)), 0, 2.5 * look)
    p['tronco'] = base['tronco'] + (3.0 * high - 2.0 * look - 5 * jolt + 2.5 * ease(t, 6.4, 7.1) * (1 - ease(t, 7.3, 7.8)), 0, 0)
    p['raiz+'] = (0, 3.4 * ease(t, 4.2, 6.6) * (1 - ease(t, 9.0, 10.8)) + .4 * high * np.sin(T * t / 2.2), 0)
    # (she leaves the ground: her toes point down)
    air = ease(t, 4.2, 5.6) * (1 - ease(t, 9.6, 10.8))
    for s, n in ((1, 'D'), (-1, 'E')):
        p['pe_' + n] = np.array((-24.0 * air, 0, 0))
        p['canela_' + n] = np.array(((-15.0 if s > 0 else -6.0) * air, 0, 0))
        p['coxa_' + n] = np.array(((7.0 if s > 0 else 2.0) * air, 0, 0))
        gust = ease(t, 7.8, 8.3) * np.exp(-max(t - 8.3, 0) / 1.3)
        p['painel_' + n] = base['painel_' + n] + ((3 + 1.5 * np.sin(T * t / 1.7)) * high + 13 * gust, 0, s * (4 * high + 9 * gust))
    p['saia'] = base['saia'] + (2 * high + 3 * ease(t, 7.8, 8.2) * np.exp(-max(t - 8.2, 0) / 1.0), 0, 0)
    p['halo+'] = (0, .6 * high + .5 * jolt, 0)
    p['halo'] = np.array((4 * high * np.sin(T * t / 2.6), 0, 3 * high * np.sin(T * t / 3.1)))
    # the key: off her back, up and over her head in an arc, upright over the open book, its bit down; in, a turn, and home
    there = ease(t, 4.7, 6.5) * (1 - ease(t, 8.5, 10.2))
    down = past(t, 6.75, 7.15, .8) * (1 - ease(t, 8.05, 8.6))
    spin = np.radians(-16 * ease(t, 7.2, 7.42) + 106 * past(t, 7.42, 7.8, 1.7))
    r, move = np.eye(3), np.zeros(3)
    for g in ('tronco', 'quadril', 'raiz'):
        o = np.array(GROUPS[g][1], float)
        m = turn(*p[g]) if g in p else np.eye(3)
        r, move = m @ r, m @ (move - o) + o + np.array(p.get(g + '+', (0, 0, 0)), float)
    axis = (KEY_TIP - KEY_RING) / np.linalg.norm(KEY_TIP - KEY_RING)
    side = np.cross(axis, (0, 0, 1.0))
    side /= np.linalg.norm(side)
    upright = np.stack([(np.cos(a), 0, np.sin(a)) for a in (spin, spin + np.pi / 2)] + [(0, -1.0, 0)], 1) @ np.stack([side, np.cross(axis, side), axis])
    if np.linalg.det(upright) < 0:
        upright = np.stack([(np.cos(a), 0, -np.sin(a)) for a in (spin, spin + np.pi / 2)] + [(0, -1.0, 0)], 1) @ np.stack([side, np.cross(axis, side), axis])
    w = turn(*between(r, upright, there))
    middle = (KEY_TIP + KEY_RING) / 2
    over = BOOK + (0, np.linalg.norm(KEY_TIP - KEY_RING) / 2 + 13 - 14 * down, 0)
    at = r @ middle + move
    at = at + (over - at) * there + np.array((-10, 26, 6)) * np.sin(np.pi * there)
    p['chave'] = angles(r.T @ w)
    pivot = np.array(GROUPS['chave'][1], float)
    p['chave+'] = tuple(r.T @ (w @ (pivot - middle) + at - move) - pivot)
    return p


# where the open book hovers while the key turns in it (the renderer puts it there: client/renderer/MitOlderRenderer), and the key's two ends as she wears it
BOOK = np.array((0.0, 46.0, -17.0))
KEY_RING, KEY_TIP = np.array((-9.01, 25.63, 8.72)), np.array((13.12, 56.64, 3.58))



def angles(m):
    return np.array(angles_of(m), float)


def between(a, b, k):
    """The turn a part of the way from one to another, the short way."""
    r = a.T @ b
    c = np.clip((np.trace(r) - 1) / 2, -1, 1)
    w = np.arccos(c)
    if w < 1e-5 or k <= 0:
        return angles(a)
    ax = np.array((r[2, 1] - r[1, 2], r[0, 2] - r[2, 0], r[1, 0] - r[0, 1])) / (2 * np.sin(w))
    x = np.array(((0, -ax[2], ax[1]), (ax[2], 0, -ax[0]), (-ax[1], ax[0], 0)))
    w *= k
    return angles(a @ (np.eye(3) + np.sin(w) * x + (1 - np.cos(w)) * x @ x))


def unwound(track):
    """No jump of a whole turn from one key to the next."""
    for part in track.values():
        k = part.get('rotation')
        if k:
            v = np.array([x for _, x in k], float)
            # (the same turn may also be written with the middle angle on the other side: take whichever is nearer)
            for i in range(1, len(v)):
                x, y, z = v[i]
                best = min(((x, y, z), (x + 180, 180 - y, z + 180)), key=lambda o: np.abs((np.array(o) - v[i - 1] + 180) % 360 - 180).sum())
                v[i] = v[i - 1] + (np.array(best) - v[i - 1] + 180) % 360 - 180
            part['rotation'] = [(a, r) for (a, _), r in zip(k, v)]
    return track


OUT, IN = (0, 0, -.52), (0, 0, 0)


def blink(length, times):
    return {'position': [(0, IN)] + [k for t in times for k in ((t, OUT), (t + .13, IN))] + [(length, IN)]}


def animations():
    out = [('parada', 5.0, 'loop', tracks(still, 5.0, 16)), ('andar', 1.2, 'loop', tracks(walk, 1.2, 16, True)), ('flutuar', 4.0, 'loop', tracks(hover, 4.0, 12))]
    out[0][3]['palpebras'] = blink(5.0, (1.1, 3.7, 3.95))
    out[1][3]['palpebras'] = blink(1.2, (.55,))
    out[2][3]['palpebras'] = blink(4.0, (1.6,))
    out.append(('testar_articulacoes', 10.0, 'loop', tracks(joints_test, 10.0, 80)))
    r = tracks(lambda q: rite(min(q, 1 - 1e-9)), RITE, 130)
    for g in GROUPS:  # (the turns of the arms are taken whole, then the rest off them again)
        if 'rotation' in r.get(g, {}):
            rest = np.array(GROUPS[g][2], float)
            full = unwound({g: {'rotation': [(a, np.array(v) + rest) for a, v in r[g]['rotation']]}})[g]['rotation']
            r[g]['rotation'] = [(a, v - rest) for a, v in full]
    r['palpebras'] = {'position': [(0, IN), (2.9, IN), (3.05, OUT), (4.9, OUT), (5.05, IN), (7.75, IN), (7.8, OUT), (8.5, OUT), (8.65, IN), (11.2, IN), (11.3, OUT), (11.43, IN), (RITE, IN)]}
    out.append(('melhorar', RITE, 'once', r))
    # speech, to lay over any of the others
    talk = [(.1, .22), (.34, .5), (.58, .66), (.8, 1.0), (1.1, 1.2), (1.32, 1.5)]
    out.insert(3, ('falar', 2.0, 'loop', {'boca': {'position': [(0, IN)] + [k for a, b in talk for k in ((a, OUT), (b, IN))] + [(2.0, IN)]}, 'palpebras': blink(2.0, (1.6,)),
                                       'cabeca': {'rotation': [(0, (0, 0, 0)), (.5, (-2, 1.5, .8)), (1.1, (1, -1, -.5)), (2.0, (0, 0, 0))]}}))
    return out
