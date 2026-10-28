"""Shared paths and state helpers for the Claude progress bar (hook + overlay)."""
import json
import os
import time

BASE = os.path.join(os.environ.get("LOCALAPPDATA") or os.path.expanduser("~"), "OtherSideProgress")
SESSIONS = os.path.join(BASE, "sessions")
SOUNDS = os.path.join(BASE, "sounds")
CONFIG = os.path.join(BASE, "config.json")
ALIVE = os.path.join(BASE, "overlay.alive")


def ensure_dirs():
    os.makedirs(SESSIONS, exist_ok=True)
    os.makedirs(SOUNDS, exist_ok=True)


def read_json(path, default):
    try:
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return default


def write_json(path, value):
    tmp = path + ".tmp%d" % os.getpid()
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(value, f, ensure_ascii=False)
    os.replace(tmp, path)


def load_config():
    return read_json(CONFIG, {})


def save_config(cfg):
    ensure_dirs()
    write_json(CONFIG, cfg)


def session_path(sid):
    safe = "".join(c for c in sid if c.isalnum() or c in "-_")[:80] or "default"
    return os.path.join(SESSIONS, safe + ".json")


class Lock:
    """A lock file shared by the hook processes of one session (parallel tool calls run their hooks at once)."""

    def __init__(self, path, timeout=1.5):
        self.path = path + ".lock"
        self.timeout = timeout
        self.fd = None

    def __enter__(self):
        end = time.time() + self.timeout
        while True:
            try:
                self.fd = os.open(self.path, os.O_CREAT | os.O_EXCL | os.O_WRONLY)
                return self
            except FileExistsError:
                try:
                    if time.time() - os.path.getmtime(self.path) > 5:
                        os.remove(self.path)  # left behind by a killed hook
                        continue
                except OSError:
                    pass
                if time.time() > end:
                    return self  # better a lost update than a stuck tool call
                time.sleep(0.02)

    def __exit__(self, *exc):
        if self.fd is not None:
            os.close(self.fd)
            try:
                os.remove(self.path)
            except OSError:
                pass


def overlay_alive():
    try:
        return time.time() - os.path.getmtime(ALIVE) < 6
    except OSError:
        return False
