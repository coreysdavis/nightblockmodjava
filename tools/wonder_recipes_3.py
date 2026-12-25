"""
The sounds of the six wonder weapons of 0.121.0 (run through make_wonder_sounds.py). Their materials:
  switchboard   bakelite, relays, a rotary dial and two telephone bells; everything through a narrow wire
  overclock     fans, coils and steam; pitch that climbs, no wood and no bell
  centipede     walnut shells and dry legs: many small clicks in a row, 700-3000 Hz, no buzz (that is the Locust)
  rainmaker     water in a copper tub, a rusty vane, thunder
  midas_touch   heavy gold on marble: slow, thick rings
  metronome     an upright piano, a double bass, brushes and a wood block; 120 beats a minute, C minor
"""
from wonder_synth import *  # noqa: F403
from wonder_recipes_2 import FULL, handled, puff, pulses, reloads, takes, thump


# ------------------------------------------------------------------------------------------- Switchboard
def relay_tick(r, pitch=1.0):
    """A relay's arm falls on its contact, and bounces once."""
    one = struck(r, 0.03, 1450 * pitch, ((1, 0, 0.004), (1.7, -4, 0.003), (2.6, -9, 0.002)), 0.01)
    return stack(0.06, (one, 0, 0), (band(noise(r, 0.012), 900, 4500) * fall(0.012, 0.002, 0.0002), 0, -4), (one, 0.017, -9))


def wire(y, dirt=9):
    """What an old telephone leaves of a sound."""
    return resonance(resonance(band(drive(band(y, 420, 2600, 3), dirt, 0.15), 450, 2500, 3), 900, 3, 6), 1750, 4, 4)


def phone_bell(r, f, seconds=0.5):
    return struck(r, seconds, f, ((1, 0, 0.13), (2.02, -5, 0.08), (3.01, -14, 0.035)), 0.0016)


def dial(r, seconds, rate):
    """The dial runs back: a governor's whirr with a click for every number."""
    n = curve(seconds, (0, rate), (seconds, rate * 0.86))
    clicks = pulses(r, seconds, n, relay_tick(r, 0.8), 0.15)
    whirr = moving(tone(r, n * 9, FULL[:12], voices=2, cents=20, drift=25), 250, 1500, 2) * np.clip((seconds - t(seconds)) / 0.05, 0, 1)
    return stack(seconds, (clicks, 0, 0), (whirr, 0, -12))


def switchboard_crack(r):
    return drive(stack(0.13, (thump(0.09, 340, 130, 0.012), 0, -2), (puff(r, 0.05, 500, 5200, 1500, 0.007, 0.0003), 0, -2), (low(clip("knock", 5, 0.08), 2600), 0, -6)), 6, 0.1)


def switchboard_shoot():
    r = rng("switchboard_shoot")
    y = stack(0.16, (switchboard_crack(r), 0, 0), (relay_tick(r), 0.03, -4), (wire(switchboard_crack(r), 14), 0.012, -4))
    return room(r, y, 0.12, size=0.004, wet=-22, bright=2600)


def switchboard_draw():
    """Receiver off the hook, the dial tone for a moment, cut off."""
    r = rng("switchboard_draw")
    d = 0.24
    hum = wire(np.sin(phase(np.full(ns(d), 350.0))) + np.sin(phase(np.full(ns(d), 440.0))), 4) * np.clip(np.minimum(t(d) / 0.01, (d - t(d)) / 0.004), 0, 1)
    y = stack(0.55, (low(clip("tube", -5, 0.14), 2200), 0, -1), (low(clip("tin", -5, 0.12), 2600), 0.012, -8), (hum, 0.12, -7), (relay_tick(r, 0.8), 0.36, -2), (low(clip("knock", 0, 0.12), 1500), 0.36, -5))
    return room(r, y, 0.15, size=0.005, wet=-21, bright=2400)


def switchboard_reload(seconds, feed):
    r = rng("switchboard_reload")
    y = np.zeros(ns(seconds))
    for k in range(2):                                                         # plugs out
        y += stack(seconds, (low(clip("tube", 2 + 2 * k, 0.1), 2600), 0.05 + 0.13 * k, -3 - k), (relay_tick(r, 0.9), 0.05 + 0.13 * k, -6))
    run = max(0.35, feed - 0.65)
    y += stack(seconds, (dial(r, run, 13), 0.42, -5))
    for k, at in enumerate((feed - 0.12, feed)):                               # plugs in
        y += stack(seconds, (low(clip("knock", 3 - 2 * k, 0.15), 1700), at, -3 + 3 * k), (relay_tick(r, 1.0 + 0.1 * k), at + 0.006, -5))
    y += stack(seconds, (phone_bell(r, 932.3, 0.3), min(seconds - 0.3, feed + 0.13), -10))
    return room(r, y + handled(r, seconds, 0.4, feed - 0.15, 5, -19), 0.18, size=0.006, wet=-20, bright=2500)


