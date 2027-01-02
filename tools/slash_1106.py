"""1.106.0: the light the Vesperite Sword leaves in the air (client/VesperiteBlade): textures/entity/vesper_slash.png (four states, one under
the other, each more torn than the last; along it from tail to head, down it from the inside to the rim), vesper_thrust.png and vesper_burst.png.

    python tools/slash_1106.py
"""
import math
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'src', 'main', 'resources', 'assets', 'otherside', 'textures', 'entity')
rng = np.random.default_rng(1106)


def noise(w, h, nx, ny):
    g = Image.fromarray((rng.random((ny, nx)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    return np.asarray(g).astype(float) / 255


def paint(light, heat):
    """From nothing through violet and cyan to white (it is added to what is behind: black is nothing). Steps, as pixel art has them."""
    keys = [(0.0, (0, 0, 0)), (0.18, (38, 10, 92)), (0.40, (104, 38, 214)), (0.60, (158, 84, 255)), (0.76, (92, 214, 255)), (0.90, (206, 255, 255)), (1.0, (255, 255, 255))]
    v = np.clip(light * (0.72 + 0.5 * heat), 0, 1)
    v = np.round(v * 11) / 11
    out = np.zeros(v.shape + (4,))
    for c in range(3):
        out[..., c] = np.interp(v, [k[0] for k in keys], [k[1][c] for k in keys])
    out[..., 3] = 255
    return out


def slash():
    w, h = 192, 48
    sheets = []
    streak = noise(w, h, 5, 24) * 0.5 + noise(w, h, 12, 48) * 0.5
    tear = noise(w, h, 14, 12) * 0.55 + noise(w, h, 40, 24) * 0.45
    u = (np.arange(w) + 0.5)[None] / w
    v = (np.arange(h) + 0.5)[:, None] / h
    for state in range(4):
        # thick at two thirds of the way, a point at the head, worn to threads at the tail
        full = np.clip(np.sin(np.pi * u ** 1.5) ** 0.7, 0, 1)
        inner = 1 - full * (0.92 - 0.10 * state)
        depth = np.clip((v - inner) / np.maximum(0.02, 1 - inner), 0, 1)
        body = depth ** 1.35 * (0.42 + 0.50 * streak)
        rim = np.exp(-((1 - v) / 0.085) ** 2) * 1.0 + np.exp(-((1 - v - 0.24) / 0.035) ** 2) * 0.38
        light = (body + rim * (0.45 + 0.55 * u)) * (v > inner) * np.clip(u * 3.2, 0, 1) * np.clip((1 - u) * 26, 0, 1)
        gone = tear + (1 - u) * 0.55 * state / 3 + (1 - depth) * 0.25 * state / 3 < 1.02 - 0.06 * state if state == 0 else tear > 0.16 + 0.15 * state + (1 - u) * 0.16 * state - depth * 0.10
        light = light * gone * (1 - 0.12 * state)
        sheets.append(paint(light, np.broadcast_to(u, light.shape)))
    Image.fromarray(np.concatenate(sheets).astype(np.uint8)).save(os.path.join(OUT, 'vesper_slash.png'))


def thrust():
    w, h = 128, 32
    u = (np.arange(w) + 0.5)[None] / w
    v = np.abs((np.arange(h) + 0.5)[:, None] / h * 2 - 1)
    wide = np.clip(np.sin(np.pi * u ** 2.1) ** 0.8, 0, 1) * 0.92
    s = noise(w, h, 4, 20)
    light = np.clip(1 - v / np.maximum(0.03, wide), 0, 1) ** 0.8 * (0.45 + 0.6 * s) + np.exp(-(v / 0.09) ** 2) * np.clip(np.sin(np.pi * u ** 1.4), 0, 1)
    Image.fromarray(paint(light * np.clip(u * 4, 0, 1) * np.clip((1 - u) * 14, 0, 1), np.broadcast_to(u, light.shape)).astype(np.uint8)).save(os.path.join(OUT, 'vesper_thrust.png'))


def burst():
    """What flashes where a blow lands: a star of uneven rays, and a broken ring."""
    n = 64
    y, x = (np.mgrid[0:n, 0:n] + 0.5) / n * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    light = np.exp(-(r / 0.16) ** 2) * 1.2
    for i in range(11):
        at = math.tau * i / 11 + rng.uniform(-0.2, 0.2)
        far = rng.uniform(0.45, 0.98)
        d = np.abs((a - at + math.pi) % math.tau - math.pi)
        light = np.maximum(light, np.clip(1 - d * (r + 0.05) / (0.055 * np.clip(1 - r / far, 0, 1) + 1e-4), 0, 1) * np.clip(1.15 - r / far, 0, 1))
    ring = np.exp(-((r - 0.62) / 0.045) ** 2) * (np.sin(a * 5 + 1) > -0.35) * 0.6
    Image.fromarray(paint(np.maximum(light, ring), np.clip(1.2 - r, 0, 1)).astype(np.uint8)).save(os.path.join(OUT, 'vesper_burst.png'))


if __name__ == '__main__':
    slash()
    thrust()
    burst()
