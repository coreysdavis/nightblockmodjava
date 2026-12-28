#version 460 compatibility
#include "/settings.glsl"

uniform sampler2D texture;
uniform sampler2D depthtex0;

//Nightblock: lava's light (gbuffers_terrain writes it), for its bloom and the heat over it. Cleared every frame.
uniform sampler2D colortex1;
/*
const int colortex1Format = RGBA16F;
*/
const bool colortex1Clear = true;
const vec4 colortex1ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const bool colortex1MipmapEnabled = true;

uniform float viewWidth;
uniform float viewHeight;

//Nightblock: for the night grade and the void.
uniform float sunAngle;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform int isEyeInWater;
uniform float nightVision;
uniform float frameTimeCounter;

//Nightblock: how much the camera is in each zone, 0..1, eased (shaders.properties).
uniform float nbZoneRoad;
uniform float nbZoneCemetery;
uniform float nbZoneGarden;
uniform float nbZoneFoundry;
uniform float nbZoneCrypt;

varying vec4 color;
varying vec2 coord0;

// 4 x 4 ordered dither, -0.5..0.5
float bayer4(vec2 p)
{
    ivec2 i = ivec2(mod(p, 4.0));
    int m[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5);
    return (float(m[i.y * 4 + i.x]) + 0.5) / 16.0 - 0.5;
}

void main()
{
    vec2 txcoord = coord0;
    vec2 cell = gl_FragCoord.xy;
    if (PIXELATION != 1){
        txcoord = txcoord * vec2(viewWidth / PIXELATION, viewHeight / PIXELATION);
        txcoord = floor(txcoord);
        cell = txcoord;
        txcoord = (txcoord + 0.5) / vec2(viewWidth / PIXELATION, viewHeight / PIXELATION);
    }

    //Nightblock: the Sunken Garden sways a little, as if seen through water; the Foundry shimmers with heat, more
    //towards the bottom of the screen.
    if (ZONE_THEMES == 1) {
        float t = frameTimeCounter;
        float sway = nbZoneGarden * 0.0016 * sin(txcoord.y * 9.0 + t * 0.9);
        float heat = nbZoneFoundry * 0.0011 * (1.2 - txcoord.y) * sin(txcoord.y * 70.0 - t * 4.0);
        txcoord.x += (sway + heat) * ZONE_STRENGTH;
    }

    //Nightblock: the air shimmers over lava: wherever there is lava a little below on the screen.
    if (LAVA_HEAT > 0.0) {
        float below = textureLod(colortex1, txcoord, 3.0).a * 0.5;
        for (int k = 1; k <= 4; k++) below = max(below, textureLod(colortex1, txcoord - vec2(0.0, 0.022 * float(k)), 3.0).a * (1.0 - 0.17 * float(k)));
        below = clamp(below * 1.6, 0.0, 1.0) * LAVA_HEAT;
        float t2 = frameTimeCounter;
        txcoord.x += below * 0.0045 * sin(txcoord.y * 120.0 - t2 * 7.0);
        txcoord.y += below * 0.002 * sin(txcoord.x * 95.0 + t2 * 5.0);
    }

    vec4 outcolor = texture2D(texture, txcoord);

    //Nightblock: lava's light spills into the air round it.
    if (LAVA_GLOW > 0.0) {
        vec3 glow = textureLod(colortex1, txcoord, 2.0).rgb * 0.45 + textureLod(colortex1, txcoord, 4.0).rgb * 0.6
                  + textureLod(colortex1, txcoord, 6.0).rgb * 0.5;
        outcolor.rgb += glow * 0.4 * LAVA_GLOW;
    }

    //Nightblock: below the horizon the sky is the void: let it go deeper there.
    float depth = texture2D(depthtex0, txcoord).r;
    if (depth >= 1.0 && isEyeInWater == 0) {
        vec4 v = gbufferProjectionInverse * vec4(txcoord * 2. - 1., 1., 1.);
        vec3 dir = normalize((gbufferModelViewInverse * vec4(v.xyz / v.w, 0.)).xyz);
        outcolor.rgb *= mix(1.0, VOID_DEEPEN, smoothstep(-0.02, -0.45, dir.y));
    }

    //Nightblock: each zone's look. The Old Road warm and a little faded, like an old photograph; the Cemetery grey,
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

    //Nightblock: colder, darker nights. Lights (lanterns, fire, the eyes) keep their colour.
    if (NIGHT_GRADE == 1) {
        float sunHeight = sin(sunAngle * 6.2831853);
        float night = smoothstep(0.08, -0.12, sunHeight) * (1. - nightVision);
        float lum = dot(outcolor.rgb, vec3(0.299, 0.587, 0.114));
        float k = night * (1. - smoothstep(0.35, 0.8, lum));
        vec3 cold = lum * vec3(0.80, 0.90, 1.18);
        outcolor.rgb = mix(outcolor.rgb, cold, 0.5 * k);
        outcolor.rgb *= mix(1.0, NIGHT_DARKEN, k);
    }

    //Fewer colours, the way an old console has them. Counted in a gamma-like space so that the dark end, where a
    //night in Nightblock lives, keeps enough steps; with a fine ordered dither between them.
    vec3 g = sqrt(max(outcolor.rgb, 0.));
    float d = (DITHER == 1) ? bayer4(cell) : 0.;
    g = floor(g * float(COLOR_LEVELS) + 0.5 + d) / float(COLOR_LEVELS);
    outcolor.rgb = g * g;

    //Scan lines, lighter than the original's and even on average.
    if (SCALELINES != 1){
        float lines = fract((viewHeight / SCALELINES) * coord0.y);
        outcolor.rgb *= 1.0 + SCANLINE_STRENGTH * (lines - 0.5) * 0.6;
    }

    gl_FragData[0] = outcolor;
}
