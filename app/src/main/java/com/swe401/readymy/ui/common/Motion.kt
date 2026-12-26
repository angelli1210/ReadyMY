package com.swe401.readymy.ui.common
import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import android.util.Property
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import androidx.annotation.DrawableRes
import com.swe401.readymy.R
import com.swe401.readymy.domain.Stage
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.stage

object Motion {
    /** Off when the student turned animations off, or the system did (battery saver on some phones). */
    fun enabled(ctx: Context): Boolean =
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f &&
            ValueAnimator.areAnimatorsEnabled()

    /**
     * Scales [view] up from [from] with a small overshoot. With a [startDelay], the view stays transparent
     * until the pop starts, so it does not show early at [from] size.
     */
    fun popIn(view: View, from: Float = 0.6f, durationMs: Long = 450, startDelay: Long = 0): ObjectAnimator {
        val k = arrayOf(Keyframe.ofFloat(0f, from), Keyframe.ofFloat(0.7f, 1.06f), Keyframe.ofFloat(1f, 1f))
        view.scaleX = from; view.scaleY = from
        return pop(view, durationMs, startDelay, PropertyValuesHolder.ofKeyframe(View.SCALE_X, *k), PropertyValuesHolder.ofKeyframe(View.SCALE_Y, *k))
    }

    /**
     * Springs out too wide, too narrow, then settles (the new sprite of Kenyalang, the hornbill mascot,
     * after a stage change).
     * Set the pivot at the feet first.
     */
    fun squashPop(view: View, startDelay: Long = 0): ObjectAnimator {
        val at = floatArrayOf(0f, .33f, .58f, .8f, 1f)
        view.scaleX = .3f; view.scaleY = .3f
        return pop(view, 600, startDelay,
            keyframes(View.SCALE_X, at, floatArrayOf(.3f, 1.18f, .92f, 1.04f, 1f)),
            keyframes(View.SCALE_Y, at, floatArrayOf(.3f, 1.12f, .97f, 1.02f, 1f))).apply { interpolator = LinearInterpolator() }
    }

    private fun pop(view: View, durationMs: Long, startDelay: Long, vararg values: PropertyValuesHolder): ObjectAnimator {
        val show = if (startDelay > 0) { view.alpha = 0f; arrayOf(PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 1f)) } else emptyArray()
        return ObjectAnimator.ofPropertyValuesHolder(view, *values, *show)
            .apply { duration = durationMs; this.startDelay = startDelay; start() }
    }

    /** Shakes harder and harder, swells, then settles (the old look just before Kenyalang grows up). */
    fun shake(view: View, durationMs: Long = 800): ObjectAnimator {
        val at = floatArrayOf(0f, .125f, .25f, .375f, .5f, .625f, .725f, .775f, 1f)
        val size = floatArrayOf(1f, 1f, 1f, 1.03f, 1.05f, 1.07f, 1.1f, .96f, 1f)
        return ObjectAnimator.ofPropertyValuesHolder(view,
            keyframes(View.ROTATION, at, floatArrayOf(0f, -4f, 4f, -6f, 6f, -7f, 0f, 0f, 0f)),
            keyframes(View.SCALE_X, at, size), keyframes(View.SCALE_Y, at, size))
            .apply { duration = durationMs; interpolator = LinearInterpolator(); start() }
    }

    /** Recoil by [dx], [dy], a small overshoot the other way, then rest (a popper firing). */
    fun kick(view: View, dx: Float, dy: Float, startDelay: Long): ObjectAnimator {
        val at = floatArrayOf(0f, .15f, .6f, 1f)
        return ObjectAnimator.ofPropertyValuesHolder(view,
            keyframes(View.TRANSLATION_X, at, floatArrayOf(0f, dx, -dx / 6, 0f)),
            keyframes(View.TRANSLATION_Y, at, floatArrayOf(0f, dy, -dy / 6, 0f)))
            .apply { duration = 260; this.startDelay = startDelay; interpolator = LinearInterpolator(); start() }
    }

    // Keyframe times are real time only with a linear interpolator (the default eases them all out of place).
    private fun keyframes(property: Property<View, Float>, at: FloatArray, values: FloatArray): PropertyValuesHolder =
        PropertyValuesHolder.ofKeyframe(property, *at.indices.map { Keyframe.ofFloat(at[it], values[it]) }.toTypedArray())

    /** Views stay INVISIBLE (so not tappable) until their own fade starts. */
    fun riseIn(views: List<View>, risePx: Float, staggerMs: Long, startDelay: Long = 0, durationMs: Long = 300) {
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = risePx
            v.visibility = View.INVISIBLE
            v.animate().alpha(1f).translationY(0f)
                .withStartAction { v.visibility = View.VISIBLE }
                .setStartDelay(startDelay + i * staggerMs)
                .setDuration(durationMs)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    fun rock(view: View, degrees: Float = 4f, periodMs: Long = 1200): ObjectAnimator =
        ObjectAnimator.ofFloat(view, View.ROTATION, -degrees, degrees).apply {
            duration = periodMs / 2
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

    fun bob(view: View, risePx: Float, periodMs: Long = 2000, startDelay: Long = 0): ObjectAnimator =
        loop(view, View.TRANSLATION_Y, -risePx, periodMs, startDelay)

    /** A push to the right and back, over and over (the old-to-new arrow on the level-up screen). */
    fun nudge(view: View, px: Float, periodMs: Long = 900, startDelay: Long = 0): ObjectAnimator =
        loop(view, View.TRANSLATION_X, px, periodMs, startDelay)

    private fun loop(view: View, property: Property<View, Float>, to: Float, periodMs: Long, startDelay: Long): ObjectAnimator =
        ObjectAnimator.ofFloat(view, property, 0f, to).apply {
            duration = periodMs / 2
            this.startDelay = startDelay
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
}

/**
 * Sprite of Kenyalang, the hornbill mascot, for each [Stage].
 * In UI code he is the "buddy", and a stage's sprite is his "look".
 */
@DrawableRes
fun buddyDrawable(stage: Stage): Int = when (stage) {
    Stage.BABY -> R.drawable.buddy_baby
    Stage.YOUTH -> R.drawable.buddy_youth
    Stage.ADULT -> R.drawable.buddy_adult
    Stage.RANGER -> R.drawable.buddy_ranger
}

enum class Pose { WAVING, READING, THUMBS_UP }

/** The poses are drawn in the adult's rescue gear, so a Baby or Youth Kenyalang shows its own stage picture instead. */
@DrawableRes
fun buddyPose(xp: Int, pose: Pose): Int {
    val s = stage(buddyLevel(xp))
    if (s == Stage.BABY || s == Stage.YOUTH) return buddyDrawable(s)
    return when (pose) {
        Pose.WAVING -> R.drawable.pose_waving
        Pose.READING -> R.drawable.pose_reading
        Pose.THUMBS_UP -> R.drawable.pose_thumbs_up
    }
}
