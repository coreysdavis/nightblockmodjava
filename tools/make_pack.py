"""Builds the Nightblock client mod pack in two formats:
  <out>.mrpack             Modrinth format: Prism Launcher and the Modrinth App import it
  <out>-curseforge.zip     CurseForge format: the CurseForge app imports it (Create Custom Profile -> Import)

usage: python make_pack.py <nightblock.jar> <version> <out>      e.g. dist/nightblock-pack-0.26.0

Other people's mods and Ashen are not copied into either pack: the packs name them (Modrinth download links with
hashes, or CurseForge project and file ids) pinned to the tested versions, and the launcher fetches them itself.
Inside go only Nightblock's own things: its jar, a few settings files, the Nightblock Look resource pack
(resourcepack/Nightblock_Look, painted by resourcepack/make_look.py) and three shader packs: Nightblock Lite and
Nightblock High, Nightblock's own (shaderpack/Nightblock, written into two packs by tools/make_shaders.py, which this
runs), and Nightblock PSX (shaderpack/Nightblock_PSX, a fork of the MIT-licensed PSX Shader by serbernus, its
LICENSE.txt inside the zip). Ashen is switched on underneath Nightblock Look; Nightblock Lite is the shader switched
on (0.180.0; Nightblock PSX before). The original PSX Shader is still listed in the .mrpack and carried in the
CurseForge zip (with its notice), so players can pick it instead.
"""
import hashlib, io, json, os, subprocess, sys, urllib.request, zipfile

UA = {"User-Agent": "nightblock-pack-builder/1.0"}

# (Modrinth version id, CurseForge project id, CurseForge file id or None, folder, what it is, needed on the server)
# The CurseForge files are the same files byte for byte (same name and size) as the Modrinth ones.
PINNED = [
    ("quyywMZF", 1028108, 6654541, "mods", "TaCZ 1.1.6-hotfix (guns)", True),
    ("l8N3pwg6", 388172, 9842853, "mods", "GeckoLib 4.8.6 (animated models, MIT)", True),
    ("xe2EVE6q", 658587, 4587214, "mods", "PlayerAnimator 1.0.2-rc1 (player body animations, MIT)", True),
    ("iQ1SwGc3", 581495, 6020952, "mods", "Oculus 1.8.0 (loads shaders on Forge)", False),
    ("UTbfe5d1", 908741, 5681725, "mods", "Embeddium 0.3.31 (needed by Oculus)", False),
    ("VE50eCZT", 864112, 9240777, "resourcepacks", "Ashen 1.17.2 (dark medieval-fantasy textures)", False),
    ("z6WyqZok", None, None, "shaderpacks", "PSX Shader 0.0.6 by serbernus (MIT)", False),
    # 0.183.0: a search box on the Controls screen; only on each player's own game, so not needed on the server.
    ("LH6Bi6Am", 250398, 4646682, "mods", "Controlling 12.0.2 (search the key binds, MIT)", False),
    ("PM9yAW1G", 858542, 5284015, "mods", "Searchables 1.0.3 (needed by Controlling, MIT)", False),
]

ASHEN = "Ashen_16x.zip"
PSX = "PSX_Shader.zip"
LOOK = "Nightblock_Look.zip"
NB_PSX = "Nightblock_PSX.zip"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
LOOK_DIR = os.path.join(ROOT, "resourcepack", "Nightblock_Look")
NB_PSX_DIR = os.path.join(ROOT, "shaderpack", "Nightblock_PSX")
NB_LITE, NB_HIGH = "Nightblock_Lite.zip", "Nightblock_High.zip"
NB_BUILT = os.path.join(ROOT, "build", "shaderpacks")

# Applied when the pack is installed as a new instance. Turns on Ashen with Nightblock Look above it (the last in the
# list is on top) and the Nightblock Lite shader, and makes the loading screen dark; players can change all of it in
# Options > Resource Packs, Options > Video Settings > Shader Packs and Options > Accessibility.
OPTIONS = ('resourcePacks:["vanilla","mod_resources","file/%s","file/%s"]\n' % (ASHEN, LOOK)
           + "incompatibleResourcePacks:[]\n" + "darkMojangStudiosBackground:true\n"
           # Oculus binds R (reload shaders) and O (shader packs), which are TaCZ's reload and interact keys: holding R
           # to reload a gun reloaded the shaders over and over. The mod also frees them in game, for older installs.
           + "key_iris.keybind.reload:key.keyboard.unknown\n" + "key_iris.keybind.shaderPackSelection:key.keyboard.unknown\n"
           # TaCZ's interact (machines, the Mystery Box, chests with a gun in hand) on F, next to the movement keys;
           # vanilla's swap-to-off-hand moves from F to Y (B until 0.183.0, when B became the grenade key).
           + "key_key.tacz.interact.desc:key.keyboard.f\n" + "key_key.swapOffhand:key.keyboard.y\n"
           # Achievements (L) are not used in Nightblock; their key is left free for the flashlight and the rest.
           + "key_key.advancements:key.keyboard.unknown\n")
