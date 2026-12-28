"""1.98.0: the sounds of the Dune Guardian's fight, all synthesised (blades, wings, sand, bronze, the sun's hum); needs numpy and
ffmpeg. Run from the project root."""
import json, os, subprocess, tempfile, wave
import numpy as np

RATE = 44100
ASSETS = 'src/main/resources/assets/otherside'
rng = np.random.default_rng(198)
TAU = 2 * np.pi


def time(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def noise(n, lo, hi):
    """Noise between lo and hi, soft at both edges."""
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spec *= 1 / (1 + (lo / np.maximum(f, 1e-3)) ** 6) / (1 + (f / hi) ** 6)
    out = np.fft.irfft(spec, n)
    return out / (np.abs(out).max() + 1e-9)


def swept(n, curve, width=0.35):
    """Noise whose colour follows curve (Hz at each sample): blocks of filtered noise laid over one another."""
    size = 2048
    out = np.zeros(n + size)
    win = np.hanning(size)
    f = np.fft.rfftfreq(size, 1 / RATE)
    for at in range(0, n, size // 4):
        c = curve[min(n - 1, at)]
        spec = np.fft.rfft(rng.standard_normal(size)) * np.exp(-(np.log2(np.maximum(f, 1) / c) / width) ** 2)
        out[at:at + size] += np.fft.irfft(spec, size) * win
    out = out[:n]
    return out / (np.abs(out).max() + 1e-9)


def env(t, attack, decay):
    return np.minimum(1, t / max(attack, 1e-4)) * np.exp(-np.maximum(0, t - attack) / decay)


def bell(t, f, partials, decay):
    """Struck bronze: partials (ratio, strength), the high ones dying first."""
    return sum(a * np.sin(TAU * f * r * t + r) * np.exp(-t * (0.6 + r * 0.4) / decay) for r, a in partials)


BRONZE = ((1, 1), (2.01, .6), (2.76, .5), (4.07, .35), (5.43, .25), (6.8, .14), (8.9, .1))


def room(x, seconds=1.4, wet=0.3, dark=3200):
    """The great hall: a tail of its own stone."""
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    tail = noise(n, 90, dark) * np.exp(-t * 5.2 / seconds)
    size = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(tail, size), size)
    y /= np.abs(y).max() + 1e-9
    out = np.zeros(size)
    out[:len(x)] = x / (np.abs(x).max() + 1e-9)
    return out + y * wet


def put(into, at, what, gain=1.0):
    i = int(at * RATE)
    n = min(len(what), len(into) - i)
    if n > 0:
        into[i:i + n] += what[:n] * gain


def swing(seed):
    t = time(0.42)
    k = t / t[-1]
    shape = np.exp(-((k - 0.42) / 0.16) ** 2)
    air = swept(len(t), 500 + 2600 * np.exp(-((k - 0.45) / 0.2) ** 2) * (0.9 + 0.12 * seed), 0.55) * shape
    ring = bell(t, 1180 + 90 * seed, ((1, 1), (2.7, .5), (5.1, .3)), 0.12) * np.clip((k - 0.3) * 6, 0, 1) * 0.14
    return air + ring


def cut(seed):
    t = time(0.4)
    return noise(len(t), 1400, 9000) * env(t, 0.001, 0.035) + bell(t, 1650 + 170 * seed, BRONZE, 0.10) * env(t, 0.002, 0.12) * 0.55 + noise(len(t), 120, 700) * env(t, 0.002, 0.06) * 0.8


def slam():
    t = time(1.1)
    x = np.sin(TAU * (46 * t + 34 * (1 - np.exp(-t * 16)) / 16)) * env(t, 0.003, 0.24) * 1.2
    x += noise(len(t), 40, 420) * env(t, 0.002, 0.16) + noise(len(t), 1500, 8000) * env(t, 0.002, 0.03) * 0.5
    # stones and sand coming down after
    for _ in range(26):
        s = time(0.02 + rng.random() * 0.05)
        put(x, 0.08 + rng.random() ** 1.6 * 0.8, noise(len(s), 300 + rng.random() * 900, 3500) * env(s, 0.001, 0.012), 0.12 + 0.2 * rng.random())
    return room(x + noise(len(t), 2500, 9000) * env(t, 0.1, 0.25) * 0.12, 1.2, 0.35, 1800)


def crescent():
    t = time(0.9)
    k = t / t[-1]
    x = swept(len(t), 3200 * (1 - k * 0.75) + 200, 0.4) * env(t, 0.02, 0.25)
    x += sum(np.sin(TAU * f * t * (1 - 0.10 * k) + i) * env(t, 0.01, 0.3) for i, f in enumerate((622, 933, 1244, 1866))) * 0.16
    return room(x, 0.8, 0.25)


def flap(seed):
    t = time(0.5)
    k = t / t[-1]
    x = noise(len(t), 60, 420 + 60 * seed) * np.exp(-((k - 0.3) / 0.15) ** 2) * 1.2
    x += swept(len(t), 700 + 700 * np.exp(-((k - 0.35) / 0.2) ** 2), 0.7) * np.exp(-((k - 0.38) / 0.17) ** 2) * 0.5
    # feathers rattling, gold against gold
    for i in range(9):
        s = time(0.05)
        put(x, 0.12 + i * 0.022 + rng.random() * 0.01, bell(s, 2600 + rng.random() * 2400, ((1, 1), (2.4, .5)), 0.012), 0.05)
    return x


def dive():
    t = time(1.05)
    k = t / t[-1]
    # a falcon's cry first, then the air tearing as she falls
    f = 2100 + 900 * np.exp(-((k - 0.12) / 0.08) ** 2) - 700 * k
    phase = TAU * np.cumsum(f) / RATE
    cry = (np.sin(phase) + 0.6 * np.sin(2 * phase + 0.4) + 0.35 * np.sin(3 * phase)) * np.exp(-((k - 0.17) / 0.13) ** 2) * (1 + 0.35 * np.sin(TAU * 61 * t)) * 0.4
    fall = swept(len(t), 420 + 2400 * k ** 2, 0.35) * k ** 1.6 * np.minimum(1, (1 - k) / 0.03)
    return room(cry + fall, 1.0, 0.25)


def feathers():
    x = np.zeros(int(RATE * 0.8))
    for i in range(8):
        s = time(0.3)
        kk = s / s[-1]
        put(x, i * 0.016, swept(len(s), 5200 - 3300 * kk, 0.3) * env(s, 0.006, 0.07), 0.6)
        put(x, i * 0.016, bell(s, 1900 + i * 210, ((1, 1), (2.76, .4), (5.4, .2)), 0.09), 0.13)
    return room(x, 0.7, 0.2)


def feather_hit():
    t = time(0.3)
    return noise(len(t), 900, 6000) * env(t, 0.001, 0.02) + bell(t, 2300, BRONZE, 0.06) * 0.4


def call():
    # a sistrum shaken over a low horn
    t = time(1.5)
    x = np.zeros(len(t))
    f = 98 * (1 + 0.006 * np.sin(TAU * 5 * t))
    phase = TAU * np.cumsum(f) / RATE
    x += sum(np.sin(phase * h) / h ** 0.9 for h in range(1, 12)) * np.minimum(1, t / 0.08) * np.minimum(1, (1.5 - t) / 0.6) * 0.3
    for i in range(11):
        s = time(0.12)
        put(x, 0.05 + i * 0.085, noise(len(s), 4200, 12000) * env(s, 0.004, 0.028) + bell(s, 3900, ((1, 1), (1.5, .6), (2.3, .4)), 0.03) * 0.4, 0.5 * (1 if i % 2 == 0 else 0.6))
    return room(x, 1.6, 0.35)


def obelisk(seed):
    t = time(1.2)
    x = noise(len(t), 45, 300) * env(t, 0.004, 0.22) * 1.2 + np.sin(TAU * (52 + 5 * seed) * t) * env(t, 0.004, 0.18)
    # stone grinding on stone
    grind = noise(len(t), 220, 1500) * (0.55 + 0.45 * np.sign(np.sin(TAU * (31 + 4 * seed) * t + 3 * np.sin(TAU * 3 * t))))
    x += grind * env(t, 0.01, 0.16) * 0.7
    for _ in range(14):
        s = time(0.04)
        put(x, 0.1 + rng.random() * 0.7, noise(len(s), 500, 4000) * env(s, 0.001, 0.01), 0.25 * rng.random())
    return room(x, 0.9, 0.25, 1500)


def burst():
    t = time(0.8)
    return noise(len(t), 70, 900) * env(t, 0.002, 0.10) + noise(len(t), 1800, 9000) * env(t, 0.01, 0.22) * 0.55


def vortex():
    t = time(3.4)
    k = t / t[-1]
    shape = np.minimum(1, t / 0.6) * np.minimum(1, (1 - k) / 0.15)
    turn = 0.5 + 0.5 * np.sin(TAU * (1.6 * t + 0.5 * t * t))
    x = swept(len(t), 380 + 700 * turn + 500 * k, 0.6) * (0.45 + 0.55 * turn) * shape
    x += noise(len(t), 3000, 9500) * (0.3 + 0.7 * turn) * shape * 0.35
    return x + noise(len(t), 40, 130) * shape * 0.6


def ray():
    t = time(5.0)
    aim, end = 22 / 20, 100 / 20
    rise = np.clip(t / aim, 0, 1)
    on = np.clip((t - aim) / 0.05, 0, 1) * np.clip((end - t) / 0.2, 0, 1)
    f = 180 + 700 * rise ** 3
    charge = (np.sin(TAU * np.cumsum(f) / RATE) + 0.4 * np.sin(TAU * np.cumsum(f * 1.5) / RATE)) * rise ** 2 * (1 - np.clip((t - aim) / 0.03, 0, 1)) * 0.4
    saw = sum(np.sin(TAU * 110 * h * t * (1 + 0.002 * np.sin(TAU * 7 * t))) / h for h in range(1, 18))
    burn = (saw * 0.35 + noise(len(t), 500, 5200) * 0.6 * (0.8 + 0.2 * np.sin(TAU * 23 * t)) + np.sin(TAU * 55 * t) * 0.5) * on
    x = charge + burn
    s = time(0.6)
    put(x, aim, noise(len(s), 100, 3000) * env(s, 0.002, 0.1), 0.9)
    return x


def choir(t, notes, bright=6):
    out = np.zeros(len(t))
    for i, f in enumerate(notes):
        for d in (-0.004, 0.0, 0.0045):
            ph = TAU * np.cumsum(f * (1 + d + 0.004 * np.sin(TAU * (4.6 + 0.3 * i) * t + i))) / RATE
            for h in range(1, bright + 1):
                g = np.exp(-((f * h - 700) / 420) ** 2) + 0.6 * np.exp(-((f * h - 1150) / 300) ** 2) + (0.5 if h == 1 else 0)
                out += np.sin(ph * h + i + h) * g
    return out / (np.abs(out).max() + 1e-9)


def sun():
    t = time(4.8)
    k = np.clip(t / 4.6, 0, 1)
    # the hum of the disc climbing (a hijaz step at a time), a choir over it
    x = np.zeros(len(t))
    for i, notes in enumerate(((146.8, 220), (155.6, 233.1, 311.1), (185, 277.2, 370), (220, 293.7, 440, 587.3))):
        s = time(1.55)
        put(x, i * 1.12, choir(s, notes) * np.minimum(1, s / 0.35) * np.minimum(1, (1.55 - s) / 0.4), 0.45 + 0.2 * i)
    f = 60 + 160 * k ** 2
    x += np.sin(TAU * np.cumsum(f) / RATE) * k * 0.6 + swept(len(t), 300 + 4200 * k ** 2, 0.5) * k ** 2.5 * 0.5
    return x * np.minimum(1, (4.8 - t) / 0.12)


def judgement():
    t = time(2.4)
    x = noise(len(t), 40, 700) * env(t, 0.004, 0.4) * 1.1 + np.sin(TAU * (38 * t + 3 * (1 - np.exp(-t * 9)))) * env(t, 0.004, 0.6)
    x += choir(t, (293.7, 440, 587.3, 740, 880)) * env(t, 0.03, 0.9) * 0.9 + bell(t, 220, BRONZE, 0.9) * 0.5
    x += noise(len(t), 2500, 11000) * env(t, 0.02, 0.5) * 0.35
    return room(x, 1.8, 0.4)


def roar():
    """Her cry: a woman's voice and a great cat's under it, in one breath."""
    t = time(1.7)
    k = t / t[-1]
    f = 330 * (1 + 0.55 * np.exp(-((k - 0.25) / 0.22) ** 2) - 0.35 * k) * (1 + 0.02 * np.sin(TAU * 9 * t) + 0.012 * np.interp(t, time(1.7)[::400], rng.standard_normal(len(time(1.7)[::400]))))
    ph = TAU * np.cumsum(f) / RATE
    voice = np.zeros(len(t))
    for h in range(1, 24):
        g = np.exp(-((f * h - 950) / 380) ** 2) + 0.8 * np.exp(-((f * h - 1500) / 420) ** 2) + 0.45 * np.exp(-((f * h - 3100) / 700) ** 2) + 0.12
        voice += np.sin(ph * h + h) * g / h ** 0.35
    low = sum(np.sin(ph * 0.25 * h + h) / h ** 0.6 for h in range(1, 16)) * (0.7 + 0.3 * np.sin(TAU * 34 * t))
    shape = np.minimum(1, t / 0.05) * np.minimum(1, (1 - k) / 0.45) ** 1.3
    x = (voice / np.abs(voice).max() + low / np.abs(low).max() * 0.7 + noise(len(t), 900, 5200) * 0.3) * shape
    return room(np.tanh(x * 1.5), 1.9, 0.45)


def awaken():
    t = time(5.0)
    x = np.zeros(len(t))
    # a sleeping hum, sand drawn together, three strokes of bronze, and the breath before the cry (at 2.5 s)
    grow = np.clip(t / 2.5, 0, 1)
    fade = np.clip((5.0 - t) / 2.2, 0, 1)
    x += (np.sin(TAU * 73.4 * t) + 0.6 * np.sin(TAU * 110 * t + 1) + 0.3 * np.sin(TAU * 155.6 * t)) * grow ** 1.5 * fade * 0.35
    x += swept(len(t), 500 + 3000 * grow ** 2, 0.6) * grow ** 2 * np.clip((2.55 - t) / 0.08, 0, 1) * 0.6
    for at, f in ((0.15, 146.8), (0.95, 155.6), (1.75, 185.0)):
        s = time(2.2)
        put(x, at, bell(s, f, BRONZE, 0.7), 0.42)
    s = time(2.4)
    put(x, 2.5, choir(s, (146.8, 220, 293.7, 370)) * np.minimum(1, s / 0.1) * np.minimum(1, (2.4 - s) / 1.6), 0.55)
    return room(x, 1.6, 0.35)


def enrage():
    t = time(1.3)
    k = t / t[-1]
    x = swept(len(t), 250 + 2600 * k ** 2, 0.6) * k ** 2 * np.clip((1 - k) / 0.04, 0, 1)
    ph = TAU * np.cumsum(92 + 60 * k) / RATE
    growl = sum(np.sin(ph * h + h * h) / h ** 0.5 for h in range(1, 18)) * (0.6 + 0.4 * np.sin(TAU * 27 * t))
    x += growl / np.abs(growl).max() * np.minimum(1, t / 0.2) * np.clip((1 - k) / 0.1, 0, 1) * 0.8
    return room(x, 1.0, 0.3)


def breath(seconds, f0, f1, rough, open_at):
    """A voice in pain, at rest...: a glide from f0 to f1."""
    t = time(seconds)
    k = t / t[-1]
    f = f0 + (f1 - f0) * k ** 0.8
    f = f * (1 + 0.012 * np.sin(TAU * 6.5 * t))
    ph = TAU * np.cumsum(f) / RATE
    x = np.zeros(len(t))
    for h in range(1, 20):
        x += np.sin(ph * h + h) * (np.exp(-((f * h - open_at) / 320) ** 2) + 0.5 * np.exp(-((f * h - open_at * 2.1) / 450) ** 2) + 0.15) / h ** 0.4
    x = x / np.abs(x).max() + noise(len(t), 1200, 6000) * rough
    return x * np.minimum(1, t / 0.02) * np.minimum(1, (1 - k) / 0.5) ** 1.2


def hurt(seed):
    x = breath(0.36, 520 + 60 * seed, 330 + 25 * seed, 0.25, 820)
    t = time(0.36)
    return room(x + bell(t, 940 + 130 * seed, BRONZE, 0.07) * 0.5, 0.7, 0.2)


def ambient(seed):
    x = np.zeros(int(RATE * 1.4))
    put(x, 0.0, breath(1.1, 250 + 30 * seed, 196 + 20 * seed, 0.35, 480), 0.6)
    for i in range(5):
        s = time(0.2)
        put(x, 0.2 + i * 0.16 + rng.random() * 0.05, bell(s, 2900 + rng.random() * 1500, ((1, 1), (2.4, .4)), 0.05), 0.09)
    return room(x, 1.0, 0.3)


def stunned():
    x = np.zeros(int(RATE * 1.2))
    s = time(1.0)
    put(x, 0.0, bell(s, 330, BRONZE, 0.35), 0.7)
    put(x, 0.12, breath(0.8, 420, 240, 0.4, 620), 0.8)
    return room(x, 0.9, 0.25)


def death():
    x = np.zeros(int(RATE * 3.9))
    put(x, 0.0, breath(0.5, 620, 400, 0.3, 900), 0.9)
    put(x, 1.15, breath(1.2, 480, 210, 0.4, 700), 0.75)
    for at, f in ((0.0, 220), (1.0, 185), (2.05, 146.8)):
        s = time(1.8)
        put(x, at, bell(s, f, BRONZE, 0.6), 0.4)
    s = time(1.8)
    put(x, 2.1, noise(len(s), 1500, 9000) * np.minimum(1, s / 0.5) * np.minimum(1, (1.8 - s) / 1.2), 0.5)
    put(x, 2.05, choir(s, (146.8, 220, 293.7)) * np.minimum(1, s / 0.3) * np.minimum(1, (1.8 - s) / 1.3), 0.4)
    return room(x, 1.8, 0.4)


def save(name, data, level=0.85):
    fade = min(len(data), int(RATE * 0.02))
    data = np.array(data, dtype=float)
    data[-fade:] *= np.linspace(1, 0, fade)
    data = (data / np.abs(data).max() * level * 32767).astype('<i2')
    path = os.path.join(tempfile.gettempdir(), 'dune_' + name + '.wav')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    os.makedirs(ASSETS + '/sounds/dune', exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '5', '%s/sounds/dune/%s.ogg' % (ASSETS, name)], check=True)
    os.remove(path)


ONE = dict(awaken=awaken, roar=roar, enrage=enrage, slam=slam, crescent=crescent, dive=dive, feathers=feathers, feather_hit=feather_hit, call=call, burst=burst,
           vortex=vortex, ray=ray, sun=sun, judgement=judgement, stunned=stunned, death=death)
MANY = dict(swing=(swing, 3), cut=(cut, 2), flap=(flap, 2), obelisk=(obelisk, 2), ambient=(ambient, 2), hurt=(hurt, 3))

if __name__ == '__main__':
    path = ASSETS + '/sounds.json'
    with open(path, encoding='utf-8') as f:
        sounds = json.load(f)
    for name, make in ONE.items():
        save(name, make())
        sounds['dune.' + name] = {'subtitle': 'subtitles.otherside.dune.' + name, 'sounds': ['otherside:dune/' + name]}
    for name, (make, n) in MANY.items():
        for i in range(n):
            save('%s%d' % (name, i + 1), make(i))
        sounds['dune.' + name] = {'subtitle': 'subtitles.otherside.dune.' + name, 'sounds': ['otherside:dune/%s%d' % (name, i + 1) for i in range(n)]}
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
