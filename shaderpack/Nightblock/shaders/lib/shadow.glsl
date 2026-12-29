// Nightblock High: the shadow map. Stretched so it is sharp near the player and coarse far off.
const int shadowMapResolution = 2048; // Shadow detail [1024 2048 3072 4096]
const float shadowDistance = 96.0; // How far shadows reach [48.0 64.0 96.0 128.0]
const float shadowDistanceRenderMul = 1.0;
const float sunPathRotation = -25.0;

vec3 nb_distort(vec3 p)
{
    float d = length(p.xy) * 0.88 + 0.12;
    return vec3(p.xy / d, p.z * 0.25);
}
