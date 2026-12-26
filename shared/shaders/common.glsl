precision highp float;
precision highp int;

// Coordinates: p is centred and y grows DOWN. The unit is the image width on portrait
// screens and the height on landscape ones; ext() is the picture size in these units.
// Colours are OKLab until main() encodes them, so mixes stay even and clean.
uniform vec2 uRes;         // whole picture, pixels
uniform float uUnit;       // pixels per unit
uniform vec4 uView;        // this tile: xy = origin, z = y direction, w = y start
uniform uint uSeed;
uniform vec3 uCol[6];
uniform float uStop[6];
uniform int uN;
uniform float uR[24];      // seed-derived randoms: 0-9 style, 10-23 colour field
uniform float uScale;      // user: 1 = as generated; only linear and recipes of the first versions,
uniform float uAngle;      // user: added rotation, radians; the others get both through uCamera
uniform float uContrast;   // user: 1 = as generated
uniform float uShade;
uniform float uGrain;
uniform float uDark;       // user: 1 = night version; the palette itself arrives already darkened
uniform bool uSmooth;      // user: pattern cells follow the colour field instead of scattering
uniform vec2 uFold;        // user: left mirrors right (linear only); x = softness of the middle, y = stretch, 0 = off
uniform vec2 uShift;       // user: how far the picture is moved, in units
uniform bool uOld;         // made by the first versions: has to look exactly as it did then
uniform vec2 uCamera;      // user: then x = turn in radians, y = zoom of the whole picture
uniform int uSamples;      // samples per pixel on edges
uniform int uPass;         // 0 = scene into uLab, 1 = antialias + encode, 2 = encode directly,
                           // 3 = same with every pixel supersampled (no float targets)
uniform highp sampler2D uLab;
uniform vec2 uLabOrigin;
out vec4 outColor;

const float TAU = 6.2831853;

uvec3 pcg3(uvec3 v) {
    v = v * 1664525u + 1013904223u;
    v.x += v.y * v.z; v.y += v.z * v.x; v.z += v.x * v.y;
    v ^= v >> 16u;
    v.x += v.y * v.z; v.y += v.z * v.x; v.z += v.x * v.y;
    return v;
}
vec3 hash3(ivec2 c, int k) {
    return vec3(pcg3(uvec3(ivec3(c, k)) + uvec3(uSeed, uSeed >> 7u, 0u))) / 4294967295.0;
}
int pick(float r, int n) { return min(int(r * float(n)), n - 1); }
vec2 rot(vec2 p, float a) { float c = cos(a), s = sin(a); return vec2(c * p.x + s * p.y, c * p.y - s * p.x); }
vec2 ext() { return uRes / uUnit; }
bool mirrored() { return uFold.y > 0.; }
vec2 fold(vec2 p) {
    if (mirrored()) p.x = sqrt(p.x * p.x + uFold.x * uFold.x) * uFold.y;
    return p;
}

float gnoise(vec2 p) {
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p);
    vec2 u = f * f * f * (f * (f * 6. - 15.) + 10.);
    float v[4];
    for (int k = 0; k < 4; k++) {
        ivec2 o = ivec2(k & 1, k >> 1);
        float a = hash3(i + o, 91).x * TAU;
        v[k] = dot(vec2(cos(a), sin(a)), f - vec2(o));
    }
    return mix(mix(v[0], v[1], u.x), mix(v[2], v[3], u.x), u.y);
}
float fbm(vec2 p, int oct) {
    float s = 0., a = 1.;
    for (int i = 0; i < oct; i++) { s += a * gnoise(p); p = rot(p, .6) * 2.03 + 17.3; a *= .42; }
    return s;
}

// Stretches -1..1 k times around the middle. Above 1 the ends give way instead of being cut off,
// so a gradient never turns into two flat areas with a stripe between them.
float squeeze(float x, float k) { return k > 1. ? k * x / sqrt(1. + (k * k - 1.) * x * x) : k * x; }
// Slope at a stop between two segments: one curve through all colours, never past any of them.
vec3 bend(vec3 a, vec3 b) { return mix(vec3(0.), 2. * a * b / (a + b + sign(a + b) * 1e-6 + 1e-9), step(1e-9, a * b)); }
vec3 slope(int i) { return (uCol[i] - uCol[i - 1]) / (uStop[i] - uStop[i - 1]); }
vec3 oldRamp(float t) {
    t = clamp((t - .5) * uContrast + .5, 0., 1.);
    vec3 c = uCol[0];
    for (int i = 1; i < uN; i++) {
        float x = clamp((t - uStop[i - 1]) / (uStop[i] - uStop[i - 1]), 0., 1.);
        c = mix(c, uCol[i], mix(x, x * x * (3. - 2. * x), .65));
    }
    return c;
}
vec3 curve(float t) {
    int i = 1;
    for (int k = 1; k < uN - 1; k++) if (t > uStop[k]) i = k + 1;
    float h = uStop[i] - uStop[i - 1], x = (t - uStop[i - 1]) / h, y = 1. - x;
    vec3 s = slope(i), a = .5 * s, b = a;
    if (i > 1) a = bend(slope(i - 1), s);
    if (i < uN - 1) b = bend(s, slope(i + 1));
    return mix(uCol[i - 1], uCol[i], x * x * (3. - 2. * x)) + h * x * y * (a * y - b * x);
}
vec3 ramp(float t) {
    if (uOld) return oldRamp(t);
    if (uN < 2) return uCol[0];
    t = clamp(.5 + .5 * squeeze(clamp(2. * t - 1., -1., 1.), uContrast), 0., 1.);
    // A short blur along the curve: without it the eye sees a crease where the speed changes at a stop.
    // It fades towards the ends, which keep their exact colours.
    float d = min(.24 / float(uN - 1), .5 * min(t, 1. - t));
    return (curve(t - 2. * d) + curve(t + 2. * d) + 4. * (curve(t - d) + curve(t + d)) + 6. * curve(t)) / 16.;
}

