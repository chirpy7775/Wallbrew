package com.wallbrew.app.ui

import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.TextView
import com.wallbrew.app.R
import com.wallbrew.app.Recipe
import com.wallbrew.app.Rng
import com.wallbrew.app.Style
import com.wallbrew.app.Tune
import com.wallbrew.app.Wallpapers
import kotlin.random.Random

/**
 * Endless grid of different wallpapers made from the chosen colours.
 * On the start screen ([home]) the colours are always random and the first row belongs to [HomeScreen].
 */
class VariantsScreen(main: MainActivity, private val route: Route.Variants, private val home: Boolean = false) : Screen(main) {
    private val ratio = Wallpapers.screenSize(main).let { it.y.toFloat() / it.x }
    private var count: Int = 30
    private val chips = main.row()
    private val palette = main.row()
    private val wishes = main.row()
    private var tune = main.store.wishes
    /** Symmetry exists for linear gradients only, so it is offered and used when they are chosen on their own. */
    private val symmetry get() = route.filter == Style.LINEAR.id
    private val grid = GridView(main).apply {
        numColumns = 3
        horizontalSpacing = dp(8)
        verticalSpacing = dp(8)
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        selector = android.graphics.drawable.ColorDrawable(0)
    }
    private val header = main.column {
        val dice = main.icon(R.drawable.ic_dice, R.string.more_variants, CARD_HI) { reroll() }
        val styles = main.hscroll(chips).apply { setPadding(dp(12), 0, dp(12), 0) }
        if (home) addView(main.row {
            addView(styles, lp(0, WRAP, 1f))
            addView(dice, lp(dp(48), dp(48), l = dp(8), r = dp(12)))
        }, lp(MATCH, WRAP, b = dp(4)))
        else {
            addView(main.row {
                addView(main.icon(R.drawable.ic_back, R.string.back) { main.goBack() }, lp(dp(48), dp(48)))
                addView(main.hscroll(palette), lp(0, WRAP, 1f))
                addView(dice, lp(dp(48), dp(48), l = dp(8), r = dp(12)))
            }, lp(MATCH, WRAP))
            addView(styles, lp(MATCH, WRAP, t = dp(8), b = dp(8)))
        }
        addView(main.hscroll(wishes).apply { setPadding(dp(12), 0, dp(12), 0) }, lp(MATCH, WRAP, b = dp(8)))
    }

    private val adapter: BaseAdapter = object : BaseAdapter() {
        override fun getCount(): Int = this@VariantsScreen.count
        override fun getItem(i: Int) = recipe(i)
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View =
            (old as ThumbView? ?: ThumbView(main, ratio)).apply {
                val r = recipe(i)
                show(r)
                setOnClickListener { main.open(Route.Preview(route.base, mutableListOf(r), 0)) }
            }
    }

