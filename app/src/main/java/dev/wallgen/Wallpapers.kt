package dev.wallgen

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.view.WindowManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object Wallpapers {
    const val HOME = WallpaperManager.FLAG_SYSTEM
    const val LOCK = WallpaperManager.FLAG_LOCK

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Full screen in portrait, in real pixels, including the bars and the cutout. */
    fun screenSize(context: Context): Point {
        val wm = context.getSystemService(WindowManager::class.java)
        val p = Point()
        if (Build.VERSION.SDK_INT >= 30) {
            wm.maximumWindowMetrics.bounds.let { p.set(it.width(), it.height()) }
        } else {
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealSize(p)
        }
        return if (p.x <= p.y) p else Point(p.y, p.x)
    }

    fun apply(context: Context, recipe: Recipe, target: Int, done: (Boolean) -> Unit) = background(context, recipe, done) { app, bitmap ->
        // Exactly the screen size, with the crop spelled out: the system then has
        // nothing to guess or scale, on the home screen or on the lock screen.
        WallpaperManager.getInstance(app).setBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), true, target) != 0
    }

    /** Lossless PNG in Pictures/Wallbrew. */
    fun export(context: Context, recipe: Recipe, done: (Boolean) -> Unit) = background(context, recipe, done) { app, bitmap ->
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "wallbrew_${recipe.style.id}_$stamp.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallbrew")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = app.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@background false
        val ok = runCatching {
            resolver.openOutputStream(uri)!!.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }.getOrDefault(false)
        if (ok) resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        else resolver.delete(uri, null, null)
        ok
    }

    private fun background(context: Context, recipe: Recipe, done: (Boolean) -> Unit, work: (Context, Bitmap) -> Boolean) {
        val app = context.applicationContext
        val size = screenSize(context)
        worker.execute {
            val ok = try {
                Renderer.get(app).renderSync(recipe, size.x, size.y)?.let { work(app, it) } ?: false
            } catch (e: Exception) {
                Log.e("Wallbrew", "wallpaper job failed", e)
                false
            }
            main.post { done(ok) }
        }
    }
}