OCULUS = "enableShaders=true\nshaderPack=%s\n" % NB_LITE

PSX_NOTICE = """PSX Shader (PSX_Shader.zip) by serbernus, https://modrinth.com/shader/psx-shader
Included unchanged under the MIT License. Nightblock_PSX.zip next to it is a changed copy (a fork) of the same
shader, under the same license (its own LICENSE.txt is inside it):

Copyright (c) serbernus

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
documentation files (the "Software"), to deal in the Software without restriction, including without limitation the
rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit
persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the
Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
"""


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120) as r:
        return r.read()


def zip_folder(folder):
    """A folder as zip bytes, its files in a fixed order with a fixed date, so the same folder gives the same zip."""
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        for base, dirs, files in sorted(os.walk(folder)):
            dirs.sort()
            for f in sorted(files):
                path = os.path.join(base, f)
                info = zipfile.ZipInfo(os.path.relpath(path, folder).replace(os.sep, "/"), (2026, 1, 1, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                with open(path, "rb") as fh:
                    z.writestr(info, fh.read())
    return buf.getvalue()


def common(z, jar, look, nb_psx, ours):
    jarname = jar.replace("\\", "/").rsplit("/", 1)[-1]
    z.write(jar, "overrides/mods/" + jarname)
    z.writestr("overrides/options.txt", OPTIONS)
    z.writestr("overrides/config/oculus.properties", OCULUS)
    z.writestr("overrides/resourcepacks/" + LOOK, look)
    z.writestr("overrides/shaderpacks/" + NB_PSX, nb_psx)
    for name, data in ours.items():
        z.writestr("overrides/shaderpacks/" + name, data)


def main():
    jar, version, out = sys.argv[1:4]
    for need in (os.path.join(LOOK_DIR, "pack.mcmeta"), os.path.join(NB_PSX_DIR, "LICENSE.txt"), os.path.join(NB_PSX_DIR, "shaders", "final.fsh")):
        assert os.path.isfile(need), need
    look, nb_psx = zip_folder(LOOK_DIR), zip_folder(NB_PSX_DIR)
    subprocess.run([sys.executable, os.path.join(ROOT, "tools", "make_shaders.py")], check=True)
    ours = {NB_LITE: zip_folder(os.path.join(NB_BUILT, "Nightblock_Lite")), NB_HIGH: zip_folder(os.path.join(NB_BUILT, "Nightblock_High"))}
    for name, data in ours.items():
        print("  %-48s %s (%d KB)" % ("Nightblock's own shader", name, len(data) // 1024))
    print("  %-48s %s (%d KB)" % ("Nightblock Look (our resource pack)", LOOK, len(look) // 1024))
    print("  %-48s %s (%d KB)" % ("Nightblock PSX (our fork of the PSX Shader)", NB_PSX, len(nb_psx) // 1024))
    mr_files, cf_files, bundled = [], [], {}
    for vid, cf_project, cf_file, folder, what, server in PINNED:
        v = json.loads(get("https://api.modrinth.com/v2/version/" + vid))
        f = next((x for x in v["files"] if x["primary"]), v["files"][0])
        mr_files.append({
            "path": folder + "/" + f["filename"],
            "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]},
            "env": {"client": "required", "server": "required" if server else "unsupported"},
            "downloads": [f["url"]],
            "fileSize": f["size"],
        })
        if cf_project:
            cf_files.append({"projectID": cf_project, "fileID": cf_file, "required": True})
        else:
            data = get(f["url"])
            if hashlib.sha512(data).hexdigest() != f["hashes"]["sha512"]:
                sys.exit("hash mismatch: " + f["filename"])
            bundled[folder + "/" + f["filename"]] = data
        print("  %-48s %s" % (what, f["filename"]))
    for need in (ASHEN, PSX):
        assert any(x["path"].endswith("/" + need) for x in mr_files), need

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": "Nightblock",
        "summary": "Nightblock with guns, dark fantasy textures, Nightblock's own menus and its own shaders.",
        "files": mr_files,
        "dependencies": {"minecraft": "1.20.1", "forge": "47.4.0"},
    }
    with zipfile.ZipFile(out + ".mrpack", "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        common(z, jar, look, nb_psx, ours)
    print("wrote", out + ".mrpack")

    manifest = {
        "minecraft": {"version": "1.20.1", "modLoaders": [{"id": "forge-47.4.0", "primary": True}]},
        "manifestType": "minecraftModpack",
        "manifestVersion": 1,
        "name": "Nightblock",
        "version": version,
        "author": "Nightblock",
        "files": cf_files,
        "overrides": "overrides",
    }
    with zipfile.ZipFile(out + "-curseforge.zip", "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.json", json.dumps(manifest, indent=2))
        common(z, jar, look, nb_psx, ours)
        for path, data in bundled.items():
            z.writestr("overrides/" + path, data)
        z.writestr("overrides/shaderpacks/PSX_Shader-LICENSE.txt", PSX_NOTICE)
    print("wrote", out + "-curseforge.zip")


if __name__ == "__main__":
    main()
