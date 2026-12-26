// Soft colours cut by one wave. Along its line a third colour starts at full strength and melts away:
// in some places into what lies behind the wave, in others into the wave itself.
float melt(float t, float k) { t = clamp(t, 0., 1.); return mix(1. - t * t * (3. - 2. * t), pow(1. - t, 1.6), k); }
// Colours of one side: the place in the palette before the sine that wraps it.
float flow(vec2 q, float turn, int i) {
    vec2 r = rot(q, turn);
    return r.x * mix(.9, 1.9, uR[15 + i]) + .7 * sin(r.y * mix(1.4, 2.4, uR[17 + i]) + sin(r.x * 1.5 + TAU * uR[19 + i]) + TAU * uR[21 + i]);
}
vec3 style(vec2 p) {
    vec2 q = rot(p, (uR[0] - .5) * .9 + uAngle) / uScale;
    float f = mix(1.5, 2.6, uR[1]);
    vec2 s = swell(q.x, f, mix(.28, .48, uR[2]) / f, vec3(uR[10], uR[11], uR[12]));
    s.x += (uR[3] - .5) * .45 * ext().y;
    float d = (q.y - s.x) / sqrt(1. + s.y * s.y);
    // Where the side changes, the line opens a little and both of its edges are soft.
    float e = smoothstep(.1, .9, sway(q.x, mix(1.5, 2.4, uR[4]), uR[5])), open = .07 * e * (1. - e);
    float far = mix(.13, .25, sway(q.x, mix(1.2, 2., uR[6]), uR[7])), crisp = 1.2 / (uUnit * uCamera.y);
    float up = melt((-open - d) / (crisp + far * (1. - e) * (1. - e)), pow(1. - e, 8.)), down = melt((d - open) / (crisp + far * e * e), pow(e, 8.));
    float back = TAU * uR[13], front = (uR[14] - .5) * 1.4, base = TAU * uR[9];
    // The third colour is the opposite of what meets at the line.
    float line = .5 * (flow(vec2(q.x, s.x), back, 0) + flow(vec2(q.x, 0.), front, 1) + 2.6) + .5 * TAU;
    vec3 seen = vec3(1. - up, up + down - 1., 1. - down), at = base + vec3(flow(q, back, 0), line, flow(vec2(q.x, d), front, 1) + 2.6), col = vec3(0.);
    for (int i = 0; i < 3; i++) if (seen[i] > 0.) col += seen[i] * ramp(.5 + .5 * sin(at[i]));
    return col;
}
