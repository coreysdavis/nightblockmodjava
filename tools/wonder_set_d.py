"""The fourth set of wonder weapons (0.120.0): Switchboard, Overclock, Centipede, Rainmaker, Midas Touch, Metronome.
GUNS and the sounds are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math, os, random
from PIL import Image
from make_wonder_parts import Gun, OUT
from wonder_set_c import PISTOL, RIFLE, shot

GUNS = {
    "switchboard": dict(
        RIFLE, base="m4a1", kind="rifle", reload=({"empty": 1.87, "tactical": 1.4}, {"empty": 2.2, "tactical": 1.87}),
        draw=0.3, put_away=0.43, aim=0.16, sprint=0.18, weight=3.4,
        rpm=600, modes=["auto", "semi"], mag=30, ammo="tacz:556x45",
        bullet=shot(8, 250), inaccuracy=dict(stand=1.8, move=2.2, sneak=1.2, lie=0.9, aim=0.1), recoil=(0.4, 0.15),
        palette=dict(body=(40, 38, 44), trim=(188, 146, 74), grip=(98, 58, 34), core=(64, 60, 66), glow=(92, 255, 138)),
        clean=True, arms=5, plain_mag=True, tracer="#5CFF8A", particle=None, flash_scale=0.6,
        attachments=["scope", "stock", "laser", "grip", "muzzle", "extended_mag"],
        tags=["scope_scope", "scope_sight", "muzzle", "extended_mag", "grip", "bayonet_ar", "stock", "ammo_mod_no_he", "ar_laser", "pistol_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "overclock": dict(
        RIFLE, base="vector45", kind="smg", state_machine="tacz:vector45_state_machine",
        reload=({"empty": 2.03, "tactical": 1.67}, {"empty": 2.47, "tactical": 2.2}),
        draw=0.37, put_away=0.27, aim=0.08, sprint=0.2, weight=2.8,
        rpm=750, modes=["auto", "semi"], mag=50, ammo="tacz:45acp",
        bullet=shot(7, 260), inaccuracy=dict(stand=2.2, move=2.6, sneak=1.6, lie=1.2, aim=0.3), recoil=(0.16, 0.12),
        palette=dict(body=(54, 58, 68), trim=(196, 112, 62), grip=(30, 32, 38), core=(92, 98, 112), glow=(90, 190, 255)),
        clean=True, arms=3, plain_mag=True, tracer="#4AB4FF", particle=None, flash_scale=0.5,
        attachments=["scope", "stock", "grip", "muzzle", "laser", "extended_mag"],
        tags=["scope_sight", "scope_scope", "muzzle", "pistol_muzzle", "light_extended_mag", "stock", "grip_vertical", "ammo_mod_no_he", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "centipede": dict(
        RIFLE, base="p90", kind="smg", reload=({"empty": 2.45, "tactical": 2.01}, {"empty": 3.04, "tactical": 2.71}),
        draw=0.75, put_away=0.38, aim=0.12, sprint=0.15, weight=2.2,
        rpm=700, modes=["auto"], mag=50, ammo="tacz:57x28", data_extra={"builtin_attachments": {"scope": "tacz:sight_p90"}},
        bullet=shot(5, 120), inaccuracy=dict(stand=1.0, move=1.2, sneak=0.8, lie=0.8, aim=0.2), recoil=(0.1, 0.08),
        palette=dict(body=(104, 36, 28), trim=(166, 82, 34), grip=(56, 24, 26), core=(214, 140, 50), glow=(255, 122, 42)),
        clean=True, arms=7, plain_mag=True, tracers=-1, tracer="#FF7A2A", particle=None, flash_scale=0.35,
        attachments=["scope", "muzzle", "laser"], tags=["p90_scope", "pistol_sight", "muzzle", "pistol_muzzle", "ammo_mod_no_he", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "rainmaker": dict(
        RIFLE, base="aa12", kind="shotgun", bolt="open_bolt", reload=({"empty": 3.0, "tactical": 2.3}, {"empty": 3.65, "tactical": 2.95}),
        draw=0.55, put_away=0.6, aim=0.2, sprint=0.21, weight=4.4,
        rpm=130, modes=["semi"], mag=8, ammo="tacz:12g",
        bullet=shot(14, 70, life=0.12, amount=6, knockback=0.5), inaccuracy=dict(stand=8, move=8, sneak=7, lie=7, aim=6), recoil=(1.8, 0.4),
        palette=dict(body=(72, 88, 112), trim=(182, 112, 68), grip=(46, 54, 68), core=(96, 158, 148), glow=(56, 216, 232)),
        worn=True, arms=8, plain_mag=True, tracers=-1, tracer="#7AB8FF", particle=None, flash_scale=1.0,
        attachments=["scope", "extended_mag", "grip"], tags=["scope_sight", "scope_scope", "extended_mag", "grip", "ammo_mod_no_he"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "midas_touch": dict(
        PISTOL, base="deagle_golden", state_machine="tacz:deagle_state_machine",
        reload=({"empty": 1.67, "tactical": 1.2}, {"empty": 2.0, "tactical": 1.64}),
        draw=0.35, put_away=0.33, aim=0.2, sprint=0.1, weight=1.8,
        rpm=260, modes=["semi"], mag=9, ammo="tacz:357mag",
        bullet=shot(20, 200, pierce=1), inaccuracy=dict(stand=1.2, move=1.6, sneak=0.8, lie=0.6, aim=0.05), recoil=(2.2, 0.4),
        palette=dict(body=(236, 230, 214), trim=(240, 190, 66), grip=(196, 142, 40), core=(255, 212, 92), glow=(255, 200, 64)),
        clean=True, arms=8, plain_mag=True, tracer="#FFD24A", particle=None, flash_scale=0.9,
        attachments=["scope", "muzzle", "extended_mag", "laser"], tags=["deagle_sight", "deagle_exclusive", "light_extended_mag", "ammo_mod", "pistol_laser", "scope_lowsight"], own_sounds=("reload_empty", "reload_tactical", "draw")),
    "metronome": dict(
        RIFLE, base="aug", kind="rifle", reload=({"empty": 2.63, "tactical": 1.42}, {"empty": 3.0, "tactical": 2.25}),
        draw=0.43, put_away=0.33, aim=0.2, sprint=0.2, weight=3.0,
        rpm=300, modes=["semi"], mag=24, ammo="tacz:556x45", data_extra={"builtin_attachments": {"scope": "tacz:scope_aug_default"}},
        bullet=shot(12, 300), inaccuracy=dict(stand=1.0, move=1.4, sneak=0.6, lie=0.5, aim=0.05), recoil=(0.8, 0.2),
        palette=dict(body=(58, 26, 24), trim=(214, 170, 84), grip=(24, 20, 24), core=(238, 230, 208), glow=(255, 210, 74)),
        clean=True, arms=4, plain_mag=True, tracer="#FFD24A", particle=None, flash_scale=0.8,
        attachments=["scope", "muzzle", "extended_mag", "laser"], tags=["muzzle", "extended_mag", "bayonet_ar", "aug_scope", "ammo_mod_no_he", "ar_laser"], own_sounds=("reload_empty", "reload_tactical", "draw")),
}


def disc(g, part, mat, cx, cy, z0, z1, r):
    """A round plate that faces the shooter."""
    for a, b in ((1.0, 0.41), (0.41, 1.0), (0.75, 0.75)):
        g.box(part, mat, cx - a * r, cy - b * r, z0, cx + a * r, cy + b * r, z1)


def switchboard():
    """M4A1: a telephone exchange. A board with jacks on the left, a dial, a receiver on its cradle; and the call box."""
    g = Gun("switchboard", 4)
    g.mat("walnut", g.speck((112, 64, 36), 0.12, True))
    g.mat("dark", g.speck((66, 36, 24), 0.12, True))
    g.mat("brass", g.speck((214, 166, 82), 0.09))
    g.mat("bakelite", g.speck((34, 32, 38), 0.16))
    g.mat("hole", g.speck((10, 9, 12), 0.1))
    g.mat("ivory", g.speck((244, 234, 206), 0.03))
    g.mat("white", g.speck((255, 255, 255), 0.04))
    g.mat("bell", g.speck((238, 196, 108), 0.05))
    g.mat("lamp", g.glow((230, 255, 220), (92, 255, 138)))
    g.tinted |= {"lamp", "plug"}
    F = "frame"
    # --- the board: a walnut plate edged in brass, two rows of jacks
    g.box(F, "walnut", 1.0, 7.3, -8.4, 1.6, 10.9, 0.2)
    g.box(F, "brass", 0.95, 10.9, -8.5, 1.72, 11.1, 0.3)
    g.box(F, "brass", 0.95, 7.1, -8.5, 1.72, 7.3, 0.3)
    for z in (-8.5, 0.15):
        g.box(F, "brass", 0.95, 7.1, z, 1.72, 11.1, z + 0.2)
    for i in range(5):
        z = -1.0 - i * 1.55
        for y in (9.1, 8.0):
            g.box(F, "brass", 1.55, y - 0.36, z - 0.36, 1.7, y + 0.36, z + 0.36)
            g.box(F, "hole", 1.66, y - 0.2, z - 0.2, 1.73, y + 0.2, z + 0.2)
        g.box(F, "ivory", 1.58, 9.62, z - 0.45, 1.66, 9.8, z + 0.45)
        g.box(F, "brass", 1.55, 10.05, z - 0.34, 1.68, 10.65, z + 0.34)
    # --- the dial's bracket; its middle is 2.55, 8.9
    g.box(F, "bakelite", 1.0, 8.1, 0.3, 2.6, 9.7, 0.8)
    disc(g, F, "bakelite", 2.55, 8.9, 0.55, 0.95, 1.75)
    disc(g, F, "brass", 2.55, 8.9, 0.5, 0.85, 1.9)
    D = "dial"
    disc(g, D, "ivory", 0, 0, 0.0, 0.16, 1.5)
    disc(g, D, "brass", 0, 0, 0.14, 0.3, 0.55)
    for k in range(9):
        a = math.radians(30 + k * 33)
        x, y = math.sin(a) * 1.05, math.cos(a) * 1.05
        g.box(D, "hole", x - 0.19, y - 0.19, 0.12, x + 0.19, y + 0.19, 0.2)
    g.box(D, "brass", 0.15, 1.2, 0.1, 0.35, 1.72, 0.34)
    # --- the receiver on the left of the handguard
    for z in (-14.9, -10.9):
        g.box(F, "brass", 1.2, 9.0, z - 0.2, 2.1, 9.4, z + 0.5)
        g.box(F, "bakelite", 1.5, 9.35, z - 0.75, 2.9, 10.3, z + 0.95)
        g.box(F, "bakelite", 1.7, 10.2, z - 0.55, 2.7, 10.9, z + 0.75)
        g.box(F, "brass", 1.8, 9.2, z - 0.45, 2.6, 9.4, z + 0.65)
    g.box(F, "bakelite", 1.85, 10.6, -14.6, 2.55, 11.15, -10.4)
    # its cord, coiled, to the board
    for i in range(7):
        g.box(F, "dark", 2.0 - 0.04 * i, 8.6 - 0.45 * math.sin(i / 6 * math.pi), -9.9 + i * 0.26, 2.4 - 0.04 * i, 9.1 - 0.45 * math.sin(i / 6 * math.pi), -9.76 + i * 0.26)
    g.box("lamp", "white", -0.05, -0.22, -0.24, 0.28, 0.22, 0.24)
    # a plug with its cord hanging from it, about the jack
    P = "plug"
    g.box(P, "white", 0.0, -0.17, -0.17, 0.5, 0.17, 0.17)
    g.box(P, "white", 0.45, -0.24, -0.24, 1.0, 0.24, 0.24)
    g.box(P, "white", 0.8, -1.1, -0.1, 1.0, 0.1, 0.1)
    g.box(P, "white", 0.62, -2.3, -0.1, 0.84, -1.0, 0.1)
    g.box("mag", "brass", -0.42, 3.0, -8.75, 0.42, 5.2, -8.55)
    for y in (2.6, 4.4):
        g.both("mag", "brass", 0.62, y, -7.6, 0.78, y + 0.3, -5.6)
    # --- the call box: it stands on the origin and speaks towards -z
    B = "post"
    g.box(B, "dark", -4.2, 0, -4.2, 4.2, 1.2, 4.2)
    g.box(B, "brass", -3.6, 1.2, -3.6, 3.6, 1.7, 3.6)
    g.box(B, "walnut", -2.6, 1.7, -2.4, 2.6, 15.5, 2.4)
    for y in (4.0, 13.8):
        g.box(B, "brass", -2.75, y, -2.55, 2.75, y + 0.5, 2.55)
    for i in range(3):
        for s in (-1.4, 0, 1.4):
            y = 6.0 + i * 1.9
            g.box(B, "brass", s - 0.5, y, -2.62, s + 0.5, y + 1.0, -2.3)
            g.box(B, "hole", s - 0.26, y + 0.24, -2.7, s + 0.26, y + 0.76, -2.5)
    g.box(B, "walnut", -3.2, 15.5, -3.0, 3.2, 24.0, 2.8)
    g.box(B, "brass", -3.4, 23.8, -3.2, 3.4, 24.4, 3.0)
    g.box(B, "brass", -3.4, 15.2, -3.2, 3.4, 15.7, 3.0)
    g.box(B, "brass", -0.4, 24.4, -0.4, 0.4, 25.4, 0.4)
    g.box(B, "lamp", -0.8, 25.4, -0.8, 0.8, 26.8, 0.8)
    disc(g, B, "ivory", 0, 19.6, 2.7, 3.0, 2.2)
    disc(g, B, "brass", 0, 19.6, 2.9, 3.2, 0.9)
    g.box(B, "bakelite", -4.6, 17.0, -0.8, -3.2, 21.6, 0.8)
    g.box(B, "bakelite", -5.0, 16.6, -1.1, -3.6, 18.0, 1.1)
    g.box(B, "bakelite", -5.0, 20.6, -1.1, -3.6, 22.0, 1.1)
    H = "horn"
    for i, (z0, z1, r) in enumerate(((-4.4, -2.6, 1.0), (-6.0, -4.4, 1.5), (-7.4, -6.0, 2.1), (-8.4, -7.4, 2.8))):
        q, tt = r * 0.45, 0.35
        for x0, y0, x1, y1 in ((-q, r - tt, q, r), (-q, -r, q, -r + tt), (-r, -q, -r + tt, q), (r - tt, -q, r, q)):
            g.box(H, "bell" if i == 3 else "brass", x0, y0, z0, x1, y1, z1)
        d = (r + q) / 2 - 0.1
        for sx in (-1, 1):
            for sy in (-1, 1):
                g.box(H, "bell" if i == 3 else "brass", sx * d - 0.42 * r, sy * d - tt / 2, z0, sx * d + 0.42 * r, sy * d + tt / 2, z1, ("z", -45 * sx * sy, (sx * d, sy * d, z0)))
    g.box(H, "lamp", -0.5, -0.5, -4.6, 0.5, 0.5, -4.2)
    for a, b in ((1.3, 0.6), (0.6, 1.3), (1.0, 1.0)):
        g.box("bell", "bell", -a, 0, -b, a, 1.5, b)
    g.box("bell", "bell", -0.6, 1.4, -0.6, 0.6, 2.0, 0.6)
    g.write()


def overclock():
    """Vector .45: copper and coolant. A fan, fins, tubes, a bar of light for the heat, three coils before the muzzle."""
    g = Gun("overclock", 45)
    g.mat("copper", g.speck((206, 116, 66), 0.08, True))
    g.mat("steel", g.speck((170, 178, 192), 0.07))
    g.mat("dark", g.speck((34, 36, 44), 0.12))
    g.mat("black", g.speck((16, 16, 22), 0.1))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.mat("yellow", lambda x, y: (236, 190, 40) if (x + y) % 10 < 5 else (28, 28, 32))
    g.tinted |= {"tube", "bar"}
    F = "frame"
    # --- the cooler on the left: a frame, a hub; the fan's middle is 1.75, 9.0, -3.0
    for y in (6.5, 11.2):
        g.box(F, "dark", 0.7, y, -5.5, 2.1, y + 0.3, -0.5)
    for z in (-5.5, -0.8):
        g.box(F, "dark", 0.7, 6.5, z, 2.1, 11.5, z + 0.3)
    g.box(F, "black", 0.75, 6.7, -5.3, 1.0, 11.3, -0.7)
    for y in (6.65, 11.05):
        for z in (-5.35, -0.95):
            g.box(F, "steel", 2.05, y, z, 2.16, y + 0.3, z + 0.3)
    N = "fan"
    for a in (-22.5, 22.5):
        g.box(N, "copper", 0.0, -2.1, -0.36, 0.14, 2.1, 0.36, ("x", a, (0, 0, 0)))
        g.box(N, "copper", 0.0, -0.36, -2.1, 0.14, 0.36, 2.1, ("x", a, (0, 0, 0)))
    g.box(N, "steel", -0.1, -0.6, -0.6, 0.3, 0.6, 0.6)
    g.box(N, "copper", 0.28, -0.3, -0.3, 0.36, 0.3, 0.3)
    # --- fins of copper along the upper
    for i in range(9):
        z = -9.6 + i * 1.02
        g.both(F, "copper", 0.7, 11.7, z, 1.75, 13.3, z + 0.32)
    g.both(F, "steel", 0.7, 12.3, -9.7, 1.5, 12.6, -0.9)
    # --- tubes: along, down and round to the cooler
    T = "tube"
    g.both(T, "white", 0.85, 13.35, -9.8, 1.25, 13.7, 2.2)
    g.box(T, "white", 0.85, 11.4, 1.9, 1.25, 13.6, 2.25)
    g.box(T, "white", 1.2, 7.4, -6.6, 1.55, 11.9, -6.25)
    g.box(T, "white", 1.2, 7.4, -6.6, 1.55, 7.75, -5.5)
    g.box(T, "white", 1.2, 10.4, -0.5, 1.55, 10.75, 1.4)
    g.both(T, "white", 0.42, 10.6, -11.4, 0.6, 10.8, -10.3)
    for z in (-9.0, -4.0, 1.0):
        g.both(F, "steel", 0.75, 13.25, z, 1.35, 13.8, z + 0.4)
    # --- the bar the shooter reads: its housing; the lights are set in by WonderFeatsLooks
    g.box(F, "dark", 1.75, 8.25, 2.0, 2.95, 14.4, 2.55)
    g.box(F, "copper", 1.65, 8.05, 1.95, 3.05, 8.3, 2.7)
    g.box(F, "copper", 1.65, 14.35, 1.95, 3.05, 14.6, 2.7)
    g.box(F, "steel", 0.6, 12.4, 2.1, 1.8, 12.8, 2.5)
    g.box("bar", "white", -0.42, 0.0, -0.04, 0.42, 0.44, 0.12)
    # --- a coil about the origin, facing along z
    r, q, t = 1.25, 0.56, 0.3
    for x0, y0, x1, y1 in ((-q, r - t, q, r), (-q, -r, q, -r + t), (-r, -q, -r + t, q), (r - t, -q, r, q)):
        g.box("coil", "copper", x0, y0, -0.18, x1, y1, 0.18)
    d = (r + q) / 2 - 0.08
    for sx in (-1, 1):
        for sy in (-1, 1):
            g.box("coil", "steel", sx * d - 0.5, sy * d - 0.13, -0.24, sx * d + 0.5, sy * d + 0.13, 0.24, ("z", -45 * sx * sy, (sx * d, sy * d, 0)))
    g.both(F, "yellow", 0.72, 6.6, -0.2, 0.86, 7.6, 1.2)
    g.both("mag", "copper", 0.56, 6.2, -4.6, 0.72, 6.5, -2.4)
    g.write()


def centipede():
    """P90: chitin. Plates down its sides, legs that run, jaws and feelers at the muzzle; and the animal that comes out."""
    g = Gun("centipede", 90)
    g.mat("shell", g.speck((124, 38, 26), 0.13))
    g.mat("ridge", g.speck((78, 22, 22), 0.14))
    g.mat("belly", g.speck((206, 132, 52), 0.1))
    g.mat("leg", g.speck((232, 164, 58), 0.1, True))
    g.mat("tip", g.speck((58, 22, 18), 0.12))
    g.mat("fang", g.speck((36, 18, 20), 0.14))
    g.mat("hot", g.glow((255, 236, 150), (255, 110, 30)))
    g.mat("white", g.speck((255, 255, 255), 0.04))
    g.tinted |= {"eyes"}
    F = "frame"
    # --- plates that overlap from front to back
    for i in range(8):
        z = -1.6 + i * 1.95
        up = 0.12 * (i % 2)
        g.both(F, "shell", 1.0, 8.9, z, 1.75 + up * 0.5, 10.1 + up, z + 1.75)
        g.both(F, "ridge", 1.0, 9.0, z + 1.65, 1.62, 9.95, z + 2.0)
        g.both(F, "belly", 1.0, 8.3, z + 0.2, 1.55, 8.95, z + 1.6)
        g.both(F, "ridge", 1.6, 9.5, z + 0.5, 1.95, 9.75, z + 1.2)
    # --- the head round the muzzle
    g.box(F, "shell", -1.7, 8.7, -5.4, 1.7, 9.9, -2.6)
    g.both(F, "shell", 0.75, 7.0, -5.6, 1.7, 8.8, -2.8)
    g.box(F, "ridge", -1.2, 9.8, -5.0, 1.2, 10.3, -3.0)
    g.box(F, "belly", -1.1, 6.6, -5.3, 1.1, 7.2, -3.0)
    g.both("eyes", "white", 1.55, 8.75, -4.7, 1.85, 9.5, -3.8)
    g.both("eyes", "white", 1.0, 9.6, -5.55, 1.45, 9.95, -5.3)
    # --- a tail of two spikes at the butt
    for y in (9.6, 5.2):
        g.both(F, "shell", 0.6, y - 0.4, 16.6, 1.3, y + 0.5, 18.4)
        g.both(F, "fang", 0.75, y - 0.15, 18.2, 1.1, y + 0.25, 20.2, ("y", 22.5, (0.9, y, 18.2)))
    # --- a leg out to the left, from the origin
    L = "gun_leg"
    g.box(L, "leg", 0.0, -0.22, -0.2, 1.3, 0.14, 0.2, ("z", 22.5, (0, 0, 0)))
    g.box(L, "leg", 1.05, -1.2, -0.16, 1.4, 0.55, 0.16)
    g.box(L, "tip", 1.1, -2.1, -0.11, 1.32, -1.1, 0.11)
    # --- a feeler, forward and up from the origin
    A = "feeler"
    for i in range(6):
        g.box(A, "leg" if i % 2 else "tip", -0.12 + 0.01 * i, -0.12 + 0.02 * i * i, -1.35 * (i + 1), 0.12 - 0.01 * i, 0.14 + 0.02 * i * i, -1.35 * i)
    M = "mandible"
    g.box(M, "fang", 0.0, -0.4, -1.8, 0.7, 0.4, 0.3)
    g.box(M, "fang", -0.3, -0.3, -3.1, 0.4, 0.3, -1.6, ("y", 22.5, (0.2, 0, -1.7)))
    g.box(M, "belly", 0.15, -0.44, -1.2, 0.5, 0.44, 0.0)
    for i in range(6):
        g.both("mag", "belly", 0.95, 9.9, 0.2 + i * 1.7, 1.2, 10.12, 0.9 + i * 1.7)
    # --- the animal: its middle is the origin, it goes towards -z; a joint is half a block long
    J = "joint"
    g.box(J, "shell", -3.3, 0.2, -4.2, 3.3, 2.4, 3.4)
    g.box(J, "ridge", -2.6, 2.2, -3.4, 2.6, 3.1, 2.8)
    g.box(J, "ridge", -0.5, 3.0, -2.6, 0.5, 3.7, 2.4)
    g.box(J, "shell", -3.7, 0.6, 1.4, 3.7, 2.0, 4.4)
    g.box(J, "belly", -2.7, -1.6, -3.8, 2.7, 0.4, 3.8)
    g.both("joint_glow", "hot", 3.2, 0.9, -2.0, 3.5, 1.7, 0.6)
    H = "head"
    g.box(H, "shell", -3.6, -0.6, -4.6, 3.6, 2.6, 3.6)
    g.box(H, "ridge", -2.6, 2.4, -3.8, 2.6, 3.4, 3.0)
    g.box(H, "belly", -2.8, -2.0, -3.6, 2.8, -0.4, 3.2)
    g.box(H, "shell", -2.4, -0.2, -5.6, 2.4, 1.8, -4.4)
    for s in (-1, 1):
        for i in range(5):
            x = s * (1.3 + 0.75 * i)
            g.box(H, "tip" if i % 2 else "leg", x - 0.4, 2.0 + 0.45 * i, -5.6 - 1.3 * i, x + 0.4, 2.7 + 0.45 * i, -4.2 - 1.3 * i)
    g.both("head_eyes", "hot", 1.7, 0.7, -5.0, 3.0, 2.0, -4.5)
    g.both("head_eyes", "hot", 3.5, 0.7, -4.2, 3.8, 1.8, -2.8)
    g.box("jaw", "fang", -0.2, -0.7, -2.6, 1.4, 0.7, 0.8)
    g.box("jaw", "fang", -1.6, -0.5, -4.6, 0.4, 0.5, -2.2, ("y", 22.5, (0, 0, -2.4)))
    E = "leg"
    g.box(E, "leg", 0.0, -0.4, -0.5, 4.0, 0.4, 0.5, ("z", 22.5, (0, 0, 0)))
    g.box(E, "leg", 3.1, -2.6, -0.4, 3.9, 1.7, 0.4)
    g.box(E, "tip", 3.25, -4.8, -0.28, 3.75, -2.4, 0.28)
    g.write()


def rainmaker():
    """AA-12: a weather station. A vane, a barometer, a rain glass, copper gutters and a gargoyle's mouth for a muzzle."""
    g = Gun("rainmaker", 12)
    g.mat("copper", g.speck((190, 112, 68), 0.1))
    g.mat("green", g.speck((96, 162, 146), 0.12))
    g.mat("iron", g.speck((62, 74, 94), 0.13))
    g.mat("slate", g.speck((86, 102, 126), 0.12))
    g.mat("ivory", g.speck((240, 236, 218), 0.03))
    g.mat("ink", g.speck((34, 40, 62), 0.08))
    g.mat("red", g.speck((216, 48, 50), 0.06))
    g.mat("water", g.glow((190, 250, 255), (40, 176, 214)))
    g.mat("glass", g.speck((214, 240, 250), 0.02), 62)
    F = "frame"
    # --- gutters down both sides
    g.both(F, "copper", 1.0, 12.2, -15.95, 1.35, 13.0, 16.0)
    g.both(F, "green", 1.3, 12.0, -15.95, 1.9, 12.3, 5.0)
    g.both(F, "copper", 1.8, 12.0, -15.9, 2.05, 12.75, 5.0)
    for z in (-15.2, -10.4, -5.4, -0.4):
        g.both(F, "iron", 1.0, 11.8, z, 2.12, 13.05, z + 0.4)
    # --- the pole of the vane
    g.box(F, "iron", 2.42, 11.0, -11.7, 2.78, 12.9, -11.3)
    g.box(F, "iron", 1.0, 11.0, -11.7, 2.78, 11.35, -11.3)
    g.box(F, "copper", 2.2, 10.8, -11.9, 3.0, 11.1, -11.1)
    V = "vane"
    g.box(V, "copper", -0.12, 0.2, -3.0, 0.12, 0.44, 2.4)
    g.box(V, "red", -0.1, -0.2, -4.0, 0.1, 0.85, -2.9, ("x", 45, (0, 0.32, -3.4)))
    g.box(V, "green", -0.08, -0.3, 1.6, 0.08, 1.0, 3.0)
    # a small cock on top of it
    g.box(V, "copper", -0.14, 0.6, -0.9, 0.14, 1.6, 0.7)
    g.box(V, "copper", -0.12, 1.4, -1.2, 0.12, 2.2, -0.5)
    g.box(V, "red", -0.08, 2.1, -1.1, 0.08, 2.5, -0.6)
    g.box(V, "green", -0.1, 1.1, 0.5, 0.1, 2.3, 1.3, ("x", 22.5, (0, 1.2, 0.6)))
    g.box(V, "iron", -0.2, -0.2, -0.2, 0.2, 0.7, 0.2)
    # --- the barometer: its middle is 2.75, 9.1
    g.box(F, "iron", 1.0, 8.6, 3.7, 2.4, 9.6, 4.2)
    disc(g, F, "copper", 2.75, 9.1, 4.0, 4.5, 1.8)
    disc(g, F, "ivory", 2.75, 9.1, 4.4, 4.66, 1.5)
    for k in range(9):
        a = math.radians(-100 + k * 25)
        x, y = 2.75 + math.sin(a) * 1.18, 9.1 + math.cos(a) * 1.18
        g.box(F, "red" if k < 2 else "ink", x - 0.08, y - 0.08, 4.64, x + 0.08, y + 0.08, 4.7)
    g.box("needle", "ink", -0.07, -0.25, 0.0, 0.07, 1.1, 0.06)
    g.box("needle", "red", -0.15, -0.15, 0.04, 0.15, 0.15, 0.12)
    # --- the rain glass: its middle is 2.75, -1.4
    for y in (7.8, 12.5):
        g.box(F, "copper", 1.95, y, -2.2, 3.55, y + 0.35, -0.6)
    g.box(F, "iron", 1.0, 9.6, -1.7, 2.1, 10.0, -1.1)
    g.box(F, "copper", 1.9, 7.8, -2.25, 2.1, 12.8, -2.05)
    for i in range(6):
        g.box(F, "ivory", 2.12, 8.6 + i * 0.65, -0.72, 2.5 if i % 2 else 2.7, 8.68 + i * 0.65, -0.68)
    g.box("water", "water", -0.5, 0.0, -0.5, 0.5, 4.1, 0.5)
    g.box("glass", "glass", 2.1, 8.15, -2.05, 3.4, 12.5, -0.75)
    # --- the spout, drawn 12 further forward: a gargoyle's head
    S = "spout"
    g.both(S, "slate", 0.75, 8.6, -12.0, 1.5, 11.8, -8.4)
    g.box(S, "slate", -1.5, 11.3, -12.0, 1.5, 12.6, -8.4)
    g.box(S, "slate", -1.3, 8.0, -12.6, 1.3, 8.7, -8.8)
    g.both(S, "slate", 0.9, 12.3, -10.4, 1.4, 14.0, -9.6, ("z", -22.5, (1.1, 12.4, -10)))
    g.both(S, "water", 0.6, 11.6, -12.12, 1.15, 12.0, -11.9)
    g.box(S, "slate", -0.4, 10.9, -12.9, 0.4, 11.7, -11.9)
    for x in (-0.95, -0.35, 0.25, 0.85):
        g.box(S, "ivory", x - 0.12, 10.7, -12.05, x + 0.12, 11.35, -11.85)
        g.box(S, "ivory", x - 0.12, 8.65, -12.55, x + 0.12, 9.1, -12.35)
    g.both(S, "green", 1.45, 9.4, -11.4, 1.65, 10.8, -9.0)
    g.both("mag", "copper", 0.72, 2.2, -4.9, 0.9, 2.6, -1.6)
    g.both("mag", "copper", 0.72, 7.6, -4.4, 0.9, 8.0, -1.2)
    g.write()


