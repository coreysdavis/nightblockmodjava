"""
The sounds of the six wonder weapons of 0.124.0 (run through make_wonder_sounds.py). Their materials:
  turncoat        a field drum with its snares on, a bugle in B flat, heavy cloth, a sabre
  hot_potato      cast iron, a hot fat pan, steam and mash
  jackpot         thin bright coins, a ratchet, slot machine bells in C major
  wormhole        everything runs backward and bends: air drawn in, a very low hum
  reapers_garden  earth, green wood, leaves, wet jaws
  phantom         breath, silk and a small pipe organ in D minor; no bang at all
"""
from wonder_synth import *  # noqa: F403
from wonder_recipes_2 import FULL, handled, puff, pulses, reloads, takes, throat, thump


def swell(seconds, up=1.0):
    """Nothing, all, nothing: a hump whose top lies at up/2."""
    x = np.linspace(0, 1, ns(seconds)) ** up
    return np.sin(np.pi * x)


# ------------------------------------------------------------------------------------------- Turncoat
def snare(r, seconds, tau, hard=1.0):
    """A field drum: a deep shell, and gut snares that go on rattling under it."""
    skin = thump(seconds, 250, 128, tau * 0.8)
    x = t(seconds)
    rattle = moving(noise(r, seconds), 900, curve(seconds, (0, 4600 * hard), (seconds, 2000), log=True), 2) * fall(seconds, tau, 0.0006) * (1 + 0.6 * np.sin(2 * np.pi * 62 * x))
    return stack(seconds, (skin, 0, 0), (rattle, 0, -2), (low(clip("drum", 5, seconds, fade=seconds * 0.6), 1600), 0, -5))


def bugle(r, seconds, f, attack=0.025):
    """Brass: the louder it gets the brighter it is, and the lip finds the note from just below."""
    pitch = f * curve(seconds, (0, 0.965), (0.035, 1), (seconds, 1)) * (1 + 0.004 * np.sin(phase(np.full(ns(seconds), 5.5))) * np.clip((t(seconds) - 0.12) / 0.1, 0, 1))
    loud = curve(seconds, (0, 0), (attack, 1), (attack + 0.06, 0.75), (seconds - 0.06, 0.6), (seconds, 0))
    y = moving(tone(r, pitch, FULL[:16], voices=2, cents=5, drift=4), 180, 500 + 2300 * loud, 2) * loud
    return resonance(y, 1150, 2, 4)


def cloth(r, seconds, top=2200, flaps=0):
    y = moving(noise(r, seconds), 180, top * (0.4 + 0.6 * swell(seconds)), 2) * (0.3 + 0.7 * np.abs(wander(r, seconds, 22))) * swell(seconds) ** 0.6
    return y * (1 + 0.8 * np.sin(phase(np.full(len(y), float(flaps))))) if flaps else y


def flag(r):
    """It fills with a crack."""
    return stack(0.26, (cloth(r, 0.09, 2800), 0, -8), (thump(0.12, 230, 100, 0.022), 0.075, -1), (puff(r, 0.12, 350, 4200, 900, 0.016), 0.075, 0), (cloth(r, 0.16, 1800, 26), 0.1, -9))


def turncoat_shoot():
    r = rng("turncoat_shoot")
    y = stack(0.2, (drive(stack(0.09, (thump(0.08, 300, 100, 0.015), 0, 0), (puff(r, 0.05, 600, 5200, 1700, 0.007, 0.0003), 0, -1)), 6), 0, -3), (snare(r, 0.18, 0.06), 0.004, 0))
    return room(r, y, 0.13, size=0.006, wet=-21, bright=2800)


def buckle(r):
    return stack(0.16, (low(clip("tin", 3, 0.12), 3400), 0, 0), (low(clip("click", 0, 0.08), 3000), 0.028, -4), (struck(r, 0.12, 1240, ((1, 0, 0.02), (1.6, -6, 0.012)), 0.006), 0.03, -8))


def turncoat_draw():
    r = rng("turncoat_draw")
    y = stack(0.75, (cloth(r, 0.3, 1900), 0, -2), (buckle(r), 0.27, -1), (cloth(r, 0.18, 1400), 0.36, -7), (snare(r, 0.18, 0.04, 0.8), 0.52, -3))
    return room(r, y, 0.18, size=0.008, wet=-20, bright=2600)


def turncoat_reload(seconds, feed):
    """Out, a short roll on the drum while the new one comes, home, attention."""
    r = rng("turncoat_reload")
    y = stack(seconds, (low(clip("tube", -2, 0.12), 2300), 0.05, -4), (buckle(r), 0.06, -7), (cloth(r, 0.35, 1500), 0.3, -9))
    at = max(0.55, feed - 0.75)
    while at < feed - 0.1:
        y += stack(seconds, (snare(r, 0.09, 0.022, 0.8), at, -15 + 8 * (at - feed + 0.75)))
        at += 0.055 * r.uniform(0.93, 1.07)
    y += stack(seconds, (low(clip("knock", 0, 0.2), 1500), feed, 0), (snare(r, 0.2, 0.045), feed + 0.004, -3), (buckle(r), min(seconds - 0.2, feed + 0.2), -6))
    return room(r, y + handled(r, seconds, 0.3, at - 0.4, 6, -19), 0.2, size=0.008, wet=-20, bright=2600)


