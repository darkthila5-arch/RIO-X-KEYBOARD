package com.rio.board

import android.graphics.Canvas
import android.graphics.Paint

/** A tiny picture of the keyboard in a theme's own colours, used in the theme panel. */
object ThemeCardArt {
    class Choice(val name: String, val bg: Int, val key: Int, val special: Int, val accent: Int, val text: Int)

    /** Colours offered in the app; names must match the keyboard's themes. */
    val choices = listOf(
        Choice("Simple", 0xFF263035.toInt(), 0xFF37444B.toInt(), 0xFF425058.toInt(), 0xFF2E9D92.toInt(), 0xFFFFFFFF.toInt()),
        Choice("Dark", 0xFF121316.toInt(), 0xFF2A2C33.toInt(), 0xFF1E2026.toInt(), 0xFF3D7BE0.toInt(), 0xFFF5F6F8.toInt()),
        Choice("Puppy Night", 0xFF000000.toInt(), 0xFF17171C.toInt(), 0xFF0F0F13.toInt(), 0xFFD63A75.toInt(), 0xFFFFFFFF.toInt()),
        Choice("Midnight", 0xFF0A1022.toInt(), 0xFF1B2547.toInt(), 0xFF131B36.toInt(), 0xFF2F78D6.toInt(), 0xFFF2F5FF.toInt()),
        Choice("Ocean", 0xFF071A22.toInt(), 0xFF133542.toInt(), 0xFF0D2731.toInt(), 0xFF0F8B7E.toInt(), 0xFFEFFAFC.toInt()),
        Choice("Forest", 0xFF0E1A14.toInt(), 0xFF213A2D.toInt(), 0xFF172A20.toInt(), 0xFF238A57.toInt(), 0xFFF1F8F3.toInt()),
        Choice("Purple", 0xFF171026.toInt(), 0xFF31234F.toInt(), 0xFF231938.toInt(), 0xFF8B4BE0.toInt(), 0xFFF7F2FF.toInt()),
        Choice("Rose", 0xFF22111A.toInt(), 0xFF432335.toInt(), 0xFF301826.toInt(), 0xFFD63A75.toInt(), 0xFFFFF3F8.toInt()),
        Choice("Sunset", 0xFF231410.toInt(), 0xFF44291F.toInt(), 0xFF321D16.toInt(), 0xFFC9571C.toInt(), 0xFFFFF5EF.toInt()),
        Choice("Light", 0xFFE6E9EF.toInt(), 0xFFFFFFFF.toInt(), 0xFFCDD3DE.toInt(), 0xFF2563C9.toInt(), 0xFF171A21.toInt()),
        Choice("Blossom", 0xFFFBEAF0.toInt(), 0xFFFFFFFF.toInt(), 0xFFF2CCD9.toInt(), 0xFFC7306A.toInt(), 0xFF3D1B2A.toInt()),
        Choice("Puppy", 0xFFF5EADB.toInt(), 0xFFFFFDF9.toInt(), 0xFFE6D0B1.toInt(), 0xFF9C5723.toInt(), 0xFF3F2613.toInt())
    )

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
