package com.swe401.readymy.ui.quiz
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.databinding.ActivityQuizBinding
import com.swe401.readymy.domain.FixRound
import com.swe401.readymy.domain.FixState
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.QuizSession
import com.swe401.readymy.domain.QuizState
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.domain.XP_PRACTICE_CORRECT
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.EXTRA_FIXED
import com.swe401.readymy.ui.common.EXTRA_STATE
import com.swe401.readymy.ui.common.EXTRA_TO_FIX
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.showPixel
import com.swe401.readymy.ui.common.stickerDialog
import com.swe401.readymy.ui.common.tint
import kotlin.random.Random

/**
 * Mistakes practice, opened after a quiz with missed questions. It first lists the mistakes. The student can
 * then answer those questions again with no timer, or skip to the result. A question answered wrong again
 * comes back at the end. It reuses the quiz layout. The quiz score is already saved, so this screen only
 * adds practice XP before the result screen.
 * Assignment brief, feature: Interactive Safety Exercises.
 */
class FixActivity : BaseActivity() {

    override val celebratesLevelUp = false // Result shows the quiz and practice XP together

    private lateinit var b: ActivityQuizBinding
    private lateinit var ui: QuizUi
    private lateinit var store: Store
    private lateinit var disaster: DisasterId
    private lateinit var session: QuizSession
    private var round: FixRound? = null
    private var leaving = false
    private var leaveDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(b.root)
        store = Store(this)
        disaster = DisasterId.valueOf(intent.getStringExtra(EXTRA_DISASTER)!!)
        session = QuizSession.restore(IntentCompat.getSerializableExtra(intent, EXTRA_STATE, QuizState::class.java)!!, Content.questions)
        val mistakes = session.mistakes().map { it.first }
        round = savedInstanceState?.let { BundleCompat.getSerializable(it, KEY_FIX, FixState::class.java) }
            ?.let { FixRound.restore(it, Content.questions, Random.Default) }

