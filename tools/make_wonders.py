"""Nightblock's Eclipse weapons: what the Eclipse Nexus turns a gun into.

Each Eclipse weapon is a TaCZ gun of its own, shipped inside the Nightblock jar (TaCZ reads gun data and gun displays
through Minecraft's resource and data packs, and a mod jar is both). It borrows the shape and the hand movements of one
of TaCZ's built-in guns by naming them, nothing of TaCZ's is copied: everything this script writes is Nightblock's own.

  data/nightblock/index/guns/<id>.json          the gun's index entry
  data/nightblock/data/guns/<id>_data.json      how it shoots: rate, magazine, its bolt of light
  assets/nightblock/display/guns/<id>_display.json   how it looks and sounds: model, our texture, our sounds, tracer
  assets/nightblock/tacz_sounds/wonder/*.ogg    its sounds, made from arithmetic (sine waves, noise, envelopes)
  assets/nightblock/textures/gun/uv/<id>.png    its skin, painted here on the borrowed model's UV layout
  assets/nightblock/textures/gun/slot|hud/<id>.png   its inventory and HUD pictures, drawn from the model's boxes
  assets/nightblock/textures/flash/wonder_<id>.png  its muzzle flash
  assets/nightblock/sounds/wonder_*.ogg + sounds.json entries   the effects the server plays (bursts, pops, zaps)

The skins need the borrowed models' UV layouts, read from a TaCZ default gun pack on this computer (never copied):
  python tools/make_wonders.py [path to tacz_default_gun]
With --only <id>,<id> it writes only those guns (and effects that have no file yet), and leaves the older files alone.
default: run/tacz/tacz_default_gun. Without it the textures are left as they are and only the JSON and sounds are written.
"""
import json, math, os, sys
import numpy as np
import soundfile as sf
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import wonder_set_b, wonder_set_c, wonder_set_d, wonder_set_e, wonder_set_f, wonder_set_g  # noqa: E402
import make_sounds as ms  # noqa: E402  (its helpers: sweeps, noise, envelopes)

ROOT = os.path.join(HERE, "..")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "nightblock")
DATA = os.path.join(RES, "data", "nightblock")
SR = ms.SR
rng = np.random.default_rng(20261219)
ONLY = []

