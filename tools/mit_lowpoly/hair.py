"""Long white hair in big folded locks that turn pale blue toward their tips."""
import numpy as np

from body import GOLD, GLOW, HAIR, angles, around
from low import LIGHT, PI, Mesh, arr, catmull, gem, grid, lerp_rows, star, tube, unit

C = arr(0, 54.6, .1)
MIST = ('#FCFEFF', '#EDF4FF', '#C8D3F7', '#A2ABE4')
TIP = ('#EAF7FF', '#D6EAFF', '#B0C8F4', '#8E9FE0')
UNDER = ('#DDE0F8', '#CDD1F2', '#AFB3E4', '#9296D2')
#        y   half width front back
CAP = [(59.45, .3, .3, .35), (59.2, 1.45, 1.4, 1.65), (58.5, 2.45, 2.35, 2.8), (57.5, 3.1, 3.0, 3.5), (56.2, 3.42, 3.35, 3.85), (54.8, 3.5, 3.45, 3.9), (53, 3.42, 3.4, 3.75), (51, 3.1, 3.2, 3.4),
       (49, 2.8, 3.1, 3.2)]


def strand(n):
    """Hair shades sooner than cloth, so each lock shows its two sides."""
    d = float(np.dot(n, LIGHT))
    return 0 if d > .62 else 1 if d > .22 else 2 if d > -.45 else 3


def scalp_at(a, y, off):
    x, f, b = lerp_rows(CAP, [y])[0]
    return around(np.array([a]), x + off, f + off, b + off, y=y, square=.96)[0]


def lock(name, group, path, width, thick, n=8, taper=(.55, .95, 1, .8, 0), fade=.55):
    """A folded blade: a ridge along its middle, flat behind. fade: where it begins to turn blue."""
    p = catmull(path, n)
    t = np.linspace(0, 1, n)
    w = np.interp(t, np.linspace(0, 1, len(taper)), taper)
    w[-1] = .02
    up = unit((p - C) * [1, .2, 1])

    def tone(q):
        k = t[np.argmin(np.linalg.norm(p - q, axis=1))]
        return HAIR if k < fade else MIST if k < fade + (1 - fade) * .55 else TIP
    Mesh(name, group).solid(tube(p, w * width, w * thick, sides=4, up=up), tone, level=strand)


def scalp():
    ys = [59.45, 59.2, 58.5, 57.5, 56.2]
    a = angles(14)
    v = np.array([[scalp_at(x, y, 0) for x in a] for y in ys]).reshape(-1, 3)
    f = grid(len(ys), 14, True) + [(k, (k + 1) % 14, len(v)) for k in range(14)]
    Mesh('Cabelo topo', 'cabeca').solid((np.vstack([v, [0, 59.5, 0]]), f), UNDER, C, strand)
    a = np.linspace(PI * .46, PI * 1.54, 9)
    ys = [56.2, 54.8, 53, 51, 49]
    v = np.array([[scalp_at(x, y, 0) for x in a] for y in ys]).reshape(-1, 3)
    Mesh('Cabelo nuca', 'cabeca').solid((v, grid(len(ys), 9, False)), UNDER, C, strand)