        ui = QuizUi(this, b, disaster) { i -> onOption(i) }
        b.timerBar.isVisible = false
        ui.setChip("No timer", R.color.surface, R.color.ink, R.drawable.ic_timer_off_fill)
        b.questionBubble.pixelBox(R.color.ink) // navy panel: practice, not the quiz
        b.close.contentDescription = "Leave practice"
        b.close.setOnClickListener { showLeaveDialog() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = showLeaveDialog()
        })
        b.notSure.setOnClickListener { if (round?.notSure() == true) render(animate = true) }
        b.action.setOnClickListener { onAction() }
        b.practise.setOnClickListener {
            round = FixRound(mistakes, Random.Default)
            render(animate = false)
        }
        b.skip.setOnClickListener { goResult() }
        b.more.background = PixelBoxDrawable(color(R.color.ink), color(R.color.white), dp(2.5f), dp(5f))
        b.moreIcon.tint(R.color.highlight)
        b.moreText.pixelText(20f, R.color.white)
        b.more.setOnClickListener { b.scroll.smoothScrollTo(0, b.scroll.getChildAt(0).height) }
        b.scroll.setOnScrollChangeListener { _: androidx.core.widget.NestedScrollView, _: Int, _: Int, _: Int, _: Int -> updateMore() }
        buildIntro(mistakes.size)
        render(animate = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        round?.let { outState.putSerializable(KEY_FIX, it.state()) }
    }

    override fun onDestroy() {
        ui.release()
        leaveDialog?.dismiss()
        super.onDestroy()
    }

    private val total: Int get() = session.mistakes().size

    /** Practice intro: saved score, the 5 result boxes and one tile per mistake with its reason. */
    private fun buildIntro(n: Int) {
        b.fixHero.pixelBox(R.color.sky)
        b.fixIntroIcon.pixelSprite(buddyDrawable(stage(buddyLevel(store.xp))))
        b.fixIntroBody.text = "SCORE SAVED: ${session.score} OF 5"
        b.fixIntroBody.pixelText(19f, R.color.success_text)
        b.fixIntroBody.pixelChip(R.color.surface)
        b.fixIntroBody.setPadding(dpi(8), dpi(6), dpi(8), dpi(4))
        b.fixRecap.pixelBox(R.color.surface)
        b.practise.pixelButton("PRACTISE MISTAKES", R.color.primary, R.color.white, 24f)
        b.practise.minHeight = dpi(58)
        b.skip.pixelButton("SKIP TO RESULT", R.color.surface, R.color.ink, 22f, trailing = null)
        b.skip.minHeight = dpi(54)
        b.fixBoxes.setResults(session.choices, session.questions.map { it.answerIndex }, -1)
        b.fixIntroTitle.text = "$n TO FIX"
        b.fixIntroTitle.pixelText(26f)
        session.mistakes().forEachIndexed { i, (q, choice) ->
            val number = session.questions.indexOf(q) + 1
            val (fill, ink, icon, reason) = when (choice) {
                NOT_SURE -> Mistake(R.color.tile_empty_line, R.color.ink, R.drawable.ic_question_mark, "You weren't sure") // grey "?", as in the boxes
                TIMED_OUT -> Mistake(R.color.late, R.color.late_text, R.drawable.ic_timer_off_fill, "Time ran out")
                else -> Mistake(R.color.error, R.color.white, R.drawable.ic_close, "You picked a wrong answer")
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                pixelBox(R.color.surface)
                setPadding(dpi(3), dpi(3), dpi(3), dpi(7))
                contentDescription = "Question $number. ${q.text} $reason"
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(color(fill))
            }
            tile.addView(android.widget.ImageView(this).apply { setImageResource(icon); tint(ink) }, LinearLayout.LayoutParams(dpi(22), dpi(22)))
            tile.addView(TextView(this).apply {
                text = "Q$number"
                pixelText(20f, ink)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            row.addView(tile, LinearLayout.LayoutParams(dpi(54), LinearLayout.LayoutParams.MATCH_PARENT))
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPaddingRelative(dpi(12), dpi(10), dpi(12), dpi(10))
            }
            texts.addView(TextView(this).apply {
                text = q.text
                TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Title)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            texts.addView(TextView(this).apply {
                text = reason
                TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Label)
                setTextColor(color(if (choice == TIMED_OUT) R.color.alert_text else if (choice == NOT_SURE) R.color.unsure_text else R.color.error_text))
            })
            row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            b.fixList.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) topMargin = dpi(8)
            })
        }
    }

    /** The MORE BELOW hint shows only on the mistakes list, and only while part of it is off screen. */
    private fun updateMore() {
        b.more.isVisible = round == null && b.scroll.canScrollVertically(1)
    }

    private data class Mistake(@ColorRes val fill: Int, @ColorRes val ink: Int, @DrawableRes val icon: Int, val reason: String)

    private fun render(animate: Boolean) {
        val r = round
        val intro = r == null
        b.fixIntro.isVisible = intro
        b.introButtons.isVisible = intro
        b.contextCard.isVisible = !intro
        b.questionArea.isVisible = !intro
        b.boxes.isVisible = !intro
        b.timerChip.isVisible = !intro
        if (r == null) {
            ui.setCounter("")
            b.bottomBar.isVisible = true
            b.feedback.isVisible = false
            b.scroll.post { updateMore() }
            return
        }
        b.more.isVisible = false
        val q = r.current ?: return
        b.boxes.setPractice(r.total, r.fixed)
        val fixedNow = r.fixed + if (r.lastCorrect == true) 1 else 0
        ui.setHud(fixedNow * XP_PRACTICE_CORRECT, "$fixedNow/${r.total} FIXED", R.drawable.ic_check_circle_fill)
        ui.setTag("PRACTICE ${minOf(r.fixed + 1, r.total)} OF ${r.total}")
        ui.bindContext("${disaster.title} · Practice", q)
        ui.bindQuestion(q, r.choice, r.isAnswered)
        if (r.isAnswered) {
            val answer = q.options[q.answerIndex]
            val comeBack = "It will come back at the end."
            when {
                r.lastCorrect == true -> ui.showFeedback(Outcome.CORRECT, "Got it now!", answer, q.explanation, null,
                    if (r.fixed + 1 == r.total) "See result" else "Next", animate)
                r.choice == NOT_SURE -> ui.showFeedback(Outcome.NOT_SURE, "Here's the answer", answer, q.explanation, comeBack, "Got it", animate)
                else -> ui.showFeedback(Outcome.WRONG, "Not quite!", answer, q.explanation, comeBack, "Got it", animate)
            }
            if (animate) ui.revealChoice(r.choice)
        } else {
            ui.hideFeedback()
        }
    }

    private fun onOption(i: Int) {
        val correct = round?.answer(i) ?: return
        if (correct) store.addXp(XP_PRACTICE_CORRECT)
        render(animate = true)
    }

    private fun onAction() {
        val r = round ?: return
        b.action.isEnabled = false
        r.next()
        if (r.isDone) goResult() else { render(animate = false); ui.scrollTop() }
    }

    private fun showLeaveDialog() {
        if (leaveDialog != null) return
        leaveDialog = stickerDialog()
            .setTitle("Leave practice?")
            .setMessage("Your score is already saved.")
            .setPositiveButton("See result") { _, _ -> goResult() }
            .setNegativeButton("Keep practising", null)
            .setOnDismissListener { leaveDialog = null }
            .showPixel()
    }

    private fun goResult() {
        if (leaving) return
        leaving = true
        startActivity(
            Intent(this, ResultActivity::class.java)
                .putExtras(intent)
                .putExtra(EXTRA_FIXED, round?.fixed ?: 0)
                .putExtra(EXTRA_TO_FIX, total),
        )
        finish()
    }

    private companion object {
        const val KEY_FIX = "fix_state"
    }
}
