package com.swe401.readymy.ui.progress
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.swe401.readymy.R
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.databinding.ItemBadgeBinding
import com.swe401.readymy.domain.Level
import com.swe401.readymy.domain.hasBadge
import com.swe401.readymy.domain.isChampion
import com.swe401.readymy.domain.level
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelMedal
import com.swe401.readymy.ui.common.pixelText

/**
 * Badge grid: one pixel tile per disaster, then Safety Champion (earned with all five disaster badges).
 * Assignment brief, Task 1a: Recycler view. Adapter and ViewHolder for the badge grid.
 * Assignment brief, feature: Safety Champion Award System. The last tile is the Safety Champion award.
 */
class BadgeAdapter : RecyclerView.Adapter<BadgeAdapter.Holder>() {

    private var bests: Map<DisasterId, Int> = emptyMap()

    fun update(bests: Map<DisasterId, Int>) {
        this.bests = bests
        notifyItemRangeChanged(0, itemCount)
    }

    override fun getItemCount() = DisasterId.values().size + 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemBadgeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(position)

    inner class Holder(private val b: ItemBadgeBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(position: Int) {
            val d = DisasterId.values().getOrNull(position)
            val lvl: Level
            val earned: Boolean
            if (d == null) {
                earned = isChampion(bests)
                lvl = if (earned) Level.MASTERED else Level.NOT_STARTED
                b.medal.pixelMedal(lvl, 64, champion = true)
                b.label.text = "SAFETY CHAMPION"
                b.tile.contentDescription = if (earned) "Safety Champion earned" else "Safety Champion not earned. Earn all 5 disaster badges."
            } else {
                lvl = level(bests[d])
                earned = hasBadge(bests[d])
                b.medal.pixelMedal(lvl, 64)
                b.label.text = if (lvl == Level.MASTERED) "${d.title} mastered".uppercase() else d.title.uppercase()
                b.tile.contentDescription = when (lvl) {
                    Level.MASTERED -> "${d.title} mastered"
                    Level.BADGE -> "${d.title} badge earned"
                    else -> "${d.title} badge not earned. Get 4 of 5 right in one ${d.title} quiz."
                }
            }
            b.tile.pixelBox(if (earned) R.color.surface else R.color.tile_empty)
            b.label.pixelText(17f, if (earned) R.color.ink else R.color.muted)
        }
    }
}