def turn():
    """A flag snaps open and two bugle notes say whose side it is on now."""
    r = rng("wonder_turn")
    y = stack(0.95, (flag(r), 0, 0), (bugle(r, 0.15, 349.2), 0.16, -4), (bugle(r, 0.42, 466.2), 0.32, -1), (snare(r, 0.2, 0.045), 0.32, -7))
    return room(r, y, 0.4, size=0.02, wet=-17, bright=2700)


def sabre(take):
    r = rng("wonder_sabre%d" % take)
    s = 0.11
    f = curve(s, (0, 700), (0.07, 2100 - 200 * take), (s, 1300), log=True)
    swish = moving(noise(r, s), f * 0.6, f * 1.5, 3) * swell(s, 1.5)
    blade = struck(r, 0.2, 1080 * (1, 1.09, 0.93)[take], ((1, 0, 0.035), (2.32, -7, 0.02), (3.7, -16, 0.01)), 0.004)
    return stack(0.28, (swish, 0, 0), (blade, 0.075, -4), (low(clip("rubber", 2, 0.12), 1800), 0.08, -3))


def dismiss():
    r = rng("wonder_dismiss")
    y = stack(0.8, (snare(r, 0.22, 0.05, 0.8), 0, 0), (cloth(r, 0.42, 1500, 13), 0.1, -2), (thump(0.2, 120, 60, 0.045, 0.004), 0.44, -2), (puff(r, 0.18, 120, 900, 260, 0.05, 0.01), 0.44, -6), (bugle(r, 0.28, 233.1, 0.05), 0.1, -12))
    return room(r, y, 0.3, size=0.015, wet=-18, bright=2200)


# ------------------------------------------------------------------------------------------- Hot Potato
IRON = ((1, 0, 0.055), (1.58, -3, 0.04), (2.41, -6, 0.028), (3.36, -11, 0.016), (4.9, -17, 0.008))      # a skillet held in the hand: it knows only a short ring


def skillet(r, f=330, long_=1.0):
    return stack(0.35, (struck(r, 0.35, f, tuple((a, b, c * long_) for a, b, c in IRON), 0.004), 0, 0), (low(clip("bounce", -8, 0.2), 1900), 0, -5), (low(clip("knock", -2, 0.2), 1100), 0, -4))


def sizzle(r, seconds, shape):
    """Fat in a hot pan: thousands of tiny bursts."""
    spit = grains(r, seconds, 420, tick(1300, 4200, 0.003), np.clip(shape, 0, 1))
    return stack(seconds, (spit, 0, 0), (moving(noise(r, seconds), 1500, 4200, 2) * shape, 0, -9), (grains(r, seconds, 22, lambda q: tick(500, 1100, 0.012)(q), np.clip(shape, 0, 1)), 0, -8))


def plop(f=190, seconds=0.12):
    return np.sin(phase(curve(seconds, (0, f), (0.03, f * 0.72), (seconds, f * 2.1), log=True))) * fall(seconds, seconds / 4, 0.003)


def squelch(r, seconds=0.22, top=1500):
    """Mash between fingers."""
    m = 0.35 + np.abs(wander(r, seconds, 26))
    return moving(noise(r, seconds), 160, 300 + top * m, 3) * m * fall(seconds, seconds / 3, 0.003)


def hot_potato_shoot():
    r = rng("hot_potato_shoot")
    y = drive(stack(0.19, (thump(0.12, 210, 90, 0.016), 0, -5), (skillet(r, 415, 1.0)[:ns(0.19)], 0, 0), (puff(r, 0.05, 300, 2600, 800, 0.007), 0, -8)), 3, 0.1)
    return room(r, y, 0.12, size=0.005, wet=-22, bright=2000)


def hinge(r, seconds, a, b):
    f = curve(seconds, (0, a), (seconds, b), log=True) * (1 + 0.06 * wander(r, seconds, 12))
    return pulses(r, seconds, f, struck(r, 0.03, 610, ((1, 0, 0.006), (1.7, -4, 0.004)), 0.01), 0.3) * swell(seconds) ** 0.6


def hot_potato_draw():
    r = rng("hot_potato_draw")
    y = stack(0.8, (low(clip("tin", -7, 0.12), 2000), 0, -5), (hinge(r, 0.24, 60, 125), 0.04, -4), (skillet(r, 262), 0.3, 0), (sizzle(r, 0.4, swell(0.4)), 0.32, -10))
    return room(r, y, 0.2, size=0.008, wet=-20, bright=2200)


