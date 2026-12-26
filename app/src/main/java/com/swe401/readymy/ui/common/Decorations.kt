package com.swe401.readymy.ui.common
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Spacing for the two-column topic grid on Home: half the gutter on the inner side of each
 * half-width card, and a full gutter above every card except the first.
 */
class GridGutter(private val gutterPx: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val lp = view.layoutParams as GridLayoutManager.LayoutParams
        val position = parent.getChildAdapterPosition(view)
        if (lp.spanSize == 1) {
            if (lp.spanIndex == 0) outRect.right = gutterPx / 2 else outRect.left = gutterPx / 2
        }
        if (position > 0) outRect.top = gutterPx
    }
}

class TopBorderDrawable(private val fill: Int, private val line: Int, private val linePx: Float) : Drawable() {
    private val paint = Paint()

    override fun draw(canvas: Canvas) {
        paint.color = fill
        canvas.drawRect(bounds, paint)
        paint.color = line
        canvas.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.top + linePx, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
