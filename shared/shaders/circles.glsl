vec3 style(vec2 p) {
    vec2 c = (vec2(uR[0], uR[1]) - .5) * ext() * 1.2;
    if (uR[2] < .45) {
        // Concentric rings around an off-centre point.
        float f = mix(4., 11., uR[3]) / uScale;
        float d = length(p - c) * f;
        float i = floor(d);
        float far = length(abs(c) + .5 * ext()) * f;
        vec3 col = uSmooth || uR[4] < .5 ? ramp(i / far) : uCol[int(i) % uN];
        if (!uSmooth) col.x += (hash3(ivec2(int(i), 3), 9).x - .5) * .07 * uContrast;
        if (uR[5] > .4) col = dark(col, .32 * uContrast * exp(-(1. - fract(d)) / .18));
        return col;
    }
    // Large overlapping translucent discs.
    vec3 col = fLinear(p);
    int n = 5 + pick(uR[3], 8);
    for (int i = 0; i < n; i++) {
        vec3 h = hash3(ivec2(i, 13), 9), g = hash3(ivec2(i, 14), 9);
        vec2 m = rot((h.xy - .5) * ext() * 1.25, uAngle);
        float r = mix(.08, .55, h.z * h.z) * uScale;
        float d = length(p - m) - r;
        if (uR[4] < .5) col = dark(col, .25 * uContrast * smoothstep(.09, 0., d) * step(0., d));
        if (d < 0.) {
            vec3 k = uSmooth ? ramp(m.y / ext().y + .5) : uCol[pick(g.x, uN)]; k.x += (g.y - .5) * .12 * uContrast;
            col = mix(col, k, mix(.35, .95, g.z));
        }
    }
    return col;
}
