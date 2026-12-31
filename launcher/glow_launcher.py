"""Glow Launcher: installs Fabric, Glow Client and performance mods, then adds a
profile to the official Minecraft launcher (which handles sign-in)."""
import json, os, threading, queue, urllib.request
from datetime import datetime, timezone
from pathlib import Path
import tkinter as tk
from tkinter import ttk

VERSIONS = ["1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "1.21.6", "1.21.5", "1.21.4",
            "1.21.3", "1.21.2", "1.21.1", "1.21", "1.20.6", "1.20.5", "1.20.4", "1.20.3",
            "1.20.2", "1.20.1", "1.20"]
GLOW = "https://github.com/abdouneg4-del/Glow-client/releases/download/latest/glow-client-{}.jar"
MODS = {"fabric-api": "fabric-api*", "sodium": "sodium-fabric*", "lithium": "lithium-fabric*",
        "ferrite-core": "ferritecore*", "immediatelyfast": "ImmediatelyFast*",
        "entityculling": "entityculling*"}
BG, FG, ACCENT = "#120b22", "#e9ddff", "#8b2cf5"


def minecraft_dir():
    return Path(os.environ.get("APPDATA", Path.home())) / ".minecraft"


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "GlowLauncher/2.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_name(path.name + ".part")
    tmp.write_bytes(data)
    tmp.replace(path)


def install_mod(project, pattern, version, mods):
    found = [v for v in json.loads(get(f"https://api.modrinth.com/v2/project/{project}/version"))
             if version in v["game_versions"] and "fabric" in v["loaders"]]
    if not found:
        return False
    pick = next((v for v in found if v["version_type"] == "release"), found[0])
    file = next((f for f in pick["files"] if f["primary"]), pick["files"][0])
    data = get(file["url"])
    for old in mods.glob(pattern + ".jar"):
        old.unlink()
    save(mods / file["filename"], data)
    return True


def install(version, status):
    root = minecraft_dir()
    profiles_file = root / "launcher_profiles.json"
    if not profiles_file.exists():
        raise RuntimeError("Open the official Minecraft launcher once, close it, then try again.")

    status("Downloading Glow Client")
    game_dir = root / "glow" / version
    mods = game_dir / "mods"
    save(mods / f"glow-client-{version}.jar", get(GLOW.format(version)))

    for project, pattern in MODS.items():
        status("Downloading " + project)
        if not install_mod(project, pattern, version, mods) and project == "fabric-api":
            raise RuntimeError("Fabric API has no build for " + version)

    status("Installing Fabric")
    meta = "https://meta.fabricmc.net/v2/versions/loader"
    loader = next(v["version"] for v in json.loads(get(meta)) if v["stable"])
    profile = get(f"{meta}/{version}/{loader}/profile/json")
    name = json.loads(profile)["id"]
    save(root / "versions" / name / (name + ".json"), profile)

    data = json.loads(profiles_file.read_text(encoding="utf-8"))
    now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z")
    data.setdefault("profiles", {})["glow-" + version] = {
        "name": "Glow Client " + version, "type": "custom", "icon": "Glowstone",
        "lastVersionId": name, "gameDir": str(game_dir), "created": now, "lastUsed": now}
    save(profiles_file, json.dumps(data, indent=2).encode("utf-8"))


def main():
    win = tk.Tk()
    win.title("Glow Launcher")
    win.geometry("420x320")
    win.configure(bg=BG)
    jobs = queue.Queue()

    def label(text, size=10, color=FG):
        w = tk.Label(win, text=text, bg=BG, fg=color, font=("Segoe UI", size), wraplength=380)
        w.pack(pady=6)
        return w

    label("\u263e Glow Client", 24, "#c184ff")
    label("Close the Minecraft launcher, then pick a version")
    box = ttk.Combobox(win, values=VERSIONS, state="readonly", width=18)
    box.set("1.21.1")
    box.pack(pady=6)

    def start():
        version = box.get()
        button.configure(state="disabled")

        def work():
            try:
                install(version, lambda s: jobs.put((s, False)))
                jobs.put((f"Done! Open the Minecraft launcher, pick 'Glow Client {version}' and press Play.", True))
            except Exception as e:
                jobs.put((f"Error: {e}", True))
        threading.Thread(target=work, daemon=True).start()

    button = tk.Button(win, text="INSTALL", command=start, bg=ACCENT, fg="white",
                       font=("Segoe UI", 12, "bold"), width=20, relief="flat")
    button.pack(pady=10)
    status = label("Ready")

    def poll():
        while not jobs.empty():
            text, finished = jobs.get()
            status.configure(text=text)
            if finished:
                button.configure(state="normal")
        win.after(100, poll)

    poll()
    win.mainloop()


if __name__ == "__main__":
    main()
