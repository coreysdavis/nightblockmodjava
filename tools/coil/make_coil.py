"""
The Coil's head, built in Blender (0.51.0).

One head is used for everything: drawn small on the sky when it rises to stare, and enormous when it comes up from
under the clouds to eat an island. This script builds it in Blender (a new scene of its own, saved as
tools/coil/coil_head.blend), then reads the meshes back out of Blender and writes
src/main/resources/assets/nightblock/coil/head.bin, which Coil.java reads. Original design: a long narrow skull, a
grin of jagged white lips running from the snout tip back up under the eyes, needle teeth, small white-ringed eyes,
a lower jaw on a hinge, and thin dagger blades down the back of the neck.

Run (no other Blender needs to be open):
    "C:/Program Files/Blender Foundation/Blender 5.3/blender.exe" --background --factory-startup --python tools/coil/make_coil.py -- <repo> [--export-only | --rebuild] [--previews <dir>]
--export-only skips the build and exports whatever is in coil_head.blend (so it can be hand-edited in Blender first).
Vertex Paint on a mesh (its active Color Attribute) is exported too, and replaces the game's own shading where painted.
Since 0.94.0 coil_head.blend is hand-finished, so a build refuses to overwrite it unless --rebuild is given.

Model space (Blender): +X forward to the snout tip, +Z up, Y sideways; the head is 1.0 long, back of skull at x=0.
Exported (Java): x forward, y up, z sideways. Each object carries a custom property "part": 0 skull, 1 lower jaw,
2 neck (only drawn for the bite). Colour classes come from the material names (see COLOURS).
"""
import math
import os
import struct
import sys

import bmesh
import bpy
from mathutils import Matrix, Vector

COLOURS = ["body", "belly", "lip", "tooth", "maw", "eyering", "pupil", "spine"]
RGB = {"body": (0.12, 0.08, 0.075), "belly": (0.16, 0.115, 0.105), "lip": (0.95, 0.93, 0.88), "tooth": (0.9, 0.88, 0.8),
       "maw": (0.25, 0.04, 0.05), "eyering": (0.96, 0.95, 0.9), "pupil": (0.02, 0.015, 0.015), "spine": (0.17, 0.13, 0.12)}

# ---------------------------------------------------------------- shape curves (u: 0 back of skull, 1 snout tip)


def curve(ctrl, u):
    """Catmull-Rom through (u, value) control points."""
    if u <= ctrl[0][0]:
        return ctrl[0][1]
    if u >= ctrl[-1][0]:
        return ctrl[-1][1]
    for i in range(len(ctrl) - 1):
        if ctrl[i][0] <= u <= ctrl[i + 1][0]:
            break
    p0 = ctrl[max(0, i - 1)][1]
    p1, p2 = ctrl[i][1], ctrl[i + 1][1]
    p3 = ctrl[min(len(ctrl) - 1, i + 2)][1]
    t = (u - ctrl[i][0]) / (ctrl[i + 1][0] - ctrl[i][0])
    return 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3)


# half width of the skull
W = [(0.0, 0.06), (0.03, 0.13), (0.08, 0.175), (0.18, 0.2), (0.3, 0.195), (0.42, 0.16), (0.6, 0.112), (0.8, 0.07),
     (0.93, 0.04), (0.985, 0.014), (1.0, 0.002)]
# top of the skull (absolute z): a rounded crown, a dip behind the brow, a long falling snout
T = [(0.0, 0.08), (0.03, 0.16), (0.1, 0.215), (0.2, 0.24), (0.27, 0.235), (0.33, 0.215), (0.38, 0.19), (0.47, 0.15),
     (0.62, 0.105), (0.8, 0.065), (0.93, 0.035), (1.0, 0.006)]
# the mouth line: low at the snout, sweeping up at the back into a grin under the eyes
M = [(0.0, -0.07), (0.1, -0.06), (0.17, 0.0), (0.22, 0.045), (0.27, 0.04), (0.36, 0.012), (0.55, -0.008), (0.8, -0.016),
     (1.0, -0.01)]
