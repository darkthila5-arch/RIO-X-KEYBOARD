package com.rio.board

import android.graphics.Canvas
import android.graphics.Paint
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
