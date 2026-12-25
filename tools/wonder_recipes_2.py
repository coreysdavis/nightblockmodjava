"""
The sounds of the twelve wonder weapons of 0.103.0 and 0.104.0 (run through make_wonder_sounds.py). Their materials:
  life_insurance   a rubber stamp, paper, a till and umbrella cloth; dry, polite, C major
  ricochet_rabbit  a jaw harp, a cork and a rubber ball; pitch always hops
  locust           dry paper, chitin and wing buzz; nothing below 200 Hz
  piledriver       steam, then a tonne of steel: always two blows
  roadrunner       a V8: separate exhaust pulses, a wheel gun
  echo_chamber     wood and a gramophone horn: narrow, hollow, the record not quite steady
  trinity          a big dog's throat, teeth and iron chain
  timekeeper       escapement, ratchet and the coiled gong of a mantel clock in G; time that slows
  snowball         packed snow and an air cannon: soft noise, no note at all
  inhale_exhale    a giant's lungs, leather bellows, a toy trumpet
  spectrum         struck glass tines, a pentatonic scale on E; five notes for five colours
  harvester        black powder, a scythe, straw; A minor
"""
from wonder_synth import *  # noqa: F403

FULL = tuple((k, 1 / k) for k in range(1, 26))


# ------------------------------------------------------------------------------------------- shared tools
def thump(seconds, start, end, tau, attack=0.0008):
    """A falling low note: the body of a blow."""
    return np.sin(phase(curve(seconds, (0, start), (seconds * 0.12, (start * end) ** 0.5), (seconds, end), log=True))) * fall(seconds, tau, attack) * np.clip((1 - t(seconds) / seconds) / 0.25, 0, 1)


def puff(r, seconds, bottom, top, end, tau, attack=0.0006, hold=0.0):
    """Noise whose upper edge falls from top to end: air pushed out."""
    return moving(noise(r, seconds), bottom, curve(seconds, (0, top), (seconds, end), log=True), 2) * fall(seconds, tau, attack, hold)


def throat(r, seconds, freq, rough, vowels):
    """A voice box: a buzzing note (rough: 0..1, how torn it is) through a mouth that changes shape. vowels: (time, first, second resonance in Hz)."""
    src = tone(r, freq, FULL, voices=3, cents=16, drift=22, rate=12)
    src = src * (1 - rough * (0.5 + 0.5 * np.sin(phase(freq * 0.5)))) + 0.25 * rough * noise(r, seconds)
    src = src * (1 + 0.5 * rough * wander(r, seconds, 40))
    a = curve(seconds, *((x, f) for x, f, _ in vowels), log=True)
    b = curve(seconds, *((x, f) for x, _, f in vowels), log=True)
    return moving(src, a * 0.7, a * 1.3, 3) + 0.7 * moving(src, b * 0.82, b * 1.18, 3) + 0.25 * low(src, 260)


def pulses(r, seconds, rate, kernel, uneven=0.25):
    """The same short sound again and again at a rate that may move; every fourth one a little different, as cylinders are."""
    turn = np.floor(np.cumsum(np.resize(rate, ns(seconds))) / SR)
    train = np.zeros(ns(seconds))
    at = np.flatnonzero(np.diff(turn, prepend=-1) > 0)
    four = r.uniform(1 - uneven, 1 + uneven, 4)
    train[at] = [four[k % 4] * r.uniform(0.85, 1.1) for k in range(len(at))]
    return fftconvolve(train, kernel)[:ns(seconds)]


def handled(r, seconds, a, b, rate=8, level=-17):
    """Quiet sounds of hands on the thing between two moments, so that nothing is dead silent."""
    y = np.zeros(ns(seconds))
    if b - a > 0.05:
        g = grains(r, b - a, rate, lambda q: low(clip(q.choice(["tube", "knock", "tin"]), q.uniform(-5, 2), 0.07), 2200))
        rub = moving(noise(r, b - a), 250, 1100, 2) * (0.3 + 0.7 * np.abs(wander(r, b - a, 9)))
        y = stack(seconds, (g, a, level), (rub, a, level - 5))
    return y


# ------------------------------------------------------------------------------------------- Life Insurance
def stamp(r, semis=0.0):
    """A rubber stamp comes down on a form on a wooden desk."""
    return stack(0.2, (low(clip("rubber", -2 + semis, 0.18), 2400), 0, 0), (low(clip("knock", 1 + semis, 0.16), 1500), 0.001, -3),
                 (puff(r, 0.05, 500, 3200, 1200, 0.009), 0, -7))


def money(r, seconds, rate, pitch=1.0):
    """Small coins falling on each other."""
    def one(q):
        return struck(q, 0.12, q.uniform(1500, 2300) * pitch, ((1, 0, 0.022), (1.52, -6, 0.014), (2.1, -13, 0.008)), 0.006)
    return grains(r, seconds, rate, one, curve(seconds, (0, 1), (seconds, 0.15)))


def till(r):
    """The little bell of a cash register."""
    return struck(r, 0.7, 1046.5, ((1, 0, 0.16), (2.0, -9, 0.08), (2.98, -18, 0.03)), 0.0014)


def paper(r, seconds):
    """A sheet drawn off the pile."""
    y = moving(noise(r, seconds), 900, curve(seconds, (0, 2600), (seconds, 4200)), 2) * (0.3 + np.abs(wander(r, seconds, 55)))
    return y * np.sin(np.pi * np.linspace(0, 1, len(y))) ** 0.7


def umbrella(r):
    """Cloth runs up the stick and snaps tight."""
    rise = moving(noise(r, 0.13), 300, curve(0.13, (0, 900), (0.13, 3400), log=True), 2) * np.linspace(0.1, 1, ns(0.13)) ** 1.5
    taut = drive(stack(0.25, (thump(0.22, 260, 105, 0.045), 0, 0), (puff(r, 0.2, 250, 3000, 500, 0.03), 0, -2)), 5)
    return stack(0.45, (rise, 0, -7), (taut, 0.125, 0), (low(clip("tin", -7, 0.1), 2600), 0.13, -13))


def life_insurance_shoot():
    r = rng("life_insurance_shoot")
    y = stack(0.48, (drive(stamp(r), 7, 0.1), 0, 0), (thump(0.13, 280, 95, 0.028), 0, -1), (puff(r, 0.08, 400, 3600, 900, 0.013), 0, -4),
              (low(clip("tin", -4, 0.08), 3000), 0.052, -13), (money(r, 0.22, 34), 0.06, -17), (till(r)[:ns(0.38)] * fall(0.38, 0.09), 0.06, -19))
    return room(r, y, 0.18, size=0.005, wet=-21, bright=2400)


def life_insurance_draw():
    r = rng("life_insurance_draw")
    y = stack(0.7, (low(clip("knock", -2, 0.15), 1400), 0, -5), (paper(r, 0.24), 0.05, -9), (stamp(r, -2), 0.33, 0), (till(r)[:ns(0.3)] * fall(0.3, 0.07), 0.38, -15))
    return room(r, y, 0.2, size=0.006, wet=-20, bright=2500)


def life_insurance_reload(seconds, feed):
    r = rng("life_insurance_reload")
    y = stack(seconds, (low(clip("tube", -3, 0.12), 2200), 0.05, -4), (low(clip("tin", -6, 0.12), 2600), 0.06, -10), (paper(r, 0.26), 0.22, -11), (paper(r, 0.2), 0.52, -13),
              (low(clip("knock", -2, 0.2), 1400), feed - 0.02, -1), (low(clip("bounce", -2, 0.15), 2600), feed - 0.015, -9),
              (stamp(r, 1), min(seconds - 0.2, feed + 0.16), 0), (till(r)[:ns(0.3)] * fall(0.3, 0.07), min(seconds - 0.18, feed + 0.19), -14))
    return room(r, y + handled(r, seconds, 0.7, feed - 0.05), 0.2, size=0.006, wet=-20, bright=2500)


def insured():
    """The shield is full: the umbrella opens, the contract is stamped, the firm is pleased."""
    r = rng("wonder_insured")
    y = stack(1.05, (umbrella(r), 0, 0), (stamp(r), 0.3, -1), (till(r), 0.4, -8), (struck(r, 0.6, 1318.5, ((1, 0, 0.13), (2, -10, 0.06)), 0.0014), 0.51, -10))
    return room(r, y, 0.3, size=0.01, wet=-19, bright=2800)


