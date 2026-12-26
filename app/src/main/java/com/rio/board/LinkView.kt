package com.rio.board

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.View

/** The "key particles" layer. It never takes touches, so typing goes straight to the keys below. */
class LinkView(context: Context) : View(context) {
    private val dots = LinkField(resources.displayMetrics.density)
    private var last = 0L

    var color: Int = Color.WHITE

    var running: Boolean = false
        set(value) {
            field = value
            last = 0L
            visibility = if (value) VISIBLE else GONE
            invalidate()
        }

    fun tap() {
        if (running) dots.tap()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        dots.resize(w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        if (!running || width == 0 || height == 0) return
        val moving = android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled()
        val now = SystemClock.uptimeMillis()
        val dt = if (last == 0L || !moving) 0f else minOf((now - last) / 1000f, 0.05f)
        last = now
        dots.draw(canvas, dt, color)
        if (moving) postInvalidateDelayed(33)
    }
}
