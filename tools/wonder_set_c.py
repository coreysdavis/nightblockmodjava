"""The third set of wonder weapons (0.104.0): Trinity, Timekeeper, Snowball, Inhale/Exhale, Spectrum, The Harvester.
GUNS and the sounds are used by make_wonders.py, PARTS by make_wonder_parts.py (measures and helpers are explained there).
"""
import math
from make_wonder_parts import Gun, sorted3

PISTOL = dict(kind="pistol", player_animator="tacz:pistol_default.player_animation", hotbar=([-5, 13, -1], [-90, -35, 90]))
RIFLE = dict(hotbar=([1, 16, -2], [0, 0, 20]))


def shot(damage, speed, life=0.8, amount=1, pierce=1, gravity=0.0, knockback=0.0):
    return dict(life=life, bullet_amount=amount, damage=damage, speed=speed, gravity=gravity, knockback=knockback, friction=0.0, pierce=pierce)


GUNS = {
    "trinity": dict(
        PISTOL, base="b93r", reload=({"empty": 1.53, "tactical": 1.2}, {"empty": 2.1, "tactical": 1.8}),
        draw=0.33, put_away=0.3, aim=0.13, sprint=0.1, weight=1.8,
        rpm=900, modes=["burst"], mag=24, ammo="tacz:9mm",
        data_extra={"burst_data": {"continuous_shoot": False, "count": 3, "bpm": 900, "min_interval": 0.62}},
        bullet=shot(6, 200), inaccuracy=dict(stand=1.3, move=1.7, sneak=0.8, lie=0.6, aim=0.05), recoil=(0.8, 0.25),
        palette=dict(body=(74, 58, 50), trim=(150, 108, 62), grip=(44, 30, 28), core=(196, 150, 84), glow=(255, 90, 50)),
        worn=True, arms=3, plain_mag=True, tracer="#FFC23C", particle=None, flash_scale=0.7,
        attachments=["scope", "extended_mag"], tags=["pistol_sight", "ammo_mod_no_he"], own_sounds=("draw",)),
    "timekeeper": dict(
        PISTOL, base="timeless50", state_machine="tacz:timeless50_state_machine",
        reload=({"empty": 1.96, "tactical": 1.16}, {"empty": 2.48, "tactical": 1.98}),
        draw=0.45, put_away=0.28, aim=0.17, sprint=0.05, weight=1.8,
        rpm=170, modes=["semi"], mag=8, ammo="tacz:50ae",
        bullet=shot(17, 150), inaccuracy=dict(stand=1.0, move=1.4, sneak=0.6, lie=0.5, aim=0.02), recoil=(2.4, 0.4),
        palette=dict(body=(112, 72, 40), trim=(196, 152, 72), grip=(84, 46, 28), core=(232, 206, 140), glow=(255, 233, 184)),
        clean=True, arms=12, plain_mag=True, tracer="#FFE9B8", particle=None, flash_scale=0.9,
        attachments=["scope", "extended_mag", "laser"], tags=["pistol_sight", "ammo_mod_no_he", "pistol_laser"], own_sounds=True),
    "snowball": dict(
        RIFLE, base="ump45", kind="smg", reload=({"empty": 2.37, "tactical": 1.57}, {"empty": 2.87, "tactical": 2.17}),
        draw=0.5, put_away=0.4, aim=0.14, sprint=0.12, weight=2.4,
        rpm=400, modes=["auto", "semi"], mag=25, ammo="tacz:45acp",
        bullet=shot(9, 26, life=2.4, gravity=0.006), inaccuracy=dict(stand=2.0, move=2.4, sneak=1.6, lie=1.4, aim=0.5), recoil=(0.45, 0.3),
        palette=dict(body=(178, 214, 236), trim=(240, 248, 252), grip=(58, 92, 138), core=(214, 60, 58), glow=(140, 208, 255)),
        clean=True, arms=6, plain_mag=True, tracer="#E6F6FF", particle=None, flash_scale=0.6,
        attachments=["scope", "grip", "extended_mag", "laser"], tags=["scope_sight", "grip", "ammo_mod_no_he", "pistol_laser", "scope_lowsight"], own_sounds=True),
    "inhale_exhale": dict(
        RIFLE, base="db_long", kind="shotgun", bolt="open_bolt", reload=({"empty": 1.83, "tactical": 1.23}, {"empty": 2.3, "tactical": 1.6}),
        draw=0.4, put_away=0.3, aim=0.18, sprint=0.12, weight=3.2,
        rpm=110, modes=["semi"], mag=2, ammo="tacz:12g",
        bullet=shot(16, 120, life=0.35, amount=8), inaccuracy=dict(stand=5.5, move=5.5, sneak=5.0, lie=5.0, aim=4.5), recoil=(2.6, 0.6),
        palette=dict(body=(120, 84, 58), trim=(176, 156, 120), grip=(92, 56, 38), core=(210, 170, 90), glow=(190, 228, 255)),
        worn=True, arms=5, plain_mag=True, tracer="#DDEFFF", particle=None, flash_scale=1.0,
        attachments=[], tags=["ammo_mod_no_he"], own_sounds=True),
    "spectrum": dict(
        RIFLE, base="m16a1", kind="rifle", reload=({"empty": 2.17, "tactical": 1.33}, {"empty": 2.65, "tactical": 1.85}),
        draw=0.4, put_away=0.45, aim=0.16, sprint=0.18, weight=3.2,
        rpm=600, modes=["auto", "semi"], mag=25, ammo="tacz:556x45",
        bullet=shot(7, 280), inaccuracy=dict(stand=1.8, move=2.2, sneak=1.2, lie=0.9, aim=0.1), recoil=(0.4, 0.15),
        palette=dict(body=(232, 230, 238), trim=(196, 204, 220), grip=(188, 180, 206), core=(214, 236, 255), glow=(255, 255, 255)),
        clean=True, arms=5, plain_mag=True, tracer="#FFFFFF", particle=None, flash_scale=0.7,
        attachments=["scope", "extended_mag"], tags=["m16a1_scope", "ammo_mod_no_he"], own_sounds=True),
    "harvester": dict(
        RIFLE, base="springfield1873", kind="sniper", bolt="open_bolt", reload=({"empty": 2.1, "tactical": 2.1}, {"empty": 2.5, "tactical": 2.5}),
        draw=0.45, put_away=0.4, aim=0.17, sprint=0.22, weight=3.6,
        rpm=75, modes=["semi"], mag=1, ammo="tacz:45_70", data_extra={"bolt_action_time": 2.5},
        bullet=shot(42, 240, life=1.0, pierce=2, knockback=0.2), inaccuracy=dict(stand=2.0, move=2.6, sneak=1.0, lie=0.6, aim=0.02), recoil=(4.0, 0.6),
        palette=dict(body=(112, 96, 78), trim=(74, 74, 82), grip=(88, 66, 46), core=(214, 160, 64), glow=(255, 180, 60)),
        gun_in_mag=True, worn=True, arms=6, plain_mag=True, tracer="#FFB43C", particle=None, flash_scale=1.4,
        attachments=["scope"], tags=["scope_springfield", "ammo_mod_no_he"], own_sounds=("draw",)),
}


