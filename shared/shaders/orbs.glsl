// Dark spheres with a glowing edge around a bent sheet: at most one on each side of its line, never touching it.
vec3 orb(float side, vec3 a, vec3 shape) {
    // From the middle of the picture away from the line, leaning to the long side, where there is more room.
    vec2 u = rot(vec2(0., side), -sheetTurn()), e = .5 * ext(), far = e.y > e.x ? vec2(0., 1.) : vec2(1., 0.);
    u = rot(normalize(u + far * (dot(u, far) < 0. ? -1. : 1.) * mix(.2, 1., a.x)), (a.z - .5) * .5);
    vec2 c = u * min(e.x / max(abs(u.x), 1e-3), e.y / max(abs(u.y), 1e-3)) * mix(.97, 1.1, a.y);
    vec2 r = rot(c, sheetTurn());
    if ((r.y - sheetLine(r.x, shape).x) * side < 0.) return vec3(0.);
    float near = 9.;
    for (int k = -4; k <= 4; k++) {
        vec2 m = r - vec2(r.x + float(k) * .16, 0.);
        m.y -= sheetLine(r.x - m.x, shape).x;
        near = min(near, dot(m, m));
    }
    near = sqrt(near);
    return vec3(c, min(mix(.3, .62, a.y), near - mix(.11, .2, a.x)));
}
vec3 style(vec2 p) {
    vec2 q = p / uScale;
    float l, at, more, shadow = 1.; vec3 pure;
    bool hit = false;
    vec3 shape = sheetShape();
    for (int i = 0; i < 2 && !hit; i++) {
        // Often there is only one.
        if (uR[10] < .4 && (uR[11] < .5) == (i == 0)) continue;
        vec3 b = hash3(ivec2(i, 2), 17);
        vec3 o = orb(i == 0 ? -1. : 1., hash3(ivec2(i, 1), 17), shape);
        vec2 c = o.xy, m = q - c;
        float r = o.z, d = r - length(m);
        if (r < .13) continue;
        if (d < 0.) { shadow *= 1. - .55 * exp(d / .09); continue; }
        // The side that looks at the middle of the picture is lit.
        float face = dot(m, rot(normalize(-c), (b.x - .5) * 1.2)) / r, sun = smoothstep(-.3, 1., face);
        l = sun * (.45 * exp(-d / .11) + .3 * exp(-d / .35)) + .12 * smoothstep(.2, -1., face);
        at = b.y + .6 * dot(m, vec2(-c.y, c.x)) / r;
        more = .9 * sun * exp(-pow(d / mix(.01, .022, b.z), 1.6));
        pure = lightest();
        hit = true;
    }
    if (!hit) sheet(q, l, at, more, pure);
    vec3 col = glow(behind(), mix(ramp(clamp(at, 0., 1.)), richest(), .4), lightest(), l);
    return shadow * mix(col, pure, lit(more, 1.));
}
