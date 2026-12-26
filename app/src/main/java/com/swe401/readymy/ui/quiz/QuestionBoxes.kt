package com.swe401.readymy.ui.quiz
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.swe401.readymy.R
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.domain.UNANSWERED
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.ink

/**
 * Numbered question boxes (1 2 3 4 5), shown in the quiz top bar, the practice recap and the result screen.
 * Done ones show the result (green check, red X, amber timer, grey ?), the current one is yellow and bigger.
 */
class QuestionBoxes @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    enum class State { OK, BAD, LATE, UNSURE, NOW, TODO }

    private val size = context.dp(30f)
    private val grow = context.dp(3f)
    private val gap = context.dp(9f)
    private val number = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.jersey10)
        textSize = context.dp(22f)
        textAlign = Paint.Align.CENTER
        color = context.color(R.color.ink)
    }
    private var states: List<State> = emptyList()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    /** Quiz: one box per question from the session's choices. */
    fun setResults(choices: List<Int>, answers: List<Int>, current: Int) {
        set(choices.indices.map { i ->
            val c = choices[i]
            when {
                c == UNANSWERED -> if (i == current) State.NOW else State.TODO
                c == NOT_SURE -> State.UNSURE
                c == TIMED_OUT -> State.LATE
                c == answers[i] -> State.OK
                else -> State.BAD
            }
        })
    }

    /** Practice round: one box per mistake; fixed ones are green. */
    fun setPractice(total: Int, fixed: Int) {
        set(List(total) { i -> if (i < fixed) State.OK else if (i == fixed) State.NOW else State.TODO })
    }

    private fun set(s: List<State>) {
        states = s
        contentDescription = s.mapIndexed { i, st ->
            "Question ${i + 1}: " + when (st) {
                State.OK -> "right"; State.BAD -> "wrong"; State.LATE -> "time ran out"
                State.UNSURE -> "not sure"; State.NOW -> "current"; State.TODO -> "not yet"
            }
        }.joinToString(". ")
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val n = states.size.coerceAtLeast(1)
        val w = (size * n + gap * (n - 1) + grow * 2).toInt() + paddingLeft + paddingRight
        val h = (size + grow * 2).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val cy = paddingTop + grow + size / 2f
        states.forEachIndexed { i, st ->
            val cx = paddingLeft + grow + size / 2f + i * (size + gap)
            val half = if (st == State.NOW) size / 2f + grow else size / 2f
            box(st).apply { setBounds((cx - half).toInt(), (cy - half).toInt(), (cx + half).toInt(), (cy + half).toInt()) }.draw(canvas)
            val icon = icon(st)
            if (icon != null) {
                val s = (size * 0.62f).toInt()
                icon.setBounds((cx - s / 2f).toInt(), (cy - s / 2f).toInt(), (cx + s / 2f).toInt(), (cy + s / 2f).toInt())
                icon.draw(canvas)
            } else {
                canvas.drawText((i + 1).toString(), cx, cy - (number.descent() + number.ascent()) / 2f, number)
            }
        }
    }

    @ColorRes
    private fun bg(st: State) = when (st) {
        State.OK -> R.color.success
        State.BAD -> R.color.error
        State.LATE -> R.color.late
        State.UNSURE -> R.color.tile_empty_line // grey "?": skipped, so it never reads as a right answer
        State.NOW -> R.color.highlight
        State.TODO -> R.color.surface
    }

    private val icons = mutableMapOf<State, Drawable>()
    private val boxes = mutableMapOf<State, Drawable>()

    private fun box(st: State): Drawable = boxes.getOrPut(st) {
        PixelBoxDrawable(context.color(bg(st)), context.color(R.color.ink), context.dp(2.5f), context.dp(2.5f))
    }

    private fun icon(st: State): Drawable? {
        @DrawableRes val res = when (st) {
            State.OK -> R.drawable.ic_check
            State.BAD -> R.drawable.ic_close
            State.LATE -> R.drawable.ic_timer_off_fill
            State.UNSURE -> R.drawable.ic_question_mark
            else -> return null
        }
        return icons.getOrPut(st) {
            ContextCompat.getDrawable(context, res)!!.mutate().apply {
                setTint(context.color(when (st) { State.LATE -> R.color.late_text; State.UNSURE -> R.color.ink; else -> R.color.white }))
            }
        }
    }
}
