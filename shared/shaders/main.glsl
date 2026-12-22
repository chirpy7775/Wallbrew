vec3 toSrgb(vec3 c, float y) {
    vec3 l = vec3(c.x + .3963377774 * c.y + .2158037573 * c.z,
                  c.x - .1055613458 * c.y - .0638541728 * c.z,
                  c.x - .0894841775 * c.y - 1.2914855480 * c.z);
    l = l * l * l;
    vec3 r = vec3(4.0767416621 * l.x - 3.3077115913 * l.y + .2309699292 * l.z,
                 -1.2684380046 * l.x + 2.6097574011 * l.y - .3413193965 * l.z,
                 -.0041960863 * l.x - .7034186147 * l.y + 1.7076147010 * l.z);
    r = clamp(r, 0., 1.);
    float s = max(1. - y / .42, 0.);
    r *= 1. - uShade * .85 * s * s * (3. - 2. * s);
    return mix(12.92 * r, 1.055 * pow(max(r, 1e-6), vec3(1. / 2.4)) - .055, step(.0031308, r));
}

vec3 lab(ivec2 q) {
    return texelFetch(uLab, clamp(q, ivec2(0), textureSize(uLab, 0) - 1), 0).rgb;
}
float far(vec3 a, vec3 b) { a = abs(a - b); return max(a.x, max(a.y, a.z)); }

void main() {
    vec2 pix = uView.xy + vec2(gl_FragCoord.x, gl_FragCoord.y * uView.z + uView.w);
    vec2 f = pix - .5 * uRes;
    vec3 col = vec3(0.);
    int n = uPass == 3 ? uSamples : 1;
    if (uPass == 1) {
        // Supersample only where the scene has an edge: a few percent of the picture.
        ivec2 q = ivec2(floor(pix - uLabOrigin));
        col = lab(q);
        float e = max(max(far(col, lab(q + ivec2(1, 0))), far(col, lab(q - ivec2(1, 0)))),
                      max(far(col, lab(q + ivec2(0, 1))), far(col, lab(q - ivec2(0, 1)))));
        n = e > .01 ? uSamples : 0;
    }
    const vec2 off[8] = vec2[8](vec2(.125, .375), vec2(-.375, .125), vec2(.375, -.125), vec2(-.125, -.375),
                                vec2(-.25, .25), vec2(.25, .1875), vec2(-.1875, -.0625), vec2(.0625, -.25));
    // One call site for style(): drivers inline it, and compiling it is the slow part.
    if (n > 0) {
        col = vec3(0.);
        for (int i = 0; i < n; i++) col += style(rot(fold((n > 1 ? f + off[i] : f) / uUnit) - uShift, uCamera.x) / uCamera.y);
        col /= float(n);
    }
    if (uPass == 0) { outColor = vec4(col, 1.); return; }

    float y = pix.y / uRes.y;
    if (uDark > 0.) {
        // Relief drawn on top of very dark colours must not leave the visible range.
        col.x = max(col.x, 0.);
        col.yz *= min(1., .5 * col.x / max(length(col.yz), 1e-5));
    }
    vec3 c = toSrgb(col, y);
    ivec2 px = ivec2(floor(pix));
    vec3 a = hash3(px, 501), b = hash3(px, 502);
    c += (a.x + b.x - 1.) * uGrain * .16 * smoothstep(0., .08, max(c.r, max(c.g, c.b)));
    // Triangular dither of +-1 LSB removes 8-bit steps from everything drawn here.
    // Launchers blend their own 8-bit scrim over the top of the screen; its steps
    // cannot be removed from below, only masked, hence the stronger noise up there.
    // Pure black stays pure black.
    // Desktops have no such scrim.
    float amp = 1. + (uOld || uRes.y > uRes.x ? 1.5 * smoothstep(.16, .06, y) : 0.);
    if (max(c.r, max(c.g, c.b)) > .002) c += (a + b - 1.) * amp / 255.;
    outColor = vec4(clamp(c, 0., 1.), 1.);
}
