vec3 style(vec2 p) {
    float ang = (uR[0] < .5 ? 0. : TAU / 8.) + uAngle, f = mix(2.5, 7., uR[1]) / uScale;
    vec2 q = rot(p, ang) * f + 50.;
    vec2 c = floor(q), l = q - c;
    vec3 h = hash3(ivec2(c), 12);
    if (h.x < .5) l.x = 1. - l.x;
    int kind = pick(uR[2], 3);
    ivec2 id = ivec2(c);
    vec3 bg = field(kind == 2 ? cellPos(rot((c + .5 - 50.) / f, -ang), id) : p);
    float d1 = length(l), d2 = length(1. - l);
    if (kind == 2) {
        // Quarter discs in palette colours.
        vec3 k = cellTint(bg, id);
        return d1 < 1. ? k : dark(k, .3 * uContrast);
    }
    vec3 ink = inkOn(bg, .13);
    if (kind == 0) {
        float w = mix(.06, .2, uR[3]);
        return min(abs(d1 - .5), abs(d2 - .5)) < w ? ink : bg;
    }
    float d = min(d1, d2), k = 3. + floor(uR[3] * 3.);
    return d < 1. && fract(d * k) < .5 ? ink : bg;
}