def payout():
    """The shield bursts: a great cloth tears open, a shove of air, and the money goes everywhere."""
    r = rng("wonder_payout")
    s = 1.5
    blow = drive(stack(0.8, (thump(0.7, 170, 48, 0.13), 0, 0), (low(clip("bassdrum", 1, 0.7, fade=0.5), 900), 0, -4), (puff(r, 0.6, 90, 4200, 260, 0.1, 0.001, 0.02), 0, -1)), 8, 0.1)
    cloth = moving(noise(r, 0.5), 250, curve(0.5, (0, 2600), (0.5, 600), log=True), 2) * fall(0.5, 0.13, 0.004) * np.clip(0.5 + np.sin(phase(curve(0.5, (0, 34), (0.5, 13)))), 0, 2)
    y = stack(s, (blow, 0, 0), (cloth, 0.04, -5), (stamp(r, -4), 0, -4), (money(r, 0.95, 46, 0.92), 0.12, -12), (till(r), 0.1, -13))
    return room(r, y, 0.7, size=0.025, wet=-17, bright=2800, dark=700)


# ------------------------------------------------------------------------------------------- Ricochet Rabbit
def jaw_harp(r, seconds, f, mouth, tau):
    """A steel tongue twanged before an open mouth: the note stays, the mouth moves. That is the "boi-oi-oing"."""
    y = tone(r, np.full(ns(seconds), f) * (1 + 0.03 * np.exp(-t(seconds) / 0.03)), tuple((k, 1 / k ** 0.6) for k in range(1, 22)), voices=2, cents=6, drift=6)
    m = np.resize(mouth, len(y))
    return (moving(y, m * 0.8, m * 1.25, 4) + 0.35 * low(y, 420)) * fall(seconds, tau, 0.002)


def wag(seconds, a, b, quick, slow):
    """A mouth going between two shapes, slower and slower."""
    w = 0.5 + 0.5 * np.cos(phase(curve(seconds, (0, quick), (seconds, slow))))
    return a * (b / a) ** w


def cork(r, f=420):
    """A cork leaves a bottle."""
    p = np.sin(phase(curve(0.08, (0, f), (0.02, f * 1.7), (0.08, f * 2.0), log=True))) * fall(0.08, 0.015, 0.0008)
    return stack(0.09, (p, 0, 0), (band(noise(r, 0.02), 700, 4000) * fall(0.02, 0.003, 0.0003), 0, -6))


def ricochet_rabbit_shoot():
    r = rng("ricochet_rabbit_shoot")
    d = 0.36
    y = stack(0.45, (cork(r, 330), 0, 0), (thump(0.13, 300, 110, 0.028), 0, 0), (low(clip("rubber", 3, 0.15), 2200), 0, -5), (puff(r, 0.05, 400, 3000, 900, 0.008), 0, -6),
              (jaw_harp(r, d, 131, wag(d, 480, 1700, 13, 8), 0.1), 0.012, -4))
    return room(r, y, 0.15, size=0.005, wet=-21, bright=2800)


def ricochet_rabbit_draw():
    """Two hops and a twitch of the ears."""
    r = rng("ricochet_rabbit_draw")
    y = np.zeros(ns(0.62))
    for k, at in enumerate((0, 0.15, 0.27)):
        y += stack(0.62, (low(clip("rubber", -1 + 4 * k, 0.12), 2000), at, -3 - k), (np.sin(phase(curve(0.09, (0, 240 * 1.26 ** k), (0.09, 460 * 1.26 ** k), log=True))) * fall(0.09, 0.03, 0.004), at, -4 - k))
    y += stack(0.62, (jaw_harp(r, 0.26, 175, wag(0.26, 600, 2000, 15, 10), 0.08), 0.35, -5))
    return room(r, y, 0.15, size=0.005, wet=-21, bright=2800)


def boing(take):
    """One hop: a rubber ball meets the wall and leaves with a twang."""
    r = rng("wonder_boing%d" % take)
    d = 0.34
    k = (1, 1.02, 0.98)[take]
    leap = np.sin(phase(curve(0.2, (0, 210 * k), (0.03, 300 * k), (0.2, 640 * k), log=True))) * fall(0.2, 0.05, 0.002)
    y = stack(0.4, (low(clip("rubber", 2 + take, 0.14), 2600), 0, -1), (leap, 0, 0), (jaw_harp(r, d, 165 * k, wag(d, 520, (1900, 1700, 2100)[take], (12, 14, 10)[take], 8), 0.095), 0.008, -1))
    return room(r, y, 0.15, size=0.006, wet=-20, bright=2800)


# ------------------------------------------------------------------------------------------- Locust
def buzz(r, seconds, f, top=2600):
    """Insect wings: a thin dry reed, torn by its own beat."""
    y = tone(r, f, tuple((k, 1 / k ** 0.7) for k in range(1, 16)), voices=3, cents=28, drift=30, rate=20)
    return moving(drive(y * (1 + 0.6 * wander(r, seconds, 60)), 6), 380, top, 2)


def husk(r, seconds, rate):
    """Dry shells rubbing: papery specks."""
    return grains(r, seconds, rate, lambda q: band(noise(q, 0.012), 900, 3400) * fall(0.012, 0.002, 0.0002))


def locust_shoot():
    r = rng("locust_shoot")
    snap = moving(noise(r, 0.05), 700, curve(0.05, (0, 3800), (0.05, 1600), log=True), 2) * fall(0.05, 0.006, 0.0003)
    shell_ = struck(r, 0.05, 430, ((1, 0, 0.010), (1.73, -3, 0.007), (2.9, -9, 0.004)), 0.02)
    y = stack(0.115, (snap, 0, -1), (shell_, 0, 0), (thump(0.05, 420, 260, 0.009), 0, -6), (band(clip("crack", -4, 0.04), 500, 3200), 0.001, -6),
              (snap, 0.021, -8), (snap, 0.038, -12), (buzz(r, 0.08, np.full(ns(0.08), 205.0), 2000) * fall(0.08, 0.03, 0.004), 0.008, -5))
    return y


def hatch(take):
    """An egg gives: a tiny crack and a first flutter."""
    r = rng("wonder_hatch%d" % take)
    f = (620, 680, 570)[take]
    y = stack(0.13, (low(clip("crack", (0, 1, -1)[take], 0.03), 2800), 0, -3), (np.sin(phase(curve(0.05, (0, f), (0.05, f * 1.5), log=True))) * fall(0.05, 0.012, 0.002), 0.004, 0),
              (buzz(r, 0.09, curve(0.09, (0, 190), (0.09, 290)), 1900) * np.sin(np.pi * np.linspace(0, 1, ns(0.09))), 0.025, -7))
    return y


def locust_bite(take):
    """It swoops and bites: wings rising, then a crunch."""
    r = rng("wonder_locust%d" % take)
    d = 0.14
    y = stack(0.32, (buzz(r, d, curve(d, (0, 165), (d, (255, 280, 235)[take]))) * np.linspace(0.25, 1, ns(d)), 0, -5),
              (low(clip("crack", -7 + take, 0.08), 2600), d, 0), (husk(r, 0.1, 190) * fall(0.1, 0.04), d, -5), (thump(0.08, 260, 130, 0.016), d, -3),
              (buzz(r, 0.12, curve(0.12, (0, 230), (0.12, 180))) * fall(0.12, 0.035), d + 0.02, -10))
    return y


# ------------------------------------------------------------------------------------------- Piledriver
def steam(r, seconds, tau, top=3600):
    """Steam let out of a valve, with a flutter in it."""
    y = moving(noise(r, seconds), 420, curve(seconds, (0, top), (seconds, top * 0.4), log=True), 2) * fall(seconds, tau, 0.002, 0.015)
    return y * (1 + 0.35 * np.sin(phase(curve(seconds, (0, 38), (seconds, 17)))))


GIRDER = ((1, 0, 0.16), (1.47, -2, 0.12), (2.09, -4, 0.09), (2.83, -8, 0.06), (4.2, -13, 0.03))


