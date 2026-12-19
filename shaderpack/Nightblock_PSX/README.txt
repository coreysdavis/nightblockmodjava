Nightblock PSX - the shader pack of the Nightblock mod pack.

A fork of PSX Shader 0.0.6 by serbernus (https://modrinth.com/shader/psx-shader), MIT License: see LICENSE.txt.
The original is Copyright (c) serbernus. Changed for Nightblock (all changes are marked "Nightblock" in the files):

- settings.glsl: new defaults (pixelation 1/3, finer vertex snapping, 24 colour levels with dithering, lighter scan
  lines) and the new options below;
- fog.glsl (new): the haze eased in at its near edge and full just before its far edge, used by every program;
- gbuffers_basic: the Coil (drawn by the mod on a sky sphere 90 blocks out) is kept out of the fog;
- gbuffers_hand (new): held items, a gun most of the time, get a floor of light, no wobble and no fog;
- final.fsh: colours counted in a gamma-like space with an ordered dither (dark scenes keep their steps), colder
  and darker nights, a deeper void below the horizon, even scan lines;
- terrain and water no longer cut colours to 16 levels each on their own (final.fsh does it once).
- gbuffers_textured keeps the vertex alpha, as vanilla does (the mod's ground mist fades by it).
