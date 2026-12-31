"""An outfit worn through the night (0.188.0): three stages of wear, each the outfit's own paint with more on it. Grime
climbs from the boots up, blood spatters the chest, the arms and the hands, and late in the night come burns and a few
rips (dark, not holes: under the cloth is the player's own skin, any colour at all). What is lit stays lit and clean, and so does the face; the player's own skin is never painted.
OutfitLife.java picks the stage from how the night has gone for that player, if they turned wear on.
"""
from PIL import Image
from make_outfits import rnd
from make_machines import mix

BLOOD, OLD_BLOOD, GRIME, SOOT = (120, 14, 12), (70, 14, 12), (74, 60, 42), (28, 24, 22)

# How much of each, by stage: grime (at the boots; less going up), blood, burns, rips.
GRIME_AT = (0.10, 0.26, 0.48)
BLOOD_AT = (0.05, 0.12, 0.22)
SOOT_AT = (0.0, 0.04, 0.10)
RIP_AT = (0.0, 0.0, 0.025)


def stages(o):
    out = []
    for s in range(3):
        img = o.img.copy()
        for (x, y), (on, face, down, skin) in o.meta.items():
            c = o.img.getpixel((x, y))
            if skin or c[3] == 0 or o.lit.getpixel((x, y))[3] > 0 or on == "head" and face == "front":
                continue
            low = min(max(down / 32, 0), 1)
            # Clumped: a texel goes with its neighbours, so it reads as spatter and smears, not salt.
            g = 0.6 * rnd(x // 2, y // 2, 101) + 0.4 * rnd(x, y, 102)
            b = 0.75 * rnd(x // 2, y // 3, 103) + 0.25 * rnd(x, y, 104)
            k = 0.7 * rnd(x // 3, y // 3, 105) + 0.3 * rnd(x, y, 106)
            r = rnd(x // 2, y // 2, 107)
            rgb = c[:3]
            rip = face != "up" and r < RIP_AT[s] * (0.5 + low)
            if g < GRIME_AT[s] * (0.25 + 1.5 * low * low) or face == "down" and s > 0:
                rgb = mix(rgb, GRIME, 0.35 + 0.25 * rnd(x, y, 108))
            middle = 1.3 if 9 <= down <= 22 or on.endswith("arm") and down >= 17 else 0.6
            if b < BLOOD_AT[s] * middle:
                rgb = mix(rgb, BLOOD if b < BLOOD_AT[s] * middle * 0.5 else OLD_BLOOD, 0.7)
            if k < SOOT_AT[s]:
                rgb = mix(rgb, SOOT, 0.65)
            if rip:
                # Torn through: the dark of the cloth's underside, frayed at the edge.
                rgb = mix(rgb, SOOT, 0.8 if rnd(x, y, 109) > 0.3 else 0.5)
            img.putpixel((x, y), tuple(int(v) for v in rgb[:3]) + (255,))
        out.append(img)
    return out
