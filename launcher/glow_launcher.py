"""Glow Launcher. INSTALL adds a profile to the official Minecraft launcher.
PLAY starts the game itself after a Microsoft sign-in, which needs a Client ID
that Microsoft has approved for Minecraft."""
import hashlib, json, os, sys, subprocess, threading, queue, urllib.request, webbrowser
from http.server import BaseHTTPRequestHandler, HTTPServer
from datetime import datetime, timezone
from pathlib import Path
import tkinter as tk
from tkinter import ttk, simpledialog

VERSIONS = ["26.4.1", "26.4", "26.3", "26.2", "26.1.2", "26.1.1", "26.1", "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "1.21.6", "1.21.5", "1.21.4",
            "1.21.3", "1.21.2", "1.21.1", "1.21", "1.20.6", "1.20.5", "1.20.4", "1.20.3",
            "1.20.2", "1.20.1", "1.20",
            "1.8.9"]
GLOW = "https://github.com/abdouneg4-del/Glow-client/releases/download/latest/glow-client-{}.jar"
MODS = {"fabric-api": "fabric-api*", "sodium": "sodium-fabric*", "lithium": "lithium-fabric*",
        "ferrite-core": "ferritecore*", "immediatelyfast": "ImmediatelyFast*",
        "entityculling": "entityculling*"}
SERVERS = [("Hypixel", "mc.hypixel.net"), ("DonutSMP", "donutsmp.net"), ("MCC Island", "play.mccisland.net"),
           ("CubeCraft", "play.cubecraft.net"), ("Wynncraft", "play.wynncraft.com"), ("Minehut", "mc.minehut.com"),
           ("ManaCube", "play.manacube.com"), ("Complex Gaming", "hub.mc-complex.com"),
           ("Minemen Club", "minemen.club"), ("2b2t", "2b2t.org"), ("Minescape", "minescape.me"),
           ("PirateCraft", "mc.piratemc.com"), ("WesterosCraft", "mc.westeroscraft.com"),
           ("OPLegends", "play.oplegends.com"), ("Minewind", "server.minewind.com"),
           ("The Mining Dead", "hub.miningdead.com")]
CAPES = ['Moonlight', 'Void Wings', 'Frost Aura', 'Royal Crown', 'Thunder', 'Angel Wings', 'Galaxy', 'Shadow', 'Neon Lines', 'Fire Aura', 'Ice King', 'Dark Soul', 'Pixel Dream', 'Matrix', 'Space', 'Demon', 'Rage', 'Dark Angel', 'Ember', 'Winter', 'Anime', 'Toxic', 'Glitch', 'Bamboo', 'Red Moon', 'Infinity', 'Ghost', 'Purple Flame']
CAPE_VERSIONS = ["1.21"] + [f"1.21.{i}" for i in range(1, 9)]
# Glow Coins are never sold for money: everyone gets these once
START_COINS = 250
PRICES = dict.fromkeys(CAPES, 499)
PRICES.update(dict.fromkeys(["Galaxy", "Ice King", "Dark Soul", "Space", "Demon", "Dark Angel",
                             "Anime", "Glitch", "Infinity", "Purple Flame"], 599))
PRICES["Bamboo"] = 399
# Glow Store: id -> (name, price in coins)
PARTICLES = {"purple_flames": 199, "galaxy": 199, "heart": 199, "snow": 199,
             "end": 199, "fireworks": 299, "magic": 199, "cloud": 199}
EMOTES = {"dab": 199, "dance": 199, "wave": 199, "sit": 199, "point": 199, "laugh": 199, "pose": 199, "flex": 249}
_P = ["particle_" + i for i in PARTICLES]
_E = ["emote_" + i for i in EMOTES]
PACKS = {"ultimate": (1499, [n.lower().replace(" ", "_") for n in CAPES] + _P + _E),
         "cosmetic": (999, _P[:4] + _E[:4]), "particles": (799, _P), "emotes": (799, _E),
         "premium": (1299, _P + _E)}
# where the price and Buy button of each card are on the store picture
PARTICLE_SPOTS = [(299, 432, 278, 452), (488, 423, 466, 451), (669, 423, 646, 451), (855, 423, 833, 451),
                  (1036, 423, 1017, 451), (1223, 423, 1201, 451), (1410, 423, 1388, 451), (1594, 427, 1573, 451)]