def trinity():
    """Beretta 93R: Cerberus. A head stands about the origin and looks to -z; three of them round the muzzle."""
    g = Gun("trinity", 93)
    g.mat("hide", g.speck((122, 84, 62), 0.12))
    g.mat("dark", g.speck((46, 34, 34), 0.14))
    g.mat("bronze", g.speck((176, 124, 66), 0.12))
    g.mat("bone", g.speck((230, 218, 188), 0.07))
    g.mat("iron", g.speck((96, 98, 108), 0.14))
    g.mat("mouth", g.speck((132, 26, 26), 0.12))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.mat("hot", g.glow((255, 240, 180), (255, 120, 30)))
    g.tinted |= {"eyes"}
    H = "head"
    g.box(H, "hide", -0.85, -0.55, -1.3, 0.85, 0.85, 0.5)
    g.box(H, "hide", -0.55, -0.35, -2.8, 0.55, 0.35, -1.2)
    g.box(H, "dark", -0.36, 0.05, -3.0, 0.36, 0.42, -2.6)
    g.box(H, "dark", -0.62, 0.8, -1.1, 0.62, 1.0, 0.4)
    g.both(H, "hide", 0.4, 0.75, -0.5, 0.95, 2.1, 0.0, ("x", -22.5, (0.6, 0.8, -0.2)))
    g.both(H, "mouth", 0.5, 0.85, -0.55, 0.82, 1.9, -0.48, ("x", -22.5, (0.6, 0.8, -0.2)))
    for z in (-2.7, -2.1, -1.5):
        g.both(H, "bone", 0.36, -0.68, z, 0.52, -0.3, z + 0.2)
    g.box(H, "bronze", -1.0, -0.75, 0.42, 1.0, 0.75, 0.75)
    for s in (-0.7, 0, 0.7):
        g.box(H, "iron", s - 0.1, 0.7, 0.46, s + 0.1, 1.0, 0.66)
    for y in (-0.4, 0.4):
        g.both(H, "iron", 0.95, y - 0.12, 0.38, 1.35, y + 0.12, 0.66)
    E = "eyes"
    g.both(E, "white", 0.3, 0.3, -1.4, 0.7, 0.55, -1.25)
    g.both(E, "white", 0.8, 0.3, -1.2, 0.9, 0.55, -0.8)
    g.box(E, "white", -0.3, 0.75, 0.7, 0.3, 1.25, 0.85)          # the stone in the collar, on the shooter's side
    J = "jaw"
    g.box(J, "dark", -0.5, -0.3, -2.0, 0.5, 0.0, 0.2)
    g.box(J, "mouth", -0.36, -0.04, -1.8, 0.36, 0.04, 0.0)
    for z in (-1.9, -1.3):
        g.both(J, "bone", 0.3, 0.0, z, 0.46, 0.3, z + 0.18)
    F = "frame"
    # --- the necks that carry them
    g.both(F, "hide", 0.7, 7.9, -3.2, 2.2, 9.2, -1.6, ("y", 22.5, (1.0, 8.5, -1.6)))
    g.both(F, "dark", 0.6, 7.6, -2.0, 1.4, 9.0, 0.6)
    g.box(F, "hide", -0.7, 6.4, -3.0, 0.7, 7.7, -0.9)
    g.both(F, "bronze", 0.62, 6.4, -1.2, 0.8, 8.2, -0.8)
    # --- chains along the frame, a ring at the grip
    for i in range(5):
        a, b = (0.14, 0.05) if i % 2 else (0.05, 0.14)
        g.both(F, "iron", 0.72, 7.5 - 0.35 * i - a, 0.4 + i * 0.55, 0.92, 7.5 - 0.35 * i + a, 0.95 + i * 0.55)
    g.both(F, "bronze", 0.62, 4.2, 3.4, 0.98, 4.8, 5.3)
    S = "slide"
    for i, z in enumerate((-0.4, 0.6, 1.6, 2.6, 3.6)):
        g.both(S, "bronze" if i % 2 else "iron", 0.62, 9.3, z, 0.95, 9.7, z + 0.45, ("z", 22.5, (0.7, 9.5, z)))
    g.both(S, "hot", 0.6, 8.85, -0.6, 0.72, 9.0, 4.2)
    g.both("mag", "bronze", 0.5, 3.0, 3.0, 0.72, 4.2, 5.1)
    g.box("mag", "iron", -0.72, 1.9, 2.5, 0.72, 2.4, 5.7)
    # --- a chain out of the ground: about the origin, going up 20
    for i in range(10):
        y, flat = i * 1.9 - 1.5, i % 2
        w, d = (0.75, 0.22) if flat else (0.22, 0.75)
        for s in (-1, 1):
            x, z = (s * (w - 0.18), 0) if flat else (0, s * (d - 0.18))
            g.box("chain", "iron", x - 0.22, y, z - 0.22, x + 0.22, y + 2.5, z + 0.22)
        g.box("chain", "iron", -w, y, -d, w, y + 0.4, d)
        g.box("chain", "iron", -w, y + 2.1, -d, w, y + 2.5, d)
        g.box("chain_glow", "hot", -0.12, y + 0.8, -0.12, 0.12, y + 1.7, 0.12)
    g.write()


