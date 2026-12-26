package com.swe401.readymy.ui.home
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.animation.doOnStart
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.NearbyPlace
import com.swe401.readymy.databinding.ActivityMainBinding
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.nextToPack
import com.swe401.readymy.domain.packedCount
import com.swe401.readymy.domain.readiness
import com.swe401.readymy.domain.stage
import com.swe401.readymy.domain.streak
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.GridGutter
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.Sounds
import com.swe401.readymy.ui.common.Tab
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.kitArt
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.placeScene
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.ui.common.styleChip
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.gobag.ChecklistActivity
import com.swe401.readymy.ui.learn.DisasterDetailActivity
import com.swe401.readymy.util.Intents
import java.time.LocalDate

/**
 * Home screen: readiness gauge, disaster topics, daily tip, go-bag and quick links.
 * Assignment brief, Task 1a: App bar with options menu.
 * Assignment brief, feature: Disaster Category Selection. The student picks one of the five disaster cards.
 */
class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var store: Store
    private lateinit var categories: CategoryAdapter
    private var ready = 0
    private var fill: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        store = Store(this)

        binding.sky.skyScene(blurDp = 1.5f)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        // Three-dot menu icon in a pixel box, to match the other header buttons.
        binding.toolbar.overflowIcon = LayerDrawable(arrayOf(
            PixelBoxDrawable(color(R.color.surface), color(R.color.ink), dp(2.5f), dp(2.5f)),
            ContextCompat.getDrawable(this, R.drawable.ic_more_vert)!!.mutate().apply { setTint(color(R.color.ink)) },
        )).apply {
            setLayerSize(0, dpi(40), dpi(40))
            setLayerSize(1, dpi(24), dpi(24))
            setLayerGravity(1, Gravity.CENTER)
        }
        binding.sosChip.styleChip(R.color.surface, R.color.error_text, R.drawable.ic_call, R.color.error_text)
        binding.sosChip.setOnClickListener { Intents.dial999(this) }
        binding.bubble.pixelBox(R.color.surface, 3f, 6f)
        if (Motion.enabled(this)) Motion.bob(binding.bubble, dp(5f), 1600)

        binding.progressHud.background = PixelBoxDrawable(color(R.color.hud), color(R.color.white), dp(3f), dp(6f), color(R.color.ink))
        binding.hudShield.tint(R.color.highlight)
        binding.hudQuiz.icon(R.drawable.ic_quiz, 0xFF8FD0FF.toInt())
        binding.hudKit.icon(R.drawable.ic_backpack, 0xFF5CCB7C.toInt())
        // Tap: the gauge empties and refills block by block.
        binding.progressHud.setOnClickListener { refillGauge() }

        binding.airCard.pixelBox()
        binding.airIconBox.pixelChip(R.color.disaster_haze)
        binding.airIcon.pixelSprite(R.drawable.px_icon_haze)
        // Outline, not filled: the filled buttons on Home are the ones that start learning.
        binding.airGo.pixelButton("OPEN APIMS WEBSITE", R.color.surface, R.color.link_blue, 20f)
        binding.airGo.setOnClickListener { Intents.openUrl(this, Content.APIMS_URL) }

        binding.howIcon.pixelChip(R.color.surface)
        binding.howButton.setOnClickListener { showHowItWorks() }

        categories = CategoryAdapter(
            onOpen = { openDisaster(it) },
            onMedal = { d, lvl -> Toast.makeText(this, medalText(d, lvl), Toast.LENGTH_SHORT).show() },
        )
        // Two columns. The first card (Haze) is the wide card, so it takes a whole row.
        // Assignment brief, Task 1a: Recycler view. CategoryAdapter fills the disaster cards.
        binding.categories.layoutManager = GridLayoutManager(this, 2).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) = if (position == 0) 2 else 1
            }
        }
        binding.categories.addItemDecoration(GridGutter(dpi(14)))
        binding.categories.isNestedScrollingEnabled = false
        binding.categories.adapter = categories

        binding.tipCard.pixelBox()
        binding.bagCard.pixelBox()
        binding.bagSprite.pixelSprite(R.drawable.kit_gobag)
        binding.bagBar.count = Content.checklist.size
        binding.bagCard.setOnClickListener { startActivity(Intent(this, ChecklistActivity::class.java)) }
        buildNearby()
        buildOfficial()
        binding.bottomNav.bind(this, Tab.HOME)
    }

    /**
     * Fills the app bar's options menu: How ReadyMY works, Relaxed mode, Call 999 and About ReadyMY.
     * Assignment brief, Task 1a: App bar with options menu.
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.menu_relaxed).isChecked = store.relaxedMode
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_how -> showHowItWorks()
            R.id.menu_relaxed -> {
                store.relaxedMode = !store.relaxedMode
                Toast.makeText(this, if (store.relaxedMode) "Relaxed mode on: quizzes have no timer" else "Relaxed mode off", Toast.LENGTH_SHORT).show()
            }
            R.id.menu_call -> Intents.dial999(this)
            R.id.menu_about -> showAbout()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (!store.seenHowItWorks) {
            store.seenHowItWorks = true
            showHowItWorks()
        }
    }

    override fun onDestroy() {
        fill?.cancel()
        super.onDestroy()
    }

    private fun refresh() {
        val bests = store.bests()
        val checked = packedCount(Content.checklist, store.checkedItems)
        val total = Content.checklist.size
        // The readiness percentage: 80% from the best quiz scores and 20% from the packed go-bag items.
        // Assignment brief, feature: Preparedness Score Analysis.
        ready = readiness(bests, checked, total)
        binding.greeting.text = "HI, ${store.currentUser()?.name.orEmpty().uppercase()}!"
        binding.headerBird.pixelSprite(buddyDrawable(stage(buddyLevel(store.xp))))
        showGauge(ready)
        val points = bests.values.sum()
        binding.hudQuiz.text = "QUIZ $points/25"
        binding.hudKit.text = "GO-BAG $checked/$total"
        binding.progressHud.contentDescription = "Ready $ready percent. $points of 25 quiz points, $checked of $total go-bag items. Tap to fill the gauge again."

        val days = streak(store.quizDays(), LocalDate.now())
        binding.streakChip.isVisible = days > 0
        binding.streakChip.text = days.toString()
        binding.streakChip.contentDescription = "$days-day streak"
        binding.streakChip.styleChip(R.color.highlight, icon = R.drawable.ic_local_fire_department_fill)

        categories.update(bests)

        val tip = Content.tips[LocalDate.now().dayOfYear % Content.tips.size]
        binding.tipText.text = tip.text
        binding.tipVideo.isVisible = tip.videoUrl != null
        val videoUrl = tip.videoUrl
        if (videoUrl != null) binding.tipCard.setOnClickListener { Intents.openUrl(this, videoUrl) }
        else binding.tipCard.setOnClickListener(null)
        binding.tipCard.isClickable = videoUrl != null

        val next = nextToPack(Content.checklist, store.checkedItems)
        binding.bagCount.text = "$checked/$total PACKED"
        binding.bagBar.filled = checked
        binding.bagNext.text = if (next == null) "All packed. Great job!" else "Next: ${kitArt(next.id).short}"
        if (next == null) binding.bagGo.pixelButton("VIEW", R.color.surface, R.color.ink, 20f)
        else binding.bagGo.pixelButton("PACK", R.color.primary, R.color.white, 20f)
        binding.bagCard.contentDescription = "Your go-bag: $checked of $total packed. ${binding.bagNext.text} Opens Go-bag."
    }

    /** Readiness gauge: one block per 10 %, plus the percentage. */
    private fun showGauge(percent: Int, lit: Int = Math.round(percent / 10f)) {
        binding.readinessBar.filled = lit
        binding.readiness.text = "$percent%"
    }

    private fun refillGauge() {
        val full = Math.round(ready / 10f)
        fill?.cancel()
        if (!Motion.enabled(this) || full == 0) return
        binding.progressHud.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        fill = ValueAnimator.ofInt(0, full).apply {
            doOnStart { Sounds.play(this@MainActivity, Sounds.Effect.GAUGE) }
            duration = 220L * full
            addUpdateListener {
                val n = it.animatedValue as Int
                binding.readinessBar.filled = n
                binding.readinessBar.highlight = if (n < full) n else -1
                binding.readiness.text = "${ready * n / full}%"
            }
            start()
        }
    }

    private fun TextView.icon(res: Int, tint: Int) {
        val d = ContextCompat.getDrawable(context, res)!!.mutate()
        d.setBounds(0, 0, dpi(17), dpi(17)); d.setTint(tint)
        setCompoundDrawablesRelative(d, null, null, null)
    }

    /** Find nearby: six picture tiles in two columns; each opens a maps search for that kind of place. */
    private fun buildNearby() {
        val places = listOf(NearbyPlace.EVACUATION, NearbyPlace.HOSPITAL, NearbyPlace.PHARMACY, NearbyPlace.SUPERMARKET, NearbyPlace.CONVENIENCE, NearbyPlace.HARDWARE)
        places.forEachIndexed { i, place ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                pixelBox()
                setPadding(dpi(3), dpi(3), dpi(3), dpi(7))
                isClickable = true
                isFocusable = true
                foreground = ContextCompat.getDrawable(context, R.drawable.bg_row_ripple)
                contentDescription = "Find ${place.label.lowercase()} nearby in maps"
                setOnClickListener { Intents.searchNearby(this@MainActivity, place) }
            }
            tile.addView(ImageView(this).apply {
                setImageResource(placeScene(place))
                scaleType = ImageView.ScaleType.CENTER_CROP
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(88)))
            tile.addView(View(this).apply { setBackgroundColor(color(R.color.ink)) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(3)))
            tile.addView(TextView(this).apply {
                text = place.label
                pixelText(18f)
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dpi(4), dpi(10), dpi(4), dpi(8))
            })
            binding.nearbyGrid.addView(tile, GridLayout.LayoutParams(GridLayout.spec(i / 2), GridLayout.spec(i % 2, 1f)).apply {
                width = 0
                setMargins(if (i % 2 == 0) 0 else dpi(9), if (i >= 2) dpi(16) else 0, if (i % 2 == 0) dpi(9) else 0, 0)
            })
        }
    }

    /** One card per official site. The whole card opens it, so GO is only a visual cue. */
    private fun buildOfficial() {
        val looks = listOf(
            R.color.highlight to R.drawable.ic_shield,
            R.color.disaster_flood to R.drawable.ic_flood,
            R.color.disaster_haze to R.drawable.ic_foggy,
            R.color.done_soft to R.drawable.ic_home_pin,
        )
        Content.officialLinks.forEachIndexed { i, link ->
            val (fill, icon) = looks[i % looks.size]
            val name = link.title.substringBefore(" (")
            val what = link.title.substringAfter(" (", "").removeSuffix(")").replaceFirstChar { it.uppercase() }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                pixelBox()
                setPadding(dpi(11), dpi(11), dpi(11), dpi(15))
                isClickable = true
                isFocusable = true
                contentDescription = "${link.title}. Opens the website."
                setOnClickListener { Intents.openUrl(this@MainActivity, link.url) }
            }
            row.addView(FrameLayout(this).apply {
                pixelChip(fill)
                addView(ImageView(context).apply { setImageResource(icon); tint(R.color.ink) }, FrameLayout.LayoutParams(dpi(26), dpi(26), Gravity.CENTER))
            }, LinearLayout.LayoutParams(dpi(46), dpi(46)))
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPaddingRelative(dpi(12), 0, dpi(8), 0)
            }
            texts.addView(TextView(this).apply { text = name; pixelText(22f) })
            if (what.isNotEmpty()) texts.addView(TextView(this).apply {
                text = what
                setTextAppearance(R.style.TextAppearance_ReadyMY_PixelNote)
                includeFontPadding = false
            })
            row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(this).apply {
                pixelButton("GO", R.color.link_blue, R.color.white, 19f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                isClickable = false
            })
            binding.officialList.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) topMargin = dpi(12)
            })
        }
    }

    private fun showHowItWorks() {
        if (supportFragmentManager.findFragmentByTag(HowItWorksDialog.TAG) == null) {
            HowItWorksDialog().show(supportFragmentManager, HowItWorksDialog.TAG)
        }
    }

    private fun medalText(d: DisasterId, lvl: Level) = when (lvl) {
        Level.MASTERED -> "${d.title} mastered: all 5 right"
        Level.BADGE -> "${d.title} badge earned"
        else -> "Get 4 of 5 right in one ${d.title} quiz to earn this badge"
    }

    /** Assignment brief, Task 1a: Explicit Intent. Opens DisasterDetailActivity and passes the chosen disaster. */
    private fun openDisaster(d: DisasterId) {
        startActivity(Intent(this, DisasterDetailActivity::class.java).putExtra(EXTRA_DISASTER, d.name))
    }
}
