"""
The animated vending machines in Blender (0.182.0), the Bakehouse's way (tools/bakehouse/bakehouse_blend.py).

For each model in vending_spec.MODELS, builds tools/vending/<model>.blend from the spec (one Empty per bone at its
pivot, one box object per box with its "paint"), or, once it exists, leaves it alone so it can be hand-finished. Either
way it reads every box back out into build/vending/<model>.json, which make_vending.py turns into the game's files,
and renders previews.

Run (no other Blender needs to be open):
    "C:/Program Files/Blender Foundation/Blender 5.3/blender.exe" --background --factory-startup --python tools/vending/vending_blend.py -- <repo> [--rebuild] [--previews <dir>]

Blender space: X = model x, Y = model z, Z = model y; 16 model pixels to a metre.
"""
import json
import math
import os
import sys

import bpy
from mathutils import Euler, Vector

argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
REPO = argv[0] if argv else os.getcwd()
REBUILD = "--rebuild" in argv
PREVIEWS = argv[argv.index("--previews") + 1] if "--previews" in argv else None
sys.path.insert(0, os.path.join(REPO, "tools", "vending"))
import vending_spec as spec  # noqa: E402

MODEL = None
S = 1 / 16.0
COLOURS = {"bricks": (0.36, 0.17, 0.13), "brick_dark": (0.24, 0.11, 0.09), "stone": (0.38, 0.38, 0.38), "stone_light": (0.5, 0.49, 0.46),
           "iron": (0.22, 0.22, 0.25), "steel": (0.5, 0.52, 0.56), "brass": (0.66, 0.46, 0.18), "oak": (0.42, 0.3, 0.17),
           "wood": (0.55, 0.42, 0.26), "dark": (0.04, 0.03, 0.03), "soot": (0.08, 0.07, 0.07), "fire": (1.0, 0.6, 0.15),
           "ember": (1.0, 0.35, 0.08), "bread": (0.7, 0.45, 0.2), "log_end": (0.6, 0.48, 0.3),
           "enamel": (0.42, 0.07, 0.08), "enamel_dark": (0.28, 0.05, 0.06), "velvet": (0.12, 0.02, 0.03), "glass": (0.7, 0.8, 0.85),
           "shelf": (0.3, 0.2, 0.12), "tonic": (0.75, 0.08, 0.1), "heart": (1.0, 0.2, 0.25), "lamp": (1.0, 0.75, 0.3),
           "blood": (0.35, 0.02, 0.03), "panel": (0.4, 0.07, 0.08), "plate": (0.5, 0.52, 0.56)}


def to_b(x, y, z):
    return Vector((x * S, z * S, y * S))


def from_b(v):
    return (round(v.x / S, 4), round(v.z / S, 4), round(v.y / S, 4))


def material(paint):
    m = bpy.data.materials.get("nb_" + paint) or bpy.data.materials.new("nb_" + paint)
    m.diffuse_color = COLOURS.get(paint, (1, 0, 1)) + (1.0,)
    return m


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bones = {}
    for name, (parent, pivot) in MODEL["bones"].items():
        e = bpy.data.objects.new("bone_" + name, None)
        e.empty_display_size = 0.1
        e["bone"] = name
        bpy.context.scene.collection.objects.link(e)
        bones[name] = e
    for name, (parent, pivot) in MODEL["bones"].items():
        e = bones[name]
        e.location = to_b(*pivot)
        if parent:
            bpy.context.view_layer.update()          # the parent's own place first, or a bone two deep lands twice as far
            e.parent = bones[parent]
            e.matrix_parent_inverse = bones[parent].matrix_world.inverted()
    bpy.context.view_layer.update()
    for box in MODEL["boxes"]:
        bone, name, frm, size, paint = box[:5]
        rot = box[5] if len(box) > 5 else (0, 0, 0)
        pivot = box[6] if len(box) > 6 else tuple(frm[i] + size[i] / 2 for i in range(3))
        lo = to_b(*[frm[i] - pivot[i] for i in range(3)])
        hi = to_b(*[frm[i] + size[i] - pivot[i] for i in range(3)])
        a, b = Vector(map(min, lo, hi)), Vector(map(max, lo, hi))
        verts = [(x, y, z) for x in (a.x, b.x) for y in (a.y, b.y) for z in (a.z, b.z)]
        faces = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
        me = bpy.data.meshes.new(name)
        me.from_pydata(verts, [], faces)
        me.materials.append(material(paint))
        o = bpy.data.objects.new(name, me)
        o["paint"] = paint
        bpy.context.scene.collection.objects.link(o)
        o.parent = bones[bone]
        o.matrix_world = (__import__("mathutils").Matrix.Translation(to_b(*pivot)) @ Euler((math.radians(rot[0]), math.radians(rot[2]), math.radians(rot[1]))).to_matrix().to_4x4())
    bpy.ops.wm.save_as_mainfile(filepath=BLEND)


