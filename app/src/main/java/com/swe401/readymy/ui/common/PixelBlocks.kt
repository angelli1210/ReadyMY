package com.swe401.readymy.ui.common
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorInt
import com.swe401.readymy.R

/**
 * Pixel meter: [count] blocks in a dark tray, [filled] of them green. The block at [highlight] (if any)
 * is yellow, marking the one about to be added.
 */
class PixelBlocks @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var count = 10
        set(value) { field = value; invalidate() }
    var filled = 0
        set(value) { field = value.coerceIn(0, count); invalidate() }
    var highlight = -1
        set(value) { field = value; invalidate() }
    /** Filled blocks from this index on are yellow: what was just gained (result XP bar). */
    var gainFrom = Int.MAX_VALUE
        set(value) { field = value; invalidate() }

    private val tray = Paint()
    private val on = Paint()
    private val shine = Paint()
    private val off = Paint()
    private val next = Paint().apply { color = context.color(R.color.highlight) }
    private val gap = context.dp(2f)
    private val pad = context.dp(2f)

    init { colours(context.color(R.color.ink), 0xFF5CCB7C.toInt(), 0xFF23407A.toInt()) }

    /** Tray, filled and empty block colours. */
    fun colours(@ColorInt trayColour: Int, @ColorInt filledColour: Int, @ColorInt emptyColour: Int) {
        tray.color = trayColour; on.color = filledColour; off.color = emptyColour
        shine.color = 0x66FFFFFF
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tray)
        val w = (width - 2 * pad - gap * (count - 1)) / count
        val top = pad; val bottom = height - pad
        for (i in 0 until count) {
            val left = pad + i * (w + gap)
            val p = when { i == highlight -> next; i < filled -> if (i >= gainFrom) next else on; else -> off }
            canvas.drawRect(left, top, left + w, bottom, p)
            if (p === on) canvas.drawRect(left, top, left + w, top + (bottom - top) * 0.25f, shine)
        }
    }
}
