package com.swe401.readymy.ui.quiz
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.databinding.ItemMistakeBinding
import com.swe401.readymy.databinding.SheetMistakesBinding
import com.swe401.readymy.domain.NOT_SURE
import com.swe401.readymy.domain.QuizSession
import com.swe401.readymy.domain.QuizState
import com.swe401.readymy.domain.TIMED_OUT
import com.swe401.readymy.ui.common.EXTRA_STATE
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelText

/**
 * Bottom sheet opened by the REVIEW button on the result screen. Lists the questions the student
 * did not get right in the quiz just finished.
 */
class MistakesSheet : BottomSheetDialogFragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val b = SheetMistakesBinding.inflate(inflater, container, false)
        val state = BundleCompat.getSerializable(requireArguments(), EXTRA_STATE, QuizState::class.java)!!
        val mistakes = QuizSession.restore(state, Content.questions).mistakes()
        b.title.pixelText(26f)
        b.close.pixelChip(R.color.surface)
        b.close.setOnClickListener { dismiss() }
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = MistakeAdapter(mistakes)
        // The sheet draws behind the gesture bar, so the list ends above it instead of under it.
        b.list.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(b.list) { v, insets ->
            v.updatePadding(bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom + v.dpi(8))
            insets
        }
        return b.root
    }

    companion object {
        const val TAG = "mistakes"
        fun newInstance(state: QuizState) = MistakesSheet().apply { arguments = bundleOf(EXTRA_STATE to state) }
    }
}