# depth of the lower jaw below the mouth line
D = [(0.1, 0.03), (0.15, 0.11), (0.24, 0.13), (0.4, 0.095), (0.6, 0.072), (0.8, 0.05), (0.95, 0.025), (1.0, 0.01)]
GAPE_FROM = 0.2         # the mouth corner; behind it the jaw is shut in the cheek
HINGE = Vector((0.12, 0.0, -0.035))
N_SUPER = 2.6


def super_xy(phi, n=N_SUPER):
    c, s = math.cos(phi), math.sin(phi)
    return math.copysign(abs(c) ** (2 / n), c), math.copysign(abs(s) ** (2 / n), s)


def stations(n, a=0.0, b=1.0):
    """More stations at the two ends."""
    out = []
    for i in range(n + 1):
        t = i / n
        out.append(a + (b - a) * (0.5 - 0.5 * math.cos(math.pi * t)) * 0.6 + (b - a) * t * 0.4)
    return out


def skull_point(u, phi):
    """phi 0..pi over the top, from +y round to -y."""
    w, top, m = curve(W, u), curve(T, u), curve(M, u)
    cx, sy = super_xy(phi)
    return Vector((u, w * cx, m + (top - m) * sy))


def skull_normal(u, phi):
    e = 1e-3
    p = skull_point(u, phi)
    du = skull_point(min(1, u + e), phi) - skull_point(max(0, u - e), phi)
    dp = skull_point(u, phi + e) - skull_point(u, phi - e)
    n = dp.cross(du)
    if n.dot(p - Vector((u, 0, (curve(T, u) + curve(M, u)) / 2))) < 0:
        n = -n
    return n.normalized()


def jaw_point(u, phi):
    """phi pi..2pi under the jaw."""
    w, m, d = curve(W, u) * (0.93 if u > 0.25 else 0.93 * min(1, 0.6 + (u - 0.1) * 2.7)), curve(M, u) - 0.003, curve(D, u)
    cx, sy = super_xy(phi)
    return Vector((u, w * cx, m + d * sy))


# ---------------------------------------------------------------- building


class Builder:
    def __init__(self, name, part):
        self.bm = bmesh.new()
        self.name, self.part = name, part
        self.mats = {}

    def mat(self, colour):
        if colour not in self.mats:
            self.mats[colour] = len(self.mats)
        return self.mats[colour]

    def face(self, pts, colour):
        vs = [self.bm.verts.new(p) for p in pts]
        f = self.bm.faces.new(vs)
        f.material_index = self.mat(colour)
        return f

    def grid(self, rows, colour_of, closed=False):
        """rows: list of rings (lists of Vectors), skinned into quads; colour_of(i, j) per quad."""
        vrows = [[self.bm.verts.new(p) for p in r] for r in rows]
        for i in range(len(vrows) - 1):
            a, b = vrows[i], vrows[i + 1]
            n = len(a) if closed else len(a) - 1
            for j in range(n):
                j2 = (j + 1) % len(a)
                f = self.bm.faces.new([a[j], a[j2], b[j2], b[j]])
                f.material_index = self.mat(colour_of(i, j))
        return vrows

    def cap(self, ring, colour, centre=None):
        c = centre if centre is not None else sum((v.co for v in ring), Vector()) / len(ring)
        cv = self.bm.verts.new(c)
        for j in range(len(ring)):
            f = self.bm.faces.new([ring[j], ring[(j + 1) % len(ring)], cv])
            f.material_index = self.mat(colour)

    def finish(self, coll):
        bmesh.ops.remove_doubles(self.bm, verts=self.bm.verts, dist=1e-6)
        me = bpy.data.meshes.new(self.name)
        self.bm.to_mesh(me)
        self.bm.free()
        for colour, _ in sorted(self.mats.items(), key=lambda kv: kv[1]):
            me.materials.append(material(colour))
        ob = bpy.data.objects.new(self.name, me)
        ob["part"] = self.part
        coll.objects.link(ob)
        return ob