def plug():
    """A call box stands up: the plug goes home, and the telephone rings twice."""
    r = rng("wonder_plug")
    y = stack(0.95, (low(clip("knock", -3, 0.25), 1400), 0, 0), (relay_tick(r, 0.8), 0.012, -5), (low(clip("bounce", -4, 0.2), 2400), 0.03, -10))
    for k in range(2):
        at = 0.16 + 0.2 * k
        y += stack(0.95, (phone_bell(r, 932.3), at, -5), (phone_bell(r, 1174.7), at + 0.05, -6))
    return room(r, y, 0.25, size=0.01, wet=-20, bright=2800)


def call(take):
    r = rng("wonder_call%d" % take)
    y = wire(stack(0.1, (switchboard_crack(r), 0, 0), (relay_tick(r, 0.9 + 0.1 * take), 0.02, -8)), 13)
    horn = resonance(y, 620 + 40 * take, 5, 7)
    return horn * np.clip((0.1 - t(0.1)) / 0.03, 0, 1)


# ------------------------------------------------------------------------------------------- Overclock
def fan(r, seconds, f):
    """Blades and a small motor: f is the blade rate in Hz."""
    motor = moving(tone(r, f, FULL[:14], voices=3, cents=9, drift=8), 120, np.clip(f * 9, 500, 3200), 2)
    air = moving(noise(r, seconds), 250, np.clip(f * 14, 600, 3600), 2) * (1 + 0.5 * np.sin(phase(f)))
    return motor * 0.5 + air


def spark(r, bright=1.0):
    """One short electric snap."""
    s = 0.05
    buzz = np.sign(np.sin(phase(curve(s, (0, 420), (s, 190), log=True)))) * fall(s, 0.009, 0.0003)
    return stack(s, (moving(buzz, 260, curve(s, (0, 4200 * bright), (s, 900), log=True), 2), 0, 0), (band(noise(r, s), 900, 5000 * bright) * fall(s, 0.004, 0.0002), 0, -4))


def overclock_shoot():
    r = rng("overclock_shoot")
    return drive(stack(0.1, (spark(r), 0, 0), (thump(0.07, 240, 90, 0.014), 0, -1), (tone(r, curve(0.06, (0, 760), (0.06, 420), log=True), ((1, 1), (2, 0.4))) * fall(0.06, 0.014), 0.003, -9)), 6, 0.1)


def overclock_draw():
    r = rng("overclock_draw")
    f = curve(0.65, (0, 28), (0.4, 105), (0.65, 118), log=True)
    y = stack(0.75, (relay_tick(r, 0.6), 0, -4), (low(clip("tin", -8, 0.12), 2200), 0, -5), (fan(r, 0.65, f) * curve(0.65, (0, 0.1), (0.35, 1), (0.65, 0)), 0.04, 0))
    return room(r, y, 0.15, size=0.005, wet=-22, bright=2400)


def steam(r, seconds, top, tau, attack=0.012):
    y = moving(noise(r, seconds), curve(seconds, (0, 700), (seconds, 350), log=True), curve(seconds, (0, top), (seconds, top * 0.3), log=True), 2)
    return y * fall(seconds, tau, attack) * (1 + 0.25 * wander(r, seconds, 40))


def overclock_reload(seconds, feed):
    r = rng("overclock_reload")
    f = curve(0.6, (0, 105), (0.6, 30), log=True)
    y = stack(seconds, (relay_tick(r, 0.7), 0.05, -5), (steam(r, 0.5, 4200, 0.12), 0.07, -4), (fan(r, 0.6, f) * curve(0.6, (0, 0.8), (0.6, 0)), 0.05, -9),
              (low(clip("metal", -4, 0.25), 2400), feed - 0.01, -2), (low(clip("knock", 0, 0.2), 1500), feed, 0), (relay_tick(r, 0.9), feed + 0.03, -6))
    up = max(0.2, seconds - feed - 0.08)
    y += stack(seconds, (fan(r, up, curve(up, (0, 30), (up, 115), log=True)) * curve(up, (0, 0.2), (up * 0.7, 1), (up, 0)), feed + 0.06, -6))
    return room(r, y + handled(r, seconds, 0.5, feed - 0.05, 6, -18), 0.16, size=0.005, wet=-21, bright=2400)


def spool():
    """One stage hotter: a coil winds itself up and stays a moment at the top."""
    r = rng("wonder_spool")
    s = 0.75
    f = curve(s, (0, 130), (0.45, 392), (s, 400), log=True)
    y = moving(tone(r, f, FULL[:12], voices=4, cents=12, drift=6), 110, curve(s, (0, 500), (0.45, 2800), (s, 1200), log=True), 2) * curve(s, (0, 0), (0.05, 0.5), (0.42, 1), (s, 0))
    return stack(s, (y, 0, 0), (fan(r, s, f * 0.3) * curve(s, (0, 0.2), (0.45, 1), (s, 0)), 0, -7), (spark(r), 0.44, -9))


STREAM = 1.4