def fringe():
    # from the crown, a little to her left, over the brow; each sweeps outward at its tip
    for a0, a1, y, w, off in ((.10, .02, 54.35, .74, .42), (-.30, -.36, 55.05, .80, .30), (.42, .40, 55.0, .80, .30), (-.62, -.74, 54.9, .84, .36), (.74, .80, 54.8, .84, .36),
                              (-.98, -1.14, 53.6, .84, .28), (1.08, 1.20, 53.4, .84, .28)):
        s = scalp_at(a1, y, off)
        tip = s + arr(-np.sign(a1 if abs(a1) > .1 else .5) * .28, -.05, .04)
        lock('Franja', 'cabeca', [scalp_at(a0 * .8, 59.3, .06), scalp_at(a0 * .95, 58.3, off), scalp_at(a0, 57.1, off + .10), scalp_at((a0 + a1) / 2, 55.9, off + .06), tip], w, .26, 9, (.5, .95, 1.08, .80, 0), .74)
    for a0, y in ((-.12, 55.3), (.24, 55.5), (-.48, 55.35), (.58, 55.3)):
        lock('Franja fina', 'cabeca', [scalp_at(a0, 57.6, .12), scalp_at(a0, 56.6, .30), scalp_at(a0 + .05, y, .26)], .42, .16, 5, (.8, 1, .7, 0), .5)
    # over the crown and the sides of the head
    for a0 in np.linspace(1.55, 2 * PI - 1.55, 9):
        lock('Cabelo coroa', 'cabeca', [scalp_at(a0, 59.35, .04), scalp_at(a0, 58.3, .24), scalp_at(a0, 56.6, .34), scalp_at(a0, 54.4, .36), scalp_at(a0, 51.6, .30)], 1.12, .26, 8, (.45, .95, 1.1, 1.0, .2), 1.1)
    for s in (1, -1):
        g = 'mecha_' + ('D' if s > 0 else 'E')
        # beside the face: a wide lock that bends in at the jaw and out again over the bare shoulder
        lock('Mecha frente', g, [(s * 2.2, 58.4, -1.5), (s * 3.45, 56.6, -1.75), (s * 3.75, 54.0, -1.9), (s * 3.25, 51.0, -2.3), (s * 3.0, 48.4, -3.2), (s * 3.5, 45.4, -3.9), (s * 3.1, 42.2, -4.1)],
             .86, .36, 12, (.5, .95, 1, .9, .85, .6, 0))
        lock('Mecha frente 2', g, [(s * 2.6, 58.0, -.7), (s * 3.8, 56.0, -.9), (s * 4.1, 53.2, -1.0), (s * 3.8, 50.4, -1.4), (s * 4.3, 47.4, -2.4), (s * 5.0, 45.6, -2.6)], .74, .32, 10, (.5, .95, 1, .8, 0))
        lock('Mecha fina', g, [(s * 2.9, 55.8, -2.1), (s * 3.15, 53.6, -2.45), (s * 2.65, 51.4, -2.75), (s * 2.75, 49.8, -2.9)], .34, .18, 7)
    lock('Antena', 'cabeca', [(0, 59.4, -.2), (-.1, 60.7, -.2), (-.9, 61.6, -.5), (-2.0, 61.1, -.8)], .26, .16, 8, (.8, 1, .9, .6, 0))
    lock('Antena 2', 'cabeca', [(.1, 59.4, 0), (.4, 60.3, 0), (1.2, 60.6, -.2)], .20, .13, 6, (.8, 1, .9, .6, 0))
    # a star pin at her left temple
    q = scalp_at(1.02, 56.0, .85)
    out = unit((q - C) * [1, 0, 1])
    Mesh('Presilha', 'cabeca').solid(star(q, out, .95, 4, .42), GOLD)
    Mesh('Presilha pedra', 'cabeca').solid(gem(q + out * .16, out, .30, .6), GLOW)
    q = scalp_at(1.28, 55.0, .75)
    Mesh('Presilha 2', 'cabeca').solid(star(q, unit((q - C) * [1, 0, 1]), .55, 4, .42), GOLD)


def back():
    """Down the back in three layers of long waves."""
    rng = np.random.default_rng(11)
    for layer, (count, spread, y1, out, w, y0) in enumerate(((8, 1.42, 29.5, 4.6, 1.45, 55.5), (7, 1.15, 34.5, 5.3, 1.40, 56.8), (5, .80, 39.5, 5.6, 1.35, 57.8))):
        for k in range(count):
            t = k / (count - 1) * 2 - 1
            a = t * spread
            s, c = np.sin(a), np.cos(a)
            end = y1 + rng.uniform(-1.5, 1.5) + abs(t) * 2.5
            h = y0 - end
            bend = .55 * (1 if k % 2 else -1)
            side = arr(c, 0, -s)
            line = [(s * 3.2, y0, .4 + c * 3.2), (s * 3.9, y0 - h * .16, .5 + c * 3.6), (s * 3.7, y0 - h * .34, .9 + c * 3.2), (s * 4.3, y0 - h * .55, 1.4 + c * out * .72), (s * 5.0, y0 - h * .78, 1.9 + c * out * .92), (s * 5.0, end, 2.3 + c * out * 1.1)]
            line = [np.array(q) + side * bend * f for q, f in zip(line, (0, 0, .7, -.7, .8, -1.2))]
            lock('Cabelo longo %d' % (layer + 1), 'cabelo_tras', line, w, .46, 11, (.6, 1, .95, 1, 1.05, .8, 0), .70)


def hair():
    scalp()
    fringe()
    back()
