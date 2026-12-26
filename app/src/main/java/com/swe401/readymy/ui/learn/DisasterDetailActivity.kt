package com.swe401.readymy.ui.learn
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ActivityDisasterDetailBinding
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.TopBorderDrawable
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.iconLabel
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelIcon
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.quiz.QuizActivity

/**
 * One disaster's page: GUIDE, CARDS (flashcards) and VIDEOS tabs, the best score and START QUIZ.
 * Assignment brief, feature: Educational Videos and Images. The GUIDE and VIDEOS tabs show them.
 */
class DisasterDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityDisasterDetailBinding
    private lateinit var disaster: DisasterId
    private val tabs = mutableListOf<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDisasterDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val d = DisasterId.valueOf(intent.getStringExtra(EXTRA_DISASTER) ?: DisasterId.HAZE.name)
        disaster = d

        binding.headerSky.skyScene(blurDp = 1.2f)
        binding.back.pixelChip(R.color.surface)
        binding.back.foreground = ContextCompat.getDrawable(this, R.drawable.bg_row_ripple)
        binding.back.setColorFilter(color(R.color.ink))
        binding.back.setOnClickListener { finish() }
        binding.iconHolder.pixelChip(d.color)
        binding.icon.pixelSprite(pixelIcon(d))
        binding.title.text = d.title.uppercase()
        binding.title.pixelText(38f, R.color.white)
        binding.bubble.pixelBox(R.color.surface)
        binding.bubble.pixelText(19f)
        if (Motion.enabled(this)) Motion.bob(binding.bubble, dp(4f))
        binding.bestChip.pixelChip(R.color.ink)
        binding.bestBlocks.count = QUIZ_LENGTH
        binding.bestText.pixelText(17f, R.color.white)

        binding.pager.isUserInputEnabled = false
        // Each tab is its own Fragment: GuideFragment, CardsFragment and VideosFragment.
        // Assignment brief, Task 1a: Fragment.
        binding.pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 3
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> GuideFragment.newInstance(d)
                1 -> CardsFragment.newInstance(d)
                else -> VideosFragment.newInstance(d)
            }
        }
        TABS.forEachIndexed { i, _ ->
            val tab = TextView(this).apply {
                pixelText(19f)
                gravity = android.view.Gravity.CENTER
                minHeight = dpi(48)
                isClickable = true
                isFocusable = true
                foreground = ContextCompat.getDrawable(context, R.drawable.bg_row_ripple)
                setOnClickListener { binding.pager.currentItem = i }
            }
            tabs += tab
            binding.tabs.addView(tab, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i > 0) marginStart = dpi(8)
            })
        }
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = styleTabs(position)
        })
        styleTabs(binding.pager.currentItem)

        binding.startQuiz.pixelButton("START QUIZ", R.color.primary, R.color.white, 28f)
        binding.startQuiz.minHeight = dpi(62)
        binding.startQuiz.background = PixelBoxDrawable(color(R.color.primary), color(R.color.ink), dp(3f), dp(7f))
        binding.startQuiz.setPadding(dpi(12), dpi(10), dpi(12), dpi(16))
        binding.bottomBar.background = TopBorderDrawable(color(R.color.bg), color(R.color.ink), dp(3f))
        binding.startQuiz.setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).putExtra(EXTRA_DISASTER, d.name))
        }
    }

    /** A quiz can change the best score and the hornbill mascot's level, so both reload on return. */
    override fun onResume() {
        super.onResume()
        val store = Store(this)
        showBird()
        val best = store.best(disaster)
        binding.bestBlocks.filled = best ?: 0
        binding.bestText.text = if (best == null) "NOT STARTED" else "BEST $best/$QUIZ_LENGTH"
        binding.bestChip.contentDescription = if (best == null) "Quiz not started" else "Best score $best of $QUIZ_LENGTH"
    }

    // The guide and cards give XP while this page is open, so redraw the hornbill mascot when a level-up shows.
    override fun onLevelUp() = showBird()

    private fun showBird() = binding.bird.pixelSprite(buddyDrawable(stage(buddyLevel(Store(this).xp))))

    private fun styleTabs(selected: Int) {
        tabs.forEachIndexed { i, tab ->
            val on = i == selected
            tab.pixelChip(if (on) R.color.ink else R.color.surface)
            val ink = if (on) R.color.white else R.color.ink
            tab.setTextColor(color(ink))
            val (label, icon) = TABS[i]
            tab.iconLabel(label, icon, ink, 18)
            tab.isSelected = on
        }
    }

    private companion object {
        val TABS = listOf("GUIDE" to R.drawable.ic_menu_book, "CARDS" to R.drawable.ic_quiz, "VIDEOS" to R.drawable.ic_play_arrow_fill)
    }
}
