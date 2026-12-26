package com.wallbrew.app

import java.io.File
import java.util.Random
import org.graalvm.polyglot.Context
import org.graalvm.polyglot.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rules of a recipe are written twice: in Recipe.kt and in web/core.js. This runs both on the same input
 * and compares, so a code never opens as a different wallpaper on the other side.
 */
class SameAsWebTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "web/core.js").exists() }
    private val js: Context = Context.newBuilder("js").option("engine.WarnInterpreterOnly", "false").build().apply {
        for (f in listOf("shaders.js", "core.js")) eval("js", File(root, "web/$f").readText())
        eval("js", """
            const text = r => r && [r.style, r.colors.join('-'), r.seed, Object.values(steps(r.tune)).join('_'), Recipes.paintOf(r), Recipes.code(r), darken(r.colors, r.tune.dark).join('-')].join(' ');
            const listed = s => s ? s.split('-') : [];
            const tuned = q => { const [scale, angle, contrast, shade, grain, dark, mirror, smooth, x, y, old] = q.split('_').map(Number); return fromSteps({ scale, angle, contrast, shade, grain, dark, mirror, smooth, x, y, old }); };
            const made = (style, base, seed, q, paint) => text(Recipes.create(style, listed(base), seed, tuned(q), paint));
            const given = (style, colors, seed, q) => text({ style, colors: listed(colors), seed, tune: tuneFor(style, tuned(q)), paint: null });
            const read = s => String(text(Recipes.read(s)));
            const floats = (seed, n) => { const r = new Rng(seed); return Array.from({ length: n }, () => r.float()).join(' '); };
        """)
    }
    private fun web(name: String, vararg args: Any?): Value = js.eval("js", name).execute(*args)

    private val rnd = Random(20261226)
    private fun chance(p: Double) = rnd.nextDouble() < p
    private fun color() = if (chance(0.3)) Store.defaults[rnd.nextInt(Store.defaults.size)] else rnd.nextInt(1 shl 24) or (0xFF shl 24)
    private fun colors(n: Int) = List(n) { color() }
    private fun seed() = if (chance(0.8)) rnd.nextLong() and Rng.SHORT else rnd.nextLong()
    private fun style() = Style.entries[rnd.nextInt(Style.entries.size)]

    /** Whole steps, as after letting go of a slider: scale, angle, contrast, shade, grain, dark, mirror, smooth, x, y, old. */
    private fun steps(): List<Int> {
        fun one(usual: Int, from: Int, to: Int) = if (chance(0.5)) usual else from + rnd.nextInt(to - from + 1)
        return listOf(one(100, 0, 200), one(0, -180, 180), one(100, 0, 200), one(0, 0, 100), one(0, 0, 100), one(0, 0, 100),
            rnd.nextInt(2), rnd.nextInt(2), one(0, -2047, 2047), one(0, -2047, 2047), one(0, 0, 1))
    }
    private fun tune(q: List<Int>) = Tune.Steps(q[0], q[1], q[2], q[3], q[4], q[5], q[8], q[9]).tune(q[6] == 1, q[7] == 1, q[10] == 1)
    private fun List<Int>.text() = joinToString("-") { it.hex() }

    private fun text(r: Recipe?): String = r?.run {
        val q = tune.steps()
        val steps = listOf(q.scale, q.angle, q.contrast, q.shade, q.grain, q.dark, if (tune.mirror) 1 else 0, if (tune.smooth) 1 else 0, q.x, q.y, if (tune.old) 1 else 0)
        listOf(style.id, colors.text(), seed, steps.joinToString("_"), paintOf() ?: "", code(), Palettes.darken(colors, tune.dark).text()).joinToString(" ")
    } ?: "null"

    @Test fun `styles, ready-made colours and limits are the same`() {
        assertEquals(js.eval("js", "STYLES.join()").asString(), Style.entries.joinToString(",") { it.id })
        assertEquals(js.eval("js", "GRADIENTS.join()").asString(), Style.gradients.joinToString(",") { it.id })
        assertEquals(js.eval("js", "PATTERNS.join()").asString(), Style.patterns.joinToString(",") { it.id })
        assertEquals(js.eval("js", "VOLUMES.join()").asString(), Style.volumes.joinToString(",") { it.id })
        assertEquals(js.eval("js", "CELLS.join()").asString(), Style.entries.filter { it.cells }.joinToString(",") { it.id })
        assertEquals(js.eval("js", "DEFAULT_COLORS.join('-')").asString(), Store.defaults.text())
        assertEquals(js.eval("js", "MAX_COLORS").asInt(), Recipe.MAX_COLORS)
    }

    @Test fun `the site has the current shaders`() {
        val files = File(root, "shared/shaders").listFiles { f -> f.extension == "glsl" }!!
        assertEquals("number of shaders", files.size, js.eval("js", "Object.keys(SHADERS).length").asInt())
        for (f in files) assertEquals("run tools/bundle_shaders.py: ${f.name}", f.readText(), web("n => SHADERS[n]", f.nameWithoutExtension).asString())
    }

    @Test fun `a seed gives the same numbers`() = repeat(300) {
        val s = seed()
        val rng = Rng(s)
        assertEquals(web("floats", "$s", 30).asString().split(' ').map { it.toFloat() }, List(30) { rng.float() })
    }

    @Test fun `new variants have the same colours and codes`() = repeat(1500) {
        val style = style()
        val base = colors(if (chance(0.4)) 0 else 1 + rnd.nextInt(Recipe.MAX_COLORS))
        val seed = seed()
        val q = steps()
        val paint = if (base.isEmpty() && chance(0.5)) rnd.nextLong() and Rng.SHORT else null
        val ours = Recipe.create(style, base, seed, tune(q), paint)
        assertEquals(web("made", style.id, base.text(), "$seed", q.joinToString("_"), paint?.toString()).asString(), text(ours))
        same(ours)
    }

    @Test fun `colours put together by hand have the same codes`() = repeat(700) {
        val style = style()
        val colors = colors(if (style == Style.SOLID) 1 else 1 + rnd.nextInt(Recipe.MAX_COLORS))
        val seed = seed()
        val q = steps()
        val ours = Recipe(style, colors, seed, tune(q).forStyle(style))
        assertEquals(web("given", style.id, colors.text(), "$seed", q.joinToString("_")).asString(), text(ours))
        same(ours)
    }

    /** The code brings back the same wallpaper, here and there. */
    private fun same(r: Recipe) {
        val code = r.code()
        val back = Recipe.read(code)
        assertEquals(web("read", code).asString(), text(back))
        assertEquals("$r", r.copy(paint = null), back?.copy(paint = null))
    }

    @Test fun `mistyped codes are treated the same`() {
        val letters = "0123456789ABCDEFGHJKMNPQRSTVWXYZILOU -"
        var refused = 0
        repeat(700) {
            val code = StringBuilder(Recipe.create(style(), emptyList(), seed(), tune(steps())).code())
            repeat(1 + rnd.nextInt(3)) {
                val at = rnd.nextInt(code.length)
                when (rnd.nextInt(3)) {
                    0 -> code.setCharAt(at, letters[rnd.nextInt(letters.length)])
                    1 -> code.deleteCharAt(at)
                    else -> code.insert(at, letters[rnd.nextInt(letters.length)])
                }
            }
            val ours = Recipe.read("$code")
            if (ours == null) refused++
            assertEquals("$code", web("read", "$code").asString(), text(ours))
        }
        assertTrue("some must be refused", refused > 50)
    }

    @Test fun `links of the first versions open the same`() = repeat(300) {
        val style = style()
        val colors = colors(if (style == Style.SOLID) 1 else 2 + rnd.nextInt(4)).joinToString("-") { it.hex().drop(1).lowercase() }
        val link = "$style/$colors/${rnd.nextLong()}".lowercase() +
            if (chance(0.3)) "" else "/${1 + rnd.nextInt(3) / 2.0}_${rnd.nextInt(361) - 180}_${rnd.nextInt(9) / 4.0}_${rnd.nextInt(5) / 4.0}_${rnd.nextInt(5) / 4.0}"
        assertEquals(link, web("read", link).asString(), text(Recipe.read(link)))
    }

    @Test fun `the colour offered next is the same`() = (Store.defaults + colors(500)).forEach {
        assertEquals(web("h => Palettes.next(h)", it.hex()).asString(), Palettes.next(it).hex())
    }
}
