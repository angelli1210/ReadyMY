package com.swe401.readymy.ui.progress
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivityProgressBinding
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.readiness
import com.swe401.readymy.domain.streak
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.PixelBlocks
import com.swe401.readymy.ui.common.Tab
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelIcon
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.tint
import java.time.LocalDate

/**
 * Badges tab: readiness score, quiz streak, best score per disaster and the badge grid.
 * Assignment brief, feature: Preparedness Score Analysis.
 * Assignment brief, feature: Safety Champion Award System. The last tile in the badge grid is Safety Champion.
 */
class ProgressActivity : BaseActivity() {

    private lateinit var b: ActivityProgressBinding
    private lateinit var store: Store
    private val badges = BadgeAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProgressBinding.inflate(layoutInflater)
        setContentView(b.root)
        store = Store(this)
        b.header.setUp(this, "BADGES", store.xp)
        b.header.hudIcon.setImageResource(R.drawable.ic_shield)
        b.header.hudIcon.tint(R.color.highlight)
        b.header.hudLabel.text = "READY"
        b.header.hudNote.text = "Preparedness score: 80% quiz + 20% go-bag"
        b.streakCard.pixelBox(R.color.highlight)
        b.streakText.pixelText(22f)
        b.scoresTitle.pixelText(24f)
        b.badgesTitle.pixelText(24f)
        b.badgesNote.pixelText(16f, R.color.muted)
        b.badgesNote.contentDescription = "Badge: 4 or more right in one quiz. Mastered: all 5 right."
        b.rows.pixelBox(R.color.surface)
        // Assignment brief, Task 1a: Recycler view. BadgeAdapter fills a three-column grid of badges.
        b.badges.layoutManager = GridLayoutManager(this, 3)
        b.badges.isNestedScrollingEnabled = false
        b.badges.adapter = badges
        b.bottomNav.bind(this, Tab.BADGES)
    }

    override fun onResume() {
        super.onResume()
        val bests = store.bests()
        val checked = store.checkedItems.count { id -> Content.checklist.any { it.id == id } }
        val ready = readiness(bests, checked, Content.checklist.size)
        b.header.hudCount.text = "$ready%"
        b.header.hudBar.filled = ready / 10
        b.header.hud.contentDescription = "Preparedness score $ready percent. 80 percent quiz scores, 20 percent go-bag."
        val days = streak(store.quizDays(), LocalDate.now())
        b.streakText.text = if (days > 0) "$days-DAY STREAK" else "Finish a quiz today to start a streak"
        if (days == 0) b.streakText.textSize = 18f
        buildRows(bests)
        badges.update(bests)
    }

    /** One row per disaster: icon, name and the best score as 5 blocks (medals are in the grid below). */
    private fun buildRows(bests: Map<DisasterId, Int>) {
        b.rows.removeAllViews()
        DisasterId.values().forEachIndexed { i, d ->
            val best = bests[d]
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpi(12), dpi(10), dpi(12), dpi(10))
                contentDescription = "${d.title}. ${if (best == null) "Not started" else "Best $best of $QUIZ_LENGTH"}."
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
            val icon = FrameLayout(this).apply { pixelChip(d.color) }
            icon.addView(ImageView(this).apply { pixelSprite(pixelIcon(d)) }, FrameLayout.LayoutParams(dpi(28), dpi(28), Gravity.CENTER))
            row.addView(icon, LinearLayout.LayoutParams(dpi(42), dpi(42)))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = d.title.uppercase(); pixelText(21f) })
            val scoreLine = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            scoreLine.addView(PixelBlocks(this).apply { count = QUIZ_LENGTH; filled = best ?: 0 }, LinearLayout.LayoutParams(dpi(66), dpi(14)))
            scoreLine.addView(TextView(this).apply {
                text = if (best == null) "NOT STARTED" else "BEST $best/$QUIZ_LENGTH"
                pixelText(16f, R.color.muted)
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(8) })
            col.addView(scoreLine, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4) })
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dpi(12) })
            if (i > 0) b.rows.addView(View(this).apply { setBackgroundColor(color(R.color.ink)) },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(2)))
            b.rows.addView(row)
        }
    }
}