    init {
        addView(main.column {
            addView(header, lp(MATCH, WRAP))
            addView(grid, lp(MATCH, 0, 1f))
        }, LayoutParams(MATCH, MATCH))
        count = maxOf(count, route.position + 30)
        grid.adapter = adapter
        grid.setSelection(route.position)
        grid.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(v: AbsListView, s: Int) = Unit
            override fun onScroll(v: AbsListView, first: Int, visible: Int, total: Int) {
                if (visible == 0) return
                route.position = first
                if (first + visible > total - 9) { count += 30; adapter.notifyDataSetChanged() }
            }
        })
        fillChips(); fillPalette(); fillWishes()
    }

    override fun insets(top: Int, bottom: Int) {
        header.setPadding(dp(4), if (home) 0 else top + dp(6), 0, 0)
        grid.setPadding(dp(12), dp(4), dp(12), bottom + dp(16))
    }

    /** The wishes may have been changed on another screen of this kind. */
    override fun resumed() {
        if (tune == main.store.wishes) return
        tune = main.store.wishes
        fillWishes(); reload()
    }

    /** Item [i] is a pure function of the grid seed, so scrolling back shows the same picture. */
    private fun recipe(i: Int): Recipe {
        val rng = Rng(route.seed + i * 7919L)
        val styles = Style.forFilter(route.filter)
        // Walk a shuffled deck so neighbours differ instead of repeating by chance.
        val deck = Rng(route.seed + i / styles.size)
        val order = styles.indices.toMutableList()
        for (k in order.size - 1 downTo 1) { val j = deck.int(k + 1); order[k] = order[j].also { order[j] = order[k] } }
        return Recipe.create(styles[order[i % styles.size]], route.base, rng.shortSeed(), if (symmetry) tune else tune.copy(mirror = false))
    }

    private fun reroll() {
        route.seed = Random.nextLong()
        reload()
    }

    private fun reload() {
        route.position = 0
        count = 30
        grid.smoothScrollBy(0, 0)   // stops a fling that is still running
        // setSelection(0) keeps a leftover pixel offset; a fresh adapter starts at the very top.
        grid.adapter = adapter
    }

    private fun fillChips() {
        chips.removeAllViews()
        val items = listOf("all" to R.string.filter_all, "gradients" to R.string.filter_gradients, "patterns" to R.string.filter_patterns, "volumes" to R.string.filter_volumes) +
            Style.forFilter("all").map { it.id to it.title }
        for ((id, name) in items) {
            val on = id == route.filter
            chips.addView(main.pill(main.getString(name), if (on) TEXT else CARD, if (on) BG else TEXT) {
                route.filter = id
                for (k in items.indices) paintChip(chips.getChildAt(k) as TextView, items[k].first == id)
                fillWishes(); reload()
            }.apply { minHeight = dp(40); setPadding(dp(16), 0, dp(16), 0) }, lp(WRAP, dp(40), r = dp(8)))
        }
        chips.post {
            val v = chips.getChildAt(items.indexOfFirst { it.first == route.filter }.coerceAtLeast(0))
            (chips.parent as View).scrollTo((v.left - dp(60)).coerceAtLeast(0), 0)
        }
    }

    /** What every new variant should be like. Remembered, and the colours and style stay as they are. */
    private fun fillWishes() {
        wishes.removeAllViews()
        fun add(name: Int, on: Boolean, flip: Tune.() -> Tune) = wishes.addView(main.toggle(name, on) {
            tune = tune.flip()
            main.store.wishes = tune
            fillWishes(); reload()
        }, lp(WRAP, dp(40), r = dp(8)))
        add(R.string.wish_dark, tune.dark > 0f) { copy(dark = 1f - dark) }
        if (symmetry) add(R.string.wish_mirror, tune.mirror) { copy(mirror = !mirror) }
        // Only when it can change something in the chosen styles.
        if (Style.forFilter(route.filter).any { it.cells }) add(R.string.smooth, tune.smooth) { copy(smooth = !smooth) }
    }

    private fun paintChip(v: TextView, on: Boolean) {
        v.background = main.pressable(if (on) TEXT else CARD, 24)
        v.setTextColor(if (on) BG else TEXT)
    }

    private fun fillPalette() {
        palette.removeAllViews()
        if (route.base.isEmpty()) {
            palette.addView(main.label(main.getString(R.string.random_colors), 17, TEXT, true), lp(l = dp(4), r = dp(12)))
        }
        route.base.forEachIndexed { i, c ->
            palette.addView(main.swatch(c) { edit(i) }, lp(dp(40), dp(40), r = dp(8)))
        }
        if (route.base.size < Recipe.MAX_COLORS) {
            palette.addView(main.icon(R.drawable.ic_plus, R.string.add_color, CARD_HI) { edit(-1) }, lp(dp(40), dp(40)))
        }
    }

    private fun edit(index: Int) {
        val old = route.base.getOrNull(index)
        val set = R.string.apply to { c: Int ->
            route.base = if (index < 0) route.base + c else route.base.toMutableList().also { it[index] = c }
            fillPalette(); reload()
        }
        val remove = R.string.delete to { _: Int ->
            route.base = route.base.filterIndexed { i, _ -> i != index }
            fillPalette(); reload()
        }
        PickerDialog(main, old ?: route.base.lastOrNull() ?: 0xFF3F6C8F.toInt(), actions = if (old != null) listOf(remove, set) else listOf(set)).show()
    }
}
