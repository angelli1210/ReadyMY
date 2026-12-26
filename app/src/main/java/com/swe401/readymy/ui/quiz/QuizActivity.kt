package com.swe401.readymy.ui.quiz
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivityQuizBinding
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.QuizSession
import com.swe401.readymy.domain.QuizState
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.domain.TimerLevel
import com.swe401.readymy.domain.XP_PER_CORRECT
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.isChampion
import com.swe401.readymy.domain.pickQuestions
import com.swe401.readymy.domain.quizXp
import com.swe401.readymy.domain.timerLevel
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.EXTRA_FIXED
import com.swe401.readymy.ui.common.EXTRA_NEW_BADGE
import com.swe401.readymy.ui.common.EXTRA_NEW_CHAMPION
import com.swe401.readymy.ui.common.EXTRA_PREV_BEST
import com.swe401.readymy.ui.common.EXTRA_PREV_LEVEL
import com.swe401.readymy.ui.common.EXTRA_PREV_XP
import com.swe401.readymy.ui.common.EXTRA_STATE
import com.swe401.readymy.ui.common.EXTRA_TO_FIX
import com.swe401.readymy.ui.common.QuizMusic
import com.swe401.readymy.ui.common.Sounds
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.showPixel
import com.swe401.readymy.ui.common.stickerDialog
import com.swe401.readymy.ui.common.talkBackOn
import java.time.LocalDate
import kotlin.random.Random

/**
 * The quiz: five questions on one disaster. Each question has a countdown timer, unless Relaxed mode or a
 * screen reader is on. After each answer it shows whether it was right and why. At the end it saves the
 * score and XP, checks for a new badge, then opens the mistakes practice (FixActivity) or the result
 * (ResultActivity).
 * Assignment brief, feature: Interactive Safety Exercises.
 */
class QuizActivity : BaseActivity() {

    override val celebratesLevelUp = false // The level up waits for Result, so it never covers a timed question

