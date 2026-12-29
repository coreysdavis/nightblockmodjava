#version 330 compatibility
// Distant Horizons' far terrain, if it is installed: flat colours fading into the haze.
uniform float far;
uniform mat4 gbufferModelViewInverse;
out vec4 color;
out float light;
out float dist_xz;
out vec2 coord0;
out vec2 coord1;
void main()
{
    gl_Position = ftransform();
    vec3 player = (gbufferModelViewInverse * (gl_ModelViewMatrix * gl_Vertex)).xyz;
    dist_xz = length(player.xz) / far;
    light = 1.0;
    color = gl_Color;
    coord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    coord1 = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
}
