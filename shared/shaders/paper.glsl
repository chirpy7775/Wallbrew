vec3 style(vec2 p) {
    float f = mix(.7, 1.7, uR[0]) / uScale;
    vec2 q = rot(p, uAngle) * f + uR[1] * 70.;
    int n = 5 + pick(uR[2], 4);
    float a = uR[3] * TAU;
    vec2 sh = vec2(cos(a), sin(a)) * .022 * f;
    vec3 col = ramp(0.);
    float h = .5 + .85 * fbm(q, 2), hs = .5 + .85 * fbm(q - sh, 2);
    for (int i = 1; i < n; i++) {
        float t = float(i) / float(n);
        if (h > t) col = ramp(float(i) / float(n - 1));
        else col = dark(col, .42 * uContrast * smoothstep(t - .05, t + .03, hs));
    }
    return col;
}