def material(colour):
    m = bpy.data.materials.get("coil_" + colour)
    if m is None:
        m = bpy.data.materials.new("coil_" + colour)
        m.diffuse_color = (*RGB[colour], 1.0)
    return m


def blade(b, root, direction, sideways, length, width, colour="spine", bend=None):
    """A thin dagger: a diamond cross-section with a ridge down the middle, a slight leaf belly, a long sharp point."""
    d = direction.normalized()
    s = (sideways - d * sideways.dot(d)).normalized()
    nrm = d.cross(s).normalized()
    rings = []
    steps = 7
    for i in range(steps):
        t = i / steps
        w = width * (1 - t) ** 0.8 * (1 + 0.18 * math.sin(math.pi * t))
        c = root + d * length * t + (bend if bend is not None else Vector()) * length * t * t
        th = w * 0.32
        rings.append([c + s * w, c + nrm * th, c - s * w, c - nrm * th])
    tip = root + d * length + (bend if bend is not None else Vector()) * length
    vr = b.grid(rings, lambda i, j: colour, closed=True)
    tv = b.bm.verts.new(tip)
    last = vr[-1]
    for j in range(4):
        f = b.bm.faces.new([last[j], last[(j + 1) % 4], tv])
        f.material_index = b.mat(colour)


BLADE_HALF_WIDTH = 0.075   # of its length, as the neck's daggers are drawn
BLADE_BEND = 0.12


def blade_outline(n=7):
    """The same blade, side on, as a flat outline 1 long (x along it, y across, bending back towards +y): for the
    fins painted along the arches on the sky."""
    up, down = [], []
    for i in range(n):
        t = i / n
        w = BLADE_HALF_WIDTH * (1 - t) ** 0.8 * (1 + 0.18 * math.sin(math.pi * t))
        bend = BLADE_BEND * t * t
        up.append((t, bend + w))
        down.append((t, bend - w))
    return down + [(1.0, BLADE_BEND)] + list(reversed(up))


def tooth(b, root, direction, length, width):
    d = direction.normalized()
    s = Vector((0, 1, 0)) if abs(d.y) < 0.9 else Vector((1, 0, 0))
    s = (s - d * s.dot(d)).normalized()
    nrm = d.cross(s)
    base = [root + s * width, root + nrm * width, root - s * width, root - nrm * width]
    tip = root + d * length
    for j in range(4):
        b.face([base[j], base[(j + 1) % 4], tip], "tooth")


