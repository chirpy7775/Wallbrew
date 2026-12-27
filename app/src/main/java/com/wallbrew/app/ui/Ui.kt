package com.wallbrew.app.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.wallbrew.app.Recipe
import com.wallbrew.app.Renderer
import com.wallbrew.app.toLab

const val BG = 0xFF111114.toInt()
const val CARD = 0xFF222227.toInt()
const val CARD_HI = 0xFF34343B.toInt()
const val TEXT = 0xFFF2F2F4.toInt()
const val MUTED = 0xFFA6A6AE.toInt()
/** Large text that is not chosen now. */
const val FAINT = 0xFF76767F.toInt()
const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Number): Int = (v.toFloat() * resources.displayMetrics.density + 0.5f).toInt()
fun View.dp(v: Number): Int = context.dp(v)

/** Readable text colour on top of [bg]. */
fun onColor(bg: Int): Int = if (bg.toLab()[0] > 0.66f) 0xE6000000.toInt() else Color.WHITE

fun Context.rounded(color: Int, radius: Number, stroke: Int = 0): GradientDrawable = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
    if (stroke != 0) setStroke(dp(1), stroke)
}

fun Context.pressable(color: Int, radius: Number, stroke: Int = 0): Drawable {
    val ripple = if (color ushr 24 > 127 && color.toLab()[0] > 0.66f) 0x33000000 else 0x33FFFFFF
    return RippleDrawable(ColorStateList.valueOf(ripple), rounded(color, radius, stroke), rounded(Color.WHITE, radius))
}

fun Context.label(text: CharSequence, size: Number = 14, color: Int = TEXT, bold: Boolean = false) = TextView(this).apply {
    this.text = text
    textSize = size.toFloat()
    setTextColor(color)
    if (bold) typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
}

fun Context.pill(text: CharSequence, bg: Int = CARD_HI, fg: Int = TEXT, click: () -> Unit) = label(text, 14, fg, true).apply {
    background = pressable(bg, 24)
    gravity = Gravity.CENTER
    minHeight = dp(48)
    setPadding(dp(18), 0, dp(18), 0)
    maxLines = 1
    setOnClickListener { click() }
}

/** Pill that is either on or off. */
fun Context.toggle(name: Int, on: Boolean, off: Int = CARD, click: () -> Unit) =
    pill(getString(name), if (on) TEXT else off, if (on) BG else TEXT, click).apply {
        minHeight = dp(40)
        setPadding(dp(16), 0, dp(16), 0)
        isSelected = on
    }

fun Context.icon(res: Int, description: Int, bg: Int = 0, click: (View) -> Unit) = ImageView(this).apply {
    setImageResource(res)
    contentDescription = context.getString(description)
    tooltipText = contentDescription
    scaleType = ImageView.ScaleType.CENTER
    background = pressable(bg, 24)
    setOnClickListener { click(it) }
}

fun Context.row(gravity: Int = Gravity.CENTER_VERTICAL, block: LinearLayout.() -> Unit = {}) =
    LinearLayout(this).apply { this.gravity = gravity; block() }

fun Context.column(block: LinearLayout.() -> Unit = {}) =
    LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; block() }

fun Context.hscroll(content: View) = HorizontalScrollView(this).apply {
    isHorizontalScrollBarEnabled = false
    clipToPadding = false
    addView(content)
}

fun lp(w: Int = WRAP, h: Int = WRAP, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) =
    LinearLayout.LayoutParams(w, h, weight).apply { setMargins(l, t, r, b) }

/** Rounded, colour-filled swatch button. */
fun Context.swatch(color: Int, click: () -> Unit) = View(this).apply {
    background = pressable(color, 20, 0x40FFFFFF)
    contentDescription = String.format("#%06X", color and 0xFFFFFF)
    setOnClickListener { click() }
}

/** Grid cell with a phone-shaped thumbnail of a recipe. */
class ThumbView(context: Context, private val ratio: Float) : ImageView(context) {
    @Volatile private var recipe: Recipe? = null
    @Volatile private var shown = false
    private var pending: Recipe? = null

    init {
        scaleType = ScaleType.FIT_XY
        setBackgroundColor(CARD)
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, dp(14).toFloat())
        }
        foreground = context.pressable(0, 14)
    }

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width * ratio).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) = load()

    fun show(r: Recipe) {
        if (r == recipe && drawable != null) return
        recipe = r
        contentDescription = context.getString(r.style.title)
        load()
    }

    private fun load() {
        val r = recipe ?: return
        if (width == 0 || !shown) return
        val key = r to width
        cache[key]?.let { setImageBitmap(it); return }
        setImageDrawable(null)
        if (pending == r) return
        pending = r
        val w = width
        val h = height
        Renderer.get(context).render(r, w, h, wanted = { wants(r) }) { bitmap ->
            if (pending == r) pending = null
            if (bitmap != null) {
                cache.put(key, bitmap)
                if (recipe == r) {
                    setImageBitmap(bitmap)
                    imageAlpha = 255
                }
            }
        }
    }

    /** Asked from the render thread. A hidden grid stops drawing and resumes when shown again. */
    private fun wants(r: Recipe): Boolean = (recipe == r && shown).also { if (!it) post { if (pending == r) { pending = null; if (recipe == r && shown) load() } } }

    override fun onVisibilityAggregated(visible: Boolean) {
        super.onVisibilityAggregated(visible)
        shown = visible
        if (visible && drawable == null) load()
    }

    companion object {
        /** Any ready thumbnail of [r], to show while the full picture is being drawn. */
        fun ready(r: Recipe): Bitmap? = cache.snapshot().entries.firstOrNull { it.key.first == r }?.value

        private val cache = object : LruCache<Pair<Recipe, Int>, Bitmap>((Runtime.getRuntime().maxMemory() / 5).toInt()) {
            override fun sizeOf(k: Pair<Recipe, Int>, v: Bitmap) = v.byteCount
        }
    }
}
