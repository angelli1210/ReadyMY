package com.swe401.readymy.ui.common

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.os.Build
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListPopupWindow
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import com.swe401.readymy.R
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.DialogConfirmBinding

// Shared look for the Assignment 2 screens (log in, sign up, My practice, admin):
// one lipped orange button per screen, every other control a plain 2dp navy outline, errors in red text right
// under their field, one-line snackbars for success, and one confirm dialog for every delete and role change.

/** Jersey 10 sizes on its pixel grid (3x, 4x and 6x); sizes in between blur the pixel edges. */
const val J3 = 18.667f
const val J4 = 24.889f
const val J6 = 37.333f

/** Even 2dp navy outline with no drop: fields, rows and secondary buttons. */
fun View.outline(@ColorRes fill: Int = R.color.surface, @ColorRes line: Int = R.color.ink) {
    background = PixelBoxDrawable(context.color(fill), context.color(line), dp(2f), dp(2f))
}

/** The screen's one raised button: orange, white Jersey label, a navy lip under it. */
fun TextView.primary(label: String, @ColorRes fill: Int = R.color.primary) {
    text = label
    pixelText(J4, R.color.white)
    gravity = Gravity.CENTER
    background = PixelBoxDrawable(context.color(fill), context.color(R.color.ink), dp(2f), dp(8f))
    setPadding(dpi(12), dpi(4), dpi(12), dpi(10))
    minHeight = dpi(58)
    isClickable = true; isFocusable = true
}

/** Border-only button: white face, navy outline, Jersey label. */
fun TextView.secondary(label: String, size: Float = J3, @ColorRes fill: Int = R.color.surface, @ColorRes textColour: Int = R.color.ink) {
    text = label
    pixelText(size, textColour)
    gravity = Gravity.CENTER
    outline(fill)
    setPadding(dpi(12), 0, dpi(12), 0)
    minHeight = dpi(44)
    isClickable = true; isFocusable = true
}

/** Filled button with no lip, for buttons that stand next to another (editor SAVE, dialog DELETE). */
fun TextView.filled(label: String, @ColorRes fill: Int, size: Float = J4) = secondary(label, size, fill, R.color.white)

/** A text field: white, navy outline, DM Sans 16. */
fun EditText.fieldStyle() {
    outline()
    typeface = ResourcesCompat.getFont(context, R.font.dmsans_medium)
    textSize = 16f
    setTextColor(context.color(R.color.ink))
    setHintTextColor(context.color(R.color.badge_ring_off))
    setPadding(dpi(12), dpi(12), dpi(12), dpi(12))
}

/**
 * Shows [message] in red under [field] and turns the field's outline red, or clears both when [message] is null.
 * [errorView] is a TextView with accessibilityLiveRegion="polite" in the layout, so TalkBack reads the error out.
 */
fun showFieldError(field: View, errorView: TextView, message: String?) {
    errorView.isVisible = message != null
    errorView.text = message
    if (message != null) {
        val icon = ContextCompat.getDrawable(errorView.context, R.drawable.ic_error)!!.mutate()
        icon.setTint(errorView.context.color(R.color.error_text))
        icon.setBounds(0, 0, errorView.dpi(18), errorView.dpi(18))
        errorView.setCompoundDrawablesRelative(icon, null, null, null)
        errorView.compoundDrawablePadding = errorView.dpi(6)
    }
    field.outline(line = if (message == null) R.color.ink else R.color.error_text)
}

/** Top bar of an editor: X on the left, the title, a filled SAVE and, on edit screens, the menu button. */
fun styleEditorBar(close: TextView, title: TextView, save: TextView, more: ImageView?) {
    close.secondary("X", J4)
    close.contentDescription = "Close"
    title.pixelText(J4)
    save.filled("SAVE", R.color.primary)
    more?.let {
        it.outline()
        it.setImageResource(R.drawable.ic_more_vert)
        it.tint(R.color.ink)
        it.contentDescription = "More"
    }
}

/**
 * One-line navy snackbar. [anchor] (the bottom nav or the + button) lifts it so it does not cover them.
 * The screen also shows the change itself (row gone, count changed).
 */
fun Activity.snack(message: String, anchor: View? = null) {
    val bar = Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT)
    anchor?.let { bar.setAnchorView(it) }
    // Same 20dp side margins as the page content, so the bar lines up with the cards above it.
    (bar.view.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
        it.leftMargin = dpi(20); it.rightMargin = dpi(20)
        bar.view.layoutParams = it
    }
    bar.view.background = PixelBoxDrawable(color(R.color.ink), color(R.color.ink), dp(2f), dp(2f))
    bar.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)?.apply {
        typeface = ResourcesCompat.getFont(context, R.font.dmsans_bold)
        textSize = 16f
        setTextColor(color(R.color.white))
    }
    bar.show()
}

