// Nightblock: everything in the world. See world.vsh.glsl.
#include "/settings.glsl"
#include "/lib/shadow.glsl"
#include "/lib/fog.glsl"
#ifdef NB_TERRAIN
#include "/lib/lava.glsl"
#endif

/* DRAWBUFFERS:01 */
uniform sampler2D texture;
uniform sampler2D lightmap;
uniform float frameTimeCounter;
uniform float blindness;
uniform float sunAngle;
uniform float rainStrength;
uniform int heldItemId;     // FlashClient.FLASH_ID while our own flashlight is lit and ours to draw
#ifdef NB_ENTITY
uniform vec4 entityColor;   // a mob's red flash when hurt
#endif
#ifdef NB_MOB
uniform int currentRenderedItemId;   // 30002: a pickup lying on the ground (item.properties)
#endif
#if SHADOWS == 1
uniform sampler2D shadowtex1;      // compared by hand: Oculus 1.8 gave no hardware compare
#endif

in vec4 color;
in vec2 coord0;
in vec2 coord1;
in float light;
in float dist_xz;
in vec3 world;
flat in float nb_id;
in float nb_up;
in float nb_coil;
in vec3 nb_view;
in vec3 nb_viewN;
#if SHADOWS == 1
in vec3 shadowPos;
in float sunFacing;
#endif

