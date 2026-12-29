#version 330 compatibility
#include "/settings.glsl"
// Nightblock: lines, the sky's plain colours, and the sky sphere 90 blocks out that the mod paints the Coil on.
out vec4 color;
out float nb_coil;
void main()
{
    vec3 view = (gl_ModelViewMatrix * gl_Vertex).xyz;
    gl_Position = ftransform();
    gl_FogFragCoord = length(view);
    nb_coil = abs(length(view) - COIL_RADIUS) < 1.5 ? 1.0 : 0.0;
    color = gl_Color;
}