/**
 * The one confirm dialog (delete, role change, discard). The screen behind is blurred where Android allows it
 * (API 31+) and lightly dimmed. [red] colours the action for deletes.
 */
fun Context.confirm(title: String, body: String, action: String, cancel: String = "CANCEL", red: Boolean = true, onConfirm: () -> Unit) {
    val dialog = Dialog(this)
    val b = DialogConfirmBinding.inflate(LayoutInflater.from(this))
    dialog.setContentView(b.root)
    b.root.pixelBox(R.color.surface, 2f, 8f)
    b.title.text = title
    b.title.pixelText(J4)
    b.body.text = body
    b.cancel.secondary(cancel, J4)
    b.action.filled(action, if (red) R.color.error else R.color.primary)
    b.cancel.setOnClickListener { dialog.dismiss() }
    b.action.setOnClickListener { dialog.dismiss(); onConfirm() }
    dialog.window?.apply {
        setBackgroundDrawableResource(android.R.color.transparent)
        setLayout(resources.displayMetrics.widthPixels - dpi(48), ViewGroup.LayoutParams.WRAP_CONTENT)
        setDimAmount(0.25f)
        if (Build.VERSION.SDK_INT >= 31) {
            addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            attributes = attributes.apply { blurBehindRadius = dpi(6) }
        }
    }
    dialog.show()
}

/** Text with a red colour, for the one destructive item in an editor's menu. */
fun redText(context: Context, text: String) = SpannableString(text).apply {
    setSpan(ForegroundColorSpan(context.color(R.color.error_text)), 0, length, 0)
}

/**
 * A row of joined tabs (TYPE, USERS / LESSONS): navy 2dp lines between white cells, the selected one yellow.
 * Calls [onPick] with the tapped index.
 */
fun LinearLayout.segments(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    removeAllViews()
    orientation = LinearLayout.HORIZONTAL
    setBackgroundColor(context.color(R.color.ink))
    setPadding(dpi(2), dpi(2), dpi(2), dpi(2))
    labels.forEachIndexed { i, label ->
        addView(TextView(context).apply {
            text = label
            pixelText(J3)
            gravity = Gravity.CENTER
            setBackgroundColor(context.color(if (i == selected) R.color.highlight else R.color.surface))
            isSelected = i == selected
            contentDescription = label.lowercase() + if (i == selected) ", selected" else ""
            setOnClickListener { onPick(i) }
            // At least 44dp tall, but taller when large text needs two lines; all cells share the tallest height.
            minHeight = dpi(44)
            setPadding(dpi(4), dpi(4), dpi(4), dpi(4))
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) marginStart = dpi(2) })
    }
}

@ColorRes fun disasterColour(d: DisasterId): Int = when (d) {
    DisasterId.HAZE -> R.color.disaster_haze
    DisasterId.FLOOD -> R.color.disaster_flood
    DisasterId.LANDSLIDE -> R.color.disaster_landslide
    DisasterId.FIRE -> R.color.disaster_fire
    DisasterId.EARTHQUAKE -> R.color.disaster_earthquake
}

fun disasterName(d: DisasterId) = d.name.lowercase().replaceFirstChar { it.uppercase() }

/** A small white tile with the disaster's pixel icon, used in rows, cards and the disaster field. */
fun ImageView.disasterTile(d: DisasterId, sizeDp: Int) {
    setImageResource(pixelIcon(d))
    scaleType = ImageView.ScaleType.FIT_CENTER
    background = PixelBoxDrawable(context.color(disasterColour(d)), context.color(R.color.ink), dp(2f), dp(2f))
    val pad = dpi(sizeDp / 8)
    setPadding(pad, pad, pad, pad)
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}

/**
 * Dropdown field for the disaster: it shows the current disaster with ▾, and tapping it opens the five
 * disasters under it.
 */
