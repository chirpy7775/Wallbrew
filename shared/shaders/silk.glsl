vec3 style(vec2 p) {
    vec2 q = rot(p, uR[0] * TAU + uAngle) * mix(1.6, 3.6, uR[1]) / uScale;
    float amp = mix(.45, 1., uR[2]);
    for (int i = 0; i < 5; i++) {
        float k = 1. + float(i) * .45;
        q += amp / k * vec2(sin(q.y * k + TAU * uR[3 + i]), cos(q.x * k * 1.1 + TAU * uR[4 + i]));
    }
    return ramp(.5 + .5 * sin(q.x + .5 * q.y));
}
