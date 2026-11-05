"""Gives Saf her voice: reads each of her lines with a Fish Audio voice and writes them as sounds of the mod
(needs: pip install imageio-ffmpeg; run from the repository's root).

    set FISH_API_KEY=<your key>          (never commit it; a user environment variable is best)
    python tools/saf_voice.py --voice <voice model id>
    python tools/saf_voice.py --dry-run  (only lists the lines and how many letters would be sent)

Her lines are the nodes of SafDialogue (in her castle, by her core in the arena) and the lines of SafPc (her system on
the Computer), in each language of the mod: sounds/voice/saf/<lang>/<castle|pc>/<id>.ogg, sound events
voice.saf.<lang>.<castle|pc|holo>.<id> (SafVoice in the client plays them); a group can have a voice of its own
(GROUP_VOICES). Only lines whose text, voice or model changed
since the last run are sent again (tools/saf_voice_cache.json); the voice id can also be left in FISH_VOICE_ID.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, 'src/main/java/com/marco/otherside')
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/otherside')
CACHE = os.path.join(ROOT, 'tools/saf_voice_cache.json')
LANGS = ['pt_br', 'en_us']
API = 'https://api.fish.audio/v1/tts'

# The groups: where her line ids are listed in the code, and the prefix of their texts in the lang files
GROUPS = {
    'castle': ('entity/SafDialogue.java', r'node\(\s*("?\w+"?)', 'saf.otherside.'),
    'pc': ('client/computer/SafPc.java', r'line\(\s*("?\w+"?)', 'computer.otherside.saf.'),
    'holo': ('computer/SafHoloDialogue.java', r'node\(\s*("?\w+"?)', 'holo.otherside.saf.'),
}

# Groups read with a voice of their own (whatever --voice says). The hologram had one in 1.40.2
# (779cbebcb4c04e74b73080a44bc98358); since 1.41.0 it speaks with her usual voice again.
GROUP_VOICES = {}


def line_ids(path, pattern):
    """The ids in the order the code lists them; constants (GREETING...) looked up in the same file."""
    source = open(os.path.join(JAVA, path), encoding='utf-8').read()
    constants = dict(re.findall(r'static final String (\w+) = "(\w+)";', source))
    ids = []
    for raw in re.findall(pattern, source):
        name = raw.strip('"') if raw.startswith('"') else constants.get(raw)
        if name and name not in ids:
            ids.append(name)
    return ids


def lines():
    """(event, lang, group, id, text) for every line of hers."""
    out = []
    for lang in LANGS:
        texts = json.load(open(os.path.join(ASSETS, 'lang', lang + '.json'), encoding='utf-8'))
        for group, (path, pattern, prefix) in GROUPS.items():
            for id in line_ids(path, pattern):
                text = texts.get(prefix + id)
                if text is None:
                    print('  no text for', prefix + id, 'in', lang)
                    continue
                text = re.sub('§.', '', text).strip()
                out.append(('voice.saf.%s.%s.%s' % (lang, group, id), lang, group, id, text))
    return out


def ogg_path(lang, group, id):
    return os.path.join(ASSETS, 'sounds/voice/saf', lang, group, id + '.ogg')


def speak(text, key, voice, model):
    body = json.dumps({'text': text, 'reference_id': voice, 'format': 'mp3', 'normalize': True}).encode('utf-8')
    request = urllib.request.Request(API, data=body, method='POST', headers={
        'Authorization': 'Bearer ' + key, 'Content-Type': 'application/json', 'model': model})
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            return response.read()
    except urllib.error.HTTPError as e:
        sys.exit('Fish Audio refused (%d): %s' % (e.code, e.read().decode('utf-8', 'replace')[:300]))


def to_ogg(mp3, path):
    import imageio_ffmpeg
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.mp3', delete=False) as f:
        f.write(mp3)
    try:
        subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(), '-y', '-loglevel', 'error', '-i', f.name, '-ac', '1', '-ar', '44100',
                        '-c:a', 'libvorbis', '-q:a', '5', path], check=True)
    finally:
        os.remove(f.name)


def write_sounds(all_lines):
    """The voice.saf.* events in sounds.json: one for each line that has its .ogg."""
    path = os.path.join(ASSETS, 'sounds.json')
    sounds = json.load(open(path, encoding='utf-8'))
    sounds = {k: v for k, v in sounds.items() if not k.startswith('voice.saf.')}
    for event, lang, group, id, _ in all_lines:
        if os.path.exists(ogg_path(lang, group, id)):
            sounds[event] = {'sounds': [{'name': 'otherside:voice/saf/%s/%s/%s' % (lang, group, id), 'stream': True}]}
    open(path, 'w', encoding='utf-8', newline='\n').write(json.dumps(sounds, indent=2, ensure_ascii=False) + '\n')


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--voice', default=os.environ.get('FISH_VOICE_ID'), help='the voice model id on fish.audio')
    parser.add_argument('--model', default='s2.1-pro-free', help='the TTS model (header "model"; s2.1-pro-free needs no API credit)')
    parser.add_argument('--lang', choices=LANGS, help='only this language')
    parser.add_argument('--only', help='only the lines whose id is this (comma-separated)')
    parser.add_argument('--dry-run', action='store_true')
    args = parser.parse_args()
    all_lines = lines()
    todo = [l for l in all_lines if (not args.lang or l[1] == args.lang) and (not args.only or l[3] in args.only.split(','))]
    cache = json.load(open(CACHE, encoding='utf-8')) if os.path.exists(CACHE) else {}

    def voice(line):
        return GROUP_VOICES.get(line[2], args.voice)

    def stamp(line):
        return hashlib.sha1(('%s|%s|%s' % (voice(line), args.model, line[4])).encode('utf-8')).hexdigest()

    todo = [l for l in todo if cache.get(l[0]) != stamp(l) or not os.path.exists(ogg_path(*l[1:4]))]
    print('%d lines to read, %d letters' % (len(todo), sum(len(l[4]) for l in todo)))
    if args.dry_run:
        for event, _, _, _, text in todo:
            print(' ', event, '|', text)
        return
    key = os.environ.get('FISH_API_KEY')
    if not key or any(voice(l) is None for l in todo):
        sys.exit('Set FISH_API_KEY and pass --voice (or set FISH_VOICE_ID).')
    for i, line in enumerate(todo, 1):
        print('[%d/%d] %s' % (i, len(todo), line[0]))
        to_ogg(speak(line[4], key, voice(line), args.model), ogg_path(*line[1:4]))
        cache[line[0]] = stamp(line)
        # saved after each line: a run cut short goes on where it stopped
        open(CACHE, 'w', encoding='utf-8', newline='\n').write(json.dumps(cache, indent=1, sort_keys=True) + '\n')
    write_sounds(all_lines)
    print('ok')


if __name__ == '__main__':
    main()
