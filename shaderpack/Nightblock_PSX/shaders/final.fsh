#version 460 compatibility
#include "/settings.glsl"

uniform sampler2D texture;
uniform sampler2D depthtex0;

uniform float viewWidth;
uniform float viewHeight;

//Nightblock: for the night grade and the void.
uniform float sunAngle;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform int isEyeInWater;
uniform float nightVision;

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

    vec4 outcolor = texture2D(texture, txcoord);

    //Nightblock: below the horizon the sky is the void: let it go deeper there.
    float depth = texture2D(depthtex0, txcoord).r;
    if (depth >= 1.0 && isEyeInWater == 0) {
        vec4 v = gbufferProjectionInverse * vec4(txcoord * 2. - 1., 1., 1.);
        vec3 dir = normalize((gbufferModelViewInverse * vec4(v.xyz / v.w, 0.)).xyz);
        outcolor.rgb *= mix(1.0, VOID_DEEPEN, smoothstep(-0.02, -0.45, dir.y));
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