def midas_touch():
    """Golden Deagle: a king's own. Laurels on white marble, a turning crown, a hand of gold under the barrel."""
    g = Gun("midas_touch", 79)
    g.mat("gold", g.speck((250, 196, 62), 0.08))
    g.mat("deep", g.speck((196, 134, 30), 0.1))
    g.mat("bright", g.speck((255, 236, 150), 0.04))
    g.mat("marble", lambda x, y: [int(v - 34 * max(0, math.sin((x * 0.9 + 3 * math.sin(y * 0.35)) * 0.42)) ** 9) for v in (244, 240, 230)])
    g.mat("vein", g.glow((255, 240, 170), (255, 190, 50)))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"ruby"}
    S = "slide"
    # --- laurels along both sides, from the muzzle back
    g.both(S, "deep", 0.78, 5.6, -1.2, 0.88, 5.75, 6.4)
    for i in range(7):
        z = -1.0 + i * 1.05
        g.both(S, "gold", 0.8, 5.72, z, 0.98, 6.05, z + 0.75, ("x", 22.5, (0.9, 5.75, z)))
        g.both(S, "bright", 0.8, 5.28, z + 0.3, 0.98, 5.6, z + 1.05, ("x", -22.5, (0.9, 5.6, z + 0.3)))
    g.box(S, "gold", -0.95, 6.45, 8.2, 0.95, 6.7, 9.2)
    # --- the crown about the origin
    C = "crown"
    r, q = 1.1, 0.46
    for x0, z0, x1, z1 in ((-q, r - 0.2, q, r), (-q, -r, q, -r + 0.2), (-r, -q, -r + 0.2, q), (r - 0.2, -q, r, q)):
        g.box(C, "gold", x0, 0.0, z0, x1, 0.5, z1)
        g.box(C, "deep", x0 * 1.02, -0.1, z0 * 1.02 if z0 < 0 else z0, x1 * 1.02, 0.02, z1 * 1.02)
    d = (r + q) / 2 - 0.06
    for sx in (-1, 1):
        for sz in (-1, 1):
            g.box(C, "gold", sx * d - 0.44, 0.0, sz * d - 0.1, sx * d + 0.44, 0.5, sz * d + 0.1, ("y", 45 * sx * sz, (sx * d, 0, sz * d)))
    for k in range(8):
        a = k * math.pi / 4
        x, z = math.sin(a) * 1.0, math.cos(a) * 1.0
        h = 1.25 if k % 2 == 0 else 0.9
        g.box(C, "gold", x - 0.12, 0.45, z - 0.12, x + 0.12, h, z + 0.12)
        g.box(C, "bright", x - 0.16, h, z - 0.16, x + 0.16, h + 0.26, z + 0.16)
    g.box("ruby", "white", -0.17, -0.12, -0.1, 0.17, 0.16, 0.06)
    F = "frame"
    # --- the hand: a cuff, the back of it, a finger that points
    g.box(F, "marble", -1.05, 2.0, 1.2, 1.05, 3.9, 2.6)
    g.box(F, "gold", -1.15, 1.9, 0.9, 1.15, 4.0, 1.3)
    g.box(F, "gold", -1.0, 2.15, -2.3, 1.0, 3.6, 1.0)
    g.box(F, "bright", -0.75, 2.05, -1.8, 0.75, 2.2, 0.6)
    g.box(F, "gold", -0.98, 2.9, -4.0, -0.46, 3.45, -2.2)
    g.box(F, "gold", -0.94, 2.95, -5.3, -0.5, 3.4, -3.9)
    g.box(F, "bright", -0.9, 3.38, -5.35, -0.54, 3.46, -4.7)
    g.box(F, "gold", 0.95, 2.4, -1.4, 1.5, 3.0, 0.6, ("y", -22.5, (1.0, 2.6, 0.6)))
    g.both(F, "vein", 0.88, 4.7, -2.6, 0.96, 4.8, 3.0)
    g.both(F, "marble", 0.62, 1.0, 6.2, 0.82, 4.0, 8.4)
    g.both(F, "gold", 0.6, 2.2, 6.8, 0.92, 3.0, 7.7)
    # a finger from the origin, curled down
    P = "finger"
    g.box(P, "gold", -0.23, -0.25, -1.2, 0.23, 0.25, 0.1)
    g.box(P, "gold", -0.21, -1.0, -1.25, 0.21, 0.1, -0.8)
    g.box(P, "bright", -0.17, -1.05, -1.3, 0.17, -0.6, -1.2)
    g.box("mag", "gold", -0.75, -0.9, 6.2, 0.75, -0.4, 9.0)
    # --- a shard, about the origin
    D = "shard"
    g.box(D, "gold", -2.0, -0.7, -1.2, 1.6, 0.8, 1.3, ("y", 22.5, (0, 0, 0)))
    g.box(D, "bright", -1.0, -1.1, -1.7, 1.9, 0.5, 0.7, ("z", 22.5, (0, 0, 0)))
    g.box(D, "deep", -1.5, -0.9, -0.4, 0.8, 0.6, 1.8)
    g.write()
    gilt()