# ---------------------------------------------------------------------------------------------------------- the guns
# base: the TaCZ gun whose model and animations are borrowed (by id). Its reload timings are kept, so the hands match.
WONDERS = {
    "glimmer_lance": dict(
        base="deagle", kind="pistol", state_machine="tacz:deagle_state_machine",
        player_animator="tacz:pistol_default.player_animation",
        reload=({"empty": 1.67, "tactical": 1.2}, {"empty": 2.0, "tactical": 1.64}),
        draw=0.33, put_away=0.33, aim=0.2, sprint=0.1, weight=1.5,
        rpm=320, modes=["semi"], mag=10, ammo="tacz:357mag",
        bullet=dict(life=1.2, bullet_amount=1, damage=14, speed=180, gravity=0.0, knockback=0.2, friction=0.0, pierce=6),
        inaccuracy=dict(stand=1.2, move=1.6, sneak=0.8, lie=0.6, aim=0.05), recoil=(0.6, 0.25),
        palette=dict(body=(58, 52, 112), trim=(232, 196, 92), grip=(40, 34, 74), core=(255, 248, 196), glow=(255, 236, 130)),
        tracer="#FFF1A6", particle=dict(name="end_rod", count=1, life_time=10), flash_scale=0.9,
        attachments=["scope", "laser"], tags=["deagle_sight", "scope_lowsight", "pistol_laser"], hotbar=([-5, 13, -2], [-90, -35, 90])),
    "bubble_burster": dict(
        base="p90", kind="smg",
        reload=({"empty": 2.45, "tactical": 2.01}, {"empty": 3.04, "tactical": 2.71}),
        draw=0.75, put_away=0.38, aim=0.12, sprint=0.15, weight=2.0,
        rpm=260, modes=["auto", "semi"], mag=24, ammo="tacz:57x28",
        bullet=dict(life=2.0, bullet_amount=4, damage=6, speed=38, gravity=0.04, knockback=0.6, friction=0.01, pierce=1),
        inaccuracy=dict(stand=4.0, move=5.0, sneak=3.5, lie=3.0, aim=2.0), recoil=(0.35, 0.3),
        palette=dict(body=(70, 196, 214), trim=(255, 140, 200), grip=(36, 92, 128), core=(220, 255, 255), glow=(150, 255, 250)),
        tracer="#8FF6FF", particle=dict(name="bubble_pop", count=2, life_time=12, delta=[0.05, 0.05, 0.05]), flash_scale=1.1,
        attachments=["scope", "laser"], tags=["p90_scope", "pistol_sight", "scope_lowsight", "pistol_laser"], hotbar=([1, 16, -2], [0, 0, 20]), reload_sounds=True),
    "storm_singer": dict(
        base="aug", kind="rifle",
        reload=({"empty": 2.63, "tactical": 1.42}, {"empty": 3.0, "tactical": 2.25}),
        draw=0.43, put_away=0.33, aim=0.2, sprint=0.2, weight=3.0,
        rpm=600, modes=["auto", "semi"], mag=40, ammo="tacz:556x45",
        bullet=dict(life=0.8, bullet_amount=1, damage=6, speed=260, gravity=0.0, knockback=0.05, friction=0.0, pierce=2),
        inaccuracy=dict(stand=2.5, move=3.0, sneak=2.0, lie=1.5, aim=0.15), recoil=(0.3, 0.2),
        palette=dict(body=(112, 92, 176), trim=(200, 156, 255), grip=(62, 50, 98), core=(220, 200, 255), glow=(190, 150, 255)),
        tracer="#C79BFF", particle=dict(name="electric_spark", count=2, life_time=6, delta=[0.04, 0.04, 0.04]), flash_scale=1.0,
        attachments=["scope", "laser"], tags=["aug_scope", "ar_laser"], hotbar=([1, 16, -2], [0, 0, 20]), reload_sounds=True),
    # its candles, bell and skull are drawn over it: WonderParts.java, make_wonder_parts.py
    "last_rites": dict(
        base="m1911", kind="pistol",
        player_animator="tacz:pistol_default.player_animation",
        reload=({"empty": 1.96, "tactical": 1.16}, {"empty": 2.48, "tactical": 1.98}),
        draw=0.49, put_away=0.28, aim=0.12, sprint=0.05, weight=1.6,
        rpm=240, modes=["semi"], mag=7, ammo="tacz:45acp",
        bullet=dict(life=1.0, bullet_amount=1, damage=16, speed=150, gravity=0.0, knockback=0.3, friction=0.0, pierce=2),
        inaccuracy=dict(stand=1.4, move=1.8, sneak=0.9, lie=0.7, aim=0.08), recoil=(2.6, 0.5),
        palette=dict(body=(40, 38, 48), trim=(96, 94, 108), grip=(74, 26, 30), core=(226, 212, 178), glow=(255, 150, 60)),
        worn=True, arms=6, plain_mag=True,
        tracer="#FFB060", particle=dict(name="small_flame", count=1, life_time=8), flash_scale=0.9,
        attachments=["muzzle", "extended_mag"], tags=["pistol_muzzle", "ammo_mod_no_he"], own_sounds=True,
        hotbar=([-5, 13, -1], [-90, -35, 90])),
    # rocket nozzles, fins and a gauge over it; the blast and the throw: WonderForms.java
    "backblast": dict(
        base="db_short", kind="shotgun", bolt="open_bolt",
        reload=({"empty": 1.83, "tactical": 1.23}, {"empty": 2.3, "tactical": 1.6}),
        draw=0.27, put_away=0.2, aim=0.1, sprint=0.075, weight=2.4,
        rpm=110, modes=["semi"], mag=2, ammo="tacz:12g",
        bullet=dict(life=0.12, bullet_amount=12, damage=18, speed=110, gravity=0.0, knockback=0.5, friction=0.1, pierce=2),
        inaccuracy=dict(stand=9, move=9, sneak=8, lie=8, aim=7), recoil=(8.0, 1.6),
        palette=dict(body=(120, 46, 38), trim=(150, 142, 132), grip=(62, 36, 28), core=(255, 226, 170), glow=(255, 120, 40)),
        worn=True, arms=9,
        tracer="#FF7A30", particle=dict(name="flame", count=1, life_time=5), flash_scale=2.6,
        attachments=["stock", "extended_mag"], tags=["db_short_stock", "ammo_mod_no_he"], own_sounds=True, hotbar=([-1, 22, 3], [-180, 0, 120])),
    # nixie tubes, valves and wire over it; what a kill gives: WonderForms.java
    "quartermaster": dict(
        base="ak47", kind="rifle", state_machine="tacz:ak47_state_machine", player_animator="tacz:rifle_default.player_animation",
        reload=({"empty": 2.25, "tactical": 1.55}, {"empty": 2.6, "tactical": 2.0}),
        draw=0.4, put_away=0.35, aim=0.2, sprint=0.2, weight=3.2,
        rpm=450, modes=["auto", "semi"], mag=30, ammo="tacz:762x39",
        bullet=dict(life=0.8, bullet_amount=1, damage=11, speed=230, gravity=0.0, knockback=0.1, friction=0.0, pierce=1),
        inaccuracy=dict(stand=2.2, move=2.8, sneak=1.6, lie=1.2, aim=0.12), recoil=(0.55, 0.12),
        palette=dict(body=(84, 90, 58), trim=(150, 124, 66), grip=(92, 58, 34), core=(120, 122, 78), glow=(255, 160, 70)),
        worn=True, arms=4, plain_mag=True,
        tracer="#FFC060", particle=dict(name="wax_on", count=1, life_time=5), flash_scale=0.7,
        attachments=["scope", "stock", "muzzle", "extended_mag"], tags=["scope", "okp_scope", "oem_stock", "stock", "muzzle", "bayonet_ak", "ammo_mod_no_he"],
        own_sounds=True, hotbar=([-1, 20, 3], [-180, 0, 120])),
    # strands round the barrel and a specimen tube over it; the seeking bullets: WonderShots.java, drawn by ShotFx.java
    "double_helix": dict(
        base="hk_mp5a5", kind="smg", state_machine="tacz:hk_mp5a5_state_machine",
        reload=({"empty": 2.7, "tactical": 1.33}, {"empty": 3.03, "tactical": 1.87}),
        draw=0.32, put_away=0.35, aim=0.17, sprint=0.12, weight=2.3,
        rpm=780, modes=["auto", "semi"], mag=40, ammo="tacz:9mm",
        bullet=dict(life=1.6, bullet_amount=1, damage=6, speed=44, gravity=0.0, knockback=0.0, friction=0.0, pierce=1),
        inaccuracy=dict(stand=3.0, move=3.4, sneak=2.4, lie=2.0, aim=1.2), recoil=(0.18, 0.1),
        palette=dict(body=(218, 222, 220), trim=(74, 82, 88), grip=(40, 44, 48), core=(236, 255, 214), glow=(124, 255, 74)),
        clean=True, arms=2, tracers=-1,
        tracer="#7CFF4A", particle=None, flash_scale=0.5,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag", "laser"],
        tags=["scope_sight", "scope_scope", "muzzle", "pistol_muzzle", "stock", "oem_stock", "grip", "ammo_mod_no_he", "pistol_laser", "scope_lowsight"],
        own_sounds=True, hotbar=([1, 16, -2], [0, 0, 20])),
    # a horseshoe magnet and nine lamps over it; what the pump calls back: WonderShots.java
    "rebound": dict(
        base="m870", kind="shotgun", bolt="manual_action", state_machine="tacz:m870_state_machine",
        player_animator="tacz:rifle_default.player_animation",
        reload=({"empty": 2.13, "tactical": 0.67}, {"empty": 0.67, "tactical": 0.23}),
        draw=0.25, put_away=0.45, aim=0.15, sprint=0.13, weight=3.4,
        rpm=180, modes=["semi"], mag=5, ammo="tacz:12g",
        bullet=dict(life=0.2, bullet_amount=9, damage=32, speed=100, gravity=0.0, knockback=0.1, friction=0.0, pierce=2),
        inaccuracy=dict(stand=6.0, move=6.0, sneak=5.5, lie=5.0, aim=5.0), recoil=(4.0, 1.0),
        palette=dict(body=(226, 172, 30), trim=(58, 56, 54), grip=(44, 42, 42), core=(255, 240, 190), glow=(255, 138, 32)),
        clean=True, arms=6,
        tracer="#FF8A20", particle=None, flash_scale=1.5,
        data_extra={"script": "tacz:m870_gun_logic", "script_param": {
            "bolt_time": 0.55, "bolt_feed_time": 0.3, "intro_empty": 2.13, "intro": 0.37, "loop": 0.67, "ending": 0.17, "intro_empty_feed": 1.35, "loop_feed": 0.25}},
        disp_extra={"state_machine_param": {"bolt_shell_ejecting_time": 0.17, "intro_shell_ejecting_time": 0.4}},
        attachments=["extended_mag"], tags=["ammo_mod_no_he"],
        own_sounds=("draw",), hotbar=([-1, 20, 3], [-180, 0, 120])),
    # two rings and a chart of the stars over it; the stars and their lines: WonderShots.java
    "constellation": dict(
        base="spr15hb", kind="rifle", state_machine="tacz:spr15hb_state_machine",
        reload=({"empty": 2.0, "tactical": 1.17}, {"empty": 2.46, "tactical": 1.71}),
        draw=0.43, put_away=0.42, aim=0.13, sprint=0.16, weight=3.2,
        rpm=260, modes=["semi"], mag=15, ammo="tacz:556x45",
        bullet=dict(life=0.8, bullet_amount=1, damage=13, speed=300, gravity=0.0, knockback=0.1, friction=0.0, pierce=1),
        inaccuracy=dict(stand=1.6, move=2.0, sneak=1.0, lie=0.6, aim=0.03), recoil=(0.9, 0.2),
        palette=dict(body=(30, 36, 88), trim=(168, 178, 206), grip=(20, 22, 48), core=(236, 242, 255), glow=(110, 146, 255)),
        starry=True, plain_mag=True, arms=8,
        tracer="#A8C0FF", particle=dict(name="end_rod", count=1, life_time=8), flash_scale=0.8,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag"], tags=["scope", "muzzle", "stock", "grip", "ammo_mod_no_he", "scope_lowsight"],
        own_sounds=("draw",), hotbar=([-1, 19, 3], [-180, 0, 130])),
}


