package com.wallbrew.app

import android.content.Context
import org.json.JSONArray

/** User data in SharedPreferences: own colours, recent picks, favourites, history. */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wallbrew", Context.MODE_PRIVATE)

    var instantSet: Boolean
        get() = prefs.getBoolean("instant", false)
        set(v) = prefs.edit().putBoolean("instant", v).apply()

    /** What new variants should be like: dark, symmetric, with smooth colours. */
    var wishes: Tune
        get() = Tune(
            dark = if (prefs.getBoolean("wishDark", false)) 1f else 0f,
            mirror = prefs.getBoolean("wishMirror", false),
            smooth = prefs.getBoolean("wishSmooth", false),
        )
        set(v) = prefs.edit().putBoolean("wishDark", v.dark > 0f).putBoolean("wishMirror", v.mirror).putBoolean("wishSmooth", v.smooth).apply()

    var ownColors: List<Int>
        get() = colors("own")
        set(v) = putColors("own", v)

    /** Ready-made colours the user has deleted; they can be brought back. */
    var deletedDefaults: List<Int>
        get() = colors("deleted")
        set(v) = putColors("deleted", v)

    /** Everything on the start screen: own colours first, then the ready-made ones. */
    val palette get() = (ownColors + (defaults - deletedDefaults.toSet())).distinct()

    fun keepColor(c: Int) {
        if (c in defaults) deletedDefaults -= c else ownColors = (listOf(c) + ownColors).distinct()
    }
    fun deleteColors(c: Collection<Int>) {
        ownColors -= c.toSet()
        deletedDefaults = (deletedDefaults + c.filter { it in defaults }).distinct()
    }

    val recentColors get() = colors("recent")
    fun addRecent(color: Int) = putColors("recent", (listOf(color) + recentColors).distinct().take(14))

    val favourites get() = recipes("favourites")
    val history get() = recipes("history")
    fun isFavourite(r: Recipe) = r in favourites
    fun toggleFavourite(r: Recipe) {
        val now = favourites
        putRecipes("favourites", if (r in now) now - r else listOf(r) + now)
    }
    fun addHistory(r: Recipe) = putRecipes("history", (listOf(r) + (history - r)).take(60))

    private fun colors(key: String) = prefs.getString(key, "")!!.split(',').mapNotNull(::parseHex)
    private fun putColors(key: String, v: List<Int>) = prefs.edit().putString(key, v.joinToString(",") { it.hex() }).apply()

    private val parsed = HashMap<String, List<Recipe>>()
    private fun recipes(key: String): List<Recipe> = parsed.getOrPut(key) {
        runCatching {
            val a = JSONArray(prefs.getString(key, "[]"))
            (0 until a.length()).mapNotNull { Recipe.fromJson(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }
    private fun putRecipes(key: String, v: List<Recipe>) {
        parsed[key] = v
        prefs.edit().putString(key, JSONArray(v.map { it.toJson() }).toString()).apply()
    }

    companion object {
        /** Ready-made colours: calm darks first, then the classic bright set and neutrals. */
        val defaults = listOf(
            0x1F2C3B, 0x1B1F2A, 0x20302B, 0x2E2433, 0x33261F, 0x263238,
            0xF44336, 0xE91E63, 0x9C27B0, 0x673AB7, 0x3F51B5, 0x2196F3,
            0x03A9F4, 0x00BCD4, 0x009688, 0x4CAF50, 0x8BC34A, 0xCDDC39,
            0xFFEB3B, 0xFFC107, 0xFF9800, 0xFF5722, 0x795548, 0x607D8B,
            0xD7C9B8, 0xB8C4BB, 0xA9B8C9, 0xC9B6C6, 0xE8D5C4, 0xDDE3E8,
            0x000000, 0x121212, 0x424242, 0x9E9E9E, 0xE0E0E0, 0xFFFFFF,
        ).map { it or (0xFF shl 24) }
    }
}
