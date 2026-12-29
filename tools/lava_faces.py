"""
Real lava on props (0.180.0). The Foundry's props painted their molten metal into their own textures, so it neither
moved like lava, glowed in the dark, nor took the shader's lava look. This points every face of their molten parts at
the game's own animated lava texture, lit at full brightness (Forge's per-face light), and with no shading. The shader
(shaderpack/Nightblock_PSX, block id 3) gives those faces its lava look and bloom.

Safe to run again: it only touches the parts named below. Run from the repository: python tools/lava_faces.py
"""
import json, os

MODELS = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "nightblock", "models", "block")

MOLTEN = {
    "spilled_crucible": ["melt", "tongue", "pool", "splash"],
    "mould_tray": ["hot_ingot"],
    "struck_anvil": ["blade"],
    "stokers_heap": ["blade"],
    "great_ladle": ["melt", "stream", "heap", "spill"],
    "ember_furnace": ["mouth"],
    "smokestack_stump_0_1_0": ["glow"],
}
LIT = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}


def size(el, face):
    """A face's width and height in model pixels, so the lava keeps its pixel size rather than stretching."""
    dx, dy, dz = (abs(el["to"][i] - el["from"][i]) for i in range(3))
    return {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}[face]


def main():
    for name, parts in MOLTEN.items():
        p = os.path.join(MODELS, name + ".json")
        with open(p, encoding="utf-8") as f:
            m = json.load(f)
        m["textures"]["lava"] = "minecraft:block/lava_still"
        hit = set()
        for el in m["elements"]:
            if el.get("name") not in parts:
                continue
            hit.add(el["name"])
            el["shade"] = False
            for face, fd in el["faces"].items():
                w, h = size(el, face)
                fd["texture"] = "#lava"
                fd["uv"] = [0, 0, round(min(16, max(1, w)), 3), round(min(16, max(1, h)), 3)]
                fd["forge_data"] = dict(LIT)
                fd.pop("tintindex", None)
        missing = set(parts) - hit
        assert not missing, (name, missing)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(m, f, indent=1)
            f.write("\n")
        print("molten:", name, sorted(hit))


if __name__ == "__main__":
    main()
