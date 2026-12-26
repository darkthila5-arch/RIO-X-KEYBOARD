package com.rio.board

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * The scenery live themes: Ocean sunset, Sakura night, Beat wave and Fireflies.
 * Everything is drawn in code. Shaders and fixed shapes are built once per size ([resize]);
 * a frame only moves them. [energy] is 1 right after a key press and fades to 0.
 */
class LiveScenes(private val kind: LiveKind, private val d: Float) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val petal = Path()
    private val scenery = Path()
    private val rnd = java.util.Random(21)
    private val n = 46
    private val rx = FloatArray(n) { rnd.nextFloat() }
    private val ry = FloatArray(n) { rnd.nextFloat() }
    private val rs = FloatArray(n) { rnd.nextFloat() }
    private val rp = FloatArray(n) { rnd.nextFloat() * 6.2831855f }

    private var w = 0f
    private var h = 0f
    private var sky: Shader? = null
    private var halo: Shader? = null
    private var water: Shader? = null

    private fun c(v: Long) = v.toInt()

    private fun vertical(top: Float, bottom: Float, vararg colors: Long): Shader = LinearGradient(
        0f, top, 0f, bottom, IntArray(colors.size) { colors[it].toInt() }, null, Shader.TileMode.CLAMP
    )

    fun resize(width: Float, height: Float) {
        w = width
        h = height
        scenery.reset()
        when (kind) {
            LiveKind.OCEAN -> {
                sky = vertical(0f, h * 0.55f, 0xFF14163A, 0xFF5B2F63, 0xFFE0705A, 0xFFFFC27A)
                water = vertical(h * 0.55f, h, 0xFF2A4F78, 0xFF0A2542, 0xFF041222)
                halo = sun(w * 0.5f, h * 0.52f, h * 0.45f, 0xFFFFE3A8)
            }
            LiveKind.SAKURA -> {
                sky = vertical(0f, h, 0xFF15102E, 0xFF3B1E4A, 0xFF7A3B63)
                halo = sun(w * 0.80f, h * 0.22f, h * 0.38f, 0xFFFFE9F1)
                // a branch reaching in from the top left corner
                scenery.moveTo(0f, h * 0.02f)
                scenery.quadTo(w * 0.18f, h * 0.10f, w * 0.34f, h * 0.20f)
                scenery.moveTo(w * 0.15f, h * 0.09f)
                scenery.quadTo(w * 0.20f, h * 0.20f, w * 0.19f, h * 0.30f)
                scenery.moveTo(w * 0.24f, h * 0.14f)
                scenery.quadTo(w * 0.34f, h * 0.09f, w * 0.42f, h * 0.11f)
            }
            LiveKind.PULSE -> {
                sky = vertical(0f, h, 0xFF05060A, 0xFF101426, 0xFF1C1408)
                halo = sun(w * 0.5f, h * 0.85f, h * 0.8f, 0xFFB8791F)
            }
            else -> {
                sky = vertical(0f, h, 0xFF030B1C, 0xFF0B2538, 0xFF12403F)
                water = vertical(h * 0.74f, h, 0xFF0E3440, 0xFF02090F)
                halo = sun(w * 0.22f, h * 0.20f, h * 0.30f, 0xFFD8F0FF)
                // far hills
                scenery.moveTo(0f, h * 0.74f)
                val ys = floatArrayOf(0.60f, 0.50f, 0.62f, 0.55f, 0.44f, 0.58f, 0.52f, 0.66f)
                ys.forEachIndexed { i, y -> scenery.lineTo(w * i / (ys.size - 1), h * y) }
                scenery.lineTo(w, h * 0.74f)
                scenery.close()
            }
        }
        // one petal, pointing up, about 2 units tall
        petal.reset()
        petal.moveTo(0f, 1f)
        petal.cubicTo(-1.1f, 0.2f, -0.8f, -1f, -0.2f, -0.9f)
        petal.lineTo(0f, -0.6f)
        petal.lineTo(0.2f, -0.9f)
        petal.cubicTo(0.8f, -1f, 1.1f, 0.2f, 0f, 1f)
        petal.close()
    }

    private fun sun(x: Float, y: Float, r: Float, color: Long): Shader {
        val rgb = color.toInt() and 0xFFFFFF
        return RadialGradient(
            x, y, max(1f, r),
            intArrayOf(rgb or (0xE6 shl 24), rgb or (0x40 shl 24), rgb),
            floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP
        )
    }

    fun draw(canvas: Canvas, t: Float, energy: Float) {
        p.reset()
        p.isAntiAlias = true
        fill(canvas, sky)
        when (kind) {
            LiveKind.OCEAN -> ocean(canvas, t, energy)
            LiveKind.SAKURA -> sakura(canvas, t, energy)
            LiveKind.PULSE -> pulse(canvas, t, energy)
            else -> fireflies(canvas, t, energy)
        }
        p.shader = null
        p.style = Paint.Style.FILL
    }

    private fun fill(canvas: Canvas, shader: Shader?) {
        p.shader = shader
        canvas.drawRect(0f, 0f, w, h, p)
        p.shader = null
    }

    /** A filled swell: everything under a moving double sine. Returns with [path] holding it. */
    private fun swell(y: Float, amp: Float, len: Float, shift: Float) {
        path.reset()
        val step = 8f * d
        var x = -step                                   // start off screen so no side edge shows
        path.moveTo(x, h)
        while (x < w + step) {
            val a = x / (len * d) + shift
            path.lineTo(x, y + sin(a) * amp + sin(a * 2.1f + shift * 0.7f) * amp * 0.35f)
            x += step
        }
        path.lineTo(x, h)
        path.close()
    }

    /** Fill the current [path], then give its top edge a thin bright line (foam / shine). */
    private fun paintSwell(canvas: Canvas, body: Int, edge: Int) {
        p.style = Paint.Style.FILL
        p.color = body
        canvas.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.3f * d
        p.color = edge
        canvas.drawPath(path, p)
        p.style = Paint.Style.FILL
    }

    private fun ocean(canvas: Canvas, t: Float, energy: Float) {
        // stars high up, the sun sitting on the horizon
        p.color = c(0xFFFFFFFF)
        for (i in 0 until 18) {
            p.alpha = (70 + 60 * sin(t * 1.4f + rp[i])).toInt()
            canvas.drawCircle(rx[i] * w, ry[i] * h * 0.28f, (0.6f + rs[i]) * d, p)
        }
        p.alpha = 255
        fill(canvas, halo)
        p.color = c(0xFFFFE9B8)
        canvas.drawCircle(w * 0.5f, h * 0.54f, h * 0.11f, p)
        // sea
        p.color = c(0xFF000000)
        p.shader = water
        canvas.drawRect(0f, h * 0.55f, w, h, p)
        p.shader = null
        // the sun's broken reflection
        p.color = c(0xFFFFD59A)
        for (i in 0 until 12) {
            val y = h * (0.57f + i * 0.033f)
            val half = h * (0.05f + i * 0.012f) * (0.65f + 0.35f * sin(t * 2f + i * 1.9f))
            p.alpha = 150 - i * 9
            val cx = w * 0.5f + sin(t * 1.3f + i) * 4f * d
            canvas.drawRoundRect(cx - half, y, cx + half, y + 2f * d, d, d, p)
        }
        val lift = 1f + energy * 0.6f
        swell(h * 0.66f, h * 0.018f * lift, 34f, t * 0.9f)
        paintSwell(canvas, c(0x66256089), c(0x59BFE8FF))
        swell(h * 0.76f, h * 0.032f * lift, 48f, -t * 1.1f)
        paintSwell(canvas, c(0x99123F68), c(0x8CDDF3FF))
        swell(h * 0.88f, h * 0.045f * lift, 62f, t * 1.4f)
        paintSwell(canvas, c(0xE6082746), c(0xCCFFFFFF))
    }

    private fun sakura(canvas: Canvas, t: Float, energy: Float) {
        fill(canvas, halo)
        p.color = c(0xFFFFF2F6)
        canvas.drawCircle(w * 0.80f, h * 0.22f, h * 0.09f, p)
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 4f * d
        p.color = c(0xFF2A1420)
        canvas.drawPath(scenery, p)
        p.style = Paint.Style.FILL
        // blossoms on the branch
        val bx = floatArrayOf(0.06f, 0.15f, 0.19f, 0.25f, 0.34f, 0.42f, 0.30f, 0.19f)
        val by = floatArrayOf(0.04f, 0.09f, 0.30f, 0.145f, 0.20f, 0.11f, 0.11f, 0.20f)
        for (i in bx.indices) {
            for (k in 0 until 5) {
                flower(canvas, bx[i] * w, by[i] * h, 5.5f * d, k * 72f + i * 23f, 0f, 4.6f * d, c(0xFFF7A8C4))
            }
            p.color = c(0xFFFFE08A)
            canvas.drawCircle(bx[i] * w, by[i] * h, 1.8f * d, p)
        }
        // hills of blossom and water below
        val lift = 1f + energy * 0.7f
        swell(h * 0.78f, h * 0.030f * lift, 55f, t * 0.6f)
        paintSwell(canvas, c(0x668E3F73), c(0x66FFC4DC))
        swell(h * 0.87f, h * 0.036f * lift, 42f, -t * 0.9f)
        paintSwell(canvas, c(0x99562555), c(0x99FFD6E7))
        swell(h * 0.95f, h * 0.030f * lift, 30f, t * 1.2f)
        paintSwell(canvas, c(0xCC2E1538), c(0xB3FFEAF3))
        // falling petals: they sway, turn and flip as they drop
        for (i in 0 until 30) {
            val speed = (14f + rs[i] * 24f) * d
            val y = (ry[i] * h + t * speed) % (h + 24f * d) - 12f * d
            var x = (rx[i] * w + t * 9f * d + sin(t * (0.8f + rs[i]) + rp[i]) * 18f * d) % (w + 24f * d)
            if (x < 0f) x += w + 24f * d
            val size = (3.2f + rs[i] * 3.6f) * d
            val flip = 0.35f + 0.65f * abs(sin(t * (1.2f + rs[i]) + rp[i]))
            canvas.save()
            canvas.translate(x - 12f * d, y)
            canvas.rotate(t * (30f + rs[i] * 50f) + rp[i] * 57f)
            canvas.scale(size * flip, size)
            p.color = if (i % 3 == 0) c(0xE6FFD9E6) else c(0xE6F58FB5)
            canvas.drawPath(petal, p)
            canvas.restore()
        }
    }

    private fun flower(canvas: Canvas, x: Float, y: Float, size: Float, turn: Float, dx: Float, out: Float, color: Int) {
        canvas.save()
        canvas.translate(x + dx, y)
        canvas.rotate(turn)
        canvas.translate(0f, -out)
        canvas.scale(size, size)
        p.color = color
        canvas.drawPath(petal, p)
        canvas.restore()
    }

    /** Two glowing lines like a music visualiser; typing makes them jump. */
    private fun pulse(canvas: Canvas, t: Float, energy: Float) {
        fill(canvas, halo)
        // drifting golden dots
        p.color = c(0xFFD9FF66)
        for (i in 0 until n) {
            var y = (ry[i] * h - t * (5f + rs[i] * 11f) * d) % h
            if (y < 0f) y += h
            p.alpha = (110 + 100 * sin(t * (1f + rs[i]) + rp[i])).toInt().coerceIn(0, 255)
            canvas.drawCircle(rx[i] * w + sin(t * 0.6f + rp[i]) * 7f * d, y, (0.7f + rs[i] * 1.4f) * d, p)
        }
        p.alpha = 255
        visualiser(canvas, t, h * 0.74f, h * (0.13f + 0.12f * energy), 1f, c(0xFFFFFFFF))
        visualiser(canvas, t * 1.3f + 2f, h * 0.76f, h * (0.08f + 0.09f * energy), -0.8f, c(0xFFFFD27A))
    }

    private fun visualiser(canvas: Canvas, t: Float, mid: Float, amp: Float, side: Float, color: Int) {
        path.reset()
        val points = 72
        for (i in 0..points) {
            val u = i / points.toFloat()
            val m = abs(u - 0.5f) * 2f                    // mirrored around the middle
            val beat = sin(m * 11f - t * 3.1f) * 0.55f + sin(m * 23f + t * 4.3f) * 0.3f + sin(m * 5f + t * 1.7f) * 0.45f
            val edge = 4f * u * (1f - u)                  // calm at both ends
            val y = mid - beat * amp * side * (0.25f + 0.75f * m) * (0.3f + 0.7f * edge) * 1.3f
            if (i == 0) path.moveTo(0f, y) else path.lineTo(u * w, y)
        }
        glowLine(canvas, color)
    }

    /** The current [path] as a neon line: wide faint strokes first, a thin bright one on top. */
    private fun glowLine(canvas: Canvas, color: Int) {
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        val rgb = color and 0xFFFFFF
        for ((width, alpha) in GLOW) {
            p.strokeWidth = width * d
            p.color = rgb or (alpha shl 24)
            canvas.drawPath(path, p)
        }
        p.style = Paint.Style.FILL
    }

    private fun fireflies(canvas: Canvas, t: Float, energy: Float) {
        p.color = c(0xFFFFFFFF)
        for (i in 0 until 30) {
            p.alpha = (90 + 80 * sin(t * (0.7f + rs[i]) + rp[i])).toInt().coerceIn(0, 255)
            canvas.drawCircle(rx[i] * w, ry[i] * h * 0.45f, (0.5f + rs[i] * 0.8f) * d, p)
        }
        p.alpha = 255
        fill(canvas, halo)
        p.color = c(0xFFEAF6FF)
        canvas.drawCircle(w * 0.22f, h * 0.20f, h * 0.07f, p)
        p.color = c(0xFF07202A)
        canvas.drawPath(scenery, p)
        p.color = c(0xFF000000)
        p.shader = water
        canvas.drawRect(0f, h * 0.74f, w, h, p)
        p.shader = null
        val lift = 1f + energy * 1.2f
        for (i in 0 until 4) {
            swell(h * (0.79f + i * 0.055f), h * 0.008f * lift, 26f + i * 9f, t * (if (i % 2 == 0) 1f else -1.2f) + i)
            paintSwell(canvas, c(0x2610586A), c(0x4D9FE8E0))
        }
        for (i in 0 until 26) {
            val x = rx[i] * w + sin(t * (0.3f + rs[i] * 0.5f) + rp[i]) * 26f * d
            val y = h * (0.38f + ry[i] * 0.55f) + sin(t * (0.5f + rs[i] * 0.4f) + rp[i] * 2f) * 14f * d
            val blink = 0.5f + 0.5f * sin(t * (1.5f + rs[i] * 1.5f) + rp[i])
            p.color = c(0xFFE8FF6A)
            p.alpha = (50 * blink).toInt()
            canvas.drawCircle(x, y, (5f + 2f * energy) * d, p)
            p.alpha = (80 + 175 * blink).toInt().coerceIn(0, 255)
            canvas.drawCircle(x, y, 1.7f * d, p)
        }
    }

    companion object {
        private val GLOW = listOf(11f to 0x1C, 6f to 0x40, 2.2f to 0xF2)

        /** 1 right after a key press, fading away in about half a second. */
        fun energy(sinceTapMs: Long): Float = exp(-sinceTapMs.coerceIn(0L, 5000L) / 220f)
    }
}
