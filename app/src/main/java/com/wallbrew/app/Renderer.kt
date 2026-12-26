package com.wallbrew.app

import android.content.Context
import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES30.*
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.atomic.AtomicLong

/**
 * Draws recipes off screen with GLES 3. Thumbnails, preview and the final wallpaper
 * all go through here, so what the user sees is exactly what gets set.
 */
class Renderer private constructor(private val context: Context) {

    private class Job(
        val recipe: Recipe, val w: Int, val h: Int, val priority: Int, val order: Long,
        val wanted: () -> Boolean, val done: (Bitmap?) -> Unit, val onMain: Boolean,
    ) : Comparable<Job> {
        override fun compareTo(other: Job) =
            compareValuesBy(this, other, { -it.priority }, { it.order })
    }

    private val queue = PriorityBlockingQueue<Job>()
    private val counter = AtomicLong()
    private val main = Handler(Looper.getMainLooper())
    private val programs = HashMap<Style, Int>()
    private var buffer: ByteBuffer? = null
    private var halfFloat = false

    init {
        Thread(::loop, "wallbrew-render").apply { isDaemon = true }.start()
        // Compile every style while the user is still looking at the first screen.
        // Lowest priority: anything really requested goes first.
        for (style in Style.entries) {
            queue += Job(Recipe(style, listOf(0, 0), 1), 8, 8, -1, counter.incrementAndGet(), { style !in programs }, {}, false)
        }
    }

    /** [wanted] is checked right before drawing, so scrolled-away thumbnails cost nothing. */
    fun render(recipe: Recipe, w: Int, h: Int, priority: Int = 0, wanted: () -> Boolean = { true }, done: (Bitmap?) -> Unit) {
        queue += Job(recipe, w, h, priority, counter.incrementAndGet(), wanted, done, true)
    }

    /** Blocking variant for background threads. */
    fun renderSync(recipe: Recipe, w: Int, h: Int): Bitmap? {
        val out = java.util.concurrent.SynchronousQueue<Array<Bitmap?>>()
        queue += Job(recipe, w, h, 9, counter.incrementAndGet(), { true }, { out.put(arrayOf(it)) }, false)
        return out.take()[0]
    }

