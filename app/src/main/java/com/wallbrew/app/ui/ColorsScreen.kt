package com.wallbrew.app.ui

import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import com.wallbrew.app.R
import com.wallbrew.app.Recipe
import com.wallbrew.app.Store
import com.wallbrew.app.Style
import com.wallbrew.app.Wallpapers
import com.wallbrew.app.hex
import kotlin.random.Random

/** Start screen: a grid of colours. Tap opens one, long press starts picking several. */
class ColorsScreen(main: MainActivity) : Screen(main) {
    private var colors = load()
    private val selected = ArrayList<Int>()
    val selecting get() = selected.isNotEmpty()

    private val title = main.label(main.getString(R.string.app_name), 26, TEXT, true)
    private val hint = main.label("", 13, MUTED)
    private val header = main.row {
        addView(main.column { addView(title); addView(hint) }, lp(0, WRAP, 1f))
        addView(main.icon(R.drawable.ic_heart, R.string.favourites) { main.open(Route.Saved(false)) }, lp(dp(48), dp(48)))
        addView(main.icon(R.drawable.ic_history, R.string.history) { main.open(Route.Saved(true)) }, lp(dp(48), dp(48)))
        addView(main.icon(R.drawable.ic_more, R.string.more, click = ::menu), lp(dp(48), dp(48)))
    }
    private val grid = GridView(main).apply {
        numColumns = 3
        horizontalSpacing = dp(10)
        verticalSpacing = dp(10)
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        selector = android.graphics.drawable.ColorDrawable(0)
    }
    private val random = main.pill(main.getString(R.string.random_wallpapers), TEXT, BG) {
        main.open(Route.Variants(emptyList(), "all", Random.nextLong()))
    }.apply { elevation = dp(6).toFloat() }
    private val bar = main.column {
        background = main.rounded(CARD, 28)
        elevation = dp(8).toFloat()
        setPadding(dp(12), dp(12), dp(12), dp(12))
        isClickable = true
    }

