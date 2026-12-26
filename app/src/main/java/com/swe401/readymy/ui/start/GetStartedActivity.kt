package com.swe401.readymy.ui.start
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.view.isInvisible
import androidx.core.widget.TextViewCompat
import com.swe401.readymy.R
import com.swe401.readymy.ui.auth.LoginActivity
import com.swe401.readymy.databinding.ActivityGetStartedBinding
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.clipRounded
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.talkBackOn
import com.swe401.readymy.ui.common.tint

/**
 * First-launch screen: the app-icon artwork fills the top, the icon badge pops in, and a card slides up
 * with the welcome page. GET STARTED opens Log in, where a new student can also create an account.
 */
class GetStartedActivity : BaseActivity() {

    override val celebratesLevelUp = false
    override val needsUser = false

    private lateinit var binding: ActivityGetStartedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGetStartedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // white rim inside the rounded clip, like the icon's own frame
        binding.badge.clipRounded(24f)
        binding.badge.setBackgroundColor(color(R.color.white))
        binding.badge.setPadding(dpi(3), dpi(3), dpi(3), dpi(3))
        // White tagline text drops to 2.9:1 contrast on the art's light spots; a navy strip keeps it readable.
        binding.tagline.pixelChip(R.color.ink)
        binding.tagline.setPadding(dpi(8), dpi(4), dpi(8), dpi(4))
        binding.getStarted.pixelButton("GET STARTED", R.color.primary, R.color.white, 24f)
        binding.getStarted.minHeight = dpi(58)
        addRow(R.drawable.ic_menu_book, R.color.disaster_flood, R.color.ink, "Learn", "Haze, floods, fires and more")
        addRow(R.drawable.ic_quiz, R.color.highlight, R.color.ink, "Quiz", "Quick 5-question tests")
        addRow(R.drawable.ic_workspace_premium_fill, R.color.success, R.color.white, "Earn", "Badges and a growing hornbill")

        binding.getStarted.setOnClickListener { startActivity(Intent(this, LoginActivity::class.java)); finish() }
        val animate = savedInstanceState == null && Motion.enabled(this) && !talkBackOn()
        if (animate) playEntrance()
    }

    /** The icon pops in with a bounce, then the card slides up. */
    private fun playEntrance() {
        binding.badge.scaleX = 0.7f; binding.badge.scaleY = 0.7f; binding.badge.alpha = 0f
        binding.badge.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(100).setDuration(600)
            .setInterpolator(OvershootInterpolator(2.2f)).start()
        binding.sheet.isInvisible = true
        binding.sheet.post {
            binding.sheet.translationY = binding.sheet.height * 0.6f
            binding.sheet.alpha = 0f
            binding.sheet.isInvisible = false
            binding.sheet.animate().translationY(0f).alpha(1f).setStartDelay(280).setDuration(500)
                .setInterpolator(DecelerateInterpolator(2f)).start()
        }
    }

    private fun addRow(@DrawableRes icon: Int, @ColorRes fill: Int, @ColorRes iconTint: Int, title: String, line: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingRelative(dpi(10), dpi(10), dpi(14), dpi(16))
            pixelBox(R.color.surface)
        }
        val holder = FrameLayout(this).apply { pixelChip(fill) }
        holder.addView(ImageView(this).apply {
            setImageResource(icon); tint(iconTint); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, FrameLayout.LayoutParams(dpi(22), dpi(22), Gravity.CENTER))
        row.addView(holder, LinearLayout.LayoutParams(dpi(44), dpi(44)))
        val text = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        text.addView(TextView(this).apply {
            this.text = title
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Headline)
            textSize = 24f
        })
        text.addView(TextView(this).apply {
            this.text = line
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Body)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dpi(12) })
        binding.rows.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dpi(10)
        })
    }
}
