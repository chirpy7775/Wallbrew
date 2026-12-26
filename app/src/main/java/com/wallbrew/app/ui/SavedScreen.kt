package com.wallbrew.app.ui

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import com.wallbrew.app.R
import com.wallbrew.app.Recipe
import com.wallbrew.app.Wallpapers

/** Favourites and everything that was ever set as wallpaper. */
class SavedScreen(main: MainActivity, private val route: Route.Saved) : Screen(main) {
    private val ratio = Wallpapers.screenSize(main).let { it.y.toFloat() / it.x }
    private var items: List<Recipe> = emptyList()
    private val tabs = main.row()
    private val empty = main.label("", 15, MUTED).apply { gravity = Gravity.CENTER; setPadding(dp(40), 0, dp(40), 0) }
    private val grid = GridView(main).apply {
        numColumns = 3
        horizontalSpacing = dp(8)
        verticalSpacing = dp(8)
        clipToPadding = false
        isVerticalScrollBarEnabled = false
        selector = android.graphics.drawable.ColorDrawable(0)
    }
    private val header = main.row {
        addView(main.icon(R.drawable.ic_back, R.string.back) { main.goBack() }, lp(dp(48), dp(48)))
        addView(tabs, lp(0, WRAP, 1f))
    }
    private val adapter: BaseAdapter = object : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(i: Int) = items[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View =
            (old as ThumbView? ?: ThumbView(main, ratio)).apply {
                val r = items[i]
                show(r)
                setOnClickListener { main.open(Route.Preview(emptyList(), mutableListOf(r), 0)) }
            }
    }

    init {
        addView(empty, LayoutParams(MATCH, MATCH))
        addView(main.column {
            addView(header, lp(MATCH, WRAP))
            addView(grid, lp(MATCH, 0, 1f))
        }, LayoutParams(MATCH, MATCH))
        grid.adapter = adapter
        reload()
    }

    override fun insets(top: Int, bottom: Int) {
        header.setPadding(dp(4), top + dp(6), dp(12), dp(8))
        grid.setPadding(dp(12), dp(4), dp(12), bottom + dp(16))
    }

    override fun resumed() = reload()

    private fun reload() {
        items = if (route.history) main.store.history else main.store.favourites
        adapter.notifyDataSetChanged()
        empty.setText(if (route.history) R.string.empty_history else R.string.empty_favourites)
        empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        tabs.removeAllViews()
        for ((name, history) in listOf(R.string.favourites to false, R.string.history to true)) {
            val on = history == route.history
            tabs.addView(main.pill(main.getString(name), if (on) TEXT else CARD, if (on) BG else TEXT) {
                route.history = history; reload()
            }.apply { minHeight = dp(40) }, lp(WRAP, dp(40), r = dp(8)))
        }
    }
}
