#version 330 compatibility
#include "/settings.glsl"
// Nightblock: the last pass. Heat over lava, lava's glow and (High) every bright light's, the void, each zone's look,
// colder nights, darker corners. No pixels made bigger and no colours taken away: that is Nightblock PSX's look.

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
//lava's light (gbuffers_terrain writes it), for its glow and the heat over it. Cleared every frame.
uniform sampler2D colortex1;
/*
const int colortex1Format = RGBA16F;
*/
const bool colortex1Clear = true;
const vec4 colortex1ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const bool colortex1MipmapEnabled = true;
#if NB_QUALITY >= 2
//what is bright enough to glow (composite.fsh)
uniform sampler2D colortex2;
const bool colortex2MipmapEnabled = true;
#endif

uniform float viewWidth;
uniform float viewHeight;
uniform float sunAngle;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform int isEyeInWater;
uniform float nightVision;
uniform float frameTimeCounter;

//how much the camera is in each zone, 0..1, eased (shaders.properties).
uniform float nbZoneRoad;
uniform float nbZoneCemetery;
uniform float nbZoneGarden;
uniform float nbZoneFoundry;
uniform float nbZoneCrypt;

in vec2 coord0;

void main()
{
    vec2 txcoord = coord0;

    //The Sunken Garden sways a little, as if seen through water; the Foundry shimmers with heat, more towards the
    //bottom of the screen.
    if (ZONE_THEMES == 1) {
        float t = frameTimeCounter;
        float sway = nbZoneGarden * 0.0016 * sin(txcoord.y * 9.0 + t * 0.9);
        float heat = nbZoneFoundry * 0.0011 * (1.2 - txcoord.y) * sin(txcoord.y * 70.0 - t * 4.0);
        txcoord.x += (sway + heat) * ZONE_STRENGTH;
    }

    //The air shimmers over lava: wherever there is lava a little below on the screen.
    if (LAVA_HEAT > 0.0) {
        float below = textureLod(colortex1, txcoord, 3.0).a * 0.5;
        for (int k = 1; k <= 4; k++) below = max(below, textureLod(colortex1, txcoord - vec2(0.0, 0.022 * float(k)), 3.0).a * (1.0 - 0.17 * float(k)));
        below = clamp(below * 1.6, 0.0, 1.0) * LAVA_HEAT;
        float t2 = frameTimeCounter;
        txcoord.x += below * 0.0045 * sin(txcoord.y * 120.0 - t2 * 7.0);
        txcoord.y += below * 0.002 * sin(txcoord.x * 95.0 + t2 * 5.0);
    }

    vec4 outcolor = texture2D(colortex0, txcoord);

    //Lava's light spills into the air round it, and (High) a machine's glowing parts.
    if (LAVA_GLOW > 0.0) {
        vec3 glow = textureLod(colortex1, txcoord, 2.0).rgb * 0.45 + textureLod(colortex1, txcoord, 4.0).rgb * 0.6
                  + textureLod(colortex1, txcoord, 6.0).rgb * 0.5;
        outcolor.rgb += glow * 0.4;
    }

#if NB_QUALITY >= 2
    //Every bright light glows: lamps, fire, eyes, lava.
    if (BLOOM > 0.0) {
        vec3 b = textureLod(colortex2, txcoord, 1.5).rgb * 0.3 + textureLod(colortex2, txcoord, 3.0).rgb * 0.45
               + textureLod(colortex2, txcoord, 4.5).rgb * 0.5 + textureLod(colortex2, txcoord, 6.0).rgb * 0.45;
        outcolor.rgb += b * 0.35 * BLOOM;
    }
#endif

    //Below the horizon the sky is the void: let it go deeper there.
    float depth = texture2D(depthtex0, txcoord).r;
    if (depth >= 1.0 && isEyeInWater == 0) {
        vec4 v = gbufferProjectionInverse * vec4(txcoord * 2. - 1., 1., 1.);
        vec3 dir = normalize((gbufferModelViewInverse * vec4(v.xyz / v.w, 0.)).xyz);
        outcolor.rgb *= mix(1.0, VOID_DEEPEN, smoothstep(-0.02, -0.45, dir.y));
    }

    //Each zone's look. The Old Road warm and a little faded, like an old photograph; the Cemetery grey,
    //cold and misty; the Sunken Garden green and deep; the Foundry amber, with darker shadows; the Crypt (mod 0.172.0)
    //cold blue-grey stone in deep shadow, and warm only where a candle's light falls.
    if (ZONE_THEMES == 1) {
        vec3 c = outcolor.rgb;
        float l = dot(c, vec3(0.299, 0.587, 0.114));
        vec3 road = mix(vec3(l), c, 0.92) * vec3(1.03, 1.0, 0.96) + 0.008;
        vec3 cem = mix(vec3(l), c, 0.45) * vec3(0.93, 0.98, 1.07);
        cem = cem * 0.92 + 0.035 * vec3(0.85, 0.9, 1.0);
        vec3 gar = mix(vec3(l), c, 1.06) * vec3(0.92, 1.04, 0.98);
        vec3 fou = mix(vec3(l), c, 1.0) * vec3(1.10, 0.99, 0.85);
        fou = mix(fou, fou * fou * 1.6, 0.25);
        vec3 cry = mix(vec3(l), c, 0.55) * vec3(0.90, 0.96, 1.06);
        cry = mix(cry * 0.82, cry + vec3(0.07, 0.035, 0.0), smoothstep(0.35, 0.8, l));
        float w = clamp(ZONE_STRENGTH, 0.0, 1.5);
        vec3 graded = c;
        graded = mix(graded, road, clamp(nbZoneRoad * w, 0., 1.));
        graded = mix(graded, cem, clamp(nbZoneCemetery * w, 0., 1.));
        graded = mix(graded, gar, clamp(nbZoneGarden * w, 0., 1.));
        graded = mix(graded, fou, clamp(nbZoneFoundry * w, 0., 1.));
        graded = mix(graded, cry, clamp(nbZoneCrypt * w, 0., 1.));
        outcolor.rgb = max(graded, 0.);
    }

    //Colder, darker nights. Lights (lanterns, fire, the eyes) keep their colour.
    if (NIGHT_GRADE == 1) {
        float sunHeight = sin(sunAngle * 6.2831853);
        float night = smoothstep(0.08, -0.12, sunHeight) * (1. - nightVision);
        float lum = dot(outcolor.rgb, vec3(0.299, 0.587, 0.114));
        float k = night * (1. - smoothstep(0.35, 0.8, lum));
        k *= 1.0 - clamp(textureLod(colortex1, txcoord, 1.0).a * 2.0, 0.0, 1.0);   // lava keeps its fire
        k *= 1.0 - clamp(dot(texture2D(colortex1, txcoord).rgb, vec3(2.0)), 0.0, 1.0);   // and a glowing pickup its colour (mod 0.190.0)
        vec3 cold = lum * vec3(0.80, 0.90, 1.18);
        outcolor.rgb = mix(outcolor.rgb, cold, 0.5 * k);
        outcolor.rgb *= mix(1.0, NIGHT_DARKEN, k);
    }

    //Darker corners.
    if (VIGNETTE > 0.0) {
        vec2 v = coord0 - 0.5;
        outcolor.rgb *= 1.0 - VIGNETTE * smoothstep(0.25, 0.85, dot(v, v) * 2.2);
    }

    //A faint dither, so the dark gradients of the haze do not band into rings.
    float n = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
    outcolor.rgb += n / 255.0;

    gl_FragData[0] = vec4(max(outcolor.rgb, 0.0), 1.0);
}