def stream(take):
    """The stream. The game starts it again every 0.4 s at a pitch of 0.75 to 1.25, so it swells and fades as one long hump:
    any three or four of them on top of each other add up to an even flow, and there is no edge to hear."""
    r = rng("wonder_stream%d" % take)
    s = STREAM
    x = np.full(ns(s), 1.0)
    core = moving(tone(r, x * 98, FULL[:20], voices=7, cents=26, drift=20, rate=7), 70, 1500, 2)
    air = moving(noise(r, s), 300, 2600, 2)
    high_ = moving(tone(r, x * 588, ((1, 1), (2.01, 0.4)), voices=7, cents=40, drift=30, rate=9), 400, 2000, 2)
    return stack(s, (core, 0, 0), (air, 0, -3), (high_, 0, -10)) * np.sin(np.pi * np.linspace(0, 1, ns(s))) ** 2


def vent():
    """It lets off steam, and the hot metal ticks as it cools."""
    r = rng("wonder_vent")
    s = 1.5
    ticks = np.zeros(ns(s))
    at, gap = 0.5, 0.05
    while at < 1.35:
        ticks += stack(s, (struck(r, 0.09, r.uniform(900, 1500), ((1, 0, 0.014), (2.3, -7, 0.007)), 0.004), at, -12 - 7 * (at - 0.5)))
        at += gap * r.uniform(0.7, 1.3)
        gap *= 1.3
    f = curve(0.7, (0, 110), (0.7, 24), log=True)
    y = stack(s, (steam(r, 1.0, 5000, 0.24, 0.008), 0, 0), (fan(r, 0.7, f) * curve(0.7, (0, 1), (0.7, 0)), 0, -7), (low(clip("tin", -7, 0.12), 2200), 0, -9))
    return room(r, y + ticks, 0.3, size=0.01, wet=-20, bright=2600)


# ------------------------------------------------------------------------------------------- Centipede
def leg(r, pitch=1.0):
    """One hard foot on a hard floor: a nut shell tapped."""
    f = r.uniform(850, 1150) * pitch
    return stack(0.035, (struck(r, 0.035, f, ((1, 0, 0.005), (1.83, -3, 0.0035), (2.9, -10, 0.002)), 0.01), 0, 0), (band(noise(r, 0.01), 700, 3000) * fall(0.01, 0.0015, 0.0002), 0, -5))


def legs(r, seconds, first, last, up=1.0, level=0.0):
    """A wave of feet: the time between two goes from first to last, the pitch by the factor up."""
    y, at = np.zeros(ns(seconds)), 0.0
    while at < seconds - 0.03:
        k = at / seconds
        y += stack(seconds, (leg(r, up ** k), at, level - r.uniform(0, 7)))
        at += (first * (last / first) ** k) * r.uniform(0.8, 1.2)
    return y


def shell(r, semis=0.0):
    """A shell gives way."""
    crumbs = grains(r, 0.11, 160, tick(700, 2600, 0.005), curve(0.11, (0, 1), (0.11, 0)))
    return stack(0.16, (low(clip("crack", -5 + semis, 0.12), 3400), 0, 0), (crumbs, 0.004, -4), (thump(0.06, 260, 120, 0.012), 0, -5))


def centipede_shoot():
    r = rng("centipede_shoot")
    pop = np.sin(phase(curve(0.05, (0, 520), (0.05, 210), log=True))) * fall(0.05, 0.01, 0.0005)
    return drive(stack(0.085, (pop, 0, 0), (thump(0.08, 200, 78, 0.02), 0, 1), (leg(r, 1.0), 0, 0), (leg(r, 1.3), 0.028, -4), (leg(r, 1.7), 0.052, -8)), 3)


def centipede_draw():
    r = rng("centipede_draw")
    y = stack(0.85, (shell(r, -3), 0, -5), (legs(r, 0.5, 0.05, 0.014, 1.5), 0.08, 0), (leg(r, 0.7), 0.62, -1), (leg(r, 0.8), 0.665, -3))
    return room(r, y, 0.14, size=0.005, wet=-21, bright=2600)


def centipede_reload(seconds, feed):
    r = rng("centipede_reload")
    y = stack(seconds, (shell(r, -2), 0.05, 0), (shell(r, -5), 0.16, -4), (legs(r, 0.45, 0.02, 0.045, 0.7), 0.3, -8),
              (legs(r, 0.4, 0.045, 0.02, 1.3), feed - 0.5, -7), (low(clip("knock", 1, 0.2), 1700), feed - 0.01, -1), (shell(r, -7), feed, -2), (legs(r, 0.25, 0.018, 0.03, 0.8), feed + 0.1, -8))
    return room(r, y + handled(r, seconds, 0.75, feed - 0.5, 6, -19), 0.16, size=0.006, wet=-20, bright=2500)


def skitter(take):
    """A row of legs goes by, front to back, twice."""
    r = rng("wonder_skitter%d" % take)
    y = np.zeros(ns(0.27))
    for k in range(2):
        for j in range(6):
            y += stack(0.27, (leg(r, (0.85 + 0.09 * j) * (1, 1.1)[k]), 0.115 * k + 0.0165 * j * r.uniform(0.9, 1.1), -abs(j - 3) * 1.6))
    return low(y, 3600)


def bite(take):
    r = rng("wonder_bite%d" % take)
    return stack(0.17, (shell(r, 1 - 2 * take), 0, 0), (low(clip("crack", -10, 0.1), 2200), 0.022, -5), (leg(r, 0.7), 0, -5))


