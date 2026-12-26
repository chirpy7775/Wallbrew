'use strict';
// Colours, palettes and recipes. Mirrors Recipe.kt and Oklab.kt of the Android app:
// the same recipe draws the same wallpaper on both.

const GRADIENTS = ['linear', 'radial', 'conic', 'mesh', 'plasma', 'silk', 'aurora'];
const PATTERNS = ['stripes', 'triangles', 'hexagons', 'tiles', 'mosaic', 'dots', 'circles', 'waves', 'peaks', 'contours', 'paper', 'arcs'];
/** Lit surfaces that look three-dimensional. */
const VOLUMES = ['folds', 'dunes', 'curve', 'orbs', 'veil'];
/** Codes hold a style's place in this list, so new ones go to the end. There is room for 31. */
const STYLES = ['solid', ...GRADIENTS, ...PATTERNS, ...VOLUMES];
const MAX_COLORS = 6;
const NEUTRAL = { scale: 1, angle: 0, contrast: 1, shade: 0, grain: 0, dark: 0, mirror: 0, smooth: 0, x: 0, y: 0, old: 0 };
// `old` marks recipes of the first versions, where colours, scale and rotation worked differently.
/** Patterns made of separate cells: only these can have their colours smoothed. */
const CELLS = ['stripes', 'triangles', 'hexagons', 'tiles', 'mosaic', 'circles', 'arcs'];
/** How the halves of a symmetric linear gradient meet: softness of the middle and horizontal stretch. */
const FOLD = [0.3, 0.35];

const DEFAULT_COLORS = ('1F2C3B 1B1F2A 20302B 2E2433 33261F 263238 F44336 E91E63 9C27B0 673AB7 3F51B5 2196F3 ' +
  '03A9F4 00BCD4 009688 4CAF50 8BC34A CDDC39 FFEB3B FFC107 FF9800 FF5722 795548 607D8B ' +
  'D7C9B8 B8C4BB A9B8C9 C9B6C6 E8D5C4 DDE3E8 000000 121212 424242 9E9E9E E0E0E0 FFFFFF').split(' ').map(c => '#' + c);

/** splitmix64, seeded with a signed 64-bit integer like the Kotlin version. */
class Rng {
  constructor(seed) { this.s = BigInt.asUintN(64, BigInt(seed)); }
  next() {
    const u = x => BigInt.asUintN(64, x);
    this.s = u(this.s + 0x9E3779B97F4A7C15n);
    let z = this.s;
    z = u((z ^ (z >> 30n)) * 0xBF58476D1CE4E5B9n);
    z = u((z ^ (z >> 27n)) * 0x94D049BB133111EBn);
    return z ^ (z >> 31n);
  }
  float() { return Number(this.next() >> 40n) / 16777216; }
  range(a, b) { return a + (b - a) * this.float(); }
  int(n) { return Math.min(Math.floor(this.float() * n), n - 1); }
  shuffle(list) {
    const out = [...list];
    for (let i = out.length - 1; i > 0; i--) { const j = this.int(i + 1); [out[i], out[j]] = [out[j], out[i]]; }
    return out;
  }
}
const signed = x => BigInt.asIntN(64, x);
function randomSeed() {
  return signed(crypto.getRandomValues(new BigUint64Array(1))[0]);
}
/** Seeds of single wallpapers have 30 bits: six characters of a code. */
const shortSeed = rng => rng.next() & 0x3FFFFFFFn;

const clamp = (x, a, b) => Math.min(Math.max(x, a), b);
const channels = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
const toHex = rgb => '#' + rgb.map(v => Math.round(clamp(v, 0, 255)).toString(16).padStart(2, '0')).join('').toUpperCase();