vec3 fLinear(vec2 p) {
    // Mirrored pictures run straight up or down, so neither side outweighs the other.
    float a = (mirrored() ? (uR[10] < .5 ? .25 : .75) : uR[10]) * TAU + uAngle;
    vec2 d = vec2(cos(a), sin(a));
    float e = dot(abs(d), ext());
    float v = dot(p, vec2(-d.y, d.x));
    float t = uOld ? dot(p, d) / (e * uScale) + .5 : .5 + .5 * squeeze(2. * dot(p, d) / e, 1. / uScale);
    t += max(uR[11] - .35, 0.) * .3 * sin(v * (1.5 + 3. * uR[12]) + TAU * uR[13]);
    return ramp(t);
}
vec3 fRadial(vec2 p) {
    vec2 c = (vec2(uR[10], uR[11]) - .5) * ext() * 1.15;
    vec2 q = rot(p - c, uR[13] * TAU + uAngle);
    q.x *= mix(.65, 1., uR[12]);
    float far = length(abs(c) + .5 * ext()) * mix(.7, 1., uR[14]) * uScale;
    float t = (sqrt(dot(q, q) + .012) - .11) / far;
    return ramp(pow(max(t, 0.), mix(.8, 1.25, uR[15])));
}
vec3 fConic(vec2 p) {
    vec2 c = (vec2(uR[10], uR[11]) - .5) * ext() * 1.35;
    vec2 q = p - c;
    float a = atan(q.y, q.x) + uAngle + TAU * uR[12];
    a += (uR[13] - .5) * 1.6 * length(q) / uScale;
    float k = uR[14] < .7 ? 1. : 2.;
    float t = .5 + .5 * cos(a * k);
    // Fade the singular centre point into the mid tone.
    return ramp(mix(.5, t, smoothstep(0., .8 * uScale, length(q))));
}
vec3 fMesh(vec2 p) {
    float f = 1.3 / uScale;
    p += .16 * vec2(gnoise(p * f + 3.1), gnoise(p * f + 41.7));
    int n = 5 + pick(uR[10], 4);
    vec3 s = vec3(0.); float w = 0.;
    float sharp = mix(1.3, 2.3, uR[11]) * mix(1., uContrast, .7);
    for (int i = 0; i < n; i++) {
        vec3 h = hash3(ivec2(i, 7), 3);
        // Stratified over the long side so blobs never pile up in one place.
        vec2 u = vec2(h.x, (float(i) + h.y) / float(n));
        if (ext().x > ext().y) u = u.yx;
        vec2 c = (u - .5) * ext() * 1.2;
        c = rot(c, uAngle);
        float g = pow(dot(p - c, p - c) + .05, -sharp) * mix(.6, 1.5, h.z);
        s += g * uCol[i % uN]; w += g;
    }
    return s / w;
}
vec3 fPlasma(vec2 p) {
    vec2 q = rot(p, uAngle) * mix(.45, 1.15, uR[10]) / uScale + uR[11] * 40.;
    vec2 w = vec2(fbm(q, 2), fbm(q + 5.2, 2));
    float t = fbm(q + mix(.6, 1.8, uR[12]) * w, 2);
    return ramp(.5 + .95 * t);
}

