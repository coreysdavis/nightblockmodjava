#version 330 compatibility
#include "/settings.glsl"
#include "/lib/fog.glsl"
uniform sampler2D texture;
uniform float blindness;
in vec4 color;
in vec2 coord0;
void main()
{
    vec4 col = texture2D(texture, coord0) * color;
    col.rgb = mix(col.rgb, gl_Fog.color.rgb, nb_fog(gl_FogFragCoord));
    gl_FragData[0] = col * vec4(vec3(1. - blindness), 1);
}
