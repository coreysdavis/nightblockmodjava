// Nightblock: everything in the world (terrain, water, mobs, block entities, particles, the ground mist, eyes).
// Each program defines what it is first: NB_TERRAIN, NB_WATER, NB_ENTITY, NB_PARTICLE or NB_EYES.
#include "/settings.glsl"
#include "/lib/shadow.glsl"

in float mc_Entity;

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;
uniform float far;
#if SHADOWS == 1
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 shadowLightPosition;
#endif

out vec4 color;
out vec2 coord0;
out vec2 coord1;
out float light;       // the face's own shading: tops bright, sides less, bottoms least
out float dist_xz;     // across the ground, as a share of the render distance
out vec3 world;        // where, in blocks
flat out float nb_id;  // block.properties: 2 lava, 3 a prop's molten faces
out float nb_up;       // 1 on a level face
out float nb_coil;     // 1 on the sky sphere the Coil is painted on
out vec3 nb_view;      // from the eye, as the camera looks (-z ahead): for our own flashlight
out vec3 nb_viewN;     // the face's normal, the same way round
#if SHADOWS == 1
out vec3 shadowPos;    // in the shadow map, before it is stretched
out float sunFacing;   // how squarely the face meets the sun or the moon
#endif

void main()
{
    vec3 view = (gl_ModelViewMatrix * gl_Vertex).xyz;
    nb_view = view;
    nb_viewN = gl_NormalMatrix * gl_Normal;
    vec3 player = (gbufferModelViewInverse * vec4(view, 1.0)).xyz;
    gl_Position = gl_ProjectionMatrix * gbufferModelView * vec4(player, 1.0);
    gl_FogFragCoord = length(player);
    nb_coil = abs(length(view) - COIL_RADIUS) < 1.5 ? 1.0 : 0.0;
    dist_xz = length(player.xz) / far;
    world = player + cameraPosition;

    vec3 n = normalize(mat3(gbufferModelViewInverse) * (gl_NormalMatrix * gl_Normal) + vec3(0.0, 1e-5, 0.0));
    nb_id = mc_Entity;
    if (mc_Entity == 1.0) n = vec3(0.0, 1.0, 0.0);      // grass, flowers and the like: lit as the ground they stand on
    nb_up = clamp(n.y, 0.0, 1.0);
    light = min(n.x * n.x * 0.6 + n.y * n.y * 0.25 * (3.0 + n.y) + n.z * n.z * 0.8, 1.0);
#if defined NB_EYES || defined NB_PARTICLE
    if (dot(gl_Normal, gl_Normal) < 0.01) light = 1.0;      // particles and the like may have no face to shade
#endif
#ifdef NB_EYES
    light = 1.0;
#endif

#if SHADOWS == 1
    vec3 l = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    sunFacing = mc_Entity == 1.0 ? 0.6 : dot(n, l);
    // pushed a little off the face, more the more it slants from the light, so a face does not shadow itself
    float push = 0.03 + 0.12 * (1.0 - clamp(abs(sunFacing), 0.0, 1.0));
    vec4 sp = shadowProjection * (shadowModelView * vec4(player + n * push * (1.0 + length(player) * 0.02), 1.0));
    shadowPos = sp.xyz / sp.w;
#endif

    color = gl_Color;
    coord0 = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    coord1 = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
}
