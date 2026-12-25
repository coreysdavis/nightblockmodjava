"""The fifth set of wonder weapons (0.124.0): Turncoat, Hot Potato, Jackpot, Wormhole, Reaper's Garden, Phantom.
GUNS and the sounds are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math
from make_wonder_parts import Gun
from wonder_set_c import RIFLE, shot
from wonder_set_d import disc

GUNS = {
    "turncoat": dict(
        RIFLE, base="g36k", kind="rifle", state_machine="tacz:g36k_state_machine", reload=({"empty": 2.4, "tactical": 1.8}, {"empty": 2.97, "tactical": 2.33}),
        draw=0.6, put_away=0.6, aim=0.16, sprint=0.15, weight=3.3,
        rpm=600, modes=["auto", "semi"], mag=30, ammo="tacz:556x45",
        bullet=shot(9, 250), inaccuracy=dict(stand=1.6, move=2.0, sneak=1.1, lie=0.9, aim=0.1), recoil=(0.4, 0.15),
        palette=dict(body=(38, 56, 104), trim=(208, 170, 82), grip=(120, 34, 38), core=(214, 206, 186), glow=(90, 150, 255)),
        clean=True, arms=5, plain_mag=True, tracer="#6AA4FF", particle=None, flash_scale=0.7,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag", "laser"],
        tags=["scope", "muzzle", "extended_mag", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "hot_potato": dict(
        RIFLE, base="scar_l", kind="rifle", state_machine="tacz:scar_l_state_machine", reload=({"empty": 1.83, "tactical": 1.13}, {"empty": 2.3, "tactical": 1.9}),
        draw=0.43, put_away=0.43, aim=0.17, sprint=0.16, weight=3.5,
        rpm=520, modes=["auto", "semi"], mag=30, ammo="tacz:556x45",
        bullet=shot(8, 220), inaccuracy=dict(stand=2.0, move=2.4, sneak=1.4, lie=1.0, aim=0.15), recoil=(0.5, 0.2),
        palette=dict(body=(54, 50, 50), trim=(196, 110, 54), grip=(178, 58, 40), core=(168, 118, 66), glow=(255, 138, 42)),
        worn=True, arms=6, plain_mag=True, tracer="#FF9A3A", particle=None, flash_scale=0.8,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag", "laser"],
        tags=["scope", "muzzle", "extended_mag", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "jackpot": dict(
        RIFLE, base="m16a4", kind="rifle", reload=({"empty": 2.17, "tactical": 1.33}, {"empty": 2.65, "tactical": 1.85}),
        draw=0.43, put_away=0.53, aim=0.17, sprint=0.15, weight=3.6,
        rpm=900, modes=["burst"], mag=30, ammo="tacz:556x45",
        data_extra={"burst_data": {"continuous_shoot": False, "count": 3, "bpm": 900, "min_interval": 0.4}},
        bullet=shot(9, 260), inaccuracy=dict(stand=1.4, move=1.8, sneak=0.9, lie=0.7, aim=0.05), recoil=(0.5, 0.15),
        palette=dict(body=(150, 26, 36), trim=(232, 188, 72), grip=(34, 28, 38), core=(246, 238, 220), glow=(255, 208, 64)),
        clean=True, arms=8, plain_mag=True, tracer="#FFD24A", particle=None, flash_scale=0.8,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag", "laser"],
        tags=["scope", "muzzle", "extended_mag", "bayonet_ar", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "wormhole": dict(
        RIFLE, base="qbz_95", kind="rifle", reload=({"empty": 2.22, "tactical": 1.3}, {"empty": 2.9, "tactical": 2.43}),
        draw=0.77, put_away=0.7, aim=0.15, sprint=0.18, weight=3.5,
        rpm=560, modes=["auto", "semi"], mag=30, ammo="tacz:58x42",
        bullet=shot(9, 280), inaccuracy=dict(stand=1.6, move=2.0, sneak=1.1, lie=0.9, aim=0.1), recoil=(0.4, 0.15),
        palette=dict(body=(38, 30, 62), trim=(112, 88, 168), grip=(22, 18, 36), core=(206, 200, 224), glow=(170, 100, 255)),
        clean=True, arms=7, plain_mag=True, tracer="#B07AFF", particle=None, flash_scale=0.6,
        attachments=["muzzle", "extended_mag", "scope", "grip", "laser"], tags=["scope", "muzzle", "extended_mag", "ammo_mod_no_he", "grip", "ar_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "reapers_garden": dict(
        RIFLE, base="type_81", kind="rifle", player_animator="tacz:rifle_default.player_animation", reload=({"empty": 1.67, "tactical": 1.13}, {"empty": 2.33, "tactical": 1.83}),
        draw=0.71, put_away=0.43, aim=0.15, sprint=0.18, weight=3.5,
        rpm=480, modes=["auto", "semi"], mag=30, ammo="tacz:762x39",
        bullet=shot(8, 230), inaccuracy=dict(stand=2.0, move=2.4, sneak=1.4, lie=1.1, aim=0.15), recoil=(0.6, 0.25),
        palette=dict(body=(62, 74, 48), trim=(120, 86, 52), grip=(74, 48, 34), core=(188, 176, 146), glow=(122, 224, 90)),
        worn=True, arms=9, plain_mag=True, tracer="#8AE05A", particle=None, flash_scale=0.6,
        attachments=["muzzle", "extended_mag"], tags=["muzzle", "extended_mag", "ammo_mod_no_he"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "phantom": dict(
        RIFLE, base="hk416d", kind="rifle", state_machine="tacz:hk416d_state_machine", reload=({"empty": 1.86, "tactical": 1.3}, {"empty": 2.3, "tactical": 2.0}),
        draw=0.47, put_away=0.53, aim=0.15, sprint=0.16, weight=3.4,
        rpm=540, modes=["auto", "semi"], mag=30, ammo="tacz:556x45",
        bullet=shot(9, 200), inaccuracy=dict(stand=1.2, move=1.6, sneak=0.8, lie=0.6, aim=0.05), recoil=(0.35, 0.12),
        palette=dict(body=(26, 24, 30), trim=(196, 158, 86), grip=(96, 18, 32), core=(236, 230, 222), glow=(224, 220, 255)),
        clean=True, arms=12, plain_mag=True, tracers=-1, tracer="#E8E4FF", particle=None, flash_scale=0.4,
        attachments=["scope", "stock", "grip", "muzzle", "extended_mag", "laser"],
        tags=["scope_scope", "scope_sight", "muzzle", "extended_mag", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
}


def turncoat():
    """G36K: an officer's coat, blue outside and red within. Epaulettes, buttons, medals, and a flag that changes colour."""
    g = Gun("turncoat", 36)
    g.mat("blue", g.speck((44, 72, 150), 0.1, True))
    g.mat("red", g.speck((170, 40, 44), 0.1, True))
    g.mat("gold", g.speck((230, 188, 88), 0.08))
    g.mat("dark_gold", g.speck((164, 122, 50), 0.12))
    g.mat("white", g.speck((250, 250, 250), 0.05, True))
    g.mat("wood", g.speck((96, 62, 38), 0.14, True))
    g.tinted |= {"flag", "medal"}
    F = "frame"
    # --- the coat over the handguard: skirts turned back, so that the red shows
    g.both(F, "blue", 1.75, 6.6, -14.5, 2.05, 9.6, -4.6)
    g.both(F, "red", 2.05, 6.4, -14.6, 2.2, 7.4, -9.6)
    g.both(F, "red", 2.05, 6.4, -9.2, 2.2, 7.0, -4.5)
    g.both(F, "gold", 2.05, 9.35, -14.6, 2.2, 9.65, -4.5)
    g.both(F, "gold", 2.05, 6.3, -14.75, 2.24, 9.65, -14.45)
    for i in range(5):
        z = -13.4 + i * 1.9
        g.both(F, "gold", 2.05, 8.1, z - 0.3, 2.35, 8.7, z + 0.3)
        g.both(F, "dark_gold", 2.05, 8.32, z + 0.3, 2.14, 8.48, z + 1.6)
    # --- epaulettes with their fringe, on the shoulders of the receiver
    g.both(F, "gold", 1.2, 9.6, -3.9, 2.9, 9.95, 0.4)
    g.both(F, "blue", 1.4, 9.9, -3.4, 2.6, 10.05, -0.1)
    for i in range(8):
        z = -3.8 + i * 0.54
        g.both(F, "dark_gold" if i % 2 else "gold", 2.8, 8.75 - 0.15 * (i % 2), z, 3.05, 9.8, z + 0.36)
    # --- the bar for the medals
    g.box(F, "dark_gold", 1.4, 8.7, 1.0, 1.75, 9.0, 5.8)
    # --- the flagstaff, at the front on the left
    g.box(F, "wood", 2.5, 5.2, -14.9, 2.8, 11.2, -14.6)
    g.box(F, "gold", 2.4, 11.2, -15.0, 2.9, 11.6, -14.5)
    g.box(F, "gold", 2.0, 7.0, -15.0, 2.9, 7.3, -14.5)
    # a length of flag from its staff backwards
    g.box("flag", "white", -0.06, -2.7, 0.0, 0.06, 0.0, 1.3)
    M = "medal"
    g.box(M, "white", 0.0, -0.8, -0.32, 0.12, 0.0, 0.32)
    g.box(M, "white", 0.02, -1.7, -0.4, 0.2, -0.9, 0.4)
    g.box(M, "white", 0.03, -1.52, -0.58, 0.18, -1.08, 0.58)
    for y in (3.0, 5.0):
        g.both("mag", "gold", 1.36, y, -3.7, 1.5, y + 0.3, -0.8)
    g.both("mag", "red", 1.34, 3.5, -3.4, 1.44, 4.8, -1.0)
    # --- in the world: a pole on the back, and the flag in pieces
    P = "pole"
    g.box(P, "wood", -0.3, -6, -0.3, 0.3, 14, 0.3)
    g.box(P, "gold", -0.55, 14, -0.55, 0.55, 15, 0.55)
    g.box(P, "gold", -0.25, 15, -0.25, 0.25, 16, 0.25)
    for name in ("cloth", "cloth_star", "cloth_end"):
        g.box(name, "blue", 0, -5.4, -0.1, 2.2, 0, 0.1)
        g.box(name, "gold", 0, -0.5, -0.14, 2.2, 0, 0.14)
        g.box(name, "gold", 0, -5.4, -0.14, 2.2, -4.9, 0.14)
    for a, b in ((1.05, 0.35), (0.35, 1.05), (0.7, 0.7)):
        g.box("cloth_star", "white", 1.1 - a, -2.7 - b, -0.2, 1.1 + a, -2.7 + b, 0.2)
    g.box("cloth_end", "gold", 2.2, -5.4, -0.12, 2.6, 0, 0.12)
    g.write()