float nb_hash(vec3 p)
{
    return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

#if SHADOWS == 1
// How much of the sun (or the moon) reaches here: 0 in shadow, 1 in the open. Eight soft taps, turned per pixel.
float nb_sunlight()
{
    if (sunFacing <= 0.0) return 0.0;
    vec3 p = nb_distort(shadowPos) * 0.5 + 0.5;
    if (any(lessThan(p, vec3(0.0))) || any(greaterThan(p, vec3(1.0)))) return 1.0;
    float a = nb_hash(floor(world * 16.0) + fract(frameTimeCounter)) * 6.2831853;
    mat2 r = mat2(cos(a), -sin(a), sin(a), cos(a));
    float radius = SHADOW_SOFT * 1.2 / float(shadowMapResolution);
    float sum = 0.0;
    for (int i = 0; i < 8; i++) {
        float t = (float(i) + 0.5) / 8.0;
        vec2 o = r * vec2(cos(t * 15.0), sin(t * 15.0)) * sqrt(t) * radius * 2.0;
        sum += step(p.z - 0.0005, texture2D(shadowtex1, p.xy + o).r);
    }
    return sum / 8.0;
}
#endif

//Our own flashlight (mod 0.189.0): a smooth cone from the eye straight ahead, a hot middle, a softer ring and a faint
//spill round it, fading over its reach. From the eye, so whatever the beam reaches is what we see: no shadows to work out.
vec3 nb_flashlight()
{
    if (heldItemId != 30001 || FLASHLIGHT <= 0.0) return vec3(0.0);
    vec3 v = nb_view - vec3(0.0, 0.08, 0.0);
    float d = length(v);
    vec3 dir = v / max(d, 1e-3);
    float c = -dir.z;                                            // cos of the angle off the beam's middle
    float beam = smoothstep(0.9781, 0.9945, c) * 0.55            // the hot middle, 12 degrees down to 6
               + smoothstep(0.9563, 0.9781, c) * 0.45            // the ring, out to 17
               + smoothstep(0.8660, 0.9563, c) * 0.12;           // the spill, out to 30
    float fade = pow(clamp(1.0 - d / 28.0, 0.0, 1.0), 1.4);      // GunLight.REACH
    float face = 1.0;
    if (dot(nb_viewN, nb_viewN) > 0.01) face = 0.35 + 0.65 * max(dot(normalize(nb_viewN), -dir), 0.0);
    return vec3(1.0, 0.93, 0.80) * beam * fade * face * 1.6 * FLASHLIGHT;
}

void main()
{
    vec4 albedo = texture2D(texture, coord0) * color;
#ifdef NB_ENTITY
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif
#if defined NB_TERRAIN || defined NB_ENTITY
    if (albedo.a < 0.1) discard;
#endif

    //A machine's glowing parts (GeckoLib's glow layer, see GlowLayer.java): Oculus draws them here with no lightmap bound,
    //so lighting them reads black. The mod hands them full light, sky and block; here that means their own light, as eyes.
#ifdef NB_ENTITY
    bool glows = coord1.x > 0.95 && coord1.y > 0.95;
#else
    bool glows = false;
#endif
    //Mod 0.190.0: a pickup glows from within, a little brighter than its own colours, with a halo (below).
    bool pickup = false;
#ifdef NB_MOB
    pickup = currentRenderedItemId == 30002;
    if (pickup) glows = true;
#endif

    //Lava (block id 2), and a prop's molten faces (id 3: the game's lava texture, at full brightness): crust drifting
    //over it, keeps its glow, shows through the haze, and lights the bloom buffer.
#ifdef NB_TERRAIN
    bool lava = nb_id > 1.5 && nb_id < 2.5;
    if (nb_id > 2.5 && nb_id < 3.5 && coord1.x > 0.94 && albedo.r > 0.55 && albedo.b < albedo.r * 0.45) lava = true;
    if (lava) {
        float heat;
        vec3 c = nb_lava(albedo.rgb, world, nb_up, frameTimeCounter, heat);
        c = mix(c, gl_Fog.color.rgb, nb_fog(gl_FogFragCoord) * 0.25);
        if (dist_xz > 0.975) discard;
        gl_FragData[0] = vec4(c * (1.0 - blindness), 1.0);
        gl_FragData[1] = vec4(c * heat * LAVA_GLOW, heat);
        return;
    }
#endif

#ifdef NB_EYES
    vec3 lit = albedo.rgb;                                  // eyes and glowing parts: their own light
#else
    vec2 lm = coord1;
  #if NB_QUALITY >= 2
    // firelight flickers a little, each few blocks on its own
    float f = nb_hash(floor(world * 0.25)) * 40.0;
    float flick = sin(frameTimeCounter * 7.3 + f) * 0.5 + sin(frameTimeCounter * 13.1 + f * 1.7) * 0.3;
    lm.x = clamp(lm.x * (1.0 + flick * 0.025 * TORCH_FLICKER), 0.0, 0.97);
  #endif
  #if SHADOWS == 1
    float sunH = sin(sunAngle * 6.2831853);
    float strength = mix(MOON_SHADOWS, 1.0, smoothstep(-0.02, 0.05, sunH)) * smoothstep(0.0, 0.08, abs(sunH)) * (1.0 - rainStrength * 0.8);
    float sun = nb_sunlight() * smoothstep(0.0, 0.15, sunFacing);
    // the sky's share of the light (the game's own lightmap, so Nightblock's nights stay as dark as they are), less of
    // it in shadow; torches and lamps are left as they are
    vec3 all = texture2D(lightmap, lm).rgb, fire = texture2D(lightmap, vec2(lm.x, 0.03)).rgb;
    vec3 lmc = fire + max(all - fire, 0.0) * mix(1.0, mix(SHADOW_DARKNESS, 1.15, sun), strength);
    vec3 lit = albedo.rgb * light * lmc;
  #else
    vec3 lit = albedo.rgb * light * texture2D(lightmap, lm).rgb;
  #endif
#endif

#ifndef NB_EYES
    lit += albedo.rgb * nb_flashlight();
#endif
    if (glows) lit = albedo.rgb * (pickup ? 1.35 : 1.0);

    float fog = nb_fog(gl_FogFragCoord);
#ifdef NB_EYES
    fog *= 0.6;                                              // a glow in the haze is seen from further off
#endif
    if (glows) fog *= 0.6;
    lit = mix(lit, gl_Fog.color.rgb, fog);
    if (dist_xz > 0.975) discard;

    gl_FragData[0] = vec4(lit * (1.0 - blindness), albedo.a);
    gl_FragData[1] = vec4(0.0);
#if NB_QUALITY >= 2
    //High: a machine's glowing parts light the glow buffer as lava does, for a halo round them (final.fsh). No heat
    //haze over them (alpha 0); shaders.properties turns blending off for this buffer here, so the glow layer's own
    //translucent blending cannot scale it away.
  #ifdef NB_MOB
    //A mob by a torch under the open sky also has full light: only a pickup's glow spills (blending off here too).
    if (pickup) gl_FragData[1] = vec4(lit * albedo.a * (1.0 - blindness) * BLOOM * 0.7, 0.0);
  #else
    if (glows) gl_FragData[1] = vec4(lit * albedo.a * (1.0 - blindness) * BLOOM * 3.0, 0.0);   // small, so stronger than lava
  #endif
#else
    //Lite: a pickup's halo too, a soft one; final.fsh's lava glow pass draws it.
    if (pickup) gl_FragData[1] = vec4(lit * albedo.a * (1.0 - blindness) * 0.5, 0.0);
#endif
}