def gilt():
    """What a statue is covered in: beaten gold, fine enough for any monster's skin."""
    r = random.Random(1849)
    n = 64
    big = [[r.uniform(-1, 1) for _ in range(9)] for _ in range(9)]
    im = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            u, v = x / 8, y / 8
            i, j, a, b = int(u), int(v), u % 1, v % 1
            k = (big[j][i] * (1 - a) + big[j][i + 1] * a) * (1 - b) + (big[j + 1][i] * (1 - a) + big[j + 1][i + 1] * a) * b
            k = 0.86 + 0.16 * k + r.uniform(-0.07, 0.07)
            if r.random() < 0.05:
                k += 0.22
            im.putpixel((x, y), tuple(max(0, min(255, int(c * k))) for c in (255, 200, 66)) + (255,))
    im.save(os.path.join(OUT, "textures", "misc", "wonder_gilt.png"))


def metronome():
    """AUG: black lacquer, brass and ivory. A metronome on the left with a swinging arm, piano keys along the stock, a fork."""
    g = Gun("metronome", 120)
    g.mat("wood", g.speck((104, 44, 30), 0.12, True))
    g.mat("dark", g.speck((44, 20, 20), 0.12, True))
    g.mat("brass", g.speck((224, 178, 88), 0.08))
    g.mat("ivory", g.speck((250, 244, 226), 0.025))
    g.mat("ebony", g.speck((22, 20, 26), 0.14))
    g.mat("steel", g.speck((206, 212, 224), 0.05))
    g.mat("red", g.speck((190, 30, 44), 0.06))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.tinted |= {"note"}
    F = "frame"
    # --- the metronome, low on the left so it never stands before the sight; its foot is at 5, 6.2
    def m(mat, x0, y0, z0, x1, y1, z1):
        g.box(F, mat, 5 + x0 * 0.72, 6.2 + y0 * 0.72, z0, 5 + x1 * 0.72, 6.2 + y1 * 0.72, z1)
    for i in range(8):
        w = 1.75 - 0.13 * i
        m("wood", -w, i * 0.72, -0.6, w, 0.72 + i * 0.72, 0.7)
    m("dark", -2.0, -0.3, -0.8, 2.0, 0.1, 1.2)
    m("brass", -0.9, 5.7, -0.5, 0.9, 5.95, 0.8)
    m("brass", -0.25, 5.9, -0.2, 0.25, 6.5, 0.4)
    for i in range(6):
        w = 1.2 - 0.12 * i
        m("ivory", -w, 1.2 + i * 0.7, 0.66, w, 1.9 + i * 0.7, 0.8)
        m("ebony", -0.3, 1.5 + i * 0.7, 0.78, 0.3, 1.58 + i * 0.7, 0.84)
    g.box(F, "brass", 1.0, 6.0, -0.3, 4.6, 6.35, 0.4)
    A = "arm"
    g.box(A, "steel", -0.08, -0.5, 0.0, 0.08, 4.8, 0.14)
    g.box(A, "brass", -0.42, 3.2, -0.04, 0.42, 4.0, 0.3)
    g.box(A, "red", -0.2, 3.45, 0.28, 0.2, 3.75, 0.36)
    g.box(A, "brass", -0.24, -0.24, -0.02, 0.24, 0.24, 0.26)
    # --- the keyboard on the left of the stock; the keys are set on it by WonderFeatsLooks
    g.box(F, "dark", 0.9, 9.3, 1.9, 2.9, 9.8, 12.1)
    g.box(F, "brass", 0.85, 9.75, 1.85, 1.1, 10.6, 12.15)
    for z in (1.7, 11.95):
        g.box(F, "wood", 0.9, 9.3, z, 2.95, 10.55, z + 0.3)
    g.box("key", "ivory", -0.25, 0.0, 0.03, 1.4, 0.32, 0.9)
    g.box("black", "ebony", -0.25, 0.3, 0.68, 0.65, 0.62, 1.2)
    # --- the staff the notes stand on, along the receiver
    for i in range(5):
        g.box(F, "brass", 1.2, 6.75 + i * 0.36, -12.4, 1.32, 6.82 + i * 0.36, -2.4)
    for z in (-12.5, -2.5):
        g.box(F, "brass", 0.5, 6.7, z, 1.36, 8.3, z + 0.16)
    N = "note"
    g.box(N, "white", -0.02, -0.2, -0.3, 0.16, 0.2, 0.26)
    g.box(N, "white", 0.02, 0.0, 0.14, 0.12, 1.4, 0.26)
    g.box(N, "white", 0.02, 1.0, 0.2, 0.12, 1.4, 0.7)
    # --- the fork at the muzzle, drawn 12 further forward
    K = "fork"
    g.box(K, "steel", -0.25, 9.35, -5.6, 0.25, 9.8, -2.2)
    g.box(K, "steel", -1.5, 8.6, -5.9, 1.5, 9.15, -5.35)
    g.both(K, "steel", 1.05, 8.6, -11.4, 1.5, 9.15, -5.8)
    g.both(K, "brass", 1.0, 8.52, -11.6, 1.55, 9.23, -11.0)
    for i in range(5):
        g.both("mag", "ivory", 0.6, 1.4 + i * 1.3, 8.6 - 0.12 * i, 0.78, 2.4 + i * 1.3, 11.0 - 0.12 * i)
    g.write()