def hot_potato_reload(seconds, feed):
    """The oven door, a hot tray, the timer is wound up."""
    r = rng("hot_potato_reload")
    y = stack(seconds, (hinge(r, 0.2, 70, 135), 0.04, -5), (skillet(r, 262), 0.2, -4), (sizzle(r, max(0.4, feed - 0.35), swell(max(0.4, feed - 0.35))), 0.28, -8),
              (low(clip("knock", -3, 0.25), 1100), feed - 0.02, -1), (skillet(r, 220, 1.3), feed, 0))
    wind = max(0.2, seconds - feed - 0.18)
    y += stack(seconds, (pulses(r, wind, curve(wind, (0, 26), (wind, 40)), struck(r, 0.02, 1500, ((1, 0, 0.004), (1.8, -5, 0.003)), 0.01), 0.1), feed + 0.13, -9))
    return room(r, y, 0.2, size=0.008, wet=-20, bright=2200)


def potato():
    r = rng("wonder_potato")
    s = 0.6
    y = stack(s, (plop(), 0, 0), (squelch(r, 0.14, 1000), 0.004, -5), (sizzle(r, s, curve(s, (0, 0.2), (0.05, 1), (0.25, 0.6), (s, 0))), 0.02, -3))
    return room(r, y, 0.15, size=0.006, wet=-21, bright=2400)


def toss(take):
    """Ouch: a small whistle of steam and a slap. It hops from hand to hand."""
    r = rng("wonder_toss%d" % take)
    s = 0.17
    f = curve(s, (0, 420), (0.07, 880), (s, 610), log=True)
    yelp = (tone(r, f, ((1, 1), (2, 0.35), (3, 0.12)), voices=2, cents=8, drift=12) + 0.7 * moving(noise(r, s), f * 1.4, f * 3, 2)) * swell(s, 0.8)
    slap = stack(0.12, (low(clip("rubber", 3 - take, 0.1), 2600), 0, 0), (puff(r, 0.05, 400, 3000, 1000, 0.008), 0, -3), (plop(210, 0.1), 0, -4))
    return stack(0.32, (slap, 0, 0), (yelp, 0.02, -4), (sizzle(r, 0.25, fall(0.25, 0.08, 0.01)), 0.03, -12))


def mash(take):
    """It bursts: a heavy wet bang, and it comes down in lumps."""
    r = rng("wonder_mash%d" % take)
    s = 1.0
    blow = drive(stack(0.6, (thump(0.5, 190, 44, 0.085), 0, 0), (puff(r, 0.35, 110, 2800, 330, 0.05, 0.001, 0.01), 0, -1), (squelch(r, 0.3, 2000), 0.004, -1), (low(clip("bassdrum", 0, 0.5, fade=0.4), 800), 0, -5)), 8, 0.15)
    y = stack(s, (blow, 0, 0), (sizzle(r, 0.7, fall(0.7, 0.2, 0.03)), 0.08, -14))
    at = 0.2
    while at < 0.8:
        y += stack(s, (squelch(r, 0.08, 1100), at, -10 - 11 * at), (plop(r.uniform(120, 200), 0.07), at, -12 - 11 * at))
        at += r.uniform(0.04, 0.12)
    return room(r, y, 0.4, size=0.02, wet=-18, bright=1900, dark=500)


# ------------------------------------------------------------------------------------------- Jackpot
def coin(q, f=None, long_=1.0):
    """A thin coin: high, but short and rounded off."""
    f = f or q.uniform(1700, 2300)
    return struck(q, 0.16 * long_, f, ((1, 0, 0.026 * long_), (1.39, -5, 0.02 * long_), (1.94, -11, 0.01 * long_)), 0.005)


def slot_bell(r, f, seconds=0.5, tau=0.12):
    return struck(r, seconds, f, ((1, 0, tau), (2, -8, tau * 0.6), (2.76, -13, tau * 0.35), (0.5, -10, tau)), 0.0016)


def ratchet(r, seconds, first, last):
    return pulses(r, seconds, curve(seconds, (0, first), (seconds, last)), stack(0.03, (struck(r, 0.03, 980, ((1, 0, 0.005), (1.72, -3, 0.004), (2.8, -9, 0.002)), 0.01), 0, 0), (low(clip("click", -2, 0.03), 2600), 0, -3)), 0.2)


def jackpot_shoot():
    r = rng("jackpot_shoot")
    crack = drive(stack(0.12, (thump(0.1, 290, 88, 0.018), 0, 0), (puff(r, 0.06, 500, 5600, 1500, 0.008, 0.0003), 0, 0), (low(clip("tin", 1, 0.08), 3400), 0, -7)), 6, 0.1)
    return stack(0.3, (crack, 0, 0), (coin(r, 1760, 1.6), 0.008, -9), (coin(r, 2217, 1.2), 0.03, -14))


