package com.swe401.readymy.ui.gobag
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.swe401.readymy.R
import com.swe401.readymy.data.model.ChecklistItem
import com.swe401.readymy.databinding.ItemChecklistBinding
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.kitArt
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite

/**
 * Go-bag tiles. Tapping an item that is not packed opens the pack sheet; tapping a packed one
 * takes it out again (so a mistake can be undone).
 * Assignment brief, Task 1a: Recycler view. Adapter and ViewHolder for the go-bag tiles.
 */
class ChecklistAdapter(
    private val items: List<ChecklistItem>,
    private var packed: Set<String>,
    private val onTap: (ChecklistItem, Boolean) -> Unit,
) : RecyclerView.Adapter<ChecklistAdapter.Holder>() {

    fun update(packed: Set<String>) {
        this.packed = packed
        notifyItemRangeChanged(0, items.size)
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemChecklistBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    inner class Holder(private val b: ItemChecklistBinding) : RecyclerView.ViewHolder(b.root) {
        init { b.check.pixelChip(R.color.success) }

        fun bind(item: ChecklistItem) {
            val on = item.id in packed
            val art = kitArt(item.id)
            // Items to pack stay bright; packed ones turn green. Grey means "locked" elsewhere in the app, so it is not used.
            b.tile.pixelBox(if (on) R.color.success_soft else R.color.surface, 3f, 7f)
            b.sprite.pixelSprite(art.sprite)
            b.label.text = art.short
            b.hint.isVisible = !on
            b.check.isVisible = on
            b.tile.contentDescription = "${item.label}. " + if (on) "Packed. Double tap to take it out." else "Not packed. Double tap to pack it."
            b.tile.setOnClickListener { onTap(item, on) }
        }
    }
}
