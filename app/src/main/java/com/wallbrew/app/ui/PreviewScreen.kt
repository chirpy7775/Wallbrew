package com.wallbrew.app.ui

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.util.LruCache
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import com.wallbrew.app.Palettes
import com.wallbrew.app.R
import com.wallbrew.app.Recipe
import com.wallbrew.app.Renderer
import com.wallbrew.app.Rng
import com.wallbrew.app.Style
import com.wallbrew.app.Tune
import com.wallbrew.app.Wallpapers
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** The wallpaper at full size. Swipe for another variant, tap to hide the controls. */
@SuppressLint("ViewConstructor")
class PreviewScreen(main: MainActivity, private val route: Route.Preview) : Screen(main) {
    private val size = Wallpapers.screenSize(main)
    @Volatile private var version = 0
    private var shown = 0
    private var live = false
    private var ahead: Pair<List<Int>, Recipe>? = null
    private val full = LruCache<Recipe, Bitmap>(3)
    private var busy = false
    /** How far the row of colours is scrolled; it is rebuilt after every change. */
    private var colorsAt = 0
    private val sharpen = Runnable { draw() }
    private val image = ImageView(main).apply { scaleType = ImageView.ScaleType.FIT_XY }
    private val panel = main.column {
        background = main.rounded(0xF01A1A1E.toInt(), 28)
        setPadding(dp(12), dp(8), dp(12), dp(12))
        isClickable = true
    }

    private var recipe: Recipe
        get() = route.recipes[route.index]
        set(v) { route.recipes[route.index] = v }
    private val solid get() = recipe.style == Style.SOLID