def jackpot_draw():
    """The arm is pulled and comes back up."""
    r = rng("jackpot_draw")
    y = stack(0.85, (ratchet(r, 0.26, 26, 38), 0, -2), (low(clip("bounce", -5, 0.25), 2200), 0.28, 0), (low(clip("knock", -2, 0.2), 1300), 0.28, -2), (slot_bell(r, 1046.5, 0.4, 0.09), 0.44, -6))
    return room(r, y, 0.2, size=0.008, wet=-20, bright=2700)


def jackpot_reload(seconds, feed):
    """The tray is emptied, the reels run and stop one after another, a fresh roll of coins goes in."""
    r = rng("jackpot_reload")
    y = stack(seconds, (low(clip("tube", 0, 0.12), 2500), 0.05, -4), (grains(r, 0.4, 32, lambda q: coin(q), curve(0.4, (0, 1), (0.4, 0.2))), 0.12, -9))
    run = max(0.3, feed - 0.7)
    y += stack(seconds, (ratchet(r, run, 34, 20), 0.5, -9))
    for k in range(3):
        y += stack(seconds, (low(clip("knock", 4 - k, 0.12), 1900), 0.5 + run * (0.5 + 0.25 * k), -7 + k))
    y += stack(seconds, (low(clip("bounce", -4, 0.25), 2200), feed, 0), (low(clip("knock", -2, 0.2), 1300), feed, -2), (slot_bell(r, 784, 0.35, 0.08), min(seconds - 0.35, feed + 0.12), -7), (slot_bell(r, 1046.5, 0.3, 0.07), min(seconds - 0.28, feed + 0.21), -7))
    return room(r, y, 0.2, size=0.008, wet=-20, bright=2600)


def win():
    r = rng("wonder_win")
    y = stack(0.55, (slot_bell(r, 1046.5, 0.5, 0.13), 0, 0), (slot_bell(r, 1318.5, 0.42, 0.11), 0.07, -2), (low(clip("click", 0, 0.05), 2600), 0, -9))
    return room(r, y, 0.2, size=0.01, wet=-20, bright=2800)


def bust():
    """The machine is sorry for you."""
    r = rng("wonder_bust")
    s = 0.62
    y = np.zeros(ns(s))
    for at, d, a, b in ((0, 0.2, 196, 185), (0.21, 0.4, 155.6, 98)):
        buzz = moving(tone(r, curve(d, (0, a), (d * 0.4, a * 0.98), (d, b), log=True), tuple((k, 1 / k) for k in range(1, 16, 2)), voices=2, cents=10, drift=5), 120, curve(d, (0, 1500), (d, 600), log=True), 2)
        y += stack(s, (buzz * curve(d, (0, 0), (0.012, 1), (d * 0.7, 0.7), (d, 0)), at, 0))
    return y


def jackpot():
    """Three reels in a row: the bell rings and rings, a run up, and it pays out."""
    r = rng("wonder_jackpot")
    s = 1.6
    y = stack(s, (thump(0.2, 180, 80, 0.04), 0, -5), (low(clip("bounce", -3, 0.3), 2200), 0, -5))
    for k, f in enumerate((523.25, 659.26, 783.99, 1046.5, 1318.5, 1568)):
        y += stack(s, (slot_bell(r, f, 0.5, 0.14), 0.02 + 0.075 * k, -5 + 0.7 * k))
    for k in range(11):                                                        # the hammer of an alarm bell, two notes in turn
        y += stack(s, (slot_bell(r, (1046.5, 1318.5)[k % 2], 0.25, 0.07), 0.5 + 0.062 * k, -5 - 0.5 * k))
    for f in (523.25, 659.26, 783.99):
        y += stack(s, (slot_bell(r, f, 0.7, 0.2), 0.48, -5))
    y += stack(s, (grains(r, 1.05, 30, lambda q: coin(q), curve(1.05, (0, 0.4), (0.3, 1), (1.05, 0.1))), 0.42, -9))
    return room(r, y, 0.5, size=0.02, wet=-18, bright=2800)


def few_coins(take):
    r = rng("wonder_coins%d" % take)
    y = stack(0.3, (low(clip("tin", 2, 0.06), 3000), 0, -9))
    for k, at in enumerate((0, 0.045, 0.075, 0.13)):
        y += stack(0.3, (coin(r, None, 0.8), at * r.uniform(0.8, 1.2), -2.5 * k))
    return low(y, 4200)


# ------------------------------------------------------------------------------------------- Wormhole
def drawn_in(r, seconds, a, b, top):
    """Air and pitch run into a hole: louder and higher until it shuts."""
    f = curve(seconds, (0, a), (seconds, b), log=True)
    grow = np.linspace(0, 1, ns(seconds)) ** 1.8 * np.clip((seconds - t(seconds)) / 0.006, 0, 1)
    return stack(seconds, (tone(r, f, ((1, 1), (2, 0.4), (3, 0.2)), voices=3, cents=18, drift=10) * grow, 0, 0), (moving(noise(r, seconds), f, np.clip(f * 5, 0, top), 2) * grow, 0, -2))


