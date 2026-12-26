package com.swe401.readymy.ui.common
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import com.swe401.readymy.R

/** Chunky logo lettering like the icon art: navy outline plus a navy drop under the fill colour. */
class OutlineTextView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : AppCompatTextView(context, attrs) {

    private val outlineColor = context.color(R.color.ink)
    private var drawingOutline = false

    // setTextColor() inside onDraw would otherwise schedule a redraw every frame.
    override fun invalidate() {
        if (!drawingOutline) super.invalidate()
    }

    // Three passes: the outline shifted down (the drop), the outline in place, then the fill colour on top.
    override fun onDraw(canvas: Canvas) {
        val fill = textColors
        drawingOutline = true
        setTextColor(outlineColor)
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = textSize * 0.09f
        canvas.save()
        canvas.translate(0f, textSize * 0.05f)
        super.onDraw(canvas)
        canvas.restore()
        super.onDraw(canvas)
        paint.style = Paint.Style.FILL
        setTextColor(fill)
        drawingOutline = false
        super.onDraw(canvas)
    }
}
