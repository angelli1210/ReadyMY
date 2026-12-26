package com.swe401.readymy.ui.progress
import android.app.Dialog
import android.content.DialogInterface
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.animation.doOnEnd
import androidx.core.animation.doOnStart
import androidx.core.os.bundleOf
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.DialogFragment
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.databinding.DialogLevelUpBinding
import com.swe401.readymy.domain.CONFETTI_FPS
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.MAX_LEVEL
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.nextStage
import com.swe401.readymy.domain.stage
import com.swe401.readymy.domain.xpIntoLevel
import com.swe401.readymy.ui.common.ConfettiView
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.PixelCircleDrawable
import com.swe401.readymy.ui.common.Sounds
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
import com.swe401.readymy.ui.common.roundRect
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.talkBackOn
import com.swe401.readymy.ui.common.tint

/**
 * Full-screen level-up, shown by [BaseActivity.showLevelUpIfDue] for a level the student has not seen yet.
 * If Kenyalang, the hornbill mascot, also reached a new stage (Baby, Youth, Adult, Ranger), the title reads
 * KENYALANG GREW UP! and the screen shows his old and new look. A party popper on each side of the title
 * fires confetti.
 */
class LevelUpDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        Dialog(requireContext(), R.style.ThemeOverlay_ReadyMY_LevelUpDialog).apply {
            setTitle("Level up")
            window?.let { w ->
                WindowCompat.setDecorFitsSystemWindows(w, false)
                WindowCompat.getInsetsController(w, w.decorView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val b = DialogLevelUpBinding.inflate(inflater, container, false)
        val from = requireArguments().getInt(ARG_FROM)
        val to = requireArguments().getInt(ARG_TO)
        val old = stage(from)
        val now = stage(to)
        val grew = now != old
        val into = xpIntoLevel(Store(ctx).xp)
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        b.sky.skyScene()
        b.title.text = if (grew) "KENYALANG\nGREW UP!" else "LEVEL UP!"
        b.title.pixelText(if (grew) 50f else 64f, R.color.highlight)
        b.buddy.pixelSprite(buddyDrawable(now))
        b.oldBuddy.isVisible = grew
        b.arrow.isVisible = grew
        if (grew) {
            b.oldBuddy.pixelSprite(buddyDrawable(old))
            b.arrow.pixelSprite(R.drawable.grow_arrow)
        }

        b.card.pixelBox(R.color.surface)
        b.fromChip.text = if (grew) old.title.uppercase() else "LV $from"
        b.toChip.text = if (grew) now.title.uppercase() else "LV $to"
        b.fromChip.pixelText(28f)
        b.toChip.pixelText(28f)
        b.fromChip.pixelChip(R.color.surface)
        b.toChip.pixelChip(R.color.highlight)
        b.chipArrow.tint(R.color.ink)
        b.headline.text = if (grew) "Level $to: ${now.tagline.lowercase()}" else "Kenyalang reached Level $to!"
        b.newLook.isVisible = grew
        b.bar.filled = into / 10
        b.barLabel.text = if (to >= MAX_LEVEL) "MAX LEVEL" else "$into / 100 XP TO LEVEL ${to + 1}"
        b.barLabel.pixelText(18f, R.color.muted)
        val next = nextStage(to)
        b.nextLook.isVisible = next != null
        if (next != null) {
            b.nextLook.background = ctx.roundRect(R.color.bg, 0f, 2f, R.color.tile_empty_line, dashed = true)
            b.nextBuddy.pixelSprite(buddyDrawable(next.first))
            b.nextBuddy.setColorFilter(ctx.color(R.color.ink), PorterDuff.Mode.SRC_IN)
            b.nextText.text = buildSpannedString { color(ctx.color(R.color.ink)) { append("Next look: ") }; append("${next.first.title} at Level ${next.second}") }
        }
        val said = listOfNotNull(
            if (grew) "Kenyalang grew up, ${old.title} to ${now.title}." else "Level up.",
            b.headline.text,
            if (grew) b.newLook.text else null,
            if (to >= MAX_LEVEL) "Max level." else "$into of 100 XP to level ${to + 1}.",
            next?.let { "Next look: ${it.first.title} at level ${it.second}." },
        ).joinToString(" ")
        b.card.contentDescription = said

        b.ok.pixelButton("CONTINUE", R.color.primary, R.color.white, 28f, trailing = null)
        b.ok.background = PixelBoxDrawable(ctx.color(R.color.primary), ctx.color(R.color.ink), ctx.dp(3f), ctx.dp(7f))
        b.ok.minHeight = ctx.dpi(62)
        b.ok.setPadding(ctx.dpi(12), ctx.dpi(10), ctx.dpi(12), ctx.dpi(16))
        b.ok.setOnClickListener { markSeen(); dismiss() }

        // TalkBack or animations off: show the last frame at once, with no confetti.
        val motion = Motion.enabled(ctx) && !ctx.talkBackOn()
        val fresh = savedInstanceState == null
        val playing = motion && fresh
        val t = if (grew) GREW else SAME
        val sprite = if (playing) R.drawable.fanfare_popper else R.drawable.fanfare_popper_spent
        b.popL.pixelSprite(sprite)
        b.popR.pixelSprite(sprite)
        b.poof.setImageDrawable(PixelCircleDrawable(ctx.color(R.color.white)))
        b.buddy.pivotAt(0.5f, 0.85f)
        b.oldBuddy.pivotAt(0.5f, 0.9f)
        b.arrow.pivotAt(0.2f, 0.5f)
        // Poppers keep a centred x pivot: popR is mirrored by rotationY = 180, which turns about pivotX.
        for (p in listOf(b.popL, b.popR)) p.pivotAt(0.5f, 0.7f)
        val start = SystemClock.uptimeMillis()
        // place() needs the laid-out title and Kenyalang; post() so its margin changes don't happen mid-layout.
        b.scene.doOnLayout { b.scene.post { place(b, t, grew, fire = playing, SystemClock.uptimeMillis() - start) } }
        if (fresh) b.root.post {
            b.root.announceForAccessibility(said)
            if (!motion) {
                buzz(b.root)
                if (!ctx.talkBackOn()) Sounds.play(ctx, Sounds.Effect.LEVEL_UP) // the jingle would cover TalkBack's first words
            }
        }
        if (playing) play(b, t, grew)
        if (motion) {
            fun after(ms: Long) = if (fresh) ms else 0L
            Motion.bob(b.buddy, ctx.dp(5f), startDelay = after(t.settled))
            if (grew) Motion.nudge(b.arrow, ctx.dp(7f), startDelay = after(ARROW_AT + 300))
            for (p in listOf(b.popL, b.popR)) Motion.bob(p, ctx.dp(4f), 1800, startDelay = after(t.fire + 500))
        }
        return b.root
    }

    /** Everything on the timeline except the confetti, started before the first frame so nothing shows early. */
    private fun play(b: DialogLevelUpBinding, t: Timeline, grew: Boolean) {
        val ctx = requireContext()
        for (p in listOf(b.popL, b.popR)) Motion.popIn(p, from = 0.3f, durationMs = 280, startDelay = t.poppers)
        // Haptic, sound, sprite swap and poof run in animator callbacks, so they stay in sync at any animation speed.
        // The sound's first note lands on the popper bang; its four notes rise while LEVEL UP! pops in.
        Motion.kick(b.popL, -ctx.dp(6f), ctx.dp(6f), t.fire).apply {
            doOnStart { buzz(b.root); Sounds.play(ctx, Sounds.Effect.LEVEL_UP) }
            doOnEnd { for (p in listOf(b.popL, b.popR)) p.pixelSprite(R.drawable.fanfare_popper_spent) }
        }
        Motion.kick(b.popR, ctx.dp(6f), ctx.dp(6f), t.fire)
        Motion.popIn(b.title, from = 0.3f, durationMs = 520, startDelay = t.title)
        if (grew) {
            Motion.shake(b.oldBuddy)
            Motion.popIn(b.arrow, from = 0.3f, durationMs = 260, startDelay = ARROW_AT)
            Motion.squashPop(b.buddy, startDelay = POP_AT).doOnStart { poof(b) }
        } else {
            Motion.popIn(b.buddy, from = 0.5f, durationMs = 520, startDelay = BUDDY_AT)
        }
        Motion.riseIn(listOf(b.card, b.ok), ctx.dp(16f), 120, startDelay = t.card)
    }

    /**
     * Puts a popper 8 dp each side of the title, or hides both if they don't fit (small phone, large text).
     * If [fire], starts the confetti, skipping the [elapsed] ms that passed while waiting for layout.
     */
    private fun place(b: DialogLevelUpBinding, t: Timeline, grew: Boolean, fire: Boolean, elapsed: Long) {
        if (!isAdded) return
        val title = Rect(0, 0, b.title.width, b.title.height).also { b.scene.offsetDescendantRectToMyCoords(b.title, it) }
        val size = b.popL.layoutParams.width
        val left = title.left - requireContext().dpi(8) - size
        val right = title.right + requireContext().dpi(8)
        val top = title.centerY() - size / 2
        val fits = left >= 0 && right + size <= b.scene.width
        b.popL.isVisible = fits
        b.popR.isVisible = fits
        b.popL.updateLayoutParams<FrameLayout.LayoutParams> { leftMargin = left; topMargin = top }
        b.popR.updateLayoutParams<FrameLayout.LayoutParams> { leftMargin = right; topMargin = top }
        // The mouth is pixel (12, 8) of the 20 x 20 sprite; the right popper is its mirror image.
        val mx = size * 12 / 20f
        val my = top + size * 8 / 20f
        val mouths = if (fits) listOf(ConfettiView.Mouth(left + mx, my, -60f), ConfettiView.Mouth(right + size - mx, my, -120f)) else emptyList()
        if (!fire) return
        fun late(ms: Long) = (ms - elapsed).coerceAtLeast(0)
        b.confetti.fanfare(mouths, late(t.fire), late(t.rain), if (grew) popPoint(b) else null, late(POP_AT)) { }
    }

    /**
     * White poof the new look springs out of, shown for two confetti steps.
     * Placed from Kenyalang's bounds when the pop starts (skipped if he is not laid out yet).
     */
    private fun poof(b: DialogLevelUpBinding) {
        if (b.buddy.width == 0) return
        val at = popPoint(b)
        b.poof.translationX = at.x - b.poof.layoutParams.width / 2
        b.poof.translationY = at.y - b.poof.layoutParams.height / 2
        b.poof.scaleX = 0.6f; b.poof.scaleY = 0.6f
        b.poof.isVisible = true
        val step = 1000L / CONFETTI_FPS
        b.poof.postDelayed({ b.poof.scaleX = 1f; b.poof.scaleY = 1f }, step)
        b.poof.postDelayed({ b.poof.isVisible = false }, 2 * step)
    }

    /** Where the new look pops out: the middle of Kenyalang, a little low, in the scene's coordinates. */
    private fun popPoint(b: DialogLevelUpBinding): PointF {
        val bird = Rect(0, 0, b.buddy.width, b.buddy.height).also { b.scene.offsetDescendantRectToMyCoords(b.buddy, it) }
        return PointF(bird.exactCenterX(), bird.top + bird.height() * 0.55f)
    }

    private fun buzz(v: View) =
        v.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)