# ------------------------------------------------------------------------------------------- Rainmaker
def drop_of(q, a=260, b=900):
    """A bubble closes in water: a short note that runs up."""
    f, s = np.exp(q.uniform(np.log(a), np.log(b))), q.uniform(0.03, 0.08)
    return np.sin(phase(f * (1 + 0.7 * (t(s) / s) ** 2))) * fall(s, s / 4, 0.002)


def slosh(r, seconds, heavy=1.0):
    """Water moves over in a tub."""
    swell = 0.25 + np.abs(wander(r, seconds, 5)) ** 1.5
    body = moving(noise(r, seconds), 130, 500 + 1500 * swell, 2) * swell
    return stack(seconds, (body, 0, 0), (grains(r, seconds, 38, lambda q: drop_of(q, 200 / heavy, 700 / heavy), np.clip(swell, 0, 1)), 0, -3)) * np.sin(np.pi * np.linspace(0, 1, ns(seconds))) ** 0.5


def splash(r, seconds, top=3600, tau=0.07):
    return stack(seconds, (puff(r, seconds, 220, top, 700, tau, 0.004), 0, 0), (grains(r, seconds, 90, lambda q: drop_of(q, 350, 1300), curve(seconds, (0, 1), (seconds, 0.05))), 0.01, -4))


def creak(r, seconds, a, b):
    """Rusty iron turns: it sticks and slips, so the note is made of small jerks."""
    f = curve(seconds, (0, a), (seconds * 0.45, b), (seconds, a * 0.9), log=True) * (1 + 0.05 * wander(r, seconds, 14))
    y = pulses(r, seconds, f, struck(r, 0.03, 760, ((1, 0, 0.006), (1.62, -3, 0.004), (2.7, -10, 0.002)), 0.01), 0.3)
    return y * np.sin(np.pi * np.linspace(0, 1, ns(seconds))) ** 0.6


def rainmaker_shoot():
    r = rng("rainmaker_shoot")
    hollow = np.sin(phase(curve(0.3, (0, 95), (0.07, 150), (0.3, 205), log=True))) * fall(0.3, 0.07, 0.006)
    blast = drive(stack(0.45, (thump(0.4, 190, 46, 0.075), 0, 0), (puff(r, 0.3, 110, 4200, 420, 0.04, 0.0006, 0.006), 0, -1), (low(clip("bassdrum", 3, 0.4, fade=0.3), 1000), 0, -5)), 8, 0.1)
    y = stack(0.75, (blast, 0, 0), (hollow, 0.035, -5), (splash(r, 0.4, 2800, 0.09), 0.05, -7), (low(clip("drip", -7, 0.3), 1800), 0.16, -14))
    return room(r, y, 0.4, size=0.018, wet=-18, bright=2400, dark=600)


def rainmaker_draw():
    r = rng("rainmaker_draw")
    y = stack(0.8, (low(clip("tin", -9, 0.15), 1900), 0, -4), (creak(r, 0.26, 70, 150), 0.05, -1), (creak(r, 0.2, 105, 190), 0.36, -4), (slosh(r, 0.45), 0.2, -3), (low(clip("drip", -3, 0.25), 2200), 0.55, -10))
    return room(r, y, 0.25, size=0.01, wet=-19, bright=2400)


def rainmaker_reload(seconds, feed):
    r = rng("rainmaker_reload")
    lid = stack(0.5, (low(clip("plate", 2, 0.45, fade=0.35), 2400), 0, 0), (low(clip("tin", -8, 0.15), 1900), 0, -4))
    pour = max(0.5, feed - 0.75)
    y = stack(seconds, (creak(r, 0.18, 85, 150), 0.04, -7), (lid, 0.18, -3), (slosh(r, pour, 1.1), 0.5, 0),
              (moving(noise(r, pour), curve(pour, (0, 300), (pour, 600)), curve(pour, (0, 900), (pour, 2100)), 3) * np.sin(np.pi * np.linspace(0, 1, ns(pour))), 0.5, -6),
              (lid, feed, 0), (low(clip("knock", -4, 0.25), 1100), feed, -3), (slosh(r, max(0.25, seconds - feed - 0.12), 1.3), feed + 0.08, -7))
    return room(r, y, 0.3, size=0.012, wet=-19, bright=2300)


def lob():
    """It goes up, whistling, until it is out of hearing."""
    r = rng("wonder_lob")
    s = 0.7
    f = curve(s, (0, 420), (0.35, 860), (s, 1050), log=True) * (1 + 0.012 * np.sin(phase(np.full(ns(s), 17.0))))
    whistle = tone(r, f, ((1, 1), (2, 0.12)), voices=2, cents=5, drift=8) + 0.8 * moving(noise(r, s), f * 0.85, f * 1.2, 4)
    y = stack(s, (whistle * curve(s, (0, 0), (0.04, 1), (0.25, 0.7), (s, 0)), 0, 0), (puff(r, 0.15, 200, 1800, 500, 0.03, 0.003), 0, -3), (drop_of(r, 240, 300), 0, -5))
    return room(r, y, 0.5, size=0.03, wet=-17, bright=2200)


