package dev.wallgen

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/** Perceptual colour: [l] lightness 0..1, [c] chroma, [h] hue in radians. */
data class Lch(val l: Float, val c: Float, val h: Float) {

    /** Nearest sRGB colour, reducing chroma until it fits so the hue survives. */
    fun toArgb(): Int {
        var chroma = c
        repeat(24) {
            val rgb = linear(l.coerceIn(0f, 1f), chroma, h)
            if (rgb.all { it in -0.002f..1.002f }) return pack(rgb)
            chroma *= 0.88f
        }
        return pack(linear(l.coerceIn(0f, 1f), 0f, h))
    }

    private fun linear(l: Float, c: Float, h: Float): FloatArray {
        val a = c * cos(h)
        val b = c * sin(h)
        val x = (l + 0.39633778f * a + 0.21580376f * b).pow(3)
        val y = (l - 0.10556135f * a - 0.06385417f * b).pow(3)
        val z = (l - 0.08948418f * a - 1.2914855f * b).pow(3)
        return floatArrayOf(
            4.0767417f * x - 3.3077116f * y + 0.23096993f * z,
            -1.268438f * x + 2.6097574f * y - 0.3413194f * z,
            -0.0041960863f * x - 0.7034186f * y + 1.7076147f * z,
        )
    }

    private fun pack(rgb: FloatArray): Int {
        fun enc(v: Float): Int {
            val x = v.coerceIn(0f, 1f)
            val s = if (x <= 0.0031308f) 12.92f * x else 1.055f * x.pow(1 / 2.4f) - 0.055f
            return (s * 255f + 0.5f).toInt()
        }
        return (0xFF shl 24) or (enc(rgb[0]) shl 16) or (enc(rgb[1]) shl 8) or enc(rgb[2])
    }
}

/** OKLab components, the form the shaders work in. */
fun Int.toLab(): FloatArray {
    fun dec(v: Int): Float {
        val x = v / 255f
        return if (x <= 0.04045f) x / 12.92f else ((x + 0.055f) / 1.055f).pow(2.4f)
    }
    val r = dec(this shr 16 and 255)
    val g = dec(this shr 8 and 255)
    val b = dec(this and 255)
    val l = cbrt(0.41222147f * r + 0.53633254f * g + 0.051445995f * b)
    val m = cbrt(0.2119035f * r + 0.6806995f * g + 0.10739696f * b)
    val s = cbrt(0.08830246f * r + 0.28171884f * g + 0.6299787f * b)
    return floatArrayOf(
        0.21045426f * l + 0.7936178f * m - 0.004072047f * s,
        1.9779985f * l - 2.4285922f * m + 0.4505937f * s,
        0.025904037f * l + 0.78277177f * m - 0.80867577f * s,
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
