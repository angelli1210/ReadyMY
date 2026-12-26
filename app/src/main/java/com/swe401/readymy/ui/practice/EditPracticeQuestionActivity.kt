package com.swe401.readymy.ui.practice

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.PracticeQuestion
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.repository.PracticeQuestionRepository
import com.swe401.readymy.databinding.ActivityEditQuestionBinding
import com.swe401.readymy.domain.validateAnswerIndex
import com.swe401.readymy.domain.validateOptions
import com.swe401.readymy.domain.validateQuestionText
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.DisasterField
import com.swe401.readymy.ui.common.J4
import com.swe401.readymy.ui.common.circle
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.confirm
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.outline
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.redText
import com.swe401.readymy.ui.common.secondary
import com.swe401.readymy.ui.common.segments
import com.swe401.readymy.ui.common.setUp
import com.swe401.readymy.ui.common.showError
import com.swe401.readymy.ui.common.showFieldError
import com.swe401.readymy.ui.common.snack
import com.swe401.readymy.ui.common.styleEditorBar
import com.swe401.readymy.ui.common.tint
import com.swe401.readymy.ui.common.value

/**
 * New / Edit question.
 * Assignment brief, User's page: SAVE adds a new question or updates an existing one, and Delete in the top-bar
 * menu deletes it after asking first. PracticeQuestionRepository only touches rows with this student's user id.
 * The answer part changes with the type: two tiles for true or false, four option rows for 4 choices, three for a
 * scenario, with the right one tapped. SAVE checks every field and shows what is wrong under it; nothing is saved
 * until it passes. Closing with unsaved changes asks whether to discard them (X and the phone's Back alike).
 */
class EditPracticeQuestionActivity : BaseActivity() {

    private lateinit var b: ActivityEditQuestionBinding
    private lateinit var repo: PracticeQuestionRepository
    private lateinit var disaster: DisasterField
    private var questionId = -1L
    private var type = QuestionType.TRUE_FALSE
    private var answerIndex = 0
    private val optionInputs = mutableListOf<EditText>()
    private var savedSnapshot = ""
    private var saving = false // a second tap on SAVE while the first is saving does nothing

    // The phone's Back does what X does: asks first when something changed.
    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() = close()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityEditQuestionBinding.inflate(layoutInflater)
        setContentView(b.root)
        repo = PracticeQuestionRepository(AppDatabase.get(this))
        questionId = intent.getLongExtra(MyPracticeActivity.EXTRA_ID, -1L)
        onBackPressedDispatcher.addCallback(this, back)

        val editing = questionId != -1L
        styleEditorBar(b.bar.close, b.bar.title, b.bar.save, if (editing) b.bar.more else null)
        b.bar.title.text = if (editing) "Edit question" else "New question"
        b.bar.more.isVisible = editing
        b.bar.close.setOnClickListener { close() }
        b.bar.save.setOnClickListener { save() }
        b.bar.more.setOnClickListener { showMenu(it) }
        listOf(b.typeLabel, b.tfLabel, b.optionsLabel, b.disaster.label).forEach { it.pixelText(J4) }
        b.explanation.setUp("EXPLANATION", hintText = "Shown after answering", placeholder = "Why is this the answer?", lines = 2)

        val existing = if (editing) repo.readQuestion(questionId, Store(this).currentUserId) else null
        if (editing && existing == null) { finish(); return } // gone, or not this student's question
        disaster = DisasterField(b.disaster.field, b.disaster.icon, b.disaster.name, b.disaster.arrow, existing?.disaster ?: DisasterId.FLOOD)

