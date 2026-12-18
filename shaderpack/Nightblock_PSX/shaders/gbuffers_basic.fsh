#version 460 compatibility
#include "/settings.glsl"

//0-1 amount of blindness.
uniform float blindness;
//0 = default, 1 = water, 2 = lava.
uniform int isEyeInWater;

//Fog mode
uniform int fogMode;
const int GL_LINEAR = 9729;
const int GL_EXP = 2048;
#include "/fog.glsl"

//Vertex color.
in vec4 color;
//Nightblock: drawn on the Coil's sky sphere.
in float nb_coil;

void main()
{
    vec4 col = color;

    //Calculate fog intensity in or out of water.
    float fog = (isEyeInWater>0) ? 1.-exp(-gl_FogFragCoord * gl_Fog.density) : nb_fog(gl_FogFragCoord);

    //Nightblock: the Coil is drawn in the haze's own colours and the game draws it without fog: so does this.
    if (COIL_CLEAR == 1 && nb_coil > 0.5) fog = 0.;

    //Apply the fog.
    col.rgb = mix(col.rgb, gl_Fog.color.rgb, fog);

    //Output the result.
    gl_FragData[0] = col * vec4(vec3(1.-blindness),1);
}