# 0.178.0: these had the slot for a bigger magazine, but none on their list (/nb debug parts finds such guns).
BIG_MAGS = {g: "extended_mag" for g in ("constellation", "echo_chamber", "quartermaster", "rebound", "spectrum")}
BIG_MAGS.update({g: "light_extended_mag" for g in ("double_helix", "last_rites", "life_insurance", "locust", "piledriver", "ricochet_rabbit",
                                                  "roadrunner", "snowball", "timekeeper", "trinity")})


def extended(mag):
    """Rounds with TaCZ's three bigger magazines: about a quarter, a half and all again."""
    return [mag + max(1, round(mag * 0.25)), mag + max(2, round(mag * 0.5)), mag + max(3, mag)]


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


SETS = [wonder_set_b, wonder_set_c, wonder_set_d, wonder_set_e, wonder_set_f, wonder_set_g]          # the later sets, a file each
for _s in SETS:
    WONDERS.update(_s.GUNS)


def gun_json(gid, w):
    write_json(os.path.join(DATA, "index", "guns", gid + ".json"), {
        "name": "nightblock.gun." + gid + ".name",
        "display": "nightblock:" + gid + "_display",
        "data": "nightblock:" + gid + "_data",
        "tooltip": "nightblock.gun." + gid + ".desc",
        "type": w["kind"],
        "sort": 90,
    })
    b = dict(w["bullet"])
    dmg = b["damage"]
    b.update({
        "tracer_count_interval": w.get("tracers", 0),
        "ignite": False,
        "extra_damage": {"armor_ignore": 0.5, "head_shot_multiplier": 1.5,
                         "damage_adjust": [{"distance": 40, "damage": dmg}, {"distance": "infinite", "damage": round(dmg * 0.8, 2)}]},
    })
    pitch, yaw = w["recoil"]
    write_json(os.path.join(DATA, "data", "guns", gid + "_data.json"), {
        **w.get("data_extra", {}),
        "ammo": w["ammo"],
        "rpm": w["rpm"],
        "bullet": b,
        **({"ammo_amount": w["mag"]} if w["mag"] else {}),       # none: it eats straight from the pocket
        # without these a bigger magazine fits but holds no more (until 0.176.0)
        **({"extended_mag_ammo_amount": extended(w["mag"])} if w["mag"] and "extended_mag" in w.get("attachments", []) else {}),
        "bolt": w.get("bolt", "closed_bolt"),
        "reload": {"type": w.get("reload_type", "magazine"), "feed": w["reload"][0], "cooldown": w["reload"][1]},
        "draw_time": w["draw"], "put_away_time": w["put_away"], "aim_time": w["aim"], "sprint_time": w["sprint"],
        "weight": w["weight"],
        "movement_speed": {"base": 0.0, "aim": -0.1, "reload": 0},
        "crawl_recoil_multiplier": 0.6,
        "fire_mode": w["modes"],
        "recoil": {"pitch": [{"time": 0, "value": [pitch, pitch]}, {"time": 0.3, "value": [0, 0]}],
                   "yaw": [{"time": 0, "value": [-yaw, yaw]}, {"time": 0.3, "value": [0, 0]}]},
        "inaccuracy": w["inaccuracy"],
        "allow_attachment_types": w["attachments"],
    })
    # without this list TaCZ lets nothing at all be fitted
    write_json(os.path.join(DATA, "tacz_tags", "attachments", "allow_attachments", gid + ".json"),
               ["#tacz:" + x for x in w["tags"] + ([BIG_MAGS[gid]] if gid in BIG_MAGS and BIG_MAGS[gid] not in w["tags"] else [])])
    sounds = {
        "draw": "nightblock:wonder/draw", "put_away": "nightblock:wonder/put_away",
        "shoot": "nightblock:wonder/" + gid + "_shoot", "shoot_3p": "nightblock:wonder/" + gid + "_shoot_3p",
        "silence": "nightblock:wonder/" + gid + "_shoot_3p", "silence_3p": "nightblock:wonder/" + gid + "_shoot_3p",
    }
    if w.get("reload_sounds"):
        sounds["reload_empty"] = "nightblock:wonder/reload_long"
        sounds["reload_tactical"] = "nightblock:wonder/reload_short"
    if w.get("own_sounds") == ():         # it even draws with a sound of the movement's own
        del sounds["draw"], sounds["put_away"]
    if w.get("own_sounds"):
        # a tuple: only these (the M870 and the SPR-15 make their reload sounds as part of the movement)
        for k in w["own_sounds"] if isinstance(w["own_sounds"], tuple) else ("reload_empty", "reload_tactical", "draw"):
            sounds[k] = "nightblock:wonder/" + gid + "_" + k
    disp = {
        "model": "tacz:gun/" + w["base"] + "_geo",
        "texture": "nightblock:gun/uv/" + gid,
        "hud": "nightblock:gun/hud/" + gid,
        "slot": "nightblock:gun/slot/" + gid,
        "animation": "tacz:" + w["base"],
        "use_default_animation": "pistol" if w["kind"] == "pistol" else "rifle",
        "transform": {"scale": {"thirdperson": [0.6, 0.6, 0.6], "ground": [0.6, 0.6, 0.6], "fixed": [1.2, 1.2, 1.2]}},
        "muzzle_flash": {"texture": "nightblock:flash/wonder_" + gid, "scale": w["flash_scale"]},
        "ammo": {"tracer_color": w["tracer"], **({"particle": w["particle"]} if w["particle"] else {})},
        "sounds": sounds,
        "offhand_show": {"pos": [4, 13, -2], "rotate": [-90, -35, 90], "scale": [0.5, 0.5, 0.5]},
        "hotbar_show": {"0": {"pos": w["hotbar"][0], "rotate": w["hotbar"][1], "scale": [0.5, 0.5, 0.5]}},
        **w.get("disp_extra", {}),
    }
    if "state_machine" in w:
        disp["state_machine"] = w["state_machine"]
    if "player_animator" in w:
        disp["player_animator_3rd"] = w["player_animator"]
    else:
        disp["third_person_animation"] = "default"
    write_json(os.path.join(ASSETS, "display", "guns", gid + "_display.json"), disp)


# ---------------------------------------------------------------------------------------------------------- sounds
t, decay, attack, sweep, noise, bell = ms.t, ms.decay, ms.attack, ms.sweep, ms.noise, ms.bell


def fit(y, n):
    out = np.zeros(n)
    out[:min(n, len(y))] = y[:n]
    return out


