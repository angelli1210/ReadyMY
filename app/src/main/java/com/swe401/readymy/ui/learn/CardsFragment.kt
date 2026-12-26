package com.swe401.readymy.ui.learn
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.Question
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.databinding.FragmentCardsBinding
import com.swe401.readymy.domain.CardDeck
import com.swe401.readymy.domain.XP_CARD_ROUND
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.EXTRA_DISASTER
import com.swe401.readymy.ui.common.Motion
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.ink
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelButton
import com.swe401.readymy.ui.common.pixelChip
import com.swe401.readymy.ui.common.pixelText

/**
 * Cards tab: the disaster's quiz questions as flash cards. Tap a card to flip it, then mark it
 * KNOW IT or STILL LEARNING. Finishing a round earns +[XP_CARD_ROUND] XP, and the cards marked
 * STILL LEARNING can be reviewed again. The round starts again whenever the tab comes back on screen.
 * Assignment brief, Task 1a: Fragment. Hosted by DisasterDetailActivity as its second tab.
 * Assignment brief, feature: Interactive Safety Exercises. Flash cards the student flips and marks.
 */
class CardsFragment : Fragment() {

    private var binding: FragmentCardsBinding? = null
    private lateinit var questions: List<Question>
    private lateinit var deck: CardDeck
    private var showingBack = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        FragmentCardsBinding.inflate(inflater, container, false).also { binding = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = binding!!
        val d = DisasterId.valueOf(requireArguments().getString(EXTRA_DISASTER)!!)
        questions = Content.questions.filter { it.disaster == d }
        // Move the 3D camera back so the card does not look stretched while it flips.
        b.card.cameraDistance = 8000 * resources.displayMetrics.density
        b.counter.pixelText(20f)
        b.counter.pixelChip(R.color.ink)
        b.counter.setTextColor(requireContext().color(R.color.white))
        b.counter.setPadding(requireContext().dpi(8), requireContext().dpi(5), requireContext().dpi(8), requireContext().dpi(3))
        b.typeLabel.pixelText(16f)
        b.typeLabel.pixelChip(R.color.highlight)
        b.answerTag.pixelText(16f)
        b.answerTag.pixelChip(R.color.surface)
        b.completeTitle.pixelText(30f)
        b.card.setOnClickListener { flip() }
        // The two buttons under the card change with the side shown (see render()).
        b.left.setOnClickListener { if (showingBack) mark(false) else if (deck.roundPos > 0) { deck.previous(); render() } }
        b.right.setOnClickListener { if (showingBack) mark(true) else flip() }
        b.review.setOnClickListener { if (deck.restartWithStillLearning()) { showingBack = false; render() } }
    }

    override fun onResume() {
        super.onResume()
        deck = CardDeck(questions.size)
        showingBack = false
        render()
    }

    override fun onPause() {
        // Stop a flip that is half-way, so the card is not left edge-on and disabled.
        binding?.card?.let { it.animate().cancel(); it.rotationY = 0f; it.isEnabled = true }
        super.onPause()
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    private fun mark(known: Boolean) {
        val wasComplete = deck.isRoundComplete
        deck.mark(known)
        showingBack = false
        val finished = !wasComplete && deck.isRoundComplete
        if (finished) {
            Store(requireContext()).addXp(XP_CARD_ROUND)
            Toast.makeText(requireContext(), "+$XP_CARD_ROUND XP for Kenyalang", Toast.LENGTH_SHORT).show()
        }
        render()
        if (finished) (activity as? BaseActivity)?.showLevelUpIfDue()
    }

    /**
     * Flips the card in two halves: turn to edge-on, swap the side shown, then finish the turn.
     * With animations off it only swaps the side.
     */
    private fun flip() {
        val card = binding?.card ?: return
        if (deck.card == null) return
        if (!Motion.enabled(requireContext())) {
            showingBack = !showingBack; render(); return
        }
        card.isEnabled = false
        card.animate().rotationY(90f).setDuration(150).withEndAction {
            showingBack = !showingBack
            render()
            card.rotationY = -90f
            card.animate().rotationY(0f).setDuration(150).withEndAction { card.isEnabled = true }.start()
        }.start()
    }

    private fun render() {
        val b = binding ?: return
        val index = deck.card
        b.navRow.isVisible = index != null
        b.cardBlocks.isVisible = index != null
        b.buttons.isVisible = index != null
        b.front.isVisible = index != null && !showingBack
        b.back.isVisible = index != null && showingBack
        b.complete.isVisible = index == null
        b.card.isClickable = index != null
        b.card.pixelBox(if (index != null && showingBack) R.color.sky else R.color.surface)
        if (index != null) {
            val q = questions[index]
            b.counter.text = "CARD ${deck.roundPos + 1} OF ${deck.round.size}"
            b.counter.contentDescription = "Card ${deck.roundPos + 1} of ${deck.round.size}"
            b.cardBlocks.count = deck.round.size
            b.cardBlocks.filled = deck.roundPos
            b.cardBlocks.highlight = deck.roundPos
            // No options are shown, so the tag is a prompt ("WHAT WOULD YOU DO?"), not the quiz's type name.
            b.typeLabel.text = when (q.type) {
                QuestionType.TRUE_FALSE -> "TRUE OR FALSE?"
                QuestionType.MULTIPLE_CHOICE -> "WHAT'S THE ANSWER?"
                QuestionType.SCENARIO -> "WHAT WOULD YOU DO?"
            }
            b.question.text = q.text
            b.answer.text = q.options[q.answerIndex]
            // Short answers ("True") stay big; long ones drop to a size that still fits the card.
            b.answer.pixelText(if (b.answer.text.length <= 12) 40f else 28f, R.color.white)
            if (showingBack) {
                b.left.pixelButton("STILL LEARNING", R.color.surface, R.color.ink, 19f, trailing = null)
                b.right.pixelButton("KNOW IT", R.color.success, R.color.white, 19f, trailing = R.drawable.ic_check)
            } else {
                b.left.pixelButton("BACK", R.color.surface, R.color.ink, 19f, trailing = null)
                b.right.pixelButton("FLIP", R.color.sky_dark, R.color.white, 19f, trailing = R.drawable.ic_refresh)
            }
            listOf(b.left, b.right).forEach { it.minHeight = requireContext().dpi(54) }
            val canGoBack = showingBack || deck.roundPos > 0
            b.left.isEnabled = canGoBack
            b.left.alpha = if (canGoBack) 1f else 0.4f
            b.explanation.text = q.explanation
            b.card.contentDescription = if (showingBack) "Flip card, showing answer" else "Flip card, showing question. ${q.text}"
        } else {
            val n = deck.stillLearning.size
            b.knownCount.text = "${deck.known.size} of ${questions.size} known"
            b.review.isVisible = n > 0
            b.review.pixelButton(if (n == 1) "REVIEW 1 CARD" else "REVIEW $n CARDS", R.color.sky_dark, R.color.white, 20f, trailing = R.drawable.ic_refresh)
            b.card.contentDescription = null
        }
    }

    companion object {
        fun newInstance(d: DisasterId) = CardsFragment().apply { arguments = bundleOf(EXTRA_DISASTER to d.name) }
    }
}