def ram_blow(r, f=92):
    """A tonne of steel lands on steel."""
    return drive(stack(0.7, (thump(0.5, 165, 42, 0.1), 0, 0), (low(clip("ram", -5, 0.6, fade=0.4), 2200), 0, -1), (struck(r, 0.6, f, GIRDER, 0.006), 0, -4), (low(clip("plate", -13, 0.6, fade=0.4), 2200), 0.001, -9)), 9, 0.1)


def piledriver_shoot():
    r = rng("piledriver_shoot")
    s = 1.35
    y = stack(s, (drive(stack(0.09, (puff(r, 0.085, 300, 4200, 900, 0.02, 0.0005), 0, 0), (thump(0.08, 210, 120, 0.018), 0, -2)), 6), 0, -4), (ram_blow(r), 0.062, 0),
              (steam(r, 1.0, 0.26), 0.19, -12), (low(clip("bounce", -8, 0.4), 2000), 0.27, -15))
    return room(r, y, 0.7, size=0.03, wet=-17, bright=2000, dark=400)


def piledriver_draw():
    """The boiler has pressure: chuff, chuff, and the hammer is hauled up."""
    r = rng("piledriver_draw")
    y = stack(0.95, (low(clip("bounce", -8, 0.3), 2200), 0, -3), (low(clip("knock", -7, 0.25), 800), 0, -4), (steam(r, 0.16, 0.045, 2600), 0.13, -5), (steam(r, 0.16, 0.045, 2900), 0.32, -4))
    for k in range(5):
        y += stack(0.95, (low(clip("metal", -8 + k, 0.08), 2200), 0.48 + 0.055 * k, -8))
    y += stack(0.95, (low(clip("iron", -5, 0.18), 1800), 0.77, -3))
    return room(r, y, 0.3, size=0.012, wet=-18, bright=2200)


def slam(take):
    """A body driven into another: meat first, steel behind it."""
    r = rng("wonder_slam%d" % take)
    meat = drive(stack(0.4, (thump(0.35, 200, 58, 0.06), 0, 0), (low(clip("rubber", -7 + take, 0.3), 1300), 0, -1), (low(clip("drum", -7, 0.35), 900), 0, -3), (puff(r, 0.12, 200, 2600, 500, 0.02), 0, -5)), 8, 0.15)
    y = stack(0.75, (meat, 0, 0), (struck(r, 0.45, (104, 97)[take], GIRDER, 0.006) * fall(0.45, 0.12), 0.003, -8), (husk(r, 0.25, 60) * fall(0.25, 0.09), 0.04, -19))
    return room(r, y, 0.45, size=0.02, wet=-18, bright=2000, dark=400)


# ------------------------------------------------------------------------------------------- Roadrunner
def exhaust(r, rasp=1.0):
    """One cylinder fires into an open pipe."""
    x = t(0.05)
    y = np.sin(2 * np.pi * 88 * x) * np.exp(-x / 0.012) + 0.7 * np.sin(2 * np.pi * 235 * x + 1) * np.exp(-x / 0.006) + 0.35 * np.sin(2 * np.pi * 610 * x) * np.exp(-x / 0.003)
    return y * np.clip(x / 0.0004, 0, 1) + rasp * 0.5 * band(noise(r, 0.05), 300, 2600) * np.exp(-x / 0.004)


def motor(r, seconds, rate, shape):
    y = pulses(r, seconds, rate, exhaust(r))
    return drive(resonance(y, 180, 2, 5) * 0.7, 6, 0.2) * shape


def roadrunner_shoot():
    r = rng("roadrunner_shoot")
    bang = drive(stack(0.09, (thump(0.085, 320, 105, 0.018), 0, 0), (puff(r, 0.06, 350, 4200, 1000, 0.009, 0.0003), 0, -1), (low(clip("tin", -8, 0.05), 2600), 0, -9)), 8, 0.2)
    return stack(0.2, (bang, 0, 0), (motor(r, 0.17, curve(0.17, (0, 72), (0.17, 48)), fall(0.17, 0.05, 0.003)), 0.018, -3))


def roadrunner_draw():
    """The starter turns it over three times, and it catches."""
    r = rng("roadrunner_draw")
    s = 1.1
    crank = tone(r, 150 * (1 + 0.25 * np.sin(phase(np.full(ns(0.45), 7.0)))), FULL[:10], voices=2) * (0.55 + 0.45 * np.sin(phase(np.full(ns(0.45), 7.0))))
    rev = curve(0.66, (0, 24), (0.15, 66), (0.35, 42), (0.66, 30))
    y = stack(s, (low(clip("knock", -4, 0.12), 1200), 0, -5), (low(crank, 1300), 0.03, -7), (motor(r, 0.66, rev, curve(0.66, (0, 0.3), (0.06, 1), (0.3, 0.6), (0.66, 0))), 0.43, 0))
    return room(r, y, 0.2, size=0.008, wet=-19, bright=2200)


def wheel_gun(r, seconds):
    """A pit crew's wheel gun: an air motor and its little hammer."""
    f = curve(seconds, (0, 120), (0.06, 330), (seconds * 0.75, 300), (seconds, 150), log=True)
    air = moving(noise(r, seconds), 600, 3000, 2)
    hammer = pulses(r, seconds, np.full(ns(seconds), 27.0), low(clip("metal", 1, 0.04), 2800))
    return stack(seconds, (low(tone(r, f, FULL[:8], voices=2), 1800), 0, -4), (air, 0, -8), (hammer, 0, 0)) * curve(seconds, (0, 0), (0.015, 1), (seconds - 0.04, 1), (seconds, 0))


def roadrunner_reload(seconds, feed):
    r = rng("roadrunner_reload")
    left = seconds - feed
    y = stack(seconds, (wheel_gun(r, 0.27), 0.05, -4), (low(clip("bounce", -4, 0.3), 2600), 0.37, -4), (low(clip("tube", -4, 0.15), 1800), 0.39, -6),
              (low(clip("knock", -4, 0.2), 1200), feed - 0.02, 0), (low(clip("bounce", -1, 0.2), 2800), feed - 0.015, -5))
    if feed > 1.5:
        y += stack(seconds, (wheel_gun(r, 0.22), feed - 0.6, -7))
    idle = feed - 0.5
    y += stack(seconds, (motor(r, idle, np.full(ns(idle), 24.0) * (1 + 0.1 * wander(r, idle, 5)), curve(idle, (0, 0), (0.1, 1), (idle, 1))), 0.45, -13))
    rev = curve(left - 0.04, (0, 26), (left * 0.35, 86), (left * 0.6, 60), (left - 0.04, 34))
    y += stack(seconds, (motor(r, left - 0.04, rev, curve(left - 0.04, (0, 0.3), (0.05, 1), (left * 0.5, 0.8), (left - 0.04, 0))), feed + 0.04, -1))
    return room(r, y, 0.2, size=0.01, wet=-19, bright=2400)


# ------------------------------------------------------------------------------------------- Echo Chamber
def gramophone(r, y, amount=1.0):
    """Played through a brass horn from a record that is not quite round: narrow, hollow, the pitch swims."""
    n = len(y)
    i = np.arange(n) + SR * amount * (0.0009 * np.sin(phase(np.full(n, 5.2))) + 0.0004 * wander(r, n / SR, 9)) - SR * 0.0014 * amount
    y = np.interp(i, np.arange(n), y, left=0)
    y = band(y, 260, 2300, 2)
    return resonance(resonance(resonance(y, 430, 5, 9), 890, 6, 7), 1420, 6, 4)


FORK = ((1, 0, 0.42), (2.0, -13, 0.2), (6.27, -26, 0.03))        # a tuning fork: nearly one pure note


def ghost_ring(r, seconds):
    """Two forks close together beat against each other, over a hollow fifth."""
    y = sum(db(g) * struck(r, seconds, f, FORK, 0.0008) for f, g in ((311.1, 0), (315.0, -3), (466.2, -6), (622.3, -12)))
    return gramophone(r, y)


