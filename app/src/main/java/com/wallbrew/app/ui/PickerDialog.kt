package com.wallbrew.app.ui

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import com.wallbrew.app.R
import com.wallbrew.app.Store
import com.wallbrew.app.hex
import com.wallbrew.app.parseHex
import com.wallbrew.app.toLch

/** Saturation/brightness square or a hue bar, depending on [hueBar]. */
@SuppressLint("ViewConstructor")
private class HsvView(context: Context, private val hsv: FloatArray, private val hueBar: Boolean, val changed: () -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val clip = Path()
    private val rect = RectF()
    private val pad = dp(12).toFloat()

    private var across: Shader? = null
    private var down: Shader? = null
    private var shadedHue = 0

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { across = null; down = null }

    override fun onDraw(c: Canvas) {
        rect.set(pad, pad / 2, width - pad, height - pad / 2)
        val r = if (hueBar) rect.height() / 2 else dp(14).toFloat()
        clip.reset(); clip.addRoundRect(rect, r, r, Path.Direction.CW)
        c.save(); c.clipPath(clip)
        if (hueBar) {
            if (across == null) {
                val hues = IntArray(13) { Color.HSVToColor(floatArrayOf(it * 30f % 360f, 1f, 1f)) }
                across = LinearGradient(rect.left, 0f, rect.right, 0f, hues, null, Shader.TileMode.CLAMP)
            }
            paint.shader = across
            c.drawRect(rect, paint)
        } else {
            val pure = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
            if (across == null || pure != shadedHue) {
                across = LinearGradient(rect.left, 0f, rect.right, 0f, Color.WHITE, pure, Shader.TileMode.CLAMP)
                shadedHue = pure
            }
            if (down == null) down = LinearGradient(0f, rect.top, 0f, rect.bottom, 0, Color.BLACK, Shader.TileMode.CLAMP)
            paint.shader = across
            c.drawRect(rect, paint)
            paint.shader = down
            c.drawRect(rect, paint)
        }
        c.restore()
        val x = rect.left + rect.width() * if (hueBar) hsv[0] / 360f else hsv[1]
        val y = if (hueBar) rect.centerY() else rect.bottom - rect.height() * hsv[2]
        val rad = dp(11).toFloat()
        ring.color = 0x66000000; ring.strokeWidth = dp(5).toFloat(); c.drawCircle(x, y, rad, ring)
        ring.color = Color.WHITE; ring.strokeWidth = dp(3).toFloat(); c.drawCircle(x, y, rad, ring)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
        val fx = ((e.x - pad) / (width - 2 * pad)).coerceIn(0f, 1f)
        val fy = ((e.y - pad / 2) / (height - pad)).coerceIn(0f, 1f)
        if (hueBar) hsv[0] = (fx * 360f).coerceAtMost(359.9f) else { hsv[1] = fx; hsv[2] = 1f - fy }
        changed()
        return true
    }
}

/**
 * Full colour picker. [live] fires on every change; [actions] are the buttons at the bottom.
 * Closing without a button calls [cancelled].
 */
