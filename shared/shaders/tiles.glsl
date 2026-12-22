vec3 style(vec2 p) {
    float ang = (uR[0] < .6 ? floor(uR[0] * 6.) * TAU / 8. : uR[0] * TAU) + uAngle;
    float f = mix(2., 7., uR[1]) / uScale;
    vec2 q = rot(p, ang) * f + 50.;
    if (uR[2] < .25) q.x += .5 * mod(floor(q.y), 2.);
    vec2 c = floor(q); float s = 1.;
    int deep = uR[3] < .35 ? 0 : 1 + pick(uR[4], 2);
    for (int i = 0; i < deep; i++) {
        if (hash3(ivec2(c * 16.), 40 + i).x < .5) break;
        s *= .5; c = floor(q / s) * s;
    }
    vec2 l = (q - c) / s - .5;
    vec2 m = c + .5 * s;
    if (uR[2] < .25) m.x -= .5 * mod(floor(q.y), 2.);
    ivec2 id = ivec2(c * 16.);
    int kind = pick(uR[5], 4);
    float r = mix(.05, 1., uR[6]) * .44;
    bool gap = kind == 1 && length(max(abs(l) - (.44 - r), 0.)) > r;
    vec3 col = field(gap ? p : cellPos(rot((m - 50.) / f, -ang), id));
    if (gap) return dark(col, .5);
    col = cellTint(col, id);
    if (kind == 2) col.x += (l.x + l.y) * .10 * uContrast;
    if (kind == 3) col.x += (abs(l.x) > abs(l.y) ? sign(l.x) : 2. * sign(l.y)) * .03 * uContrast;
    return col;
}
