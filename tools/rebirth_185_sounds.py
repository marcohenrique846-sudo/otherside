"""1.85.0: the sounds of the body growing back (flesh slapping, bone clicking, a heartbeat), synthesised; needs numpy and
ffmpeg. Run from the project root."""
import json, os, subprocess, tempfile, wave
import numpy as np

RATE = 44100
ASSETS = 'src/main/resources/assets/otherside'
rng = np.random.default_rng(185)


def band(n, lo, hi):
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spec[(f < lo) | (f > hi)] = 0
    out = np.fft.irfft(spec, n)
    return out / (np.abs(out).max() + 1e-9)


def squelch(seed):
    n = int(RATE * 0.42)
    t = np.arange(n) / RATE
    out = np.zeros(n)
    # wet smacks: short bursts of low noise one after another, with bubbles sliding upward
    for i in range(7):
        start = int((i * 0.045 + rng.random() * 0.03) * RATE)
        length = min(n - start, int((0.04 + rng.random() * 0.09) * RATE))
        env = np.exp(-np.linspace(0, 5, length)) * np.minimum(1, np.linspace(0, 12, length))
        out[start:start + length] += band(length, 80, 600 + seed * 250 + rng.random() * 900) * env * (1 - i * 0.09)
        tt = np.arange(length) / RATE
        f0 = 120 + rng.random() * 260
        out[start:start + length] += 0.5 * np.sin(2 * np.pi * (f0 * tt + 2200 * tt * tt)) * env
    return out * np.minimum(1, (t[-1] - t) / 0.05)


def snap():
    n = int(RATE * 0.22)
    out = np.zeros(n)
    for start, amp in ((0, 1.0), (int(0.035 * RATE), 0.6), (int(0.09 * RATE), 0.8)):
        length = int(0.02 * RATE)
        out[start:start + length] += band(length, 900, 5200) * np.exp(-np.linspace(0, 6, length)) * amp
    return out


def heart():
    n = int(RATE * 0.6)
    out = np.zeros(n)
    for start, f, amp in ((0.0, 62, 1.0), (0.17, 78, 0.7)):
        s = int(start * RATE)
        length = int(0.22 * RATE)
        tt = np.arange(length) / RATE
        out[s:s + length] += np.sin(2 * np.pi * f * tt - 40 * tt * tt) * np.exp(-tt * 18) * amp + band(length, 30, 160) * np.exp(-tt * 30) * 0.3
    return out


def save(name, data):
    data = (data / np.abs(data).max() * 0.85 * 32767).astype('<i2')
    path = os.path.join(tempfile.gettempdir(), name + '.wav')
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data.tobytes())
    os.makedirs(ASSETS + '/sounds/rebirth', exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '5',
                    ASSETS + '/sounds/rebirth/' + name + '.ogg'], check=True)
    os.remove(path)


for i in range(3):
    save('flesh%d' % (i + 1), squelch(i))
save('snap', snap())
save('heart', heart())
path = ASSETS + '/sounds.json'
with open(path, encoding='utf-8') as f:
    sounds = json.load(f)
sounds['rebirth.flesh'] = {'sounds': ['otherside:rebirth/flesh%d' % i for i in (1, 2, 3)]}
sounds['rebirth.snap'] = {'sounds': ['otherside:rebirth/snap']}
sounds['rebirth.heart'] = {'sounds': ['otherside:rebirth/heart']}
with open(path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump(sounds, f, ensure_ascii=False, indent=2)
    f.write('\n')
print('ok')
