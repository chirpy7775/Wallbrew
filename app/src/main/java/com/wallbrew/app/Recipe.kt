package com.wallbrew.app

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
    /** Seeds of single wallpapers have 30 bits: six characters of a code. */
    fun shortSeed(): Long = next() and SHORT
    fun float(): Float = (next() ushr 40).toFloat() / (1 shl 24)
    fun range(a: Float, b: Float) = a + (b - a) * float()
    fun range(a: Double, b: Double) = a + (b - a) * float()
    fun int(n: Int) = (float() * n).toInt().coerceAtMost(n - 1)

    companion object { const val SHORT = 0x3FFFFFFFL }
}

/** The user's fine tuning; it survives switching to another variant. */
data class Tune(
    val scale: Float = 1f,
    val angle: Float = 0f,
    val contrast: Float = 1f,
    val shade: Float = 0f,
    val grain: Float = 0f,
    val dark: Float = 0f,
    val mirror: Boolean = false,
    val smooth: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    /** Made by the first versions, where colours, scale and rotation worked differently. */
    val old: Boolean = false,
) {
    fun numbers() = listOf(scale, angle, contrast, shade, grain, dark, if (mirror) 1f else 0f, if (smooth) 1f else 0f, x, y, if (old) 1f else 0f)

    /** Settings that mean nothing for a style are dropped. */
    fun forStyle(style: Style): Tune {
        val level = mirror && style == Style.LINEAR
        return copy(mirror = level, smooth = smooth && style.cells, x = if (level) 0f else x, angle = if (level) 0f else angle, old = old && style != Style.SOLID)
    }

    /** Whole steps of every setting, exactly what a code can hold. */
    fun steps() = Steps(
        ((ln(scale.toDouble()) / LN3 + 1) * 100).roundToInt().coerceIn(0, 200), angle.roundToInt().coerceIn(-180, 180),
        (contrast * 100).roundToInt().coerceIn(0, 200), (shade * 100).roundToInt().coerceIn(0, 100), (grain * 100).roundToInt().coerceIn(0, 100),
        (dark * 100).roundToInt().coerceIn(0, 100), (x * 400).roundToInt().coerceIn(-2047, 2047), (y * 400).roundToInt().coerceIn(-2047, 2047),
    )

    fun tidy() = steps().tune(mirror, smooth, old)

    class Steps(var scale: Int, var angle: Int, var contrast: Int, var shade: Int, var grain: Int, var dark: Int, var x: Int, var y: Int) {
        fun tune(mirror: Boolean, smooth: Boolean, old: Boolean) = Tune(
            3.0.pow(scale / 100.0 - 1).toFloat(), angle.toFloat(), contrast / 100f, shade / 100f, grain / 100f, dark / 100f,
            mirror, smooth, x / 400f, y / 400f, old,
        )
    }

    companion object {
        private val LN3 = ln(3.0)

        /** Older recipes have only the first five numbers. */
        fun of(v: List<Float>): Tune? {
            if (v.size < 5 || v.any { !it.isFinite() }) return null
            fun at(i: Int, a: Float, b: Float) = v.getOrElse(i) { 0f }.coerceIn(a, b)
            return Tune(
                at(0, 1 / 3f, 3f), at(1, -180f, 180f), at(2, 0f, 2f), at(3, 0f, 1f), at(4, 0f, 1f), at(5, 0f, 1f),
                at(6, 0f, 1f) != 0f, at(7, 0f, 1f) != 0f, at(8, -5.12f, 5.12f), at(9, -5.12f, 5.12f),
                v.size == 5 || at(10, 0f, 1f) != 0f,
            )
        }
    }
}

/**
 * Everything needed to draw a wallpaper again at any size.
 * [paint] is the seed of the random palette when it is not the recipe's own one; it only makes the code shorter.
 */
data class Recipe(val style: Style, val colors: List<Int>, val seed: Long, val tune: Tune = Tune(), val paint: Long? = null) {

    fun toJson(): JSONObject = JSONObject()
        .put("style", style.id)
        .put("colors", JSONArray(colors.map { it.hex() }))
        .put("seed", seed.toString())
        .put("tune", JSONArray(tune.numbers().map { it.toDouble() }))
        .also { if (paint != null) it.put("paint", paint) }

    /** Seed of the random palette this is painted with, or null if the colours came from somewhere else. */
    fun paintOf(): Long? = when {
        paint != null && create(style, emptyList(), seed, paint = paint).colors == colors -> paint
        style != Style.SOLID && seed in 0..Rng.SHORT && create(style, emptyList(), seed).colors == colors -> seed
        else -> null
    }

    fun code() = CodeText.write(this)

