'use strict';
// WebGL2 renderer. Every picture, from a thumbnail to a 16K file, is drawn in tiles by
// the same shaders, so what is on screen is what gets saved.

const nextFrame = () => new Promise(r => {
  // rAF stops in background tabs; an export must not.
  if (document.hidden) setTimeout(r, 0); else requestAnimationFrame(() => r());
});

class Engine {
  constructor() {
    this.canvas = document.createElement('canvas');
    this.canvas.addEventListener('webglcontextlost', e => { e.preventDefault(); this.lost = true; });
    this.canvas.addEventListener('webglcontextrestored', () => { this.lost = false; this.init(); this.onrestored?.(); });
    this.gl = this.canvas.getContext('webgl2', { alpha: false, antialias: false, depth: false, stencil: false, powerPreference: 'high-performance' });
    if (this.gl) this.init();
  }

  init() {
    const gl = this.gl;
    this.halfFloat = !!(gl.getExtension('EXT_color_buffer_float') || gl.getExtension('EXT_color_buffer_half_float'));
    this.parallel = gl.getExtension('KHR_parallel_shader_compile');
    this.programs = {};
    this.targets = {};
    gl.disable(gl.DITHER);
    gl.bindVertexArray(gl.createVertexArray());
    // Stands in for the scene texture in passes that do not read it; browsers warn otherwise.
    this.blank = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, this.blank);
    gl.texStorage2D(gl.TEXTURE_2D, 1, gl.RGBA8, 1, 1);
    // With this extension compilation runs in the background, so start it all at once.
    if (this.parallel) STYLES.forEach(s => this.compile(s));
  }

  compile(style) {
    const gl = this.gl;
    const add = (type, source) => {
      const s = gl.createShader(type);
      gl.shaderSource(s, '#version 300 es\n' + source);
      gl.compileShader(s);
      gl.attachShader(program, s);
      return s;
    };
    const program = gl.createProgram();
    add(gl.VERTEX_SHADER, 'void main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.-1.,0.,1.);}');
    const fragment = add(gl.FRAGMENT_SHADER, SHADERS.common + SHADERS[style] + SHADERS.main);
    gl.linkProgram(program);
    return this.programs[style] = { program, fragment, at: null };
  }

  /** False while the shader of this style is still compiling in the background. */
  ready(style) {
    const p = this.programs[style] || this.compile(style);
    return !!p.at || !this.parallel || this.gl.getProgramParameter(p.program, this.parallel.COMPLETION_STATUS_KHR);
  }
  async whenReady(style) { while (!this.ready(style)) await new Promise(r => setTimeout(r, 15)); }

  use(style) {
    const gl = this.gl, p = this.programs[style] || this.compile(style);
    if (!p.at) {
      if (!gl.getProgramParameter(p.program, gl.LINK_STATUS)) {
        if (gl.isContextLost()) throw new Error('WebGL context lost');
        throw new Error(`${style}: ${gl.getShaderInfoLog(p.fragment) || gl.getProgramInfoLog(p.program)}`);
      }
      p.at = {};
      for (const n of ['uRes', 'uUnit', 'uView', 'uSeed', 'uCol', 'uStop', 'uN', 'uR', 'uScale', 'uAngle', 'uContrast', 'uShade', 'uGrain', 'uDark', 'uSmooth', 'uFold', 'uShift', 'uCamera', 'uOld', 'uSamples', 'uPass', 'uLab', 'uLabOrigin']) {
        p.at[n] = gl.getUniformLocation(p.program, n);
      }
    }
    gl.useProgram(p.program);
    return p.at;
  }

  uniforms(at, r, W, H) {
    const gl = this.gl;
    if (r !== this.valuesOf) {
      const rng = new Rng(r.seed), n = Math.min(r.colors.length, MAX_COLORS);
      const lab = new Float32Array(MAX_COLORS * 3);
      darken(r.colors.slice(0, n), r.tune.dark).forEach((c, i) => lab.set(hexToLab(c), i * 3));
      const rand = Float32Array.from({ length: 24 }, () => rng.float());
      const stops = new Float32Array(MAX_COLORS);
      for (let i = 1; i < n; i++) stops[i] = stops[i - 1] + rng.range(0.55, 1.45);
      const last = n > 1 ? stops[n - 1] : 1;
      const seed = BigInt.asUintN(64, BigInt(r.seed));
      this.values = { n, lab, rand, stops: stops.map(s => s / last), seed: Number((seed ^ (seed >> 32n)) & 0xFFFFFFFFn) };
      this.valuesOf = r;
    }
    const v = this.values, t = r.tune;
    gl.uniform2f(at.uRes, W, H);
    gl.uniform1f(at.uUnit, Math.min(W, H));
    gl.uniform1ui(at.uSeed, v.seed);
    gl.uniform3fv(at.uCol, v.lab);
    gl.uniform1fv(at.uStop, v.stops);
    gl.uniform1i(at.uN, v.n);
    gl.uniform1fv(at.uR, v.rand);
    // A linear gradient fits itself to the screen at any angle; everything else is zoomed and turned as a whole.
    const own = r.style === 'linear' || t.old;
    gl.uniform1f(at.uScale, own ? t.scale : 1);
    gl.uniform1f(at.uAngle, own ? t.angle * DEG : 0);
    gl.uniform2f(at.uCamera, own ? 0 : t.angle * DEG, own ? 1 : t.scale);
    gl.uniform1i(at.uOld, t.old);
    gl.uniform1f(at.uContrast, t.contrast);
    gl.uniform1f(at.uShade, t.shade);
    gl.uniform1f(at.uGrain, t.grain);
    gl.uniform1f(at.uDark, t.dark);
    gl.uniform1i(at.uSmooth, t.smooth);
    gl.uniform2fv(at.uFold, t.mirror ? FOLD : [0, 0]);
    gl.uniform2f(at.uShift, t.x, t.y);
    gl.uniform1i(at.uLab, 0);
  }

  /** A reusable texture target, grown when a bigger one is needed. */
  target(name, format, w, h) {
    const gl = this.gl;
    let t = this.targets[name];
    if (!t || t.w < w || t.h < h) {
      if (t) { gl.deleteTexture(t.texture); gl.deleteFramebuffer(t.frame); w = Math.max(w, t.w); h = Math.max(h, t.h); }
      t = this.targets[name] = { w, h, texture: gl.createTexture(), frame: gl.createFramebuffer() };
      gl.bindTexture(gl.TEXTURE_2D, t.texture);
      gl.texStorage2D(gl.TEXTURE_2D, 1, format, w, h);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
      gl.bindFramebuffer(gl.FRAMEBUFFER, t.frame);
      gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t.texture, 0);
    }
    return t;
  }

  /**
   * Draws tile x,y,w,h of a W x H picture. With `file` it goes into a texture, top row
   * first, ready for readPixels; otherwise to the top left corner of this.canvas.
   */
  tile(r, W, H, x, y, w, h, samples, file) {
    const gl = this.gl, at = this.use(r.style);
    const edges = PATTERNS.includes(r.style) || VOLUMES.includes(r.style), two = edges && this.halfFloat;
    this.uniforms(at, r, W, H);
    gl.uniform1i(at.uSamples, samples);
    if (two) {
      // One pixel wider on each side: antialiasing looks at the neighbours.
      const t = this.target('scene', gl.RGBA16F, w + 2, h + 2);
      gl.bindTexture(gl.TEXTURE_2D, this.blank);
      gl.bindFramebuffer(gl.FRAMEBUFFER, t.frame);
      gl.viewport(0, 0, w + 2, h + 2);
      gl.uniform1i(at.uPass, 0);
      gl.uniform4f(at.uView, x - 1, y - 1, 1, 0);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
    }
    const out = file ? this.target('file', gl.RGBA8, w, h) : null;
    gl.bindFramebuffer(gl.FRAMEBUFFER, out ? out.frame : null);
    gl.bindTexture(gl.TEXTURE_2D, two ? this.targets.scene.texture : this.blank);
    if (out) {
      gl.viewport(0, 0, w, h);
      gl.uniform4f(at.uView, x, y, 1, 0);
    } else {
      gl.viewport(0, this.canvas.height - h, w, h);
      gl.uniform4f(at.uView, x, y, -1, this.canvas.height);
    }
    gl.uniform2f(at.uLabOrigin, x - 1, y - 1);
    gl.uniform1i(at.uPass, two ? 1 : edges ? 3 : 2);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
  }

  /** The drawing canvas only grows: resizing it for every thumbnail is slow. */
  fit(w, h) {
    const c = this.canvas;
    if (c.width < w) c.width = w;
    if (c.height < h) c.height = h;
  }

  /** Small picture, drawn at once. */
  drawNow(r, canvas, samples = 4) {
    const { width: w, height: h } = canvas;
    this.fit(w, h);
    this.tile(r, w, h, 0, 0, w, h, samples);
    canvas.getContext('2d', { alpha: false }).drawImage(this.canvas, 0, 0, w, h, 0, 0, w, h);
  }

  /**
   * Big picture for the screen: strips sized to take a few milliseconds, with pauses for the
   * browser in between. Resolves to false if `alive` said stop.
   */
  async draw(r, canvas, alive = () => true) {
    await this.whenReady(r.style);
    const { width: w, height: h } = canvas, ctx = canvas.getContext('2d', { alpha: false });
    const gl = this.gl, probe = new Uint8Array(4);
    let rows = 64, frame = performance.now();
    for (let y = 0; y < h;) {
      if (!alive()) return false;
      const n = Math.min(rows, h - y), start = performance.now();
      this.fit(w, n);
      this.tile(r, w, h, 0, y, w, n, 4);
      ctx.drawImage(this.canvas, 0, 0, w, n, 0, y, w, n);
      gl.readPixels(0, this.canvas.height - 1, 1, 1, gl.RGBA, gl.UNSIGNED_BYTE, probe);   // wait for the GPU
      y += n;
      const now = performance.now();
      rows = clamp(Math.round(rows * clamp(8 / Math.max(now - start, 0.5), 0.4, 3)), 16, 1024);
      if (now - frame > 12 && y < h) { await nextFrame(); frame = performance.now(); }
    }
    return alive();
  }

  /** Calls sink(rgba, rows) with full-width bands from top to bottom. */
  async bands(r, W, H, sink, alive) {
    await this.whenReady(r.style);
    const gl = this.gl, TW = 1024, BH = 256;
    const band = new Uint8Array(W * BH * 4);
    for (let y = 0; y < H; y += BH) {
      const h = Math.min(BH, H - y);
      for (let x = 0; x < W; x += TW) {
        if (!alive()) return false;
        const w = Math.min(TW, W - x);
        this.tile(r, W, H, x, y, w, h, 8, true);
        gl.pixelStorei(gl.PACK_ROW_LENGTH, W);
        gl.pixelStorei(gl.PACK_SKIP_PIXELS, x);
        gl.readPixels(0, 0, w, h, gl.RGBA, gl.UNSIGNED_BYTE, band);
        gl.pixelStorei(gl.PACK_ROW_LENGTH, 0);
        gl.pixelStorei(gl.PACK_SKIP_PIXELS, 0);
        if (gl.isContextLost()) throw new Error('WebGL context lost');
      }
      await sink(band, h, y);
      await nextFrame();
    }
    return true;
  }

  async png(r, W, H, progress, alive = () => true) {
    const file = new PngWriter(W, H);
    const ok = await this.bands(r, W, H, async (rgba, rows, y) => { await file.write(rgba, rows); progress((y + rows) / H); }, alive);
    return ok ? file.finish() : (file.abort(), null);
  }

  async jpeg(r, W, H, progress, alive = () => true) {
    const c = document.createElement('canvas');
    c.width = W; c.height = H;
    const ctx = c.getContext('2d', { alpha: false });
    if (!ctx) throw new Error('canvas too large');
    const ok = await this.bands(r, W, H, (rgba, rows, y) => {
      ctx.putImageData(new ImageData(new Uint8ClampedArray(rgba.buffer, 0, W * rows * 4), W, rows), 0, y);
      progress((y + rows) / H);
    }, alive);
    if (!ok) return null;
    const blob = await new Promise(done => c.toBlob(done, 'image/jpeg', 0.95));
    c.width = c.height = 0;
    if (!blob) throw new Error('canvas too large');
    return blob;
  }
}

