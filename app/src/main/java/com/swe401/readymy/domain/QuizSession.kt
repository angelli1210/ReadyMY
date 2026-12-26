package com.swe401.readymy.domain

import com.swe401.readymy.data.model.Question
import java.io.Serializable

// Stored in place of an option number when the student did not pick an option.
// TIMED_OUT and NOT_SURE count as wrong; UNANSWERED means no answer yet.
const val TIMED_OUT = -1
const val UNANSWERED = -2
const val NOT_SURE = -3

/**
 * A copy of a [QuizSession] that Android can save. It is kept if Android has to rebuild the quiz screen, and it
 * is passed to the result and practice screens, so the same questions, option order and answers come back.
 */
data class QuizState(
    val questionIds: List<String>,
    val options: List<List<String>>,
    val answerIndices: List<Int>,
    val choices: List<Int>,
    val index: Int,
    val remainingMs: Long,
    val backgrounded: Boolean,
) : Serializable

/**
 * One quiz in progress: the questions, the student's answer to each, the time left on the current question
 * and the score.
 * Assignment brief, feature: Interactive Safety Exercises.
 */
class QuizSession(val questions: List<Question>) {
    private val choiceList = MutableList(questions.size) { UNANSWERED }

    var index: Int = 0
        private set
    var remainingMs: Long = questions[0].type.seconds * 1000L
    /**
     * True when the student left the quiz screen during an unanswered, timed question.
     * On return the quiz screen shows a 3-2-1 countdown before the timer continues.
     */
    var backgrounded: Boolean = false

    val current: Question get() = questions[index]
    val choice: Int get() = choiceList[index]
    val choices: List<Int> get() = choiceList.toList()
    val isAnswered: Boolean get() = choice != UNANSWERED
    val isLast: Boolean get() = index == questions.lastIndex
    val score: Int get() = questions.indices.count { choiceList[it] == questions[it].answerIndex }

    /**
     * Correct answers in a row up to the latest answered question, shown as "N IN A ROW" on the quiz screen.
     * A wrong, timed-out or not-sure answer breaks the run.
     */
    val inARow: Int get() = (index downTo 0)
        .dropWhile { choiceList[it] == UNANSWERED }
        .takeWhile { choiceList[it] == questions[it].answerIndex }
        .count()

    fun answer(option: Int): Boolean? {
        if (isAnswered) return null
        choiceList[index] = option
        return option == current.answerIndex
    }

    fun timeUp(): Boolean = lock(TIMED_OUT)

    fun notSure(): Boolean = lock(NOT_SURE)

    private fun lock(outcome: Int): Boolean {
        if (isAnswered) return false
        choiceList[index] = outcome
        return true
    }

    fun next(): Boolean {
        if (!isAnswered || isLast) return false
        index++
        remainingMs = current.type.seconds * 1000L
        return true
    }

    fun mistakes(): List<Pair<Question, Int>> = questions.indices
        .filter { choiceList[it] != UNANSWERED && choiceList[it] != questions[it].answerIndex }
        .map { questions[it] to choiceList[it] }

    fun state(): QuizState = QuizState(
        questionIds = ArrayList(questions.map { it.id }),
        options = ArrayList(questions.map { ArrayList(it.options) }),
        answerIndices = ArrayList(questions.map { it.answerIndex }),
        choices = ArrayList(choiceList),
        index = index,
        remainingMs = remainingMs,
        backgrounded = backgrounded,
    )

    companion object {
        fun restore(state: QuizState, pool: List<Question>): QuizSession {
            val byId = pool.associateBy { it.id }
            val questions = state.questionIds.mapIndexed { i, id ->
                byId.getValue(id).copy(options = state.options[i], answerIndex = state.answerIndices[i])
            }
            return QuizSession(questions).apply {
                state.choices.forEachIndexed { i, c -> choiceList[i] = c }
                index = state.index
                remainingMs = state.remainingMs
                backgrounded = state.backgrounded
            }
        }
    }
}
