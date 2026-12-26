package com.swe401.readymy.ui.learn
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Video
import com.swe401.readymy.databinding.FragmentVideosBinding
import com.swe401.readymy.databinding.ItemVideoBinding
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.util.Intents

/**
 * Videos tab: a RecyclerView list of the safety videos for one disaster. Tapping a row opens the
 * video link in another app, such as YouTube or the browser (an implicit Intent, see Intents.openUrl).
 * Assignment brief, Task 1a: Fragment. Hosted by DisasterDetailActivity as its third tab.
 * Assignment brief, feature: Educational Videos and Images. The video list for the chosen disaster.
 */
class VideosFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val b = FragmentVideosBinding.inflate(inflater, container, false)
        val d = DisasterId.valueOf(requireArguments().getString(EXTRA_DISASTER)!!)
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = VideoAdapter(Content.videos[d].orEmpty(), d.heroPhoto)
        return b.root
    }

    companion object {
        fun newInstance(d: DisasterId) = VideosFragment().apply { arguments = bundleOf(EXTRA_DISASTER to d.name) }
    }
}

/**
 * One row per video: title, source and length. The app works offline, so the picture is the
 * disaster's header photo, not a video thumbnail.
 * Assignment brief, Task 1a: Recycler view. Adapter and ViewHolder for the video list.
 */
class VideoAdapter(private val videos: List<Video>, @DrawableRes private val photo: Int) : RecyclerView.Adapter<VideoAdapter.Holder>() {

    override fun getItemCount() = videos.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemVideoBinding.inflate(LayoutInflater.from(parent.context), parent, false), photo)

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(videos[position])

    class Holder(private val b: ItemVideoBinding, @DrawableRes photo: Int) : RecyclerView.ViewHolder(b.root) {
        init {
            val ctx = b.root.context
            b.row.pixelBox(R.color.surface)
            b.row.foreground = ContextCompat.getDrawable(ctx, R.drawable.bg_row_ripple)
            b.thumbPhoto.setImageResource(photo)
            b.playTile.pixelChip(R.color.primary)
            b.duration.pixelChip(R.color.surface)
            b.duration.pixelText(16f)
            b.title.pixelText(22f)
            b.title.setLineSpacing(0f, 1.05f)
            val ok = ContextCompat.getDrawable(ctx, R.drawable.ic_check_circle_fill)!!.mutate().apply {
                setTint(ctx.color(R.color.success)); setBounds(0, 0, ctx.dpi(16), ctx.dpi(16))
            }
            b.meta.setCompoundDrawablesRelative(ok, null, null, null)
        }

        fun bind(v: Video) {
            b.title.text = v.title
            b.meta.text = v.source
            b.duration.text = v.duration
            b.row.contentDescription = "${v.title}, ${v.source}, ${v.duration}. Opens the video."
            b.row.setOnClickListener { Intents.openUrl(it.context, v.url) }
        }
    }
}