// Colour layer under every pattern; its kind is part of the variation.
vec3 field(vec2 p) {
    int k = pick(uR[20], 6);
    if (k == 0) return fRadial(p);
    if (k == 1) return fPlasma(p);
    if (k == 2) return fMesh(p);
    return fLinear(p);
}
// Colour of one pattern cell: follows the field, scatters around it or picks at random.
// Split in two so a style samples the (expensive to compile) field only once.
vec2 cellPos(vec2 c, ivec2 id) {
    return uSmooth || uR[21] < .45 || uR[21] >= .8 ? c : c + (hash3(id, 11).xy - .5) * .7;
}
vec3 cellTint(vec3 col, ivec2 id) {
    vec3 h = hash3(id, 11);
    if (uR[21] >= .8 && !uSmooth) col = mix(uCol[pick(h.x, uN)], col, .25);
    float d = (h.z - .5) * mix(.05, .15, uR[22]) * uContrast * (uSmooth ? .2 : 1.);
    // Near black a fixed step would be too much, so there it becomes a proportion.
    if (uDark > 0.) d *= mix(1., clamp(col.x * 3., .25, 1.), uDark);
    col.x += d;
    return col;
}
vec3 cellColor(vec2 c, ivec2 id) { return cellTint(field(cellPos(c, id)), id); }
// Lines drawn over the field: one direction for the whole picture, so no seams.
vec3 inkOn(vec3 bg, float k) {
    float l = 0.;
    for (int i = 0; i < uN; i++) l += uCol[i].x / float(uN);
    bg.x += (l > .6 ? -k : k) * uContrast * (1. - .45 * uDark);
    return bg;
}
vec3 dark(vec3 c, float k) { return c * (1. - clamp(k, 0., .9)); }

// ---- Lit surfaces: folds, dunes and orbs ----
vec3 lightest() { vec3 c = uCol[0]; for (int i = 1; i < uN; i++) if (uCol[i].x > c.x) c = uCol[i]; return c; }
vec3 darkest() { vec3 c = uCol[0]; for (int i = 1; i < uN; i++) if (uCol[i].x < c.x) c = uCol[i]; return c; }
vec3 richest() { vec3 c = uCol[0]; for (int i = 1; i < uN; i++) if (length(uCol[i].yz) > length(c.yz)) c = uCol[i]; return c; }
// The unlit side: the darkest colour, brought down to lightness l and a little calmer.
vec3 night(float l) { vec3 c = darkest(); return c * min(1., l / max(c.x, 1e-3)) * vec3(1., .75, .75); }
// A slow wave between 0 and 1.
float sway(float x, float f, float at) { return .5 + .5 * sin(x * f + at * TAU); }
// A long smooth line across the picture: its height at x and its slope there.
vec2 swell(float x, float f, float amp, vec3 h) {
    float a = x * f + TAU * h.x, g = f * mix(1.6, 2.4, h.z), b = x * g + TAU * h.y;
    return amp * vec2(sin(a) + .3 * sin(b), f * cos(a) + .3 * g * cos(b));
}
// The contrast slider for light and shade: bends 0..1 instead of cutting it off, so highlights never go flat.
float lit(float l, float more) { float c = max(uContrast, .15) * more; l = clamp(l, 0., 1.); return c * l / (1. + (c - 1.) * l); }
// Light on a dark surface: out of the shadow through the full colour into the lightest one.
vec3 glow(vec3 deep, vec3 hue, vec3 top, float l) {
    l = lit(l, 1. + 1.5 * uDark);
    return mix(mix(deep, hue, 1. - (1. - l) * (1. - l)), top, .8 * l * l * l);
}
float sheetTurn() { return (uR[8] - .5) * 2.4 + uAngle; }
vec3 sheetShape() { return hash3(ivec2(1, 1), 16); }
vec2 sheetLine(float x, vec3 shape) { return swell(x, 2.6, .2, shape); }
// A bent sheet with a glow behind it, seen at q: strength of the light, its place in the palette,
// and how much of a pure colour comes on top. The curve and orbs styles share it: the same picture
// without spheres and with them.
void sheet(vec2 q, out float l, out float at, out float more, out vec3 pure) {
    vec2 r = rot(q, sheetTurn()), s = sheetLine(r.x, sheetShape());
    float d = (r.y - s.x) / sqrt(1. + s.y * s.y);
    if (d < 0.) {
        // Behind the sheet: a wide glow and a bright spot that sits on its edge.
        vec2 g = (q - (vec2(uR[2], uR[3]) - .5) * ext() * .8) / vec2(.6, .5), k = vec2(r.x - (uR[4] - .5) * .9, d) / vec2(.26, .22);
        l = .55 * exp(-dot(g, g));
        at = uR[6];
        more = .9 * exp(-dot(k, k));
        pure = mix(richest(), lightest(), .15);
    } else {
        l = .5 * exp(-d / mix(.05, .22, sway(r.x, 2.2, uR[9]))) * mix(.25, 1., sway(r.x, 1.7, uR[3])) + .25 * exp(-d / .008) * sway(r.x, 2.9, uR[7]);
        at = sway(r.x, 1.5, uR[5]);
        more = 0.;
        pure = lightest();
    }
}
vec3 behind() { return night(uR[0] < .75 ? mix(.05, .16, uR[1]) : mix(.25, .42, uR[1])); }
