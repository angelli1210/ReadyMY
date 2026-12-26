package com.swe401.readymy.ui.quiz
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivityResultBinding
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.MAX_LEVEL
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.QuizSession
import com.swe401.readymy.domain.QuizState
import com.swe401.readymy.domain.Stage
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.stage
import com.swe401.readymy.domain.xpIntoLevel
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
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.PixelCircleDrawable
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.iconLabel
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelIcon
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.home.CategoryAdapter
import com.swe401.readymy.ui.home.MainActivity
import com.swe401.readymy.ui.learn.DisasterDetailActivity
import com.swe401.readymy.util.Intents

/**
 * Quiz result: score, XP, badge progress, the next topic and what to do next.
 * Assignment brief, feature: Preparedness Score Analysis. Shows the score and each answer as right or wrong.
 * Assignment brief, feature: Safety Champion Award System. Shows the Safety Champion card when it is earned.
 */
class ResultActivity : BaseActivity() {

    private lateinit var b: ActivityResultBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityResultBinding.inflate(layoutInflater)
        setContentView(b.root)
        val store = Store(this)
        val d = DisasterId.valueOf(intent.getStringExtra(EXTRA_DISASTER)!!)
        val state = IntentCompat.getSerializableExtra(intent, EXTRA_STATE, QuizState::class.java)!!
        val session = QuizSession.restore(state, Content.questions)
        val score = session.score
        val prevBest = intent.getIntExtra(EXTRA_PREV_BEST, -1).takeIf { it >= 0 }
        val newBadge = intent.getBooleanExtra(EXTRA_NEW_BADGE, false)
        // Same rule as the XP bonus in QuizActivity: first time all 5 are right.
        val newlyMastered = score == QUIZ_LENGTH && (prevBest ?: 0) < QUIZ_LENGTH
        val best = level(store.best(d))

        b.heroSky.skyScene()
        b.disasterName.text = "${d.title} quiz".uppercase()
        b.disasterName.pixelText(22f, R.color.white)
        b.score.text = "$score OF $QUIZ_LENGTH RIGHT"
        b.score.pixelText(54f, R.color.highlight)
        b.dots.setResults(session.choices, session.questions.map { it.answerIndex }, -1)
        b.scoreBlock.contentDescription = "${d.title} quiz. $score of $QUIZ_LENGTH right."
        val xp = store.xp
        b.thumbs.pixelSprite(buddyDrawable(stage(buddyLevel(xp))))

        b.medalRing.background = PixelCircleDrawable(color(R.color.ink))
        val (dot, icon, iconTint) = when (best) {
            Level.MASTERED -> Triple(R.color.highlight, R.drawable.ic_emoji_events_fill, R.color.ink)
            Level.BADGE -> Triple(R.color.success, R.drawable.ic_workspace_premium_fill, R.color.white)
            else -> Triple(R.color.tile_empty_line, R.drawable.ic_workspace_premium, R.color.ink)
        }
        b.medalDot.background = PixelCircleDrawable(color(dot))
        b.medalIcon.setImageResource(icon)
        b.medalIcon.tint(iconTint)
        b.medalTag.text = when {
            newlyMastered -> "MASTERED!"
            newBadge -> "NEW BADGE!"
            best == Level.MASTERED -> "MASTERED"
            best == Level.BADGE -> "BADGE"
            else -> "NO BADGE YET"
        }
        b.medalTag.pixelText(18f)
        b.medalTag.pixelChip(if (best == Level.BADGE || best == Level.MASTERED) R.color.highlight else R.color.surface)
        b.medalBlock.contentDescription = b.medalTag.text.toString().lowercase().replaceFirstChar { it.uppercase() }

