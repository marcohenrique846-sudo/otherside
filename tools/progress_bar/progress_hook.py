"""Claude Code hook: turns the session's events into progress for the floating bar.

Registered for UserPromptSubmit, PreToolUse, PostToolUse, Notification and Stop. Reads the event JSON on stdin,
updates %LOCALAPPDATA%/OtherSideProgress/sessions/<session>.json and starts the overlay when it is not running.
Never prints and always exits 0, so it can't get in the way of the session.
"""
import json
import os
import re
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import progress_common as pc  # noqa: E402

# (piece of the command, what the bar shows), first match wins
COMMANDS = [
    ("runGameTestServer", "Rodando os GameTests"),
    ("runClient", "Testando dentro do jogo"),
    ("generateAssets", "Gerando texturas e estruturas"),
    ("gradlew build", "Compilando e exportando o jar"),
    ("gradlew compileJava", "Compilando o código"),
    ("gradlew", "Rodando o Gradle"),
    ("bestiary_texts", "Atualizando o bestiário"),
    ("git push", "Enviando para o GitHub"),
    ("git commit", "Salvando o commit"),
    ("git add", "Preparando o commit"),
    ("git ", "Conferindo o Git"),
    ("ffmpeg", "Convertendo áudio"),
    ("bbmodel", "Convertendo modelos do Blockbench"),
    ("java", "Rodando uma ferramenta Java"),
    ("python", "Rodando um script"),
]


def base(path):
    return os.path.basename(str(path or "").replace("\\", "/").rstrip("/")) or "arquivo"


def cut(text, n):
    text = " ".join(str(text or "").split())
    return text if len(text) <= n else text[: n - 1] + "…"


def describe(tool, inp):
    """A short pt-BR line for what the tool call is doing, or None to keep the current one."""
    if tool == "Read":
        return "Lendo " + base(inp.get("file_path"))
    if tool in ("Edit", "MultiEdit", "NotebookEdit"):
        return "Editando " + base(inp.get("file_path") or inp.get("notebook_path"))
    if tool == "Write":
        return "Escrevendo " + base(inp.get("file_path"))
    if tool == "Grep":
        return "Procurando “%s” no código" % cut(inp.get("pattern"), 22)
    if tool == "Glob":
        return "Procurando arquivos"
    if tool in ("Bash", "PowerShell"):
        cmd = str(inp.get("command") or "")
        for piece, label in COMMANDS:
            if piece in cmd:
                return label
        return cut(inp.get("description"), 48) or "Rodando um comando"
    if tool in ("Agent", "Task"):
        return "Delegando: " + cut(inp.get("description"), 40)
    if tool == "WebSearch":
        return "Pesquisando na web"
    if tool == "WebFetch":
        return "Lendo uma página da web"
    if tool == "Monitor":
        return "Acompanhando um processo"
    if tool == "Skill":
        return "Carregando instruções"
    if tool == "Artifact":
        return "Publicando uma página"
    if tool == "mcp__ccd_turn__wrap_up":
        return "Finalizando"
    if tool.startswith("mcp__ccd_turn__") or tool == "ToolSearch":
        return None
    if "Browser" in tool or "chrome" in tool:
        return "Usando o navegador"
    return "Trabalhando"


def new_state():
    return {"title": "", "plan": [], "calls": 0, "step_calls": 0, "pct": 0.0, "status": "working",
            "action": "", "started": time.time(), "updated": time.time(), "sound": "", "sound_id": 0, "sound_at": 0}


def sound(state, name):
    state["sound"] = name
    state["sound_id"] = state.get("sound_id", 0) + 1
    state["sound_at"] = time.time()


def current_step(plan):
    for i, item in enumerate(plan):
        if item.get("status") == "in_progress":
            return i
    return -1


def apply_plan(state, inp):
    """Mirrors mcp__ccd_turn__update_plan: a whole new list, advance, or done/start by 1-based index."""
    plan = state.get("plan") or []
    before = current_step(plan)
    done_before = sum(1 for p in plan if p.get("status") == "completed")
    if isinstance(inp.get("items"), list):
        plan = [{"content": str(i.get("content", "")), "status": str(i.get("status", "pending"))}
                for i in inp["items"] if isinstance(i, dict)]
    if inp.get("advance"):
        i = current_step(plan)
        if i >= 0:
            plan[i]["status"] = "completed"
        for item in plan:
            if item["status"] == "pending":
                item["status"] = "in_progress"
                break
    for n in inp.get("done") or []:
        if isinstance(n, int) and 1 <= n <= len(plan):
            plan[n - 1]["status"] = "completed"
    n = inp.get("start")
    if isinstance(n, int) and 1 <= n <= len(plan):
        plan[n - 1]["status"] = "in_progress"
    state["plan"] = plan
    if current_step(plan) != before:
        state["step_calls"] = 0
    if sum(1 for p in plan if p.get("status") == "completed") > done_before:
        sound(state, "step")


