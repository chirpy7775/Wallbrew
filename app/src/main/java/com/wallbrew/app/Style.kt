package com.wallbrew.app

enum class Kind { SOLID, GRADIENT, PATTERN, VOLUME }

/**
 * One wallpaper style. The shader is assets/shaders/<id>.glsl.
 * Codes hold a style's place in this list, so new ones go to the end. There is room for 31.
 */
enum class Style(val title: Int, val kind: Kind) {
    SOLID(R.string.style_solid, Kind.SOLID),
    LINEAR(R.string.style_linear, Kind.GRADIENT),
    RADIAL(R.string.style_radial, Kind.GRADIENT),
    CONIC(R.string.style_conic, Kind.GRADIENT),
    MESH(R.string.style_mesh, Kind.GRADIENT),
    PLASMA(R.string.style_plasma, Kind.GRADIENT),
    SILK(R.string.style_silk, Kind.GRADIENT),
    AURORA(R.string.style_aurora, Kind.GRADIENT),
    STRIPES(R.string.style_stripes, Kind.PATTERN),
    TRIANGLES(R.string.style_triangles, Kind.PATTERN),
    HEXAGONS(R.string.style_hexagons, Kind.PATTERN),
    TILES(R.string.style_tiles, Kind.PATTERN),
    MOSAIC(R.string.style_mosaic, Kind.PATTERN),
    DOTS(R.string.style_dots, Kind.PATTERN),
    CIRCLES(R.string.style_circles, Kind.PATTERN),
    WAVES(R.string.style_waves, Kind.PATTERN),
    PEAKS(R.string.style_peaks, Kind.PATTERN),
    CONTOURS(R.string.style_contours, Kind.PATTERN),
    PAPER(R.string.style_paper, Kind.PATTERN),
    ARCS(R.string.style_arcs, Kind.PATTERN),
    FOLDS(R.string.style_folds, Kind.VOLUME),
    DUNES(R.string.style_dunes, Kind.VOLUME),
    CURVE(R.string.style_curve, Kind.VOLUME),
    ORBS(R.string.style_orbs, Kind.VOLUME),
    VEIL(R.string.style_veil, Kind.VOLUME);

    val id = name.lowercase()

    /** Made of separate cells: only these can have their colours smoothed. */
    val cells get() = this in cellular

    /** Has sharp edges that need smoothing. */
    val edges get() = kind == Kind.PATTERN || kind == Kind.VOLUME

    companion object {
        val gradients = entries.filter { it.kind == Kind.GRADIENT }
        val patterns = entries.filter { it.kind == Kind.PATTERN }
        /** Lit surfaces that look three-dimensional. */
        val volumes = entries.filter { it.kind == Kind.VOLUME }
        private val cellular = setOf(STRIPES, TRIANGLES, HEXAGONS, TILES, MOSAIC, CIRCLES, ARCS)
        fun of(id: String?) = entries.firstOrNull { it.id == id }

        /** Filter is "all", "gradients", "patterns", "volumes" or a style id. */
        fun forFilter(filter: String): List<Style> = when (filter) {
            "all" -> gradients + patterns + volumes
            "gradients" -> gradients
            "patterns" -> patterns
            "volumes" -> volumes
            else -> listOf(of(filter) ?: LINEAR)
        }
    }
}