def deep(r, seconds, f, wobble=3.1):
    """A hum so low that its beating is felt more than its note."""
    y = tone(r, np.full(ns(seconds), float(f)), ((1, 1), (1.5, 0.5), (2, 0.6), (3.02, 0.3), (4.04, 0.16)), voices=4, cents=22, drift=12)
    return y * (0.75 + 0.25 * np.sin(phase(np.full(ns(seconds), wobble))))


def wormhole_shoot():
    r = rng("wormhole_shoot")
    hit = stack(0.06, (thump(0.055, 170, 74, 0.014), 0, 0), (puff(r, 0.03, 300, 2400, 900, 0.005), 0, -4))
    y = stack(0.17, (hit, 0, 0), (drawn_in(r, 0.085, 130, 620, 3000), 0.012, -1), (thump(0.05, 110, 60, 0.012), 0.098, -5))
    return drive(y, 5)


def wormhole_draw():
    r = rng("wormhole_draw")
    s = 0.95
    y = stack(s, (deep(r, s, 65, 4) * curve(s, (0, 0), (0.35, 1), (0.7, 0.8), (s, 0)), 0, 0), (drawn_in(r, 0.4, 90, 330, 1800), 0, -5), (low(clip("tube", -9, 0.2), 1300), 0.4, -4))
    return room(r, y, 0.4, size=0.03, wet=-17, bright=1500)


def wormhole_reload(seconds, feed):
    r = rng("wormhole_reload")
    d = max(0.5, feed - 0.45)
    y = stack(seconds, (low(clip("tube", -7, 0.2), 1500), 0.05, -2), (drawn_in(r, 0.3, 330, 110, 2200)[::-1], 0.07, -5), (deep(r, d, 58, 2.4) * swell(d), 0.4, -6), (drawn_in(r, 0.3, 110, 460, 2400), feed - 0.3, -3),
              (low(clip("knock", -5, 0.25), 1000), feed, 0), (thump(0.2, 130, 50, 0.05), feed, -1), (deep(r, seconds - feed, 73, 6) * fall(seconds - feed, 0.16, 0.02), feed, -5))
    return room(r, y + handled(r, seconds, 0.4, feed - 0.3, 5, -19), 0.4, size=0.03, wet=-17, bright=1500)


def hole():
    """Space tears open: a rip that bends downward, then the hum behind it."""
    r = rng("wonder_hole")
    s = 1.05
    f = curve(0.4, (0, 760), (0.4, 96), log=True)
    rip = moving(noise(r, 0.4), f * 0.8, f * 5, 2) * (1 + 0.8 * np.sign(np.sin(phase(curve(0.4, (0, 90), (0.4, 24)))))) * fall(0.4, 0.13, 0.003)
    bend = tone(r, f, ((1, 1), (1.51, 0.5), (2.02, 0.4)), voices=3, cents=25, drift=15) * fall(0.4, 0.14, 0.004)
    y = stack(s, (thump(0.3, 150, 45, 0.06), 0, -1), (rip, 0, -1), (bend, 0, -2), (deep(r, 0.9, 73, 7) * curve(0.9, (0, 0), (0.2, 1), (0.9, 0)), 0.1, -4))
    return room(r, flange(y, 2.5 + 2 * np.sin(phase(np.full(len(y), 1.3))), 0.5), 0.6, size=0.045, wet=-15, bright=1700, dark=400)


def through(take):
    """A shot, from very far off."""
    r = rng("wonder_through%d" % take)
    y = stack(0.2, (thump(0.16, 150 + 12 * take, 68, 0.03, 0.003), 0, 0), (puff(r, 0.1, 130, 1000, 380, 0.02, 0.003), 0, -4), (drawn_in(r, 0.04, 220, 420, 1500), 0, -8))
    return low(room(r, y, 0.35, size=0.05, wet=-12, bright=900, dark=300, extra=0.12), 1500)


# ------------------------------------------------------------------------------------------- Reaper's Garden
def leaves(r, seconds, rate=90):
    """Dry and green leaves brushing past one another."""
    m = np.abs(wander(r, seconds, 15)) + 0.2
    return stack(seconds, (grains(r, seconds, rate, tick(1200, 3800, 0.005), np.clip(m, 0, 1)), 0, 0), (moving(noise(r, seconds), 700, 1500 + 2200 * m, 2) * m, 0, -5)) * swell(seconds) ** 0.5


def stem(r, seconds, a, b):
    """Green wood bends: a creak in small jerks that climbs."""
    f = curve(seconds, (0, a), (seconds, b), log=True) * (1 + 0.08 * wander(r, seconds, 18))
    return pulses(r, seconds, f, struck(r, 0.04, 430, ((1, 0, 0.009), (1.83, -3, 0.006), (2.9, -9, 0.003)), 0.01), 0.35) * swell(seconds, 0.8) ** 0.6