def echo_chamber_shoot():
    r = rng("echo_chamber_shoot")
    s = 1.4
    wood = drive(stack(0.3, (thump(0.25, 290, 82, 0.04), 0, 0), (low(clip("knock", 2, 0.25), 2600), 0, 0), (puff(r, 0.09, 300, 5000, 900, 0.012, 0.0003), 0, -1), (band(clip("crack", -9, 0.1), 300, 3000), 0.001, -6)), 7)
    again = gramophone(r, np.concatenate([wood, np.zeros(ns(0.4))]))
    y = stack(s, (wood, 0, 0), (ghost_ring(r, 1.3), 0.004, -8), (again, 0.085, -11), (again, 0.18, -17), (grains(r, 1.0, 22, tick(700, 2400, 0.003), curve(1.0, (0, 1), (1.0, 0.2))), 0.1, -29))
    return room(r, y, 0.6, size=0.02, wet=-19, bright=2200, dark=600)


def echo():
    """The same shot, from the record: far off, through the horn, and it swells before it is gone."""
    r = rng("wonder_echo")
    shot = echo_chamber_shoot()
    far = gramophone(r, shot, 1.8)
    ghost = far[:ns(0.3)][::-1] * np.linspace(0, 1, ns(0.3)) ** 2
    s = 1.75
    y = stack(s, (ghost, 0, -9), (far, 0.29, 0), (ghost_ring(r, 1.2), 0.3, -6), (grains(r, 1.4, 26, tick(700, 2400, 0.003)), 0, -27))
    return room(r, y, 1.0, size=0.05, wet=-9, bright=1800, dark=500)


# ------------------------------------------------------------------------------------------- Trinity
def teeth(r):
    """Jaws snap shut."""
    return stack(0.08, (low(clip("crack", -5, 0.06), 3200), 0, 0), (low(clip("knock", 5, 0.07), 1800), 0, -2), (low(clip("crack", -1, 0.04), 3000), 0.012, -7))


def trinity_shoot():
    r = rng("trinity_shoot")
    d = 0.3
    growl = throat(r, d, curve(d, (0, 165), (0.08, 105), (d, 68), log=True), 0.95, ((0, 760, 1350), (0.1, 480, 1000), (d, 300, 720))) * fall(d, 0.075, 0.003)
    return stack(0.32, (drive(stack(0.08, (thump(0.075, 260, 95, 0.02), 0, 0), (puff(r, 0.05, 300, 3600, 900, 0.008, 0.0003), 0, -2)), 7), 0, -1), (teeth(r), 0, -1), (growl, 0.002, -0.5))


def rattle(r, seconds, rate, shape=None):
    """Iron links running over each other."""
    return grains(r, seconds, rate, lambda q: low(clip(q.choice(["chain_a", "chain_b"]), q.uniform(-12, -7), 0.1), 2600), shape)


def trinity_draw():
    r = rng("trinity_draw")
    d = 0.7
    growl = throat(r, d, 62 * (1 + 0.12 * wander(r, d, 8)), 0.95, ((0, 300, 780), (0.4, 430, 980), (d, 330, 800))) * curve(d, (0, 0), (0.15, 1), (0.45, 0.9), (d, 0))
    y = stack(0.95, (rattle(r, 0.35, 24), 0, -4), (growl, 0.1, 0), (teeth(r), 0.78, -4))
    return room(r, y, 0.25, size=0.01, wet=-18, bright=2200)


def howl():
    """The first head calls them in: a howl that rises and is drawn inwards."""
    r = rng("wonder_howl")
    d = 0.5
    f = curve(d, (0, 190), (0.14, 330), (0.36, 420), (d, 400), log=True)
    voice = throat(r, d, f, 0.18, ((0, 420, 850), (0.2, 560, 950), (d, 440, 800)))
    voices = voice + 0.6 * throat(r, d, f * 1.19, 0.1, ((0, 480, 900), (d, 520, 900)))
    pull = moving(noise(r, d), curve(d, (0, 200), (d, 700), log=True), curve(d, (0, 700), (d, 2600), log=True), 2) * np.linspace(0, 1, ns(d)) ** 2
    return room(r, stack(0.55, (voices * curve(d, (0, 0), (0.05, 0.5), (0.4, 1), (d, 0)), 0, 0), (pull * curve(d, (0, 1), (d - 0.03, 1), (d, 0)), 0, -7)), 0.5, size=0.03, wet=-15, bright=2200)


def chain():
    """The second: chains leap out of the ground and pull tight."""
    r = rng("wonder_chain")
    y = stack(0.6, (low(clip("chain_b", -10, 0.15, fade=0.1), 2400), 0, -6), (rattle(r, 0.2, 60), 0, -5))
    for k, at in enumerate((0.19, 0.235)):
        y += stack(0.6, (low(clip("chain_a", -11 - k, 0.35, fade=0.25), 2400), at, -2 * k), (low(clip("bounce", -5, 0.25), 2400), at, -3), (thump(0.15, 210, 80, 0.03), at, -3))
    y += stack(0.6, (struck(r, 0.33, 236, ((1, 0, 0.07), (1.58, -4, 0.05), (2.46, -9, 0.03)), 0.008), 0.2, -8))
    return room(r, y, 0.35, size=0.015, wet=-18, bright=2200)


def bark():
    """The third: one bark, far too big."""
    r = rng("wonder_bark")
    s, d = 1.4, 0.36
    f = curve(d, (0, 95), (0.05, 172), (0.14, 140), (d, 70), log=True)
    voice = throat(r, d, f, 0.75, ((0, 380, 800), (0.05, 820, 1300), (0.16, 640, 1100), (d, 340, 750))) * curve(d, (0, 0), (0.008, 1), (0.13, 0.8), (d, 0))
    under = throat(r, d, f * 0.5, 0.6, ((0, 300, 620), (0.05, 520, 900), (d, 260, 600))) * curve(d, (0, 0), (0.008, 1), (0.15, 0.7), (d, 0))
    boom = drive(stack(1.0, (thump(0.9, 150, 40, 0.18), 0, 0), (low(clip("bassdrum", -2, 0.9, fade=0.6), 1200), 0, -3), (puff(r, 0.7, 70, 3600, 200, 0.12, 0.001, 0.02), 0, -4)), 8, 0.15)
    y = stack(s, (boom, 0, -1), (drive(voice, 8, 0.2), 0, 0), (drive(under, 6), 0, -4), (rattle(r, 0.5, 22, curve(0.5, (0, 1), (0.5, 0))), 0.15, -17))
    return room(r, y, 1.0, size=0.045, wet=-14, bright=2000, dark=300)


# ------------------------------------------------------------------------------------------- Timekeeper
GONG = ((1, -3, 0.5), (2.76, 0, 0.32), (5.4, -8, 0.14), (8.93, -20, 0.05))          # a clamped steel rod, as in a mantel clock


def tock(r, high_=True):
    """An escapement: the wheel is caught, the wooden case answers."""
    k = 1 if high_ else 0.8
    return stack(0.09, (struck(r, 0.05, 1180 * k, ((1, 0, 0.004), (1.7, -5, 0.003)), 0.01), 0, -5), (low(clip("tube", (4 if high_ else 1), 0.06), 2600), 0, 0),
                 (struck(r, 0.08, 420 * k, ((1, 0, 0.014), (2.3, -8, 0.006)), 0.01), 0.001, -1))


def ratchet(r, seconds, start, end, semis=0):
    """A key turning in the works: clicks whose distance goes from start to end."""
    y, at = np.zeros(ns(seconds)), 0.0
    while at < seconds - 0.05:
        k = at / seconds
        y += stack(seconds, (band(clip("tin", -5 + semis + 3 * k, 0.04), 450, 3200), at, -3), (struck(r, 0.04, 760 * (1 + 0.25 * k), ((1, 0, 0.006), (1.6, -5, 0.004)), 0.01), at, -4))
        at += start + (end - start) * k
    return y


def timekeeper_shoot():
    r = rng("timekeeper_shoot")
    s = 1.6
    blow = drive(stack(0.35, (thump(0.3, 240, 62, 0.06), 0, 0), (low(clip("knock", -3, 0.3), 1800), 0, -2), (puff(r, 0.12, 250, 4600, 700, 0.016, 0.0003), 0, -2)), 7)
    strike = struck(r, 1.5, 146.83, GONG, 0.0022) + 0.6 * struck(r, 1.5, 196.0, GONG, 0.0022)
    y = stack(s, (blow, 0, 0), (strike, 0.001, -4), (tock(r), 0.13, -12), (tock(r, False), 0.26, -15))
    return room(r, low(y, 4500), 0.6, size=0.012, wet=-19, bright=2600, dark=700)


