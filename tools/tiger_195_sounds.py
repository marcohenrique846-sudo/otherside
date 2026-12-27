"""1.95.0: the tiger's sounds, cut from recordings of real tigers (before, they were synthesised by tiger_193_assets.py). Needs
ffmpeg and the recordings in F:/Mod/assets/sons_tigre. Run from the project root. All three are in the public domain (CC0), from
freesound.org:
  263115  "Tiger Roar", lauramellis: a tiger of the Louisville Zoo roars once
  439280  "Angry tiger.wav", schots: a tiger in a cage, growling and snarling
  811790  "Tiger roar female", eZZin: an angry female tiger"""
import json, os, subprocess

SOURCE = 'F:/Mod/assets/sons_tigre/'
ASSETS = 'src/main/resources/assets/otherside'
ZOO, CAGE, FEMALE = '263115_672090.mp3', '439280_954919.mp3', '811790_2175308.mp3'
# name: recording, from, to (seconds), fade out, pitch
CUTS = {
    'roar1': (CAGE, 16.48, 18.45, 0.5, 0.94), 'roar2': (ZOO, 1.02, 2.5, 0.35, 0.94), 'roar3': (CAGE, 42.48, 44.7, 0.6, 0.94),
    'growl1': (CAGE, 7.05, 8.85, 0.5, 0.92), 'growl2': (CAGE, 19.1, 21.2, 0.6, 0.92), 'growl3': (CAGE, 53.1, 55.0, 0.6, 0.92),
    'hurt1': (CAGE, 3.0, 3.85, 0.2, 1.0), 'hurt2': (FEMALE, 0.0, 0.72, 0.3, 1.0), 'hurt3': (CAGE, 59.33, 60.0, 0.2, 1.0),
    'death': (CAGE, 23.12, 25.9, 1.4, 0.86)}


def cut(name, spec):
    source, start, end, fade, pitch = spec
    long = (end - start) / pitch
    chain = ['aresample=44100']
    if source == ZOO:
        chain.append('afftdn=nr=18:nf=-38')  # the wind and the visitors
    chain += ['highpass=f=45', 'atrim=%g:%g' % (start, end), 'asetpts=PTS-STARTPTS', 'asetrate=%d' % round(44100 * pitch), 'aresample=44100',
              'afade=t=in:d=0.03', 'afade=t=out:st=%.3f:d=%.3f' % (long - fade, fade), 'loudnorm=I=-15:TP=-1.5:LRA=11', 'aresample=44100']
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', SOURCE + source, '-ac', '1', '-af', ','.join(chain), '-map_metadata', '-1',
                    '-c:a', 'libvorbis', '-q:a', '5', '%s/sounds/tiger/%s.ogg' % (ASSETS, name)], check=True)


for item in CUTS.items():
    cut(*item)
path = ASSETS + '/sounds.json'
with open(path, encoding='utf-8') as f:
    table = json.load(f)
for name in ('roar', 'growl', 'hurt'):
    table['tiger.' + name]['sounds'] = ['otherside:tiger/%s%d' % (name, i) for i in (1, 2, 3)]
with open(path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump(table, f, ensure_ascii=False, indent=2)
    f.write('\n')
