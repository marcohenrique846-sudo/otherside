"""Floating progress bar for Claude Code (Windows).

A small always-on-top card in the bottom-right corner that shows how far Claude is in the current request, the step
it is on and what it is doing right now, fed by progress_hook.py through %LOCALAPPDATA%/OtherSideProgress.
— minimizes it to a pill, ♪ mutes the sounds, × hides it until the next request; drag it anywhere, double-click
toggles the pill. It animates only while something moves and closes itself after a while with nothing to show.
"""
import ctypes
import math
import os
import struct
import sys
import time
import wave
import tkinter as tk
import tkinter.font

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import progress_common as pc  # noqa: E402

try:
    import winsound
except ImportError:  # not on Windows: no sounds
    winsound = None

BG = "#14161d"
BORDER = "#2a2e3a"
TRACK = "#262a35"
TEXT = "#e8ebf2"
DIM = "#8a91a3"
GRAD_WORK = ("#35e0d0", "#8b6cff")
GRAD_WAIT = ("#ffcf5a", "#ff9a3c")
GRAD_DONE = ("#4ade80", "#22c3a6")
GRAD_IDLE = ("#6b7282", "#4b5160")

FULL = (372, 106)
PILL = (158, 40)
FAST_MS = 33
SLOW_MS = 400
QUIT_AFTER_DONE = 10 * 60
STALE_AFTER = 15 * 60


def hex_rgb(c):
    return int(c[1:3], 16), int(c[3:5], 16), int(c[5:7], 16)


def mix(a, b, t):
    ra, ga, ba = hex_rgb(a)
    rb, gb, bb = hex_rgb(b)
    t = max(0.0, min(1.0, t))
    return "#%02x%02x%02x" % (int(ra + (rb - ra) * t), int(ga + (gb - ga) * t), int(ba + (bb - ba) * t))


def ease_out(t):
    return 1 - (1 - t) ** 3


# ---------- sounds: small synthesized chimes, written once as wav files ----------

def make_sounds():
    rate = 22050

    def tone(freqs, length=0.11, gap=0.0, volume=0.22, decay=9.0):
        frames = []
        for i, f in enumerate(freqs):
            n = int(rate * length)
            for k in range(n):
                t = k / rate
                env = math.exp(-decay * t) * min(1.0, k / (rate * 0.004))
                v = math.sin(2 * math.pi * f * t) + 0.25 * math.sin(4 * math.pi * f * t)
                frames.append(volume * env * v / 1.25)
            frames.extend([0.0] * int(rate * gap))
        frames.extend([0.0] * int(rate * 0.25))
        return frames

    def chord_tail(freqs, start_gap=0.07, length=0.9, volume=0.2):
        # an arpeggio whose notes ring together, for the "done" chime
        total = int(rate * (start_gap * len(freqs) + length))
        out = [0.0] * total
        for i, f in enumerate(freqs):
            off = int(rate * start_gap * i)
            for k in range(total - off):
                t = k / rate
                env = math.exp(-4.5 * t) * min(1.0, k / (rate * 0.004))
                out[off + k] += volume * env * (math.sin(2 * math.pi * f * t) + 0.2 * math.sin(6 * math.pi * f * t)) / 1.2
        return out

    sounds = {
        "start": tone([659.25, 880.0], length=0.09, volume=0.18),
        "step": tone([1046.5, 1318.5], length=0.06, volume=0.12, decay=14.0),
        "done": chord_tail([523.25, 659.25, 783.99, 1046.5]),
        "attention": tone([880.0, 880.0], length=0.12, gap=0.06, volume=0.2, decay=7.0),
    }
    pc.ensure_dirs()
    for name, frames in sounds.items():
        path = os.path.join(pc.SOUNDS, name + ".wav")
        if os.path.exists(path):
            continue
        with wave.open(path, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(rate)
            w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, v)) * 32767)) for v in frames))


def play(name):
    if winsound is None:
        return
    path = os.path.join(pc.SOUNDS, name + ".wav")
    try:
        winsound.PlaySound(path, winsound.SND_FILENAME | winsound.SND_ASYNC | winsound.SND_NODEFAULT)
    except Exception:
        pass


# ---------- Windows bits ----------

def single_instance():
    try:
        ctypes.windll.kernel32.CreateMutexW(None, False, "Local\\OtherSideProgressOverlay")
        return ctypes.windll.kernel32.GetLastError() != 183  # ERROR_ALREADY_EXISTS
    except Exception:
        return True


