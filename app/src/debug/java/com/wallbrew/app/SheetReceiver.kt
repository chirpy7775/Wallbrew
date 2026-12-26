package com.wallbrew.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File
import kotlin.concurrent.thread

/**
 * Dev tool: draws a contact sheet, one row per style, one column per seed.
 * adb shell am broadcast -n com.wallbrew.app/.SheetReceiver --es filter patterns --es colors "#112233,#445566" --ei cols 8 --ei seed 1
 */
class SheetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        thread {
            try {
                val styles = Style.forFilter(intent.getStringExtra("filter") ?: "all")
                val base = (intent.getStringExtra("colors") ?: "").split(',').mapNotNull(::parseHex)
                val cols = intent.getIntExtra("cols", 8)
                val seed = intent.getIntExtra("seed", 1)
                val w = intent.getIntExtra("w", 216)
                val h = w * 20 / 9
                val sheet = Bitmap.createBitmap(cols * (w + 6), styles.size * (h + 6), Bitmap.Config.ARGB_8888)
                val canvas = Canvas(sheet)
                canvas.drawColor(-1)
                styles.forEachIndexed { y, style ->
                    repeat(cols) { x ->
                        val r = Recipe.create(style, base, Rng(seed * 1000L + y * 50 + x).next())
                        Renderer.get(context).renderSync(r, w, h)?.let { canvas.drawBitmap(it, x * (w + 6f), y * (h + 6f), null) }
                    }
                }
                File(context.getExternalFilesDir(null), "sheet.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
                pending.resultData = "ok"
            } finally {
                pending.finish()
            }
        }
    }
}