def timekeeper_draw():
    r = rng("timekeeper_draw")
    y = stack(1.0, (low(clip("knock", 0, 0.15), 1500), 0, -5), (ratchet(r, 0.5, 0.034, 0.062), 0.08, -3), (tock(r), 0.64, -1), (tock(r, False), 0.8, -2), (struck(r, 0.45, 196, GONG, 0.002), 0.62, -12))
    return room(r, y, 0.25, size=0.008, wet=-19, bright=2600)


def timekeeper_reload(seconds, feed):
    r = rng("timekeeper_reload")
    y = stack(seconds, (low(clip("metal", 1, 0.1), 3000), 0.04, -5), (low(clip("tube", 0, 0.1), 2200), 0.05, -4),
              (low(clip("knock", -1, 0.2), 1500), feed - 0.02, 0), (low(clip("bounce", 0, 0.15), 2800), feed - 0.015, -7))
    w = feed - 0.42
    y += stack(seconds, (ratchet(r, w, 0.075, 0.04, -2), 0.24, -5))
    y += stack(seconds, (low(clip("metal", 3, 0.12), 3000), seconds - 0.24, -2), (tock(r), seconds - 0.235, -4), (struck(r, 0.23, 392, GONG, 0.002) * fall(0.23, 0.08), seconds - 0.23, -11))
    return room(r, y + handled(r, seconds, feed - 0.2, feed - 0.03) + handled(r, seconds, feed + 0.1, seconds - 0.26), 0.25, size=0.008, wet=-19, bright=2600)


def clock():
    """Time slows: a strike like a record under a thumb, and the ticks come further and further apart."""
    r = rng("wonder_clock")
    s = 1.7
    src = struck(r, 1.6, 293.66, GONG, 0.002) + 0.7 * struck(r, 1.6, 392.0, GONG, 0.002) + 0.5 * tone(r, np.full(ns(1.6), 146.83), ((1, 1), (2, 0.4), (3, 0.2)), voices=3) * fall(1.6, 0.5, 0.004)
    speed = curve(s, (0, 1), (0.18, 0.95), (0.9, 0.42), (s, 0.27), log=True)
    slow = np.interp(np.cumsum(speed), np.arange(len(src)), src, right=0) * curve(s, (0, 1), (0.8, 0.9), (s, 0))
    y = stack(s, (low(slow, 3000), 0, 0), (thump(0.4, 170, 50, 0.09), 0, -3))
    for k, at in enumerate((0.1, 0.22, 0.38, 0.6, 0.92, 1.36)):
        y += stack(s, (low(clip_speed(tock(r), 0.9 ** k), 3200 * 0.88 ** k), at, -9 - k))
    return room(r, y, 0.9, size=0.03, wet=-15, bright=2400, dark=500)


def clip_speed(y, ratio):
    return np.interp(np.arange(0, len(y) - 1, ratio), np.arange(len(y)), y)


def ticking(take):
    r = rng("wonder_tick%d" % take)
    return room(r, low(tock(r), 2800), 0.12, size=0.004, wet=-20, bright=2000)


# ------------------------------------------------------------------------------------------- Snowball
def crunch(r, seconds, rate, top=2600):
    """Snow pressed together: thousands of small breaks, in lumps."""
    y = grains(r, seconds, rate, lambda q: band(noise(q, 0.016), 280, q.uniform(900, top)) * fall(0.016, 0.003, 0.0005))
    return y * (0.35 + np.abs(wander(r, seconds, 26)))


def snowball_shoot():
    r = rng("snowball_shoot")
    foomp = moving(noise(r, 0.26), 60, curve(0.26, (0, 420), (0.03, 800), (0.26, 170), log=True), 2) * fall(0.26, 0.055, 0.014)
    flakes = crunch(r, 0.3, 200, 2300) * curve(0.3, (0, 0.5), (0.05, 1), (0.3, 0))
    return stack(0.34, (foomp, 0, 0), (thump(0.24, 118, 62, 0.055, 0.01), 0, -1), (flakes, 0, -9), (low(clip("rubber", -9, 0.05), 900), 0, -10))


def snowball_draw():
    """A handful is taken up and pressed twice; the fan starts."""
    r = rng("snowball_draw")
    f = 0.6
    fan = moving(noise(r, f), 180, 900, 2) * (1 + 0.8 * np.sin(phase(curve(f, (0, 6), (f, 24))))) * curve(f, (0, 0), (0.35, 1), (f, 0))
    y = stack(0.85, (crunch(r, 0.17, 420) * np.sin(np.pi * np.linspace(0, 1, ns(0.17))), 0, 0), (crunch(r, 0.15, 420, 2000) * np.sin(np.pi * np.linspace(0, 1, ns(0.15))), 0.24, -1), (low(clip("rubber", -5, 0.15), 800), 0.26, -6), (fan, 0.22, -6))
    return room(r, y, 0.12, size=0.004, wet=-24, bright=1500)


def snowball_reload(seconds, feed):
    r = rng("snowball_reload")
    y = stack(seconds, (low(clip("tube", -5, 0.15), 1600), 0.05, -3), (crunch(r, 0.25, 260, 1900) * fall(0.25, 0.09, 0.02), 0.1, -4))
    at, k = 0.45, 0
    while at < feed - 0.25:                                                    # scooped, pressed, pressed harder
        d = 0.19
        y += stack(seconds, (crunch(r, d, 380 + 60 * k, 2700 - 200 * k) * np.sin(np.pi * np.linspace(0, 1, ns(d))) ** 0.6, at, -4 + 0.7 * k), (low(clip("rubber", -7 + k, 0.13), 700), at + 0.08, -8))
        at, k = at + 0.3, k + 1
    y += stack(seconds, (low(clip("knock", -6, 0.2), 900), feed - 0.02, 0), (crunch(r, 0.15, 400) * fall(0.15, 0.04, 0.002), feed - 0.01, -3), (low(clip("tube", -3, 0.12), 1700), feed, -6))
    left = seconds - feed - 0.06
    fan = moving(noise(r, left), 180, curve(left, (0, 500), (left, 1300)), 2) * (1 + 0.8 * np.sin(phase(curve(left, (0, 7), (left, 26))))) * curve(left, (0, 0), (left * 0.7, 1), (left, 0))
    return room(r, y + stack(seconds, (fan, feed + 0.06, -6)) + handled(r, seconds, 0.3, feed - 0.1), 0.12, size=0.004, wet=-24, bright=1500)


def splat(take):
    """A snowball bursts: a soft whump, then it falls apart."""
    r = rng("wonder_snow%d" % take)
    whump = moving(noise(r, 0.25), 80, curve(0.25, (0, 2300 - 200 * take), (0.05, 900), (0.25, 300), log=True), 2) * fall(0.25, 0.035, 0.0015)
    y = stack(0.55, (whump, 0, 0), (thump(0.2, 190 - 12 * take, 65, 0.04, 0.002), 0, -1), (low(clip("rubber", -6 + take, 0.2), 1000), 0, -5), (crunch(r, 0.45, 230, 2500) * fall(0.45, 0.12, 0.004), 0.012, -6))
    return room(r, y, 0.12, size=0.005, wet=-24, bright=1500)


# ------------------------------------------------------------------------------------------- Inhale / Exhale
def breath(r, seconds, vowels, shape, wet=0.25):
    """Air through a huge mouth: noise in two moving resonances with a trace of voice."""
    a = curve(seconds, *((x, f) for x, f, _ in vowels), log=True)
    b = curve(seconds, *((x, f) for x, _, f in vowels), log=True)
    n = noise(r, seconds)
    y = moving(n, a * 0.62, a * 1.5, 2) + 0.75 * moving(n, b * 0.75, b * 1.3, 2) + 0.12 * moving(n, 1500, 3400, 2)
    return y * (1 + wet * wander(r, seconds, 18)) * shape


