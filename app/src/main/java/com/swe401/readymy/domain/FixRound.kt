package com.swe401.readymy.domain

import com.swe401.readymy.data.model.Question
import java.io.Serializable
import kotlin.random.Random

/** A copy of a [FixRound] that Android can save and restore if it has to rebuild the practice screen. */
data class FixState(
    val queueIds: List<String>,
    val options: List<String>,
    val answerIndex: Int,
    val fixed: Int,
    val total: Int,
    val choice: Int,
) : Serializable

/** Re-asks a quiz's missed questions until each is right; a wrong or not-sure answer sends it to the back. */
class FixRound(questions: List<Question>, private val random: Random) {
    private val queue = ArrayDeque(questions)

    var total: Int = questions.size
        private set
    var fixed: Int = 0
        private set
    var current: Question? = queue.firstOrNull()?.let { shuffleOptions(it, random) }
        private set
    var choice: Int = UNANSWERED
        private set

    val isAnswered: Boolean get() = choice != UNANSWERED
    val lastCorrect: Boolean? get() = current?.takeIf { isAnswered }?.let { choice == it.answerIndex }
    val isDone: Boolean get() = current == null

    fun answer(option: Int): Boolean? {
        val q = current ?: return null
        if (isAnswered) return null
        choice = option
        return option == q.answerIndex
    }

    fun notSure(): Boolean {
        if (current == null || isAnswered) return false
        choice = NOT_SURE
        return true
    }

    fun next() {
        if (!isAnswered) return
        val head = queue.removeFirst()
        if (lastCorrect == true) fixed++ else queue.addLast(head)
        choice = UNANSWERED
        current = queue.firstOrNull()?.let { shuffleOptions(it, random) }
    }

    fun state(): FixState = FixState(
        queueIds = ArrayList(queue.map { it.id }),
        options = ArrayList(current?.options.orEmpty()),
        answerIndex = current?.answerIndex ?: -1,
        fixed = fixed,
        total = total,
        choice = choice,
    )

    companion object {
        fun restore(state: FixState, pool: List<Question>, random: Random): FixRound {
            val byId = pool.associateBy { it.id }
            return FixRound(state.queueIds.map { byId.getValue(it) }, random).apply {
                total = state.total
                fixed = state.fixed
                choice = state.choice
                current = queue.firstOrNull()?.copy(options = state.options, answerIndex = state.answerIndex)
            }
        }
    }
}
