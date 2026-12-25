"""The sixth set of wonder weapons: Glassmaker, Debt Collector, Marionette, Sentry Box, Block Party, Stasis.
GUNS and the sounds are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math
from make_wonder_parts import Gun
from wonder_set_c import RIFLE, shot
from wonder_set_d import disc

LONG = dict(hotbar=([-4, 26, 3], [-90, -5, -90]))
FULL = ["scope", "stock", "grip", "muzzle", "extended_mag", "laser"]

GUNS = {
    "glassmaker": dict(
        RIFLE, base="hk_g3", kind="rifle", reload=({"empty": 2.7, "tactical": 1.55}, {"empty": 3.15, "tactical": 2.05}),
        draw=0.65, put_away=0.5, aim=0.2, sprint=0.2, weight=4.0,
        rpm=330, modes=["semi", "auto"], mag=20, ammo="tacz:308",
        bullet=shot(10, 270), inaccuracy=dict(stand=2.0, move=2.6, sneak=1.2, lie=0.9, aim=0.05), recoil=(0.8, 0.25),
        palette=dict(body=(42, 46, 58), trim=(150, 210, 220), grip=(34, 38, 50), core=(236, 250, 252), glow=(130, 240, 255)),
        clean=True, arms=5, plain_mag=True, tracer="#9AF4FF", particle=None, flash_scale=0.7, attachments=FULL,
        tags=["scope", "muzzle", "extended_mag", "stock", "oem_stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "debt_collector": dict(
        RIFLE, base="mk14", kind="rifle", reload=({"empty": 1.97, "tactical": 1.53}, {"empty": 2.4, "tactical": 2.07}),
        draw=0.47, put_away=0.5, aim=0.2, sprint=0.2, weight=4.4,
        rpm=300, modes=["semi"], mag=10, ammo="tacz:308",
        bullet=shot(4, 310), inaccuracy=dict(stand=2.0, move=2.6, sneak=1.1, lie=0.8, aim=0.03), recoil=(0.9, 0.25),
        palette=dict(body=(28, 62, 48), trim=(196, 160, 84), grip=(70, 40, 28), core=(238, 228, 200), glow=(120, 230, 150)),
        worn=True, arms=6, plain_mag=True, tracer="#7AE8A0", particle=None, flash_scale=0.6, attachments=FULL,
        tags=["scope", "muzzle", "extended_mag", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "marionette": dict(
        LONG, base="m700", kind="sniper", bolt="manual_action", state_machine="tacz:manual_action_state_machine",
        reload=({"empty": 2.85, "tactical": 1.6}, {"empty": 3.45, "tactical": 2.25}),
        draw=0.35, put_away=0.4, aim=0.17, sprint=0.2, weight=5.0,
        rpm=180, modes=["semi"], mag=5, ammo="tacz:30_06", data_extra={"bolt_action_time": 0.9},
        disp_extra={"state_machine_param": {"bolt_shell_ejecting_time": 0.4}, "iron_zoom": 1.5, "zoom_model_fov": 35},
        bullet=shot(30, 380, life=1.0, pierce=2), inaccuracy=dict(stand=2.4, move=3.0, sneak=1.2, lie=0.8, aim=0.03), recoil=(2.4, 0.4),
        palette=dict(body=(122, 74, 42), trim=(212, 168, 84), grip=(132, 28, 36), core=(240, 222, 186), glow=(255, 214, 140)),
        worn=True, arms=7, plain_mag=True, tracer="#FFE6B0", particle=None, flash_scale=1.0,
        attachments=["extended_mag", "scope", "muzzle"], tags=["scope", "sniper_extended_mag", "muzzle", "ammo_mod_no_he", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "sentry_box": dict(
        RIFLE, base="rpk", kind="mg", reload=({"empty": 2.95, "tactical": 1.95}, {"empty": 3.69, "tactical": 2.77}),
        draw=0.67, put_away=0.6, aim=0.17, sprint=0.23, weight=4.5,
        rpm=600, modes=["auto", "semi"], mag=40, ammo="tacz:762x39",
        bullet=shot(9, 270), inaccuracy=dict(stand=2.4, move=3.0, sneak=1.8, lie=1.2, aim=0.12), recoil=(0.5, 0.22),
        palette=dict(body=(176, 34, 40), trim=(232, 194, 96), grip=(28, 34, 74), core=(248, 244, 236), glow=(255, 220, 130)),
        clean=True, arms=8, plain_mag=True, tracer="#FFD27A", particle=None, flash_scale=0.8,
        attachments=["scope", "stock", "muzzle", "extended_mag"], tags=["scope", "muzzle", "extended_mag", "oem_stock", "stock", "okp_scope", "ammo_mod_no_he"],
        own_sounds=("reload_empty", "reload_tactical", "draw")),
    "block_party": dict(
        RIFLE, base="m320", kind="rpg", bolt="open_bolt", player_animator="tacz:rifle_default.player_animation", reload=({"empty": 1.78, "tactical": 1.78}, {"empty": 2.6, "tactical": 2.6}),
        draw=0.9, put_away=0.9, aim=0.1, sprint=0.15, weight=3.2,
        rpm=150, modes=["semi"], mag=1, ammo="tacz:40mm",
        bullet=shot(10, 60, life=3.0), inaccuracy=dict(stand=0.6, move=1.0, sneak=0.4, lie=0.3, aim=0.1), recoil=(3.0, 0.5),
        palette=dict(body=(70, 60, 150), trim=(255, 208, 70), grip=(230, 70, 110), core=(250, 250, 250), glow=(255, 120, 230)),
        clean=True, arms=10, tracers=-1, tracer="#FF8AE0", particle=None, flash_scale=1.2, attachments=[], tags=[], own_sounds=("reload_empty", "draw")),
    "stasis": dict(
        LONG, base="ai_awp", kind="sniper", bolt="manual_action", reload=({"empty": 2.85, "tactical": 2.05}, {"empty": 3.25, "tactical": 2.25}),
        draw=0.35, put_away=0.75, aim=0.25, sprint=0.2, weight=5.6,
        rpm=171, modes=["semi"], mag=5, ammo="tacz:338", data_extra={"bolt_action_time": 0.9}, disp_extra={"iron_zoom": 1.5, "zoom_model_fov": 60},
        bullet=shot(46, 575, pierce=3), inaccuracy=dict(stand=3.0, move=3.6, sneak=1.6, lie=1.0, aim=0.02), recoil=(3.2, 0.5),
        palette=dict(body=(206, 222, 228), trim=(60, 84, 98), grip=(40, 54, 66), core=(240, 252, 255), glow=(80, 230, 220)),
        clean=True, arms=11, plain_mag=True, tracer="#7AF0E8", particle=None, flash_scale=1.0,
        attachments=["extended_mag", "scope", "muzzle"], tags=["scope", "sniper_extended_mag", "muzzle_silencer", "ammo_mod_no_he", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
}


def glassmaker():
    """G3: a church window. Leaded panes along the barrel, and on the left a rose that lights a quarter for each coat of glass."""
    g = Gun("glassmaker", 3)
    g.mat("lead", g.speck((52, 54, 62), 0.16))
    g.mat("lead2", g.speck((96, 100, 112), 0.12))
    g.mat("ruby", g.speck((206, 38, 60), 0.16, True))
    g.mat("cobalt", g.speck((44, 92, 214), 0.16, True))
    g.mat("emerald", g.speck((36, 168, 104), 0.16, True))
    g.mat("amber", g.speck((244, 172, 52), 0.14, True))
    g.mat("sky", g.speck((150, 226, 240), 0.1, True))
    g.mat("white", g.speck((255, 255, 255), 0.05, True))
    g.mat("clear", g.speck((196, 240, 250), 0.12, True), 150)
    g.mat("edge", g.speck((255, 255, 255), 0.03), 225)
    g.tinted |= {"petal", "splinter"}
    F = "frame"
    # --- the window along the handguard: panes between strips of lead
    panes = ("ruby", "sky", "cobalt", "amber", "emerald", "sky", "ruby")
    for i, m in enumerate(panes):
        z = -8.4 + i * 1.9
        g.both(F, m, 1.2, 9.9, z, 1.42, 11.1, z + 1.7)
        g.both(F, panes[(i + 3) % 7], 1.2, 8.6, z, 1.42, 9.7, z + 1.7)
        g.both(F, "lead", 1.15, 8.4, z + 1.7, 1.55, 11.25, z + 1.92)
    g.both(F, "lead", 1.15, 9.68, -8.5, 1.52, 9.92, 4.9)
    g.both(F, "lead", 1.15, 8.35, -8.6, 1.55, 8.6, 4.9)
    g.both(F, "lead", 1.15, 11.05, -8.6, 1.55, 11.28, 4.9)
    # --- the rose, its middle at 3.5, 9.7, 5.0; it faces the shooter
    g.box(F, "lead", 1.3, 9.4, 4.7, 2.2, 10.0, 5.1)
    for k in range(8):              # a ring of eight sides
        a = k * math.pi / 4
        x, y = 3.5 + 1.62 * math.cos(a), 9.7 + 1.62 * math.sin(a)
        w, h = (0.72, 0.16) if k % 4 in (2, 3) or k % 4 == 1 else (0.16, 0.72)
        rot = None if k % 2 == 0 else ("z", -45 if k % 4 == 1 else 45, (x, y, 5.0))
        g.box(F, "lead2", x - w, y - h, 4.75, x + w, y + h, 5.3, rot)
    for k, m in enumerate(("ruby", "cobalt", "emerald", "amber")):
        a = math.pi / 4 + k * math.pi / 2
        x, y = 3.5 + 1.02 * math.cos(a), 9.7 + 1.02 * math.sin(a)
        g.box(F, m, x - 0.46, y - 0.46, 4.9, x + 0.46, y + 0.46, 5.1, ("z", 45, (x, y, 5.0)))
    P = "petal"
    g.box(P, "white", -0.36, 0.42, -0.1, 0.36, 1.25, 0.14)
    g.box(P, "white", -0.2, 1.2, -0.08, 0.2, 1.45, 0.12)
    # --- drops of glass at the muzzle
    for i in range(6):
        a = i * math.pi / 3
        g.box(F, "sky" if i % 2 else "clear", 0.6 * math.cos(a) - 0.16, 9.85 + 0.6 * math.sin(a) - 0.16, -13.6 - 0.5 * (i % 3), 0.6 * math.cos(a) + 0.16, 9.85 + 0.6 * math.sin(a) + 0.16, -11.2)
    for y in (3.0, 5.0):
        g.both("mag", "ruby" if y < 4 else "cobalt", 0.62, y, 7.4, 0.8, y + 1.5, 10.0)
        g.both("mag", "lead", 0.62, y + 1.5, 7.2, 0.84, y + 1.75, 10.2)
    # --- in the world: a splinter that points up from the origin, and the core
    S = "splinter"
    g.box(S, "clear", -0.9, 0, -0.35, 0.9, 3.4, 0.35)
    g.box(S, "clear", -0.55, 3.4, -0.28, 0.55, 5.4, 0.28)
    g.box(S, "edge", -0.22, 5.4, -0.2, 0.22, 6.8, 0.2)
    g.box(S, "edge", 0.75, 0.3, -0.4, 0.95, 3.2, 0.4)
    C = "core"
    for w, h in ((1.0, 2.6), (1.7, 1.7), (2.3, 0.8)):
        g.box(C, "edge", -w, -h, -w, w, h, w, ("y", 45, (0, 0, 0)))
    for m, s in (("ruby", 1), ("cobalt", -1)):
        g.box(C, m, -0.4, min(0, s * 3.2), -0.4, 0.4, max(0, s * 3.2), 0.4)
    g.write()


def debt_collector():
    """Mk 14: a counting house. An abacus that keeps the account, a tape that grows with it, and a stamp that comes down."""
    g = Gun("debt_collector", 14)
    g.mat("green", g.speck((34, 84, 62), 0.12, True))
    g.mat("brass", g.speck((206, 162, 78), 0.1))
    g.mat("dark", g.speck((92, 66, 34), 0.14))
    g.mat("wood", g.speck((108, 58, 36), 0.14, True))
    g.mat("paper", g.speck((244, 236, 212), 0.04))
    g.mat("ink", lambda x, y: (58, 52, 60) if y % 6 in (2, 3) and (x * 7 + y * 3) % 23 > 5 and 3 < x < 28 else (244, 236, 212))
    g.mat("red", g.speck((196, 34, 40), 0.06))
    g.mat("bead", g.speck((255, 255, 255), 0.06))
    g.mat("black", g.speck((26, 24, 26), 0.14))
    g.tinted |= {"bead"}
    F = "frame"
    # --- ledgers strapped along the handguard: green covers, pages between
    g.both(F, "green", 1.25, 5.3, -11.6, 1.6, 8.1, -5.0)
    g.both(F, "paper", 1.3, 5.5, -11.4, 1.52, 5.7, -4.86)
    for z in (-11.7, -5.3):
        g.both(F, "brass", 1.22, 5.2, z, 1.7, 5.9, z + 0.7)
        g.both(F, "brass", 1.22, 7.5, z, 1.7, 8.2, z + 0.7)
    g.both(F, "brass", 1.55, 6.4, -9.2, 1.7, 7.1, -7.4)
    # --- the abacus: rods at y 5.9, 6.9, 7.9 from x 2.0 to 5.0, facing the shooter at z 0
    g.box(F, "wood", 1.7, 5.0, -0.3, 2.0, 8.8, 0.3)
    g.box(F, "wood", 5.0, 5.0, -0.3, 5.3, 8.8, 0.3)
    g.box(F, "wood", 1.6, 4.9, -0.35, 5.4, 5.2, 0.35)
    g.box(F, "wood", 1.6, 8.5, -0.35, 5.4, 8.8, 0.35)
    for x in (1.55, 4.95):
        for y in (4.85, 8.45):
            g.box(F, "brass", x, y, -0.42, x + 0.5, y + 0.4, 0.42)
    for y in (5.9, 6.9, 7.9):
        g.box(F, "brass", 2.0, y - 0.05, -0.05, 5.0, y + 0.05, 0.05)
    g.box(F, "dark", 0.9, 6.3, -0.3, 1.7, 6.9, 0.3)
    g.box("bead", "bead", -0.17, -0.34, -0.34, 0.17, 0.34, 0.34)
    g.box("bead", "bead", -0.09, -0.42, -0.42, 0.09, 0.42, 0.42)
    # --- the till that prints, on the left further back: the tape leaves it at 1.9, 5.9, 4.0
    g.box(F, "black", 1.0, 3.8, 2.6, 2.7, 5.7, 5.2)
    g.box(F, "brass", 0.95, 5.6, 2.5, 2.8, 5.85, 5.3)
    for i in range(3):
        for j in range(3):
            g.box(F, "paper" if (i + j) % 2 else "red", 1.15 + i * 0.5, 4.15 + j * 0.48, 5.18, 1.5 + i * 0.5, 4.45 + j * 0.48, 5.32)
    g.box("tape", "ink", -0.5, 0, -0.03, 0.5, 1.02, 0.03)
    # --- the stamp, about its foot
    g.box("stamp", "red", -0.5, 0, -0.35, 0.5, 0.25, 0.35)
    g.box("stamp", "brass", -0.42, 0.25, -0.28, 0.42, 0.5, 0.28)
    g.box("stamp", "wood", -0.16, 0.5, -0.16, 0.16, 1.4, 0.16)
    g.box("stamp", "wood", -0.32, 1.3, -0.32, 0.32, 1.85, 0.32)
    for y in (3.0, 5.0):
        g.both("mag", "brass", 0.62, y, 2.3, 0.8, y + 0.3, 5.7)
    # --- in the world: a bill, and scraps of one
    g.box("bill", "ink", -3.4, -4.6, -0.1, 3.4, 4.2, 0.1)
    g.box("bill", "red", -3.4, 4.2, -0.14, 3.4, 5.2, 0.14)
    g.box("scrap", "ink", -0.9, -0.05, -1.1, 0.9, 0.05, 1.1)
    g.write()


def marionette():
    """M700: a puppet theatre. A small stage on the left where a wooden puppet dances on its strings, a lamp for each one outside."""
    g = Gun("marionette", 700)
    g.mat("wood", g.speck((186, 128, 74), 0.1, True))
    g.mat("dark", g.speck((92, 54, 32), 0.14, True))
    g.mat("gold", g.speck((232, 188, 88), 0.08))
    g.mat("curtain", lambda x, y: tuple(int(c * (0.72 + 0.28 * math.cos(x * math.pi / 4))) for c in (190, 26, 42)))
    g.mat("scene", lambda x, y: (40, 46, 96) if y < 20 or (x + y) % 9 else (64, 72, 130))
    g.mat("cream", g.speck((246, 226, 190), 0.05))
    g.mat("blue", g.speck((62, 98, 190), 0.08))
    g.mat("red", g.speck((206, 48, 48), 0.07))
    g.mat("black", g.speck((26, 18, 18), 0.1))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"lamp"}
    F = "frame"
    # --- gilt mouldings along the stock
    g.both(F, "gold", 1.0, 6.9, -13.0, 1.2, 7.15, -1.5)
    g.both(F, "gold", 1.0, 5.6, -13.0, 1.2, 5.85, -1.5)
    for i in range(5):
        g.both(F, "curtain", 0.98, 5.8, -12.8 + i * 2.3, 1.14, 6.95, -11.0 + i * 2.3)
    # --- the stage: it opens towards the shooter; the boards at y 4.9, the back at z -1.4; its middle is x 3.6
    g.box(F, "dark", 1.0, 5.5, -1.0, 2.0, 6.3, 0.0)
    g.box(F, "scene", 1.8, 4.9, -1.5, 5.4, 9.0, -1.3)
    g.box(F, "wood", 1.6, 4.5, -1.5, 5.6, 4.9, 1.0)
    g.box(F, "gold", 1.5, 4.4, 0.9, 5.7, 5.0, 1.15)
    for x in (1.55, 5.2):
        g.box(F, "gold", x, 4.9, 0.6, x + 0.45, 9.0, 1.0)
    g.box(F, "gold", 1.4, 8.8, 0.5, 5.8, 9.3, 1.15)
    g.box(F, "gold", 3.1, 9.2, 0.6, 4.1, 9.7, 1.05)
    g.box(F, "curtain", 1.95, 8.2, 0.35, 5.25, 8.85, 0.7)
    for x0, x1 in ((1.95, 2.45), (4.75, 5.25)):
        g.box(F, "curtain", x0, 4.95, 0.3, x1, 8.4, 0.75)
    g.box("lamp", "white", -0.2, -0.2, 0, 0.2, 0.2, 0.25)
    # --- the puppet, 16 high about its neck (0,0,0): it hangs, so everything goes down from there
    g.box("body", "red", -1.7, -5.4, -1.0, 1.7, 0, 1.0)
    g.box("body", "gold", -1.8, -3.4, -1.1, 1.8, -2.8, 1.1)
    g.box("body", "blue", -1.9, -6.6, -1.2, 1.9, -5.2, 1.2)
    H = "head"
    g.box(H, "cream", -1.9, 0.2, -1.8, 1.9, 4.0, 1.8)
    g.box(H, "red", -2.0, 3.6, -1.9, 2.0, 4.6, 1.9)
    g.box(H, "red", -0.9, 4.6, -0.9, 0.9, 6.2, 0.9)
    g.box(H, "black", -1.2, 2.0, 1.75, -0.5, 2.8, 1.9)
    g.box(H, "black", 0.5, 2.0, 1.75, 1.2, 2.8, 1.9)
    g.box(H, "red", -0.3, 1.3, 1.75, 0.3, 1.9, 2.7)
    g.box(H, "black", -0.8, 0.7, 1.75, 0.8, 1.0, 1.88)
    for name, a, b, c in (("arm", "red", "cream", 3.2), ("leg", "blue", "dark", 3.8)):
        g.box(name, a, -0.65, -c, -0.65, 0.65, 0, 0.65)
        g.box(name, "gold", -0.45, -c - 0.5, -0.45, 0.45, -c, 0.45)
        g.box(name, b, -0.6, -2 * c, -0.6, 0.6, -c - 0.5, 0.6 if name == "arm" else 1.4)
    g.box("cord", "cream", -0.05, 0, -0.05, 0.05, 1, 0.05)
    for y in (4.9, 6.0):
        g.both("mag", "gold", 0.55, y, 4.3, 0.7, y + 0.25, 7.6)
    # --- the cross it hangs from: small on the gun, large in the world
    X = "cross"
    g.box(X, "wood", -7.0, -0.5, -0.8, 7.0, 0.5, 0.8)
    g.box(X, "wood", -0.8, -0.5, -5.0, 0.8, 0.5, 6.0)
    g.box(X, "gold", -1.2, -0.7, -1.2, 1.2, 0.7, 1.2)
    for s in (-6.6, 5.8):
        g.box(X, "red", s, -0.6, -0.9, s + 0.8, 0.6, 0.9)
    g.write()


def sentry_box():
    """RPK: a toy fort. Stripes along the barrel, and a box with a guard in it who marches out when you reload."""
    g = Gun("sentry_box", 74)
    g.mat("red", g.speck((198, 34, 42), 0.06))
    g.mat("white", g.speck((246, 242, 234), 0.04))
    g.mat("navy", g.speck((34, 44, 102), 0.1))
    g.mat("gold", g.speck((240, 200, 92), 0.07))
    g.mat("fur", g.speck((24, 22, 26), 0.3, True))
    g.mat("skin", g.speck((246, 204, 168), 0.04))
    g.mat("pink", g.speck((240, 140, 130), 0.04))
    g.mat("wood", g.speck((128, 78, 46), 0.14, True))
    g.mat("steel", g.speck((176, 182, 196), 0.1, True))
    g.mat("inside", g.speck((52, 36, 40), 0.14))
    g.mat("stripe", lambda x, y: (198, 34, 42) if (x + y) // 6 % 2 else (246, 242, 234))
    g.mat("bright", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"pip"}
    F = "frame"
    # --- a barrier pole on either side of the barrel, and drums of rope
    g.both(F, "stripe", 1.05, 8.2, -9.6, 1.35, 10.0, -5.9)
    g.both(F, "stripe", 1.05, 8.2, -5.9, 1.35, 10.0, -2.2)
    g.both(F, "gold", 1.0, 9.95, -9.7, 1.45, 10.2, -2.1)
    g.both(F, "gold", 1.0, 8.0, -9.7, 1.45, 8.25, -2.1)
    # --- the shelf the box stands on: top at y 6.2, middle x 3.4, z -1.2
    g.box(F, "wood", 1.0, 5.8, -2.8, 5.0, 6.2, 0.9)
    g.box(F, "gold", 0.95, 5.7, 0.8, 5.1, 6.3, 1.05)
    # a row for the rounds, along the receiver: 8 of them from z 1.6
    g.box(F, "navy", 0.95, 8.9, 1.3, 1.5, 9.2, 8.6)
    g.box("pip", "bright", -0.12, 0, -0.2, 0.3, 0.9, 0.2)
    g.box("pip", "bright", -0.04, 0.9, -0.1, 0.2, 1.25, 0.1)
    for y in (2.0, 4.6):
        g.both("mag", "gold", 0.9 if y > 3 else 2.25, y, -3.6, 1.1 if y > 3 else 2.4, y + 0.35, 0.6)
    # --- the box, 30 high; it opens to +z
    B = "hut"
    g.box(B, "wood", -7.5, 0, -7.5, 7.5, 1.4, 7.5)
    g.box(B, "stripe", -7, 1.4, -7, 7, 24, -5.8)
    for s0, s1 in ((-7, -5.8), (5.8, 7)):
        g.box(B, "red", s0, 1.4, -7, s1, 24, 6.4)
        for y in (4, 11, 18):
            g.box(B, "white", s0 - 0.1, y, -7.1, s1 + 0.1, y + 3.4, 6.5)
    g.box(B, "inside", -5.8, 1.4, -5.8, 5.8, 24, -5.5)
    g.box(B, "red", -7, 21.5, 5.2, 7, 24, 6.4)
    g.box(B, "gold", -7.8, 24, -7.8, 7.8, 25.2, 7.4)
    g.box(B, "navy", -6.6, 25.2, -6.6, 6.6, 26.8, 6.2)
    g.box(B, "navy", -4.6, 26.8, -4.6, 4.6, 28.4, 4.2)
    g.box(B, "navy", -2.4, 28.4, -2.4, 2.4, 30, 2.0)
    g.box(B, "gold", -0.8, 30, -1.0, 0.8, 31.8, 0.6)
    # --- the guard, 21 high, feet at the origin, looking to +z
    S = "guard"
    g.box(S, "gold", -3.4, 0, -2.6, 3.4, 0.8, 2.6)
    for s0, s1 in ((-2.2, -0.2), (0.2, 2.2)):
        g.box(S, "navy", s0, 0.8, -1.1, s1, 6.4, 1.1)
        g.box(S, "fur", s0, 0.8, -1.2, s1, 2.0, 1.9)
    g.box(S, "red", -2.5, 6.2, -1.4, 2.5, 12.4, 1.4)
    g.box(S, "white", -2.6, 7.6, -1.5, 2.6, 8.5, 1.5)
    g.box(S, "gold", -0.6, 7.5, 1.4, 0.6, 8.6, 1.65)
    for y in (9.2, 10.4, 11.5):
        g.box(S, "gold", -0.3, y, 1.35, 0.3, y + 0.5, 1.6)
    g.both(S, "gold", 2.0, 11.9, -1.3, 3.8, 12.6, 1.3)
    D = "face"
    g.box(D, "skin", -1.9, 12.4, -1.7, 1.9, 16, 1.7)
    g.box(D, "fur", -1.2, 14.3, 1.6, -0.6, 15.0, 1.8)
    g.box(D, "fur", 0.6, 14.3, 1.6, 1.2, 15.0, 1.8)
    g.both(D, "pink", 1.1, 13.3, 1.6, 1.8, 13.9, 1.76)
    g.box(D, "fur", -1.0, 12.9, 1.6, 1.0, 13.3, 1.85)
    g.box(D, "fur", -2.3, 15.4, -2.1, 2.3, 21.0, 2.1)
    g.box(D, "gold", -2.35, 15.3, -2.15, 2.35, 15.7, 2.2)
    g.box(D, "white", 2.2, 16.5, -0.6, 2.9, 20.0, 0.6)
    # --- his arms and musket, about the shoulder line (0, 11, 0)
    M = "musket"
    g.both(M, "red", 2.2, -1.0, -0.8, 3.6, 0.8, 3.0)
    g.box(M, "white", 0.6, -0.9, 2.8, 3.4, 0.5, 4.2)
    g.box(M, "white", -3.4, -0.9, 2.8, -1.8, 0.5, 4.2)
    g.box(M, "wood", 0.4, -0.6, -1.4, 1.5, 0.6, 6.0)
    g.box(M, "steel", 0.6, 0.1, 6.0, 1.3, 0.8, 11.5)
    g.box(M, "steel", 0.8, -0.1, 11.5, 1.1, 0.2, 13.5)
    g.write()


def block_party():
    """M320: a toy box with a dance floor. Blocks with faces, a mirror ball, nine tiles that flash."""
    g = Gun("block_party", 320)
    cols = dict(red=(240, 66, 74), yellow=(255, 206, 62), green=(74, 206, 104), blue=(66, 140, 246), purple=(176, 92, 236))
    for k, c in cols.items():
        g.mat(k, g.speck(c, 0.04))
    g.mat("white", g.speck((252, 252, 252), 0.02))
    g.mat("black", g.speck((30, 26, 40), 0.1))
    g.mat("mirror", lambda x, y: (90, 96, 120) if x % 4 == 0 or y % 4 == 0 else ((236, 242, 255) if (x // 4 * 5 + y // 4 * 3) % 4 else (168, 182, 220)))
    g.mat("pink", g.speck((255, 150, 190), 0.03))
    g.mat("gold", g.speck((250, 206, 90), 0.06))
    g.tinted |= {"tile"}
    names = list(cols)
    F = "frame"
    # --- the dance floor on the left, tilted up to the shooter: nine tiles, the middle one at 4.6, 11.0, -4.4
    g.box(F, "black", 2.8, 9.3, -4.8, 6.4, 12.9, -4.5)
    g.box(F, "gold", 2.65, 9.1, -4.85, 6.55, 9.35, -4.25)
    g.box(F, "gold", 2.65, 12.8, -4.85, 6.55, 13.05, -4.25)
    for x in (2.65, 6.3):
        g.box(F, "gold", x, 9.1, -4.85, x + 0.25, 13.05, -4.25)
    g.box(F, "black", 1.4, 9.4, -4.8, 2.8, 10.0, -4.4)
    g.box("tile", "white", -0.5, -0.5, 0, 0.5, 0.5, 0.2)
    # --- toy bricks stuck to the barrel, studs up
    for i in range(4):
        z = -8.6 + i * 1.7
        g.box(F, names[i], 1.45, 8.8, z, 2.3, 10.2, z + 1.55)
        g.box(F, names[i], 1.65, 10.2, z + 0.45, 2.1, 10.45, z + 1.05)
        g.box(F, names[(i + 2) % 5], -2.4, 8.8, z, -1.55, 10.2, z + 1.55)
        g.box(F, names[(i + 2) % 5], -2.2, 10.2, z + 0.45, -1.75, 10.45, z + 1.05)
    # --- the ball, about its middle
    for r, h in ((1.0, 0.45), (0.8, 0.8), (0.45, 1.0)):
        g.box("ball", "mirror", -r, -h, -r, r, h, r)
        g.box("ball", "mirror", -r * 0.92, -h, -r * 0.92, r * 0.92, h, r * 0.92, ("y", 45, (0, 0, 0)))
    g.box("ball", "gold", -0.15, 1.0, -0.15, 0.15, 1.5, 0.15)
    # --- the round, where the grenade is (0, 10 to 15, 1.8)
    R = "round"
    for i in range(3):
        g.box(R, names[i * 2 % 5], -1.05, 10.0 + i * 1.75, 0.8, 1.05, 11.65 + i * 1.75, 2.9)

    # --- in the world: five characters, each a block with a face and another on its head
    def face(part, y, happy):
        g.box(part, "black", -3.6, y + 1.2, 7.3, -1.8, y + 3.8, 7.75)
        g.box(part, "black", 1.8, y + 1.2, 7.3, 3.6, y + 3.8, 7.75)
        g.box(part, "white", -3.4, y + 2.8, 7.6, -2.7, y + 3.5, 7.85)
        g.box(part, "white", 2.0, y + 2.8, 7.6, 2.7, y + 3.5, 7.85)
        g.box(part, "pink", -5.6, y - 0.6, 7.3, -3.9, y + 0.5, 7.65)
        g.box(part, "pink", 3.9, y - 0.6, 7.3, 5.6, y + 0.5, 7.65)
        g.box(part, "black", -1.7, y - 1.4, 7.3, 1.7, y - (0.3 if happy else 0.9), 7.7)
    for i in range(5):
        p, a, b = "block%d" % i, names[i], names[(i + 2) % 5]
        g.box(p, a, -7.4, 0, -7.4, 7.4, 14.8, 7.4)
        for y in (0, 13.6):
            g.box(p, "white", -7.6, y, -7.6, 7.6, y + 1.2, 7.6)
        face(p, 7.0, i % 2 == 0)
        if i == 0:              # a cube on the slant
            g.box(p, b, -5, 14.8, -5, 5, 24.8, 5, ("y", 22.5, (0, 0, 0)))
        elif i == 1:            # an arch
            for s0, s1 in ((-7, -2.6), (2.6, 7)):
                g.box(p, b, s0, 14.8, -4, s1, 22, 4)
            g.box(p, b, -7, 21, -4, 7, 26, 4)
        elif i == 2:            # a drum, standing
            g.box(p, b, -5.6, 14.8, -3.2, 5.6, 26, 3.2)
            g.box(p, b, -3.2, 14.8, -5.6, 3.2, 26, 5.6)
            g.box(p, b, -4.7, 14.8, -4.7, 4.7, 26, 4.7)
            g.box(p, "white", -4.9, 19.8, -4.9, 4.9, 21, 4.9)
        elif i == 3:            # steps
            for k in range(4):
                g.box(p, b, -6.4 + 1.6 * k, 14.8 + 3 * k, -6.4 + 1.6 * k, 6.4 - 1.6 * k, 17.8 + 3 * k, 6.4 - 1.6 * k)
        else:                   # a star
            g.box(p, b, -6, 17, -2.5, 6, 25, 2.5)
            g.box(p, b, -4.8, 16, -2.2, 4.8, 26, 2.2, ("z", 45, (0, 21, 0)))
            g.box(p, "white", -1.6, 19.4, -2.8, 1.6, 22.6, 2.8)
    for i in range(5):
        g.box("chip%d" % i, names[i], -1.2, -1.2, -1.2, 1.2, 1.2, 1.2)
    g.write()


def stasis():
    """AWP: a cold cabinet. Six-sided coils round the barrel that stop, and a butterfly under glass that stops with them."""
    g = Gun("stasis", 338)
    g.mat("shell", g.speck((222, 234, 238), 0.05))
    g.mat("steel", g.speck((112, 134, 148), 0.1, True))
    g.mat("dark", g.speck((38, 52, 64), 0.12))
    g.mat("teal", g.speck((62, 206, 200), 0.08))
    g.mat("glass", g.speck((190, 244, 244), 0.08, True), 70)
    g.mat("shine", g.speck((255, 255, 255), 0.02), 190)
    g.mat("wing", lambda x, y: (18, 26, 48) if x < 3 or y < 3 or x > 28 or y > 28 or (x + 2 * y) % 17 == 0 else (52 + 3 * x, 130 + 3 * y, 246))
    g.mat("wing2", lambda x, y: (18, 26, 48) if x < 3 or y > 27 or (2 * x + y) % 15 == 0 else (96, 200 + y, 250))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"bar", "light"}
    F = "frame"
    # --- the cabinet along the barrel: ribs that carry the coils
    g.both(F, "shell", 1.15, 5.6, -12.6, 1.5, 7.6, -5.0)
    for i in range(6):
        g.both(F, "steel", 1.45, 5.8, -12.3 + i * 1.25, 1.7, 7.4, -11.8 + i * 1.25)
    g.both(F, "teal", 1.45, 7.55, -12.6, 1.6, 7.75, -5.0)
    # --- the jar on the left: its foot at y 6.0, its middle 3.2, 3.4
    disc_y(g, F, "dark", 3.2, 3.4, 5.4, 5.9, 1.4)
    disc_y(g, F, "steel", 3.2, 3.4, 5.9, 6.15, 1.2)
    g.box(F, "steel", 0.9, 5.5, 2.9, 2.2, 6.1, 3.9)
    g.box(F, "steel", 3.15, 6.15, 3.34, 3.25, 7.0, 3.46)
    J = "jar"
    disc_y(g, J, "glass", 0, 0, 0, 3.3, 1.25)
    disc_y(g, J, "glass", 0, 0, 3.3, 3.8, 0.9)
    g.box(J, "shine", -1.02, 0.4, 0.62, -0.84, 2.9, 0.8)
    g.box(J, "shine", -0.3, 3.8, -0.3, 0.3, 4.2, 0.3)
    # --- the butterfly, about its body; a wing lies flat to the left from its hinge
    g.box("fly", "dark", -0.1, -0.1, -0.7, 0.1, 0.1, 0.6)
    g.box("fly", "dark", -0.24, 0.0, -1.1, -0.18, 0.06, -0.6)
    g.box("fly", "dark", 0.18, 0.0, -1.1, 0.24, 0.06, -0.6)
    for part, s in (("left", 1), ("right", -1)):
        for mat, x, z0, z1 in (("wing", 1.45, -0.95, 0.1), ("wing2", 1.05, 0.05, 0.85)):
            g.box(part, mat, min(0, s * x), -0.03, z0, max(0, s * x), 0.03, z1)
    # --- one side of a six-sided coil, a unit from the middle; drawn six times
    g.box("bar", "white", -0.6, 0.95, -0.22, 0.6, 1.15, 0.22)
    g.box("light", "white", -0.14, -0.4, -0.2, 0.2, 0.4, 0.2)
    for y in (3.4, 5.2):
        g.both("mag", "teal", 0.62, y, 0.4, 0.78, y + 0.25, 4.2)
    g.write()


def disc_y(g, part, mat, x, z, y0, y1, r):
    """A round thing standing up."""
    for a, b in ((1.0, 0.41), (0.41, 1.0), (0.76, 0.76)):
        g.box(part, mat, x - r * a, y0, z - r * b, x + r * a, y1, z + r * b)


PARTS = [glassmaker, debt_collector, marionette, sentry_box, block_party, stasis]

ROUGH = {
    "glassmaker_shoot": (180, 1500, 0.2, 0.7), "debt_collector_shoot": (110, 520, 0.16, 0.9), "marionette_shoot": (80, 620, 0.35, 1.1),
    "sentry_box_shoot": (90, 460, 0.16, 1.0), "block_party_shoot": (70, 260, 0.3, 0.6), "stasis_shoot": (50, 900, 0.6, 0.7),
    **{g + "_draw": (120, 420, 0.4, 0.4) for g in GUNS},
    "debt_collector_reload_empty": (160, 340, 0.5, 0.8), "debt_collector_reload_tactical": (160, 340, 0.4, 0.8),
    "sentry_box_reload_empty": (120, 260, 0.5, 0.9), "sentry_box_reload_tactical": (120, 260, 0.4, 0.9), "block_party_reload_empty": (200, 420, 0.5, 0.6),
}
WORLD = {
    "wonder_glaze": ((1400, 2600, 0.25, 0.2), "Glass forms"), "wonder_brittle": ((1760, 3520, 0.8, 0.1), "A glass core shows"),
    "wonder_crack": ((1900, 3400, 0.12, 0.8), "Glass cracks"), "wonder_glassbreak": ((1200, 4200, 0.7, 1.2), "Glass shatters"),
    "wonder_ledger": ((900, 1500, 0.07, 0.6), "A debt is written down"), "wonder_collect": ((880, 1320, 0.5, 0.3), "Debts are collected"),
    "wonder_stamp": ((60, 220, 0.25, 1.2), "A bill is stamped"),
    "wonder_strings": ((200, 900, 0.6, 0.3), "Strings are drawn tight"), "wonder_twang": ((240, 700, 0.35, 0.2), "Strings jerk"), "wonder_snip": ((1200, 2400, 0.08, 0.8), "Strings are cut"),
    "wonder_sentry": ((330, 660, 0.7, 0.6), "A sentry box unfolds"), "wonder_musket": ((130, 800, 0.12, 1.0), "A toy guard shoots"), "wonder_dismissed": ((520, 260, 0.5, 0.4), "A sentry box folds up"),
    "wonder_blocks": ((160, 420, 0.4, 0.9), "Toy blocks land"), "wonder_dance": ((50, 160, 0.2, 0.3), "Blocks dance"), "wonder_party_pop": ((180, 900, 0.35, 1.0), "A toy block bursts"),
    "wonder_stasis": ((70, 1300, 1.1, 0.2), "Everything stops"), "wonder_thaw": ((900, 2200, 0.35, 0.5), "Something moves again"),
}
TEXT = {
    "glassmaker": ("Glassmaker", "hits turn a monster to glass until its core shows; whoever hits that, with anything, shatters it."),
    "debt_collector": ("Debt Collector", "its shots are only written down; reload to collect it all at once, with interest."),
    "marionette": ("Marionette", "a shot hangs a monster on strings so that it cannot leave the spot; hit one puppet and the others feel it too."),
    "sentry_box": ("Sentry Box", "reload early: the rounds that were left go to a toy guard, who shoots them for you."),
    "block_party": ("Block Party", "fires toy blocks that stand as a dancing wall, then burst one after another."),
    "stasis": ("Stasis", "aim through the sights: a hit holds everything near it still, each until it is hurt."),
}