def honk(r, seconds, f, shape):
    """A toy trumpet: a reed in a short brass bell."""
    y = tone(r, f, tuple((k, 1 / k ** 0.5) for k in range(1, 14)), voices=2, cents=10, drift=14, rate=10)
    return low(resonance(resonance(drive(y, 3), 620, 4, 10), 1250, 5, 7), 2600) * shape


def leather(r, seconds, a, b):
    """Bellows creak: a slow stick and slip."""
    y = pulses(r, seconds, curve(seconds, (0, a), (seconds, b)) * (1 + 0.3 * wander(r, seconds, 14)), band(clip("rubber", 6, 0.03), 250, 1500))
    return y * np.sin(np.pi * np.linspace(0, 1, len(y))) ** 0.5


def inhale_exhale_shoot():
    r = rng("inhale_exhale_shoot")
    s, d = 0.62, 0.3
    hup = breath(r, d, ((0, 520, 1100), (0.06, 380, 850), (d, 230, 600)), fall(d, 0.065, 0.002, 0.01))
    toot = honk(r, 0.26, curve(0.26, (0, 185), (0.03, 233), (0.26, 175), log=True), fall(0.26, 0.06, 0.005, 0.02))
    y = stack(s, (thump(0.35, 145, 48, 0.075, 0.001), 0, 0), (drive(hup, 6), 0, 0), (low(clip("bassdrum", 0, 0.5, fade=0.4), 800), 0, -5), (toot, 0.003, -6), (leather(r, 0.2, 45, 22), 0.16, -15))
    return room(r, y, 0.3, size=0.012, wet=-19, bright=1800, dark=400)


def inhale_exhale_draw():
    """The bellows are opened; the sleeper stirs and gives a small toot."""
    r = rng("inhale_exhale_draw")
    d = 0.5
    y = stack(0.95, (low(clip("knock", -5, 0.2), 900), 0, -4), (leather(r, 0.42, 24, 46), 0.05, -5), (breath(r, d, ((0, 300, 700), (d, 520, 1150)), curve(d, (0, 0), (0.35, 1), (d, 0))), 0.1, 0),
              (honk(r, 0.16, curve(0.16, (0, 220), (0.16, 262), log=True), fall(0.16, 0.05, 0.012)), 0.68, -6))
    return room(r, y, 0.2, size=0.01, wet=-19, bright=2000)


def inhale_exhale_reload(seconds, feed):
    r = rng("inhale_exhale_reload")
    y = stack(seconds, (low(clip("bounce", -8, 0.4), 2000), 0.03, -4), (low(clip("knock", -6, 0.25), 900), 0.035, -3))
    w = max(0.35, feed - 0.68)
    y += stack(seconds, (leather(r, w, 20, 40), 0.18, -7), (breath(r, w, ((0, 520, 1000), (w, 300, 650)), np.sin(np.pi * np.linspace(0, 1, ns(w)))), 0.2, -4))
    for k, at in enumerate((feed - 0.34, feed - 0.13)):
        y += stack(seconds, (low(clip("tube", -6 + 3 * k, 0.18), 1700), at, -2), (low(clip("rubber", -3 + 3 * k, 0.15), 1100), at, -5))
    shut = min(seconds - 0.28, feed + 0.13)
    y += stack(seconds, (low(clip("ram", 2, 0.25), 1400), shut, 0), (low(clip("bounce", -5, 0.25), 2200), shut, -5), (honk(r, 0.13, curve(0.13, (0, 208), (0.13, 185), log=True), fall(0.13, 0.04, 0.008)), shut + 0.06, -9))
    return room(r, y, 0.25, size=0.012, wet=-19, bright=2000)


def inhale():
    """A giant breathes in, more and more, and holds it."""
    r = rng("wonder_inhale")
    s, d = 1.12, 1.05
    shape = curve(d, (0, 0.12), (0.12, 0.4), (0.85, 1), (1.0, 0.75), (d, 0))
    air = breath(r, d, ((0, 260, 620), (0.5, 420, 950), (d, 760, 1500)), shape)
    chest = throat(r, d, curve(d, (0, 74), (d, 128), log=True), 0.35, ((0, 280, 600), (d, 560, 1100))) * shape
    y = stack(s, (air, 0, 0), (chest, 0, -7), (leather(r, 0.9, 16, 52), 0.1, -13), (low(clip("rubber", -7, 0.1), 700), 1.0, -6))
    return room(r, y, 0.4, size=0.03, wet=-18, bright=1800, dark=500)


def exhale():
    """And out: everything in front of it leaves, with a trumpet in the wind."""
    r = rng("wonder_exhale")
    s, d = 1.6, 1.3
    shape = curve(d, (0, 0), (0.006, 1), (0.22, 0.85), (0.6, 0.35), (d, 0))
    air = breath(r, d, ((0, 820, 1450), (0.12, 700, 1250), (0.6, 420, 850), (d, 230, 520)), shape, 0.45)
    voice = throat(r, d, curve(d, (0, 150), (0.08, 118), (d, 52), log=True), 0.5, ((0, 780, 1250), (0.5, 520, 950), (d, 300, 600))) * shape
    blare = honk(r, 0.7, curve(0.7, (0, 156), (0.05, 233), (0.4, 220), (0.7, 139), log=True), curve(0.7, (0, 0), (0.02, 1), (0.35, 0.6), (0.7, 0)))
    y = stack(s, (thump(0.8, 130, 38, 0.17), 0, 0), (low(clip("bassdrum", -3, 0.9, fade=0.6), 900), 0, -4), (drive(air * 2, 6, 0.1), 0, 0), (voice, 0, -5), (blare, 0.02, -8), (leather(r, 0.7, 50, 18), 0.4, -17))
    return room(r, y, 0.9, size=0.04, wet=-16, bright=1900, dark=350)


# ------------------------------------------------------------------------------------------- Spectrum
COLOURS = (329.63, 369.99, 415.30, 493.88, 554.37)                             # E F# G# B C#: any of them sound well together


def tine(r, seconds, f, bright=1.6, tau=0.18):
    """A glass tine: the bell-like tone of an electric piano, bright only for an instant."""
    x = t(seconds)
    y = sum(fm(np.full(len(x), f * k), ratio, idx * np.exp(-x / 0.035)) for k in (0.9985, 1.0015) for ratio, idx in ((1.0, 0.5), (3.0, bright))) / 4
    return y * np.exp(-x / tau) * np.clip(x / 0.001, 0, 1) * np.clip((seconds - x) / (seconds * 0.3), 0, 1)


def spectrum_shoot():
    r = rng("spectrum_shoot")
    d = 0.42
    ping = tine(r, d, 987.77, 0.5, 0.085) + 0.8 * tine(r, d, 659.26, 0.9, 0.1) + 0.3 * tine(r, d, 1318.5, 0.3, 0.05)
    return stack(0.44, (ping, 0, 0), (thump(0.06, 330, 170, 0.012), 0, -2), (puff(r, 0.04, 600, 3800, 1500, 0.005, 0.0003), 0, -6), (band(clip("glass_a", -10, 0.08), 500, 3000), 0, -8))


def spectrum_draw():
    """Light goes through the prism: the five colours in turn."""
    r = rng("spectrum_draw")
    y = stack(0.95, (low(clip("knock", 3, 0.12), 1600), 0, -6), (low(clip("glass_b", -11, 0.15), 2600), 0.01, -9))
    for k, f in enumerate(COLOURS):
        y += stack(0.95, (tine(r, 0.6, f * 2 if k == 0 else f, 1.0, 0.15), 0.1 + 0.075 * (4 - k), -3))
    return room(r, y, 0.45, size=0.015, wet=-17, bright=3000)


