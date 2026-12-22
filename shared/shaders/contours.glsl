vec3 style(vec2 p) {
    float f = mix(.9, 2.4, uR[0]) / uScale;
    vec2 q = rot(p, uAngle) * f + uR[1] * 70.;
    float k = mix(8., 20., uR[2]);
    float e = 1. / (uUnit * uCamera.y);
    float v = fbm(q, 3) * k;
    vec2 g = vec2(fbm(q + vec2(e * f, 0.), 3), fbm(q + vec2(0., e * f), 3)) * k - v;
    float d = abs(fract(v) - .5) / max(length(g), 1e-5) * e;   // distance to the line, in widths
    vec3 bg = field(p);
    float w = mix(.0012, .0035, uR[3]);
    if (int(floor(v)) % 5 == 0) w *= 1.8;
    vec3 ln = inkOn(bg, .2);
    return mix(ln, bg, smoothstep(w - .5 * e, w + .5 * e, d));
}
