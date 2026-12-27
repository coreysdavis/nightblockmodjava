// Nightblock PSX: a fork of PSX Shader 0.0.6 by serbernus (MIT, see LICENSE.txt). The defaults below are Nightblock's.
#define PIXELATION 3 // Pixelation levels [1 2 3 4 5 6 7 8]
#define SCALELINES 3 // Scale line levels [1 2 3 4 5 6 7 8]
#define SCANLINE_STRENGTH 0.35 // How dark the scan lines are [0.0 0.15 0.25 0.35 0.5 0.75 1.0]
#define VSNAP 4 // Vertex wobble: lower wobbles more, 0 is off [0 1 2 3 4 6 8]
#define COLOR_LEVELS 24 // Colours per channel [8 12 16 24 32 64]
#define DITHER 1 // Ordered dithering between colours [0 1]
#define NIGHT_GRADE 1 // Colder, darker nights [0 1]
#define NIGHT_DARKEN 0.82 // How bright the night stays [0.6 0.7 0.75 0.82 0.9 1.0]
#define VOID_DEEPEN 0.7 // How bright the void stays below the horizon [0.5 0.6 0.7 0.8 1.0]
#define HAND_LIGHT 0.55 // The least light a held item (a gun) gets [0.0 0.3 0.45 0.55 0.7 0.85]
#define FOG_SOFT 1 // A softer edge where the haze starts [0 1]
#define ZONE_THEMES 1 // Each Nightblock zone its own look [0 1]
#define ZONE_STRENGTH 1.0 // How strong the zone looks are [0.5 0.75 1.0 1.25]
#define COIL_CLEAR 1 // Nightblock's Coil is drawn without fog, as in the game without shaders [0 1]
#define LAVA_GLOW 1.0 // How much lava's light spills into the air round it [0.0 0.5 1.0 1.5 2.0]
#define LAVA_HEAT 1.0 // How much the air shimmers over lava [0.0 0.5 1.0 1.5 2.0]

// Credits, shown on the options screen only.
#define CREDIT_PSX 0 // [0]
#define CREDIT_NB 0 // [0]

// Something drawn on the sky sphere Nightblock paints the Coil on (90 blocks out).
const float COIL_RADIUS = 90.0;