EMOTE_SPOTS = [(300, 633, 278, 651), (489, 631, 468, 650), (673, 631, 652, 650), (857, 631, 838, 650),
               (1040, 631, 1020, 650), (1226, 631, 1205, 650), (1412, 631, 1391, 650), (1596, 631, 1575, 650)]
PACK_SPOTS = [(333, 824, 383, 824), (600, 822, 665, 824), (884, 822, 945, 825),
              (1158, 822, 1230, 825), (1458, 821, 1554, 825)]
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


def add_servers(game_dir):
    """Fill the multiplayer list (uncompressed NBT). An existing list is left alone."""
    path = game_dir / "servers.dat"
    if path.exists():
        return

    def text(value):
        raw = value.encode("utf-8")
        return len(raw).to_bytes(2, "big") + raw

    def string_tag(name, value):
        return b"\x08" + text(name) + text(value)

    entries = b"".join(string_tag("name", n) + string_tag("ip", ip) + b"\x00" for n, ip in SERVERS)
    save(path, b"\x0a\x00\x00\x09" + text("servers") + b"\x0a" + len(SERVERS).to_bytes(4, "big")
         + entries + b"\x00")


def cape_id(name):
    return name.lower().replace(" ", "_")


def write_cosmetics(game_dir, cfg, equip=False):
    """Save the chosen cosmetics in the mod's settings, keeping the other settings."""
    path = game_dir / "config" / "glowclient.properties"
    lines = path.read_text(encoding="latin-1").splitlines() if path.exists() else []
    have = {line.split("=")[0] for line in lines}
    # keep what was picked in game unless it was just picked in the launcher
    keys = [k for k in ("cape", "particle", "emote") if equip or k not in have]
    lines = [line for line in lines if line.split("=")[0] not in keys + ["owned"]]
    lines += [f"{key}={cfg.get(key, '')}" for key in keys] + ["owned=" + ",".join(cfg.get("owned", []))]
    save(path, ("\n".join(lines) + "\n").encode("latin-1"))


def start_coins(cfg):
    """Give the starting coins once. Returns True if changed."""
    if "coins" in cfg:
        return False
    cfg.update(coins=START_COINS, owned=[])
    return True


def buy(cfg, item):
    """Pay for a cape, particle, emote or pack. Returns False if there aren't enough coins."""
    kind, _, key = item.partition("_")
    if kind == "particle":
        price, gets = PARTICLES[key], [item]
    elif kind == "emote":
        price, gets = EMOTES[key], [item]
    elif kind == "pack":
        return False  # packs are unlocked with reward codes only
    else:
        price, gets = next(p for n, p in PRICES.items() if cape_id(n) == item), [item]
    if cfg["coins"] < price:
        return False
    cfg["coins"] -= price
    cfg["owned"] = cfg["owned"] + [i for i in gets if i not in cfg["owned"]]
    return True


def redeem(cfg, code):
    """Unlock a pack with a reward code. Returns the pack name, or None."""
    code = code.strip().upper()
    with open(asset("codes.json")) as file:
        pack = json.load(file).get(hashlib.sha256(code.encode()).hexdigest()[:24])
    if pack is None or code in cfg.setdefault("codes", []):
        return None
    cfg["codes"].append(code)
    cfg["owned"] = cfg["owned"] + [i for i in PACKS[pack][1] if i not in cfg["owned"]]
    return pack


def download_content(game_dir, version, status):
    """Put Glow Client, Fabric API and the performance mods in game_dir/mods."""
    add_servers(game_dir)
    status("Downloading Glow Client")
    mods = game_dir / "mods"
    save(mods / f"glow-client-{version}.jar", get(GLOW.format(version)))
    if version == "1.8.9":
        return  # this build needs no other mods
    for project, pattern in MODS.items():
        status("Downloading " + project)
        if not install_mod(project, pattern, version, mods) and project == "fabric-api":
            raise RuntimeError("Fabric API has no build for " + version)