class PickerDialog(
    context: Context,
    initial: Int,
    private val live: (Int) -> Unit = {},
    private val cancelled: () -> Unit = {},
    private val actions: List<Pair<Int, (Int) -> Unit>>,
) : Dialog(context) {
    private val hsv = FloatArray(3).also { Color.colorToHSV(initial, it) }
    private var color = initial or (0xFF shl 24)
    private var muted = false
    private val store = Store(context)

    private val square = HsvView(context, hsv, false) { pick(Color.HSVToColor(hsv), false) }
    private val hue = HsvView(context, hsv, true) { pick(Color.HSVToColor(hsv), false) }
    private val sample = View(context)
    private val sampleFill = context.rounded(initial, 14, 0x40FFFFFF).also { sample.background = it }
    private val shadeColors = IntArray(8)
    private val shadeFills = List(8) { context.rounded(0, 10) }
    private val shades = context.row {
        shadeFills.forEachIndexed { i, fill ->
            addView(View(context).apply {
                background = fill
                setOnClickListener { pick(shadeColors[i], true) }
            }, lp(0, MATCH, 1f, r = if (i < 7) context.dp(5) else 0))
        }
    }
    private val input = EditText(context).apply {
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        imeOptions = EditorInfo.IME_ACTION_DONE
        filters = arrayOf(InputFilter.LengthFilter(7))
        setTextColor(TEXT)
        textSize = 18f
        typeface = android.graphics.Typeface.MONOSPACE
        background = context.rounded(CARD_HI, 12)
        setPadding(dp(14), 0, dp(14), 0)
        contentDescription = context.getString(R.string.hex_code)
        addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable) {
                if (muted) return
                val full = s.toString().removePrefix("#").length == 6
                parseHex(s.toString())?.takeIf { full }?.let { pick(it, true) }
            }
            override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) = Unit
        })
    }

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val pad = context.dp(12)
        val root = context.column {
            background = context.rounded(CARD, 28)
            setPadding(0, context.dp(14), 0, context.dp(14))
            addView(square, lp(MATCH, context.dp(210)))
            addView(hue, lp(MATCH, context.dp(42), t = context.dp(4)))
            addView(context.row {
                addView(sample, lp(context.dp(48), context.dp(48)))
                addView(input, lp(0, context.dp(48), 1f, l = context.dp(10)))
            }, lp(MATCH, WRAP, l = pad, r = pad, t = context.dp(8)))
            addView(shades, lp(MATCH, context.dp(38), l = pad, r = pad, t = context.dp(12)))
            val recent = store.recentColors
            if (recent.isNotEmpty()) {
                addView(context.label(context.getString(R.string.recent), 12, MUTED), lp(l = pad, t = context.dp(10)))
                addView(context.hscroll(context.row {
                    recent.forEach { c -> addView(context.swatch(c) { pick(c, true) }, lp(context.dp(38), context.dp(38), r = context.dp(8))) }
                }).apply { setPadding(pad, 0, pad, 0) }, lp(MATCH, WRAP, t = context.dp(6)))
            }
            addView(context.row {
                actions.forEachIndexed { i, (title, run) ->
                    val primary = i == actions.lastIndex
                    addView(context.pill(context.getString(title), if (primary) TEXT else CARD_HI, if (primary) BG else TEXT) {
                        store.addRecent(color)
                        done = true
                        dismiss()
                        run(color)
                    }, lp(0, context.dp(48), 1f, l = if (i == 0) 0 else context.dp(8)))
                }
            }, lp(MATCH, WRAP, l = pad, r = pad, t = context.dp(14)))
        }
        setContentView(root)
        window!!.apply {
            setBackgroundDrawable(android.graphics.drawable.InsetDrawable(android.graphics.drawable.ColorDrawable(0), context.dp(8)))
            setGravity(Gravity.BOTTOM)
            setLayout(MATCH, WRAP)
            setDimAmount(0.15f)
            @Suppress("DEPRECATION")
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
        }
        setOnDismissListener { if (!done) cancelled() }
        refresh(true)
    }

    private var done = false

    private fun pick(c: Int, fromCode: Boolean) {
        color = c or (0xFF shl 24)
        if (fromCode) {
            val old = hsv[0]
            Color.colorToHSV(color, hsv)
            if (hsv[1] == 0f) hsv[0] = old   // greys keep the hue the bar was on
        }
        refresh(!input.hasFocus() || !fromCode)
        live(color)
    }

    private fun refresh(updateInput: Boolean) {
        square.invalidate(); hue.invalidate()
        sampleFill.setColor(color)
        if (updateInput) {
            muted = true
            input.setText(color.hex())
            input.setSelection(input.length())
            muted = false
        }
        // Lighter and darker versions of the same colour.
        val lch = color.toLch()
        for (i in 0 until 8) {
            shadeColors[i] = lch.copy(l = 0.14 + i * 0.115).toArgb()
            shadeFills[i].setColor(shadeColors[i])
            shades.getChildAt(i).contentDescription = shadeColors[i].hex()
        }
    }
}