def spectrum_reload(seconds, feed):
    r = rng("spectrum_reload")
    y = stack(seconds, (low(clip("tube", 2, 0.12), 2600), 0.05, -3), (low(clip("glass_c", -10, 0.2), 2600), 0.06, -7),
              (low(clip("knock", 1, 0.2), 1700), feed - 0.02, 0), (low(clip("glass_a", -9, 0.2), 2600), feed - 0.015, -5))
    if feed > 1.5:                                                             # the fresh one is held up to the light and turned
        for k in range(4):
            y += stack(seconds, (tine(r, 0.4, COLOURS[(1, 3, 2, 4)[k]] / 2, 0.6, 0.1), 0.85 + 0.22 * k, -10), (low(clip("glass_b", -12 + k, 0.12), 2400), 0.85 + 0.22 * k, -13))
    for k in range(3):                                                         # the colours fall out of the empty crystals
        y += stack(seconds, (tine(r, 0.35, COLOURS[4 - 2 * k], 0.7, 0.09), 0.1 + 0.07 * k, -8 - k))
    step = max(0.045, (seconds - feed - 0.2) / 5)
    for k, f in enumerate(COLOURS):
        y += stack(seconds, (tine(r, min(0.4, seconds - feed - 0.07 - step * k), f, 1.1, 0.11), feed + 0.07 + step * k, -5 + 0.6 * k))
    return room(r, y + handled(r, seconds, 0.35, feed - 0.05), 0.3, size=0.012, wet=-18, bright=3000)


def prism():
    """All five at once: they run together, open out into one white chord and close."""
    r = rng("wonder_prism")
    s = 1.9
    y = np.zeros(ns(s))
    d = 1.6
    n = ns(d)
    for k, f in enumerate(COLOURS):
        bend = f * 2 ** (curve(d, (0, (2 - k) * 3.0), (0.16, 0), (d, 0)) / 12)          # from one point outwards to its own place
        glow = tone(r, bend, ((1, 1), (2, 0.5), (3, 0.16), (4, 0.08)), voices=3, cents=9, drift=7) * curve(d, (0, 0.2), (0.17, 1), (0.6, 0.4), (d, 0))
        y += stack(s, (glow[:n], 0, -5), (tine(r, 1.4, f * 2, 1.3, 0.3), 0.15 + 0.012 * k, -6))
    white = moving(noise(r, 0.9), curve(0.9, (0, 700), (0.17, 1100), (0.9, 500), log=True), curve(0.9, (0, 1300), (0.17, 4200), (0.9, 900), log=True), 2) * curve(0.9, (0, 0.05), (0.16, 1), (0.35, 0.25), (0.9, 0))
    y += stack(s, (white, 0, -3), (thump(0.5, 200, 55, 0.1), 0.15, 2), (tone(r, np.full(n, 164.81), ((1, 1), (2, 0.4)), voices=3) * curve(d, (0, 0), (0.17, 1), (d, 0)), 0, -1))
    return room(r, y, 1.0, size=0.03, wet=-15, bright=3000, dark=800)


# ------------------------------------------------------------------------------------------- The Harvester
BLADE = ((1, 0, 0.32), (1.506, -5, 0.26), (2.31, -9, 0.16), (3.42, -15, 0.08))


def swish(r, seconds, top):
    """A long blade through the air and through the stalks."""
    k = np.sin(np.pi * np.linspace(0, 1, ns(seconds)) ** 0.7) ** 2
    y = moving(noise(r, seconds), 350 + 700 * k, 900 + top * k, 2) * k
    return y + 0.5 * grains(r, seconds, 130, tick(900, 2600, 0.006), k)


def straw(r, seconds, rate):
    """Dry stalks."""
    return grains(r, seconds, rate, lambda q: band(noise(q, 0.02), 600, q.uniform(1500, 3400)) * fall(0.02, 0.004, 0.001))


def harvester_shoot():
    r = rng("harvester_shoot")
    s = 2.1
    boom = drive(stack(1.2, (thump(0.9, 180, 39, 0.17), 0, 0), (low(clip("drum", -9, 0.8, fade=0.5), 1100), 0, -3), (clip("ram", -3, 0.6, fade=0.4), 0, -6), (puff(r, 0.9, 60, 5200, 170, 0.12, 0.0006, 0.012), 0, -1)), 10, 0.15)
    # black powder does not crack, it burns: a long uneven roll
    roll = moving(noise(r, 1.4), 50, curve(1.4, (0, 900), (1.4, 160), log=True), 2) * fall(1.4, 0.36, 0.03) * (1 + 0.9 * wander(r, 1.4, 13))
    y = stack(s, (boom, 0, 0), (roll, 0.05, -7), (swish(r, 0.42, 2400), 0.36, -11), (struck(r, 0.9, 440, BLADE, 0.002) * np.clip(t(0.9) / 0.05, 0, 1), 0.52, -18))
    return room(r, y, 1.5, size=0.05, wet=-14, bright=1600, dark=250, gap=0.03)


def harvester_draw():
    """Straw, a whetstone once along the blade, and somewhere a crow."""
    r = rng("harvester_draw")
    stone = moving(noise(r, 0.26), curve(0.26, (0, 700), (0.26, 1500), log=True), curve(0.26, (0, 1800), (0.26, 3600), log=True), 3) * np.sin(np.pi * np.linspace(0, 1, ns(0.26))) ** 0.6
    y = stack(1.15, (straw(r, 0.25, 110) * fall(0.25, 0.1, 0.01), 0, -2), (low(clip("knock", -4, 0.2), 1100), 0.02, -2), (stone, 0.22, -5), (struck(r, 0.6, 440, BLADE, 0.002) * np.clip(t(0.6) / 0.04, 0, 1), 0.36, -9))
    for at, d in ((0.62, 0.17), (0.86, 0.2)):
        caw = throat(r, d, curve(d, (0, 270), (0.04, 320), (d, 235), log=True), 0.85, ((0, 700, 1300), (0.05, 980, 1650), (d, 720, 1300))) * np.sin(np.pi * np.linspace(0, 1, ns(d))) ** 0.5
        y += stack(1.15, (caw, at, -7))
    return room(r, y, 0.6, size=0.035, wet=-16, bright=2200, dark=600)


def reap():
    """A kill: the soul is breathed in and the blade rings."""
    r = rng("wonder_reap")
    s, d = 1.25, 0.34
    soul = throat(r, d, curve(d, (0, 220), (d, 440), log=True), 0.1, ((0, 380, 760), (d, 620, 1050))) * np.linspace(0, 1, ns(d)) ** 1.6 * curve(d, (0, 1), (d - 0.02, 1), (d, 0))
    air = moving(noise(r, d), curve(d, (0, 250), (d, 900), log=True), curve(d, (0, 700), (d, 3000), log=True), 2) * np.linspace(0, 1, ns(d)) ** 2 * curve(d, (0, 1), (d - 0.02, 1), (d, 0))
    y = stack(s, (soul, 0, -2), (air, 0, -5), (struck(r, 0.9, 440, BLADE, 0.002), d - 0.02, 0), (struck(r, 0.8, 523.25, BLADE, 0.002), d + 0.05, -5), (thump(0.2, 180, 82, 0.04), d - 0.02, -3), (straw(r, 0.2, 60), d, -16))
    return room(r, y, 0.7, size=0.03, wet=-16, bright=2600, dark=700)


def wilt():
    """The row is lost: a candle goes out, dry leaves come down, and two notes give up."""
    r = rng("wonder_wilt")
    s = 1.25
    out = puff(r, 0.22, 250, 1900, 400, 0.05, 0.012)
    y = stack(s, (out, 0, -4), (straw(r, 0.9, 75) * curve(0.9, (0, 0.3), (0.2, 1), (0.9, 0)), 0.1, -4))
    for at, f in ((0.06, 261.63), (0.33, 220.0)):
        sigh = throat(r, 0.6, curve(0.6, (0, f), (0.25, f * 0.985), (0.6, f * 0.84), log=True), 0.12, ((0, 520, 900), (0.6, 330, 700))) * curve(0.6, (0, 0), (0.05, 1), (0.25, 0.5), (0.6, 0))
        y += stack(s, (sigh, at, 0))
    return room(r, y, 0.5, size=0.02, wet=-17, bright=1800, dark=500)


# ------------------------------------------------------------------------------------------- what is written
def takes(name, make, count, level):
    return {W + name + ("" if k == 0 else "_%d" % (k + 1)): (lambda k=k: make(k), level) for k in range(count)}


def reloads(name, make, empty, tactical):
    return {T + name + "_reload_empty": (lambda: make(*empty), RELOAD), T + name + "_reload_tactical": (lambda: make(*tactical), RELOAD)}


