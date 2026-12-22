"""Makes the destination starter kit into src/main/resources/assets/nightblock/destinations/: the Tiled tileset (png +
tsx, from destmap.py) and every zone's maps (tools/destinations/<zone>.py, each with a MAPS list of functions that lay
out and save one map). The game copies them to config/nightblock/destinations/ when a world loads, where they can be
opened in Tiled (https://www.mapeditor.org) and changed.

One file per zone, so zones can be worked on side by side:
  tools/destinations/old_road.py, cemetery.py, sunken_garden.py, foundry.py

Run: python tools/make_destination_maps.py
"""
import importlib
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import destmap  # noqa: E402

if __name__ == "__main__":
    os.makedirs(destmap.OUT, exist_ok=True)
    destmap.tileset()
    here = os.path.join(os.path.dirname(os.path.abspath(__file__)), "destinations")
    sys.path.insert(0, here)
    for f in sorted(os.listdir(here)):
        if not f.endswith(".py") or f.startswith("_"):
            continue
        mod = importlib.import_module(f[:-3])
        for make in getattr(mod, "MAPS", []):
            make()
            print("made", f[:-3], make.__name__)
    print("wrote", os.path.abspath(destmap.OUT))
