package com.liftbook.app.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.opengl.Matrix
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.liftbook.app.data.Muscle
import com.liftbook.app.ui.theme.Indigo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

/*
 * Interactive 3D anatomy model.
 *
 * Mesh: assets/models/body.bin, built offline (see "3d source/tools") from the muscular and
 * skeletal systems of Z-Anatomy (z-anatomy.com, CC BY-SA 4.0), itself derived from BodyParts3D
 * (The Database Center for Life Science, CC BY-SA 2.1 JP). Every muscle is its own piece of
 * geometry tagged with a [Muscle], so a highlight is exactly that muscle's shape.
 *
 * Format v3: 'BODY', u32 version, u32 vertexCount, u32 indexCount, f32 half, u32 chunkCount,
 * chunkCount x (u32 firstVertex, u32 vertexCount, u32 firstIndex, u32 indexCount), then 12-byte
 * vertex records (i16 xyz, u8 muscle, u8 spare, i8 normal xyz, pad) and u16 indices local to their
 * chunk (chunks keep every draw under the 65k-vertex limit of 16-bit indices on GLES2).
 * Version 2 files are a single chunk with no chunk table.
 */

/** Camera yaw (degrees) that best shows each muscle: 0 front, 180 back, -90 the body's left side. */
private fun viewYaw(m: Muscle): Float = when (m) {
    Muscle.CHEST, Muscle.FRONT_DELTS, Muscle.BICEPS, Muscle.FOREARMS, Muscle.ABS, Muscle.QUADS, Muscle.ADDUCTORS -> 0f
    Muscle.OBLIQUES -> -35f
    Muscle.SIDE_DELTS -> -90f
    Muscle.REAR_DELTS, Muscle.TRAPS, Muscle.UPPER_BACK, Muscle.LATS, Muscle.LOWER_BACK,
    Muscle.TRICEPS, Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.CALVES -> 180f
}