SOUNDS = {
    "life_insurance": {**shots("life_insurance", life_insurance_shoot, SHOT - 1), T + "life_insurance_draw": (life_insurance_draw, DRAW),
                       **reloads("life_insurance", life_insurance_reload, (1.88, 1.63), (1.5, 1.05)),
                       W + "wonder_insured": (insured, NOTE), W + "wonder_payout": (payout, SHOT)},
    "ricochet_rabbit": {**shots("ricochet_rabbit", ricochet_rabbit_shoot, SHOT - 1), T + "ricochet_rabbit_draw": (ricochet_rabbit_draw, DRAW), **takes("wonder_boing", boing, 3, NOTE)},
    "locust": {**shots("locust", locust_shoot, AUTO - 1.5), **takes("wonder_hatch", hatch, 3, CUE), **takes("wonder_locust", locust_bite, 3, NOTE - 1)},
    "piledriver": {**shots("piledriver", piledriver_shoot, SHOT + 2), T + "piledriver_draw": (piledriver_draw, DRAW), **takes("wonder_slam", slam, 2, SHOT - 1)},
    "roadrunner": {**shots("roadrunner", roadrunner_shoot, AUTO), T + "roadrunner_draw": (roadrunner_draw, DRAW), **reloads("roadrunner", roadrunner_reload, (2.83, 1.97), (1.77, 1.17))},
    "echo_chamber": {**shots("echo_chamber", echo_chamber_shoot), W + "wonder_echo": (echo, SHOT - 2)},
    "trinity": {**shots("trinity", trinity_shoot, AUTO), T + "trinity_draw": (trinity_draw, DRAW),
                W + "wonder_howl": (howl, NOTE), W + "wonder_chain": (chain, NOTE + 1), W + "wonder_bark": (bark, SHOT + 1)},
    "timekeeper": {**shots("timekeeper", timekeeper_shoot, SHOT + 0.5), T + "timekeeper_draw": (timekeeper_draw, DRAW),
                   **reloads("timekeeper", timekeeper_reload, (2.48, 1.96), (1.98, 1.16)), W + "wonder_clock": (clock, SHOT - 2), **takes("wonder_tick", ticking, 2, CUE)},
    "snowball": {**shots("snowball", snowball_shoot, AUTO - 0.5), T + "snowball_draw": (snowball_draw, DRAW),
                 **reloads("snowball", snowball_reload, (2.87, 2.37), (2.17, 1.57)), **takes("wonder_snow", splat, 3, NOTE + 1.5)},
    "inhale_exhale": {**shots("inhale_exhale", inhale_exhale_shoot), T + "inhale_exhale_draw": (inhale_exhale_draw, DRAW),
                      **reloads("inhale_exhale", inhale_exhale_reload, (2.3, 1.83), (1.6, 1.23)), W + "wonder_inhale": (inhale, SHOT - 3), W + "wonder_exhale": (exhale, SHOT + 1)},
    "spectrum": {**shots("spectrum", spectrum_shoot, AUTO - 1.5), T + "spectrum_draw": (spectrum_draw, DRAW),
                 **reloads("spectrum", spectrum_reload, (2.65, 2.17), (1.85, 1.33)), W + "wonder_prism": (prism, SHOT - 1)},
    "harvester": {**shots("harvester", harvester_shoot, SHOT + 2), T + "harvester_draw": (harvester_draw, DRAW), W + "wonder_reap": (reap, NOTE), W + "wonder_wilt": (wilt, CUE + 1)},
}


def scenes():
    """The reel: levels and pitches as WonderMore and WonderWorks play them."""
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def w(k, at=0.0, pitch=1.0, volume=1.0, take=0):
        return W + "wonder_" + k, at, pitch, volume, take

    def auto(name, at, count, rpm):
        return [g(name + "_shoot", at + k * 60 / rpm) for k in range(count)]
    return {
        "life_insurance": [
            ("drawn, four shots, the shield is full, reload", [g("life_insurance_draw")] + auto("life_insurance", 1.1, 4, 240) + [w("insured", 2.4, 1, 0.7), g("life_insurance_reload_empty", 3.9)]),
            ("signature: the shield bursts", [w("payout")])],
        "ricochet_rabbit": [("drawn, a shot that hops four times, then three quick ones",
                             [g("ricochet_rabbit_draw"), g("ricochet_rabbit_shoot", 1.0)] + [w("boing", 1.0 + a, p, 0.7, k) for k, (a, p) in enumerate(((0.35, 0.8), (0.7, 1.0), (0.98, 1.2), (1.2, 1.4)))]
                             + auto("ricochet_rabbit", 2.9, 3, 300) + [w("boing", 3.1 + 0.17 * k, (0.8, 1.0, 0.8, 1.2, 1.0, 1.4)[k], 0.7, k) for k in range(6)])],
        "locust": [("the whole magazine held down, locusts hatch and bite", auto("locust", 0, 24, 820) + [w("hatch", 0.15 + 0.22 * k, 0.9 + 0.04 * k, 0.4, k) for k in range(8)]
                    + [w("locust", 1.0 + 0.37 * k, (0.95, 1.15, 1.05, 0.9)[k % 4], 0.6, k) for k in range(5)])],
        "piledriver": [("drawn, two shots, one drives three monsters together", [g("piledriver_draw"), g("piledriver_shoot", 1.3), g("piledriver_shoot", 2.8)] + [w("slam", 3.05 + 0.22 * k, 1 - 0.08 * k, 0.9, k) for k in range(3)])],
        "roadrunner": [("drawn, fifteen rounds", [g("roadrunner_draw")] + auto("roadrunner", 1.3, 15, 520)), ("reload: the pit stop", [g("roadrunner_reload_empty")])],
        "echo_chamber": [("signature: one shot, again after 2 and after 4 seconds", [g("echo_chamber_shoot"), w("echo", 2, 0.92, 0.8), w("echo", 4, 0.8, 0.55)])],
        "trinity": [("drawn, two bursts", [g("trinity_draw")] + auto("trinity", 1.2, 3, 900) + auto("trinity", 1.9, 3, 900)),
                    ("signature: a burst, then call, catch and release", auto("trinity", 0, 3, 900) + [w("howl", 0.2, 1, 0.9), w("chain", 0.65, 1, 0.9), w("bark", 1.05, 1, 1.1)])],
        "timekeeper": [("drawn, two shots, reload", [g("timekeeper_draw"), g("timekeeper_shoot", 1.3), g("timekeeper_shoot", 2.1), g("timekeeper_reload_empty", 3.9)]),
                       ("signature: time slows, then the clock on the ground ticks", [w("clock", 0, 1, 0.9)] + [w("tick", 1.9 + k, (1, 0.8)[k % 2], 0.45, k) for k in range(4)])],
        "snowball": [("drawn, eight shots, small ones burst near, boulders far", [g("snowball_draw")] + auto("snowball", 1.1, 8, 400) + [w("snow", a, 1.35 - 0.5 * q, 0.35 + 0.5 * q, k) for k, (a, q) in enumerate(((1.4, 0.1), (1.8, 0.4), (2.5, 0.8), (3.1, 1.3)))]),
                     ("reload: packing snow", [g("snowball_reload_empty")])],
        "inhale_exhale": [("signature: breathe in, hold, breathe out", [g("inhale_exhale_shoot"), w("inhale", 0.05), g("inhale_exhale_shoot", 2.0), w("exhale", 2.0, 0.9, 1.1)]),
                          ("drawn, reload", [g("inhale_exhale_draw"), g("inhale_exhale_reload_empty", 1.3)])],
        "spectrum": [("drawn, fifteen rounds, all five colours on one monster", [g("spectrum_draw")] + auto("spectrum", 1.2, 15, 600) + [w("prism", 2.7)]), ("reload", [g("spectrum_reload_empty")])],
        "harvester": [("drawn, one shot, a kill", [g("harvester_draw"), g("harvester_shoot", 1.6), w("reap", 2.2, 0.96, 0.7)]),
                      ("three kills in a row, then the row is lost", [w("reap", 0.9 * k, 0.96 + 0.06 * k, 0.7) for k in range(3)] + [w("wilt", 3.2, 1, 0.5)])],
    }
