vec3 style(vec2 p) {
    vec2 q = rot(p, (uR[0] - .5) * 1.3 + uAngle);
    int n = 4 + pick(uR[1], 6);
    float h = ext().y * 1.25;
    vec3 col = ramp(0.);
    float amp = mix(.03, .13, uR[2]);
    for (int i = 1; i <= n; i++) {
        vec3 a = hash3(ivec2(i, 1), 8), b = hash3(ivec2(i, 2), 8);
        float x = q.x / uScale;
        float y = -.5 * h + h * (float(i) - .3 + (a.x - .5) * .5) / float(n + 1);
        y += amp * (sin(x * mix(2., 6., a.y) + TAU * a.z) + .5 * sin(x * mix(5., 10., b.x) + TAU * b.y));
        float d = q.y - y;
        vec3 k = ramp(float(i) / float(n));
        if (d > 0.) { col = k; if (uR[4] > .6) col.x += .05 * exp(-d / .05); }
        else if (uR[3] > .3) col = dark(col, .34 * uContrast * exp(d / .045));
    }
    return col;
}