/** Model data shared by the GPU upload and CPU-side tap picking. Loaded once per process. */
internal class BodyMesh(
    val vertexData: ByteBuffer,   // direct, ready for glBufferData
    val indexData: ByteBuffer,    // direct u16, local to each chunk
    val chunks: IntArray,         // 4 ints per chunk: firstVertex, vertexCount, firstIndex, indexCount
    val positions: FloatArray,    // xyz in model units (-1..1)
    val normals: ByteArray,       // xyz per vertex, -127..127
    val labels: ByteArray,        // per vertex: 0 = none, else Muscle.ordinal + 1
    val indices: IntArray,        // global vertex indices (for picking / adjacency)
) {
    /**
     * Where to point the camera for [muscle]: centre (x, y, z), the yaw (degrees) that shows it best,
     * and its width / height as seen from there. Seen from the side, only the near-side muscle is framed.
     */
    fun focus(muscle: Muscle): FloatArray? {
        val target = (muscle.ordinal + 1).toByte()
        val yawDeg = viewYaw(muscle)
        val r = Math.toRadians(yawDeg.toDouble()); val c = kotlin.math.cos(r); val s = kotlin.math.sin(r)
        val sideView = kotlin.math.abs(s) > 0.5
        var n = 0; var cx = 0.0; var cy = 0.0; var cz = 0.0
        var x0 = Double.MAX_VALUE; var x1 = -Double.MAX_VALUE; var y0 = Double.MAX_VALUE; var y1 = -Double.MAX_VALUE
        for (v in 0 until vertexCount) {
            if (labels[v] != target) continue
            val x = positions[v * 3].toDouble(); val y = positions[v * 3 + 1].toDouble(); val z = positions[v * 3 + 2].toDouble()
            if (sideView && x * s > 0) continue            // far-side copy of a left/right muscle
            n++; cx += x; cy += y; cz += z
            val xr = x * c + z * s
            if (xr < x0) x0 = xr; if (xr > x1) x1 = xr; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        if (n == 0) return null
        return floatArrayOf((cx / n).toFloat(), (cy / n).toFloat(), (cz / n).toFloat(), yawDeg, (x1 - x0).toFloat(), (y1 - y0).toFloat())
    }

    val vertexCount = labels.size
    val indexCount = indices.size
    val chunkCount = chunks.size / 4

    /** Vertex adjacency (CSR), used to feather the selection edge. */
    private val adjStart: IntArray
    private val adj: IntArray
    init {
        val deg = IntArray(vertexCount + 1)
        for (t in 0 until indexCount step 3) for (k in 0..2) deg[indices[t + k]] += 2
        adjStart = IntArray(vertexCount + 1)
        for (i in 0 until vertexCount) adjStart[i + 1] = adjStart[i] + deg[i]
        adj = IntArray(adjStart[vertexCount]); val fill = adjStart.copyOf()
        for (t in 0 until indexCount step 3) {
            val a = indices[t]; val b = indices[t + 1]; val c = indices[t + 2]
            adj[fill[a]++] = b; adj[fill[a]++] = c; adj[fill[b]++] = a; adj[fill[b]++] = c; adj[fill[c]++] = a; adj[fill[c]++] = b
        }
    }

    /** Per-vertex 0..255 membership of [muscle], lightly smoothed so any edge inside a mesh is a clean curve. */
    fun selectionWeights(muscle: Muscle?): ByteBuffer {
        val out = ByteBuffer.allocateDirect(vertexCount)
        if (muscle == null) return out
        val target = (muscle.ordinal + 1).toByte()
        var w = FloatArray(vertexCount) { if (labels[it] == target) 1f else 0f }
        repeat(2) {
            val n = FloatArray(vertexCount)
            for (v in 0 until vertexCount) {
                var s = w[v] * 2f; var c = 2f
                for (j in adjStart[v] until adjStart[v + 1]) { s += w[adj[j]]; c += 1f }
                n[v] = s / c
            }
            w = n
        }
        for (v in 0 until vertexCount) out.put(v, (w[v] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
        return out
    }

    companion object {
        private const val STRIDE = 12
        @Volatile private var cached: BodyMesh? = null

        fun load(context: Context): BodyMesh = cached ?: synchronized(this) {
            cached ?: read(context).also { cached = it }
        }

        private fun read(context: Context): BodyMesh {
            val bytes = context.assets.open("models/body.bin").use { it.readBytes() }
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            check(b.get() == 'B'.code.toByte() && b.get() == 'O'.code.toByte() && b.get() == 'D'.code.toByte() && b.get() == 'Y'.code.toByte()) { "bad body.bin" }
            val version = b.int
            val vc = b.int; val ic = b.int; b.float
            val chunks = if (version >= 3) IntArray(b.int * 4) { b.int } else intArrayOf(0, vc, 0, ic)
            val vStart = b.position()
            val vBytes = vc * STRIDE
            val positions = FloatArray(vc * 3); val labels = ByteArray(vc); val normals = ByteArray(vc * 3)
            for (i in 0 until vc) {
                val o = vStart + i * STRIDE
                positions[i * 3] = b.getShort(o) / 32767f
                positions[i * 3 + 1] = b.getShort(o + 2) / 32767f
                positions[i * 3 + 2] = b.getShort(o + 4) / 32767f
                labels[i] = b.get(o + 6)
                normals[i * 3] = b.get(o + 8); normals[i * 3 + 1] = b.get(o + 9); normals[i * 3 + 2] = b.get(o + 10)
            }
            val vertexData = ByteBuffer.allocateDirect(vBytes).order(ByteOrder.nativeOrder())
            vertexData.put(bytes, vStart, vBytes).position(0)
            val iStart = vStart + vBytes
            val indices = IntArray(ic)
            for (k in 0 until chunks.size / 4) {
                val first = chunks[k * 4]; val i0 = chunks[k * 4 + 2]; val n = chunks[k * 4 + 3]
                for (i in i0 until i0 + n) indices[i] = first + (b.getShort(iStart + i * 2).toInt() and 0xFFFF)
            }
            val indexData = ByteBuffer.allocateDirect(ic * 2).order(ByteOrder.LITTLE_ENDIAN)
            indexData.put(bytes, iStart, ic * 2).position(0)
            return BodyMesh(vertexData, indexData, chunks, positions, normals, labels, indices)
        }
    }

    /** Nearest muscle hit by the ray (Möller–Trumbore over every triangle), or null for bone / a miss. */
    fun pick(o: FloatArray, d: FloatArray): Muscle? {
        var best = Float.MAX_VALUE; var bestLabel = 0
        val p = positions; val idx = indices
        var t = 0
        while (t < indexCount) {
            val a = idx[t] * 3; val bI = idx[t + 1] * 3; val c = idx[t + 2] * 3
            val e1x = p[bI] - p[a]; val e1y = p[bI + 1] - p[a + 1]; val e1z = p[bI + 2] - p[a + 2]
            val e2x = p[c] - p[a]; val e2y = p[c + 1] - p[a + 1]; val e2z = p[c + 2] - p[a + 2]
            val px = d[1] * e2z - d[2] * e2y; val py = d[2] * e2x - d[0] * e2z; val pz = d[0] * e2y - d[1] * e2x
            val det = e1x * px + e1y * py + e1z * pz
            if (det > 1e-12f || det < -1e-12f) {
                val inv = 1f / det
                val sx = o[0] - p[a]; val sy = o[1] - p[a + 1]; val sz = o[2] - p[a + 2]
                val u = (sx * px + sy * py + sz * pz) * inv
                if (u in 0f..1f) {
                    val qx = sy * e1z - sz * e1y; val qy = sz * e1x - sx * e1z; val qz = sx * e1y - sy * e1x
                    val v = (d[0] * qx + d[1] * qy + d[2] * qz) * inv
                    if (v >= 0f && u + v <= 1f) {
                        val dist = (e2x * qx + e2y * qy + e2z * qz) * inv
                        if (dist > 0f && dist < best) { best = dist; bestLabel = labels[idx[t]].toInt() }
                    }
                }
            }
            t += 3
        }
        return if (bestLabel in 1..Muscle.entries.size) Muscle.entries[bestLabel - 1] else null
    }
}

/**
 * Camera shared by the renderer and tap picking so both agree exactly.
 * cam = [yaw degrees, zoom (1 = whole body), focus x, focus y, focus z] in model space.
 */
private object BodyCamera {
    const val FOV = 30f
    const val DIST = 4.15f
    /** Height of the visible slice through the focus point at zoom 1. */
    val VIEW_H = (2 * DIST * kotlin.math.tan(Math.toRadians(FOV / 2.0))).toFloat()

    fun mvp(cam: FloatArray, w: Int, h: Int, outMvp: FloatArray, outModel: FloatArray, outEye: FloatArray? = null) {
        val proj = FloatArray(16); val view = FloatArray(16); val pv = FloatArray(16)
        val r = Math.toRadians(cam[0].toDouble()); val c = kotlin.math.cos(r).toFloat(); val s = kotlin.math.sin(r).toFloat()
        // the focus point after the model has been turned
        val px = cam[2] * c + cam[4] * s; val py = cam[3]; val pz = -cam[2] * s + cam[4] * c
        val dist = DIST / cam[1]
        Matrix.perspectiveM(proj, 0, FOV, w.toFloat() / h.coerceAtLeast(1), 0.05f, 20f)
        Matrix.setLookAtM(view, 0, px, py, pz + dist, px, py, pz, 0f, 1f, 0f)
        Matrix.setRotateM(outModel, 0, cam[0], 0f, 1f, 0f)
        Matrix.multiplyMM(pv, 0, proj, 0, view, 0)
        Matrix.multiplyMM(outMvp, 0, pv, 0, outModel, 0)
        outEye?.let { it[0] = px; it[1] = py; it[2] = pz + dist }
    }

    /** Ray in model space through view pixel (px, py). */
    fun ray(cam: FloatArray, w: Int, h: Int, px: Float, py: Float): Pair<FloatArray, FloatArray> {
        val mvp = FloatArray(16); val model = FloatArray(16); val inv = FloatArray(16)
        mvp(cam, w, h, mvp, model)
        Matrix.invertM(inv, 0, mvp, 0)
        val nx = 2f * px / w - 1f; val ny = 1f - 2f * py / h
        fun unproject(z: Float): FloatArray {
            val r = FloatArray(4); Matrix.multiplyMV(r, 0, inv, 0, floatArrayOf(nx, ny, z, 1f), 0)
            return floatArrayOf(r[0] / r[3], r[1] / r[3], r[2] / r[3])
        }
        val near = unproject(-1f); val far = unproject(1f)
        val d = floatArrayOf(far[0] - near[0], far[1] - near[1], far[2] - near[2])
        return near to d
    }
}

/** Everything the GL thread needs to draw one frame; written from the UI thread. */
private class BodyRenderer {
    @Volatile var mesh: BodyMesh? = null
    @Volatile var cam = floatArrayOf(0f, 1f, 0f, 0f, 0f)   // yaw, zoom, focus xyz
    private val eye = FloatArray(3)
    @Volatile var weights: ByteBuffer? = null; private set  // per-vertex selection membership
    @Volatile private var weightsVersion = 0
    fun updateWeights(w: ByteBuffer) { weights = w; weightsVersion++ }
    private var uploadedWeights = -1; private var wbo = 0
    @Volatile var selectMix = 0f        // 0..1 fade-in of the selection colour
    @Volatile var colors = FloatArray(9) // body, selected, rim (rgb each)

    private var program = 0
    private var vbo = 0; private var ibo = 0; private var uploaded: BodyMesh? = null
    private val mvp = FloatArray(16); private val model = FloatArray(16)

    fun onCreated() {
        program = link(VERT, FRAG)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        uploaded = null
    }

    private fun upload(m: BodyMesh) {
        val ids = IntArray(3); GLES20.glGenBuffers(3, ids, 0); vbo = ids[0]; ibo = ids[1]; wbo = ids[2]; uploadedWeights = -1
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, m.vertexData.capacity(), m.vertexData, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, m.indexData.capacity(), m.indexData, GLES20.GL_STATIC_DRAW)
        uploaded = m
    }

    private fun bindMesh(prog: Int) {
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(prog, "uMvp"), 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(prog, "uModel"), 1, false, model, 0)
    }

    fun draw(w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val m = mesh ?: return
        if (uploaded !== m) upload(m)
        BodyCamera.mvp(cam, w, h, mvp, model, eye)
        val c = colors

        GLES20.glUseProgram(program)
        bindMesh(program)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uMix"), selectMix)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uBase"), c[0], c[1], c[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uSelCol"), c[3], c[4], c[5])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uRim"), c[6], c[7], c[8])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uEye"), eye[0], eye[1], eye[2])
        val aPos = GLES20.glGetAttribLocation(program, "aPos")
        val aNrm = GLES20.glGetAttribLocation(program, "aNrm")
        val aGroove = GLES20.glGetAttribLocation(program, "aGroove")
        val aSel = GLES20.glGetAttribLocation(program, "aSel")
        GLES20.glEnableVertexAttribArray(aPos); GLES20.glEnableVertexAttribArray(aNrm); GLES20.glEnableVertexAttribArray(aGroove)
        val wts = weights
        if (wts != null) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, wbo)
            val ver = weightsVersion
            if (ver != uploadedWeights) { GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, wts.capacity(), wts.position(0), GLES20.GL_DYNAMIC_DRAW); uploadedWeights = ver }
            GLES20.glEnableVertexAttribArray(aSel)
        } else {
            GLES20.glDisableVertexAttribArray(aSel); GLES20.glVertexAttrib1f(aSel, 0f)
        }
        val ch = m.chunks
        for (k in 0 until m.chunkCount) {
            val v0 = ch[k * 4]; val i0 = ch[k * 4 + 2]; val n = ch[k * 4 + 3]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_SHORT, true, 12, v0 * 12)
            GLES20.glVertexAttribPointer(aGroove, 1, GLES20.GL_UNSIGNED_BYTE, true, 12, v0 * 12 + 7)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_BYTE, true, 12, v0 * 12 + 8)
            if (wts != null) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, wbo)
                GLES20.glVertexAttribPointer(aSel, 1, GLES20.GL_UNSIGNED_BYTE, true, 1, v0)
            }
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, n, GLES20.GL_UNSIGNED_SHORT, i0 * 2)
        }
        GLES20.glDisableVertexAttribArray(aSel); GLES20.glDisableVertexAttribArray(aGroove)
    }

    private fun link(vs: String, fs: String): Int {
        fun compile(type: Int, src: String) = GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, src); GLES20.glCompileShader(it)
        }
        return GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, compile(GLES20.GL_VERTEX_SHADER, vs))
            GLES20.glAttachShader(it, compile(GLES20.GL_FRAGMENT_SHADER, fs))
            GLES20.glLinkProgram(it)
        }
    }

    companion object {
        private const val VERT = """
            attribute vec3 aPos; attribute vec3 aNrm; attribute float aSel; attribute float aGroove;
            uniform mat4 uMvp; uniform mat4 uModel;
            varying vec3 vN; varying vec3 vP; varying float vSel; varying float vGroove;
            void main() {
                vN = (uModel * vec4(aNrm, 0.0)).xyz;
                vP = (uModel * vec4(aPos, 1.0)).xyz;
                vSel = aSel;
                vGroove = aGroove;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }"""
        // Graphite body with an indigo rim; the selected muscle is filled in flat coral.
        private const val FRAG = """
            precision mediump float;
            varying vec3 vN; varying vec3 vP; varying float vSel; varying float vGroove;
            uniform float uMix;
            uniform vec3 uBase; uniform vec3 uSelCol; uniform vec3 uRim; uniform vec3 uEye;
            void main() {
                vec3 n = normalize(vN);
                vec3 v = normalize(uEye - vP);
                vec3 key = normalize(vec3(0.45, 0.65, 0.75));
                vec3 fill = normalize(vec3(-0.7, 0.1, 0.4));
                float dif = max(dot(n, key), 0.0) * 0.8 + max(dot(n, fill), 0.0) * 0.3;
                float hemi = 0.5 + 0.5 * n.y;
                float facing = max(dot(n, v), 0.0);
                float rim = pow(1.0 - facing, 4.0);
                vec3 col = uBase * (0.18 + 1.0 * dif + 0.2 * hemi);
                col += vec3(pow(max(dot(n, normalize(key + v)), 0.0), 28.0)) * 0.12;
                col += uRim * rim * 0.45;

                float inside = smoothstep(0.42, 0.58, vSel) * uMix;
                vec3 coral = uSelCol * (0.8 + 0.28 * dif);
                col = mix(col, coral, inside);
                gl_FragColor = vec4(col, 1.0);
            }"""
    }
}

