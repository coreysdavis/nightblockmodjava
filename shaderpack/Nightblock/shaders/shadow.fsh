#version 330 compatibility
uniform sampler2D texture;
in vec2 coord0;
in vec4 color;
void main()
{
    vec4 c = texture2D(texture, coord0) * color;
    if (c.a < 0.1) discard;                  // leaves, fences, bars: only their solid parts throw shadow
    gl_FragData[0] = c;
}