/** RRGGBB or RGB, with or without #. Returns null for anything else. */
function parseHex(text) {
  let s = text.trim().replace(/^#/, '');
  if (/^[0-9a-f]{3}$/i.test(s)) s = [...s].map(c => c + c).join('');
  return /^[0-9a-f]{6}$/i.test(s) ? '#' + s.toUpperCase() : null;
}

function hexToLab(hex) {
  const [r, g, b] = channels(hex).map(v => (v /= 255) <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
  const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
  const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
  const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
  return [0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
    1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
    0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s];
}
function hexToLch(hex) {
  const [l, a, b] = hexToLab(hex);
  return [l, Math.hypot(a, b), Math.atan2(b, a)];
}
function lchToHex(l, c, h) {
  l = clamp(l, 0, 1);
  const linear = c => {
    const a = c * Math.cos(h), b = c * Math.sin(h);
    const x = (l + 0.3963377774 * a + 0.2158037573 * b) ** 3;
    const y = (l - 0.1055613458 * a - 0.0638541728 * b) ** 3;
    const z = (l - 0.0894841775 * a - 1.2914855480 * b) ** 3;
    return [4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z,
      -1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z,
      -0.0041960863 * x - 0.7034186147 * y + 1.7076147010 * z];
  };
  // Lower the chroma until the colour exists in sRGB; the hue stays.
  let rgb = linear(c);
  for (let i = 0; i < 24 && rgb.some(v => v < -0.002 || v > 1.002); i++) rgb = linear(c *= 0.88);
  return toHex(rgb.map(v => 255 * ((v = clamp(v, 0, 1)) <= 0.0031308 ? 12.92 * v : 1.055 * v ** (1 / 2.4) - 0.055)));
}
function hsvToHex(h, s, v) {
  const f = n => { const k = (n + h / 60) % 6; return 255 * (v - v * s * Math.max(0, Math.min(k, 4 - k, 1))); };
  return toHex([f(5), f(3), f(1)]);
}
function hexToHsv(hex) {
  const [r, g, b] = channels(hex).map(v => v / 255);
  const v = Math.max(r, g, b), d = v - Math.min(r, g, b);
  let h = 0;
  if (d) h = 60 * (v === r ? ((g - b) / d + 6) % 6 : v === g ? (b - r) / d + 2 : (r - g) / d + 4);
  return [h, v ? d / v : 0, v];
}

const DEG = Math.PI / 180;
const Palettes = {
  /** What to offer as the next colour: far enough from this one to make a gradient at once. */
  next(hex) {
    const [l, c, h] = hexToLch(hex);
    return lchToHex(l + (l > 0.55 ? -0.3 : 0.3), c, h + 40 * DEG);
  },
  /** Companions for one colour, which itself is always part of the result. */
  around(hex, rng) {
    const [l, c, h] = hexToLch(hex);
    const dir = rng.float() < 0.5 ? -1 : 1;
    const up = l < 0.35 ? 1 : l > 0.75 ? -1 : dir;
    const hue = [() => 0, () => dir * rng.range(12, 30), () => dir * rng.range(30, 65), () => dir * rng.range(5, 20)][rng.int(4)]() * DEG;
    const step = rng.range(0.07, 0.16);
    const chroma = c < 0.02 ? c : c * rng.range(0.8, 1.2);
    const out = [hex];
    const n = 1 + rng.int(3);
    for (let k = 1; k <= n; k++) out.push(lchToHex(clamp(l + up * step * k, 0.08, 0.96), chroma, h + hue * k));
    if (rng.float() < 0.35) out.push(lchToHex(clamp(l - up * step, 0.08, 0.96), c, h - hue));
    return rng.float() < 0.5 ? out : out.reverse();
  },
  random(rng) {
    const h = rng.range(0, 360), n = 2 + rng.int(4);
    const [l0, l1] = [[0.16, 0.50], [0.72, 0.94], [0.35, 0.75], [0.24, 0.86]][rng.int(4)];
    const chroma = rng.range(0.035, 0.17);
    const spread = [() => rng.range(0, 20), () => rng.range(35, 100), () => rng.range(35, 100), () => rng.range(140, 220)][rng.int(4)]()
      * (rng.float() < 0.5 ? -1 : 1);
    return Array.from({ length: n }, (_, i) => {
      const t = i / (n - 1);
      return lchToHex(l0 + (l1 - l0) * t + rng.range(-0.04, 0.04), chroma * rng.range(0.75, 1.2), (h + spread * t) * DEG);
    });
  },
};

/** Night version of a palette: the same hues between almost black and dim. */
function darken(colors, k) {
  if (!k) return colors;
  const lch = colors.map(hexToLch), ls = lch.map(c => c[0]);
  const hi = Math.max(...ls), span = Math.max(hi - Math.min(...ls), 0.25);
  return lch.map(([l, c, h]) => {
    const target = colors.length < 2 ? 0.2 : 0.11 + 0.27 * Math.max(1 - (hi - l) / span, 0) ** 1.3;
    const to = l + (Math.min(l, target) - l) * k;
    return lchToHex(to, l > 0 ? c * Math.sqrt(to / l) : 0, h);
  });
}

/** Whole steps of every setting, exactly what a code can hold. */
const steps = t => ({
  scale: clamp(Math.round((Math.log(t.scale) / Math.log(3) + 1) * 100), 0, 200), angle: clamp(Math.round(t.angle), -180, 180),
  contrast: clamp(Math.round(t.contrast * 100), 0, 200), shade: clamp(Math.round(t.shade * 100), 0, 100), grain: clamp(Math.round(t.grain * 100), 0, 100),
  dark: clamp(Math.round(t.dark * 100), 0, 100), mirror: t.mirror ? 1 : 0, smooth: t.smooth ? 1 : 0,
  x: clamp(Math.round(t.x * 400), -2047, 2047), y: clamp(Math.round(t.y * 400), -2047, 2047), old: t.old ? 1 : 0,
});
const fromSteps = q => ({
  scale: 3 ** (q.scale / 100 - 1), angle: q.angle, contrast: q.contrast / 100, shade: q.shade / 100, grain: q.grain / 100,
  dark: q.dark / 100, mirror: q.mirror, smooth: q.smooth, x: q.x / 400, y: q.y / 400, old: q.old,
});
const tidy = t => fromSteps(steps(t));
/** Settings that mean nothing for a style are dropped. */
const tuneFor = (style, t) => {
  const mirror = style === 'linear' && t.mirror ? 1 : 0;
  return { ...t, old: style !== 'solid' && t.old ? 1 : 0, mirror, smooth: CELLS.includes(style) && t.smooth ? 1 : 0, ...(mirror && { x: 0, angle: 0 }) };
};

// No I, L, O and U: a code can be read out and typed in without mistakes.
const LETTERS = '0123456789ABCDEFGHJKMNPQRSTVWXYZ';

const Recipes = {
  /** New variant from the chosen colours; no colours means a random palette. `paint` is the seed of a palette used as `base`. */
  create(style, base, seed, tune = NEUTRAL, paint = null) {
    const rng = new Rng(signed(BigInt(seed) ^ 0x5EEDn));
    if (paint !== null) base = this.palette(paint);
    let colors = !base.length ? Palettes.random(rng)
      : style === 'solid' ? base.slice(0, 1)
      : base.length === 1 ? Palettes.around(base[0], rng)
      : rng.shuffle(base);
    if (style === 'solid') colors = colors.slice(0, 1);
    return { style, colors, seed: String(seed), tune: tuneFor(style, tune), paint: paint === null ? null : String(paint) };
  },
  palette: seed => Palettes.random(new Rng(signed(BigInt(seed) ^ 0x5EEDn))),
  /** Seed of the random palette a recipe is painted with, or null if the colours came from somewhere else. */
  paintOf(r) {
    const same = (seed, paint) => Recipes.create(r.style, [], seed, NEUTRAL, paint).colors.join() === r.colors.join();
    if (r.paint !== null && same(r.seed, r.paint)) return r.paint;
    return r.style !== 'solid' && short(r.seed) && same(r.seed, null) ? r.seed : null;
  },

  /**
   * The code people see: style, seed and only what cannot be worked out from them, five bits per character.
   * CodeText in Recipe.kt writes the same bits.
   */
  code(r) {
    const q = steps(r.tune), seed = BigInt(r.seed), style = STYLES.indexOf(r.style);
    let bits = '';
    const put = (v, n) => { bits += BigInt(v).toString(2).padStart(n, '0'); };
    const color = c => put(parseInt(c.slice(1), 16), 24);
    const given = (base, paint = null) => Recipes.create(r.style, base, r.seed, NEUTRAL, paint).colors.join() === r.colors.join();
    if (short(r.seed)) { put(style, 5); put(seed, 30); } else { put(31, 5); put(style, 5); put(BigInt.asUintN(64, seed), 64); }
    const one = r.colors.find(c => given([c]));
    if (given([])) put(0, 2);
    else if (one) { put(1, 2); color(one); }
    else if (r.paint !== null && short(r.paint) && given([], r.paint)) { put(2, 2); put(r.paint, 30); }
    else { put(3, 2); put(r.colors.length, 3); r.colors.forEach(color); }
    if (!q.dark) put(0, 1); else if (q.dark === 100) put(3, 2); else { put(2, 2); put(q.dark, 7); }
    put(q.smooth, 1);
    put(q.mirror, 1);
    if (q.x || q.y) { put(1, 1); put(q.x + 2048, 12); put(q.y + 2048, 12); } else put(0, 1);
    for (const [v, usual, shift, n] of [[q.scale, 100, 0, 8], [q.angle, 0, 180, 9], [q.contrast, 100, 0, 8], [q.shade, 0, 0, 7], [q.grain, 0, 0, 7]]) {
      if (v === usual) put(0, 1); else { put(1, 1); put(v + shift, n); }
    }
    put(q.old, 1);
    let text = bits.padEnd(Math.ceil(bits.length / 5) * 5, '0').replace(/.{5}/g, b => LETTERS[parseInt(b, 2)]);
    while (text.length > 7 && text.endsWith('0')) text = text.slice(0, -1);
    return text.replace(/.{4}(?=.)/g, '$&-');
  },
  fromCode(text) {
    const clean = text.toUpperCase().replace(/[\s-]/g, '').replace(/O/g, '0').replace(/[IL]/g, '1');
    if (clean.length < 7 || clean.length > 80 || [...clean].some(c => !LETTERS.includes(c))) return null;
    const bits = [...clean].map(c => LETTERS.indexOf(c).toString(2).padStart(5, '0')).join('');
    let at = 0;
    const big = n => { const b = bits.slice(at, at + n).padEnd(n, '0'); at += n; return BigInt('0b' + b); };
    const get = n => Number(big(n));
    const color = () => '#' + get(24).toString(16).padStart(6, '0').toUpperCase();
    let style = get(5);
    const long = style === 31;
    if (long) style = get(5);
    if (style >= STYLES.length) return null;
    style = STYLES[style];
    const seed = long ? signed(big(64)) : big(30), kind = get(2);
    let r;
    if (kind === 0) r = this.create(style, [], seed);
    else if (kind === 1) r = this.create(style, [color()], seed);
    else if (kind === 2) r = this.create(style, [], seed, NEUTRAL, big(30));
    else {
      const n = get(3);
      if (n < 1 || n > MAX_COLORS) return null;
      r = { style, colors: Array.from({ length: n }, color), seed: String(seed), paint: null };
    }
    const q = steps(NEUTRAL);
    if (get(1)) q.dark = get(1) ? 100 : get(7);
    q.smooth = get(1);
    q.mirror = get(1);
    if (get(1)) { q.x = get(12) - 2048; q.y = get(12) - 2048; }
    if (get(1)) q.scale = get(8);
    if (get(1)) q.angle = get(9) - 180;
    if (get(1)) q.contrast = get(8);
    if (get(1)) q.shade = get(7);
    if (get(1)) q.grain = get(7);
    q.old = get(1);
    // Anything left over or out of range is a typing mistake.
    if (bits.length - at >= 5 || /1/.test(bits.slice(at)) || q.scale > 200 || q.contrast > 200 || Math.abs(q.angle) > 180 || Math.max(q.dark, q.shade, q.grain) > 100) return null;
    return { ...r, tune: tuneFor(style, fromSteps(q)) };
  },

  /** Exact form for storage: style/colours/seed/tuning/palette seed. */
  encode(r) {
    const n = x => +x.toFixed(4);
    return [r.style, r.colors.map(c => c.slice(1).toLowerCase()).join('-'), r.seed,
      Object.keys(NEUTRAL).map(k => n(r.tune[k])).join('_'), r.paint ?? ''].join('/');
  },
  /** Also reads the links of the first versions, where the last parts are missing. */
  decode(text) {
    const [style, cs = '', seed = '', ts = '', paint = ''] = text.split('/');
    const colors = cs.split('-').map(parseHex);
    if (!STYLES.includes(style) || !colors.length || colors.length > MAX_COLORS || colors.includes(null) || !/^-?\d{1,20}$/.test(seed)) return null;
    const v = ts.split('_').map(Number);
    const ok = v.length >= 5 && v.every(Number.isFinite), at = (i, a, b) => clamp(v[i] ?? 0, a, b);
    const tune = !ok ? { ...NEUTRAL, old: 1 } : {
      scale: at(0, 1 / 3, 3), angle: at(1, -180, 180), contrast: at(2, 0, 2), shade: at(3, 0, 1), grain: at(4, 0, 1),
      dark: at(5, 0, 1), mirror: v[6] ? 1 : 0, smooth: v[7] ? 1 : 0, x: at(8, -5.12, 5.12), y: at(9, -5.12, 5.12),
      old: v.length === 5 || v[10] ? 1 : 0,
    };
    return { style, colors, seed: String(signed(BigInt(seed))), tune: tuneFor(style, tune), paint: /^\d{1,10}$/.test(paint) ? paint : null };
  },
  /** Whatever a person may paste: a code or a link with one. */
  read(text) {
    text = text.trim();
    text = text.slice(text.lastIndexOf('#') + 1);
    return text.includes('/') ? this.decode(text.toLowerCase()) : this.fromCode(text);
  },
};
const short = seed => BigInt(seed) >= 0n && BigInt(seed) < 1n << 30n;