def potato_shape(g, part, mat, r, grow=0.0):
    for a, y0, y1, c in ((0.62, 0.0, 0.3, 0.75), (0.9, 0.25, 0.8, 1.05), (1.0, 0.7, 1.35, 1.2), (0.85, 1.3, 1.75, 1.0), (0.55, 1.7, 1.95, 0.65)):
        g.box(part, mat, -a * r - grow, y0 * r - grow, -c * r - grow, a * r + grow, y1 * r + grow, c * r + grow)


def hot_potato():
    """SCAR-L: a camp oven. A potato turns behind the grate, a kitchen timer runs down, a stovepipe round the barrel."""
    g = Gun("hot_potato", 7)
    g.mat("iron", g.speck((48, 46, 50), 0.2))
    g.mat("edge", g.speck((104, 98, 98), 0.14))
    g.mat("copper", g.speck((200, 112, 60), 0.1))
    g.mat("skin", g.speck((170, 114, 62), 0.2))
    g.mat("skin2", g.speck((134, 84, 44), 0.2))
    g.mat("flesh", g.speck((248, 220, 128), 0.08))
    g.mat("black", g.speck((20, 14, 14), 0.2))
    g.mat("cream", g.speck((246, 236, 212), 0.04))
    g.mat("red", g.speck((206, 48, 40), 0.07))
    g.mat("check", lambda x, y: (206, 48, 40) if (x // 4 + y // 4) % 2 else (246, 236, 224))
    g.mat("fire", g.glow((255, 244, 170), (255, 120, 30)))
    g.mat("crack", g.glow((255, 250, 200), (255, 120, 40)))
    g.tinted |= {"heat"}
    F = "frame"
    # --- the oven on the left: open towards the shooter behind a grate; a potato turns at 3.0, 8.9, -1.6
    g.box(F, "iron", 1.5, 6.9, -4.2, 4.6, 7.3, 0.6)
    g.box(F, "iron", 1.5, 10.7, -4.2, 4.6, 11.05, 0.6)
    g.box(F, "black", 1.5, 7.3, -4.2, 4.6, 10.7, -3.9)
    g.box(F, "iron", 1.5, 7.3, -4.0, 1.8, 10.7, 0.6)
    g.box(F, "iron", 4.35, 7.3, -4.0, 4.6, 10.7, 0.6)
    for y in (6.8, 10.75):
        g.box(F, "copper", 1.4, y, 0.45, 4.7, y + 0.35, 0.75)
    for x in (1.4, 4.4):
        g.box(F, "copper", x, 6.8, 0.45, x + 0.3, 11.1, 0.75)
    for x in (2.3, 3.0, 3.7):
        g.box(F, "edge", x - 0.06, 7.15, 0.5, x + 0.06, 10.75, 0.62)
    for i in range(4):
        g.box("fire", "fire", 1.95 + i * 0.62, 7.3, -3.0 + 0.5 * (i % 2), 2.35 + i * 0.62, 7.8 + 0.3 * (i % 2), -1.0)
    # --- a cloth over the rail, for hot hands
    g.box(F, "check", 1.9, 6.2, 1.2, 2.1, 9.6, 3.4)
    g.box(F, "check", 1.4, 9.5, 1.2, 2.1, 9.7, 3.4)
    # --- the stovepipe
    for z0, z1, r in ((-15.4, -14.6, 1.25), (-14.6, -10.2, 1.0), (-10.2, -9.6, 1.25)):
        disc(g, F, "copper" if r > 1.1 else "iron", 0, 9.35, z0, z1, r)
    # --- the timer: its face, middle 3.3, 7.7, 5.6
    g.box(F, "iron", 1.3, 7.4, 5.0, 2.6, 8.0, 5.4)
    disc(g, F, "red", 3.3, 7.7, 5.0, 5.5, 1.1)
    disc(g, F, "cream", 3.3, 7.7, 5.45, 5.62, 0.88)
    for k in range(8):
        a = k * math.pi / 4
        g.box(F, "black", 3.3 + math.sin(a) * 0.74 - 0.06, 7.7 + math.cos(a) * 0.74 - 0.06, 5.6, 3.3 + math.sin(a) * 0.74 + 0.06, 7.7 + math.cos(a) * 0.74 + 0.06, 5.68)
    g.box("needle", "red", -0.09, -0.25, 0, 0.09, 0.95, 0.1)
    g.box("needle", "black", -0.18, -0.18, 0.05, 0.18, 0.18, 0.18)
    for y in (2.2, 4.2):
        g.both("mag", "copper", 0.85, y, 1.9, 1.05, y + 0.35, 4.4)
    potato_shape(g, "spit", "skin", 0.95)
    # --- in the world
    potato_shape(g, "potato", "skin", 2.6)
    for x, y, z in ((2.3, 2.4, 0.8), (-2.55, 2.0, -1.2), (0.6, 4.7, -0.6), (-0.8, 3.6, 2.75), (1.0, 2.2, -3.25), (-1.7, 3.7, 1.0)):
        g.box("potato", "skin2", x - 0.35, y - 0.35, z - 0.35, x + 0.35, y + 0.35, z + 0.35)
    H = "heat"
    for z in (-1.9, 0.0, 1.9):
        g.box(H, "crack", -2.68, 1.7, z - 0.14, 2.68, 3.6, z + 0.14)
        g.box(H, "crack", -2.3, 3.4, z - 0.14, 2.3, 4.66, z + 0.14)
    g.box(H, "crack", -0.16, 1.8, -3.2, 0.16, 3.5, 3.2)
    g.box(H, "crack", -2.72, 2.5, -2.4, 2.72, 2.76, 2.4)
    g.box("crumb", "skin", -0.6, -0.5, -0.7, 0.6, 0.1, 0.7)
    g.box("crumb", "flesh", -0.55, 0.1, -0.65, 0.55, 0.6, 0.65)
    g.write()


def jackpot():
    """M16A4: a one-armed bandit. Three reels that face the shooter, an arm that goes down, a row of bulbs, a coin tray."""
    g = Gun("jackpot", 777)
    g.mat("red", g.speck((186, 30, 42), 0.06))
    g.mat("chrome", g.speck((206, 210, 222), 0.07))
    g.mat("gold", g.speck((246, 202, 84), 0.07))
    g.mat("dark_gold", g.speck((178, 128, 42), 0.1))
    g.mat("cream", g.speck((252, 246, 230), 0.03))
    g.mat("black", g.speck((24, 20, 28), 0.12))
    g.mat("green", g.speck((52, 150, 70), 0.08))
    g.mat("blue", g.speck((90, 190, 240), 0.06))
    g.mat("white", g.speck((255, 255, 255), 0.02))
    g.tinted |= {"bulb"}
    F = "frame"
    # --- the cabinet: the reels turn about x at y 9.0, z 0.2, their middles at x 2.1, 3.3, 4.5
    g.box(F, "red", 1.3, 7.0, -2.2, 5.3, 7.5, 1.4)
    g.box(F, "red", 1.3, 10.4, -2.2, 5.3, 10.9, 1.4)
    g.box(F, "black", 1.3, 7.4, -2.2, 5.3, 10.5, -1.7)
    for x in (1.3, 2.62, 3.82, 5.05):
        g.box(F, "chrome", x, 7.4, -1.8, x + 0.18, 10.5, 1.45)
    g.box(F, "gold", 1.2, 10.35, 1.35, 5.4, 10.95, 1.6)
    g.box(F, "gold", 1.2, 6.9, 1.35, 5.4, 7.5, 1.6)
    for s in (1.15, 5.2):
        g.box(F, "gold", s, 8.85, 1.4, s + 0.25, 9.15, 1.75)
    # the tray, with what it paid
    g.box(F, "chrome", 1.5, 6.1, 1.3, 5.1, 6.35, 2.9)
    g.box(F, "chrome", 1.5, 6.3, 2.7, 5.1, 6.75, 2.9)
    for i in range(5):
        g.box(F, "gold" if i % 2 else "dark_gold", 1.8 + i * 0.62, 6.35, 1.6 + 0.3 * (i % 3), 2.5 + i * 0.62, 6.5 + 0.05 * (i % 2), 2.3 + 0.12 * (i % 3))
    # --- chrome and gold along the handguard
    g.both(F, "gold", 1.5, 9.3, -13.2, 1.75, 9.7, 0.2)
    for i in range(6):
        g.both(F, "chrome" if i % 2 else "red", 1.5, 8.2, -12.8 + i * 1.9, 1.7, 9.2, -11.4 + i * 1.9)
    # --- a drum of eight faces, one of the pictures on each
    R = "reel"
    for r in (None, 45):
        for a, b in ((1.42, 0.59), (0.59, 1.42)):
            g.box(R, "cream", -0.5, -a, -b, 0.5, a, b, None if r is None else ("x", r, (0, 0, 0)))
    # the pictures lie on the face towards the shooter, at z 1.42
    def pic(name, mat, boxes):
        for x0, y0, x1, y1 in boxes:
            g.box(name, mat, x0, y0, 1.40, x1, y1, 1.5)
    pic("seven", "red", ((-0.32, 0.2, 0.32, 0.42), (-0.32, 0.0, -0.1, 0.25), (-0.18, -0.2, 0.04, 0.05), (-0.04, -0.42, 0.18, -0.12)))
    pic("bell", "dark_gold", ((-0.12, 0.25, 0.12, 0.42), (-0.24, -0.1, 0.24, 0.3), (-0.36, -0.26, 0.36, -0.08), (-0.1, -0.42, 0.1, -0.24)))
    pic("cherry", "red", ((-0.38, -0.38, -0.04, -0.04), (0.06, -0.34, 0.4, 0.0)))
    pic("cherry", "green", ((-0.24, -0.04, -0.16, 0.3), (0.16, 0.0, 0.24, 0.3), (-0.2, 0.26, 0.3, 0.4)))
    pic("gem", "blue", ((-0.36, 0.0, 0.36, 0.26), (-0.22, 0.2, 0.22, 0.38), (-0.22, -0.22, 0.22, 0.02), (-0.09, -0.4, 0.09, -0.2)))
    # --- the arm, about its pivot
    g.box(F, "chrome", 5.2, 8.0, -0.6, 5.7, 9.2, 0.6)
    g.box("arm", "chrome", -0.13, 0, -0.13, 0.13, 2.4, 0.13)
    g.box("arm", "red", -0.42, 2.2, -0.42, 0.42, 3.0, 0.42)
    g.box("bulb", "white", -0.16, -0.16, 0, 0.16, 0.16, 0.26)
    for y in (1.8, 3.6):
        g.both("mag", "gold", 0.8, y, 1.9, 1.0, y + 0.3, 4.4)
    disc(g, "coin", "gold", 0, 0, -0.14, 0.14, 1.0)
    disc(g, "coin", "dark_gold", 0, 0, -0.18, 0.18, 0.55)
    g.write()


def wormhole():
    """QBZ-95: a small hole kept in a claw on the left, stones that circle into it, five crystals that fill."""
    g = Gun("wormhole", 95)
    g.mat("shell", g.speck((66, 54, 104), 0.12))
    g.mat("pale", g.speck((206, 200, 226), 0.06))
    g.mat("dark", g.speck((24, 18, 40), 0.16))
    g.mat("void", g.speck((4, 0, 10), 0.02))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.mat("stone", g.speck((130, 118, 150), 0.18))
    g.tinted |= {"crystal"}
    F = "frame"
    # --- the claw; the hole's middle is 3.9, 9.6, -3.4
    g.box(F, "dark", 1.5, 9.0, -4.6, 2.2, 10.2, -2.2)
    g.box(F, "pale", 1.6, 9.3, -4.4, 2.5, 9.9, -2.4)
    for s in (-1, 1):
        y = 9.6 + s * 1.5
        g.box(F, "shell", 1.7, min(9.6 + s * 0.4, y), -4.2, 2.3, max(9.6 + s * 0.4, y), -3.4)
        g.box(F, "pale", 2.0, y - 0.25, -4.1, 3.2, y + 0.25, -3.5, ("z", 22.5 * s, (2.0, y, -3.8)))
        g.box(F, "pale", 3.1, 9.6 + s * 1.9 - 0.18, -4.0, 4.4, 9.6 + s * 1.9 + 0.18, -3.6)
        g.box(F, "shell", 4.3, 9.6 + s * 1.65 - 0.3, -3.95, 4.7, 9.6 + s * 1.65 + 0.3, -3.65)
    # the hole faces the shooter
    disc(g, "hole", "void", 0, 0, -0.06, 0.06, 1.15)
    # --- plates that float off the body, further and further towards the front
    for i, (z, d) in enumerate(((-1.2, 0.0), (1.4, 0.0), (4.2, 0.0))):
        g.both(F, "shell", 1.6, 8.6, z, 1.85, 10.9, z + 2.2)
        g.both(F, "pale", 1.8, 8.9, z + 0.2, 1.92, 9.1, z + 2.0)
    g.box("shard", "shell", -0.15, -0.9, -0.7, 0.15, 0.9, 0.7)
    g.box("shard", "pale", 0.12, -0.7, -0.5, 0.2, -0.5, 0.5)
    g.box("stone", "stone", -0.22, -0.18, -0.2, 0.22, 0.18, 0.2)
    g.box("crystal", "white", 0, -0.55, -0.2, 0.3, 0.55, 0.2)
    g.box("crystal", "white", 0.05, -0.75, -0.1, 0.25, 0.75, 0.1)
    for y in (2.6, 4.6):
        g.both("mag", "pale", 0.8, y, 8.6, 1.0, y + 0.3, 11.2)
    g.write()


def reapers_garden():
    """Type 81: a gun left in a graveyard. Vines, a skull for a pot with a small hungry flower in it, six buds, a scythe."""
    g = Gun("reapers_garden", 81)
    g.mat("vine", g.speck((62, 104, 44), 0.16, True))
    g.mat("leaf", g.speck((96, 158, 58), 0.14, True))
    g.mat("bone", g.speck((224, 212, 180), 0.08))
    g.mat("socket", g.speck((26, 18, 18), 0.1))
    g.mat("earth", g.speck((72, 48, 34), 0.24))
    g.mat("petal", g.speck((206, 62, 160), 0.1, True))
    g.mat("petal2", g.speck((142, 34, 116), 0.12, True))
    g.mat("mouth", g.speck((120, 16, 44), 0.12))
    g.mat("tooth", g.speck((250, 246, 222), 0.04))
    g.mat("steel", g.speck((176, 184, 190), 0.1, True))
    g.mat("yellow", g.speck((248, 212, 84), 0.08))
    F = "frame"
    # --- the skull on the left, a pot: open above; the flower stands at 3.0, 9.0, -1.2
    g.box(F, "bone", 1.8, 6.9, -2.6, 4.2, 9.0, 0.2)
    g.box(F, "bone", 2.1, 6.0, -1.2, 3.9, 6.9, 0.3)
    g.box(F, "earth", 2.0, 8.9, -2.4, 4.0, 9.12, 0.0)
    for x in (2.05, 3.2):
        g.box(F, "socket", x, 7.6, 0.15, x + 0.75, 8.35, 0.28)
    g.box(F, "socket", 2.86, 7.05, 0.15, 3.14, 7.4, 0.28)
    for i in range(4):
        g.box(F, "socket", 2.3 + i * 0.4, 6.1, 0.25, 2.38 + i * 0.4, 6.7, 0.36)
    # --- vines that wind along the barrel and the body
    for i in range(12):
        z, a = -15.2 + i * 1.9, i * 0.9
        y = 8.9 + 1.2 * math.sin(a)
        g.box(F, "vine", 1.0 if z < -1 else 1.65, y - 0.2, z, 1.4 if z < -1 else 2.0, y + 0.2, z + 2.0)
        g.box(F, "leaf", 1.3 if z < -1 else 1.9, y - 0.05, z + 0.5, 2.3 if z < -1 else 2.7, y + 0.08, z + 1.2, ("z", 22.5, (1.4, y, z)))
        g.box(F, "vine", -1.4 if z < -1 else -2.0, y - 0.2, z, -1.0 if z < -1 else -1.65, y + 0.2, z + 2.0)
    # --- the scythe under the barrel, drawn 12 further forward
    S = "scythe"
    g.box(S, "bone", -0.25, 7.2, -10.5, 0.25, 7.8, 2.0)
    g.box(S, "steel", -0.12, 4.9, -10.6, 0.12, 7.4, -9.2)
    g.box(S, "steel", -0.11, 4.0, -10.0, 0.11, 5.6, -8.0, ("x", 22.5, (0, 5.0, -9.4)))
    g.box(S, "steel", -0.1, 3.2, -8.4, 0.1, 4.4, -5.4, ("x", 22.5, (0, 4.0, -8.0)))
    # --- a bud, and what comes out of it
    g.box("bud", "vine", -0.1, -0.6, -0.1, 0.1, 0.0, 0.1)
    g.box("bud", "leaf", -0.24, -0.05, -0.24, 0.24, 0.35, 0.24)
    g.box("bloom", "petal", -0.62, 0.3, -0.2, 0.62, 0.42, 0.2)
    g.box("bloom", "petal", -0.2, 0.3, -0.62, 0.2, 0.42, 0.62)
    g.box("bloom", "yellow", -0.16, 0.3, -0.16, 0.16, 0.6, 0.16)
    for y in (1.0, 3.2, 5.2):
        g.both("mag", "vine", 1.0, y, -1.8 + 0.4 * y, 1.2, y + 0.3, 0.8 + 0.4 * y)
    # --- the plant in the world, also used small on the gun
    for a, h in ((4.6, 0.7), (3.4, 1.3), (2.0, 1.8)):
        g.box("mound", "earth", -a, 0, -a * 0.75, a, h, a * 0.75)
        g.box("mound", "earth", -a * 0.7, 0, -a, a * 0.7, h, a)
    L = "leaf"
    g.box(L, "leaf", -1.1, 1.0, -5.0, 1.1, 1.25, -1.2, ("x", 22.5, (0, 1.0, -1.2)))
    g.box(L, "vine", -0.15, 1.2, -5.2, 0.15, 1.38, -1.0, ("x", 22.5, (0, 1.0, -1.2)))
    g.box(L, "leaf", -0.7, 2.55, -7.6, 0.7, 2.8, -4.6)
    T = "stem"
    g.box(T, "vine", -0.55, 0, -0.55, 0.55, 4.4, 0.55)
    g.box(T, "leaf", 0.5, 1.6, -0.08, 1.2, 2.1, 0.08)
    g.box(T, "tooth", -0.95, 2.8, -0.12, -0.5, 3.1, 0.12)
    J = "jaw"
    g.box(J, "petal2", -2.2, 0.0, -4.6, 2.2, 1.5, 0.6)
    g.box(J, "petal", -1.7, 1.4, -4.0, 1.7, 2.1, 0.3)
    g.box(J, "petal2", -1.5, 0.05, -5.6, 1.5, 1.1, -4.5)
    g.box(J, "mouth", -1.9, -0.06, -4.5, 1.9, 0.06, 0.4)
    for i in range(4):
        g.box(J, "tooth", -1.35 + i * 0.8, -0.9, -5.5, -1.0 + i * 0.8, 0.1, -5.2)
    for i in range(3):
        g.both(J, "tooth", 1.8, -0.7, -4.2 + i * 1.3, 2.1, 0.1, -3.9 + i * 1.3)
    Q = "petal"
    g.box(Q, "petal", -1.2, 1.6, 0.4, 1.2, 4.6, 0.7, ("x", 22.5, (0, 1.6, 0.5)))
    g.box(Q, "petal2", -0.75, 4.2, 1.5, 0.75, 5.8, 1.75, ("x", 22.5, (0, 4.2, 1.6)))
    g.write()


def phantom():
    """HK416D: a night at the opera. A white half mask that looks at you, organ pipes along the barrel, a torn cloak."""
    g = Gun("phantom", 416)
    g.mat("white", g.speck((246, 242, 236), 0.03))
    g.mat("shade", g.speck((190, 184, 190), 0.05))
    g.mat("black", g.speck((16, 14, 20), 0.14, True))
    g.mat("red", g.speck((150, 20, 44), 0.12, True))
    g.mat("gold", g.speck((220, 178, 92), 0.08))
    g.mat("brass", g.speck((168, 126, 62), 0.12, True))
    g.mat("eye", g.speck((14, 6, 12), 0.1))
    g.mat("ember", g.glow((255, 210, 210), (240, 40, 70)))
    F = "frame"
    # --- organ pipes on both sides, each a little longer than the last
    for i in range(6):
        y, n = 7.9 + i * 0.58, -10.6 + i * 1.05
        g.both(F, "gold" if i % 2 else "brass", 1.6, y, n, 2.1, y + 0.46, -0.4)
        g.both(F, "eye", 1.95, y + 0.1, n + 0.5, 2.16, y + 0.36, n + 1.1)
    for z in (-5.0, -1.2):
        g.both(F, "gold", 1.55, 7.6, z, 2.25, 11.35, z + 0.4)
    # --- a clasp for the cloak, at 1.6, 10.6, 0.4
    disc(g, F, "gold", 1.9, 10.2, 0.0, 0.5, 0.75)
    g.box(F, "red", 1.65, 9.95, 0.45, 2.15, 10.45, 0.6)
    # the bracket of the mask
    g.box(F, "gold", 1.8, 8.8, -1.4, 3.9, 9.1, -1.1)
    for name, mat in (("cloak", "black"), ("lining", "red")):
        g.box(name, mat, 0, -1.6, 0, 0.1, 0, 1.4)
    g.box("tatter", "black", 0, -1.3, 0, 0.1, -0.7, 1.6)
    g.box("tatter", "black", 0, -0.5, 0, 0.1, 0, 1.2)
    # --- the mask: it looks towards +z, its middle at the origin; half of it is missing
    M = "mask"
    g.box(M, "white", -1.7, 0.9, -0.3, 1.7, 2.6, 0.2)
    g.box(M, "white", -1.3, 2.5, -0.4, 1.3, 3.1, 0.1)
    g.box(M, "white", -1.9, -0.2, -0.5, 1.9, 1.0, -0.1)
    g.box(M, "white", -0.35, -0.9, -0.1, 0.35, 1.2, 0.6)
    g.box(M, "white", 0.3, -2.2, -0.4, 1.7, -0.1, 0.1)
    g.box(M, "shade", 0.5, -2.8, -0.45, 1.3, -2.1, -0.05)
    g.box(M, "white", -1.6, -0.9, -0.4, -0.3, -0.1, 0.05)
    for s in (-1, 1):
        g.box(M, "eye", s * 0.95 - 0.5, 0.1, -0.05, s * 0.95 + 0.5, 0.75, 0.22)
        g.box(M, "shade", s * 0.95 - 0.6, 0.75, 0.1, s * 0.95 + 0.6, 0.98, 0.32)
    for s in (-1, 1):
        g.box("eyes", "ember", s * 0.95 - 0.2, 0.25, 0.2, s * 0.95 + 0.2, 0.6, 0.27)
    for y in (1.8, 3.6):
        g.both("mag", "gold", 0.9, y, 0.2, 1.04, y + 0.25, 2.8)
    g.both("mag", "red", 0.88, 2.2, 0.4, 0.98, 3.5, 2.6)
    g.write()


PARTS = [turncoat, hot_potato, jackpot, wormhole, reapers_garden, phantom]

ROUGH = {
    "turncoat_shoot": (120, 700, 0.18, 0.8), "hot_potato_shoot": (90, 420, 0.2, 0.9), "jackpot_shoot": (150, 1100, 0.14, 0.6),
    "wormhole_shoot": (70, 340, 0.24, 0.35), "reapers_garden_shoot": (75, 300, 0.22, 1.1), "phantom_shoot": (200, 460, 0.4, 0.5),
    **{g + "_draw": (120, 420, 0.4, 0.4) for g in GUNS},
}
WORLD = {
    "wonder_turn": ((330, 990, 0.7, 0.3), "A monster changes sides"), "wonder_sabre": ((900, 2600, 0.16, 0.9), "A sabre cuts"), "wonder_dismiss": ((420, 140, 0.6, 0.5), "A turncoat falls"),
    "wonder_potato": ((240, 520, 0.2, 0.9), "A hot potato"), "wonder_toss": ((380, 760, 0.16, 0.3), "The potato is passed on"), "wonder_mash": ((46, 240, 0.7, 1.4), "A hot potato bursts"),
    "wonder_win": ((880, 1320, 0.4, 0.05), "A win"), "wonder_bust": ((300, 150, 0.4, 0.3), "Nothing won"), "wonder_jackpot": ((880, 1760, 1.2, 0.1), "Jackpot"), "wonder_coins": ((2200, 3600, 0.2, 0.4), "Coins fall"),
    "wonder_hole": ((60, 340, 0.8, 0.5), "A hole opens"), "wonder_through": ((420, 110, 0.16, 0.6), "A shot comes out of a hole"),
    "wonder_sprout": ((130, 420, 0.4, 0.9), "Something grows"), "wonder_snap": ((130, 700, 0.14, 1.0), "A plant bites"), "wonder_gulp": ((200, 90, 0.3, 0.5), "A plant swallows"),
    "wonder_haunt": ((520, 300, 0.5, 0.25), "A phantom strikes"),
}
TEXT = {
    "turncoat": ("Turncoat", "wear a monster down and it changes sides: it fights for you, then falls."),
    "hot_potato": ("Hot Potato", "a hit leaves a hot potato; it goes on to whoever they bump into, hotter each time, and bursts."),
    "jackpot": ("Jackpot", "every burst that hits adds more shots to the next, up to the jackpot; one that misses starts again."),
    "wormhole": ("Wormhole", "every few shots a hole opens beside a monster, behind a wall or not, and your shots come out of it."),
    "reapers_garden": ("Reaper's Garden", "where your bullets land, hungry plants grow; what dies beside them makes them bigger."),
    "phantom": ("Phantom", "its shots go through walls and hit harder for it; you see the monsters behind them."),
}