def glimmer_shoot():
    x = t(0.55)
    pew = sweep(x, 2600, 520, 0.45) * decay(x, 0.07) * 0.8
    ring = sum(bell(x, f, 0.18, 1.0) * g for f, g in ((1568, 0.35), (2093, 0.3), (3136, 0.2)))
    sparkle = ms.highpass(noise(len(x)), 5000) * decay(x, 0.05) * 0.25
    return pew + ring + sparkle


def bubble_shoot():
    x = t(0.5)
    blo = sweep(x, 160, 620, 0.6) * decay(x, 0.12) * attack(x, 0.008)
    wob = 1 + 0.25 * np.sin(2 * np.pi * 22 * x)
    y = blo * wob
    for at, f in ((0.06, 1400), (0.11, 1900), (0.17, 1100), (0.24, 2300)):
        p = np.sin(2 * np.pi * f * t(0.04)) * decay(t(0.04), 0.008) * 0.45
        ms.place(y, at, p)
    return y


def storm_shoot():
    x = t(0.45)
    buzz = np.sign(np.sin(2 * np.pi * 95 * x)) * 0.25 * decay(x, 0.06)
    zap = sweep(x, 3800, 900, 0.3) * decay(x, 0.04) * 0.5
    crack = ms.lowpass(noise(len(x)), 3500) * decay(x, 0.035) * 1.2
    tail = ms.lowpass(noise(len(x)), 600) * decay(x, 0.15) * 0.5
    return buzz + zap + crack + tail


def last_rites_shoot():
    """A heavy, close thump with a small funeral bell struck by it."""
    x = t(0.95)
    thump = sweep(x, 190, 42, 0.25) * decay(x, 0.09) * 1.1
    crack = ms.lowpass(noise(len(x)), 2200) * decay(x, 0.022) * 1.3
    toll = sum(np.sin(2 * np.pi * 392 * r * x) * decay(x, d) * g
               for r, d, g in ((0.5, 0.45, 0.22), (1.0, 0.32, 0.3), (1.19, 0.25, 0.2), (1.5, 0.18, 0.12), (2.0, 0.14, 0.16), (2.74, 0.07, 0.1)))
    return thump + crack + toll * attack(x, 0.004)


def match(y, at, gain=1.0):
    """A match is struck: a scrape, then it catches."""
    x = t(0.4)
    ms.place(y, at, ms.highpass(noise(len(x)), 3500) * (decay(x, 0.05) + 0.5 * attack(np.clip(x - 0.07, 0, None), 0.02) * decay(np.clip(x - 0.07, 0, None), 0.09) * (x > 0.07)), 0.55 * gain)


def clack(y, at, pitch=1.0, gain=1.0):
    """Metal on metal, short."""
    x = t(0.14)
    ms.place(y, at, sum(np.sin(2 * np.pi * f * pitch * x) * decay(x, d) * g for f, d, g in ((310, 0.03, 0.8), (1130, 0.018, 0.5), (2470, 0.012, 0.35)))
             + ms.lowpass(noise(len(x)), 5000) * decay(x, 0.008), gain)


def rites_reload(seconds, feed):
    """The old magazine out, seven matches struck one after another, a small bell."""
    y = np.zeros(len(t(seconds)))
    clack(y, 0.25, 0.7, 0.6)
    clack(y, feed - 0.05, 0.9, 0.8)
    for i in range(4):
        match(y, feed + 0.05 + i * 0.13, 0.55)
    ms.place(y, seconds - 0.5, sum(np.sin(2 * np.pi * 392 * r * t(0.5)) * decay(t(0.5), 0.2) * g for r, g in ((1, 0.4), (1.19, 0.25), (2, 0.2))), 0.7)
    return y


def rites_draw():
    y = np.zeros(len(t(0.7)))
    match(y, 0.02)
    ms.place(y, 0.15, sum(np.sin(2 * np.pi * 392 * r * t(0.5)) * decay(t(0.5), 0.18) * g for r, g in ((0.5, 0.4), (1, 0.4), (1.19, 0.25))), 0.6)
    return y


def backblast_shoot():
    """An enormous, low bang; then the jet that carries you off, dying away."""
    x = t(1.5)
    boom = sweep(x, 120, 26, 0.5) * decay(x, 0.2) * 1.5
    crack = ms.lowpass(noise(len(x)), 1800) * decay(x, 0.05) * 1.8
    d = np.clip(x - 0.05, 0, None)
    jet = ms.lowpass(noise(len(x)), 900) * attack(d, 0.05) * decay(d, 0.34) * (1 + 0.35 * np.sin(2 * np.pi * 31 * x)) * 1.6
    whine = sweep(x, 900, 210, 1.1) * attack(d, 0.08) * decay(d, 0.3) * 0.16
    return np.tanh((boom + crack + jet + whine) * 1.3)


def backblast_reload(seconds, feed):
    """It breaks open and lets off steam, two shells drop in, and it slams shut."""
    y = np.zeros(len(t(seconds)))
    clack(y, 0.02, 0.55)
    x = t(0.75)
    ms.place(y, 0.08, ms.highpass(noise(len(x)), 2500) * attack(x, 0.03) * decay(x, 0.2), 0.55)
    for at in (feed - 0.32, feed - 0.1):
        x = t(0.12)
        ms.place(y, at, sweep(x, 420, 160, 0.1) * decay(x, 0.03), 0.8)
    clack(y, min(seconds - 0.2, feed + 0.22), 0.42, 1.3)
    return y


def backblast_draw():
    y = np.zeros(len(t(0.6)))
    clack(y, 0.03, 0.5)
    x = t(0.45)
    ms.place(y, 0.1, ms.lowpass(noise(len(x)), 700) * attack(x, 0.12) * decay(x, 0.12), 0.9)       # a pilot light catches
    return y


def quartermaster_shoot():
    """A dry, tight knock like a heavy typewriter, with a buzz of the tubes in it."""
    x = t(0.3)
    knock = sweep(x, 260, 85, 0.12) * decay(x, 0.035) * 1.1
    snap = ms.highpass(ms.lowpass(noise(len(x)), 6000), 700) * decay(x, 0.012) * 1.3
    key = sum(np.sin(2 * np.pi * f * x) * decay(x, d) * g for f, d, g in ((1480, 0.02, 0.35), (2790, 0.012, 0.22)))
    buzz = np.sign(np.sin(2 * np.pi * 120 * x)) * decay(x, 0.05) * 0.1
    return knock + snap + key + buzz


def quartermaster_reload(seconds, feed):
    """The tubes go out, the magazine is changed, and they come up again: relays, then a rising hum."""
    y = np.zeros(len(t(seconds)))
    x = t(0.5)
    ms.place(y, 0.0, sweep(x, 480, 70, 0.5) * decay(x, 0.16), 0.35)
    clack(y, 0.38, 0.8, 0.8)
    clack(y, feed - 0.08, 0.65, 1.0)
    for i in range(5):
        clack(y, feed + 0.1 + i * 0.055, 1.7, 0.3)
    x = t(max(0.3, seconds - feed - 0.1))
    ms.place(y, feed + 0.05, (np.sin(2 * np.pi * 120 * x) + 0.5 * np.sin(2 * np.pi * 240 * x)) * attack(x, 0.25) * np.clip((x[-1] - x) / 0.15, 0, 1), 0.28)
    return y


