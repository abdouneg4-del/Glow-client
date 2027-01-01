"""Glow Launcher. INSTALL adds a profile to the official Minecraft launcher.
PLAY starts the game itself after a Microsoft sign-in, which needs a Client ID
that Microsoft has approved for Minecraft."""
import json, os, random, subprocess, threading, queue, urllib.request, webbrowser
from http.server import BaseHTTPRequestHandler, HTTPServer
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
CARD, DIM = "#1f1438", "#9c88c4"
REDIRECT = "http://localhost:8765/callback"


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


def download_content(game_dir, version, status):
    """Put Glow Client, Fabric API and the performance mods in game_dir/mods."""
    status("Downloading Glow Client")
    mods = game_dir / "mods"
    save(mods / f"glow-client-{version}.jar", get(GLOW.format(version)))
    for project, pattern in MODS.items():
        status("Downloading " + project)
        if not install_mod(project, pattern, version, mods) and project == "fabric-api":
            raise RuntimeError("Fabric API has no build for " + version)


def install_fabric_profile(root, version):
    meta = "https://meta.fabricmc.net/v2/versions/loader"
    loader = next(v["version"] for v in json.loads(get(meta)) if v["stable"])
    profile = get(f"{meta}/{version}/{loader}/profile/json")
    name = json.loads(profile)["id"]
    save(root / "versions" / name / (name + ".json"), profile)
    return name


def install(version, status):
    """Set everything up for the official Minecraft launcher."""
    root = minecraft_dir()
    profiles_file = root / "launcher_profiles.json"
    if not profiles_file.exists():
        raise RuntimeError("Open the official Minecraft launcher once, close it, then try again.")
    game_dir = root / "glow" / version
    download_content(game_dir, version, status)
    status("Installing Fabric")
    name = install_fabric_profile(root, version)
    data = json.loads(profiles_file.read_text(encoding="utf-8"))
    now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z")
    data.setdefault("profiles", {})["glow-" + version] = {
        "name": "Glow Client " + version, "type": "custom", "icon": "Glowstone",
        "lastVersionId": name, "gameDir": str(game_dir), "created": now, "lastUsed": now}
    save(profiles_file, json.dumps(data, indent=2).encode("utf-8"))


def home():
    return minecraft_dir().parent / ".glowclient"


def load_config():
    try:
        return json.loads((home() / "launcher.json").read_text())
    except (OSError, ValueError):
        return {}


def save_config(cfg):
    save(home() / "launcher.json", json.dumps(cfg).encode())


def browser_login(client_id):
    from minecraft_launcher_lib import microsoft_account as ms
    url, state, verifier = ms.get_secure_login_data(client_id, REDIRECT)
    result = {}

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path.startswith("/callback"):
                result["url"] = "http://localhost:8765" + self.path
            self.send_response(200)
            self.end_headers()
            self.wfile.write(b"Done. You can close this tab.")

        def log_message(self, *args):
            pass

    with HTTPServer(("localhost", 8765), Handler) as server:
        server.timeout = 300
        webbrowser.open(url)
        server.handle_request()
    if "url" not in result:
        raise RuntimeError("Sign-in timed out.")
    code = ms.parse_auth_code_url(result["url"], state)
    return ms.complete_login(client_id, None, REDIRECT, code, verifier)


def play(version, account, status):
    """Download the game, then start it with the signed-in account."""
    import minecraft_launcher_lib as mll
    root = home()
    callback = {"setStatus": status}
    game_dir = root / "instances" / version
    download_content(game_dir, version, status)
    status("Downloading Minecraft " + version)
    mll.install.install_minecraft_version(version, root, callback=callback)
    name = install_fabric_profile(root, version)
    mll.install.install_minecraft_version(name, root, callback=callback)
    options = {"username": account["name"], "uuid": account["id"], "token": account["access_token"],
               "gameDirectory": str(game_dir), "launcherName": "GlowLauncher"}
    subprocess.Popen(mll.command.get_minecraft_command(name, root, options), cwd=game_dir)


