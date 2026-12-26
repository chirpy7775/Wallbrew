// Sheets of dark cloth, one over another; light slides along their edges.
vec3 style(vec2 p) {
    vec2 q = rot(p, (uR[0] - .5) * 1.1 + uAngle) / uScale;
    int n = 3 + pick(uR[1], 2), i = n;
    float h = ext().y * 1.1, amp = mix(.09, .2, uR[2]), f = mix(2., 3.6, uR[3]);
    // From the front sheet back to the one seen here; those in front throw a shadow on it.
    float d = q.y + h, shadow = 1.;
    for (; i > 0; i--) {
        vec2 s = swell(q.x, f, amp, hash3(ivec2(i, 1), 14));
        float y = h * ((float(i) - .15 + .4 * (hash3(ivec2(i, 2), 14).x - .5)) / float(n + 1) - .5) + s.x;
        float k = (q.y - y) / sqrt(1. + s.y * s.y);
        if (k >= 0.) { d = k; break; }
        shadow *= 1. - .5 * exp(k / .08);
    }
    vec3 a = hash3(ivec2(i, 1), 14), b = hash3(ivec2(i, 2), 14), c = hash3(ivec2(i, 3), 14), e = hash3(ivec2(i, 4), 14);
    // The band of light runs along the edge, now hidden behind it, now moving away from it.
    float at = mix(-.1, .26, sway(q.x, mix(1.2, 2.6, b.y), b.z)), w = mix(.05, .2, sway(q.x, mix(1., 2.4, c.x), c.y));
    float k = (d - at) / (d < at ? w : w * 1.7), along = sway(q.x, mix(1.4, 3., c.z), e.x);
    float band = exp(-k * k) * mix(.12, .95, along * along);
    float haze = .17 * exp(-pow((d - .12) / .3, 2.)) * sway(q.x, mix(1.2, 2.2, e.z), a.y);
    float rim = i == 0 ? 0. : exp(-d / .01) * mix(.1, .6, sway(q.x, mix(2., 4., e.y), e.z));
    float l = 1. - (1. - band) * (1. - haze) * (1. - rim);
    vec3 deep = night(uR[4] < .75 ? mix(.06, .17, uR[5]) : mix(.25, .45, uR[5]));
    vec3 hue = mix(ramp(sway(q.x + 1.5 * q.y, 1.3, a.y + b.x)), richest(), .5);
    return shadow * glow(deep, hue, lightest(), l * mix(.55, 1., l));
}