def dpi_aware():
    try:
        ctypes.windll.shcore.SetProcessDpiAwareness(2)
    except Exception:
        try:
            ctypes.windll.user32.SetProcessDPIAware()
        except Exception:
            pass


def work_area(root):
    try:
        class RECT(ctypes.Structure):
            _fields_ = [("l", ctypes.c_long), ("t", ctypes.c_long), ("r", ctypes.c_long), ("b", ctypes.c_long)]
        r = RECT()
        ctypes.windll.user32.SystemParametersInfoW(0x30, 0, ctypes.byref(r), 0)  # SPI_GETWORKAREA
        return r.l, r.t, r.r, r.b
    except Exception:
        return 0, 0, root.winfo_screenwidth(), root.winfo_screenheight() - 48


def style_window(root):
    """Rounded corners (Windows 11), no taskbar/alt-tab entry, never takes the focus."""
    try:
        hwnd = ctypes.windll.user32.GetParent(root.winfo_id())
        pref = ctypes.c_int(2)  # DWMWCP_ROUND
        ctypes.windll.dwmapi.DwmSetWindowAttribute(hwnd, 33, ctypes.byref(pref), 4)
        GWL_EXSTYLE = -20
        ex = ctypes.windll.user32.GetWindowLongW(hwnd, GWL_EXSTYLE)
        ctypes.windll.user32.SetWindowLongW(hwnd, GWL_EXSTYLE, ex | 0x08000000 | 0x80)  # NOACTIVATE | TOOLWINDOW
    except Exception:
        pass


# ---------- the card ----------