        var options = existing?.options ?: emptyList()
        if (savedInstanceState != null) {
            type = QuestionType.valueOf(savedInstanceState.getString(KEY_TYPE)!!)
            answerIndex = savedInstanceState.getInt(KEY_ANSWER)
            options = savedInstanceState.getStringArrayList(KEY_OPTIONS).orEmpty()
            disaster.set(DisasterId.valueOf(savedInstanceState.getString(KEY_DISASTER)!!))
        } else if (existing != null) {
            type = existing.type
            answerIndex = existing.answerIndex
            b.question.input.setText(existing.text)
            b.explanation.input.setText(existing.explanation)
        }
        showType(options)
        savedSnapshot = savedInstanceState?.getString(KEY_SNAPSHOT) ?: snapshot()
    }

    /** TYPE tabs, the question label, and the answer part for [type]. [keep] fills the option rows. */
    private fun showType(keep: List<String>) {
        val types = QuestionType.values()
        b.types.segments(listOf("TRUE / FALSE", "4 CHOICES", "SCENARIO"), types.indexOf(type)) { i ->
            if (types[i] != type) {
                val typed = optionInputs.map { it.text.toString() }
                type = types[i]
                answerIndex = 0
                showType(typed)
            }
        }
        val scenario = type == QuestionType.SCENARIO
        b.question.setUp(if (scenario) "SITUATION" else "QUESTION",
            placeholder = when (type) {
                QuestionType.TRUE_FALSE -> "Write a statement that is true or false"
                QuestionType.MULTIPLE_CHOICE -> "Write the question"
                QuestionType.SCENARIO -> "Describe what is happening"
            }, lines = if (scenario) 3 else 2)
        b.tfBlock.isVisible = type == QuestionType.TRUE_FALSE
        b.optionsBlock.isVisible = type != QuestionType.TRUE_FALSE
        if (type == QuestionType.TRUE_FALSE) drawTrueFalse() else drawOptions(keep, if (scenario) 3 else 4)
    }

    private fun drawTrueFalse() {
        listOf(b.tfTrue to 0, b.tfFalse to 1).forEach { (tile, i) ->
            val on = answerIndex == i
            tile.secondary(if (i == 0) "TRUE" else "FALSE", J4, if (on) R.color.gauge_green else R.color.surface, if (on) R.color.white else R.color.ink)
            tile.isSelected = on
            tile.contentDescription = (if (i == 0) "True" else "False") + if (on) ", correct answer" else ""
            tile.setOnClickListener { answerIndex = i; drawTrueFalse() }
        }
    }

    /** [count] option rows: the text box, CORRECT on the chosen one, and a round mark to tap. */
    private fun drawOptions(keep: List<String>, count: Int) {
        b.options.removeAllViews()
        optionInputs.clear()
        showFieldError(b.options, b.optionsError, null)
        b.options.background = null
        for (i in 0 until count) {
            val on = answerIndex == i
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                outline(if (on) R.color.success_soft else R.color.surface)
            }
            val input = EditText(this).apply {
                setText(keep.getOrNull(i).orEmpty())
                hint = "Option ${i + 1}"
                background = null
                textSize = 16f
                typeface = ResourcesCompat.getFont(context, R.font.dmsans_medium)
                setTextColor(color(R.color.ink))
                setHintTextColor(color(R.color.badge_ring_off))
                setPadding(dpi(12), dpi(12), dpi(4), dpi(12))
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                maxLines = 2
                doAfterTextChanged { if (b.optionsError.isVisible) showFieldError(b.options, b.optionsError, null).also { b.options.background = null } }
            }
            optionInputs.add(input)
            row.addView(input, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (on) row.addView(TextView(this).apply { tagChip("CORRECT", R.color.success, R.color.white) })
            val mark = FrameLayout(this).apply {
                contentDescription = "Mark option ${i + 1} as the right answer" + if (on) ", marked" else ""
                setOnClickListener { answerIndex = i; drawOptions(optionInputs.map { it.text.toString() }, count) }
            }
            mark.addView(ImageView(this).apply {
                if (on) { setImageResource(R.drawable.ic_check_circle_fill); tint(R.color.success) }
                else background = circle(R.color.surface, 2f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(dpi(26), dpi(26), Gravity.CENTER))
            row.addView(mark, LinearLayout.LayoutParams(dpi(48), dpi(48)))
            b.options.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) topMargin = dpi(8)
            })
        }
    }

    private fun currentOptions(): List<String> =
        if (type == QuestionType.TRUE_FALSE) listOf("True", "False") else optionInputs.map { it.text.toString() }

    /** Everything the student can change, as one string, to tell whether anything changed since it was opened. */
    private fun snapshot() = listOf(type, disaster.value, b.question.value, currentOptions(), answerIndex, b.explanation.value).joinToString("|")

    private fun save() {
        if (saving) return
        val textError = validateQuestionText(b.question.value)
        val options = currentOptions()
        val optionsError = if (type == QuestionType.TRUE_FALSE) null else validateOptions(options) ?: validateAnswerIndex(answerIndex, options.size)
        b.question.showError(textError)
        if (type != QuestionType.TRUE_FALSE) {
            showFieldError(b.options, b.optionsError, optionsError)
            b.options.background = null // the rows keep their own outlines; only the message shows
            if (optionsError != null) optionInputs.firstOrNull { it.text.isBlank() }?.let { it.requestFocus() }
        }
        if (textError != null) { b.question.input.requestFocus(); return }
        if (optionsError != null) return

        val q = PracticeQuestion(
            id = questionId, userId = Store(this).currentUserId, disaster = disaster.value, type = type,
            text = b.question.value, options = options, answerIndex = answerIndex, explanation = b.explanation.value,
        )
        saving = true
        val savedId = if (questionId == -1L) repo.insertQuestion(q) else if (repo.updateQuestion(q) == 1) questionId else -1L
        if (savedId == -1L) { saving = false; snack("Couldn't save. Try again."); return }
        savedSnapshot = snapshot()
        setResult(Activity.RESULT_OK, Intent().putExtra(MyPracticeActivity.EXTRA_ID, savedId)
            .putExtra(MyPracticeActivity.EXTRA_MESSAGE, "Question saved"))
        finish()
    }

    private fun showMenu(anchor: View) {
        val menu = PopupMenu(this, anchor, Gravity.END) // right edge lines up with the ⋮ button
        menu.menu.add(redText(this, "Delete question"))
        menu.setOnMenuItemClickListener {
            confirm("Delete this question?", "It will be removed from My practice. This cannot be undone.", "DELETE") {
                if (repo.deleteQuestion(questionId, Store(this).currentUserId) == 1) {
                    setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_DELETED, true)
                        .putExtra(MyPracticeActivity.EXTRA_MESSAGE, "Question deleted"))
                    finish()
                } else {
                    snack("Couldn't delete. Try again.")
                }
            }
            true
        }
        menu.show()
    }

    /** X or Back: close at once when nothing changed, otherwise ask first. */
    private fun close() {
        if (snapshot() == savedSnapshot) { finish(); return }
        val what = if (questionId == -1L) "this question" else "your changes"
        confirm("Discard ${what}?", "What you typed will not be saved.", "DISCARD", cancel = "KEEP EDITING") { finish() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_TYPE, type.name)
        outState.putInt(KEY_ANSWER, answerIndex)
        outState.putStringArrayList(KEY_OPTIONS, ArrayList(optionInputs.map { it.text.toString() }))
        outState.putString(KEY_DISASTER, disaster.value.name)
        outState.putString(KEY_SNAPSHOT, savedSnapshot)
    }

    companion object {
        const val EXTRA_DELETED = "deleted"
        private const val KEY_TYPE = "type"
        private const val KEY_ANSWER = "answer"
        private const val KEY_OPTIONS = "options"
        private const val KEY_DISASTER = "disaster"
        private const val KEY_SNAPSHOT = "snapshot"
    }
}