def quartermaster_draw():
    y = np.zeros(len(t(0.55)))
    for i in range(4):
        clack(y, 0.02 + i * 0.06, 1.6, 0.4)
    x = t(0.4)
    ms.place(y, 0.1, (np.sin(2 * np.pi * 120 * x) + 0.5 * np.sin(2 * np.pi * 240 * x)) * attack(x, 0.12) * decay(x, 0.2), 0.5)
    return y


def helix_shoot():
    """Two notes a fifth apart winding round each other, over a light tick: a purr when held down."""
    x = t(0.24)
    wind = 2 * np.pi * 34 * x
    a = np.sin(2 * np.pi * 620 * x + 3.2 * np.sin(wind)) * (0.6 + 0.4 * np.sin(wind))
    b = np.sin(2 * np.pi * 930 * x - 3.2 * np.sin(wind)) * (0.6 - 0.4 * np.sin(wind))
    tick = ms.highpass(noise(len(x)), 1800) * decay(x, 0.007) * 0.9
    thud = sweep(x, 240, 90, 0.1) * decay(x, 0.028) * 0.9
    return (a + 0.8 * b) * decay(x, 0.05) * attack(x, 0.003) * 0.5 + tick + thud


def bubbling(seconds, base):
    y = np.zeros(len(t(seconds)))
    r = np.random.default_rng(int(base))
    at = 0.0
    while at < seconds - 0.08:
        x = t(0.07)
        f = base * (1 + r.random())
        ms.place(y, at, np.sin(2 * np.pi * (f * x + f * 4 * x * x)) * decay(x, 0.014) * attack(x, 0.003), 0.25 + 0.3 * r.random())
        at += 0.03 + 0.06 * r.random()
    return y


def helix_reload(seconds, feed):
    """The culture is drained, a fresh one snaps in, and it bubbles up to two clear notes."""
    y = np.zeros(len(t(seconds)))
    x = t(0.35)
    ms.place(y, 0.05, sweep(x, 900, 180, 0.35) * decay(x, 0.1), 0.4)
    clack(y, 0.3, 1.2, 0.5)
    clack(y, feed - 0.06, 1.0, 0.8)
    ms.place(y, feed, bubbling(max(0.2, seconds - feed - 0.1), 380), 0.8)
    for d, f in ((0.32, 620), (0.2, 930)):
        x = t(0.2)
        ms.place(y, seconds - d, np.sin(2 * np.pi * f * x) * decay(x, 0.06) * attack(x, 0.004), 0.4)
    return y


def helix_draw():
    y = np.zeros(len(t(0.5)))
    clack(y, 0.02, 1.2, 0.4)
    ms.place(y, 0.06, bubbling(0.4, 420), 0.9)
    return y


def rebound_shoot():
    """A boom with a spring in it: it stretches away from you."""
    x = t(0.8)
    boom = sweep(x, 170, 38, 0.3) * decay(x, 0.11) * 1.4
    crack = ms.lowpass(noise(len(x)), 3200) * decay(x, 0.03) * 1.5
    spring = np.sin(2 * np.pi * (300 * x - 190 * x * x) + 5 * np.sin(2 * np.pi * 17 * x)) * decay(x, 0.17) * 0.36
    return np.tanh((boom + crack) * 1.2) + spring


def rebound_draw():
    y = np.zeros(len(t(0.6)))
    clack(y, 0.02, 0.6, 0.8)
    x = t(0.5)
    ms.place(y, 0.06, (np.sin(2 * np.pi * 60 * x) + 0.6 * np.sin(2 * np.pi * 180 * x)) * attack(x, 0.1) * decay(x, 0.16), 0.7)      # the magnet hums
    return y


def constellation_shoot():
    """A clean crack, and high above it a chord that hangs in the air."""
    x = t(1.1)
    crack = ms.highpass(noise(len(x)), 900) * decay(x, 0.012) * 1.3
    knock = sweep(x, 330, 70, 0.15) * decay(x, 0.045) * 1.1
    chord = sum(np.sin(2 * np.pi * f * x + 0.8 * np.sin(2 * np.pi * 5 * x)) * g for f, g in ((880, 0.16), (1109, 0.12), (1319, 0.12), (1760, 0.08)))
    return crack + knock + chord * attack(x, 0.03) * decay(x, 0.28)


def constellation_draw():
    y = np.zeros(len(t(0.8)))
    clack(y, 0.02, 1.0, 0.4)
    for i, f in enumerate((880, 1109, 1319, 1760)):
        x = t(0.5)
        ms.place(y, 0.05 + i * 0.07, np.sin(2 * np.pi * f * x) * decay(x, 0.14) * attack(x, 0.01), 0.35)
    return y


def lock_sfx():
    """A monster comes into the green window: two tiny blips."""
    y = np.zeros(len(t(0.16)))
    for at, f in ((0, 1240), (0.06, 1860)):
        x = t(0.07)
        ms.place(y, at, np.sin(2 * np.pi * f * x) * decay(x, 0.018) * attack(x, 0.002), 0.6)
    return y


def recall_sfx():
    """The magnet takes hold: a sound that runs backward, louder and higher until they are home."""
    x = t(0.6)
    rise = np.clip(x / 0.55, 0, 1) ** 2.2 * np.clip((0.6 - x) / 0.04, 0, 1)
    hum = np.sin(2 * np.pi * (70 * x + 160 * x * x)) + 0.5 * np.sin(2 * np.pi * (210 * x + 480 * x * x))
    air = ms.highpass(ms.lowpass(noise(len(x)), 5000), 600) * 0.8
    return (hum * 0.6 + air) * rise


def catch_sfx():
    """A pellet snaps onto the magnet."""
    y = np.zeros(len(t(0.16)))
    clack(y, 0, 2.1, 0.9)
    return y


def star_sfx():
    """A star is lit: one glassy note (the game plays each a step higher)."""
    x = t(0.9)
    return sum(np.sin(2 * np.pi * 1047 * r * x) * decay(x, d) * g for r, d, g in ((1, 0.26, 0.5), (2.0, 0.18, 0.25), (3.01, 0.1, 0.14), (0.5, 0.2, 0.15))) * attack(x, 0.004)


def wire_sfx():
    """Something walks into a line between two stars: a plucked glass string."""
    x = t(0.4)
    return (np.sin(2 * np.pi * 740 * x + 2 * np.sin(2 * np.pi * 1480 * x) * decay(x, 0.05)) * decay(x, 0.07)
            + ms.highpass(noise(len(x)), 4500) * decay(x, 0.02) * 0.5) * attack(x, 0.002)


def toll_sfx():
    """One of the magazine's shots, again: a struck bell with a breath of cold air."""
    x = t(1.0)
    toll = sum(np.sin(2 * np.pi * 294 * r * x) * decay(x, d) * g
               for r, d, g in ((0.5, 0.4, 0.3), (1.0, 0.3, 0.4), (1.19, 0.24, 0.28), (1.5, 0.2, 0.15), (2.0, 0.14, 0.2), (2.74, 0.07, 0.12)))
    shot = sweep(x, 700, 120, 0.12) * decay(x, 0.035) * 0.7 + ms.lowpass(noise(len(x)), 2600) * decay(x, 0.03) * 0.5
    return toll * attack(x, 0.003) + shot


