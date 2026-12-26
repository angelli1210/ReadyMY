package com.swe401.readymy.ui.gobag
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.ChecklistItem
import com.swe401.readymy.databinding.ActivityChecklistBinding
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.nextToPack
import com.swe401.readymy.domain.packedCount
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.Sounds
import com.swe401.readymy.ui.common.Tab
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.kitArt
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.tint

/**
 * Go-bag checklist: the items to pack in an emergency grab bag. Packing the last one plays pixel confetti
 * and a GO-BAG COMPLETE! banner, makes Kenyalang, the hornbill mascot, hop, and turns the status panel at
 * the top gold (READY TO GO!).
 * Assignment brief, feature: Interactive Safety Exercises.
 */
class ChecklistActivity : BaseActivity(), PackItemSheet.Host {

    private lateinit var b: ActivityChecklistBinding
    private lateinit var store: Store
    private lateinit var adapter: ChecklistAdapter
    private val total = Content.checklist.size

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityChecklistBinding.inflate(layoutInflater)
        setContentView(b.root)
        store = Store(this)

        b.sky.skyScene(blurDp = 1.5f)
        b.back.pixelChip(R.color.surface)
        b.back.setOnClickListener { finish() }
        b.bird.pixelSprite(buddyDrawable(stage(buddyLevel(store.xp))))
        b.hudBar.count = total
        b.nextTag.pixelChip(R.color.highlight)
        b.nextCard.pixelBox(R.color.next_soft)
        b.doneCard.pixelBox(R.color.done_soft)
        b.doneIconBox.pixelChip(R.color.highlight)
        b.bannerTag.pixelChip(R.color.highlight)

        adapter = ChecklistAdapter(Content.checklist, store.checkedItems) { item, packed ->
            if (packed) setPacked(item, false) else openSheet(item)
        }
        // Assignment brief, Task 1a: Recycler view. ChecklistAdapter fills a three-column grid of items.
        b.list.layoutManager = GridLayoutManager(this, 3)
        b.list.isNestedScrollingEnabled = false
        b.list.adapter = adapter
        b.bottomNav.bind(this, Tab.BAG)
        refresh()
    }

    private fun openSheet(item: ChecklistItem) {
        if (supportFragmentManager.findFragmentByTag(PackItemSheet.TAG) != null) return
        PackItemSheet.of(item).show(supportFragmentManager, PackItemSheet.TAG)
    }

    override fun pack(item: ChecklistItem) = setPacked(item, true)

    private fun setPacked(item: ChecklistItem, on: Boolean) {
        val set = store.checkedItems.toMutableSet().apply { if (on) add(item.id) else remove(item.id) }
        store.checkedItems = set
        refresh()
        val full = packedCount(Content.checklist, set) == total
        if (on) Sounds.play(this, Sounds.Effect.PACK)
        if (on && full) celebrate()
        else b.root.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30 && on) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)
    }

    private fun refresh() {
        val packed = store.checkedItems
        val count = packedCount(Content.checklist, packed)
        val done = count == total
        adapter.update(packed)

        b.hud.background = if (done) PixelBoxDrawable(color(R.color.highlight), color(R.color.ink), dp(3f), dp(6f))
        else PixelBoxDrawable(color(R.color.hud), color(R.color.white), dp(3f), dp(6f), color(R.color.ink))
        val text = if (done) R.color.ink else R.color.white
        b.hudIcon.setImageResource(if (done) R.drawable.ic_emoji_events_fill else R.drawable.ic_backpack)
        b.hudIcon.tint(if (done) R.color.ink else R.color.disaster_haze)
        b.hudLabel.text = if (done) "READY TO GO!" else "PACKED"
        b.hudLabel.setTextColor(color(text))
        b.hudCount.text = "$count/$total"
        b.hudCount.setTextColor(color(if (done) R.color.ink else R.color.highlight))
        b.hudBar.filled = count
        b.hudNote.text = if (done) "FULL BAG! GREAT JOB!" else "Counts for 20% of your READY score"
        b.hudNote.pixelText(16f)
        if (!done) b.hudNote.setTextColor(0xFFC9D6F0.toInt())
        b.hud.contentDescription = if (done) "Go-bag complete: all $total items packed." else "$count of $total items packed. Counts for 20% of your Ready score."

        b.doneCard.isVisible = done
        val next = nextToPack(Content.checklist, packed)
        b.nextCard.isVisible = next != null
        if (next != null) {
            b.nextSprite.pixelSprite(kitArt(next.id).sprite)
            b.nextName.text = next.label
            b.nextWhere.text = where(next)
            b.nextCard.contentDescription = "Next to pack: ${next.label}. ${b.nextWhere.text}"
            b.nextCard.setOnClickListener { openSheet(next) }
        }
    }

    private fun celebrate() {
        b.root.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
        b.hud.announceForAccessibility("Go-bag complete! All $total items packed.")
        if (!Motion.enabled(this)) return
        b.banner.visibility = View.VISIBLE
        b.banner.alpha = 1f
        Motion.popIn(b.banner, from = 0f, durationMs = 520)
        b.banner.animate().alpha(0f).setStartDelay(2300).setDuration(300).withEndAction { b.banner.visibility = View.GONE }.start()
        b.bird.animate().cancel()
        hop(3)
        b.confetti.burst { }
    }

    private fun hop(times: Int) {
        if (times == 0) return
        b.bird.animate().translationY(-dp(24f)).setDuration(160).withEndAction {
            b.bird.animate().translationY(0f).setDuration(160).withEndAction { hop(times - 1) }.start()
        }.start()
    }

    companion object {
        fun where(item: ChecklistItem): String = item.buyAt?.let { "Get it at a ${it.label.lowercase()}" } ?: "Ask a parent to help"
    }
}
