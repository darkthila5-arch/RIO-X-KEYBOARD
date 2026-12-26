package com.rio.board

import android.graphics.Canvas
import android.graphics.Paint

/** A tiny picture of the keyboard in a theme's own colours, used in the theme panel. */
object ThemeCardArt {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(
        c: Canvas, w: Float, h: Float, d: Float,
        bg: Int, key: Int, special: Int, accent: Int, text: Int,
        flat: Boolean, selected: Boolean
    ) {
        val r = 10f * d
        p.style = Paint.Style.FILL
        p.color = bg
        c.drawRoundRect(0f, 0f, w, h, r, r, p)

        val side = 7f * d
        val gap = 2f * d
        val unit = (w - side * 2 - gap * 9) / 10f
        val tall = (h - 12f * d - gap * 3) / 4f
        fun box(x: Float, row: Int, width: Float, color: Int) {
            val y = 6f * d + row * (tall + gap)
            p.color = color
            c.drawRoundRect(x, y, x + width, y + tall, 2f * d, 2f * d, p)
        }
        fun letter(x: Float, row: Int) {
            if (!flat) box(x, row, unit, key)
            else {
                p.color = (text and 0xFFFFFF) or (0xD0 shl 24)
                c.drawCircle(x + unit / 2f, 6f * d + row * (tall + gap) + tall / 2f, 1.6f * d, p)
            }
        }
        for (i in 0 until 10) letter(side + i * (unit + gap), 0)
        for (i in 0 until 9) letter(side + (unit + gap) / 2f + i * (unit + gap), 1)
        val wide = unit * 1.5f + gap / 2f
        if (!flat) box(side, 2, wide, special)
        for (i in 0 until 7) letter(side + wide + gap + i * (unit + gap), 2)
        if (!flat) box(w - side - wide, 2, wide, special)
        // bottom row: symbols, space, enter
        val end = unit * 2f + gap
        if (!flat) box(side, 3, end, special)
        box(side + end + gap, 3, w - side * 2 - end * 2 - gap * 2, if (flat) special else key)
        box(w - side - end, 3, end, accent)

        p.style = Paint.Style.STROKE
        p.strokeWidth = (if (selected) 2.5f else 1f) * d
        p.color = if (selected) accent else 0x40808890
        val in1 = p.strokeWidth / 2f
        c.drawRoundRect(in1, in1, w - in1, h - in1, r, r, p)
        p.style = Paint.Style.FILL
    }
}