def rain():
    """Thunder rolls over, and it begins to rain."""
    r = rng("wonder_rain")
    s = 1.75
    roll = curve(s, (0, 0), (0.03, 1), (0.16, 0.55), (0.3, 0.95), (0.5, 0.45), (0.72, 0.6), (1.2, 0.2), (s, 0)) * (1 + 0.5 * wander(r, s, 17))
    thunder = drive(moving(noise(r, s) * 3, 38, curve(s, (0, 1500), (0.2, 480), (s, 170), log=True), 2) * roll, 9, 0.15)
    wet = curve(s, (0, 0), (0.25, 0.15), (0.6, 1), (1.3, 0.9), (s, 0))
    y = stack(s, (thunder, 0, 0), (moving(noise(r, s), 900, 4200, 2) * wet, 0, -10), (grains(r, s, 130, tick(900, 3200, 0.006), wet), 0, -9), (grains(r, s, 28, lambda q: drop_of(q, 400, 1200), wet), 0, -12))
    return room(r, y, 0.8, size=0.05, wet=-15, bright=1500, dark=300)


def drop(take):
    """One bomb of water."""
    r = rng("wonder_drop%d" % take)
    y = stack(0.36, (thump(0.2, 210, 62, 0.035), 0, 0), (splash(r, 0.32, 3400 - 300 * take, 0.05), 0, 0), (low(clip("drip", -5 + 2 * take, 0.25), 2200), 0.05, -9))
    return drive(y, 4)


# ------------------------------------------------------------------------------------------- Midas Touch
GOLD = ((1, 0, 0.20), (1.48, -4, 0.15), (2.13, -6, 0.1), (2.92, -13, 0.05))


def gold(r, f, seconds=0.6, slow=1.0):
    """Thick soft metal rings: short of brightness, long of breath."""
    return struck(r, seconds, f, tuple((a, b, c * slow) for a, b, c in GOLD), 0.0022)


def coins(r, seconds, rate, density):
    return grains(r, seconds, rate, lambda q: stack(0.16, (gold(q, q.uniform(800, 1500), 0.16, 0.22), 0, 0), (tick(1500, 3200, 0.004)(q), 0, -9)), density)


def marble(semis=0.0):
    return stack(0.25, (low(clip("knock", 4 + semis, 0.22), 2400), 0, 0), (low(clip("glass_c", -14 + semis, 0.12), 1800), 0, -8))


def midas_touch_shoot():
    r = rng("midas_touch_shoot")
    blast = drive(stack(0.4, (thump(0.35, 230, 52, 0.055), 0, 0), (puff(r, 0.25, 130, 5200, 500, 0.03, 0.0005, 0.004), 0, 0), (low(clip("iron", -2, 0.3), 1800), 0, -7)), 8, 0.1)
    y = stack(0.95, (blast, 0, 0), (gold(r, 622.25, 0.9, 1.1), 0.02, -9), (gold(r, 932.3, 0.7), 0.075, -13), (gold(r, 932.3, 0.4, 0.6), 0.16, -19))
    return room(r, y, 0.4, size=0.02, wet=-18, bright=2800, dark=700)


def midas_touch_draw():
    r = rng("midas_touch_draw")
    s = 0.2
    slide = moving(noise(r, s), curve(s, (0, 600), (s, 1500), log=True), curve(s, (0, 1500), (s, 3600), log=True), 2) * np.linspace(0.2, 1, ns(s)) ** 1.5
    y = stack(1.0, (low(clip("scrape", -3, s), 3000), 0, -6), (slide, 0, -7), (gold(r, 740, 0.8, 1.2), 0.19, 0), (gold(r, 1108.7, 0.6), 0.195, -7))
    return room(r, y, 0.4, size=0.02, wet=-17, bright=2800)


def midas_touch_reload(seconds, feed):
    r = rng("midas_touch_reload")
    y = stack(seconds, (marble(-3), 0.05, -3), (gold(r, 554.4, 0.4, 0.5), 0.055, -5), (coins(r, 0.35, 22, curve(0.35, (0, 1), (0.35, 0.2))), 0.2, -11),
              (marble(-5), feed, 0), (gold(r, 466.2, 0.5, 0.8), feed + 0.004, -3), (gold(r, 932.3, 0.35, 0.7), min(seconds - 0.3, feed + 0.13), -8))
    return room(r, y + handled(r, seconds, 0.5, feed - 0.05, 6, -18), 0.35, size=0.018, wet=-17, bright=2600)


def gild():
    """Gold runs up over it, and sets."""
    r = rng("wonder_gild")
    s, set_ = 1.25, 0.66
    y = np.zeros(ns(s))
    for k in range(11):
        at = set_ * (k / 11) ** 0.8
        y += stack(s, (gold(r, 466.2 * 2 ** ((0, 3, 7, 10, 12, 15, 17, 19, 22, 24, 24)[k] / 12) * 0.75, 0.35, 0.5) * np.clip(t(0.35) / 0.02, 0, 1), at, -13 + 0.6 * k))
    run = moving(noise(r, set_), curve(set_, (0, 350), (set_, 1300), log=True), curve(set_, (0, 900), (set_, 3400), log=True), 2) * np.linspace(0.1, 1, ns(set_))
    y += stack(s, (run, 0, -11), (marble(-7), set_, 0), (thump(0.2, 190, 80, 0.04), set_, -2), (gold(r, 349.2, 0.55, 0.9), set_, -3), (gold(r, 523.3, 0.5, 0.8), set_, -6))
    return room(r, y, 0.5, size=0.025, wet=-17, bright=2700)


