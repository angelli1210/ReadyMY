package com.swe401.readymy.ui.common
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.swe401.readymy.R

/** Meter of [BLOCKS] navy-outlined blocks; [progress] (0-100) fills them green, to the nearest block. */
class BlockBar @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val gap = context.dp(3f)
    private val stroke = context.dp(1.5f)
    private val on = Paint().apply { color = context.color(R.color.success) }
    private val off = Paint().apply { color = 0xFFDCE6F5.toInt() }
    private val border = Paint().apply { style = Paint.Style.STROKE; strokeWidth = stroke; color = context.color(R.color.ink) }

    var progress: Int = 0
        set(value) { field = value.coerceIn(0, 100); invalidate() }

    override fun onDraw(canvas: Canvas) {
        val w = (width - paddingLeft - paddingRight - gap * (BLOCKS - 1)) / BLOCKS
        val top = paddingTop + stroke / 2
        val bottom = height - paddingBottom - stroke / 2
        val filled = Math.round(progress * BLOCKS / 100f)
        for (i in 0 until BLOCKS) {
            val left = paddingLeft + i * (w + gap) + stroke / 2
            val right = left + w - stroke
            canvas.drawRect(left, top, right, bottom, if (i < filled) on else off)
            canvas.drawRect(left, top, right, bottom, border)
        }
    }

    private companion object {
        const val BLOCKS = 10
    }
}
