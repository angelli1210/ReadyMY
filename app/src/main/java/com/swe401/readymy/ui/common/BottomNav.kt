package com.swe401.readymy.ui.common
import android.app.Activity
import android.content.Intent
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.swe401.readymy.R
import com.swe401.readymy.databinding.ViewBottomNavBinding
import com.swe401.readymy.ui.gobag.ChecklistActivity
import com.swe401.readymy.ui.home.MainActivity
import com.swe401.readymy.ui.practice.MyPracticeActivity
import com.swe401.readymy.ui.profile.ProfileActivity
import com.swe401.readymy.ui.progress.ProgressActivity

/** The five main screens that share the bottom tab bar. BADGES is ProgressActivity (progress and badges). */
enum class Tab { HOME, BAG, PRACTICE, BADGES, PROFILE }

/**
 * Sets up the bottom tab bar on one of the five main screens: [current] is shown in yellow,
 * and each other tab opens its Activity.
 * Assignment brief, Task 1b: Navigation between screens. The tab bar moves between the five main screens.
 * Assignment brief, Task 1a: Explicit Intent. Each tab starts its Activity with Intent(activity, target).
 */
fun ViewBottomNavBinding.bind(activity: Activity, current: Tab) {
    fun tab(view: TextView, tab: Tab, @DrawableRes icon: Int, target: Class<*>) {
        val on = tab == current
        val ctx = view.context
        val d = ContextCompat.getDrawable(ctx, icon)!!.mutate()
        d.setBounds(0, 0, ctx.dpi(26), ctx.dpi(26))
        d.setTint(ctx.color(if (on) R.color.ink else R.color.white))
        view.setCompoundDrawablesRelative(null, d, null, null)
        view.setTextColor(ctx.color(if (on) R.color.ink else R.color.white))
        if (on) view.pixelChip(R.color.highlight) else view.background = ContextCompat.getDrawable(ctx, R.drawable.bg_row_ripple)
        view.isSelected = on
        view.contentDescription = view.text.toString().lowercase().replaceFirstChar { it.uppercase() } + if (on) ", current tab" else ""
        view.setOnClickListener {
            if (on) return@setOnClickListener
            activity.startActivity(Intent(activity, target).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            // Home stays at the root; leaving any other tab finishes that tab, so Back always returns to Home.
            if (current != Tab.HOME) activity.finish()
            activity.overridePendingTransition(0, 0)
        }
    }
    tab(navHome, Tab.HOME, R.drawable.ic_home, MainActivity::class.java)
    tab(navBag, Tab.BAG, R.drawable.ic_backpack, ChecklistActivity::class.java)
    tab(navPractice, Tab.PRACTICE, R.drawable.ic_edit, MyPracticeActivity::class.java)
    tab(navBadges, Tab.BADGES, R.drawable.ic_military_tech_fill, ProgressActivity::class.java)
    tab(navProfile, Tab.PROFILE, R.drawable.ic_person, ProfileActivity::class.java)
}
