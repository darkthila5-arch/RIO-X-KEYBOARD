package com.rio.board

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View

/** A small ring that grows from the finger and fades. */
object TapFx {
    fun show(root: View, key: View, x: Float, y: Float) {
        val a = IntArray(2); val b = IntArray(2)
        key.getLocationInWindow(a); root.getLocationInWindow(b)
        val cx = (a[0] - b[0] + x).toInt()
        val cy = (a[1] - b[1] + y).toInt()
        val d = root.resources.displayMetrics.density
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke((2 * d).toInt(), Color.parseColor("#FF4D8D"))
        }
        root.overlay.add(ring)
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 280
            addUpdateListener {
                val t = it.animatedValue as Float
                val r = ((8 + 28 * t) * d).toInt()
                ring.setBounds(cx - r, cy - r, cx + r, cy + r)
                ring.alpha = (255 * (1 - t)).toInt()
                root.invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { root.overlay.remove(ring) }
            })
            start()
        }
    }
}