def export():
    bpy.context.view_layer.update()
    out = {"bones": [], "boxes": []}
    for e in bpy.data.objects:
        if e.type == "EMPTY" and "bone" in e:
            parent = e.parent["bone"] if e.parent is not None and "bone" in e.parent else None
            out["bones"].append({"name": e["bone"], "parent": parent, "pivot": from_b(e.matrix_world.translation)})
    for o in bpy.data.objects:
        if o.type != "MESH" or o.parent is None or "bone" not in o.parent:
            continue
        # Rotation and origin from the world matrix, so a box can be moved or turned by hand.
        mw = o.matrix_world
        loc, rq, sc = mw.decompose()
        e = rq.to_euler("XYZ")
        vs = [Vector((v.co.x * sc.x, v.co.y * sc.y, v.co.z * sc.z)) for v in o.data.vertices]
        a = Vector(map(min, *[(v.x, v.y, v.z) for v in vs])) if False else Vector((min(v.x for v in vs), min(v.y for v in vs), min(v.z for v in vs)))
        b = Vector((max(v.x for v in vs), max(v.y for v in vs), max(v.z for v in vs)))
        pivot = from_b(loc)
        lo, hi = from_b(a), from_b(b)
        frm = [round(pivot[i] + min(lo[i], hi[i]), 4) for i in range(3)]
        size = [round(abs(hi[i] - lo[i]), 4) for i in range(3)]
        rot = [round(math.degrees(e.x), 3), round(math.degrees(e.z), 3), round(math.degrees(e.y), 3)]
        out["boxes"].append({"bone": o.parent["bone"], "name": o.name, "from": frm, "size": size,
                             "paint": o.get("paint", "iron"), "rotation": rot, "pivot": list(pivot)})
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(out, f, indent=1)
    print(NAME + ": %d bones, %d boxes -> %s" % (len(out["bones"]), len(out["boxes"]), OUT))


def previews(folder):
    os.makedirs(folder, exist_ok=True)
    sc = bpy.context.scene
    sc.render.engine = "BLENDER_WORKBENCH"
    sc.display.shading.light = "STUDIO"
    sc.display.shading.color_type = "MATERIAL"
    sc.display.shading.show_shadows = True
    sc.render.resolution_x, sc.render.resolution_y = 900, 900
    sc.render.film_transparent = False
    world = bpy.data.worlds.new("w") if not sc.world else sc.world
    sc.world = world
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    sc.collection.objects.link(cam)
    sc.camera = cam
    target = Vector((0, 0, 1.0))
    for tag, (az, el, dist) in {"front": (-35, 22, 8.5 if NAME.endswith("oven") else 5), "back": (150, 25, 8.5 if NAME.endswith("oven") else 5), "top": (-20, 62, 7)}.items():
        a, e = math.radians(az), math.radians(el)
        cam.location = target + Vector((math.sin(a) * math.cos(e), -math.cos(a) * math.cos(e), math.sin(e))) * dist
        cam.rotation_euler = (target - cam.location).to_track_quat("-Z", "Y").to_euler()
        sc.render.filepath = os.path.join(folder, NAME + "_%s.png" % tag)
        bpy.ops.render.render(write_still=True)


for NAME, MODEL in spec.MODELS.items():
    BLEND = os.path.join(REPO, "tools", "vending", NAME + ".blend")
    OUT = os.path.join(REPO, "build", "vending", NAME + ".json")
    if REBUILD or not os.path.exists(BLEND):
        build()
    else:
        bpy.ops.wm.open_mainfile(filepath=BLEND)
    export()
    if PREVIEWS:
        previews(PREVIEWS)