    companion object {
        const val MAX_COLORS = 6

        fun fromJson(o: JSONObject): Recipe? {
            val style = Style.of(o.optString("style")) ?: return null
            val colors = o.getJSONArray("colors").let { a -> (0 until a.length()).mapNotNull { parseHex(a.getString(it)) } }
            if (colors.isEmpty()) return null
            val t = o.getJSONArray("tune")
            val tune = Tune.of(List(t.length()) { t.getDouble(it).toFloat() }) ?: Tune(old = true)
            return Recipe(style, colors, o.getString("seed").toLong(), tune.forStyle(style), if (o.has("paint")) o.getLong("paint") else null)
        }

        /**
         * New variant of [style] from the colours the user chose. Empty [base] means a random palette:
         * the seed's own one or, with [paint], that of another seed.
         */
        fun create(style: Style, base: List<Int>, seed: Long, tune: Tune = Tune(), paint: Long? = null): Recipe {
            val rng = Rng(seed xor 0x5EED)
            val from = if (paint != null) Palettes.random(Rng(paint xor 0x5EED)) else base
            val colors = when {
                from.isEmpty() -> Palettes.random(rng)
                style == Style.SOLID -> from.take(1)
                from.size == 1 -> Palettes.around(from[0], rng)
                else -> Palettes.shuffle(from, rng)
            }
            return Recipe(style, if (style == Style.SOLID) colors.take(1) else colors, seed, tune.forStyle(style), paint)
        }

        /** Whatever a person may paste: a code, or a link of the web version with one. */
        fun read(text: String): Recipe? {
            val s = text.trim().substringAfterLast('#')
            return if ('/' in s) readLong(s.lowercase()) else CodeText.read(s)
        }

        /** Links of the first web versions: style/colours/seed/tuning. */
        private fun readLong(s: String): Recipe? {
            val p = s.split('/')
            if (p.size < 3) return null
            val style = Style.of(p[0]) ?: return null
            val colors = p[1].split('-').map { parseHex(it) ?: return null }
            if (colors.size > MAX_COLORS) return null
            val seed = p[2].toLongOrNull() ?: return null
            val tune = p.getOrNull(3)?.split('_')?.map { it.toFloatOrNull() ?: return null }?.let { Tune.of(it) }
            return Recipe(style, colors, seed, (tune ?: Tune(old = true)).forStyle(style), p.getOrNull(4)?.toLongOrNull())
        }
    }
}

/**
 * The code people see: style, seed and only what cannot be worked out from them, five bits per character.
 * Recipes.code in core.js writes the same bits.
 */
private object CodeText {
    // No I, L, O and U: a code can be read out and typed in without mistakes.
    private const val LETTERS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    fun write(r: Recipe): String {
        val bits = StringBuilder()
        fun put(v: Long, n: Int) { for (i in n - 1 downTo 0) bits.append(if (v ushr i and 1L == 1L) '1' else '0') }
        fun put(v: Int, n: Int) = put(v.toLong(), n)
        fun color(c: Int) = put(c and 0xFFFFFF, 24)
        fun given(base: List<Int>, paint: Long? = null) = Recipe.create(r.style, base, r.seed, paint = paint).colors == r.colors
        if (r.seed in 0..Rng.SHORT) { put(r.style.ordinal, 5); put(r.seed, 30) } else { put(31, 5); put(r.style.ordinal, 5); put(r.seed, 64) }
        val one = r.colors.firstOrNull { given(listOf(it)) }
        when {
            given(emptyList()) -> put(0, 2)
            one != null -> { put(1, 2); color(one) }
            r.paint != null && r.paint in 0..Rng.SHORT && given(emptyList(), r.paint) -> { put(2, 2); put(r.paint, 30) }
            else -> { put(3, 2); put(r.colors.size, 3); r.colors.forEach(::color) }
        }
        val q = r.tune.steps()
        when (q.dark) { 0 -> put(0, 1); 100 -> put(3, 2); else -> { put(2, 2); put(q.dark, 7) } }
        put(if (r.tune.smooth) 1 else 0, 1)
        put(if (r.tune.mirror) 1 else 0, 1)
        if (q.x != 0 || q.y != 0) { put(1, 1); put(q.x + 2048, 12); put(q.y + 2048, 12) } else put(0, 1)
        fun rare(v: Int, usual: Int, shift: Int, n: Int) { if (v == usual) put(0, 1) else { put(1, 1); put(v + shift, n) } }
        rare(q.scale, 100, 0, 8); rare(q.angle, 0, 180, 9); rare(q.contrast, 100, 0, 8); rare(q.shade, 0, 0, 7); rare(q.grain, 0, 0, 7)
        put(if (r.tune.old) 1 else 0, 1)
        while (bits.length % 5 != 0) bits.append('0')
        var text = bits.chunked(5).joinToString("") { LETTERS[it.toInt(2)].toString() }
        while (text.length > 7 && text.endsWith('0')) text = text.dropLast(1)
        return text.chunked(4).joinToString("-")
    }