def progress(state):
    """0..99 while working: finished steps plus a share of the current one that grows with each tool call."""
    plan = state.get("plan") or []
    if not plan:
        return 35.0 * (1 - 0.93 ** state.get("calls", 0))
    done = sum(1 for p in plan if p.get("status") == "completed")
    partial = 0.0
    if current_step(plan) >= 0:
        partial = 0.85 * (1 - 0.8 ** state.get("step_calls", 0))
    return min(99.0, 100.0 * (done + partial) / len(plan))


def title_of(prompt):
    text = str(prompt or "").strip()
    text = re.sub(r"^#+\s*\d+(\.\d+)*\s*", "", text)  # "##1.34.0 ..." asks for a version
    first = text.splitlines()[0] if text else ""
    return cut(first, 60) or "Novo pedido"


def handle(state, data):
    event = data.get("hook_event_name", "")
    tool = str(data.get("tool_name") or "")
    inp = data.get("tool_input") if isinstance(data.get("tool_input"), dict) else {}
    now = time.time()
    if event == "UserPromptSubmit":
        prompt = str(data.get("prompt") or "")
        if prompt.lstrip().startswith("/") or prompt.lstrip().startswith("<"):
            return False  # slash commands and app events are not requests
        if state.get("status") in ("working", "waiting") and now - state.get("updated", 0) < 300:
            return False  # a message sent mid-work joins the request under way: keep its plan and percentage
        state.clear()
        state.update(new_state())
        state["title"] = title_of(prompt)
        state["action"] = "Lendo o pedido"
        sound(state, "start")
    elif event == "PreToolUse":
        if state.get("status") == "done":
            return False  # a tool after Stop belongs to no request (e.g. a background notice)
        state["status"] = "working"
        if tool == "mcp__ccd_turn__update_plan":
            apply_plan(state, inp)
        elif tool == "mcp__ccd_turn__wrap_up":
            for item in state.get("plan") or []:
                item["status"] = "completed"
        elif tool != "ToolSearch":
            state["calls"] = state.get("calls", 0) + 1
            state["step_calls"] = state.get("step_calls", 0) + 1
        label = describe(tool, inp)
        if label:
            state["action"] = label
    elif event == "PostToolUse":
        if state.get("status") != "waiting":
            return False
        state["status"] = "working"
    elif event == "Notification":
        kind = str(data.get("notification_type") or "")
        message = str(data.get("message") or "").lower()
        if state.get("status") == "done" or kind == "idle_prompt" or "waiting for your input" in message:
            return False
        state["status"] = "waiting"
        state["action"] = "Esperando sua aprovação"
        sound(state, "attention")
    elif event == "Stop":
        if state.get("status") == "done":
            return False
        state["status"] = "done"
        state["action"] = "Pronto!"
        state["finished"] = now
        for item in state.get("plan") or []:
            item["status"] = "completed"
        sound(state, "done")
    else:
        return False
    if state["status"] == "done":
        state["pct"] = 100.0
    else:
        state["pct"] = max(float(state.get("pct", 0.0)), progress(state))
    state["updated"] = now
    state["cwd"] = data.get("cwd", state.get("cwd", ""))
    return True


def launch_overlay(event):
    if pc.overlay_alive():
        return
    cfg = pc.load_config()
    if event == "UserPromptSubmit":
        if cfg.get("dismissed") or cfg.get("collapsed"):
            cfg["dismissed"] = False
            cfg["collapsed"] = False  # every new request opens the whole card
            pc.save_config(cfg)
    elif cfg.get("dismissed") or event in ("Stop", "PostToolUse"):
        return
    import subprocess
    exe = os.path.join(os.path.dirname(sys.executable), "pythonw.exe")
    if not os.path.exists(exe):
        exe = sys.executable
    script = os.path.join(os.path.dirname(os.path.abspath(__file__)), "progress_overlay.pyw")
    flags = 0x00000008 | 0x00000200  # DETACHED_PROCESS | CREATE_NEW_PROCESS_GROUP
    for extra in (0x01000000, 0):  # try CREATE_BREAKAWAY_FROM_JOB first, so closing the hook's job keeps it alive
        try:
            subprocess.Popen([exe, script], creationflags=flags | extra, close_fds=True,
                             stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            # mark it alive now, so the next hooks don't start a second one while this one boots
            open(pc.ALIVE, "a").close()
            os.utime(pc.ALIVE, None)
            return
        except OSError:
            continue


def main():
    try:
        data = json.loads(sys.stdin.buffer.read().decode("utf-8", "replace"))
        sid = str(data.get("session_id") or "default")
        pc.ensure_dirs()
        path = pc.session_path(sid)
        with pc.Lock(path):
            state = pc.read_json(path, None) or new_state()
            changed = handle(state, data)
            if changed:
                pc.write_json(path, state)
        if changed:
            launch_overlay(data.get("hook_event_name", ""))
    except Exception:
        try:
            import traceback
            with open(os.path.join(pc.BASE, "hook_errors.log"), "a", encoding="utf-8") as f:
                f.write(time.strftime("%Y-%m-%d %H:%M:%S ") + traceback.format_exc() + "\n")
        except Exception:
            pass


if __name__ == "__main__":
    main()
    sys.exit(0)
