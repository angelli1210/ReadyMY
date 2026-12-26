package com.swe401.readymy.ui.common
import android.app.Activity
import com.swe401.readymy.R
import com.swe401.readymy.databinding.ViewPixelHeaderBinding
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.stage

/**
 * Header shared by Badges and Profile: sky scene, back button, title, Kenyalang, the hornbill mascot, at his
 * current stage, and the navy status panel (HUD) that each screen fills in.
 */
fun ViewPixelHeaderBinding.setUp(activity: Activity, title: String, xp: Int) {
    val ctx = root.context
    sky.skyScene()
    back.pixelChip(R.color.surface)
    back.setOnClickListener { activity.finish() }
    this.title.text = title
    bird.pixelSprite(buddyDrawable(stage(buddyLevel(xp))))
    hudNote.pixelText(16f)
    hudNote.setTextColor(0xFFC9D6F0.toInt())
    hud.background = PixelBoxDrawable(ctx.color(R.color.hud), ctx.color(R.color.white), ctx.dp(3f), ctx.dp(6f), ctx.color(R.color.ink))
}