    // Both axes: setting only one leaves the other at 0, the view's corner.
    private fun View.pivotAt(x: Float, y: Float) {
        pivotX = layoutParams.width * x
        pivotY = layoutParams.height * y
    }

    /** When things happen, in ms from the screen opening: poppers pop in, fire, title, rain, card, Kenyalang settles. */
    private class Timeline(val poppers: Long, val fire: Long, val title: Long, val rain: Long, val card: Long, val settled: Long)

    // The level counts as seen only when the student closes this screen (CONTINUE or Back).
    // If another screen covers it first, it is shown again later.
    private fun markSeen() {
        val store = Store(requireContext())
        if (store.levelSeen < newLevel) store.levelSeen = newLevel
    }

    override fun onCancel(dialog: DialogInterface) {
        markSeen()
        super.onCancel(dialog)
    }

    // Close a stale copy: another screen showed this level while this one was covered
    // (e.g. the student quit a quiz).
    override fun onResume() {
        super.onResume()
        if (Store(requireContext()).levelSeen >= newLevel) dismiss()
    }

    private val newLevel get() = requireArguments().getInt(ARG_TO)

    companion object {
        const val TAG = "level_up"
        private const val ARG_FROM = "from"
        private const val ARG_TO = "to"
        private val SAME = Timeline(poppers = 50, fire = 400, title = 420, rain = 550, card = 800, settled = 1070)
        private val GREW = Timeline(poppers = 950, fire = 1220, title = 1260, rain = 1360, card = 1600, settled = 1460)
        private const val BUDDY_AT = 550L // LEVEL UP!: Kenyalang pops in
        private const val ARROW_AT = 620L // grew up: the arrow, after the old look has shaken
        private const val POP_AT = 860L // grew up: the poof and the new look

        fun newInstance(from: Int, to: Int) = LevelUpDialog().apply { arguments = bundleOf(ARG_FROM to from, ARG_TO to to) }
    }
}
