"""Long white hair in faceted locks."""
import numpy as np

from body import HAIR, HEAD, angles, around
from low import LIGHT, PI, Mesh, arr, catmull, grid, lerp_rows, tube, unit

C = arr(0, 54.6, .1)


def strand(n):
    """Hair shades sooner than cloth, so each lock shows its two sides."""
    d = float(np.dot(n, LIGHT))
    return 0 if d > .74 else 1 if d > .34 else 2 if d > -.38 else 3


def lock(name, group, path, width, thick, n=6, taper=(.75, 1, .92, .7, 0), sides=4):
    p = catmull(path, n)
    t = np.linspace(0, 1, n)
    w = np.interp(t, np.linspace(0, 1, len(taper)), taper)
    w[-1] = max(w[-1], .02)
    up = unit((p - C) * [1, .25, 1])
    Mesh(name, group).solid(tube(p, w * width, w * thick, sides=sides, up=up), HAIR, level=strand)


def scalp():
    """The cap: whole over the crown, open round the face."""
    rows = [(59.35, 1.1, 1.1, 1.3), (58.75, 2.35, 2.25, 2.7), (57.6, 3.2, 3.15, 3.6), (56.2, 3.5, 3.45, 3.9)]
    a = angles(14)
    v = np.stack([around(a, x, f, b, y=y, square=.94) for y, x, f, b in rows]).reshape(-1, 3)
    n = len(a)
    f = grid(len(rows), n, True) + [(k, (k + 1) % n, len(v)) for k in range(n)]
    Mesh('Cabelo topo', 'cabeca').solid((np.vstack([v, [0, 59.55, .1]]), f), HAIR, C, strand)
    a = np.linspace(PI * .40, PI * 1.60, 11)
    rows = [(56.2, 3.5, 3.45, 3.9), (54.4, 3.6, 3.5, 4.0), (52.4, 3.45, 3.3, 3.8), (50.0, 3.1, 2.9, 3.3)]
    v = np.stack([around(a, x, f, b, y=y, square=.94) for y, x, f, b in rows]).reshape(-1, 3)
    Mesh('Cabelo nuca', 'cabeca').solid((v, grid(len(rows), len(a), False)), HAIR, C, strand)


def fringe():
    def bang(x0, x1, y1, w, push=0.0):
        s = np.sqrt(max(1 - (x1 / 3.75) ** 2, .05))
        lock('Franja', 'cabeca', [(x0 * .40, 59.3, -.8), (x0 * .92, 58.15, -2.95 * np.sqrt(max(1 - (x0 / 3.6) ** 2, .1)) - .25), (x1 * .97, 56.2, -3.55 * s - .1 - push), (x1, y1, -3.5 * s - .02 - push)],
             w, .24, 7, (.7, 1, 1.08, .78, 0))
    # longest beside the face, parted a little to her left, the eyes left free
    for x0, x1, y, w, z in ((-.3, .05, 54.25, .74, .16), (.75, 1.0, 55.0, .80, .06), (-1.15, -.95, 55.05, .80, .06), (1.75, 1.95, 54.95, .84, .12), (-2.0, -1.95, 55.0, .84, .12),
                            (2.6, 2.85, 53.7, .74, .05), (-2.7, -2.85, 53.75, .74, .05)):
        bang(x0, x1, y, w, z)
    for s in (1, -1):
        g = 'mecha_' + ('D' if s > 0 else 'E')
        lock('Mecha frente', g, [(s * 2.3, 57.8, -1.5), (s * 3.45, 56.0, -1.9), (s * 3.55, 52.5, -2.1), (s * 3.2, 48.8, -3.1), (s * 3.35, 45.5, -3.9), (s * 2.9, 42.6, -4.2)], .62, .36, 8)
        lock('Mecha frente 2', g, [(s * 2.6, 57.4, -.9), (s * 3.75, 55.6, -1.2), (s * 3.85, 52.0, -1.5), (s * 3.8, 49.0, -2.5), (s * 4.1, 46.6, -3.3)], .55, .34, 7)
        lock('Mecha lado', 'cabeca', [(s * 2.6, 57.5, 0), (s * 3.85, 55.3, -.1), (s * 3.95, 52.3, .2), (s * 3.75, 49.6, .9)], .95, .38, 6)
    # two that stand up
    lock('Antena', 'cabeca', [(0, 59.2, -.2), (-.1, 60.6, -.2), (-.9, 61.5, -.5), (-1.9, 61.1, -.8)], .20, .15, 7, (1, 1, .9, .6, 0))
    lock('Antena 2', 'cabeca', [(.1, 59.2, 0), (.4, 60.2, 0), (1.1, 60.5, -.2)], .15, .12, 5, (1, 1, .9, .6, 0))


def back():
    """Three layers down the back, wider toward the ends and cut to points."""
    rng = np.random.default_rng(7)
    for layer, (count, spread, y1, out, w, y0) in enumerate(((9, 1.50, 31.5, 4.2, 1.15, 56.6), (8, 1.25, 37.5, 5.0, 1.10, 57.4), (6, .80, 40.5, 4.7, 1.05, 58.1))):
        for k in range(count):
            t = (k / (count - 1) * 2 - 1) if count > 1 else 0
            a = t * spread
            s, c = np.sin(a), np.cos(a)
            end = y1 + rng.uniform(-1.6, 1.6) + abs(t) * (3.2 if layer < 2 else 0)
            m = (52 + end) / 2
            lock('Cabelo longo %d' % (layer + 1), 'cabelo_tras', [(s * 2.2, y0, 1.2 + c * .8), (s * 3.75, 54.5, .6 + c * 3.2), (s * 4.1, 50.5, 1.0 + c * 2.9), (s * 4.7, m, 1.7 + c * out * .72),
                                                                  (s * 5.3 + rng.uniform(-.3, .3), end + 3, 2.0 + c * out * .85), (s * 5.0 + rng.uniform(-.6, .6), end, 2.3 + c * out)], w, .42, 8, (.7, 1, 1.05, 1, .75, 0))


def hair():
    scalp()
    fringe()
    back()
