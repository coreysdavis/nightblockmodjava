"""The Stevedore (0.177.0): skin (128x128, boxes as in StevedoreModel), eyes, spawn egg, names. Prints the box offsets."""
import json, random, collections
from PIL import Image
R = 'src/main/resources/assets/nightblock/'
N = 128
rnd = random.Random(11)
# name: w, h, d, kind
BOXES = [('chest', 28, 16, 15, 'chest'), ('hump', 20, 9, 13, 'hump'), ('belly', 16, 12, 10, 'belly'), ('shoulder', 13, 10, 14, 'skin'),
         ('fore', 11, 16, 12, 'fore'), ('upper', 9, 13, 10, 'skin'), ('leg', 7, 18, 7, 'leg'), ('pelvis', 13, 6, 9, 'cloth'), ('fist', 10, 8, 11, 'fist'),
         ('head', 6, 7, 6, 'head'), ('dtorso', 7, 10, 4, 'rag'), ('dhead', 6, 6, 6, 'dhead'), ('darm', 3, 10, 3, 'dskin'), ('dleg', 3, 10, 3, 'dleg'),
         ('post', 3, 19, 3, 'iron'), ('jaw', 5, 3, 5, 'jaw'), ('chain', 1, 6, 1, 'iron'), ('beam', 50, 3, 3, 'wood'), ('stump', 4, 9, 9, 'meat'), ('bone', 5, 3, 3, 'bone')]
SKIN = (178, 150, 128); BRUISE = (128, 88, 98); PALE = (206, 182, 156); CLOTH = (62, 52, 45); LEATHER = (84, 62, 44); ROPE = (158, 134, 92)
IRON = (74, 72, 74); WOOD = (92, 70, 48); DEAD = (122, 134, 104); RAG = (150, 140, 118); PIT = (24, 18, 18); GUM = (96, 42, 40); KNUCKLE = (126, 70, 66)

img = Image.new('RGBA', (N, N), (0, 0, 0, 0)); eyes = Image.new('RGBA', (N, N), (0, 0, 0, 0))
px, ey = img.load(), eyes.load()
used = [[False] * N for _ in range(N)]

def place(w, h):
    for y in range(N - h + 1):
        x = 0
        while x <= N - w:
            hit = next((x + i for i in range(w - 1, -1, -1) for j in range(h) if used[y + j][x + i]), None)
            if hit is None:
                for j in range(h):
                    for i in range(w): used[y + j][x + i] = True
                return x, y
            x = hit + 1
    raise SystemExit('no room %d %d' % (w, h))

def tone(c, k): return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)

def shade(side, i, j, w, h):
    """Lit from above, darker towards the edges of a face: reads as round without any grain."""
    k = {'top': 1.12, 'bottom': 0.62, 'front': 1.0, 'back': 0.9, 'right': 0.94, 'left': 0.94}[side]
    if side not in ('top', 'bottom'):
        k *= 1.08 - 0.26 * j / max(1, h - 1)
        if min(i, w - 1 - i) == 0 and w > 4: k *= 0.88
    return k * (1 + (rnd.random() - 0.5) * 0.035)

