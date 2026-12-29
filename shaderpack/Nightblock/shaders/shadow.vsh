#version 330 compatibility
#include "/settings.glsl"
#include "/lib/shadow.glsl"
// Nightblock High: what casts a shadow.
out vec2 coord0;
out vec4 color;
void main()
{
    vec4 p = ftransform();
    gl_Position = vec4(nb_distort(p.xyz / p.w), 1.0);
    coord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    color = gl_Color;
}
