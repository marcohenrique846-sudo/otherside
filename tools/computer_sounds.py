"""Synthesizes the Computer's power sounds (needs: pip install numpy imageio-ffmpeg).

Usage: python tools/computer_sounds.py

sounds/block/computer/:
- boot_basic.ogg:     the power relay, the fan spinning up, the BIOS beep;
- shutdown_basic.ogg: the fan winding down, a falling two-tone, the relay;
- boot_saf.ogg:       a click, then Saf's chime rising (C E G C, bell-like) over a shimmer;
- shutdown_saf.ogg:   her chime falling (C G E C, muffled) into a power-down sweep.
"""
import subprocess
import numpy as np
import imageio_ffmpeg

SR = 44100
OUT = 'src/main/resources/assets/otherside/sounds/block/computer/'
rng = np.random.default_rng(39)


def t(seconds):
    return np.arange(int(seconds * SR)) / SR


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r) ** 2
    return e


def lowpass(x, alpha):
    y = np.zeros_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def click(gain=0.6):
    n = int(0.03 * SR)
    return rng.standard_normal(n) * np.exp(-np.arange(n) / (0.004 * SR)) * gain


def place(track, sound, at):
    i = int(at * SR)
    end = min(len(track), i + len(sound))
    track[i:end] += sound[:end - i]


def fan(seconds, f0, f1, gain):
    # a whir: noise through a low-pass whose pitch-like hum follows the fan's speed
    tt = t(seconds)
    speed = np.linspace(f0, f1, len(tt))
    hum = np.sin(2 * np.pi * np.cumsum(speed) / SR) * 0.4 + np.sin(4 * np.pi * np.cumsum(speed) / SR) * 0.15
    noise = lowpass(rng.standard_normal(len(tt)), 0.08) * 0.8
    level = np.clip((speed - min(f0, f1)) / max(1.0, abs(f1 - f0)) * 0.8 + 0.2, 0, 1)
    return (hum + noise) * level * gain


def bell(freq, seconds, gain, muffle=1.0):
    tt = t(seconds)
    tone = (np.sin(2 * np.pi * freq * tt) + 0.35 * muffle * np.sin(2 * np.pi * freq * 2.01 * tt)
            + 0.15 * muffle * np.sin(2 * np.pi * freq * 3.02 * tt))
    return tone * np.exp(-tt / (seconds * 0.35)) * env(len(tt), 0.004, 0.05) * gain


def square(freq, seconds, gain):
    tt = t(seconds)
    return np.sign(np.sin(2 * np.pi * freq * tt)) * env(len(tt), 0.002, 0.02) * gain


def boot_basic():
    track = np.zeros(int(1.8 * SR))
    place(track, click(0.7), 0.0)
    place(track, fan(1.7, 40, 160, 0.22) * env(int(1.7 * SR), 0.3, 0.4), 0.05)
    place(track, square(988, 0.16, 0.18), 1.05)
    return track


def shutdown_basic():
    track = np.zeros(int(1.6 * SR))
    place(track, square(660, 0.1, 0.14), 0.0)
    place(track, square(440, 0.14, 0.14), 0.12)
    place(track, fan(1.3, 160, 30, 0.22) * env(int(1.3 * SR), 0.02, 0.6), 0.15)
    place(track, click(0.5), 1.45)
    return track


def boot_saf():
    track = np.zeros(int(2.0 * SR))
    place(track, click(0.5), 0.0)
    for i, f in enumerate((523.25, 659.25, 783.99, 1046.5)):
        place(track, bell(f, 0.9, 0.22), 0.12 + i * 0.14)
    place(track, bell(1568.0, 1.2, 0.08), 0.7)
    shimmer = rng.standard_normal(int(1.2 * SR))
    shimmer = (shimmer - lowpass(shimmer, 0.3)) * env(len(shimmer), 0.4, 0.6) * 0.03
    place(track, shimmer, 0.3)
    return track


def shutdown_saf():
    track = np.zeros(int(1.9 * SR))
    for i, f in enumerate((1046.5, 783.99, 659.25, 523.25)):
        place(track, lowpass(bell(f, 0.7, 0.24, muffle=0.4), 0.35), i * 0.13)
    tt = t(1.0)
    sweep = np.sin(2 * np.pi * np.cumsum(np.geomspace(600, 60, len(tt))) / SR) * env(len(tt), 0.05, 0.4) * 0.16
    place(track, sweep, 0.65)
    place(track, click(0.35), 1.7)
    return track


def write(name, x):
    x = x / max(1e-6, np.abs(x).max()) * 0.85
    ff = imageio_ffmpeg.get_ffmpeg_exe()
    subprocess.run([ff, '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '5', OUT + name + '.ogg'], input=x.astype(np.float32).tobytes(), check=True)
    print(name, '%.2fs' % (len(x) / SR))


if __name__ == '__main__':
    import os
    os.makedirs(OUT, exist_ok=True)
    write('boot_basic', boot_basic())
    write('shutdown_basic', shutdown_basic())
    write('boot_saf', boot_saf())
    write('shutdown_saf', shutdown_saf())
