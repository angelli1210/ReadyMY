package com.swe401.readymy.ui.common
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.AnimationDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.DynamicDrawableSpan
import android.text.style.ImageSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.swe401.readymy.R
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.NearbyPlace
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.TimeOfDay
import com.swe401.readymy.domain.level
import com.swe401.readymy.domain.timeOfDay
import java.time.LocalTime

/**
 * Pixel-game box: corners notched by one border width, a border on the top and sides, and a solid strip
 * along the bottom (the "drop", a shadow usually thicker than the border). Callers pad content by at least
 * [borderPx] on the sides and top and [dropPx] at the bottom.
 */
class PixelBoxDrawable(
    @ColorInt private val fill: Int,
    @ColorInt private val border: Int,
    private val borderPx: Float,
    private val dropPx: Float,
    @ColorInt private val drop: Int = border,
) : Drawable() {
    private val paint = Paint()

    override fun draw(canvas: Canvas) {
        val l = bounds.left.toFloat(); val t = bounds.top.toFloat(); val r = bounds.right.toFloat(); val bt = bounds.bottom.toFloat()
        val b = borderPx
        paint.color = fill
        canvas.drawRect(l + b, t + b, r - b, bt - dropPx, paint)
        paint.color = border
        canvas.drawRect(l + b, t, r - b, t + b, paint)
        canvas.drawRect(l, t + b, l + b, bt - dropPx, paint)
        canvas.drawRect(r - b, t + b, r, bt - dropPx, paint)
        paint.color = drop
        canvas.drawRect(l + b, bt - dropPx, r - b, bt, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Filled circle drawn with stepped pixel edges (badge spots, medals, poofs, puffs and glows). */
class PixelCircleDrawable(@ColorInt private val fill: Int) : Drawable() {
    private val paint = Paint().apply { color = fill }
    private val path = Path()
    private val pts = floatArrayOf(
        .30f, 0f, .70f, 0f, .70f, .08f, .84f, .08f, .84f, .16f, .92f, .16f, .92f, .30f, 1f, .30f,
        1f, .70f, .92f, .70f, .92f, .84f, .84f, .84f, .84f, .92f, .70f, .92f, .70f, 1f, .30f, 1f,
        .30f, .92f, .16f, .92f, .16f, .84f, .08f, .84f, .08f, .70f, 0f, .70f, 0f, .30f, .08f, .30f,
        .08f, .16f, .16f, .16f, .16f, .08f, .30f, .08f,
    )

    override fun draw(canvas: Canvas) {
        val w = bounds.width(); val h = bounds.height()
        path.reset()
        for (i in pts.indices step 2) {
            val x = bounds.left + pts[i] * w; val y = bounds.top + pts[i + 1] * h
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** White (or [fill]) panel with a navy pixel border and drop. */
fun View.pixelBox(@ColorRes fill: Int = R.color.surface, border: Float = 3f, drop: Float = 7f, @ColorRes line: Int = R.color.ink) {
    background = PixelBoxDrawable(context.color(fill), context.color(line), dp(border), dp(drop))
}

/** Small pixel chip or button face: an even 2 dp border, no thicker drop. */
fun View.pixelChip(@ColorRes fill: Int, @ColorRes line: Int = R.color.ink) {
    background = PixelBoxDrawable(context.color(fill), context.color(line), dp(2f), dp(2f))
}

/** Text in the pixel heading font (Jersey 10). */
fun TextView.pixelText(sizeSp: Float, @ColorRes colour: Int = R.color.ink) {
    typeface = ResourcesCompat.getFont(context, R.font.jersey10)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(context.color(colour))
    includeFontPadding = false
}

/** Pixel button: Jersey label, optional trailing icon (play arrow by default), pixel face with a drop. */
fun TextView.pixelButton(label: String, @ColorRes fill: Int, @ColorRes text: Int, sizeSp: Float = 20f, @DrawableRes trailing: Int? = R.drawable.ic_play_arrow_fill, @ColorRes trailingTint: Int = text) {
    this.text = label
    pixelText(sizeSp, text)
    gravity = Gravity.CENTER
    background = PixelBoxDrawable(context.color(fill), context.color(R.color.ink), dp(2.5f), dp(5f))
    setPadding(dpi(12), dpi(9), dpi(12), dpi(12))
    minHeight = dpi(48)
    isClickable = true
    isFocusable = true
    foreground = ContextCompat.getDrawable(context, R.drawable.bg_row_ripple)
    if (trailing != null) {
        val d = ContextCompat.getDrawable(context, trailing)!!.mutate()
        d.setBounds(0, 0, dpi(18), dpi(18))
        d.setTint(context.color(trailingTint))
        setCompoundDrawablesRelative(null, null, d, null)
        compoundDrawablePadding = dpi(4)
    } else setCompoundDrawablesRelative(null, null, null, null)
}

/** Label with its icon as an inline span, so the pair stays centred together (a compound drawable sits at the edge). */
fun TextView.iconLabel(label: String, @DrawableRes icon: Int, @ColorRes tint: Int, sizeDp: Int) {
    val d = ContextCompat.getDrawable(context, icon)!!.mutate().apply { setTint(context.color(tint)); setBounds(0, 0, dpi(sizeDp), dpi(sizeDp)) }
    val align = if (Build.VERSION.SDK_INT >= 29) DynamicDrawableSpan.ALIGN_CENTER else DynamicDrawableSpan.ALIGN_BASELINE
    text = SpannableStringBuilder("  $label").apply { setSpan(ImageSpan(d, align), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    contentDescription = label.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * Pixel medal in this frame (a [sizeDp] box): navy stepped ring, a dot coloured by badge [level] (grey,
 * green for BADGE, yellow for MASTERED) and the medal icon; [champion] uses the Safety Champion icon.
 */
fun FrameLayout.pixelMedal(level: Level, sizeDp: Int, champion: Boolean = false) {
    val earned = level == Level.BADGE || level == Level.MASTERED
    val (fill, iconTint) = when (level) {
        Level.MASTERED -> R.color.highlight to R.color.ink
        Level.BADGE -> R.color.success to R.color.white
        else -> R.color.tile_empty_line to R.color.ink
    }
    @DrawableRes val icon = when {
        champion -> R.drawable.ic_military_tech_fill
        level == Level.MASTERED -> R.drawable.ic_emoji_events_fill
        else -> R.drawable.ic_workspace_premium_fill
    }
    removeAllViews()
    background = PixelCircleDrawable(context.color(R.color.ink))
    val dot = FrameLayout(context).apply { background = PixelCircleDrawable(context.color(fill)) }
    dot.addView(ImageView(context).apply {
        setImageResource(icon)
        setColorFilter(context.color(iconTint))
        alpha = if (earned) 1f else 0.5f
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }, FrameLayout.LayoutParams(dpi(sizeDp * 48 / 100), dpi(sizeDp * 48 / 100), Gravity.CENTER))
    addView(dot, FrameLayout.LayoutParams(dpi(sizeDp * 82 / 100), dpi(sizeDp * 82 / 100), Gravity.CENTER))
}

/**
 * Sprites are pixel art: no smoothing when scaled. Kenyalang blinks and the disaster icons loop a few pixel
 * frames; with animations off or TalkBack on they stay on their first frame, which is the plain sprite.
 */
fun ImageView.pixelSprite(@DrawableRes res: Int) {
    val anim = animatedSprite(res)
    setImageResource(anim ?: res)
    drawable?.isFilterBitmap = false
    if (anim != null && Motion.enabled(context) && !context.talkBackOn()) (drawable as? AnimationDrawable)?.start()
}

/** The frame loop for a sprite that moves (res/drawable/anim_*.xml), or null if it stays still. */
@DrawableRes
fun animatedSprite(@DrawableRes res: Int): Int? = when (res) {
    R.drawable.buddy_baby -> R.drawable.anim_buddy_baby
    R.drawable.buddy_youth -> R.drawable.anim_buddy_youth
    R.drawable.buddy_adult -> R.drawable.anim_buddy_adult
    R.drawable.buddy_ranger -> R.drawable.anim_buddy_ranger
    R.drawable.pose_waving -> R.drawable.anim_pose_waving
    R.drawable.pose_reading -> R.drawable.anim_pose_reading
    R.drawable.pose_thumbs_up -> R.drawable.anim_pose_thumbs_up
    R.drawable.px_icon_haze -> R.drawable.anim_icon_haze
    R.drawable.px_icon_flood -> R.drawable.anim_icon_flood
    R.drawable.px_icon_landslide -> R.drawable.anim_icon_landslide
    R.drawable.px_icon_fire -> R.drawable.anim_icon_fire
    R.drawable.px_icon_earthquake -> R.drawable.anim_icon_earthquake
    else -> null
}

/**
 * Kuala Lumpur skyline for the time of day (morning 5-11, noon 11-17, else evening);
 * [blurDp] > 0 blurs it on API 31+.
 */
fun ImageView.skyScene(blurDp: Float = 0f, now: LocalTime = LocalTime.now()) {
    setImageResource(
        when (timeOfDay(now.hour)) {
            TimeOfDay.MORNING -> R.drawable.sky_morning
            TimeOfDay.NOON -> R.drawable.sky_noon
            TimeOfDay.EVENING -> R.drawable.sky_evening
        }
    )
    if (blurDp > 0f && Build.VERSION.SDK_INT >= 31) {
        setRenderEffect(RenderEffect.createBlurEffect(dp(blurDp), dp(blurDp), Shader.TileMode.CLAMP))
    }
}

/**
 * Pixel icon for each disaster (navy, transparent), shown on the home cards and the detail, quiz, result
 * and badges screens.
 */
@DrawableRes
fun pixelIcon(d: DisasterId): Int = when (d) {
    DisasterId.HAZE -> R.drawable.px_icon_haze
    DisasterId.FLOOD -> R.drawable.px_icon_flood
    DisasterId.LANDSLIDE -> R.drawable.px_icon_landslide
    DisasterId.FIRE -> R.drawable.px_icon_fire
    DisasterId.EARTHQUAKE -> R.drawable.px_icon_earthquake
}

/** Scene of Kenyalang, the hornbill mascot, at each place type, for the Find nearby tiles. */
@DrawableRes
fun placeScene(p: NearbyPlace): Int = when (p) {
    NearbyPlace.EVACUATION -> R.drawable.place_evacuation
    NearbyPlace.HOSPITAL -> R.drawable.place_hospital
    NearbyPlace.PHARMACY -> R.drawable.place_pharmacy
    NearbyPlace.SUPERMARKET -> R.drawable.place_supermarket
    NearbyPlace.CONVENIENCE -> R.drawable.place_convenience
    NearbyPlace.HARDWARE -> R.drawable.place_hardware
}

/** Go-bag item sprite and the short tile label (the full label stays in Content for the sheet and TalkBack). */
data class KitArt(@DrawableRes val sprite: Int, val short: String)

fun kitArt(id: String): KitArt = when (id) {
    "water" -> KitArt(R.drawable.kit_water, "Water")
    "food" -> KitArt(R.drawable.kit_food, "Food")
    "torch" -> KitArt(R.drawable.kit_torch, "Torch")
    "powerbank" -> KitArt(R.drawable.kit_powerbank, "Power bank")
    "firstaid" -> KitArt(R.drawable.kit_firstaid, "First aid")
    "medication" -> KitArt(R.drawable.kit_medication, "Medicine")
    "n95" -> KitArt(R.drawable.kit_n95, "N95 masks")
    "whistle" -> KitArt(R.drawable.kit_whistle, "Whistle")
    "waterproof_bag" -> KitArt(R.drawable.kit_waterproof_bag, "Dry bag")
    "documents" -> KitArt(R.drawable.kit_documents, "IC copies")
    "cash" -> KitArt(R.drawable.kit_cash, "Cash")
    "raincoat" -> KitArt(R.drawable.kit_raincoat, "Raincoat")
    else -> KitArt(R.drawable.kit_gobag, id)
}

fun Context.ink(): Int = color(R.color.ink)
