"""
The Disco Hen's dance music: "Pulsar" by celestialghost8, CC0 1.0, https://opengameart.org/content/pulsar-famitracker-2a03

  python tools/make_hen_music.py <Pulsar.wav>

Cuts the first six bars: at 180 beats a minute exactly the 8 seconds she dances (henSeconds). The cut is smoothed over 6 ms at
the start, so it can also be played round and round if she is set to dance longer. Mono, a little softer at the top.
"""
import sys

from wonder_synth import *  # noqa: F403

y, sr = sf.read(sys.argv[1], always_2d=True)
assert sr == SR
y = y.mean(1)
start = max(0, int(np.argmax(np.abs(y) > 0.02 * np.abs(y).max())) - 20)
n = ns(8.0)
y = low(y[start:], 7500)
loop = y[:n].copy()
k = ns(0.006)                                          # the seam: a few ms of what would have followed, fading out under the first note
loop[:k] = loop[:k] * np.linspace(0, 1, k) + y[n:n + k] * np.linspace(1, 0, k)
loop = limit(loop * db(-16 - loudness(loop)), -1.5)
out = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock", "sounds", "hen_dance.ogg")
sf.write(out, loop.astype(np.float32), SR, format="OGG", subtype="VORBIS")
z, _ = sf.read(out)
print("cut at %.0f ms, %.3f s, channels %d, peak %.1f, loud %.1f, begins %.1f ms, %d KB" % (1000 * start / SR, len(z) / SR, z.ndim, 20 * np.log10(np.abs(z).max()), loudness(z), onset(z), os.path.getsize(out) // 1024), spectrum(z))
print("step at the seam %.3f, usual step up to %.3f" % (abs(z[0] - z[-1]), np.quantile(np.abs(np.diff(z)), 0.999)))
