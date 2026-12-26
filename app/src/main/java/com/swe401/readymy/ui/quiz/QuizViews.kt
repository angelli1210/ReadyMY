package com.swe401.readymy.ui.quiz
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.swe401.readymy.R
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.UNANSWERED
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink

/** Pixel time bar: a navy track with a square fill that drains. */
class TimerBar @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val inset = context.dp(2f)
    private val fillPaint = Paint().apply { color = context.color(R.color.gauge_green) }
    private var fraction = 1f

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setBackgroundColor(context.color(R.color.ink))
    }

    fun set(fraction: Float, @ColorRes color: Int) {
        this.fraction = fraction.coerceIn(0f, 1f)
        fillPaint.color = context.color(color)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (fraction > 0f) canvas.drawRect(inset, inset, inset + (width - 2 * inset) * fraction, height - inset, fillPaint)
    }
}

/**
 * The quiz "stage": the sky panel between question and answers, with the mascot and HUD chips (XP, streak).
 * Never taller than 300dp; draws nothing under 56dp. Below 120dp QuizUi keeps only the chips.
 */
class MaxHeightFrame @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : android.widget.FrameLayout(context, attrs) {

    private val max = context.dpi(300)
    private val minShow = context.dpi(56)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // In the scroll view's unbounded (UNSPECIFIED) pass, ask for 0 height, so the stage only takes
        // left-over space and never pushes the answers under the feedback bar.
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) 0 else MeasureSpec.getSize(heightMeasureSpec)
        val spec = MeasureSpec.makeMeasureSpec(minOf(h, max), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, spec)
    }

    override fun draw(canvas: Canvas) {
        if (height >= minShow) super.draw(canvas)
    }
}

/** Ring with a number that counts down (3, 2, 1) before a paused quiz resumes. */
class CountdownRing @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val ringWidth = context.dp(6f)
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ringWidth; color = context.color(R.color.ink_12) }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = ringWidth; strokeCap = Paint.Cap.ROUND; color = context.color(R.color.success)
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.color(R.color.ink)
        textAlign = Paint.Align.CENTER
        textSize = context.resources.getDimension(R.dimen.display_text)
        typeface = ResourcesCompat.getFont(context, R.font.jersey10)
    }
    private val rect = RectF()
    private var count = 3
    private var total = 3

    fun set(count: Int, total: Int) {
        this.count = count; this.total = total
        contentDescription = "Resuming in $count"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val pad = ringWidth / 2f + context.dp(1f)
        rect.set(pad, pad, width - pad, height - pad)
        canvas.drawOval(rect, track)
        canvas.drawArc(rect, -90f, 360f * count / total, false, ring)
        val y = height / 2f - (text.descent() + text.ascent()) / 2f
        canvas.drawText(count.toString(), width / 2f, y, text)
    }
}