def shatter(take):
    """The statue bursts, and it rains money."""
    r = rng("wonder_shatter%d" % take)
    s = 1.35
    blow = drive(stack(0.6, (thump(0.4, 240, 60, 0.05), 0, 0), (low(clip("plate", -3 + take, 0.6, fade=0.4), 3000), 0, -1), (low(clip("glass_a", -7 - take, 0.3), 2800), 0.004, -5), (puff(r, 0.2, 250, 4200, 700, 0.03), 0, -3)), 6, 0.1)
    y = stack(s, (blow, 0, 0), (gold(r, 392 * (1, 1.12)[take], 0.7), 0.004, -6), (coins(r, 1.05, 34, curve(1.05, (0, 0.6), (0.2, 1), (1.05, 0.08))), 0.1, -8))
    return room(r, y, 0.5, size=0.025, wet=-17, bright=2800)


# ------------------------------------------------------------------------------------------- Metronome
C5 = 523.25


def piano(r, f, seconds, tau, touch=1.0, stop=0.05):
    """One key of an old upright: a felt hammer, then three strings that are not quite together. Low notes last longer, high partials die first."""
    x = t(seconds)
    y = np.zeros(len(x))
    stiff = 0.0004 * (f / 260) ** 1.3
    for k in range(1, 18):
        p = f * k * np.sqrt(1 + stiff * k * k)
        if p > 9000:
            break
        level = np.sin(np.pi * k / 7.6) / k * np.exp(-k * f / (3600 * touch))
        for c in (-1.6, 0.3, 1.4):
            y += level * np.exp(-x * (1 + 0.32 * k) / tau) * np.sin(2 * np.pi * p * 2 ** (c / 1200) * x + r.uniform(0, 0.8))
    hammer = low(clip("knock", 2, 0.1), 900 + 500 * touch)
    y = stack(seconds, (y * np.clip(x / 0.0015, 0, 1), 0, 0), (hammer, 0, -15))
    return y * np.clip((seconds - x) / stop, 0, 1)


def metronome_shoot():
    """The snare, on the beat, dry."""
    r = rng("metronome_shoot")
    wires = moving(noise(r, 0.17), 700, curve(0.17, (0, 5200), (0.17, 2200), log=True), 2) * fall(0.17, 0.034, 0.0005)
    skin = thump(0.12, 300, 172, 0.032) + 0.5 * np.sin(phase(np.full(ns(0.12), 335.0))) * fall(0.12, 0.018)
    y = drive(stack(0.2, (skin, 0, 0), (wires, 0, -1), (thump(0.09, 160, 70, 0.022), 0, -4), (low(clip("knock", 5, 0.06), 2600), 0, -7)), 5)
    return room(r, y, 0.16, size=0.007, wet=-20, bright=2800)


def metronome_draw():
    """A finger runs down the keys."""
    r = rng("metronome_draw")
    y = np.zeros(ns(1.05))
    for k, n in enumerate((12, 10, 7, 5, 3, 0, -2, -5, -9, -12)):
        y += stack(1.05, (piano(r, C5 * 2 ** (n / 12), 0.22 if k < 9 else 0.6, 0.3), 0.043 * k, -7 + 0.7 * k))
    return room(r, y, 0.3, size=0.012, wet=-18, bright=2600)


def metronome_reload(seconds, feed):
    """The lid, the hammers felt from inside, and when it is loaded a low octave and its answer."""
    r = rng("metronome_reload")
    y = stack(seconds, (low(clip("knock", -5, 0.3), 1000), 0.05, -1), (low(clip("tube", -4, 0.12), 1900), 0.07, -7))
    beats = np.arange(0.32, feed - 0.12, 0.125)
    for k, at in enumerate(beats):                                             # keys pressed so softly that mostly the wood is heard
        y += stack(seconds, (piano(r, C5 / 2 * 2 ** ((0, 3, 7, 10, 7, 3, 5, 0)[k % 8] / 12), 0.12, 0.035, 0.4), at, -12), (low(clip("knock", (3, 5)[k % 2], 0.06), 1900), at, -13))
    y += stack(seconds, (low(clip("knock", -7, 0.3), 1000), feed, 0), (piano(r, C5 / 8, min(0.8, seconds - feed), 0.7), feed, -2), (piano(r, C5 / 4, min(0.8, seconds - feed), 0.6), feed, -3),
               (piano(r, C5 / 2 * 1.498, 0.25, 0.3), min(seconds - 0.25, feed + 0.125), -5))
    return room(r, y, 0.3, size=0.012, wet=-19, bright=2400)