    fun read(text: String): Recipe? {
        val clean = text.uppercase().filterNot { it.isWhitespace() || it == '-' }.replace('O', '0').replace('I', '1').replace('L', '1')
        if (clean.length !in 7..80 || clean.any { it !in LETTERS }) return null
        val bits = clean.map { LETTERS.indexOf(it).toString(2).padStart(5, '0') }.joinToString("")
        var at = 0
        fun long(n: Int): Long { var v = 0L; repeat(n) { v = v shl 1 or (if (bits.getOrElse(at++) { '0' } == '1') 1L else 0L) }; return v }
        fun get(n: Int) = long(n).toInt()
        fun flag() = get(1) == 1
        fun color() = get(24) or (0xFF shl 24)
        var id = get(5)
        val old = id == 31
        if (old) id = get(5)
        val style = Style.entries.getOrNull(id) ?: return null
        val seed = if (old) long(64) else long(30)
        val r = when (get(2)) {
            0 -> Recipe.create(style, emptyList(), seed)
            1 -> Recipe.create(style, listOf(color()), seed)
            2 -> Recipe.create(style, emptyList(), seed, paint = long(30))
            else -> {
                val n = get(3)
                if (n !in 1..Recipe.MAX_COLORS) return null
                Recipe(style, List(n) { color() }, seed)
            }
        }
        val q = Tune().steps()
        if (flag()) q.dark = if (flag()) 100 else get(7)
        val smooth = flag()
        val mirror = flag()
        if (flag()) { q.x = get(12) - 2048; q.y = get(12) - 2048 }
        if (flag()) q.scale = get(8)
        if (flag()) q.angle = get(9) - 180
        if (flag()) q.contrast = get(8)
        if (flag()) q.shade = get(7)
        if (flag()) q.grain = get(7)
        val tuned = flag()
        // Anything left over or out of range is a typing mistake.
        if (bits.length - at >= 5 || '1' in bits.drop(at) || q.scale > 200 || q.contrast > 200 || q.angle > 180 || maxOf(q.dark, q.shade, q.grain) > 100) return null
        return r.copy(tune = q.tune(mirror, smooth, tuned).forStyle(style))
    }
}

object Palettes {
    private const val DEG = Math.PI / 180

    /** Night version of a palette: the same hues between almost black and dim. */
    fun darken(colors: List<Int>, k: Float): List<Int> {
        if (k == 0f) return colors
        val lch = colors.map { it.toLch() }
        val hi = lch.maxOf { it.l }
        val span = maxOf(hi - lch.minOf { it.l }, 0.25)
        return lch.map {
            val target = if (colors.size < 2) 0.2 else 0.11 + 0.27 * maxOf(1 - (hi - it.l) / span, 0.0).pow(1.3)
            val to = it.l + (minOf(it.l, target) - it.l) * k
            Lch(to, if (it.l > 0) it.c * sqrt(to / it.l) else 0.0, it.h).toArgb()
        }
    }

    /** What to offer as the next colour: far enough from [color] to make a gradient at once. */
    fun next(color: Int): Int {
        val b = color.toLch()
        return Lch(b.l + if (b.l > 0.55) -0.3 else 0.3, b.c, b.h + 40 * DEG).toArgb()
    }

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
        val dir = if (rng.float() < 0.5f) -1.0 else 1.0
        // Go towards whichever side has room: light colours get darker companions and back.
        val up = if (b.l < 0.35) 1.0 else if (b.l > 0.75) -1.0 else dir
        val hue = when (rng.int(4)) {
            0 -> 0.0
            1 -> dir * rng.range(12.0, 30.0)
            2 -> dir * rng.range(30.0, 65.0)
            else -> dir * rng.range(5.0, 20.0)
        } * DEG
        val step = rng.range(0.07, 0.16)
        val chroma = if (b.c < 0.02) b.c else b.c * rng.range(0.8, 1.2)
        val out = mutableListOf(color)
        repeat(1 + rng.int(3)) { i ->
            val k = i + 1
            out += Lch((b.l + up * step * k).coerceIn(0.08, 0.96), chroma, b.h + hue * k).toArgb()
        }
        if (rng.float() < 0.35) out += Lch((b.l - up * step).coerceIn(0.08, 0.96), b.c, b.h - hue).toArgb()
        return if (rng.float() < 0.5f) out else out.reversed()
    }

    fun random(rng: Rng): List<Int> {
        val h = rng.range(0.0, 360.0)
        val n = 2 + rng.int(4)
        val (l0, l1) = when (rng.int(4)) {
            0 -> 0.16 to 0.50     // night
            1 -> 0.72 to 0.94     // pastel
            2 -> 0.35 to 0.75     // rich
            else -> 0.24 to 0.86  // full range
        }
        val chroma = rng.range(0.035, 0.17)
        val spread = when (rng.int(4)) {
            0 -> rng.range(0.0, 20.0)
            1, 2 -> rng.range(35.0, 100.0)
            else -> rng.range(140.0, 220.0)
        } * if (rng.float() < 0.5f) -1.0 else 1.0
        return List(n) { i ->
            val t = i / (n - 1.0)
            Lch(l0 + (l1 - l0) * t + rng.range(-0.04, 0.04), chroma * rng.range(0.75, 1.2), (h + spread * t) * DEG).toArgb()
        }
    }
}