        // XP card: XP from this quiz and any practice; this round's share of the bar is yellow.
        val prevXp = intent.getIntExtra(EXTRA_PREV_XP, xp)
        val prevLevel = intent.getIntExtra(EXTRA_PREV_LEVEL, buddyLevel(xp))
        val nowLevel = buddyLevel(xp)
        val now = stage(nowLevel)
        val levelUp = nowLevel > prevLevel
        b.xpCard.background = PixelBoxDrawable(color(R.color.ink), color(R.color.surface), dp(3f), dp(7f), color(R.color.ink))
        b.xpGained.text = "+${xp - prevXp} XP"
        b.xpGained.pixelText(34f, R.color.highlight)
        b.xpLevel.text = "LEVEL $nowLevel · ${now.title.uppercase()}"
        b.xpLevel.pixelText(19f, R.color.white)
        b.xpBar.colours(0xFF061A44.toInt(), color(R.color.gauge_green), 0xFF23407A.toInt())
        b.xpBar.filled = if (nowLevel >= MAX_LEVEL) 10 else xpIntoLevel(xp) / 10
        b.xpBar.gainFrom = if (levelUp) 0 else xpIntoLevel(prevXp) / 10
        b.buddyLine.text = when {
            levelUp && now != stage(prevLevel) -> "Kenyalang is now ${if (now == Stage.ADULT) "an" else "a"} ${now.title}!"
            levelUp -> "Kenyalang grew to Level $nowLevel!"
            nowLevel >= MAX_LEVEL -> "Max level"
            else -> "${100 - xpIntoLevel(xp)} XP to Level ${nowLevel + 1}"
        }
        b.xpCard.contentDescription = "${b.xpGained.text}. Level $nowLevel, ${now.title}. ${b.buddyLine.text}"

        // Badge card: what this quiz did for the badge, or what it takes.
        val earned = best == Level.BADGE || best == Level.MASTERED
        b.badgeCard.pixelBox(if (earned) R.color.success_soft else R.color.surface)
        b.badgeTitle.text = if (best == Level.MASTERED) "${d.title} mastered".uppercase() else "${d.title} badge".uppercase()
        b.badgeTitle.pixelText(19f, if (earned) R.color.success_text else R.color.ink)
        b.badgeTitle.lead(if (best == Level.MASTERED) R.drawable.ic_emoji_events_fill else R.drawable.ic_workspace_premium_fill,
            if (earned) R.color.success_text else R.color.muted, 18)
        b.resultLine.text = when {
            newlyMastered -> "All 5 right. Top marks!"
            newBadge -> "You got 4 or more right in one quiz"
            best == Level.MASTERED -> "Mastered before. Keep it fresh!"
            best == Level.BADGE -> "Get all 5 right to master it"
            else -> "Get 4 right in one quiz to earn it"
        }
        b.resultLine.setTextColor(color(if (earned) R.color.success_text else R.color.muted))
        b.badgeCard.contentDescription = "${b.badgeTitle.text}. ${b.resultLine.text}"

        val toFix = intent.getIntExtra(EXTRA_TO_FIX, 0)
        if (toFix > 0) {
            b.correctedCard.isVisible = true
            b.correctedCard.pixelBox(R.color.surface)
            b.correctedLine.text = "CORRECTED ${intent.getIntExtra(EXTRA_FIXED, 0)} OF $toFix"
            b.correctedLine.pixelText(19f)
            b.correctedLine.lead(R.drawable.ic_check_circle_fill, R.color.success, 18)
            b.correctedCard.contentDescription = "${b.correctedLine.text.toString().lowercase()}. Mistakes fixed in practice"
        }

        if (intent.getBooleanExtra(EXTRA_NEW_CHAMPION, false)) {
            b.championCard.isVisible = true
            b.championCard.pixelBox(R.color.highlight)
            b.championTitle.pixelText(22f)
        }

