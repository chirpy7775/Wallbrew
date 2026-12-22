vec3 style(vec2 p) {
    vec2 q = rot(p, uAngle);
    int n = 4 + pick(uR[1], 4);
    float top = mix(-.45, .05, uR[2]) * ext().y;
    vec3 sky = mix(uCol[uN - 1], uCol[max(uN - 2, 0)], smoothstep(-.5 * ext().y, top + .4, q.y));
    sky.x = mix(sky.x, mix(.92, .3, uDark), .25);
    vec2 sun = vec2((uR[3] - .5) * ext().x, top - mix(.05, .35, uR[4]));
    float r = mix(.05, .16, uR[5]);
    vec3 col = sky;
    if (uR[6] > .4) col = mix(col, vec3(mix(.95, .55, uDark), col.yz * .4), length(q - sun) < r ? .85 : .25 * exp(-(length(q - sun) - r) / .15));
    for (int i = 0; i < n; i++) {
        float t = float(i) / float(n - 1);
        float x = q.x * mix(1.6, 3.2, uR[7]) / uScale + float(i) * 13.7 + uR[8] * 90.;
        float g = 0., a = 1.;
        for (int o = 0; o < 5; o++) { g += a * (.5 - abs(gnoise(vec2(x, float(i) * 3.1 + float(o) * 7.)))); x *= 2.05; a *= .45; }
        float y = top + (.5 * ext().y - top) * t * .8 - (g - .6) * mix(.5, .3, t) * uContrast;
        if (q.y > y) {
            vec3 k = mix(uCol[min(1, uN - 1)], uCol[0], t);
            k *= mix(1., .5, t);
            col = mix(sky, k, mix(.35, 1., t));
            col = mix(col, sky, .28 * (1. - t) * smoothstep(0., .5, q.y - y));
        }
    }
    return col;
}