def build(coll):
    # ---- the skull
    sk = Builder("coil_skull", 0)
    us = stations(64)
    nphi = 22
    rows = []
    for u in us:
        ring = [skull_point(u, math.pi * k / nphi) for k in range(nphi + 1)]
        # the palate, back from -y to +y, a little up inside the mouth
        w, m, top = curve(W, u), curve(M, u), curve(T, u)
        inset = min(0.04, (top - m) * 0.35)
        for y in (-0.75, -0.35, 0.0, 0.35, 0.75):
            ring.append(Vector((u, w * y, m + inset * (1 - y * y * 0.6))))
        rows.append(ring)

    def skull_colour(i, j):
        u = us[i]
        if j >= nphi:
            return "maw" if u > GAPE_FROM - 0.02 else "belly"
        return "body"
    vr = sk.grid(rows, skull_colour, closed=True)
    sk.cap(vr[0], "body", Vector((-0.012, 0, 0.0)))
    sk.cap(vr[-1], "body")

    # eyes: small, set forward on the brow so that they look ahead and down; a white ring and a black pupil
    eyes = []
    for side in (1, -1):
        u, phi = 0.305, math.pi * (0.5 - side * 0.27)
        p, n = skull_point(u, phi), skull_normal(u, phi)
        n = (n + Vector((0.55, 0, 0))).normalized()
        a = n.cross(Vector((0, 0, 1))).normalized()
        bvec = n.cross(a).normalized()
        c0 = p + n * 0.004
        ring = [c0 + (a * math.cos(k * math.tau / 14) + bvec * math.sin(k * math.tau / 14)) * 0.042 for k in range(14)]
        inner = [c0 + n * 0.006 + (a * math.cos(k * math.tau / 14) + bvec * math.sin(k * math.tau / 14)) * 0.021 for k in range(14)]
        for k in range(14):
            sk.face([ring[k], ring[(k + 1) % 14], inner[(k + 1) % 14], inner[k]], "eyering")
            sk.face([inner[k], inner[(k + 1) % 14], c0 + n * 0.009], "pupil")
        # a heavy dark brow over it
        bp = skull_point(u - 0.015, phi + side * -0.12)
        brow = [bp + a * 0.05 + n * 0.0, bp - a * 0.05, bp + n * 0.03 + bvec * 0.012]
        sk.face(brow, "body")
        eyes.append(c0 + n * 0.009)

    # the upper lip: a white band along the mouth edge on both sides, jagged edge up the cheek, jags down into the mouth
    for side in (1, -1):
        lip_row(sk, side, upper=True)
        # needle teeth down from the upper jaw, raked back, longest a little behind the tip
        u = GAPE_FROM + 0.035
        k = 0
        while u < 0.975:
            w, m = curve(W, u), curve(M, u)
            ln = 0.03 + 0.02 * math.sin(k * 2.3) ** 2 + (0.035 if 0.84 < u < 0.9 else 0)
            tooth(sk, Vector((u, side * w * 0.86, m + 0.004)), Vector((-0.25, -side * 0.12, -1)), ln, 0.0085)
            u += 0.027 + 0.004 * math.sin(k * 1.7)
            k += 1
    # a few short blades along the back of the crown, raked back like the neck's
    for i, (u, ln) in enumerate([(0.17, 0.12), (0.1, 0.18), (0.04, 0.24)]):
        root = skull_point(u, math.pi / 2) - Vector((0, 0, 0.01))
        blade(sk, root, Vector((-0.9, 0, 0.55)), Vector((0, 1, 0)), ln, 0.022, bend=Vector((-0.1, 0, -0.06)))
    skull = sk.finish(coll)

    # ---- the lower jaw
    jw = Builder("coil_jaw", 1)
    us = stations(56, 0.1, 1.0)
    rows = []
    for u in us:
        ring = [jaw_point(u, math.pi + math.pi * k / nphi) for k in range(nphi + 1)]   # under, from -y round to +y
        w, m = curve(W, u) * 0.93, curve(M, u) - 0.003
        for y in (0.7, 0.3, -0.3, -0.7):
            ring.append(Vector((u, w * y, m - 0.012)))
        rows.append(ring)
    vr = jw.grid(rows, lambda i, j: ("maw" if us[i] > GAPE_FROM - 0.02 else "belly") if j >= nphi else ("belly" if 6 < j < nphi - 6 else "body"), closed=True)
    jw.cap(vr[0], "body")
    jw.cap(vr[-1], "body")
    for side in (1, -1):
        lip_row(jw, side, upper=False)
        u = GAPE_FROM + 0.05
        k = 0
        while u < 0.965:
            w, m = curve(W, u) * 0.93, curve(M, u)
            ln = 0.026 + 0.018 * math.cos(k * 2.1) ** 2
            tooth(jw, Vector((u, side * w * 0.82, m - 0.006)), Vector((-0.2, -side * 0.1, 1)), ln, 0.0075)
            u += 0.029 + 0.004 * math.cos(k * 1.3)
            k += 1
    jaw = jw.finish(coll)
    jaw.location = HINGE
    jaw.data.transform(Matrix.Translation(-HINGE))

    # ---- the neck, out of the back of the skull and away; daggers in a fan down its back
    nk = Builder("coil_neck", 2)
    path = [Vector((0.12, 0, 0.0)), Vector((-0.25, 0, -0.04)), Vector((-0.9, 0, -0.12)), Vector((-2.4, 0, -0.2))]

    def neck_at(t):
        a, b, c, d = path
        it = 1 - t
        p = a * it ** 3 + b * 3 * it * it * t + c * 3 * it * t * t + d * t ** 3
        tan = (b - a) * 3 * it * it + (c - b) * 6 * it * t + (d - c) * 3 * t * t
        return p, tan.normalized()
    rings, frames = [], []
    nseg = 28
    for i in range(nseg + 1):
        t = i / nseg
        p, tan = neck_at(t)
        side = Vector((0, 1, 0))
        up = tan.cross(side).normalized()
        if up.z < 0:
            up = -up
        rw = 0.125 + 0.16 * t ** 0.8
        rh = 0.12 + 0.13 * t ** 0.8
        ring = [p + side * math.cos(k * math.tau / 20) * rw + up * math.sin(k * math.tau / 20) * rh for k in range(20)]
        rings.append(ring)
        frames.append((p, tan, up, rw, rh))
    vr = nk.grid(rings, lambda i, j: "belly" if 12 < j < 18 else "body", closed=True)
    nk.cap(vr[-1], "body")
    # the daggers: a tall middle row and a shorter row each side, leaning back the way the neck runs
    for i in range(2, nseg - 1):
        p, tan, up, rw, rh = frames[i]
        t = i / nseg
        grow = min(1.0, 0.45 + t * 1.6) * (1 - 0.25 * t)
        ln = (0.34 + 0.2 * math.sin(i * 2.1) ** 2) * grow
        root = p + up * rh * 0.88
        lean = (up * 0.55 - tan * 0.85).normalized()
        blade(nk, root, lean, Vector((0, 1, 0)), ln, 0.034 * (0.8 + grow * 0.4), bend=-tan * 0.12)
        if i % 2 == 0:
            for sd in (1, -1):
                k = 5 if sd > 0 else 15
                ang = (5 - 1.2) / 20 * math.tau
                rp = p + Vector((0, sd, 0)) * math.cos(ang) * rw * 0.95 + up * math.sin(ang) * rh * 0.95
                out = (up * 0.5 + Vector((0, sd * 0.45, 0)) - tan * 0.8).normalized()
                blade(nk, rp, out, tan.cross(out), ln * 0.6, 0.026, bend=-tan * 0.1)
    neck = nk.finish(coll)
    return skull, jaw, neck, eyes


