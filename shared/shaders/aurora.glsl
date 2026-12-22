vec3 style(vec2 p) {
    float a = (uR[0] - .5) * 1.4 + uAngle;
    vec2 q = rot(p, a);
    vec3 c = uCol[0];
    c *= mix(.5, .85, uR[1]);   // all three at once keeps the hue
    int n = 3 + pick(uR[2], 4);
    for (int i = 0; i < n; i++) {
        vec3 h = hash3(ivec2(i, 21), 4), g = hash3(ivec2(i, 22), 4);
        float x = q.x - (h.x - .5) * ext().x * 1.3 - .16 * sin(q.y * mix(1., 3., g.x) + TAU * g.y);
        float y = q.y - (h.y - .5) * ext().y;
        float w = mix(.10, .30, h.z) * uScale;
        float l = mix(.5, 1.1, g.z) * uScale;
        float k = exp(-x * x / (w * w) - y * y / (l * l));
        c = mix(c, uCol[(i + 1) % uN], clamp(k * .85 * uContrast, 0., 1.));
    }
    return c;
}
