package com.swe401.readymy.ui.learn
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.widget.NestedScrollView
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.repository.LessonRepository
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.GuideSection
import com.swe401.readymy.databinding.FragmentGuideBinding
import com.swe401.readymy.domain.XP_GUIDE
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.util.Intents

/**
 * Guide tab: one section card at a time, moved by swipe or the previous/next arrow buttons.
 * Seeing every card earns +[XP_GUIDE] XP, once per disaster.
 * Assignment brief, Task 1a: Fragment. Hosted by DisasterDetailActivity as its first tab.
 * Assignment brief, feature: Educational Videos and Images. The guide's photos and safety points.
 */
class GuideFragment : Fragment() {

    private var binding: FragmentGuideBinding? = null
    private lateinit var seen: BooleanArray
    private class Card(val box: LinearLayout, val photo: ImageView?, val top: View, val body: View)
    private val cards = mutableListOf<Card>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentGuideBinding.inflate(inflater, container, false).also { binding = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = binding!!
        val ctx = requireContext()
        val d = DisasterId.valueOf(requireArguments().getString(EXTRA_DISASTER)!!)
        // Assignment brief, User's page (List Service): the student sees the available lessons, read from the
        // lessons table, so lessons an admin adds, edits or deletes show here.
        val sections = LessonRepository(ctx).readLessons(d).map { GuideSection(it.heading, it.bullets, it.photo) }
        seen = savedInstanceState?.getBooleanArray(KEY_SEEN)?.takeIf { it.size == sections.size }
            ?: BooleanArray(sections.size).also { if (it.isNotEmpty()) it[0] = true }
        val none = sections.isEmpty()
        b.empty.isVisible = none
        listOf(b.counterRow, b.cardBlocks, b.pages).forEach { it.isVisible = !none }

        b.counter.pixelText(20f)
        b.counter.pixelChip(R.color.ink)
        b.counter.setTextColor(ctx.color(R.color.white))
        b.counter.setPadding(ctx.dpi(8), ctx.dpi(5), ctx.dpi(8), ctx.dpi(3))
        b.cardBlocks.count = sections.size

        // One page per guide section. Each position is its own view type, so every card is built once
        // and is never reused for another section.
        b.pages.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = sections.size
            override fun getItemViewType(position: Int) = position
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
                object : RecyclerView.ViewHolder(page(d, viewType, sections[viewType])) {}
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        }
        b.pages.offscreenPageLimit = maxOf(1, sections.size - 1) // every card laid out, so they can share one height
        b.pages.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                seen[position] = true
                mark(position)
                if (seen.all { it }) award(d)
            }
        })
        b.prevBox.pixelBox(R.color.surface, 2.5f, 4f)
        b.prevIcon.tint(R.color.ink)
        b.nextBox.pixelBox(R.color.sky_dark, 2.5f, 4f)
        b.nextIcon.tint(R.color.white)
        b.prev.setOnClickListener { b.pages.currentItem = b.pages.currentItem - 1 }
        b.next.setOnClickListener { b.pages.currentItem = b.pages.currentItem + 1 }
        if (!none) mark(b.pages.currentItem)

        b.emergency.text = Content.EMERGENCY_NOTE
        b.emergency.pixelText(16f)
        b.xpPop.pixelChip(R.color.highlight)
        b.xpPop.pixelText(26f)
        b.xpPop.setPadding(ctx.dpi(10), ctx.dpi(6), ctx.dpi(10), ctx.dpi(4))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::seen.isInitialized) outState.putBooleanArray(KEY_SEEN, seen)
    }

    override fun onDestroyView() {
        binding = null
        cards.clear()
        super.onDestroyView()
    }

    /** "CARD n OF m" and the blocks: seen cards green, the current one yellow. */
    private fun mark(current: Int) {
        val b = binding ?: return
        val total = b.cardBlocks.count
        b.counter.text = "CARD ${current + 1} OF $total"
        b.counter.contentDescription = "Card ${current + 1} of $total, ${seen.count { it }} seen"
        // Cards can only be reached one at a time, so the seen ones are always the first n.
        b.cardBlocks.filled = seen.count { it }
        b.cardBlocks.highlight = current
        // At either end the button is dimmed, not hidden, so the row never jumps.
        listOf(b.prev to (current > 0), b.next to (current < total - 1)).forEach { (button, on) ->
            button.isEnabled = on
            button.alpha = if (on) 1f else 0.4f
        }
    }

    /** Awards the guide XP, with a "+XP" label that floats up and fades. */
    private fun award(d: DisasterId) {
        val store = Store(requireContext())
        if (!store.markGuideRead(d)) return
        store.addXp(XP_GUIDE)
        val p = binding?.xpPop ?: return
        p.announceForAccessibility("Guide finished. Plus $XP_GUIDE XP for Kenyalang")
        // Show any level up after the +XP label fades; if the student leaves first, the next screen shows it.
        val levelUp = { (activity as? BaseActivity)?.showLevelUpIfDue() }
        if (!Motion.enabled(requireContext())) { levelUp(); return }
        p.isVisible = true
        p.alpha = 1f
        p.translationY = p.context.dp(16f)
        p.animate().translationY(-p.context.dp(28f)).alpha(0f).setStartDelay(200).setDuration(1100)
            .withEndAction { p.visibility = View.INVISIBLE; levelUp() }.start()
    }

    /**
     * One card: the section photo with its heading tag, then the bullets. Haze's first card instead lists the
     * Air Pollutant Index (API) bands and links to the live readings.
     */
    private fun page(d: DisasterId, index: Int, s: GuideSection): View {
        val ctx = requireContext()
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            pixelBox(R.color.surface)
            setPadding(ctx.dpi(3), ctx.dpi(3), ctx.dpi(3), ctx.dpi(7))
        }
        val top = FrameLayout(ctx)
        var photo: ImageView? = null
        s.photo?.let { res ->
            top.addView(ImageView(ctx).apply {
                photo = this
                setImageResource(res)
                scaleType = ImageView.ScaleType.CENTER_CROP
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, ctx.dpi(128)))
            top.addView(View(ctx).apply { setBackgroundColor(ctx.color(R.color.ink)) },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, ctx.dpi(3), Gravity.BOTTOM))
        }
        top.addView(TextView(ctx).apply {
            text = s.heading.uppercase()
            pixelText(18f)
            pixelChip(R.color.highlight)
            setPadding(ctx.dpi(7), ctx.dpi(4), ctx.dpi(7), ctx.dpi(2))
            ViewCompat.setAccessibilityHeading(this, true) // the View property needs API 28; minSdk is 26
        }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
            setMargins(ctx.dpi(10), ctx.dpi(10), ctx.dpi(10), if (s.photo == null) 0 else ctx.dpi(10))
        })
        card.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dpi(14), ctx.dpi(10), ctx.dpi(14), ctx.dpi(10))
        }
        if (d == DisasterId.HAZE && s.heading == Content.guides.getValue(DisasterId.HAZE).first().heading) airTable(body, s) else s.bullets.forEachIndexed { i, t -> bullet(body, t, i > 0) }
        card.addView(body)
        cards += Card(card, photo, top, body)

        return NestedScrollView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            clipToPadding = false
            setPadding(ctx.dpi(16), 0, ctx.dpi(16), ctx.dpi(4))
            addView(card, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> equalize() }
        }
    }

    /**
     * All cards take the height of the tallest one (as long as it fits the page): the shorter cards give the spare
     * height to their photo. If the tallest would need scrolling, photos shrink (down to 64dp) instead.
     */
    private fun equalize() {
        val b = binding ?: return
        // Wait until every card of this disaster (as read from the lessons table) has been built.
        if (cards.size < (b.pages.adapter?.itemCount ?: 0)) return
        if (cards.any { it.body.height == 0 }) return
        val ctx = requireContext()
        val avail = b.pages.height - ctx.dpi(4)
        if (avail <= 0) return
        val fixed = cards.map { c -> c.box.paddingTop + c.box.paddingBottom + c.body.height + (if (c.photo == null) c.top.height else 0) }
        val target = minOf(avail, cards.indices.maxOf { i -> fixed[i] + if (cards[i].photo != null) ctx.dpi(128) else 0 })
        cards.forEachIndexed { i, c ->
            if (c.box.minimumHeight != target) c.box.post { c.box.minimumHeight = target }
            val p = c.photo ?: return@forEachIndexed
            val want = (target - fixed[i]).coerceAtLeast(ctx.dpi(64))
            if (p.layoutParams.height != want) p.post { p.layoutParams.height = want; p.requestLayout() }
        }
    }

    private fun bullet(body: LinearLayout, text: String, gapAbove: Boolean) {
        val ctx = body.context
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(View(ctx).apply { pixelChip(R.color.sky) },
            LinearLayout.LayoutParams(ctx.dpi(10), ctx.dpi(10)).apply { topMargin = ctx.dpi(6); marginEnd = ctx.dpi(10) })
        row.addView(TextView(ctx).apply {
            this.text = text
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Body)
            textSize = 14.5f
            setLineSpacing(0f, 1f)
            // in sp, so the lines open up with the font-size setting instead of overlapping
            TextViewCompat.setLineHeight(this, android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 20f, resources.displayMetrics).toInt())
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        body.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            if (gapAbove) topMargin = ctx.dpi(7)
        })
    }

    private fun airTable(body: LinearLayout, s: GuideSection) {
        val ctx = body.context
        s.bullets.forEach { band ->
            val range = band.substringBefore(' ')
            val name = band.substringAfter(' ')
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = ctx.dpi(30)
                contentDescription = "API $range, $name"
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            }
            row.addView(TextView(ctx).apply {
                text = range
                pixelText(19f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(ctx.dpi(76), LinearLayout.LayoutParams.WRAP_CONTENT))
            row.addView(TextView(ctx).apply {
                text = name
                TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Body)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            body.addView(row)
        }
        body.addView(View(ctx).apply { setBackgroundColor(ctx.color(R.color.ink)) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ctx.dpi(2)).apply {
                topMargin = ctx.dpi(8); bottomMargin = ctx.dpi(8)
            })
        body.addView(TextView(ctx).apply {
            text = "Over 100: no outdoor activities · 200: schools close"
            TextViewCompat.setTextAppearance(this, R.style.TextAppearance_ReadyMY_Label)
        })
        body.addView(TextView(ctx).apply {
            pixelButton("CHECK LIVE API", R.color.sky_dark, R.color.white, 20f)
            contentDescription = "Check live API. Opens the APIMS website."
            setOnClickListener { Intents.openUrl(ctx, Content.APIMS_URL) }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = ctx.dpi(12)
        })
    }

    companion object {
        private const val KEY_SEEN = "guide_seen"
        fun newInstance(d: DisasterId) = GuideFragment().apply { arguments = bundleOf(EXTRA_DISASTER to d.name) }
    }
}
