#version 460 compatibility
#include "/settings.glsl"

// Nightblock: what the player holds. The original drew it like any other thing in the world, and a gun in the hand
// came out nearly black at night and in shade. Here it keeps at least HAND_LIGHT of full light, and gets no fog.
uniform sampler2D texture;
uniform sampler2D lightmap;
uniform float blindness;

in vec4 color;
in vec2 coord0;
in vec2 coord1;
in float light;

void main()
{
    vec4 albedo = texture2D(texture, coord0) * color;
    vec3 lm = max(texture2D(lightmap, coord1).rgb, vec3(HAND_LIGHT));
    albedo.rgb *= lm * light;
    gl_FragData[0] = albedo * vec4(vec3(1. - blindness), 1);
}