PARTS = [switchboard, overclock, centipede, rainmaker, midas_touch, metronome]

ROUGH = {
    "switchboard_shoot": (130, 900, 0.13, 0.7), "overclock_shoot": (180, 760, 0.1, 0.4), "centipede_shoot": (90, 520, 0.09, 0.9),
    "rainmaker_shoot": (48, 210, 0.7, 0.9), "midas_touch_shoot": (80, 520, 0.7, 0.8), "metronome_shoot": (110, 620, 0.3, 0.6),
    **{g + "_draw": (120, 420, 0.4, 0.4) for g in GUNS},
}
WORLD = {
    "wonder_plug": ((160, 700, 0.35, 0.6), "A call box is plugged in"), "wonder_call": ((700, 1500, 0.1, 0.6), "A call is put through"),
    "wonder_spool": ((900, 260, 0.6, 0.15), "Something runs up"), "wonder_stream": ((180, 240, 0.42, 0.5), "A stream of energy"), "wonder_vent": ((90, 500, 0.7, 1.5), "Steam is let off"),
    "wonder_skitter": ((900, 1800, 0.25, 0.9), "Many legs"), "wonder_bite": ((160, 900, 0.12, 0.9), "Jaws snap"),
    "wonder_lob": ((420, 160, 0.4, 0.3), "Something goes up"), "wonder_rain": ((50, 120, 1.4, 1.2), "Thunder, and rain"), "wonder_drop": ((60, 420, 0.4, 1.3), "A bomb of rain bursts"),
    "wonder_gild": ((1400, 700, 0.8, 0.1), "A monster turns to gold"), "wonder_shatter": ((300, 2200, 0.7, 1.1), "A statue shatters"),
    "wonder_beat": ((1100, 1700, 0.05, 0.4), "A metronome ticks"), "wonder_hat": ((5000, 7000, 0.05, 1.2), "A beat"), "wonder_kick": ((45, 170, 0.22, 0.1), "A beat"),
    "wonder_bass": ((82, 86, 0.3, 0.02), "A bass"), "wonder_onbeat": ((523, 530, 0.35, 0.05), "On the beat"), "wonder_offbeat": ((90, 140, 0.12, 0.8), "Off the beat"),
    "wonder_chord": ((523, 540, 0.8, 0.05), "A chord rings out"),
}
TEXT = {
    "switchboard": ("Switchboard", "crouch and fire to put up a call box, three at most; your shots come out of the boxes."),
    "overclock": ("Overclock", "keep firing: it runs hotter and hotter until it is one stream that goes through everything."),
    "centipede": ("Centipede", "the bullets hang together in one long body that goes wherever you aim."),
    "rainmaker": ("Rainmaker", "aim at a place: a cloud gathers over it and rains bombs."),
    "midas_touch": ("Midas Touch", "what it kills turns to gold; shoot or knife the statue and it bursts into shards."),
    "metronome": ("Metronome", "fire on the beat, and reload on it too: every time makes the next shot stronger."),
}
