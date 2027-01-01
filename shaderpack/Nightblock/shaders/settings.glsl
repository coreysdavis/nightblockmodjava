// Nightblock Lite and Nightblock High (mod 0.180.0): Nightblock's own shader, without the old-console look.
// One source (shaderpack/Nightblock), two packs: tools/make_shaders.py writes NB_QUALITY and each pack's defaults.
#define NB_QUALITY 2 // 1 Lite, 2 High (set by tools/make_shaders.py) [1 2]

// The haze, the zones and the night: what the mod needs from any shader.
#define ZONE_THEMES 1 // Each Nightblock zone its own look [0 1]
#define ZONE_STRENGTH 1.0 // How strong the zone looks are [0.5 0.75 1.0 1.25]
#define NIGHT_GRADE 1 // Colder, darker nights [0 1]
#define NIGHT_DARKEN 0.85 // How bright the night stays [0.6 0.7 0.75 0.85 0.9 1.0]
#define VOID_DEEPEN 0.7 // How bright the void stays below the horizon [0.5 0.6 0.7 0.8 1.0]
#define FOG_SOFT 1 // A softer edge where the haze starts [0 1]
#define COIL_CLEAR 1 // Nightblock's Coil is drawn without fog, as in the game without shaders [0 1]
#define FLASHLIGHT 1.0 // How bright your own gun flashlight is [0.0 0.5 0.75 1.0 1.25 1.5 2.0]
#define HAND_LIGHT 0.5 // The least light a held item (a gun) gets [0.0 0.3 0.4 0.5 0.6 0.7 0.85]
#define LAVA_GLOW 1.0 // How much lava's light spills into the air round it [0.0 0.5 1.0 1.5 2.0]
#define LAVA_HEAT 1.0 // How much the air shimmers over lava [0.0 0.5 1.0 1.5 2.0]
#define VIGNETTE 0.35 // Darker corners [0.0 0.2 0.35 0.5 0.7]

// High only.
#define SHADOWS 1 // Shadows from the sun and the moon [0 1]
#define SHADOW_DARKNESS 0.45 // How much of the sky's light is left in a shadow [0.3 0.45 0.6 0.75]
#define SHADOW_SOFT 1.0 // How soft the edges of shadows are [0.5 1.0 1.5 2.0]
#define MOON_SHADOWS 0.5 // How strong the moon's shadows are, against the sun's [0.0 0.25 0.5 0.75 1.0]
#define BLOOM 1.0 // A glow round bright lights [0.0 0.5 1.0 1.5 2.0]
#define TORCH_FLICKER 1.0 // Firelight flickers a little [0.0 0.5 1.0 2.0]

// Credits, shown on the options screen only.
#define CREDIT_NB 0 // [0]

// Something drawn on the sky sphere Nightblock paints the Coil on (90 blocks out).
const float COIL_RADIUS = 90.0;

#if NB_QUALITY < 2
#undef SHADOWS
#define SHADOWS 0
#endif