def gear(g, part, mat, r, half, teeth=8):
    """A gear about the origin that turns about x."""
    for a in (-22.5, 0, 22.5, 45):
        g.box(part, mat, -half, -r, -r * 0.2, half, r, r * 0.2, ("x", a, (0, 0, 0)) if a else None)
        if a not in (45,):
            g.box(part, mat, -half, -r * 0.2, -r, half, r * 0.2, r, ("x", a, (0, 0, 0)) if a else None)
    g.box(part, mat, -half * 0.7, -r * 0.72, -r * 0.72, half * 0.7, r * 0.72, r * 0.72)


def timekeeper():
    """Timeless .50: a clockmaker's piece. Walnut and brass, a clock on the left, gears, an hourglass, a pendulum."""
    g = Gun("timekeeper", 50)
    g.mat("walnut", g.speck((110, 66, 38), 0.12, True))
    g.mat("brass", g.speck((214, 166, 78), 0.09))
    g.mat("bright", g.speck((250, 214, 126), 0.05))
    g.mat("ivory", g.speck((250, 242, 218), 0.02))
    g.mat("ink", g.speck((36, 34, 52), 0.08))
    g.mat("steel", g.speck((178, 184, 198), 0.08))
    g.mat("ruby", g.speck((210, 34, 60), 0.06))
    g.mat("sand", g.glow((255, 240, 180), (246, 190, 84)))
    g.mat("glass", g.speck((214, 240, 244), 0.03), 70)
    S, F = "slide", "frame"
    g.both(S, "bright", 0.48, 9.35, -4.4, 0.6, 9.5, 4.6)
    g.both(S, "walnut", 0.48, 8.5, 1.4, 0.64, 9.3, 4.4)
    for z in (-3.9, -2.9, -1.9, -0.9):
        g.both(S, "brass", 0.48, 8.5, z, 0.62, 9.3, z + 0.25)
    gear(g, "gear", "brass", 1.0, 0.13)
    g.box("gear", "ruby", -0.2, -0.2, -0.2, 0.2, 0.2, 0.2)
    # --- the clock: rim, face, marks; its middle is 2.35, 8.3
    cx, cy, z = 2.35, 8.3, 3.95
    g.box(F, "brass", 0.5, 7.9, 2.9, 1.5, 8.6, 3.5)
    for a, b in ((1.5, 0.62), (0.62, 1.5), (1.14, 1.14)):
        g.box(F, "brass", cx - a - 0.16, cy - b - 0.16, z - 0.75, cx + a + 0.16, cy + b + 0.16, z - 0.18)
        g.box(F, "ivory", cx - a, cy - b, z - 0.3, cx + a, cy + b, z - 0.06)
    g.box(F, "bright", cx - 0.22, cy + 1.6, z - 0.6, cx + 0.22, cy + 2.05, z - 0.3)
    for k in range(12):
        a, big = math.radians(k * 30), k % 3 == 0
        x, y, s = cx + math.sin(a) * 1.2, cy + math.cos(a) * 1.2, 0.13 if big else 0.07
        g.box(F, "ink" if k else "ruby", x - s, y - s, z - 0.08, x + s, y + s, z - 0.02)
    g.box("hour", "ink", -0.11, -0.15, -0.02, 0.11, 0.72, 0.05)
    g.box("minute", "ink", -0.06, -0.2, 0.06, 0.06, 1.12, 0.12)
    g.box("minute", "ruby", -0.14, -0.14, 0.1, 0.14, 0.14, 0.18)
    # --- the hourglass under the muzzle
    for y in (7.15, 3.85):
        g.box(F, "walnut", -1.0, y, -4.2, 1.0, y + 0.3, -2.2)
        g.box(F, "brass", -0.85, y - 0.1, -4.05, 0.85, y + 0.4, -2.35)
    for x in (-0.82, 0.82):
        for zz in (-4.02, -2.38):
            g.box(F, "brass", x - 0.09, 4.1, zz - 0.09, x + 0.09, 7.2, zz + 0.09)
    for y0, y1, r in ((5.75, 7.1, 0.62), (4.15, 5.4, 0.62), (5.35, 5.8, 0.22)):
        g.box("glass", "glass", -r, y0, -3.2 - r, r, y1, -3.2 + r)
    g.box("sand", "sand", -0.5, 0.0, -0.5, 0.5, 1.2, 0.5)
    # --- the pendulum on the right, about the origin
    P = "pendulum"
    g.box(P, "brass", -0.06, -2.1, -0.06, 0.06, 0.1, 0.06)
    for a, b in ((0.55, 0.28), (0.28, 0.55), (0.42, 0.42)):
        g.box(P, "bright", -0.12, -2.4 - a, -b, 0.12, -2.4 + a, b)
    g.box(F, "walnut", -1.5, 7.7, 1.8, -0.5, 8.2, 2.6)
    g.box("mag", "brass", -0.62, 3.3, 2.0, 0.62, 3.8, 5.0)
    g.both("mag", "ivory", 0.48, 4.2, 2.8, 0.6, 5.2, 4.2)
    g.write()


