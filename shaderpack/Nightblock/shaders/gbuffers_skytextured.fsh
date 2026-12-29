#version 330 compatibility
// The sun and the moon, as the game draws them.
uniform sampler2D texture;
uniform float blindness;
in vec4 color;
in vec2 coord0;
void main()
{
    gl_FragData[0] = texture2D(texture, coord0) * color * vec4(vec3(1. - blindness), 1);
}