def earth(r, seconds=0.25):
    clods = grains(r, seconds, 70, lambda q: tick(180, 900, 0.018)(q), fall(seconds, seconds / 2, 0.005))
    return stack(seconds, (clods, 0, 0), (puff(r, seconds, 90, 900, 250, seconds / 5, 0.003), 0, -2), (thump(min(0.2, seconds), 140, 62, 0.035, 0.002), 0, -2))


def reapers_garden_shoot():
    r = rng("reapers_garden_shoot")
    wood = struck(r, 0.12, 236, ((1, 0, 0.022), (2.4, -4, 0.012), (4.1, -10, 0.005)), 0.004)
    y = drive(stack(0.18, (thump(0.15, 170, 58, 0.03), 0, 0), (wood, 0, 0), (low(clip("knock", -4, 0.15), 1300), 0, -2), (earth(r, 0.12), 0.012, -7), (puff(r, 0.03, 400, 2600, 900, 0.005), 0, -6)), 5, 0.1)
    return y


def reapers_garden_draw():
    r = rng("reapers_garden_draw")
    y = stack(0.85, (leaves(r, 0.4), 0, 0), (stem(r, 0.3, 50, 110), 0.16, -2), (leaves(r, 0.25, 120), 0.45, -5), (jaws(r, 0), 0.62, -5))
    return room(r, y, 0.15, size=0.006, wet=-21, bright=2300)


def reapers_garden_reload(seconds, feed):
    """The old pot is pulled up by its roots, a new one goes in the ground."""
    r = rng("reapers_garden_reload")
    y = stack(seconds, (stem(r, 0.22, 90, 45), 0.04, -3), (earth(r, 0.35), 0.2, -2), (leaves(r, max(0.3, feed - 0.6)), 0.5, -6), (low(clip("knock", -5, 0.25), 1000), feed, 0), (earth(r, 0.3), feed, -2),
              (stem(r, min(0.3, seconds - feed - 0.12), 55, 130), feed + 0.1, -5))
    return room(r, y + handled(r, seconds, 0.4, feed - 0.05, 5, -19), 0.16, size=0.006, wet=-21, bright=2200)


def sprout(take):
    r = rng("wonder_sprout%d" % take)
    y = stack(0.6, (earth(r, 0.25), 0, 0), (stem(r, 0.32, 42 + 8 * take, 165), 0.08, -1), (leaves(r, 0.2, 130), 0.33, -6), (plop(170 + 25 * take, 0.12), 0.36, -5))
    return room(r, y, 0.12, size=0.005, wet=-22, bright=2200)


def jaws(r, take):
    """Two halves of a hard green pod clap shut, with a little spit in it."""
    clap = struck(r, 0.1, 520 * (1, 1.12, 0.9)[take], ((1, 0, 0.012), (1.9, -2, 0.008), (3.1, -8, 0.004)), 0.008)
    return stack(0.17, (clap, 0, 0), (low(clip("rubber", 4 - 2 * take, 0.12), 2400), 0, -2), (clap, 0.036, -9), (squelch(r, 0.1, 1300), 0.008, -8), (thump(0.06, 210, 110, 0.012), 0, -4))


def snap(take):
    return jaws(rng("wonder_snap%d" % take), take)


def gulp(take):
    """Down it goes, and a small burp of satisfaction."""
    r = rng("wonder_gulp%d" % take)
    down = np.sin(phase(curve(0.16, (0, 210), (0.05, 330), (0.16, 105), log=True))) * swell(0.16) ** 0.7
    burp = throat(r, 0.17, curve(0.17, (0, 104), (0.05, 88), (0.17, 70), log=True), 0.55, ((0, 380, 800), (0.08, 560, 950), (0.17, 330, 700))) * swell(0.17, 0.7)
    return stack(0.52, (squelch(r, 0.1, 900), 0, -5), (down, 0.03, 0), (plop(150 + 20 * take, 0.1), 0.15, -4), (burp, 0.3 - 0.03 * take, -6))


# ------------------------------------------------------------------------------------------- Phantom
def pipe(r, seconds, f, attack=0.02, release=0.08, stops=((1, 1), (2, 0.55), (3, 0.16), (4, 0.22), (6, 0.05), (8, 0.06))):
    """An organ pipe: it chiffs, then stands perfectly still."""
    shape = np.clip(t(seconds) / attack, 0, 1) * np.clip((seconds - t(seconds)) / release, 0, 1)
    chiff = moving(noise(r, seconds), f * 1.8, f * 5, 2) * fall(seconds, 0.018, 0.004)
    return stack(seconds, (tone(r, np.full(ns(seconds), float(f)), stops, voices=2, cents=3, drift=1.5) * shape, 0, 0), (chiff, 0, -11))


def whisper(r, seconds, vowels, shape):
    """Breath through a mouth that shapes a word nobody can make out."""
    a = curve(seconds, *((x, p) for x, p, _ in vowels), log=True)
    b = curve(seconds, *((x, p) for x, _, p in vowels), log=True)
    n = noise(r, seconds)
    return (moving(n, a * 0.75, a * 1.3, 3) + 0.8 * moving(n, b * 0.85, b * 1.18, 3)) * shape


