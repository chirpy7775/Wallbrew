'use strict';
// Colours, palettes and recipes. Mirrors Recipe.kt and Oklab.kt of the Android app:
// the same recipe draws the same wallpaper on both.

const GRADIENTS = ['linear', 'radial', 'conic', 'mesh', 'plasma', 'silk', 'aurora'];
const PATTERNS = ['stripes', 'triangles', 'hexagons', 'tiles', 'mosaic', 'dots', 'circles', 'waves', 'peaks', 'contours', 'paper', 'arcs'];
const STYLES = ['solid', ...GRADIENTS, ...PATTERNS];
const MAX_COLORS = 6;
const NEUTRAL = { scale: 1, angle: 0, contrast: 1, shade: 0, grain: 0 };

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

const Recipes = {
  /** New variant from the chosen colours; no colours means a random palette. */
  create(style, base, seed, tune = NEUTRAL) {
    const rng = new Rng(signed(BigInt(seed) ^ 0x5EEDn));
    let colors = !base.length ? Palettes.random(rng)
      : style === 'solid' ? base.slice(0, 1)
      : base.length === 1 ? Palettes.around(base[0], rng)
      : rng.shuffle(base);
    if (style === 'solid') colors = colors.slice(0, 1);
    return { style, colors, seed: String(seed), tune: { ...tune } };
  },
  /** Short text form for links and storage: style/colours/seed/tuning. */
  encode(r) {
    const t = r.tune, n = x => +x.toFixed(4);
    return [r.style, r.colors.map(c => c.slice(1).toLowerCase()).join('-'), r.seed,
      [t.scale, t.angle, t.contrast, t.shade, t.grain].map(n).join('_')].join('/');
  },
  decode(text) {
    const [style, cs = '', seed = '', ts = ''] = text.split('/');
    const colors = cs.split('-').map(parseHex);
    if (!STYLES.includes(style) || !colors.length || colors.length > MAX_COLORS || colors.includes(null) || !/^-?\d{1,20}$/.test(seed)) return null;
    const v = ts.split('_').map(Number);
    const ok = v.length === 5 && v.every(Number.isFinite);
    const tune = !ok ? { ...NEUTRAL } : {
      scale: clamp(v[0], 1 / 3, 3), angle: clamp(v[1], -180, 180), contrast: clamp(v[2], 0, 2), shade: clamp(v[3], 0, 1), grain: clamp(v[4], 0, 1),
    };
    return { style, colors, seed: String(signed(BigInt(seed))), tune };
  },
};
