#version 460 compatibility
#include "/settings.glsl"

// Nightblock: what the player holds (a gun, most of the time). No vertex wobble on it, its own light.
out vec4 color;
out vec2 coord0;
out vec2 coord1;
out float light;

void main()
{
    gl_Position = ftransform();
    gl_FogFragCoord = length((gl_ModelViewMatrix * gl_Vertex).xyz);
    vec3 n = normalize(gl_NormalMatrix * gl_Normal);
    // Lit from above and a little in front, never left in black.
    light = 0.72 + 0.28 * max(dot(n, normalize(vec3(0.25, 0.85, 0.5))), 0.0);
    color = gl_Color;
    coord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    coord1 = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
}
