package com.rio.board

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** Line icons of the app's bottom bar: 0 home, 1 keyboard, 2 palette, 3 more. */
class NavIcon(context: Context, private val which: Int) : View(context) {
    var color: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height) * 0.72f / 24f
        c.translate(width / 2f - 12f * s, height / 2f - 12f * s)
        c.scale(s, s)
        p.color = color
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.9f
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        path.reset()
        when (which) {
            0 -> {
                path.moveTo(3f, 11f); path.lineTo(12f, 3.5f); path.lineTo(21f, 11f)
                path.moveTo(5.5f, 9.5f); path.lineTo(5.5f, 20f); path.lineTo(18.5f, 20f); path.lineTo(18.5f, 9.5f)
            }
            1 -> {
                c.drawRoundRect(2f, 5f, 22f, 19f, 3f, 3f, p)
                for (x in floatArrayOf(6f, 10f, 14f, 18f)) c.drawPoint(x, 9.5f, p)
                path.moveTo(7f, 15f); path.lineTo(17f, 15f)
            }
            2 -> {
                c.drawCircle(12f, 12f, 9f, p)
                for ((x, y) in listOf(8f to 10f, 12f to 7.5f, 16f to 10f, 9f to 15f)) c.drawCircle(x, y, 0.6f, p)
            }
            else -> for (y in floatArrayOf(6.5f, 12f, 17.5f)) {
                path.moveTo(4f, y); path.lineTo(20f, y)
            }
        }
        c.drawPath(path, p)
    }
}