def beat():
    r = rng("wonder_beat")
    return stack(0.09, (struck(r, 0.09, 690, ((1, 0, 0.012), (1.51, -4, 0.008), (2.6, -12, 0.003)), 0.004), 0, 0), (low(clip("knock", 7, 0.05), 2600), 0, -7))


def hat(take):
    """A brush on a cymbal, closed."""
    r = rng("wonder_hat%d" % take)
    return band(noise(r, 0.09), 3000, 7000) * fall(0.09, 0.016, 0.002)


def kick():
    r = rng("wonder_kick")
    return stack(0.26, (thump(0.24, 125, 52, 0.055, 0.002), 0, 0), (low(clip("bassdrum", 2, 0.24, fade=0.15), 500), 0, -5), (low(clip("knock", -3, 0.05), 900), 0, -10))


def bass():
    """A double bass, plucked: C2."""
    r = rng("wonder_bass")
    s = 0.62
    f = np.full(ns(s), C5 / 8) * (1 + 0.012 * np.exp(-t(s) / 0.02))
    y = np.zeros(ns(s))
    for k in range(1, 14):
        y += np.sin(phase(f * k, r.uniform(0, 1))) * (1, 1.0, 0.7, 0.5, 0.3, 0.22, 0.15, 0.1, 0.08, 0.06, 0.04, 0.03, 0.02)[k - 1] * np.exp(-t(s) * (1 + 0.5 * k) / 0.42)
    y *= np.clip(t(s) / 0.004, 0, 1) * np.clip((s - t(s)) / 0.12, 0, 1)
    return stack(s, (y, 0, 0), (low(clip("rubber", -6, 0.08), 900), 0, -13))


def onbeat():
    r = rng("wonder_onbeat")
    return room(r, piano(r, C5, 0.6, 0.42, 1.1, 0.25), 0.25, size=0.01, wet=-20, bright=2800)


def offbeat():
    """The hand comes down on the felt: a dull thud with two wrong notes hardly in it."""
    r = rng("wonder_offbeat")
    y = stack(0.24, (low(clip("knock", -6, 0.22), 700), 0, 0), (thump(0.16, 140, 78, 0.035, 0.002), 0, -2), (piano(r, 130.8, 0.2, 0.05, 0.3), 0, -7), (piano(r, 138.6, 0.2, 0.05, 0.3), 0, -8))
    return low(y, 1200)


def chord():
    """Root, fifth, octave and ninth on C sharp: the game plays it 0.944 times as fast and higher, which makes C, E flat and G of it.
    No third in it, so it is right on all three."""
    r = rng("wonder_chord")
    s, c = 1.15, C5 * 2 ** (1 / 12)
    y = np.zeros(ns(s))
    for k, (n, level) in enumerate(((-24, -3), (-12, -4), (-5, -5), (0, -3), (2, -6), (7, -5), (12, -8))):
        y += stack(s, (piano(r, c * 2 ** (n / 12), s - 0.02, 0.62, 1.25, 0.4), 0.006 * k, level))
    return room(r, y, 0.6, size=0.02, wet=-16, bright=3000, dark=800)


# ------------------------------------------------------------------------------------------- what is written
SOUNDS = {
    "switchboard": {**shots("switchboard", switchboard_shoot, AUTO - 0.5), T + "switchboard_draw": (switchboard_draw, DRAW), **reloads("switchboard", switchboard_reload, (2.2, 1.87), (1.75, 1.4)),
                    W + "wonder_plug": (plug, NOTE), **takes("wonder_call", call, 3, NOTE)},
    "overclock": {**shots("overclock", overclock_shoot, AUTO - 1.5), T + "overclock_draw": (overclock_draw, DRAW), **reloads("overclock", overclock_reload, (2.4, 2.03), (2.0, 1.67)),
                  W + "wonder_spool": (spool, NOTE), **takes("wonder_stream", stream, 3, NOTE - 1), W + "wonder_vent": (vent, NOTE + 1)},
    "centipede": {**shots("centipede", centipede_shoot, AUTO - 1.5), T + "centipede_draw": (centipede_draw, DRAW), **reloads("centipede", centipede_reload, (2.85, 2.45), (2.35, 2.01)),
                  **takes("wonder_skitter", skitter, 3, CUE), **takes("wonder_bite", bite, 3, NOTE)},
    "rainmaker": {**shots("rainmaker", rainmaker_shoot, SHOT + 1), T + "rainmaker_draw": (rainmaker_draw, DRAW), **reloads("rainmaker", rainmaker_reload, (3.4, 3.0), (2.7, 2.3)),
                  W + "wonder_lob": (lob, CUE + 1), W + "wonder_rain": (rain, SHOT - 2), **takes("wonder_drop", drop, 3, NOTE + 1)},
    "midas_touch": {**shots("midas_touch", midas_touch_shoot, SHOT + 1), T + "midas_touch_draw": (midas_touch_draw, DRAW), **reloads("midas_touch", midas_touch_reload, (2.1, 1.67), (1.6, 1.2)),
                    W + "wonder_gild": (gild, NOTE + 1), **takes("wonder_shatter", shatter, 2, SHOT - 1)},
    "metronome": {**shots("metronome", metronome_shoot, SHOT - 2), T + "metronome_draw": (metronome_draw, DRAW), **reloads("metronome", metronome_reload, (3.1, 2.63), (1.9, 1.42)),
                  W + "wonder_beat": (beat, NOTE), **takes("wonder_hat", hat, 2, NOTE), W + "wonder_kick": (kick, NOTE + 1), W + "wonder_bass": (bass, NOTE + 1), W + "wonder_onbeat": (onbeat, NOTE),
                  W + "wonder_offbeat": (offbeat, NOTE), W + "wonder_chord": (chord, SHOT - 2)},
}
BASS, ROW = (1, 1, 1.189, 1.335, 1, 1, 0.891, 0.891), (1, 1.189, 1.335, 1.498, 1.782, 2)          # WonderFeatsFx


