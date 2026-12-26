package com.rio.board

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Floating dots joined by thin lines, drawn over the keys in the theme's text colour. */
class LinkField(private val d: Float) {
    private class Dot(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float)

    private val rnd = java.util.Random()
    private val dots = ArrayList<Dot>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var w = 0f
    private var h = 0f
    private var kick = 0f

    fun resize(width: Float, height: Float) {
        w = width
        h = height
        dots.clear()
        val count = (w * h / (d * d) / 2600f).toInt().coerceIn(18, 44)
        repeat(count) {
            dots.add(
                Dot(
                    rnd.nextFloat() * w, rnd.nextFloat() * h,
                    (rnd.nextFloat() - 0.5f) * 30f * d, (rnd.nextFloat() - 0.5f) * 30f * d,
                    (1.1f + rnd.nextFloat() * 1.4f) * d
                )
            )
        }
    }

    /** A key was pressed: the dots hurry for a moment. */
    fun tap() {
        kick = 1f
    }

    fun draw(c: Canvas, dt: Float, color: Int) {
        val rgb = color and 0xFFFFFF
        val speed = 1f + kick * 3f
        kick = (kick - dt * 2.5f).coerceAtLeast(0f)
        for (o in dots) {
            o.x += o.vx * dt * speed
            o.y += o.vy * dt * speed
            if (o.x < 0f) { o.x = 0f; o.vx = -o.vx }
            if (o.x > w) { o.x = w; o.vx = -o.vx }
            if (o.y < 0f) { o.y = 0f; o.vy = -o.vy }
            if (o.y > h) { o.y = h; o.vy = -o.vy }
        }
        val reach = 62f * d
        p.style = Paint.Style.STROKE
        p.strokeWidth = 0.8f * d
        for (i in dots.indices) {
            val a = dots[i]
            for (j in i + 1 until dots.size) {
                val b = dots[j]
                val dx = a.x - b.x
                val dy = a.y - b.y
                val sq = dx * dx + dy * dy
                if (sq >= reach * reach) continue
                p.color = rgb or (((1f - sqrt(sq) / reach) * 120f).toInt() shl 24)
                c.drawLine(a.x, a.y, b.x, b.y, p)
            }
        }
        p.style = Paint.Style.FILL
        p.color = rgb or (0xB0 shl 24)
        for (o in dots) c.drawCircle(o.x, o.y, o.r, p)
    }
}

/** Bunches of flowers and leaves that pop open, spread, drift down and fade. */
class BloomField(private val d: Float) {
    private class Bit(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var turn: Float, val spin: Float, val size: Float, val kind: Int, var age: Float, val life: Float
    )

    private val rnd = java.util.Random()
    private val bits = ArrayList<Bit>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leaf = Path().apply {
        moveTo(0f, -1f)
        quadTo(0.7f, 0f, 0f, 1f)
        quadTo(-0.7f, 0f, 0f, -1f)
        close()
    }
    private var wait = 0.2f
    private var sunny = false
    private var w = 0f
    private var h = 0f
    private var top = 0f

    fun clear() {
        bits.clear()
        wait = 0.2f
    }

    /** One bunch at x, y. Every other bunch is sunflowers, the rest pink blossom. */
    fun pop(x: Float, y: Float, count: Int = 55) {
        sunny = !sunny
        repeat(count) {
            if (bits.size >= 220) return
            val angle = rnd.nextFloat() * 6.2831855f
            val push = (20f + rnd.nextFloat() * 150f) * d
            val pick = rnd.nextInt(10)
            val kind = when {
                pick < 3 -> LEAF
                pick < 7 -> if (sunny) SUNFLOWER else PINK
                else -> PINK
            }
            bits.add(
                Bit(
                    x, y, cos(angle) * push, sin(angle) * push,
                    rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 120f,
                    (6f + rnd.nextFloat() * 5f) * d, kind, 0f, 2.8f + rnd.nextFloat() * 1.8f
                )
            )
        }
    }

    fun draw(c: Canvas, width: Float, height: Float, topLimit: Float, dt: Float) {
        w = width
        h = height
        top = topLimit
        wait -= dt
        if (wait <= 0f) {
            wait = 4f + rnd.nextFloat() * 2f
            pop(w * (0.2f + rnd.nextFloat() * 0.6f), top + (h - top) * (0.12f + rnd.nextFloat() * 0.35f))
        }
        val drag = 1f - (dt * 1.7f).coerceAtMost(0.5f)
        val it0 = bits.iterator()
        while (it0.hasNext()) {
            val b = it0.next()
            b.age += dt
            if (b.age >= b.life) {
                it0.remove()
                continue
            }
            b.vx *= drag
            b.vy = b.vy * drag + 85f * d * dt
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.turn += b.spin * dt
            val fade = ((b.life - b.age) / 0.9f).coerceAtMost(1f)
            val grow = (b.age / 0.25f).coerceIn(0.2f, 1f)
            c.save()
            c.translate(b.x, b.y)
            c.rotate(b.turn)
            c.scale(b.size * grow, b.size * grow)
            when (b.kind) {
                LEAF -> leaves(c, fade)
                SUNFLOWER -> flower(c, fade, 10, 0xFFC21A, 0x6B3A12, 0.27f, 0.45f)
                else -> flower(c, fade, 5, 0xF48FC0, 0xC2306C, 0.48f, 0.26f)
            }
            c.restore()
        }
    }

    private fun tone(rgb: Int, fade: Float) = rgb or ((fade * 255f).toInt().coerceIn(0, 255) shl 24)

    /** Drawn at radius 1 around 0,0. */
    private fun flower(c: Canvas, fade: Float, petals: Int, petal: Int, heart: Int, petalR: Float, heartR: Float) {
        p.style = Paint.Style.FILL
        p.color = tone(petal, fade)
        for (i in 0 until petals) {
            val a = i * 6.2831855f / petals
            c.drawCircle(cos(a) * 0.6f, sin(a) * 0.6f, petalR, p)
        }
        p.color = tone(heart, fade)
        c.drawCircle(0f, 0f, heartR, p)
    }

    private fun leaves(c: Canvas, fade: Float) {
        p.style = Paint.Style.FILL
        for (i in 0 until 3) {
            c.save()
            c.rotate(i * 120f)
            c.translate(0f, -0.65f)
            p.color = tone(if (i == 0) 0x8BC34A else 0x4E9A34, fade)
            c.drawPath(leaf, p)
            c.restore()
        }
    }

    private companion object {
        const val PINK = 0
        const val SUNFLOWER = 1
        const val LEAF = 2
    }
}
