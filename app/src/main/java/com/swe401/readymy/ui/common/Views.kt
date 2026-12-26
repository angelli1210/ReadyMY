package com.swe401.readymy.ui.common
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Outline
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.view.ViewOutlineProvider
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.core.widget.TextViewCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.swe401.readymy.R

fun Context.dp(value: Float): Float = value * resources.displayMetrics.density
fun Context.dpi(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
fun View.dp(value: Float): Float = context.dp(value)
fun View.dpi(value: Int): Int = context.dpi(value)

fun Context.color(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)

/** True when TalkBack (touch exploration) is on; callers then skip intro animations and the quiz timer. */
fun Context.talkBackOn(): Boolean = (getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager).isTouchExplorationEnabled

fun Context.circle(@ColorRes fill: Int, strokeDp: Float = 2f, @ColorRes stroke: Int = R.color.ink, dashed: Boolean = false): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color(fill))
        if (strokeDp > 0f) {
            if (dashed) setStroke(dp(strokeDp).toInt(), color(stroke), dp(4f), dp(3f))
            else setStroke(dp(strokeDp).toInt(), color(stroke))
        }
    }

fun Context.roundRect(@ColorRes fill: Int, radiusDp: Float, strokeDp: Float = 2f, @ColorRes stroke: Int = R.color.ink, dashed: Boolean = false): GradientDrawable =
    GradientDrawable().apply {
        cornerRadius = dp(radiusDp)
        setColor(color(fill))
        if (strokeDp > 0f) {
            if (dashed) setStroke(dp(strokeDp).toInt(), color(stroke), dp(6f), dp(4f))
            else setStroke(dp(strokeDp).toInt(), color(stroke))
        }
    }

fun ImageView.tint(@ColorRes id: Int) {
    ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(context.color(id)))
}

/** Home header chip (streak, SOS): a 40dp pixel box like the three-dot menu button, inside a 48dp touch target. */
fun TextView.styleChip(@ColorRes fill: Int, @ColorRes text: Int = R.color.ink, @DrawableRes icon: Int? = null, @ColorRes stroke: Int = R.color.ink) {
    pixelText(20f, text)
    val box = PixelBoxDrawable(context.color(fill), context.color(stroke), dp(2.5f), dp(2.5f))
    val inset = dpi(4)
    background = android.graphics.drawable.InsetDrawable(box, 0, inset, 0, inset)
    minHeight = dpi(48)
    setPadding(dpi(10), inset, dpi(12), inset + dpi(2))
    gravity = android.view.Gravity.CENTER_VERTICAL
    if (icon != null) {
        val d = ContextCompat.getDrawable(context, icon)!!.mutate()
        val size = dpi(16)
        d.setBounds(0, 0, size, size)
        d.setTint(context.color(text))
        setCompoundDrawablesRelative(d, null, null, null)
        compoundDrawablePadding = dpi(6)
    } else {
        setCompoundDrawablesRelative(null, null, null, null)
    }
}

fun Context.leftStripe(@ColorRes fill: Int): GradientDrawable = GradientDrawable().apply {
    setColor(color(fill))
    val r = dp(14f)
    cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
}

fun ImageView.stylePhoto() {
    scaleType = ImageView.ScaleType.CENTER_CROP
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, view.dp(16f))
    }
    clipToOutline = true
    foreground = LayerDrawable(arrayOf(ColorDrawable(context.color(R.color.ink_08)), context.roundRect(android.R.color.transparent, 16f)))
}

/** Alert dialog in a pixel box (square notched corners, navy border and drop). */
fun Context.stickerDialog(): MaterialAlertDialogBuilder =
    MaterialAlertDialogBuilder(this).setBackground(PixelBoxDrawable(color(R.color.surface), color(R.color.ink), dp(3f), dp(7f)))

/**
 * Shows the dialog built by [stickerDialog] with pixel buttons instead of plain text buttons: the safe choice
 * (Cancel / Keep going, or the only button) is filled navy, the action is white, with red text when it quits or deletes.
 */
fun MaterialAlertDialogBuilder.showPixel(destructive: Boolean = false): AlertDialog = show().apply {
    val stay = getButton(AlertDialog.BUTTON_NEGATIVE)?.takeIf { it.text.isNotEmpty() }
    val act = getButton(AlertDialog.BUTTON_POSITIVE)?.takeIf { it.text.isNotEmpty() }
    stay?.pixelDialogButton(R.color.ink, R.color.white)
    act?.pixelDialogButton(if (stay == null) R.color.ink else R.color.surface,
        if (stay == null) R.color.white else if (destructive) R.color.error_text else R.color.ink)
    getButton(AlertDialog.BUTTON_NEUTRAL)?.takeIf { it.text.isNotEmpty() }?.pixelDialogButton(R.color.surface, R.color.ink)
}

private fun Button.pixelDialogButton(@ColorRes fill: Int, @ColorRes text: Int) {
    backgroundTintList = null // MaterialButton tints its own background; the pixel box replaces it
    pixelButton(this.text.toString().uppercase(), fill, text, 19f, trailing = null)
    minWidth = dpi(96)
    setPadding(dpi(14), dpi(8), dpi(14), dpi(12))
}

/** Rounded clip (images, badges). */
fun View.clipRounded(radiusDp: Float) {
    val r = dp(radiusDp)
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, r)
    }
    clipToOutline = true
}

/** Card whose children (colour strips) are clipped to its rounded corners; the navy border is drawn on top of them. */
fun View.roundedCard(@ColorRes fill: Int, radiusDp: Float = 16f) {
    background = ColorDrawable(context.color(fill))
    clipRounded(radiusDp)
    foreground = context.roundRect(android.R.color.transparent, radiusDp, 2.5f)
}