def scenes():
    """The reel: levels and pitches as WonderFeats and WonderFeatsFx play them."""
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def w(k, at=0.0, pitch=1.0, volume=1.0, take=0):
        return W + "wonder_" + k, at, pitch, volume, take

    def auto(name, at, count, rpm):
        return [g(name + "_shoot", at + k * 60 / rpm) for k in range(count)]

    heat = [w("spool", at, 0.7 + 0.2 * k, 0.6 + 0.15 * k) for k, at in ((1, 1.0), (2, 2.0), (3, 3.0))]
    heat += [w("stream", 1.1 + 0.4 * j, 0.75 + 0.5 * k, 0.25 + 0.35 * k, j) for j in range(9) for k in [min(1, j / 5)]]
    row = []
    for k in range(17):                                                        # a shot on every beat from the second; the row grows to 8
        at, n = 0.5 * k, min(8, max(0, k - 1))
        row += [w("beat", at, 1.335 if k % 4 == 0 else 1, 0.45)]
        row += [g("metronome_shoot", at)] if k >= 2 else []
        row += [w("onbeat", at + 0.02, ROW[min(n, 6) - 1], 0.5)] if n else []
        row += [w("hat", at + 0.25, 1, 0.22, k)] if n >= 2 else []
        row += [w("kick", at, 1, 0.45), w("chord", at + 0.1, 0.94387 * 2 ** ((7 if n % 4 == 0 else 3 if n % 2 == 0 else 0) / 12), 0.6)] if n >= 4 else []
        row += [w("bass", at + (0.25 if k % 2 else 0), BASS[k // 2 % 8], 0.45)] if n >= 6 else []
    return {
        "switchboard": [("drawn, twelve rounds, reload", [g("switchboard_draw")] + auto("switchboard", 0.9, 12, 600) + [g("switchboard_reload_empty", 2.7)]),
                        ("signature: two call boxes go up, then every shot comes out of them too", [w("plug", 0, 1, 0.9), w("plug", 1.2, 1.1, 0.9)] + auto("switchboard", 2.6, 16, 600)
                         + [w("call", 2.6 + 0.1 * k, (0.96, 1.05, 1.0, 1.07)[k % 4], 0.55, k) for k in range(16)])],
        "overclock": [("drawn, reload", [g("overclock_draw"), g("overclock_reload_empty", 1.2)]),
                      ("signature: held down for five seconds, hotter and hotter, then it lets off steam", auto("overclock", 0, 60, 750) + heat + [w("vent", 4.95, 1, 0.8)])],
        "centipede": [("drawn, reload", [g("centipede_draw"), g("centipede_reload_empty", 1.2)]),
                      ("signature: twenty-five rounds make one long animal, it runs and bites", auto("centipede", 0, 25, 700) + [w("skitter", 0.3 + 0.45 * k, (0.95, 1.05, 0.9, 1.1)[k % 4], 0.4, k) for k in range(8)]
                       + [w("bite", 1.0 + 0.31 * k, (1, 1.15, 0.92)[k % 3], 0.4, k) for k in range(8)])],
        "rainmaker": [("drawn, reload", [g("rainmaker_draw"), g("rainmaker_reload_empty", 1.2)]),
                      ("signature: one shot, the cloud, ten bombs of water", [g("rainmaker_shoot"), w("lob", 0, 1, 0.7), w("rain", 0.7, 1, 0.8)] + [w("drop", 1.0 + 0.1 * k, 0.85 + 0.035 * (k * 7 % 10), 0.6, k) for k in range(10)])],
        "midas_touch": [("drawn, two shots, reload", [g("midas_touch_draw"), g("midas_touch_shoot", 1.3), g("midas_touch_shoot", 1.9), g("midas_touch_reload_empty", 3.2)]),
                        ("signature: two monsters turn to gold, a shot, and one bursts the other", [g("midas_touch_shoot"), w("gild", 0.1, 1, 0.8), g("midas_touch_shoot", 1.3), w("gild", 1.4, 1.04, 0.8), g("midas_touch_shoot", 3.0), w("shatter", 3.05, 1), w("shatter", 3.25, 1.05, 1, 1)])],
        "metronome": [("drawn, reload, a shot off the beat", [g("metronome_draw"), g("metronome_reload_empty", 1.4), g("metronome_shoot", 5.0), w("offbeat", 5.02, 1, 0.35)]),
                      ("signature: a shot on every beat, and the band comes in", row)],
    }