def silk(r, seconds, top=3000):
    m = 0.25 + np.abs(wander(r, seconds, 28))
    return moving(noise(r, seconds), 900, 1200 + (top - 1200) * m, 2) * m * swell(seconds) ** 0.7


def phantom_shoot():
    r = rng("phantom_shoot")
    d = 0.21
    breath = whisper(r, 0.13, ((0, 700, 1900), (0.13, 420, 1100)), fall(0.13, 0.03, 0.003))
    y = stack(0.23, (breath, 0, 0), (pipe(r, d, 293.66, 0.006, 0.13), 0, 0), (pipe(r, d, 440, 0.008, 0.13), 0, -5), (thump(0.08, 150, 85, 0.018, 0.002), 0, -2))
    return room(r, y, 0.25, size=0.02, wet=-19, bright=1800)


def phantom_draw():
    r = rng("phantom_draw")
    y = stack(0.95, (silk(r, 0.34), 0, 0), (silk(r, 0.22, 2400), 0.3, -4), (pipe(r, 0.5, 146.83, 0.06, 0.25), 0.36, -4), (pipe(r, 0.42, 220, 0.06, 0.22), 0.42, -7), (pipe(r, 0.36, 349.23, 0.05, 0.2), 0.48, -9))
    return room(r, y, 0.6, size=0.04, wet=-15, bright=1900)


def phantom_reload(seconds, feed):
    r = rng("phantom_reload")
    y = stack(seconds, (low(clip("tube", -5, 0.14), 1700), 0.05, -4), (silk(r, 0.4), 0.12, -3), (whisper(r, 0.5, ((0, 380, 900), (0.25, 650, 1700), (0.5, 340, 1000)), swell(0.5)), max(0.4, feed - 0.75), -6),
              (low(clip("knock", -4, 0.22), 1200), feed, 0))
    left = seconds - feed
    for k, f in enumerate((146.83, 220, 349.23)):
        y += stack(seconds, (pipe(r, left - 0.05 * k, f, 0.03, 0.2), feed + 0.05 * k, -4 - 2 * k))
    return room(r, y + handled(r, seconds, 0.4, feed - 0.1, 5, -20), 0.5, size=0.035, wet=-16, bright=1900)


def haunt(take):
    """A cold whisper goes in, and something is hit."""
    r = rng("wonder_haunt%d" % take)
    w = ((0, 330, 900), (0.12, 720, 1900), (0.2, 420, 1300)) if take == 0 else ((0, 600, 1700), (0.1, 350, 950), (0.2, 640, 1500))
    y = stack(0.6, (whisper(r, 0.2, w, np.linspace(0.05, 1, ns(0.2)) ** 1.2), 0, -3), (thump(0.2, 175, 70, 0.04), 0.17, 0), (puff(r, 0.1, 200, 1500, 500, 0.02), 0.17, -3), (pipe(r, 0.38, 146.83 * (1, 1.189)[take], 0.01, 0.3), 0.17, -5))
    return room(r, y, 0.5, size=0.035, wet=-15, bright=1700, dark=500)


# ------------------------------------------------------------------------------------------- what is written
SOUNDS = {
    "turncoat": {**shots("turncoat", turncoat_shoot, AUTO - 0.5), T + "turncoat_draw": (turncoat_draw, DRAW), **reloads("turncoat", turncoat_reload, (2.9, 2.4), (2.25, 1.8)),
                 W + "wonder_turn": (turn, SHOT - 3), **takes("wonder_sabre", sabre, 3, NOTE - 1), W + "wonder_dismiss": (dismiss, NOTE)},
    "hot_potato": {**shots("hot_potato", hot_potato_shoot, AUTO), T + "hot_potato_draw": (hot_potato_draw, DRAW), **reloads("hot_potato", hot_potato_reload, (2.3, 1.83), (1.8, 1.13)),
                   W + "wonder_potato": (potato, NOTE), **takes("wonder_toss", toss, 2, NOTE), **takes("wonder_mash", mash, 2, SHOT)},
    "jackpot": {**shots("jackpot", jackpot_shoot, AUTO), T + "jackpot_draw": (jackpot_draw, DRAW), **reloads("jackpot", jackpot_reload, (2.6, 2.17), (1.8, 1.33)),
                W + "wonder_win": (win, NOTE), W + "wonder_bust": (bust, NOTE - 1), W + "wonder_jackpot": (jackpot, SHOT - 2), **takes("wonder_coins", few_coins, 3, CUE)},
    "wormhole": {**shots("wormhole", wormhole_shoot, AUTO), T + "wormhole_draw": (wormhole_draw, DRAW), **reloads("wormhole", wormhole_reload, (2.85, 2.22), (2.3, 1.3)),
                 W + "wonder_hole": (hole, NOTE + 1), **takes("wonder_through", through, 3, NOTE - 1)},
    "reapers_garden": {**shots("reapers_garden", reapers_garden_shoot, AUTO), T + "reapers_garden_draw": (reapers_garden_draw, DRAW), **reloads("reapers_garden", reapers_garden_reload, (2.3, 1.67), (1.8, 1.13)),
                       **takes("wonder_sprout", sprout, 2, NOTE), **takes("wonder_snap", snap, 3, NOTE), **takes("wonder_gulp", gulp, 2, NOTE)},
    "phantom": {**shots("phantom", phantom_shoot, AUTO - 1), T + "phantom_draw": (phantom_draw, DRAW), **reloads("phantom", phantom_reload, (2.4, 1.86), (1.95, 1.3)),
                **takes("wonder_haunt", haunt, 2, NOTE + 1)},
}


