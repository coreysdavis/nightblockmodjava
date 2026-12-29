"""
Writes the two Nightblock shader packs (mod 0.180.0) from one source, shaderpack/Nightblock:

    build/shaderpacks/Nightblock_Lite   the game's own lighting plus everything the mod needs (no shadow pass, no bloom)
    build/shaderpacks/Nightblock_High   with shadows, bloom, flickering firelight

Run from the repository: python tools/make_shaders.py [--run]   (--run also copies both into run/shaderpacks for the
dev client). tools/make_pack.py zips them into the mod packs.
"""
import os, re, shutil, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SRC = os.path.join(ROOT, "shaderpack", "Nightblock")
OUT = os.path.join(ROOT, "build", "shaderpacks")

PACKS = {
    "Nightblock_Lite": {"name": "Nightblock Lite", "quality": 1, "defaults": {"VIGNETTE": "0.0"},
                        "drop": ("shadow.vsh", "shadow.fsh", "composite.vsh", "composite.fsh")},
    "Nightblock_High": {"name": "Nightblock High", "quality": 2, "defaults": {}, "drop": ()},
}


def build(folder, spec):
    dst = os.path.join(OUT, folder)
    if os.path.isdir(dst):
        shutil.rmtree(dst)
    shutil.copytree(SRC, dst)
    for f in spec["drop"]:
        os.remove(os.path.join(dst, "shaders", f))
    s = os.path.join(dst, "shaders", "settings.glsl")
    text = open(s, encoding="utf-8").read()
    text, n = re.subn(r"#define NB_QUALITY \d", "#define NB_QUALITY %d" % spec["quality"], text)
    assert n == 1
    for k, v in spec["defaults"].items():
        text, n = re.subn(r"(#define %s )\S+" % k, r"\g<1>" + v, text)
        assert n == 1, k
    open(s, "w", encoding="utf-8", newline="\n").write(text)
    for rel in ("README.txt", os.path.join("shaders", "shaders.properties"), os.path.join("shaders", "lang", "en_us.lang")):
        p = os.path.join(dst, rel)
        t = open(p, encoding="utf-8").read().replace("%PACK%", spec["name"])
        if spec["quality"] < 2 and rel.endswith("shaders.properties"):
            t = t.replace(" [HIGH]", "")
        open(p, "w", encoding="utf-8", newline="\n").write(t)
    return dst


def main():
    for folder, spec in PACKS.items():
        dst = build(folder, spec)
        print("wrote", os.path.relpath(dst, ROOT))
        if "--run" in sys.argv:
            run = os.path.join(ROOT, "run", "shaderpacks", folder)
            if os.path.isdir(run):
                shutil.rmtree(run)
            shutil.copytree(dst, run)


if __name__ == "__main__":
    main()