def lip_row(b, side, upper):
    """White lips along one side of the mouth: a band, its outer edge in jags, and inward jags hanging into the gape."""
    sgn = 1 if upper else -1
    u = GAPE_FROM - 0.005
    k = 0
    pts = []
    while u <= 0.995:
        pts.append(u)
        u += 0.012
    pts.append(0.997)

    def edge(u, off):
        w = curve(W, u) * (1.0 if upper else 0.93)
        m = curve(M, u) - (0 if upper else 0.003)
        return Vector((u, side * (w + 0.0035), m + sgn * off))
    band = 0.012
    for i in range(len(pts) - 1):
        u0, u1 = pts[i], pts[i + 1]
        um = (u0 + u1) / 2
        fade = min(1.0, (1.0 - um) * 6 + 0.25)
        b.face([edge(u0, 0.0), edge(u1, 0.0), edge(u1, band * fade), edge(u0, band * fade)], "lip")
        # outward jags up the cheek on every other step, taller at the back
        if i % 2 == 0:
            h = (0.011 + 0.008 * math.sin(i * 2.7) ** 2) * (1.25 - um * 0.7)
            b.face([edge(u0, band * fade), edge(u1, band * fade), edge(um - 0.004, band * fade + h)], "lip")
        # and a jag curling in under the lip edge, the lips' own teeth
        w = curve(W, um) * (1.0 if upper else 0.93)
        m = curve(M, um)
        inner = Vector((um - 0.003, side * w * 0.9, m - sgn * 0.009))
        b.face([edge(u0, 0.0), edge(u1, 0.0), inner], "lip")


