vec3 style(vec2 p) {
    float ang = (uR[0] < .5 ? 0. : uR[0] * TAU) + uAngle, f = mix(3., 11., uR[1] * uR[1]) / uScale;
    vec2 q = rot(p, ang) * f + 50.;
    vec2 s = vec2(1., 1.7320508);
    vec4 hc = floor(vec4(q, q - vec2(.5, .8660254)) / s.xyxy) + .5;
    vec4 h = vec4(q - hc.xy * s, q - vec2(.5, .8660254) - hc.zw * s);
    bool k = dot(h.xy, h.xy) < dot(h.zw, h.zw);
    vec2 l = k ? h.xy : h.zw;
    ivec2 id = k ? ivec2(floor(hc.xy)) * 2 : ivec2(floor(hc.zw)) * 2 + 1;
    vec2 m = rot((q - l - 50.) / f, -ang);
    float d = max(dot(abs(l), s * .5), abs(l.x));
    int kind = pick(uR[2], 4);
    bool gap = kind == 1 && d > .465;
    vec3 col = field(gap ? p : cellPos(m, id));
    if (gap) return dark(col, .55);
    col = cellTint(col, id);
    if (kind == 2) {
        // Isometric cubes: three faces per cell.
        float a = atan(l.y, l.x) / TAU + 1. + 1. / 12.;
        col.x += (floor(mod(a * 3., 3.)) - 1.) * .085 * uContrast;
    }
    if (kind == 3) col.x += (.25 - d) * .16 * uContrast;
    return col;
}
