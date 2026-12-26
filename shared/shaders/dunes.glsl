// Hills one behind another, lit from above: bright ridges, soft shade below them.
vec3 style(vec2 p) {
    vec2 q = rot(p, (uR[0] - .5) * .35 + uAngle) / uScale, size = ext();
    int n = 4 + pick(uR[1], 4), i = n - 1;
    // A narrow picture shows less of a hill, so there they are steeper.
    float narrow = size.y > size.x ? 1.45 : 1.;
    float top = mix(-.3, .02, uR[2]) * size.y, f = mix(1.6, 3.2, uR[3]) * narrow, relief = uR[5] * uR[5];
    float side = uR[4] < .5 ? -1. : 1., across = side * q.x / size.x;
    vec3 light = lightest();
    float t = 0., d = 0., slope = 0.;
    for (; i >= 0; i--) {
        t = (float(i) + .5) / float(n);
        vec3 a = hash3(ivec2(i, 1), 15);
        vec2 s = swell(q.x, f * mix(1.25, .8, t), mix(.05, .1, t) * mix(.7, 1.4, a.z) * mix(1., 1.5, relief), a);
        slope = s.y;
        d = (q.y - mix(top, .5 * size.y, pow(t, 1.15)) - (hash3(ivec2(i, 2), 15).x - .5) * .08 - s.x) / sqrt(1. + s.y * s.y);
        if (d >= 0.) break;
    }
    float far = 1., sun = 1., shade = 0.;
    vec3 b = hash3(ivec2(i, 2), 15), c = hash3(ivec2(i, 3), 15);
    if (i >= 0) {
        far = mix(.1, .32, mix(.5, sway(q.x, mix(1., 2.2, b.y), b.z), exp(-d))) * mix(.7, 1.2, t);
        // Slopes towards the light; far below the ridge it no longer matters where they were.
        sun = .5 + .5 * side * slope / (abs(slope) + .35) * exp(-d * d / .2);
        shade = 1. - exp(-pow(d / far, 1.4));
    }
    vec3 hue = ramp(i < 0 ? .5 + .5 * across + .25 * q.y / size.y : clamp(t + .28 * across + .35 * (shade - .5), 0., 1.));
    // The sky is brighter at the horizon.
    if (i < 0) return mix(hue, light, mix(.3, .75, smoothstep(-.6 * size.y, top, q.y)));
    vec3 high = mix(hue, light, (.45 * sun * (1. - .5 * t) + .1) * mix(1., 1.7, relief));
    vec3 low = mix(hue, night(mix(.3, .1, relief)), mix(.5 * t + .2, .96, min(relief * mix(.3, 1.2, t), 1.)));
    vec3 col = mix(high, low, lit(shade * mix(1.1, .55, sun), 1.));
    // A softer fold starts at the ridge and fades out below it.
    float e = d - .2 * sway(q.x, mix(1.5, 2.6, c.x), c.y);
    if (c.z > .4) col = mix(col, light, lit(.3 * smoothstep(-.004, .004, e) * exp(-max(e, 0.) / .07) * sway(q.x, 2., c.z * 7.), 1.));
    return mix(col, light, lit(.6 * exp(-d / .006) * mix(.3, 1., sun), 1.));
}