        // Next topic: the first other topic not yet mastered. Tapping it opens the topic page,
        // not the quiz, so the student learns first.
        val next = DisasterId.values().firstOrNull { it != d && level(store.best(it)) != Level.MASTERED }
        b.nextCard.isVisible = next != null
        if (next != null) {
            val nb = store.best(next)
            b.nextCard.pixelBox(next.color)
            b.nextIconHolder.pixelChip(R.color.surface)
            b.nextIcon.pixelSprite(pixelIcon(next))
            b.nextTag.pixelChip(R.color.highlight)
            b.nextTag.pixelText(16f)
            b.nextName.text = next.title
            b.nextName.pixelText(24f)
            b.nextLine.text = "${CategoryAdapter.DESCRIPTIONS[next]} · ${if (nb == null) "Not started" else "Best $nb of 5"}"
            b.nextPlay.pixelButton("PLAY", R.color.ink, R.color.white, 20f, trailingTint = R.color.highlight)
            b.nextCard.contentDescription = "Next topic: ${next.title}. ${b.nextLine.text}"
            // Open Home with the next topic's page on top, so Back from that page goes Home, not to the old topic.
            b.nextCard.setOnClickListener {
                startActivities(arrayOf(
                    Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    Intent(this, DisasterDetailActivity::class.java).putExtra(EXTRA_DISASTER, next.name)))
                finish()
            }
        }

        val mistakes = session.mistakes()
        b.review.isVisible = mistakes.isNotEmpty()
        b.perfect.isVisible = mistakes.isEmpty()
        // One filled main action (TRY AGAIN); REVIEW is white so the two big buttons don't compete.
        b.review.bigButton("REVIEW", R.color.surface, R.color.sky_dark, R.drawable.ic_quiz, 27f, 76)
        b.tryAgain.bigButton("TRY AGAIN", R.color.primary, R.color.white, R.drawable.ic_refresh, 27f, 76)
        b.home.bigButton("HOME", R.color.surface, R.color.ink, R.drawable.ic_home, 25f, 66)
        b.share.bigButton("SHARE", R.color.surface, R.color.ink, R.drawable.ic_share, 25f, 66)
        b.perfect.pixelBox(R.color.success_soft)
        b.perfect.pixelText(21f, R.color.success_text)
        b.perfect.minHeight = dpi(76)
        b.review.setOnClickListener {
            if (supportFragmentManager.findFragmentByTag(MistakesSheet.TAG) == null) {
                MistakesSheet.newInstance(state).show(supportFragmentManager, MistakesSheet.TAG)
            }
        }
        b.tryAgain.setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).putExtra(EXTRA_DISASTER, d.name))
            finish()
        }
        b.share.setOnClickListener { Intents.shareText(this, "I got $score of 5 right on the ${d.title} quiz in ReadyMY, the disaster preparedness app for Malaysian students. Can you beat me?") }
        b.home.setOnClickListener { goHome() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })

        if (Motion.enabled(this)) {
            Motion.popIn(b.medalBlock, from = 0.6f, durationMs = 500)
            Motion.bob(b.thumbs, dp(5f))
        }
    }

    /** Icon before the text, tinted. */
    private fun TextView.lead(@DrawableRes icon: Int, @ColorRes tint: Int, sizeDp: Int) {
        val d = ContextCompat.getDrawable(context, icon)!!.mutate().apply { setTint(color(tint)); setBounds(0, 0, dpi(sizeDp), dpi(sizeDp)) }
        setCompoundDrawablesRelative(d, null, null, null)
        compoundDrawablePadding = dpi(5)
    }

    /** Big pixel button with the icon before the label. */
    private fun TextView.bigButton(label: String, @ColorRes fill: Int, @ColorRes text: Int, @DrawableRes icon: Int, sizeSp: Float, heightDp: Int) {
        pixelButton(label, fill, text, sizeSp, trailing = null)
        background = PixelBoxDrawable(color(fill), color(R.color.ink), dp(3f), dp(7f))
        minHeight = dpi(heightDp)
        setPadding(dpi(10), dpi(9), dpi(10), dpi(16))
        iconLabel(label, icon, text, (sizeSp - 2).toInt())
    }

    // Return to the Home screen that is already open underneath instead of starting a second copy.
    private fun goHome() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
