"""Builds the Nightblock client mod pack (.mrpack, the Modrinth pack format; Prism Launcher and the Modrinth App import it).

usage: python make_pack.py <nightblock.jar> <version> <out.mrpack>

Other people's files (TaCZ, Oculus, Embeddium, Ashen, PSX Shader) are not copied into the pack: the pack lists their
official Modrinth download links, pinned to exact versions, and the launcher fetches them and checks their hashes.
Only Nightblock's own jar and a few settings files go inside it.
"""
import hashlib, io, json, sys, urllib.request, zipfile

UA = {"User-Agent": "nightblock-pack-builder/1.0"}

# (Modrinth version id, folder in the game directory, what it is, where it is needed)
PINNED = [
    ("quyywMZF", "mods", "TaCZ 1.1.6-hotfix (guns)", "required"),
    ("iQ1SwGc3", "mods", "Oculus 1.8.0 (loads shaders on Forge)", "client"),
    ("UTbfe5d1", "mods", "Embeddium 0.3.31 (needed by Oculus)", "client"),
    ("VE50eCZT", "resourcepacks", "Ashen 1.17.2 (dark medieval-fantasy textures)", "client"),
    ("z6WyqZok", "shaderpacks", "PSX Shader 0.0.6", "client"),
]

ASHEN = "Ashen_16x.zip"
PSX = "PSX_Shader.zip"

# Applied when the pack is installed as a new instance. Turns Ashen and the PSX shader on; players can change both
# in Options > Resource Packs and Options > Video Settings > Shader Packs.
OPTIONS = ('resourcePacks:["vanilla","mod_resources","file/%s"]\n' % ASHEN) + "incompatibleResourcePacks:[]\n"
OCULUS = "enableShaders=true\nshaderPack=%s\n" % PSX


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
        return r.read()


def main():
    jar, version, out = sys.argv[1:4]
    files = []
    for vid, folder, what, env in PINNED:
        v = json.loads(get("https://api.modrinth.com/v2/version/" + vid))
        f = next(x for x in v["files"] if x["primary"]) if any(x["primary"] for x in v["files"]) else v["files"][0]
        files.append({
            "path": folder + "/" + f["filename"],
            "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]},
            "env": {"client": "required", "server": "required" if env == "required" else "unsupported"},
            "downloads": [f["url"]],
            "fileSize": f["size"],
        })
        print("  %-48s %s" % (what, f["filename"]))
    for need in (ASHEN, PSX):
        assert any(x["path"].endswith("/" + need) for x in files), need

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": "Nightblock",
        "summary": "Nightblock with guns, dark fantasy textures and the PSX shader.",
        "files": files,
        "dependencies": {"minecraft": "1.20.1", "forge": "47.4.0"},
    }
    jarname = jar.replace("\\", "/").rsplit("/", 1)[-1]
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        z.write(jar, "overrides/mods/" + jarname)
        z.writestr("overrides/options.txt", OPTIONS)
        z.writestr("overrides/config/oculus.properties", OCULUS)
    print("wrote", out)


if __name__ == "__main__":
    main()