class DisasterField(private val field: LinearLayout, private val icon: ImageView, private val name: TextView, private val arrow: TextView,
                    initial: DisasterId, private val onChange: () -> Unit = {}) {
    var value: DisasterId = initial
        private set

    init {
        field.outline()
        arrow.pixelText(J4)
        show(initial)
        field.setOnClickListener { open() }
    }

    fun set(d: DisasterId) { value = d; show(d) }

    private fun show(d: DisasterId) {
        icon.disasterTile(d, 34)
        name.text = disasterName(d)
        arrow.text = "▾"
        field.contentDescription = "Disaster, ${disasterName(d)}. Tap to change."
    }

    private fun open() {
        val ctx = field.context
        val items = DisasterId.values().toList()
        val popup = ListPopupWindow(ctx)
        popup.anchorView = field
        popup.setBackgroundDrawable(PixelBoxDrawable(ctx.color(R.color.surface), ctx.color(R.color.ink), ctx.dp(2f), ctx.dp(2f)))
        popup.setAdapter(object : android.widget.BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val d = items[position]
                return LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = ctx.dpi(48)
                    setPadding(ctx.dpi(10), 0, ctx.dpi(12), 0)
                    if (d == value) setBackgroundColor(ctx.color(R.color.next_soft))
                    addView(ImageView(ctx).apply { disasterTile(d, 30) }, LinearLayout.LayoutParams(ctx.dpi(30), ctx.dpi(30)))
                    addView(TextView(ctx).apply {
                        text = disasterName(d)
                        typeface = ResourcesCompat.getFont(ctx, R.font.dmsans_bold)
                        textSize = 16f
                        setTextColor(ctx.color(R.color.ink))
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = ctx.dpi(10) })
                    if (d == value) addView(ImageView(ctx).apply { setImageResource(R.drawable.ic_check); tint(R.color.ink) },
                        LinearLayout.LayoutParams(ctx.dpi(20), ctx.dpi(20)))
                }
            }
        })
        popup.isModal = true
        popup.setOnItemClickListener { _, _, position, _ ->
            set(items[position]); popup.dismiss(); onChange()
        }
        arrow.text = "▴"
        popup.setOnDismissListener { arrow.text = "▾" }
        popup.show()
    }
}

@DrawableRes fun roleIcon(admin: Boolean) = if (admin) R.drawable.ic_shield else R.drawable.ic_person

/**
 * Sets up one form field from view_form_field.xml. [password] adds a Show button so the user can check what they
 * typed (there is no Confirm password field); [lines] > 1 makes a multi-line box. The error line clears as soon as the user types.
 */
fun com.swe401.readymy.databinding.ViewFormFieldBinding.setUp(
    labelText: String, hintText: String = "", placeholder: String = "", inputType: Int = android.text.InputType.TYPE_CLASS_TEXT,
    password: Boolean = false, lines: Int = 1,
) {
    label.text = labelText
    label.pixelText(J4)
    label.labelFor = input.id
    hint.isVisible = hintText.isNotEmpty()
    hint.text = hintText
    input.fieldStyle()
    showError(null) // a type switch re-runs setUp; drop the old error so text and outline stay in step
    input.hint = placeholder
    if (lines > 1) {
        input.inputType = inputType or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        input.minLines = lines
        input.gravity = Gravity.TOP or Gravity.START
    } else {
        input.inputType = inputType
        input.maxLines = 1
    }
    if (password) {
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        input.typeface = ResourcesCompat.getFont(input.context, R.font.dmsans_medium) // password fields switch to monospace otherwise
        input.setPaddingRelative(input.dpi(12), input.dpi(12), input.dpi(68), input.dpi(12))
        show.isVisible = true
        show.contentDescription = "Show password"
        show.setOnClickListener {
            val hidden = input.transformationMethod is android.text.method.PasswordTransformationMethod
            input.transformationMethod = if (hidden) null else android.text.method.PasswordTransformationMethod.getInstance()
            input.setSelection(input.text.length)
            show.text = if (hidden) "Hide" else "Show"
            show.contentDescription = if (hidden) "Hide password" else "Show password"
        }
    }
    input.addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        override fun afterTextChanged(s: android.text.Editable?) { if (error.isVisible) showError(null) }
    })
}


/** Shows [message] under this field (red outline, red text), or clears it when null. */
fun com.swe401.readymy.databinding.ViewFormFieldBinding.showError(message: String?) = showFieldError(input, error, message)

/** The field's text. */
val com.swe401.readymy.databinding.ViewFormFieldBinding.value: String get() = input.text.toString()

/** While the app is busy (log in, sign up): the field is greyed and cannot be typed in. */
fun com.swe401.readymy.databinding.ViewFormFieldBinding.setBusy(busy: Boolean) {
    input.isEnabled = !busy
    input.outline(if (busy) R.color.tile_empty else R.color.surface)
    input.alpha = if (busy) 0.7f else 1f
}
