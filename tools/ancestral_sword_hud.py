"""Builds the Ancestral Sword's (Ancient Blade's) HUD pieces from the user's art (needs: pip install numpy pillow imageio-ffmpeg).

Usage: python tools/ancestral_sword_hud.py

- textures/gui/cutscene/ancient_blade_title.png: the title (F:/Mod/assets/Imagens/Ancestral_Sword.png), cut to its letters;
- textures/gui/ancient_blade_bar.png: the health bar, a sword (F:/Mod/assets/Imagens/Barra_ancestralSword.png), cut to
  its drawing; the groove down the blade is where the health shows (its box is printed, see AncientBladeBossBar);
- sounds/ui/blade_slash.ogg: the slash across the title in the intro: a swish of air, the steel's ring and a scrape.
"""
import subprocess
import numpy as np
import imageio_ffmpeg
from PIL import Image

ART = 'F:/Mod/assets/Imagens/'
RES = 'src/main/resources/assets/otherside/'
SR = 44100
rng = np.random.default_rng(1392)


def crop(src, dst):
    img = Image.open(ART + src).convert('RGBA')
    box = img.split()[3].getbbox()
    img.crop(box).save(RES + 'textures/gui/' + dst)
    print(dst, img.crop(box).size, 'from', box)
    return box


def groove(box):
    # the hollow down the middle of the blade (see-through in the art), in the cropped picture's pixels
    a = np.array(Image.open(ART + 'Barra_ancestralSword.png').convert('RGBA'))[:, :, 3]
    x0, y0 = box[0], box[1]
    rows = [y for y in range(a.shape[0]) if (a[y, 280:720] < 80).sum() > 300 and (a[y, 230:760] > 150).sum() > 100]
    cols = [x for x in range(240, 760) if (a[min(rows):max(rows) + 1, x] < 80).mean() > 0.6]
    print('groove x %d..%d, y %d..%d' % (min(cols) - x0, max(cols) + 1 - x0, min(rows) - y0, max(rows) + 1 - y0))


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r) ** 2
    return e


def slash():
    n = int(1.6 * SR)
    track = np.zeros(n)
    # the swish: noise through a band sweeping up then down, swelling and gone in a quarter second
    m = int(0.28 * SR)
    noise = rng.standard_normal(m)
    centre = np.concatenate([np.geomspace(500, 5000, m // 2), np.geomspace(5000, 1500, m - m // 2)])
    out = np.zeros(m)
    lo = hi = 0.0
    for i in range(m):
        a_hi = min(0.95, 2 * np.pi * centre[i] * 1.6 / SR)
        a_lo = min(0.95, 2 * np.pi * centre[i] * 0.6 / SR)
        hi += a_hi * (noise[i] - hi)
        lo += a_lo * (noise[i] - lo)
        out[i] = hi - lo
    shape = np.sin(np.linspace(0, np.pi, m)) ** 1.5
    track[:m] += out * shape * 0.9
    # the steel ringing out where it cuts: inharmonic partials, the high ones dying first
    at = int(0.14 * SR)
    tt = np.arange(n - at) / SR
    ring = np.zeros(n - at)
    for freq, gain, decay in ((2093, 0.30, 2.6), (3311, 0.22, 3.4), (4870, 0.16, 4.5), (6620, 0.10, 6.0), (1046, 0.12, 2.0)):
        ring += np.sin(2 * np.pi * freq * tt * (1 + 0.0015 * np.sin(2 * np.pi * 5 * tt))) * gain * np.exp(-decay * tt)
    track[at:] += ring * env(n - at, 0.004, 0.3)
    # a short scrape of metal on metal right on the cut
    s = int(0.09 * SR)
    scrape = rng.standard_normal(s) * np.sin(2 * np.pi * 7000 * np.arange(s) / SR) * np.exp(-np.arange(s) / SR * 35)
    track[at:at + s] += scrape * 0.5
    return track


def write(path, x):
    x = x / max(1e-6, np.abs(x).max()) * 0.85
    ff = imageio_ffmpeg.get_ffmpeg_exe()
    subprocess.run([ff, '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '5', RES + path], input=x.astype(np.float32).tobytes(), check=True)
    print(path, '%.2fs' % (len(x) / SR))


if __name__ == '__main__':
    import os
    crop('Ancestral_Sword.png', 'cutscene/ancient_blade_title.png')
    groove(crop('Barra_ancestralSword.png', 'ancient_blade_bar.png'))
    os.makedirs(RES + 'sounds/ui', exist_ok=True)
    write('sounds/ui/blade_slash.ogg', slash())
