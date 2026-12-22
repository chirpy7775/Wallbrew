vec3 style(vec2 p) {
    float ang = uR[0] * TAU + uAngle, f = mix(7., 20., uR[1]) / uScale;
    vec2 q = rot(p, ang) * f + 100.;
    bool hx = uR[2] < .5;
    float ry = hx ? .866 : 1.;
    vec3 bg = uCol[0]; bg = dark(bg, mix(.15, .6, uR[3]));
    float j0 = floor(q.y / ry);
    bool hit = false; vec2 at = p;
    for (float dj = -1.; dj <= 1.; dj++) {
        float j = j0 + dj, sh = hx ? .5 * mod(j, 2.) : 0.;
        float i = floor(q.x - sh);
        vec2 c = vec2(i + .5 + sh, (j + .5) * ry);
        vec2 m = rot((c - 100.) / f, -ang);
        float t;
        if (uR[4] < .4) t = .5 + .5 * dot(m, vec2(cos(uR[5] * TAU), sin(uR[5] * TAU))) * 1.4;
        else if (uR[4] < .7) t = 1.15 - length(m - (vec2(uR[5], uR[6] * 2.) - vec2(.5, 1.))) * .9;
        else t = .5 + 1.1 * gnoise(m * 2.2 + 9.);
        float r = mix(.04, .47, clamp((t - .5) * uContrast + .5, 0., 1.));
        if (length(q - c) < r) { hit = true; at = m; }
    }
    return hit ? field(at) + vec3(.05 * (1. - .5 * uDark), 0., 0.) : bg;
}
