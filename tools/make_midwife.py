"""The Midwife (0.168.0): her skin (the plain 64x64 humanoid layout, right limbs mirrored to the left) and her sack."""
import json, random, collections
from PIL import Image
R = 'src/main/resources/assets/nightblock/'
rnd = random.Random(7)
img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
px = img.load()

def fill(x, y, w, h, f):
    for j in range(h):
        for i in range(w):
            c = f(i, j, w, h)
            if c: px[x + i, y + j] = c

def jitter(c, n=8):
    k = rnd.randint(-n, n)
    return tuple(max(0, min(255, v + k)) for v in c[:3]) + (255,)

DRESS = (38, 34, 36); DRESS2 = (28, 25, 27); APRON = (196, 188, 172); STAIN = (120, 96, 80); STAIN2 = (92, 70, 60)
SKIN = (176, 170, 164); VEIL = (214, 208, 200); VEIL2 = (170, 164, 156); EYE = (20, 16, 18); STRING = (150, 140, 124)

def box(u, v, w, h, d, faces):
    """faces: dict side -> f(i, j, W, H); sides top bottom right front left back."""
    rects = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
             'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
    for side, (x, y, W, H) in rects.items():
        f = faces.get(side, faces.get('all'))
        if f: fill(x, y, W, H, f)

dress = lambda i, j, w, h: jitter(DRESS if (i + j) % 5 else DRESS2, 5)
# head: pale grey skin under, a grey-white veil over (hat layer), two dark eye hollows and a thin mouth seen through it
box(0, 0, 8, 8, 8, {'all': lambda i, j, w, h: jitter(SKIN, 6),
                    'front': lambda i, j, w, h: EYE + (255,) if (j == 3 and i in (2, 5)) or (j == 6 and 3 <= i <= 4) else jitter(SKIN, 6)})
def veil(i, j, w, h):
    if (i * 7 + j * 3) % 5 == 0: return None          # gauze: holes
    return jitter(VEIL if (i + j) % 3 else VEIL2, 6)
def veil_front(i, j, w, h):
    if j >= 3 and j <= 3 and i in (2, 5): return EYE + (230,)
    if j < 2: return jitter(VEIL, 4)
    return veil(i, j, w, h)
box(32, 0, 8, 8, 8, {'all': veil, 'front': veil_front, 'bottom': lambda *a: None})
# body: the dark dress, an apron on the front tied at the back, stained
def apron(i, j, w, h):
    if 1 <= i <= w - 2 and j >= 2:
        c = APRON
        if rnd.random() < 0.10: c = STAIN
        if rnd.random() < 0.04: c = STAIN2
        return jitter(c, 6)
    if j == 2 or j == 3: return jitter(STRING, 4)
    return dress(i, j, w, h)
def back(i, j, w, h):
    if j in (2, 3): return jitter(STRING, 4)
    if j in (4, 5) and i in (3, 4): return jitter(STRING, 4)
    return dress(i, j, w, h)
box(16, 16, 8, 12, 4, {'all': dress, 'front': apron, 'back': back})
# arms: long dark sleeves, long pale hands
def arm(i, j, w, h):
    if j >= h - 3: return jitter(SKIN, 8)
    return dress(i, j, w, h)
box(40, 16, 4, 12, 4, {'all': arm, 'bottom': lambda *a: jitter(SKIN, 6)})
# legs: the skirt to the ground, the hem ragged
def skirt(i, j, w, h):
    if j == h - 1 and rnd.random() < 0.4: return None
    if j == h - 2 and rnd.random() < 0.2: return jitter(DRESS2, 4)
    return dress(i, j, w, h)
box(0, 16, 4, 12, 4, {'all': skirt, 'bottom': lambda *a: jitter(DRESS2, 4)})
img.save(R + 'textures/entity/midwife.png')

# the sack: a membrane, pale and greyish, with dark veins and a shape inside
s = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
sp = s.load()
for y in range(16):
    for x in range(16):
        c = (196, 176, 168)
        c = jitter(c, 10)
        sp[x, y] = c
for _ in range(5):
    x, y = rnd.randrange(16), rnd.randrange(16)
    for k in range(9):
        sp[x % 16, y % 16] = jitter((112, 62, 60), 8)
        x += rnd.choice((-1, 0, 1)); y += rnd.choice((0, 1))
for y in range(6, 11):
    for x in range(5, 11):
        if (x - 7.5) ** 2 / 9 + (y - 8.5) ** 2 / 5 < 1: sp[x, y] = jitter((96, 78, 76), 6)
s.save(R + 'textures/item/midwife_sack.png')

def cube(f, t):
    faces = {}
    for side in ['north', 'south', 'east', 'west', 'up', 'down']:
        faces[side] = {"uv": [2, 2, 14, 14], "texture": "#t"}
    return {"from": f, "to": t, "faces": faces}
model = {"parent": "minecraft:block/block", "textures": {"t": "nightblock:item/midwife_sack", "particle": "nightblock:item/midwife_sack"},
         "elements": [cube([3, 0, 3], [13, 8, 13]), cube([4, 8, 4], [12, 11, 12]), cube([2, 1, 4], [14, 6, 12]), cube([4, 1, 2], [12, 6, 14]),
                      cube([6, 11, 6], [10, 13, 10]), cube([7, 13, 7], [9, 15, 9])]}
json.dump(model, open(R + 'models/item/midwife_sack.json', 'w'), indent=1)
json.dump({"parent": "minecraft:item/template_spawn_egg"}, open(R + 'models/item/midwife_spawn_egg.json', 'w'), indent=1)
p = R + 'lang/en_us.json'
raw = open(p, encoding='utf-8').read()
d = json.loads(raw, object_pairs_hook=collections.OrderedDict)
d.update({"entity.nightblock.midwife": "Midwife", "entity.nightblock.midwife_sack": "Sack", "item.nightblock.midwife_spawn_egg": "Midwife Spawn Egg",
          "item.nightblock.midwife_sack": "Sack"})
open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(d, indent=2 if '\n  "' in raw else 4, ensure_ascii=False) + '\n')
big = img.resize((256, 256), Image.NEAREST); big.save('../midwife-skin-preview.png')
print('ok')
