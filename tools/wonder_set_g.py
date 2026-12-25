"""The seventh and last set of wonder weapons: Bullet Garden, Kaleidoscope, Horde Roller, Black Hole, Faultline, Exit Wound.
GUNS and the sounds are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math
from make_wonder_parts import Gun
from wonder_set_c import RIFLE, shot
from wonder_set_d import disc
from wonder_set_f import FULL, LONG, disc_y

GUNS = {
    "bullet_garden": dict(
        LONG, base="m249", kind="mg", bolt="open_bolt", state_machine="tacz:m249_state_machine",
        reload=({"empty": 6.4, "tactical": 4.7}, {"empty": 7.57, "tactical": 5.9}),
        draw=1.0, put_away=0.67, aim=0.3, sprint=0.25, weight=7.0,
        rpm=700, modes=["auto"], mag=75, ammo="tacz:556x45", disp_extra={"iron_zoom": 1.33, "zoom_model_fov": 55},
        bullet=shot(9, 280, life=1.0), inaccuracy=dict(stand=3.4, move=4.2, sneak=2.4, lie=1.4, aim=0.6), recoil=(0.4, 0.25),
        palette=dict(body=(70, 104, 62), trim=(196, 146, 74), grip=(116, 70, 42), core=(246, 240, 214), glow=(255, 110, 96)),
        worn=True, arms=7, plain_mag=True, tracer="#FFD890", particle=None, flash_scale=0.8, attachments=["scope", "grip", "muzzle", "extended_mag"],
        tags=["scope_scope", "scope_sight", "muzzle", "extended_mag", "grip", "ammo_mod_no_he", "ar_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "kaleidoscope": dict(
        LONG, base="minigun", kind="mg", bolt="open_bolt", state_machine="tacz:minigun_state_machine", player_animator="tacz:minigun.player_animation",
        reload_type="inventory", reload=({"empty": 2.25, "tactical": 1.55}, {"empty": 2.6, "tactical": 2.0}),
        draw=1.4, put_away=0.85, aim=0.25, sprint=0.44, weight=12.0,
        rpm=1200, modes=["auto"], mag=0, ammo="tacz:308", data_extra={"can_crawl": False},
        disp_extra={"third_person_animation": "minigun", "3rd_fixed_hand": True, "show_crosshair": True, "iron_zoom": 1.5, "zoom_model_fov": 55},
        bullet=shot(8, 300, pierce=2), inaccuracy=dict(stand=1.6, move=2.0, sneak=1.2, lie=1.0, aim=0.8), recoil=(0.3, 0.15),
        palette=dict(body=(58, 40, 92), trim=(226, 186, 92), grip=(44, 32, 66), core=(250, 244, 255), glow=(120, 230, 255)),
        clean=True, arms=12, tracers=-1, tracer="#FFFFFF", particle=None, flash_scale=0.7, attachments=[], tags=[], own_sounds=("draw",)),
    "horde_roller": dict(
        LONG, base="rpg7", kind="rpg", bolt="open_bolt", reload=({"empty": 2.63, "tactical": 2.63}, {"empty": 3.2, "tactical": 3.2}),
        draw=0.75, put_away=0.73, aim=0.2, sprint=0.2, weight=5.0,
        rpm=150, modes=["semi"], mag=1, ammo="tacz:rpg_rocket",
        bullet=shot(10, 60, life=3.0), inaccuracy=dict(stand=0.5, move=0.8, sneak=0.3, lie=0.3, aim=0.1), recoil=(2.4, 0.4),
        palette=dict(body=(255, 146, 196), trim=(214, 40, 62), grip=(250, 240, 232), core=(255, 255, 255), glow=(255, 214, 90)),
        clean=True, arms=10, tracers=-1, tracer="#FF9AD0", particle=None, flash_scale=1.2, attachments=[], tags=[], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "black_hole": dict(
        RIFLE, base="scar_h", kind="rifle", state_machine="tacz:scar_h_state_machine", reload=({"empty": 2.05, "tactical": 1.2}, {"empty": 2.53, "tactical": 2.03}),
        draw=0.43, put_away=0.43, aim=0.21, sprint=0.19, weight=4.6,
        rpm=200, modes=["semi", "auto"], mag=20, ammo="tacz:308", disp_extra={"iron_zoom": 1.33, "zoom_model_fov": 55},
        bullet=shot(10, 60), inaccuracy=dict(stand=0.8, move=1.2, sneak=0.5, lie=0.4, aim=0.03), recoil=(1.2, 0.3),
        palette=dict(body=(22, 20, 28), trim=(255, 196, 120), grip=(40, 34, 46), core=(255, 250, 236), glow=(255, 150, 60)),
        starry=True, plain_mag=True, arms=2, tracers=-1, tracer="#FFC070", particle=None, flash_scale=0.6, attachments=FULL,
        tags=["scope", "muzzle", "extended_mag", "stock", "grip", "ammo_mod_no_he", "ar_laser", "pistol_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "faultline": dict(
        LONG, base="m107", kind="sniper", bolt="manual_action", reload=({"empty": 4.3, "tactical": 3.28}, {"empty": 5.25, "tactical": 4.35}),
        draw=1.3, put_away=0.87, aim=0.23, sprint=0.33, weight=9.0,
        rpm=100, modes=["semi"], mag=10, ammo="tacz:50bmg", disp_extra={"iron_zoom": 1.5, "zoom_model_fov": 60},
        bullet=shot(40, 400, life=1.1, pierce=2), inaccuracy=dict(stand=2.4, move=3.0, sneak=1.2, lie=0.8, aim=0.02), recoil=(4.6, 1.2),
        palette=dict(body=(92, 84, 78), trim=(176, 122, 74), grip=(56, 48, 46), core=(255, 214, 120), glow=(255, 92, 30)),
        worn=True, arms=5, plain_mag=True, tracer="#FF9040", particle=None, flash_scale=1.4, attachments=["scope", "extended_mag", "muzzle"],
        tags=["scope", "sniper_extended_mag", "amr_muzzle_silencer", "ammo_mod_no_he", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "exit_wound": dict(
        LONG, base="m95", kind="sniper", bolt="manual_action", reload=({"empty": 4.93, "tactical": 2.8}, {"empty": 5.23, "tactical": 4.07}),
        draw=1.03, put_away=0.87, aim=0.23, sprint=0.2, weight=8.5,
        rpm=151, modes=["semi"], mag=5, ammo="tacz:50bmg", data_extra={"bolt_action_time": 1.43}, disp_extra={"iron_zoom": 1.5, "zoom_model_fov": 60},
        bullet=shot(60, 400, life=1.1, pierce=4), inaccuracy=dict(stand=2.4, move=3.0, sneak=1.0, lie=0.8, aim=0.02), recoil=(4.4, 0.8),
        palette=dict(body=(228, 232, 226), trim=(26, 148, 84), grip=(44, 52, 50), core=(255, 255, 255), glow=(60, 255, 150)),
        clean=True, arms=3, plain_mag=True, tracer="#7AFFB8", particle=None, flash_scale=1.4, attachments=["scope", "extended_mag", "muzzle"],
        tags=["scope", "scope_sight", "sniper_extended_mag", "amr_muzzle_silencer", "ammo_mod_no_he", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
}


def ball(g, part, mats, r, y=0.0):
    """As round as boxes get, about (0, y, 0)."""
    for i, (a, b, c) in enumerate(((1, .42, .42), (.42, 1, .42), (.42, .42, 1), (.88, .62, .62), (.62, .88, .62), (.62, .62, .88), (.76, .76, .52), (.76, .52, .76), (.52, .76, .76))):
        g.box(part, mats[i % len(mats)], -a * r, y - b * r, -c * r, a * r, y + b * r, c * r)


def bullet_garden():
    """M249: a window box. What it has planted grows along the barrel; a watering can tips over them when it is reloaded."""
    g = Gun("bullet_garden", 249)
    g.mat("wood", g.speck((150, 92, 52), 0.14, True))
    g.mat("wood2", g.speck((112, 66, 38), 0.14, True))
    g.mat("soil", g.speck((62, 42, 32), 0.3))
    g.mat("brass", g.speck((224, 178, 84), 0.08, True))
    g.mat("copper", g.speck((206, 112, 62), 0.08, True))
    g.mat("stem", g.speck((78, 158, 70), 0.12, True))
    g.mat("leaf", g.speck((104, 190, 84), 0.12))
    g.mat("tin", g.speck((112, 176, 190), 0.07))
    g.mat("tin2", g.speck((70, 128, 146), 0.08))
    g.mat("white", g.speck((255, 255, 255), 0.06))
    g.mat("yellow", g.speck((255, 214, 84), 0.06))
    g.tinted |= {"petal"}
    F = "frame"
    # --- the box: soil at y 7.6, middle x 3.5, from z -9.6 to -1.8
    g.box(F, "wood", 2.5, 6.2, -9.9, 2.8, 7.9, -1.5)
    g.box(F, "wood", 4.3, 6.2, -9.9, 4.6, 7.9, -1.5)
    g.box(F, "wood2", 2.5, 6.2, -10.1, 4.6, 7.9, -9.8)
    g.box(F, "wood2", 2.5, 6.2, -1.6, 4.6, 7.9, -1.3)
    g.box(F, "soil", 2.8, 6.0, -9.8, 4.3, 7.6, -1.6)
    for z in (-8.6, -3.2):
        g.box(F, "brass", 1.6, 6.6, z, 4.75, 7.0, z + 0.4)
    # --- a trellis with leaves on the other side
    for y in (6.4, 8.2):
        g.box(F, "wood", -2.1, y, -9.6, -1.85, y + 0.25, -1.6)
    for i in range(5):
        z = -9.2 + i * 1.8
        g.box(F, "wood", -2.15, 6.0, z, -1.9, 8.9, z + 0.25)
        g.box(F, "leaf", -2.4, 6.5 + (i * 7 % 4) * 0.5, z - 0.5, -2.1, 7.3 + (i * 7 % 4) * 0.5, z + 0.7)
    # --- the can, about the pin it tips on
    C = "can"
    disc_y(g, C, "tin", 0, 0, -0.9, 0.9, 1.0)
    disc_y(g, C, "tin2", 0, 0, 0.8, 1.05, 1.08)
    disc_y(g, C, "tin2", 0, 0, -1.05, -0.8, 1.08)
    g.box(C, "tin2", -0.16, -0.6, -2.5, 0.16, -0.2, -0.8, ("x", 22.5, (0, -0.4, -0.9)))
    g.box(C, "brass", -0.42, 0.0, -2.9, 0.42, 0.75, -2.5, ("x", 22.5, (0, -0.4, -0.9)))
    g.box(C, "tin2", -0.12, 1.0, -0.7, 0.12, 1.6, -0.45)
    g.box(C, "tin2", -0.12, 1.5, -0.7, 0.12, 1.75, 1.3)
    g.box(C, "tin2", -0.12, -0.3, 1.1, 0.12, 1.75, 1.35)
    # --- the belt box: a crate with leaves hanging out
    for y in (0.4, 3.6):
        g.both("mag", "wood", 1.0, y, 3.2, 3.6, y + 1.6, 3.4)
    g.box("mag", "leaf", 1.4, 4.8, 3.2, 2.4, 5.8, 3.6)
    g.box("mag", "leaf", 2.7, 4.2, 3.2, 3.4, 5.4, 3.6)
    # --- a flower that grows up from the origin: a case for a stem, a bullet for a bud, five petals
    S = "stem"
    g.box(S, "brass", -0.9, 0, -0.9, 0.9, 2.4, 0.9)
    g.box(S, "copper", -1.0, 0, -1.0, 1.0, 0.5, 1.0)
    g.box(S, "stem", -0.35, 2.4, -0.35, 0.35, 8.0, 0.35)
    g.box(S, "leaf", 0.2, 3.0, -0.6, 2.8, 3.4, 0.6, ("z", 22.5, (0.2, 3.0, 0)))
    g.box(S, "leaf", -2.8, 4.4, -0.6, -0.2, 4.8, 0.6, ("z", -22.5, (-0.2, 4.4, 0)))
    B = "bud"                       # from its foot
    g.box(B, "copper", -0.9, 0, -0.9, 0.9, 1.6, 0.9)
    g.box(B, "copper", -0.65, 1.6, -0.65, 0.65, 2.5, 0.65)
    g.box(B, "yellow", -0.35, 2.5, -0.35, 0.35, 3.1, 0.35)
    P = "petal"                     # from its foot, upright: it folds out
    g.box(P, "white", -0.9, 0, -0.12, 0.9, 1.6, 0.12)
    g.box(P, "white", -1.15, 1.0, -0.1, 1.15, 2.6, 0.1)
    g.box(P, "white", -0.6, 2.6, -0.08, 0.6, 3.3, 0.08)
    g.write()


def kaleidoscope():
    """Minigun: the end of a kaleidoscope where you can see into it, and coloured glass that goes round with the barrels."""
    g = Gun("kaleidoscope", 134)
    g.mat("brass", g.speck((226, 180, 88), 0.08, True))
    g.mat("dark", g.speck((52, 34, 78), 0.1))
    g.mat("paper", lambda x, y: ((236, 80, 130), (90, 190, 240), (250, 206, 90), (110, 220, 150))[(x // 4 + y // 4) % 4])
    g.mat("white", g.speck((255, 255, 255), 0.04))
    g.mat("black", g.speck((18, 12, 28), 0.1))
    g.tinted |= {"bead", "wedge", "gem"}
    F = "frame"
    # --- the tube on top, its eyepiece facing the shooter: middle 0, 11.6; the glass at z 8.0
    for a, b in ((1.0, 0.41), (0.41, 1.0), (0.76, 0.76)):
        r = 2.0
        g.box(F, "paper", -r * a, 11.6 - r * b, -3.6, r * a, 11.6 + r * b, 7.0)
        g.box(F, "black", -r * a, 11.6 - r * b, 7.0, r * a, 11.6 + r * b, 7.6)
    for z in (-4.0, 1.4, 6.6):
        for k in range(8):
            a = k * math.pi / 4
            x, y = 2.2 * math.cos(a), 11.6 + 2.2 * math.sin(a)
            w, h = (0.94, 0.2) if k % 4 in (1, 2, 3) else (0.2, 0.94)
            g.box(F, "brass", x - w, y - h, z, x + w, y + h, z + (1.5 if z > 6 else 0.7), None if k % 2 == 0 else ("z", -45 if k % 4 == 1 else 45, (x, y, z)))
    for z in (-2.4, 4.6):
        g.box(F, "dark", -0.6, 8.4, z, 0.6, 9.8, z + 1.0)
    # one of twelve wedges of the picture, pointing up from the middle, two shapes in each
    W = "wedge"
    g.box(W, "white", -0.42, 0.95, 0, 0.42, 1.75, 0.12)
    g.box("bead", "white", -0.26, 0.3, 0, 0.26, 0.95, 0.2)
    g.box("gem", "white", -0.45, -0.45, -0.5, 0.45, 0.45, 0.5, ("z", 45, (0, 0, 0)))
    # --- on the barrels: two rings that hold the glass
    for z in (-19.0, -12.0):
        for k in range(8):
            a = k * math.pi / 4
            x, y = 2.75 * math.cos(a), 2.5 + 2.75 * math.sin(a)
            w, h = (1.16, 0.18) if k % 4 in (1, 2, 3) else (0.18, 1.16)
            g.box("ring", "brass", max(-15, x - w), y - h, max(-16, z), x + w, y + h, max(-16, z) + 0.8, None if k % 2 == 0 else ("z", -45 if k % 4 == 1 else 45, (x, y, z)))
    g.write()


def horde_roller():
    """RPG-7: a gumball machine. The rocket is one big gumball."""
    g = Gun("horde_roller", 7)
    cols = dict(red=(240, 60, 76), yellow=(255, 208, 60), green=(96, 210, 110), blue=(80, 150, 250), purple=(186, 104, 240))
    for k, c in cols.items():
        g.mat(k, g.speck(c, 0.04))
    g.mat("gum", g.speck((255, 128, 186), 0.05))
    g.mat("gum2", g.speck((255, 164, 208), 0.05))
    g.mat("shine", g.speck((255, 236, 246), 0.02))
    g.mat("chrome", g.speck((208, 214, 226), 0.08, True))
    g.mat("cast", g.speck((206, 34, 54), 0.06))
    g.mat("glass", g.speck((214, 240, 255), 0.05), 70)
    g.mat("glint", g.speck((255, 255, 255), 0.02), 190)
    g.mat("black", g.speck((34, 26, 36), 0.1))
    F = "frame"
    K = "machine"
    # --- the machine on the left: the globe's middle at 3.7, 9.2, -0.4
    g.box(K, "cast", 1.1, 5.2, -1.1, 2.6, 6.2, 0.3)
    g.box(K, "cast", 2.3, 4.2, -1.8, 5.1, 6.9, 1.0)
    g.box(K, "chrome", 2.15, 6.8, -1.95, 5.25, 7.2, 1.15)
    g.box(K, "chrome", 2.15, 4.0, -1.95, 5.25, 4.35, 1.15)
    disc(g, K, "chrome", 3.7, 5.8, 1.0, 1.25, 0.75)
    g.box(K, "black", 3.2, 4.4, 1.0, 4.2, 5.0, 1.15)
    disc_y(g, K, "cast", 3.7, -0.4, 10.75, 11.1, 0.9)
    disc_y(g, K, "chrome", 3.7, -0.4, 11.1, 11.4, 0.4)
    names = list(cols)
    for i in range(16):             # what is in it
        a, r = i * 2.4, 0.95 * math.sqrt(((i % 6) + 0.6) / 6.6)
        x, y, z = 3.7 + r * math.cos(a), 7.55 + 0.52 * (i // 6), -0.4 + r * math.sin(a)
        g.box(K, names[i * 3 % 5], x - 0.3, y - 0.3, z - 0.3, x + 0.3, y + 0.3, z + 0.3)
    g.box("knob", "chrome", -0.55, -0.16, 0, 0.55, 0.16, 0.3)
    g.box("knob", "cast", -0.18, -0.18, 0.0, 0.18, 0.18, 0.42)
    G = "globe"
    disc_y(g, G, "glass", 3.7, -0.4, 7.2, 10.75, 1.45)
    g.box(G, "glint", 2.75, 8.0, 0.55, 3.0, 10.2, 0.75)
    # --- stripes round the tube
    for i in range(3):
        z = 6.0 + i * 3.6
        for a, b in ((1.0, 0.41), (0.41, 1.0), (0.76, 0.76)):
            g.box(F, "shine" if i % 2 else "gum", -1.5 * a, 5.45 - 1.5 * b, z, 1.5 * a, 5.45 + 1.5 * b, z + 1.8)
    # --- the round: a gumball where the rocket's head is
    ball(g, "head", ("gum", "gum2", "gum"), 2.7)
    g.box("head", "shine", -1.7, 1.0, 1.35, -0.9, 1.7, 2.0)
    # --- in the world: a ball of radius 8, with what it has rolled over in it
    ball(g, "ball", ("gum", "gum2", "gum", "gum", "gum2"), 8.0)
    for i in range(14):
        a, h = i * 2.4, -0.9 + 1.8 * (i + 0.5) / 14
        r = math.sqrt(1 - h * h)
        x, y, z = 6.7 * r * math.cos(a), 6.7 * h, 6.7 * r * math.sin(a)
        g.box("ball", ("shine", "gum2", names[i % 5])[i % 3], x - 0.8, y - 0.8, z - 0.8, x + 0.8, y + 0.8, z + 0.8)
    g.box("bit", "gum", -1.0, -0.5, -0.8, 1.0, 0.5, 0.8)
    g.box("bit", "gum2", -0.5, -0.8, -0.5, 0.6, 0.8, 0.6)
    g.write()


def black_hole():
    """SCAR-H: a cage with nothing in it, and the light that falls into the nothing."""
    g = Gun("black_hole", 17)
    g.mat("dark", g.speck((30, 26, 36), 0.12, True))
    g.mat("gold", g.speck((234, 178, 106), 0.08))
    g.mat("steel", g.speck((92, 86, 102), 0.1, True))
    g.mat("void", lambda x, y: (0, 0, 0))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"arc", "coil"}
    F = "frame"
    # --- rails that pull towards the muzzle
    g.both(F, "dark", 1.3, 8.6, -10.6, 1.7, 9.0, -1.0)
    g.both(F, "dark", 1.3, 9.9, -10.6, 1.7, 10.3, -1.0)
    # --- the cage: its middle 4.0, 9.8, 0.4; two claws hold it from the gun
    g.box(F, "steel", 1.2, 9.3, -0.3, 1.9, 10.3, 1.1)
    for y0, y1, s in ((7.3, 7.7, -1), (11.9, 12.3, 1)):
        g.box(F, "steel", 1.7, y0, 0.1, 4.3, y1, 0.7)
        g.box(F, "gold", 3.7, y0 - (0.0 if s > 0 else 0.0), -0.1, 4.3, y1, 0.9)
        g.box(F, "gold", 3.85, (y1 if s < 0 else y0 - 0.6), 0.25, 4.15, (y1 + 0.6 if s < 0 else y0), 0.55)
    g.box(F, "steel", 1.6, 7.3, 0.1, 2.0, 12.3, 0.7)
    # --- nothing, radius 1
    ball(g, "core", ("void",), 1.0)
    # --- an eighth of a ring that lies flat, a unit from the middle; tinted
    g.box("arc", "white", -0.42, -0.02, 0.94, 0.42, 0.02, 1.16)
    g.box("coil", "white", -0.1, -0.5, -0.25, 0.25, 0.5, 0.25)
    for y in (3.2, 5.6):
        g.both("mag", "gold", 0.62, y, 1.6, 0.9, y + 0.3, 4.9)
    g.write()


def faultline():
    """M107: a seismograph. The needle draws what the gun does; layers of rock along the barrel, and what is under them."""
    g = Gun("faultline", 107)
    g.mat("rock", g.speck((112, 100, 92), 0.16))
    g.mat("rock2", g.speck((86, 74, 70), 0.18))
    g.mat("clay", g.speck((168, 104, 66), 0.14, True))
    g.mat("sand", g.speck((206, 170, 112), 0.1, True))
    g.mat("moss", g.speck((102, 128, 70), 0.2))
    g.mat("brass", g.speck((206, 156, 78), 0.08))
    g.mat("paper", lambda x, y: (222, 120, 110) if y % 8 == 0 or x % 8 == 0 else (246, 238, 218))
    g.mat("steel", g.speck((84, 88, 96), 0.1, True))
    g.mat("white", g.speck((255, 255, 255), 0.04))
    g.mat("ink", g.speck((180, 30, 30), 0.05))
    g.tinted |= {"vein", "lava"}
    F = "frame"
    # --- layers along the fore-end, broken in the middle and shifted
    for z0, z1, d in ((-14.6, -9.8, 0.0), (-9.3, -4.6, 0.5), (-4.1, 0.6, 0.15)):
        for i, m in enumerate(("rock2", "clay", "sand", "rock")):
            y = 5.2 + i * 1.15 + d
            g.both(F, m, 1.35, y, z0, 1.75 + 0.12 * ((i * 5) % 3), y + 1.15, z1)
        g.both(F, "moss", 1.3, 9.8 + d, z0 + 0.3, 1.9, 10.1 + d, z1 - 0.3)
    for z in (-9.75, -4.55):
        g.both("vein", "white", 1.3, 5.4, z, 1.66, 9.9, z + 0.42)
    # --- the seismograph on the left: the drum lies across, its middle 3.7, 10.4, -0.4 (drawn apart: it turns)
    g.box(F, "steel", 1.3, 8.2, -1.6, 5.5, 8.6, 2.4)
    g.box(F, "brass", 1.2, 8.05, 2.2, 5.6, 8.7, 2.5)
    for x in (1.75, 5.3):
        g.box(F, "brass", x, 8.6, -0.8, x + 0.25, 10.8, 0.0)
    g.box(F, "brass", 3.45, 8.6, 1.7, 3.95, 9.6, 2.1)
    D = "drum"                      # about its axle, along x
    for a, b in ((1.0, 0.41), (0.41, 1.0), (0.76, 0.76)):
        g.box(D, "paper", -1.55, -1.25 * a, -1.25 * b, 1.55, 1.25 * a, 1.25 * b)
    g.box(D, "steel", -1.75, -0.15, -0.15, 1.75, 0.15, 0.15)
    g.box("needle", "steel", -0.07, 0, -0.07, 0.07, 2.5, 0.07)
    g.box("needle", "ink", -0.14, 2.3, -0.3, 0.14, 2.65, 0.1)
    for y in (3.0, 6.0):
        g.both("mag", "clay", 0.92, y, 4.0, 1.1, y + 0.8, 10.8)
    # --- in the world: three slabs of ground that are pushed up, feet at the origin, higher at the back (-z)
    for i, (w, h, t) in enumerate(((5.0, 7.0, 3.6), (3.6, 10.0, 2.8), (6.2, 4.6, 4.4))):
        p = "slab%d" % i
        g.box(p, "rock2", -w, -3, -t, w, h * 0.45, t)
        g.box(p, "clay", -w * 0.92, h * 0.45, -t, w * 0.96, h * 0.7, t * 0.8)
        g.box(p, "rock", -w * 0.8, h * 0.7, -t * 0.95, w * 0.7, h, t * 0.5)
        g.box(p, "moss", -w * 0.78, h, -t * 0.9, w * 0.5, h + 0.5, t * 0.4)
    g.box("lava", "white", -1.0, 0, -5.8, 1.0, 0.3, 5.8)
    g.box("chunk", "rock", -1.2, -1.0, -1.1, 1.2, 1.0, 1.1)
    g.box("chunk", "clay", -0.7, -1.3, -0.8, 0.9, 1.2, 0.7)
    g.write()


def exit_wound():
    """M95: a door. Shut while there is nowhere to go; the sign above it is lit while there is."""
    g = Gun("exit_wound", 95)
    g.mat("green", g.speck((26, 134, 78), 0.06))
    g.mat("green2", g.speck((18, 98, 58), 0.08))
    g.mat("steel", g.speck((196, 204, 202), 0.06, True))
    g.mat("dark", g.speck((40, 48, 48), 0.1))
    g.mat("white", g.speck((250, 255, 250), 0.03))
    g.mat("red", g.speck((214, 36, 44), 0.08))
    g.mat("beyond", lambda x, y: (190 + y, 255, 214 + y))
    g.mat("hazard", lambda x, y: (246, 206, 50) if (x + y) // 6 % 2 else (34, 36, 34))
    g.mat("signon", lambda x, y: (24, 168, 90))
    F = "frame"
    # --- the bracket on the left that carries the door: its foot at 4.4, 7.6, -3.4
    g.box(F, "steel", 1.4, 7.1, -4.2, 6.3, 7.6, -2.4)
    g.box(F, "hazard", 2.5, 7.15, -2.5, 6.3, 7.55, -2.28)
    for z in (-11.0, -8.0, -5.0):
        g.both(F, "green", 1.45, 6.0, z, 1.75, 9.4, z + 2.2)
        g.both(F, "white", 1.5, 7.3, z + 0.5, 1.85, 8.1, z + 1.7)
    g.both(F, "hazard", 1.45, 9.4, -11.2, 1.7, 9.8, -2.6)
    for y in (3.0, 5.4):
        g.both("mag", "green", 0.95, y, 8.4, 1.12, y + 0.8, 15.6)
    # --- the door, 16 wide and 30 high, foot at the origin, seen from +z
    D = "post"
    for s0, s1 in ((-9.4, -7.4), (7.4, 9.4)):
        g.box(D, "steel", s0, 0, -1.4, s1, 30, 1.4)
    g.box(D, "steel", -9.4, 28, -1.4, 9.4, 30, 1.4)
    g.box(D, "hazard", -7.4, 0, -1.2, 7.4, 0.6, 1.2)
    # the leaf, from its hinge (x 0) to the right
    L = "leaf"
    g.box(L, "green", 0, 0.8, -0.6, 14.6, 27.8, 0.6)
    g.box(L, "green2", 1.4, 3.0, -0.75, 13.2, 11.0, 0.75)
    g.box(L, "white", 4.0, 16.0, -0.75, 10.6, 24.6, 0.75)
    g.box(L, "dark", 4.6, 16.6, -0.85, 10.0, 24.0, 0.85)
    g.box(L, "steel", 1.0, 12.6, -1.3, 13.6, 14.0, 1.3)
    g.box("beyond", "beyond", -7.4, 0.6, -0.3, 7.4, 28, 0.3)
    # the sign above it: a little figure that runs through a door
    S = "sign"
    g.box(S, "dark", -8.6, 0, -1.0, 8.6, 7.6, 0.8)
    G = "lamp"
    g.box(G, "signon", -8.0, 0.6, 0.7, 8.0, 7.0, 1.0)
    g.box(G, "white", 2.6, 1.0, 0.9, 6.8, 6.6, 1.15)
    g.box(G, "signon", 3.5, 1.0, 1.0, 5.9, 5.8, 1.25)
    g.box(G, "white", -0.6, 5.2, 0.9, 0.6, 6.4, 1.2)            # head
    g.box(G, "white", -1.4, 3.0, 0.9, -0.2, 5.4, 1.2, ("z", -22.5, (-0.8, 4.2, 1)))
    g.box(G, "white", -0.6, 4.2, 0.9, 1.5, 4.8, 1.2)
    g.box(G, "white", -3.2, 4.4, 0.9, -1.0, 5.0, 1.2, ("z", 22.5, (-1.0, 4.7, 1)))
    g.box(G, "white", -1.4, 2.6, 0.9, 1.0, 3.3, 1.2, ("z", -22.5, (-1.0, 3.0, 1)))
    g.box(G, "white", -3.4, 1.6, 0.9, -1.2, 2.2, 1.2, ("z", 22.5, (-1.2, 2.2, 1)))
    for i in range(3):
        g.box(G, "white", -7.2 + i * 1.3, 2.2, 0.9, -6.4 + i * 1.3, 5.4, 1.15)
    # shreds of the red seam that is left behind
    g.box("shred", "red", -1.4, -0.12, -0.5, 1.4, 0.12, 0.5)
    g.write()


PARTS = [bullet_garden, kaleidoscope, horde_roller, black_hole, faultline, exit_wound]

ROUGH = {
    "bullet_garden_shoot": (110, 520, 0.14, 1.0), "kaleidoscope_shoot": (300, 1200, 0.1, 0.6), "horde_roller_shoot": (90, 320, 0.35, 0.5),
    "black_hole_shoot": (60, 180, 0.5, 0.3), "faultline_shoot": (45, 380, 0.6, 1.2), "exit_wound_shoot": (55, 520, 0.5, 1.1),
    **{g + "_draw": (120, 420, 0.4, 0.4) for g in GUNS},
    "bullet_garden_reload_empty": (150, 320, 0.7, 0.8), "bullet_garden_reload_tactical": (150, 320, 0.6, 0.8),
    "horde_roller_reload_empty": (200, 420, 0.5, 0.6), "horde_roller_reload_tactical": (200, 420, 0.5, 0.6),
    "black_hole_reload_empty": (80, 260, 0.5, 0.5), "black_hole_reload_tactical": (80, 260, 0.4, 0.5),
    "faultline_reload_empty": (70, 240, 0.6, 1.0), "faultline_reload_tactical": (70, 240, 0.5, 1.0),
    "exit_wound_reload_empty": (140, 300, 0.5, 0.8), "exit_wound_reload_tactical": (140, 300, 0.4, 0.8),
}
WORLD = {
    "wonder_plant": ((900, 500, 0.07, 0.6), "A bullet takes root"), "wonder_bloom": ((500, 1500, 0.12, 0.5), "A flower shoots"), "wonder_harvest": ((520, 1040, 0.5, 0.2), "A garden wakes"),
    "wonder_facet": ((880, 1760, 0.35, 0.1), "A pattern unfolds"),
    "wonder_gum": ((140, 420, 0.3, 0.3), "A gumball rolls"), "wonder_stick": ((300, 180, 0.12, 0.4), "Something is stuck"), "wonder_gumpop": ((90, 700, 0.4, 1.1), "Bubble gum pops"),
    "wonder_orb": ((50, 110, 0.6, 0.2), "A black hole drifts"), "wonder_collapse": ((300, 40, 0.4, 0.5), "A black hole closes"),
    "wonder_rupture": ((40, 160, 0.6, 1.3), "The ground splits"), "wonder_rumble": ((45, 120, 0.25, 1.2), "Rock breaks"), "wonder_upheaval": ((35, 200, 0.7, 1.4), "The ground heaves"),
    "wonder_door": ((420, 640, 0.35, 0.4), "A way out opens"), "wonder_noexit": ((220, 180, 0.25, 0.5), "No way out"), "wonder_exit": ((160, 1400, 0.45, 0.8), "Someone leaves"),
}
TEXT = {
    "bullet_garden": ("Bullet Garden", "bullets that miss grow into flowers; reload, and every flower shoots at a monster it can see."),
    "kaleidoscope": ("Kaleidoscope", "keep firing: more and more coloured streams turn around the first one."),
    "horde_roller": ("Horde Roller", "a ball of bubble gum rolls off, picks up monsters, swells, and pops."),
    "black_hole": ("Black Hole", "slow dark balls that drag the crowd into the line they fly."),
    "faultline": ("Faultline", "where it hits, the ground splits open and the crack runs on."),
    "exit_wound": ("Exit Wound", "crouch and fire to mark a way out; the next standing shot takes you there as the bolt closes."),
}