def install_fabric_profile(root, version):
    # 1.8.9 runs on Legacy Fabric, which has its own service
    host = "meta.legacyfabric.net" if version == "1.8.9" else "meta.fabricmc.net"
    meta = f"https://{host}/v2/versions/loader"
    if version == "1.8.9":
        loader = json.loads(get(f"{meta}/{version}"))[0]["loader"]["version"]
    else:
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
    write_cosmetics(game_dir, load_config())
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
    write_cosmetics(game_dir, load_config())
    status("Downloading Minecraft " + version)
    mll.install.install_minecraft_version(version, root, callback=callback)
    name = install_fabric_profile(root, version)
    mll.install.install_minecraft_version(name, root, callback=callback)
    options = {"username": account["name"], "uuid": account["id"], "token": account["access_token"],
               "gameDirectory": str(game_dir), "launcherName": "GlowLauncher"}
    subprocess.Popen(mll.command.get_minecraft_command(name, root, options), cwd=game_dir)


def asset(name):
    base = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent))
    return str(base / "assets" / name)


def sc(*values):
    """Reference picture coordinates (1672 wide) to window coordinates."""
    return [v * 1100 / 1672 for v in values]


class App:
    NAV = ["Home", "Mods", "Settings", "Profiles", "Servers", "Store", "Versions", "Quit"]

    def __init__(self, win):
        self.win, self.jobs, self.cfg, self.account = win, queue.Queue(), load_config(), None
        self.working, self.spots, self.screen = False, [], "login"
        win.title("Glow Client")
        win.geometry("1100x619")
        win.resizable(False, False)
        self.art = {n: tk.PhotoImage(file=asset(n + ".png")) for n in ("home", "login", "versions", "store", "glowstore")}
        self.find = ""
        self.cape_art = {n: tk.PhotoImage(file=asset(f"cape_{cape_id(n)}.png")) for n in CAPES}
        self.cape_query = ""
        self.thumbs = [tk.PhotoImage(file=asset(f"thumb{i}.png")) for i in range(5)]
        self.dates, self.page_no, self.query = {}, 0, ""
        c = self.canvas = tk.Canvas(win, width=1100, height=619, highlightthickness=0, bg=BG)
        c.pack()
        c.bind("<Button-1>", self.click)
        c.bind("<Motion>", lambda e: c.configure(cursor="hand2" if self.spot(e) else ""))
        self.show("login")
        if self.cfg.get("refresh_token") and self.cfg.get("client_id"):
            self.run(self.refresh)
        threading.Thread(target=self.fetch_dates, daemon=True).start()
        self.poll()

    # ---- screens
    def add(self, box, action):
        self.spots.append((sc(*box), action))

    def spot(self, e):
        for (x1, y1, x2, y2), action in reversed(self.spots):
            if x1 <= e.x <= x2 and y1 <= e.y <= y2:
                return action
        return None

    def click(self, e):
        action = self.spot(e)
        if action:
            action()

    def show(self, screen):
        c = self.canvas
        c.delete("all")
        self.spots, self.screen = [], screen
        art = {"store": "glowstore", "capes": "store"}.get(screen, screen if screen in ("login", "versions") else "home")
        c.create_image(0, 0, image=self.art[art], anchor="nw")
        if screen == "login":
            self.add((599, 518, 1167, 598), lambda: self.show("home"))
            self.add((600, 621, 1166, 697), self.login)
            self.add((689, 719, 1076, 784), self.login)
            for i, name in enumerate(["Home", "Mods", "Settings", "Profiles", "Servers", "Quit"]):
                self.add((31, 130 + i * 62, 263, 190 + i * 62), lambda n=name: self.go(n))
            self.add((1540, 38, 1580, 78), lambda: self.say("This window has a fixed size."))
            self.add((1480, 38, 1520, 78), self.win.iconify)
            self.add((1598, 38, 1640, 78), self.win.destroy)
            self.status_at = sc(883, 855)
        else:
            c.create_text(*sc(1372, 66), text=self.account["name"] if self.account else "Guest",
                          anchor="w", fill="white", font=("Segoe UI", 9, "bold"))
            for i, name in enumerate(self.NAV):
                self.add((20, 128 + i * 63, 224, 190 + i * 63), lambda n=name: self.go(n))
            self.add((1598, 28, 1648, 80), self.win.destroy)
            self.add((1528, 28, 1582, 80), lambda: self.say("No new messages."))
            self.add((1280, 20, 1510, 88), lambda: self.show("login"))
            if screen == "home":
                self.add((770, 358, 1127, 421), self.launch)
                self.add((409, 28, 583, 79), self.launch)
                self.add((1082, 868, 1229, 908), lambda: self.go("Mods"))
                self.add((253, 520, 707, 735), lambda: self.say("Glow Client v1.0.0 is out."))
                self.add((738, 466, 1250, 752), lambda: self.say("Cosmetics are coming soon."))
                self.add((253, 766, 713, 918), lambda: self.say("No Discord server linked yet."))
                for i in range(6):
                    self.add((616 + i * 105, 20, 697 + i * 105, 85), lambda: self.say("Coming soon."))
                self.status_at = sc(946, 435)
            elif screen == "versions":
                self.versions_page()
                self.status_at = sc(946, 440)
            elif screen == "store":
                self.store_page()
                self.status_at = sc(900, 244)
            elif screen == "capes":
                self.capes_page()
                self.status_at = sc(900, 225)
            else:
                self.page(screen)
                self.status_at = sc(946, 880)
        self.status = c.create_text(*self.status_at, text="", fill="white", width=560,
                                    font=("Segoe UI", 9, "bold"), justify="center")

    def fetch_dates(self):
        try:
            data = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
            dates = {v["id"]: datetime.fromisoformat(v["releaseTime"]).strftime("%b %d, %Y").replace(" 0", " ")
                     for v in data["versions"]}
        except Exception:
            return  # dates are only decoration

        def done():
            self.dates = dates
            if self.screen == "versions":
                self.rows()
        self.jobs.put(done)

    def store_page(self):
        c = self.canvas
        if start_coins(self.cfg):
            save_config(self.cfg)
        self.add((168, 255, 308, 299), lambda: self.show("capes"))
        self.add((1474, 189, 1638, 231), lambda: self.say("More is coming."))
        for y in (320, 518, 716):
            self.add((1470, y, 1640, y + 34), lambda: self.say("That's all of them for now."))
        entry = tk.Entry(self.win, bg="#140c2c", fg=FG, insertbackground=FG, relief="flat", highlightthickness=0)
        entry.insert(0, self.find)
        c.create_window(*sc(1447, 265), window=entry, anchor="nw", width=125, height=20)

        def search(_):
            self.find = entry.get().strip().lower()
            self.store_cards()
        entry.bind("<KeyRelease>", search)
        self.store_cards()

    def store_cards(self):
        c = self.canvas
        c.delete("card")
        c.create_text(*sc(1100, 277), text=f"{self.cfg['coins']} Glow Coins", fill="#ffd66b",
                      font=("Segoe UI", 10, "bold"), tags="card")
        self.spots = [s for s in self.spots if not getattr(s[1], "card", False)]
        items = [("particle_" + k, PARTICLES[k], s, 59, 29) for k, s in zip(PARTICLES, PARTICLE_SPOTS)]
        items += [("emote_" + k, EMOTES[k], s, 59, 30) for k, s in zip(EMOTES, EMOTE_SPOTS)]
        items += [("pack_" + k, PACKS[k][0], s, 62, 32) for k, s in zip(PACKS, PACK_SPOTS)]
        for item, price, (px, py, bx, by), w, h in items:
            kind, _, key = item.partition("_")
            if kind == "pack":
                owned, on = all(i in self.cfg["owned"] for i in PACKS[key][1]), False
            else:
                owned, on = item in self.cfg["owned"], self.cfg.get(kind) == key
            c.create_text(*sc(px, py), text="Owned" if owned else "Code only" if kind == "pack" else f"{price} coins", fill=FG if owned else "#ffd66b",
                          font=("Segoe UI", 8, "bold"), tags="card")
            label = "Got it" if owned and kind == "pack" else "On" if on else "Use" if owned else "Redeem" if kind == "pack" else "Buy"
            c.create_rectangle(*sc(bx - 1, by - 1, bx + w + 1, by + h + 1), fill="#c184ff" if on else ACCENT,
                               outline="#a66bff", tags="card")
            c.create_text(*sc(bx + w / 2, by + h / 2), text=label, fill="white", font=("Segoe UI", 7 if label == "Redeem" else 8, "bold"),
                          tags="card")
            if self.find and self.find in item.replace("_", " "):
                c.create_rectangle(*sc(px - 125, py - 72, bx + w + 8, by + h + 6), outline="white", width=2,
                                   tags="card")

            def pick(item=item):
                self.pick(item)
            pick.card = True
            self.add((bx, by, bx + w, by + h), pick)

    def pick(self, item):
        kind, _, key = item.partition("_")
        gets = PACKS[key][1] if kind == "pack" else [item]
        if kind == "pack":
            self.redeem_code()
            return
        if not all(i in self.cfg["owned"] for i in gets):
            if not buy(self.cfg, item):
                self.say("Not enough Glow Coins.")
                return
            self.cfg[kind] = key
        else:
            self.cfg[kind] = "" if self.cfg.get(kind) == key else key
        save_config(self.cfg)
        self.apply_cosmetics()
        self.store_cards()
        if kind == "emote" and self.cfg.get("emote"):
            self.say("Press B in game (1.21 to 1.21.8).")
        elif kind == "particle" and self.cfg.get("particle"):
            self.say("Press F5 in game to see it.")

    def redeem_code(self):
        code = simpledialog.askstring("Reward code", "Type your reward code:", parent=self.win)
        if not code:
            return
        pack = redeem(self.cfg, code)
        if pack is None:
            self.say("That code doesn't work or was already used.")
            return
        save_config(self.cfg)
        self.store_cards()
        self.say(f"{pack.title()} pack unlocked!")

    def apply_cosmetics(self):
        """Update versions that are already installed."""
        for root in (minecraft_dir() / "glow", home() / "instances"):
            if root.is_dir():
                for game_dir in root.iterdir():
                    if game_dir.is_dir():
                        write_cosmetics(game_dir, self.cfg, equip=True)

    def capes_page(self):
        c = self.canvas
        if start_coins(self.cfg):
            save_config(self.cfg)
        self.add((170, 250, 307, 294), lambda: self.say("Skins are coming soon."))
        for x, w in ((451, 131), (594, 132), (738, 139)):
            self.add((x, 250, x + w, 294), lambda: self.show("store"))
        self.add((1477, 194, 1638, 231), lambda: self.say("More capes are coming."))
        self.add((1445, 868, 1642, 916), lambda: self.say("No Discord server linked yet."))
        entry = tk.Entry(self.win, bg="#140c2c", fg=FG, insertbackground=FG, relief="flat", highlightthickness=0)
        entry.insert(0, self.cape_query)
        c.create_window(*sc(1447, 261), window=entry, anchor="nw", width=132, height=20)

        def search(_):
            self.cape_query = entry.get().strip()
            self.cape_cards()
        entry.bind("<KeyRelease>", search)
        self.cape_cards()

    def cape_cards(self):
        c = self.canvas
        c.delete("card")
        c.create_text(*sc(1140, 272), text=f"{self.cfg['coins']} Glow Coins",
                      fill="#ffd66b", font=("Segoe UI", 10, "bold"), tags="card")
        self.spots = [s for s in self.spots if not getattr(s[1], "card", False)]
        found = [n for n in CAPES if self.cape_query.lower() in n.lower()]
        for i, name in enumerate(found[:32]):
            x, y = 170 + (i % 8) * 187, 307 + (i // 4 // 2) * 136
            worn = self.cfg.get("cape") == cape_id(name)
            owned = cape_id(name) in self.cfg["owned"]
            c.create_rectangle(*sc(x, y, x + 178, y + 128), fill="#150d2e", width=2,
                               outline="#c184ff" if worn else "#33215c", tags="card")
            c.create_image(*sc(x + 8, y + 5), image=self.cape_art[name], anchor="nw", tags="card")
            c.create_text(*sc(x + 128, y + 36), text=name, fill="white", font=("Segoe UI", 8, "bold"), tags="card")
            c.create_text(*sc(x + 128, y + 68), text="Owned" if owned else f"{PRICES[name]} coins", fill=FG if owned else "#ffd66b",
                          font=("Segoe UI", 9), tags="card")
            c.create_rectangle(*sc(x + 85, y + 88, x + 171, y + 118), fill="#c184ff" if worn else ACCENT,
                               outline="", tags="card")
            c.create_text(*sc(x + 128, y + 103), text="Worn" if worn else "Wear" if owned else "Buy", fill="white",
                          font=("Segoe UI", 8, "bold"), tags="card")

            def wear(name=name):
                self.wear(name)
            wear.card = True
            self.add((x, y, x + 178, y + 128), wear)

    def wear(self, name):
        if cape_id(name) not in self.cfg["owned"]:
            if not buy(self.cfg, cape_id(name)):
                self.say("Not enough Glow Coins.")
                return
            save_config(self.cfg)
            self.cfg["cape"] = ""  # so the new cape is put on below
        cape = "" if self.cfg.get("cape") == cape_id(name) else cape_id(name)
        self.cfg["cape"] = cape
        save_config(self.cfg)
        self.apply_cosmetics()
        self.cape_cards()
        self.say(f"{name} on. Restart Minecraft 1.21 to 1.21.8 to see it." if cape else "Cape removed.")

    def versions_page(self):
        c = self.canvas
        for i in range(5):
            if i:
                x = [241, 422, 571, 736, 888][i]
                self.add((x, 390, x + 150, 442), lambda: self.say("Only Glow (modded) releases for now."))
        entry = tk.Entry(self.win, bg="#140c2c", fg=FG, insertbackground=FG, relief="flat", highlightthickness=0)
        entry.insert(0, self.query)
        c.create_window(*sc(1372, 402), window=entry, anchor="nw", width=170, height=22)

        def search(_):
            self.query, self.page_no = entry.get().strip(), 0
            self.rows()
        entry.bind("<KeyRelease>", search)
        self.add((1366, 842, 1620, 895), lambda: self.say("Versions older than 1.20 are not ready yet."))
        self.rows()

    def rows(self):
        c = self.canvas
        c.delete("row")
        self.spots = [s for s in self.spots if not getattr(s[1], "row", False)]
        found = [v for v in VERSIONS if self.query in v]
        pages = max(1, (len(found) + 5) // 6)
        self.page_no %= pages

        def hot(box, action):
            action.row = True
            self.add(box, action)

        for i, v in enumerate(found[self.page_no * 6:self.page_no * 6 + 6]):
            x, y = 238 + (i % 2) * 710, 466 + (i // 2) * 120
            chosen = v == self.version()
            c.create_rectangle(*sc(x, y, x + 694, y + 105), fill="#150d2e", width=2,
                               outline="#a855f7" if chosen else "#33215c", tags="row")
            c.create_image(*sc(x + 5, y + 5), image=self.thumbs[VERSIONS.index(v) % 5], anchor="nw", tags="row")
            latest = "   Latest" if v == VERSIONS[0] else ""
            c.create_text(*sc(x + 205, y + 38), text=v + latest, anchor="w", fill="white",
                          font=("Segoe UI", 13, "bold"), tags="row")
            sub_line = "Released: " + self.dates[v] if v in self.dates else "Fabric + Glow Client"
            c.create_text(*sc(x + 205, y + 74), text=sub_line, anchor="w", fill=DIM, font=("Segoe UI", 9), tags="row")
            c.create_rectangle(*sc(x + 545, y + 27, x + 670, y + 78), fill="#33147a", outline="#a855f7",
                               width=2, tags="row")
            c.create_text(*sc(x + 607, y + 52), text="Install", fill="white", font=("Segoe UI", 10, "bold"), tags="row")

            def choose(v=v):
                self.cfg["version"] = v
                save_config(self.cfg)
                self.rows()

            def get_it(v=v):
                choose(v)
                self.install()
            hot((x, y, x + 694, y + 105), choose)
            hot((x + 545, y + 27, x + 670, y + 78), get_it)

        def turn(step):
            def action():
                self.page_no += step
                self.rows()
            return action
        c.create_text(*sc(1100, 868), text=f"<     {self.page_no + 1} / {pages}     >", fill="white",
                      font=("Segoe UI", 12, "bold"), tags="row")
        hot((990, 845, 1060, 892), turn(-1))
        hot((1140, 845, 1210, 892), turn(1))

    def go(self, name):
        if name == "Quit":
            self.win.destroy()
        else:
            self.show(name.lower() if name != "Home" else "home")

    def page(self, name):
        """A panel over the home picture for the side menu pages."""
        c = self.canvas
        c.create_rectangle(*sc(240, 111, 1652, 916), fill="#140c24", outline="#5a3a90", width=2)
        c.create_text(*sc(285, 165), text=name.title(), anchor="w", fill="white", font=("Segoe UI", 20, "bold"))

        def line(y, value):
            c.create_text(*sc(285, y), text=value, anchor="nw", fill=FG, font=("Segoe UI", 11), width=860)

        def button(y, value, action):
            c.create_rectangle(*sc(285, y, 700, y + 62), fill=ACCENT, outline="#c184ff", width=2)
            c.create_text(*sc(492, y + 31), text=value, fill="white", font=("Segoe UI", 11, "bold"))
            self.add((285, y, 700, y + 62), action)

        if name == "mods":
            line(225, "Installed with every version:\n\nGlow Client\nFabric API\nSodium\nLithium\n"
                      "FerriteCore\nImmediatelyFast\nEntity Culling\n\nPress Right Shift in game for Glow mods.")
        elif name == "settings":
            line(225, "Microsoft Client ID (approved by Microsoft for Minecraft)")
            entry = tk.Entry(self.win, bg=BG, fg=FG, insertbackground=FG, relief="flat")
            entry.insert(0, self.cfg.get("client_id", ""))
            c.create_window(*sc(285, 275), window=entry, anchor="nw", width=380, height=28)

            def keep():
                self.cfg["client_id"] = entry.get().strip()
                save_config(self.cfg)
                self.say("Saved.")
            button(340, "SAVE", keep)
        elif name == "profiles":
            line(225, "Minecraft version")
            box = ttk.Combobox(self.win, values=VERSIONS, state="readonly")
            box.set(self.version())
            box.bind("<<ComboboxSelected>>", lambda e: (self.cfg.update(version=box.get()), save_config(self.cfg)))
            c.create_window(*sc(285, 275), window=box, anchor="nw", width=180)
            button(350, "INSTALL", self.install)
            line(430, "INSTALL adds this version to the official Minecraft launcher.")
        elif name == "servers":
            line(205, "Click a server to copy its address. Installing Glow also adds them in Multiplayer.")
            for i, (title, ip) in enumerate(SERVERS):
                x, y = 285 + (i % 2) * 665, 255 + (i // 2) * 72
                c.create_rectangle(*sc(x, y, x + 645, y + 62), fill=CARD, outline="#5a3a90")
                c.create_text(*sc(x + 20, y + 31), text=title, anchor="w", fill="white", font=("Segoe UI", 10, "bold"))
                c.create_text(*sc(x + 625, y + 31), text=ip, anchor="e", fill=DIM, font=("Segoe UI", 9))
                self.add((x, y, x + 645, y + 62), lambda ip=ip: self.copy(ip))
        else:
            line(225, "The store is coming soon.")

    # ---- actions
    def copy(self, ip):
        self.win.clipboard_clear()
        self.win.clipboard_append(ip)
        self.say("Copied " + ip)

    def version(self):
        v = self.cfg.get("version")
        return v if v in VERSIONS else VERSIONS[0]

    def say(self, value):
        def update():
            self.canvas.itemconfigure(self.status, text=value)
        self.jobs.put(update)

    def run(self, work):
        if self.working:
            self.say("Please wait, still working...")
            return
        self.working = True

        def task():
            try:
                work()
            except Exception as e:
                self.say(f"Error: {e}")
            self.working = False
        threading.Thread(target=task, daemon=True).start()

    def poll(self):
        while not self.jobs.empty():
            self.jobs.get()()
        self.win.after(100, self.poll)

    def install(self):
        version = self.version()

        def work():
            install(version, self.say)
            self.say(f"Done! Open the Minecraft launcher and play 'Glow Client {version}'.")
        self.run(work)

    def signed_in(self, account):
        self.account = account
        self.cfg["refresh_token"] = account["refresh_token"]
        save_config(self.cfg)
        self.jobs.put(lambda: self.show("home"))
        self.say("Signed in as " + account["name"])

    def refresh(self):
        from minecraft_launcher_lib import microsoft_account as ms
        self.signed_in(ms.complete_refresh(self.cfg["client_id"], None, REDIRECT, self.cfg["refresh_token"]))

    def login(self):
        client_id = self.cfg.get("client_id")
        if not client_id:
            self.show("settings")
            self.say("Paste your approved Client ID first.")
            return
        self.say("Finish signing in in your browser...")
        self.run(lambda: self.signed_in(browser_login(client_id)))

    def launch(self):
        if not self.account:
            # guests can't start the game themselves: set up the official launcher instead
            self.install()
            return
        version = self.version()

        def work():
            self.refresh()
            play(version, self.account, self.say)
            self.say("Minecraft is starting.")
        self.run(work)


def main():
    win = tk.Tk()
    App(win)
    win.mainloop()


if __name__ == "__main__":
    main()
