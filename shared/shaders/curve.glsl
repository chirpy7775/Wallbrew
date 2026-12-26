// A bent sheet with a glow behind it: the orbs style without its spheres.
vec3 style(vec2 p) {
    float l, at, more; vec3 pure;
    sheet(p / uScale, l, at, more, pure);
    return mix(glow(behind(), mix(ramp(at), richest(), .4), lightest(), l), pure, lit(more, 1.));
}