def scenes():
    """The reel: levels and pitches as WonderTricks plays them."""
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def w(k, at=0.0, pitch=1.0, volume=1.0, take=0):
        return W + "wonder_" + k, at, pitch, volume, take

    def auto(name, at, count, rpm):
        return [g(name + "_shoot", at + k * 60 / rpm) for k in range(count)]
    bursts = []
    for b in range(4):
        bursts += auto("jackpot", 0.75 * b, 3, 900) + [w("coins", 0.75 * b + 0.04 + 0.067 * k, (0.95, 1.1, 1.18)[k], 0.5, k + b) for k in range(3)]
        bursts += [w("win", 0.75 * b + 0.2, 0.9 + 0.12 * (b + 1), 0.6)] if b < 3 else [w("jackpot", 0.75 * b + 0.2)]
    return {
        "turncoat": [("drawn, ten rounds, reload", [g("turncoat_draw")] + auto("turncoat", 1.1, 10, 600) + [g("turncoat_reload_empty", 2.6)]),
                     ("signature: a monster changes sides, fights with its sabre, and is dismissed", auto("turncoat", 0, 6, 600) + [w("turn", 0.65, 1, 0.9)] + [w("sabre", 1.9 + 0.6 * k, (0.95, 1.1, 1.0, 1.13)[k % 4], 0.7, k) for k in range(5)] + [w("dismiss", 5.0, 1, 0.7)])],
        "hot_potato": [("drawn, eight rounds, reload", [g("hot_potato_draw")] + auto("hot_potato", 1.2, 8, 520) + [g("hot_potato_reload_empty", 2.6)]),
                       ("signature: a hot potato, passed on five times, then it bursts", auto("hot_potato", 0, 4, 520) + [w("potato", 0.55, 1, 0.7)] + [w("toss", at, 0.9 + 0.09 * (k + 1), 0.8, k) for k, at in enumerate((1.4, 2.0, 2.45, 2.8, 3.1))] + [w("mash", 3.7, 0.9)])],
        "jackpot": [("drawn, a burst, reload", [g("jackpot_draw")] + auto("jackpot", 1.2, 3, 900) + [g("jackpot_reload_empty", 2.0)]),
                    ("signature: three bursts win, the fourth is the jackpot", bursts), ("a win, then a miss loses it", auto("jackpot", 0, 3, 900) + [w("win", 0.2, 1.02, 0.6)] + auto("jackpot", 0.9, 3, 900) + [w("bust", 1.2, 1, 0.7)])],
        "wormhole": [("drawn, reload", [g("wormhole_draw"), g("wormhole_reload_empty", 1.5)]),
                     ("signature: fifteen rounds, a hole opens and the shots come out of it far away", auto("wormhole", 0, 15, 560) + [w("hole", 0.45, 1, 0.9), w("hole", 0.45, 1.2, 0.5)] + [w("through", 0.62 + 0.214 * k, (0.95, 1.08, 1.0)[k % 3], 0.6, k) for k in range(6)])],
        "reapers_garden": [("drawn, eight rounds, reload", [g("reapers_garden_draw")] + auto("reapers_garden", 1.2, 8, 480) + [g("reapers_garden_reload_empty", 2.7)]),
                           ("signature: three plants come up, bite, and swallow", [w("sprout", 0.45 * k, (0.92, 1.06, 1.0)[k], 0.7, k) for k in range(3)] + [w("snap", at, p, 0.7, k) for k, (at, p) in enumerate(((1.6, 1.2), (1.85, 1.15), (2.2, 1.0), (2.45, 1.2), (3.2, 0.85), (3.45, 1.1)))]
                            + [w("gulp", 2.6, 1.0, 0.6), w("gulp", 3.75, 0.75, 0.6, 1)])],
        "phantom": [("drawn, reload", [g("phantom_draw"), g("phantom_reload_empty", 1.6)]),
                    ("signature: ten rounds go through the wall, whispers on the other side", auto("phantom", 0, 10, 540) + [w("haunt", 0.5 + 0.33 * k, (0.95, 1.05, 1.1, 0.92)[k % 4], 0.6, k) for k in range(5)])],
    }