def snowball():
    """UMP45: a snow cannon. A fan in a ring at the muzzle, a globe with a fir on the left, icicles, a scarf round the magazine."""
    g = Gun("snowball", 45)
    g.mat("ice", g.speck((166, 212, 240), 0.06))
    g.mat("snow", g.speck((248, 252, 255), 0.025))
    g.mat("blue", g.speck((46, 96, 160), 0.08))
    g.mat("steel", g.speck((196, 206, 218), 0.06))
    g.mat("wool", lambda x, y: (206, 44, 48) if (y // 5) % 2 else (246, 240, 232))
    g.mat("red", g.speck((206, 44, 48), 0.08))
    g.mat("fir", g.speck((36, 112, 62), 0.16))
    g.mat("bark", g.speck((96, 64, 40), 0.12))
    g.mat("flake", g.glow((255, 255, 255), (214, 238, 255)))
    g.mat("glass", g.speck((220, 242, 255), 0.02), 60)
    F = "frame"
    # --- the ring round the fan
    r, c, zz = 2.35, 10.5, -13.3
    q = r * 0.55
    for x0, y0, x1, y1 in ((-q, r - 0.3, q, r), (-q, -r, q, -r + 0.3), (-r, -q, -r + 0.3, q), (r - 0.3, -q, r, q)):
        g.box(F, "blue", x0, c + y0, zz, x1, c + y1, zz + 2.0)
        g.box(F, "snow", x0 * 1.02, c + y0 * 1.02, zz - 0.15, x1 * 1.02, c + y1 * 1.02, zz + 0.2)
    d = (r + q) / 2 - 0.1
    for sx in (-1, 1):
        for sy in (-1, 1):
            g.box(F, "blue", sx * d - 0.72, c + sy * d - 0.15, zz, sx * d + 0.72, c + sy * d + 0.15, zz + 2.0, ("z", -45 * sx * sy, (sx * d, c + sy * d, zz)))
    for s in (-1, 1):
        g.box(F, "steel", *sorted3(s * 0.5, c - 0.15, zz + 1.5, s * (r - 0.1), c + 0.15, zz + 1.8))
    # --- the fan about the origin
    for a in (0, 45, -45):
        g.box("fan", "steel", -0.3, -1.85, -0.1, 0.3, 1.85, 0.1, ("z", a, (0, 0, 0)) if a else None)
    g.box("fan", "steel", -1.85, -0.3, -0.1, 1.85, 0.3, 0.1)
    g.box("fan", "red", -0.45, -0.45, -0.45, 0.45, 0.45, 0.2)
    # --- snow lying on it, icicles below
    for i, (z0, z1, h) in enumerate(((-8.8, -5.0, 0.3), (-5.2, -1.5, 0.45))):
        g.both(F, "snow", 0.62, 12.35, z0, 1.35, 12.55 + h, z1)
        g.both(F, "snow", 1.0, 12.0, z0 + 0.4, 1.6, 12.5, z1 - 0.7)
    for i in range(6):
        z, l = -9.0 + i * 1.05, (1.5, 0.8, 1.9, 1.1, 1.6, 0.7)[i]
        g.both(F, "ice", 0.75, 8.9 - l, z, 0.98, 9.2, z + 0.28)
        g.both(F, "flake", 0.8, 8.5 - l, z + 0.06, 0.92, 8.95 - l, z + 0.2)
    g.both(F, "blue", 0.92, 9.8, -0.6, 1.1, 11.4, 6.5)
    for z in (0.4, 2.4, 4.4):
        g.box(F, "snow", -1.2, 10.4, z, -1.08, 10.6, z + 1.2)
        g.box(F, "snow", -1.2, 10.0, z + 0.5, -1.08, 11.0, z + 0.7)
    # --- the globe: base, snow, tree; its middle is 2.75, 10.9, 3.4
    x, y, z = 2.75, 10.9, 3.4
    g.box(F, "blue", 1.0, 9.3, 2.6, 2.0, 9.9, 4.2)
    g.box(F, "red", x - 1.05, 9.25, z - 1.05, x + 1.05, 9.85, z + 1.05)
    g.box(F, "steel", x - 0.9, 9.8, z - 0.9, x + 0.9, 9.98, z + 0.9)
    g.box(F, "snow", x - 0.8, 9.95, z - 0.8, x + 0.8, 10.2, z + 0.8)
    g.box(F, "bark", x - 0.1, 10.2, z - 0.1, x + 0.1, 10.5, z + 0.1)
    for y0, w in ((10.4, 0.55), (10.8, 0.4), (11.2, 0.24)):
        g.box(F, "fir", x - w, y0, z - w, x + w, y0 + 0.45, z + w)
        g.box(F, "snow", x - w * 0.8, y0 + 0.42, z - w * 0.8, x + w * 0.8, y0 + 0.5, z + w * 0.8)
    for a, b in ((1.15, 0.75), (0.75, 1.15)):
        g.box("globe", "glass", x - a, y - 0.95, z - b, x + a, y + 0.95, z + b)
    g.box("globe", "glass", x - 0.75, y + 0.9, z - 0.75, x + 0.75, y + 1.25, z + 0.75)
    for (a, b, k) in ((0.7, 0.2, 0.3), (-0.5, 0.6, -0.4), (0.2, -0.5, 0.7), (-0.8, -0.1, 0.1), (0.4, 0.7, -0.6)):
        g.box("flakes", "flake", a - 0.07, b - 0.07, k - 0.07, a + 0.07, b + 0.07, k + 0.07)
    # --- the scarf
    g.box("mag", "wool", -0.95, 5.6, -1.95, 0.95, 7.4, 1.55)
    g.box("mag", "wool", -1.1, 6.0, -1.0, -0.9, 7.0, 0.6)
    g.box("scarf", "wool", -0.12, -3.6, -0.45, 0.12, 0.3, 0.45)
    g.box("scarf", "red", -0.1, -4.1, -0.4, 0.1, -3.6, 0.4)
    # --- the ball itself, a block wide, round the middle
    B = "ball"
    for a, b, c2 in ((8, 5, 5), (5, 8, 5), (5, 5, 8), (7, 7, 4), (7, 4, 7), (4, 7, 7), (6.4, 6.4, 6.4)):
        g.box(B, "snow", -a, -b, -c2, a, b, c2)
    for (a, b, c2) in ((4, 5, 5.6), (-5.4, 3, 4), (3, -5.6, -4.6), (-3, 5, -5.8), (5.6, -2, -4)):
        g.box(B, "ice", a - 1.2, b - 1.2, c2 - 1.2, a + 1.2, b + 1.2, c2 + 1.2)
    g.write()


def inhale_exhale():
    """Double-barrel: bellows under the barrels, two trumpets, a cloud that holds its breath on the left of the breech."""
    g = Gun("inhale_exhale", 12)
    g.mat("leather", g.speck((140, 82, 50), 0.12, True))
    g.mat("fold", g.speck((92, 50, 32), 0.14, True))
    g.mat("wood", g.speck((128, 88, 54), 0.12, True))
    g.mat("brass", g.speck((214, 168, 84), 0.09))
    g.mat("blue", g.speck((76, 148, 220), 0.07))
    g.mat("red", g.speck((222, 92, 58), 0.07))
    g.mat("cloud", g.speck((244, 248, 255), 0.03))
    g.mat("shade", g.speck((198, 212, 236), 0.05))
    g.mat("pink", g.speck((250, 178, 188), 0.05))
    g.mat("ink", g.speck((62, 70, 104), 0.06))
    g.mat("dark", g.speck((26, 24, 30), 0.1))
    F = "front"
    g.box(F, "wood", -1.9, 7.1, -10.6, 1.9, 7.5, -1.4)
    g.both(F, "brass", 1.75, 6.95, -10.7, 2.05, 7.65, -10.1)
    g.both(F, "brass", 1.75, 6.95, -1.9, 2.05, 7.65, -1.3)
    for z in (-14.6, -11.8):
        g.both(F, "brass", 0.05, 8.35, z, 1.35, 8.55, z + 0.6)
        g.both(F, "brass", 1.2, 8.4, z, 1.4, 9.7, z + 0.6)
    # one fold of leather, 1 high, hanging from the origin; four of them make the bellows
    g.box("fold", "fold", -1.35, -0.55, -9.9, 1.35, 0.0, -2.1)
    g.box("fold", "leather", -1.8, -0.95, -10.4, 1.8, -0.5, -1.6)
    g.box("board", "wood", -1.9, -0.45, -10.6, 1.9, 0.0, -1.4)
    g.box("board", "brass", -0.45, -0.7, -7.0, 0.45, -0.4, -5.0)
    g.box("board", "wood", -0.35, -0.5, -1.5, 0.35, -0.1, 1.2)
    # --- the trumpets, drawn 12 further forward; blue breathes in, red out
    H = "horns"
    for s, m in ((1, "blue"), (-1, "red")):
        for k, (z0, z1, r) in enumerate(((-10.4, -9.6, 0.62), (-11.3, -10.4, 0.78), (-12.1, -11.3, 0.98), (-12.7, -12.1, 1.18))):
            cx, cy, q = s * (0.62 + 0.18 * k), 9.1 - 0.12 * k, r * 0.6
            t = 0.16
            for x0, y0, x1, y1 in ((-q, r - t, q, r), (-q, -r, q, -r + t), (-r, -q, -r + t, q), (r - t, -q, r, q)):
                g.box(H, "brass" if k == 3 else m, cx + x0, cy + y0, z0, cx + x1, cy + y1, z1)
            dd = (r + q) / 2 - 0.04
            for sx in (-1, 1):
                for sy in (-1, 1):
                    g.box(H, m, cx + sx * dd - 0.24 * r, cy + sy * dd - 0.08, z0, cx + sx * dd + 0.24 * r, cy + sy * dd + 0.08, z1,
                          ("z", -45 * sx * sy, (cx + sx * dd, cy + sy * dd, z0)))
    # --- the cloud: its middle is 2.75, 8.6, face to the shooter; the cheeks are parts of their own
    R, x, y = "rear", 2.75, 8.6
    g.box(R, "cloud", x - 1.3, y - 0.9, 1.0, x + 1.3, y + 1.0, 2.9)
    g.box(R, "cloud", x - 0.9, y + 0.8, 1.2, x + 0.5, y + 1.6, 2.6)
    g.box(R, "cloud", x + 0.2, y + 0.6, 1.4, x + 1.5, y + 1.25, 2.5)
    g.box(R, "shade", x - 1.6, y - 0.6, 1.2, x + 1.6, y + 0.4, 2.4)
    g.box(R, "shade", x - 1.1, y - 1.2, 1.3, x + 1.1, y - 0.8, 2.5)
    for s in (-1, 1):
        g.box(R, "ink", *sorted3(x + s * 0.35, y + 0.42, 2.86, x + s * 0.9, y + 0.54, 2.96))
        g.box(R, "ink", *sorted3(x + s * 0.3, y + 0.5, 2.86, x + s * 0.42, y + 0.62, 2.96))
        g.box(R, "ink", *sorted3(x + s * 0.83, y + 0.5, 2.86, x + s * 0.95, y + 0.62, 2.96))
    g.box(R, "shade", x - 0.3, y - 0.72, 2.8, x + 0.3, y - 0.2, 3.0)
    g.box(R, "ink", x - 0.16, y - 0.58, 2.9, x + 0.16, y - 0.34, 3.04)
    g.box(R, "brass", 1.2, 7.7, 1.2, 1.7, 8.2, 2.2)
    g.both(R, "brass", 0.75, 7.6, 11.0, 0.98, 8.2, 14.0)
    for a, b, c in ((0.62, 0.42, 0.42), (0.42, 0.62, 0.42), (0.42, 0.42, 0.62), (0.52, 0.52, 0.5)):
        g.box("cheek", "cloud", -a, -b, -c, a, b, c)
    g.box("cheek", "pink", -0.28, -0.26, 0.58, 0.28, 0.2, 0.66)
    g.write()


def spectrum():
    """M16A1: pearl and glass. Five crystals along the left, a rainbow down the side, a prism before the muzzle."""
    g = Gun("spectrum", 16)
    g.mat("pearl", lambda x, y: [int(v + 12 * math.sin((x + y * 1.7) * 0.32 + i * 2.1)) for i, v in enumerate((234, 230, 240))])
    g.mat("silver", g.speck((198, 206, 222), 0.05))
    g.mat("white", g.speck((255, 255, 255), 0.03))
    g.mat("facet", lambda x, y: (255, 255, 255) if (x - y) % 13 < 5 else (206, 206, 206))
    rain = ("red", (255, 74, 52)), ("yellow", (255, 226, 60)), ("green", (92, 240, 74)), ("blue", (74, 176, 255)), ("violet", (180, 92, 255))
    for n, c in rain:
        g.mat(n, g.speck(c, 0.04))
    g.tinted |= {"crystal", "prism"}
    F = "frame"
    # --- the rail the crystals stand on, a silver cup for each
    # (the crystals themselves are set in a fan by WonderWorksLooks)
    for a, b in ((1.5, 0.62), (0.62, 1.5), (1.14, 1.14)):
        g.box(F, "silver", 2.1 - a, 9.6 - b, -0.9, 2.1 + a, 9.6 + b, -0.2)
        g.box(F, "pearl", 2.1 - a * 0.8, 9.6 - b * 0.8, -0.3, 2.1 + a * 0.8, 9.6 + b * 0.8, 0.0)
    # a crystal standing on the origin
    C = "crystal"
    g.box(C, "facet", -0.34, 0.0, -0.34, 0.34, 1.3, 0.34)
    g.box(C, "facet", -0.34, 0.0, -0.34, 0.34, 1.2, 0.34, ("y", 45, (0, 0, 0)))
    g.box(C, "facet", -0.22, 1.25, -0.22, 0.22, 1.7, 0.22)
    g.box(C, "white", -0.1, 1.65, -0.1, 0.1, 2.0, 0.1)
    # --- the rainbow: five stripes along both sides of the body and the stock
    for i, (n, _) in enumerate(rain):
        g.both(F, n, 1.0, 9.9 - i * 0.24, 2.2, 1.1, 10.12 - i * 0.24, 10.6)
        g.both(F, n, 1.0, 9.2 - i * 0.24, 13.0, 1.1, 9.42 - i * 0.24, 21.6)
    g.both(F, "silver", 0.98, 10.12, 2.0, 1.14, 10.3, 10.8)
    g.both(F, "silver", 0.98, 8.76, 2.0, 1.14, 8.94, 10.8)
    # --- the claw that holds the prism
    g.box(F, "silver", -0.7, 8.85, -15.6, 0.7, 10.25, -14.8)
    P = "prism"
    for a in (0, 45):
        g.box(P, "facet", -0.85, -0.85, -0.9, 0.85, 0.85, 0.7, ("z", a, (0, 0, 0)) if a else None)
    g.box(P, "white", -0.5, -0.5, -1.5, 0.5, 0.5, 1.1)
    g.both("mag", "silver", 0.48, 4.4, 2.6, 0.62, 4.7, 5.2)
    for i, (n, _) in enumerate(rain):
        g.both("mag", n, 0.46, 5.0 + i * 0.5, 2.8, 0.58, 5.3 + i * 0.5, 5.0)
    g.box("mag", "pearl", -0.66, 2.9, 2.2, 0.66, 3.5, 5.6)
    g.write()


def harvester():
    """Springfield 1873: the farm at harvest moon. A jack-o'-lantern by the lock, ears of wheat, a crow, a scythe's blade."""
    g = Gun("harvester", 1873)
    g.mat("wood", g.speck((126, 108, 86), 0.13, True))
    g.mat("pumpkin", g.speck((226, 112, 24), 0.09, True))
    g.mat("groove", g.speck((168, 72, 14), 0.1, True))
    g.mat("stem", g.speck((82, 104, 42), 0.14))
    g.mat("iron", g.speck((78, 80, 90), 0.14))
    g.mat("edge", g.speck((212, 218, 230), 0.06))
    g.mat("rope", lambda x, y: (196, 164, 104) if (x + y) % 6 < 3 else (150, 118, 70))
    g.mat("feather", g.speck((30, 30, 42), 0.2))
    g.mat("sheen", g.speck((58, 58, 88), 0.14))
    g.mat("beak", g.speck((214, 160, 50), 0.08))
    g.mat("white", g.speck((255, 255, 255), 0.05))
    g.mat("eye", g.glow((255, 220, 120), (255, 90, 30)))
    g.tinted |= {"face", "ear"}
    F = "frame"
    # --- the pumpkin: its middle is 2.45, 9.2, 2.0
    x, y, z = 2.45, 9.2, 2.0
    for a, b, c in ((1.35, 0.85, 1.0), (1.0, 1.0, 1.25), (1.15, 0.95, 1.15)):
        g.box(F, "pumpkin", x - a, y - b, z - c, x + a, y + b, z + c)
    for s in (-0.55, 0.55):
        g.box(F, "groove", x + s - 0.07, y - 0.9, z - 1.27, x + s + 0.07, y + 1.03, z + 1.27)
    g.box(F, "stem", x - 0.18, y + 0.95, z - 0.18, x + 0.18, y + 1.5, z + 0.18, ("z", 22.5, (x, y + 1, z)))
    g.box(F, "stem", x - 0.8, y + 0.98, z - 0.3, x - 0.1, y + 1.08, z + 0.4)
    g.box(F, "iron", 0.8, 8.4, 1.6, 1.4, 8.9, 2.4)
    zf = z + 1.24
    for s in (-1, 1):
        g.box("face", "white", *sorted3(x + s * 0.28, y + 0.12, zf, x + s * 0.82, y + 0.34, zf + 0.08))
        g.box("face", "white", *sorted3(x + s * 0.4, y + 0.3, zf, x + s * 0.7, y + 0.58, zf + 0.08))
        g.box("face", "white", *sorted3(x + s * 0.55, y - 0.38, zf, x + s * 0.85, y - 0.14, zf + 0.08))
    g.box("face", "white", x - 0.6, y - 0.6, zf, x + 0.6, y - 0.36, zf + 0.08)
    for a in (-0.32, 0.12):
        g.box("face", "white", a + x, y - 0.4, zf, a + x + 0.2, y - 0.24, zf + 0.08)
    # --- wheat stands on a plank on the left; an ear of it about the origin
    g.box(F, "wood", 0.9, 9.0, -11.4, 1.7, 9.65, -1.7)
    for zz in (-11.0, -6.4, -2.4):
        g.box(F, "rope", 0.85, 8.95, zz, 1.76, 9.7, zz + 0.4)
    E = "ear"
    g.box(E, "white", -0.05, 0.0, -0.05, 0.05, 1.6, 0.05)
    for i in range(4):
        g.box(E, "white", -0.2, 1.2 + i * 0.3, -0.12, 0.2, 1.42 + i * 0.3, 0.12)
        g.box(E, "white", -0.12, 1.3 + i * 0.3, -0.2, 0.12, 1.52 + i * 0.3, 0.2)
    g.box(E, "white", -0.04, 2.5, -0.04, 0.04, 3.0, 0.04)
    g.box(F, "wood", -1.7, 10.2, -7.2, -0.7, 10.55, -3.6)
    # --- the blade, drawn 16 further forward: a bow of iron from the barrel down and back
    B = "blade"
    g.box(B, "rope", -0.95, 8.2, -6.6, 0.95, 10.4, -5.4)
    pts = ((-6.6, 8.3), (-8.6, 7.9), (-10.6, 7.2), (-12.4, 6.1), (-13.8, 4.7), (-14.7, 3.1))
    for i in range(5):
        (z1, y1), (z0, y0) = pts[i], pts[i + 1]
        w = 1.5 - 0.24 * i
        lo, hi = min(y0, y1), max(y0, y1)
        g.box(B, "iron", -0.14, lo + 0.1, z0, 0.14, hi + 0.25 + w * 0.3, z1 + 0.25)
        g.box(B, "edge", -0.06, lo - w * 0.5, z0 + 0.1, 0.06, lo + 0.2 + w * 0.2, z1 + 0.3)
    # --- the crow, standing on the origin
    C = "crow"
    g.box(C, "feather", -0.5, 0.5, -0.8, 0.5, 1.5, 0.9)
    g.box(C, "feather", -0.36, 0.7, 0.8, 0.36, 1.1, 2.1, ("x", -22.5, (0, 1, 0.8)))
    g.both(C, "beak", 0.15, 0.0, -0.15, 0.27, 0.55, -0.03)
    g.both(C, "beak", 0.1, 0.0, -0.4, 0.32, 0.08, 0.05)
    K = "crow_head"
    g.box(K, "feather", -0.42, -0.35, -0.65, 0.42, 0.5, 0.3)
    g.box(K, "beak", -0.13, -0.15, -1.4, 0.13, 0.12, -0.6)
    g.both(K, "eye", 0.38, 0.08, -0.45, 0.46, 0.26, -0.27)
    g.box("wing", "feather", -1.5, -0.06, -0.6, 0.0, 0.06, 0.9)
    g.box("wing", "sheen", -2.6, -0.05, -0.3, -1.4, 0.05, 1.1)
    g.write()


PARTS = [trinity, timekeeper, snowball, inhale_exhale, spectrum, harvester]

ROUGH = {
    "trinity_shoot": (110, 420, 0.14, 0.9), "timekeeper_shoot": (70, 640, 0.8, 0.8), "snowball_shoot": (60, 240, 0.25, 0.5),
    "inhale_exhale_shoot": (50, 180, 0.5, 0.9), "spectrum_shoot": (300, 1500, 0.2, 0.4), "harvester_shoot": (45, 260, 1.1, 1.4),
    **{g + "_draw": (120, 420, 0.4, 0.4) for g in GUNS},
    "timekeeper_reload_empty": (200, 700, 2.2, 0.3), "timekeeper_reload_tactical": (200, 700, 1.7, 0.3),
    "snowball_reload_empty": (120, 380, 2.6, 0.5), "snowball_reload_tactical": (120, 380, 1.9, 0.5),
    "inhale_exhale_reload_empty": (90, 320, 2.0, 0.5), "inhale_exhale_reload_tactical": (90, 320, 1.4, 0.5),
    "spectrum_reload_empty": (260, 900, 2.4, 0.2), "spectrum_reload_tactical": (260, 900, 1.6, 0.2),
}
WORLD = {
    "wonder_howl": ((520, 160, 0.45, 0.2), "A hound howls"), "wonder_chain": ((300, 900, 0.4, 0.9), "Chains snap tight"),
    "wonder_bark": ((40, 260, 0.9, 1.5), "A hound's bark explodes"), "wonder_clock": ((110, 660, 0.9, 0.1), "Time slows down"),
    "wonder_tick": ((900, 1500, 0.06, 0.2), "A clock ticks"), "wonder_snow": ((90, 260, 0.3, 1.1), "A snowball bursts"),
    "wonder_inhale": ((420, 110, 0.9, 0.9), "A giant breathes in"), "wonder_exhale": ((60, 380, 0.9, 1.3), "A giant breathes out"),
    "wonder_prism": ((520, 1560, 0.9, 0.1), "All colours burst"), "wonder_reap": ((330, 990, 0.7, 0.2), "A soul is harvested"),
    "wonder_wilt": ((90, 330, 0.6, 0.6), "The harvest withers"),
}
TEXT = {
    "trinity": ("Trinity", "land all three of a burst: the first pulls monsters together, the second chains them, the third blows up."),
    "timekeeper": ("Timekeeper", "time runs slowly where a bullet lands, up to three clocks at once."),
    "snowball": ("Snowball", "snowballs that grow as they fly; the farther, the harder."),
    "inhale_exhale": ("Inhale/Exhale", "one barrel breathes monsters in and holds them, the other blows them away."),
    "spectrum": ("Spectrum", "fire, lightning, acid, frost, force, in that order; all five on one monster burst."),
    "harvester": ("The Harvester", "a kill gives the round back and makes the next shot stronger, until one does not kill."),
}