    init {
        addView(image, LayoutParams(MATCH, MATCH))
        addView(panel, LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        val gestures = GestureDetector(main, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                return true
            }
            override fun onFling(a: MotionEvent?, b: MotionEvent, vx: Float, vy: Float): Boolean {
                if (route.tuning || hand.used) return false
                if (abs(vx) < abs(vy) * 1.3f) return false
                if (vx < 0) next() else previous()
                return true
            }
        })
        @SuppressLint("ClickableViewAccessibility")
        image.setOnTouchListener { _, e ->
            hand.touch(e)
            gestures.onTouchEvent(e)
        }
        fill()
    }

    /**
     * Moves the picture itself: two fingers drag, zoom and turn it at any time,
     * one finger drags it while the settings are open (otherwise it swipes to the next variant).
     */
    private val hand = object {
        /** This touch has moved the picture, so it is neither a tap nor a swipe. */
        var used = false
        private val slop = ViewConfiguration.get(main).scaledTouchSlop
        private val unit = minOf(size.x, size.y).toFloat()
        private var fingers = 0
        private var x = 0f
        private var y = 0f
        private var span = 0f
        private var turn = 0f
        private var startX = 0f
        private var startY = 0f

        /** Middle of the fingers in picture units from its centre, their distance and direction. */
        private fun read(e: MotionEvent, skip: Int = -1) {
            val at = (0 until e.pointerCount).filter { it != skip }.take(2)
            fingers = at.size
            if (at.isEmpty()) return
            val a = at.first()
            val b = at.last()
            x = ((e.getX(a) + e.getX(b)) / 2 - size.x / 2f) / unit
            y = ((e.getY(a) + e.getY(b)) / 2 - size.y / 2f) / unit
            span = hypot(e.getX(b) - e.getX(a), e.getY(b) - e.getY(a)) / unit
            turn = atan2(e.getY(b) - e.getY(a), e.getX(b) - e.getX(a))
        }

        fun touch(e: MotionEvent) {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { used = false; read(e); startX = x; startY = y }
                MotionEvent.ACTION_POINTER_DOWN -> read(e)
                MotionEvent.ACTION_POINTER_UP -> read(e, e.actionIndex)
                MotionEvent.ACTION_MOVE -> move(e)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (used) {
                    recipe = recipe.copy(tune = recipe.tune.tidy())
                    fill(); draw()
                }
            }
        }

        private fun move(e: MotionEvent) {
            if (solid || fingers < 2 && !used && !route.tuning) return
            val (x0, y0) = x to y
            val (span0, turn0) = span to turn
            if (!used && fingers < 2) {
                read(e)
                if (hypot(x - startX, y - startY) * unit < slop) return
                used = true
                return
            }
            read(e)
            used = true
            val t = recipe.tune
            val two = fingers > 1 && span > 0.02f && span0 > 0.02f
            val scale = if (two) (t.scale * span / span0).coerceIn(1 / 3f, 3f) else t.scale
            val angle = if (two && !t.mirror) turn - turn0 else 0f
            // Whatever was between the fingers stays there.
            val c = cos(angle) * scale / t.scale
            val s = sin(angle) * scale / t.scale
            val dx = x0 - t.x
            val dy = y0 - t.y
            val degrees = t.angle + Math.toDegrees(angle.toDouble()).toFloat()
            tune(t.copy(
                scale = scale, angle = degrees - 360 * Math.round(degrees / 360),
                x = (x - (c * dx - s * dy)).coerceIn(-5f, 5f), y = (y - (s * dx + c * dy)).coerceIn(-5f, 5f), old = false,
            ))
        }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); draw() }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(sharpen)
        version++
    }

    override fun insets(top: Int, bottom: Int) {
        (panel.layoutParams as FrameLayout.LayoutParams).setMargins(dp(10), 0, dp(10), bottom + dp(10))
        panel.requestLayout()
    }

    /** Only the newest request is drawn; older ones are skipped. */
    private fun draw(divider: Int = 1) {
        removeCallbacks(sharpen)
        val mine = ++version
        val r = recipe
        if (divider == 1) {
            full[r]?.let { shown = mine; live = false; image.setImageBitmap(it); return prefetch() }
            // Something close to the result at once, the exact picture a moment later.
            if (!live) ThumbView.ready(r)?.let(image::setImageBitmap)
        }
        Renderer.get(main).render(r, size.x / divider, size.y / divider, 5, { mine == version }) { bitmap ->
            if (bitmap == null) return@render main.say(R.string.render_failed)
            if (divider == 1) full.put(r, bitmap)
            // Under a moving finger every result is already outdated; show it anyway if it is
            // newer than what is on screen, otherwise nothing would move until the finger stops.
            if (mine < shown) return@render
            shown = mine
            image.setImageBitmap(bitmap)
            if (divider == 1 && mine == version) { live = false; prefetch() }
        }
    }

    /** Draws the variant behind the next swipe in advance, so the swipe itself is instant. */
    private fun prefetch() {
        if (solid || !isAttachedToWindow) return
        val mine = version
        val next = route.recipes.getOrNull(route.index + 1) ?: upcoming()
        if (full[next] != null) return
        Renderer.get(main).render(next, size.x, size.y, 0, { mine == version }) { if (it != null) full.put(next, it) }
    }

    /** The variant that comes after the last one; decided early so it can be drawn early. */
    private fun upcoming(): Recipe {
        // Random mode keeps the current palette; a new one is a separate button.
        val base = route.base.ifEmpty { recipe.colors }
        val tune = recipe.tune.copy(x = 0f, y = 0f, old = false)
        ahead?.takeIf { it.first == base && it.second.style == recipe.style && it.second.tune == tune }?.let { return it.second }
        // As long as the palette came from a seed, the code stays short.
        val paint = if (route.base.isEmpty()) recipe.paintOf() else null
        return Recipe.create(recipe.style, base, Rng(Random.nextLong()).shortSeed(), tune, paint).also { ahead = base to it }
    }

    /** While a finger is moving: a quick half-size picture, then the exact one when it rests. */
    private fun drawLive() {
        live = true
        draw(2)
        postDelayed(sharpen, 160)
    }

    private fun next() {
        if (solid) return
        if (route.index == route.recipes.lastIndex) {
            route.recipes += upcoming()
            ahead = null
            if (route.recipes.size > 40) route.recipes.removeAt(0)
        }
        route.index = (route.index + 1).coerceAtMost(route.recipes.lastIndex)
        fill(); draw()
    }

    private fun previous() {
        if (route.index == 0) return
        route.index--
        fill(); draw()
    }

    private fun recolor() {
        recipe = Recipe.create(recipe.style, emptyList(), recipe.seed, recipe.tune, Rng(Random.nextLong()).shortSeed())
        route.base = emptyList()
        fill(); draw()
    }

    private fun code() = CodeDialog(main, recipe) {
        recipe = it
        route.base = emptyList()
        fill(); draw()
    }.show()

    private fun tune(t: Tune) { recipe = recipe.copy(tune = t.forStyle(recipe.style)); drawLive() }

    private fun fill() {
        panel.removeAllViews()
        panel.addView(main.row {
            addView(main.icon(R.drawable.ic_back, R.string.back) { main.goBack() }, lp(dp(44), dp(44)))
            addView(main.column {
                addView(main.label(main.getString(recipe.style.title), 16, TEXT, true).apply { maxLines = 1 })
                addView(main.label(recipe.code(), 12, MUTED).apply {
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    typeface = android.graphics.Typeface.MONOSPACE
                })
                background = main.pressable(0, 12)
                contentDescription = main.getString(R.string.code)
                setOnClickListener { code() }
            }, lp(0, WRAP, 1f, l = dp(4)))
            val loved = main.store.isFavourite(recipe)
            addView(main.icon(if (loved) R.drawable.ic_heart_on else R.drawable.ic_heart, R.string.favourite) {
                main.store.toggleFavourite(recipe); fill()
            }, lp(dp(44), dp(44)))
            addView(main.icon(R.drawable.ic_save, R.string.save_image) {
                Wallpapers.export(main, recipe) { ok -> main.say(if (ok) R.string.save_done else R.string.save_failed) }
            }, lp(dp(44), dp(44)))
            addView(main.icon(R.drawable.ic_tune, R.string.tune, if (route.tuning) CARD_HI else 0) {
                route.tuning = !route.tuning; fill()
            }, lp(dp(44), dp(44)))
        }, lp(MATCH, WRAP))

        panel.addView(main.row {
            addView(FrameLayout(main).apply {
                // The plus follows the last colour; when they do not fit, the colours scroll and it stays in sight.
                addView(main.row {
                    addView(main.hscroll(main.row {
                        recipe.colors.forEachIndexed { i, c -> addView(main.swatch(c) { edit(i) }, lp(dp(40), dp(40), r = dp(8))) }
                    }).apply {
                        // The fading edge tells that there are more colours than fit.
                        isHorizontalFadingEdgeEnabled = true
                        setFadingEdgeLength(dp(28))
                        val at = colorsAt
                        addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
                                removeOnLayoutChangeListener(this)
                                scrollTo(at, 0)
                                setOnScrollChangeListener { _, x, _, _, _ -> colorsAt = x }
                            }
                        })
                    }, lp(WRAP, WRAP, 1f))
                    if (recipe.colors.size < Recipe.MAX_COLORS) {
                        addView(main.icon(R.drawable.ic_plus, R.string.add_color, CARD_HI) { add() }, lp(dp(40), dp(40)))
                    }
                }, FrameLayout.LayoutParams(WRAP, WRAP))
            }, lp(0, WRAP, 1f))
            if (solid || !route.picked) {
                addView(main.icon(R.drawable.ic_palette, R.string.other_colors, CARD_HI) { recolor() }, lp(dp(48), dp(48), l = dp(8)))
            }
            if (solid || route.picked) addView(main.pill(main.getString(R.string.make_pattern)) {
                main.open(Route.Variants(recipe.colors, "all", Random.nextLong()))
            }, lp(WRAP, dp(48), l = dp(8)))
            if (!solid) addView(main.icon(R.drawable.ic_dice, R.string.another_variant, CARD_HI) {
                route.index = route.recipes.lastIndex; next()
            }, lp(dp(64), dp(48), l = dp(8)))
        }, lp(MATCH, WRAP, t = dp(6)))

        if (route.tuning) sliders()

        panel.addView(main.row {
            listOf(
                R.string.target_home to Wallpapers.HOME,
                R.string.target_lock to Wallpapers.LOCK,
                R.string.target_both to (Wallpapers.HOME or Wallpapers.LOCK),
            ).forEachIndexed { i, (name, target) ->
                addView(main.pill(main.getString(name), if (i == 2) TEXT else CARD_HI, if (i == 2) BG else TEXT) {
                    if (!busy) { busy = true; main.setWallpaper(recipe, target) { busy = false } }
                }.apply { setPadding(dp(4), 0, dp(4), 0) }, lp(0, dp(50), 1f, l = if (i == 0) 0 else dp(8)))
            }
        }, lp(MATCH, WRAP, t = dp(12)))
    }

    private fun sliders() {
        val t = recipe.tune
        if (!solid) {
            // Scale is logarithmic so that the middle of the track means "unchanged".
            slider(R.string.scale, (Math.log(t.scale.toDouble()) / LOG3).toFloat() / 2 + 0.5f, 0.5f) {
                tune(recipe.tune.copy(scale = Math.exp((it - 0.5) * 2 * LOG3).toFloat(), old = false))
            }
            if (!t.mirror) slider(R.string.rotation, t.angle / 360f + 0.5f, 0.5f) { tune(recipe.tune.copy(angle = (it - 0.5f) * 360f, old = false)) }
            slider(R.string.contrast, t.contrast / 2f, 0.5f) { tune(recipe.tune.copy(contrast = it * 2f)) }
        }
        slider(R.string.dark, t.dark, 0f) { tune(recipe.tune.copy(dark = it)) }
        slider(R.string.shade, t.shade, 0f) { tune(recipe.tune.copy(shade = it)) }
        slider(R.string.grain, t.grain, 0f) { tune(recipe.tune.copy(grain = it)) }
        if (solid) return
        panel.addView(main.row {
            if (recipe.style == Style.LINEAR) addView(main.toggle(R.string.mirror, t.mirror, CARD_HI) { set(recipe.tune.copy(mirror = !recipe.tune.mirror, old = false)) }, lp(WRAP, dp(40), r = dp(8)))
            if (recipe.style.cells) addView(main.toggle(R.string.smooth, t.smooth, CARD_HI) { set(recipe.tune.copy(smooth = !recipe.tune.smooth)) }, lp(WRAP, dp(40), r = dp(8)))
            // The same picture with spheres and without them.
            val orbs = recipe.style == Style.ORBS
            if (orbs || recipe.style == Style.CURVE) addView(main.toggle(R.string.style_orbs, orbs, CARD_HI) {
                recipe = recipe.copy(style = if (orbs) Style.CURVE else Style.ORBS); fill(); draw()
            }, lp(WRAP, dp(40), r = dp(8)))
            if (t.x != 0f || t.y != 0f || t.scale != 1f || t.angle != 0f) addView(main.toggle(R.string.reset, false, CARD_HI) {
                set(recipe.tune.copy(x = 0f, y = 0f, scale = 1f, angle = 0f, old = false))
            }, lp(WRAP, dp(40)))
        }, lp(MATCH, WRAP, t = dp(6)))
        panel.addView(main.label(main.getString(R.string.move_hint), 12, MUTED), lp(MATCH, WRAP, t = dp(6)))
    }

    private fun set(t: Tune) { recipe = recipe.copy(tune = t.forStyle(recipe.style)); fill(); draw() }

    /** [neutral] is where the track snaps to, so "no change" is easy to hit again. */
    private fun slider(name: Int, value: Float, neutral: Float, change: (Float) -> Unit) {
        panel.addView(main.row {
            addView(main.label(main.getString(name), 13, MUTED), lp(dp(96), WRAP))
            addView(SeekBar(main).apply {
                max = 1000
                progress = (value * 1000).toInt()
                contentDescription = main.getString(name)
                progressTintList = ColorStateList.valueOf(TEXT)
                thumbTintList = ColorStateList.valueOf(TEXT)
                progressBackgroundTintList = ColorStateList.valueOf(MUTED)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) {
                        if (!user) return
                        val v = p / 1000f
                        change(if (abs(v - neutral) < 0.025f) neutral else v)
                        recipe = recipe.copy(tune = recipe.tune.tidy())
                    }
                    override fun onStartTrackingTouch(s: SeekBar) = Unit
                    override fun onStopTrackingTouch(s: SeekBar) = Unit
                })
            }, lp(0, dp(38), 1f))
        }, lp(MATCH, WRAP))
    }

    /** One more colour. With it a solid colour becomes a gradient, seen behind the picker right away. */
    private fun add() {
        val before = recipe
        val first = Palettes.next(before.colors.last())
        val gradient = before.copy(style = Style.LINEAR, seed = Rng(Random.nextLong()).shortSeed(), tune = before.tune.copy(mirror = main.store.wishes.mirror))
        val from = if (solid) gradient else before
        fun put(c: Int) { recipe = from.copy(colors = before.colors + c, paint = null) }
        panel.visibility = View.GONE
        put(first); drawLive()
        PickerDialog(
            main, first,
            live = { put(it); drawLive() },
            cancelled = { recipe = before; panel.visibility = View.VISIBLE; draw() },
            actions = listOf(R.string.add_color to { c ->
                put(c)
                if (before.style == Style.SOLID) route.picked = true
                route.base = recipe.colors; colorsAt = END; panel.visibility = View.VISIBLE; fill(); draw()
            }),
        ).show()
    }

    private fun edit(i: Int) {
        val before = recipe
        fun put(c: Int) { recipe = recipe.copy(colors = recipe.colors.toMutableList().also { it[i] = c }, paint = null) }
        val set = R.string.apply to { c: Int -> put(c); route.base = recipe.colors; panel.visibility = View.VISIBLE; fill(); draw() }
        val remove = R.string.delete to { _: Int ->
            recipe = before.copy(colors = before.colors.filterIndexed { k, _ -> k != i }, paint = null)
            // A gradient of one colour is that colour.
            if (recipe.style == Style.LINEAR && recipe.colors.size == 1) {
                recipe = recipe.copy(style = Style.SOLID, tune = Tune(shade = recipe.tune.shade, grain = recipe.tune.grain, dark = recipe.tune.dark))
            }
            route.base = recipe.colors; panel.visibility = View.VISIBLE; fill(); draw()
        }
        // The panel steps aside, so the wallpaper itself shows the colour as it changes.
        panel.visibility = View.GONE
        PickerDialog(
            main, recipe.colors[i],
            live = { put(it); drawLive() },
            cancelled = { recipe = before; panel.visibility = View.VISIBLE; draw() },
            actions = if (recipe.colors.size > 1) listOf(remove, set) else listOf(set),
        ).show()
    }

    private companion object {
        val LOG3 = Math.log(3.0)
        /** Farther than any row of colours goes: scrolling stops at its end. */
        const val END = 100_000
    }
}
