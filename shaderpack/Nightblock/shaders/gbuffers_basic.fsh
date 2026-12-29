#version 330 compatibility
#include "/settings.glsl"
#include "/lib/fog.glsl"
uniform float blindness;
uniform float viewWidth;
uniform float viewHeight;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
in vec4 color;
in float nb_coil;
void main()
{
    vec4 col = color;
    float fog = nb_fog(gl_FogFragCoord);
    //The Coil is drawn in the haze's own colours and the game draws it without fog: so does this.
    if (COIL_CLEAR == 1 && nb_coil > 0.5) fog = 0.;
    //Below the horizon final.fsh lets the void go deeper, but only where nothing is drawn. The Coil's own head, coming
    //up to bite, must fade into that same darker haze, or it stands pale against it.
    vec3 haze = gl_Fog.color.rgb;
    if (isEyeInWater == 0) {
        vec4 v = gbufferProjectionInverse * vec4(gl_FragCoord.xy / vec2(viewWidth, viewHeight) * 2. - 1., 1., 1.);
        vec3 dir = normalize((gbufferModelViewInverse * vec4(v.xyz / v.w, 0.)).xyz);
        haze *= mix(1.0, VOID_DEEPEN, smoothstep(-0.02, -0.45, dir.y));
    }
    col.rgb = mix(col.rgb, haze, fog);
    gl_FragData[0] = col * vec4(vec3(1. - blindness), 1);
}