def colour(kind, side, i, j, w, h):
    c, k = SKIN, shade(side, i, j, w, h)
    if kind == 'chest':
        if side == 'front':
            mid = w // 2
            if j == 10 and 2 < i < w - 3: c = BRUISE                                          # under the chest
            if i in (mid - 1, mid): c = BRUISE
            if 2 < j < 8 and (2 < i < 10 or w - 11 < i < w - 3): c = PALE
            if j > 11 and i in (7, 20): c = BRUISE
        if side == 'back' and i in (w // 2 - 1, w // 2): c = BRUISE
        if side == 'back' and 2 < j < 9 and (4 < i < 11 or w - 12 < i < w - 5): c = PALE
    elif kind == 'hump':
        if side in ('top', 'back') and i in (w // 2 - 1, w // 2) and (j % 3) != 2: c = PALE                       # the spine, pushing through
        if side in ('top', 'back') and i in (w // 2 - 3, w // 2 + 2): k *= 0.86
    elif kind == 'skin':
        if side not in ('top', 'bottom') and w > 6:
            if 1 < i < w - 2 and 1 < j < h - 4: c = PALE
            if j == h - 1: k *= 0.8
    elif kind == 'belly':
        if side == 'front':
            c = LEATHER                                                                     # a docker's apron
            if j == 0 or i in (0, w - 1): k *= 0.72
            if j == 1: k *= 1.2
        elif j in (1, 2) and side != 'top' and side != 'bottom': c = LEATHER
    elif kind == 'fore':
        if side in ('front', 'back', 'left', 'right') and 5 <= j <= 11:
            c = ROPE                                                                         # wound with rope
            if j % 2: k *= 0.74
        elif j > 11 and side not in ('top', 'bottom'): k *= 0.84
    elif kind == 'fist':
        c = KNUCKLE if (side in ('front', 'bottom')) or j > 4 else SKIN
        if side == 'front' and i % 3 == 2 or side == 'bottom' and i % 3 == 2: k *= 0.6                      # fingers
    elif kind == 'leg':
        c = CLOTH if j < 14 else LEATHER
        if j == 14: k *= 0.7
        if side in ('top', 'bottom'): c = CLOTH if side == 'top' else LEATHER
    elif kind == 'meat': c = (112, 30, 32) if 0 < j < h - 1 and 0 < i < w - 1 else (74, 22, 26)
    elif kind == 'bone': c = (214, 202, 172)
    elif kind == 'cloth':
        c = CLOTH
        if j in (0, 1) and side not in ('top', 'bottom'): c = LEATHER
    elif kind == 'head':
        c = PALE
        if side == 'front':
            if j == 3 and i in (1, 4): return PIT + (255,)
            if j == 2 and i in (1, 4): k *= 0.7
            if j == 4 and i in (2, 3): return tone(PIT, 1.6)
            if j == 6: return PIT + (255,)
    elif kind == 'jaw':
        c = PALE
        if side == 'top': c = GUM
        if side == 'front' and j == 0: c = (206, 196, 160) if i % 2 == 0 else GUM
    elif kind == 'dskin': c = DEAD
    elif kind == 'dhead':
        c = DEAD
        if side == 'front':
            if j in (2,) and i in (1, 4): return PIT + (255,)
            if j == 4 and 1 < i < 4: return PIT + (255,)
        if side == 'top' or (side == 'back' and j < 4) or (side in ('left', 'right') and j < 2): c = (58, 50, 42)
    elif kind == 'dleg': c = (70, 74, 82) if j < 8 else DEAD
    elif kind == 'rag':
        c = RAG
        if side == 'front' and 3 <= i <= 4 and j < 4: c = DEAD
        if j == h - 1 and side not in ('top', 'bottom') and i % 3 == 0: c = DEAD
    elif kind == 'iron': c = IRON; k *= 1.0 if j % 3 else 0.7
    elif kind == 'wood':
        c = WOOD
        if side in ('front', 'back', 'top', 'bottom') and i in (3, 4, 24, 25, 45, 46): c = IRON
        elif j == 1: k *= 0.85
    return tone(c, k)

out = {}
for name, w, h, d, kind in sorted(BOXES, key=lambda b: -(b[2] + b[3])):
    u, v = place(2 * (w + d), h + d)
    out[name] = (u, v)
    for side, (x, y, W, H) in {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
                               'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}.items():
        for j in range(H):
            for i in range(W): px[x + i, y + j] = colour(kind, side, i, j, W, H)
        if kind == 'head' and side == 'front':
            for i in (1, 4): ey[x + i, y + 3] = (255, 246, 220, 255); px[x + i, y + 3] = (250, 244, 224, 255)
        if kind == 'dhead' and side == 'front':
            for i in (1, 4): ey[x + i, y + 2] = (120, 150, 70, 255)
img.save(R + 'textures/entity/stevedore.png'); eyes.save(R + 'textures/entity/stevedore_eyes.png')
json.dump({"parent": "minecraft:item/template_spawn_egg"}, open(R + 'models/item/stevedore_spawn_egg.json', 'w'), indent=1)
p = R + 'lang/en_us.json'
raw = open(p, encoding='utf-8').read()
d = json.loads(raw, object_pairs_hook=collections.OrderedDict)
d.update({"entity.nightblock.stevedore": "Stevedore", "item.nightblock.stevedore_spawn_egg": "Stevedore Spawn Egg"})
open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(d, indent=2 if '\n  "' in raw else 4, ensure_ascii=False) + '\n')
# the offsets go into the model by name, so that the two cannot part ways
import re
m = 'src/main/java/dev/nightblock/StevedoreModel.java'
s = open(m, encoding='utf-8').read()
s = re.sub(r'texOffs\(-?\d+, -?\d+\)/\*(\w+)\*/', lambda q: 'texOffs(%d, %d)/*%s*/' % (*out[q[1]], q[1]), s)
open(m, 'w', encoding='utf-8', newline='\n').write(s)
print(out)