    private fun loop() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY)
        initGl()
        while (true) {
            val job = queue.take()
            if (!job.wanted()) continue
            val start = System.nanoTime()
            val bitmap = try {
                draw(job.recipe, job.w, job.h)
            } catch (e: Exception) {
                Log.e(TAG, "render failed: ${job.recipe}", e)
                null
            }
            if (BuildConfig.DEBUG) Log.d(TAG, "${job.recipe.style.id} ${job.w}x${job.h} ${(System.nanoTime() - start) / 1000000} ms")
            if (job.onMain) {
                // Uploaded to the GPU here rather than on the interface's thread.
                val shown = bitmap?.copy(Bitmap.Config.HARDWARE, false) ?: bitmap
                main.post { job.done(shown) }
            } else job.done(bitmap)
        }
    }

    private fun initGl() {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        EGL14.eglInitialize(display, IntArray(1), 0, IntArray(1), 0)
        val configs = arrayOfNulls<EGLConfig>(1)
        EGL14.eglChooseConfig(
            display,
            intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, 0x40 /* ES3 */, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE,
            ), 0, configs, 0, 1, IntArray(1), 0,
        )
        // Low GPU priority: the interface is drawn by the same GPU and must win.
        val extensions = EGL14.eglQueryString(display, EGL14.EGL_EXTENSIONS).orEmpty()
        val attributes = mutableListOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3)
        if ("EGL_IMG_context_priority" in extensions) attributes += listOf(0x3100 /* PRIORITY_LEVEL */, 0x3103 /* LOW */)
        val ctx = EGL14.eglCreateContext(
            display, configs[0], EGL14.EGL_NO_CONTEXT, (attributes + EGL14.EGL_NONE).toIntArray(), 0,
        )
        val surface = EGL14.eglCreatePbufferSurface(
            display, configs[0], intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0,
        )
        check(EGL14.eglMakeCurrent(display, surface, surface, ctx)) { "EGL init failed: ${EGL14.eglGetError()}" }
        glDisable(GL_DITHER)
        glDisable(GL_BLEND)
        val gl = glGetString(GL_EXTENSIONS).orEmpty()
        halfFloat = "EXT_color_buffer_half_float" in gl || "EXT_color_buffer_float" in gl
    }

    private fun draw(recipe: Recipe, w: Int, h: Int): Bitmap {
        val program = programs.getOrPut(recipe.style) { build(recipe.style) }
        glUseProgram(program)
        uniforms(program, recipe, w, h)
        val pass = glGetUniformLocation(program, "uPass")
        val twoPass = recipe.style.edges && halfFloat
        val scene = if (twoPass) Target(w, h, GL_RGBA16F) else null
        var target: Target? = null
        try {
            if (scene != null) {
                glUniform1i(pass, 0)
                scene.fill()
            }
            target = Target(w, h, GL_RGBA8)
            glBindTexture(GL_TEXTURE_2D, scene?.texture ?: 0)
            glUniform1i(pass, if (scene != null) 1 else if (recipe.style.edges) 3 else 2)
            target.fill()

            val size = w * h * 4
            val buf = buffer?.takeIf { it.capacity() >= size }
                ?: ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { buffer = it }
            buf.clear()
            glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf)
            check(glGetError() == GL_NO_ERROR) { "GL error" }
            buf.position(0).limit(size)
            return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                copyPixelsFromBuffer(buf)
                setHasAlpha(false)
            }
        } finally {
            scene?.delete()
            target?.delete()
        }
    }

    private class Target(val w: Int, val h: Int, format: Int) {
        private val ids = IntArray(2)
        val texture get() = ids[0]

        init {
            glGenTextures(1, ids, 0)
            glGenFramebuffers(1, ids, 1)
            glBindTexture(GL_TEXTURE_2D, ids[0])
            glTexStorage2D(GL_TEXTURE_2D, 1, format, w, h)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST)
            glBindFramebuffer(GL_FRAMEBUFFER, ids[1])
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, ids[0], 0)
            glBindTexture(GL_TEXTURE_2D, 0)
            check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "framebuffer ${w}x$h" }
        }

        /**
         * Draws in strips and waits after each, growing or shrinking them to take about
         * [CHUNK_NS]. Between strips the GPU is free, so the interface never waits long.
         */
        fun fill() {
            glViewport(0, 0, w, h)
            glEnable(GL_SCISSOR_TEST)
            var y = 0
            var rows = (40_000 / w).coerceAtLeast(16)
            while (y < h) {
                val start = System.nanoTime()
                val n = minOf(rows, h - y)
                glScissor(0, y, w, n)
                glDrawArrays(GL_TRIANGLES, 0, 3)
                glFinish()
                y += n
                val factor = CHUNK_NS.toFloat() / (System.nanoTime() - start).coerceAtLeast(1)
                rows = (rows * factor.coerceIn(0.4f, 3f)).toInt().coerceAtLeast(8)
            }
            glDisable(GL_SCISSOR_TEST)
        }

        fun delete() {
            glBindFramebuffer(GL_FRAMEBUFFER, 0)
            glDeleteFramebuffers(1, ids, 1)
            glDeleteTextures(1, ids, 0)
        }
    }

    private fun uniforms(p: Int, r: Recipe, w: Int, h: Int) {
        fun loc(name: String) = glGetUniformLocation(p, name)
        val rng = Rng(r.seed)
        val n = r.colors.size.coerceAtMost(Recipe.MAX_COLORS)
        val lab = FloatArray(Recipe.MAX_COLORS * 3)
        val colors = Palettes.darken(r.colors.take(n), r.tune.dark)
        for (i in 0 until n) colors[i].toLab().forEachIndexed { k, v -> lab[i * 3 + k] = v.toFloat() }
        val rand = FloatArray(24) { rng.float() }
        // Uneven colour stops: another source of variety with the same palette.
        val stops = FloatArray(Recipe.MAX_COLORS)
        for (i in 1 until n) stops[i] = stops[i - 1] + rng.range(0.55f, 1.45f)
        val last = if (n > 1) stops[n - 1] else 1f
        for (i in stops.indices) stops[i] /= last

        glUniform2f(loc("uRes"), w.toFloat(), h.toFloat())
        glUniform1ui(loc("uSeed"), (r.seed xor (r.seed ushr 32)).toInt())
        glUniform3fv(loc("uCol"), Recipe.MAX_COLORS, lab, 0)
        glUniform1fv(loc("uStop"), Recipe.MAX_COLORS, stops, 0)
        glUniform1i(loc("uN"), n)
        glUniform1fv(loc("uR"), 24, rand, 0)
        // A linear gradient fits itself to the screen at any angle; everything else is zoomed and turned as a whole.
        val own = r.style == Style.LINEAR || r.tune.old
        val angle = Math.toRadians(r.tune.angle.toDouble()).toFloat()
        glUniform1f(loc("uScale"), if (own) r.tune.scale else 1f)
        glUniform1f(loc("uAngle"), if (own) angle else 0f)
        glUniform2f(loc("uCamera"), if (own) 0f else angle, if (own) 1f else r.tune.scale)
        glUniform1i(loc("uOld"), if (r.tune.old) 1 else 0)
        glUniform1f(loc("uContrast"), r.tune.contrast)
        glUniform1f(loc("uShade"), r.tune.shade)
        glUniform1f(loc("uGrain"), r.tune.grain)
        glUniform1f(loc("uDark"), r.tune.dark)
        glUniform1i(loc("uSmooth"), if (r.tune.smooth) 1 else 0)
        // How the halves of a symmetric gradient meet: softness of the middle and horizontal stretch.
        if (r.tune.mirror) glUniform2f(loc("uFold"), 0.3f, 0.35f) else glUniform2f(loc("uFold"), 0f, 0f)
        glUniform2f(loc("uShift"), r.tune.x, r.tune.y)
        glUniform1i(loc("uSamples"), 4)
        glUniform1f(loc("uUnit"), minOf(w, h).toFloat())
        glUniform4f(loc("uView"), 0f, 0f, 1f, 0f)
        glUniform2f(loc("uLabOrigin"), 0f, 0f)
        glUniform1i(loc("uLab"), 0)
    }

    private fun build(style: Style): Int {
        fun asset(name: String) = context.assets.open("shaders/$name.glsl").bufferedReader().use { it.readText() }
        val fragment = buildString {
            append("#version 300 es\n")
            append(asset("common")).append(asset(style.id)).append(asset("main"))
        }
        // Compiling takes far longer than drawing, so the driver's result is kept between launches.
        val key = "${Build.FINGERPRINT}|${glGetString(GL_VERSION)}|$fragment".hashCode().toUInt().toString(16)
        val file = File(context.codeCacheDir, "${style.id}-$key.prog")
        restore(file)?.let { return it }

        val vertex = "#version 300 es\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.-1.,0.,1.);}"
        val program = glCreateProgram()
        glProgramParameteri(program, GL_PROGRAM_BINARY_RETRIEVABLE_HINT, GL_TRUE)
        for ((type, source) in listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment)) {
            val s = glCreateShader(type)
            glShaderSource(s, source)
            glCompileShader(s)
            val ok = IntArray(1)
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "shader ${style.id}: ${glGetShaderInfoLog(s)}" }
            glAttachShader(program, s)
            glDeleteShader(s)
        }
        glLinkProgram(program)
        val ok = IntArray(1)
        glGetProgramiv(program, GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "link ${style.id}: ${glGetProgramInfoLog(program)}" }
        save(program, file)
        return program
    }

    private fun restore(file: File): Int? {
        val bytes = runCatching { file.readBytes() }.getOrNull()?.takeIf { it.size > 4 } ?: return null
        val data = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes)
        data.flip()
        val format = data.int
        val program = glCreateProgram()
        glProgramBinary(program, format, data.slice(), bytes.size - 4)
        val ok = IntArray(1)
        glGetProgramiv(program, GL_LINK_STATUS, ok, 0)
        if (ok[0] != 0) return program
        while (glGetError() != GL_NO_ERROR) Unit
        glDeleteProgram(program)
        file.delete()
        return null
    }

    private fun save(program: Int, file: File) {
        val length = IntArray(1)
        glGetProgramiv(program, GL_PROGRAM_BINARY_LENGTH, length, 0)
        if (length[0] <= 0) return
        val format = IntArray(1)
        val data = ByteBuffer.allocateDirect(length[0])
        glGetProgramBinary(program, length[0], length, 0, format, 0, data)
        if (glGetError() != GL_NO_ERROR) return
        val bytes = ByteArray(length[0]).also { data.position(0); data.get(it) }
        val head = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder()).putInt(format[0]).array()
        runCatching {
            val tmp = File(file.path + ".tmp")
            tmp.writeBytes(head + bytes)
            tmp.renameTo(file)
        }
    }

    companion object {
        private const val TAG = "Wallbrew"
        private const val CHUNK_NS = 4_000_000L

        @Volatile private var instance: Renderer? = null
        fun get(context: Context): Renderer = instance ?: synchronized(this) {
            instance ?: Renderer(context.applicationContext).also { instance = it }
        }
    }
}
