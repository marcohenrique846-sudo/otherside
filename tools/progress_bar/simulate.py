"""Plays a fake mod update through progress_hook.py, to see the bar without a real session.

    python tools/progress_bar/simulate.py          (about 25 s)
    python tools/progress_bar/simulate.py fast     (about 8 s)
"""
import json
import os
import subprocess
import sys
import time

HOOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "progress_hook.py")
SID = "simulacao"
SPEED = 0.3 if "fast" in sys.argv else 1.0

STEPS = ["Ler o LOGS e o pedido", "Criar o bloco novo", "Adicionar GameTests", "Rodar os GameTests e o build",
         "Atualizar changelog e LOGS", "Commit e push"]


def send(event, wait=0.8, **extra):
    data = {"session_id": SID, "hook_event_name": event, "cwd": os.getcwd()}
    data.update(extra)
    subprocess.run([sys.executable, HOOK], input=json.dumps(data).encode("utf-8"))
    time.sleep(wait * SPEED)


def tool(name, wait=0.8, **inp):
    send("PreToolUse", wait, tool_name=name, tool_input=inp)


send("UserPromptSubmit", 1.5, prompt="##1.36.0 Adicione um bloco de cristal que brilha à noite")
tool("mcp__ccd_turn__update_plan", 0.3, items=[{"content": s, "status": "in_progress" if i == 0 else "pending"}
                                               for i, s in enumerate(STEPS)])
tool("Read", file_path="F:/Mod/otherside-template-1.21.1/LOGS.md")
tool("mcp__ccd_turn__update_plan", 0.3, advance=True)
tool("Read", file_path="src/main/java/com/marco/otherside/OtherSide.java")
tool("Write", file_path="src/main/java/com/marco/otherside/block/CrystalBlock.java")
tool("Edit", file_path="src/main/java/com/marco/otherside/OtherSide.java")
tool("mcp__ccd_turn__update_plan", 0.3, advance=True)
tool("Edit", file_path="src/main/java/com/marco/otherside/gametest/OtherSideGameTests.java")
tool("mcp__ccd_turn__update_plan", 0.3, advance=True)
tool("Bash", 3.0, command="./gradlew runGameTestServer")
send("Notification", 2.5, message="Claude needs your permission to use Bash", notification_type="permission_prompt")
tool("Bash", 3.0, command="./gradlew build")
tool("mcp__ccd_turn__update_plan", 0.3, advance=True)
tool("Edit", file_path="changelog.md")
tool("Edit", file_path="LOGS.md")
tool("mcp__ccd_turn__update_plan", 0.3, advance=True)
tool("Bash", 1.2, command="git commit -m 1.36.0")
tool("Bash", 1.2, command="git push")
tool("mcp__ccd_turn__wrap_up", 0.5, recap="ok")
send("Stop", 0)
