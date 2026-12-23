#!/usr/bin/env python3
"""1.73.0: Mit's voice, spoken by Fish Audio from the lines in pt_br.json (1.91.0: the older Mit's too, with a voice of her own).

Needs the FISH_API_KEY environment variable (never written anywhere) and ffmpeg. For each line
(dialogue.otherside.<who>.<stage>.<n>) it asks the TTS for that speaker's voice, turns the answer into a mono ogg under
assets/otherside/sounds/voice/<who>/, and writes their entries into sounds.json. A line already spoken with the same text is
kept (tools/mit_voice_lines.json remembers the texts), so only new or changed lines cost anything.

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

# who speaks: their voice, and the file that remembers what they have said
SPEAKERS = {
    "mit": ("570b3b9c665a451398cb2dfac081de6c", "mit_voice_lines.json"),
    "mit_older": ("ff82d6154bbc4897b7571b067c6f99f4", "mit_older_voice_lines.json"),
}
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


def speaker(who, voice, memory_path, lang, sounds, force):
    prefix = "dialogue.otherside.%s." % who
    out = os.path.join(ASSETS, "sounds", "voice", who)
    lines = {k[len(prefix):].replace(".", "_"): v for k, v in lang.items() if k.startswith(prefix)}
    memory = json.load(open(memory_path, encoding="utf-8")) if os.path.exists(memory_path) else {}
    os.makedirs(out, exist_ok=True)
    key = os.environ.get("FISH_API_KEY")
    for name, text in sorted(lines.items()):
        path = os.path.join(out, name + ".ogg")
        if not force and memory.get(name) == text and os.path.exists(path):
            continue
        if not key:
            sys.exit("Set the FISH_API_KEY environment variable first.")
        to_ogg(speak(text, key, voice), path)
        memory[name] = text
        json.dump(memory, open(memory_path, "w", encoding="utf-8", newline="\n"), ensure_ascii=False, indent=2, sort_keys=True)
        print("spoken", who, name, os.path.getsize(path), "bytes", flush=True)
    for name in [k for k in sounds if k.startswith("voice.%s." % who)]:
        del sounds[name]
    for name in sorted(lines):
        sounds["voice.%s.%s" % (who, name)] = {"sounds": [{"name": "otherside:voice/%s/%s" % (who, name), "stream": True}]}
    print(who, "lines:", len(lines))


def main():
    lang = json.load(open(os.path.join(ASSETS, "lang", "pt_br.json"), encoding="utf-8"))
    sounds_path = os.path.join(ASSETS, "sounds.json")
    sounds = json.load(open(sounds_path, encoding="utf-8"))
    for who, (voice, memory) in SPEAKERS.items():
        speaker(who, voice, os.path.join(ROOT, "tools", memory), lang, sounds, "--force" in sys.argv)
    with open(sounds_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