# ---------------------------------------------------------------- export


def export(path, coll):
    tris = []
    eyes, hinge = [], None
    for ob in coll.objects:
        if ob.type != "MESH" or "part" not in ob:
            if ob.name.startswith("coil_eye"):
                eyes.append(ob.matrix_world.translation.copy())
            continue
        part = int(ob["part"])
        me = ob.data
        mw = ob.matrix_world if part != 1 else Matrix.Translation(ob.matrix_world.translation)   # the jaw shut
        if part == 1:
            hinge = ob.matrix_world.translation.copy()
        me.calc_loop_triangles()
        paint = me.color_attributes.active_color
        blank = blank_colour(paint)
        for lt in me.loop_triangles:
            mname = me.materials[lt.material_index].name.replace("coil_", "")
            col = COLOURS.index(mname)
            vs = [mw @ me.vertices[i].co for i in lt.vertices]
            if part == 1:
                vs = [v - hinge for v in vs]      # the jaw is stored about its hinge
            tris.append((part, col, vs, painted(paint, lt, blank)))
    with open(path, "wb") as f:
        f.write(b"NBC2")
        f.write(struct.pack(">fff", hinge.x, hinge.z, hinge.y))
        f.write(struct.pack(">i", len(eyes)))
        for e in eyes:
            f.write(struct.pack(">fff", e.x, e.z, e.y))
        outline = blade_outline()
        f.write(struct.pack(">i", len(outline)))
        for x, y in outline:
            f.write(struct.pack(">ff", x, y))
        # Corners as shorts, 1/8192 of the head's length (plenty: the head is never more than a few hundred blocks).
        f.write(struct.pack(">i", len(tris)))
        q = lambda a: max(-32768, min(32767, round(a * 8192)))
        for part, col, vs, rgb in tris:
            # NBC2: a flag byte after the colour class - bit k set when corner k was painted, its colour following.
            flags = sum(1 << k for k in range(3) if rgb[k] is not None)
            f.write(struct.pack(">bbB", part, col, flags))
            for v in vs:
                f.write(struct.pack(">hhh", q(v.x), q(v.z), q(v.y)))
            for c in rgb:
                if c is not None:
                    f.write(bytes(c))
    return len(tris)


def srgb(attr, i):
    c = attr.data[i].color_srgb
    return tuple(max(0, min(255, round(c[j] * 255))) for j in range(3))


def blank_colour(attr):
    """The colour the Color Attribute was filled with when it was made - pure white or pure black, whichever covers more
    of it - which counts as not painted. None when neither is there."""
    if attr is None:
        return None
    counts = {(255, 255, 255): 0, (0, 0, 0): 0}
    for i in range(len(attr.data)):
        rgb = srgb(attr, i)
        if rgb in counts:
            counts[rgb] += 1
    best = max(counts, key=counts.get)
    return best if counts[best] else None


def painted(attr, lt, blank):
    """The triangle's three corners as painted in Vertex Paint (the mesh's active Color Attribute), each an sRGB triple
    0-255, or None where it was not painted (still the colour the attribute started as), so the game's own shading shows
    there."""
    if attr is None:
        return (None, None, None)
    out = []
    for k in range(3):
        rgb = srgb(attr, lt.loops[k] if attr.domain == "CORNER" else lt.vertices[k])
        out.append(None if rgb == blank else rgb)
    return tuple(out)


# ---------------------------------------------------------------- previews


