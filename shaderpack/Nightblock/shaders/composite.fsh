#version 330 compatibility
#include "/settings.glsl"
// Nightblock High: what is bright enough to glow, for final.fsh's bloom.
/* DRAWBUFFERS:2 */
uniform sampler2D colortex0;
/*
const int colortex2Format = RGBA16F;
*/
in vec2 coord0;
void main()
{
    vec3 c = texture2D(colortex0, coord0).rgb;
    float l = max(c.r, max(c.g, c.b));
    gl_FragData[0] = vec4(c * smoothstep(0.55, 1.0, l), 1.0);
}
