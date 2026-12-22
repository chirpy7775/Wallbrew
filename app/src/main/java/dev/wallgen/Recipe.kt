package dev.wallgen

import org.json.JSONArray
import org.json.JSONObject

/** Small deterministic generator, so a saved seed always gives the same picture. */
class Rng(seed: Long) {
    private var s = seed
    fun next(): Long {
        s += -0x61c8864680b583ebL
        var z = s
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
    fun float(): Float = (next() ushr 40).toFloat() / (1 shl 24)
    fun range(a: Float, b: Float) = a + (b - a) * float()
    fun int(n: Int) = (float() * n).toInt().coerceAtMost(n - 1)
}

/** The user's fine tuning; it survives switching to another variant. */
data class Tune(
    val scale: Float = 1f,
    val angle: Float = 0f,
    val contrast: Float = 1f,
    val shade: Float = 0f,
    val grain: Float = 0f,
)

/** Everything needed to draw a wallpaper again at any size. */
data class Recipe(val style: Style, val colors: List<Int>, val seed: Long, val tune: Tune = Tune()) {

    fun toJson(): JSONObject = JSONObject()
        .put("style", style.id)
        .put("colors", JSONArray(colors.map { it.hex() }))
        .put("seed", seed.toString())
        .put("tune", JSONArray(listOf(tune.scale, tune.angle, tune.contrast, tune.shade, tune.grain).map { it.toDouble() }))

    companion object {
        const val MAX_COLORS = 6

        fun fromJson(o: JSONObject): Recipe? {
            val style = Style.of(o.optString("style")) ?: return null
            val colors = o.getJSONArray("colors").let { a -> (0 until a.length()).mapNotNull { parseHex(a.getString(it)) } }
            if (colors.isEmpty()) return null
            val t = o.getJSONArray("tune")
            fun f(i: Int) = t.getDouble(i).toFloat()
            return Recipe(style, colors, o.getString("seed").toLong(), Tune(f(0), f(1), f(2), f(3), f(4)))
        }

        /** New variant of [style] from the colours the user chose. Empty [base] means a random palette. */
        fun create(style: Style, base: List<Int>, seed: Long, tune: Tune = Tune()): Recipe {
            val rng = Rng(seed xor 0x5EED)
            val colors = when {
                base.isEmpty() -> Palettes.random(rng)
                style == Style.SOLID -> base.take(1)
                base.size == 1 -> Palettes.around(base[0], rng)
                else -> Palettes.shuffle(base, rng)
            }
            return Recipe(style, if (style == Style.SOLID) colors.take(1) else colors, seed, tune)
        }
    }
}

object Palettes {
    private const val DEG = 0.017453292f

    fun shuffle(colors: List<Int>, rng: Rng): List<Int> {
        val out = colors.toMutableList()
        for (i in out.size - 1 downTo 1) {
            val j = rng.int(i + 1)
            out[i] = out[j].also { out[j] = out[i] }
        }
        return out
    }

    /** Companions for a single colour. The colour itself is always part of the result. */
    fun around(color: Int, rng: Rng): List<Int> {
        val b = color.toLch()
        val dir = if (rng.float() < 0.5f) -1f else 1f
        // Go towards whichever side has room: light colours get darker companions and back.
        val up = if (b.l < 0.35f) 1f else if (b.l > 0.75f) -1f else dir
        val hue = when (rng.int(4)) {
            0 -> 0f
            1 -> dir * rng.range(12f, 30f)
            2 -> dir * rng.range(30f, 65f)
            else -> dir * rng.range(5f, 20f)
        } * DEG
        val step = rng.range(0.07f, 0.16f)
        val chroma = if (b.c < 0.02f) b.c else b.c * rng.range(0.8f, 1.2f)
        val out = mutableListOf(color)
        repeat(1 + rng.int(3)) { i ->
            val k = i + 1
            out += Lch((b.l + up * step * k).coerceIn(0.08f, 0.96f), chroma, b.h + hue * k).toArgb()
        }
        if (rng.float() < 0.35f) out += Lch((b.l - up * step).coerceIn(0.08f, 0.96f), b.c, b.h - hue).toArgb()
        return if (rng.float() < 0.5f) out else out.reversed()
    }

    fun random(rng: Rng): List<Int> {
        val h = rng.range(0f, 360f)
        val n = 2 + rng.int(4)
        val (l0, l1) = when (rng.int(4)) {
            0 -> 0.16f to 0.50f     // night
            1 -> 0.72f to 0.94f     // pastel
            2 -> 0.35f to 0.75f     // rich
            else -> 0.24f to 0.86f  // full range
        }
        val chroma = rng.range(0.035f, 0.17f)
        val spread = when (rng.int(4)) {
            0 -> rng.range(0f, 20f)
            1, 2 -> rng.range(35f, 100f)
            else -> rng.range(140f, 220f)
        } * if (rng.float() < 0.5f) -1f else 1f
        return List(n) { i ->
            val t = i / (n - 1f)
            Lch(l0 + (l1 - l0) * t + rng.range(-0.04f, 0.04f), chroma * rng.range(0.75f, 1.2f), (h + spread * t) * DEG).toArgb()
        }
    }
}