    private lateinit var b: ActivityQuizBinding
    private lateinit var ui: QuizUi
    private lateinit var store: Store
    private lateinit var disaster: DisasterId
    private lateinit var session: QuizSession
    private val handler = Handler(Looper.getMainLooper())
    private var timer: CountDownTimer? = null
    private var quitDialog: AlertDialog? = null
    private var coverShowing = false
    private var splitPaused = false
    private var lastTickSec = -1
    private var finished = false
    private var relaxed = false
    private val music by lazy { QuizMusic(this) }
    private var resumed = false
    // The phone switched to silent or vibrate, or TalkBack turned on, while the quiz is open: check the music again.
    private val ringer = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = updateMusic() }
    private val talkBack = AccessibilityManager.TouchExplorationStateChangeListener { updateMusic() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(b.root)
        store = Store(this)
        disaster = DisasterId.valueOf(intent.getStringExtra(EXTRA_DISASTER) ?: DisasterId.HAZE.name)
        val saved = savedInstanceState?.let { BundleCompat.getSerializable(it, KEY_STATE, QuizState::class.java) }
        session = saved?.let { QuizSession.restore(it, Content.questions) }
            ?: QuizSession(pickQuestions(Content.questions.filter { it.disaster == disaster }, Random.Default))
        relaxed = isRelaxed()

        ui = QuizUi(this, b, disaster) { i -> onOption(i) }
        b.close.setOnClickListener { showQuitDialog() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = showQuitDialog()
        })
        b.notSure.setOnClickListener {
            if (session.notSure()) { cancelTimer(); render(animate = true) }
        }
        b.action.setOnClickListener { onAction() }
        b.relaxOn.pixelButton("TURN OFF TIMER", R.color.surface, R.color.alert_text, 20f, trailing = R.drawable.ic_timer_off_fill)
        b.relaxOn.setOnClickListener {
            store.relaxedMode = true // same switch as Profile's Relaxed mode; the next question starts without a timer
            relaxed = true
            render(animate = false)
        }
        b.pauseCard.setOnClickListener { }
        render(animate = false)
    }

    // The timer stops when the student leaves the app during a timed question. On return the question stays
    // hidden while a 3-2-1 "Welcome back" countdown runs, then the question and the timer come back.
    // In split screen the quiz stays paused until the app is full screen again.
    override fun onResume() {
        super.onResume()
        resumed = true
        ContextCompat.registerReceiver(this, ringer, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        getSystemService(AccessibilityManager::class.java).addTouchExplorationStateChangeListener(talkBack)
        relaxed = isRelaxed()
        if (!isInMultiWindowMode) splitPaused = false
        if (isInMultiWindowMode && !session.isAnswered && !relaxed) {
            splitPaused = true
            cancelTimer()
            session.backgrounded = true
            render(animate = false)
        } else if (session.backgrounded && !session.isAnswered && !relaxed) {
            if (quitDialog == null) startCover() else render(animate = false)
        } else {
            session.backgrounded = false
            render(animate = false)
            maybeStartTimer()
        }
        updateMusic()
    }

    override fun onPause() {
        super.onPause()
        resumed = false
        unregisterReceiver(ringer)
        getSystemService(AccessibilityManager::class.java).removeTouchExplorationStateChangeListener(talkBack)
        updateMusic()
        if (isFinishing) return
        cancelTimer()
        stopCover()
        if (!session.isAnswered && !relaxed) session.backgrounded = true
    }

    /**
     * Split screen leaves another app (a browser, say) beside the running quiz, so treat it like leaving:
     * stop the clock and hide the question.
     */
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        val pause = isInMultiWindowMode && !session.isAnswered && !relaxed && !finished
        if (pause == splitPaused) return
        splitPaused = pause
        updateMusic()
        if (pause) {
            cancelTimer()
            stopCover()
            session.backgrounded = true
            render(animate = false)
        } else if (quitDialog == null) {
            startCover()
        } else {
            render(animate = false)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putSerializable(KEY_STATE, session.state())
    }

    override fun onDestroy() {
        stopMusic()
        ui.release()
        cancelTimer()
        handler.removeCallbacksAndMessages(null)
        quitDialog?.setOnDismissListener(null)
        quitDialog?.dismiss()
        super.onDestroy()
    }

    // The timer is off when Relaxed mode is on, and always when the TalkBack screen reader is on.
    private fun isRelaxed(): Boolean =
        store.relaxedMode || talkBackOn()

    private fun onOption(i: Int) {
        if (session.answer(i) == null) return
        cancelTimer()
        render(animate = true)
    }

    private fun onAction() {
        b.action.isEnabled = false
        if (session.isLast) {
            finishQuiz()
        } else if (session.next()) {
            render(animate = false)
            ui.scrollTop()
            maybeStartTimer()
        }
    }

    private fun render(animate: Boolean) {
        val q = session.current
        ui.setCounter("")
        ui.setTag("QUESTION ${session.index + 1} OF $QUIZ_LENGTH")
        ui.bindContext(disaster.title, q)
        // The quit dialog must not be a free pause to study the question, so it hides the question too.
        val quitHides = quitDialog != null && !session.isAnswered && !relaxed
        b.questionArea.isVisible = !coverShowing && !splitPaused && !quitHides
        b.pauseCard.isVisible = coverShowing || splitPaused
        b.ring.isVisible = !splitPaused
        b.pauseTitle.text = if (splitPaused) "Paused" else "Welcome back"
        b.pauseText.text = if (splitPaused) "Make ReadyMY full screen to keep going. The timer is stopped."
            else "We hid the question while you were away so the timer stays fair."
        if (splitPaused) {
            val secs = ((session.remainingMs + 999) / 1000).toInt()
            b.resumeLabel.text = "%d:%02d left".format(secs / 60, secs % 60)
        }
        ui.bindQuestion(q, session.choice, session.isAnswered)
        b.boxes.setResults(session.choices, session.questions.map { it.answerIndex }, session.index)
        ui.setHud(session.score * XP_PER_CORRECT, "${session.inARow} IN A ROW")
        if (session.isAnswered) {
            val answer = q.options[q.answerIndex]
            val action = if (session.isLast) "See result" else "Next"
            when (session.choice) {
                q.answerIndex -> ui.showFeedback(Outcome.CORRECT, "Correct!", answer, q.explanation, null, action, animate)
                NOT_SURE -> ui.showFeedback(Outcome.NOT_SURE, "Here's the answer", answer, q.explanation, null, action, animate)
                TIMED_OUT -> ui.showFeedback(Outcome.TIMED_OUT, "Time's up!", answer, q.explanation,
                    if (relaxed) "Timer is off from the next question. You can turn it back on in Profile."
                    else "Need more time to read? Turn the timer off.", action, animate)
                else -> ui.showFeedback(Outcome.WRONG, "Not quite!", answer, q.explanation, null, action, animate)
            }
            b.relaxOn.isVisible = session.choice == TIMED_OUT && !relaxed
            if (animate) ui.revealChoice(session.choice)
        } else {
            b.relaxOn.isVisible = false
            ui.hideFeedback()
        }
        updateTimerViews()
    }

    private fun updateTimerViews() {
        if (relaxed) {
            ui.setChip("No time limit", R.color.surface, R.color.ink, R.drawable.ic_schedule)
            b.timerBar.isVisible = false
            return
        }
        b.timerBar.isVisible = true
        val total = session.current.type.seconds * 1000L
        val remaining = session.remainingMs
        val secs = ((remaining + 999) / 1000).toInt()
        val text = "%d:%02d".format(secs / 60, secs % 60)
        when (timerLevel(remaining, total)) {
            TimerLevel.OK -> { ui.setChip(text, R.color.surface, R.color.success_text, R.drawable.ic_timer); b.timerBar.set(remaining.toFloat() / total, R.color.gauge_green) }
            TimerLevel.WARN -> { ui.setChip(text, R.color.alert_soft, R.color.alert_text, R.drawable.ic_timer); b.timerBar.set(remaining.toFloat() / total, R.color.late) }
            TimerLevel.DANGER -> { ui.setChip(text, R.color.error, R.color.white, R.drawable.ic_timer); b.timerBar.set(remaining.toFloat() / total, R.color.error) }
        }
        b.timerChip.contentDescription = "$secs seconds left"
        // Last seconds: question and answers tremble, the clock jolts and the phone ticks once per second.
        val live = timer != null && !session.isAnswered
        ui.setTension(if (!live) 0 else if (secs <= 3) 2 else if (secs <= 5) 1 else 0)
        if (live && secs in 1..5 && secs != lastTickSec) { lastTickSec = secs; ui.tick() }
    }

    private fun maybeStartTimer() {
        cancelTimer()
        if (session.isAnswered || relaxed || quitDialog != null || coverShowing || splitPaused || finished) return
        timer = object : CountDownTimer(session.remainingMs, 100) {
            override fun onTick(ms: Long) {
                session.remainingMs = ms
                updateTimerViews()
            }

            override fun onFinish() {
                timer = null
                session.remainingMs = 0
                if (session.timeUp()) {
                    Sounds.play(this@QuizActivity, Sounds.Effect.TIME_UP)
                    render(animate = true)
                } else updateTimerViews()
            }
        }.start()
    }

    private fun cancelTimer() {
        timer?.cancel()
        timer = null
        if (::ui.isInitialized) ui.setTension(0)
    }

    private fun startCover() {
        coverShowing = true
        render(animate = false)
        val secs = ((session.remainingMs + 999) / 1000).toInt()
        b.resumeLabel.text = "Resuming with %d:%02d left".format(secs / 60, secs % 60)
        coverStep(3)
    }

    private fun coverStep(n: Int) {
        if (n == 0) {
            coverShowing = false
            session.backgrounded = false
            render(animate = false)
            maybeStartTimer()
            return
        }
        b.ring.set(n, 3)
        handler.postDelayed({ coverStep(n - 1) }, 1000)
    }

    private fun stopCover() {
        handler.removeCallbacksAndMessages(null)
        coverShowing = false
    }

    private fun showQuitDialog() {
        if (quitDialog != null || finished) return
        cancelTimer()
        // Back during the "Welcome back" 3-2-1 cover: stop it so the question stays hidden under the dialog
        stopCover()
        quitDialog = stickerDialog()
            .setTitle("Quit quiz?")
            .setMessage("This attempt won't be saved. Your best score and badges stay.")
            .setPositiveButton("Quit") { _, _ -> finished = true; finish() }
            .setNegativeButton("Keep going", null)
            .setOnDismissListener {
                quitDialog = null
                updateMusic()
                when {
                    finished -> Unit
                    splitPaused -> render(animate = false)
                    session.backgrounded && !session.isAnswered && !relaxed -> startCover()
                    else -> { render(animate = false); maybeStartTimer() }
                }
            }
            .showPixel(destructive = true)
        updateMusic()
        render(animate = false) // hides the question behind the dialog
    }

    /** Music plays only while the question is on screen: not behind the quit dialog, in split screen or after the end. */
    private fun updateMusic() = music.update(resumed && !finished && quitDialog == null && !splitPaused)

    private fun stopMusic() = music.release()

    /**
     * Records today as a quiz day (for the streak), saves the best score, adds XP and checks for a new badge
     * and the Safety Champion award. Then opens the mistakes practice if any question was missed, otherwise
     * the result.
     * Assignment brief, feature: Safety Champion Award System. Earned when all five disasters have a badge.
     * Assignment brief, Task 1a: Explicit Intent. Opens FixActivity or ResultActivity with the quiz data.
     */
    private fun finishQuiz() {
        if (finished) return
        finished = true
        stopMusic()
        cancelTimer()
        val score = session.score
        store.recordQuizDay(LocalDate.now())
        val prevBest = store.best(disaster)
        val prevXp = store.xp
        val prevLevel = buddyLevel(prevXp)
        val newBadge = store.saveScore(disaster, score)
        store.addXp(quizXp(score, newBadge, newlyMastered = score == QUIZ_LENGTH && (prevBest ?: 0) < QUIZ_LENGTH))
        val newChampion = newBadge && isChampion(store.bests())
        val target = if (session.mistakes().isEmpty()) ResultActivity::class.java else FixActivity::class.java
        startActivity(
            Intent(this, target)
                .putExtra(EXTRA_STATE, session.state())
                .putExtra(EXTRA_DISASTER, disaster.name)
                .putExtra(EXTRA_PREV_BEST, prevBest ?: -1)
                .putExtra(EXTRA_PREV_LEVEL, prevLevel)
                .putExtra(EXTRA_PREV_XP, prevXp)
                .putExtra(EXTRA_NEW_BADGE, newBadge)
                .putExtra(EXTRA_NEW_CHAMPION, newChampion)
                .putExtra(EXTRA_FIXED, 0)
                .putExtra(EXTRA_TO_FIX, 0),
        )
        finish()
    }

    private companion object {
        const val KEY_STATE = "quiz_state"
    }
}