const CRC = Uint32Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xEDB88320 ^ (n >>> 1) : n >>> 1; return n; });
function crc32(...arrays) {
  let c = -1;
  for (const a of arrays) for (let i = 0; i < a.length; i++) c = CRC[(c ^ a[i]) & 255] ^ (c >>> 8);
  return (c ^ -1) >>> 0;
}

/** Streaming 8-bit RGB PNG. The picture never has to exist in memory as a whole. */
class PngWriter {
  constructor(W, H) {
    this.W = W;
    this.parts = [new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10])];
    const head = new DataView(new ArrayBuffer(13));
    head.setUint32(0, W); head.setUint32(4, H); head.setUint8(8, 8); head.setUint8(9, 2);
    this.chunk('IHDR', new Uint8Array(head.buffer));
    this.chunk('sRGB', new Uint8Array([0]));
    this.previous = new Uint8Array(W * 3);
    const stream = new CompressionStream('deflate');
    this.input = stream.writable.getWriter();
    this.input.closed.catch(() => {});
    this.pump = (async () => {
      const out = stream.readable.getReader();
      for (;;) {
        const { done, value } = await out.read();
        if (done) return;
        this.chunk('IDAT', value);
      }
    })();
    this.pump.catch(() => {});
  }

  chunk(type, data) {
    const name = new TextEncoder().encode(type), size = new DataView(new ArrayBuffer(4)), sum = new DataView(new ArrayBuffer(4));
    size.setUint32(0, data.length); sum.setUint32(0, crc32(name, data));
    this.parts.push(size.buffer, name, data, sum.buffer);
  }

  async write(rgba, rows) {
    const n = this.W * 3, out = new Uint8Array((n + 1) * rows);
    let up = this.previous;
    for (let y = 0; y < rows; y++) {
      const row = new Uint8Array(n);
      for (let i = 0, p = y * this.W * 4; i < n; i += 3, p += 4) { row[i] = rgba[p]; row[i + 1] = rgba[p + 1]; row[i + 2] = rgba[p + 2]; }
      // The usual heuristic, on a sample of the row: smallest sum of differences wins.
      let raw = 0, sub = 0, above = 0;
      for (let i = 3; i < n; i += 7) {
        raw += Math.abs(row[i] - row[i % 3]);
        sub += Math.abs(row[i] - row[i - 3]);
        above += Math.abs(row[i] - up[i]);
      }
      const o = y * (n + 1), body = out.subarray(o + 1, o + 1 + n);
      if (raw <= sub && raw <= above) body.set(row);
      else if (above <= sub) { out[o] = 2; for (let i = 0; i < n; i++) body[i] = row[i] - up[i]; }
      else { out[o] = 1; body.set(row.subarray(0, 3)); for (let i = 3; i < n; i++) body[i] = row[i] - row[i - 3]; }
      up = row;
    }
    this.previous = up;
    await this.input.ready;
    await this.input.write(out);
  }

  abort() { this.input.abort().catch(() => {}); }

  async finish() {
    await this.input.close();
    await this.pump;
    this.chunk('IEND', new Uint8Array(0));
    return new Blob(this.parts, { type: 'image/png' });
  }
}
