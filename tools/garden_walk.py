"""1.107.0: walks the Secret Garden's plan (./gradlew gardenReport) from the islet in the sea and says what cannot be reached.

    python tools/garden_walk.py [seed ...]     (seeds other than 1107: ./gradlew gardenReport -Pseeds=8 writes 1 to 8)
"""
import sys
from collections import deque

import numpy as np

sys.path.insert(0, 'tools')
from garden_report import D, load

if len(sys.argv) > 2:  # each by itself, at the same time
    import subprocess
    runs = [(s, subprocess.Popen([sys.executable, *sys.argv[:1], s], stdout=subprocess.PIPE, text=True)) for s in sys.argv[1:]]
    for s, r in runs:
        print(s, ' | '.join(line.strip() for line in r.communicate()[0].splitlines() if line.startswith(('--', 'open water', 'reached', 'loose'))))
    sys.exit()
if len(sys.argv) > 1:
    D = f'{D}{sys.argv[1]}/'
grid, names, _, org = load(D)
SOFT = ('', 'water', 'golden_grass', 'tall_golden_grass', 'sunpetal', 'honeybell', 'golden_petals', 'golden_vine', 'golden_vine_plant', 'golden_ivy', 'yellow_carpet', 'hanging_roots', 'golden_lily',
        'candle', 'lume')
TALL = ('_wall', '_fence', 'iron_bars')
base = [n.split('[')[0].replace('otherside:', '') for n in names]
soft = np.array([b in SOFT for b in base])
climb = np.array([b in ('golden_vine', 'golden_vine_plant', 'golden_ivy', 'water') for b in base])
tall = np.array([b.endswith(TALL) for b in base])
G = grid
S = soft[G]
ys = G.shape[2]


def go(start):
    seen = {start}
    todo = deque([start])
    while todo:
        x, z, y = todo.popleft()
        here = climb[G[x, z, y]]
        nexts = []
        floor = not S[x, z, y - 1]
        if here:
            if y + 2 < ys and S[x, z, y + 1] and S[x, z, y + 2]:
                nexts.append((x, z, y + 1))
        if S[x, z, y - 1] and y > 2:
            nexts.append((x, z, y - 1)) if here or climb[G[x, z, y - 1]] else None
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            a, b = x + dx, z + dz
            if not (0 <= a < G.shape[0] and 0 <= b < G.shape[1]):
                continue
            if y + 2 < ys and S[x, z, y + 2] and not S[a, b, y] and not tall[G[a, b, y]] and S[a, b, y + 1] and S[a, b, y + 2] and (floor or here):
                nexts.append((a, b, y + 1))
            if S[a, b, y] and S[a, b, y + 1]:
                for d in range(0, 4):
                    if y - d < 1:
                        break
                    if not S[a, b, y - d]:
                        break
                    if not S[a, b, y - d - 1] or climb[G[a, b, y - d]]:
                        nexts.append((a, b, y - d))
                        break
        for n in nexts:
            if n not in seen:
                seen.add(n)
                todo.append(n)
    return seen


def at(x, y, z):
    return x - org[0], z - org[1], y - org[2]


if __name__ == '__main__':
    seen = go(at(52, -87, 31))
    print('reached', len(seen))
    vine = np.array([b.startswith('golden_vine') for b in base])[G]
    print('loose vines', int((vine[:, :, :-1] & (G[:, :, 1:] == 0)).sum()))
    for line in open(D + 'marks.txt', encoding='utf-8'):
        what, x, y, z = line.split()
        p = at(int(x), int(y), int(z))
        # (a chest must be stood right beside)
        near = any((p[0] + i, p[1] + k, p[2] + j) in seen for i, k in ((1, 0), (-1, 0), (0, 1), (0, -1)) for j in (0, -1)) if what in ('CHEST', 'KEEP') else \
            any((p[0] + i, p[1] + k, p[2] + j) in seen for i in range(-2, 3) for k in range(-2, 3) for j in range(-3, 3))
        print('ok ' if near else '-- ', what, x, y, z)
    for name, (x, y, z, r) in {'terrace': (39, 33, 34, 3), 'garden': (39, 45, 20, 2), 'walled garden': (36, 45, 3, 3), 'glasshouse': (5, 45, 5, 2), 'court': (4, 61, -28, 2), 'hall': (4, 61, -37, 2), 'hill': (-54, 65, -18, 2),
                               'watchtower top': (-48, 82, -33, 3), 'left tower top': (-20, 84, -45, 3), 'aqueduct': (-34, 69, -33, 2), 'twin': (50, 48, -35, 2), 'twins bridge': (54, 61, -31, 3)}.items():
        p = at(x, y, z)
        hit = [q for q in ((p[0] + i, p[1] + k, p[2] + j) for i in range(-r, r + 1) for k in range(-r, r + 1) for j in range(-4, 5)) if q in seen]
        print('ok ' if hit else '-- ', name, len(hit))
    # water with nothing beside it
    w = np.array([n == 'water' for n in names])[G]
    bad = [(x + org[0], y + org[2], z + org[1]) for x, z, y in zip(*np.nonzero(w)) if y > 20 and any(G[x + a, z + b, y] == 0 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    print('open water', len(bad), bad[:8])
    print('twin top', [(x, y, z) for y in range(56, 66) for x in range(47, 54) for z in range(-38, -31) if at(x, y, z) in seen][-6:])
    for y in range(62, 59, -1):
        print(y)
        for z in range(-40, -28):
            print('  ' + ' '.join((base[G[at(x, y, z)]] or '.')[:6].ljust(6) + ('*' if at(x, y, z) in seen else ' ') for x in range(45, 58)))