def preview(coll, out_dir):
    scene = bpy.context.scene
    scene.render.engine = "BLENDER_WORKBENCH"
    scene.display.shading.light = "STUDIO"
    scene.display.shading.color_type = "MATERIAL"
    scene.display.shading.show_cavity = False
    scene.render.resolution_x, scene.render.resolution_y = 900, 700
    scene.world = scene.world or bpy.data.worlds.new("w")
    scene.display.shading.background_type = "VIEWPORT" if False else scene.display.shading.background_type
    cam_data = bpy.data.cameras.new("coil_cam")
    cam = bpy.data.objects.new("coil_cam", cam_data)
    coll.objects.link(cam)
    scene.camera = cam
    skull, jaw, neck = (bpy.data.objects[n] for n in ("coil_skull", "coil_jaw", "coil_neck"))
    root = bpy.data.objects.new("coil_root", None)
    coll.objects.link(root)
    for o in (skull, neck):
        o.parent = root
    jaw.parent = root
    shots = {
        # name: (head rotation euler XYZ degrees, jaw open degrees, camera location, look at, lens)
        "side": ((0, 0, 0), 22, (0.3, -3.2, 0.1), (-0.2, 0, 0.0), 40),
        "three_quarter": ((0, 0, 0), 30, (2.0, -1.6, 0.9), (0.3, 0, 0.0), 45),
        "stare": ((0, 55, 180), 14, (-2.6, 0, -1.4), (0, 0, -0.1), 55),
        "bite": ((0, -90, 0), 62, (2.6, -2.3, 0.5), (0, 0, 0.5), 32),
        "top": ((0, 0, 0), 0, (0.4, 0, 3.0), (0.4, 0, 0), 40),
    }
    for name, (rot, jaw_open, loc, at, lens) in shots.items():
        root.rotation_euler = [math.radians(a) for a in rot]
        jaw.rotation_euler = (0, math.radians(jaw_open), 0)
        cam.location = loc
        d = Vector(at) - Vector(loc)
        cam.rotation_euler = d.to_track_quat("-Z", "Y").to_euler()
        cam_data.lens = lens
        scene.render.filepath = os.path.join(out_dir, "coil_" + name + ".png")
        bpy.ops.render.render(write_still=True)
    root.rotation_euler = (0, 0, 0)
    jaw.rotation_euler = (0, 0, 0)
    for o in (skull, neck, jaw):
        o.parent = None
    jaw.location = HINGE
    bpy.data.objects.remove(root)
    bpy.data.objects.remove(cam)


def main():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    repo = argv[0] if argv else os.getcwd()
    blend = os.path.join(repo, "tools", "coil", "coil_head.blend")
    out = os.path.join(repo, "src", "main", "resources", "assets", "nightblock", "coil", "head.bin")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    if "--export-only" in argv:
        bpy.ops.wm.open_mainfile(filepath=blend)
        coll = bpy.data.collections["Coil"]
    else:
        if os.path.exists(blend) and "--rebuild" not in argv:
            # Since 0.94.0 coil_head.blend holds the hand-finished head; a rebuild would replace it with this script's.
            print("COIL: coil_head.blend is hand-edited - use --export-only, or --rebuild to replace it with the script's head")
            sys.exit(1)
        bpy.ops.wm.read_factory_settings(use_empty=True)
        coll = bpy.data.collections.new("Coil")
        bpy.context.scene.collection.children.link(coll)
        skull, jaw, neck, eyes = build(coll)
        for i, e in enumerate(eyes):
            em = bpy.data.objects.new("coil_eye_" + ("L" if i == 0 else "R"), None)
            em.location = e
            em.empty_display_size = 0.02
            coll.objects.link(em)
        if "--previews" in argv:
            preview(coll, argv[argv.index("--previews") + 1])
        bpy.ops.wm.save_as_mainfile(filepath=blend)
    n = export(out, coll)
    print("COIL: wrote", n, "triangles to", out)


if __name__ == "__main__":
    main()