    private val adapter: BaseAdapter = object : BaseAdapter() {
        override fun getCount() = colors.size + 1
        override fun getItem(i: Int) = i
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View {
            val v = old as TextView? ?: main.label("", 13, TEXT, true).apply {
                gravity = Gravity.BOTTOM or Gravity.START
                setPadding(dp(12), dp(10), dp(10), dp(10))
                layoutParams = android.widget.AbsListView.LayoutParams(MATCH, dp(96))
            }
            if (i == 0) {
                v.text = main.getString(R.string.any_color)
                v.setTextColor(TEXT)
                v.background = main.pressable(CARD, 18, 0x33FFFFFF)
                v.contentDescription = v.text
                v.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_plus, 0, 0)
                v.setOnClickListener { addColor() }
                v.setOnLongClickListener(null)
                v.isLongClickable = false
                return v
            }
            val c = colors[i - 1]
            val order = selected.indexOf(c)
            v.setCompoundDrawables(null, null, null, null)
            v.text = if (order >= 0) "${order + 1}  ✓" else c.hex()
            v.contentDescription = c.hex()
            v.setTextColor(onColor(c))
            v.background = main.pressable(c, 18, 0x1FFFFFFF)
            v.foreground = if (order >= 0) main.rounded(0, 18).apply { setStroke(dp(4), TEXT) } else null
            v.setOnClickListener { tap(c) }
            v.setOnLongClickListener { v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); toggle(c); true }
            return v
        }
    }

    init {
        addView(main.column {
            addView(header, lp(MATCH, WRAP))
            addView(grid, lp(MATCH, 0, 1f))
        }, LayoutParams(MATCH, MATCH))
        addView(random, LayoutParams(WRAP, dp(52), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        addView(bar, LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        grid.adapter = adapter
        refresh()
    }

    private fun load() = main.store.palette

    override fun insets(top: Int, bottom: Int) {
        header.setPadding(dp(20), top + dp(10), dp(8), dp(12))
        grid.setPadding(dp(16), dp(4), dp(16), bottom + dp(90))
        (random.layoutParams as LayoutParams).bottomMargin = bottom + dp(18)
        (bar.layoutParams as LayoutParams).setMargins(dp(10), 0, dp(10), bottom + dp(10))
        requestLayout()
    }

    override fun resumed() { colors = load(); refresh() }

    override fun back(): Boolean {
        if (!selecting) return false
        selected.clear(); refresh()
        return true
    }

    private fun tap(c: Int) {
        if (selecting) return toggle(c)
        val recipe = Recipe(Style.SOLID, listOf(c), 1)
        if (main.store.instantSet) main.setWallpaper(recipe, Wallpapers.HOME or Wallpapers.LOCK)
        else main.open(Route.Preview(listOf(c), mutableListOf(recipe), 0))
    }

    private fun toggle(c: Int) {
        if (!selected.remove(c)) {
            if (selected.size == Recipe.MAX_COLORS) return main.say(R.string.max_colors)
            selected += c
        }
        refresh()
    }

    private fun addColor() = PickerDialog(
        main, colors.firstOrNull() ?: Store.defaults.first(),
        actions = listOf(
            R.string.keep to { c -> keep(c); if (selecting && c !in selected) toggle(c) },
            R.string.open to { c -> keep(c); tap(c) },
        ),
    ).show()

    private fun keep(c: Int) {
        main.store.keepColor(c)
        colors = load(); refresh()
    }

    private fun refresh() {
        adapter.notifyDataSetChanged()
        hint.text = main.getString(if (selecting) R.string.hint_select else R.string.hint_colors)
        random.visibility = if (selecting) View.GONE else View.VISIBLE
        bar.visibility = if (selecting) View.VISIBLE else View.GONE
        main.syncBack()
        if (!selecting) return
        bar.removeAllViews()
        bar.addView(main.row {
            selected.forEach { addView(View(main).apply { background = main.rounded(it, 14, 0x40FFFFFF) }, lp(dp(28), dp(28), r = dp(6))) }
            addView(View(main), lp(0, 1, 1f))
            addView(main.icon(R.drawable.ic_delete, R.string.delete) {
                main.store.deleteColors(selected)
                selected.clear(); colors = load(); refresh()
            }, lp(dp(44), dp(44)))
            addView(main.icon(R.drawable.ic_close, R.string.cancel) { back() }, lp(dp(44), dp(44)))
        }, lp(MATCH, WRAP))
        bar.addView(main.row {
            listOf(R.string.filter_all to "all", R.string.filter_gradients to "gradients", R.string.filter_patterns to "patterns", R.string.filter_volumes to "volumes")
                .forEachIndexed { i, (name, filter) ->
                    addView(main.pill(main.getString(name), if (i == 0) TEXT else CARD_HI, if (i == 0) BG else TEXT) {
                        main.open(Route.Variants(selected.toList(), filter, Random.nextLong()))
                    }.apply { setPadding(dp(6), 0, dp(6), 0) }, lp(WRAP, dp(48), 1f, l = if (i == 0) 0 else dp(8)))
                }
        }, lp(MATCH, WRAP, t = dp(10)))
    }

    private fun menu(anchor: View) = PopupMenu(main, anchor).run {
        menu.add(R.string.open_code).setOnMenuItemClickListener {
            CodeDialog(main) { main.open(Route.Preview(emptyList(), mutableListOf(it), 0)) }.show()
            true
        }
        menu.add(R.string.instant_set).apply {
            isCheckable = true
            isChecked = main.store.instantSet
            setOnMenuItemClickListener { main.store.instantSet = !main.store.instantSet; true }
        }
        if (main.store.deletedDefaults.isNotEmpty()) menu.add(R.string.restore_colors).setOnMenuItemClickListener {
            main.store.deletedDefaults = emptyList()
            colors = load(); refresh()
            true
        }
        show()
    }
}
