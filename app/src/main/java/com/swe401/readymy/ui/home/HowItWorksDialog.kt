package com.swe401.readymy.ui.home
import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.DialogFragment
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.databinding.DialogHowItWorksBinding
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.tint

/**
 * "How ReadyMY works": three numbered step cards. Opens by itself on the first Home visit, and from
 * the help button and the options menu on Home.
 */
class HowItWorksDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        Dialog(requireContext(), R.style.ThemeOverlay_ReadyMY_PlainDialog)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val b = DialogHowItWorksBinding.inflate(inflater, container, false)
        b.card.pixelBox(R.color.bg)
        b.wave.pixelSprite(buddyDrawable(com.swe401.readymy.domain.stage(com.swe401.readymy.domain.buddyLevel(com.swe401.readymy.data.local.Store(ctx).xp))))
        if (Motion.enabled(ctx)) Motion.rock(b.wave)
        b.close.pixelChip(R.color.surface)
        b.gotIt.pixelButton("GOT IT", R.color.primary, R.color.white, 22f)
        b.gotIt.minHeight = ctx.dpi(56)
        b.close.setOnClickListener { dismiss() }
        b.gotIt.setOnClickListener { dismiss() }
        val trophy = ContextCompat.getDrawable(ctx, R.drawable.ic_emoji_events_fill)!!.mutate().apply {
            setTint(ctx.color(R.color.warn)); setBounds(0, 0, ctx.dpi(18), ctx.dpi(18))
        }
        b.mastered.setCompoundDrawablesRelative(trophy, null, null, null)
        step(b.steps, 1, R.drawable.ic_menu_book, R.color.disaster_flood, R.color.ink, "Learn", "Read the guide and flip the cards")
        step(b.steps, 2, R.drawable.ic_quiz, R.color.highlight, R.color.ink, "Quiz", "5 questions, one at a time")
        step(b.steps, 3, R.drawable.ic_workspace_premium_fill, R.color.success, R.color.white, "Earn a badge", "Get 4 of 5 right in one quiz")
        return b.root
    }

    private fun step(parent: LinearLayout, n: Int, @DrawableRes icon: Int, @ColorRes fill: Int, @ColorRes iconTint: Int, title: String, text: String) {
        val ctx = parent.context
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(ctx.dpi(10), ctx.dpi(9), ctx.dpi(12), ctx.dpi(13))
            pixelBox(R.color.surface)
            contentDescription = "Step $n, $title. $text"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        row.addView(TextView(ctx).apply {
            this.text = n.toString()
            pixelText(20f, R.color.white)
            gravity = Gravity.CENTER
            pixelChip(R.color.ink)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(ctx.dpi(26), ctx.dpi(26)))
        val holder = FrameLayout(ctx).apply { pixelChip(fill) }
        holder.addView(ImageView(ctx).apply { setImageResource(icon); tint(iconTint) },
            FrameLayout.LayoutParams(ctx.dpi(20), ctx.dpi(20), Gravity.CENTER))
        row.addView(holder, LinearLayout.LayoutParams(ctx.dpi(36), ctx.dpi(36)).apply { marginStart = ctx.dpi(10) })
        val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        texts.addView(TextView(ctx).apply {
            this.text = title
            pixelText(22f)
        })
        texts.addView(TextView(ctx).apply {
            this.text = text
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Label)
            setTextColor(ctx.color(R.color.muted))
        })
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = ctx.dpi(10) })
        parent.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            if (n > 1) topMargin = ctx.dpi(8)
        })
    }

    companion object {
        const val TAG = "how"
    }
}