/** Minimal render-on-demand EGL thread for a TextureView (plays nicely with Compose clipping and scrolling). */
private class GlThread(private val texture: SurfaceTexture, private val renderer: BodyRenderer) : Thread("body-gl") {
    private val lock = Object()
    private var dirty = true
    private var running = true
    private var width = 1; private var height = 1

    fun requestRender() = synchronized(lock) { dirty = true; lock.notifyAll() }
    fun resize(w: Int, h: Int) = synchronized(lock) { width = w; height = h; dirty = true; lock.notifyAll() }
    fun quit() { synchronized(lock) { running = false; lock.notifyAll() }; join(1000) }

    private fun chooseConfig(display: android.opengl.EGLDisplay): EGLConfig? {
        fun attempt(samples: Int): EGLConfig? {
            val attrs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL14.EGL_SAMPLES, samples,
                EGL14.EGL_NONE,
            )
            val out = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            return if (EGL14.eglChooseConfig(display, attrs, 0, out, 0, 1, n, 0) && n[0] > 0) out[0] else null
        }
        return attempt(4) ?: attempt(0)
    }

    override fun run() {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2)
        if (!EGL14.eglInitialize(display, ver, 0, ver, 1)) return
        val config = chooseConfig(display) ?: return
        val ctx = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        val surface = Surface(texture)
        val egl = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        try {
            if (egl == EGL14.EGL_NO_SURFACE || !EGL14.eglMakeCurrent(display, egl, egl, ctx)) return
            renderer.onCreated()
            while (true) {
                val w: Int; val h: Int
                synchronized(lock) {
                    while (running && !dirty) lock.wait()
                    if (!running) return
                    dirty = false; w = width; h = height
                }
                renderer.draw(w, h)
                EGL14.eglSwapBuffers(display, egl)
            }
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, egl)
            EGL14.eglDestroyContext(display, ctx)
            EGL14.eglReleaseThread()
            surface.release()
        }
    }
}