def supply_sfx():
    """Rounds counted into the other gun: quick relays and a typewriter's bell."""
    y = np.zeros(len(t(0.7)))
    for i in range(5):
        clack(y, i * 0.045, 1.5 + 0.08 * i, 0.5)
    x = t(0.45)
    ms.place(y, 0.24, (np.sin(2 * np.pi * 2093 * x) + 0.4 * np.sin(2 * np.pi * 4186 * x)) * decay(x, 0.12), 0.45)
    return y


def third(y):
    """The same sound heard from someone else's gun: softer at the top."""
    return ms.lowpass(np.asarray(y, dtype=float), 2800)


def draw_sound():
    x = t(0.5)
    return sum(bell(np.clip(x - d, 0, None), ms.note(n), 0.2, 0.8) * attack(np.clip(x - d, 0, None), 0.005) * (x >= d)
               for d, n in ((0, 72), (0.06, 76), (0.12, 79), (0.18, 84))) * 0.6


def put_away_sound():
    x = t(0.4)
    return sum(bell(np.clip(x - d, 0, None), ms.note(n), 0.15, 0.6) * (x >= d) for d, n in ((0, 84), (0.07, 79), (0.14, 72))) * 0.5


def reload_whirr(seconds):
    x = t(seconds)
    saw = sweep(x, 90, 700, 0.8) * (1 + 0.4 * np.sin(2 * np.pi * 14 * x)) * 0.4
    hum = np.sin(2 * np.pi * 55 * x) * 0.2
    env = attack(x, 0.1) * np.clip((seconds - x) / 0.15, 0, 1)
    y = (saw + hum) * env
    ms.place(y, seconds - 0.12, bell(t(0.3), 1760, 0.12, 1.0), 0.5)
    return y


def burst_sfx():
    """A starburst where a Glimmer Lance bolt lands."""
    x = t(0.7)
    thump = sweep(x, 220, 60, 0.5) * decay(x, 0.08)
    chime = sum(bell(x, f, 0.25, 1.0) * g for f, g in ((1047, 0.4), (1319, 0.3), (1568, 0.3), (2637, 0.15)))
    return thump + chime


def pop_sfx():
    x = t(0.3)
    y = sweep(x, 700, 1800, 0.5) * decay(x, 0.03)
    y += ms.highpass(noise(len(x)), 3000) * decay(x, 0.01) * 0.4
    return y


def zap_sfx():
    x = t(0.35)
    return storm_shoot()[:len(x)] * 0.7 + sweep(x, 5000, 1500, 0.4) * decay(x, 0.03) * 0.4


def engine_sfx():
    """The Eclipse Nexus at work: a rising whirl of bells, then a bright landing."""
    x = t(2.2)
    whirl = sweep(x, 120, 900, 1.4) * (1 + 0.5 * np.sin(2 * np.pi * (4 + 10 * x) * x)) * 0.25 * attack(x, 0.3) * np.clip((1.6 - x) / 0.3, 0, 1)
    y = whirl
    for i, n in enumerate((60, 64, 67, 71, 72, 76, 79, 83)):
        ms.place(y, 0.15 * i, bell(t(0.6), ms.note(n), 0.2, 0.9), 0.35)
    ms.place(y, 1.55, sum(bell(t(0.65), ms.note(n), 0.3, 1.0) for n in (72, 76, 79, 84)), 0.5)
    return y


TACZ_SOUNDS = {
    "glimmer_lance_shoot": glimmer_shoot,
    "bubble_burster_shoot": bubble_shoot,
    "storm_singer_shoot": storm_shoot,
    "last_rites_shoot": last_rites_shoot,
    "last_rites_reload_empty": lambda: rites_reload(2.4, 1.6),
    "last_rites_reload_tactical": lambda: rites_reload(1.95, 1.16),
    "last_rites_draw": rites_draw,
    "backblast_shoot": backblast_shoot,
    "backblast_reload_empty": lambda: backblast_reload(2.3, 1.83),
    "backblast_reload_tactical": lambda: backblast_reload(1.6, 1.23),
    "backblast_draw": backblast_draw,
    "quartermaster_shoot": quartermaster_shoot,
    "quartermaster_reload_empty": lambda: quartermaster_reload(2.6, 2.0),
    "quartermaster_reload_tactical": lambda: quartermaster_reload(2.0, 1.45),
    "quartermaster_draw": quartermaster_draw,
    "double_helix_shoot": helix_shoot,
    "double_helix_reload_empty": lambda: helix_reload(3.0, 2.3),
    "double_helix_reload_tactical": lambda: helix_reload(1.87, 1.25),
    "double_helix_draw": helix_draw,
    "rebound_shoot": rebound_shoot,
    "rebound_draw": rebound_draw,
    "constellation_shoot": constellation_shoot,
    "constellation_draw": constellation_draw,
    "draw": draw_sound,
    "put_away": put_away_sound,
    "reload_long": lambda: reload_whirr(2.4),
    "reload_short": lambda: reload_whirr(1.9),
}
SERVER_SOUNDS = {
    "wonder_burst": (burst_sfx, "A starburst"),
    "wonder_pop": (pop_sfx, "A bubble pops"),
    "wonder_zap": (zap_sfx, "Lightning jumps"),
    "wonder_toll": (toll_sfx, "A bell tolls"),
    "wonder_supply": (supply_sfx, "Rounds are counted"),
    "wonder_lock": (lock_sfx, "A monster in the window"),
    "wonder_recall": (recall_sfx, "Pellets come back"),
    "wonder_catch": (catch_sfx, "A pellet snaps home"),
    "wonder_star": (star_sfx, "A star is lit"),
    "wonder_wire": (wire_sfx, "A line of stars sings"),
    "wonder_engine": (engine_sfx, "The Eclipse Nexus hums"),
}


def rough(low, high, seconds, grit):
    """A stand-in until the sound session has made the real one (it never replaces a file that is there)."""
    x = t(seconds)
    return sweep(x, high, low, seconds * 0.4) * decay(x, seconds * 0.2) + grit * ms.lowpass(noise(len(x)), 3500) * decay(x, seconds * 0.07)


