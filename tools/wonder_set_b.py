"""The second set of wonder weapons (0.103.0): Life Insurance, Ricochet Rabbit, Locust, Piledriver, Roadrunner, Echo Chamber.
GUNS and SOUNDS are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math
from make_wonder_parts import Gun, sorted3

PISTOL = dict(kind="pistol", player_animator="tacz:pistol_default.player_animation", hotbar=([-5, 13, -1], [-90, -35, 90]))
GUNS = {
    "life_insurance": dict(
        PISTOL, base="glock_17", reload=({"empty": 1.63, "tactical": 1.05}, {"empty": 1.88, "tactical": 1.5}),
        draw=0.32, put_away=0.35, aim=0.13, sprint=0.05, weight=1.2,
        rpm=380, modes=["semi"], mag=20, ammo="tacz:9mm",
        bullet=dict(life=1.0, bullet_amount=1, damage=9, speed=170, gravity=0.0, knockback=0.1, friction=0.0, pierce=1),
        inaccuracy=dict(stand=1.4, move=1.8, sneak=0.9, lie=0.7, aim=0.08), recoil=(0.7, 0.2),
        palette=dict(body=(38, 52, 104), trim=(214, 206, 184), grip=(96, 60, 36), core=(232, 224, 200), glow=(127, 196, 255)),
        clean=True, arms=4, plain_mag=True, tracer="#7FC4FF", particle=None, flash_scale=0.6,
        attachments=["scope", "extended_mag", "laser"], tags=["pistol_sight", "ammo_mod_no_he", "pistol_laser"], own_sounds=True),
    "ricochet_rabbit": dict(
        PISTOL, base="p320", reload=({"empty": 1.96, "tactical": 1.16}, {"empty": 2.48, "tactical": 1.98}),
        draw=0.4, put_away=0.28, aim=0.14, sprint=0.05, weight=1.1,
        rpm=340, modes=["semi"], mag=14, ammo="tacz:45acp",
        bullet=dict(life=1.0, bullet_amount=1, damage=12, speed=110, gravity=0.0, knockback=0.2, friction=0.0, pierce=2),
        inaccuracy=dict(stand=1.2, move=1.5, sneak=0.8, lie=0.6, aim=0.05), recoil=(1.4, 0.7),
        palette=dict(body=(238, 232, 226), trim=(246, 168, 196), grip=(150, 104, 78), core=(255, 160, 70), glow=(255, 150, 60)),
        clean=True, arms=5, plain_mag=True, tracer="#FF9A3C", particle=None, flash_scale=0.8,
        attachments=["scope", "extended_mag", "laser"], tags=["pistol_sight", "ammo_mod_no_he", "pistol_laser"], own_sounds=("draw",)),
    "locust": dict(
        PISTOL, base="cz75", reload=({"empty": 1.75, "tactical": 1.0}, {"empty": 2.15, "tactical": 1.45}),
        draw=0.3, put_away=0.3, aim=0.125, sprint=0.08, weight=1.1,
        rpm=820, modes=["auto", "semi"], mag=24, ammo="tacz:9mm",
        bullet=dict(life=0.8, bullet_amount=1, damage=5, speed=160, gravity=0.0, knockback=0.0, friction=0.0, pierce=1),
        inaccuracy=dict(stand=3.2, move=3.6, sneak=2.6, lie=2.2, aim=1.0), recoil=(0.35, 0.35),
        palette=dict(body=(74, 88, 34), trim=(150, 116, 40), grip=(52, 38, 24), core=(255, 196, 70), glow=(255, 176, 46)),
        worn=True, arms=6, plain_mag=True, tracer="#D8F060", particle=None, flash_scale=0.5,
        attachments=["scope", "extended_mag"], tags=["pistol_sight", "ammo_mod_no_he"], own_sounds=()),
    "piledriver": dict(
        PISTOL, base="deagle", state_machine="tacz:deagle_state_machine",
        reload=({"empty": 1.67, "tactical": 1.2}, {"empty": 2.0, "tactical": 1.64}),
        draw=0.4, put_away=0.33, aim=0.22, sprint=0.12, weight=2.6,
        rpm=130, modes=["semi"], mag=6, ammo="tacz:50ae",
        bullet=dict(life=0.5, bullet_amount=1, damage=24, speed=140, gravity=0.0, knockback=0.0, friction=0.0, pierce=1),
        inaccuracy=dict(stand=1.6, move=2.2, sneak=1.0, lie=0.8, aim=0.1), recoil=(5.5, 0.6),
        palette=dict(body=(208, 126, 32), trim=(88, 90, 96), grip=(40, 38, 38), core=(224, 168, 60), glow=(255, 160, 50)),
        worn=True, arms=4, plain_mag=True, tracer="#FFB43C", particle=None, flash_scale=1.6,
        attachments=["scope", "extended_mag", "laser"], tags=["deagle_sight", "scope_lowsight", "ammo_mod_no_he", "pistol_laser"], own_sounds=("draw",)),
    "roadrunner": dict(
        base="uzi", kind="smg", bolt="open_bolt",
        reload=({"empty": 1.97, "tactical": 1.17}, {"empty": 2.83, "tactical": 1.77}),
        draw=0.32, put_away=0.3, aim=0.12, sprint=0.02, weight=1.0,
        rpm=520, modes=["auto", "semi"], mag=36, ammo="tacz:9mm",
        bullet=dict(life=0.8, bullet_amount=1, damage=7, speed=190, gravity=0.0, knockback=0.0, friction=0.0, pierce=1),
        inaccuracy=dict(stand=2.6, move=1.4, sneak=2.2, lie=2.0, aim=0.8), recoil=(0.3, 0.25),
        palette=dict(body=(24, 150, 156), trim=(206, 212, 220), grip=(226, 96, 36), core=(255, 210, 120), glow=(47, 230, 208)),
        clean=True, arms=3, plain_mag=True, tracer="#2FE6D0", particle=None, flash_scale=0.8,
        attachments=["scope", "extended_mag"], tags=["scope_sight", "ammo_mod_no_he"], own_sounds=True, hotbar=([1, 16, -2], [0, 0, 20])),
    "echo_chamber": dict(
        base="sks_tactical", kind="rifle", state_machine="tacz:sks_tactical_state_machine",
        reload=({"empty": 2.17, "tactical": 1.6}, {"empty": 2.84, "tactical": 2.19}),
        draw=0.48, put_away=0.47, aim=0.2, sprint=0.2, weight=3.4,
        rpm=220, modes=["semi"], mag=10, ammo="tacz:762x39",
        bullet=dict(life=0.8, bullet_amount=1, damage=16, speed=240, gravity=0.0, knockback=0.1, friction=0.0, pierce=2),
        inaccuracy=dict(stand=1.6, move=2.0, sneak=1.0, lie=0.7, aim=0.05), recoil=(1.5, 0.3),
        palette=dict(body=(98, 52, 40), trim=(206, 164, 84), grip=(60, 30, 26), core=(226, 196, 130), glow=(156, 124, 255)),
        worn=True, arms=10, plain_mag=True, tracer="#9C7CFF", particle=None, flash_scale=0.9,
        attachments=["scope", "stock", "grip", "extended_mag"], tags=["scope", "stock", "okp_scope", "grip", "ammo_mod_no_he", "scope_lowsight"],
        own_sounds=(), hotbar=([0, 19, 3], [-180, 0, 120])),
}


def dial(g, part, x, y, z, r, rim, face):
    """A round gauge that faces whoever shoots; its front is at z."""
    for a, b in ((r, r * 0.45), (r * 0.45, r), (r * 0.78, r * 0.78)):
        g.box(part, rim, x - a - 0.12, y - b - 0.12, z - 0.4, x + a + 0.12, y + b + 0.12, z - 0.12)
        g.box(part, face, x - a, y - b, z - 0.2, x + a, y + b, z - 0.02)


def needle(g, part, mat, x, y, z, length):
    g.box(part, mat, x - 0.06, y - 0.1, z, x + 0.06, y + length, z + 0.07)
    g.box(part, mat, x - 0.13, y - 0.13, z + 0.02, x + 0.13, y + 0.13, z + 0.1)


def life_insurance():
    """Glock 17: a respectable firm. Navy and cream, gold edges, a walnut plate, a wax seal - and an umbrella."""
    g = Gun("life_insurance", 17)
    g.mat("navy", g.speck((36, 48, 98), 0.06))
    g.mat("cream", g.speck((240, 232, 208), 0.03))
    g.mat("gold", g.speck((226, 180, 84), 0.08))
    g.mat("wood", g.speck((118, 72, 42), 0.12, True))
    g.mat("wax", g.speck((190, 30, 34), 0.08))
    g.mat("ink", g.speck((40, 40, 52), 0.1))
    g.mat("steel", g.speck((186, 192, 204), 0.08))
    g.mat("white", g.speck((250, 250, 250), 0.03))
    g.tinted |= {"cloth"}
    # --- slide: gold lines and a brass plate
    g.both("slide", "gold", 0.62, 5.3, -4.8, 0.72, 5.42, 3.6)
    g.both("slide", "cream", 0.62, 4.5, 0.6, 0.72, 5.25, 3.4)
    for z in (0.9, 1.5, 2.1, 2.7):
        g.both("slide", "ink", 0.7, 4.7, z, 0.75, 5.1, z + 0.12)
    F = "frame"
    # --- the umbrella: its stick under the barrel, the crown it folds about
    g.box(F, "wood", -0.16, 3.1, -7.4, 0.16, 3.45, -2.4)
    g.box(F, "gold", -0.36, 2.94, -7.1, 0.36, 3.66, -6.6)
    g.box(F, "gold", -0.2, 3.1, -8.1, 0.2, 3.5, -7.1)
    g.box(F, "steel", -0.09, 3.21, -9.0, 0.09, 3.39, -8.1)
    g.box("ribs", "steel", -0.05, 0.12, -0.06, 0.05, 3.0, 0.06)
    g.box("ribs", "gold", -0.09, 2.94, -0.1, 0.09, 3.14, 0.1)
    # cloth between two ribs, narrow at the crown (about the origin, the rib up along y)
    for i in range(6):
        w = 0.16 + i * 0.19
        g.box("cloth", "white", -w, 0.2 + i * 0.44, 0.06 + 0.012 * i, w, 0.2 + (i + 1) * 0.44, 0.13 + 0.012 * i)
    # --- the dial on the left, on a walnut board; the policy, sealed, on the right
    g.box(F, "wood", 0.62, 3.6, 2.6, 3.1, 6.2, 3.3)
    dial(g, F, 1.85, 4.9, 3.62, 0.95, "gold", "cream")
    for k in range(7):
        a = math.radians(210 - k * 40)
        x, y = 1.85 - math.cos(a) * 0.76, 4.9 + math.sin(a) * 0.76
        g.box(F, "wax" if k == 0 else "ink", x - 0.07, y - 0.07, 3.58, x + 0.07, y + 0.07, 3.63)
    needle(g, "needle", "wax", 1.85, 4.9, 3.62, 0.72)
    g.box(F, "cream", -1.0, 2.6, -2.6, -0.86, 5.0, 0.9)
    g.box(F, "gold", -1.04, 4.86, -2.7, -0.84, 5.1, 1.0)
    for i in range(4):
        g.box(F, "ink", -1.03, 4.4 - i * 0.36, -2.2, -0.99, 4.5 - i * 0.36, 0.5 - 0.4 * (i % 2))
    g.box(F, "wax", -1.14, 2.76, -0.2, -0.98, 3.3, 0.36)
    g.both("mag", "gold", 0.5, 0.3, 1.9, 0.62, 0.6, 4.2)
    g.box("mag", "wood", -0.68, -0.3, 1.6, 0.68, 0.1, 4.6)
    g.write()


def ricochet_rabbit():
    """P320: a rabbit. White fur, pink ears, whiskers, a cotton tail, a carrot slung under the barrel."""
    g = Gun("ricochet_rabbit", 320)
    g.mat("fur", g.speck((246, 240, 234), 0.05))
    g.mat("shade", g.speck((212, 200, 196), 0.06))
    g.mat("pink", g.speck((250, 156, 190), 0.05))
    g.mat("nose", g.speck((232, 96, 140), 0.05))
    g.mat("carrot", g.speck((246, 128, 34), 0.09, True))
    g.mat("leaf", g.speck((78, 172, 62), 0.14))
    g.mat("eye", g.speck((30, 22, 34), 0.05))
    g.mat("white", g.speck((255, 255, 255), 0.02))
    S, F = "slide", "frame"
    # --- an ear, standing up from the origin
    for y0, y1, w in ((0.0, 0.5, 0.3), (0.4, 2.6, 0.46), (2.5, 3.3, 0.36), (3.2, 3.7, 0.22)):
        g.box("ear", "fur", -w, y0, -0.14, w, y1, 0.14)
    for y0, y1, w in ((0.6, 2.5, 0.26), (2.4, 3.1, 0.18)):
        g.box("ear", "pink", -w, y0, 0.12, w, y1, 0.18)
        g.box("ear", "pink", -w, y0, -0.18, w, y1, -0.12)
    # --- cheeks, eyes and whiskers at the muzzle; it looks where it shoots
    g.both(S, "fur", 0.8, 8.4, -4.7, 1.25, 9.7, -1.4)
    g.both(S, "fur", 1.15, 8.6, -4.3, 1.5, 9.4, -2.2)
    g.both(S, "eye", 1.24, 9.2, -3.1, 1.56, 9.7, -2.6)
    g.both(S, "white", 1.5, 9.48, -2.9, 1.6, 9.64, -2.74)
    g.both(S, "pink", 1.46, 8.66, -3.9, 1.56, 9.0, -3.4)
    for y, rot in ((8.95, 22.5), (8.75, 0), (8.55, -22.5)):
        g.both(S, "shade", 1.3, y, -4.5, 3.1, y + 0.07, -4.42, ("z", rot, (1.3, y, -4.5)) if rot else None)
    # --- the tail
    g.box(S, "fur", -0.62, 8.5, 4.6, 0.62, 9.74, 5.5)
    g.box(S, "fur", -0.42, 8.3, 4.6, 0.42, 9.94, 5.4)
    g.box(S, "white", -0.4, 8.7, 5.4, 0.4, 9.5, 5.8)
    # --- the carrot under the barrel, its leaves to the back; paws on the trigger guard
    for z0, z1, r in ((-6.4, -5.4, 0.2), (-5.4, -4.2, 0.36), (-4.2, -2.6, 0.52), (-2.6, -1.2, 0.62)):
        g.box(F, "carrot", -r, 6.75 - r, z0, r, 6.75 + r, z1)
    for z in (-4.6, -3.4, -2.1):
        g.box(F, "leaf" if z == 0 else "carrot", -0.66, 6.7, z, 0.66, 6.8, z + 0.1)
    for a in (-22.5, 0, 22.5):
        g.box(F, "leaf", -0.12, 6.7, -1.3, 0.12, 6.94, 0.6, ("x", a, (0, 6.8, -1.2)) if a else None)
    g.both(F, "fur", 0.7, 5.6, 0.0, 1.15, 6.4, 1.3)
    for z in (0.05, 0.5, 0.95):
        g.both(F, "pink", 1.1, 5.7, z, 1.2, 5.95, z + 0.25)
    g.box("mag", "carrot", -0.7, 3.2, 1.6, 0.7, 3.75, 4.9)
    g.box("mag", "leaf", -0.3, 2.95, 4.4, 0.3, 3.3, 5.5)
    g.write()


def locust():
    """CZ-75: something nested in it. Chitin plates, amber comb with an egg for every locust in the air, two wings."""
    g = Gun("locust", 75)
    g.mat("chitin", g.speck((92, 110, 38), 0.14))
    g.mat("dark", g.speck((44, 48, 22), 0.14))
    g.mat("edge", g.speck((172, 190, 72), 0.1))
    g.mat("comb", g.speck((176, 116, 38), 0.12))
    g.mat("hollow", g.speck((58, 32, 14), 0.12))
    g.mat("bone", g.speck((214, 198, 140), 0.08))
    g.mat("egg", g.glow((255, 246, 190), (255, 168, 40)))
    g.mat("red", g.glow((255, 190, 150), (255, 60, 30)))
    veins = lambda x, y: (236, 250, 190) if x % 8 == 0 or (x // 8 * 3 + y) % 11 == 0 else (190, 226, 120)
    g.mat("wing", veins, 120)
    S, F = "slide", "frame"
    # --- plates that overlap towards the back, a horn over the muzzle
    for i in range(6):
        z = -5.7 + i * 1.35
        g.both(S, "chitin" if i % 2 else "dark", 0.56, 5.35, z, 0.86, 6.55, z + 1.5, ("y", 22.5, (0.6, 6, z)))
        g.both(S, "edge", 0.6, 6.4, z + 0.9, 0.95, 6.58, z + 1.2)
    g.both(S, "bone", 0.3, 5.5, -7.7, 0.52, 5.8, -5.8, ("y", 22.5, (0.4, 5.6, -5.8)))
    g.both(S, "red", 0.62, 5.95, -5.6, 0.88, 6.25, -5.2)
    g.both(S, "dark", 0.34, 6.3, -9.4, 0.42, 6.38, -5.6, ("x", -22.5, (0.4, 6.3, -5.6)))         # feelers
    # --- the comb on the left, open to whoever shoots
    g.box(F, "comb", 1.1, 1.95, 1.4, 3.2, 5.75, 2.4)
    g.box(F, "comb", 0.6, 2.8, 1.5, 1.2, 5.2, 2.3)
    for i in range(8):
        x, y = 1.72 + i % 2 * 0.86, 2.55 + i // 2 * 0.86
        g.box(F, "edge", x - 0.38, y - 0.38, 2.36, x + 0.38, y + 0.38, 2.44)
        g.box(F, "hollow", x - 0.3, y - 0.3, 2.4, x + 0.3, y + 0.3, 2.48)
    g.box("egg", "egg", -0.22, -0.28, -0.1, 0.22, 0.28, 0.3)
    g.box("egg", "egg", -0.28, -0.2, -0.1, 0.28, 0.2, 0.24)
    # --- legs folded along the frame
    for z in (-3.4, -1.9):
        g.both(F, "dark", 0.6, 4.3, z, 1.5, 4.55, z + 0.25, ("z", -22.5, (0.6, 4.4, z)))
        g.both(F, "edge", 1.35, 3.0, z, 1.55, 4.2, z + 0.22)
    # --- a wing, from the origin outwards (left and right), and the insect they carry, its head to -z
    for name, s in (("wing_l", 1), ("wing_r", -1)):
        g.box(name, "wing", *sorted3(0.0, -0.02, -0.35, s * 2.6, 0.02, 0.75))
        g.box(name, "wing", *sorted3(s * 0.4, -0.05, 0.5, s * 2.0, -0.01, 1.35))
    I = "insect"
    g.box(I, "chitin", -0.42, 0.0, -1.0, 0.42, 0.9, 0.7)
    g.box(I, "dark", -0.32, 0.1, 0.6, 0.32, 0.72, 2.3)
    g.box(I, "edge", -0.36, 0.05, -1.7, 0.36, 0.76, -0.95)
    g.both(I, "dark", 0.35, -0.1, 0.0, 0.52, 1.3, 0.22, ("x", 45, (0.4, 0.2, 0.1)))
    g.both(I, "dark", 0.4, -0.5, -0.7, 0.5, 0.2, -0.6)
    g.both("insect_glow", "red", 0.28, 0.4, -1.75, 0.42, 0.66, -1.4)
    g.box("insect_glow", "egg", -0.2, 0.2, 2.2, 0.2, 0.6, 2.5)
    g.both("mag", "comb", 0.5, 0.2, 0.9, 0.7, 1.0, 3.6)
    g.box("mag", "bone", -0.66, -0.45, 0.1, 0.66, 0.05, 4.1)
    g.write()


def piledriver():
    """Desert Eagle: a building site. A steam hammer on rails over the barrel, bolts, hoses, a gauge."""
    g = Gun("piledriver", 50)
    g.mat("orange", g.speck((224, 126, 30), 0.1))
    g.mat("steel", g.speck((150, 154, 164), 0.1))
    g.mat("dark", g.speck((46, 46, 50), 0.12))
    g.mat("chrome", g.speck((222, 226, 234), 0.05))
    g.mat("hazard", lambda x, y: (240, 190, 40) if (x + y) // 5 % 2 else (28, 26, 28))
    g.mat("rubber", g.speck((34, 32, 32), 0.1, True))
    g.mat("dial", g.speck((244, 240, 226), 0.03))
    g.mat("red", g.speck((214, 40, 30), 0.05))
    g.mat("white", g.speck((255, 255, 255), 0.04))
    g.tinted |= {"hot"}
    F = "frame"
    # --- two cylinders beside the gun, below the sights
    for s in (1, -1):
        g.box(F, "orange", *sorted3(s * 0.95, 4.7, -2.6, s * 2.05, 5.95, 3.6))
        g.box(F, "orange", *sorted3(s * 1.1, 4.55, -2.5, s * 1.9, 6.1, 3.5))
        for z in (-2.7, 0.3, 3.3):
            g.box(F, "dark", *sorted3(s * 0.85, 4.45, z, s * 2.15, 6.2, z + 0.45))
        g.box(F, "steel", *sorted3(s * 1.2, 5.0, 3.6, s * 1.8, 5.65, 4.5))
        g.box(F, "rubber", *sorted3(s * 1.35, 3.2, 3.9, s * 1.7, 5.1, 4.25))
        g.box(F, "rubber", *sorted3(s * 0.7, 3.1, 3.9, s * 1.7, 3.45, 4.25))
        g.box("ram", "chrome", *sorted3(s * 1.25, 5.05, -6.2, s * 1.75, 5.6, -0.4))
    g.box(F, "hazard", -0.95, 3.4, -3.4, 0.95, 4.3, 1.6)
    g.box(F, "dark", -1.05, 3.2, -3.2, 1.05, 3.5, 1.4)
    # --- the head of the hammer: runs on the rods, pushed out by a shot
    R = "ram"
    g.box(R, "steel", -2.2, 4.0, -7.2, 2.2, 4.75, -5.6)
    for s in (1, -1):
        g.box(R, "steel", *sorted3(s * 0.75, 4.7, -7.2, s * 2.2, 6.1, -5.6))
        g.box(R, "hazard", *sorted3(s * 2.14, 4.2, -7.0, s * 2.28, 5.9, -5.8))
        for y in (4.3, 5.6):
            g.box(R, "dark", *sorted3(s * 1.5, y, -7.32, s * 1.9, y + 0.35, -7.18))
    g.box("hot", "white", -2.1, 4.08, -7.27, 2.1, 4.66, -7.19)
    for s in (1, -1):
        g.box("hot", "white", *sorted3(s * 0.85, 4.7, -7.27, s * 1.45, 6.0, -7.19))
    # --- the gauge on the left, on a bracket
    g.box(F, "steel", 0.7, 5.6, 5.4, 1.3, 6.1, 5.9)
    dial(g, F, 1.95, 6.0, 6.0, 0.9, "steel", "dial")
    for k in range(6):
        a = math.radians(205 - k * 46)
        x, y = 1.95 - math.cos(a) * 0.7, 6.0 + math.sin(a) * 0.7
        g.box(F, "red" if k > 3 else "dark", x - 0.07, y - 0.07, 5.96, x + 0.07, y + 0.07, 6.02)
    needle(g, "needle", "red", 1.95, 6.0, 6.01, 0.68)
    g.both(F, "orange", 0.68, 0.6, 6.4, 0.86, 4.2, 9.0)
    for y, z in ((1.0, 6.8), (1.0, 8.4), (3.6, 6.7), (3.6, 8.1)):
        g.both(F, "steel", 0.82, y, z, 0.96, y + 0.35, z + 0.35)
    g.box("mag", "hazard", -0.78, -1.2, 5.7, 0.78, -0.6, 9.0)
    g.write()


def roadrunner():
    """Uzi: a hot rod. Turquoise and orange, three chrome exhausts a side, winged wheels, a speedometer."""
    g = Gun("roadrunner", 9)
    g.mat("teal", g.speck((26, 168, 172), 0.05))
    g.mat("orange", g.speck((242, 104, 36), 0.06))
    g.mat("cream", g.speck((250, 238, 206), 0.03))
    g.mat("chrome", lambda x, y: [int(v * (0.72 + 0.4 * abs(math.sin(y * 0.55)))) for v in (214, 222, 234)])
    g.mat("dark", g.speck((30, 32, 38), 0.1))
    g.mat("tyre", g.speck((36, 34, 36), 0.12, True))
    g.mat("red", g.speck((226, 40, 40), 0.04))
    g.mat("fire", g.glow((255, 250, 200), (255, 120, 30)))
    F = "frame"
    # --- three pipes on each side, cut off one behind the other
    for i in range(3):
        y = 8.9 - i * 0.95
        g.both(F, "chrome", 1.28, y - 0.32, -2.4 + i * 0.7, 1.92, y + 0.32, 5.4 + i * 0.5)
        g.both(F, "dark", 1.4, y - 0.2, 5.3 + i * 0.5, 1.8, y + 0.2, 5.46 + i * 0.5)
        g.both(F, "chrome", 0.8, y - 0.26, -2.6 + i * 0.7, 1.4, y + 0.26, -1.9 + i * 0.7)
    # a flame, from the origin backwards
    g.box("flame", "fire", -0.22, -0.22, 0.0, 0.22, 0.22, 1.3)
    g.box("flame", "fire", -0.12, -0.12, 1.2, 0.12, 0.12, 2.4)
    # --- a wheel about the origin, its axle along x
    for a, b in ((1.25, 0.55), (0.55, 1.25), (0.95, 0.95)):
        g.box("wheel", "tyre", -0.34, -a, -b, 0.34, a, b)
    for a, b in ((0.7, 0.3), (0.3, 0.7), (0.52, 0.52)):
        g.box("wheel", "cream", -0.4, -a, -b, 0.4, a, b)
    g.box("wheel", "red", -0.46, -0.62, -0.1, 0.46, 0.62, 0.1)
    g.box("wheel", "red", -0.46, -0.1, -0.62, 0.46, 0.1, 0.62)
    g.box("wheel", "chrome", -0.52, -0.2, -0.2, 0.52, 0.2, 0.2)
    g.box(F, "dark", -1.6, 7.25, -4.55, 1.6, 7.55, -4.25)
    # --- wings behind the wheels, flames painted along the sides, a scoop on the nose
    for i in range(3):
        g.both(F, "cream", 2.0, 8.3 + i * 0.42, -4.3 + i * 0.5, 2.18, 8.68 + i * 0.42, -1.2 + i * 1.1, ("x", 22.5, (2.1, 8.4, -4.0)))
    for i, z in enumerate((-6.4, -5.2, -8.2)):
        g.both(F, "orange", 0.9, 7.8 + i * 0.3, z, 1.24, 8.3 + i * 0.3, z + 2.2)
    g.both(F, "teal", 0.85, 9.35, -6.2, 1.15, 9.75, 7.4)
    g.box(F, "chrome", -1.1, 7.0, -10.9, 1.1, 7.35, -6.6)
    for x in (-0.8, -0.27, 0.27, 0.8):
        g.box(F, "chrome", x - 0.12, 6.0, -10.9, x + 0.12, 7.1, -10.5)
    # --- the speedometer on the left, over the pipes, beside the sights
    g.box(F, "dark", 0.85, 9.9, 3.2, 1.7, 10.4, 3.9)
    dial(g, F, 2.55, 10.35, 4.12, 1.1, "chrome", "dark")
    for k in range(8):
        a = math.radians(210 - k * 34.3)
        x, y = 2.55 - math.cos(a) * 0.88, 10.35 + math.sin(a) * 0.88
        g.box(F, "red" if k > 5 else "cream", x - 0.08, y - 0.08, 4.08, x + 0.08, y + 0.08, 4.14)
    needle(g, "needle", "orange", 2.55, 10.35, 4.13, 0.82)
    g.both("mag", "orange", 0.55, 0.5, 1.6, 0.7, 2.6, 3.5)
    g.both("mag", "cream", 0.6, 1.1, 1.55, 0.74, 1.4, 3.55)
    g.write()


def echo_chamber():
    """SKS: a gramophone. A horn at the muzzle, a turntable on the side, tuning forks along the top left, violet light."""
    g = Gun("echo_chamber", 39)
    g.mat("brass", g.speck((214, 168, 78), 0.09))
    g.mat("bright", g.speck((246, 212, 128), 0.05))
    g.mat("wood", g.speck((104, 54, 36), 0.12, True))
    g.mat("velvet", g.speck((86, 34, 92), 0.1))
    g.mat("vinyl", lambda x, y: (26, 24, 30) if (x + y) % 3 else (52, 48, 60))
    g.mat("steel", g.speck((206, 208, 222), 0.05))
    g.mat("label", g.speck((180, 110, 220), 0.05))
    g.mat("violet", g.glow((244, 236, 255), (150, 112, 255)))
    # --- the horn, drawn 14 further forward: square rings that open to the front
    C = "cone"
    for k, (z0, z1, r) in enumerate(((-6.4, -5.2, 0.8), (-7.6, -6.4, 1.05), (-8.8, -7.6, 1.4), (-9.9, -8.8, 1.9), (-10.8, -9.9, 2.6))):
        m, q = ("brass", "bright")[k % 2], r * 0.55
        for x0, y0, x1, y1 in ((-q, r - 0.3, q, r), (-q, -r, q, -r + 0.3), (-r, -q, -r + 0.3, q), (r - 0.3, -q, r, q)):
            g.box(C, m, x0, 6.5 + y0, z0, x1, 6.5 + y1, z1)
        d = (r + q) / 2
        for sx in (-1, 1):
            for sy in (-1, 1):
                w = (r - q) * 0.72
                g.box(C, m, sx * d - w, 6.5 + sy * d - 0.15, z0, sx * d + w, 6.5 + sy * d + 0.15, z1, ("z", -45 * sx * sy, (sx * d, 6.5 + sy * d, z0)))
    F = "frame"
    g.both(F, "brass", 0.75, 5.7, -15.4, 0.95, 7.3, -11.2)
    # --- the turntable on the right, record and arm
    g.box(F, "wood", -2.0, 4.0, 1.2, -0.8, 7.2, 6.4)
    for a, b in ((1.7, 0.7), (0.7, 1.7), (1.25, 1.25)):
        g.box(F, "vinyl", -2.16, 5.6 - a, 3.8 - b, -1.98, 5.6 + a, 3.8 + b)
    g.box(F, "label", -2.22, 5.1, 3.3, -2.1, 6.1, 4.3)
    g.box(F, "steel", -2.4, 6.4, 1.0, -2.2, 6.6, 3.2)
    # --- the bed of the forks, on the left; a fork stands on the origin
    g.box(F, "velvet", 0.75, 6.4, -9.8, 1.8, 6.95, -2.2)
    g.box(F, "brass", 0.7, 6.3, -9.95, 1.9, 6.6, -2.05)
    g.box("reed", "steel", -0.1, 0.0, -0.12, 0.1, 0.6, 0.12)
    g.box("reed", "steel", -0.36, 0.55, -0.12, 0.36, 0.78, 0.12)
    g.both("reed", "steel", 0.2, 0.7, -0.12, 0.38, 2.0, 0.12)
    # --- scrolls on the stock
    g.both(F, "brass", 0.7, 3.4, 9.2, 0.98, 4.0, 12.2)
    g.both(F, "brass", 0.7, 4.0, 9.2, 0.98, 5.6, 9.7)
    g.both(F, "bright", 0.74, 4.4, 10.4, 1.0, 5.0, 11.2)
    # --- the ghost that stays behind: a rifle of light about the origin, its muzzle to -z
    H = "ghost"
    g.tinted |= {H}
    g.mat("pale", g.speck((255, 255, 255), 0.04), 150)
    g.box(H, "pale", -0.5, -0.8, -4.0, 0.5, 0.8, 6.0)
    g.box(H, "pale", -0.25, -0.2, -15.0, 0.25, 0.3, -4.0)
    g.box(H, "pale", -0.45, -0.7, -9.0, 0.45, -0.1, -4.0)
    for i in range(3):
        r = 0.6 + i * 0.6
        g.box(H, "pale", -r, 0.05 - r, -13.2 - i * 0.8, r, 0.05 + r, -12.8 - i * 0.8)
    g.box(H, "pale", -0.4, -2.0, 6.0, 0.4, 0.4, 13.0)
    g.box(H, "pale", -0.4, -3.4, -0.6, 0.4, -0.8, 1.2)
    g.box(H, "pale", -0.4, -2.8, 4.6, 0.4, -0.8, 5.8)
    g.both("mag", "velvet", 0.55, 2.4, -0.6, 0.72, 4.6, 2.6)
    g.both("mag", "bright", 0.6, 3.2, 0.4, 0.78, 3.8, 1.6)
    g.write()


PARTS = [life_insurance, ricochet_rabbit, locust, piledriver, roadrunner, echo_chamber]

# --- placeholders until the sound session's own take their place: (low note, high note, length, grit)
ROUGH = {
    "life_insurance_shoot": (90, 520, 0.4, 0.8), "ricochet_rabbit_shoot": (140, 900, 0.35, 0.6), "locust_shoot": (160, 300, 0.16, 0.9),
    "piledriver_shoot": (42, 210, 0.9, 1.4), "roadrunner_shoot": (120, 420, 0.18, 1.0), "echo_chamber_shoot": (60, 330, 1.0, 0.9),
    "life_insurance_draw": (200, 700, 0.4, 0.3), "ricochet_rabbit_draw": (300, 900, 0.3, 0.2), "piledriver_draw": (70, 240, 0.5, 0.6), "roadrunner_draw": (90, 300, 0.4, 0.5),
    "life_insurance_reload_empty": (180, 600, 1.8, 0.3), "life_insurance_reload_tactical": (180, 600, 1.4, 0.3),
    "roadrunner_reload_empty": (90, 400, 2.6, 0.4), "roadrunner_reload_tactical": (90, 400, 1.6, 0.4),
}
WORLD = {
    "wonder_insured": ((520, 1040, 0.6, 0.0), "A shield is complete"), "wonder_payout": ((60, 500, 0.8, 1.0), "A shield bursts"),
    "wonder_boing": ((240, 620, 0.25, 0.1), "A bullet hops"), "wonder_hatch": ((700, 1400, 0.12, 0.3), "A locust hatches"),
    "wonder_locust": ((180, 420, 0.2, 0.7), "A locust bites"), "wonder_slam": ((46, 180, 0.5, 1.2), "A monster is rammed"),
    "wonder_echo": ((70, 360, 0.9, 0.6), "A shot echoes"),
}
TEXT = {
    "life_insurance": ("Life Insurance", "damage you do pays into a shield, and when it breaks it throws the monsters back."),
    "ricochet_rabbit": ("Ricochet Rabbit", "bullets hop off walls and floors, and hit harder with every hop."),
    "locust": ("Locust", "keep firing and locusts hatch; they circle you and go for whatever comes near."),
    "piledriver": ("Piledriver", "drives a monster into the ones behind it, or into the wall."),
    "roadrunner": ("Roadrunner", "the faster you run, the more it fires and the harder it hits."),
    "echo_chamber": ("Echo Chamber", "every shot is fired again from where you stood, and then once more."),
}
