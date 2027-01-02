"""Builds intro + seamless loop OGG files for a boss theme.

Usage (needs: pip install numpy imageio-ffmpeg):
    python tools/make_boss_theme.py ancient_blade
    python tools/make_boss_theme.py agent_b75
    python tools/make_boss_theme.py saf_boss
    python tools/make_boss_theme.py little_angel
    python tools/make_boss_theme.py flesh_amalgam

Each theme is cut into:
    <name>_intro.ogg = source[0, P)            played once
    <name>_loop.ogg  = source[P, E) + junction  loops forever
The junction leads back into the source just before P, so the loop file's end flows into its own start
sample-for-sample, and the intro flows into the loop the same way (IntroLoopAudioStream joins them in game).

Modes:
    ending    the track plays to its natural end (E = downbeat after the final chord); the section at L
              enters right on that downbeat while the residual decay fades out over TAIL seconds.
    crossfade E and L are matching downbeats (a whole number of bars apart); one beat T of equal-power
              crossfade from the music after E into the music after L.
Cut points come from tempo / downbeat / self-similarity analysis of each track (see changelog 1.8.0 and 1.10.0).
"""
import os, subprocess, sys, numpy as np, imageio_ffmpeg

SR = 44100
THEMES = {
    # 70.59 BPM, bars of 3.4 s, downbeats at 0.15 + 3.4k s; final chord on 244.95 s
    'ancient_blade': dict(src='F:/Mod/assets/Som/Ancient Sword Boss OST.mp3', mode='ending',
                          L=85.15, E=248.35, T=3.4, PRE=0.04, TAIL=1.0),
    # 73.17 BPM, bars of 3.28 s; 135.47 s matches 17.29 s exactly 36 bars earlier
    'agent_b75': dict(src='F:/Mod/assets/Som/agent b75 theme.mp3', mode='crossfade',
                      L=17.2927, E=135.47, T=0.82),
    # Saf's fight: hits 2.43 s apart at the end (last at 264.94 s); back into the drop at 26.73 s on the next one
    'saf_boss': dict(src='F:/Mod/assets/Som/System Malfunction.mp3', mode='ending',
                     L=26.726, E=267.37, T=2.0, PRE=0.03, TAIL=1.5),
    # the Little Angel's (1.76.0): 73 BPM, bars of 3.288 s; the first great hit on 26.12 s is where it goes back to, on the
    # downbeat 50 bars later, as the last great hit (188.9 s) rings
    'little_angel': dict(src='F:/Mod/assets/Som/The Reveal.mp3', mode='ending',
                         L=26.122, E=190.527, T=2.0, PRE=0.03, TAIL=1.8),
    # the Flesh Amalgam's (1.106.0): 142.05 BPM; its first great blows come at 4.05, 7.45 and 10.96 s (the rat bursts on the first, its
    # name comes on the second: FleshAmalgamEntity), the last at 210.84 s, which becomes the third
    'flesh_amalgam': dict(src='F:/Mod/assets/Som/The Flesh Awakens.mp3', mode='ending',
                          L=10.56, E=210.44, T=2.0, PRE=0.03, TAIL=1.0),
}
OUT = 'src/main/resources/assets/otherside/sounds/music'


def build(name, out_dir=OUT):
    cfg = THEMES[name]
    ff = imageio_ffmpeg.get_ffmpeg_exe()
    os.makedirs(out_dir, exist_ok=True)
    raw = subprocess.run([ff, '-v', 'error', '-i', cfg['src'], '-f', 'f32le', '-ac', '2', '-ar', str(SR), '-'],
                         capture_output=True, check=True).stdout
    a = np.frombuffer(raw, dtype=np.float32).reshape(-1, 2).astype(np.float64)
    s = lambda t: int(round(t * SR))
    L, E, T = cfg['L'], cfg['E'], cfg['T']
    P = L + T

    if cfg['mode'] == 'ending':
        PRE, TAIL = cfg['PRE'], cfg['TAIL']
        new = a[s(L - PRE):s(P)].copy()
        fade_in = np.ones(len(new))
        fade_in[:s(PRE)] = np.sin(np.linspace(0, np.pi / 2, s(PRE))) ** 2
        new *= fade_in[:, None]
        old = np.zeros_like(new)
        avail = a[s(E - PRE):s(E - PRE) + len(new)]
        old[:len(avail)] = avail
        fade_out = np.zeros(len(new))
        fade_out[:s(PRE)] = 1.0
        k = s(TAIL)
        fade_out[s(PRE):s(PRE) + k] = np.cos(np.linspace(0, np.pi / 2, k)) ** 2
        old *= fade_out[:, None]
        loop = np.concatenate([a[s(P):s(E - PRE)], new + old])
    else:
        n = s(P) - s(L)
        x = np.linspace(0, np.pi / 2, n)
        new = a[s(L):s(P)] * (np.sin(x) ** 1)[:, None]   # equal-power
        old = a[s(E):s(E) + n] * (np.cos(x) ** 1)[:, None]
        loop = np.concatenate([a[s(P):s(E)], new + old])
    intro = a[:s(P)].copy()

    peak = max(np.abs(intro).max(), np.abs(loop).max())
    if peak > 0.98:
        intro *= 0.98 / peak
        loop *= 0.98 / peak
    print('%s: intro %.2fs, loop %.2fs, peak %.3f' % (name, len(intro) / SR, len(loop) / SR, peak))
    print('  loop end->start step %.5f (source step at P %.5f), intro->loop step %.5f' % (
        np.abs(loop[0] - loop[-1]).max(), np.abs(a[s(P)] - a[s(P) - 1]).max(), np.abs(loop[0] - intro[-1]).max()))

    for part, x in (('intro', intro), ('loop', loop)):
        path = '%s/%s_%s.ogg' % (out_dir, name, part)
        subprocess.run([ff, '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-',
                        '-c:a', 'libvorbis', '-q:a', '4', path], input=x.astype(np.float32).tobytes(), check=True)
        print('  wrote', path, os.path.getsize(path), 'bytes')


if __name__ == '__main__':
    names = sys.argv[1:2] or list(THEMES)
    out = sys.argv[2] if len(sys.argv) > 2 else OUT
    for theme in names:
        build(theme, out)