def later_sets():
    index_path, lang_path = os.path.join(ASSETS, "sounds.json"), os.path.join(ASSETS, "lang", "en_us.json")
    text = {p: open(p, encoding="utf-8").read() for p in (index_path, lang_path)}
    ends = {p: "\n" if x.endswith("\n") else "" for p, x in text.items()}
    index, lang = json.loads(text[index_path]), json.loads(text[lang_path])
    for s in SETS:
        for name, args in s.ROUGH.items():
            p = os.path.join(ASSETS, "tacz_sounds", "wonder", name + ".ogg")
            if not os.path.exists(p):
                save_ogg(p, rough(*args))
            if name.endswith("_shoot") and not os.path.exists(p.replace(".ogg", "_3p.ogg")):
                save_ogg(p.replace(".ogg", "_3p.ogg"), third(rough(*args)), 0.7)
        for name, (args, text) in s.WORLD.items():
            p = os.path.join(ASSETS, "sounds", name + ".ogg")
            if not os.path.exists(p):
                save_ogg(p, rough(*args))
            index.setdefault(name, {"subtitle": "subtitles.nightblock." + name, "sounds": ["nightblock:" + name]})
            lang["subtitles.nightblock." + name] = text
        for gid, (name, text) in s.TEXT.items():
            lang["nightblock.gun." + gid + ".name"] = name
            lang["nightblock.gun." + gid + ".desc"] = "An Eclipse weapon: " + text
    for p, d, indent in ((index_path, index, 1), (lang_path, lang, 2)):
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=indent, ensure_ascii=False)
            f.write(ends[p])


def save_ogg(path, y, peak=0.8):
    if os.path.exists(path):          # the sound session owns finished sounds: delete a file to have it made again
        return
    y = np.asarray(y, dtype=float)
    fade = min(len(y), int(0.02 * SR))
    y[-fade:] *= np.linspace(1, 0, fade)
    y = y / max(1e-9, np.max(np.abs(y))) * peak
    os.makedirs(os.path.dirname(path), exist_ok=True)
    sf.write(path, y.astype(np.float32), SR, format="OGG", subtype="VORBIS")


def sounds():
    folder = os.path.join(ASSETS, "tacz_sounds", "wonder")
    for name, make in TACZ_SOUNDS.items():
        if ONLY and not name.startswith(tuple(ONLY)):
            continue
        y = make()
        save_ogg(os.path.join(folder, name + ".ogg"), y)
        if name.endswith("_shoot"):
            save_ogg(os.path.join(folder, name + "_3p.ogg"), third(y), 0.7)
    index_path = os.path.join(ASSETS, "sounds.json")
    with open(index_path, encoding="utf-8") as f:
        index = json.load(f)
    for name, (make, _) in SERVER_SOUNDS.items():
        if ONLY and os.path.exists(os.path.join(ASSETS, "sounds", name + ".ogg")) and name not in ONLY:
            continue
        save_ogg(os.path.join(ASSETS, "sounds", name + ".ogg"), make())
        index.setdefault(name, {"subtitle": "subtitles.nightblock." + name, "sounds": ["nightblock:" + name]})
    with open(index_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(index, f, indent=1)
    print("sounds written")


# ---------------------------------------------------------------------------------------------------------- textures
def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def mix(a, b, k):
    return tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))


SHADE = {"up": 1.15, "north": 1.0, "south": 0.9, "east": 0.95, "west": 0.95, "down": 0.6}
SKIP_NAMES = {"lefthand", "righthand", "camera", "view", "positioning", "positioning2", "constraint", "shell", "muzzle_flash",
              "ground", "fixed", "thirdperson_hand"}


def skipped(chain):
    """Hands, cameras and markers: bones that are not part of the gun itself."""
    return any(c in SKIP_NAMES or c.endswith("_pos") or c.endswith("_view") for c in chain)


def bones_of(pack, base):
    path = os.path.join(pack, "assets", "tacz", "geo_models", "gun", base + "_geo.json")
    geo = json.load(open(path, encoding="utf-8"))["minecraft:geometry"][0]
    desc = geo["description"]
    bones = {b["name"]: b for b in geo["bones"]}

    def chain(b):
        names = []
        while b is not None:
            names.append(b["name"].lower())
            b = bones.get(b.get("parent"))
        return names
    return desc["texture_width"], desc["texture_height"], [(chain(b), b) for b in geo["bones"]]


def role(chain):
    name = chain[0]
    if "illuminated" in name or "bullet" in name:
        return "core"
    if any(k in c for c in chain for k in ("mag", "bone6", "bone7", "bone10")):
        return "core"
    if any(k in c for c in chain for k in ("grip", "stock", "handle")):
        return "grip"
    if any(k in c for c in chain for k in ("barrel", "muzzle", "front", "sight", "rail", "trigger", "hammer", "safety", "switch", "release")):
        return "trim"
    return "body"


