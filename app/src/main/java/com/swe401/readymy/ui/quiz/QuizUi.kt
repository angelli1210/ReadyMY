package com.swe401.readymy.ui.quiz
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.Difficulty
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.databinding.ActivityQuizBinding
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.Sounds
import com.swe401.readymy.ui.common.TopBorderDrawable
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelIcon
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.tint
import kotlin.math.cos
import kotlin.math.sin

enum class Outcome { CORRECT, WRONG, TIMED_OUT, NOT_SURE }

/** Shared quiz screen for QuizActivity and FixActivity, with the answer animations. */
class QuizUi(private val activity: BaseActivity, val b: ActivityQuizBinding, disaster: DisasterId, onOption: (Int) -> Unit) {

    private val options: List<AppCompatButton>
    private val motion get() = Motion.enabled(activity)
    private var tension = 0
    private val trembles = mutableListOf<ObjectAnimator>()
    private var bob: ObjectAnimator? = null

    init {
        val ctx = activity
        b.close.pixelChip(R.color.surface)
        b.close.foreground = ContextCompat.getDrawable(ctx, R.drawable.bg_row_ripple)
        b.contextIconHolder.pixelChip(R.color.icon_chip)
        b.contextIcon.pixelSprite(pixelIcon(disaster))
        b.contextTitle.pixelText(20f)
        b.questionBubble.pixelBox(R.color.sky_dark)
        b.questionTag.pixelChip(R.color.highlight)
        b.questionTag.pixelText(18f)
        // A pixel button (light blue, centred caps) so it reads as an action, not a fifth answer box.
        b.notSure.background = PixelBoxDrawable(ctx.color(R.color.unsure_soft), ctx.color(R.color.ink), ctx.dp(2.5f), ctx.dp(5f))
        b.notSure.foreground = ContextCompat.getDrawable(ctx, R.drawable.bg_row_ripple)
        b.notSureIcon.tint(R.color.unsure_text)
        b.notSureText.pixelText(20f, R.color.unsure_text)
        b.pauseCard.pixelBox(R.color.surface)
        b.feedback.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        b.bottomBar.isVisible = false
        // Do not clip children, so the question and answers can shake, bounce and tremble past their
        // parents' edges without being cut off.
        listOf(b.options, b.questionArea, b.questionArea.parent as android.view.ViewGroup).forEach { it.clipChildren = false; it.clipToPadding = false }
        options = List(4) { i ->
            AppCompatButton(ctx).apply {
                stateListAnimator = null
                isAllCaps = false
                TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Title)
                textSize = 17f
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                minHeight = ctx.dpi(64)
                minimumHeight = ctx.dpi(64)
                setPaddingRelative(ctx.dpi(14), ctx.dpi(10), ctx.dpi(14), ctx.dpi(15))
                compoundDrawablePadding = ctx.dpi(8)
                foreground = ContextCompat.getDrawable(ctx, R.drawable.bg_row_ripple)
                paint(this, R.color.surface, R.color.ink)
                setOnClickListener { onOption(i) }
                b.options.addView(this, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (i > 0) topMargin = ctx.dpi(10)
                })
            }
        }
        b.stage.pixelBox(R.color.sky)
        b.stage.setPadding(ctx.dpi(3), ctx.dpi(3), ctx.dpi(3), ctx.dpi(7))
        b.stageSky.skyScene()
        b.mascot.pixelSprite(buddyDrawable(stage(buddyLevel(com.swe401.readymy.data.local.Store(ctx).xp))))
        b.stageBag.pixelSprite(R.drawable.kit_gobag)
        b.think.pixelText(21f)
        b.hudXp.pixelChip(R.color.ink)
        b.hudXp.pixelText(19f, R.color.highlight)
        b.hudXp.icon(R.drawable.ic_star_fill, R.color.highlight)
        b.hudStreak.pixelChip(R.color.highlight)
        b.hudStreak.pixelText(19f)
        b.hudStreak.icon(R.drawable.ic_local_fire_department_fill, R.color.ink)
        b.xpPop.pixelChip(R.color.highlight)
        b.xpPop.pixelText(26f)
        b.xpPop.setPadding(ctx.dpi(10), ctx.dpi(6), ctx.dpi(10), ctx.dpi(4))
        if (motion) bob = Motion.bob(b.mascot, ctx.dp(4f))
        // When the stage gets under 120dp (as with 4 answers plus the feedback bar), hide the mascot,
        // its bubble and the bag, and keep only the HUD chips on a sky strip.
        b.stage.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
            val compact = bottom - top < ctx.dpi(120)
            if (compact == this.compact) return@addOnLayoutChangeListener
            this.compact = compact
            b.stage.post { setCompact(compact) }
        }
    }

    private var compact = false

    private fun setCompact(on: Boolean) {
        listOf(b.mascot, b.think, b.stageBag).forEach { it.visibility = if (on) View.INVISIBLE else View.VISIBLE }
        if (on) b.xpPop.visibility = View.INVISIBLE
        listOf(b.hudXp, b.hudStreak).forEach { chip ->
            val lp = chip.layoutParams as android.widget.FrameLayout.LayoutParams
            val side = if (chip === b.hudXp) Gravity.START else Gravity.END
            lp.gravity = side or if (on) Gravity.CENTER_VERTICAL else Gravity.TOP
            chip.layoutParams = lp
        }
    }

    private fun android.widget.TextView.icon(@DrawableRes res: Int, @ColorRes tint: Int) {
        val d = ContextCompat.getDrawable(context, res)!!.mutate().apply { setBounds(0, 0, context.dpi(17), context.dpi(17)); setTint(context.color(tint)) }
        setCompoundDrawablesRelative(d, null, null, null)
        compoundDrawablePadding = context.dpi(4)
    }

    /** Paints an answer button; its tick or cross takes the text colour, the heart stays red. */
    private fun paint(btn: AppCompatButton, @ColorRes fill: Int, @ColorRes text: Int, @ColorRes line: Int = R.color.ink) {
        btn.background = PixelBoxDrawable(activity.color(fill), activity.color(line), activity.dp(3f), activity.dp(7f))
        btn.setTextColor(activity.color(text))
        TextViewCompat.setCompoundDrawableTintList(btn, ContextCompat.getColorStateList(activity, text))
    }

    /** HUD chips: XP earned so far, plus "2 IN A ROW" (quiz) or "1/3 FIXED" (practice). */
    fun setHud(xp: Int, right: String, @DrawableRes rightIcon: Int = R.drawable.ic_local_fire_department_fill) {
        b.hudXp.isVisible = true
        b.hudStreak.isVisible = true
        b.hudXp.text = "$xp XP"
        b.hudStreak.text = right
        b.hudStreak.icon(rightIcon, R.color.ink)
    }

    /** "+5 XP" floats up from the HUD and fades on a right answer. */
    private fun popXp() {
        if (!b.hudXp.isVisible || !motion || compact) return
        val p = b.xpPop
        p.animate().cancel()
        p.isVisible = true
        p.alpha = 1f
        p.translationY = activity.dp(16f)
        p.animate().translationY(-activity.dp(28f)).alpha(0f).setStartDelay(150).setDuration(900)
            .withEndAction { p.visibility = View.INVISIBLE }.start()
    }

    fun bindContext(title: String, q: Question) {
        b.contextTitle.text = title.uppercase()
        val type = when (q.type) {
            QuestionType.TRUE_FALSE -> "True or false"
            QuestionType.MULTIPLE_CHOICE -> "Multiple choice"
            QuestionType.SCENARIO -> "Scenario"
        }
        val level = when (q.difficulty) {
            Difficulty.EASY -> "Easy"
            Difficulty.MEDIUM -> "Medium"
            Difficulty.HARD -> "Hard"
        }
        b.contextType.text = "$type · $level"
    }

    /** Yellow tag on the question bubble, e.g. "QUESTION 2 OF 5" or "PRACTICE 1 OF 2". */
    fun setTag(text: String) {
        b.questionTag.text = text
    }

    /** The question whose answer animation already ran, so a re-render does not run it again. */
    private var animatedFor: Question? = null

    fun bindQuestion(q: Question, choice: Int, answered: Boolean) {
        b.question.text = q.text
        speak(q, choice, answered)
        val wrongPick = answered && choice in q.options.indices && choice != q.answerIndex
        options.forEachIndexed { i, btn ->
            btn.isVisible = i < q.options.size
            if (i >= q.options.size) return@forEachIndexed
            btn.text = q.options[i]
            btn.isEnabled = !answered
            val start = if (answered && i == choice) heart(broken = wrongPick && animatedFor === q) else null
            when {
                answered && i == q.answerIndex -> mark(btn, R.color.success_soft, R.color.success_text, R.drawable.ic_check_circle_fill, start,
                    if (i == choice) "correct answer, your answer" else "correct answer")
                answered && i == choice -> mark(btn, R.color.error_soft, R.color.error_text, R.drawable.ic_cancel_fill, start, "your answer, wrong")
                else -> {
                    // After answering, the other options get muted text (6.8:1 contrast on white) and a light border
                    // instead of fading, so the student can still read them beside the explanation.
                    if (answered) paint(btn, R.color.surface, R.color.muted, R.color.tile_empty_line) else paint(btn, R.color.surface, R.color.ink)
                    btn.setCompoundDrawablesRelative(start, null, null, null)
                    btn.contentDescription = null
                }
            }
        }
        b.notSure.isVisible = !answered
        if (answered) setTension(0)
        if (!answered) {
            animatedFor = null
        } else if (animatedFor !== q) {
            animatedFor = q
            react(q, choice)
        }
    }

    /** The mascot's speech bubble: a line per question, then a reaction in the result colour once answered. */
    private fun speak(q: Question, choice: Int, answered: Boolean) {
        val (lines, fill, text) = when {
            !answered -> Triple(ASKING, R.color.surface, R.color.ink)
            choice == q.answerIndex -> Triple(RIGHT, R.color.success_soft, R.color.success_text)
            choice in q.options.indices -> Triple(WRONG, R.color.error_soft, R.color.error_text)
            choice == TIMED_OUT -> Triple(LATE, R.color.alert_soft, R.color.alert_text)
            else -> Triple(UNSURE, R.color.surface, R.color.ink)
        }
        // Picked from the question text, so a re-render (rotation) keeps the same line.
        b.think.text = lines[Math.floorMod(q.text.hashCode(), lines.size)]
        b.think.setTextColor(activity.color(text))
        b.think.pixelChip(fill)
    }

    /**
     * Right: bounce, sparkles, buzz, a chime.
     * Wrong: shake, the heart cracks, a reject buzz, a low sound, the right answer pulses.
     * Not sure or timed out: the right answer pulses.
     */
    private fun react(q: Question, choice: Int) {
        val picked = options.getOrNull(choice)?.takeIf { choice in q.options.indices }
        val right = options[q.answerIndex]
        when {
            picked != null && choice == q.answerIndex -> {
                haptic(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)
                Sounds.play(activity, Sounds.Effect.CORRECT)
                if (!motion) return
                popHeart(picked)
                bounce(picked)
                bounce(b.mascot)
                sparkles(picked)
                popXp()
            }
            picked != null -> {
                haptic(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
                Sounds.play(activity, Sounds.Effect.WRONG)
                if (!motion) { crack(picked, animate = false); return }
                popHeart(picked)
                shake(picked)
                shake(b.mascot)
                picked.postDelayed({ crack(picked, animate = true) }, 260)
                right.postDelayed({ pulse(right) }, 250)
            }
            motion -> right.postDelayed({ pulse(right) }, 200)
        }
    }

    private fun haptic(type: Int) {
        b.root.performHapticFeedback(type)
    }

    /** Pixel heart that marks the student's pick; always red (a colour filter overrides the compound tint). */
    private fun heart(broken: Boolean = false): Drawable =
        ContextCompat.getDrawable(activity, if (broken) R.drawable.ic_pixel_heart_broken else R.drawable.ic_pixel_heart)!!.mutate().apply {
            colorFilter = PorterDuffColorFilter(activity.color(R.color.error), PorterDuff.Mode.SRC_IN)
            // 3dp per art pixel so every pixel stays square: 7x6 whole, 8x6 cracked
            setBounds(0, 0, activity.dpi(if (broken) 24 else 21), activity.dpi(18))
        }

    private fun popHeart(btn: AppCompatButton) {
        val d = btn.compoundDrawablesRelative[0] ?: return
        val w = d.bounds.width()
        val h = d.bounds.height()
        ValueAnimator.ofFloat(0.4f, 1f).apply {
            duration = 350
            interpolator = OvershootInterpolator(2.5f)
            addUpdateListener {
                val s = it.animatedValue as Float
                val l = ((w - w * s) / 2).toInt()
                val t = ((h - h * s) / 2).toInt()
                d.setBounds(l, t, w - l, h - t)
                btn.invalidate()
            }
        }.start()
    }

    /** The whole heart swaps for the cracked one with a little jolt. */
    private fun crack(btn: AppCompatButton, animate: Boolean) {
        val d = heart(broken = true)
        val end = btn.compoundDrawablesRelative[2]
        btn.setCompoundDrawablesRelative(d, null, end, null)
        if (!animate) return
        val w = d.bounds.width(); val h = d.bounds.height()
        ValueAnimator.ofFloat(1.25f, 1f).apply {
            duration = 300
            addUpdateListener {
                val s = it.animatedValue as Float
                val l = ((w - w * s) / 2).toInt(); val t = ((h - h * s) / 2).toInt()
                d.setBounds(l, t, w - l, h - t)
                btn.invalidate()
            }
        }.start()
    }

    private fun bounce(v: View) {
        ObjectAnimator.ofPropertyValuesHolder(v,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.07f, 0.97f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.07f, 0.97f, 1f),
        ).setDuration(450).start()
    }

    private fun shake(v: View) {
        val d = activity.dp(11f)
        ObjectAnimator.ofPropertyValuesHolder(v,
            PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0f, -d, d, -d * 0.8f, d * 0.6f, -d * 0.3f, d * 0.2f, 0f),
            PropertyValuesHolder.ofFloat(View.ROTATION, 0f, -1.5f, 1.5f, -1f, 1f, 0f, 0f, 0f),
        ).setDuration(420).start()
    }

    private fun pulse(v: View) {
        ObjectAnimator.ofPropertyValuesHolder(v,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.04f, 1f, 1.04f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.04f, 1f, 1.04f, 1f),
        ).setDuration(900).start()
    }

    /** 8 coloured squares burst from the right answer, drawn on the overlay so the layout is untouched. */
    private fun sparkles(btn: View) {
        val host = b.questionArea
        val overlay = host.overlay
        val loc = IntArray(2); val hostLoc = IntArray(2)
        btn.getLocationInWindow(loc); host.getLocationInWindow(hostLoc)
        val cx = loc[0] - hostLoc[0] + btn.width / 2f
        val cy = loc[1] - hostLoc[1] + btn.height / 2f
        val size = activity.dpi(7)
        val colors = listOf(R.color.highlight, R.color.success, R.color.primary, R.color.sky)
        val bits = List(8) { k -> ColorDrawable(activity.color(colors[k % colors.size])).also { overlay.add(it) } }
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650
            interpolator = DecelerateInterpolator()
            addUpdateListener { a ->
                val f = a.animatedValue as Float
                bits.forEachIndexed { k, d ->
                    val ang = k / 8.0 * Math.PI * 2
                    val dist = btn.width * 0.42f * f
                    val x = (cx + cos(ang) * dist).toInt()
                    val y = (cy + sin(ang) * dist * 0.55f).toInt()
                    val s = (size * (1f - f * 0.5f)).toInt()
                    d.setBounds(x - s / 2, y - s / 2, x + s / 2, y + s / 2)
                    d.alpha = ((1f - f) * 255).toInt()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = bits.forEach { overlay.remove(it) }
            })
        }.start()
    }

    /**
     * Low time: 0 = calm, 1 = last 5 s (question and answers tremble), 2 = last 3 s (harder).
     * Off when animations are off; stopped as soon as the question is answered.
     */
    fun setTension(level: Int) {
        val l = if (motion) level else 0
        if (l == tension) return
        tension = l
        trembles.forEach { it.cancel() }
        trembles.clear()
        listOf(b.questionBubble, b.options).forEach { it.translationX = 0f; it.rotation = 0f }
        if (l == 0) return
        val dx = activity.dp(if (l == 1) 1f else 2f)
        val deg = if (l == 1) 0.3f else 0.6f
        listOf(b.questionBubble, b.options).forEach { v ->
            trembles += ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, -dx, dx),
                PropertyValuesHolder.ofFloat(View.ROTATION, -deg, deg),
            ).apply {
                duration = if (l == 1) 100 else 70
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                start()
            }
        }
    }

    /** Each second in the last 5: the clock chip jolts and the phone ticks. */
    fun tick() {
        b.root.performHapticFeedback(if (Build.VERSION.SDK_INT >= 27) HapticFeedbackConstants.TEXT_HANDLE_MOVE else HapticFeedbackConstants.CLOCK_TICK)
        if (!motion) return
        ObjectAnimator.ofPropertyValuesHolder(b.timerChip,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.25f, 1.15f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.25f, 1.15f, 1f),
            PropertyValuesHolder.ofFloat(View.ROTATION, 0f, -12f, 10f, 0f),
        ).setDuration(380).start()
    }

    private fun mark(btn: AppCompatButton, @ColorRes fill: Int, @ColorRes text: Int, @DrawableRes icon: Int, start: Drawable?, state: String) {
        val d = ContextCompat.getDrawable(activity, icon)!!.mutate().apply { setBounds(0, 0, activity.dpi(24), activity.dpi(24)) }
        btn.setCompoundDrawablesRelative(start, null, d, null)
        paint(btn, fill, text)
        btn.contentDescription = "${btn.text}, $state"
    }

    fun showFeedback(outcome: Outcome, title: String, answer: String, explanation: String, hint: String?, action: String, animate: Boolean) {
        val ctx = activity
        @ColorRes val fill: Int
        @ColorRes val text: Int
        @DrawableRes val icon: Int
        @ColorRes val button: Int
        when (outcome) {
            Outcome.CORRECT -> { fill = R.color.success_soft; text = R.color.success_text; icon = R.drawable.ic_check_circle_fill; button = R.color.success }
            Outcome.NOT_SURE -> { fill = R.color.surface; text = R.color.ink; icon = R.drawable.ic_help_fill; button = R.color.sky_dark }
            Outcome.TIMED_OUT -> { fill = R.color.alert_soft; text = R.color.alert_text; icon = R.drawable.ic_timer_off_fill; button = R.color.sky_dark }
            Outcome.WRONG -> { fill = R.color.error_soft; text = R.color.error_text; icon = R.drawable.ic_cancel_fill; button = R.color.primary }
        }
        b.bottomBar.isVisible = true
        b.bottomBar.background = TopBorderDrawable(ctx.color(fill), ctx.color(R.color.ink), ctx.dp(3f))
        b.feedback.isVisible = true
        b.feedbackIcon.setImageResource(icon)
        b.feedbackIcon.tint(text)
        b.feedbackTitle.text = title
        b.feedbackTitle.pixelText(30f, text)
        b.feedbackAnswer.text = buildSpannedString { bold { append("Answer: $answer.") }; append(" $explanation") }
        b.feedbackAnswer.setTextColor(ctx.color(text))
        b.feedbackHint.isVisible = hint != null
        b.feedbackHint.text = hint
        b.action.pixelButton(action.uppercase(), button, R.color.white, 26f)
        b.action.minHeight = ctx.dpi(58)
        b.action.isEnabled = true
        if (animate && motion) {
            b.bottomBar.post {
                b.bottomBar.translationY = b.bottomBar.height.toFloat()
                b.bottomBar.animate().translationY(0f).setDuration(260).setInterpolator(DecelerateInterpolator(2f)).start()
            }
        }
    }

    /** Showing the feedback bar shrinks the scroll area; scroll the picked answer back into view. */
    fun revealChoice(choice: Int) {
        val picked = options.getOrNull(choice) ?: return
        b.scroll.post {
            val r = android.graphics.Rect()
            picked.getDrawingRect(r)
            b.scroll.offsetDescendantRectToMyCoords(picked, r)
            val target = r.bottom + activity.dpi(12) - b.scroll.height
            if (target > b.scroll.scrollY) b.scroll.smoothScrollTo(0, target)
        }
    }

    fun hideFeedback() {
        b.bottomBar.animate().cancel()
        b.bottomBar.translationY = 0f
        b.feedback.isVisible = false
        // The bottom bar also holds the practice intro buttons, so it stays while those are showing.
        b.bottomBar.isVisible = b.introButtons.isVisible
    }

    fun setChip(text: String, @ColorRes fill: Int, @ColorRes color: Int, @DrawableRes icon: Int?) {
        val c = b.timerChip
        c.text = text
        c.pixelText(20f, color)
        c.pixelChip(fill)
        c.gravity = Gravity.CENTER_VERTICAL
        c.setPadding(activity.dpi(8), activity.dpi(6), activity.dpi(8), activity.dpi(4))
        if (icon != null) c.icon(icon, color) else c.setCompoundDrawablesRelative(null, null, null, null)
    }

    fun setCounter(text: String) {
        b.counter.text = text
        b.counter.isVisible = text.isNotEmpty()
    }

    /** Scroll to the top, then again after layout: hiding the feedback bar resizes the scroll view. */
    fun scrollTop() {
        b.scroll.scrollTo(0, 0)
        b.scroll.post { b.scroll.scrollTo(0, 0) }
    }

    fun release() {
        setTension(0)
        bob?.cancel()
    }

    private companion object {
        val ASKING = listOf("Hmm, which one?", "Let me think...", "Read it twice!", "You've got this!", "Tricky one!")
        val RIGHT = listOf("Nice one!", "You got it!", "Smart move!", "Yes! Well done!")
        val WRONG = listOf("Oops! Now we know.", "Close one!", "Let's remember this!")
        val LATE = listOf("Out of time!", "Too slow, phew!")
        val UNSURE = listOf("Let's learn it!", "Good call to check!")
    }
}