class Overlay:
    def __init__(self):
        self.root = tk.Tk()
        self.root.withdraw()
        self.root.overrideredirect(True)
        self.root.attributes("-topmost", True)
        self.root.attributes("-alpha", 0.0)
        self.root.configure(bg=BG)
        self.s = self.root.winfo_fpixels("1i") / 96.0
        self.canvas = tk.Canvas(self.root, highlightthickness=0, bd=0, bg=BG)
        self.canvas.pack(fill="both", expand=True)

        self.cfg = pc.load_config()
        self.collapsed = bool(self.cfg.get("collapsed", False))
        self.muted = bool(self.cfg.get("muted", False))
        self.state = None
        self.sid = None
        self.others = 0
        self.shown_pct = 0.0
        self.alpha = 0.0
        self.alpha_target = 0.97
        self.slide = 1.0
        self.closing = False
        self.heard = {}
        self.last_poll = 0.0
        self.last_alive = 0.0
        self.mouse = (-1, -1)
        self.press = None
        self.dragged = False
        self.buttons = {}
        self.flash = 0.0
        self.t0 = time.time()
        self.f_title = tk.font.Font(family="Segoe UI Semibold", size=10)
        self.f_step = tk.font.Font(family="Segoe UI", size=9)
        self.f_small = tk.font.Font(family="Segoe UI", size=8)
        self.f_pct = tk.font.Font(family="Segoe UI Semibold", size=15)
        self.f_pill = tk.font.Font(family="Segoe UI Semibold", size=11)
        self.f_button = tk.font.Font(family="Segoe UI", size=10)
        self.fitted = {}

        self.canvas.bind("<Motion>", self.on_motion)
        self.canvas.bind("<Leave>", lambda e: self.set_mouse(-1, -1))
        self.canvas.bind("<ButtonPress-1>", self.on_press)
        self.canvas.bind("<B1-Motion>", self.on_drag)
        self.canvas.bind("<ButtonRelease-1>", self.on_release)
        self.canvas.bind("<Double-Button-1>", lambda e: self.toggle())

        # sounds made before this overlay started are skipped, except the one that just launched it
        self.poll(force=True)
        self.place()
        self.root.deiconify()
        self.root.update_idletasks()
        style_window(self.root)
        self.tick()

    # ----- geometry -----
    def px(self, v):
        return int(round(v * self.s))

    def size(self):
        w, h = PILL if self.collapsed else FULL
        return self.px(w), self.px(h)

    def place(self):
        w, h = self.size()
        l, t, r, b = work_area(self.root)
        anchor = self.cfg.get("anchor")  # bottom-right corner, so the card grows up and left
        if anchor:
            ax, ay = anchor
            ax = max(l + w, min(r, ax))
            ay = max(t + h, min(b, ay))
        else:
            ax, ay = r - self.px(16), b - self.px(16)
        self.anchor = (ax, ay)
        y = ay - h + int(self.px(14) * (1 - ease_out(1 - self.slide)))
        self.root.geometry("%dx%d+%d+%d" % (w, h, ax - w, y))

    def toggle(self):
        self.collapsed = not self.collapsed
        self.cfg["collapsed"] = self.collapsed
        pc.save_config(self.cfg)
        self.place()

    # ----- input -----
    def set_mouse(self, x, y):
        self.mouse = (x, y)

    def on_motion(self, e):
        self.mouse = (e.x, e.y)
        self.canvas.configure(cursor="hand2" if self.button_at(e.x, e.y) else "")

    def on_press(self, e):
        self.press = (e.x_root, e.y_root, self.anchor)
        self.dragged = False

    def on_drag(self, e):
        if not self.press:
            return
        x0, y0, (ax, ay) = self.press
        dx, dy = e.x_root - x0, e.y_root - y0
        if abs(dx) + abs(dy) > 4:
            self.dragged = True
        if self.dragged:
            self.cfg["anchor"] = [ax + dx, ay + dy]
            self.place()

    def on_release(self, e):
        if self.dragged:
            pc.save_config(self.cfg)
        else:
            name = self.button_at(e.x, e.y)
            if name == "min":
                self.toggle()
            elif name == "sound":
                self.muted = not self.muted
                self.cfg["muted"] = self.muted
                pc.save_config(self.cfg)
                if not self.muted:
                    play("step")
            elif name == "close":
                self.cfg["dismissed"] = True
                pc.save_config(self.cfg)
                self.closing = True
                self.alpha_target = 0.0
        self.press = None

    def button_at(self, x, y):
        for name, (x1, y1, x2, y2) in self.buttons.items():
            if x1 <= x <= x2 and y1 <= y <= y2:
                return name
        return None

    # ----- data -----
    def poll(self, force=False):
        now = time.time()
        if not force and now - self.last_poll < 0.25:
            return
        self.last_poll = now
        best, best_t, others = None, 0.0, 0
        try:
            entries = list(os.scandir(pc.SESSIONS))
        except OSError:
            entries = []
        for entry in entries:
            if not entry.name.endswith(".json"):
                continue
            try:
                mtime = entry.stat().st_mtime
            except OSError:
                continue
            if now - mtime > 2 * 86400:
                try:
                    os.remove(entry.path)
                except OSError:
                    pass
                continue
            state = pc.read_json(entry.path, None)
            if not state:
                continue
            updated = float(state.get("updated", mtime))
            sid = entry.name[:-5]
            sid_sound = state.get("sound_id", 0)
            if self.heard.get(sid) != sid_sound:
                fresh = now - float(state.get("sound_at", 0)) < 4 and not force
                if force:
                    fresh = now - float(state.get("sound_at", 0)) < 2.5
                self.heard[sid] = sid_sound
                if fresh and state.get("sound") and not self.muted:
                    play(state["sound"])
                if fresh and state.get("sound") == "step":
                    self.flash = 1.0
            if state.get("status") in ("working", "waiting") and now - updated < 300:
                others += 1
            if updated > best_t:
                best, best_t = (sid, state), updated
        if best:
            sid, state = best
            if sid != self.sid:
                self.shown_pct = 0.0 if state.get("status") != "done" else 100.0
                self.sid = sid
            elif self.state and state.get("started") != self.state.get("started"):
                self.shown_pct = 0.0  # a new request in the same session
                if self.collapsed and state.get("status") != "done":
                    self.toggle()  # every new request shows the whole card again
            self.state = state
        current = 1 if self.state and self.state.get("status") in ("working", "waiting") else 0
        self.others = max(0, others - current)

    def status(self):
        st = self.state or {}
        status = st.get("status", "working")
        if status == "working" and time.time() - float(st.get("updated", 0)) > STALE_AFTER:
            return "stale"
        return status

    # ----- loop -----
    def tick(self):
        now = time.time()
        self.poll()
        if now - self.last_alive > 2:
            self.last_alive = now
            try:
                open(pc.ALIVE, "a").close()
                os.utime(pc.ALIVE, None)
            except OSError:
                pass

        status = self.status()
        st = self.state or {}
        target = 100.0 if status == "done" else float(st.get("pct", 0.0))
        moving = abs(target - self.shown_pct) > 0.05
        self.shown_pct += (target - self.shown_pct) * (0.10 if moving else 1.0)

        if abs(self.alpha - self.alpha_target) > 0.01:
            self.alpha += (self.alpha_target - self.alpha) * 0.2
            self.root.attributes("-alpha", max(0.0, min(1.0, self.alpha)))
            moving = True
        elif self.closing:
            self.root.destroy()
            return
        if self.slide > 0.001:
            self.slide = max(0.0, self.slide - 0.08)
            self.place()
            moving = True
        self.flash = max(0.0, self.flash - 0.04)

        if status == "done" and now - float(st.get("finished", st.get("updated", now))) > QUIT_AFTER_DONE:
            self.closing = True
            self.alpha_target = 0.0
        if not self.state and now - self.t0 > 30:
            self.closing = True
            self.alpha_target = 0.0

        self.draw(status, now)
        animate = moving or status in ("working", "waiting") or self.flash > 0
        self.root.after(FAST_MS if animate else SLOW_MS, self.tick)

    # ----- drawing -----
    def round_rect(self, x1, y1, x2, y2, r, **kw):
        r = min(r, (x2 - x1) / 2, (y2 - y1) / 2)
        pts = [x1 + r, y1, x2 - r, y1, x2, y1, x2, y1 + r, x2, y2 - r, x2, y2, x2 - r, y2, x1 + r, y2,
               x1, y2, x1, y2 - r, x1, y1 + r, x1, y1]
        return self.canvas.create_polygon(pts, smooth=True, **kw)

    def bar(self, x1, y1, x2, y2, frac, grad, now, shimmer):
        c = self.canvas
        h = y2 - y1
        self.round_rect(x1, y1, x2, y2, h / 2, fill=TRACK, outline="")
        fill_w = (x2 - x1) * max(0.0, min(1.0, frac))
        if fill_w < 1:
            return
        segs = max(1, int(fill_w / self.px(4)))
        sx = None
        if shimmer:
            period = 1.8
            p = (now % period) / period
            sx = x1 + (fill_w + self.px(60)) * p - self.px(30)
        seg_w = fill_w / segs
        for i in range(segs):
            a = x1 + i * seg_w
            mid = a + seg_w / 2
            color = mix(grad[0], grad[1], (mid - x1) / max(1.0, x2 - x1))
            if sx is not None:
                d = (mid - sx) / self.px(22)
                color = mix(color, "#ffffff", 0.45 * math.exp(-d * d))
            if self.flash > 0:
                color = mix(color, "#ffffff", 0.35 * self.flash)
            # the ends are drawn round; the middle as plain strips
            if i == 0 or i == segs - 1:
                left = a if i else x1
                right = a + seg_w + 0.5
                if segs == 1:
                    self.round_rect(x1, y1, x1 + max(fill_w, h), y2, h / 2, fill=color, outline="")
                elif i == 0:
                    self.round_rect(left, y1, right + h / 2, y2, h / 2, fill=color, outline="")
                else:
                    self.round_rect(a - h / 2, y1, x1 + fill_w, y2, h / 2, fill=color, outline="")
            else:
                c.create_rectangle(a, y1, a + seg_w + 0.6, y2, fill=color, outline="")

    def dot(self, x, y, status, now, grad):
        c = self.canvas
        r = self.px(4.5)
        if status == "done":
            c.create_oval(x - r * 1.7, y - r * 1.7, x + r * 1.7, y + r * 1.7, fill=GRAD_DONE[0], outline="")
            c.create_line(x - r * 0.8, y, x - r * 0.15, y + r * 0.7, x + r * 0.9, y - r * 0.7,
                          fill=BG, width=max(2, self.px(2)), capstyle="round", joinstyle="round")
            return
        if status == "stale":
            c.create_oval(x - r, y - r, x + r, y + r, fill=GRAD_IDLE[0], outline="")
            return
        if status == "waiting":
            on = (now % 1.0) < 0.6
            c.create_oval(x - r, y - r, x + r, y + r, fill=grad[0] if on else mix(grad[0], BG, 0.6), outline="")
            return
        p = (now % 1.4) / 1.4
        ring = r + self.px(7) * ease_out(p)
        c.create_oval(x - ring, y - ring, x + ring, y + ring, outline=mix(grad[0], BG, p), width=max(1, self.px(1.5)))
        rr = r * (0.9 + 0.12 * math.sin(now * 5))
        c.create_oval(x - rr, y - rr, x + rr, y + rr, fill=grad[0], outline="")

    def button(self, name, x, y, label, color=None):
        c = self.canvas
        size = self.px(11)
        hot = self.button_at(*self.mouse) == name
        if hot:
            c.create_oval(x - size, y - size, x + size, y + size, fill=mix(BG, "#ffffff", 0.1), outline="")
        c.create_text(x, y, text=label, fill=color or (TEXT if hot else DIM), font=self.f_button)
        self.buttons[name] = (x - size, y - size, x + size, y + size)

    def fit(self, text, font, width):
        # trims text with an ellipsis until it fits in width pixels (cached: it runs every frame)
        key = (text, str(font), int(width))
        if key not in self.fitted:
            out = text
            if font.measure(text) > width:
                while out and font.measure(out + "…") > width:
                    out = out[:-1]
                out += "…"
            if len(self.fitted) > 200:
                self.fitted.clear()
            self.fitted[key] = out
        return self.fitted[key]

    def draw(self, status, now):
        c = self.canvas
        c.delete("all")
        self.buttons = {}
        w, h = self.size()
        st = self.state or {}
        grad = {"working": GRAD_WORK, "waiting": GRAD_WAIT, "done": GRAD_DONE}.get(status, GRAD_IDLE)
        c.create_rectangle(0, 0, w - 1, h - 1, outline=BORDER, fill=BG)
        pct = int(round(self.shown_pct)) if status != "done" else 100
        if not self.state:
            pct = 0

        if self.collapsed:
            cy = h / 2
            self.dot(self.px(18), cy, status, now, grad)
            c.create_text(self.px(34), cy, text="%d%%" % pct, anchor="w", fill=TEXT, font=self.f_pill)
            self.bar(self.px(78), cy - self.px(3), self.px(122), cy + self.px(3), self.shown_pct / 100, grad, now,
                     status == "working")
            self.button("min", w - self.px(18), cy, "▴")
            return

        pad = self.px(16)
        # header: dot, title, buttons
        hy = self.px(19)
        self.dot(pad + self.px(3), hy, status, now, grad)
        title = st.get("title") or "Claude"
        if status == "done":
            title = "Pronto! · " + title
        elif status == "waiting":
            title = "Aguardando você"
        elif status == "stale":
            title = "Sem notícias · " + title
        title_font = self.f_title
        right_buttons = w - self.px(84)
        c.create_text(pad + self.px(16), hy, text=self.fit(title, title_font, right_buttons - pad - self.px(20)),
                      anchor="w", fill=TEXT, font=title_font)
        self.button("sound", w - self.px(70), hy, "♪", color=mix(DIM, BG, 0.6) if self.muted else None)
        if self.muted:
            c.create_line(w - self.px(77), hy + self.px(6), w - self.px(63), hy - self.px(6), fill=DIM,
                          width=max(1, self.px(1.3)))
        self.button("min", w - self.px(46), hy, "—")
        self.button("close", w - self.px(22), hy, "×")

        # current step
        plan = st.get("plan") or []
        step_line = ""
        if plan:
            idx = next((i for i, p in enumerate(plan) if p.get("status") == "in_progress"), -1)
            done = sum(1 for p in plan if p.get("status") == "completed")
            if idx >= 0:
                step_line = "Etapa %d de %d · %s" % (idx + 1, len(plan), plan[idx].get("content", ""))
            else:
                step_line = "%d de %d etapas concluídas" % (done, len(plan))
        elif status == "working":
            step_line = "Entendendo o pedido"
        elif not self.state:
            step_line = "Esperando um pedido"
        step_font = self.f_step
        c.create_text(pad, self.px(42), text=self.fit(step_line, step_font, w - 2 * pad), anchor="w",
                      fill=mix(TEXT, DIM, 0.35), font=step_font)

        # bar and percentage
        by = self.px(64)
        pct_x = w - pad
        self.bar(pad, by - self.px(4), w - self.px(78), by + self.px(4), self.shown_pct / 100, grad, now,
                 status == "working")
        c.create_text(pct_x, by, text="%d%%" % pct, anchor="e", fill=TEXT, font=self.f_pct)

        # what it is doing now, elapsed time, other sessions
        ay = self.px(88)
        started = float(st.get("started", now))
        end = float(st.get("finished", now)) if status == "done" else now
        secs = max(0, int(end - started)) if self.state else 0
        clock = "%d:%02d" % (secs // 60, secs % 60) if secs < 3600 else "%dh%02d" % (secs // 3600, secs // 60 % 60)
        extra = ("  · +%d %s" % (self.others, "sessão" if self.others == 1 else "sessões")) if self.others else ""
        right = clock + extra
        small = self.f_small
        right_w = small.measure(right)
        action = "▸ " + (st.get("action") or "…")
        c.create_text(pad, ay, text=self.fit(action, small, w - 2 * pad - right_w - self.px(10)), anchor="w",
                      fill=DIM, font=small)
        c.create_text(w - pad, ay, text=right, anchor="e", fill=mix(DIM, BG, 0.25), font=small)


def main():
    if not single_instance():
        return
    dpi_aware()
    make_sounds()
    Overlay().root.mainloop()


if __name__ == "__main__":
    main()