class App:
    def __init__(self, win):
        self.win, self.jobs, self.cfg, self.account = win, queue.Queue(), load_config(), None
        win.title("Glow Launcher")
        win.geometry("720x440")
        win.resizable(False, False)
        c = self.canvas = tk.Canvas(win, width=720, height=440, highlightthickness=0, bg=BG)
        c.pack()
        for y in range(440):  # night sky gradient
            k = y / 439
            c.create_line(0, y, 720, y, fill="#%02x%02x%02x" % (int(7 + 52 * k), int(4 + 16 * k), int(26 + 86 * k)))
        rng = random.Random(7)
        for _ in range(110):
            x, y = rng.randrange(720), rng.randrange(400)
            c.create_rectangle(x, y, x + 2, y + 2, fill=rng.choice(["#ffffff", "#c9a6ff", "#7a62a8"]), width=0)
        c.create_oval(40, 34, 96, 90, fill="#c184ff", width=0)
        c.create_oval(58, 26, 114, 82, fill="#0c0622", width=0)
        c.create_text(126, 50, text="GLOW", anchor="w", fill="#c06bff", font=("Segoe UI", 28, "bold"))
        c.create_text(126, 86, text="CLIENT LAUNCHER", anchor="w", fill=FG, font=("Segoe UI", 12, "bold"))

        self.panel(40, 125, 340, 405)
        self.text(60, 148, "Version")
        self.box = ttk.Combobox(win, values=VERSIONS, state="readonly", width=16)
        last = self.cfg.get("version")
        self.box.set(last if last in VERSIONS else "1.21.1")
        c.create_window(60, 165, window=self.box, anchor="nw")
        self.install_button = self.button(190, 225, "INSTALL", self.start_install)
        self.text(60, 252, "Uses the official Minecraft launcher")
        self.play_button = self.button(190, 325, "PLAY", self.start_play)
        self.text(60, 352, "Starts the game here (sign in first)")

        self.panel(380, 125, 680, 405)
        self.text(400, 148, "Microsoft Client ID (approved)")
        self.client_id = tk.Entry(win, width=34, bg=BG, fg=FG, insertbackground=FG, relief="flat")
        self.client_id.insert(0, self.cfg.get("client_id", ""))
        c.create_window(400, 166, window=self.client_id, anchor="nw", width=260, height=26)
        self.login_button = self.button(530, 225, "SIGN IN", self.start_login)
        self.account_text = self.text(400, 265, "Not signed in")
        self.status = c.create_text(400, 300, text="Ready", anchor="nw", width=260, fill=FG, font=("Segoe UI", 10))
        self.poll()

    def panel(self, x1, y1, x2, y2):
        self.canvas.create_rectangle(x1, y1, x2, y2, fill=CARD, outline="#5a3a90", width=2)

    def text(self, x, y, value):
        return self.canvas.create_text(x, y, text=value, anchor="w", fill=DIM, font=("Segoe UI", 9))

    def button(self, x, y, value, command):
        b = tk.Button(self.win, text=value, command=command, bg=ACCENT, fg="white", activebackground="#a855f7",
                      activeforeground="white", font=("Segoe UI", 12, "bold"), width=22, relief="flat", cursor="hand2")
        self.canvas.create_window(x, y, window=b)
        return b

    def say(self, value):
        self.jobs.put(lambda: self.canvas.itemconfigure(self.status, text=value))

    def busy(self, on):
        for b in (self.install_button, self.play_button, self.login_button):
            b.configure(state="disabled" if on else "normal")

    def run(self, work):
        self.busy(True)

        def task():
            try:
                work()
            except Exception as e:
                self.say(f"Error: {e}")
            self.jobs.put(lambda: self.busy(False))
        threading.Thread(target=task, daemon=True).start()

    def poll(self):
        while not self.jobs.empty():
            self.jobs.get()()
        self.win.after(100, self.poll)

    def version(self):
        self.cfg["version"] = self.box.get()
        save_config(self.cfg)
        return self.cfg["version"]

    def start_install(self):
        version = self.version()

        def work():
            install(version, self.say)
            self.say(f"Done! Open the Minecraft launcher and play 'Glow Client {version}'.")
        self.run(work)

    def signed_in(self, account):
        self.account = account
        self.cfg["refresh_token"] = account["refresh_token"]
        save_config(self.cfg)
        self.jobs.put(lambda: self.canvas.itemconfigure(self.account_text, text="Signed in as " + account["name"]))
        self.say("Ready")

    def start_login(self):
        client_id = self.client_id.get().strip()
        if not client_id:
            self.say("Paste your Client ID first. Without one, use INSTALL.")
            return
        self.cfg["client_id"] = client_id
        save_config(self.cfg)
        self.say("Finish signing in in your browser...")
        self.run(lambda: self.signed_in(browser_login(client_id)))

    def start_play(self):
        if not self.account and not self.cfg.get("refresh_token"):
            self.say("Sign in first. No approved Client ID yet? Use INSTALL.")
            return
        version = self.version()

        def work():
            from minecraft_launcher_lib import microsoft_account as ms
            # refresh every time, because access tokens expire
            self.signed_in(ms.complete_refresh(self.cfg["client_id"], None, REDIRECT, self.cfg["refresh_token"]))
            play(version, self.account, self.say)
            self.say("Minecraft is starting.")
        self.run(work)


def main():
    win = tk.Tk()
    App(win)
    win.mainloop()


if __name__ == "__main__":
    main()
