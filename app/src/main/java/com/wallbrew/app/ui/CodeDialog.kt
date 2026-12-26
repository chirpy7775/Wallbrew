package com.wallbrew.app.ui

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import com.wallbrew.app.R
import com.wallbrew.app.Recipe

/**
 * Shows the code of [current] to copy or change, or asks for one when there is no wallpaper yet.
 * Codes and links of the web version work too.
 */
class CodeDialog(private val main: MainActivity, private val current: Recipe? = null, private val open: (Recipe) -> Unit) : Dialog(main) {
    private val input = EditText(main).apply {
        // Unlike the single-line type this one wraps, and the keyboard still leaves the text alone.
        setRawInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_VARIATION_URI or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS)
        isSingleLine = false
        maxLines = 4
        imeOptions = EditorInfo.IME_ACTION_GO
        setTextColor(TEXT)
        setHintTextColor(MUTED)
        textSize = 16f
        typeface = android.graphics.Typeface.MONOSPACE
        background = main.rounded(CARD_HI, 12)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        hint = main.getString(R.string.code_hint)
        contentDescription = main.getString(R.string.code)
        setText(current?.code().orEmpty())
        setOnEditorActionListener { _, _, _ -> submit(); true }
    }

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(main.column {
            background = main.rounded(CARD, 28)
            setPadding(dp(16), dp(18), dp(16), dp(14))
            addView(main.label(main.getString(if (current == null) R.string.open_code else R.string.code), 16, TEXT, true))
            addView(main.label(main.getString(if (current == null) R.string.code_about else R.string.code_edit), 13, MUTED), lp(MATCH, WRAP, t = dp(4)))
            addView(input, lp(MATCH, WRAP, t = dp(12)))
            addView(main.row {
                addView(main.pill(main.getString(if (current == null) R.string.cancel else R.string.copy)) {
                    if (current != null) copy()
                    dismiss()
                }, lp(0, dp(48), 1f))
                addView(main.pill(main.getString(R.string.open), TEXT, BG) { submit() }, lp(0, dp(48), 1f, l = dp(8)))
            }, lp(MATCH, WRAP, t = dp(14)))
        })
        window!!.apply {
            setBackgroundDrawable(InsetDrawable(ColorDrawable(0), main.dp(8)))
            setGravity(Gravity.BOTTOM)
            setLayout(MATCH, WRAP)
            @Suppress("DEPRECATION")
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                if (current == null) WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE else WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
        }
        if (current == null) input.requestFocus()
    }

    private fun copy() {
        val board = main.getSystemService(ClipboardManager::class.java)
        board.setPrimaryClip(ClipData.newPlainText(main.getString(R.string.code), current!!.code()))
        // Newer systems show what was copied themselves.
        if (Build.VERSION.SDK_INT < 33) main.say(R.string.code_copied)
    }

    private fun submit() {
        val r = Recipe.read(input.text.toString()) ?: return main.say(R.string.code_bad)
        dismiss()
        open(r)
    }
}
