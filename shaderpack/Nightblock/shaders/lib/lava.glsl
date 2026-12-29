// Nightblock: lava (0.144.0; this copy for Nightblock Lite and High, 0.180.0). A dark skin of crust that drifts slowly
// over it in plates, the seams between them glowing; kept orange rather than burnt to white, as a lava pool looks.
vec2 nb_hash2(vec2 p)
{
    p = vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)));
    return fract(sin(p) * 43758.5453);
}

// The nearest and second-nearest of a field of slowly wandering points: x, y; and which the nearest is, 0..1.
vec2 nb_cells(vec2 p, float t, out float which)
{
    vec2 i = floor(p), f = fract(p);
    float f1 = 8.0, f2 = 8.0;
    which = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(x, y);
            vec2 o = nb_hash2(i + g);
            o = 0.5 + 0.4 * sin(t * 0.3 + 6.2831 * o);
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < f1) { f2 = f1; f1 = d; which = nb_hash2(i + g + 17.0).x; }
            else if (d < f2) { f2 = d; }
        }
    }
    return sqrt(vec2(f1, f2));
}

// tex: the lava texture's colour; world: where, in blocks; up: 1 on a level surface, 0 on a falling one; glow: how
// hot it is, for the bloom (final.fsh).
vec3 nb_lava(vec3 tex, vec3 world, float up, float t, out float glow)
{
    vec3 w = floor(world * 16.0) / 16.0;
    vec2 p = w.xz * 0.8 + vec2(t * 0.035, t * 0.022) + vec2(0.0, w.y * 0.6 * (1.0 - up));
    float which;
    vec2 c = nb_cells(p, t, which);
    float edge = c.y - c.x;
    // each plate its own thickness: some cooled nearly black, some thin and still glowing through
    float thick = mix(0.35, 1.0, which) * (0.85 + 0.15 * sin(t * 0.21 + which * 40.0));
    float crust = smoothstep(0.07, 0.24, edge) * mix(0.3, 1.0, up) * thick;
    float crack = 1.0 - smoothstep(0.0, 0.06, edge);
    float pulse = 0.5 + 0.5 * sin(t * 1.3 + w.x * 0.7 + w.z * 0.5);
    vec3 hot = tex * vec3(1.08, 0.9, 0.75) + vec3(0.06, 0.015, 0.0) * pulse;
    vec3 col = mix(hot, tex * vec3(0.15, 0.065, 0.045), crust * 0.85);
    col += vec3(0.75, 0.32, 0.05) * crack * (0.35 + 0.3 * pulse);
    glow = (1.0 - crust * 0.8) * (0.75 + 0.25 * pulse) + crack * 0.5;
    return col;
}