private fun FloatArray.put(i: Int, c: Color) { this[i] = c.red; this[i + 1] = c.green; this[i + 2] = c.blue }

/**
 * Rotatable, tappable 3D body. Drag sideways to spin (with fling), tap a muscle to select it,
 * tap bare skin or empty space to clear. [yaw] lets the caller drive the angle (e.g. Front/Back buttons).
 */
@Composable
fun MuscleModel3D(
    selected: Muscle?,
    onSelect: (Muscle?) -> Unit,
    yaw: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val mesh by produceState<BodyMesh?>(null) { value = withContext(Dispatchers.IO) { BodyMesh.load(context.applicationContext) } }
    val renderer = remember { BodyRenderer() }
    val thread = remember { arrayOfNulls<GlThread>(1) }
    val size = remember { IntArray(2) }
    val selectMix = remember { Animatable(0f) }
    val zoom = remember { Animatable(1f) }
    val fx = remember { Animatable(0f) }; val fy = remember { Animatable(0f) }; val fz = remember { Animatable(0f) }
    fun camNow() = floatArrayOf(yaw.value, zoom.value, fx.value, fy.value, fz.value)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // App palette: graphite body, slightly lifted muscle groups, coral selection, indigo rim light.
    renderer.colors = remember(cs.primary) {
        FloatArray(9).apply {
            put(0, Color(0xFF45454F)); put(3, cs.primary); put(6, Indigo)
        }
    }
    fun redraw() = thread[0]?.requestRender()

    LaunchedEffect(mesh) { renderer.mesh = mesh; redraw() }
    LaunchedEffect(selected, mesh) {
        val m = mesh ?: return@LaunchedEffect
        val glide = tween<Float>(750, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        if (selected != null) {
            val (w, f) = withContext(Dispatchers.Default) { m.selectionWeights(selected) to m.focus(selected) }
            selectMix.snapTo(0f); renderer.updateWeights(w)
            launch { selectMix.animateTo(1f, tween(320)) }
            if (f != null) {
                // Turn the muscle toward the viewer (shortest way round) and fill ~60% of the view with it.
                val turns = kotlin.math.round((yaw.value - f[3]) / 360f) * 360f
                val aspect = if (size[1] > 0) size[0].toFloat() / size[1] else 0.75f
                val fit = kotlin.math.min(0.6f * BodyCamera.VIEW_H / f[5].coerceAtLeast(0.05f),
                    0.6f * BodyCamera.VIEW_H * aspect / f[4].coerceAtLeast(0.05f))
                launch { yaw.animateTo(f[3] + turns, glide) }
                launch { zoom.animateTo(fit.coerceIn(1f, 3.2f), glide) }
                launch { fx.animateTo(f[0], glide) }; launch { fy.animateTo(f[1], glide) }; launch { fz.animateTo(f[2], glide) }
            }
        } else {
            launch { selectMix.animateTo(0f, tween(200)) }
            launch { zoom.animateTo(1f, glide) }
            launch { fx.animateTo(0f, glide) }; launch { fy.animateTo(0f, glide) }; launch { fz.animateTo(0f, glide) }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { camNow() to selectMix.value }.collect { (c, s) ->
            renderer.cam = c; renderer.selectMix = s; redraw()
        }
    }
    DisposableEffect(Unit) { onDispose { thread[0]?.quit(); thread[0] = null } }

    Box(modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            size[0] = w; size[1] = h
                            thread[0] = GlThread(st, renderer).also { it.resize(w, h); it.start() }
                        }
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            size[0] = w; size[1] = h; thread[0]?.resize(w, h)
                        }
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            thread[0]?.quit(); thread[0] = null; return true
                        }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                }
            },
        )
        // Gesture layer above the TextureView.
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { tracker.resetTracking(); scope.launch { yaw.stop() } },
                        onDragEnd = {
                            val v = tracker.calculateVelocity().x * 0.35f
                            scope.launch { yaw.animateDecay(v, exponentialDecay(frictionMultiplier = 1.6f)) }
                        },
                        onDragCancel = { scope.launch { yaw.animateTo(yaw.value, spring()) } },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            scope.launch { yaw.snapTo(yaw.value + dx * 0.35f) }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val m = mesh ?: return@detectTapGestures
                        val w = size[0]; val h = size[1]
                        if (w <= 0 || h <= 0) return@detectTapGestures
                        val cam = camNow()
                        scope.launch {
                            val hit = withContext(Dispatchers.Default) {
                                val (o, d) = BodyCamera.ray(cam, w, h, pos.x, pos.y)
                                m.pick(o, d)
                            }
                            currentOnSelect(hit)
                        }
                    }
                },
        )
    }
}
