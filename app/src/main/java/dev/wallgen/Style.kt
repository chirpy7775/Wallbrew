package dev.wallgen

/** One wallpaper style. The shader is assets/shaders/<id>.glsl. */
enum class Style(val title: Int, val pattern: Boolean) {
    SOLID(R.string.style_solid, false),
    LINEAR(R.string.style_linear, false),
    RADIAL(R.string.style_radial, false),
    CONIC(R.string.style_conic, false),
    MESH(R.string.style_mesh, false),
    PLASMA(R.string.style_plasma, false),
    SILK(R.string.style_silk, false),
    AURORA(R.string.style_aurora, false),
    STRIPES(R.string.style_stripes, true),
    TRIANGLES(R.string.style_triangles, true),
    HEXAGONS(R.string.style_hexagons, true),
    TILES(R.string.style_tiles, true),
    MOSAIC(R.string.style_mosaic, true),
    DOTS(R.string.style_dots, true),
    CIRCLES(R.string.style_circles, true),
    WAVES(R.string.style_waves, true),
    PEAKS(R.string.style_peaks, true),
    CONTOURS(R.string.style_contours, true),
    PAPER(R.string.style_paper, true),
    ARCS(R.string.style_arcs, true);

    val id = name.lowercase()

    /** Made of separate cells: only these can have their colours smoothed. */
    val cells get() = this in cellular

    companion object {
        val gradients = entries.filter { !it.pattern && it != SOLID }
        val patterns = entries.filter { it.pattern }
        private val cellular = setOf(STRIPES, TRIANGLES, HEXAGONS, TILES, MOSAIC, CIRCLES, ARCS)
        fun of(id: String?) = entries.firstOrNull { it.id == id }

        /** Filter is "all", "gradients", "patterns" or a style id. */
        fun forFilter(filter: String): List<Style> = when (filter) {
            "all" -> gradients + patterns
            "gradients" -> gradients
            "patterns" -> patterns
            else -> listOf(of(filter) ?: LINEAR)
        }
    }
}
