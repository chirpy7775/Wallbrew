package com.wallbrew.app.ui

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.wallbrew.app.R
import com.wallbrew.app.Recipe
import com.wallbrew.app.Store
import com.wallbrew.app.Wallpapers
import com.wallbrew.app.hex
import com.wallbrew.app.parseHex
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/** Where the user is. Plain data, so it survives the restart that a wallpaper change causes. */
sealed class Route {
    /** [custom]: on the side with colours, not on the feed of random wallpapers. */
    data class Home(var custom: Boolean = false, val feed: Variants = Variants(emptyList(), "all", Random.nextLong())) : Route()
    data class Variants(var base: List<Int>, var filter: String, var seed: Long, var position: Int = 0) : Route()
    /** [picked]: the colours were put together on this very screen, so it also leads on to other styles. */
    data class Preview(
        var base: List<Int>, val recipes: MutableList<Recipe>, var index: Int, var tuning: Boolean = false, var picked: Boolean = false,
    ) : Route()
    data class Saved(var history: Boolean) : Route()

    fun toJson(): JSONObject = when (this) {
        is Home -> JSONObject().put("t", "home").put("custom", custom).put("feed", feed.toJson())
        is Variants -> JSONObject().put("t", "variants").put("base", codes(base)).put("filter", filter)
            .put("seed", seed.toString()).put("position", position)
        is Preview -> JSONObject().put("t", "preview").put("base", codes(base)).put("index", index)
            .put("tuning", tuning).put("picked", picked).put("recipes", JSONArray(recipes.map { it.toJson() }))
        is Saved -> JSONObject().put("t", "saved").put("history", history)
    }

    companion object {
        private fun codes(c: List<Int>) = c.joinToString(",") { it.hex() }
        private fun parse(s: String) = s.split(',').mapNotNull(::parseHex)

        private fun variants(o: JSONObject) =
            Variants(parse(o.getString("base")), o.getString("filter"), o.getString("seed").toLong(), o.getInt("position"))

        fun fromJson(o: JSONObject): Route = when (o.getString("t")) {
            "variants" -> variants(o)
            "preview" -> o.getJSONArray("recipes").let { a ->
                Preview(parse(o.getString("base")), (0 until a.length()).mapNotNull { Recipe.fromJson(a.getJSONObject(it)) }.toMutableList(),
                    o.getInt("index"), o.getBoolean("tuning"), o.optBoolean("picked"))
            }
            "saved" -> Saved(o.getBoolean("history"))
            "home" -> Home(o.getBoolean("custom"), variants(o.getJSONObject("feed")))
            else -> Home()
        }
    }
}

abstract class Screen(val main: MainActivity) : FrameLayout(main) {
    /** System bar sizes; called on attach and whenever they change. */
    abstract fun insets(top: Int, bottom: Int)
    /** The screen became visible again after going back to it. */
    open fun resumed() = Unit
    /** True while [back] has something to do, even on the first screen. */
    open val usesBack: Boolean get() = false
    /** Returns true if the screen used the back gesture itself. */
    open fun back(): Boolean = false
}

class MainActivity : Activity() {
    private val stack = ArrayList<Pair<Route, Screen>>()
    private lateinit var container: FrameLayout
    private var top = 0
    private var bottom = 0
    private var toast: Toast? = null
    private var backCallback: Any? = null
    val store by lazy { Store(this) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        com.wallbrew.app.Renderer.get(this)
        container = FrameLayout(this).apply { setBackgroundColor(BG) }
        setContentView(container)
        container.setOnApplyWindowInsetsListener { _, insets ->
            @Suppress("DEPRECATION") run { top = insets.systemWindowInsetTop; bottom = insets.systemWindowInsetBottom }
            stack.forEach { it.second.insets(top, bottom) }
            insets
        }
        val saved = state?.getString("stack")
        if (saved != null) {
            val a = JSONArray(saved)
            for (i in 0 until a.length()) open(Route.fromJson(a.getJSONObject(i)), false)
        } else open(Route.Home(), false)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("stack", JSONArray(stack.map { it.first.toJson() }).toString())
    }

    fun open(route: Route, animate: Boolean = true) {
        val screen = when (route) {
            is Route.Home -> HomeScreen(this, route)
            is Route.Variants -> VariantsScreen(this, route)
            is Route.Preview -> PreviewScreen(this, route)
            is Route.Saved -> SavedScreen(this, route)
        }
        val below = stack.lastOrNull()?.second
        screen.setBackgroundColor(BG)
        screen.isClickable = true
        stack += route to screen
        container.addView(screen, FrameLayout.LayoutParams(MATCH, MATCH))
        screen.insets(top, bottom)
        if (animate) {
            screen.alpha = 0f
            screen.animate().alpha(1f).setDuration(160).withLayer().withEndAction { hideBelow() }
        } else below?.visibility = View.GONE
        syncBack()
    }

    private fun hideBelow() = stack.dropLast(1).forEach { it.second.visibility = View.GONE }

    fun goBack() {
        val current = stack.last().second
        if (current.back()) return syncBack()
        if (stack.size == 1) return finish()
        stack.removeAt(stack.lastIndex)
        stack.last().second.apply { visibility = View.VISIBLE; resumed() }
        current.isClickable = false
        current.animate().alpha(0f).setDuration(140).withLayer().withEndAction { container.removeView(current) }
        syncBack()
    }

    /** Register for back only when there is somewhere to go, so the system can animate leaving the app. */
    fun syncBack() {
        if (Build.VERSION.SDK_INT < 33) return
        val needed = stack.size > 1 || stack.lastOrNull()?.second?.usesBack == true
        val callback = backCallback as OnBackInvokedCallback?
        if (needed && callback == null) {
            backCallback = OnBackInvokedCallback { goBack() }.also {
                onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it)
            }
        } else if (!needed && callback != null) {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
            backCallback = null
        }
    }

    @Deprecated("Only reached below Android 13")
    override fun onBackPressed() = goBack()

    fun say(text: Int) {
        toast?.cancel()
        toast = Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).also { it.show() }
    }

    fun setWallpaper(recipe: Recipe, target: Int, done: () -> Unit = {}) {
        store.addHistory(recipe)
        say(R.string.setting)
        Wallpapers.apply(this, recipe, target) { ok ->
            say(if (ok) R.string.set_done else R.string.set_failed)
            done()
        }
    }
}
