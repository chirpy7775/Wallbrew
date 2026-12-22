package dev.wallgen.ui

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.util.LruCache
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import dev.wallgen.Palettes
import dev.wallgen.R
import dev.wallgen.Recipe
import dev.wallgen.Renderer
import dev.wallgen.Rng
import dev.wallgen.Style
import dev.wallgen.Tune
import dev.wallgen.Wallpapers
import kotlin.math.abs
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
                if (abs(vx) < abs(vy) * 1.3f) return false
                if (vx < 0) next() else previous()
                return true
            }
        })
        @SuppressLint("ClickableViewAccessibility")
        image.setOnTouchListener { _, e -> gestures.onTouchEvent(e) }
        fill()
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
        ahead?.takeIf { it.first == base && it.second.style == recipe.style && it.second.tune == recipe.tune }?.let { return it.second }
        return Recipe.create(recipe.style, base, Random.nextLong(), recipe.tune).also { ahead = base to it }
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
        val colors = Palettes.random(Rng(Random.nextLong()))
        recipe = recipe.copy(colors = if (solid) colors.take(1) else colors)
        route.base = recipe.colors
        fill(); draw()
    }

    private fun tune(t: Tune) { recipe = recipe.copy(tune = t); drawLive() }

    private fun fill() {
        panel.removeAllViews()
        panel.addView(main.row {
            addView(main.icon(R.drawable.ic_back, R.string.back) { main.goBack() }, lp(dp(44), dp(44)))
            addView(main.label(main.getString(recipe.style.title), 16, TEXT, true).apply { maxLines = 1 }, lp(0, WRAP, 1f, l = dp(4)))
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
            addView(main.hscroll(main.row {
                recipe.colors.forEachIndexed { i, c -> addView(main.swatch(c) { edit(i) }, lp(dp(40), dp(40), r = dp(8))) }
            }), lp(0, WRAP, 1f))
            addView(main.icon(R.drawable.ic_palette, R.string.other_colors, CARD_HI) { recolor() }, lp(dp(48), dp(48), l = dp(8)))
            if (solid) addView(main.pill(main.getString(R.string.make_pattern)) {
                main.open(Route.Variants(recipe.colors, "all", Random.nextLong()))
            }, lp(WRAP, dp(48), l = dp(8)))
            else addView(main.icon(R.drawable.ic_dice, R.string.another_variant, CARD_HI) {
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
                tune(recipe.tune.copy(scale = Math.exp((it - 0.5) * 2 * LOG3).toFloat()))
            }
            slider(R.string.rotation, t.angle / 360f + 0.5f, 0.5f) { tune(recipe.tune.copy(angle = (it - 0.5f) * 360f)) }
            slider(R.string.contrast, t.contrast / 2f, 0.5f) { tune(recipe.tune.copy(contrast = it * 2f)) }
        }
        slider(R.string.shade, t.shade, 0f) { tune(recipe.tune.copy(shade = it)) }
        slider(R.string.grain, t.grain, 0f) { tune(recipe.tune.copy(grain = it)) }
    }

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
                    }
                    override fun onStartTrackingTouch(s: SeekBar) = Unit
                    override fun onStopTrackingTouch(s: SeekBar) = Unit
                })
            }, lp(0, dp(38), 1f))
        }, lp(MATCH, WRAP))
    }

    private fun edit(i: Int) {
        val before = recipe
        fun put(c: Int) { recipe = recipe.copy(colors = recipe.colors.toMutableList().also { it[i] = c }) }
        val set = R.string.apply to { c: Int -> put(c); route.base = recipe.colors; panel.visibility = View.VISIBLE; fill(); draw() }
        val remove = R.string.delete to { _: Int ->
            recipe = before.copy(colors = before.colors.filterIndexed { k, _ -> k != i })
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

    private companion object { val LOG3 = Math.log(3.0) }
}
