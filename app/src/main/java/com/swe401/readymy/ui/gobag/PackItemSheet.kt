package com.swe401.readymy.ui.gobag
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.ChecklistItem
import com.swe401.readymy.databinding.SheetPackItemBinding
import com.swe401.readymy.domain.buddyLevel
import com.swe401.readymy.domain.packedCount
import com.swe401.readymy.domain.stage
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.buddyDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.kitArt
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.skyScene
import com.swe401.readymy.util.Intents

/**
 * Full-screen pack sheet for one go-bag item. PACK IT! packs it and closes; FIND A <SHOP> opens the maps app
 * (hidden for items with no shop, like copies of the IC, the Malaysian identity card); X goes back to Go-bag.
 */
class PackItemSheet : DialogFragment() {

    interface Host { fun pack(item: ChecklistItem) }

    private var _b: SheetPackItemBinding? = null
    private val b get() = _b!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.ThemeOverlay_ReadyMY_FullScreenDialog)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetPackItemBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        // The dialog window is edge-to-edge like the activities: keep the scene and buttons clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val item = Content.checklist.firstOrNull { it.id == requireArguments().getString(ARG_ID) } ?: run { dismiss(); return }
        val store = Store(ctx)
        val packed = packedCount(Content.checklist, store.checkedItems)
        val total = Content.checklist.size
        val art = kitArt(item.id)

        b.sky.skyScene()
        b.close.pixelChip(R.color.surface)
        b.close.setOnClickListener { dismiss() }
        b.bird.pixelSprite(buddyDrawable(stage(buddyLevel(store.xp))))
        b.bag.pixelSprite(R.drawable.kit_gobag)
        b.flying.pixelSprite(art.sprite)

        b.itemCard.pixelBox()
        b.spriteBox.pixelChip(R.color.next_soft)
        b.sprite.pixelSprite(art.sprite)
        b.tag.pixelChip(R.color.highlight)
        b.tag.text = "ITEM ${packed + 1} OF $total"
        b.name.text = item.label
        b.where.text = item.buyAt?.let { "Sold at ${it.label.lowercase()}s" } ?: "Ask a parent to help"
        b.meterText.text = "$packed → ${packed + 1} / $total"
        b.meter.count = total
        b.meter.filled = packed
        b.meter.highlight = packed
        b.meter.contentDescription = "Packing it fills block ${packed + 1} of $total"
        b.meter.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES

        b.pack.pixelButton("PACK IT!", R.color.primary, R.color.white, 30f, R.drawable.ic_backpack)
        b.pack.setOnClickListener {
            (activity as? Host)?.pack(item)
            dismiss()
        }
        val place = item.buyAt
        b.find.isVisible = place != null
        if (place != null) {
            b.find.pixelButton("FIND A ${place.label.uppercase()}", R.color.surface, R.color.ink, 21f, R.drawable.ic_map)
            b.find.contentDescription = "Find a ${place.label.lowercase()} nearby in maps"
            b.find.setOnClickListener { Intents.searchNearby(ctx, place) }
        }

        if (Motion.enabled(ctx)) {
            Motion.popIn(b.title, from = 0.4f)
            b.flying.translationX = -ctx.dp(70f); b.flying.translationY = ctx.dp(30f); b.flying.alpha = 0f
            b.flying.animate().translationX(0f).translationY(0f).alpha(1f).setDuration(420).setStartDelay(150).start()
        }
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "pack_item"
        private const val ARG_ID = "id"
        fun of(item: ChecklistItem) = PackItemSheet().apply { arguments = bundleOf(ARG_ID to item.id) }
    }
}
