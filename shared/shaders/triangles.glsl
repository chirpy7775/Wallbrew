float gJit;
vec2 vert(int i, int j) {
    vec2 h = hash3(ivec2(i, j), 5).xy - .5;
    return vec2(float(i) + ((j & 1) == 0 ? 0. : .5), float(j) * .866) + h * gJit;
}
float side(vec2 a, vec2 b, vec2 p) { vec2 e = b - a, d = p - a; return e.x * d.y - e.y * d.x; }
bool inside(vec2 a, vec2 b, vec2 c, vec2 p) {
    float x = side(a, b, p), y = side(b, c, p), z = side(c, a, p);
    return (x >= 0. && y >= 0. && z >= 0.) || (x <= 0. && y <= 0. && z <= 0.);
}
vec3 style(vec2 p) {
    gJit = uR[3] < .35 ? 0. : mix(.3, .75, uR[4]);
    float ang = uR[0] * TAU + uAngle, f = mix(2.6, 9., uR[1] * uR[1]) / uScale;
    vec2 q = rot(p, ang) * f + 50.;
    int j0 = int(floor(q.y / .866));
    int i0 = int(floor(q.x));
    vec2 a, b, c; ivec2 id = ivec2(0); bool hit = false;
    for (int dj = -1; dj <= 1 && !hit; dj++) for (int di = -2; di <= 1 && !hit; di++) {
        int i = i0 + di, j = j0 + dj;
        bool ev = (j & 1) == 0;
        a = vert(i, j); b = vert(i + 1, j); c = ev ? vert(i, j + 1) : vert(i + 1, j + 1);
        id = ivec2(i * 2, j); hit = inside(a, b, c, q);
        if (!hit) {
            a = vert(i, j + 1); b = vert(i + 1, j + 1); c = ev ? vert(i + 1, j) : vert(i, j);
            id = ivec2(i * 2 + 1, j); hit = inside(a, b, c, q);
        }
    }
    vec2 m = (a + b + c) / 3.;
    vec3 col = cellColor(rot((m - 50.) / f, -ang), id);
    if (uR[5] > .5) col.x += dot(q - m, vec2(cos(uR[6] * TAU), sin(uR[6] * TAU))) * .09 * uContrast;
    return col;
}
