vec3 style(vec2 p) {
    float f = mix(2.2, 8., uR[1] * uR[1]) / uScale;
    vec2 q = rot(p, uAngle) * f + 50.;
    ivec2 i = ivec2(floor(q)); vec2 fr = fract(q);
    float d1 = 9.; vec2 r1 = vec2(0.); ivec2 id = i;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        ivec2 o = ivec2(x, y);
        vec2 r = vec2(o) + mix(vec2(.5), hash3(i + o, 6).xy, mix(.6, 1., uR[2])) - fr;
        float d = dot(r, r);
        if (d < d1) { d1 = d; r1 = r; id = i + o; }
    }
    float e = 9.;
    for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
        ivec2 o = ivec2(x, y) + id - i;
        vec2 r = vec2(o) + mix(vec2(.5), hash3(i + o, 6).xy, mix(.6, 1., uR[2])) - fr;
        if (dot(r - r1, r - r1) > 1e-5) e = min(e, dot(.5 * (r1 + r), normalize(r - r1)));
    }
    int kind = pick(uR[3], 4);
    bool gap = kind == 1 && e < mix(.02, .05, uR[4]);
    vec3 col = field(gap ? p : cellPos(rot((q + r1 - 50.) / f, -uAngle), id));
    if (gap) return dark(col, .55);
    col = cellTint(col, id);
    if (kind == 2) col.x += (e - .2) * .28 * uContrast;
    if (kind == 3) col = dark(col, .35 * uContrast * exp(-e / .08));
    return col;
}
