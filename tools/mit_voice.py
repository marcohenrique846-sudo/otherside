#!/usr/bin/env python3
"""1.73.0: Mit's voice, spoken by Fish Audio from the lines in pt_br.json (1.91.0: the older Mit's too, with a voice
of her own; 1.91.1: she speaks both Portuguese and English, each with its voice).

Needs the FISH_API_KEY environment variable (never written anywhere) and ffmpeg. For each line
(dialogue.otherside.<who>.<stage>.<n>) it asks the TTS for that speaker's voice, turns the answer into a mono ogg under
assets/otherside/sounds/voice/<who>/ (<who>/<lang>/ for who speaks more than one language), and writes their entries into sounds.json. A line already spoken with the same text and
voice is kept (tools/*_voice_lines*.json remember them), so only new or changed lines cost anything.

    python tools/mit_voice.py            # speaks what is missing or changed
    python tools/mit_voice.py --force    # speaks everything again
"""
import json
import os
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed

# who speaks, the language of the texts, whether it is one of several (then it is in the folder's and the sounds' names),
# the voice, and the file that remembers what they have said
SPEAKERS = [
    ("mit", "pt_br", False, "570b3b9c665a451398cb2dfac081de6c", "mit_voice_lines.json"),
    ("mit_older", "pt_br", True, "16b5627505324cae82edc5d02311564a", "mit_older_voice_lines_pt_br.json"),
    ("mit_older", "en_us", True, "8ac193f2ae964c02ad0ef4f93d09e5d6", "mit_older_voice_lines_en_us.json"),
]
AT_ONCE = 3  # how many lines are asked for at the same time
MODEL = "s2.1-pro-free"  # the free model (the account has no paid API credit)
ROOT = os.path.normpath(os.path.join(os.path.dirname(__file__), ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "otherside")


def speak(text, key, voice):
    body = json.dumps({"text": text, "reference_id": voice, "format": "wav", "normalize": True,
                       "latency": "normal"}).encode("utf-8")
    request = urllib.request.Request("https://api.fish.audio/v1/tts", data=body, method="POST", headers={
        "Authorization": "Bearer " + key, "Content-Type": "application/json", "model": MODEL,
        "User-Agent": "mod-voice-tool"})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(request, timeout=120) as answer:
                return answer.read()
        except urllib.error.HTTPError as error:
            if error.code != 429 and error.code < 500 or attempt == 3:
                sys.exit("Fish Audio answered %d: %s" % (error.code, error.read()[:300].decode("utf-8", "replace")))
        except urllib.error.URLError as error:
            if attempt == 3:
                sys.exit("Fish Audio could not be reached: %s" % error.reason)
        time.sleep(3 * (attempt + 1))
    return b""


def to_ogg(wav, path):
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as temp:
        temp.write(wav)
    try:
        # mono 44.1 kHz; the silence at both ends cut off, the loudness evened out across the lines
        trim = "silenceremove=start_periods=1:start_threshold=-50dB:start_silence=0.05"
        subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", temp.name, "-af",
                        trim + ",areverse," + trim + ",areverse,loudnorm=I=-16:TP=-1.5", "-ac", "1", "-ar", "44100",
                        "-c:a", "libvorbis", "-q:a", "5", path], check=True)
    finally:
        os.unlink(temp.name)


def speaker(who, code, several, voice, memory_path, sounds, force):
    lang = json.load(open(os.path.join(ASSETS, "lang", code + ".json"), encoding="utf-8"))
    prefix = "dialogue.otherside.%s." % who
    folder = who + "/" + code if several else who
    event = "voice." + folder.replace("/", ".")
    out = os.path.join(ASSETS, "sounds", "voice", *folder.split("/"))
    lines = {k[len(prefix):].replace(".", "_"): v for k, v in lang.items() if k.startswith(prefix)}
    memory = json.load(open(memory_path, encoding="utf-8")) if os.path.exists(memory_path) else {}
    os.makedirs(out, exist_ok=True)
    key = os.environ.get("FISH_API_KEY")
    if memory.get("_voice", voice) != voice:
        memory = {}
    memory["_voice"] = voice

    def path_of(name):
        return os.path.join(out, name + ".ogg")

    todo = [n for n in sorted(lines) if force or memory.get(n) != lines[n] or not os.path.exists(path_of(n))]
    if todo and not key:
        sys.exit("Set the FISH_API_KEY environment variable first.")
    with ThreadPoolExecutor(AT_ONCE) as pool:
        work = {pool.submit(lambda n: to_ogg(speak(lines[n], key, voice), path_of(n)), n): n for n in todo}
        for done in as_completed(work):
            done.result()
            memory[work[done]] = lines[work[done]]
            with open(memory_path, "w", encoding="utf-8", newline="\n") as f:
                json.dump(memory, f, ensure_ascii=False, indent=2, sort_keys=True)
            print("spoken", folder, work[done], os.path.getsize(path_of(work[done])), "bytes", flush=True)
    for name in [k for k in sounds if k.startswith(event + ".") and k.count(".") == event.count(".") + 1]:
        del sounds[name]
    for name in sorted(lines):
        sounds[event + "." + name] = {"sounds": [{"name": "otherside:voice/%s/%s" % (folder, name), "stream": True}]}
    print(folder, "lines:", len(lines))


def main():
    sounds_path = os.path.join(ASSETS, "sounds.json")
    sounds = json.load(open(sounds_path, encoding="utf-8"))
    for who, code, several, voice, memory in SPEAKERS:
        speaker(who, code, several, voice, os.path.join(ROOT, "tools", memory), sounds, "--force" in sys.argv)
    with open(sounds_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
