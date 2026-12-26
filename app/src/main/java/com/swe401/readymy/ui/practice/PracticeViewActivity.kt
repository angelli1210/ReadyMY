package com.swe401.readymy.ui.practice

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.PracticeQuestion
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.repository.PracticeQuestionRepository
import com.swe401.readymy.databinding.ActivityPracticeViewBinding
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.J3
import com.swe401.readymy.ui.common.J4
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.disasterColour
import com.swe401.readymy.ui.common.disasterTile
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.outline
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.primary
import com.swe401.readymy.ui.common.secondary
import com.swe401.readymy.ui.common.snack

/**
 * One practice question (read): the question first, with its options for 4 choices and scenario; SHOW ANSWER marks
 * the right answer green and shows why. EDIT opens the editor, which also holds Delete.
 */
class PracticeViewActivity : BaseActivity() {

    private lateinit var b: ActivityPracticeViewBinding
    private lateinit var repo: PracticeQuestionRepository
    private var questionId = -1L
    private var revealed = false

    private val edit = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val message = result.data?.getStringExtra(MyPracticeActivity.EXTRA_MESSAGE)
        if (result.data?.getBooleanExtra(EditPracticeQuestionActivity.EXTRA_DELETED, false) == true) {
            // The question is gone: back to the list, which shows "Question deleted".
            setResult(Activity.RESULT_OK, Intent().putExtra(MyPracticeActivity.EXTRA_MESSAGE, message))
            finish()
        } else {
            setResult(Activity.RESULT_OK, Intent().putExtra(MyPracticeActivity.EXTRA_ID, questionId))
            message?.let { snack(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPracticeViewBinding.inflate(layoutInflater)
        setContentView(b.root)
        repo = PracticeQuestionRepository(AppDatabase.get(this))
        questionId = intent.getLongExtra(MyPracticeActivity.EXTRA_ID, -1L)
        revealed = savedInstanceState?.getBoolean(KEY_REVEALED) ?: false

        b.back.secondary("<", J4)
        b.back.contentDescription = "Back"
        b.back.setOnClickListener { finish() }
        b.title.pixelText(J4)
        b.edit.secondary("EDIT")
        b.edit.setOnClickListener {
            edit.launch(Intent(this, EditPracticeQuestionActivity::class.java).putExtra(MyPracticeActivity.EXTRA_ID, questionId))
        }
        listOf(b.optionsLabel, b.answerLabel, b.whyLabel).forEach { it.pixelText(J4) }
        b.showAnswer.primary("SHOW ANSWER")
        b.showAnswer.setOnClickListener { revealed = true; show() }
        b.why.outline()
    }

    override fun onResume() {
        super.onResume()
        show() // after an edit the question may have changed
    }

    private fun show() {
        val q = repo.readQuestion(questionId, Store(this).currentUserId)
        if (q == null) { finish(); return } // deleted, or not this student's question
        b.card.pixelBox(disasterColour(q.disaster), 2f, 6f)
        b.icon.disasterTile(q.disaster, 52)
        b.icon.background = PixelBoxDrawable(color(R.color.surface), color(R.color.ink), dp(2f), dp(2f))
        b.tag.tagChip(typeLabel(q.type))
        b.question.text = if (q.type == QuestionType.TRUE_FALSE) "\"${q.text}\"" else q.text
        b.question.textSize = if (q.text.length > 60) 18f else 20f

        val choices = q.type != QuestionType.TRUE_FALSE
        b.optionsLabel.isVisible = choices
        b.options.isVisible = choices
        if (choices) drawOptions(q)
        b.showAnswer.isVisible = !revealed
        b.answer.isVisible = revealed
        b.answerLabel.isVisible = !choices
        b.tfAnswer.isVisible = !choices
        if (!choices) {
            // True/false questions store their options as "True", "False"; the answer index picks one.
            b.tfAnswer.text = q.options.getOrElse(q.answerIndex) { "" }.uppercase()
            b.tfAnswer.pixelText(J4, R.color.white)
            b.tfAnswer.outline(R.color.gauge_green)
            b.tfAnswer.setPadding(dpi(14), 0, dpi(14), 0)
            val tick = ContextCompat.getDrawable(this, R.drawable.ic_check)!!.mutate()
            tick.setTint(color(R.color.white)); tick.setBounds(0, 0, dpi(20), dpi(20))
            b.tfAnswer.setCompoundDrawablesRelative(tick, null, null, null)
            b.tfAnswer.compoundDrawablePadding = dpi(10)
        }
        b.whyLabel.isVisible = q.explanation.isNotBlank()
        b.why.isVisible = q.explanation.isNotBlank()
        b.why.text = q.explanation
    }

    /** A to D rows; after SHOW ANSWER the right one is green with CORRECT, the mark the editor uses. */
    private fun drawOptions(q: PracticeQuestion) {
        b.options.removeAllViews()
        q.options.forEachIndexed { i, text ->
            val right = revealed && i == q.answerIndex
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dpi(52)
                setPadding(dpi(12), dpi(10), dpi(12), dpi(10))
                outline(if (right) R.color.success_soft else R.color.surface)
                contentDescription = "Option ${'A' + i}: $text" + if (right) ". Correct answer." else ""
            }
            row.addView(TextView(this).apply { this.text = "${'A' + i}"; pixelText(J3, R.color.muted) },
                LinearLayout.LayoutParams(dpi(18), LinearLayout.LayoutParams.WRAP_CONTENT))
            row.addView(TextView(this).apply {
                this.text = text
                textSize = 16f
                setTextColor(color(R.color.ink))
                typeface = ResourcesCompat.getFont(context, R.font.dmsans_medium)
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dpi(8) })
            if (right) row.addView(TextView(this).apply { tagChip("CORRECT", R.color.success, R.color.white) })
            b.options.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) topMargin = dpi(8)
            })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_REVEALED, revealed)
    }

    private companion object {
        const val KEY_REVEALED = "revealed"
    }
}
