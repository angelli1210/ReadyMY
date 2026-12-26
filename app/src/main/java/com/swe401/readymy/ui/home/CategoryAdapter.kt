package com.swe401.readymy.ui.home
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.swe401.readymy.R
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.QUIZ_LENGTH
import com.swe401.readymy.domain.level
import com.swe401.readymy.ui.common.PixelBlocks
import com.swe401.readymy.ui.common.PixelCircleDrawable
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelIcon
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.tint

/**
 * Topic cards on Home: Haze is the wide seasonal card; the other four sit in a 2x2 grid with PLAY (REPLAY once
 * all 5 are right). Each card shows the best score; tapping the badge ring explains what the badge needs.
 * Assignment brief, Task 1a: Recycler view. Adapter and ViewHolder for the topic cards on Home.
 * Assignment brief, feature: Disaster Category Selection. Tapping a card or its PLAY button picks that disaster.
 */
class CategoryAdapter(
    private val onOpen: (DisasterId) -> Unit,
    private val onMedal: (DisasterId, Level) -> Unit,
) : RecyclerView.Adapter<CategoryAdapter.Holder>() {

    private val items = DisasterId.values().toList()
    private var bests: Map<DisasterId, Int> = emptyMap()

    fun update(bests: Map<DisasterId, Int>) {
        this.bests = bests
        notifyItemRangeChanged(0, items.size)
    }

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = if (items[position] == DisasterId.HAZE) WIDE else SMALL

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(if (viewType == WIDE) R.layout.item_category_wide else R.layout.item_category, parent, false),
        viewType == WIDE,
    )

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    inner class Holder(private val root: View, private val wide: Boolean) : RecyclerView.ViewHolder(root) {
        private val iconBox: FrameLayout = root.findViewById(R.id.iconBox)
        private val icon: ImageView = root.findViewById(R.id.icon)
        private val name: TextView = root.findViewById(R.id.name)
        private val desc: TextView = root.findViewById(R.id.desc)
        private val score: PixelBlocks = root.findViewById(R.id.score)
        private val status: TextView = root.findViewById(R.id.status)
        private val play: TextView = root.findViewById(R.id.play)
        private val seasonal: TextView? = root.findViewById(R.id.seasonal)
        private val badge: View? = root.findViewById(R.id.ring)

        init {
            iconBox.pixelChip(R.color.surface)
            score.count = QUIZ_LENGTH
            score.colours(root.context.color(R.color.ink), 0xFF5CCB7C.toInt(), 0xB3FFFFFF.toInt())
            seasonal?.pixelChip(R.color.surface)
            desc.pixelText(18f)
        }

        fun bind(d: DisasterId) {
            val ctx = root.context
            val best = bests[d]
            val lvl = level(best)
            root.pixelBox(d.color)
            icon.pixelSprite(pixelIcon(d))
            name.text = d.title
            desc.text = DESCRIPTIONS.getValue(d)
            score.filled = best ?: 0
            status.text = if (best == null) "NOT STARTED" else "BEST $best/$QUIZ_LENGTH"
            val again = lvl == Level.MASTERED
            if (wide) play.pixelButton("PLAY", R.color.ink, R.color.white, 22f, trailingTint = R.color.highlight)
            else play.pixelButton(if (again) "REPLAY" else "PLAY", R.color.surface, R.color.ink, 20f, if (again) R.drawable.ic_refresh else R.drawable.ic_play_arrow_fill)
            play.setOnClickListener { onOpen(d) }
            root.setOnClickListener { onOpen(d) }
            root.contentDescription = "${d.title}. ${DESCRIPTIONS.getValue(d)}. " +
                (if (best == null) "Not started" else "Best $best of 5") + ". ${medalWords(lvl)}. ${if (again) "Replay" else "Play"}."
            badge?.let { bindBadge(it, lvl, d) }
        }

        private fun bindBadge(ring: View, lvl: Level, d: DisasterId) {
            val ctx = ring.context
            val dot = ring.findViewById<View>(R.id.dot)
            val glyph = ring.findViewById<ImageView>(R.id.badgeIcon)
            val (ringColour, dotColour, iconColour) = when (lvl) {
                Level.MASTERED -> Triple(R.color.ink, R.color.highlight, R.color.ink)
                Level.BADGE -> Triple(R.color.ink, R.color.success, R.color.white)
                else -> Triple(R.color.badge_ring_off, R.color.badge_dot_off, R.color.badge_ring_off)
            }
            ring.background = PixelCircleDrawable(ctx.color(ringColour))
            dot.background = PixelCircleDrawable(ctx.color(dotColour))
            glyph.setImageResource(if (lvl == Level.MASTERED) R.drawable.ic_emoji_events_fill else R.drawable.ic_workspace_premium_fill)
            glyph.tint(iconColour)
            ring.contentDescription = medalWords(lvl) + " Tap for details."
            ring.setOnClickListener { onMedal(d, lvl) }
        }
    }

    private fun medalWords(lvl: Level) = when (lvl) {
        Level.MASTERED -> "Mastered, all 5 right."
        Level.BADGE -> "Badge earned."
        else -> "Badge not earned yet."
    }

    companion object {
        private const val WIDE = 1
        private const val SMALL = 0
        val DESCRIPTIONS = mapOf(
            DisasterId.HAZE to "Smoke and air quality",
            DisasterId.FLOOD to "Rising water",
            DisasterId.LANDSLIDE to "Slopes after rain",
            DisasterId.FIRE to "Home & school fires",
            DisasterId.EARTHQUAKE to "Ground shaking",
        )
    }
}
