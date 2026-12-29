// Nightblock: the haze. Linear fog as the game sets it (Nightblock's gloom moves start and end), eased in so the edge
// of the haze is soft, and full a little before the end so the edge of the loaded world never shows through it.
uniform int fogMode;
uniform int isEyeInWater;
const int GL_LINEAR = 9729;

float nb_fog(float dist)
{
    if (isEyeInWater >= 1) return 1. - clamp(exp(-dist * gl_Fog.density), 0., 1.);
    float f;
    if (fogMode == GL_LINEAR) {
        f = clamp((dist - gl_Fog.start) / max(0.001, (gl_Fog.end - gl_Fog.start) * 0.92), 0., 1.);
        if (FOG_SOFT == 1) f = f * f * (3. - 2. * f);
    } else {
        f = 1. - clamp(exp(-dist * gl_Fog.density), 0., 1.);
    }
    return f;
}