def paint_uv(gid, w, pack):
    tw, th, bones = bones_of(pack, w["base"])
    K = 4 if max(tw, th) <= 256 else 1               # texels per model UV unit (the Glock is laid out on 1024)
    W, H = int(tw * K), int(th * K)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    pal = w["palette"]
    r = np.random.default_rng(sum(map(ord, gid)))
    for chain, b in bones:
        if skipped(chain):
            continue
        part = role([c for c in chain if "_and_" not in c] if w.get("gun_in_mag") else chain)
        for cube in b.get("cubes", []):
            uv = cube.get("uv")
            if not isinstance(uv, dict):
                continue
            for face, f in uv.items():
                (u, v), (su, sv) = f["uv"], f["uv_size"]
                x0, x1 = sorted((u * K, (u + su) * K))
                y0, y1 = sorted((v * K, (v + sv) * K))
                x0, y0, x1, y1 = int(math.floor(x0)), int(math.floor(y0)), int(math.ceil(x1)), int(math.ceil(y1))
                fw, fh = max(1, x1 - x0), max(1, y1 - y0)
                base = mul(pal[part], SHADE.get(face, 1.0))
                long_side = fw >= fh
                for yy in range(fh):
                    for xx in range(fw):
                        X, Y = x0 + xx, y0 + yy
                        if not (0 <= X < W and 0 <= Y < H):
                            continue
                        c = base
                        n = r.integers(-6, 7)
                        if part == "core" and w.get("plain_mag"):
                            c = mul(pal["core"], 0.85 if yy % 4 == 0 else 1.0)
                        elif part == "core":
                            # a glowing core: bright, with a slow shimmer across it
                            k = 0.5 + 0.5 * math.sin((xx + yy * 0.7) * 0.9)
                            c = mix(pal["glow"], pal["core"], k)
                        elif w.get("worn") and part in ("body", "trim"):
                            # old blued steel: silver where hands and holster rubbed it, no light of its own
                            edge = (yy == 0 or yy == fh - 1) if long_side else (xx == 0 or xx == fw - 1)
                            if edge and min(fw, fh) > 2 and r.random() < 0.75:
                                c = mix(base, (150, 148, 160), 0.6)
                            elif r.random() < 0.06:
                                c = mul(base, 1.25)
                        elif w.get("clean") and part in ("body", "trim"):
                            # smooth enamel: a dark joint round each plate, a light upper edge
                            if fw > 5 and fh > 5 and (xx == 0 or yy == 0 or xx == fw - 1 or yy == fh - 1):
                                c = mul(base, 0.62)
                            elif fw > 5 and fh > 5 and yy == 1:
                                c = mix(base, (255, 255, 255), 0.35)
                            n = n // 2
                        elif w.get("starry") and part == "body":
                            c = mix(base, pal["glow"], 0.22 * yy / fh)          # the sky before dawn
                            if r.random() < 0.022:
                                c = mix(pal["core"], base, float(r.random()) * 0.5)
                        elif part == "body":
                            edge = xx == 0 or yy == 0 or xx == fw - 1 or yy == fh - 1
                            if edge and fw > 3 and fh > 3:
                                c = mix(base, pal["trim"], 0.55)
                            # a thin glowing seam down the middle of long faces
                            mid = (yy == fh // 2) if long_side else (xx == fw // 2)
                            big = (fw > 8 and fh > 4) if long_side else (fh > 8 and fw > 4)
                            if mid and big:
                                c = pal["glow"]
                            elif r.random() < 0.012:
                                c = mix(pal["core"], base, 0.3)       # a speck of starlight
                        elif part == "trim":
                            k = (xx + yy) % 6 < 3
                            c = mul(base, 1.1 if k else 0.9)
                        elif part == "grip":
                            if (xx + 2 * yy) % 5 == 0:
                                c = mul(base, 0.7)
                        c = tuple(max(0, min(255, int(ch + n))) for ch in c)
                        px[X, Y] = c + (255,)
    path = os.path.join(ASSETS, "textures", "gun", "uv", gid + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return bones


def rotate(pts, pivot, rot):
    """Bedrock rotation (degrees, x then y then z) of points about a pivot. Bedrock turns the other way round x and y."""
    if not rot or not any(rot):
        return pts
    ax, ay, az = math.radians(-rot[0]), math.radians(-rot[1]), math.radians(rot[2])
    rx = np.array([[1, 0, 0], [0, math.cos(ax), -math.sin(ax)], [0, math.sin(ax), math.cos(ax)]])
    ry = np.array([[math.cos(ay), 0, math.sin(ay)], [0, 1, 0], [-math.sin(ay), 0, math.cos(ay)]])
    rz = np.array([[math.cos(az), -math.sin(az), 0], [math.sin(az), math.cos(az), 0], [0, 0, 1]])
    p = np.asarray(pivot, dtype=float)
    return (pts - p) @ (rz @ ry @ rx).T + p


def side_view(bones, pal, size, in_mag=False):
    """The gun seen from its side, drawn from the model's boxes: for the slot and HUD pictures."""
    by_name = {b["name"].lower(): b for _, b in bones}
    polys = []
    for chain, b in bones:
        if skipped(chain) or any("mag_extended" in c or "additional" in c for c in chain):
            continue
        for cube in b.get("cubes", []):
            (x, y, z), (sx, sy, sz) = cube["origin"], cube["size"]
            pts = np.array([[x + i * sx, y + j * sy, z + k * sz] for i in (0, 1) for j in (0, 1) for k in (0, 1)], dtype=float)
            pts = rotate(pts, cube.get("pivot", [0, 0, 0]), cube.get("rotation"))
            for name in chain:
                bone = by_name.get(name)
                if bone is not None:
                    pts = rotate(pts, bone.get("pivot", [0, 0, 0]), bone.get("rotation"))
            part = role([c for c in chain if "_and_" not in c] if in_mag else chain)
            polys.append((pts[:, 2], pts[:, 1], part, float(np.max(pts[:, 0]))))
    if not polys:
        return Image.new("RGBA", size, (0, 0, 0, 0))
    z0 = min(float(p[0].min()) for p in polys)
    z1 = max(float(p[0].max()) for p in polys)
    y0 = min(float(p[1].min()) for p in polys)
    y1 = max(float(p[1].max()) for p in polys)
    W, H = size
    pad = 2
    k = min((W - 2 * pad) / (z1 - z0), (H - 2 * pad) / (y1 - y0))
    ox = (W - (z1 - z0) * k) / 2
    oy = (H - (y1 - y0) * k) / 2
    big = Image.new("RGBA", (W * 4, H * 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    for zs, ys, part, depth in sorted(polys, key=lambda p: p[3]):
        # the muzzle points left (TaCZ models point along -z)
        pts = [((ox + (zz - z0) * k) * 4, (H - oy - (yy - y0) * k) * 4) for zz, yy in zip(zs, ys)]
        hull = convex_hull(pts)
        if len(hull) < 3:
            continue
        c = pal["glow"] if part == "core" else pal[part]
        d.polygon(hull, fill=c + (255,), outline=mul(c, 0.6) + (255,))
    img = big.resize(size, Image.LANCZOS)
    # a soft glow round it
    a = img.split()[3].filter(ImageFilter.GaussianBlur(2))
    glow = Image.new("RGBA", size, pal["glow"] + (0,))
    glow.putalpha(a.point(lambda v: int(v * 0.6)))
    return Image.alpha_composite(glow, img)


def convex_hull(pts):
    pts = sorted(set((round(x, 3), round(y, 3)) for x, y in pts))
    if len(pts) < 3:
        return pts

    def cross(o, a, b):
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    lower, upper = [], []
    for p in pts:
        while len(lower) >= 2 and cross(lower[-2], lower[-1], p) <= 0:
            lower.pop()
        lower.append(p)
    for p in reversed(pts):
        while len(upper) >= 2 and cross(upper[-2], upper[-1], p) <= 0:
            upper.pop()
        upper.append(p)
    return lower[:-1] + upper[:-1]


def flash(gid, w):
    S = 128
    pal = w["palette"]
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = img.load()
    arms = {"glimmer_lance": 4, "bubble_burster": 0, "storm_singer": 7}.get(gid, w.get("arms", 5))
    for y in range(S):
        for x in range(S):
            dx, dy = (x - S / 2) / (S / 2), (y - S / 2) / (S / 2)
            rr = math.hypot(dx, dy)
            if rr >= 1:
                continue
            ang = math.atan2(dy, dx)
            if arms == 0:
                ring = math.exp(-((rr - 0.6) ** 2) / 0.01)          # a bubble ring
                v = max(ring, math.exp(-rr * rr / 0.03))
            else:
                star = abs(math.cos(ang * arms / 2)) ** 12
                v = max(math.exp(-rr * rr / 0.04), star * (1 - rr) ** 1.5)
            c = mix(pal["glow"], pal["core"], min(1, v))
            px[x, y] = c + (int(255 * min(1, v)),)
    path = os.path.join(ASSETS, "textures", "flash", "wonder_" + gid + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def textures(pack):
    for gid, w in WONDERS.items():
        if ONLY and gid not in ONLY:
            continue
        bones = paint_uv(gid, w, pack)
        for kind, size in (("slot", (64, 64)), ("hud", (192, 64))):
            p = os.path.join(ASSETS, "textures", "gun", kind, gid + ".png")
            os.makedirs(os.path.dirname(p), exist_ok=True)
            side_view(bones, w["palette"], size, w.get("gun_in_mag")).save(p)
        flash(gid, w)
    print("textures written")


def build():
    global ONLY
    args = sys.argv[1:]
    if "--only" in args:
        i = args.index("--only")
        ONLY = args[i + 1].split(",")
        del args[i:i + 2]
    pack = args[0] if args else os.path.join(ROOT, "run", "tacz", "tacz_default_gun")
    for gid, w in WONDERS.items():
        gun_json(gid, w)
    sounds()
    later_sets()
    if os.path.isdir(pack):
        textures(pack)
    else:
        print("no TaCZ default gun pack at", pack, "- textures left as they are")


if __name__ == "__main__":
    build()
