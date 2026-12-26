'use strict';
{
const TEXT = {
  ru: {
    colors: 'Цвета', resetColors: 'Сбросить', colorsReset: 'Цвета сброшены', style: 'Рисунок', size: 'Размер', format: 'Формат', variants: 'Варианты', saved: 'Избранное',
    reroll: 'Другие варианты', another: 'Ещё вариант', recolor: 'Новые цвета', favourite: 'В избранное', copyLink: 'Скопировать ссылку',
    fullscreen: 'На весь экран', close: 'Закрыть', prev: 'Назад', next: 'Дальше', remove: 'Убрать', done: 'Готово', add: 'Добавить любой цвет',
    hex: 'Код цвета', eyedropper: 'Взять цвет с экрана', download: 'Скачать', cancel: 'Отменить',
    hintNone: 'Сейчас цвета случайные. Выбери свои, до шести.', hintSome: 'Нажми на кружок, чтобы изменить цвет.', editColors: 'Удалить цвета', editHint: 'Нажми на цвет, чтобы удалить его из палитры.', colorGone: 'Цвет удалён', colorsGone: 'Удалено цветов', undo: 'Вернуть', restoreColors: 'Вернуть стандартные цвета', max: 'Не больше шести цветов',
    emptySaved: 'Здесь появятся обои, отмеченные сердечком.', keys: '← → варианты, H скрыть панель, D скачать, Esc закрыть',
    all: 'Всё', gradients: 'Градиенты', patterns: 'Узоры', volumes: '3D',
    solid: 'Один цвет', linear: 'Линейный', radial: 'Радиальный', conic: 'Конический', mesh: 'Переливы', plasma: 'Плазма', silk: 'Шёлк', aurora: 'Сияние',
    stripes: 'Полосы', triangles: 'Треугольники', hexagons: 'Соты', tiles: 'Плитка', mosaic: 'Мозаика', dots: 'Точки', circles: 'Круги', waves: 'Волны',
    peaks: 'Горы', contours: 'Рельеф', paper: 'Слои', arcs: 'Дуги', folds: 'Складки', dunes: 'Холмы', curve: 'Изгиб', orbs: 'Шары', veil: 'Вуаль',
    scale: 'Масштаб', angle: 'Поворот', contrast: 'Контраст', shade: 'Тень сверху', grain: 'Зерно',
    mine: 'Мой экран', mineX: 'Мой экран ×', wide: 'Широкий', phone: 'Телефон', custom: 'Свой размер…', width: 'Ширина', height: 'Высота',
    wishes: 'Предпочтения', wishDark: 'Тёмные', wishMirror: 'Симметричные', mirror: 'Симметрия', smooth: 'Плавные цвета', dark: 'Темнее',
    reset: 'Вернуть на место', moveHint: 'Рисунок можно двигать мышкой или пальцем. Колёсико или два пальца меняют масштаб, два пальца ещё и поворачивают.',
    code: 'Код обоев', copyCode: 'Скопировать код', openCode: 'Открыть по коду', codeHint: 'Вставь код или ссылку', codeCopied: 'Код скопирован', codeBad: 'Это не похоже на код обоев',
    linkCopied: 'Ссылка скопирована', savedAs: 'Готово', failed: 'Не получилось сделать файл. Попробуй размер поменьше или PNG.',
    noGl: 'Браузер не смог включить WebGL 2, а без него обои не нарисовать. Проверь, что включено аппаратное ускорение, или открой страницу в другом браузере.',
    drawFailed: 'Не удалось нарисовать этот вариант', mb: 'МБ',
  },
  en: {
    colors: 'Colours', resetColors: 'Reset', colorsReset: 'Colours reset', style: 'Style', size: 'Size', format: 'Format', variants: 'Variants', saved: 'Favourites',
    reroll: 'New variants', another: 'New variant', recolor: 'New colours', favourite: 'Favourite', copyLink: 'Copy link',
    fullscreen: 'Full screen', close: 'Close', prev: 'Previous', next: 'Next', remove: 'Remove', done: 'Done', add: 'Add any colour',
    hex: 'Colour code', eyedropper: 'Pick from screen', download: 'Download', cancel: 'Cancel',
    hintNone: 'Colours are random now. Choose your own, up to six.', hintSome: 'Click a circle to change its colour.', editColors: 'Delete colours', editHint: 'Click a colour to delete it from the palette.', colorGone: 'Colour deleted', colorsGone: 'Colours deleted', undo: 'Undo', restoreColors: 'Restore standard colours', max: 'Six colours at most',
    emptySaved: 'Wallpapers you mark with a heart will appear here.', keys: '← → variants, H hide panel, D download, Esc close',
    all: 'Everything', gradients: 'Gradients', patterns: 'Patterns', volumes: '3D',
    solid: 'Solid colour', linear: 'Linear', radial: 'Radial', conic: 'Conic', mesh: 'Blend', plasma: 'Plasma', silk: 'Silk', aurora: 'Aurora',
    stripes: 'Stripes', triangles: 'Triangles', hexagons: 'Hexagons', tiles: 'Tiles', mosaic: 'Mosaic', dots: 'Dots', circles: 'Circles', waves: 'Waves',
    peaks: 'Mountains', contours: 'Contours', paper: 'Paper layers', arcs: 'Arcs', folds: 'Folds', dunes: 'Dunes', curve: 'Curve', orbs: 'Orbs', veil: 'Veil',
    scale: 'Scale', angle: 'Rotation', contrast: 'Contrast', shade: 'Dark top', grain: 'Grain',
    mine: 'My screen', mineX: 'My screen ×', wide: 'Ultrawide', phone: 'Phone', custom: 'Custom size…', width: 'Width', height: 'Height',
    wishes: 'Preferences', wishDark: 'Dark', wishMirror: 'Symmetric', mirror: 'Symmetric', smooth: 'Smooth colours', dark: 'Darker',
    reset: 'Reset position', moveHint: 'Drag the picture to move it. Scroll or pinch to zoom, twist two fingers to turn.',
    code: 'Wallpaper code', copyCode: 'Copy code', openCode: 'Open by code', codeHint: 'Paste a code or a link', codeCopied: 'Code copied', codeBad: 'This does not look like a wallpaper code',
    linkCopied: 'Link copied', savedAs: 'Done', failed: 'Could not make the file. Try a smaller size or PNG.',
    noGl: 'This browser could not start WebGL 2, which is needed to draw wallpapers. Check that hardware acceleration is on, or try another browser.',
    drawFailed: 'This variant could not be drawn', mb: 'MB',
  },
};
// English everywhere, Russian only where the browser itself is set to Russian.
const lang = /^ru\b/i.test(navigator.language) ? 'ru' : 'en';
const T = TEXT[lang];
document.documentElement.lang = lang;
const $ = id => document.getElementById(id);
document.querySelectorAll('[data-t]').forEach(e => e.textContent = T[e.dataset.t]);
document.querySelectorAll('[data-a]').forEach(e => { e.title = T[e.dataset.a]; e.setAttribute('aria-label', T[e.dataset.a]); });
$('picker').removeAttribute('title');

let toastTimer, canUndo = null;
/** Short message; with `undo` it stays longer and has a button that takes the last step back. */
function toast(text, undo = null) {
  canUndo = undo;
  $('toast').replaceChildren(text, ...(undo ? [el('button', { textContent: T.undo, onclick: () => { hideToast(); undo(); } })] : []));
  $('toast').classList.add('on');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(hideToast, undo ? 6000 : 2600);
}
function hideToast() {
  clearTimeout(toastTimer);
  canUndo = null;
  $('toast').classList.remove('on');
}
const el = (tag, props = {}, ...children) => { const e = Object.assign(document.createElement(tag), props); e.append(...children); return e; };
const svg = id => { const t = document.createElement('template'); t.innerHTML = `<svg aria-hidden="true"><use href="#${id}"/></svg>`; return t.content.firstChild; };

// ---- state -------------------------------------------------------------------------------

// Storage may be blocked (private mode, file://): the page works without it.
// The keys keep the former name of the project, so favourites survive the renaming.
const load = (key, fallback) => { try { return JSON.parse(localStorage.getItem('wallgen.' + key)) ?? fallback; } catch { return fallback; } };
const save = (key, value) => { try { localStorage.setItem('wallgen.' + key, JSON.stringify(value)); } catch { /* not kept */ } };
const list = v => Array.isArray(v) ? v : [];

let px = devicePixelRatio || 1;   // changes when the page is zoomed
// With fractional scaling the browser reports a pixel too many or too few: 1081 is really 1080.
const real = v => [8, 10].map(m => Math.round(v / m) * m).sort((a, b) => Math.abs(a - v) - Math.abs(b - v)).find(m => px % 1 && Math.abs(m - v) <= 1.5) ?? Math.round(v);
const mine = [real(screen.width * px), real(screen.height * px)];
const times = Math.max(2, Math.ceil(3841 / Math.max(...mine)));
const SIZES = {
  '3840x2160': '4K', '5120x2880': '5K', '6144x3456': '6K', '7680x4320': '8K', '15360x8640': '16K',
  mine: `${T.mine}`, mineX: `${T.mineX}${times}`,
  '5120x2160': `${T.wide} 21:9`, '6880x2880': `${T.wide} 21:9`, '7680x2160': `${T.wide} 32:9`, '10240x2880': `${T.wide} 32:9`,
  '3840x2400': '16:10', '7680x4800': '16:10', '1440x3200': T.phone, custom: T.custom,
};
const state = {
  base: list(load('base', [])).map(c => parseHex(String(c))).filter(Boolean).slice(0, MAX_COLORS),
  own: list(load('own', [])).map(c => parseHex(String(c))).filter(Boolean),
  deleted: list(load('deleted', [])).filter(c => DEFAULT_COLORS.includes(c)),   // ready-made colours the user does not want
  editing: false,   // a click on the library deletes instead of choosing
  filter: load('filter', 'all'),
  size: load('size', Math.abs(mine[0] / mine[1] - 16 / 9) < 0.02 ? '5120x2880' : 'mineX'),
  custom: load('custom', [5120, 2880]),
  format: load('format', 'png'),
  wishes: Object.fromEntries(['dark', 'mirror', 'smooth'].map(k => [k, load('wishes', {})[k] ? 1 : 0])),
  saved: [...new Set(list(load('saved', [])).map(s => typeof s === 'string' && Recipes.decode(s)).filter(Boolean).map(Recipes.encode))],
  tab: 'make',
  seed: randomSeed(),
};
if (!(state.size in SIZES)) state.size = '5120x2880';
if (!['all', 'gradients', 'patterns', 'volumes', ...STYLES].includes(state.filter)) state.filter = 'all';

function dimensions() {
  const fit = v => clamp(Math.round(+v) || 64, 64, 16384);
  if (state.size === 'mine') return mine.map(fit);
  if (state.size === 'mineX') return mine.map(v => fit(v * times));
  if (state.size === 'custom') return [fit(state.custom[0]), fit(state.custom[1])];
  return state.size.split('x').map(Number);
}

// ---- engine ------------------------------------------------------------------------------

const engine = new Engine();
if (!engine.gl) {
  document.querySelector('main').replaceChildren(el('p', { textContent: T.noGl }));
  throw new Error('WebGL 2 is not available');
}
engine.onrestored = () => { grid.redraw(); stage.recipe && stage.draw(); };

// ---- sidebar -----------------------------------------------------------------------------

function setBase(colors) {
  if (canUndo) hideToast();   // it would undo this step as well
  state.base = colors;
  save('base', colors);
  fillColors();
  showTab('make');
}

function fillColors() {
  const without = i => {
    const before = state.base;
    setBase(before.filter((_, k) => k !== i));
    toast(T.colorGone, () => setBase(before));
  };
  $('chosen').replaceChildren(...state.base.map((color, i) => swatch(color, at => pick(at, color, {
    remove: () => without(i),
    done: c => { keep(c); setBase(state.base.map((o, k) => k === i ? c : o)); },
  }))));
  if (state.base.length < MAX_COLORS) {
    $('chosen').append(addButton(at => pick(at, state.base.at(-1) || '#3F6C8F', { done: c => { keep(c); setBase([...state.base, c]); } })));
  }
  $('colorHint').textContent = state.editing ? T.editHint : state.base.length ? T.hintSome : T.hintNone;
  $('resetColors').hidden = !state.base.length;
  const library = [...new Set([...state.own, ...DEFAULT_COLORS.filter(c => !state.deleted.includes(c))])];
  $('library').classList.toggle('editing', state.editing);
  $('libraryEdit').textContent = state.editing ? T.done : T.editColors;
  $('libraryEdit').hidden = !state.editing && !library.length;
  $('libraryRestore').hidden = !state.deleted.length || !state.editing && !!library.length;
  $('library').replaceChildren(...library.map(c => {
    const on = state.base.includes(c);
    const b = swatch(c, () => {
      if (state.editing) forget(c);
      else if (on) setBase(state.base.filter(o => o !== c));
      else if (state.base.length === MAX_COLORS) toast(T.max);
      else setBase([...state.base, c]);
    });
    b.setAttribute('aria-pressed', on);
    if (state.editing) {
      b.setAttribute('aria-label', `${T.remove} ${c}`);
      b.append(svg('i-close'));
    }
    return b;
  }));
}
function addButton(click) {
  const b = el('button', { className: 'add', title: T.add, onclick: e => click(e.currentTarget) }, svg('i-plus'));
  b.setAttribute('aria-label', T.add);
  return b;
}
/** Colours made in the picker join the library; the oldest beyond two rows drop out. */
function keep(c) {
  if (DEFAULT_COLORS.includes(c)) {
    state.deleted = state.deleted.filter(o => o !== c);
    save('deleted', state.deleted);
    return;
  }
  state.own = [c, ...state.own.filter(o => o !== c)].slice(0, 18);
  save('own', state.own);
}
function swatch(c, click) {
  const b = el('button', { title: c, onclick: () => click(b) });
  b.style.background = c;
  b.setAttribute('aria-label', c);
  return b;
}
/** Deletes a colour from the library. Several in a row are taken back together. */
function forget(c) {
  const was = canUndo?.library ?? { own: state.own, deleted: state.deleted, count: 0 };
  const put = (own, deleted) => { Object.assign(state, { own, deleted }); save('own', own); save('deleted', deleted); fillColors(); };
  was.count++;
  put(state.own.filter(o => o !== c), DEFAULT_COLORS.includes(c) ? [...state.deleted, c] : state.deleted);
  toast(was.count > 1 ? `${T.colorsGone}: ${was.count}` : T.colorGone, Object.assign(() => put(was.own, was.deleted), { library: was }));
}
$('libraryEdit').onclick = () => { state.editing = !state.editing; if (canUndo) hideToast(); fillColors(); };
$('libraryRestore').onclick = () => { state.deleted = []; save('deleted', []); fillColors(); };
$('resetColors').onclick = () => { const before = state.base; setBase([]); toast(T.colorsReset, () => setBase(before)); };

function fillStyles() {
  const chip = f => {
    const b = el('button', { textContent: T[f], onclick: () => { state.filter = f; save('filter', f); fillStyles(); fillWishes(); showTab('make'); } });
    b.setAttribute('aria-pressed', state.filter === f);
    return b;
  };
  $('styles').replaceChildren(...['all', 'gradients', 'patterns', 'volumes', 'solid'].map(chip), ...[GRADIENTS, PATTERNS, VOLUMES].flatMap(group => [el('hr'), ...group.map(chip)]));
}

function toggles(box, keys, values, change) {
  box.replaceChildren(...keys.map(([key, name]) => {
    const b = el('button', { textContent: T[name], onclick: () => change(key, values[key] ? 0 : 1) });
    b.setAttribute('aria-pressed', !!values[key]);
    return b;
  }));
}
const shownStyles = () => ({ all: [...GRADIENTS, ...PATTERNS, ...VOLUMES], gradients: GRADIENTS, patterns: PATTERNS, volumes: VOLUMES }[state.filter] || [state.filter]);
/** Symmetry exists for linear gradients only, so it is offered and used when they are chosen on their own. */
const symmetry = () => state.filter === 'linear';
function fillWishes() {
  const keys = [['dark', 'wishDark']];
  if (symmetry()) keys.push(['mirror', 'wishMirror']);
  // Only when it can change something in the chosen styles.
  if (shownStyles().some(s => CELLS.includes(s))) keys.push(['smooth', 'smooth']);
  toggles($('wishes'), keys, state.wishes, (key, v) => {
    state.wishes = { ...state.wishes, [key]: v };
    save('wishes', state.wishes);
    fillWishes();
    showTab('make');
  });
}
$('openCode').placeholder = T.codeHint;
$('openCode').onchange = () => {
  const text = $('openCode').value;
  if (!text.trim()) return;
  const r = Recipes.read(text);
  if (!r) return toast(T.codeBad);
  $('openCode').value = '';
  stage.open(r, []);
};

function fillSizes() {
  const [w, h] = dimensions();
  for (const s of [$('size'), $('stageSize')]) {
    s.replaceChildren(...Object.entries(SIZES).map(([k, name]) => {
      const keepSize = state.size;
      state.size = k;
      const text = k === 'custom' ? (keepSize === k ? `${dimensions().join('×')}, ${name}` : name) : `${name}, ${dimensions().join('×')}`;
      state.size = keepSize;
      return el('option', { value: k, textContent: text });
    }));
    s.value = state.size;
  }
  $('custom').hidden = state.size !== 'custom';
  $('customW').setAttribute('aria-label', T.width);
  $('customH').setAttribute('aria-label', T.height);
  document.documentElement.style.setProperty('--ratio', `${w} / ${h}`);
  document.documentElement.style.setProperty('--cell', w >= h ? `${clamp(Math.round(150 * w / h), 200, 420)}px` : '150px');
  if (!exporting) $('downloadText').textContent = `${T.download} ${w}×${h}`;
}
function sizeChanged() { save('size', state.size); save('custom', state.custom); fillSizes(); grid.redraw(); if (stage.recipe) stage.draw(); }
$('size').onchange = $('stageSize').onchange = e => {
  const before = dimensions();
  state.size = e.target.value;
  if (state.size === 'custom') { state.custom = before; [$('customW').value, $('customH').value] = before; }
  sizeChanged();
  if (state.size === 'custom' && !stage.recipe) $('customW').focus();
};
$('customW').onchange = $('customH').onchange = () => { state.custom = [+$('customW').value, +$('customH').value]; state.custom = dimensions(); [$('customW').value, $('customH').value] = state.custom; sizeChanged(); };
[$('customW').value, $('customH').value] = state.custom;

// ---- grid --------------------------------------------------------------------------------

/** Item i is a pure function of the grid's seed, so scrolling back shows the same picture. */
function variant(i) {
  const rng = new Rng(signed(state.seed + BigInt(i) * 7919n)), tune = { ...NEUTRAL, ...state.wishes, mirror: symmetry() ? state.wishes.mirror : 0 };
  if (state.filter === 'solid') {
    if (!state.base.length) return Recipes.create('solid', [], shortSeed(rng), { ...NEUTRAL, dark: tune.dark });
    // The exact colours first, then their neighbours.
    if (i < state.base.length) return Recipes.create('solid', [state.base[i]], 1n);
    const [l, c, h] = hexToLch(state.base[i % state.base.length]);
    const near = lchToHex(clamp(l + rng.range(-0.16, 0.16), 0.05, 0.98), c * rng.range(0.6, 1.3), h + rng.range(-0.35, 0.35));
    return Recipes.create('solid', [near], 1n);
  }
  const styles = shownStyles();
  const deck = new Rng(signed(state.seed + BigInt(Math.floor(i / styles.length)))).shuffle(styles);
  return Recipes.create(deck[i % styles.length], state.base, shortSeed(rng), tune);
}

const grid = {
  cells: new Map(),
  waiting: new Set(),
  running: false,
  seen: new IntersectionObserver(entries => {
    for (const e of entries) {
      const cell = grid.cells.get(e.target);
      if (!cell) continue;
      cell.near = e.isIntersecting;
      if (cell.near) { if (!cell.drawn) grid.waiting.add(cell); }
      else { grid.waiting.delete(cell); grid.drop(cell); }
    }
    grid.run();
  }, { rootMargin: '700px 0px' }),

  add(recipe, onclick) {
    const canvas = el('canvas'), button = el('button', { title: T[recipe.style], onclick }, canvas);
    button.setAttribute('aria-label', T[recipe.style]);
    const cell = { recipe, canvas, button, near: false, drawn: false };
    this.cells.set(button, cell);
    $('grid').append(button);
    this.seen.observe(button);
  },
  /** Far away thumbnails give their memory back; the grid can be scrolled for hours. */
  drop(cell) {
    cell.drawn = false;
    cell.canvas.className = '';
    cell.canvas.width = cell.canvas.height = 0;
  },
  redraw() {
    for (const c of this.cells.values()) { c.drawn = false; if (c.near) this.waiting.add(c); }
    this.run();
  },
  clear() {
    this.seen.disconnect();
    this.cells.clear();
    this.waiting.clear();
    $('grid').replaceChildren();
    this.count = 0;
  },
  async run() {
    if (this.running) return;
    this.running = true;
    try {
      while (this.waiting.size) {
        await nextFrame();
        if (stage.busy || engine.lost) { await new Promise(r => setTimeout(r, 60)); continue; }
        const end = performance.now() + 9;
        let drew = false;
        for (const cell of this.waiting) {
          if (!engine.ready(cell.recipe.style)) continue;   // still compiling: others go first
          this.waiting.delete(cell);
          drew = true;
          const w = Math.round(cell.button.clientWidth * px), h = Math.round(cell.button.clientHeight * px);
          if (!w || !h) continue;
          cell.canvas.width = w; cell.canvas.height = h;
          try { engine.drawNow(cell.recipe, cell.canvas); cell.drawn = true; cell.canvas.className = 'on'; }
          catch (e) { console.error(e); }
          if (performance.now() > end) break;
        }
        if (!drew) await new Promise(r => setTimeout(r, 25));
      }
    } finally { this.running = false; }
  },
  more() {
    if (state.tab !== 'make') return;
    for (let n = 0; n < 24; n++) {
      const recipe = variant(this.count++);
      this.add(recipe, () => stage.open(recipe, state.base));
    }
  },
};
new IntersectionObserver(e => e.at(-1).isIntersecting && grid.count && fillPage(), { rootMargin: '900px 0px' }).observe($('more'));
function fillPage() {
  // On a very tall window one portion may not reach the sentinel.
  do grid.more(); while (state.tab === 'make' && $('more').getBoundingClientRect().top < innerHeight + 900 && grid.count < 480);
}

function showTab(tab, keepScroll) {
  state.tab = tab;
  $('tabMake').setAttribute('aria-selected', tab === 'make');
  $('tabSaved').setAttribute('aria-selected', tab === 'saved');
  $('tabSaved').textContent = `${T.saved}${state.saved.length ? ' ' + state.saved.length : ''}`;
  $('reroll').hidden = tab !== 'make';
  grid.clear();
  if (tab === 'make') fillPage();
  else for (const text of state.saved) { const r = Recipes.decode(text); grid.add(r, () => stage.open(r, [])); }
  $('empty').hidden = tab === 'make' || state.saved.length > 0;
  if (!keepScroll && matchMedia('(min-width: 821px)').matches) scrollTo(0, 0);
}
$('tabMake').onclick = () => showTab('make');
$('tabSaved').onclick = () => showTab('saved');
$('reroll').onclick = () => { state.seed = randomSeed(); showTab('make'); };

// ---- stage -------------------------------------------------------------------------------

let exporting = null;
const stage = {
  recipe: null, base: [], history: [], at: 0, version: 0, busy: false, ahead: null,

  open(recipe, base, push = true) {
    this.base = base;
    this.history = [recipe];
    this.at = 0;
    this.focused = document.activeElement;
    $('stage').hidden = false;
    $('stage').classList.remove('bare');
    document.body.classList.add('lock');
    if (push) history.pushState({ stage: true }, '', '#' + Recipes.code(recipe));
    this.show(recipe);
    $('stage').focus({ preventScroll: true });
  },
  close(pop) {
    if (!this.recipe) return;
    this.version++;
    if (canUndo) hideToast();
    this.recipe = null;
    this.busy = false;
    closePicker(true);
    if (document.fullscreenElement) document.exitFullscreen();
    $('stage').hidden = true;
    document.body.classList.remove('lock');
    if (!pop) { if (history.state?.stage) history.back(); else history.replaceState(null, '', location.pathname + location.search); }
    if (state.tab === 'saved') showTab('saved', true);
    this.focused?.focus?.({ preventScroll: true });
  },
  /** Replaces the current recipe: colours or sliders changed. */
  set(recipe, live) { this.history[this.at] = recipe; this.show(recipe, live); },
  show(recipe, live) {
    this.recipe = recipe;
    if (!live) {
      this.fill();
      history.replaceState(history.state, '', '#' + Recipes.code(recipe));
    }
    this.draw(live);
  },
  fill() {
    const r = this.recipe, solid = r.style === 'solid';
    $('stageTitle').textContent = T[r.style];
    $('love').setAttribute('aria-pressed', state.saved.includes(Recipes.encode(r)));
    $('code').value = Recipes.code(r);
    const without = r.colors.length > 1 && (i => {
      const base = this.base, before = this.recipe, colors = before.colors.filter((_, k) => k !== i), { shade, grain, dark } = before.tune;
      // A gradient of one colour is that colour.
      const plain = before.style === 'linear' && colors.length === 1 && { style: 'solid', tune: { ...NEUTRAL, shade, grain, dark } };
      this.base = colors;
      this.set({ ...before, ...plain, colors, paint: null });
      const after = this.recipe;
      toast(T.colorGone, () => { if (this.recipe === after) { this.base = base; this.set(before); } });
    });
    $('stageColors').replaceChildren(...r.colors.map((color, i) => swatch(color, at => {
      const before = this.recipe;
      const put = c => ({ ...before, colors: before.colors.map((o, k) => k === i ? c : o), paint: null });
      pick(at, color, {
        live: c => this.set(put(c), true),
        cancel: () => this.set(before),
        done: c => { keep(c); fillColors(); this.base = put(c).colors; this.set(put(c)); },
        // The picker has been trying colours on: start from the picture as it was.
        remove: without && (() => { this.recipe = before; without(i); }),
      });
    })));
    if (r.colors.length < MAX_COLORS) $('stageColors').append(addButton(at => this.add(at)));
    $('prev').hidden = solid || this.at === 0;
    $('next').hidden = $('another').hidden = solid;
    for (const [key, s] of Object.entries(sliders)) {
      s.input.value = s.from(r.tune[key]);
      s.label.hidden = solid && !['dark', 'shade', 'grain'].includes(key) || key === 'angle' && !!r.tune.mirror;
    }
    const keys = r.style === 'linear' ? [['mirror', 'mirror']] : CELLS.includes(r.style) ? [['smooth', 'smooth']] : [];
    toggles($('stageToggles'), keys, r.tune, (key, v) => this.set({ ...this.recipe, tune: tuneFor(r.style, { ...this.recipe.tune, ...(key === 'mirror' && { old: 0 }), [key]: v }) }));
    // The same picture with spheres and without them.
    if (r.style === 'orbs' || r.style === 'curve') toggles($('stageToggles'), [['orbs', 'orbs']], { orbs: r.style === 'orbs' }, (_, v) => this.set({ ...this.recipe, style: v ? 'orbs' : 'curve' }));
    $('moveHint').hidden = solid;
    if (!solid && (r.tune.x || r.tune.y || r.tune.scale !== 1 || r.tune.angle)) {
      $('stageToggles').append(el('button', { textContent: T.reset, onclick: () => this.set({ ...this.recipe, tune: { ...this.recipe.tune, x: 0, y: 0, scale: 1, angle: 0, old: 0 } }) }));
    }
  },
  /** One more colour. With it a solid colour becomes a gradient, seen behind the picker right away. */
  add(at) {
    const before = this.recipe, first = Palettes.next(before.colors.at(-1));
    const from = before.style !== 'solid' ? before
      : { style: 'linear', seed: String(shortSeed(new Rng(randomSeed()))), tune: tuneFor('linear', { ...before.tune, mirror: state.wishes.mirror }) };
    const put = c => ({ ...from, colors: [...before.colors, c], paint: null });
    pick(at, first, {
      live: c => this.set(put(c), true),
      cancel: () => this.set(before),
      done: c => { keep(c); fillColors(); this.base = put(c).colors; this.set(put(c)); },
    });
    this.set(put(first), true);
  },
  /**
   * Place of the picture on this screen, in device pixels: the whole wallpaper, as large as fits.
   * Between pixels the browser would smear it, and the fine noise that hides colour steps would turn into ripples.
   */
  place() {
    const [W, H] = dimensions(), box = $('stage').getBoundingClientRect(), w = Math.round(box.width * px), h = Math.round(box.height * px), k = Math.min(w / W, h / H);
    // Same shape as the window: fill it instead of leaving hairlines.
    const [pw, ph] = Math.abs(W / H - w / h) < 0.004 ? [w, h] : [Math.round(W * k), Math.round(H * k)];
    return { w: pw, h: ph, left: Math.floor((w - pw) / 2), top: matchMedia('(max-width: 820px)').matches ? 0 : Math.floor((h - ph) / 2) };
  },
  async draw(live) {
    const mine = ++this.version, recipe = this.recipe, at = this.place(), big = $('big');
    const key = `${at.w}x${at.h}`;
    Object.assign(big.style, { width: at.w / px + 'px', height: at.h / px + 'px', left: at.left / px + 'px', top: at.top / px + 'px' });
    clearTimeout(this.sharpen);
    if (!live && this.ahead?.recipe === recipe && this.ahead.key === key && this.ahead.ready) {
      this.present(this.ahead.canvas);
      return this.prefetch();
    }
    this.busy = true;
    // While dragging: as many pixels as this machine manages in about one frame.
    const k = live ? this.detail : 1;
    const start = performance.now();
    if (live) {
      this.sharpen = setTimeout(() => this.recipe && this.draw(), 160);
      if (this.drafting) return;   // the one being drawn will be on screen in a moment
    }
    // Separate canvases: an exact picture may start before the last draft is done.
    const canvas = live ? this.rough ||= el('canvas') : this.scratch ||= el('canvas');
    canvas.width = Math.max(1, Math.round(at.w * k)); canvas.height = Math.max(1, Math.round(at.h * k));
    try {
      if (live) {
        // Drafts always finish: under a moving pointer every one of them is already outdated.
        this.drafting = true;
        try { await engine.draw(recipe, canvas); } finally { this.drafting = false; }
        this.detail = clamp(this.detail * clamp(Math.sqrt(16 / Math.max(performance.now() - start, 1)), 0.6, 1.3), 0.2, 1);
        if (this.recipe && this.exact < mine) this.present(canvas);
      } else if (await engine.draw(recipe, canvas, () => mine === this.version)) {
        this.exact = mine;
        this.present(canvas);
        this.prefetch();
      }
    } catch (e) { console.error(e); this.busy = false; if (!engine.lost) toast(T.drawFailed); }
  },
  detail: 0.5, exact: 0,
  present(canvas) {
    const big = $('big');
    if (big.width !== canvas.width || big.height !== canvas.height) { big.width = canvas.width; big.height = canvas.height; }
    big.getContext('2d', { alpha: false }).drawImage(canvas, 0, 0);
  },
  upcoming() {
    const r = this.recipe, base = this.base.length ? this.base : r.colors, tune = JSON.stringify(r.tune);
    // The palette stays, and as long as it came from a seed the code stays short.
    const paint = this.base.length ? null : Recipes.paintOf(r);
    const a = this.ahead;
    if (a && a.from === r.style && a.base === base.join() && a.tune === tune) return a;
    return this.ahead = { from: r.style, base: base.join(), tune, recipe: Recipes.create(r.style, base, shortSeed(new Rng(randomSeed())), { ...r.tune, x: 0, y: 0, old: 0 }, paint) };
  },
  /** Draws the next variant in advance, so the arrow key answers at once. */
  async prefetch() {
    this.busy = false;
    if (this.recipe.style === 'solid' || this.at < this.history.length - 1 || exporting) return;
    const mine = this.version, a = this.upcoming(), { w, h } = this.place();
    if (a.ready && a.key === `${w}x${h}`) return;
    a.canvas = el('canvas', { width: w, height: h });
    a.key = `${w}x${h}`;
    try { a.ready = await engine.draw(a.recipe, a.canvas, () => mine === this.version); } catch (e) { console.error(e); }
  },
  next(fresh) {
    if (this.recipe.style === 'solid') return;
    if (fresh) this.at = this.history.length - 1;
    if (this.at === this.history.length - 1) this.history.push(this.upcoming().recipe);
    this.show(this.history[++this.at]);
    if (this.ahead?.recipe === this.recipe) this.ahead = null;
  },
  previous() { if (this.at > 0) this.show(this.history[--this.at]); },
};

const slider = (key, from, to, neutral) => {
  const input = el('input', { type: 'range', min: 0, max: 1000, id: 'tune-' + key });
  const label = el('label', {}, el('span', { textContent: T[key] }), input);
  input.oninput = () => {
    const v = Math.abs(input.value / 1000 - neutral) < 0.02 ? neutral : input.value / 1000;
    stage.set({ ...stage.recipe, tune: tidy({ ...stage.recipe.tune, [key]: to(v), ...(['scale', 'angle'].includes(key) && { old: 0 }) }) }, true);
  };
  input.onchange = () => stage.set(stage.recipe);
  input.ondblclick = () => stage.set({ ...stage.recipe, tune: { ...stage.recipe.tune, [key]: NEUTRAL[key] } });
  $('tune').append(label);
  return { input, label, from };
};
const sliders = {
  // Logarithmic: the middle of the track means "unchanged".
  scale: slider('scale', v => 1000 * (Math.log(v) / Math.log(3) / 2 + 0.5), v => 3 ** ((v - 0.5) * 2), 0.5),
  angle: slider('angle', v => 1000 * (v / 360 + 0.5), v => (v - 0.5) * 360, 0.5),
  contrast: slider('contrast', v => 500 * v, v => v * 2, 0.5),
  dark: slider('dark', v => 1000 * v, v => v, 0),
  shade: slider('shade', v => 1000 * v, v => v, 0),
  grain: slider('grain', v => 1000 * v, v => v, 0),
};

$('next').onclick = () => stage.next();
$('prev').onclick = () => stage.previous();
$('another').onclick = () => stage.next(true);
$('recolor').onclick = () => {
  const r = stage.recipe;
  stage.base = [];
  stage.set(Recipes.create(r.style, [], r.seed, r.tune, shortSeed(new Rng(randomSeed()))));
};
$('close').onclick = () => stage.close();
$('love').onclick = () => {
  const text = Recipes.encode(stage.recipe);
  state.saved = state.saved.includes(text) ? state.saved.filter(s => s !== text) : [text, ...state.saved];
  save('saved', state.saved);
  $('love').setAttribute('aria-pressed', state.saved.includes(text));
  $('tabSaved').textContent = `${T.saved}${state.saved.length ? ' ' + state.saved.length : ''}`;
};
$('link').onclick = async () => {
  try { await navigator.clipboard.writeText(location.href); toast(T.linkCopied); } catch { prompt(T.copyLink, location.href); }
};
$('code').onchange = () => {
  const r = Recipes.read($('code').value);
  if (!r) { toast(T.codeBad); $('code').value = Recipes.code(stage.recipe); return; }
  stage.base = [];
  stage.set(r);
};
$('code').onkeydown = e => { if (e.key === 'Enter') $('code').blur(); };
$('code').onfocus = () => $('code').select();
$('copyCode').onclick = async () => {
  const code = Recipes.code(stage.recipe);
  try { await navigator.clipboard.writeText(code); toast(T.codeCopied); } catch { prompt(T.copyCode, code); }
};
$('full').onclick = () => document.fullscreenElement ? document.exitFullscreen() : $('stage').requestFullscreen?.();
document.addEventListener('fullscreenchange', () => $('stage').classList.toggle('bare', !!document.fullscreenElement));

// Moving the picture by hand: one pointer drags, two also zoom and turn, the wheel zooms.
const hand = {
  points: new Map(), last: null, moved: 0, resting: 0,
  /** Middle of the pointers in picture units from its centre, then their distance and direction. */
  read() {
    const box = $('big').getBoundingClientRect(), unit = Math.min(box.width, box.height), p = [...this.points.values()];
    const at = (x, y) => [(x - box.left - box.width / 2) / unit, (y - box.top - box.height / 2) / unit];
    const [a, b = a] = p.map(q => at(...q));
    return { x: (a[0] + b[0]) / 2, y: (a[1] + b[1]) / 2, span: Math.hypot(b[0] - a[0], b[1] - a[1]), turn: Math.atan2(b[1] - a[1], b[0] - a[0]), n: p.length };
  },
  /** Whatever is under `from` ends up under `to`, `zoom` times larger and turned by `turn`. */
  apply(from, to, zoom, turn) {
    const r = stage.recipe, t = r.tune;
    if (r.style === 'solid') return;
    if (t.mirror) turn = 0;
    const scale = clamp(t.scale * zoom, 1 / 3, 3), k = scale / t.scale, c = Math.cos(turn) * k, s = Math.sin(turn) * k;
    const dx = from.x - t.x, dy = from.y - t.y;
    let angle = t.angle + turn / DEG;
    angle -= 360 * Math.round(angle / 360);
    stage.set({ ...r, tune: tuneFor(r.style, { ...t, old: 0, scale, angle, x: clamp(to.x - (c * dx - s * dy), -5, 5), y: clamp(to.y - (s * dx + c * dy), -5, 5) }) }, true);
  },
  rest() {
    clearTimeout(this.resting);
    if (stage.recipe) stage.set({ ...stage.recipe, tune: tidy(stage.recipe.tune) });
  },
};
$('view').onpointerdown = e => {
  if (e.button) return;
  $('view').setPointerCapture(e.pointerId);
  if (!hand.points.size) hand.moved = 0;
  hand.points.set(e.pointerId, [e.clientX, e.clientY]);
  hand.last = hand.read();
};
$('view').onpointermove = e => {
  const old = hand.points.get(e.pointerId);
  if (!old || !stage.recipe) return;
  hand.moved += Math.hypot(e.clientX - old[0], e.clientY - old[1]);
  hand.points.set(e.pointerId, [e.clientX, e.clientY]);
  if (hand.moved < 6) return;
  const now = hand.read(), two = now.n > 1 && hand.last.span > 0.02 && now.span > 0.02;
  hand.apply(hand.last, now, two ? now.span / hand.last.span : 1, two ? now.turn - hand.last.turn : 0);
  hand.last = now;
};
$('view').onpointerup = $('view').onpointercancel = e => {
  if (!hand.points.delete(e.pointerId)) return;
  if (hand.points.size) { hand.last = hand.read(); return; }
  if (hand.moved >= 6) hand.rest();
  else if (e.type === 'pointerup') $('stage').classList.toggle('bare');
};
$('view').addEventListener('wheel', e => {
  e.preventDefault();
  if (!stage.recipe || hand.points.size || e.deltaY === 0) return;
  hand.points.set('wheel', [e.clientX, e.clientY]);
  const at = hand.read();
  hand.points.clear();
  // Lines on some mice, pixels on others.
  hand.apply(at, at, Math.exp(-clamp(e.deltaMode ? e.deltaY * 30 : e.deltaY, -120, 120) * 0.0012), 0);
  clearTimeout(hand.resting);
  hand.resting = setTimeout(() => hand.rest(), 250);
}, { passive: false });
let resizing;
addEventListener('resize', () => { px = devicePixelRatio || 1; clearTimeout(resizing); resizing = setTimeout(() => { if (stage.recipe) stage.draw(); grid.redraw(); }, 150); });

$('format').value = state.format === 'jpeg' ? 'jpeg' : 'png';
$('format').onchange = e => { state.format = e.target.value; save('format', state.format); };
$('download').onclick = download;
async function download() {
  if (exporting) { exporting.stop = true; return; }
  const job = exporting = { stop: false }, recipe = stage.recipe, [w, h] = dimensions(), type = $('format').value;
  const progress = p => { $('download').style.setProperty('--done', p); $('downloadText').textContent = `${T.cancel} (${Math.round(p * 100)}%)`; };
  progress(0);
  try {
    const blob = await engine[type](recipe, w, h, progress, () => !job.stop);
    if (blob) {
      const url = URL.createObjectURL(blob);
      const a = el('a', { href: url, download: `wallbrew_${recipe.style}_${Recipes.code(recipe)}_${w}x${h}.${type === 'png' ? 'png' : 'jpg'}` });
      document.body.append(a); a.click(); a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 60000);
      toast(`${T.savedAs}: ${w}×${h}, ${(blob.size / 1e6).toFixed(1)} ${T.mb}`);
    }
  } catch (e) { console.error(e); toast(T.failed); }
  exporting = null;
  $('download').style.removeProperty('--done');
  fillSizes();
}

