float edge(int i, float v) { return float(i) + (hash3(ivec2(i, 31), 2).x - .5) * v; }
vec3 style(vec2 p) {
    float ang = (uR[0] < .3 ? floor(uR[1] * 4.) * TAU / 8. : uR[1] * TAU) + uAngle;
    vec2 q = rot(p, ang);
    float f = mix(4., 14., uR[2] * uR[2]) / uScale;
    float u = q.x * f;
    int shape = pick(uR[3], 5);
    if (shape == 0) u += mix(.6, 2., uR[4]) * abs(fract(q.y * f * .22 + uR[5]) * 2. - 1.) * 1.5;
    if (shape == 1) u += mix(.3, 1.1, uR[4]) * sin(q.y * f * .6 + uR[5] * TAU);
    float v = uR[6] < .3 ? 0. : .85;
    int i = int(floor(u));
    if (u < edge(i, v)) i--; else if (u >= edge(i + 1, v)) i++;
    float a = edge(i, v), b = edge(i + 1, v);
    vec2 c = rot(vec2((a + b) * .5 / f, 0.), -ang);
    vec3 col = uR[7] < .35 && !uSmooth ? uCol[((i % uN) + uN) % uN] : cellColor(c, ivec2(i, 0));
    if (uR[8] > .45) col = dark(col, .38 * uContrast * exp(-(u - a) / .16));
    return col;
}
