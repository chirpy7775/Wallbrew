package com.wallbrew.app

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Perceptual colour: [l] lightness 0..1, [c] chroma, [h] hue in radians.
 * Doubles and the same steps as in core.js: a code must give the same colours on both sides.
 */
data class Lch(val l: Double, val c: Double, val h: Double) {

    /** Nearest sRGB colour, reducing chroma until it fits so the hue survives. */
    fun toArgb(): Int {
        val light = l.coerceIn(0.0, 1.0)
        var chroma = c
        var rgb = linear(light, chroma)
        var i = 0
        while (i < 24 && rgb.any { it < -0.002 || it > 1.002 }) {
            chroma *= 0.88
            rgb = linear(light, chroma)
            i++
        }
        return pack(rgb)
    }

    private fun linear(l: Double, c: Double): DoubleArray {
        val a = c * cos(h)
        val b = c * sin(h)
        val x = cube(l + 0.3963377774 * a + 0.2158037573 * b)
        val y = cube(l - 0.1055613458 * a - 0.0638541728 * b)
        val z = cube(l - 0.0894841775 * a - 1.2914855480 * b)
        return doubleArrayOf(
            4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z,
            -1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z,
            -0.0041960863 * x - 0.7034186147 * y + 1.7076147010 * z,
        )
    }

    private fun cube(v: Double) = v * v * v

    private fun pack(rgb: DoubleArray): Int {
        fun enc(v: Double): Int {
            val x = v.coerceIn(0.0, 1.0)
            val s = if (x <= 0.0031308) 12.92 * x else 1.055 * x.pow(1 / 2.4) - 0.055
            return (s * 255 + 0.5).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (enc(rgb[0]) shl 16) or (enc(rgb[1]) shl 8) or enc(rgb[2])
    }
}

/** OKLab components, the form the shaders work in. */
fun Int.toLab(): DoubleArray {
    fun dec(v: Int): Double {
        val x = v / 255.0
        return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
    }
    val r = dec(this shr 16 and 255)
    val g = dec(this shr 8 and 255)
    val b = dec(this and 255)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return doubleArrayOf(
        0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
    )
}

fun Int.toLch(): Lch {
    val (l, a, b) = toLab()
    return Lch(l, hypot(a, b), atan2(b, a))
}

fun Int.hex(): String = String.format("#%06X", this and 0xFFFFFF)

/** Accepts RRGGBB or RGB, with or without the leading #. */
fun parseHex(text: String): Int? {
    var s = text.trim().removePrefix("#")
    if (s.length == 3) s = s.map { "$it$it" }.joinToString("")
    if (s.length != 6) return null
    return s.toIntOrNull(16)?.let { it or (0xFF shl 24) }
}
