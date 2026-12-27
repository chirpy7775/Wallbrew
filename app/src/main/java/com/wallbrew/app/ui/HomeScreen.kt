package com.wallbrew.app.ui

import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.PopupMenu
import com.wallbrew.app.R

/** Start screen with two sides: a feed of random wallpapers, and colours to make one's own from. */
class HomeScreen(main: MainActivity, private val route: Route.Home) : Screen(main) {
    private val random = VariantsScreen(main, route.feed, home = true)
    private val custom = ColorsScreen(main)
    private val randomTab = tab(R.string.home_random, false)
    private val customTab = tab(R.string.home_custom, true)
    private val bar = main.row {
        // Scrolls when large text leaves too little room; the buttons keep theirs.
        addView(main.hscroll(main.row {
            addView(randomTab, lp(WRAP, dp(48)))
            addView(customTab, lp(WRAP, dp(48)))
        }), lp(0, WRAP, 1f))
        addView(main.icon(R.drawable.ic_heart, R.string.favourites) { main.open(Route.Saved(false)) }, lp(dp(48), dp(48)))
        addView(main.icon(R.drawable.ic_history, R.string.history) { main.open(Route.Saved(true)) }, lp(dp(48), dp(48)))
        addView(main.icon(R.drawable.ic_more, R.string.more, click = ::menu), lp(dp(48), dp(48)))
    }

    init {
        addView(main.column {
            addView(bar, lp(MATCH, WRAP))
            addView(FrameLayout(main).apply {
                addView(random, LayoutParams(MATCH, MATCH))
                addView(custom, LayoutParams(MATCH, MATCH))
            }, lp(MATCH, 0, 1f))
        }, LayoutParams(MATCH, MATCH))
        show(route.custom)
    }

    private fun tab(name: Int, custom: Boolean) = main.label(main.getString(name), 22, TEXT, true).apply {
        gravity = Gravity.CENTER
        maxLines = 1
        setPadding(dp(8), 0, dp(8), 0)
        background = main.pressable(0, 24)
        setOnClickListener { show(custom) }
    }

    private fun show(custom: Boolean) {
        route.custom = custom
        random.visibility = if (custom) View.GONE else View.VISIBLE
        this.custom.visibility = if (custom) View.VISIBLE else View.GONE
        for ((tab, on) in listOf(randomTab to !custom, customTab to custom)) {
            tab.setTextColor(if (on) TEXT else FAINT)
            tab.isSelected = on
        }
        main.syncBack()
    }

    override fun insets(top: Int, bottom: Int) {
        bar.setPadding(dp(12), top + dp(6), dp(4), dp(4))
        random.insets(0, bottom)
        custom.insets(0, bottom)
    }

    override fun resumed() { random.resumed(); custom.resumed() }

    /** Back leads from the colours to the feed the app starts with. */
    override val usesBack get() = route.custom

    override fun back(): Boolean {
        if (!route.custom) return false
        if (!custom.back()) show(false)
        return true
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
            custom.resumed()
            true
        }
        show()
    }
}