addEventListener('keydown', e => {
  if (!$('picker').hidden) { if (e.key === 'Escape') closePicker(); return; }
  if (!stage.recipe || e.ctrlKey || e.metaKey || e.altKey) return;
  const field = e.target.matches('input, select');
  if (e.key === 'Escape') stage.close();
  else if (field) return;
  else if (e.key === 'ArrowRight') stage.next();
  else if (e.key === 'ArrowLeft') stage.previous();
  else if (e.code === 'KeyH') $('stage').classList.toggle('bare');
  else if (e.code === 'KeyD') download();
  else if (e.code === 'KeyF') $('full').click();
  else return;
  e.preventDefault();
});
// Keep Tab inside the open dialog.
addEventListener('focusin', e => {
  const box = !$('picker').hidden ? $('picker') : stage.recipe ? $('stage') : null;
  if (box && !box.contains(e.target) && !$('toast').contains(e.target)) box.focus({ preventScroll: true });
});
addEventListener('popstate', () => {
  const r = Recipes.read(location.hash);
  if (!r) stage.close(true); else if (!stage.recipe) stage.open(r, [], false); else { stage.history = [r]; stage.at = 0; stage.show(r); }
});

// ---- picker ------------------------------------------------------------------------------

let picking = null;
function pick(anchor, color, { live, done, cancel, remove }) {
  closePicker();
  const hsv = hexToHsv(color);
  picking = { color, hsv, live, done, cancel };
  $('picker').hidden = false;
  $('stage').classList.toggle('picking', !!live);
  const box = anchor.getBoundingClientRect(), size = $('picker').getBoundingClientRect();
  $('picker').style.left = clamp(box.left, 8, innerWidth - size.width - 8) + 'px';
  $('picker').style.top = clamp(box.bottom + 8, 8, Math.max(8, innerHeight - size.height - 8)) + 'px';
  $('pickRemove').hidden = !remove;
  $('pickRemove').parentNode.style.gridTemplateColumns = remove ? '' : '1fr';
  $('pickRemove').onclick = () => { picking = null; closePicker(); remove(); };
  drawPicker(true);
  $('picker').focus({ preventScroll: true });
}
function closePicker(silent) {
  const p = picking;
  picking = null;
  $('picker').hidden = true;
  $('stage').classList.remove('picking');
  if (p && !silent) p.cancel?.();
}
function choose(color, hsv) {
  if (!picking) return;
  picking.color = color;
  if (hsv) picking.hsv = hsv;
  else { const old = picking.hsv; picking.hsv = hexToHsv(color); if (!picking.hsv[1]) picking.hsv[0] = old[0]; }
  drawPicker(document.activeElement !== $('hex') || !!hsv);
  picking.live?.(color);
}
function drawPicker(text) {
  const { color, hsv: [h, s, v] } = picking;
  $('sv').style.setProperty('--h', h);
  Object.assign($('sv').firstElementChild.style, { left: s * 100 + '%', top: (1 - v) * 100 + '%' });
  $('hue').firstElementChild.style.left = `calc(12px + (100% - 24px) * ${h / 360})`;
  $('sample').style.background = color;
  if (text) $('hex').value = color;
  const [, c, hue] = hexToLch(color);
  [...$('shades').children].forEach((b, i) => { b.title = lchToHex(0.14 + i * 0.115, c, hue); b.style.background = b.title; b.setAttribute('aria-label', b.title); });
}
for (let i = 0; i < 8; i++) $('shades').append(el('button', { onclick: e => { $('hex').blur(); choose(e.currentTarget.title); $('hex').value = picking.color; } }));
const drag = (id, move) => {
  const box = $(id), on = e => {
    const r = box.getBoundingClientRect();
    move(clamp((e.clientX - r.left) / r.width, 0, 1), clamp((e.clientY - r.top) / r.height, 0, 1), r.width);
  };
  box.onpointerdown = e => { box.setPointerCapture(e.pointerId); $('hex').blur(); on(e); };
  box.onpointermove = e => { if (e.buttons) on(e); };
};
drag('sv', (x, y) => { const h = picking.hsv[0]; choose(hsvToHex(h, x, 1 - y), [h, x, 1 - y]); });
drag('hue', (x, _, w) => { const [, s, v] = picking.hsv, h = 359.9 * clamp((x * w - 12) / (w - 24), 0, 1); choose(hsvToHex(h, s, v), [h, s, v]); });
$('hex').oninput = () => { const s = $('hex').value.replace('#', ''); if (s.length === 6 && parseHex(s)) choose(parseHex(s)); };
$('hex').onkeydown = e => { if (e.key === 'Enter') { const c = parseHex($('hex').value); if (c) choose(c); $('pickDone').click(); } };
$('pickDone').onclick = () => { const p = picking; picking = null; closePicker(); p?.done(p.color); };
addEventListener('pointerdown', e => { if (picking && !$('picker').contains(e.target)) { e.stopPropagation(); $('pickDone').click(); } }, true);
if ('EyeDropper' in window) {
  $('eye').hidden = false;
  $('eye').onclick = async () => { try { const c = parseHex((await new EyeDropper().open()).sRGBHex); $('hex').blur(); if (c) choose(c); } catch { /* cancelled */ } };
}

// ---- start -------------------------------------------------------------------------------

fillColors();
fillStyles();
fillWishes();
fillSizes();
showTab('make');
const linked = Recipes.read(location.hash);
if (linked) stage.open(linked, [], false);
}
