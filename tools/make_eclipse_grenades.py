"""Eclipse grenade textures (0.163.0): the Frag Grenade's shape, in each weapon's grim colours, with a glowing mark."""
import json, os
from PIL import Image
R = 'src/main/resources/assets/nightblock/'
base = Image.open(R + 'textures/item/frag_grenade.png').convert('RGBA')
BODY_LIGHT, BODY_DARK, BODY_MID = (124, 148, 82, 255), (56, 72, 40, 255), (84, 104, 56, 255)
RING = (214, 170, 76, 255)
KINDS = {  # light, dark, mid, ring, mark
    'stasis':     ((62, 112, 96), (20, 42, 36), (38, 74, 64), (150, 140, 110), (140, 255, 215)),
    'black_hole': ((70, 62, 54), (16, 14, 12), (36, 32, 28), (190, 150, 70), (240, 190, 90)),
    'timekeeper': ((168, 134, 70), (70, 52, 26), (118, 90, 46), (200, 196, 180), (255, 236, 160)),
    'bubble':     ((150, 176, 192), (60, 84, 104), (102, 130, 150), (200, 200, 190), (235, 250, 255)),
    'storm':      ((122, 96, 140), (42, 30, 54), (76, 58, 94), (170, 150, 110), (225, 190, 255)),
    'garden':     ((108, 110, 58), (42, 38, 20), (72, 70, 36), (150, 120, 70), (190, 230, 110)),
    'potato':     ((150, 100, 52), (58, 34, 16), (104, 66, 32), (150, 140, 110), (255, 150, 50)),
    'party':      ((168, 104, 146), (62, 34, 56), (114, 66, 100), (170, 160, 130), (255, 205, 240)),
    'strings':    ((122, 94, 66), (44, 32, 20), (82, 62, 40), (150, 120, 70), (236, 226, 196)),
    'midas':      ((222, 184, 74), (116, 84, 24), (172, 132, 46), (240, 236, 220), (255, 250, 190)),
}
MARK = [(6, 9), (7, 9), (6, 10), (5, 11), (8, 11)]
for k, (lt, dk, md, ring, mark) in KINDS.items():
    im = base.copy()
    swap = {BODY_LIGHT: lt + (255,), BODY_DARK: dk + (255,), BODY_MID: md + (255,), RING: ring + (255,)}
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))
            if p in swap: im.putpixel((x, y), swap[p])
    for x, y in MARK:
        if im.getpixel((x, y))[3]: im.putpixel((x, y), mark + (255,))
    im.save(R + f'textures/item/eclipse_grenade_{k}.png')
    m = json.load(open(R + 'models/item/frag_grenade.json'))
    m['textures']['layer0'] = f'nightblock:item/eclipse_grenade_{k}'
    json.dump(m, open(R + f'models/item/eclipse_grenade_{k}.json', 'w'))
prev = Image.new('RGBA', (17 * len(KINDS) + 4, 18), (40, 40, 40, 255))
for i, k in enumerate(KINDS):
    prev.alpha_composite(Image.open(R + f'textures/item/eclipse_grenade_{k}.png'), (2 + i * 17, 1))
prev.resize((prev.width * 8, prev.height * 8), Image.NEAREST).save('../eclipse-grenades-preview.png')
print('ok')
