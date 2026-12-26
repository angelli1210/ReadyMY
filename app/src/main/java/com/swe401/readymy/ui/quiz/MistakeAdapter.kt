package com.swe401.readymy.ui.quiz
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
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
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.pixelBox

/**
 * Rows of the mistakes list. Each item is a question and the index of the option the student chose
 * (or [TIMED_OUT] / [NOT_SURE]); the row also shows the correct answer and the explanation.
 * Assignment brief, Task 1a: Recycler view. Adapter and ViewHolder for the list in MistakesSheet.
 */
class MistakeAdapter(private val items: List<Pair<Question, Int>>) : RecyclerView.Adapter<MistakeAdapter.Holder>() {

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemMistakeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    class Holder(private val b: ItemMistakeBinding) : RecyclerView.ViewHolder(b.root) {
        init {
            b.card.pixelBox(R.color.surface)
            b.card.setPadding(b.root.dpi(16), b.root.dpi(14), b.root.dpi(16), b.root.dpi(20))
        }

        fun bind(item: Pair<Question, Int>) {
            val (q, choice) = item
            val ctx = b.root.context
            b.question.text = q.text
            b.yourAnswer.text = when (choice) {
                TIMED_OUT -> "Time ran out"
                NOT_SURE -> "You weren't sure"
                else -> "Your answer: ${q.options[choice]}"
            }
            b.yourAnswer.setTextColor(ctx.color(if (choice == NOT_SURE) R.color.unsure_text else R.color.error_text))
            b.correct.text = "Correct answer: ${q.options[q.answerIndex]}"
            b.explanation.text = q.explanation
        }
    }
}
